package com.mercuriusxeno.goo.client.ability;

import com.mercuriusxeno.goo.ability.program.UpdraftStep;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The motion the client hands its player over an Updraft cell: sneaking takes
 * the rise out, unsneaking keeps it, and midair motion is steered by the keys
 * either way.
 * sneaking-cancels-the-upward-float-of-residual-typhoon-goo
 */
class UpdraftClientTest {

    private static final double EPSILON = 1e-9;
    private static final UpdraftStep STEP = new UpdraftStep(0.5, 0.4, 16, 0.15, 0.35, 0.15, 10);
    private static final int LAYERS = 4;
    private static final double IN_THE_PUSH = 1;
    private static final Vec3 FORWARD = new Vec3(0, 0, 1);
    private static final Vec3 NO_KEYS = Vec3.ZERO;
    private static final float YAW = 0f;

    @Test
    void sneakingInThePushColumnLeavesAStillPlayerStill() {
        Vec3 moved = UpdraftClient.moved(STEP, Vec3.ZERO, IN_THE_PUSH, LAYERS, true, true, NO_KEYS, YAW).orElseThrow();

        assertEquals(0, moved.y, EPSILON);
    }

    @Test
    void unsneakingInThePushColumnRises() {
        Vec3 moved = UpdraftClient.moved(STEP, Vec3.ZERO, IN_THE_PUSH, LAYERS, false, true, NO_KEYS, YAW).orElseThrow();

        assertEquals(STEP.rise(), moved.y, EPSILON);
    }

    @Test
    void sneakingInMidairIsSteeredByTheKeys() {
        Vec3 moved = UpdraftClient.moved(STEP, Vec3.ZERO, IN_THE_PUSH, LAYERS, true, false, FORWARD, YAW).orElseThrow();
        Vec3 steered = STEP.steered(STEP.carriedWhileSneaking(Vec3.ZERO, IN_THE_PUSH, LAYERS).orElseThrow(), FORWARD,
                YAW);

        assertEquals(steered, moved);
    }

    @Test
    void unsneakingInMidairIsSteeredByTheKeys() {
        Vec3 moved = UpdraftClient.moved(STEP, Vec3.ZERO, IN_THE_PUSH, LAYERS, false, false, FORWARD, YAW).orElseThrow();
        Vec3 steered = STEP.steered(STEP.carried(Vec3.ZERO, IN_THE_PUSH, LAYERS).orElseThrow(), FORWARD, YAW);

        assertEquals(steered, moved);
    }

    @Test
    void onTheGroundTheKeysSteerNothing() {
        Vec3 moved = UpdraftClient.moved(STEP, Vec3.ZERO, IN_THE_PUSH, LAYERS, true, true, FORWARD, YAW).orElseThrow();

        assertEquals(0, moved.z, EPSILON);
    }
}
