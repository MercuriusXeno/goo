package com.mercuriusxeno.goo.client.sound;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Blade's shotel grows to a swept bone over a creak: the bone layer's pitch sweeps from 0.5 to 0.8 across the
 * 20-tick hold under a creak at a fixed pitch, both starting on a Blade hold's first tick, stopping where the hold
 * ends short of the charge and playing out where it fills.
 * decision blade-shotel-grows-to-a-swept-bone-over-a-creak
 */
class ShotelGrowthSoundTest {

    private static final float DELTA = 1e-6f;
    /** Blade's charge in ticks, osseous_blade.json's max_ticks. */
    private static final int BLADE_CHARGE_TICKS = 20;

    @Nested
    class TheBoneLayer {

        @Test
        void itsPitchSweepsFromHalfToEightTenthsAcrossTheHold() {
            assertEquals(0.5f, ShotelGrowthSound.bonePitchAt(0), DELTA);
            assertEquals(0.5f + 0.3f / 19, ShotelGrowthSound.bonePitchAt(1), DELTA);
            assertEquals(0.5f + 3f / 19, ShotelGrowthSound.bonePitchAt(10), DELTA);
            assertEquals(0.8f, ShotelGrowthSound.bonePitchAt(19), DELTA);
            assertEquals(0.8f, ShotelGrowthSound.bonePitchAt(25), DELTA, "the pitch should hold past the sweep");
        }

        @Test
        void itPlaysAtEightTenthsVolume() {
            assertEquals(0.8f, ShotelGrowthSound.BONE_VOLUME, DELTA);
        }
    }

    @Test
    void theCreakLayerHoldsItsPitchAndVolumeThroughTheHold() {
        for (int k : new int[] {0, 10, 19}) {
            assertEquals(1.1f, ShotelGrowthSound.creakPitchAt(k), DELTA, "the creak's pitch at tick " + k);
        }
        assertEquals(0.4f, ShotelGrowthSound.CREAK_VOLUME, DELTA);
    }

    @Nested
    class TheHold {

        @Test
        void aBladeHoldStartsTheSoundOnItsFirstHeldTick() {
            assertTrue(ShotelGrowthSound.startsOn(true, 1));
            assertFalse(ShotelGrowthSound.startsOn(true, 2), "a hold under way should start no second sound");
        }

        @Test
        void anotherSelectionsHoldNeverStartsIt() {
            for (int heldTicks = 0; heldTicks <= BLADE_CHARGE_TICKS; heldTicks++) {
                assertFalse(ShotelGrowthSound.startsOn(false, heldTicks));
            }
        }

        @Test
        void aBladeHoldKeepsItThroughItsLastTickBeforeTheLatch() {
            for (int heldTicks = 1; heldTicks <= 19; heldTicks++) {
                assertTrue(ShotelGrowthSound.keepsPlaying(heldTicks, heldTicks - 1, BLADE_CHARGE_TICKS),
                        "held tick " + heldTicks);
            }
        }

        @Test
        void aHoldLetGoShortOfTheChargeStopsIt() {
            assertFalse(ShotelGrowthSound.keepsPlaying(0, 10, BLADE_CHARGE_TICKS));
        }

        @Test
        void aHoldLetGoWholeLetsItPlayOut() {
            assertTrue(ShotelGrowthSound.keepsPlaying(0, BLADE_CHARGE_TICKS, BLADE_CHARGE_TICKS));
        }
    }
}
