package com.mercuriusxeno.goo.client.ability;

import com.mercuriusxeno.goo.block.alientech.ElevatorColumn;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import java.util.function.IntPredicate;

/**
 * The alien elevator's look: Updraft's wind lines leave the face an elevator points out of and run along its push,
 * rising from an up elevator and falling from a down one, as far as its reach or the first solid block in its column,
 * whichever comes first, on Updraft's cadence, so the force it pushes with is seen.
 * decision alien-elevator-blows-updraft-wind-along-its-push
 */
public final class ElevatorWind {

    private ElevatorWind() {
    }

    /**
     * Blows this tick's line along an elevator's column, on the elevator's tick of Updraft's cadence.
     *
     * @param level    the client level
     * @param elevator where the elevator stands
     * @param column   the column it pushes along
     */
    public static void blow(Level level, BlockPos elevator, ElevatorColumn column) {
        Minecraft mc = Minecraft.getInstance();
        long now = level.getGameTime();
        Vec3 camera = mc.gameRenderer.mainCamera().position();
        if (mc.isPaused() || !blowsOn(elevator, now, camera.distanceToSqr(Vec3.atCenterOf(elevator)))) {
            return;
        }
        BlockPos first = elevator.relative(column.facing());
        int run = runOf(column, step -> isSolid(level, first.relative(column.facing(), step)));
        if (run > 0) {
            WindLines.CLIENT.blowAlong(level.getRandom(), column.origin(), axisOf(column), ElevatorColumn.HALF_WIDTH,
                    run, now);
        }
    }

    /**
     * The gust a line blows along an elevator's column: from its face, the way it pushes, as long as the run.
     *
     * @param column the column
     * @param run    the open run the line takes, in blocks
     * @param alongX where across the face it leaves on x, -1 to 1 of the width inside the edge
     * @param alongZ where across the face it leaves on z, -1 to 1 of the width inside the edge
     * @return the gust
     */
    static SprayCone gustOf(ElevatorColumn column, double run, double alongX, double alongZ) {
        return WindLines.gust(column.origin(), axisOf(column), ElevatorColumn.HALF_WIDTH, run, alongX, alongZ);
    }

    /**
     * How far a column's lines run: its reach, cut short at the first solid block in it.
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
     * Whether an elevator blows its line on this tick: on Updraft's cadence, thinned past 64 blocks from the camera.
     *
     * @param elevator        where the elevator stands
     * @param gameTime        the game time
     * @param distanceSquared the elevator's distance from the camera, squared
     * @return true on the elevator's tick of the cadence
     */
    static boolean blowsOn(BlockPos elevator, long gameTime, double distanceSquared) {
        return UpdraftWind.blowsOnCadence(elevator, gameTime, distanceSquared);
    }

    private static Vec3 axisOf(ElevatorColumn column) {
        return new Vec3(0, column.facing().getStepY(), 0);
    }

    private static boolean isSolid(Level level, BlockPos pos) {
        return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }
}
