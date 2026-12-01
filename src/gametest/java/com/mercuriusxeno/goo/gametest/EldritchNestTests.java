package com.mercuriusxeno.goo.gametest;

import com.mercuriusxeno.goo.lunar.BuildingVarietal;
import com.mercuriusxeno.goo.lunar.EldritchNests;
import com.mercuriusxeno.goo.registry.GooBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Gametests for eldritch ground's nests: each of the four built from its piece on a thick flat floor in goo:lunar stands
 * its varietal's shape round its cache.
 * decision eldritch-nests-come-as-burrow-building-hive-and-pit
 */
@RegistersGameTests
public final class EldritchNestTests {

    private static final String ELDRITCH_NESTS_BUILD_THEIR_VARIETALS = "eldritch_nests_build_their_varietals";
    /** The nests' flat floor, far from every other lunar test's ground, thick enough for the pit. */
    private static final BlockPos FLOOR_CORNER = new BlockPos(7400, 100, 6000);
    private static final int FLOOR_LENGTH = 60;
    private static final int FLOOR_DEPTH = 20;
    private static final int FLOOR_THICKNESS = EldritchNests.PIT_DEPTH + 2;
    private static final BlockPos BURROW = FLOOR_CORNER.offset(6, 0, 10);
    private static final BlockPos BUILDING_NEST = FLOOR_CORNER.offset(20, 0, 10);
    private static final BlockPos HIVE = FLOOR_CORNER.offset(34, 0, 10);
    private static final BlockPos PIT = FLOOR_CORNER.offset(50, 0, 10);

    private static final String NEST_BLOCK = "The %s at %s should stand %s at %s, stands %s";
    private static final String LINING = "The burrow at %s should line its walls in breccia and anorthosite, both; lines %d "
            + "breccia and %d anorthosite of %d";
    private static final String CACHES = "The %s at %s should hold one cache, at %s; holds caches at %s";
    private static final String DEEPEST = "The hive at %s should hold its cache in the chamber farthest from its entrance "
            + "at %d south, the chamber at %d south; holds it at %s";

    private EldritchNestTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, ELDRITCH_NESTS_BUILD_THEIR_VARIETALS,
                EldritchNestTests::eldritchNestsBuildTheirVarietals);
    }

    /**
     * Lays a thick flat floor in goo:lunar and builds each nest's piece on it: the burrow's hollow lined in breccia and
     * anorthosite round its centre cache; the building nest's ruin with its one cache at its centre and its wall's corner standing; the hive's cache in
     * the chamber farthest from its entrance; the pit's shaft open to its depth, its ledges down its walls and its cache
     * on its floor.
     *
     * @param helper the gametest helper
     */
    public static void eldritchNestsBuildTheirVarietals(GameTestHelper helper) {
        ServerLevel lunar = LunarRuinTests.lunar(helper);
        EldritchCityTests.layFloor(lunar, FLOOR_CORNER, FLOOR_LENGTH, FLOOR_DEPTH, FLOOR_THICKNESS);
        BoundingBox burrow = EldritchCityTests.build(lunar, BuildingVarietal.BURROW, BURROW, 0L, 1);
        BoundingBox ruin = EldritchCityTests.build(lunar, BuildingVarietal.BUILDING_NEST, BUILDING_NEST, 0L, 1);
        BoundingBox hive = EldritchCityTests.build(lunar, BuildingVarietal.HIVE, HIVE, 0L, 1);
        BoundingBox pit = EldritchCityTests.build(lunar, BuildingVarietal.PIT, PIT, 0L, 1);
        assertBurrow(helper, lunar, burrow);
        BlockPos ruinCache = BUILDING_NEST.above(EldritchNests.RUIN_CACHE_COURSE);
        assertOneCache(helper, lunar, "building nest", ruin, ruinCache);
        BlockPos corner = BUILDING_NEST.offset(-2, 1, -2);
        helper.assertTrue(EldritchCityTests.isCityBlock(lunar.getBlockState(corner)), String.format(NEST_BLOCK,
                "building nest", BUILDING_NEST, "its wall's corner", corner, lunar.getBlockState(corner)));
        assertHive(helper, lunar, hive);
        assertPit(helper, lunar, pit);
        helper.succeed();
    }

    private static void assertBurrow(GameTestHelper helper, ServerLevel lunar, BoundingBox box) {
        assertOneCache(helper, lunar, "burrow", box, BURROW.above(EldritchNests.BURROW_FLOOR + 1));
        int lined = EldritchNests.BURROW_REACH + 1;
        int breccia = 0;
        int anorthosite = 0;
        int cells = 0;
        for (int dy = EldritchNests.BURROW_FLOOR + 1; dy < 0; dy++) {
            for (int along = -EldritchNests.BURROW_REACH; along <= EldritchNests.BURROW_REACH; along++) {
                for (BlockPos wall : List.of(BURROW.offset(-lined, dy, along), BURROW.offset(lined, dy, along),
                        BURROW.offset(along, dy, -lined))) {
                    BlockState state = lunar.getBlockState(wall);
                    breccia += state.is(GooBlocks.BRECCIA.get()) ? 1 : 0;
                    anorthosite += state.is(GooBlocks.ANORTHOSITE.get()) ? 1 : 0;
                    cells++;
                }
            }
        }
        boolean linedBoth = breccia > 0 && anorthosite > 0 && breccia + anorthosite == cells;
        helper.assertTrue(linedBoth, String.format(LINING, BURROW, breccia, anorthosite, cells));
        assertStands(helper, lunar, "burrow", BURROW.offset(1, -1, 1), Blocks.AIR);
    }

    private static void assertHive(GameTestHelper helper, ServerLevel lunar, BoundingBox box) {
        List<BlockPos> caches = cachesIn(lunar, box);
        int deepest = farthestChamber();
        boolean inDeepest = caches.size() == 1
                && EldritchNests.inChamber(caches.get(0).getX() - HIVE.getX(), caches.get(0).getZ() - HIVE.getZ(),
                        deepest);
        helper.assertTrue(inDeepest, String.format(DEEPEST, HIVE, EldritchNests.HIVE_ENTRANCE, deepest, caches));
        BlockPos crown = HIVE.offset(EldritchNests.HIVE_ENTRANCE - 1, EldritchNests.moundHeight(
                EldritchNests.HIVE_ENTRANCE - 1, 0), 0);
        assertStands(helper, lunar, "hive", crown, GooBlocks.BRECCIA.get());
        assertStands(helper, lunar, "hive", HIVE.above(EldritchNests.MOUND_TOP), GooBlocks.BRECCIA.get());
    }

    /** The hive chamber farthest from its entrance at the mound's south edge. */
    private static int farthestChamber() {
        int farthest = EldritchNests.HIVE_ENTRANCE;
        for (int chamber : EldritchNests.HIVE_CHAMBERS) {
            farthest = Math.min(farthest, chamber);
        }
        return farthest;
    }

    private static void assertPit(GameTestHelper helper, ServerLevel lunar, BoundingBox box) {
        BlockPos floorCache = PIT.above(1 - EldritchNests.PIT_DEPTH);
        assertOneCache(helper, lunar, "pit", box, floorCache);
        for (int dy = 2 - EldritchNests.PIT_DEPTH; dy <= 0; dy++) {
            assertStands(helper, lunar, "pit", PIT.above(dy), Blocks.AIR);
        }
        BlockState floor = lunar.getBlockState(PIT.above(-EldritchNests.PIT_DEPTH));
        helper.assertTrue(floor.is(GooBlocks.BRECCIA.get()) || floor.is(GooBlocks.ANORTHOSITE.get()), String.format(NEST_BLOCK, "pit",
                PIT, "its lined floor", PIT.above(-EldritchNests.PIT_DEPTH), floor));
        for (int[] ledge : EldritchNests.PIT_LEDGES) {
            assertStands(helper, lunar, "pit", PIT.offset(ledge[0], ledge[1], ledge[2]), GooBlocks.ALIEN_TILE.get());
        }
    }

    private static void assertOneCache(GameTestHelper helper, ServerLevel lunar, String nest, BoundingBox box,
            BlockPos at) {
        List<BlockPos> caches = cachesIn(lunar, box);
        helper.assertTrue(caches.equals(List.of(at)), String.format(CACHES, nest, box, at, caches));
    }

    private static List<BlockPos> cachesIn(ServerLevel lunar, BoundingBox box) {
        List<BlockPos> caches = new ArrayList<>();
        BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())
                .forEach(at -> {
                    if (lunar.getBlockState(at).is(GooBlocks.ALIEN_CACHE.get())) {
                        caches.add(at.immutable());
                    }
                });
        return caches;
    }

    private static void assertStands(GameTestHelper helper, ServerLevel lunar, String nest, BlockPos at,
            Block block) {
        BlockState stands = lunar.getBlockState(at);
        helper.assertTrue(stands.is(block), String.format(NEST_BLOCK, nest, at, block, at, stands));
    }
}
