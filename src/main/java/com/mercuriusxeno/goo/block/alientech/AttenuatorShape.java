package com.mercuriusxeno.goo.block.alientech;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.VoxelShape;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The attenuator's shape as its model draws it: the plate, the switch torch at its amount's step and the button,
 * standing up in either mode, turned to the back the attenuator holds.
 * operator ruling 2026-11-28: the model is what a click hits
 * decision attenuator-works-like-the-metronome
 */
final class AttenuatorShape {

    /**
     * Where the switch torch's front face stands at each amount's step, in pixels along the model's z: two pixels
     * further toward the output each step, as the repeater's torch steps per delay, along the plate's engraved scale.
     * operator ruling 2026-12-05: the attenuator reads as a fader scale
     */
    private static final float[] TORCH_FRONT = {7f, 5f, 3f, 1f};
    private static final float BUTTON_TOP = 4f;
    private static final Map<Key, VoxelShape> SHAPES = new ConcurrentHashMap<>();

    private AttenuatorShape() {
    }

    /**
     * The attenuator's shape for a back and an amount.
     *
     * @param back   the side its input reads, its FACING
     * @param amount its amount
     * @return the shape
     */
    static VoxelShape of(Direction back, AttenuatorAmount amount) {
        return SHAPES.computeIfAbsent(new Key(back, amount),
                key -> PlateShape.of(back, TORCH_FRONT[amount.ordinal()], BUTTON_TOP));
    }

    /** What a cached shape is kept by. */
    private record Key(Direction back, AttenuatorAmount amount) {
    }
}
