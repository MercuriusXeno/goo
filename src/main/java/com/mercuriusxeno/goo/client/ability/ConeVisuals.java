package com.mercuriusxeno.goo.client.ability;

import org.jspecify.annotations.Nullable;
import java.util.Map;

/**
 * The client's one registry of spray visuals, each under its ability's id, so whatever casts a spray, the glove or
 * a nozzle, hands the ability's visual the cone it pours through. Each visual takes its pour at its own cadence: a
 * visual drawing a standing shape takes the cone every frame, and one spawning puffs, lines or motes takes it every
 * client tick, so a caster pouring from outside the visual's own hold, as the sprayer does, pours at that cadence.
 * decision spray-abilities-render-procedurally-bound-to-their-cone
 * decision cone-style-abilities-are-reviewed-for-consistency
 * decision if-it-sprays-the-sprayer-sprays-it
 */
public final class ConeVisuals {

    /** How often a visual takes the cone it pours through. */
    public enum Cadence {
        /** Every frame drawn, its standing shape read again from that frame's cone. */
        EACH_FRAME,
        /** Every client tick, each pour spawning that tick's share. */
        EACH_TICK
    }

    private static final String COLD_ID = "goo:frost_cold";
    private static final String GUST_ID = "goo:typhoon_gust";
    private static final String VACUUM_ID = "goo:void_vacuum";

    private static final Map<String, Registered> VISUALS = Map.ofEntries(
            visual(FireStream.FLAMES_ID, Cadence.EACH_FRAME, cone -> {
                FireStream.pour(cone);
                HeatWaveEffect.pour(cone);
            }),
            visual(COLD_ID, Cadence.EACH_TICK, cone -> WindLines.blowLocal(COLD_ID, cone)),
            visual(GUST_ID, Cadence.EACH_TICK, cone -> WindLines.blowLocal(GUST_ID, cone)),
            visual(VACUUM_ID, Cadence.EACH_TICK, cone -> WindLines.blowLocal(VACUUM_ID, cone)),
            visual(PetrifyFog.PETRIFY_ID, Cadence.EACH_TICK, PetrifyFog::pour),
            visual(HealVisual.HEAL_ID, Cadence.EACH_TICK, HealVisual::drawFogLocal),
            visual(MiasmaVortex.DRAIN_ID, Cadence.EACH_FRAME, MiasmaVortex::pour),
            visual(GrowthBreeze.GROWTH_ID, Cadence.EACH_FRAME, GrowthBreeze::pour),
            visual(SignalRings.TICK_ID, Cadence.EACH_FRAME, SignalRings::pour),
            visual(BoreDrill.BORE_ID, Cadence.EACH_FRAME, BoreDrill::pour),
            visual(GnatSeek.DECAY_ID, Cadence.EACH_TICK, GnatSeek::pour),
            visual(StreamMotes.MYCOSIS_ID, Cadence.EACH_TICK, StreamMotes::pour));

    private ConeVisuals() {
    }

    /**
     * A visual and the cadence it takes its pour at.
     *
     * @param cadence how often it takes the cone
     * @param visual  the visual
     */
    private record Registered(Cadence cadence, ConeVisual visual) {
    }

    private static Map.Entry<String, Registered> visual(String abilityId, Cadence cadence, ConeVisual visual) {
        return Map.entry(abilityId, new Registered(cadence, visual));
    }

    /**
     * The visual an ability draws from its cone.
     *
     * @param abilityId the ability's id
     * @return the visual, or null for an ability no cone visual draws
     */
    public static @Nullable ConeVisual visualFor(String abilityId) {
        Registered registered = VISUALS.get(abilityId);
        return registered == null ? null : registered.visual();
    }

    /**
     * Hands an ability's visual the cone it pours through this frame.
     *
     * @param abilityId the ability's id
     * @param cone      the cone poured through
     */
    public static void pour(String abilityId, SprayCone cone) {
        ConeVisual visual = visualFor(abilityId);
        if (visual != null) {
            visual.pour(cone);
        }
    }

    /**
     * Hands an ability's visual the cone it pours through where the visual takes its pour at this cadence, so a
     * caster pouring at both cadences hands each visual its cone as often as the visual takes it.
     *
     * @param cadence   the cadence this pour runs at
     * @param abilityId the ability's id
     * @param cone      the cone poured through
     */
    public static void pourAt(Cadence cadence, String abilityId, SprayCone cone) {
        Registered registered = VISUALS.get(abilityId);
        if (registered != null && registered.cadence() == cadence) {
            registered.visual().pour(cone);
        }
    }
}
