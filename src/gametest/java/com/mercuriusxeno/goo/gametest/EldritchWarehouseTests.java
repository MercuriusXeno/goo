package com.mercuriusxeno.goo.gametest;

import com.mercuriusxeno.goo.lunar.BuildingVarietal;
import com.mercuriusxeno.goo.lunar.EldritchBuildingPiece;
import com.mercuriusxeno.goo.lunar.EldritchWarehouses;
import com.mercuriusxeno.goo.registry.GooBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.List;
import java.util.function.Consumer;

/**
 * Gametests for eldritch ground's warehouses: each of the four built from its piece on a flat floor in goo:lunar stands
 * its varietal's shape.
 * decision eldritch-warehouses-come-as-hall-collapsed-depot-and-yard
 */
@RegistersGameTests
public final class EldritchWarehouseTests {

    private static final String ELDRITCH_WAREHOUSES_BUILD_THEIR_VARIETALS = "eldritch_warehouses_build_their_varietals";
    /** The warehouses' flat floor, far from every other lunar test's ground. */
    private static final BlockPos FLOOR_CORNER = new BlockPos(6700, 100, 6000);
    private static final int FLOOR_LENGTH = 112;
    private static final int FLOOR_DEPTH = 16;
    private static final int FLOOR_THICKNESS = 4;
    private static final BlockPos HALL = FLOOR_CORNER.offset(6, 0, 8);
    private static final BlockPos COLLAPSED = FLOOR_CORNER.offset(36, 0, 8);
    private static final BlockPos DEPOT = FLOOR_CORNER.offset(66, 0, 8);
    private static final BlockPos YARD = FLOOR_CORNER.offset(82, 0, 8);
    /** The hall stands 25 blocks west to east and 11 north to south, and holds six large caches. */
    private static final int HALL_LENGTH = 25;
    private static final int HALL_DEPTH = 11;
    private static final int HALL_CACHES = 6;
    private static final int HALL_TOP = 5;
    private static final int CRATE_COURSE = 2;
    private static final int RACK_ROW = -2;
    private static final int RACK_EAST_MOST = 3;
    private static final int FULL_LIGHT = 15;

    private static final String HALL_SIZE = "The storage hall at %s should stand %d by %d, stands %d by %d";
    private static final String HALL_CACHE_COUNT = "The storage hall at %s should hold %d caches rolling the large "
            + "eldritch cache, holds %d";
    private static final String BURIED = "The collapsed warehouse's cache at %s should lie buried under rubble, reads %s "
            + "toward %s";
    private static final String NO_CACHE = "The collapsed warehouse should hold a large cache at %s, holds %s";
    private static final String DEPOT_TECH = "The tech depot at %s should rack alien tech at %s, holds %s";
    private static final String DEPOT_LIGHT = "The tech depot's light beacon at %s should give light %d, gives %d";
    private static final String YARD_WALL = "The loading yard at %s should wall its yard at %s, stands %s";

    private EldritchWarehouseTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, ELDRITCH_WAREHOUSES_BUILD_THEIR_VARIETALS,
                EldritchWarehouseTests::eldritchWarehousesBuildTheirVarietals);
    }

    /**
     * Lays a flat floor in goo:lunar and builds each warehouse's piece on it, facing south: a storage hall stands 25
     * by 11 holding six caches on the large eldritch cache table; a collapsed warehouse's caches lie buried under rubble;
     * a tech depot racks alien tech and its light beacons give full light, the floor's chunks held ticking as a player
     * there holds them; a loading yard walls its yard.
     *
     * @param helper the gametest helper
     */
    public static void eldritchWarehousesBuildTheirVarietals(GameTestHelper helper) {
        ServerLevel lunar = LunarRuinTests.lunar(helper);
        EldritchCityTests.layFloor(lunar, FLOOR_CORNER, FLOOR_LENGTH, FLOOR_DEPTH, FLOOR_THICKNESS);
        BoundingBox hall = EldritchCityTests.build(lunar, BuildingVarietal.HALL, HALL, 0L, 1);
        EldritchCityTests.build(lunar, BuildingVarietal.COLLAPSED, COLLAPSED, 0L, 1);
        EldritchCityTests.build(lunar, BuildingVarietal.DEPOT, DEPOT, 0L, 1);
        EldritchCityTests.build(lunar, BuildingVarietal.YARD, YARD, 0L, 1);
        assertHall(helper, lunar, hall);
        assertBuried(helper, lunar);
        for (int dx = -RACK_EAST_MOST; dx <= RACK_EAST_MOST; dx += CRATE_COURSE) {
            BlockPos rack = DEPOT.offset(dx, CRATE_COURSE, RACK_ROW);
            helper.assertFalse(lunar.getBlockState(rack).isAir(), String.format(DEPOT_TECH, DEPOT, rack,
                    lunar.getBlockState(rack)));
        }
        for (BlockPos wall : List.of(YARD.offset(EldritchWarehouses.YARD_EAST, 1, 0),
                YARD.offset(EldritchWarehouses.YARD_EAST - 1, 1, -EldritchWarehouses.YARD_REACH),
                YARD.offset(EldritchWarehouses.YARD_EAST - 1, 1, EldritchWarehouses.YARD_REACH))) {
            helper.assertTrue(lunar.getBlockState(wall).is(GooBlocks.ALIEN_STONE.get()), String.format(YARD_WALL, YARD,
                    wall, lunar.getBlockState(wall)));
        }
        List<ChunkPos> ticking = ChunkPos.rangeClosed(ChunkPos.containing(DEPOT.offset(-FLOOR_DEPTH, 0, -FLOOR_DEPTH)),
                ChunkPos.containing(DEPOT.offset(FLOOR_DEPTH, 0, FLOOR_DEPTH))).toList();
        ticking.forEach(chunk -> lunar.setChunkForced(chunk.x(), chunk.z(), true));
        helper.succeedWhen(() -> {
            for (int east : EldritchWarehouses.DEPOT_BEACONS_EAST) {
                BlockPos beacon = DEPOT.offset(east, 1, 1);
                int light = lunar.getBrightness(LightLayer.BLOCK, beacon);
                helper.assertTrue(lunar.getBlockState(beacon).is(GooBlocks.LIGHT_BEACON.get()) && light == FULL_LIGHT,
                        String.format(DEPOT_LIGHT, beacon, FULL_LIGHT, light));
            }
            ticking.forEach(chunk -> lunar.setChunkForced(chunk.x(), chunk.z(), false));
        });
    }

    private static void assertHall(GameTestHelper helper, ServerLevel lunar, BoundingBox hall) {
        int west = Integer.MAX_VALUE;
        int east = Integer.MIN_VALUE;
        int north = Integer.MAX_VALUE;
        int south = Integer.MIN_VALUE;
        int caches = 0;
        for (BlockPos at : LunarRuinTests.blocksIn(hall)) {
            BlockState state = lunar.getBlockState(at);
            if (at.getY() == HALL.getY() + 1 && state.is(GooBlocks.ALIEN_STONE.get())) {
                west = Math.min(west, at.getX());
                east = Math.max(east, at.getX());
                north = Math.min(north, at.getZ());
                south = Math.max(south, at.getZ());
            }
            boolean large = lunar.getBlockEntity(at) instanceof RandomizableContainerBlockEntity cache
                    && EldritchBuildingPiece.LARGE_CACHE_LOOT.equals(cache.getLootTable());
            caches += large && at.getY() <= HALL.getY() + HALL_TOP ? 1 : 0;
        }
        int length = east - west + 1;
        int depth = south - north + 1;
        helper.assertTrue(length == HALL_LENGTH && depth == HALL_DEPTH, String.format(HALL_SIZE, HALL, HALL_LENGTH,
                HALL_DEPTH, length, depth));
        helper.assertTrue(caches == HALL_CACHES, String.format(HALL_CACHE_COUNT, HALL, HALL_CACHES, caches));
    }

    /** Asserts each of the collapsed warehouse's caches stands with rubble on its four sides and over it. */
    private static void assertBuried(GameTestHelper helper, ServerLevel lunar) {
        for (int[] buried : EldritchWarehouses.BURIED_CACHES) {
            BlockPos cache = COLLAPSED.offset(buried[0], 1, buried[1]);
            helper.assertTrue(lunar.getBlockState(cache).is(GooBlocks.ALIEN_CACHE.get()), String.format(NO_CACHE, cache,
                    lunar.getBlockState(cache)));
            for (Direction side : List.of(Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST,
                    Direction.UP)) {
                Block over = lunar.getBlockState(cache.relative(side)).getBlock();
                helper.assertFalse(lunar.getBlockState(cache.relative(side)).isAir(), String.format(BURIED, cache, over,
                        side));
            }
        }
    }
}
