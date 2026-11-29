package com.mercuriusxeno.goo.ability.program;

import com.mercuriusxeno.goo.Goo;
import com.mercuriusxeno.goo.ability.LingeringAppliers;
import com.mercuriusxeno.goo.data.GooFraction;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Adds a status effect to the host's target and finishes. The effect is
 * named by id and resolved when the step runs, so the step decodes without a
 * registry behind it, as
 * {@code potion effect=minecraft:levitation duration=100 amplifier=1}. A goo
 * effect it adds remembers the player who threw it, whom the effect's later
 * ticks name (decision lingering-goo-effect-credits-whoever-applied-it).
 *
 * @param effect    the status effect id
 * @param duration  the duration in ticks, evaluated when the step runs
 * @param amplifier the amplifier, evaluated when the step runs
 * @param visible   whether the effect shows particles and an icon
 * @param newEffectPaysCost whether laying the effect on a target that does not carry it pays a share of the
 *                          ability's cost through the host's placement price, as Mycosis pays per mob infected;
 *                          keeping it on a target that carries it pays nothing
 */
public record PotionStep(Identifier effect, Expr duration, Expr amplifier, boolean visible,
                         boolean newEffectPaysCost) implements Step {

    private static final String NAME = "potion";
    private static final String LOG_UNKNOWN_EFFECT = "Potion step names status effect {}, which no registry holds";
    private static final String FIELD_EFFECT = "effect";
    private static final String FIELD_DURATION = "duration";
    private static final String FIELD_AMPLIFIER = "amplifier";
    private static final String FIELD_VISIBLE = "visible";
    private static final String FIELD_NEW_EFFECT_PAYS_COST = "new_effect_pays_cost";

    /**
     * Codec for the step's params.
     */
    public static final MapCodec<PotionStep> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            Identifier.CODEC.fieldOf(FIELD_EFFECT).forGetter(PotionStep::effect),
            Expr.CODEC.fieldOf(FIELD_DURATION).forGetter(PotionStep::duration),
            Expr.CODEC.optionalFieldOf(FIELD_AMPLIFIER, Expr.literal(0)).forGetter(PotionStep::amplifier),
            Codec.BOOL.optionalFieldOf(FIELD_VISIBLE, true).forGetter(PotionStep::visible),
            // mycosis-pays-per-mob-infected-and-fungus-tended
            Codec.BOOL.optionalFieldOf(FIELD_NEW_EFFECT_PAYS_COST, false).forGetter(PotionStep::newEffectPaysCost)
    ).apply(inst, PotionStep::new));

    /**
     * The registered type.
     */
    public static final StepType<PotionStep> TYPE = new StepType<>(NAME, CODEC);

    /**
     * A potion step whose effect pays nothing of its own.
     *
     * @param effect    the status effect id
     * @param duration  the duration in ticks, evaluated when the step runs
     * @param amplifier the amplifier, evaluated when the step runs
     * @param visible   whether the effect shows particles and an icon
     */
    public PotionStep(Identifier effect, Expr duration, Expr amplifier, boolean visible) {
        this(effect, duration, amplifier, visible, false);
    }

    @Override
    public StepType<PotionStep> type() {
        return TYPE;
    }

    @Override
    public boolean tick(StepContext context) {
        int ticks = duration.evaluateInt(context);
        int level = amplifier.evaluateInt(context);
        Optional<Holder.Reference<MobEffect>> holder = BuiltInRegistries.MOB_EFFECT.get(effect);
        if (holder.isEmpty()) {
            Goo.LOGGER.warn(LOG_UNKNOWN_EFFECT, effect);
            return true;
        }
        layPaidFor(context.hostAs(TargetHost.class), new MobEffectInstance(holder.get(), ticks, level, false, visible));
        return true;
    }

    /**
     * Lays the effect on the host's target, paying a share of the ability's cost where the step pays for a new
     * effect and the target carries none; a new effect the player cannot pay for is not laid.
     * mycosis-pays-per-mob-infected-and-fungus-tended
     *
     * @param host  the target's host
     * @param laid  the effect as it is laid
     */
    private void layPaidFor(TargetHost host, MobEffectInstance laid) {
        boolean infects = newEffectPaysCost && !host.target().hasEffect(laid.getEffect());
        PlacementPrice price = infects ? host.placementPrice() : PlacementPrice.FREE;
        GooFraction perInfection = price.placementShare(1);
        if (price.affords(perInfection) && lay(host, laid) && infects) {
            price.pay(perInfection);
        }
    }

    /**
     * Lays the effect on the host's target, a goo effect remembering who applied it.
     *
     * @param host the target's host
     * @param laid the effect as it is laid
     * @return true where the target took the effect
     */
    private boolean lay(TargetHost host, MobEffectInstance laid) {
        if (Goo.MODID.equals(effect.getNamespace())) {
            // a goo effect's later ticks, Mycosis's among them, name this thrower or the field's placer
            // lingering-goo-effect-credits-whoever-applied-it
            // standing-goo-thing-credits-whoever-placed-it
            LingeringAppliers.remember(host.target(), effect, host.creditedTo());
        }
        return host.target().addEffect(laid);
    }

    @Override
    public Stream<Expr> expressions() {
        return Stream.of(duration, amplifier);
    }

    @Override
    public Set<HostCapability> requires() {
        return Set.of(HostCapability.TARGET);
    }
}
