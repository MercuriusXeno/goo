package com.mercuriusxeno.goo.ability.program;

import java.util.List;
import java.util.stream.IntStream;

/**
 * How often a held stream's ticked effects trigger: an interval divisor splits each hold tick into that many beats,
 * and an effect coded for an interval counts beats where it counted ticks, so a divisor of 2 halves every interval
 * and an effect coded for every tick triggers twice a tick. The glove's divisor is 1, its beats its ticks. Each
 * effect keeps its numbers as coded; only how often it triggers changes.
 * decision flow-halves-a-sprayed-abilitys-interval-each-step
 */
public final class HoldCadence {

    private HoldCadence() {
    }

    /**
     * How many times an effect coded for an interval triggers on a hold tick under a divisor.
     *
     * @param held     the hold's tick count, 1 on its first tick
     * @param interval the held ticks between the effect's triggers as coded, 1 for every tick
     * @param divisor  the interval divisor
     * @return the triggers on that tick
     */
    public static int triggersOn(int held, int interval, int divisor) {
        return (int) beatsOf(divisor).stream()
                .filter(beat -> triggersOnBeat(beatHeld(held, beat), interval)).count();
    }

    /**
     * The beats a hold tick splits into under a divisor, first to last.
     *
     * @param divisor the interval divisor, 1 or more
     * @return the beats
     */
    public static List<HoldBeat> beatsOf(int divisor) {
        int beats = Math.max(1, divisor);
        return IntStream.rangeClosed(1, beats).mapToObj(beat -> new HoldBeat(beat, beats)).toList();
    }

    /**
     * The hold's count of a beat, counting beats from the hold's first: what an effect coded for an interval counts
     * in place of the held ticks.
     *
     * @param held the hold's tick count, 1 on its first tick
     * @param beat the beat of that tick
     * @return the beat's count, 1 on the hold's first beat
     */
    public static int beatHeld(int held, HoldBeat beat) {
        return (held - 1) * beat.beats() + beat.beat();
    }

    /**
     * Whether an effect coded for an interval triggers on a counted beat: the hold's first and every interval after.
     *
     * @param beatHeld the beat's count, 1 on the hold's first beat
     * @param interval the beats between the effect's triggers as coded
     * @return true on a trigger
     */
    public static boolean triggersOnBeat(int beatHeld, int interval) {
        return interval <= 1 || (beatHeld - 1) % interval == 0;
    }
}
