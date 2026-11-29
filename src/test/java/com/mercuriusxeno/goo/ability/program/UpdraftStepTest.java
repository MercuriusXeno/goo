package com.mercuriusxeno.goo.ability.program;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * An Updraft cell carries a sneaking player with no rise: in the push column
 * and the glide zone alike its fall is capped and its upward motion is never
 * raised, while an unsneaking player still rises in the push column.
 * sneaking-cancels-the-upward-float-of-residual-typhoon-goo
 */
class UpdraftStepTest {

    private static final double EPSILON = 1e-9;
    private static final UpdraftStep STEP = new UpdraftStep(0.5, 0.4, 16, 0.15, 0.35, 0.15, 10);
    private static final int LAYERS = 4;
    private static final double IN_THE_PUSH = 1;
    private static final double IN_THE_GLIDE_ZONE = UpdraftStep.pushHeight(LAYERS) + STEP.glideHeight() / 2;
    private static final Vec3 STILL = Vec3.ZERO;
    private static final Vec3 FAST_FALL = new Vec3(0.1, -0.8, -0.2);

    @Nested
    class Sneaking {

        @Test
        void aStillPlayerInThePushColumnStaysStill() {
            assertEquals(0, STEP.carriedWhileSneaking(STILL, IN_THE_PUSH, LAYERS).orElseThrow().y, EPSILON);
        }

        @Test
        void aFastFallInThePushColumnRunsAtTheFallCap() {
            Vec3 carried = STEP.carriedWhileSneaking(FAST_FALL, IN_THE_PUSH, LAYERS).orElseThrow();

            assertEquals(new Vec3(FAST_FALL.x, -STEP.fallCap(), FAST_FALL.z), carried);
        }

        @Test
        void aStillPlayerInTheGlideZoneStaysStill() {
            assertEquals(0, STEP.carriedWhileSneaking(STILL, IN_THE_GLIDE_ZONE, LAYERS).orElseThrow().y, EPSILON);
        }

        @Test
        void aFastFallInTheGlideZoneRunsAtTheFallCap() {
            Vec3 carried = STEP.carriedWhileSneaking(FAST_FALL, IN_THE_GLIDE_ZONE, LAYERS).orElseThrow();

            assertEquals(-STEP.fallCap(), carried.y, EPSILON);
        }

        @Test
        void overTheGlideZoneTheCellCarriesNothing() {
            double over = UpdraftStep.pushHeight(LAYERS) + STEP.glideHeight() + 0.5;

            assertTrue(STEP.carriedWhileSneaking(FAST_FALL, over, LAYERS).isEmpty());
        }
    }

    @Test
    void anUnsneakingPlayerInThePushColumnStillRises() {
        assertEquals(STEP.rise(), STEP.carried(STILL, IN_THE_PUSH, LAYERS).orElseThrow().y, EPSILON);
    }
}
