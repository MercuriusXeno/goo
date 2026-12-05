package com.mercuriusxeno.goo.gametest;

import com.mercuriusxeno.goo.Goo;
import com.mercuriusxeno.goo.lunar.BuildingVarietal;
import com.mercuriusxeno.goo.lunar.EldritchBuildingPiece;
import com.mercuriusxeno.goo.lunar.EldritchCityPlan.Building;
import com.mercuriusxeno.goo.lunar.EldritchCityPlan.Path;
import com.mercuriusxeno.goo.lunar.EldritchCityPlan;
import com.mercuriusxeno.goo.registry.GooBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Gametests for eldritch ground's city: each of the four huts built from its piece on a flat floor in goo:lunar stands
 * its varietal's shape in alien structure blocks, and the city generated over eldritch ground joins neighbouring
 * buildings' doors by a continuous run of road.
 * decision eldritch-huts-come-as-dome-stilt-ruined-and-row
 * decision eldritch-walls-and-roads-link-the-buildings-into-one-city
 * decision eldritch-buildings-are-built-from-alien-structure-blocks
 */
@RegistersGameTests
public final class EldritchCityTests {

    /** Eldritch ground's city. */
    static final ResourceKey<Structure> CITY = ResourceKey.create(Registries.STRUCTURE,
            Identifier.fromNamespaceAndPath(Goo.MODID, "eldritch_city"));
    private static final String ELDRITCH_HUTS_BUILD_THEIR_VARIETALS = "eldritch_huts_build_their_varietals";
    private static final String ELDRITCH_ROADS_LINK_NEIGHBOURING_BUILDINGS =
            "eldritch_roads_link_neighbouring_buildings";
    /** The flat floor's north-west corner on its top, far from every other lunar test's ground. */
    private static final BlockPos FLOOR_CORNER = new BlockPos(6000, 120, 6000);
    private static final int FLOOR_LENGTH = 80;
    private static final int FLOOR_DEPTH = 32;
    private static final int FLOOR_THICKNESS = 3;
    private static final int AIR_HEIGHT = 12;
    /** Each hut's origin on the floor, east and south of its corner. */
    private static final BlockPos SMALL_DOME = FLOOR_CORNER.offset(6, 0, 8);
    private static final BlockPos LARGE_DOME = FLOOR_CORNER.offset(18, 0, 8);
    private static final BlockPos STILT = FLOOR_CORNER.offset(30, 0, 8);
    private static final BlockPos RUINED = FLOOR_CORNER.offset(42, 0, 8);
    private static final BlockPos SHORT_ROW = FLOOR_CORNER.offset(6, 0, 22);
    private static final BlockPos LONG_ROW = FLOOR_CORNER.offset(40, 0, 22);
    private static final int FEWEST_ROW_HUTS = 3;
    private static final int MOST_ROW_HUTS = 5;
    private static final int NARROWEST_DOME = 5;
    private static final int WIDEST_DOME = 7;
    /** The stilt hut's corners, its platform's course and its ramp's foot, from the varietal's design. */
    private static final int STILT_CORNER = 2;
    private static final int PLATFORM = 3;
    private static final int RAMP_FOOT = 5;
    /** The ruined hut's walls stand at most two courses; the air over them reaches the hut's top. */
    private static final int RUIN_WALL_TOP = 2;
    private static final int HUT_TOP = 6;
    /** The city is generated and read this far round a spot deep in eldritch ground, and loaded a chunk past it. */
    private static final int CITY_REACH = 40;
    private static final int LOAD_MARGIN = 16;
    /** A walk between doors may run this far past the area read, as a cathedral's door stands well south of it. */
    private static final int WALK_MARGIN = 32;
    /** Neighbouring buildings stand at most this far apart. */
    private static final double NEIGHBOURS = 20.0;

    private static final String NO_SPOT = "goo:lunar should hold a spot deep in eldritch ground";
    private static final String ACROSS = "The %s hut at %s should stand %d to %d blocks across, stands %d by %d";
    private static final String FAMILY = "The %s hut at %s should be built of alien structure blocks and eldritch "
            + "ground's footings alone, lays %s at %s";
    private static final String NO_ALIEN = "The %s hut at %s should lay alien structure blocks, lays none";
    private static final String CACHE = "The %s hut at %s should hold an alien cache rolling %s, holds %s";
    private static final String ROOM = "The %s hut at %s should open one room through its door at %s, reads %s";
    private static final String PILLAR = "The stilt hut at %s should stand on an alien pillar at %s, stands on %s";
    private static final String RAMP = "The stilt hut at %s should be reached by a ramp of tile at %s, reads %s";
    private static final String OPEN_TOP = "The ruined hut at %s should stand open to the sky at %s, reads %s";
    private static final String ROW_HUTS = "The row of huts at %s should hold %d huts, holds %d";
    private static final String TOO_FEW = "The city round %s should stand two neighbouring buildings, stands %s";
    private static final String UNLINKED = "The %s at %d, %d and the %s at %d, %d should be joined door to door by a "
            + "run of alien tile or stone; the first's door front tops at %s, its door faces %s in %s, and the walk "
            + "stops at %s";
    /** A road lies at most this far under the top of its column, under a gateway's arch. */
    private static final int ROAD_UNDER_ARCH = 8;
    /** A failure names at most this many of the tops a walk stopped at. */
    private static final int MOST_STOPS_SHOWN = 12;

    private EldritchCityTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, ELDRITCH_HUTS_BUILD_THEIR_VARIETALS,
                EldritchCityTests::eldritchHutsBuildTheirVarietals);
        GooTestFunctions.registerTest(registrar, ELDRITCH_ROADS_LINK_NEIGHBOURING_BUILDINGS,
                EldritchCityTests::eldritchRoadsLinkNeighbouringBuildings);
    }

    /**
     * Whether a block is one eldritch ground's city builds: an alien structure block or an alien cache.
     *
     * @param state the block
     * @return true for alien stone, glyph, tile, facing, pillar and cache
     */
    static boolean isCityBlock(BlockState state) {
        return state.is(GooBlocks.ALIEN_STONE.get()) || state.is(GooBlocks.ALIEN_GLYPH.get())
                || state.is(GooBlocks.ALIEN_TILE.get()) || state.is(GooBlocks.ALIEN_FACING.get())
                || isAlienPillarOrCache(state);
    }

    private static boolean isAlienPillarOrCache(BlockState state) {
        return state.is(GooBlocks.ALIEN_PILLAR.get()) || state.is(GooBlocks.ALIEN_CACHE.get());
    }

    /**
     * Lays a flat floor in goo:lunar and builds each hut's piece on it, door facing south: a dome hut 5 across and one
     * 7 across, a stilt hut, a ruined hut, and rows of three and five huts. Each stands in alien structure blocks
     * and its footings; each dome stands 5 to 7 across round one room holding a cache rolling the small eldritch cache
     * table; the stilt hut stands on alien pillars and is reached by a tile ramp; the ruined hut stands open to the sky;
     * each row holds its huts.
     *
     * @param helper the gametest helper
     */
    public static void eldritchHutsBuildTheirVarietals(GameTestHelper helper) {
        ServerLevel lunar = LunarRuinTests.lunar(helper);
        layFloor(lunar, FLOOR_CORNER, FLOOR_LENGTH, FLOOR_DEPTH, FLOOR_THICKNESS);
        assertDome(helper, lunar, build(lunar, BuildingVarietal.DOME, SMALL_DOME, 0L, 1), SMALL_DOME);
        assertDome(helper, lunar, build(lunar, BuildingVarietal.DOME, LARGE_DOME, 1L, 1), LARGE_DOME);
        assertStilt(helper, lunar, build(lunar, BuildingVarietal.STILT, STILT, 0L, 1));
        assertRuined(helper, lunar, build(lunar, BuildingVarietal.RUINED, RUINED, 0L, 1));
        assertRow(helper, lunar, build(lunar, BuildingVarietal.ROW, SHORT_ROW, 0L, FEWEST_ROW_HUTS), SHORT_ROW,
                FEWEST_ROW_HUTS);
        assertRow(helper, lunar, build(lunar, BuildingVarietal.ROW, LONG_ROW, 0L, MOST_ROW_HUTS), LONG_ROW,
                MOST_ROW_HUTS);
        helper.succeed();
    }

    /**
     * Generates eldritch ground's city over goo:lunar's chunks round a spot deep in eldritch ground, each chunk's start
     * through the structure's own generation for the world's seed, as the gametest world generates no structure of
     * itself; reads the city's plan there; and for every two neighbouring buildings walks the ground's top from one's
     * door to the other's over alien tile and stone alone.
     *
     * @param helper the gametest helper
     */
    public static void eldritchRoadsLinkNeighbouringBuildings(GameTestHelper helper) {
        ServerLevel lunar = LunarRuinTests.lunar(helper);
        BlockPos spot = LunarSurfaceBiomes.spotIn(lunar, LunarSurfaceBiomes.ELDRITCH_GROUND);
        helper.assertTrue(spot != null, NO_SPOT);
        BoundingBox read = new BoundingBox(spot.getX() - CITY_REACH - LOAD_MARGIN, 0,
                spot.getZ() - CITY_REACH - LOAD_MARGIN, spot.getX() + CITY_REACH + LOAD_MARGIN, 0,
                spot.getZ() + CITY_REACH + LOAD_MARGIN);
        generateCity(lunar, read);
        List<Building> buildings = EldritchCityPlan.buildingsIn(lunar.getSeed(), spot.getX() - CITY_REACH,
                spot.getZ() - CITY_REACH, spot.getX() + CITY_REACH, spot.getZ() + CITY_REACH,
                (x, z) -> LunarSurfaceBiomes.surfaceBiomeAt(lunar, x, z).is(LunarSurfaceBiomes.ELDRITCH_GROUND));
        int pairs = 0;
        for (int one = 0; one < buildings.size(); one++) {
            for (int other = one + 1; other < buildings.size(); other++) {
                Building first = buildings.get(one);
                Building second = buildings.get(other);
                if (Math.hypot(first.originX() - second.originX(), first.originZ() - second.originZ()) <= NEIGHBOURS) {
                    pairs++;
                    List<String> stops = new ArrayList<>();
                    boolean linked = linked(lunar, read.inflatedBy(WALK_MARGIN, 0, WALK_MARGIN), first.doorFront(),
                            second.doorFront(), stops);
                    helper.assertTrue(linked, String.format(UNLINKED, first.varietal(), first.originX(),
                            first.originZ(), second.varietal(), second.originX(), second.originZ(),
                            topOf(lunar, new BlockPos(first.doorFront().fromX(), 0, first.doorFront().fromZ())),
                            first.door(), first.area(), stops));
                }
            }
        }
        helper.assertTrue(pairs > 0, String.format(TOO_FEW, spot, buildings));
        helper.succeed();
    }

    /**
     * Generates the city's start in every chunk of an area through the structure's own generation, its biomes the
     * structure's, and places each start in every chunk its box reaches.
     */
    static void generateCity(ServerLevel lunar, BoundingBox area) {
        Holder.Reference<Structure> city = lunar.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(CITY);
        ChunkGenerator generator = lunar.getChunkSource().getGenerator();
        RandomState randomState = lunar.getChunkSource().randomState();
        List<StructureStart> starts = new ArrayList<>();
        ChunkPos.rangeClosed(ChunkPos.containing(new BlockPos(area.minX(), 0, area.minZ())),
                ChunkPos.containing(new BlockPos(area.maxX(), 0, area.maxZ()))).forEach(chunk -> {
                    lunar.getChunk(chunk.x(), chunk.z());
                    StructureStart start = city.value().generate(city, lunar.dimension(), lunar.registryAccess(),
                            generator, generator.getBiomeSource(), randomState.createClimateSampler(
                                    SamplerContext.builder().enableCaches().build()), randomState,
                            lunar.getServer().getStructureTemplateManager(), lunar.getSeed(), chunk, 0, lunar,
                            city.value().biomes()::contains);
                    if (start.isValid()) {
                        starts.add(start);
                    }
                });
        for (StructureStart start : starts) {
            BoundingBox box = start.getBoundingBox();
            ChunkPos.rangeClosed(ChunkPos.containing(new BlockPos(box.minX(), 0, box.minZ())),
                    ChunkPos.containing(new BlockPos(box.maxX(), 0, box.maxZ()))).forEach(chunk -> {
                        lunar.getChunk(chunk.x(), chunk.z());
                        start.placeInChunk(lunar, lunar.structureManager(), generator, lunar.getRandom(),
                                new BoundingBox(chunk.getMinBlockX(), lunar.getMinY(), chunk.getMinBlockZ(),
                                        chunk.getMaxBlockX(), lunar.getMaxY(), chunk.getMaxBlockZ()), chunk);
                    });
        }
    }

    /**
     * Lays a flat floor of anorthosite in goo:lunar with clear air over it.
     *
     * @param lunar     goo:lunar
     * @param corner    the floor's north-west corner on its top
     * @param length    how far it runs east
     * @param depth     how far it runs south
     * @param thickness how many courses deep it lies
     */
    static void layFloor(ServerLevel lunar, BlockPos corner, int length, int depth, int thickness) {
        layFloor(lunar, corner, length, depth, thickness, AIR_HEIGHT);
    }

    /**
     * Lays a flat floor of anorthosite in goo:lunar and clears the air over it to a height.
     *
     * @param lunar     goo:lunar
     * @param corner    the floor's north-west corner, its top
     * @param length    its length east
     * @param depth     its depth south
     * @param thickness how many courses it stands
     * @param airHeight how many courses over it are cleared
     */
    static void layFloor(ServerLevel lunar, BlockPos corner, int length, int depth, int thickness, int airHeight) {
        ChunkPos.rangeClosed(ChunkPos.containing(corner), ChunkPos.containing(corner.offset(length, 0, depth)))
                .forEach(chunk -> lunar.getChunk(chunk.x(), chunk.z()));
        for (int dx = 0; dx <= length; dx++) {
            for (int dz = 0; dz <= depth; dz++) {
                for (int dy = 1 - thickness; dy <= airHeight; dy++) {
                    lunar.setBlock(corner.offset(dx, dy, dz), dy <= 0 ? GooBlocks.ANORTHOSITE.get().defaultBlockState()
                            : Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
    }

    /**
     * Builds a building's piece at its origin, facing south, and answers its box.
     *
     * @param lunar    goo:lunar
     * @param varietal the building
     * @param origin   its origin on the ground's top
     * @param seed     its seed
     * @param span     a row's hut count, or how far east of its origin a cathedral reaches; one for every other building
     * @return the piece's box
     */
    static BoundingBox build(ServerLevel lunar, BuildingVarietal varietal, BlockPos origin, long seed, int span) {
        EldritchBuildingPiece piece = new EldritchBuildingPiece(varietal, origin, Direction.SOUTH, seed, span);
        piece.postProcess(lunar, lunar.structureManager(), lunar.getChunkSource().getGenerator(),
                RandomSource.create(seed), piece.getBoundingBox(), ChunkPos.containing(origin), origin);
        return piece.getBoundingBox();
    }

    /** The blocks a hut lays from its floor's course up, in its box. */
    private static List<BlockPos> laid(ServerLevel lunar, BoundingBox box, BlockPos origin) {
        List<BlockPos> laid = new ArrayList<>();
        for (BlockPos at : LunarRuinTests.blocksIn(box)) {
            if (at.getY() >= origin.getY() && !lunar.getBlockState(at).isAir()) {
                laid.add(at.immutable());
            }
        }
        return laid;
    }

    /** Asserts a hut lays alien structure blocks and its footings alone, and some alien structure blocks. */
    private static void assertBuiltOfTheFamily(GameTestHelper helper, ServerLevel lunar, BoundingBox box,
            BlockPos origin, BuildingVarietal varietal) {
        boolean alien = false;
        for (BlockPos at : laid(lunar, box, origin)) {
            BlockState state = lunar.getBlockState(at);
            boolean footing = state.is(GooBlocks.BRECCIA.get()) || state.is(GooBlocks.REGOLITH.get())
                    || state.is(GooBlocks.ANORTHOSITE.get());
            helper.assertTrue(isCityBlock(state) || footing, String.format(FAMILY, varietal.spoken(), origin, state,
                    at));
            alien |= isCityBlock(state);
        }
        helper.assertTrue(alien, String.format(NO_ALIEN, varietal.spoken(), origin));
    }

    private static void assertDome(GameTestHelper helper, ServerLevel lunar, BoundingBox box, BlockPos origin) {
        assertBuiltOfTheFamily(helper, lunar, box, origin, BuildingVarietal.DOME);
        List<BlockPos> laid = laid(lunar, box, origin);
        int acrossX = laid.stream().mapToInt(BlockPos::getX).max().orElse(0)
                - laid.stream().mapToInt(BlockPos::getX).min().orElse(0) + 1;
        int acrossZ = laid.stream().mapToInt(BlockPos::getZ).max().orElse(0)
                - laid.stream().mapToInt(BlockPos::getZ).min().orElse(0) + 1;
        helper.assertTrue(acrossX >= NARROWEST_DOME && acrossX <= WIDEST_DOME && acrossX == acrossZ,
                String.format(ACROSS, BuildingVarietal.DOME.spoken(), origin, NARROWEST_DOME, WIDEST_DOME, acrossX, acrossZ));
        int radius = acrossX / 2;
        BlockPos door = origin.offset(0, 1, radius);
        BlockPos inside = origin.above();
        boolean open = lunar.getBlockState(door).isAir() && lunar.getBlockState(door.above()).isAir()
                && lunar.getBlockState(inside).isAir() && lunar.getBlockState(inside.above()).isAir();
        helper.assertTrue(open, String.format(ROOM, BuildingVarietal.DOME.spoken(), origin, door,
                lunar.getBlockState(door)));
        Object rolled = null;
        for (BlockPos at : laid) {
            if (lunar.getBlockEntity(at) instanceof RandomizableContainerBlockEntity cache
                    && lunar.getBlockState(at).is(GooBlocks.ALIEN_CACHE.get())) {
                rolled = cache.getLootTable();
            }
        }
        helper.assertTrue(EldritchBuildingPiece.CACHE_LOOT.equals(rolled), String.format(CACHE,
                BuildingVarietal.DOME.spoken(), origin, EldritchBuildingPiece.CACHE_LOOT.identifier(), rolled));
    }

    private static void assertStilt(GameTestHelper helper, ServerLevel lunar, BoundingBox box) {
        assertBuiltOfTheFamily(helper, lunar, box, STILT, BuildingVarietal.STILT);
        for (int dx = -STILT_CORNER; dx <= STILT_CORNER; dx += STILT_CORNER * 2) {
            for (int dz = -STILT_CORNER; dz <= STILT_CORNER; dz += STILT_CORNER * 2) {
                for (int dy = 0; dy < PLATFORM; dy++) {
                    BlockPos at = STILT.offset(dx, dy, dz);
                    BlockState stands = lunar.getBlockState(at);
                    helper.assertTrue(stands.is(GooBlocks.ALIEN_PILLAR.get()), String.format(PILLAR, STILT, at,
                            stands));
                }
            }
        }
        BlockPos foot = STILT.offset(0, 0, RAMP_FOOT);
        BlockPos top = STILT.offset(0, PLATFORM - 1, STILT_CORNER + 1);
        boolean ramp = lunar.getBlockState(foot).is(GooBlocks.ALIEN_TILE.get())
                && lunar.getBlockState(top).is(GooBlocks.ALIEN_TILE.get())
                && lunar.getBlockState(STILT.offset(0, PLATFORM, 0)).is(GooBlocks.ALIEN_TILE.get());
        helper.assertTrue(ramp, String.format(RAMP, STILT, foot, lunar.getBlockState(foot)));
    }

    private static void assertRuined(GameTestHelper helper, ServerLevel lunar, BoundingBox box) {
        assertBuiltOfTheFamily(helper, lunar, box, RUINED, BuildingVarietal.RUINED);
        for (int dx = -STILT_CORNER; dx <= STILT_CORNER; dx++) {
            for (int dz = -STILT_CORNER; dz <= STILT_CORNER; dz++) {
                for (int dy = RUIN_WALL_TOP + 1; dy <= HUT_TOP; dy++) {
                    BlockPos at = RUINED.offset(dx, dy, dz);
                    helper.assertTrue(lunar.getBlockState(at).isAir(), String.format(OPEN_TOP, RUINED, at,
                            lunar.getBlockState(at)));
                }
            }
        }
    }

    /**
     * Asserts a row holds its huts: the separate stretches of wall standing over its floor, filler between the ends at
     * its corners and door jambs in whatever style its seed draws, one per hut.
     */
    private static void assertRow(GameTestHelper helper, ServerLevel lunar, BoundingBox box, BlockPos origin,
            int span) {
        assertBuiltOfTheFamily(helper, lunar, box, origin, BuildingVarietal.ROW);
        Set<BlockPos> walls = new HashSet<>();
        for (BlockPos at : LunarRuinTests.blocksIn(box)) {
            BlockState state = lunar.getBlockState(at);
            if (at.getY() == origin.getY() + 1 && isCityBlock(state)) {
                walls.add(at.immutable());
            }
        }
        int stretches = 0;
        Set<BlockPos> counted = new HashSet<>();
        for (BlockPos wall : walls) {
            if (counted.add(wall)) {
                stretches++;
                Deque<BlockPos> reach = new ArrayDeque<>(List.of(wall));
                while (!reach.isEmpty()) {
                    BlockPos next = reach.pop();
                    for (Direction side : Direction.Plane.HORIZONTAL) {
                        BlockPos beside = next.relative(side);
                        if (walls.contains(beside) && counted.add(beside)) {
                            reach.push(beside);
                        }
                    }
                }
            }
        }
        helper.assertTrue(stretches == span, String.format(ROW_HUTS, origin, span, stretches));
    }

    /**
     * Whether a walk over the ground's top from one column to another crosses alien tile and stone alone, a step at a
     * time west, east, north or south, inside the area read.
     */
    private static boolean linked(ServerLevel lunar, BoundingBox read, Path from, Path to, List<String> stops) {
        BlockPos start = new BlockPos(from.fromX(), 0, from.fromZ());
        BlockPos goal = new BlockPos(to.fromX(), 0, to.fromZ());
        Set<BlockPos> seen = new HashSet<>(List.of(start));
        Deque<BlockPos> walk = new ArrayDeque<>(List.of(start));
        while (!walk.isEmpty()) {
            BlockPos at = walk.poll();
            if (!isRoadTop(lunar, at)) {
                if (stops.size() < MOST_STOPS_SHOWN) {
                    stops.add(topOf(lunar, at));
                }
                continue;
            }
            if (at.equals(goal)) {
                return true;
            }
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos next = at.relative(side);
                if (read.isInside(next.getX(), 0, next.getZ()) && seen.add(next)) {
                    walk.add(next);
                }
            }
        }
        return false;
    }

    /** The ground's top at a column, as a failure names it: its place and its block. */
    private static String topOf(ServerLevel lunar, BlockPos column) {
        BlockPos top = column.atY(lunar.getHeight(Heightmap.Types.WORLD_SURFACE, column.getX(), column.getZ()) - 1);
        return top.toShortString() + " " + lunar.getBlockState(top);
    }

    /**
     * Whether a column carries the road: alien tile or stone among its top blocks, so an arch over the road or a fallen
     * piece of one lying on it is read with the road it stands over.
     */
    private static boolean isRoadTop(ServerLevel lunar, BlockPos column) {
        int top = lunar.getHeight(Heightmap.Types.WORLD_SURFACE, column.getX(), column.getZ()) - 1;
        for (int y = top; y > top - ROAD_UNDER_ARCH; y--) {
            BlockState state = lunar.getBlockState(column.atY(y));
            if (state.is(GooBlocks.ALIEN_TILE.get()) || state.is(GooBlocks.ALIEN_STONE.get())) {
                return true;
            }
        }
        return false;
    }
}
