package com.mercuriusxeno.goo.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * Where the hand stands round Blade's shotel, in the shotel sprite's item model, which the held sword's transforms carry
 * as they carry a sword: the glove's fist on the shotel's grip, the grip running across the palm from the little
 * finger to the thumb toward the blade, the forearm running back from the fist toward the elbow, square to the grip
 * and in the blade's plane, and the palm facing the blade's flat, so the hand holds it as a hand holds a sword in
 * first and third person alike.
 * decision blade-forms-a-bone-shotel-in-hand
 */
public final class ShotelGrip {

    /** Pixels in a block. */
    private static final float PIXELS = 16f;
    /** The point of the glove's model the grip passes through: just in front of its fingers, in pixels. */
    static final Vector3fc FIST = new Vector3f(8f, 0.5f, 3.25f);
    /**
     * The grip in the shotel's sprite, in the item model's pixels, where the fist closes: the grip's middle texel,
     * column 1 and row 14 of the bone_shotel sprite the operator drew, at the sprite's depth.
     */
    static final Vector3fc GRIP = new Vector3f(1.5f, 1.5f, 8f);
    /** The shotel's tip in its sprite, in the item model's pixels: the top-right texel's middle, at the sprite's depth. */
    static final Vector3fc TIP = new Vector3f(15.5f, 15.5f, 8f);
    /** The glove's size in the grip against the shotel's, so the hand stands as large as it does casting. */
    static final float GLOVE_SCALE = 0.8f;
    /**
     * The turn carrying the glove's model onto the grip: the glove's width, little finger to thumb, onto the grip
     * toward the blade; its length, fingers to cuff, back toward the elbow; its back, opposite the palm, onto the
     * blade's far flat.
     */
    static final Quaternionfc GLOVE_ONTO_THE_GRIP = new Quaternionf().setFromNormalized(new Matrix3f(
            new Vector3f(1f, 1f, 0f).normalize(), new Vector3f(1f, -1f, 0f).normalize(), new Vector3f(0f, 0f, -1f)));
    /**
     * The way the forearm runs from the fist in first person, in the sprite: the direction the held sword's
     * first-person transform carries down the screen and out past its right edge, a little toward the eye, so the
     * glove leaves the frame as a vanilla arm does rather than running back at the camera (operator UAT 2026-11-28:
     * the forearm filled the corner of the screen).
     */
    static final Vector3fc FIRST_PERSON_FOREARM = new Vector3f(-0.19f, -0.982f, 0f).normalize();
    /** The turn carrying the glove's model onto the grip in first person: the forearm as above, the palm unchanged. */
    static final Quaternionfc GLOVE_ONTO_THE_GRIP_IN_FIRST_PERSON = new Quaternionf().setFromNormalized(new Matrix3f(
            new Vector3f(FIRST_PERSON_FOREARM).cross(new Vector3f(0f, 0f, -1f)), FIRST_PERSON_FOREARM,
            new Vector3f(0f, 0f, -1f)));

    private ShotelGrip() {
    }

    /**
     * Turns a pose at the shotel's item model onto the glove's model standing round the grip.
     *
     * @param poseStack   the pose stack, at the shotel's item model
     * @param firstPerson whether the hand draws in first person, its forearm leaving the frame
     */
    public static void turnTheHandOntoTheGrip(PoseStack poseStack, boolean firstPerson) {
        poseStack.translate(GRIP.x() / PIXELS, GRIP.y() / PIXELS, GRIP.z() / PIXELS);
        poseStack.rotate(firstPerson ? GLOVE_ONTO_THE_GRIP_IN_FIRST_PERSON : GLOVE_ONTO_THE_GRIP);
        poseStack.scale(GLOVE_SCALE, GLOVE_SCALE, GLOVE_SCALE);
        poseStack.translate(-FIST.x() / PIXELS, -FIST.y() / PIXELS, -FIST.z() / PIXELS);
    }

    /** The shotel's middle in its item model, in blocks, which the turn on the blade's axis runs about. */
    private static final float MIDDLE = 0.5f;
    /**
     * The turn that faces the shotel's hook forward: half a turn about the line from its grip to its tip, the
     * sprite's diagonal (operator UAT 2026-11-28: the blade faced backwards).
     */
    static final Quaternionfc HOOK_FORWARD = new Quaternionf().rotationAxis((float) Math.PI,
            new Vector3f(1f, 1f, 0f).normalize());

    /**
     * Turns the shotel on its blade's axis so its hook faces forward: a pose at the shotel's item model onto the
     * shotel's own model, at full size whatever the hold has formed, since the growth front alone grows it.
     * decision blade-forms-a-bone-shotel-in-hand
     * decision blade-shotel-grows-diagonally-out-of-its-handle
     *
     * @param poseStack the pose stack, at the shotel's item model
     */
    public static void turnTheHookForward(PoseStack poseStack) {
        poseStack.translate(MIDDLE, MIDDLE, MIDDLE);
        poseStack.rotate(HOOK_FORWARD);
        poseStack.translate(-MIDDLE, -MIDDLE, -MIDDLE);
    }

    /**
     * Where a point of the shotel's sprite stands under a pose at the shotel's own model.
     *
     * @param poseStack the pose stack, at the shotel's own model
     * @param inSprite  the point in the item model, in pixels
     * @return the point under the pose
     */
    public static Vector3f drawnAt(PoseStack poseStack, Vector3fc inSprite) {
        return poseStack.last().pose().transformPosition(new Vector3f(inSprite).div(PIXELS));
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
