package com.mercuriusxeno.goo.client.ability;

import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Where a drained-life burst's few orbs emerge from a posed mob model: each
 * from a random point on a face of the model the viewer can see, bursting
 * out from that face in a random outward direction to a hover spot close to
 * the model, where it hangs fixed until it is pulled home.
 * drained-mobs-show-stream-burst-and-tether
 */
final class DrainedLifeEruption {

    /** The nearest a hover spot sits off its face, blocks, and how much farther it may sit. */
    private static final float NEAREST_SPOT = 0.25f;
    private static final float SPOT_VARIANCE = 0.2f;
    /** How far an orb's direction may stray off its face's outward normal, as a share of the normal. */
    private static final float DIRECTION_STRAY = 0.6f;
    /** The share of a face's width kept clear at each edge, so an orb leaves the face itself. */
    private static final float FACE_MARGIN = 0.15f;
    /** The share of a face's width an orb may leave from, between its margins. */
    private static final float FACE_SPAN = 1 - 2 * FACE_MARGIN;
    /** A face's outward normal along its axis, at the box's high end and its low end. */
    private static final int OUTWARD_HIGH = 1;
    private static final int OUTWARD_LOW = -1;
    private static final int AXES = 3;
    private static final float HALF = 0.5f;

    private DrainedLifeEruption() {
    }

    /**
     * One orb's emergence.
     *
     * @param at   where it emerges, a point on a face the viewer can see
     * @param spot where it bursts out to and hangs, close off that face
     */
    record Emergence(Vector3f at, Vector3f spot) {
    }

    /**
     * One face of a cube.
     *
     * @param cube       the cube's box in its own space
     * @param cubeToRoot the transform from the cube's space into the root's
     * @param axis       the axis the face is square to
     * @param high       true for the face at the box's high end of that axis
     */
    private record Face(ModelRay.CubeBox cube, Matrix4fc cubeToRoot, int axis, boolean high) {

        Vector3f normal() {
            Vector3f local = new Vector3f();
            local.setComponent(axis, high ? OUTWARD_HIGH : OUTWARD_LOW);
            return cubeToRoot.transformDirection(local, new Vector3f()).normalize();
        }

        Vector3f pointAt(float across, float along) {
            Vector3f local = new Vector3f();
            int first = (axis + 1) % AXES;
            int second = (axis + AXES - 1) % AXES;
            local.setComponent(axis, high ? cube.max().get(axis) : cube.min().get(axis));
            local.setComponent(first, lerp(cube.min().get(first), cube.max().get(first), across));
            local.setComponent(second, lerp(cube.min().get(second), cube.max().get(second), along));
            return cubeToRoot.transformPosition(local, new Vector3f());
        }

        boolean facing(Vector3fc viewer) {
            Vector3f center = pointAt(HALF, HALF);
            return normal().dot(new Vector3f(viewer).sub(center)) > 0;
        }
    }

    /**
     * The emergences of a burst's orbs from a posed model's cubes, each on a
     * face the viewer can see, the faces drawn at random, every face once
     * before any repeats.
     *
     * @param cubes  the posed model's cube boxes, in the space the viewer is given in
     * @param viewer where the viewer stands, in the same space
     * @param count  the burst's orbs
     * @param random the random source
     * @return one emergence per orb, or none where the viewer sees no face
     */
    static List<Emergence> emergencesOf(List<ModelRay.CubeBox> cubes, Vector3fc viewer, int count,
                                        RandomGenerator random) {
        List<Face> seen = facesSeen(cubes, viewer);
        if (seen.isEmpty()) {
            return List.of();
        }
        Collections.shuffle(seen, random);
        List<Emergence> burst = new ArrayList<>(count);
        for (int orb = 0; orb < count; orb++) {
            Face face = seen.get(orb % seen.size());
            Vector3f at = face.pointAt(inset(random), inset(random));
            Vector3f stray = new Vector3f((float) random.nextGaussian(), (float) random.nextGaussian(),
                    (float) random.nextGaussian());
            if (stray.lengthSquared() > 0) {
                stray.normalize(DIRECTION_STRAY);
            }
            Vector3f out = face.normal().add(stray).normalize();
            Vector3f spot = new Vector3f(out).mul(NEAREST_SPOT + SPOT_VARIANCE * random.nextFloat()).add(at);
            burst.add(new Emergence(at, spot));
        }
        return burst;
    }

    private static List<Face> facesSeen(List<ModelRay.CubeBox> cubes, Vector3fc viewer) {
        List<Face> seen = new ArrayList<>();
        for (ModelRay.CubeBox cube : cubes) {
            Matrix4f cubeToRoot = new Matrix4f(cube.rootToCube()).invert();
            for (int axis = 0; axis < AXES; axis++) {
                for (boolean high : new boolean[] {false, true}) {
                    Face face = new Face(cube, cubeToRoot, axis, high);
                    if (face.facing(viewer)) {
                        seen.add(face);
                    }
                }
            }
        }
        return seen;
    }

    private static float inset(RandomGenerator random) {
        return FACE_MARGIN + FACE_SPAN * random.nextFloat();
    }

    private static float lerp(float from, float to, float share) {
        return from + (to - from) * share;
    }
}
