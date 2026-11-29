package com.mercuriusxeno.goo.client.ability;

import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Where points of the level stand on a view's screen, and whether a point
 * stands outside the outline a set of points draws there: the pure seam the
 * slimy foot's reach past the blob's cuboid is measured on, with no renderer.
 * A point's place on the screen is its offset across the view over its depth
 * along the look, the spot a perspective projection draws it at before the
 * field of view scales it.
 * decision slimy-foot-points-every-direction-and-clears-the-cuboid
 */
public final class ScreenOutline {

    private static final float QUARTER_TURN = 90f;
    /** The hull's two chains, its lower edge built left to right and its upper edge right to left. */
    private static final int CHAINS = 2;
    /** The hull points a corner's turn is read from before the point that follows them. */
    private static final int CORNER_BEFORE = 2;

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
    public record View(Vec3 eye, Vec3 ahead, Vec3 up, Vec3 right) {

        /**
         * The view an eye takes looking at a pitch and a yaw.
         *
         * @param eye  where the eye stands
         * @param xRot the pitch in degrees, positive looking down
         * @param yRot the yaw in degrees
         * @return the view
         */
        public static View looking(Vec3 eye, float xRot, float yRot) {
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
    public static Vec2 onScreen(View view, Vec3 point) {
        Vec3 fromEye = point.subtract(view.eye());
        double depth = fromEye.dot(view.ahead());
        return new Vec2((float) (fromEye.dot(view.right()) / depth), (float) (fromEye.dot(view.up()) / depth));
    }

    /**
     * Whether a point stands outside the outline a set of points draws: the
     * convex hull they span on the screen.
     *
     * @param outline the points the outline wraps, three or more not on one line
     * @param point   the point
     * @return true where the point lies beyond some edge of the hull
     */
    public static boolean outside(List<Vec2> outline, Vec2 point) {
        List<Vec2> hull = hullOf(outline);
        for (int index = 0; index < hull.size(); index++) {
            Vec2 from = hull.get(index);
            Vec2 to = hull.get((index + 1) % hull.size());
            if (turn(from, to, point) < 0) {
                return true;
            }
        }
        return false;
    }

    /**
     * How wide a set of points spans across the screen.
     *
     * @param points the points
     * @return the span from the leftmost to the rightmost
     */
    public static float widthOf(List<Vec2> points) {
        double least = points.stream().mapToDouble(point -> point.x).min().orElse(0);
        double most = points.stream().mapToDouble(point -> point.x).max().orElse(0);
        return (float) (most - least);
    }

    /**
     * The convex hull of points, counter-clockwise, by Andrew's monotone chain.
     *
     * @param points the points
     * @return the hull's corners, each turning left to the next
     */
    static List<Vec2> hullOf(List<Vec2> points) {
        List<Vec2> sorted = new ArrayList<>(points);
        sorted.sort(Comparator.comparingDouble((Vec2 point) -> point.x).thenComparingDouble(point -> point.y));
        List<Vec2> hull = new ArrayList<>();
        for (int pass = 0; pass < CHAINS; pass++) {
            int floor = hull.size();
            for (Vec2 point : sorted) {
                while (hull.size() >= floor + CORNER_BEFORE
                        && turn(hull.get(hull.size() - CORNER_BEFORE), hull.getLast(), point) <= 0) {
                    hull.removeLast();
                }
                hull.add(point);
            }
            hull.removeLast();
            sorted = sorted.reversed();
        }
        return hull;
    }

    /**
     * Which way a corner turns.
     *
     * @param from  where the edge before the corner leaves
     * @param to    the corner
     * @param point where the edge after the corner goes
     * @return twice the signed area the corner spans: positive turning left, negative turning right
     */
    private static double turn(Vec2 from, Vec2 to, Vec2 point) {
        return (double) (to.x - from.x) * (point.y - from.y) - (double) (to.y - from.y) * (point.x - from.x);
    }
}
