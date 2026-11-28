package com.mercuriusxeno.goo.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * Where the hand stands round Blade's shotel, in the shotel's item model, which the held sword's transforms carry
 * as they carry a sword: the glove's fist on the shotel's grip, the grip running across the palm from the little
 * finger to the thumb toward the blade, the forearm running back from the fist toward the elbow, square to the grip
 * and in the blade's plane, and the palm facing the blade's flat, so the hand holds it as a hand holds a sword in
 * first and third person alike.
 * decision blade-forms-a-bone-shotel-in-hand
 */
public final class ShotelGrip {

    /** The bone the shotel solidifies into: the bone block's side. */
    public static final Identifier BONE = Identifier.withDefaultNamespace("block/bone_block_side");
    /** Pixels in a block. */
    private static final float PIXELS = 16f;
    /** The point of the glove's model the grip passes through: just in front of its fingers, in pixels. */
    static final Vector3fc FIST = new Vector3f(8f, 0.5f, 3.25f);
    /** The shotel's grip's middle in its item model, in pixels: where the fist closes. */
    static final Vector3fc GRIP = new Vector3f(4.5f, 4.5f, 8f);
    /** The glove's size in the grip against the shotel's, so the hand stands as large as it does casting. */
    static final float GLOVE_SCALE = 0.8f;
    /**
     * The turn carrying the glove's model onto the grip: the glove's width, little finger to thumb, onto the grip
     * toward the blade; its length, fingers to cuff, back toward the elbow; its back, opposite the palm, onto the
     * blade's far flat.
     */
    static final Quaternionfc GLOVE_ONTO_THE_GRIP = new Quaternionf().setFromNormalized(new Matrix3f(
            new Vector3f(1f, 1f, 0f).normalize(), new Vector3f(1f, -1f, 0f).normalize(), new Vector3f(0f, 0f, -1f)));

    private ShotelGrip() {
    }

    /**
     * Turns a pose at the shotel's item model onto the glove's model standing round the grip.
     *
     * @param poseStack the pose stack, at the shotel's item model
     */
    public static void turnTheHandOntoTheGrip(PoseStack poseStack) {
        poseStack.translate(GRIP.x() / PIXELS, GRIP.y() / PIXELS, GRIP.z() / PIXELS);
        poseStack.rotate(GLOVE_ONTO_THE_GRIP);
        poseStack.scale(GLOVE_SCALE, GLOVE_SCALE, GLOVE_SCALE);
        poseStack.translate(-FIST.x() / PIXELS, -FIST.y() / PIXELS, -FIST.z() / PIXELS);
    }

    /**
     * Where a point of the glove's model stands in the shotel's item model, in pixels.
     *
     * @param inGlove the point in the glove's model, in pixels
     * @return the point in the shotel's item model, in pixels
     */
    static Vector3f inTheShotel(Vector3fc inGlove) {
        return GLOVE_ONTO_THE_GRIP.transform(new Vector3f(inGlove).sub(FIST).mul(GLOVE_SCALE)).add(GRIP);
    }
}
