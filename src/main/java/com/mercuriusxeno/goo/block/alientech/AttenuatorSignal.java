package com.mercuriusxeno.goo.block.alientech;

/**
 * The signal an attenuator outputs at its front.
 * decision redstone-device-sets-an-exact-signal-strength
 */
public final class AttenuatorSignal {

    /** The strongest redstone signal. */
    private static final int STRONGEST = 15;

    private AttenuatorSignal() {
    }

    /**
     * The signal out of an attenuator's front for the signal at its back.
     *
     * @param input       the signal at its back, 0 to 15
     * @param amount      the levels it adds or removes: 1, 2, 4 or 8
     * @param subtracting whether it removes them
     * @return the output, 0 to 15
     */
    public static int outputOf(int input, int amount, boolean subtracting) {
        return Math.clamp(subtracting ? input - amount : input + amount, 0, STRONGEST);
    }
}
