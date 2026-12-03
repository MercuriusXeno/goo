package com.mercuriusxeno.goo.client.ability;

import com.mercuriusxeno.goo.block.alientech.ElevatorColumn;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The alien elevator's motes: each leaves the face an elevator points out of, within its column's width, and flies
 * straight along its push at a rider's pace until the end of its run, the reach or the first solid block.
 * decision alien-elevator-streams-its-own-motes-along-its-push
 */
class ElevatorMotesTest {

    private static final double EPSILON = 1e-9;
    private static final BlockPos ELEVATOR = new BlockPos(10, 64, -3);
    private static final int NO_SIGNAL = 0;
    private static final int LOW_SIGNAL = 2;
    private static final double UP_PACE = 0.4;
    private static final double DOWN_PACE = 0.6;
    private static final int OPEN_RUN = 60;
    private static final int CUT_RUN = 7;
    private static final double FAR_CORNER = 1;
    private static final double HALF_WIDTH = 0.5;

    @Nested
    class TheMote {

        @Test
        void anUpElevatorsMoteRisesFromItsTopFaceAtTheRidersPace() {
            ElevatorMotes.Mote mote = ElevatorMotes.moteOf(ElevatorColumn.of(ELEVATOR, Direction.UP, NO_SIGNAL),
                    OPEN_RUN, 0, 0);

            assertEquals(new Vec3(10.5, 65, -2.5), mote.start());
            assertEquals(new Vec3(0, UP_PACE, 0), mote.velocity());
        }

        @Test
        void aDownElevatorsMoteFallsFromItsBottomFaceAtTheRidersPace() {
            ElevatorMotes.Mote mote = ElevatorMotes.moteOf(ElevatorColumn.of(ELEVATOR, Direction.DOWN, NO_SIGNAL),
                    CUT_RUN, 0, 0);

            assertEquals(new Vec3(10.5, 64, -2.5), mote.start());
            assertEquals(new Vec3(0, -DOWN_PACE, 0), mote.velocity());
        }

        @Test
        void aMoteLeavesWithinTheColumnsWidth() {
            ElevatorMotes.Mote mote = ElevatorMotes.moteOf(ElevatorColumn.of(ELEVATOR, Direction.UP, NO_SIGNAL),
                    OPEN_RUN, FAR_CORNER, -FAR_CORNER);

            assertTrue(Math.abs(mote.start().x - 10.5) < HALF_WIDTH, "x stays inside the column");
            assertTrue(Math.abs(mote.start().z + 2.5) < HALF_WIDTH, "z stays inside the column");
            assertTrue(Math.abs(mote.start().x - 10.5) > 0, "the offset moves the start off the middle");
            assertEquals(65, mote.start().y, EPSILON);
        }

        @Test
        void aMoteLivesUntilItCoversAnOpenRun() {
            ElevatorMotes.Mote mote = ElevatorMotes.moteOf(ElevatorColumn.of(ELEVATOR, Direction.UP, NO_SIGNAL),
                    OPEN_RUN, 0, 0);

            assertEquals((int) Math.ceil(OPEN_RUN / UP_PACE), mote.lifetime());
            assertCoversTheRun(mote, OPEN_RUN, UP_PACE);
        }

        @Test
        void aMoteLivesUntilItCoversARunCutAtASolidBlock() {
            ElevatorMotes.Mote mote = ElevatorMotes.moteOf(ElevatorColumn.of(ELEVATOR, Direction.DOWN, NO_SIGNAL),
                    CUT_RUN, 0, 0);

            assertEquals((int) Math.ceil(CUT_RUN / DOWN_PACE), mote.lifetime());
            assertCoversTheRun(mote, CUT_RUN, DOWN_PACE);
        }

        private static void assertCoversTheRun(ElevatorMotes.Mote mote, int run, double pace) {
            double flown = mote.lifetime() * mote.velocity().length();
            assertTrue(flown >= run, "the mote reaches the run's end, flying " + flown);
            assertTrue(flown - run < pace, "the mote dies within a tick past the run's end, flying " + flown);
        }
    }

    @Nested
    class TheRun {

        @Test
        void anOpenColumnRunsTheWholeReach() {
            ElevatorColumn column = ElevatorColumn.of(ELEVATOR, Direction.UP, NO_SIGNAL);

            assertEquals(ElevatorColumn.reachOf(NO_SIGNAL), ElevatorMotes.runOf(column, step -> false));
        }

        @Test
        void aWeakSignalsRunIsItsReach() {
            ElevatorColumn column = ElevatorColumn.of(ELEVATOR, Direction.DOWN, LOW_SIGNAL);

            assertEquals(ElevatorColumn.reachOf(LOW_SIGNAL), ElevatorMotes.runOf(column, step -> false));
        }

        @Test
        void aRunStopsAtTheFirstSolidBlockInItsColumn() {
            ElevatorColumn column = ElevatorColumn.of(ELEVATOR, Direction.UP, NO_SIGNAL);

            assertEquals(CUT_RUN, ElevatorMotes.runOf(column, step -> step >= CUT_RUN));
        }
    }

    @Test
    void anElevatorStreamsAMoteEverySecondTick() {
        for (long tick = 1000; tick < 1010; tick++) {
            assertEquals(tick % 2 == 0, ElevatorMotes.streamsOn(tick), "tick " + tick);
        }
    }
}
