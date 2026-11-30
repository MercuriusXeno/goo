package com.mercuriusxeno.goo.ability.seal;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Which warp rolls the Seal curse takes (decision zone-curses-with-ender-shimmer):
 * a roll counts by its distance across the ground from the player, since
 * the random teleport keeps a roll's x and z and lowers it to the floor.
 */
class SealEventsTest {

    private static final double RADIUS = 1.0;
    private static final Vec3 PLAYER = new Vec3(10.5, 6.0, 20.5);

    @Test
    void aRollPastTheRadiusOnlyByItsHeightIsRefused() {
        // the roll defect row 82's red loop logged: 1.337 from the player, landing 0.991 from them a block lower
        Vec3 roll = PLAYER.add(-0.051, 0.903, 0.985);
        assertFalse(SealEvents.landsPastRadius(roll, PLAYER, RADIUS));
    }

    @Test
    void aRollPastTheRadiusAcrossTheGroundIsTaken() {
        Vec3 roll = PLAYER.add(1.5, 0, 1.5);
        assertTrue(SealEvents.landsPastRadius(roll, PLAYER, RADIUS));
    }
}
