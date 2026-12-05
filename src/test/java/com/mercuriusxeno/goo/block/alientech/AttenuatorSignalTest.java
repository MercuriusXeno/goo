package com.mercuriusxeno.goo.block.alientech;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The attenuator's front outputs the signal at its back plus its amount while adding and minus it while subtracting,
 * held to 0 to 15, swept over every input, amount and mode.
 * decision redstone-device-sets-an-exact-signal-strength
 */
class AttenuatorSignalTest {

    private static final int STRONGEST = 15;

    @Test
    void everyInputAmountAndModeOutputsTheHeldSumOrDifference() {
        for (AttenuatorAmount amount : AttenuatorAmount.values()) {
            for (int input = 0; input <= STRONGEST; input++) {
                int levels = amount.levels();
                assertEquals(Math.min(STRONGEST, input + levels), AttenuatorSignal.outputOf(input, levels, false),
                        input + " adding " + levels);
                assertEquals(Math.max(0, input - levels), AttenuatorSignal.outputOf(input, levels, true),
                        input + " subtracting " + levels);
            }
        }
    }

    @Test
    void withNothingAtItsBackAnAddingAttenuatorOutputsItsAmountAndASubtractingOneOutputsNothing() {
        assertEquals(8, AttenuatorSignal.outputOf(0, 8, false));
        assertEquals(0, AttenuatorSignal.outputOf(0, 8, true));
    }

    @Test
    void twoAddingEightsChainedOutputFifteen() {
        assertEquals(STRONGEST, AttenuatorSignal.outputOf(AttenuatorSignal.outputOf(0, 8, false), 8, false));
    }
}
