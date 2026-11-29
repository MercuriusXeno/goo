package com.mercuriusxeno.goo.client.model;

import com.mercuriusxeno.goo.client.ber.QuadRectClipper.ClipVertex;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Blade's shotel grows out of its handle along a diagonal front: a quad of the shotel's item model keeps the part of
 * the sprite between the handle's bottom-left corner and the front, cut along the front where the front crosses it.
 * decision blade-shotel-grows-diagonally-out-of-its-handle
 */
class ShotelGrowthFrontTest {

    private static final float DELTA = 1e-5f;
    private static final float FRONT_Z = 8.5f / 16f;
    private static final float TEXEL = 1f / 16f;
    private static final int WHITE = 0xFFFFFFFF;

    /** A vertex of the shotel's item model at x and y, its UV the sprite's own: u along x, v down from y's top. */
    private static ClipVertex at(float x, float y) {
        return new ClipVertex(x, y, FRONT_Z, x, 1f - y, WHITE);
    }

    /** A square quad of the model from one corner to the other. */
    private static List<ClipVertex> square(float low, float high) {
        return List.of(at(low, low), at(high, low), at(high, high), at(low, high));
    }

    /** The polygon's distinct corners in sprite space, each u and v rounded to a ten-thousandth. */
    private static Set<String> spriteCorners(List<ClipVertex> polygon) {
        Set<String> corners = new TreeSet<>();
        for (ClipVertex vertex : polygon) {
            corners.add(spritePoint(vertex.x(), 1f - vertex.y()));
        }
        return corners;
    }

    private static String spritePoint(float u, float v) {
        return Math.round(u * 10_000f) + "," + Math.round(v * 10_000f);
    }

    private static Set<String> spriteCornersOf(float[][] uvs) {
        Set<String> corners = new TreeSet<>();
        for (float[] uv : uvs) {
            corners.add(spritePoint(uv[0], uv[1]));
        }
        return corners;
    }

    private static float areaXY(List<ClipVertex> polygon) {
        float twice = 0f;
        for (int i = 0; i < polygon.size(); i++) {
            ClipVertex a = polygon.get(i);
            ClipVertex b = polygon.get((i + 1) % polygon.size());
            twice += a.x() * b.y() - b.x() * a.y();
        }
        return Math.abs(twice) / 2f;
    }

    @Nested
    class TheWholeSprite {

        private final List<ClipVertex> sprite = square(0f, 1f);

        @Test
        void noShareKeepsNothing() {
            assertEquals(Set.of(), spriteCorners(ShotelGrowthFront.keptPolygon(sprite, 0f)));
        }

        @Test
        void aQuarterKeepsTheHandlesCorner() {
            assertEquals(spriteCornersOf(new float[][] {{0f, 1f}, {0.5f, 1f}, {0f, 0.5f}}),
                    spriteCorners(ShotelGrowthFront.keptPolygon(sprite, 0.25f)));
        }

        @Test
        void halfKeepsTheBottomLeftHalfBelowTheAntiDiagonal() {
            assertEquals(spriteCornersOf(new float[][] {{0f, 1f}, {1f, 1f}, {0f, 0f}}),
                    spriteCorners(ShotelGrowthFront.keptPolygon(sprite, 0.5f)));
        }

        @Test
        void threeQuartersLeavesOnlyTheTipsCorner() {
            assertEquals(spriteCornersOf(new float[][] {{0f, 1f}, {1f, 1f}, {1f, 0.5f}, {0.5f, 0f}, {0f, 0f}}),
                    spriteCorners(ShotelGrowthFront.keptPolygon(sprite, 0.75f)));
        }

        @Test
        void wholeKeepsTheWholeSprite() {
            assertEquals(spriteCornersOf(new float[][] {{0f, 1f}, {1f, 1f}, {1f, 0f}, {0f, 0f}}),
                    spriteCorners(ShotelGrowthFront.keptPolygon(sprite, 1f)));
        }
    }

    // the front moves continuously across a texel, cutting it along the diagonal rather than a texel at a time
    @Test
    void aTexelTheFrontCrossesDrawsCutAlongTheFront() {
        List<ClipVertex> texel = square(8 * TEXEL, 9 * TEXEL);
        float lastArea = 0f;
        for (float share : new float[] {0.51f, 0.53f, 0.55f}) {
            List<ClipVertex> kept = ShotelGrowthFront.keptPolygon(texel, share);
            assertTrue(kept.size() >= 3, "share " + share + " should keep a piece of the texel, kept " + kept);
            float farthest = 0f;
            for (ClipVertex vertex : kept) {
                float reach = ShotelGrowthFront.reachOf(vertex.x(), vertex.y());
                assertTrue(reach <= share + DELTA, "share " + share + " kept a point past the front: " + vertex);
                farthest = Math.max(farthest, reach);
            }
            assertEquals(share, farthest, DELTA, "the kept piece should end on the front");
            float area = areaXY(kept);
            assertTrue(area > lastArea, "share " + share + " should keep more of the texel than the share before");
            lastArea = area;
        }
    }
}
