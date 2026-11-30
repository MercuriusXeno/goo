package com.mercuriusxeno.goo.client.model;

import com.mercuriusxeno.goo.client.ber.QuadRectClipper.ClipVertex;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Blade's shotel grows pixel by pixel out of its handle: each bone pixel of the operator's bone_shotel sprite
 * appears whole, in the order a flood fill from the handle's bottom-left pixel reaches it through touching bone
 * pixels, diagonals included.
 * decision blade-shotel-grows-diagonally-out-of-its-handle
 */
class ShotelPixelsTest {

    private static final String SPRITE = "/assets/goo/textures/item/bone_shotel.png";
    private static final float DELTA = 1e-5f;
    private static final float FRONT_Z = 8.5f / 16f;
    private static final float BACK_Z = 7.5f / 16f;
    private static final int WHITE = 0xFFFFFFFF;

    private static boolean[][] opaque;
    private static int[][] order;

    @BeforeAll
    static void readTheSprite() throws IOException {
        try (InputStream in = ShotelPixelsTest.class.getResourceAsStream(SPRITE)) {
            assertNotNull(in, SPRITE + " is not on the classpath");
            BufferedImage image = ImageIO.read(in);
            opaque = new boolean[image.getHeight()][image.getWidth()];
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    opaque[y][x] = (image.getRGB(x, y) >>> 24) != 0;
                }
            }
        }
        order = ShotelPixels.growthOrder(opaque);
    }

    private static int opaqueCount() {
        int count = 0;
        for (boolean[] row : opaque) {
            for (boolean pixel : row) {
                count += pixel ? 1 : 0;
            }
        }
        return count;
    }

    @Test
    void theOrderHoldsEveryBonePixelOnce() {
        Set<Integer> seen = new HashSet<>();
        for (int[] pixel : order) {
            assertTrue(opaque[pixel[1]][pixel[0]], "pixel " + pixel[0] + "," + pixel[1] + " should be bone");
            assertTrue(seen.add(pixel[1] * 64 + pixel[0]), "pixel " + pixel[0] + "," + pixel[1] + " came twice");
        }
        assertEquals(opaqueCount(), order.length, "every bone pixel should come once");
    }

    @Test
    void theOrderStartsAtTheHandlesBottomLeftPixel() {
        int bottom = opaque.length - 1;
        int[] first = order[0];
        for (int y = 0; y < opaque.length; y++) {
            for (int x = 0; x < opaque[y].length; x++) {
                if (opaque[y][x]) {
                    assertTrue(first[0] + (bottom - first[1]) <= x + (bottom - y),
                            "the first pixel should be the bone pixel nearest the bottom-left corner");
                }
            }
        }
    }

    @Test
    void eachPixelTouchesOneBeforeIt() {
        for (int i = 1; i < order.length; i++) {
            boolean touches = false;
            for (int j = 0; j < i && !touches; j++) {
                touches = Math.abs(order[i][0] - order[j][0]) <= 1 && Math.abs(order[i][1] - order[j][1]) <= 1;
            }
            assertTrue(touches, "pixel " + i + " should touch a pixel shown before it");
        }
    }

    @Test
    void theShareShowsItsCountOfPixels() {
        int total = order.length;
        assertEquals(0, ShotelPixels.shownCount(0f, total));
        assertEquals((int) Math.ceil(0.01f * total), ShotelPixels.shownCount(0.01f, total));
        assertEquals((int) Math.ceil(0.5f * total), ShotelPixels.shownCount(0.5f, total));
        assertEquals(total, ShotelPixels.shownCount(1f, total));
    }

    private static ClipVertex at(float x, float y, float z) {
        return new ClipVertex(x, y, z, x, 1f - y, WHITE);
    }

    private static float areaXY(List<ClipVertex> quad) {
        float twice = 0f;
        for (int i = 0; i < quad.size(); i++) {
            ClipVertex a = quad.get(i);
            ClipVertex b = quad.get((i + 1) % quad.size());
            twice += a.x() * b.y() - b.x() * a.y();
        }
        return Math.abs(twice) / 2f;
    }

    @Test
    void aFaceDrawsOnlyItsShownPixelsEachWhole() {
        boolean[][] shown = new boolean[16][16];
        shown[15][0] = true;
        shown[14][1] = true;
        List<ClipVertex> front = List.of(at(0, 0, FRONT_Z), at(1, 0, FRONT_Z), at(1, 1, FRONT_Z), at(0, 1, FRONT_Z));

        List<List<ClipVertex>> pieces = ShotelPixels.shownPartOf(front, shown);
        float texel = 1f / 16f;
        float area = 0f;
        for (List<ClipVertex> piece : pieces) {
            area += areaXY(piece);
            for (ClipVertex vertex : piece) {
                int column = (int) Math.min(15, Math.floor(vertex.x() / texel - DELTA * (vertex.x() > 0 ? 1 : 0)));
                assertTrue(vertex.x() <= 2 * texel + DELTA && vertex.y() <= 2 * texel + DELTA,
                        "a piece should lie inside the shown pixels at the bottom left, lies at " + vertex);
                assertTrue(column <= 1, "a piece should lie in a shown column");
            }
        }
        assertEquals(2 * texel * texel, area, DELTA, "the face should draw the two shown pixels whole");
    }

    @Test
    void aSideDrawsOnlyWhereItsPixelIsShown() {
        boolean[][] shown = new boolean[16][16];
        shown[15][0] = true;
        float texel = 1f / 16f;
        // the left side of the bottom-left pixel, at x 0, spanning its row
        List<ClipVertex> shownSide = List.of(at(0, 0, BACK_Z), at(0, 0, FRONT_Z), at(0, texel, FRONT_Z),
                at(0, texel, BACK_Z));
        // the left side of the pixel above it, which is not shown
        List<ClipVertex> hiddenSide = List.of(at(0, texel, BACK_Z), at(0, texel, FRONT_Z),
                at(0, 2 * texel, FRONT_Z), at(0, 2 * texel, BACK_Z));

        assertEquals(List.of(shownSide), ShotelPixels.shownPartOf(shownSide, shown));
        assertEquals(List.of(), ShotelPixels.shownPartOf(hiddenSide, shown));
    }
}
