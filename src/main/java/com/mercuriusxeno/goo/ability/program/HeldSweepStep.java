package com.mercuriusxeno.goo.ability.program;

import com.mercuriusxeno.goo.network.HeldSweepPayload;
import com.mercuriusxeno.goo.type.GooTypeDefinition;
import net.minecraft.resources.ResourceKey;
import java.util.List;
import java.util.function.Consumer;

/**
 * A step that sweeps: Scry sends overlapping pulses at its own pace, one
 * payload for each live pulse each tick, which the caster's client draws
 * through the one held-sweep visual. Glimmer and Magnet left the sweep for
 * the slimy foot.
 * decision held-sweeps-share-one-fast-shell-visual
 * decision glimmer-blob-reaches-a-slimy-foot-toward-the-nearest-gem-ore
 */
public interface HeldSweepStep extends Step {

    /**
     * The sweep's pace.
     *
     * @return the pace
     */
    HeldSweepPace pace();

    /**
     * The goo type whose colors tint the sweep.
     *
     * @return the goo type
     */
    ResourceKey<GooTypeDefinition> goo();

    /**
     * Whether the sweep's fronts outline the mobs they cross on the caster's
     * client.
     *
     * @return true for a sweep that paints mobs
     */
    default boolean paintsMobs() {
        return false;
    }

    /**
     * The payload drawing one live pulse on one tick.
     *
     * @param pulse    the pulse
     * @param gameTime the game time
     * @return the payload for the caster's client
     */
    default HeldSweepPayload sweepOf(HeldSweepPulses.Pulse pulse, long gameTime) {
        HeldSweepPace pace = pace();
        return new HeldSweepPayload(pulse.id(), pulse.origin(), (float) pace.radiusAt(pulse.ageAt(gameTime)),
                (float) pace.range(), (float) pace.blocksATick(), goo(), paintsMobs());
    }

    /**
     * Sends the caster's client one payload for each live pulse on a tick.
     *
     * @param pulses   the live pulses
     * @param gameTime the game time
     * @param send     sends a payload to the caster's client
     */
    default void sendSweeps(List<HeldSweepPulses.Pulse> pulses, long gameTime, Consumer<HeldSweepPayload> send) {
        HeldSweepSections.profiled(HeldSweepSections.PAYLOAD_SENDS,
                () -> pulses.forEach(pulse -> send.accept(sweepOf(pulse, gameTime))));
    }
}
