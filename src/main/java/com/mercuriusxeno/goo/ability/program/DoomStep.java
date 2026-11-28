package com.mercuriusxeno.goo.ability.program;

import com.mercuriusxeno.goo.ability.dire.DoomMark;
import com.mercuriusxeno.goo.registry.GooAttachments;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.entity.Entity;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Dooms the host's target and finishes: the target carries the doom mark from this tick, and its next hit deals a
 * bonus growing at the step's rate up to its cap. A target already doomed keeps its first mark.
 * decision doom-makes-the-next-hit-deal-bonus-by-time-doomed
 * decision dire-costs-and-values-are-spitballed-then-adjusted
 *
 * @param perSecond the bonus each second doomed adds
 * @param cap       the most bonus doom can grow to
 */
public record DoomStep(Expr perSecond, Expr cap) implements Step {

    private static final String NAME = "doom";

    /**
     * Codec for the step: its rate and its cap.
     */
    public static final MapCodec<DoomStep> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            Expr.CODEC.fieldOf("per_second").forGetter(DoomStep::perSecond),
            Expr.CODEC.fieldOf("cap").forGetter(DoomStep::cap)
    ).apply(inst, DoomStep::new));

    /**
     * The registered type.
     */
    public static final StepType<DoomStep> TYPE = new StepType<>(NAME, CODEC);

    @Override
    public StepType<DoomStep> type() {
        return TYPE;
    }

    @Override
    public boolean tick(StepContext context) {
        Entity target = context.hostAs(TargetHost.class).target();
        if (!target.hasData(GooAttachments.DOOMED)) {
            target.setData(GooAttachments.DOOMED, new DoomMark(target.level().getGameTime(),
                    (float) perSecond.evaluate(context), (float) cap.evaluate(context)));
        }
        return true;
    }

    @Override
    public Stream<Expr> expressions() {
        return Stream.of(perSecond, cap);
    }

    @Override
    public Set<HostCapability> requires() {
        return Set.of(HostCapability.TARGET);
    }
}
