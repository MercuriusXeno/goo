package com.mercuriusxeno.goo.gametest;

import com.mercuriusxeno.goo.lunar.BuildingVarietal;
import com.mercuriusxeno.goo.lunar.EldritchBuildingPiece;
import com.mercuriusxeno.goo.lunar.EldritchCathedrals;
import com.mercuriusxeno.goo.registry.GooBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Gametests for eldritch ground's cathedrals: each of the three built from its piece on a flat floor in goo:lunar
 * stands its varietal's shape.
 * decision eldritch-cathedrals-come-as-nave-dome-and-twisted
 */
@RegistersGameTests
public final class EldritchCathedralTests {

    private static final String ELDRITCH_CATHEDRALS_BUILD_THEIR_VARIETALS = "eldritch_cathedrals_build_their_varietals";
    /** The cathedrals' flat floor, far from every other lunar test's ground and low enough for the nave's ridge. */
    private static final BlockPos FLOOR_CORNER = new BlockPos(6900, 100, 6000);
    private static final int FLOOR_LENGTH = 112;
    private static final int FLOOR_DEPTH = 40;
    private static final int FLOOR_THICKNESS = 4;
    private static final BlockPos NAVE = FLOOR_CORNER.offset(8, 0, 10);
    private static final BlockPos DOMED = FLOOR_CORNER.offset(52, 0, 10);
    private static final BlockPos TWISTED = FLOOR_CORNER.offset(88, 0, 10);
    /** The nave reaches 24 blocks east of its origin, as a cathedral on wide lots does: 30 long. */
    private static final int NAVE_SPAN = 24;
    private static final int CATHEDRAL_SPAN = 19;
    /** A nave stands roughly 30 long, 15 wide and 25 high. */
    private static final int NAVE_SHORTEST = 25;
    private static final int NAVE_LONGEST = 35;
    private static final int NAVE_WIDTH = 15;
    private static final int NAVE_LOWEST = 24;
    private static final int NAVE_HIGHEST = 27;
    /** Half its roof lies caved in: between a third and two thirds of the columns under its vault stand open. */
    private static final double LEAST_OPEN = 1.0 / 3;
    private static final double MOST_OPEN = 2.0 / 3;
    private static final int CHAPELS = 4;

    private static final String NAVE_BOUNDS = "The nave at %s should stand %d to %d long, %d wide and %d to %d high, "
            + "stands %d by %d by %d";
    private static final String NAVE_ROOF = "The nave at %s should stand with half its roof caved in, %f of its columns "
            + "open";
    private static final String ALTAR = "The nave's altar chamber should hold a large cache at %s and switched-on tech at"
            + " %s, holds %s and %s";
    private static final String CHAPEL = "The domed hall's chapel at %s should hold a cache or switched-on tech, holds %s";
    private static final String CHAPEL_COUNT = "The domed hall at %s should hold %d chapels, holds %d";
    private static final String SYMMETRIC = "The twisted cathedral at %s should differ from its own mirror %s";

    private EldritchCathedralTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, ELDRITCH_CATHEDRALS_BUILD_THEIR_VARIETALS,
                EldritchCathedralTests::eldritchCathedralsBuildTheirVarietals);
    }

    /**
     * Lays a flat floor in goo:lunar and builds each cathedral's piece on it, facing south: the nave stands roughly 30
     * by 15 by 25 with half its roof caved in and its altar chamber holding a large cache and switched-on tech; the
     * domed hall's four chapels each hold a cache or switched-on tech; the twisted cathedral differs from its own mirror
     * east to west and north to south.
     *
     * @param helper the gametest helper
     */
    public static void eldritchCathedralsBuildTheirVarietals(GameTestHelper helper) {
        ServerLevel lunar = LunarRuinTests.lunar(helper);
        EldritchCityTests.layFloor(lunar, FLOOR_CORNER, FLOOR_LENGTH, FLOOR_DEPTH, FLOOR_THICKNESS);
        BoundingBox nave = EldritchCityTests.build(lunar, BuildingVarietal.NAVE, NAVE, 0L, NAVE_SPAN);
        EldritchCityTests.build(lunar, BuildingVarietal.DOMED, DOMED, 0L, CATHEDRAL_SPAN);
        BoundingBox twisted = EldritchCityTests.build(lunar, BuildingVarietal.TWISTED, TWISTED, 0L, CATHEDRAL_SPAN);
        assertNave(helper, lunar, nave);
        int chapels = 0;
        for (BlockPos chapel : List.of(DOMED.offset(EldritchCathedrals.DOME_CENTRE + EldritchCathedrals.CHAPEL_OUT, 1,
                        EldritchCathedrals.DOME_CENTRE),
                DOMED.offset(EldritchCathedrals.DOME_CENTRE - EldritchCathedrals.CHAPEL_OUT, 1,
                        EldritchCathedrals.DOME_CENTRE),
                DOMED.offset(EldritchCathedrals.DOME_CENTRE, 1,
                        EldritchCathedrals.DOME_CENTRE + EldritchCathedrals.CHAPEL_OUT),
                DOMED.offset(EldritchCathedrals.DOME_CENTRE, 1,
                        EldritchCathedrals.DOME_CENTRE - EldritchCathedrals.CHAPEL_OUT))) {
            BlockState holds = lunar.getBlockState(chapel);
            boolean held = holds.is(GooBlocks.ALIEN_CACHE.get()) || EldritchRuinFieldTests.isTech(holds);
            helper.assertTrue(held, String.format(CHAPEL, chapel, holds));
            chapels++;
        }
        helper.assertTrue(chapels == CHAPELS, String.format(CHAPEL_COUNT, DOMED, CHAPELS, chapels));
        assertAsymmetric(helper, lunar, twisted);
        helper.succeed();
    }

    private static void assertNave(GameTestHelper helper, ServerLevel lunar, BoundingBox box) {
        int west = Integer.MAX_VALUE;
        int east = Integer.MIN_VALUE;
        int north = Integer.MAX_VALUE;
        int south = Integer.MIN_VALUE;
        int top = Integer.MIN_VALUE;
        for (BlockPos at : LunarRuinTests.blocksIn(box)) {
            if (at.getY() > NAVE.getY() && !lunar.getBlockState(at).isAir()) {
                west = Math.min(west, at.getX());
                east = Math.max(east, at.getX());
                north = Math.min(north, at.getZ());
                south = Math.max(south, at.getZ());
                top = Math.max(top, at.getY());
            }
        }
        int length = east - west + 1;
        int width = south - north + 1;
        int height = top - NAVE.getY() + 1;
        boolean bounded = length >= NAVE_SHORTEST && length <= NAVE_LONGEST && width == NAVE_WIDTH;
        helper.assertTrue(bounded && height >= NAVE_LOWEST && height <= NAVE_HIGHEST, String.format(NAVE_BOUNDS, NAVE,
                NAVE_SHORTEST, NAVE_LONGEST, NAVE_WIDTH, NAVE_LOWEST, NAVE_HIGHEST, length, width, height));
        int open = 0;
        int columns = 0;
        for (int x = west + 1; x < east; x++) {
            for (int z = north + 1; z < south; z++) {
                columns++;
                open += roofed(lunar, x, z, top) ? 0 : 1;
            }
        }
        double share = (double) open / columns;
        helper.assertTrue(share >= LEAST_OPEN && share <= MOST_OPEN, String.format(NAVE_ROOF, NAVE, share));
        BlockPos cache = NAVE.offset(NAVE_SPAN - EldritchCathedrals.CACHE_IN, 1, EldritchCathedrals.CACHE_SOUTH);
        BlockPos tech = NAVE.offset(NAVE_SPAN - EldritchCathedrals.ALTAR_IN, EldritchCathedrals.ON_THE_ALTAR,
                EldritchCathedrals.ALTAR_SOUTH);
        boolean large = lunar.getBlockEntity(cache) instanceof RandomizableContainerBlockEntity container
                && EldritchBuildingPiece.LARGE_CACHE_LOOT.equals(container.getLootTable());
        helper.assertTrue(large && EldritchRuinFieldTests.isTech(lunar.getBlockState(tech)), String.format(ALTAR, cache,
                tech, lunar.getBlockState(cache), lunar.getBlockState(tech)));
    }

    /** Whether a column under the nave's vault holds roof over the walls' top. */
    private static boolean roofed(ServerLevel lunar, int x, int z, int top) {
        for (int y = NAVE.getY() + EldritchCathedrals.NAVE_WALL_TOP + 1; y <= top; y++) {
            if (!lunar.getBlockState(new BlockPos(x, y, z)).isAir()) {
                return true;
            }
        }
        return false;
    }

    /** Asserts a piece's solid blocks differ from their own mirror east to west and north to south within its box. */
    private static void assertAsymmetric(GameTestHelper helper, ServerLevel lunar, BoundingBox box) {
        Set<BlockPos> solid = new HashSet<>();
        for (BlockPos at : LunarRuinTests.blocksIn(box)) {
            if (at.getY() > TWISTED.getY() && !lunar.getBlockState(at).isAir()) {
                solid.add(at.immutable());
            }
        }
        Set<BlockPos> eastWest = new HashSet<>();
        Set<BlockPos> northSouth = new HashSet<>();
        for (BlockPos at : solid) {
            eastWest.add(new BlockPos(box.minX() + box.maxX() - at.getX(), at.getY(), at.getZ()));
            northSouth.add(new BlockPos(at.getX(), at.getY(), box.minZ() + box.maxZ() - at.getZ()));
        }
        helper.assertFalse(solid.equals(eastWest), String.format(SYMMETRIC, TWISTED, "east to west"));
        helper.assertFalse(solid.equals(northSouth), String.format(SYMMETRIC, TWISTED, "north to south"));
    }
}
