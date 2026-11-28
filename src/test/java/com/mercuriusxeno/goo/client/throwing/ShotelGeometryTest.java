package com.mercuriusxeno.goo.client.throwing;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Blade's shotel lies as a sword's sprite lies: its blade leaves the guard up the sprite's diagonal, rises, and hooks
 * forward over itself, away from the holder's elbow, narrowing to its point.
 * decision blade-forms-a-bone-shotel-in-hand
 */
class ShotelGeometryTest {

    private static final float DELTA = 1e-4f;

    @Test
    void theBladeLeavesTheGuardUpTheDiagonal() {
        Vector3f leaving = ShotelGeometry.spineAt(0.01f).sub(ShotelGeometry.hilt()).normalize();
        assertTrue(leaving.dot(ShotelGeometry.ALONG) > 0.99f, "the blade should leave along the grip, leaves "
                + leaving);
    }

    @Test
    void theBladeHooksForwardOverItself() {
        Vector3f hilt = ShotelGeometry.hilt();
        Vector3f point = ShotelGeometry.spineAt(1f).sub(hilt);
        Vector3f highest = ShotelGeometry.spineAt(0.5f).sub(hilt);
        assertTrue(point.dot(ShotelGeometry.FORWARD) > highest.dot(ShotelGeometry.FORWARD),
                "the point should stand forward of the blade's rise");
        assertTrue(point.dot(ShotelGeometry.ALONG) < highest.dot(ShotelGeometry.ALONG),
                "the point should hook back down from the rise");
        assertEquals(0f, point.z, DELTA, "the blade should lie in the sprite's plane");
    }

    @Test
    void theBladeNarrowsToItsPoint() {
        assertTrue(ShotelGeometry.halfWidthAt(1f) < ShotelGeometry.halfWidthAt(0f));
    }
}
