package com.mercuriusxeno.goo.gametest;

import com.mercuriusxeno.goo.lunar.BuildingVarietal;
import com.mercuriusxeno.goo.lunar.EldritchBuildingPiece;
import com.mercuriusxeno.goo.lunar.EldritchObelisks;
import com.mercuriusxeno.goo.registry.GooBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.List;
import java.util.function.Consumer;

/**
 * Gametests for eldritch ground's obelisks: each of the four built from its piece on a flat floor in goo:lunar stands
 * its varietal's shape.
 * decision eldritch-obelisks-come-as-needle-broken-ring-and-humming
 */
@RegistersGameTests
public final class EldritchObeliskTests {

    private static final String ELDRITCH_OBELISKS_BUILD_THEIR_VARIETALS = "eldritch_obelisks_build_their_varietals";
    /** The obelisks' flat floor, far from every other lunar test's ground, deep enough for their buried parts. */
    private static final BlockPos FLOOR_CORNER = new BlockPos(6400, 120, 6000);
    private static final int FLOOR_LENGTH = 64;
    private static final int FLOOR_DEPTH = 16;
    private static final int FLOOR_THICKNESS = 8;
    private static final BlockPos NEEDLE = FLOOR_CORNER.offset(6, 0, 8);
    private static final BlockPos BROKEN = FLOOR_CORNER.offset(16, 0, 6);
    private static final BlockPos MARKER_RING = FLOOR_CORNER.offset(30, 0, 8);
    private static final BlockPos CACHE_RING = FLOOR_CORNER.offset(42, 0, 8);
    private static final BlockPos HUMMING = FLOOR_CORNER.offset(54, 0, 8);
    /** A ring's seed parity sets what its centre holds: even a marker, odd a cache. */
    private static final long MARKER_SEED = 0L;
    private static final long CACHE_SEED = 1L;
    /** The designs' places, from each obelisk's origin. */
    private static final int PLINTH_COURSES = 2;
    private static final int BURIED = -1;
    private static final int FIRST_SECTION_EAST = 2;
    private static final int PIT_HOLDS = -1;
    private static final int FULL_LIGHT = 15;
    /** The humming obelisk's beacon stands in its base's recess, a block south of its centre. */
    private static final BlockPos RECESS = new BlockPos(0, 1, 1);

    private static final String NEEDLE_HEIGHT = "The needle at %s should stand %d to %d high, as its seed sets %d, "
            + "stands %d";
    private static final String OBELISK_BLOCK = "The %s obelisk at %s should stand %s at %s, stands %s";
    private static final String UNDER_GROUND = "The broken obelisk's fallen section at %s should lie under the ground's "
            + "top at y %d";
    private static final String RING_CACHE = "The obelisk ring at %s should hold a cache rolling the small eldritch "
            + "cache at %s, holds %s";
    private static final String HUMMING_LIGHT = "The humming obelisk's light beacon at %s should give light %d, gives %d";

    private EldritchObeliskTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, ELDRITCH_OBELISKS_BUILD_THEIR_VARIETALS,
                EldritchObeliskTests::eldritchObelisksBuildTheirVarietals);
    }

    /**
     * Lays a flat floor in goo:lunar and builds each obelisk's piece on it, facing south: a needle stands its
     * seed's height of 12 to 20 on an breccia plinth; a broken obelisk's fallen sections lie under the ground's top
     * beside its stump; an obelisk ring's sunken centre holds a monolith marker or a cache rolling the small eldritch
     * cache; a humming obelisk's light beacon stands in the recess of its base giving full light, the floor's chunks held
     * ticking as a player standing there holds them.
     *
     * @param helper the gametest helper
     */
    public static void eldritchObelisksBuildTheirVarietals(GameTestHelper helper) {
        ServerLevel lunar = LunarRuinTests.lunar(helper);
        EldritchCityTests.layFloor(lunar, FLOOR_CORNER, FLOOR_LENGTH, FLOOR_DEPTH, FLOOR_THICKNESS);
        EldritchCityTests.build(lunar, BuildingVarietal.NEEDLE, NEEDLE, 0L, 1);
        EldritchCityTests.build(lunar, BuildingVarietal.BROKEN, BROKEN, 0L, 1);
        EldritchCityTests.build(lunar, BuildingVarietal.RING, MARKER_RING, MARKER_SEED, 1);
        EldritchCityTests.build(lunar, BuildingVarietal.RING, CACHE_RING, CACHE_SEED, 1);
        EldritchCityTests.build(lunar, BuildingVarietal.HUMMING, HUMMING, 0L, 1);
        assertNeedle(helper, lunar);
        assertWall(helper, lunar, BuildingVarietal.BROKEN, BROKEN.above());
        BlockPos fallen = BROKEN.offset(FIRST_SECTION_EAST, BURIED, 0);
        assertWall(helper, lunar, BuildingVarietal.BROKEN, fallen);
        helper.assertTrue(fallen.getY() < BROKEN.getY(), String.format(UNDER_GROUND, fallen, BROKEN.getY()));
        assertStands(helper, lunar, BuildingVarietal.RING, MARKER_RING.above(PIT_HOLDS), GooBlocks.MONOLITH_MARKER.get());
        BlockPos cache = CACHE_RING.above(PIT_HOLDS);
        Object rolled = lunar.getBlockEntity(cache) instanceof RandomizableContainerBlockEntity container
                && lunar.getBlockState(cache).is(GooBlocks.ALIEN_CACHE.get()) ? container.getLootTable() : null;
        helper.assertTrue(EldritchBuildingPiece.CACHE_LOOT.equals(rolled), String.format(RING_CACHE, CACHE_RING, cache,
                rolled));
        BlockPos beacon = HUMMING.offset(RECESS);
        assertStands(helper, lunar, BuildingVarietal.HUMMING, beacon, GooBlocks.LIGHT_BEACON.get());
        List<ChunkPos> ticking = ChunkPos.rangeClosed(ChunkPos.containing(FLOOR_CORNER),
                ChunkPos.containing(FLOOR_CORNER.offset(FLOOR_LENGTH, 0, FLOOR_DEPTH))).toList();
        ticking.forEach(chunk -> lunar.setChunkForced(chunk.x(), chunk.z(), true));
        helper.succeedWhen(() -> {
            int light = lunar.getBrightness(LightLayer.BLOCK, beacon);
            helper.assertTrue(light == FULL_LIGHT, String.format(HUMMING_LIGHT, beacon, FULL_LIGHT, light));
            ticking.forEach(chunk -> lunar.setChunkForced(chunk.x(), chunk.z(), false));
        });
    }

    /**
     * Asserts the needle's plinth of breccia and its capped shaft of alien blocks standing as high as its seed sets,
     * 12 to 20.
     */
    private static void assertNeedle(GameTestHelper helper, ServerLevel lunar) {
        for (int dy = 0; dy < PLINTH_COURSES; dy++) {
            assertStands(helper, lunar, BuildingVarietal.NEEDLE, NEEDLE.above(dy), GooBlocks.BRECCIA.get());
            assertStands(helper, lunar, BuildingVarietal.NEEDLE, NEEDLE.offset(1, dy, 1), GooBlocks.BRECCIA.get());
        }
        int top = PLINTH_COURSES;
        while (EldritchCityTests.isCityBlock(lunar.getBlockState(NEEDLE.above(top)))) {
            top++;
        }
        int expected = EldritchObelisks.needleHeight(0L);
        boolean inRange = top >= EldritchObelisks.SHORTEST_NEEDLE && top <= EldritchObelisks.TALLEST_NEEDLE;
        helper.assertTrue(inRange && top == expected, String.format(NEEDLE_HEIGHT, NEEDLE,
                EldritchObelisks.SHORTEST_NEEDLE, EldritchObelisks.TALLEST_NEEDLE, expected, top));
    }

    /** Asserts a block of an obelisk's wall stands at a spot, in whatever cap, end or filler its seed draws. */
    private static void assertWall(GameTestHelper helper, ServerLevel lunar, BuildingVarietal varietal, BlockPos at) {
        BlockState stands = lunar.getBlockState(at);
        helper.assertTrue(EldritchCityTests.isCityBlock(stands), String.format(OBELISK_BLOCK, varietal.spoken(), at,
                "an alien block", at, stands));
    }

    private static void assertStands(GameTestHelper helper, ServerLevel lunar, BuildingVarietal varietal, BlockPos at,
            Block block) {
        BlockState stands = lunar.getBlockState(at);
        helper.assertTrue(stands.is(block), String.format(OBELISK_BLOCK, varietal.spoken(), at, block, at, stands));
    }
}
