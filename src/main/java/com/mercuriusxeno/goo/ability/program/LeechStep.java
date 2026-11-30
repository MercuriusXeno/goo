package com.mercuriusxeno.goo.ability.program;

import com.mercuriusxeno.goo.data.GooFraction;
import com.mercuriusxeno.goo.network.EntityVisuals;
import com.mercuriusxeno.goo.network.LeechPayload;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.entity.LivingEntity;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Runs its strike on the host's target, then heals the caster by the
 * fraction of the health the strike took, the life flowing from the target
 * to the caster as hex wisps, and finishes. Drain streams
 * {@code leech fraction=0.5 strike=[damage amount=2 source=attack]} over
 * every mob in its cone. Where the strike took health, its on-leech steps
 * run on the target, as Drain plays soul_escape at each mob it leeches.
 * drain-field-heals-with-the-lifetap-visuals
 * drain-plays-a-steady-draining-loop-at-your-ears
 *
 * @param fraction the share of the health taken that heals the caster, evaluated when the step runs
 * @param strike   the steps that hurt the target, instant ones
 * @param onLeech  the steps run on the target each time the strike took health, instant ones
 * @param healthPaysCost whether each point of health the strike takes pays the ability's cost through the host's
 *                       placement price, as Drain pays per point leeched; false for a leech the ticks held already
 *                       pay for
 */
public record LeechStep(Expr fraction, List<Step> strike, List<Step> onLeech, boolean healthPaysCost)
        implements Step {

    private static final String NAME = "leech";
    private static final String FIELD_FRACTION = "fraction";
    private static final String FIELD_STRIKE = "strike";
    private static final String FIELD_ON_LEECH = "on_leech";
    private static final String FIELD_HEALTH_PAYS_COST = "health_pays_cost";

    /**
     * Codec for the step's params. The list codec is read lazily because
     * {@link StepTypes} registers this type while building it.
     */
    public static final MapCodec<LeechStep> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            Expr.CODEC.fieldOf(FIELD_FRACTION).forGetter(LeechStep::fraction),
            Codec.lazyInitialized(() -> StepTypes.LIST_CODEC).fieldOf(FIELD_STRIKE).forGetter(LeechStep::strike),
            Codec.lazyInitialized(() -> StepTypes.LIST_CODEC).optionalFieldOf(FIELD_ON_LEECH, List.of())
                    .forGetter(LeechStep::onLeech),
            // drain-pays-per-health-leeched
            Codec.BOOL.optionalFieldOf(FIELD_HEALTH_PAYS_COST, false).forGetter(LeechStep::healthPaysCost)
    ).apply(inst, LeechStep::new));

    /**
     * The registered type.
     */
    public static final StepType<LeechStep> TYPE = new StepType<>(NAME, CODEC);

    /**
     * A leech running nothing beyond its heal where the strike took health.
     *
     * @param fraction the share of the health taken that heals the caster
     * @param strike   the steps that hurt the target
     */
    public LeechStep(Expr fraction, List<Step> strike) {
        this(fraction, strike, List.of());
    }

    /**
     * A leech whose health pays nothing of its own.
     *
     * @param fraction the share of the health taken that heals the caster
     * @param strike   the steps that hurt the target
     * @param onLeech  the steps run on the target each time the strike took health
     */
    public LeechStep(Expr fraction, List<Step> strike, List<Step> onLeech) {
        this(fraction, strike, onLeech, false);
    }

    @Override
    public StepType<LeechStep> type() {
        return TYPE;
    }

    /**
     * The health a leech heals: the fraction of the health the strike took.
     *
     * @param before   the target's health before the strike
     * @param after    the target's health after it
     * @param leech    the share of the health taken that heals
     * @return the health healed, never below zero
     */
    static float healOf(float before, float after, float leech) {
        return Math.max(0f, before - after) * leech;
    }

    @Override
    public boolean tick(StepContext context) {
        TargetHost host = context.hostAs(TargetHost.class);
        LivingEntity target = host.target();
        float before = target.getHealth();
        if (!strikePaidFor(context, host)) {
            return true;
        }
        float heal = healOf(before, Math.max(0f, target.getHealth()), fraction.evaluateFloat(context));
        if (heal > 0f) {
            new ProgramBehavior(onLeech).tick(context.host());
        }
        if (heal > 0f && host.thrower() instanceof LivingEntity caster && caster != target) {
            caster.heal(heal);
            EntityVisuals.sendToWatchers(target, new LeechPayload(target.getId(), caster.getId(), heal, false));
        }
        return true;
    }

    /**
     * Runs the strike on the host's target once the player covers its damage, where the health it takes pays
     * the ability's cost, and pays for the health it took; a strike the player cannot pay for does not land.
     * drain-pays-per-health-leeched
     *
     * @param context the step's context
     * @param host    the target's host
     * @return true where the strike ran
     */
    private boolean strikePaidFor(StepContext context, TargetHost host) {
        PlacementPrice price = healthPaysCost ? host.placementPrice() : PlacementPrice.FREE;
        GooFraction perPoint = price.placementShare(1);
        if (!price.affords(PlacementPrice.pointsPriced(perPoint, strikeDamage(context)))) {
            return false;
        }
        LivingEntity target = host.target();
        float before = target.getHealth();
        new ProgramBehavior(strike).tick(context.host());
        price.pay(PlacementPrice.pointsPriced(perPoint, Math.max(0f, before - Math.max(0f, target.getHealth()))));
        return true;
    }

    /**
     * The damage the strike names, the amounts of its damage steps summed, which a strike paying per point
     * leeched must be covered for before it lands.
     * drain-pays-per-health-leeched
     *
     * @param context the step's context
     * @return the strike's damage
     */
    private float strikeDamage(StepContext context) {
        return (float) strike.stream().filter(DamageStep.class::isInstance).map(DamageStep.class::cast)
                .mapToDouble(hit -> hit.amount().evaluate(context)).sum();
    }

    @Override
    public Stream<Step> children() {
        return Stream.concat(strike.stream(), onLeech.stream());
    }

    @Override
    public Stream<Expr> expressions() {
        return Stream.of(fraction);
    }

    @Override
    public Set<HostCapability> requires() {
        Set<HostCapability> needs = new HashSet<>(Set.of(HostCapability.TARGET));
        children().forEach(child -> needs.addAll(child.requires()));
        return needs;
    }
}
