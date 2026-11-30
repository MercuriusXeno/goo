package com.mercuriusxeno.goo.client.radial;

import com.mercuriusxeno.goo.Goo;
import com.mercuriusxeno.goo.client.network.AbilitySyncHandler.ClientAbility;
import com.mercuriusxeno.goo.client.network.OfferedAbility;
import com.mercuriusxeno.goo.client.network.ShippedClientAbilities;
import com.mercuriusxeno.goo.item.CanisterFluidContent;
import com.mercuriusxeno.goo.item.SprayerFlow;
import com.mercuriusxeno.goo.item.SprayerNozzle;
import com.mercuriusxeno.goo.item.SprayerSetting;
import com.mercuriusxeno.goo.item.StampedGoo;
import com.mercuriusxeno.goo.type.GooTypeDefinition;
import com.mercuriusxeno.goo.type.GooTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Stream;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The sprayer wheel's model: a petal for each goo type of the fitted canister that has a residual, and the flow
 * steps from low to high (decisions sprayer-wheel-picks-nozzle-flow-and-goo-type,
 * spray-item-sprays-more-or-less-per-tick). StampedGoo stands the goo resources.
 */
class SprayerWheelTest {

    private static final int VOLUME = 300;
    /** Each type's shipped residual, by its file name. */
    private static final Map<ResourceKey<GooTypeDefinition>, String> RESIDUALS = Map.of(GooTypes.WEIRD,
            "weird_goop", GooTypes.KINETIC, "kinetic_slick", GooTypes.BLAZE, "blaze_molten", GooTypes.ROCK,
            "rock_mortar");

    private StampedGoo goo;

    @BeforeEach
    void stampGooTypes() {
        goo = new StampedGoo();
    }

    @AfterEach
    void releaseGooFluids() {
        goo.close();
    }

    @Test
    void wheelListsTheCanistersSprayableTypesAndTheFlowSteps() {
        CanisterFluidContent content = CanisterFluidContent.of(goo.resource(GooTypes.BLAZE), VOLUME * 3)
                .withVolume(goo.resource(GooTypes.WEIRD), VOLUME)
                .withVolume(goo.resource(GooTypes.KINETIC), VOLUME * 2);

        SprayerWheel wheel = SprayerWheel.of(content, residualsOf(GooTypes.WEIRD, GooTypes.KINETIC));

        assertEquals(List.of(GooTypes.KINETIC, GooTypes.WEIRD), wheel.types());
        List<SprayerFlow> lowToHigh = wheel.flows().stream().sorted(Comparator.comparingDouble(SprayerFlow::rate))
                .toList();
        assertEquals(lowToHigh, wheel.flows());
        assertEquals(List.of(SprayerFlow.values()).size(), wheel.flows().size());
    }

    /**
     * The hub holds a three by three grid, every column aligned: Mist, Wide and Line on the top row, Spray, Thin and
     * Jet under them, and under a divider the flow steps, low to high, each under its column.
     * operator ruling 2026-11-19: put the icons in alignment and arrange them three by three
     */
    @Test
    void hubHoldsTheNozzlesAndFlowThreeByThreeInAlignment() {
        SprayerWheel wheel = SprayerWheel.of(CanisterFluidContent.of(goo.resource(GooTypes.BLAZE), VOLUME),
                residualsOf(GooTypes.BLAZE));
        int columns = wheel.flows().size();

        for (int nozzle = 0; nozzle < wheel.nozzles().size(); nozzle++) {
            double[] at = wheel.hubOffsetOf(new SprayerWheel.RingPetal(SprayerWheel.Group.NOZZLE, nozzle));
            double[] first = wheel.hubOffsetOf(new SprayerWheel.RingPetal(SprayerWheel.Group.NOZZLE,
                    nozzle % columns));
            double[] flow = wheel.hubOffsetOf(new SprayerWheel.RingPetal(SprayerWheel.Group.FLOW, nozzle % columns));
            assertEquals(flow[0], at[0], 1e-9, "nozzle " + (nozzle + 1) + " in its flow's column");
            assertEquals(first[1] + (nozzle / columns), at[1], 1e-9, "nozzle " + (nozzle + 1) + " in its row");
            assertTrue(flow[1] > at[1] && wheel.dividerRow() > at[1] && wheel.dividerRow() < flow[1],
                    "the divider runs between nozzle " + (nozzle + 1) + " and the flow");
        }
        double[] middle = wheel.hubOffsetOf(new SprayerWheel.RingPetal(SprayerWheel.Group.FLOW, columns / 2));
        assertEquals(0, middle[0], 1e-9, "the grid centered across the hub");
    }

    /**
     * Letting go over a petal sets that one setting and keeps the other two.
     * operator ruling 2026-11-18: a petal or an icon sets that one setting
     */
    @Test
    void releasingOverAPetalSetsThatSettingAlone() {
        SprayerWheel wheel = SprayerWheel.of(CanisterFluidContent.of(goo.resource(GooTypes.BLAZE), VOLUME)
                .withVolume(goo.resource(GooTypes.ROCK), VOLUME), residualsOf(GooTypes.BLAZE, GooTypes.ROCK));
        SprayerSetting kept = new SprayerSetting(java.util.Optional.of(GooTypes.BLAZE), SprayerFlow.MEDIUM,
                SprayerNozzle.SPRAY);

        SprayerSetting fan = wheel.picked(kept, new SprayerWheel.RingPetal(SprayerWheel.Group.NOZZLE,
                wheel.nozzles().indexOf(SprayerNozzle.LINE)));
        SprayerSetting high = wheel.picked(kept, new SprayerWheel.RingPetal(SprayerWheel.Group.FLOW,
                wheel.flows().indexOf(SprayerFlow.HIGH)));
        SprayerSetting rock = wheel.picked(kept, new SprayerWheel.RingPetal(SprayerWheel.Group.GOO,
                wheel.types().indexOf(GooTypes.ROCK)));

        assertEquals(new SprayerSetting(kept.pickedType(), SprayerFlow.MEDIUM, SprayerNozzle.LINE), fan);
        assertEquals(new SprayerSetting(kept.pickedType(), SprayerFlow.HIGH, SprayerNozzle.SPRAY), high);
        assertEquals(new SprayerSetting(java.util.Optional.of(GooTypes.ROCK), SprayerFlow.MEDIUM,
                SprayerNozzle.SPRAY), rock);
    }

    /**
     * Under each goo type of the canister the wheel lists what the sprayer sprays, the residual first, and a type
     * offering a coned stream and no residual stands on the wheel.
     * decision sprayer-wheel-keeps-ability-petals-around-an-inner-wheel
     * decision if-it-sprays-the-sprayer-sprays-it
     */
    @Test
    void typesListTheirResidualThenTheirConedStreams() {
        CanisterFluidContent content = CanisterFluidContent.of(goo.resource(GooTypes.BLAZE), VOLUME * 3)
                .withVolume(goo.resource(GooTypes.JELLY), VOLUME * 2)
                .withVolume(goo.resource(GooTypes.HEX), VOLUME);
        Map<ResourceKey<GooTypeDefinition>, List<OfferedAbility>> offered = Map.of(
                GooTypes.BLAZE, learned("blaze_flames", "blaze_ignite", "blaze_molten", "blaze_kindle"),
                GooTypes.JELLY, learned("jelly_reserve", "jelly_heal", "jelly_gluttony", "jelly_nectar"),
                GooTypes.HEX, learned("hex_drain"));

        SprayerWheel wheel = SprayerWheel.of(content, offered::get);

        assertEquals(List.of(GooTypes.BLAZE, GooTypes.JELLY, GooTypes.HEX), wheel.types());
        assertEquals(List.of(List.of("blaze_molten", "blaze_flames"), List.of("jelly_nectar", "jelly_heal"),
                List.of("hex_drain")), wheel.abilities().stream().map(SprayerWheelTest::names).toList());
    }

    /**
     * Letting go over an ability petal sets its type and ability and keeps the flow and the nozzle; a nozzle or a
     * flow keeps the type and the ability.
     * decision sprayer-wheel-keeps-ability-petals-around-an-inner-wheel
     */
    @Test
    void abilityPetalSetsTypeAndAbilityAndTheHubKeepsThem() {
        SprayerWheel wheel = SprayerWheel.of(CanisterFluidContent.of(goo.resource(GooTypes.BLAZE), VOLUME),
                type -> learned("blaze_molten", "blaze_flames"));
        SprayerSetting kept = new SprayerSetting(Optional.of(GooTypes.BLAZE), Optional.of(id("blaze_molten")),
                SprayerFlow.HIGH, SprayerNozzle.JET);

        SprayerSetting flames = wheel.pickedAbility(kept, 0, 1);
        SprayerSetting line = wheel.picked(flames, new SprayerWheel.RingPetal(SprayerWheel.Group.NOZZLE,
                wheel.nozzles().indexOf(SprayerNozzle.LINE)));

        assertEquals(new SprayerSetting(Optional.of(GooTypes.BLAZE), Optional.of(id("blaze_flames")),
                SprayerFlow.HIGH, SprayerNozzle.JET), flames);
        assertEquals(new SprayerSetting(Optional.of(GooTypes.BLAZE), Optional.of(id("blaze_flames")),
                SprayerFlow.HIGH, SprayerNozzle.LINE), line);
    }

    /**
     * A locked ability's petal reads locked with the item it requires, and a pick over it changes nothing.
     * decision if-it-sprays-the-sprayer-sprays-it: each keeps its recipe lock on the sprayer as on the glove
     */
    @Test
    void lockedAbilityPetalRefusesThePick() {
        ClientAbility flames = ShippedClientAbilities.of("blaze_flames");
        OfferedAbility locked = new OfferedAbility(flames, flames.requires().stream()
                .map(item -> new OfferedAbility.RequiredItem(item, false)).toList());
        SprayerWheel wheel = SprayerWheel.of(CanisterFluidContent.of(goo.resource(GooTypes.BLAZE), VOLUME),
                type -> List.of(locked));
        SprayerSetting kept = new SprayerSetting(Optional.of(GooTypes.BLAZE), SprayerFlow.MEDIUM,
                SprayerNozzle.SPRAY);

        OfferedAbility petal = wheel.abilities().getFirst().getFirst();

        assertTrue(petal.locked(), "the Flames petal reads locked");
        assertEquals(flames.requires(), petal.required().stream().map(OfferedAbility.RequiredItem::item).toList());
        assertEquals(kept, wheel.pickedAbility(kept, 0, 0));
    }

    private static List<OfferedAbility> learned(String... names) {
        return Stream.of(names).map(ShippedClientAbilities::of).map(ability -> new OfferedAbility(ability,
                ability.requires().stream().map(item -> new OfferedAbility.RequiredItem(item, true)).toList()))
                .toList();
    }

    /**
     * Offers each named type its shipped residual, and every other type nothing.
     *
     * @param types the types offering their residual
     * @return what each type offers
     */
    @SafeVarargs
    private static Function<ResourceKey<GooTypeDefinition>, List<OfferedAbility>> residualsOf(
            ResourceKey<GooTypeDefinition>... types) {
        Set<ResourceKey<GooTypeDefinition>> offering = Set.of(types);
        return type -> offering.contains(type) ? learned(RESIDUALS.get(type)) : List.of();
    }

    private static List<String> names(List<OfferedAbility> petals) {
        return petals.stream().map(petal -> petal.ability().id().getPath()).toList();
    }

    private static Identifier id(String name) {
        return Identifier.fromNamespaceAndPath(Goo.MODID, name);
    }

    /** decision mister-draws-mist-and-lays-one-layer-on-bare-spots */
    @Test
    void wheelListsTheMister() {
        SprayerWheel wheel = SprayerWheel.of(CanisterFluidContent.of(goo.resource(GooTypes.WEIRD), VOLUME),
                residualsOf(GooTypes.WEIRD));

        assertTrue(wheel.nozzles().contains(SprayerNozzle.MIST), "the wheel lists " + wheel.nozzles());
    }

    /** decision spray-item-takes-different-nozzles-doing-different-things */
    @Test
    void wheelListsTheNozzles() {
        SprayerWheel wheel = SprayerWheel.of(CanisterFluidContent.of(goo.resource(GooTypes.WEIRD), VOLUME),
                residualsOf(GooTypes.WEIRD));

        assertTrue(wheel.nozzles().containsAll(List.of(SprayerNozzle.THIN, SprayerNozzle.JET,
                SprayerNozzle.WIDE, SprayerNozzle.LINE)), "the wheel lists " + wheel.nozzles());
    }
}
