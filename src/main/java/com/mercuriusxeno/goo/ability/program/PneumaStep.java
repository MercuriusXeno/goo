package com.mercuriusxeno.goo.ability.program;

import com.mercuriusxeno.goo.ability.typhoon.Breath;
import com.mercuriusxeno.goo.data.GooFraction;
import com.mercuriusxeno.goo.registry.GooAttachments;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.entity.LivingEntity;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Runs one held tick of typhoon Pneuma on the host's target and finishes: the
 * target's air rises by the refill, the air past its meter banks in the
 * reserve up to the cap, and the airless immunity window opens. Run every held
 * tick of the channel, the window closes its length after the hold lets go.
 * Pneuma is {@code pneuma refill=30 reserve_cap=300 immunity=60}: a reserve
 * of one more full meter, ten bubbles behind the air bar.
 * pneuma-overfills-the-air-meter-with-a-brief-airless-immunity
 *
 * @param refill     the air one held tick refills, in ticks of breath
 * @param reserveCap the most air the reserve banks, in ticks of breath
 * @param immunity   the ticks the airless immunity stands after a held tick
 */
public record PneumaStep(Expr refill, Expr reserveCap, Expr immunity) implements Step {

    private static final String NAME = "pneuma";
    private static final String FIELD_REFILL = "refill";
    private static final String FIELD_RESERVE_CAP = "reserve_cap";
    private static final String FIELD_IMMUNITY = "immunity";

    /**
     * Codec for the step's params.
     */
    public static final MapCodec<PneumaStep> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            Expr.CODEC.fieldOf(FIELD_REFILL).forGetter(PneumaStep::refill),
            Expr.CODEC.fieldOf(FIELD_RESERVE_CAP).forGetter(PneumaStep::reserveCap),
            Expr.CODEC.fieldOf(FIELD_IMMUNITY).forGetter(PneumaStep::immunity)
    ).apply(inst, PneumaStep::new));

    /**
     * The registered type.
     */
    public static final StepType<PneumaStep> TYPE = new StepType<>(NAME, CODEC);

    @Override
    public StepType<PneumaStep> type() {
        return TYPE;
    }

    @Override
    public boolean tick(StepContext context) {
        TargetHost host = context.hostAs(TargetHost.class);
        LivingEntity target = host.target();
        Breath breath = target.getData(GooAttachments.BREATH);
        int air = target.getAirSupply();
        Breath.Refilled whole = refilledBy(target, breath, refill.evaluateInt(context), context);
        // pneuma-pays-per-point-of-air: air the player cannot pay for is not refilled
        PlacementPrice price = host.placementPrice();
        GooFraction perPoint = price.placementShare(1);
        int gained = pointsGained(air, breath, whole);
        int paid = (int) price.affordablePoints(perPoint, gained);
        if (gained > 0 && paid <= 0) {
            return true;
        }
        Breath.Refilled refilled = paid < gained ? refilledBy(target, breath, paid, context) : whole;
        target.setAirSupply(refilled.air());
        target.setData(GooAttachments.BREATH, refilled.breath());
        price.pay(perPoint.times(GooFraction.of(pointsGained(air, breath, refilled))));
        return true;
    }

    /**
     * The air and breath a held tick refilling some points of air leaves.
     *
     * @param target the breathing target
     * @param breath the breath before the tick
     * @param points the points of air the tick refills at most
     * @param context the step's context
     * @return the meter's air and the breath after the tick
     */
    private Breath.Refilled refilledBy(LivingEntity target, Breath breath, int points, StepContext context) {
        return breath.refilled(target.getAirSupply(), target.getMaxAirSupply(), points,
                reserveCap.evaluateInt(context), immunity.evaluateInt(context), target.level().getGameTime());
    }

    /**
     * The points of air a held tick adds, each tick of breath refilled into the meter or banked into the reserve.
     * pneuma-pays-per-point-of-air
     *
     * @param airBefore the meter's air before the tick
     * @param before    the breath before the tick
     * @param after     the meter's air and the breath after it
     * @return the points added, zero for a tick adding none
     */
    static int pointsGained(int airBefore, Breath before, Breath.Refilled after) {
        return Math.max(0, after.air() - Math.max(airBefore, 0)) + Math.max(0, after.breath().reserve()
                - before.reserve());
    }

    @Override
    public Stream<Expr> expressions() {
        return Stream.of(refill, reserveCap, immunity);
    }

    @Override
    public Set<HostCapability> requires() {
        return Set.of(HostCapability.TARGET);
    }
}
