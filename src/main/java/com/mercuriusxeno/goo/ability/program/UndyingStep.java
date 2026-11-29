package com.mercuriusxeno.goo.ability.program;

import com.mercuriusxeno.goo.ability.held.Undying;
import com.mojang.serialization.MapCodec;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Dire's Undying, laid as its held effect starts: the target wears Undying's overlay, and while the held effect
 * stands no damage takes it below half a heart.
 * undying-spends-dire-to-survive-a-killing-blow
 */
public record UndyingStep() implements Step {

    private static final String NAME = "undying";

    /**
     * Codec for the step, which takes no params.
     */
    public static final MapCodec<UndyingStep> CODEC = MapCodec.unit(UndyingStep::new);

    /**
     * The registered type.
     */
    public static final StepType<UndyingStep> TYPE = new StepType<>(NAME, CODEC);

    @Override
    public StepType<UndyingStep> type() {
        return TYPE;
    }

    @Override
    public boolean tick(StepContext context) {
        Undying.lay(context.hostAs(TargetHost.class).target());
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
