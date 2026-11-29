package com.mercuriusxeno.goo.client.ability;

import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import java.util.List;

/**
 * Test helper: where points of the level stand on a view's screen, and how
 * wide a set of them spans there, the seam the slimy foot's drift centers are
 * measured apart on with no renderer. A point's place on the screen is its
 * offset across the view over its depth along the look, the spot a
 * perspective projection draws it at before the field of view scales it.
 * decision slimy-foot-points-every-direction-and-clears-the-cuboid
 */
final class ScreenOutline {

    private static final float QUARTER_TURN = 90f;

    private ScreenOutline() {
    }

    /**
     * A view: the eye and the axes of its look.
     *
     * @param eye   where the eye stands
     * @param ahead the look
     * @param up    the view's up
     * @param right the view's right
     */
    record View(Vec3 eye, Vec3 ahead, Vec3 up, Vec3 right) {

        /**
         * The view an eye takes looking at a pitch and a yaw.
         *
         * @param eye  where the eye stands
         * @param xRot the pitch in degrees, positive looking down
         * @param yRot the yaw in degrees
         * @return the view
         */
        static View looking(Vec3 eye, float xRot, float yRot) {
            Vec3 ahead = Vec3.directionFromRotation(xRot, yRot);
            Vec3 up = Vec3.directionFromRotation(xRot - QUARTER_TURN, yRot);
            return new View(eye, ahead, up, ahead.cross(up));
        }
    }

    /**
     * Where a point of the level stands on a view's screen.
     *
     * @param view  the view
     * @param point the point, ahead of the eye
     * @return its offset right and up across the screen, over its depth
     */
    static Vec2 onScreen(View view, Vec3 point) {
        Vec3 fromEye = point.subtract(view.eye());
        double depth = fromEye.dot(view.ahead());
        return new Vec2((float) (fromEye.dot(view.right()) / depth), (float) (fromEye.dot(view.up()) / depth));
    }

    /**
     * How wide a set of points spans across the screen.
     *
     * @param points the points
     * @return the span from the leftmost to the rightmost
     */
    static float widthOf(List<Vec2> points) {
        double least = points.stream().mapToDouble(point -> point.x).min().orElse(0);
        double most = points.stream().mapToDouble(point -> point.x).max().orElse(0);
        return (float) (most - least);
    }
}
