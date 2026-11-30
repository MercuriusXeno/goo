package com.mercuriusxeno.goo.ability.program;

import com.mercuriusxeno.goo.item.SprayerFlow;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * How many times a sprayed ability's ticked effect triggers over a hold at each flow: low keeps the coded interval,
 * medium halves it and high halves it again (decision flow-halves-a-sprayed-abilitys-interval-each-step).
 */
class HoldCadenceTest {

    private static final int HOLD_TICKS = 16;
    private static final List<SprayerFlow> LOW_TO_HIGH = List.of(SprayerFlow.LOW, SprayerFlow.MEDIUM,
            SprayerFlow.HIGH);

    @Test
    void anEightTickEffectTriggersEveryEightFourAndTwoTicks() {
        assertEquals(List.of(2, 4, 8), triggersOverTheHold(8));
    }

    @Test
    void anEveryTickEffectTriggersOnceTwiceAndFourTimesATick() {
        assertEquals(List.of(16, 32, 64), triggersOverTheHold(1));
    }

    private static List<Integer> triggersOverTheHold(int interval) {
        return LOW_TO_HIGH.stream().map(flow -> triggers(interval, flow.intervalDivisor())).toList();
    }

    private static int triggers(int interval, int divisor) {
        int triggers = 0;
        for (int held = 1; held <= HOLD_TICKS; held++) {
            triggers += HoldCadence.triggersOn(held, interval, divisor);
        }
        return triggers;
    }
}
