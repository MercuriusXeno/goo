package com.mercuriusxeno.goo.client.particle;

import com.mercuriusxeno.goo.client.ability.ShotelScatters;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/**
 * One piece of a dismissed Blade shotel: a piece of the shotel's own bone_shotel sprite, a quarter of it on each
 * side as an item breaking bursts into pieces of its sprite, drawn in the sprite's own colors; drifting out from
 * where it spawned along the shotel, then pulled in to the palm, placed every rendered frame by the frame's partial
 * tick with the palm read where it stands that frame, and shrinking into the palm as it arrives.
 * decision blade-shotel-scatters-into-bone-and-pulls-into-the-palm
 */
public final class ScatteredBoneParticle extends SingleQuadParticle {

    /** The pieces' tint: none, so they draw in the sprite's own colors. */
    static final float PIECE_TINT = 1f;
    /** A piece's side against its sprite's, as vanilla's item break pieces cut them. */
    private static final float PIECES_ACROSS = 4f;
    /** The furthest a piece's corner starts into its sprite, in pieces, so the piece stays inside. */
    private static final float PIECE_OFFSET_RANGE = PIECES_ACROSS - 1f;
    /** A piece's size against a fresh particle's, halved as vanilla's item break pieces are. */
    private static final float PIECE_SIZE_SHARE = 0.5f;
    /** Where each of the piece's edges stands in {@link #pieceOf}'s answer. */
    private static final int U0 = 0;
    private static final int U1 = 1;
    private static final int V0 = 2;
    private static final int V1 = 3;

    /** Where the palm the piece pulls in to stands at a frame's partial tick. */
    @FunctionalInterface
    public interface PalmPlace {

        /**
         * @param partialTick the frame's partial tick
         * @return where the palm stands
         */
        Vec3 at(float partialTick);
    }

    private final Vec3 spawn;
    private final Vec3 outward;
    private final double arrivalAge;
    private final PalmPlace palm;
    private final float wholeSize;
    private final float[] piece;
    private final Layer layer;

    /**
     * Spawns a piece of the shotel.
     *
     * @param level      the client level
     * @param sprite     the shotel's bone_shotel sprite
     * @param spawn      where it spawns along the shotel
     * @param outward    the way it drifts, a unit vector
     * @param arrivalAge the age it arrives at the palm, in ticks
     * @param palm       where the palm stands each frame
     */
    public ScatteredBoneParticle(ClientLevel level, TextureAtlasSprite sprite, Vec3 spawn, Vec3 outward,
                                 double arrivalAge, PalmPlace palm) {
        super(level, spawn.x, spawn.y, spawn.z, 0, 0, 0, sprite);
        this.spawn = spawn;
        this.outward = outward;
        this.arrivalAge = arrivalAge;
        this.palm = palm;
        this.quadSize *= PIECE_SIZE_SHARE;
        this.wholeSize = this.quadSize;
        this.piece = pieceOf(sprite.getU0(), sprite.getU1(), sprite.getV0(), sprite.getV1(),
                this.random.nextFloat() * PIECE_OFFSET_RANGE, this.random.nextFloat() * PIECE_OFFSET_RANGE);
        this.layer = Layer.bySprite(sprite);
        this.lifetime = (int) Math.ceil(arrivalAge);
        this.hasPhysics = false;
        this.gravity = 0f;
        setColor(PIECE_TINT, PIECE_TINT, PIECE_TINT);
    }

    /**
     * The region of a sprite one piece draws: a quarter of it on each side, its corner the given number of quarters
     * into the sprite, as vanilla's item break pieces cut theirs.
     *
     * @param spriteU0 the sprite's least u on the atlas
     * @param spriteU1 the sprite's greatest u on the atlas
     * @param spriteV0 the sprite's least v on the atlas
     * @param spriteV1 the sprite's greatest v on the atlas
     * @param uo       how far across the piece's corner stands, in quarters, 0 to 3
     * @param vo       how far down the piece's corner stands, in quarters, 0 to 3
     * @return the piece's u0, u1, v0 and v1 on the atlas
     */
    static float[] pieceOf(float spriteU0, float spriteU1, float spriteV0, float spriteV1, float uo, float vo) {
        return new float[] {
            Mth.lerp((uo + 1f) / PIECES_ACROSS, spriteU0, spriteU1), Mth.lerp(uo / PIECES_ACROSS, spriteU0, spriteU1),
            Mth.lerp(vo / PIECES_ACROSS, spriteV0, spriteV1), Mth.lerp((vo + 1f) / PIECES_ACROSS, spriteV0, spriteV1),
        };
    }

    /** Ages the piece and keeps its place for the particle engine's culling; each frame places it afresh. */
    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        if (this.age++ >= this.lifetime) {
            this.remove();
            return;
        }
        Vec3 at = ShotelScatters.pathAt(spawn, outward, palm.at(0f), this.age, arrivalAge);
        this.setPos(at.x, at.y, at.z);
    }

    /**
     * Draws the piece where its path stands this frame, toward the palm where it stands this frame.
     *
     * @param reusedState the reusable render state for quad particles
     * @param camera      the active camera
     * @param rotation    the camera-facing rotation
     * @param partialTick the frame's partial tick
     */
    @Override
    protected void extractRotatedQuad(QuadParticleRenderState reusedState, Camera camera, Quaternionf rotation,
                                      float partialTick) {
        double age = this.age + partialTick;
        Vec3 at = ShotelScatters.pathAt(spawn, outward, palm.at(partialTick), age, arrivalAge);
        this.quadSize = wholeSize * ShotelScatters.sizeAt(age, arrivalAge);
        Vec3 cameraPos = camera.position();
        this.extractRotatedQuad(reusedState, rotation, (float) (at.x - cameraPos.x), (float) (at.y - cameraPos.y),
                (float) (at.z - cameraPos.z), partialTick);
    }

    @Override
    public Layer getLayer() {
        return layer;
    }

    @Override
    protected float getU0() {
        return piece[U0];
    }

    @Override
    protected float getU1() {
        return piece[U1];
    }

    @Override
    protected float getV0() {
        return piece[V0];
    }

    @Override
    protected float getV1() {
        return piece[V1];
    }
}
