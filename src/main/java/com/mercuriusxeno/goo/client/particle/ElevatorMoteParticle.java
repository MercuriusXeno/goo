package com.mercuriusxeno.goo.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;
import org.jspecify.annotations.Nullable;

/**
 * A glowing mote in the purple of the alien elevator's glow, flying straight along the elevator's push at the pace
 * it was given, never slowing, veering or twisting, and fading out over the last of its life as it reaches the end
 * of the run its streamer sizes its lifetime to.
 * decision alien-elevator-streams-its-own-motes-along-its-push
 */
public final class ElevatorMoteParticle extends DriftingGlowParticle {

    private static final float START_ALPHA = 0.9f;
    /** The share of its life a mote has lived when it starts to fade. */
    private static final float FADE_FROM = 0.8f;
    /** The alien elevator's core glow, #aa9eff; friction 1, so it keeps its pace. */
    private static final Look MOTE = new Look(1f, 0.02f, 20, 1, 0.05f, 0.03f,
            new float[] {0.667f, 0.620f, 1.0f}, START_ALPHA);

    private ElevatorMoteParticle(ClientLevel level, double[] position, double[] velocity, SpriteSet sprites) {
        super(level, position, velocity, sprites, MOTE);
    }

    /** Fades the mote out over the last of its life. */
    @Override
    public void tick() {
        super.tick();
        float fading = Math.max(0f, (lifeProgress() - FADE_FROM) / (1f - FADE_FROM));
        this.alpha = START_ALPHA * (1f - fading);
    }

    /**
     * Creates elevator motes from the simple particle type, keeping the velocity the elevator gave each one.
     */
    public static class Provider implements ParticleProvider<SimpleParticleType> {

        private final SpriteSet sprites;

        /**
         * Creates a provider over the mote's sprite set.
         *
         * @param sprites the sprite set from elevator_mote.json
         */
        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public @Nullable ElevatorMoteParticle createParticle(SimpleParticleType type, ClientLevel level,
                                                             double x, double y, double z,
                                                             double xSpeed, double ySpeed, double zSpeed,
                                                             RandomSource random) {
            return new ElevatorMoteParticle(level, new double[] {x, y, z}, new double[] {xSpeed, ySpeed, zSpeed},
                    sprites);
        }
    }
}
