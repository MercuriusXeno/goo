package com.mercuriusxeno.goo.gametest;

import com.mercuriusxeno.goo.lunar.BuildingVarietal;
import com.mercuriusxeno.goo.lunar.EldritchBuildings;
import com.mercuriusxeno.goo.lunar.MariaRuinPiece;
import com.mercuriusxeno.goo.lunar.MariaRuins;
import com.mercuriusxeno.goo.lunar.MariaSite;
import com.mercuriusxeno.goo.registry.GooBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Gametests for maria's eldritch ruins, each varietal built by its piece on flat basalt ground in goo:lunar: the
 * outpost stands walled with a cache rolling the lunar ruin table; the lone building lays its hut or shrine; the
 * buried ruin holds its rooms and its cache below the ground's top; and the road marker's road runs toward the eldritch
 * ground nearest it.
 * decision maria-ruins-come-as-outpost-lone-building-buried-and-road-marker
 * decision maria-hold-skylights-impact-sites-ruins-and-basalt-formations
 */
@RegistersGameTests
public final class MariaRuinTests {
    private static final String OUTPOST_WALLED_WITH_A_RUIN_CACHE = "maria_ruin_outpost_walled_with_a_ruin_cache";
    private static final String LONE_BUILDING_STANDS_AS_A_HUT_OR_SHRINE =
            "maria_ruin_lone_building_stands_as_a_hut_or_shrine";
    private static final String BURIED_RUIN_HOLDS_ROOMS_BELOW = "maria_ruin_buried_holds_rooms_below";
    private static final String ROAD_RUNS_TOWARD_ELDRITCH_GROUND = "maria_ruin_road_runs_toward_eldritch_ground";
    private static final long SEED = 7L;
    /** Eldritch ground lies this far east of the road marker and on past it. */
    private static final int ELDRITCH_EAST = 300;
    /** A spot in the buried ruin's east room below, open air. */
    private static final int EAST_ROOM = 1;
    private static final int ROOM_COURSE = -3;
    private static final Set<BuildingVarietal.Family> LONE_FAMILIES = Set.of(BuildingVarietal.Family.HUT,
            BuildingVarietal.Family.SHRINE);

    private static final String WALLED = "The outpost's %s wall should stand in alien blocks at %s, holds %s";
    private static final String RUIN_CACHE = "The %s's cache at %s should roll %s, rolls %s";
    private static final String LONE_FAMILY = "The lone building should stand as a hut or shrine, stands as %s";
    private static final String LONE_LAID = "The lone %s should lay its design's %s at %s, holds %s";
    private static final String ROOM_BELOW = "The buried ruin should hold an open room below the ground's top at %s, "
            + "holds %s";
    private static final String HEADING = "The road marker should head toward the eldritch ground east of it, heads %s";
    private static final String ROAD_EAST = "The road marker's road should run east toward eldritch ground, lays %d "
            + "tiles east of its marker of %d and %d west";
    private static final String MARKER = "The road marker's pillar should stand over its origin at %s, holds %s";

    private MariaRuinTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, OUTPOST_WALLED_WITH_A_RUIN_CACHE,
                MariaRuinTests::outpostWalledWithARuinCache);
        GooTestFunctions.registerTest(registrar, LONE_BUILDING_STANDS_AS_A_HUT_OR_SHRINE,
                MariaRuinTests::loneBuildingStandsAsAHutOrShrine);
        GooTestFunctions.registerTest(registrar, BURIED_RUIN_HOLDS_ROOMS_BELOW, MariaRuinTests::buriedRuinHoldsRoomsBelow);
        GooTestFunctions.registerTest(registrar, ROAD_RUNS_TOWARD_ELDRITCH_GROUND,
                MariaRuinTests::roadRunsTowardEldritchGround);
    }

    /**
     * Whether a block is one of the alien structure blocks eldritch ground builds with.
     *
     * @param state the block
     * @return true for alien stone, tile, pillar, facing, glyph and cache
     */
    static boolean isAlien(BlockState state) {
        return state.is(GooBlocks.ALIEN_STONE.get()) || state.is(GooBlocks.ALIEN_TILE.get())
                || state.is(GooBlocks.ALIEN_PILLAR.get()) || state.is(GooBlocks.ALIEN_FACING.get())
                || state.is(GooBlocks.ALIEN_GLYPH.get()) || state.is(GooBlocks.ALIEN_CACHE.get());
    }

    /**
     * The outpost stands its west and north walls in alien blocks, and its cache in the west room rolls the lunar ruin
     * table.
     *
     * @param helper the gametest helper
     */
    public static void outpostWalledWithARuinCache(GameTestHelper helper) {
        ServerLevel lunar = LunarRuinTests.lunar(helper);
        BlockPos origin = build(lunar, MariaSite.RUIN_OUTPOST, Direction.SOUTH);
        BlockPos west = origin.offset(-MariaRuins.OUTPOST_HALF_WIDTH, 1, 0);
        helper.assertTrue(isAlien(lunar.getBlockState(west)), String.format(WALLED, "west", west,
                lunar.getBlockState(west)));
        BlockPos north = origin.offset(0, 1, -MariaRuins.OUTPOST_HALF_DEPTH);
        helper.assertTrue(isAlien(lunar.getBlockState(north)), String.format(WALLED, "north", north,
                lunar.getBlockState(north)));
        assertRuinCache(helper, lunar, MariaSite.RUIN_OUTPOST, origin.offset(MariaRuins.CACHE_EAST, 1,
                MariaRuins.CACHE_SOUTH));
        helper.succeed();
    }

    /**
     * The lone building stands as a hut or shrine of eldritch ground's set, laying every alien block of that
     * varietal's design.
     *
     * @param helper the gametest helper
     */
    public static void loneBuildingStandsAsAHutOrShrine(GameTestHelper helper) {
        ServerLevel lunar = LunarRuinTests.lunar(helper);
        BlockPos origin = build(lunar, MariaSite.RUIN_LONE, Direction.SOUTH);
        BuildingVarietal varietal = MariaRuins.loneVarietal(SEED);
        helper.assertTrue(LONE_FAMILIES.contains(varietal.family()), String.format(LONE_FAMILY, varietal.spoken()));
        for (EldritchBuildings.Block block : EldritchBuildings.design(varietal, SEED, 1)) {
            if (block.part().alien()) {
                BlockPos at = origin.offset(block.dx(), block.dy(), block.dz());
                helper.assertTrue(isAlien(lunar.getBlockState(at)), String.format(LONE_LAID, varietal.spoken(),
                        block.part(), at, lunar.getBlockState(at)));
            }
        }
        helper.succeed();
    }

    /**
     * The buried ruin holds an open room below the ground's top, and its cache below the ground rolls the lunar ruin
     * table.
     *
     * @param helper the gametest helper
     */
    public static void buriedRuinHoldsRoomsBelow(GameTestHelper helper) {
        ServerLevel lunar = LunarRuinTests.lunar(helper);
        BlockPos origin = build(lunar, MariaSite.RUIN_BURIED, Direction.SOUTH);
        BlockPos room = origin.offset(EAST_ROOM, ROOM_COURSE, -EAST_ROOM);
        helper.assertTrue(lunar.getBlockState(room).isAir(), String.format(ROOM_BELOW, room, lunar.getBlockState(room)));
        assertRuinCache(helper, lunar, MariaSite.RUIN_BURIED, origin.offset(MariaRuins.BURIED_CACHE_EAST,
                MariaRuins.BURIED_FLOOR + 1, MariaRuins.BURIED_CACHE_SOUTH));
        helper.succeed();
    }

    /**
     * The road marker reads eldritch ground lying east of it and heads east, its pillar standing over its origin and
     * its road laying alien tile east of the marker, none west.
     *
     * @param helper the gametest helper
     */
    public static void roadRunsTowardEldritchGround(GameTestHelper helper) {
        ServerLevel lunar = LunarRuinTests.lunar(helper);
        BlockPos at = MariaSkylightTests.pad(lunar, MariaSite.RUIN_ROAD);
        Direction heading = MariaRuins.headingToEldritch(at.getX(), at.getZ(),
                (x, z) -> x >= at.getX() + ELDRITCH_EAST);
        helper.assertTrue(heading == Direction.EAST, String.format(HEADING, heading));
        BlockPos origin = build(lunar, MariaSite.RUIN_ROAD, heading);
        BlockPos marker = origin.above();
        helper.assertTrue(lunar.getBlockState(marker).is(GooBlocks.ALIEN_PILLAR.get()), String.format(MARKER, marker,
                lunar.getBlockState(marker)));
        int east = 0;
        int west = 0;
        for (int step = 1; step <= MariaRuins.ROAD_LENGTH; step++) {
            east += lunar.getBlockState(origin.east(step)).is(GooBlocks.ALIEN_TILE.get()) ? 1 : 0;
            west += lunar.getBlockState(origin.west(step)).is(GooBlocks.ALIEN_TILE.get()) ? 1 : 0;
        }
        helper.assertTrue(east * 2 >= MariaRuins.ROAD_LENGTH && west == 0, String.format(ROAD_EAST, east,
                MariaRuins.ROAD_LENGTH, west));
        helper.succeed();
    }

    /**
     * Lays the varietal's pad and builds its piece on it, facing its front.
     *
     * @param lunar goo:lunar
     * @param kind  the varietal
     * @param front the way its front faces
     * @return the ruin's origin, the pad's top block at its centre
     */
    private static BlockPos build(ServerLevel lunar, MariaSite kind, Direction front) {
        BlockPos origin = MariaSkylightTests.pad(lunar, kind);
        MariaRuinPiece piece = new MariaRuinPiece(kind, origin, front, SEED);
        piece.postProcess(lunar, lunar.structureManager(), lunar.getChunkSource().getGenerator(),
                RandomSource.create(SEED), piece.getBoundingBox(), ChunkPos.containing(origin), origin);
        return origin;
    }

    private static void assertRuinCache(GameTestHelper helper, ServerLevel lunar, MariaSite kind, BlockPos at) {
        Object rolled = lunar.getBlockEntity(at) instanceof RandomizableContainerBlockEntity cache
                && lunar.getBlockState(at).is(GooBlocks.ALIEN_CACHE.get()) ? cache.getLootTable() : null;
        helper.assertTrue(MariaRuinPiece.RUIN_LOOT.equals(rolled), String.format(RUIN_CACHE, kind.spoken(), at,
                MariaRuinPiece.RUIN_LOOT, rolled));
    }
}
