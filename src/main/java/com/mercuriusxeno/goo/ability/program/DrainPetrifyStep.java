package com.mercuriusxeno.goo.ability.program;

import com.mercuriusxeno.goo.ability.AbilityPrice;
import com.mercuriusxeno.goo.ability.petrify.Petrification;
import com.mercuriusxeno.goo.ability.petrify.PetrifyEvents;
import com.mercuriusxeno.goo.data.GooFraction;
import com.mercuriusxeno.goo.registry.GooAttachments;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Jelly Heal's mob step, run on each mob its stream holds each held tick:
 * the mob's petrify gauge drains by the JSON's amount, faster than the fog's
 * own drain, and the mob's speed follows it back up. A mob holding no gauge
 * is left alone.
 * decision heal-stream-drains-the-petrify-gauge
 *
 * @param amount    how much the gauge drains each tick, evaluated on the mob
 * @param pointCost the mB each point of the gauge the step drains pays, through the host's placement price; zero
 *                  for a drain the ticks held already pay for
 */
public record DrainPetrifyStep(Expr amount, Expr pointCost) implements Step {

    private static final String NAME = "drain_petrify";
    private static final String FIELD_AMOUNT = "amount";
    private static final String FIELD_POINT_COST = "point_cost";
    /** The point cost of a drain paying nothing of its own. */
    private static final Expr NO_POINT_COST = Expr.literal(0);

    /**
     * Codec for the step's params.
     */
    public static final MapCodec<DrainPetrifyStep> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            Expr.CODEC.fieldOf(FIELD_AMOUNT).forGetter(DrainPetrifyStep::amount),
            // heal-pays-per-health-restored-and-gauge-drained
            Expr.CODEC.validate(AbilityPrice::checkedUnitPrice).optionalFieldOf(FIELD_POINT_COST, NO_POINT_COST)
                    .forGetter(DrainPetrifyStep::pointCost)
    ).apply(inst, DrainPetrifyStep::new));

    /**
     * The registered type.
     */
    public static final StepType<DrainPetrifyStep> TYPE = new StepType<>(NAME, CODEC);

    /**
     * A drain step whose drained points pay nothing of their own.
     *
     * @param amount how much the gauge drains each tick, evaluated on the mob
     */
    public DrainPetrifyStep(Expr amount) {
        this(amount, NO_POINT_COST);
    }

    @Override
    public Stream<Expr> unitPrices() {
        return AbilityPrice.isNothing(pointCost) ? Stream.empty() : Stream.of(pointCost);
    }

    @Override
    public StepType<DrainPetrifyStep> type() {
        return TYPE;
    }

    @Override
    public boolean tick(StepContext context) {
        TargetHost host = context.hostAs(TargetHost.class);
        LivingEntity target = host.target();
        if (takesEntity(target) && !target.level().isClientSide() && target.hasData(GooAttachments.PETRIFICATION)) {
            drainPaidFor((Mob) target, host.placementPrice(), (float) amount.evaluate(context));
        }
        return true;
    }

    /**
     * Drains a mob's petrify gauge by an amount, as far as the player's goo reaches: each point drained pays the
     * point cost through the host's placement price, and points the player cannot pay for stay in the gauge.
     * heal-pays-per-health-restored-and-gauge-drained
     *
     * @param mob    the mob
     * @param price  the host's placement price
     * @param amount how much the gauge drains at most
     */
    private void drainPaidFor(Mob mob, PlacementPrice price, float amount) {
        Petrification before = mob.getData(GooAttachments.PETRIFICATION);
        GooFraction perPoint = price.priced(pointCost);
        float drainable = before.gauge() - before.drainedBy(amount).gauge();
        float points = price.affordablePoints(perPoint, drainable);
        if (drainable > 0 && points <= 0) {
            return;
        }
        Petrification after = before.drainedBy(points < drainable ? points : amount);
        mob.setData(GooAttachments.PETRIFICATION, after);
        PetrifyEvents.slowBy(mob, after);
        price.pay(PlacementPrice.pointsPriced(perPoint, before.gauge() - after.gauge()));
    }

    /**
     * Draining the petrify gauge takes a mob.
     * decision steps-declare-the-entities-they-take
     *
     * @param entity the candidate
     * @return true where the step acts on it
     */
    @Override
    public boolean takesEntity(Entity entity) {
        return entity instanceof Mob;
    }

    @Override
    public Stream<Expr> expressions() {
        return Stream.of(amount);
    }

    @Override
    public Set<HostCapability> requires() {
        return Set.of(HostCapability.TARGET);
    }
}
