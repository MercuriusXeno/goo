package com.mercuriusxeno.goo.client.network;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mercuriusxeno.goo.ability.AbilityDefinition;
import com.mercuriusxeno.goo.ability.AbilityJson;
import com.mercuriusxeno.goo.ability.AbilityPrice;
import com.mercuriusxeno.goo.ability.program.BoreStep;
import com.mercuriusxeno.goo.ability.program.DamageStep;
import com.mercuriusxeno.goo.ability.program.ExtinguishStep;
import com.mercuriusxeno.goo.ability.program.FlamesStep;
import com.mercuriusxeno.goo.ability.program.PetrifyStep;
import com.mercuriusxeno.goo.ability.program.DrainPetrifyStep;
import com.mercuriusxeno.goo.ability.program.SlashStep;
import com.mercuriusxeno.goo.ability.program.TendFungiStep;
import com.mercuriusxeno.goo.client.network.AbilitySyncHandler.ClientAbility;
import com.mercuriusxeno.goo.data.GooValueTable;
import com.mercuriusxeno.goo.item.GooFormat;
import com.mercuriusxeno.goo.network.AbilitySyncPayload;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The client prices a throw at every stack exactly as the server does, from
 * the flat cost the sync carries, over every shipped ability
 * (decisions unaffordable-click-does-nothing, flat-cost-per-throw).
 */
class AbilitySyncHandlerTest {

    static List<Path> shippedAbilities() {
        return AbilityJson.files();
    }

    private static List<AbilitySyncPayload.Entry> roundTrip(AbilityDefinition definition) {
        AbilitySyncPayload sent = new AbilitySyncPayload(
                AbilitySyncPayload.gloveEntries(definition.gooType(), List.of(definition)));
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        AbilitySyncPayload.STREAM_CODEC.encode(buf, sent);
        return AbilitySyncPayload.STREAM_CODEC.decode(buf).entries();
    }

    @ParameterizedTest
    @MethodSource("shippedAbilities")
    void bothSidesPriceAThrowAtTheJsonsCostAndUpkeep(Path file) throws IOException {
        JsonObject json;
        try (Reader reader = Files.newBufferedReader(file)) {
            json = JsonParser.parseReader(reader).getAsJsonObject();
        }
        // self-effects-trickle-until-ended: a held effect names an upkeep and no cost
        int jsonUpkeep = json.has("upkeep") ? json.get("upkeep").getAsInt() : 0;
        AbilityDefinition definition = AbilityJson.decode(file);
        // ability-cost-builds-as-a-one-type-by-type-value: an expression cost reaches the client as written
        if (json.has("cost") && json.getAsJsonPrimitive("cost").isString()) {
            String written = json.get("cost").getAsString();
            assertEquals(written, definition.cost().source(), definition.id() + " server cost");
            roundTrip(definition).forEach(entry -> assertEquals(written,
                    ClientAbility.fromEntry(entry).costPrice().source(), definition.id() + " synced cost"));
            return;
        }
        int jsonCost = json.has("cost") ? json.get("cost").getAsInt() : 0;
        assertEquals(jsonCost, definition.cost().in(GooValueTable.EMPTY), definition.id() + " server cost");
        for (AbilitySyncPayload.Entry entry : roundTrip(definition)) {
            ClientAbility client = ClientAbility.fromEntry(entry);
            assertEquals(jsonCost, client.cost(), definition.id() + " synced cost");
            assertEquals(jsonUpkeep, client.upkeep(), definition.id() + " synced upkeep");
        }
    }

    /**
     * A stream draining by what it lays reads its price per placement on the
     * petal, never a rate a second or the seconds the holdings afford.
     * goop-drains-per-cubic-meter-of-slime-placed
     * dynamic-costs-keep-the-mb-quantity
     */
    @Nested
    class PlacementPricedPetals {

        private static final int PLENTY = 1000;

        @Test
        void goopsPetalReadsItsCostPerCubicMeter() {
            AbilityDefinition goop = AbilityJson.decode("weird_goop");
            String perCubicMeter = GooFormat.formatMixed(goop.cost().exactIn(GooValueTable.EMPTY)) + "/m³";

            for (AbilitySyncPayload.Entry entry : roundTrip(goop)) {
                assertEquals(perCubicMeter, ClientAbility.fromEntry(entry).petalLabel(PLENTY, 0));
            }
        }

        /** knives-pay-per-knife-as-each-forms */
        @Test
        void knivesPetalAndCostReadItsPricePerKnife() {
            AbilityDefinition knives = AbilityJson.decode("crystal_knives");
            String perKnife = GooFormat.formatMixed(knives.cost().exactIn(GooValueTable.EMPTY)) + "/knife";

            for (AbilitySyncPayload.Entry entry : roundTrip(knives)) {
                ClientAbility client = ClientAbility.fromEntry(entry);
                assertEquals(perKnife, client.petalLabel(PLENTY, 0));
                assertEquals(perKnife, client.costLabel());
            }
        }

        /** slick-drains-per-film-it-lays */
        @Test
        void slicksPetalReadsItsCostPerCubicMeter() {
            AbilityDefinition slick = AbilityJson.decode("kinetic_slick");
            String perCubicMeter = GooFormat.formatMixed(slick.cost().exactIn(GooValueTable.EMPTY)) + "/m³";

            for (AbilitySyncPayload.Entry entry : roundTrip(slick)) {
                assertEquals(perCubicMeter, ClientAbility.fromEntry(entry).petalLabel(PLENTY, 0));
            }
        }

        /** decay-pays-per-block-degraded-and-bite */
        @Test
        void decaysPetalReadsItsBlockPriceAndBitePrice() {
            AbilityDefinition decay = AbilityJson.decode("zombie_decay");
            DamageStep bite = decay.behaviors().stream().filter(DamageStep.class::isInstance)
                    .map(DamageStep.class::cast).findFirst().orElseThrow();
            String perBlockAndBite = GooFormat.formatMixed(decay.cost().exactIn(GooValueTable.EMPTY)) + "/block + "
                    + GooFormat.formatMixed(AbilityPrice.exactUnitPrice(bite.hitCost())) + "/bite";

            for (AbilitySyncPayload.Entry entry : roundTrip(decay)) {
                assertEquals(perBlockAndBite, ClientAbility.fromEntry(entry).petalLabel(PLENTY, 0));
            }
        }

        /** petrify-pays-per-block-calcified-and-gauge-point */
        @Test
        void petrifysPetalReadsItsBlockPriceAndGaugePrice() {
            AbilityDefinition petrify = AbilityJson.decode("rock_petrify");
            PetrifyStep fill = petrify.behaviors().stream().filter(PetrifyStep.class::isInstance)
                    .map(PetrifyStep.class::cast).findFirst().orElseThrow();
            String perBlockAndPoint = GooFormat.formatMixed(petrify.cost().exactIn(GooValueTable.EMPTY)) + "/block + "
                    + GooFormat.formatMixed(AbilityPrice.exactUnitPrice(fill.pointCost())) + "/point";

            for (AbilitySyncPayload.Entry entry : roundTrip(petrify)) {
                assertEquals(perBlockAndPoint, ClientAbility.fromEntry(entry).petalLabel(PLENTY, 0));
            }
        }

        /** flames-pays-per-block-cooked-and-burn-hit */
        @Test
        void flamesPetalReadsItsBlockPriceAndBurnPrice() {
            AbilityDefinition flames = AbilityJson.decode("blaze_flames");
            FlamesStep burn = flames.behaviors().stream().filter(FlamesStep.class::isInstance)
                    .map(FlamesStep.class::cast).findFirst().orElseThrow();
            String perBlockAndBurn = GooFormat.formatMixed(flames.cost().exactIn(GooValueTable.EMPTY)) + "/block + "
                    + GooFormat.formatMixed(AbilityPrice.exactUnitPrice(burn.hitCost())) + "/burn";

            for (AbilitySyncPayload.Entry entry : roundTrip(flames)) {
                assertEquals(perBlockAndBurn, ClientAbility.fromEntry(entry).petalLabel(PLENTY, 0));
            }
        }

        /** bore-pays-per-block-broken-and-hit */
        @Test
        void boresPetalReadsItsBlockPriceAndHitPrice() {
            AbilityDefinition bore = AbilityJson.decode("rock_bore");
            BoreStep drill = bore.behaviors().stream().filter(BoreStep.class::isInstance)
                    .map(BoreStep.class::cast).findFirst().orElseThrow();
            DamageStep strike = drill.strike().stream().filter(DamageStep.class::isInstance)
                    .map(DamageStep.class::cast).findFirst().orElseThrow();
            String perBlockAndHit = GooFormat.formatMixed(bore.cost().exactIn(GooValueTable.EMPTY)) + "/block + "
                    + GooFormat.formatMixed(AbilityPrice.exactUnitPrice(strike.hitCost())) + "/hit";

            for (AbilitySyncPayload.Entry entry : roundTrip(bore)) {
                assertEquals(perBlockAndHit, ClientAbility.fromEntry(entry).petalLabel(PLENTY, 0));
            }
        }

        /** cold-pays-per-foliage-fire-and-freezing-hit */
        @Test
        void coldsPetalReadsItsFoliagePriceFirePriceAndHitPrice() {
            AbilityDefinition cold = AbilityJson.decode("frost_cold");
            ExtinguishStep extinguish = cold.behaviors().stream().filter(ExtinguishStep.class::isInstance)
                    .map(ExtinguishStep.class::cast).findFirst().orElseThrow();
            DamageStep hit = cold.behaviors().stream().filter(DamageStep.class::isInstance)
                    .map(DamageStep.class::cast).findFirst().orElseThrow();
            String perBlockFireAndHit = GooFormat.formatMixed(cold.cost().exactIn(GooValueTable.EMPTY)) + "/block + "
                    + GooFormat.formatMixed(cold.cost().unitPriceIn(extinguish.fireCost(), () -> GooValueTable.EMPTY))
                    + "/fire + "
                    + GooFormat.formatMixed(cold.cost().unitPriceIn(hit.hitCost(), () -> GooValueTable.EMPTY)) + "/hit";

            for (AbilitySyncPayload.Entry entry : roundTrip(cold)) {
                assertEquals(perBlockFireAndHit, ClientAbility.fromEntry(entry).petalLabel(PLENTY, 0));
            }
        }

        /** growth-pays-per-plant-stage-grown */
        @Test
        void growthsPetalReadsItsStagePrice() {
            AbilityDefinition growth = AbilityJson.decode("leaf_growth");
            String perStage = GooFormat.formatMixed(growth.cost().exactIn(GooValueTable.EMPTY)) + "/stage";

            for (AbilitySyncPayload.Entry entry : roundTrip(growth)) {
                assertEquals(perStage, ClientAbility.fromEntry(entry).petalLabel(PLENTY, 0));
            }
        }

        /** reap-pays-per-crop-harvested-and-hit */
        @Test
        void reapsPetalReadsItsCropPriceAndHitPrice() {
            AbilityDefinition reap = AbilityJson.decode("leaf_reap");
            SlashStep slash = reap.behaviors().stream().filter(SlashStep.class::isInstance)
                    .map(SlashStep.class::cast).findFirst().orElseThrow();
            String perCropAndHit = GooFormat.formatMixed(reap.cost().exactIn(GooValueTable.EMPTY)) + "/crop + "
                    + GooFormat.formatMixed(reap.cost().unitPriceIn(slash.hitCost(), () -> GooValueTable.EMPTY))
                    + "/hit";

            for (AbilitySyncPayload.Entry entry : roundTrip(reap)) {
                assertEquals(perCropAndHit, ClientAbility.fromEntry(entry).petalLabel(PLENTY, 0));
            }
        }

        /** mycosis-pays-per-mob-infected-and-fungus-tended: 26.3 moved Mycosis to sculk goo */
        @Test
        void mycosisPetalReadsItsInfectionPriceAndTendingPrice() {
            AbilityDefinition mycosis = AbilityJson.decode("sculk_mycosis");
            TendFungiStep tend = mycosis.behaviors().stream().filter(TendFungiStep.class::isInstance)
                    .map(TendFungiStep.class::cast).findFirst().orElseThrow();
            String perMobAndFungus = GooFormat.formatMixed(mycosis.cost().exactIn(GooValueTable.EMPTY)) + "/mob + "
                    + GooFormat.formatMixed(mycosis.cost().unitPriceIn(tend.tendCost(), () -> GooValueTable.EMPTY))
                    + "/fungus";

            for (AbilitySyncPayload.Entry entry : roundTrip(mycosis)) {
                assertEquals(perMobAndFungus, ClientAbility.fromEntry(entry).petalLabel(PLENTY, 0));
            }
        }

        /** pulser-pays-per-device-toggled: 26.3 renamed Pulser to Tick */
        @Test
        void ticksPetalReadsItsTogglePrice() {
            AbilityDefinition tick = AbilityJson.decode("pulse_tick");
            String perToggle = GooFormat.formatMixed(tick.cost().exactIn(GooValueTable.EMPTY)) + "/toggle";

            for (AbilitySyncPayload.Entry entry : roundTrip(tick)) {
                assertEquals(perToggle, ClientAbility.fromEntry(entry).petalLabel(PLENTY, 0));
            }
        }

        /** heal-pays-per-health-restored-and-gauge-drained */
        @Test
        void healsPetalReadsItsHealthPriceAndGaugePrice() {
            AbilityDefinition heal = AbilityJson.decode("jelly_heal");
            DrainPetrifyStep drain = heal.behaviors().stream().filter(DrainPetrifyStep.class::isInstance)
                    .map(DrainPetrifyStep.class::cast).findFirst().orElseThrow();
            String perHealthAndPoint = GooFormat.formatMixed(heal.cost().exactIn(GooValueTable.EMPTY)) + "/health + "
                    + GooFormat.formatMixed(heal.cost().unitPriceIn(drain.pointCost(), () -> GooValueTable.EMPTY))
                    + "/point";

            for (AbilitySyncPayload.Entry entry : roundTrip(heal)) {
                assertEquals(perHealthAndPoint, ClientAbility.fromEntry(entry).petalLabel(PLENTY, 0));
            }
        }

        /** drain-pays-per-health-leeched */
        @Test
        void drainsPetalReadsItsPointPrice() {
            AbilityDefinition drain = AbilityJson.decode("hex_drain");
            String perPoint = GooFormat.formatMixed(drain.cost().exactIn(GooValueTable.EMPTY)) + "/health";

            for (AbilitySyncPayload.Entry entry : roundTrip(drain)) {
                assertEquals(perPoint, ClientAbility.fromEntry(entry).petalLabel(PLENTY, 0));
            }
        }

        /** sunbeam-pays-per-hit-dealt: 26.3 renamed Sunbeam to Laser */
        @Test
        void lasersPetalReadsItsHitPrice() {
            AbilityDefinition laser = AbilityJson.decode("glow_laser");
            String perHit = GooFormat.formatMixed(laser.cost().exactIn(GooValueTable.EMPTY)) + "/hit";

            for (AbilitySyncPayload.Entry entry : roundTrip(laser)) {
                assertEquals(perHit, ClientAbility.fromEntry(entry).petalLabel(PLENTY, 0));
            }
        }

        /** gust-pays-per-push-on-a-mob */
        @Test
        void gustsPetalReadsItsPushPrice() {
            AbilityDefinition gust = AbilityJson.decode("typhoon_gust");
            String perPush = GooFormat.formatMixed(gust.cost().exactIn(GooValueTable.EMPTY)) + "/push";

            for (AbilitySyncPayload.Entry entry : roundTrip(gust)) {
                assertEquals(perPush, ClientAbility.fromEntry(entry).petalLabel(PLENTY, 0));
            }
        }

        /**
         * rewind-pays-per-step-of-rewind: 26.3 moved Rewind to xeno as Revert, a cast taking one step a cast, so
         * its petal counts the casts its goo affords as a one-shot's does
         */
        @Test
        void revertsPetalReadsItsStepPriceAndTheCastsItsGooAffords() {
            AbilityDefinition revert = AbilityJson.decode("xeno_revert");
            int stepPrice = revert.cost().exactIn(GooValueTable.EMPTY).ceiling();
            String perStep = GooFormat.formatAmount(stepPrice);

            for (AbilitySyncPayload.Entry entry : roundTrip(revert)) {
                assertEquals(perStep + " | x2", ClientAbility.fromEntry(entry).petalLabel(2 * stepPrice, 0));
            }
        }

        /** reserve-pays-per-point-banked */
        @Test
        void reservesPetalReadsItsPointPrice() {
            AbilityDefinition reserve = AbilityJson.decode("jelly_reserve");
            String perPoint = GooFormat.formatMixed(reserve.cost().exactIn(GooValueTable.EMPTY)) + "/point";

            for (AbilitySyncPayload.Entry entry : roundTrip(reserve)) {
                assertEquals(perPoint, ClientAbility.fromEntry(entry).petalLabel(PLENTY, 0));
            }
        }

        /** pneuma-pays-per-point-of-air */
        @Test
        void pneumasPetalReadsItsPointPrice() {
            AbilityDefinition pneuma = AbilityJson.decode("typhoon_pneuma");
            String perPoint = GooFormat.formatMixed(pneuma.cost().exactIn(GooValueTable.EMPTY)) + "/air";

            for (AbilitySyncPayload.Entry entry : roundTrip(pneuma)) {
                assertEquals(perPoint, ClientAbility.fromEntry(entry).petalLabel(PLENTY, 0));
            }
        }

        /** flatten-pays-per-block-broken: 26.3 renamed Flatten to Level */
        @Test
        void levelsPetalReadsItsBlockPrice() {
            AbilityDefinition level = AbilityJson.decode("rock_level");
            String perBlock = GooFormat.formatMixed(level.cost().exactIn(GooValueTable.EMPTY)) + "/block";

            for (AbilitySyncPayload.Entry entry : roundTrip(level)) {
                assertEquals(perBlock, ClientAbility.fromEntry(entry).petalLabel(PLENTY, 0));
            }
        }
    }
}
