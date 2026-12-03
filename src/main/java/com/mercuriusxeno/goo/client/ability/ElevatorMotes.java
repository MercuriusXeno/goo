package com.mercuriusxeno.goo.client.ability;

import com.mercuriusxeno.goo.block.alientech.ElevatorColumn;
import com.mercuriusxeno.goo.registry.GooParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import java.util.function.IntPredicate;

/**
 * The alien elevator's look: its own glowing purple motes leave the face an elevator points out of and fly straight
 * along its push at the pace it carries a rider, rising from an up elevator and falling from a down one, each to the
 * end of the area it covers, its reach or the first solid block in its column, whichever comes first.
 * decision alien-elevator-streams-its-own-motes-along-its-push
 */
public final class ElevatorMotes {

    /** The game ticks between two motes. */
    private static final int TICKS_PER_MOTE = 2;
    /** How far toward the column's edge a mote may leave, as a share of its half width. */
    private static final double FACE_INSET = 0.8;
    /** A unit random spread across both sides, -1 to 1. */
    private static final double BOTH_SIDES = 2;

    /**
     * One mote's flight.
     *
     * @param start    where it leaves the elevator's face
     * @param velocity its velocity each tick, straight along the push
     * @param lifetime the ticks it lives, enough to cover the run
     */
    record Mote(Vec3 start, Vec3 velocity, int lifetime) {
    }

    private ElevatorMotes() {
    }

    /**
     * Streams this tick's mote along an elevator's column, on every second game tick.
     *
     * @param level    the client level
     * @param elevator where the elevator stands
     * @param column   the column it pushes along
     */
    public static void stream(Level level, BlockPos elevator, ElevatorColumn column) {
        if (!streamsOn(level.getGameTime())) {
            return;
        }
        BlockPos first = elevator.relative(column.facing());
        int run = runOf(column, step -> isSolid(level, first.relative(column.facing(), step)));
        if (run > 0) {
            RandomSource random = level.getRandom();
            fly(moteOf(column, run, bothSides(random.nextDouble()), bothSides(random.nextDouble())));
        }
    }

    /**
     * A mote along an elevator's column: from a point of its face, straight along its push at the rider's pace,
     * living until it covers the run.
     *
     * @param column the column
     * @param run    the open run it covers, in blocks
     * @param alongX where across the face it leaves on x, -1 to 1 of the width inside the edge
     * @param alongZ where across the face it leaves on z, -1 to 1 of the width inside the edge
     * @return the mote
     */
    static Mote moteOf(ElevatorColumn column, int run, double alongX, double alongZ) {
        double inside = ElevatorColumn.HALF_WIDTH * FACE_INSET;
        double pace = paceOf(column.facing());
        Vec3 start = column.origin().add(alongX * inside, 0, alongZ * inside);
        return new Mote(start, new Vec3(0, column.facing().getStepY() * pace, 0), (int) Math.ceil(run / pace));
    }

    /**
     * The pace an elevator carries a rider at: its rise up, its fastest push down.
     *
     * @param facing the way the elevator pushes
     * @return the pace, in blocks a tick
     */
    private static double paceOf(Direction facing) {
        return facing == Direction.UP ? ElevatorColumn.RISE : ElevatorColumn.DESCENT_CAP;
    }

    /**
     * How far a column's motes run: its reach, cut short at the first solid block in it.
     *
     * @param column  the column
     * @param solidAt whether the block a number of steps along the column from its face is solid, the first block
     *                being step 0
     * @return the run in blocks
     */
    static int runOf(ElevatorColumn column, IntPredicate solidAt) {
        int reach = (int) column.reach();
        for (int step = 0; step < reach; step++) {
            if (solidAt.test(step)) {
                return step;
            }
        }
        return reach;
    }

    /**
     * Whether an elevator streams a mote on this tick: every second tick.
     *
     * @param gameTime the game time
     * @return true on a streaming tick
     */
    static boolean streamsOn(long gameTime) {
        return gameTime % TICKS_PER_MOTE == 0;
    }

    private static void fly(Mote mote) {
        Vec3 at = mote.start();
        Vec3 velocity = mote.velocity();
        Particle particle = Minecraft.getInstance().particleEngine.createParticle(GooParticles.ELEVATOR_MOTE.get(),
                at.x, at.y, at.z, velocity.x, velocity.y, velocity.z);
        if (particle != null) {
            particle.setLifetime(mote.lifetime());
        }
    }

    private static double bothSides(double unit) {
        return unit * BOTH_SIDES - 1;
    }

    private static boolean isSolid(Level level, BlockPos pos) {
        return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }
}
