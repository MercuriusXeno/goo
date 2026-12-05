package com.mercuriusxeno.goo.block.alientech;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

/**
 * The two parts set on an alien tech plate, the metronome's and the attenuator's, each right-clicked where it sits:
 * the button on the back half, toward the input, and the switch torch on the front half, toward the output (operator
 * ruling 2026-11-28).
 * decision metronome-prism-pulses-at-the-learned-rate
 * decision attenuator-works-like-the-metronome
 */
public enum PlatePart {
    /** Steps the plate's dial: the metronome's cadence, the attenuator's amount. */
    SWITCH_TORCH,
    /** Flips the plate's toggle: the metronome's invert, the attenuator's adding and subtracting. */
    BUTTON;

    /** The plate's center along either horizontal axis, in block units. */
    private static final double CENTER = 0.5;
    /**
     * Where the button's half starts toward the back, in blocks from the center: a pixel past it, no nearer the back
     * than the switch torch's back face at its first step and a pixel short of the button's front face, so a click on
     * the torch's back face presses no button. The button stands at the input end, the back (operator rulings
     * 2026-11-28).
     */
    private static final double BUTTON_HALF_STARTS = 1.0 / 16;

    /**
     * Answers the part a click on the plate lands on.
     *
     * @param back   the plate's back, the side its input reads, as its FACING holds it
     * @param localX the click's x inside the block, from 0 to 1
     * @param localZ the click's z inside the block, from 0 to 1
     * @return the button for a click on the back half, the switch torch for one on the front half
     */
    public static PlatePart at(Direction back, double localX, double localZ) {
        double towardBack = (localX - CENTER) * back.getStepX() + (localZ - CENTER) * back.getStepZ();
        return towardBack > BUTTON_HALF_STARTS ? BUTTON : SWITCH_TORCH;
    }

    /**
     * Answers the part a click on a plate standing at a position lands on.
     *
     * @param back the plate's back, as its FACING holds it
     * @param pos  where the plate stands
     * @param hit  where the click landed, in the world
     * @return the part the click lands on
     */
    public static PlatePart hitBy(Direction back, BlockPos pos, Vec3 hit) {
        Vec3 local = hit.subtract(Vec3.atLowerCornerOf(pos));
        return at(back, local.x, local.z);
    }
}
