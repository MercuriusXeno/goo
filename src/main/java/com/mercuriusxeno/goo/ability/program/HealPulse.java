package com.mercuriusxeno.goo.ability.program;

import com.mercuriusxeno.goo.data.GooFraction;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * The heal step's params: the health one pulse restores, or takes from an
 * undead target, and the ticks between a target's pulses. A target pulses
 * on the first tick a heal reaches it and once each {@code every} ticks
 * after, keeping its own clock, so a mob walking into a held cone is healed
 * at once and every target the cone holds keeps the one pace.
 * diagnose-and-correct-heal-spamming-zombie-noises
 *
 * @param amount         the health one pulse restores
 * @param every          the ticks between a target's pulses
 * @param healthPaysCost whether each point of health the heal restores pays the ability's cost through the host's
 *                       placement price, as Heal pays per point restored; false for a heal the ticks held already
 *                       pay for
 */
public record HealPulse(Expr amount, int every, boolean healthPaysCost) {

    private static final String FIELD_AMOUNT = "amount";
    private static final String FIELD_EVERY = "every";
    private static final String FIELD_HEALTH_PAYS_COST = "health_pays_cost";
    /** The game time each target's next pulse comes due, kept while the target stands, never saved. */
    private static final Map<Entity, Double> NEXT_PULSE = new WeakHashMap<>();
    /** How near a beat's time may fall to a pulse's due time and land it. */
    private static final double DUE_SLACK = 1e-6;

    /**
     * Codec for the step's params.
     */
    public static final MapCodec<HealPulse> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            Expr.CODEC.fieldOf(FIELD_AMOUNT).forGetter(HealPulse::amount),
            Codec.intRange(1, Integer.MAX_VALUE).fieldOf(FIELD_EVERY).forGetter(HealPulse::every),
            // heal-pays-per-health-restored-and-gauge-drained
            Codec.BOOL.optionalFieldOf(FIELD_HEALTH_PAYS_COST, false).forGetter(HealPulse::healthPaysCost)
    ).apply(inst, HealPulse::new));

    /**
     * A heal whose health pays nothing of its own.
     *
     * @param amount the health one pulse restores
     * @param every  the ticks between a target's pulses
     */
    public HealPulse(Expr amount, int every) {
        this(amount, every, false);
    }

    /**
     * Whether a target's pulse comes due on a game tick, starting its next
     * wait when it does: a target no heal has reached pulses at once.
     *
     * @param target the entity the heal reaches
     * @param now    the game tick
     * @return true when the pulse lands this tick
     */
    boolean dueOn(Entity target, long now) {
        return dueOn(target, now, HoldBeat.WHOLE_TICK);
    }

    /**
     * Whether a target's pulse comes due on a beat of a game tick, starting its next wait when it does: the beats
     * divide the wait, so a sprayer's flow pulses a target more often by the same amount.
     * decision flow-halves-a-sprayed-abilitys-interval-each-step
     *
     * @param target the entity the heal reaches
     * @param now    the game tick
     * @param beat   the beat of that tick the heal runs on
     * @return true when the pulse lands this beat
     */
    boolean dueOn(Entity target, long now, HoldBeat beat) {
        double at = now + beat.tickOffset();
        if (at + DUE_SLACK < NEXT_PULSE.getOrDefault(target, at)) {
            return false;
        }
        NEXT_PULSE.put(target, at + beat.divided(every));
        return true;
    }

    /**
     * Heals a living target by a pulse's amount, as far as its missing health and, where the health pays the
     * cost, the player's goo reach: each point restored pays the ability's cost through the host's placement
     * price, so a target at full health pays nothing, and health the player cannot pay for is not restored.
     * heal-pays-per-health-restored-and-gauge-drained
     *
     * @param host   the target's host
     * @param amount the health the pulse restores at most
     */
    void healPaidFor(TargetHost host, float amount) {
        LivingEntity target = host.target();
        PlacementPrice price = healthPaysCost ? host.placementPrice() : PlacementPrice.FREE;
        GooFraction perPoint = price.placementShare(1);
        float missing = Math.max(0, target.getMaxHealth() - target.getHealth());
        float points = price.affordablePoints(perPoint, Math.min(amount, missing));
        if (points <= 0) {
            return;
        }
        float before = target.getHealth();
        target.heal(points);
        price.pay(PlacementPrice.pointsPriced(perPoint, target.getHealth() - before));
    }
}
