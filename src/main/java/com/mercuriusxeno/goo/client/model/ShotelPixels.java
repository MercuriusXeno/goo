package com.mercuriusxeno.goo.client.model;

import com.mercuriusxeno.goo.client.ber.QuadRectClipper;
import com.mercuriusxeno.goo.client.ber.QuadRectClipper.ClipVertex;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/**
 * Blade's shotel grows pixel by pixel out of its handle: each bone pixel of the operator's bone_shotel sprite
 * appears whole, in the order a flood fill from the handle's bottom-left pixel reaches it through touching bone
 * pixels, diagonals included. The shotel's item model lays the sprite with x along its columns and y up from its
 * bottom row, so a pixel's square in the model reads straight off its column and row.
 * decision blade-shotel-grows-diagonally-out-of-its-handle
 */
final class ShotelPixels {

    private static final float HALF = 0.5f;
    /** The steps from a pixel to each pixel touching it, diagonals included. */
    private static final int[][] TOUCHING = {{-1, -1}, {0, -1}, {1, -1}, {-1, 0}, {1, 0}, {-1, 1}, {0, 1}, {1, 1}};
    /** The two ways off a side quad, into the pixel on each side of it. */
    private static final float[] BOTH_SIDES = {-1f, 1f};

    /** The sprite whose growth order is held, and that order, read once per sprite. */
    private static @Nullable SpriteContents orderedSprite;
    private static int[][] heldOrder = new int[0][];

    private ShotelPixels() {
    }

    /**
     * The order a sprite's opaque pixels appear in: a flood fill from the opaque pixel nearest its bottom-left
     * corner through touching opaque pixels, diagonals included; an island no fill reaches starts afresh from its
     * own pixel nearest that corner.
     *
     * @param opaque each pixel's opacity, by row from the top, then by column from the left
     * @return each opaque pixel once as its column and row, in the order it appears
     */
    static int[][] growthOrder(boolean[][] opaque) {
        int height = opaque.length;
        int width = height == 0 ? 0 : opaque[0].length;
        boolean[][] reached = new boolean[height][width];
        List<int[]> order = new ArrayList<>();
        ArrayDeque<int[]> fill = new ArrayDeque<>();
        int[] start = nearestTheBottomLeft(opaque, reached);
        while (start != null) {
            reached[start[1]][start[0]] = true;
            fill.add(start);
            while (!fill.isEmpty()) {
                int[] pixel = fill.poll();
                order.add(pixel);
                for (int[] step : TOUCHING) {
                    int x = pixel[0] + step[0];
                    int y = pixel[1] + step[1];
                    if (holds(opaque, x, y) && !reached[y][x]) {
                        reached[y][x] = true;
                        fill.add(new int[] {x, y});
                    }
                }
            }
            start = nearestTheBottomLeft(opaque, reached);
        }
        return order.toArray(int[][]::new);
    }

    /**
     * @param grid a grid of pixels, by row from the top, then by column from the left
     * @param x    the column
     * @param y    the row
     * @return true where the pixel stands in the grid and is set
     */
    private static boolean holds(boolean[][] grid, int x, int y) {
        return y >= 0 && y < grid.length && within(x, grid[y].length) && grid[y][x];
    }

    private static boolean within(int index, int length) {
        return index >= 0 && index < length;
    }

    private static int @Nullable [] nearestTheBottomLeft(boolean[][] opaque, boolean[][] reached) {
        int[] nearest = null;
        int bottom = opaque.length - 1;
        for (int y = 0; y < opaque.length; y++) {
            for (int x = 0; x < opaque[y].length; x++) {
                if (opaque[y][x] && !reached[y][x] && (nearest == null || nearerTheBottomLeft(x, y, nearest, bottom))) {
                    nearest = new int[] {x, y};
                }
            }
        }
        return nearest;
    }

    // Nearer the bottom-left corner by column plus rows up from the bottom, the leftmost of a tie.
    private static boolean nearerTheBottomLeft(int x, int y, int[] than, int bottom) {
        int reach = x + (bottom - y);
        int thanReach = than[0] + (bottom - than[1]);
        return reach < thanReach || reach == thanReach && x < than[0];
    }

    /**
     * How many of a sprite's pixels a formed share shows.
     *
     * @param formed how far the shotel has formed, 0 none to 1 whole
     * @param total  the sprite's opaque pixels
     * @return the count shown, none at 0 and all at 1
     */
    static int shownCount(float formed, int total) {
        return formed <= 0f ? 0 : Math.min(total, (int) Math.ceil(formed * total));
    }

    /**
     * The pixels a formed share shows of a sprite.
     *
     * @param sprite the shotel's sprite
     * @param formed how far the shotel has formed, 0 none to 1 whole
     * @return each pixel's showing, by row from the top, then by column from the left
     */
    static boolean[][] shownOf(SpriteContents sprite, float formed) {
        int[][] order = orderOf(sprite);
        boolean[][] shown = new boolean[sprite.height()][sprite.width()];
        int count = shownCount(formed, order.length);
        for (int i = 0; i < count; i++) {
            shown[order[i][1]][order[i][0]] = true;
        }
        return shown;
    }

    private static int[][] orderOf(SpriteContents sprite) {
        if (sprite != orderedSprite) {
            boolean[][] opaque = new boolean[sprite.height()][sprite.width()];
            for (int y = 0; y < sprite.height(); y++) {
                for (int x = 0; x < sprite.width(); x++) {
                    opaque[y][x] = !sprite.isTransparent(0, x, y);
                }
            }
            heldOrder = growthOrder(opaque);
            orderedSprite = sprite;
        }
        return heldOrder;
    }

    /**
     * The part of one quad of the shotel's item model its shown pixels draw: a face across the sprite cut to each
     * shown pixel's square, and a side kept whole where the pixel it borders is shown.
     *
     * @param quad  the quad's vertices, in the item model
     * @param shown each pixel's showing, by row from the top, then by column from the left
     * @return the quads drawn, four vertices each
     */
    static List<List<ClipVertex>> shownPartOf(List<ClipVertex> quad, boolean[][] shown) {
        int height = shown.length;
        int width = shown[0].length;
        Vector3f normal = normalOf(quad);
        if (Math.abs(normal.z()) >= Math.max(Math.abs(normal.x()), Math.abs(normal.y()))) {
            List<List<ClipVertex>> pieces = new ArrayList<>();
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    if (shown[y][x]) {
                        pieces.addAll(QuadRectClipper.clip(quad, new QuadRectClipper.Rect((float) x / width,
                                (float) (height - 1 - y) / height, (float) (x + 1) / width, (float) (height - y) / height)));
                    }
                }
            }
            return pieces;
        }
        return bordersAShownPixel(quad, normal.normalize(), shown) ? List.of(quad) : List.of();
    }

    private static boolean bordersAShownPixel(List<ClipVertex> quad, Vector3f normal, boolean[][] shown) {
        int height = shown.length;
        int width = shown[0].length;
        Vector3f center = new Vector3f();
        quad.forEach(vertex -> center.add(vertex.x(), vertex.y(), vertex.z()));
        center.div(quad.size());
        for (float side : BOTH_SIDES) {
            int x = (int) Math.floor((center.x() + normal.x() * side * HALF / width) * width);
            int y = height - 1 - (int) Math.floor((center.y() + normal.y() * side * HALF / height) * height);
            if (holds(shown, x, y)) {
                return true;
            }
        }
        return false;
    }

    // The quad's face normal, from its first corner's two edges.
    private static Vector3f normalOf(List<ClipVertex> quad) {
        ClipVertex a = quad.getFirst();
        ClipVertex b = quad.get(1);
        ClipVertex c = quad.getLast();
        return new Vector3f(b.x() - a.x(), b.y() - a.y(), b.z() - a.z())
                .cross(c.x() - a.x(), c.y() - a.y(), c.z() - a.z());
    }

    /**
     * Draws the part of one baked quad of the shotel its shown pixels draw.
     *
     * @param pose   the pose at the shotel's item model
     * @param buffer the buffer the shotel draws into
     * @param quad   the baked quad
     * @param shown  each pixel's showing, by row from the top, then by column from the left
     * @param light  the packed light
     */
    static void drawShownPart(PoseStack.Pose pose, VertexConsumer buffer, BakedQuad quad, boolean[][] shown,
                              int light) {
        Vector3f normal = pose.transformNormal(quad.direction().getUnitVec3f(), new Vector3f());
        for (List<ClipVertex> piece : shownPartOf(QuadRectClipper.verticesOf(quad), shown)) {
            for (ClipVertex vertex : piece) {
                Vector3f at = pose.pose().transformPosition(vertex.x(), vertex.y(), vertex.z(), new Vector3f());
                buffer.addVertex(at.x(), at.y(), at.z(), vertex.color(), vertex.u(), vertex.v(),
                        OverlayTexture.NO_OVERLAY, light, normal.x(), normal.y(), normal.z());
            }
        }
    }
}
