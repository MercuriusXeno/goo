package com.mercuriusxeno.goo.block.alientech;

import net.minecraft.util.StringRepresentable;
import org.jspecify.annotations.NonNull;

/**
 * The levels an attenuator adds to or removes from the signal at its back, which its switch torch steps through,
 * doubling each step and back to the first.
 * decision redstone-device-sets-an-exact-signal-strength
 * decision attenuator-works-like-the-metronome
 */
public enum AttenuatorAmount implements StringRepresentable {
    ONE(1),
    TWO(2),
    FOUR(4),
    EIGHT(8);

    private final int levels;

    AttenuatorAmount(int levels) {
        this.levels = levels;
    }

    /**
     * The levels of signal this amount adds or removes.
     *
     * @return 1, 2, 4 or 8
     */
    public int levels() {
        return levels;
    }

    @Override
    public @NonNull String getSerializedName() {
        return Integer.toString(levels);
    }
}
