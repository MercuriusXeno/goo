package com.mercuriusxeno.goo.client.particle;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Covers a drained-life orb's flight home by homing acceleration straight at
 * the caster's chest: from rest at its hover the growing pull starts it slow
 * and speeds it up as it closes in, and it lands on the target
 * (decision drained-life-arcs-home-speeding-up).
 */
class DrainedLifeHomingTest {

    /** The most an orb strays off the straight line from its hover to the chest. */
    private static final double MOST_STRAY = 0.01;
    private static final Vec3 HOVER = new Vec3(3, 70.6, -2);

    /**
     * One flight, stepped from rest at the hover until it lands or runs out
     * of ticks.
     *
     * @param closes the ground closed each tick
     * @param stray  the farthest it strayed off the straight line
     * @param landed whether it landed on the target
     */
    private record Flight(List<Double> closes, double stray, boolean landed) {
    }

    private static Flight fly(double blocks) {
        Vec3 target = HOVER.add(blocks, -0.3, blocks / 2);
        Vec3 line = target.subtract(HOVER).normalize();
        Vec3 at = HOVER;
        Vec3 velocity = Vec3.ZERO;
        List<Double> closes = new ArrayList<>();
        double stray = 0;
        double gap = at.distanceTo(target);
        for (int tick = 1; tick <= DrainedLifeHoming.MOST_TICKS; tick++) {
            velocity = DrainedLifeHoming.step(velocity, at, target, tick);
            at = at.add(velocity);
            double nextGap = at.distanceTo(target);
            closes.add(gap - nextGap);
            gap = nextGap;
            stray = Math.max(stray, at.subtract(HOVER).cross(line).length());
            if (gap <= DrainedLifeHoming.LANDS_WITHIN) {
                return new Flight(closes, stray, true);
            }
        }
        return new Flight(closes, stray, false);
    }

    private static double meanOf(List<Double> values) {
        return values.stream().mapToDouble(Double::doubleValue).average().orElse(0);
    }

    @ParameterizedTest
    @ValueSource(doubles = {5, 12})
    void anOrbLandsOnTheChest(double blocks) {
        assertTrue(fly(blocks).landed(), () -> fly(blocks).toString());
    }

    @ParameterizedTest
    @ValueSource(doubles = {5, 12})
    void anOrbStartsSlowAndSpeedsUpAsItClosesIn(double blocks) {
        List<Double> closes = fly(blocks).closes();
        int half = closes.size() / 2;
        assertTrue(meanOf(closes.subList(half, closes.size())) > meanOf(closes.subList(0, half)), closes::toString);
    }

    @ParameterizedTest
    @ValueSource(doubles = {5, 12})
    void anOrbFliesStraightAtTheChest(double blocks) {
        assertTrue(fly(blocks).stray() <= MOST_STRAY, () -> fly(blocks).toString());
    }
}
