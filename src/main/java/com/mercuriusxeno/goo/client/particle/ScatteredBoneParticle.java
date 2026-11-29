package com.mercuriusxeno.goo.client.particle;

import com.mercuriusxeno.goo.client.ability.ShotelScatters;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/**
 * One piece of a dismissed Blade shotel: the bone block's break particle, drifting out from where it spawned along
 * the shotel, then pulled in to the palm, placed every rendered frame by the frame's partial tick with the palm read
 * where it stands that frame, and shrinking into the palm as it arrives.
 * decision blade-shotel-scatters-into-bone-and-pulls-into-the-palm
 */
public final class ScatteredBoneParticle extends TerrainParticle {

    /** Where the palm the bone pulls in to stands at a frame's partial tick. */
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

    /**
     * Spawns a piece of bone.
     *
     * @param level      the client level
     * @param spawn      where it spawns along the shotel
     * @param outward    the way it drifts, a unit vector
     * @param arrivalAge the age it arrives at the palm, in ticks
     * @param palm       where the palm stands each frame
     */
    public ScatteredBoneParticle(ClientLevel level, Vec3 spawn, Vec3 outward, double arrivalAge, PalmPlace palm) {
        super(level, spawn.x, spawn.y, spawn.z, 0, 0, 0, Blocks.BONE_BLOCK.defaultBlockState());
        this.spawn = spawn;
        this.outward = outward;
        this.arrivalAge = arrivalAge;
        this.palm = palm;
        this.wholeSize = this.quadSize;
        this.lifetime = (int) Math.ceil(arrivalAge);
        this.hasPhysics = false;
        this.gravity = 0f;
    }

    /** Ages the bone and keeps its place for the particle engine's culling; each frame places it afresh. */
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
     * Draws the bone where its path stands this frame, toward the palm where it stands this frame.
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
}
