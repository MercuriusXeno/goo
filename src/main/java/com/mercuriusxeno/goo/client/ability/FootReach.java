package com.mercuriusxeno.goo.client.ability;

import net.minecraft.util.Mth;

/**
 * How far out the slimy foot reaches, a share of its length: it grows from
 * nothing to its whole over {@value #GROW_TICKS} ticks while the hold runs
 * and an ore is sensed, and shrinks back to nothing over
 * {@value #RETRACT_TICKS} ticks once either stops, gone as the blob's descent
 * reaches the palm (PalmBlobHop.EASE_TICKS). The share steps once a tick,
 * held a tick ahead so a frame lerps from the tick it stands in to the next,
 * and the frame's value eases in and out by a smoothstep.
 * decision slimy-foot-grows-out-while-held-and-retracts-on-release
 */
public final class FootReach {

    /** Ticks the foot takes to grow to its length: half a second. */
    static final int GROW_TICKS = 10;
    /** Ticks the foot takes to retract: the blob's descent onto the palm. */
    static final int RETRACT_TICKS = PalmBlobHop.EASE_TICKS;
    /** The share the foot grows each tick. */
    private static final float GROW_STEP = 1f / GROW_TICKS;
    /** The share the foot retracts each tick. */
    private static final float RETRACT_STEP = 1f / RETRACT_TICKS;
    /** The most ticks a frame catches up on; a longer gap starts the reach afresh where it stood. */
    private static final int MOST_CATCH_UP_TICKS = 40;
    /** The smoothstep's terms, 3s² - 2s³, slow at both ends of an ease. */
    private static final float SMOOTHSTEP_RISE = 3f;
    private static final float SMOOTHSTEP_EASE = 2f;

    /** The share the tick a frame stands in holds. */
    private float before;
    /** The share the tick after it holds. */
    private float share;
    /** The tick {@link #share} belongs to. */
    private long tick;
    private boolean started;

    /**
     * The foot's reach at a moment.
     *
     * @param time     the game time, with the frame's partial tick
     * @param reaching whether the foot reaches out now: the hold runs and an ore is sensed
     * @return the share of its length the foot reaches, 0 to 1
     */
    public float at(double time, boolean reaching) {
        long now = (long) Math.floor(time);
        if (!started || now < tick - 1 || now - tick > MOST_CATCH_UP_TICKS) {
            started = true;
            tick = now;
            before = share;
        }
        while (tick <= now) {
            before = share;
            share = Math.clamp(reaching ? share + GROW_STEP : share - RETRACT_STEP, 0f, 1f);
            tick++;
        }
        return smoothstep(Mth.lerp((float) (time - now), before, share));
    }

    private static float smoothstep(float share) {
        return share * share * (SMOOTHSTEP_RISE - SMOOTHSTEP_EASE * share);
    }
}
