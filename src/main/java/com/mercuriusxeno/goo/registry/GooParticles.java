package com.mercuriusxeno.goo.registry;

import com.mercuriusxeno.goo.Goo;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Registers custom particle types for the goo mod.
 */
public class GooParticles {

    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
        DeferredRegister.create(Registries.PARTICLE_TYPE, Goo.MODID);

    /** Gravity-affected spark particle for crucible rod-contact effects. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> GOO_SPARK =
        PARTICLE_TYPES.register("goo_spark", () -> new SimpleParticleType(false));

    /**
     * A drifting mote of spores, the particle Mycosis sprays along its cone
     * and bursts from a spored corpse (decision mycosis-spore-stream-buds-and-poisons).
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SPORE =
        PARTICLE_TYPES.register("spore", () -> new SimpleParticleType(false));

    /**
     * A rotting gnat darting in Decay's swarm, the particle its stream sprays
     * along the cone (decision decay-gnats-degrade-each-block-once).
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> GNAT =
        PARTICLE_TYPES.register("gnat", () -> new SimpleParticleType(false));

    /**
     * Goop's spray drip: the mod's blocky goo drip in slime greens, flying
     * its arc until it strikes, where it splats and the coat lands.
     * goop-and-slick-spray-throws-goo-drips-that-splat
     * goop-sprays-a-slime-colored-mist
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> GOOP_SPRAY_DRIP =
        PARTICLE_TYPES.register("goop_spray_drip", () -> new SimpleParticleType(false));

    /**
     * Slick's spray drip: the mod's blocky goo drip in the blue slime of
     * Slick's texture, flying its arc until it strikes, where it splats and the film lands.
     * goop-and-slick-spray-throws-goo-drips-that-splat
     * slick-spray-takes-its-blue-slime-texture-colors
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SLICK_SPRAY_DRIP =
        PARTICLE_TYPES.register("slick_spray_drip", () -> new SimpleParticleType(false));

    /**
     * Molten's spray drip: the mod's blocky goo drip in blaze's oranges,
     * flying its arc until it strikes a block's top or a lava source's
     * surface, where it splats and the molten goo lands.
     * molten-is-a-goopy-spray-that-turns-stone-below-it-to-lava
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> MOLTEN_SPRAY_DRIP =
        PARTICLE_TYPES.register("molten_spray_drip", () -> new SimpleParticleType(false));

    /**
     * Shatter's spray drip: the mod's blocky goo drip in crystal's blues,
     * flying its arc until it strikes a block's top, where it splats and the
     * shatter goo lands.
     * shatter-is-splattered-goo-and-shards-form-over-the-splatters
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SHATTER_SPRAY_DRIP =
        PARTICLE_TYPES.register("shatter_spray_drip", () -> new SimpleParticleType(false));

    /**
     * Creep's spray drip: the mod's blocky goo drip in sculk's teals, flying
     * its arc until it strikes a block's top, where it splats and the Creep
     * goo lands.
     * host-and-spores-combine-into-one-residual
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> CREEP_SPRAY_DRIP =
        PARTICLE_TYPES.register("creep_spray_drip", () -> new SimpleParticleType(false));

    /**
     * Rime's spray drip: the mod's blocky goo drip in frost's pale blues,
     * flying its arc until it strikes a block's top, where it splats and the
     * Rime goo lands.
     * iceborn-is-dropped-for-rime-a-frost-goo-that-keeps-what-is-around-it-frozen
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RIME_SPRAY_DRIP =
        PARTICLE_TYPES.register("rime_spray_drip", () -> new SimpleParticleType(false));

    /**
     * Wisps' spray drip: the mod's blocky goo drip in glow's golds, flying
     * its arc until it strikes a block's top, where it splats and the Wisps
     * goo lands.
     * glow-world-goo-is-named-wisps-and-takes-the-holds-place
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> WISPS_SPRAY_DRIP =
        PARTICLE_TYPES.register("wisps_spray_drip", () -> new SimpleParticleType(false));

    /**
     * Leech's spray drip: the mod's blocky goo drip in hex's violets, flying
     * its arc until it strikes a block's top, where it splats and the Leech
     * goo lands.
     * leech-goo-slows-what-it-catches-and-the-spirits-damage-it
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> LEECH_SPRAY_DRIP =
        PARTICLE_TYPES.register("leech_spray_drip", () -> new SimpleParticleType(false));

    /**
     * Updraft's spray drip: the mod's blocky goo drip in typhoon's pale
     * greens, flying its arc until it strikes a block's top, where it splats
     * and the Updraft goo lands.
     * updraft-is-typhoons-world-goo-that-lifts-the-entities-above-it
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> UPDRAFT_SPRAY_DRIP =
        PARTICLE_TYPES.register("updraft_spray_drip", () -> new SimpleParticleType(false));

    /**
     * Nectar's spray drip: the mod's blocky goo drip in jelly's oranges,
     * flying its arc until it strikes a block's top, where it splats and the
     * Nectar goo lands.
     * nectar-is-sprayed-goo-with-a-guided-throw-near-a-mob
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> NECTAR_SPRAY_DRIP =
        PARTICLE_TYPES.register("nectar_spray_drip", () -> new SimpleParticleType(false));

    /**
     * Signal's spray drip: the mod's blocky goo drip in pulse's reds, flying
     * its arc until it strikes a block's top, where it splats and the Signal
     * goo lands.
     * extend-is-dropped-for-signal-an-in-world-pulse-goo
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SIGNAL_SPRAY_DRIP =
        PARTICLE_TYPES.register("signal_spray_drip", () -> new SimpleParticleType(false));

    /**
     * Spikes' spray drip: the mod's blocky goo drip in metal's silvers,
     * flying its arc until it strikes a block's top, where it splats and the
     * Spikes goo lands.
     * spikes-is-a-coat-of-metal-goo-that-impales-what-walks-on-it
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SPIKES_SPRAY_DRIP =
        PARTICLE_TYPES.register("spikes_spray_drip", () -> new SimpleParticleType(false));

    /**
     * Spurs' spray drip: the mod's blocky goo drip in osseous's bone ivories,
     * flying its arc until it strikes a block's top, where it splats and the
     * Spurs goo lands.
     * spurs-shoots-bone-spikes-at-walkers
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SPURS_SPRAY_DRIP =
        PARTICLE_TYPES.register("spurs_spray_drip", () -> new SimpleParticleType(false));

    /**
     * Infest's spray drip: the mod's blocky goo drip in zombie's greens and meat browns,
     * flying its arc until it strikes a block's top, where it splats and the
     * Infest goo lands.
     * infest-is-nethers-goo-the-decay-effect-localized-around-the-goo
     * zombie-goo-is-the-undead-and-takes-the-decay-abilities
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> INFEST_SPRAY_DRIP =
        PARTICLE_TYPES.register("infest_spray_drip", () -> new SimpleParticleType(false));

    /**
     * Nitro's spray drip: the mod's blocky goo drip in unstable's greens,
     * flying its arc until it strikes a block's top, where it splats and the
     * Nitro goo lands.
     * nitro-is-unstables-goo-that-explodes-in-a-chain-by-its-quantity
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> NITRO_SPRAY_DRIP =
        PARTICLE_TYPES.register("nitro_spray_drip", () -> new SimpleParticleType(false));

    /**
     * Vines' spray drip: the mod's blocky goo drip in leaf's greens, flying
     * its arc until it strikes a block's top, where it splats and the Vines
     * goo lands.
     * vines-is-sprayed-slime-that-entangles-what-tries-to-cross
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> VINES_SPRAY_DRIP =
        PARTICLE_TYPES.register("vines_spray_drip", () -> new SimpleParticleType(false));


    /**
     * Gloom's spray drip: the mod's blocky goo drip in nether's maroons,
     * flying its arc until it strikes a block's top, where it splats and the
     * Gloom goo lands.
     * gloom-spawns-regardless-of-light-and-mobs-on-it-ignore-daylight
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> GLOOM_SPRAY_DRIP =
        PARTICLE_TYPES.register("gloom_spray_drip", () -> new SimpleParticleType(false));

    /**
     * Stitch's spray drip: the mod's blocky goo drip in yarn's tans, flying
     * its arc until it strikes a block's top, where it splats and the Stitch
     * goo lands.
     * stitch-is-yarns-residual-that-turns-slimes-into-passive-mobs
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> STITCH_SPRAY_DRIP =
        PARTICLE_TYPES.register("stitch_spray_drip", () -> new SimpleParticleType(false));

    /**
     * Phase's spray drip: the mod's blocky goo drip in quantum's blues,
     * flying its arc until it strikes a block's top, where it splats and the
     * Phase goo lands.
     * phase-goo-puts-what-stands-in-it-out-of-phase
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> PHASE_SPRAY_DRIP =
        PARTICLE_TYPES.register("phase_spray_drip", () -> new SimpleParticleType(false));

    /**
     * Mortar's spray drip: the mod's blocky goo drip in rock's gray and
     * brown, flying its arc until it strikes a block, where it splats and the
     * Mortar goo lands.
     * mortar-is-rocks-residual-a-petrification-and-hardening-goo
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> MORTAR_SPRAY_DRIP =
        PARTICLE_TYPES.register("mortar_spray_drip", () -> new SimpleParticleType(false));

    /**
     * Dowsing's spray drip: the mod's blocky goo drip in Astral's starlight
     * and night blue, flying its arc until it strikes, where it splats and the
     * Dowsing goo lands.
     * astral-world-goo-is-dowsing-an-x-ray-of-ore
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> DOWSING_SPRAY_DRIP =
        PARTICLE_TYPES.register("dowsing_spray_drip", () -> new SimpleParticleType(false));

    /**
     * Ooze's spray drip: the mod's blocky goo drip in xeno's slates, flying
     * its arc until it strikes, where it splats and the Ooze goo lands.
     * ooze-is-xenos-world-goo-that-turns-slimes-into-random-hostiles
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> OOZE_SPRAY_DRIP =
        PARTICLE_TYPES.register("ooze_spray_drip", () -> new SimpleParticleType(false));

    /**
     * Dregs' spray drip: the mod's blocky goo drip in Dire's colours, flying its arc until it strikes, where it
     * splats and the Dregs goo lands.
     * dregs-is-dires-residual-a-passive-doom
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> DREGS_SPRAY_DRIP =
        PARTICLE_TYPES.register("dregs_spray_drip", () -> new SimpleParticleType(false));

    /**
     * A snowflake crystal flitting weightlessly along Cold's wind (decision
     * cold-streams-wind-lines-and-snowflakes).
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SNOWFLAKE =
        PARTICLE_TYPES.register("snowflake", () -> new SimpleParticleType(false));

    /**
     * The particle an ability's explosion names in place of vanilla's
     * explosion particles; its client provider spawns nothing, so the goo
     * type's own burnout explosion is the one seen (decision
     * elemental-explosion-per-type).
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SILENT_BLAST =
        PARTICLE_TYPES.register("silent_blast", () -> new SimpleParticleType(false));

    /** Color-tinted bubble particle spawned during goo extraction. */
    public static final DeferredHolder<ParticleType<?>, ParticleType<ColorParticleOption>> GOO_BUBBLE =
        PARTICLE_TYPES.register("goo_bubble", GooParticles::colorParticleType);

    /** The trail-drip: 2x3 slime drip shed by thrown goo mid-flight. */
    public static final DeferredHolder<ParticleType<?>, ParticleType<ColorParticleOption>> TRAIL_DRIP =
        PARTICLE_TYPES.register("trail_drip", GooParticles::colorParticleType);

    /** Brief splat when a trail-drip hits the ground. */
    public static final DeferredHolder<ParticleType<?>, ParticleType<ColorParticleOption>> TRAIL_DRIP_LAND =
        PARTICLE_TYPES.register("trail_drip_land", GooParticles::colorParticleType);

    /**
     * The splat-drip: the trail-drip's drop, hanging from a goo splat on a
     * struck mob before it falls (decision splat-holds-then-dissolves-dripping).
     */
    public static final DeferredHolder<ParticleType<?>, ParticleType<ColorParticleOption>> SPLAT_DRIP =
        PARTICLE_TYPES.register("splat_drip", GooParticles::colorParticleType);

    /** Radial gradient fog puff for goo flight trails. */
    public static final DeferredHolder<ParticleType<?>, ParticleType<ColorParticleOption>> GOO_FOG =
        PARTICLE_TYPES.register("goo_fog", GooParticles::colorParticleType);

    /**
     * The restore mote: a soft glow drifting upward, sprayed along
     * Heal's stream and its restoration wave rings.
     * vitality-waves-regenerate-and-court
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RESTORE_MOTE =
        PARTICLE_TYPES.register("restore_mote", () -> new SimpleParticleType(false));

    /**
     * The light mote: a mote of glow's warm light rising gently out of
     * Laser's beam.
     * sunbeam-sheds-motes-rising-from-the-beam
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> LIGHT_MOTE =
        PARTICLE_TYPES.register("light_mote", () -> new SimpleParticleType(false));

    /**
     * The homing mote: a mote of jelly goo homing on a target the client
     * reads each tick: Reserve's life drawn into the glove, and Heal's
     * goo homing from the glove onto each thing it heals.
     * reserve-hearts-sit-behind-the-bar
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> VITAL_MOTE =
        PARTICLE_TYPES.register("vital_mote", () -> new SimpleParticleType(false));

    /**
     * The void mote: a violet mote of void floating slowly up off the floor
     * along a Zone room's walls as the room gains a full block.
     * full-block-growth-wubs-and-raises-void-motes
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> VOID_MOTE =
        PARTICLE_TYPES.register("void_mote", () -> new SimpleParticleType(false));

    /**
     * The elevator mote: a glowing mote in the alien elevator's purple, flying straight along its push to the end
     * of the area it covers.
     * alien-elevator-streams-its-own-motes-along-its-push
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> ELEVATOR_MOTE =
        PARTICLE_TYPES.register("elevator_mote", () -> new SimpleParticleType(false));

    /**
     * The hex wisp: a wisp of drawn life in hex purple, scattering off a
     * victim then curling home to whoever it heals: Leech goo's splashes and
     * Drain's trickle.
     * lifetap-trades-regen-for-leech
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> HEX_WISP =
        PARTICLE_TYPES.register("hex_wisp", () -> new SimpleParticleType(false));

    /**
     * The hex glyph: an enchanting glyph in hex purple flying into Enchant's
     * and Fuse's tomes.
     * enchant-book-with-a-purple-afterimage
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> HEX_GLYPH =
        PARTICLE_TYPES.register("hex_glyph", () -> new SimpleParticleType(false));

    /**
     * The fog: a faint pink puff, many of which fill Heal's cone
     * while held.
     * vitality-waves-regenerate-and-court
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> VITAL_FOG =
        PARTICLE_TYPES.register("vital_fog", () -> new SimpleParticleType(false));

    /**
     * The healing star: bonemeal's star in pink, played on each thing Heal heals.
     * vitality-waves-regenerate-and-court
     */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> VITAL_STAR =
        PARTICLE_TYPES.register("vital_star", () -> new SimpleParticleType(false));

    /**
     * Creates a non-syncing ParticleType that carries RGB color data.
     *
     * @return the configured color particle type
     */
    private static ParticleType<ColorParticleOption> colorParticleType() {
        return new ParticleType<>(false) {
            @Override
            public MapCodec<ColorParticleOption> codec() {
                return ColorParticleOption.codec(this);
            }

            @Override
            public StreamCodec<? super RegistryFriendlyByteBuf, ColorParticleOption> streamCodec() {
                return ColorParticleOption.streamCodec(this);
            }
        };
    }
}
