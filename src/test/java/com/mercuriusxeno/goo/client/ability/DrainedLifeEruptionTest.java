package com.mercuriusxeno.goo.client.ability;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Covers where a drained-life burst's orbs emerge from a posed model: each on
 * a face of the model the viewer can see, moving out from that face to a
 * hover spot close to it (decision drained-mobs-show-stream-burst-and-tether).
 */
class DrainedLifeEruptionTest {

    private static final float ON_FACE = 1e-4f;
    private static final int ORBS = 4;
    private static final float NEAREST_SPOT = 0.2f;
    private static final float FARTHEST_SPOT = 0.5f;
    /** A viewer well in front of the model, on its +z side, and one behind it. */
    private static final Vector3f FRONT = new Vector3f(0, 1, 6);
    private static final Vector3f BEHIND = new Vector3f(0, 1, -6);

    /** A head, lifted a block by its pose under the root, and a body below it. */
    private static List<ModelRay.CubeBox> model() {
        return List.of(
                new ModelRay.CubeBox("head", new Matrix4f().translation(0, -1, 0),
                        new Vector3f(-0.25f, 0.5f, -0.25f), new Vector3f(0.25f, 1f, 0.25f)),
                new ModelRay.CubeBox("body", new Matrix4f(),
                        new Vector3f(-0.3f, 0f, -0.4f), new Vector3f(0.3f, 0.6f, 0.4f)));
    }

    /** The outward normal of the root-space face a point lies on, or null where it lies on none. */
    private static Vector3f faceNormalAt(Vector3f at) {
        for (ModelRay.CubeBox cube : model()) {
            Vector3f local = cube.rootToCube().transformPosition(at, new Vector3f());
            for (int axis = 0; axis < 3; axis++) {
                for (int side = 0; side < 2; side++) {
                    float bound = side == 0 ? cube.min().get(axis) : cube.max().get(axis);
                    if (Math.abs(local.get(axis) - bound) < ON_FACE && insideOtherAxes(local, cube, axis)) {
                        Vector3f normal = new Vector3f();
                        normal.setComponent(axis, side == 0 ? -1 : 1);
                        return new Matrix4f(cube.rootToCube()).invert().transformDirection(normal).normalize();
                    }
                }
            }
        }
        return null;
    }

    private static boolean insideOtherAxes(Vector3f local, ModelRay.CubeBox cube, int faceAxis) {
        for (int axis = 0; axis < 3; axis++) {
            if (axis != faceAxis && (local.get(axis) < cube.min().get(axis) - ON_FACE
                    || local.get(axis) > cube.max().get(axis) + ON_FACE)) {
                return false;
            }
        }
        return true;
    }

    @Test
    void aBurstEmergesItsFixedFewOrbs() {
        assertEquals(ORBS, DrainedLifeEruption.emergencesOf(model(), FRONT, ORBS, new Random(3)).size());
    }

    @Test
    void eachOrbEmergesOnAFaceTheViewerCanSee() {
        for (long seed = 0; seed < 20; seed++) {
            for (DrainedLifeEruption.Emergence orb : DrainedLifeEruption.emergencesOf(model(), FRONT, ORBS,
                    new Random(seed))) {
                Vector3f normal = faceNormalAt(orb.at());
                assertTrue(normal != null, orb::toString);
                assertTrue(normal.dot(new Vector3f(FRONT).sub(orb.at())) > 0, orb::toString);
            }
        }
    }

    @Test
    void eachOrbHoversCloseOffItsFaceOnItsOutwardSide() {
        for (long seed = 0; seed < 20; seed++) {
            for (DrainedLifeEruption.Emergence orb : DrainedLifeEruption.emergencesOf(model(), FRONT, ORBS,
                    new Random(seed))) {
                Vector3f out = new Vector3f(orb.spot()).sub(orb.at());
                assertTrue(out.length() >= NEAREST_SPOT && out.length() <= FARTHEST_SPOT, orb::toString);
                assertTrue(out.dot(faceNormalAt(orb.at())) > 0, orb::toString);
            }
        }
    }

    @Test
    void aViewerBehindTheModelSeesOrbsEmergeFromItsBack() {
        for (DrainedLifeEruption.Emergence orb : DrainedLifeEruption.emergencesOf(model(), BEHIND, ORBS,
                new Random(5))) {
            assertTrue(faceNormalAt(orb.at()).dot(new Vector3f(BEHIND).sub(orb.at())) > 0, orb::toString);
        }
    }
}
