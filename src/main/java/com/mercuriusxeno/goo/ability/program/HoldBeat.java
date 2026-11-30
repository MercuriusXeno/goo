package com.mercuriusxeno.goo.ability.program;

/**
 * One beat of a held stream's tick: the tick splits into as many beats as its interval divisor, and an effect
 * keeping its own clock in game time reads the beat's place inside the tick.
 * decision flow-halves-a-sprayed-abilitys-interval-each-step
 *
 * @param beat  the beat's place in its tick, 1 first
 * @param beats the beats the tick splits into
 */
public record HoldBeat(int beat, int beats) {

    /** A tick run as one beat, as the glove's hold and every cast outside a sprayer run. */
    public static final HoldBeat WHOLE_TICK = new HoldBeat(1, 1);

    /**
     * @return how far into its tick the beat falls, from 0 for the first beat toward 1
     */
    public double tickOffset() {
        return (beat - 1) / (double) beats;
    }

    /**
     * @param ticks an interval in game ticks as coded
     * @return the interval in game ticks the beats make of it
     */
    public double divided(int ticks) {
        return ticks / (double) beats;
    }
}
