package com.mercuriusxeno.goo.block.alientech;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The alien elevator's column: its reach follows the signal four blocks a level and runs the full sixty with no
 * signal, it runs from the face the elevator
 * points out of, an up column lifts at Updraft's rise and eases onto its top, and a down column speeds a fall to its
 * cap.
 * decision alien-elevator-pushes-up-or-down-its-column
 * decision alien-elevator-reaches-four-blocks-per-redstone-level
 */
class ElevatorColumnTest {

    private static final BlockPos ELEVATOR = new BlockPos(10, 64, -3);
    private static final double SAME = 1e-9;

    @Test
    void reachIsFourBlocksPerLevel() {
        assertEquals(4, ElevatorColumn.reachOf(1));
        assertEquals(8, ElevatorColumn.reachOf(2));
        assertEquals(60, ElevatorColumn.reachOf(15));
    }

    @Test
    void unpoweredReachIsTheFullSixty() {
        assertEquals(60, ElevatorColumn.reachOf(0));
    }

    @Nested
    class UpColumn {
        private final ElevatorColumn column = ElevatorColumn.of(ELEVATOR, Direction.UP, 2);

        @Test
        void holdsFromTheElevatorsTopThroughTheHoldBandOverItsReach() {
            assertTrue(column.holds(new Vec3(10.5, 65, -2.5)));
            assertTrue(column.holds(new Vec3(10.9, 73.9, -2.1)));
            assertFalse(column.holds(new Vec3(10.5, 74, -2.5)));
            assertFalse(column.holds(new Vec3(10.5, 64.9, -2.5)));
            assertFalse(column.holds(new Vec3(11.1, 66, -2.5)));
        }

        @Test
        void cancelsARiseOverItsTop() {
            Vec3 held = column.pushed(new Vec3(0, 0.3, 0), new Vec3(10.5, 73.2, -2.5), false).orElseThrow();

            assertEquals(0, held.y, SAME);
        }

        @Test
        void leavesAFallOverItsTop() {
            Vec3 held = column.pushed(new Vec3(0, -0.05, 0), new Vec3(10.5, 73.2, -2.5), false).orElseThrow();

            assertEquals(-0.05, held.y, SAME);
        }

        @Test
        void liftsAtTheRise() {
            Vec3 lifted = column.pushed(new Vec3(0.1, -0.2, 0), new Vec3(10.5, 66, -2.5), false).orElseThrow();

            assertEquals(new Vec3(0.1, ElevatorColumn.RISE, 0), lifted);
        }

        @Test
        void easesOntoItsTop() {
            Vec3 lifted = column.pushed(Vec3.ZERO, new Vec3(10.5, 72.75, -2.5), false).orElseThrow();

            assertEquals(0.25, lifted.y, SAME);
        }

        @Test
        void sneakingTakesNoRiseAndSinksSlowly() {
            Vec3 sunk = column.pushed(new Vec3(0, -0.5, 0), new Vec3(10.5, 66, -2.5), true).orElseThrow();

            assertEquals(-ElevatorColumn.SNEAK_FALL_CAP, sunk.y, SAME);
        }

        @Test
        void boxSpansTheColumn() {
            assertEquals(65, column.box().minY, SAME);
            assertEquals(74, column.box().maxY, SAME);
        }
    }

    @Nested
    class DownColumn {
        private final ElevatorColumn column = ElevatorColumn.of(ELEVATOR, Direction.DOWN, 1);

        @Test
        void holdsUnderTheElevatorToItsReach() {
            assertTrue(column.holds(new Vec3(10.5, 63.5, -2.5)));
            assertTrue(column.holds(new Vec3(10.5, 60, -2.5)));
            assertFalse(column.holds(new Vec3(10.5, 59.9, -2.5)));
            assertFalse(column.holds(new Vec3(10.5, 64, -2.5)));
        }

        @Test
        void speedsAFallByThePush() {
            Vec3 pushed = column.pushed(new Vec3(0, -0.1, 0), new Vec3(10.5, 62, -2.5), false).orElseThrow();

            assertEquals(-0.1 - ElevatorColumn.DESCENT_PUSH, pushed.y, SAME);
        }

        @Test
        void capsAFastFall() {
            Vec3 pushed = column.pushed(new Vec3(0, -2, 0), new Vec3(10.5, 62, -2.5), false).orElseThrow();

            assertEquals(-ElevatorColumn.DESCENT_CAP, pushed.y, SAME);
        }

        @Test
        void boxSpansTheColumn() {
            assertEquals(60, column.box().minY, SAME);
            assertEquals(64, column.box().maxY, SAME);
        }
    }

    @Test
    void unpoweredColumnLiftsAtTheRise() {
        ElevatorColumn column = ElevatorColumn.of(ELEVATOR, Direction.UP, 0);

        assertEquals(Optional.of(new Vec3(0, ElevatorColumn.RISE, 0)),
                column.pushed(Vec3.ZERO, new Vec3(10.5, 65, -2.5), false));
    }
}
