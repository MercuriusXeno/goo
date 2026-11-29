package com.mercuriusxeno.goo.client.particle;

import net.minecraft.world.phys.Vec3;

/**
 * How a drained-life orb flies home by homing acceleration straight at the
 * caster's chest: each tick the caster's pull is added to the velocity the
 * orb already has, less a little drag, and the pull grows the longer it
 * flies, so the orb leaves its hover from rest, slow, and speeds up as it
 * closes in.
 * drained-life-arcs-home-speeding-up
 */
final class DrainedLifeHoming {

    /** Within this many blocks of the target a wisp has landed. */
    static final double LANDS_WITHIN = 0.35;
    /** Within this many blocks of the target a wisp fades as it lands. */
    static final double FADES_WITHIN = 1.0;
    /** The most ticks a wisp flies before it is gone, landed or not. */
    static final int MOST_TICKS = 80;
    /** The caster's pull as a wisp sets off, blocks per tick each tick, and how much it grows each tick flown. */
    private static final double PULL = 0.012;
    private static final double PULL_GROWTH = 0.003;
    /** The share of its velocity a wisp keeps each tick. */
    private static final double DRAG = 0.9;
    /** Below this squared length an orb sits on its target. */
    private static final double NO_HEADING = 1e-6;

    private DrainedLifeHoming() {
    }

    /**
     * A wisp's velocity for its next tick home: what it had, less the drag,
     * plus the caster's pull toward the target, grown with the ticks flown;
     * a step that would carry it past the target lands it there instead.
     *
     * @param velocity   its velocity now, blocks per tick
     * @param at         where it is
     * @param target     where it is headed, as it stands this tick
     * @param ticksFlown ticks it has flown, this one counted
     * @return its next velocity
     */
    static Vec3 step(Vec3 velocity, Vec3 at, Vec3 target, int ticksFlown) {
        Vec3 toward = target.subtract(at);
        double gap = toward.length();
        if (gap * gap < NO_HEADING) {
            return Vec3.ZERO;
        }
        Vec3 next = velocity.scale(DRAG).add(toward.scale((PULL + PULL_GROWTH * ticksFlown) / gap));
        return next.length() >= gap ? toward : next;
    }
}
