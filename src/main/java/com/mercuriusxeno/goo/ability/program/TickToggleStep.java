package com.mercuriusxeno.goo.ability.program;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Tick's block step, run each held tick of the stream: every JSON-named
 * count of held ticks, every lever, button, door, trapdoor or fence gate in
 * the cone along the aim toggles and every repeater and redstone receiver
 * there takes one Zap pulse, for as long as right click holds, with no cap
 * on how often each toggles: {@code tick_toggle every=4}. The pulse stands
 * fewer ticks than the period, so each toggling tick is a rising edge.
 * pulser-toggles-rapidly-while-held
 * tick-pulses-anything-a-signal-runs-while-held
 *
 * @param every the held ticks between toggles, evaluated when the step runs
 */
public record TickToggleStep(Expr every) implements TakesNoEntity {

    private static final String NAME = "tick_toggle";
    private static final String FIELD_EVERY = "every";

    /**
     * Codec for the step's params.
     */
    public static final MapCodec<TickToggleStep> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            Expr.CODEC.fieldOf(FIELD_EVERY).forGetter(TickToggleStep::every)
    ).apply(inst, TickToggleStep::new));

    /**
     * The registered type.
     */
    public static final StepType<TickToggleStep> TYPE = new StepType<>(NAME, CODEC);

    @Override
    public StepType<TickToggleStep> type() {
        return TYPE;
    }

    @Override
    public boolean tick(StepContext context) {
        ChannelHost host = context.hostAs(ChannelHost.class);
        host.channelAim()
                .filter(aim -> togglesOn(aim.held(), Math.round(every.evaluateFloat(context))))
                .ifPresent(aim -> host.toggleEachDevice(
                        AimedCells.along(host.eye(), aim.aimPoint(), aim.shape())));
        return true;
    }

    /**
     * Whether the devices toggle on a beat of the hold: on the hold's first
     * beat, then once each period after.
     * decision flow-halves-a-sprayed-abilitys-interval-each-step: a sprayer's flow splits each tick into beats
     *
     * @param held  the hold's beat count, 1 on its first beat
     * @param every the held beats between toggles; below 1 counts as 1
     * @return true on a toggling beat
     */
    static boolean togglesOn(int held, int every) {
        return held >= 1 && HoldCadence.triggersOnBeat(held, every);
    }

    @Override
    public Stream<Expr> expressions() {
        return Stream.of(every);
    }

    @Override
    public Set<HostCapability> requires() {
        return Set.of(HostCapability.CHANNEL);
    }
}
