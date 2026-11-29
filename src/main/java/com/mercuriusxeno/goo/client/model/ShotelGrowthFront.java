package com.mercuriusxeno.goo.client.model;

import com.mercuriusxeno.goo.client.ber.QuadRectClipper;
import com.mercuriusxeno.goo.client.ber.QuadRectClipper.ClipVertex;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import java.util.List;

/**
 * The front Blade's shotel grows behind as the hold forms it: a straight line across the operator's bone_shotel
 * sprite, square to the blade's run from the handle's bottom-left corner to the tip's top-right corner, sweeping
 * from the handle to the tip as the formed share runs 0 to 1. The shotel's item model lays the sprite with x along
 * u and y up from v's bottom, so a model point's reach along the blade is the mean of its x and y.
 * decision blade-shotel-grows-diagonally-out-of-its-handle
 */
final class ShotelGrowthFront {

    /** The blade's run in the item model, handle corner to tip corner, scaled so reach is (x + y) / 2. */
    private static final Vector3fc ALONG_THE_BLADE = new Vector3f(0.5f, 0.5f, 0f);
    private static final int TRIANGLE = 3;

    private ShotelGrowthFront() {
    }

    /**
     * How far along the blade a point of the shotel's item model stands.
     *
     * @param x the point's x in the item model, in blocks
     * @param y the point's y in the item model, in blocks
     * @return 0 at the handle's corner to 1 at the tip's corner
     */
    static float reachOf(float x, float y) {
        return ALONG_THE_BLADE.x() * x + ALONG_THE_BLADE.y() * y;
    }

    /**
     * The part of one quad of the shotel the front has grown past, cut along the front where the front crosses it.
     *
     * @param quad   the quad's vertices, in the shotel's item model
     * @param formed how far the shotel has formed, 0 none to 1 whole
     * @return the kept polygon, empty where the front has not reached the quad
     */
    static List<ClipVertex> keptPolygon(List<ClipVertex> quad, float formed) {
        List<ClipVertex> kept = QuadRectClipper.keepBelow(quad, ALONG_THE_BLADE, formed);
        return kept.size() < TRIANGLE ? List.of() : kept;
    }

    /**
     * The quads one quad of the shotel draws as at a formed share.
     *
     * @param quad   the quad's vertices, in the shotel's item model
     * @param formed how far the shotel has formed, 0 none to 1 whole
     * @return the kept part as quads, four vertices each
     */
    static List<List<ClipVertex>> keptQuads(List<ClipVertex> quad, float formed) {
        List<ClipVertex> kept = keptPolygon(quad, formed);
        return kept.isEmpty() ? List.of() : QuadRectClipper.fan(kept);
    }

    /**
     * Draws the part of one baked quad of the shotel the front has grown past.
     *
     * @param pose   the pose at the shotel's item model
     * @param buffer the buffer the shotel draws into
     * @param quad   the baked quad
     * @param formed how far the shotel has formed, 0 none to 1 whole
     * @param light  the packed light
     */
    static void drawGrownPart(PoseStack.Pose pose, VertexConsumer buffer, BakedQuad quad, float formed, int light) {
        Vector3f normal = pose.transformNormal(quad.direction().getUnitVec3f(), new Vector3f());
        for (List<ClipVertex> piece : keptQuads(QuadRectClipper.verticesOf(quad), formed)) {
            for (ClipVertex vertex : piece) {
                Vector3f at = pose.pose().transformPosition(vertex.x(), vertex.y(), vertex.z(), new Vector3f());
                buffer.addVertex(at.x(), at.y(), at.z(), vertex.color(), vertex.u(), vertex.v(),
                        OverlayTexture.NO_OVERLAY, light, normal.x(), normal.y(), normal.z());
            }
        }
    }
}
