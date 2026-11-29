package com.mercuriusxeno.goo.client.particle;

import org.junit.jupiter.api.Test;
import java.util.Random;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A dismissed shotel's pieces are pieces of its own bone_shotel sprite, a quarter of the sprite on each side as an
 * item breaking bursts into pieces of its sprite, drawn in the sprite's own colors.
 * decision blade-shotel-scatters-into-bone-and-pulls-into-the-palm
 */
class ScatteredBoneParticleTest {

    private static final float DELTA = 1e-6f;
    /** The shotel sprite's place on the item atlas, as any atlas might lay it. */
    private static final float SPRITE_U0 = 0.25f;
    private static final float SPRITE_U1 = 0.28125f;
    private static final float SPRITE_V0 = 0.5f;
    private static final float SPRITE_V1 = 0.53125f;

    @Test
    void eachPieceIsAQuarterOfTheSpriteInsideIt() {
        Random random = new Random(7);
        for (int seed = 0; seed < 500; seed++) {
            float[] uv = ScatteredBoneParticle.pieceOf(SPRITE_U0, SPRITE_U1, SPRITE_V0, SPRITE_V1,
                    random.nextFloat() * 3f, random.nextFloat() * 3f);
            float lowU = Math.min(uv[0], uv[1]);
            float highU = Math.max(uv[0], uv[1]);
            float lowV = Math.min(uv[2], uv[3]);
            float highV = Math.max(uv[2], uv[3]);
            assertTrue(lowU >= SPRITE_U0 - DELTA && highU <= SPRITE_U1 + DELTA, "u should stay inside the sprite");
            assertTrue(lowV >= SPRITE_V0 - DELTA && highV <= SPRITE_V1 + DELTA, "v should stay inside the sprite");
            assertEquals((SPRITE_U1 - SPRITE_U0) / 4f, highU - lowU, DELTA, "a quarter of the sprite across");
            assertEquals((SPRITE_V1 - SPRITE_V0) / 4f, highV - lowV, DELTA, "a quarter of the sprite down");
        }
    }

    @Test
    void piecesDrawInTheSpritesOwnColors() {
        assertEquals(1f, ScatteredBoneParticle.PIECE_TINT, DELTA);
    }
}
