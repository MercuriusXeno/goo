package com.mercuriusxeno.goo.ability.program;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A host bound to a living entity the effect steps act on (capability
 * {@link HostCapability#TARGET}); each effect step's tick acts on the
 * target directly (decision step-tick-holds-effect).
 */
public interface TargetHost extends StepHost {

    /**
     * Returns the living entity the host's program acts on.
     *
     * @return the target entity
     */
    LivingEntity target();

    /**
     * Returns the entity that set the program on the target, which a
     * teleport toward or away from it reads.
     *
     * @return the thrower, or null when unknown
     */
    @Nullable Entity thrower();

    /**
     * Returns the player a hit on the target credits: the thrower, or for a
     * standing field's strike, the player who placed the field.
     * standing-goo-thing-credits-whoever-placed-it
     *
     * @return the entity behind the hit, or null for none
     */
    default @Nullable Entity creditedTo() {
        return thrower();
    }

    /**
     * The beat of its tick a held stream's pass runs this host on: a whole tick outside a sprayer's flow.
     * decision flow-halves-a-sprayed-abilitys-interval-each-step
     *
     * @return the beat
     */
    default HoldBeat holdBeat() {
        return HoldBeat.WHOLE_TICK;
    }

    /**
     * Sets the target moving and marks the motion for the target's client.
     *
     * @param motion the velocity to set, in blocks per tick
     */
    default void push(Vec3 motion) {
        LivingEntity target = target();
        target.setDeltaMovement(motion);
        target.syncVelocity = true;
    }
}
