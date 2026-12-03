package com.mercuriusxeno.goo.gametest;

import com.mercuriusxeno.goo.block.alientech.AlienElevatorBlock;
import com.mercuriusxeno.goo.block.alientech.ElevatorColumn;
import com.mercuriusxeno.goo.lunar.Lunar;
import com.mercuriusxeno.goo.registry.GooBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.List;
import java.util.function.Consumer;

/**
 * Gametests for the alien elevator in goo:lunar, each laying its own stone shafts high over the terrain: an up
 * elevator lifts a pig standing on it to the top of its reach, four blocks a level, at a signal of 2 carried down a
 * line of redstone dust and at the full 15 of a redstone block under it, and an unpowered one lifts it the full sixty;
 * an unpowered down elevator pushes a pig falling down its column faster than a pig falls unaided beside it, no
 * faster than its cap.
 * decision alien-elevator-pushes-up-or-down-its-column
 * decision alien-elevator-reaches-four-blocks-per-redstone-level
 */
@RegistersGameTests
public final class AlienElevatorTests {
    private static final String ALIEN_ELEVATOR_LIFTS_FOUR_BLOCKS_PER_LEVEL = "alien_elevator_lifts_four_blocks_per_level";
    private static final String ALIEN_ELEVATOR_PUSHES_A_FALL_DOWN_ITS_COLUMN =
            "alien_elevator_pushes_a_fall_down_its_column";

    private static final String LUNAR_REQUIRED = "The server should hold goo:lunar";
    private static final String LIFTED = "A pig on an up elevator at signal %d should rise to within a block of its %d"
            + " block reach and no higher, rose %.2f";
    private static final String OVER_THE_CAP = "A pig the down elevator pushes should fall no faster than %.2f a tick,"
            + " fell %.3f";
    private static final String NOT_FASTER = "A pig the down elevator pushes should fall farther than one falling"
            + " unaided in lunar over %d ticks, fell %.2f against %.2f";

    /** How far under the build limit each site's elevators stand, room for a full reach over them. */
    private static final int UNDER_THE_TOP = 80;
    private static final int SITE_Z = LunarSites.ROW_Z;
    /** The chunks each way of a site that stand loaded before its own chunk's entities tick. */
    private static final int ENTITY_TICKING_REACH = 2;
    private static final int BREATH_TICKS = 2400;

    /** The signal the dust line carries to the low elevator, fourteen dust long from its redstone block. */
    private static final int LOW_SIGNAL = 2;
    private static final int FULL_SIGNAL = 15;
    private static final int DUST_LINE = FULL_SIGNAL - LOW_SIGNAL + 1;
    private static final int LOW_SHAFT_X = LunarSites.ELEVATOR_LIFT_X + 6;
    private static final int LOW_SHAFT_Z = SITE_Z - 6;
    private static final int UNPOWERED_SHAFT_Z = SITE_Z + 5;
    /** The ticks a pig rides before its rise is read: a full reach at the rise, and slack to settle on the top. */
    private static final int RIDE_TICKS = (int) (ElevatorColumn.reachOf(FULL_SIGNAL) / ElevatorColumn.RISE) + 60;
    /** The shaft over each lift elevator stands this much past its reach. */
    private static final int SHAFT_SLACK = 6;
    private static final double SHORT_OF_THE_TOP = 1.0;
    private static final double PAST_THE_TOP = 0.5;
    /** The signal an elevator with no redstone by it holds, which reaches as far as a full one. */
    private static final int NO_SIGNAL = 0;

    /** How deep the down shaft runs under its elevator. */
    private static final int DESCENT_DEPTH = 40;
    private static final int UNAIDED_SHAFT_OFFSET = 6;
    /** The ticks the falls are compared over, short of either pig reaching its floor. */
    private static final int FALL_TICKS = 30;
    private static final double SAME = 1e-6;

    private AlienElevatorTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, ALIEN_ELEVATOR_LIFTS_FOUR_BLOCKS_PER_LEVEL,
                AlienElevatorTests::alienElevatorLiftsFourBlocksPerLevel);
        GooTestFunctions.registerTest(registrar, ALIEN_ELEVATOR_PUSHES_A_FALL_DOWN_ITS_COLUMN,
                AlienElevatorTests::alienElevatorPushesAFallDownItsColumn);
    }

    /**
     * Three up elevators in walled one-wide shafts: one fed a signal of 2 by a line of dust from a redstone block,
     * one standing on a redstone block, and one unpowered. Once the site's entities tick a pig stands on each, and
     * after a full reach's ride each has risen to within a block of its reach and no higher: 8 blocks at a signal of
     * 2, and 60 both at the full signal and unpowered.
     *
     * @param helper the gametest helper
     */
    public static void alienElevatorLiftsFourBlocksPerLevel(GameTestHelper helper) {
        ServerLevel lunar = lunarOf(helper);
        BlockPos site = new BlockPos(LunarSites.ELEVATOR_LIFT_X, lunar.getMaxY() - UNDER_THE_TOP, SITE_Z);
        forceSite(lunar, site);
        BlockPos low = new BlockPos(LOW_SHAFT_X, site.getY(), LOW_SHAFT_Z);
        BlockPos full = site;
        BlockPos unpowered = new BlockPos(site.getX(), site.getY(), UNPOWERED_SHAFT_Z);
        layLowElevator(lunar, low);
        lunar.setBlockAndUpdate(full.below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        layElevator(lunar, full, Direction.UP);
        layElevator(lunar, unpowered, Direction.UP);
        layShaft(lunar, low.above(), ElevatorColumn.reachOf(LOW_SIGNAL) + SHAFT_SLACK);
        layShaft(lunar, full.above(), ElevatorColumn.reachOf(FULL_SIGNAL) + SHAFT_SLACK);
        layShaft(lunar, unpowered.above(), ElevatorColumn.reachOf(FULL_SIGNAL) + SHAFT_SLACK);
        List<BlockPos> elevators = List.of(low, full, unpowered);
        Pig[] riders = new Pig[elevators.size()];
        double[] rose = new double[elevators.size()];
        int[] ridden = {-1};
        helper.onEachTick(() -> {
            if (ridden[0] < 0) {
                if (!lunar.isPositionEntityTicking(site)) {
                    return;
                }
                for (int i = 0; i < riders.length; i++) {
                    riders[i] = pigAt(lunar, Vec3.atBottomCenterOf(elevators.get(i).above()));
                }
                ridden[0] = 0;
                return;
            }
            for (int i = 0; i < riders.length; i++) {
                rose[i] = Math.max(rose[i], riders[i].getY() - (elevators.get(i).getY() + 1));
            }
            if (++ridden[0] < RIDE_TICKS) {
                return;
            }
            for (Pig rider : riders) {
                rider.discard();
            }
            lunar.setChunkForced(site.getX() >> 4, site.getZ() >> 4, false);
            assertLifted(helper, LOW_SIGNAL, rose[0]);
            assertLifted(helper, FULL_SIGNAL, rose[1]);
            assertLiftedTo(helper, NO_SIGNAL, ElevatorColumn.reachOf(FULL_SIGNAL), rose[2]);
            helper.succeed();
        });
    }

    /**
     * An unpowered down elevator heads a walled shaft forty deep, and an open shaft as deep stands beside
     * it. Once the site's entities tick a pig hangs just under each shaft's head: over thirty ticks the pig under the
     * elevator falls no faster than its cap any tick, and farther than the pig falling unaided.
     *
     * @param helper the gametest helper
     */
    public static void alienElevatorPushesAFallDownItsColumn(GameTestHelper helper) {
        ServerLevel lunar = lunarOf(helper);
        BlockPos floor = new BlockPos(LunarSites.ELEVATOR_DESCENT_X, lunar.getMaxY() - UNDER_THE_TOP, SITE_Z);
        forceSite(lunar, floor);
        BlockPos elevator = floor.above(DESCENT_DEPTH);
        BlockPos unaidedFloor = floor.east(UNAIDED_SHAFT_OFFSET);
        lunar.setBlockAndUpdate(floor.below(), Blocks.STONE.defaultBlockState());
        lunar.setBlockAndUpdate(unaidedFloor.below(), Blocks.STONE.defaultBlockState());
        layShaft(lunar, floor, DESCENT_DEPTH);
        layShaft(lunar, unaidedFloor, DESCENT_DEPTH);
        layElevator(lunar, elevator, Direction.DOWN);
        Pig[] pigs = new Pig[2];
        double[] last = new double[2];
        double[] start = new double[2];
        int[] fallen = {-1};
        helper.onEachTick(() -> {
            if (fallen[0] < 0) {
                if (!lunar.isPositionEntityTicking(floor)) {
                    return;
                }
                pigs[0] = pigAt(lunar, Vec3.atBottomCenterOf(elevator.below(2)));
                pigs[1] = pigAt(lunar, Vec3.atBottomCenterOf(unaidedFloor.above(DESCENT_DEPTH - 2)));
                for (int i = 0; i < pigs.length; i++) {
                    start[i] = pigs[i].getY();
                    last[i] = start[i];
                }
                fallen[0] = 0;
                return;
            }
            double fell = last[0] - pigs[0].getY();
            helper.assertTrue(fell <= ElevatorColumn.DESCENT_CAP + SAME,
                    String.format(OVER_THE_CAP, ElevatorColumn.DESCENT_CAP, fell));
            last[0] = pigs[0].getY();
            if (++fallen[0] < FALL_TICKS) {
                return;
            }
            double pushedDrop = start[0] - pigs[0].getY();
            double unaidedDrop = start[1] - pigs[1].getY();
            for (Pig pig : pigs) {
                pig.discard();
            }
            lunar.setChunkForced(floor.getX() >> 4, floor.getZ() >> 4, false);
            helper.assertTrue(unaidedDrop > 0 && pushedDrop > unaidedDrop,
                    String.format(NOT_FASTER, FALL_TICKS, pushedDrop, unaidedDrop));
            helper.succeed();
        });
    }

    private static void assertLifted(GameTestHelper helper, int signal, double rose) {
        assertLiftedTo(helper, signal, ElevatorColumn.reachOf(signal), rose);
    }

    private static void assertLiftedTo(GameTestHelper helper, int signal, int reach, double rose) {
        helper.assertTrue(rose >= reach - SHORT_OF_THE_TOP && rose <= reach + PAST_THE_TOP,
                String.format(LIFTED, signal, reach, rose));
    }

    private static ServerLevel lunarOf(GameTestHelper helper) {
        ServerLevel lunar = helper.getLevel().getServer().getLevel(Lunar.LEVEL);
        helper.assertTrue(lunar != null, LUNAR_REQUIRED);
        return lunar;
    }

    /**
     * Forces a site's chunk and loads those around it, so the site's entities tick.
     *
     * @param lunar goo:lunar
     * @param site  a block in the site's chunk
     */
    private static void forceSite(ServerLevel lunar, BlockPos site) {
        int chunkX = site.getX() >> 4;
        int chunkZ = site.getZ() >> 4;
        lunar.setChunkForced(chunkX, chunkZ, true);
        for (int dx = -ENTITY_TICKING_REACH; dx <= ENTITY_TICKING_REACH; dx++) {
            for (int dz = -ENTITY_TICKING_REACH; dz <= ENTITY_TICKING_REACH; dz++) {
                lunar.getChunk(chunkX + dx, chunkZ + dz);
            }
        }
    }

    /**
     * Lays the low elevator on stone with a redstone block west of it down a line of dust, each dust a level weaker,
     * so the elevator takes a signal of 2.
     *
     * @param lunar    goo:lunar
     * @param elevator where the elevator stands
     */
    private static void layLowElevator(ServerLevel lunar, BlockPos elevator) {
        BlockPos source = elevator.west(DUST_LINE + 1);
        for (int west = 0; west <= DUST_LINE + 1; west++) {
            lunar.setBlockAndUpdate(elevator.west(west).below(), Blocks.STONE.defaultBlockState());
        }
        lunar.setBlockAndUpdate(source, Blocks.REDSTONE_BLOCK.defaultBlockState());
        for (int dust = 1; dust <= DUST_LINE; dust++) {
            lunar.setBlockAndUpdate(source.east(dust), Blocks.REDSTONE_WIRE.defaultBlockState());
        }
        layElevator(lunar, elevator, Direction.UP);
    }

    private static void layElevator(ServerLevel lunar, BlockPos at, Direction facing) {
        BlockState elevator = GooBlocks.ALIEN_ELEVATOR.get().defaultBlockState()
                .setValue(AlienElevatorBlock.FACING, facing);
        lunar.setBlockAndUpdate(at, elevator);
    }

    /**
     * Clears a one-wide shaft of air from a foot upward and walls it in stone on all four sides and its corners.
     *
     * @param lunar  goo:lunar
     * @param foot   the shaft's lowest air
     * @param height the shaft's height in blocks
     */
    private static void layShaft(ServerLevel lunar, BlockPos foot, int height) {
        for (int up = 0; up < height; up++) {
            BlockPos at = foot.above(up);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockState fill = dx == 0 && dz == 0 ? Blocks.AIR.defaultBlockState()
                            : Blocks.STONE.defaultBlockState();
                    lunar.setBlockAndUpdate(at.offset(dx, 0, dz), fill);
                }
            }
        }
    }

    /**
     * Adds a pig at a point that wanders nowhere and breathes in lunar's airlessness.
     *
     * @param lunar goo:lunar
     * @param feet  where its feet stand
     * @return the pig
     */
    private static Pig pigAt(ServerLevel lunar, Vec3 feet) {
        Pig pig = EntityTypes.PIG.create(lunar, EntitySpawnReason.COMMAND);
        pig.setPos(feet);
        pig.removeFreeWill();
        pig.setPersistenceRequired();
        pig.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, BREATH_TICKS));
        lunar.addFreshEntity(pig);
        return pig;
    }
}
