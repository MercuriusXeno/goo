package com.mercuriusxeno.goo.gametest;

import com.mercuriusxeno.goo.block.alientech.AlienElevatorBlock;
import com.mercuriusxeno.goo.lunar.BuildingVarietal;
import com.mercuriusxeno.goo.lunar.EldritchBuildingPiece;
import com.mercuriusxeno.goo.lunar.EldritchSpires;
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
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.Arrays;
import java.util.function.Consumer;

/**
 * Gametests for eldritch ground's spires: each of the four built from its piece on a flat floor in goo:lunar stands its
 * varietal's shape.
 * decision eldritch-spires-come-as-hollow-thorn-split-and-fallen
 */
@RegistersGameTests
public final class EldritchSpireTests {

    private static final String ELDRITCH_SPIRES_BUILD_THEIR_VARIETALS = "eldritch_spires_build_their_varietals";
    private static final String HOLLOW_SPIRE_LIFTS_A_MOB_TO_ITS_CHAMBER = "hollow_spire_lifts_a_mob_to_its_chamber";
    /** The spires' flat floor, far from every other lunar test's ground and low enough for the tallest spire. */
    private static final BlockPos FLOOR_CORNER = new BlockPos(6600, 100, 6000);
    private static final int FLOOR_LENGTH = 72;
    private static final int FLOOR_DEPTH = 16;
    private static final int FLOOR_THICKNESS = 4;
    private static final BlockPos HOLLOW = FLOOR_CORNER.offset(6, 0, 8);
    private static final BlockPos THORN = FLOOR_CORNER.offset(16, 0, 8);
    private static final BlockPos TWO_PRONGS = FLOOR_CORNER.offset(28, 0, 8);
    private static final BlockPos THREE_PRONGS = FLOOR_CORNER.offset(40, 0, 8);
    private static final BlockPos FALLEN = FLOOR_CORNER.offset(58, 0, 8);
    /** The lift test's floor, in a chunk of its own apart from every other lunar test's ground, and its spire. */
    private static final BlockPos LIFT_FLOOR_CORNER = new BlockPos(6704, 100, 6096);
    private static final int LIFT_FLOOR_SIZE = 15;
    private static final BlockPos LIFT_HOLLOW = LIFT_FLOOR_CORNER.offset(8, 0, 8);
    /** The chunks each way of the lift test's chunk that stand loaded before its entities tick. */
    private static final int ENTITY_TICKING_REACH = 2;
    /** The ticks a pig rides before its height is read: the tallest spire at the elevator's rise, and slack. */
    private static final int LIFT_TICKS = 300;
    /** The designs' places, from each spire's origin: the shafts' row, and the down shaft west of the up one. */
    private static final int SHAFT_NORTH = -1;
    private static final int DOWN_SHAFT_EAST = -1;
    private static final int CHAMBER_DEPTH = 4;
    private static final int THORN_HEIGHT = 16;
    private static final int THORN_REACH = 4;
    private static final int TRUNK_HEIGHT = 6;
    private static final int PRONG_HEIGHT = 8;
    private static final int PRONG_REACH = 4;
    private static final int FALLEN_REACH = 6;
    /** The fallen spire's first broken-open room, three courses east of its stump's east face. */
    private static final int FIRST_ROOM_EAST = 0;
    private static final int FALLEN_HEART = 2;
    private static final int FALLEN_TOP = 3;
    /** The most seeds searched for a split spire of each prong count. */
    private static final long SEEDS_SEARCHED = 64L;

    private static final String HOLLOW_HEIGHT = "The hollow spire at %s should stand %d to %d high, as its seed sets "
            + "%d, roofs at %s with %s";
    private static final String ELEVATOR = "The hollow spire at %s should stand an elevator pointing %s at %s with a "
            + "redstone block behind it, stands %s by %s";
    private static final String LIFTED = "The hollow spire at %s should lift a pig on its up elevator into its chamber"
            + " at y %d, the pig's feet stand at %.2f after %d ticks";
    private static final String LARGE_CACHE = "The hollow spire at %s should hold a cache rolling the large eldritch "
            + "cache at %s, holds %s";
    private static final String NARROWING = "The thorn at %s should narrow as it rises, its courses %s";
    private static final String PRONGS = "The split spire at %s should fork into %d prongs, its top course holds %d";
    private static final String NO_SEED = "Some seed should set a split spire of %d prongs";
    private static final String FALLEN_EXTENT = "The fallen spire at %s should lie at least %d blocks along the ground, "
            + "lies %d";
    private static final String FALLEN_ROOM = "The fallen spire at %s should hold a room broken open at %s, reads %s";

    private EldritchSpireTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, ELDRITCH_SPIRES_BUILD_THEIR_VARIETALS,
                EldritchSpireTests::eldritchSpiresBuildTheirVarietals);
        GooTestFunctions.registerTest(registrar, HOLLOW_SPIRE_LIFTS_A_MOB_TO_ITS_CHAMBER,
                EldritchSpireTests::hollowSpireLiftsAMobToItsChamber);
    }

    /**
     * Lays a flat floor in goo:lunar and builds each spire's piece on it, facing south: a hollow spire stands its
     * seed's height of 30 to 50, an up elevator on a redstone block in its floor and a down elevator under a redstone
     * block at its roof serving its top chamber, where a cache rolls
     * the large eldritch cache table; a thorn narrows course by course to a point; split spires fork into two and three
     * prongs; a fallen spire lies at least eight blocks along the ground with a room broken open.
     *
     * @param helper the gametest helper
     */
    public static void eldritchSpiresBuildTheirVarietals(GameTestHelper helper) {
        ServerLevel lunar = LunarRuinTests.lunar(helper);
        EldritchCityTests.layFloor(lunar, FLOOR_CORNER, FLOOR_LENGTH, FLOOR_DEPTH, FLOOR_THICKNESS);
        EldritchCityTests.build(lunar, BuildingVarietal.HOLLOW, HOLLOW, 0L, 1);
        EldritchCityTests.build(lunar, BuildingVarietal.THORN, THORN, 0L, 1);
        EldritchCityTests.build(lunar, BuildingVarietal.FALLEN, FALLEN, 0L, 1);
        assertHollow(helper, lunar);
        assertThorn(helper, lunar);
        assertProngs(helper, lunar, TWO_PRONGS, EldritchSpires.FEWEST_PRONGS);
        assertProngs(helper, lunar, THREE_PRONGS, EldritchSpires.MOST_PRONGS);
        assertFallen(helper, lunar);
        helper.succeed();
    }

    private static void assertHollow(GameTestHelper helper, ServerLevel lunar) {
        int height = EldritchSpires.hollowHeight(0L);
        BlockState roof = lunar.getBlockState(HOLLOW.above(height));
        boolean inRange = height >= EldritchSpires.SHORTEST_HOLLOW && height <= EldritchSpires.TALLEST_HOLLOW;
        helper.assertTrue(inRange && EldritchCityTests.isCityBlock(roof) && lunar.getBlockState(HOLLOW.above(height + 1))
                .isAir(), String.format(HOLLOW_HEIGHT, HOLLOW, EldritchSpires.SHORTEST_HOLLOW,
                EldritchSpires.TALLEST_HOLLOW, height, HOLLOW.above(height), roof));
        int chamberFloor = height - CHAMBER_DEPTH;
        assertElevator(helper, HOLLOW.offset(0, 0, SHAFT_NORTH), Direction.UP, lunar);
        assertElevator(helper, HOLLOW.offset(DOWN_SHAFT_EAST, height - 1, SHAFT_NORTH), Direction.DOWN, lunar);
        BlockPos cache = HOLLOW.offset(1, chamberFloor + 1, 1);
        Object rolled = lunar.getBlockEntity(cache) instanceof RandomizableContainerBlockEntity container
                && lunar.getBlockState(cache).is(GooBlocks.ALIEN_CACHE.get()) ? container.getLootTable() : null;
        helper.assertTrue(EldritchBuildingPiece.LARGE_CACHE_LOOT.equals(rolled), String.format(LARGE_CACHE, HOLLOW,
                cache, rolled));
    }

    /**
     * Asserts an alien elevator stands at a spot pointing a way, a redstone block on its far side from its shaft.
     */
    private static void assertElevator(GameTestHelper helper, BlockPos at, Direction facing, ServerLevel lunar) {
        BlockState elevator = lunar.getBlockState(at);
        BlockState power = lunar.getBlockState(at.relative(facing.getOpposite()));
        boolean stands = elevator.is(GooBlocks.ALIEN_ELEVATOR.get())
                && elevator.getValue(AlienElevatorBlock.FACING) == facing && power.is(Blocks.REDSTONE_BLOCK);
        helper.assertTrue(stands, String.format(ELEVATOR, HOLLOW, facing.getSerializedName(), at, elevator, power));
    }

    /**
     * Lays a flat floor in goo:lunar in a forced chunk of its own, builds a hollow spire on it and, once the chunk's
     * entities tick, stands a pig on the spire's up elevator: the elevator lifts it up the shaft through the chamber
     * floor into its top chamber.
     * decision tall-eldritch-buildings-climb-by-elevator-shafts
     *
     * @param helper the gametest helper
     */
    public static void hollowSpireLiftsAMobToItsChamber(GameTestHelper helper) {
        ServerLevel lunar = LunarRuinTests.lunar(helper);
        EldritchCityTests.layFloor(lunar, LIFT_FLOOR_CORNER, LIFT_FLOOR_SIZE, LIFT_FLOOR_SIZE, FLOOR_THICKNESS);
        EldritchCityTests.build(lunar, BuildingVarietal.HOLLOW, LIFT_HOLLOW, 0L, 1);
        int chunkX = LIFT_HOLLOW.getX() >> 4;
        int chunkZ = LIFT_HOLLOW.getZ() >> 4;
        lunar.setChunkForced(chunkX, chunkZ, true);
        for (int dx = -ENTITY_TICKING_REACH; dx <= ENTITY_TICKING_REACH; dx++) {
            for (int dz = -ENTITY_TICKING_REACH; dz <= ENTITY_TICKING_REACH; dz++) {
                lunar.getChunk(chunkX + dx, chunkZ + dz);
            }
        }
        int chamber = LIFT_HOLLOW.getY() + EldritchSpires.hollowHeight(0L) - CHAMBER_DEPTH + 1;
        Pig[] rider = {null};
        int[] ridden = {0};
        helper.onEachTick(() -> {
            if (rider[0] == null) {
                if (lunar.isPositionEntityTicking(LIFT_HOLLOW)) {
                    rider[0] = pigOn(lunar, LIFT_HOLLOW.offset(0, 1, SHAFT_NORTH));
                }
                return;
            }
            if (rider[0].getY() < chamber && ++ridden[0] < LIFT_TICKS) {
                return;
            }
            double feet = rider[0].getY();
            rider[0].discard();
            lunar.setChunkForced(chunkX, chunkZ, false);
            helper.assertTrue(feet >= chamber, String.format(LIFTED, LIFT_HOLLOW, chamber, feet, ridden[0]));
            helper.succeed();
        });
    }

    private static Pig pigOn(ServerLevel lunar, BlockPos feet) {
        Pig pig = EntityTypes.PIG.create(lunar, EntitySpawnReason.COMMAND);
        pig.setPos(Vec3.atBottomCenterOf(feet));
        pig.removeFreeWill();
        pig.setPersistenceRequired();
        pig.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, LIFT_TICKS * 2));
        lunar.addFreshEntity(pig);
        return pig;
    }

    /** Asserts the thorn's courses hold no more blocks than the course under them, down to a single block at its tip. */
    private static void assertThorn(GameTestHelper helper, ServerLevel lunar) {
        int[] courses = new int[THORN_HEIGHT];
        for (int dy = 1; dy < THORN_HEIGHT; dy++) {
            courses[dy] = solidsIn(lunar, new BoundingBox(THORN.getX() - THORN_REACH, THORN.getY() + dy,
                    THORN.getZ() - THORN_REACH, THORN.getX() + THORN_REACH, THORN.getY() + dy, THORN.getZ() + THORN_REACH));
        }
        boolean narrows = courses[THORN_HEIGHT - 1] == 1 && courses[1] > courses[THORN_HEIGHT - 1];
        for (int dy = 2; dy < THORN_HEIGHT; dy++) {
            narrows &= courses[dy] <= courses[dy - 1];
        }
        helper.assertTrue(narrows, String.format(NARROWING, THORN, Arrays.toString(courses)));
    }

    private static void assertProngs(GameTestHelper helper, ServerLevel lunar, BlockPos origin, int prongs) {
        long seed = prongSeed(helper, prongs);
        EldritchCityTests.build(lunar, BuildingVarietal.SPLIT, origin, seed, 1);
        int top = origin.getY() + TRUNK_HEIGHT + PRONG_HEIGHT;
        int count = solidsIn(lunar, new BoundingBox(origin.getX() - PRONG_REACH, top, origin.getZ() - PRONG_REACH,
                origin.getX() + PRONG_REACH, top, origin.getZ() + PRONG_REACH));
        helper.assertTrue(count == prongs, String.format(PRONGS, origin, prongs, count));
    }

    private static void assertFallen(GameTestHelper helper, ServerLevel lunar) {
        int west = Integer.MAX_VALUE;
        int east = Integer.MIN_VALUE;
        for (int dx = -FALLEN_REACH; dx <= FALLEN_REACH; dx++) {
            BlockState wall = lunar.getBlockState(FALLEN.offset(dx, 1, 0));
            if (EldritchCityTests.isCityBlock(wall)) {
                west = Math.min(west, dx);
                east = Math.max(east, dx);
            }
        }
        int length = east - west + 1;
        helper.assertTrue(length >= EldritchSpires.FALLEN_LENGTH, String.format(FALLEN_EXTENT, FALLEN,
                EldritchSpires.FALLEN_LENGTH, length));
        for (BlockPos open : new BlockPos[]{FALLEN.offset(FIRST_ROOM_EAST, FALLEN_HEART, 0),
                FALLEN.offset(FIRST_ROOM_EAST, FALLEN_TOP, 0)}) {
            helper.assertTrue(lunar.getBlockState(open).isAir(), String.format(FALLEN_ROOM, FALLEN, open,
                    lunar.getBlockState(open)));
        }
    }

    private static int solidsIn(ServerLevel lunar, BoundingBox box) {
        int solids = 0;
        for (BlockPos at : LunarRuinTests.blocksIn(box)) {
            solids += lunar.getBlockState(at).isAir() ? 0 : 1;
        }
        return solids;
    }

    private static long prongSeed(GameTestHelper helper, int prongs) {
        for (long seed = 0L; seed < SEEDS_SEARCHED; seed++) {
            if (EldritchSpires.prongs(seed) == prongs) {
                return seed;
            }
        }
        helper.fail(String.format(NO_SEED, prongs));
        return 0L;
    }
}
