package com.mercuriusxeno.goo.ability.program;

import com.mercuriusxeno.goo.ability.dire.Dreading;
import com.mercuriusxeno.goo.registry.GooAttachments;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Dire's Dread, laid on the player holding its held effect on the glove: the Dread stands with its range, its run
 * and its speed until the held effect ends, and the tick subscriber reading it runs the mobs around off.
 * decision dread-makes-the-mobs-around-you-run
 * decision dire-costs-and-values-are-spitballed-then-adjusted
 *
 * @param range the blocks around the player a mob is filled with dread within
 * @param flee  the blocks a dreaded mob runs off to
 * @param speed the speed it runs at, against its walking speed
 */
public record DreadStep(double range, double flee, double speed) implements Step {

    private static final String NAME = "dread";

    /** Codec for the step's params. */
    public static final MapCodec<DreadStep> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            Codec.DOUBLE.fieldOf("range").forGetter(DreadStep::range),
            Codec.DOUBLE.fieldOf("flee").forGetter(DreadStep::flee),
            Codec.DOUBLE.fieldOf("speed").forGetter(DreadStep::speed)
    ).apply(inst, DreadStep::new));

    /** The registered type. */
    public static final StepType<DreadStep> TYPE = new StepType<>(NAME, CODEC);

    @Override
    public StepType<DreadStep> type() {
        return TYPE;
    }

    @Override
    public boolean tick(StepContext context) {
        context.hostAs(TargetHost.class).target().setData(GooAttachments.DREADING, new Dreading(range, flee, speed));
        return true;
    }

    @Override
    public Stream<Expr> expressions() {
        return Stream.empty();
    }

    @Override
    public Set<HostCapability> requires() {
        return Set.of(HostCapability.TARGET);
    }
}
