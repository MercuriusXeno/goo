package com.mercuriusxeno.goo.client.ability;

import com.mercuriusxeno.goo.block.alientech.ElevatorColumn;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The alien elevator's wind: Updraft's lines leave the face an elevator points out of and run along its push, rising
 * from an up elevator and falling from a down one, as far as its reach or the first solid block in its column,
 * whichever comes first, on Updraft's cadence.
 * decision alien-elevator-blows-updraft-wind-along-its-push
 */
class ElevatorWindTest {

    private static final double EPSILON = 1e-9;
    private static final BlockPos ELEVATOR = new BlockPos(10, 64, -3);
    private static final int NO_SIGNAL = 0;
    private static final int LOW_SIGNAL = 2;
    /** The game ticks a cadence count runs over, a whole number of every thinned interval it reads. */
    private static final int CADENCE_SPAN_TICKS = 216;
    /** Updraft's lines over the span within 64 blocks of the camera, about three a second. */
    private static final int UPDRAFT_LINES_NEAR = 36;
    private static final double NEAR_BLOCKS = 32;

    @Test
    void anUpElevatorsLinesRiseFromItsTopFace() {
        SprayCone gust = ElevatorWind.gustOf(ElevatorColumn.of(ELEVATOR, Direction.UP, NO_SIGNAL), 12, 0, 0);

        assertEquals(new Vec3(10.5, 65, -2.5), gust.apex());
        assertEquals(new Vec3(0, 1, 0), gust.axis());
        assertEquals(12, gust.reach(), EPSILON);
    }

    @Test
    void aDownElevatorsLinesFallFromItsBottomFace() {
        SprayCone gust = ElevatorWind.gustOf(ElevatorColumn.of(ELEVATOR, Direction.DOWN, NO_SIGNAL), 9, 0, 0);

        assertEquals(new Vec3(10.5, 64, -2.5), gust.apex());
        assertEquals(new Vec3(0, -1, 0), gust.axis());
        assertEquals(9, gust.reach(), EPSILON);
    }

    @Test
    void aLineRunsTheWholeReachOfAnOpenColumn() {
        ElevatorColumn column = ElevatorColumn.of(ELEVATOR, Direction.UP, NO_SIGNAL);

        assertEquals(ElevatorColumn.reachOf(NO_SIGNAL), ElevatorWind.runOf(column, step -> false));
    }

    @Test
    void aLineRunsNoFartherThanAWeakSignalsReach() {
        ElevatorColumn column = ElevatorColumn.of(ELEVATOR, Direction.DOWN, LOW_SIGNAL);

        assertEquals(ElevatorColumn.reachOf(LOW_SIGNAL), ElevatorWind.runOf(column, step -> false));
    }

    @Test
    void aLineStopsAtTheFirstSolidBlockInItsColumn() {
        ElevatorColumn column = ElevatorColumn.of(ELEVATOR, Direction.UP, NO_SIGNAL);

        assertEquals(7, ElevatorWind.runOf(column, step -> step >= 7));
    }

    @Test
    void anElevatorBlowsOnUpdraftsCadence() {
        int blown = 0;
        for (long tick = 1000; tick < 1000 + CADENCE_SPAN_TICKS; tick++) {
            blown += ElevatorWind.blowsOn(ELEVATOR, tick, NEAR_BLOCKS * NEAR_BLOCKS) ? 1 : 0;
        }

        assertEquals(UPDRAFT_LINES_NEAR, blown);
    }
}
