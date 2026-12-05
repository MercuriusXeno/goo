package com.mercuriusxeno.goo.block.alientech;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.VoxelShape;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The metronome's shape as its model draws it: the plate, the switch torch at its cadence's step and the button, up
 * or pressed, turned to the back the metronome holds.
 * operator ruling 2026-11-28: the model is what a click hits
 */
final class MetronomeShape {

    /** Where the switch torch's front face stands at each cadence step, in pixels along the model's z. */
    private static final float[] TORCH_FRONT = {6f, 5f, 4f, 3f, 2f};
    private static final float BUTTON_TOP = 4f;
    private static final float BUTTON_PRESSED_TOP = 3f;
    private static final Map<Key, VoxelShape> SHAPES = new ConcurrentHashMap<>();

    private MetronomeShape() {
    }

    /**
     * The metronome's shape for a back, a cadence step and the button's toggle.
     *
     * @param back     the side its input reads, its FACING
     * @param cadence  its cadence step, 1 to 5
     * @param inverted whether its button is pressed
     * @return the shape
     */
    static VoxelShape of(Direction back, int cadence, boolean inverted) {
        return SHAPES.computeIfAbsent(new Key(back, cadence, inverted), key -> PlateShape.of(back,
                TORCH_FRONT[cadence - 1], inverted ? BUTTON_PRESSED_TOP : BUTTON_TOP));
    }

    /** What a cached shape is kept by. */
    private record Key(Direction back, int cadence, boolean inverted) {
    }
}
