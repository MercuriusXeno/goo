package com.mercuriusxeno.goo.gametest;

import com.mercuriusxeno.goo.block.alientech.AlienElevatorBlock;
import com.mercuriusxeno.goo.lunar.BuildingVarietal;
import com.mercuriusxeno.goo.lunar.EldritchBuildingPiece;
import com.mercuriusxeno.goo.lunar.EldritchBunkers;
import com.mercuriusxeno.goo.registry.GooBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Gametests for eldritch ground's bunkers: each of the four built from its piece into a deep flat floor in goo:lunar
 * stands its varietal's shape, its rooms under the ground's top.
 * decision eldritch-bunkers-come-as-buried-shaft-breached-and-cluster
 */
@RegistersGameTests
public final class EldritchBunkerTests {

    private static final String ELDRITCH_BUNKERS_BUILD_THEIR_VARIETALS = "eldritch_bunkers_build_their_varietals";
    /** The bunkers' flat floor, far from every other lunar test's ground, deep enough for the shaft's rooms. */
    private static final BlockPos FLOOR_CORNER = new BlockPos(6500, 120, 6000);
    private static final int FLOOR_LENGTH = 72;
    private static final int FLOOR_DEPTH = 16;
    private static final int FLOOR_THICKNESS = 12;
    private static final BlockPos BURIED = FLOOR_CORNER.offset(6, 0, 6);
    private static final BlockPos SHAFT = FLOOR_CORNER.offset(18, 0, 6);
    private static final BlockPos BREACHED = FLOOR_CORNER.offset(30, 0, 6);
    private static final BlockPos SMALL_CLUSTER = FLOOR_CORNER.offset(44, 0, 6);
    private static final BlockPos LARGE_CLUSTER = FLOOR_CORNER.offset(58, 0, 6);
    /** The designs' places, from each bunker's origin. */
    private static final int ROOM_BOTTOM = -2;
    private static final int CACHE_ROW = -2;
    private static final int CACHE_EAST = 2;
    private static final int DOOR_EAST = -2;
    private static final int BOX_FRONT = 1;
    private static final int BREACH_WEST = -1;
    private static final int BREACH_EAST = 2;
    private static final int RUBBLE_SOUTH = 2;
    private static final int SHAFT_COLUMN = -2;
    private static final int SHAFT_ROOM_BOTTOM = -7;
    private static final int SHAFT_ROOM_REACH = 2;
    private static final int CLUSTER_CORNER = 3;
    private static final int TRENCH_OPEN = -1;
    /** The most seeds searched for a cluster of each size. */
    private static final long SEEDS_SEARCHED = 64L;

    private static final String BUNKER_BLOCK = "The %s bunker at %s should stand %s at %s, stands %s";
    private static final String UNDER_GROUND = "The %s bunker's room at %s should lie under the ground's top at y %d";
    private static final String CACHE = "The %s bunker should hold a cache rolling the small eldritch cache at %s, holds %s";
    private static final String SHAFT_ELEVATOR = "The shaft bunker at %s should stand an elevator pointing %s at %s "
            + "with a redstone block behind it, stands %s by %s";
    private static final String NO_SEED = "Some seed should set a cluster of %d bunkers";
    private static final String CLUSTER_COUNT = "The bunker cluster at %s should hold %d bunkers, holds %d";
    private static final String UNLINKED = "The bunker cluster at %s should link its bunkers by trenches, reaches %d of %d";

    private EldritchBunkerTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, ELDRITCH_BUNKERS_BUILD_THEIR_VARIETALS,
                EldritchBunkerTests::eldritchBunkersBuildTheirVarietals);
    }

    /**
     * Lays a deep flat floor in goo:lunar and builds each bunker's piece into it, facing south: a half-buried bunker's
     * two rooms lie under the ground's top, a cache in each, a ramp down to its door; a shaft bunker's two shafts run open
     * from its hatch to its rooms, an up elevator on a redstone block in the rooms' floor and a down elevator under a
     * redstone block in the hatch's roof, a cache in each room; a breached bunker's front wall lies blown open, its broken end standing, rubble spilling out; and
     * clusters of three and four small bunkers stand linked by trenches.
     *
     * @param helper the gametest helper
     */
    public static void eldritchBunkersBuildTheirVarietals(GameTestHelper helper) {
        ServerLevel lunar = LunarRuinTests.lunar(helper);
        EldritchCityTests.layFloor(lunar, FLOOR_CORNER, FLOOR_LENGTH, FLOOR_DEPTH, FLOOR_THICKNESS);
        EldritchCityTests.build(lunar, BuildingVarietal.BURIED, BURIED, 0L, 1);
        EldritchCityTests.build(lunar, BuildingVarietal.SHAFT, SHAFT, 0L, 1);
        EldritchCityTests.build(lunar, BuildingVarietal.BREACHED, BREACHED, 0L, 1);
        assertBuried(helper, lunar);
        assertShaft(helper, lunar);
        assertBreached(helper, lunar);
        assertCluster(helper, lunar, SMALL_CLUSTER, EldritchBunkers.FEWEST_CLUSTER_BUNKERS);
        assertCluster(helper, lunar, LARGE_CLUSTER, EldritchBunkers.MOST_CLUSTER_BUNKERS);
        helper.succeed();
    }

    private static void assertBuried(GameTestHelper helper, ServerLevel lunar) {
        BlockPos room = BURIED.offset(-CACHE_EAST, ROOM_BOTTOM, 0);
        assertStands(helper, lunar, BuildingVarietal.BURIED, room, Blocks.AIR);
        helper.assertTrue(room.getY() < BURIED.getY(), String.format(UNDER_GROUND, BuildingVarietal.BURIED.spoken(),
                room, BURIED.getY()));
        assertCache(helper, lunar, BuildingVarietal.BURIED, BURIED.offset(-CACHE_EAST, ROOM_BOTTOM, CACHE_ROW));
        assertCache(helper, lunar, BuildingVarietal.BURIED, BURIED.offset(CACHE_EAST, ROOM_BOTTOM, CACHE_ROW));
        assertStands(helper, lunar, BuildingVarietal.BURIED, BURIED.offset(DOOR_EAST, ROOM_BOTTOM, BOX_FRONT),
                Blocks.AIR);
        assertStands(helper, lunar, BuildingVarietal.BURIED, BURIED.offset(DOOR_EAST, TRENCH_OPEN, BOX_FRONT + 1),
                Blocks.AIR);
        assertStands(helper, lunar, BuildingVarietal.BURIED, BURIED.offset(DOOR_EAST, ROOM_BOTTOM - 1, BOX_FRONT + 1),
                GooBlocks.ALIEN_TILE.get());
    }

    private static void assertShaft(GameTestHelper helper, ServerLevel lunar) {
        assertElevator(helper, lunar, SHAFT.offset(EldritchBunkers.UP_SHAFT_EAST, EldritchBunkers.SHAFT_ROOM_FLOOR,
                SHAFT_COLUMN), Direction.UP);
        assertElevator(helper, lunar, SHAFT.offset(EldritchBunkers.DOWN_SHAFT_EAST, EldritchBunkers.HATCH_ROOF,
                SHAFT_COLUMN), Direction.DOWN);
        for (int dy = SHAFT_ROOM_BOTTOM; dy < EldritchBunkers.HATCH_ROOF; dy++) {
            for (int east : new int[]{EldritchBunkers.UP_SHAFT_EAST, EldritchBunkers.DOWN_SHAFT_EAST}) {
                assertStands(helper, lunar, BuildingVarietal.SHAFT, SHAFT.offset(east, dy, SHAFT_COLUMN), Blocks.AIR);
            }
        }
        assertCache(helper, lunar, BuildingVarietal.SHAFT, SHAFT.offset(-SHAFT_ROOM_REACH, SHAFT_ROOM_BOTTOM,
                -SHAFT_ROOM_REACH));
        assertCache(helper, lunar, BuildingVarietal.SHAFT, SHAFT.offset(SHAFT_ROOM_REACH, SHAFT_ROOM_BOTTOM,
                SHAFT_ROOM_REACH));
    }

    /** Asserts an alien elevator stands at a spot pointing a way, a redstone block on its far side from its shaft. */
    private static void assertElevator(GameTestHelper helper, ServerLevel lunar, BlockPos at, Direction facing) {
        BlockState elevator = lunar.getBlockState(at);
        BlockState power = lunar.getBlockState(at.relative(facing.getOpposite()));
        boolean stands = elevator.is(GooBlocks.ALIEN_ELEVATOR.get())
                && elevator.getValue(AlienElevatorBlock.FACING) == facing && power.is(Blocks.REDSTONE_BLOCK);
        helper.assertTrue(stands, String.format(SHAFT_ELEVATOR, SHAFT, facing.getSerializedName(), at, elevator,
                power));
    }

    private static void assertBreached(GameTestHelper helper, ServerLevel lunar) {
        for (int dx = BREACH_WEST; dx <= BREACH_EAST; dx++) {
            for (int dy = ROOM_BOTTOM; dy <= BOX_FRONT; dy++) {
                assertStands(helper, lunar, BuildingVarietal.BREACHED, BREACHED.offset(dx, dy, BOX_FRONT), Blocks.AIR);
            }
            BlockState rubble = lunar.getBlockState(BREACHED.offset(dx, 1, RUBBLE_SOUTH));
            helper.assertTrue(rubble.is(GooBlocks.REGOLITH.get()) || rubble.is(GooBlocks.ANORTHOSITE.get()), String.format(
                    BUNKER_BLOCK, BuildingVarietal.BREACHED.spoken(), BREACHED, "rubble", BREACHED.offset(dx, 1,
                            RUBBLE_SOUTH), rubble));
        }
        BlockPos brokenEnd = BREACHED.offset(BREACH_WEST - 1, ROOM_BOTTOM, BOX_FRONT);
        BlockState standing = lunar.getBlockState(brokenEnd);
        helper.assertTrue(EldritchCityTests.isCityBlock(standing), String.format(BUNKER_BLOCK,
                BuildingVarietal.BREACHED.spoken(), BREACHED, "its wall", brokenEnd, standing));
    }

    /**
     * Builds a cluster of a size and asserts its bunkers stand at its corners under capped roofs, each room
     * reached from the first through its trenches.
     */
    private static void assertCluster(GameTestHelper helper, ServerLevel lunar, BlockPos origin, int size) {
        long seed = clusterSeed(helper, size);
        EldritchCityTests.build(lunar, BuildingVarietal.CLUSTER, origin, seed, 1);
        List<BlockPos> rooms = List.of(origin.offset(-CLUSTER_CORNER, ROOM_BOTTOM, -CLUSTER_CORNER),
                origin.offset(CLUSTER_CORNER, ROOM_BOTTOM, -CLUSTER_CORNER),
                origin.offset(CLUSTER_CORNER, ROOM_BOTTOM, CLUSTER_CORNER),
                origin.offset(-CLUSTER_CORNER, ROOM_BOTTOM, CLUSTER_CORNER));
        List<BlockPos> bunkers = rooms.stream().filter(room -> EldritchCityTests.isCityBlock(
                lunar.getBlockState(room.atY(origin.getY()))) && lunar.getBlockState(room).isAir()).toList();
        helper.assertTrue(bunkers.size() == size, String.format(CLUSTER_COUNT, origin, size, bunkers.size()));
        Set<BlockPos> reached = walk(lunar, bunkers.getFirst(), origin);
        long linked = bunkers.stream().filter(reached::contains).count();
        helper.assertTrue(linked == size, String.format(UNLINKED, origin, linked, size));
    }

    /** The open cells a walk through the cluster's lowest open course reaches from a room, inside the cluster. */
    private static Set<BlockPos> walk(ServerLevel lunar, BlockPos from, BlockPos origin) {
        Set<BlockPos> reached = new HashSet<>(List.of(from));
        Deque<BlockPos> walk = new ArrayDeque<>(List.of(from));
        while (!walk.isEmpty()) {
            BlockPos at = walk.poll();
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos next = at.relative(side);
                boolean inside = Math.abs(next.getX() - origin.getX()) <= CLUSTER_CORNER + 1
                        && Math.abs(next.getZ() - origin.getZ()) <= CLUSTER_CORNER + 1;
                if (inside && lunar.getBlockState(next).isAir() && reached.add(next)) {
                    walk.add(next);
                }
            }
        }
        return reached;
    }

    private static long clusterSeed(GameTestHelper helper, int size) {
        for (long seed = 0L; seed < SEEDS_SEARCHED; seed++) {
            if (EldritchBunkers.clusterBunkers(seed) == size) {
                return seed;
            }
        }
        helper.fail(String.format(NO_SEED, size));
        return 0L;
    }

    private static void assertStands(GameTestHelper helper, ServerLevel lunar, BuildingVarietal varietal, BlockPos at,
            Block block) {
        BlockState stands = lunar.getBlockState(at);
        helper.assertTrue(stands.is(block), String.format(BUNKER_BLOCK, varietal.spoken(), at, block, at, stands));
    }

    private static void assertCache(GameTestHelper helper, ServerLevel lunar, BuildingVarietal varietal, BlockPos at) {
        Object rolled = lunar.getBlockEntity(at) instanceof RandomizableContainerBlockEntity cache
                && lunar.getBlockState(at).is(GooBlocks.ALIEN_CACHE.get()) ? cache.getLootTable() : null;
        helper.assertTrue(EldritchBuildingPiece.CACHE_LOOT.equals(rolled), String.format(CACHE, varietal.spoken(), at,
                rolled));
    }
}
