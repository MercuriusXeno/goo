package com.mercuriusxeno.goo.ability.program;

import com.mercuriusxeno.goo.registry.GooBlocks;
import com.mercuriusxeno.goo.throwing.CoatRay;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Dire's Dregs block step: dire goo lands where each of the stream's drips strikes, one layer for each drip, through
 * the volume cell's one landing, ordinary ground to stand on, and a mob standing in it carries Doom's mark at the
 * step's rate and cap, gathering doom while it stands: {@code dregs per_second=0.5 cap=20}.
 * dregs-is-dires-residual-a-passive-doom
 * dire-costs-and-values-are-spitballed-then-adjusted
 * each-goo-type-ships-a-world-goo-on-the-volume-cell
 * drip-creates-a-volume-cell-immediately
 * drip-on-a-standing-cell-increases-it
 *
 * @param perSecond the bonus each second doomed adds
 * @param cap       the most bonus doom can grow to
 */
public record DregsStep(float perSecond, float cap) implements TakesNoEntity, DripLanding {

    private static final String NAME = "dregs";

    /**
     * Codec for the step: its rate and its cap.
     */
    public static final MapCodec<DregsStep> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            Codec.FLOAT.fieldOf("per_second").forGetter(DregsStep::perSecond),
            Codec.FLOAT.fieldOf("cap").forGetter(DregsStep::cap)
    ).apply(inst, DregsStep::new));

    /**
     * The registered type.
     */
    public static final StepType<DregsStep> TYPE = new StepType<>(NAME, CODEC);

    /**
     * The dregs step a program carries, the first where it carries several.
     *
     * @param program the ability's steps
     * @return the dregs step, empty where the program lays no Dregs goo
     */
    public static Optional<DregsStep> in(List<Step> program) {
        return program.stream().filter(DregsStep.class::isInstance).map(DregsStep.class::cast).findFirst();
    }

    @Override
    public StepType<DregsStep> type() {
        return TYPE;
    }

    /**
     * Runs nothing on the hold's tick: the stream's drips lay the Dregs goo as they strike.
     *
     * @param context the step's context
     * @return true, the step never fails
     */
    @Override
    public boolean tick(StepContext context) {
        return true;
    }

    @Override
    public Optional<CellFed> cellFed(ChannelHost host, CoatRay.BlockStrike strike) {
        return CellLanding.cellFed(host, strike, GooBlocks.DIRE_DREGS.get());
    }

    @Override
    public void feed(ChannelHost host, CellFed fed) {
        CellLanding.feed(host, fed, GooBlocks.DIRE_DREGS.get());
    }

    @Override
    public Stream<Expr> expressions() {
        return Stream.empty();
    }

    @Override
    public Set<HostCapability> requires() {
        return Set.of(HostCapability.CHANNEL);
    }
}
