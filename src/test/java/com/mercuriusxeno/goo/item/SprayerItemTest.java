package com.mercuriusxeno.goo.item;

import com.mercuriusxeno.goo.Goo;
import com.mercuriusxeno.goo.ability.AbilityDefinition;
import com.mercuriusxeno.goo.ability.AbilityJson;
import com.mercuriusxeno.goo.ability.AbilityRegistry;
import com.mercuriusxeno.goo.ability.HeldRoute;
import com.mercuriusxeno.goo.item.SprayerItem.CanisterClick;
import com.mercuriusxeno.goo.item.SprayerItem.ClickedStacks;
import com.mercuriusxeno.goo.type.GooTypeDefinition;
import com.mercuriusxeno.goo.type.GooTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What the sprayer and the cursor hold after an inventory click, read through the click seam
 * over stand-in stacks carrying a canister's goo and label, since the unit suite registers no item
 * (decisions sprayer-takes-gives-and-swaps-its-canister-by-clicks and
 * sprayer-holds-a-canister-sideways-like-a-caulk-gun).
 */
class SprayerItemTest {

    private static final int VOLUME = 300;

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
    void canisterClickedOntoAnEmptySprayerGoesIn() {
        CanisterFluidContent twoTypes = CanisterFluidContent.of(goo.resource(GooTypes.BLAZE), VOLUME)
                .withVolume(goo.resource(GooTypes.ROCK), VOLUME);
        StandInStack canister = StandInStack.canister(twoTypes, CanisterMetadata.EMPTY.withGooLabel(GooTypes.BLAZE));

        CanisterClick<StandInStack> click = SprayerItem.clickCanister(StandInStack.EMPTY, canister, false, KINDS);

        assertTrue(click.handled());
        assertEquals(twoTypes, click.fitted().content());
        assertEquals(canister.metadata(), click.fitted().metadata());
        assertSame(StandInStack.EMPTY, click.cursor());
    }

    @Test
    void rightClickTakesTheCanisterOut() {
        StandInStack fitted = StandInStack.canister(CanisterFluidContent.of(goo.resource(GooTypes.BLAZE), VOLUME),
                CanisterMetadata.EMPTY);

        CanisterClick<StandInStack> click = SprayerItem.clickCanister(fitted, StandInStack.EMPTY, true, KINDS);

        assertTrue(click.handled());
        assertEquals(fitted.content(), click.cursor().content());
        assertSame(StandInStack.EMPTY, click.fitted());
    }

    @Test
    void canisterClickedOntoALoadedSprayerSwaps() {
        StandInStack fitted = StandInStack.canister(CanisterFluidContent.of(goo.resource(GooTypes.BLAZE), VOLUME),
                CanisterMetadata.EMPTY);
        StandInStack clicked = StandInStack.canister(CanisterFluidContent.of(goo.resource(GooTypes.ROCK), VOLUME),
                CanisterMetadata.EMPTY);

        CanisterClick<StandInStack> click = SprayerItem.clickCanister(fitted, clicked, false, KINDS);

        assertTrue(click.handled());
        assertEquals(clicked.content(), click.fitted().content());
        assertEquals(fitted.content(), click.cursor().content());
    }

    @Test
    void vatClickedOntoTheSprayerStaysOnTheCursor() {
        StandInStack fitted = StandInStack.canister(CanisterFluidContent.of(goo.resource(GooTypes.BLAZE), VOLUME),
                CanisterMetadata.EMPTY);
        StandInStack vat = StandInStack.other();

        CanisterClick<StandInStack> click = SprayerItem.clickCanister(fitted, vat, false, KINDS);

        assertFalse(click.handled());
        assertSame(vat, click.cursor());
        assertSame(fitted, click.fitted());
    }

    /**
     * The canister's most held type that has a residual is the one sprayed, a larger type with none passed over.
     * decision spray-item-sprays-residuals-beside-the-glove
     */
    @Test
    void spraysTheDominantTypeThatHasAResidual() {
        CanisterFluidContent content = CanisterFluidContent.of(goo.resource(GooTypes.ROCK), VOLUME)
                .withVolume(goo.resource(GooTypes.WEIRD), VOLUME + 1)
                .withVolume(goo.resource(GooTypes.BLAZE), VOLUME * 2)
                .withVolume(goo.resource(GooTypes.CRYSTAL), VOLUME - 1);
        Map<ResourceKey<GooTypeDefinition>, String> residuals = Map.of(
                GooTypes.ROCK, "rock residual", GooTypes.WEIRD, "weird residual", GooTypes.CRYSTAL, "crystal residual");

        assertEquals(Optional.of("weird residual"),
                SprayerItem.sprayedResidual(content, type -> Optional.ofNullable(residuals.get(type))));
    }

    @Test
    void sprayerWithNoSprayableGooSpraysNothing() {
        Function<ResourceKey<GooTypeDefinition>, Optional<String>> onlyWeird =
                type -> GooTypes.WEIRD.equals(type) ? Optional.of("weird residual") : Optional.empty();

        assertEquals(Optional.empty(), SprayerItem.sprayedResidual(CanisterFluidContent.EMPTY, onlyWeird),
                "no canister, or an empty one, reads as empty content");
        assertEquals(Optional.empty(), SprayerItem.sprayedResidual(
                CanisterFluidContent.of(goo.resource(GooTypes.BLAZE), VOLUME), onlyWeird));
    }

    /**
     * Over the shipped abilities, the sprayer sprays a residual and every channeled coned stream, and a setting
     * picking Reserve, a channeled stream reaching nothing, sprays jelly's residual instead.
     * decision if-it-sprays-the-sprayer-sprays-it
     */
    @Nested
    class SprayableRule {

        private static final List<String> CONED_STREAMS = List.of("blaze_flames", "frost_cold", "typhoon_gust",
                "rock_petrify", "zombie_decay", "sculk_mycosis", "jelly_heal", "hex_drain", "leaf_growth",
                "pulse_tick", "rock_bore", "void_vacuum");

        private final AbilityRegistry shipped = new AbilityRegistry(AbilityJson.files().stream()
                .collect(Collectors.toMap(file -> AbilityJson.idOf(file.getFileName().toString()),
                        AbilityJson::decode)));

        @Test
        void spraysAResidualAndEveryChanneledConedStream() {
            List<String> refused = Stream.concat(Stream.of("blaze_molten"), CONED_STREAMS.stream())
                    .filter(name -> !sprays(ability(name))).toList();

            assertEquals(List.of(), refused);
        }

        @Test
        void settingPickingReserveSpraysTheTypesResidual() {
            CanisterFluidContent jelly = CanisterFluidContent.of(goo.resource(GooTypes.JELLY), VOLUME);
            SprayerSetting reserve = new SprayerSetting(Optional.of(GooTypes.JELLY),
                    Optional.of(Identifier.fromNamespaceAndPath(Goo.MODID, "jelly_reserve")), SprayerFlow.MEDIUM,
                    SprayerNozzle.SPRAY);

            assertEquals(shipped.residualAbilityFor(GooTypes.JELLY),
                    SprayerItem.sprayedAbility(jelly, reserve, shipped));
        }

        private AbilityDefinition ability(String name) {
            return shipped.getAbility(Identifier.fromNamespaceAndPath(Goo.MODID, name));
        }

        private static boolean sprays(AbilityDefinition ability) {
            return HeldRoute.sprays(ability.delivery(), ability.badge());
        }
    }

    private static final ClickedStacks<StandInStack> KINDS = new ClickedStacks<>() {
        @Override
        public boolean isEmpty(StandInStack stack) {
            return stack == StandInStack.EMPTY;
        }

        @Override
        public boolean isCanister(StandInStack stack) {
            return stack.isCanister();
        }

        @Override
        public StandInStack empty() {
            return StandInStack.EMPTY;
        }
    };

    /**
     * A stack the click seam reads: a canister with its goo and label, another item, or nothing.
     *
     * @param isCanister whether the stack is a canister
     * @param content    the canister's goo
     * @param metadata   the canister's label and gaskets
     */
    private record StandInStack(boolean isCanister, CanisterFluidContent content, CanisterMetadata metadata) {
        static final StandInStack EMPTY = new StandInStack(false, CanisterFluidContent.EMPTY, CanisterMetadata.EMPTY);

        static StandInStack canister(CanisterFluidContent content, CanisterMetadata metadata) {
            return new StandInStack(true, content, metadata);
        }

        static StandInStack other() {
            return new StandInStack(false, CanisterFluidContent.EMPTY, CanisterMetadata.EMPTY);
        }
    }
}
