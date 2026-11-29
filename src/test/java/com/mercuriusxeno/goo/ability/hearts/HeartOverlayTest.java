package com.mercuriusxeno.goo.ability.hearts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.OptionalInt;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** The overlay's rules in half hearts: laying shields, draining and burning hits, quenching, regrowing and expiring, for Kindle and Barkskin (decisions overlay-hearts-are-an-elemental-overshield, aggravated-damage-is-a-per-heart-rule, kindle-ember-hearts-ash-and-retaliate, barkskin-bark-hearts-thorn-and-burn). */
class HeartOverlayTest {

    private static final long NOW = 1_000L;
    private static final int DURATION = 1_200;
    private static final float FULL_HEALTH = 20f;
    private static final float DELTA = 1e-6f;

    /** A whole bar of the kind, every present heart fully shielded, as the crawl leaves it. */
    private static HeartOverlay laid(HeartKind kind, float health) {
        int filled = HeartOverlay.filledSlots(health);
        return new HeartOverlay(kind, Collections.nCopies(filled, HeartOverlay.FULL_SHIELD), NOW + DURATION,
                NOW + kind.regrowInterval(filled * HeartOverlay.FULL_SHIELD), NOW);
    }

    /** Ticks an overlay once a game tick from now through the last tick, at a steady health. */
    private static HeartOverlay tickedThrough(HeartOverlay start, float health, long last) {
        HeartOverlay overlay = start;
        for (long tick = NOW; tick <= last; tick++) {
            overlay = overlay.tick(health, false, tick);
        }
        return overlay;
    }

    private static HeartOverlay kindled(float health) {
        return laid(HeartKind.KINDLE, health);
    }

    private static HeartOverlay barked(float health) {
        return laid(HeartKind.BARKSKIN, health);
    }

    /** A Kindle overlay over ten slots with the given halves of ember, leftmost first. */
    private static HeartOverlay kindledWithHalves(int halves, long regrowAt) {
        List<Integer> shields = new ArrayList<>(Collections.nCopies(10, 0));
        for (int slot = 0; halves > 0; slot++) {
            int here = Math.min(HeartOverlay.FULL_SHIELD, halves);
            shields.set(slot, here);
            halves -= here;
        }
        return new HeartOverlay(HeartKind.KINDLE, shields, NOW + DURATION, regrowAt, NOW);
    }

    @Nested
    class Apply {

        @Test
        void kindleAshesEveryHeartAndEmbersOne() {
            // heart-effects-crawl-while-held
            HeartOverlay overlay = HeartOverlay.NONE.hold(HeartKind.KINDLE, FULL_HEALTH, FULL_HEALTH, HeartOverlay.WHOLE_HIT, NOW);
            List<Integer> ashBehindOne = new ArrayList<>(Collections.nCopies(10, 0));
            ashBehindOne.set(0, HeartOverlay.FULL_SHIELD);
            assertEquals(ashBehindOne, overlay.shields());
            assertEquals(HeartOverlay.NEVER_EXPIRES, overlay.expiresAt());
        }

        @Test
        void missingHeartStaysMissing() {
            HeartOverlay overlay = HeartOverlay.NONE.hold(HeartKind.KINDLE, 13f, 13f, HeartOverlay.WHOLE_HIT, NOW);
            assertEquals(7, overlay.shields().size());
            assertEquals(0, overlay.shieldAt(7));
        }

        @Test
        void sameKindHeldAgainLeavesItUnchanged() {
            HeartOverlay held = HeartOverlay.NONE.hold(HeartKind.KINDLE, FULL_HEALTH, FULL_HEALTH,
                    HeartOverlay.WHOLE_HIT, NOW).drain(1f, NOW).overlay();
            assertSame(held, held.hold(HeartKind.KINDLE, FULL_HEALTH, FULL_HEALTH, HeartOverlay.WHOLE_HIT, NOW + 1));
        }

        @Test
        void anotherKindReplacesTheStandingOverlayFromOneHeart() {
            HeartOverlay spent = kindled(FULL_HEALTH).drain(5f, NOW).overlay()
                    .burn(1f, FULL_HEALTH, NOW + 1).overlay();
            HeartOverlay barked = spent.hold(HeartKind.BARKSKIN, 18f, 18f, HeartOverlay.WHOLE_HIT, NOW + 2);
            assertEquals(HeartKind.BARKSKIN, barked.kind());
            List<Integer> oneBark = new ArrayList<>(Collections.nCopies(9, 0));
            oneBark.set(0, HeartOverlay.FULL_SHIELD);
            assertEquals(oneBark, barked.shields());
            assertEquals(HeartOverlay.NEVER_EXPIRES, barked.expiresAt());
            assertEquals(NOW + 2, barked.fireReadyAt());
        }

        // undying-spends-dire-to-survive-a-killing-blow: Undying's overlay marks the bar and shields nothing
        @Test
        void undyingLaysNoShieldAndGrowsNone() {
            HeartOverlay undying = HeartOverlay.NONE.hold(HeartKind.UNDYING, 10f, FULL_HEALTH,
                    HeartOverlay.WHOLE_HIT, NOW);
            assertTrue(undying.stands());
            assertEquals(0, tickedThrough(undying, 10f, NOW + DURATION).shieldHalves());
        }

        @Test
        void undyingPassesEveryHitWhole() {
            HeartOverlay undying = HeartOverlay.NONE.hold(HeartKind.UNDYING, 10f, FULL_HEALTH,
                    HeartOverlay.WHOLE_HIT, NOW);
            assertEquals(3f, undying.drain(3f, NOW).remainder(), DELTA);
        }
    }

    @Nested
    class Drain {

        @Test
        void halfAHeartOfDamageStripsHalfAShield() {
            HeartOverlay.Drained drained = kindled(FULL_HEALTH).drain(1f, NOW);
            assertEquals(0f, drained.remainder(), DELTA);
            assertEquals(1, drained.overlay().shieldAt(9));
            assertEquals(2, drained.overlay().shieldAt(8));
        }

        @Test
        void aBiggerHitStripsHalvesRightmostFirst() {
            HeartOverlay.Drained drained = kindled(FULL_HEALTH).drain(3f, NOW);
            assertEquals(0f, drained.remainder(), DELTA);
            assertEquals(0, drained.overlay().shieldAt(9));
            assertEquals(1, drained.overlay().shieldAt(8));
        }

        @Test
        void hitPastEveryShieldCostsAshDouble() {
            HeartOverlay.Drained drained = kindledWithHalves(1, NOW).drain(3f, NOW);
            assertEquals(4f, drained.remainder(), DELTA);
            assertEquals(0, drained.overlay().shieldHalves());
        }

        @Test
        void noOverlayPassesTheHitWhole() {
            assertEquals(5f, HeartOverlay.NONE.drain(5f, NOW).remainder(), DELTA);
        }

        @Test
        void strippedShieldRestartsTheRegrowClock() {
            HeartOverlay drained = kindled(FULL_HEALTH).drain(1f, NOW + 5).overlay();
            assertEquals(NOW + 5 + HeartKind.KINDLE.regrowInterval(19), drained.regrowAt());
        }
    }

    /**
     * Osseous Chitin: hearts plated in bone over present hearts that take every
     * hit, fire, blast and armor-piercing alike, at a heart's worth before
     * real health, with no weakness (decisions scales-crystal-hearts-diamond-blue-overlay and
     * chitin-is-scales-moved-from-crystal).
     */
    @Nested
    class Chitin {

        private HeartOverlay chitin() {
            return HeartOverlay.NONE.hold(HeartKind.CHITIN, FULL_HEALTH, FULL_HEALTH, HeartOverlay.WHOLE_HIT, NOW);
        }

        private DamageSource source(TagKey<DamageType> tag) {
            DamageSource source = mock(DamageSource.class);
            if (tag != null) {
                when(source.is(tag)).thenReturn(true);
            }
            return source;
        }

        @Test
        void chitinLaysOverPresentHearts() {
            assertTrue(chitin().stands());
            assertFalse(HeartKind.CHITIN.fillsMissing());
        }

        @Test
        void everyHitTakesChitinAtAHeartsWorthBeforeHealth() {
            HeartOverlay laid = chitin();
            List<TagKey<DamageType>> kinds = new ArrayList<>(List.of(DamageTypeTags.IS_FIRE,
                    DamageTypeTags.IS_EXPLOSION, DamageTypeTags.BYPASSES_ARMOR));
            kinds.add(null);
            for (TagKey<DamageType> kind : kinds) {
                HeartOverlay.Drained drained = HeartOverlayEvents.strikeAt(laid, source(kind), 1f, FULL_HEALTH, NOW);
                assertEquals(0f, drained.remainder(), DELTA);
                assertEquals(laid.shieldHalves() - 1, drained.overlay().shieldHalves());
            }
        }

        @Test
        void aHitPastTheChitinLandsOnHealthUnscaled() {
            HeartOverlay laid = chitin();
            float past = laid.shieldHalves() + 3f;
            HeartOverlay.Drained drained = HeartOverlayEvents.strikeAt(laid, source(null), past, FULL_HEALTH, NOW);
            assertEquals(3f, drained.remainder(), DELTA);
        }
    }

    @Nested
    class Tick {

        @Test
        void overlayEndsAtExpiry() {
            assertSame(HeartOverlay.NONE, kindled(FULL_HEALTH).tick(FULL_HEALTH, false, NOW + DURATION));
        }

        @Test
        void waterTurnsEveryEmberToAsh() {
            HeartOverlay quenched = kindled(FULL_HEALTH).tick(FULL_HEALTH, true, NOW + 1);
            assertEquals(0, quenched.shieldHalves());
            assertEquals(NOW + 1 + HeartKind.KINDLE.regrowInterval(0), quenched.regrowAt());
        }

        @Test
        void ashWaitsForItsInterval() {
            HeartOverlay ash = kindledWithHalves(0, NOW + 1);
            assertSame(ash, ash.tick(FULL_HEALTH, false, NOW));
        }

        @Test
        void leftmostShortHeartRegrowsAHalfWhenItsIntervalPasses() {
            HeartOverlay regrown = kindledWithHalves(3, NOW).tick(FULL_HEALTH, false, NOW);
            assertEquals(2, regrown.shieldAt(1));
            assertEquals(0, regrown.shieldAt(2));
            assertEquals(NOW + HeartKind.KINDLE.regrowInterval(4), regrown.regrowAt());
        }

        @Test
        void noRegrowWhileWet() {
            HeartOverlay ash = kindledWithHalves(0, NOW);
            assertSame(ash, ash.tick(FULL_HEALTH, true, NOW));
        }

        @Test
        void regrowthReachesOnlyRealHearts() {
            assertEquals(1, kindledWithHalves(0, NOW).tick(0.5f, false, NOW).shieldAt(0));
            HeartOverlay full = kindledWithHalves(2, NOW);
            assertSame(full, full.tick(1f, false, NOW));
        }
    }

    @Nested
    class Burn {

        @Test
        void fireRelightsEveryHeartLeftForOneHeart() {
            HeartOverlay.Drained burned = kindledWithHalves(4, NOW).burn(1f, FULL_HEALTH, NOW);
            assertEquals(2f, burned.remainder(), DELTA);
            assertEquals(18, burned.overlay().shieldHalves());
            assertEquals(0, burned.overlay().shieldAt(9));
            assertEquals(NOW + HeartOverlay.FIRE_RELIGHT_COOLDOWN, burned.overlay().fireReadyAt());
        }

        @Test
        void fireInsideItsCooldownIsAnOrdinaryHit() {
            HeartOverlay relit = kindledWithHalves(4, NOW).burn(1f, FULL_HEALTH, NOW).overlay();
            HeartOverlay stripped = relit.drain(1f, NOW).overlay();
            HeartOverlay.Drained cooling = stripped.burn(1f, 18f, NOW + HeartOverlay.FIRE_RELIGHT_COOLDOWN - 1);
            assertEquals(0f, cooling.remainder(), DELTA);
            assertEquals(16, cooling.overlay().shieldHalves());
            HeartOverlay.Drained ready = stripped.burn(1f, 18f, NOW + HeartOverlay.FIRE_RELIGHT_COOLDOWN);
            assertEquals(16, ready.overlay().shieldHalves());
            assertEquals(2f, ready.remainder(), DELTA);
        }

        @Test
        void fireOnAnAllEmberBarIsAnOrdinaryHit() {
            HeartOverlay.Drained burned = kindled(FULL_HEALTH).burn(1f, FULL_HEALTH, NOW);
            assertEquals(19, burned.overlay().shieldHalves());
            assertEquals(NOW, burned.overlay().fireReadyAt());
        }

        @Test
        void allShieldedMeansNoRealHeartShortOfAFullShield() {
            assertTrue(kindledWithHalves(6, NOW).allShielded(6f));
            assertFalse(kindledWithHalves(5, NOW).allShielded(6f));
            assertFalse(kindledWithHalves(6, NOW).allShielded(7f));
        }
    }

    @Nested
    class HealInFire {

        @Test
        void regainedHeartsComeBackWholeEmber() {
            HeartOverlay lit = kindledWithHalves(4, NOW).healInFire(10f, 14f);
            assertEquals(2, lit.shieldAt(5));
            assertEquals(2, lit.shieldAt(6));
            assertEquals(0, lit.shieldAt(4));
        }

        @Test
        void healWithinAHeartLightsNothing() {
            HeartOverlay overlay = kindledWithHalves(4, NOW);
            assertSame(overlay, overlay.healInFire(9f, 10f));
        }
    }

    @Nested
    class Barkskin {

        @Test
        void ordinaryHitStripsBarkAndSparesHealth() {
            HeartOverlay.Drained drained = barked(FULL_HEALTH).drain(1f, NOW);
            assertEquals(0f, drained.remainder(), DELTA);
            assertEquals(19, drained.overlay().shieldHalves());
        }

        @Test
        void hitPastEveryBarkCostsSingleAndLeavesBarkskinStanding() {
            // heart-effects-crawl-while-held: a held effect stays open with no bark, its crawl regrowing it
            HeartOverlay.Drained drained = barked(4f).drain(6f, NOW);
            assertEquals(2f, drained.remainder(), DELTA);
            assertTrue(drained.overlay().stands());
            assertEquals(0, drained.overlay().shieldHalves());
        }

        @Test
        void aggravatedHitTakesItsWholeAmountAndBurnsItTwiceInHalves() {
            HeartOverlay.Drained drained = barked(FULL_HEALTH).aggravate(4f, NOW);
            assertEquals(4f, drained.remainder(), DELTA);
            assertEquals(12, drained.overlay().shieldHalves());
            assertEquals(2, drained.overlay().shieldAt(5));
            assertEquals(0, drained.overlay().shieldAt(6));
        }

        @Test
        void halfAHeartOfFireBurnsAWholeBark() {
            assertEquals(18, barked(FULL_HEALTH).aggravate(1f, NOW).overlay().shieldHalves());
        }

        @Test
        void tenFireAtAFullBarLeavesNoBarkAndBarkskinRegrowing() {
            HeartOverlay.Drained drained = barked(FULL_HEALTH).aggravate(10f, NOW);
            assertEquals(10f, drained.remainder(), DELTA);
            assertEquals(0, drained.overlay().shieldHalves());
            assertEquals(0, drained.overlay().nextRegrowSlot(10f).orElseThrow());
        }

        @Test
        void barkRegrowsAHalfEveryTwoAndAHalfSeconds() {
            HeartOverlay stripped = barked(FULL_HEALTH).drain(2f, NOW).overlay();
            assertEquals(NOW + 50L, stripped.regrowAt());
            assertSame(stripped, stripped.tick(FULL_HEALTH, false, NOW + 49L));
            assertEquals(19, stripped.tick(FULL_HEALTH, false, NOW + 50L).shieldHalves());
        }

        /** Growth's hold runs the bark's regrow clock ahead (decision growth-breeze-ticks-plants). */
        @Test
        void growthRunsTheRegrowClockAheadByTheTicksItHastens() {
            HeartOverlay stripped = barked(FULL_HEALTH).drain(2f, NOW).overlay();
            assertEquals(stripped.regrowAt() - 2, stripped.hastened(2).regrowAt());
        }

        @Test
        void barkskinStartsWithOneBarkHeartAndBarksTheNextAfterItsInterval() {
            // heart-effects-crawl-while-held
            HeartOverlay overlay = HeartOverlay.NONE.hold(HeartKind.BARKSKIN, FULL_HEALTH, FULL_HEALTH, HeartOverlay.WHOLE_HIT, NOW);
            assertEquals(HeartOverlay.FULL_SHIELD, overlay.shieldAt(0));
            assertEquals(HeartOverlay.FULL_SHIELD, overlay.shieldHalves());
            assertEquals(NOW + HeartKind.BARKSKIN.regrowInterval(HeartOverlay.FULL_SHIELD), overlay.regrowAt());
        }

        @Test
        void waterLeavesBarkStanding() {
            HeartOverlay stripped = barked(FULL_HEALTH).drain(1f, NOW).overlay();
            assertSame(stripped, stripped.tick(FULL_HEALTH, true, NOW + 1L));
        }
    }

    @Nested
    class RegrowInterval {

        @Test
        void kindleTakesASecondAHalfFromNoEmber() {
            assertEquals(20L, HeartKind.KINDLE.regrowInterval(0));
        }

        @Test
        void eachEmberHeartAddsAQuarterSecondAHalf() {
            assertEquals(25L, HeartKind.KINDLE.regrowInterval(2));
            assertEquals(65L, HeartKind.KINDLE.regrowInterval(18));
        }

        @Test
        void barkTakesTwoAndAHalfSecondsAHalf() {
            assertEquals(50L, HeartKind.BARKSKIN.regrowInterval(7));
        }
    }

    /**
     * Stoneskin: stone over the missing hearts, a physical hit reduced by the
     * durative's multiplier, a stone heart worth half a heart against explosions
     * and pickaxes, no regrowth, and healing held while stone stands
     * (decision stoneskin-stone-hearts-block-regeneration).
     */
    @Nested
    class Stoneskin {

        private static final float HALF_HEALTH = 10f;
        private static final float DAMAGE_TAKEN = 0.5f;
        private static final int MISSING_HALVES = 10;

        private static final float SIX_HEALTH = 6f;
        /** The first slot six health leaves missing. */
        private static final int FIRST_MISSING_AT_SIX = 3;

        /** Stone over every missing heart, as the crawl leaves it. */
        private HeartOverlay stoned() {
            List<Integer> stone = new ArrayList<>(Collections.nCopies(5, 0));
            stone.addAll(Collections.nCopies(5, HeartOverlay.FULL_SHIELD));
            return new HeartOverlay(HeartKind.STONESKIN, stone, NOW + DURATION,
                    NOW + HeartKind.STONESKIN.regrowInterval(MISSING_HALVES), NOW, DAMAGE_TAKEN);
        }

        private HeartOverlay freshAtSix() {
            return HeartOverlay.NONE.hold(HeartKind.STONESKIN, SIX_HEALTH, FULL_HEALTH, DAMAGE_TAKEN, NOW);
        }

        /** Stone over every slot from the given one to the bar's end, its next half due now. */
        private HeartOverlay stonedFrom(int firstStoned) {
            List<Integer> stone = new ArrayList<>(Collections.nCopies(firstStoned, 0));
            stone.addAll(Collections.nCopies(10 - firstStoned, HeartOverlay.FULL_SHIELD));
            return new HeartOverlay(HeartKind.STONESKIN, stone, NOW + DURATION, NOW, NOW, DAMAGE_TAKEN);
        }

        @Test
        void stoneStartsOnTheLeftmostMissingHeart() {
            // heart-effects-crawl-while-held
            HeartOverlay overlay = freshAtSix();
            assertEquals(10, overlay.shields().size());
            assertEquals(HeartOverlay.FULL_SHIELD, overlay.shieldHalves());
            assertEquals(HeartOverlay.FULL_SHIELD, overlay.shieldAt(FIRST_MISSING_AT_SIX));
            assertTrue(overlay.blocksHealing());
        }

        @Test
        void stoneFillsTheEmptyHalfOfAHalfHeartFirst() {
            // heart-effects-crawl-while-held: five health leaves heart three half full
            HeartOverlay overlay = HeartOverlay.NONE.hold(HeartKind.STONESKIN, 5f, FULL_HEALTH, DAMAGE_TAKEN, NOW);
            assertEquals(1, overlay.shieldAt(2));
            assertEquals(1, overlay.shieldHalves());
            assertEquals(1, overlay.tick(5f, false, overlay.regrowAt()).shieldAt(3));
        }

        @Test
        void aHalfHeartWoundIsStonedByHalf() {
            HeartOverlay wounded = stonedFrom(FIRST_MISSING_AT_SIX).tick(5f, false, NOW);
            assertEquals(1, wounded.shieldAt(FIRST_MISSING_AT_SIX - 1));
            assertEquals(15, wounded.shieldHalves());
        }

        @Test
        void stoneCrawlsIntoTheNextMissingHeart() {
            HeartOverlay overlay = freshAtSix();
            HeartOverlay crept = overlay.tick(SIX_HEALTH, false, overlay.regrowAt());
            assertEquals(1, crept.shieldAt(FIRST_MISSING_AT_SIX + 1));
            assertTrue(crept.blocksHealing());
        }

        @Test
        void aWoundOpenedLaterIsTheCrawlsNextSlot() {
            assertEquals(OptionalInt.of(FIRST_MISSING_AT_SIX - 1), stonedFrom(FIRST_MISSING_AT_SIX).nextRegrowSlot(4f));
        }

        @Test
        void stoneOverEveryMissingHeartAnswersTheSameOverlay() {
            HeartOverlay whole = stoned();
            assertSame(whole, whole.tick(HALF_HEALTH, false, whole.regrowAt()));
        }

        @Test
        void physicalHitStripsTheReducedShare() {
            HeartOverlay.Drained drained = stoned().drainScaled(4f, DAMAGE_TAKEN, NOW);
            assertEquals(MISSING_HALVES - 2, drained.overlay().shieldHalves());
            assertEquals(0f, drained.remainder(), DELTA);
        }

        @Test
        void physicalHitPastTheStoneReachesHealthAtItsOwnScaleAndStoneskinStands() {
            HeartOverlay.Drained drained = stoned().drainScaled(30f, DAMAGE_TAKEN, NOW);
            assertTrue(drained.overlay().stands());
            assertEquals(0, drained.overlay().shieldHalves());
            assertEquals(10f, drained.remainder(), DELTA);
        }

        @Test
        void explosionFindsAStoneHeartWorthHalfAHeart() {
            HeartOverlay.Drained drained = stoned().drainScaled(2f, HeartOverlayEvents.STONE_BRITTLE_SHARE, NOW);
            assertEquals(MISSING_HALVES - 4, drained.overlay().shieldHalves());
            assertEquals(0f, drained.remainder(), DELTA);
        }

        @Test
        void brokenStoneCrawlsBack() {
            HeartOverlay chipped = stoned().drainScaled(4f, DAMAGE_TAKEN, NOW).overlay();
            assertEquals(9, chipped.nextRegrowSlot(HALF_HEALTH).orElseThrow());
        }

        @Test
        void healingIsHeldWhileStoneskinStandsEvenWithItsStoneBroken() {
            assertTrue(stoned().blocksHealing());
            assertTrue(stoned().drainScaled(30f, DAMAGE_TAKEN, NOW).overlay().blocksHealing());
            assertFalse(barked(FULL_HEALTH).blocksHealing());
        }
    }

    /**
     * Undead: nether over the leftmost missing heart first, crawling into each
     * further missing heart fast, taking hits before real health, and leaving
     * healing to vanilla (decision undead-nether-hearts-burn-in-sunlight).
     */
    @Nested
    class Undead {

        private static final float SIX_HEALTH = 6f;
        /** The first slot six health leaves missing. */
        private static final int FIRST_MISSING_AT_SIX = 3;

        private HeartOverlay heldAtSix() {
            return HeartOverlay.NONE.hold(HeartKind.UNDEAD, SIX_HEALTH, FULL_HEALTH, HeartOverlay.WHOLE_HIT, NOW);
        }

        @Test
        void netherStartsOnTheLeftmostMissingHeart() {
            HeartOverlay overlay = heldAtSix();
            assertEquals(HeartOverlay.FULL_SHIELD, overlay.shieldHalves());
            assertEquals(HeartOverlay.FULL_SHIELD, overlay.shieldAt(FIRST_MISSING_AT_SIX));
            assertFalse(overlay.blocksHealing());
        }

        @Test
        void netherRegrowsFasterThanStone() {
            assertTrue(HeartKind.UNDEAD.regrowInterval(0) < HeartKind.STONESKIN.regrowInterval(0));
        }

        @Test
        void aHitStripsNetherBeforeRealHealth() {
            HeartOverlay.Drained drained = heldAtSix().drain(2f, NOW);
            assertEquals(0, drained.overlay().shieldHalves());
            assertEquals(0f, drained.remainder(), DELTA);
            assertTrue(drained.overlay().stands());
        }
    }
}
