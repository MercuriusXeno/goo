package com.mercuriusxeno.goo.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The hand round Blade's shotel stands as a hand round a sword's grip in the shotel's sprite: the fist on the grip,
 * the forearm running back toward the sprite's lower right, the corner a held sword's transforms carry toward the
 * elbow, and the palm facing the blade's flat.
 * decision blade-forms-a-bone-shotel-in-hand
 */
class ShotelGripTest {

    private static final float DELTA = 1e-4f;
    /** The glove's cuff's middle, the forearm's far end from the fingers, in the glove's pixels. */
    private static final Vector3f CUFF = new Vector3f(8f, 11f, 8f);

    @Test
    void theFistClosesOnTheGrip() {
        Vector3f fist = ShotelGrip.inTheShotel(ShotelGrip.FIST);
        assertEquals(0f, fist.distance(new Vector3f(ShotelGrip.GRIP)), DELTA);
    }

    @Test
    void theForearmRunsBackTowardTheElbowSquareToTheGrip() {
        Vector3f forearm = ShotelGrip.inTheShotel(CUFF).sub(ShotelGrip.inTheShotel(new Vector3f(8f, 0.5f, 8f)));
        assertTrue(forearm.x > 0f && forearm.y < 0f, "the forearm should run toward the sprite's lower right, runs "
                + forearm);
        assertEquals(0f, forearm.dot(new Vector3f(1f, 1f, 0f)), DELTA, "the forearm should stand square to the grip");
        assertEquals(0f, forearm.z, DELTA, "the forearm should lie in the blade's plane");
    }

    @Test
    void inFirstPersonTheForearmRunsDownTheSpriteOutOfTheFrame() {
        Vector3f forearm = ShotelGrip.GLOVE_ONTO_THE_GRIP_IN_FIRST_PERSON.transform(new Vector3f(0f, 1f, 0f));
        assertTrue(forearm.y < -0.9f, "the first-person forearm should run down the sprite, runs " + forearm);
        assertEquals(0f, forearm.z, DELTA, "the first-person forearm should lie in the sprite's plane");
        Vector3f palm = ShotelGrip.GLOVE_ONTO_THE_GRIP_IN_FIRST_PERSON.transform(new Vector3f(0f, 0f, -1f));
        assertEquals(1f, palm.z, DELTA, "the first-person palm should face the blade's flat, faces " + palm);
    }

    // blade-shotel-grows-diagonally-out-of-its-handle: the shotel draws at full size, its front alone growing it
    @Test
    void theShotelDrawsAtFullSize() {
        PoseStack pose = new PoseStack();
        ShotelGrip.turnTheHookForward(pose);
        Vector3f scale = pose.last().pose().getScale(new Vector3f());

        assertEquals(0f, scale.distance(new Vector3f(1f, 1f, 1f)), DELTA, "the shotel should draw at scale 1, draws "
                + scale);
    }

    // the shotel's hook faces forward: half a turn on the blade's axis, the grip-to-tip diagonal standing still
    @Test
    void theHookTurnsForwardOnTheBladesAxis() {
        Vector3f alongTheBlade = ShotelGrip.HOOK_FORWARD.transform(new Vector3f(1f, 1f, 0f).normalize());
        Vector3f hookSide = ShotelGrip.HOOK_FORWARD.transform(new Vector3f(1f, -1f, 0f).normalize());

        assertEquals(0f, alongTheBlade.distance(new Vector3f(1f, 1f, 0f).normalize()), DELTA);
        assertEquals(0f, hookSide.distance(new Vector3f(-1f, 1f, 0f).normalize()), DELTA,
                "the hook's side should swap to the other side of the blade");
    }

    @Test
    void thePalmFacesTheBladesFlat() {
        Vector3f palm = ShotelGrip.GLOVE_ONTO_THE_GRIP.transform(new Vector3f(0f, 0f, -1f));
        assertEquals(1f, palm.z, DELTA, "the palm should face the blade's near flat, faces " + palm);
    }
}
