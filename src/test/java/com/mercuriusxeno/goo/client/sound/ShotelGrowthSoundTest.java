package com.mercuriusxeno.goo.client.sound;

import com.mercuriusxeno.goo.registry.GooSoundIds;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Blade's shotel grows to sampler pick D, creak and knock: the creaking's sway creaks alternate with bone block hits
 * across the hold, both rising, a stretch then a set, four times; they start with a Blade hold, stop where it ends
 * short of the charge and play out where it fills.
 * decision blade-shotel-grows-to-a-creak-and-knock
 */
class ShotelGrowthSoundTest {

    /** Blade's charge in ticks, osseous_blade.json's max_ticks. */
    private static final int BLADE_CHARGE_TICKS = 20;

    @Test
    void theHoldPlaysCreakAndKnockAsTheSamplerBuiltIt() {
        assertEquals(List.of(
                new ShotelGrowthSound.Cue(0, GooSoundIds.SHOTEL_GROWS_SWAYS.get(0), 0.9f, 0.5f),
                new ShotelGrowthSound.Cue(2, GooSoundIds.SHOTEL_GROWS_KNOCKS.get(0), 0.8f, 0.55f),
                new ShotelGrowthSound.Cue(5, GooSoundIds.SHOTEL_GROWS_SWAYS.get(1), 1.0f, 0.5f),
                new ShotelGrowthSound.Cue(7, GooSoundIds.SHOTEL_GROWS_KNOCKS.get(1), 1.0f, 0.55f),
                new ShotelGrowthSound.Cue(10, GooSoundIds.SHOTEL_GROWS_SWAYS.get(2), 1.1f, 0.5f),
                new ShotelGrowthSound.Cue(12, GooSoundIds.SHOTEL_GROWS_KNOCKS.get(2), 1.2f, 0.55f),
                new ShotelGrowthSound.Cue(15, GooSoundIds.SHOTEL_GROWS_SWAYS.get(3), 1.2f, 0.5f),
                new ShotelGrowthSound.Cue(17, GooSoundIds.SHOTEL_GROWS_KNOCKS.get(3), 1.4f, 0.55f)),
                ShotelGrowthSound.CUES);
    }

    @Test
    void eachHoldTickPlaysTheCuesOnIt() {
        assertEquals(List.of(ShotelGrowthSound.CUES.get(0)), ShotelGrowthSound.cuesOn(0));
        assertEquals(List.of(ShotelGrowthSound.CUES.get(7)), ShotelGrowthSound.cuesOn(17));
        assertEquals(List.of(), ShotelGrowthSound.cuesOn(1));
        assertEquals(List.of(), ShotelGrowthSound.cuesOn(20));
    }

    @Nested
    class TheHold {

        @Test
        void aBladeHoldFormingAShotelSoundsFromItsFirstTick() {
            assertTrue(ShotelGrowthSound.soundsThisHold(true, false));
        }

        // operator UAT 2026-11-29: the right click dismissing a standing shotel played the growing sound
        @Test
        void theRightClickDismissingAStandingShotelSoundsNothing() {
            assertFalse(ShotelGrowthSound.soundsThisHold(true, true));
        }

        @Test
        void anotherSelectionsHoldSoundsNothing() {
            assertFalse(ShotelGrowthSound.soundsThisHold(false, false));
        }

        @Test
        void aHoldLetGoShortOfTheChargeStopsIt() {
            assertFalse(ShotelGrowthSound.keepsPlaying(0, 10, BLADE_CHARGE_TICKS));
        }

        @Test
        void aHoldLetGoWholeLetsItPlayOut() {
            assertTrue(ShotelGrowthSound.keepsPlaying(0, BLADE_CHARGE_TICKS, BLADE_CHARGE_TICKS));
        }

        @Test
        void aBladeHoldKeepsItWhileHeld() {
            for (int heldTicks = 1; heldTicks <= 19; heldTicks++) {
                assertTrue(ShotelGrowthSound.keepsPlaying(heldTicks, heldTicks - 1, BLADE_CHARGE_TICKS));
            }
        }
    }
}
