package com.mercuriusxeno.goo.block.alientech;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.Optional;

/**
 * The column an alien elevator pushes along: a block wide, leaving the face the elevator points out of, four blocks
 * long for each level of the redstone signal it holds and sixty with none. Pointing up it lifts what stands in the column at Updraft's
 * rise, eased to land on the column's top and held there by a band over it that cancels a rise, and a sneaking rider
 * takes Updraft's sneak instead, no rise and a slow fall; pointing down it pushes a fall faster than the moon's gravity alone, no faster than its cap.
 * decision alien-elevator-pushes-up-or-down-its-column
 * decision alien-elevator-reaches-four-blocks-per-redstone-level
 *
 * @param facing the way the column runs from the elevator, up or down
 * @param origin the middle of the column's end at the elevator, on the face it points out of
 * @param reach  the column's length in blocks
 */
public record ElevatorColumn(Direction facing, Vec3 origin, double reach) {

    /** The blocks of reach each level of signal adds. */
    public static final int BLOCKS_PER_LEVEL = 4;
    /** The strongest redstone signal, whose reach an unpowered elevator takes. */
    private static final int FULL_SIGNAL = 15;
    /** Updraft's rise, in blocks per tick, which an up column lifts at. */
    public static final double RISE = 0.4;
    /** The speed a down column adds to a fall each tick, in blocks per tick. */
    public static final double DESCENT_PUSH = 0.15;
    /** The fastest a down column lets a fall run, in blocks per tick. */
    public static final double DESCENT_CAP = 0.6;
    /** The fastest a sneaking rider sinks in an up column, Updraft's fall cap. */
    public static final double SNEAK_FALL_CAP = 0.15;
    /** Half the column's width, around the middle of the elevator. */
    public static final double HALF_WIDTH = 0.5;
    /**
     * The band over an up column's top where a rise is cancelled, so a rider leaving the top under the moon's weak
     * gravity settles there rather than coasting blocks past it.
     */
    public static final double HOLD_HEIGHT = 1.0;

    /**
     * The column an elevator stands, its facing and its signal read from where it stands.
     *
     * @param elevator where the elevator stands
     * @param facing   the way it points, up or down
     * @param power    the redstone signal it holds, 0 to 15
     * @return the column
     */
    public static ElevatorColumn of(BlockPos elevator, Direction facing, int power) {
        Vec3 face = Vec3.atBottomCenterOf(elevator).add(0, facing == Direction.UP ? 1 : 0, 0);
        return new ElevatorColumn(facing, face, reachOf(power));
    }

    /**
     * How far a column reaches at a signal: four blocks a level, and with no signal the full sixty a full signal
     * reaches, so an elevator works unpowered and a signal dials it down.
     * decision alien-elevator-reaches-four-blocks-per-redstone-level
     *
     * @param power the redstone signal, 0 to 15
     * @return the reach in blocks
     */
    public static int reachOf(int power) {
        return BLOCKS_PER_LEVEL * (power == 0 ? FULL_SIGNAL : power);
    }

    /**
     * The box the column fills, an up column's hold band included.
     *
     * @return the box
     */
    public AABB box() {
        double length = facing == Direction.UP ? reach + HOLD_HEIGHT : reach;
        double top = facing == Direction.UP ? origin.y + length : origin.y;
        return new AABB(origin.x - HALF_WIDTH, top - length, origin.z - HALF_WIDTH, origin.x + HALF_WIDTH, top,
                origin.z + HALF_WIDTH);
    }

    /**
     * Whether a point stands in the column, an up column's hold band included: within its half width of the middle
     * on both level axes and along its length, an up column's far end left out and a down column's floor end kept,
     * so feet standing on the floor a down column reaches stand in it.
     *
     * @param feet the point, an entity's feet
     * @return true inside the column
     */
    public boolean holds(Vec3 feet) {
        if (Math.abs(feet.x - origin.x) > HALF_WIDTH || Math.abs(feet.z - origin.z) > HALF_WIDTH) {
            return false;
        }
        double along = alongOf(feet);
        if (facing == Direction.DOWN) {
            return along > 0 && along <= reach;
        }
        return along >= 0 && along < reach + HOLD_HEIGHT;
    }

    /**
     * The velocity the column hands an entity with its feet at a point, empty outside it.
     *
     * @param velocity the velocity now
     * @param feet     the entity's feet
     * @param sneaking whether the entity sneaks
     * @return the pushed velocity, empty outside the column
     */
    public Optional<Vec3> pushed(Vec3 velocity, Vec3 feet, boolean sneaking) {
        if (!holds(feet)) {
            return Optional.empty();
        }
        if (facing == Direction.DOWN) {
            return Optional.of(descended(velocity));
        }
        if (sneaking) {
            return Optional.of(new Vec3(velocity.x, Math.max(velocity.y, -SNEAK_FALL_CAP), velocity.z));
        }
        double toTop = reach - alongOf(feet);
        if (toTop <= 0) {
            return Optional.of(new Vec3(velocity.x, Math.min(velocity.y, 0), velocity.z));
        }
        return Optional.of(new Vec3(velocity.x, Math.max(velocity.y, Math.min(RISE, toTop)), velocity.z));
    }

    private double alongOf(Vec3 feet) {
        return facing == Direction.UP ? feet.y - origin.y : origin.y - feet.y;
    }

    /**
     * A velocity pushed down the column: its fall sped by the push each tick, no faster than the cap, its sideways
     * motion kept.
     *
     * @param velocity the velocity now
     * @return the descended velocity
     */
    static Vec3 descended(Vec3 velocity) {
        return new Vec3(velocity.x, Math.max(velocity.y - DESCENT_PUSH, -DESCENT_CAP), velocity.z);
    }
}
