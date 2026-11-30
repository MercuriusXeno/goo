package com.mercuriusxeno.goo.ability.program;

import com.mercuriusxeno.goo.ability.revert.RevertEvents;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Reverts the host's target one stage, its model shrinking over the JSON's
 * ticks: an adult that has a baby form becomes a baby, and a baby, or a mob
 * with no baby form, shrinks into its spawn egg. A mob already shrinking
 * into its egg fizzles, smoke and a hiss, so the failed attempt shows; a
 * target that is no mob is left alone.
 * rewind-shrinks-adult-to-baby-to-egg
 *
 * @param ticks the game ticks each shrink takes
 */
public record RegressStep(int ticks) implements Step {

    private static final String NAME = "regress";
    private static final String FIELD_TICKS = "ticks";

    /**
     * Codec for the step's params.
     */
    public static final MapCodec<RegressStep> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            Codec.INT.fieldOf(FIELD_TICKS).forGetter(RegressStep::ticks)
    ).apply(inst, RegressStep::new));

    /**
     * The registered type.
     */
    public static final StepType<RegressStep> TYPE = new StepType<>(NAME, CODEC);

    @Override
    public StepType<RegressStep> type() {
        return TYPE;
    }

    @Override
    public boolean tick(StepContext context) {
        LivingEntity target = context.hostAs(TargetHost.class).target();
        if (!(target instanceof Mob mob) || fizzleOn(mob)) {
            return true;
        }
        if (EntityScan.hasBabyForm(mob) && !mob.isBaby()) {
            RevertEvents.shrinkIntoBaby(mob, ticks);
        } else {
            RevertEvents.shrinkIntoEgg(mob, mob.level().getGameTime(), ticks);
        }
        return true;
    }

    /**
     * Fizzles at a mob already shrinking into its egg, smoke and a hiss, so a failed attempt shows and a cast
     * meeting one stops before it is paid.
     * charm-like-abilities-lock-the-highlighted-mob-on-right-click
     * revert-charges-no-cast-that-lays-no-step
     *
     * @param entity the entity the step would revert
     * @return true where it fizzled
     */
    @Override
    public boolean fizzleOn(Entity entity) {
        if (!(entity instanceof Mob mob) || !RevertEvents.vanishing(mob)) {
            return false;
        }
        if (mob.level() instanceof ServerLevel level) {
            RevertEvents.fizzle(level, mob.blockPosition());
        }
        return true;
    }


    /**
     * Regress takes a mob.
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
        return Stream.empty();
    }

    @Override
    public Set<HostCapability> requires() {
        return Set.of(HostCapability.TARGET);
    }
}
