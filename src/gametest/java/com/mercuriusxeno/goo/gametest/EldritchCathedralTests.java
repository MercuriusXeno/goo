package com.mercuriusxeno.goo.gametest;

import com.mercuriusxeno.goo.lunar.BuildingVarietal;
import com.mercuriusxeno.goo.lunar.EldritchBuildingPiece;
import com.mercuriusxeno.goo.lunar.EldritchCathedrals;
import com.mercuriusxeno.goo.lunar.EldritchSpires;
import com.mercuriusxeno.goo.registry.GooBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.function.Consumer;

/**
 * Gametests for eldritch ground's cathedrals: each of the three built from its piece on a flat floor in goo:lunar
 * stands its varietal's shape.
 * decision eldritch-cathedrals-come-as-nave-dome-and-twisted
 */
@RegistersGameTests
public final class EldritchCathedralTests {

    private static final String ELDRITCH_CATHEDRALS_BUILD_THEIR_VARIETALS = "eldritch_cathedrals_build_their_varietals";
    /** The cathedrals' flat floor, far from every other lunar test's ground and low enough for the nave's spires. */
    private static final BlockPos FLOOR_CORNER = new BlockPos(6900, 90, 6000);
    private static final int FLOOR_LENGTH = 112;
    private static final int FLOOR_DEPTH = 40;
    private static final int FLOOR_THICKNESS = 4;
    /** The air cleared over the floor, over the nave's tallest spire. */
    private static final int AIR_HEIGHT = 66;
    private static final BlockPos NAVE = FLOOR_CORNER.offset(8, 0, 10);
    private static final BlockPos DOMED = FLOOR_CORNER.offset(52, 0, 10);
    private static final BlockPos TWISTED = FLOOR_CORNER.offset(88, 0, 10);
    /** The nave reaches 24 blocks east of its origin, as a cathedral on wide lots does. */
    private static final int NAVE_SPAN = 24;
    private static final int CATHEDRAL_SPAN = 19;
    /** A cathedral's spires top out no higher than 64 blocks over the ground. */
    private static final int HIGHEST_SPIRE = 64;
    /** A row of the nave between its bays, clear of its buttresses. */
    private static final int BETWEEN_BAYS = EldritchCathedrals.TRANSEPT_SOUTH + 3;

    private static final String SPIRES = "The cathedral at %s should top out over the hollow spire's tallest, at most %d over "
            + "the ground, tops out %d";
    private static final String CROSS = "The cathedral at %s should stand on a cross plan, its transept's end at %s and its "
            + "nave's wall at %s standing, the ground past the wall at %s open";
    private static final String ROSE = "The cathedral's front at %s should hold a rose window, its hub at %s and its rim at %s "
            + "standing round open air at %s";
    private static final String ALTAR = "The nave's apse should hold a large cache at %s and switched-on tech at %s, holds "
            + "%s and %s";
    private static final String DOME = "The domed cathedral at %s should stand a dome over its crossing, its apex at %s "
            + "over open air at %s, its lowest course at %s on a pillar at %s, holds %s, %s, %s and %s";
    private static final String CHAPELS = "The domed cathedral's chapels should hold a cache at %s and switched-on tech at "
            + "%s, hold %s and %s";
    private static final String SYMMETRIC = "The twisted cathedral at %s should land fewer than two thirds of its solid "
            + "blocks on solid blocks mirrored across its nave's long axis, lands %d of %d";
    /** Fewer than two thirds of the twisted cathedral's solid blocks land on solid blocks in its mirror. */
    private static final int THIRDS = 3;
    private static final int MIRRORED_THIRDS = 2;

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
     * Lays a flat floor in goo:lunar and builds each cathedral's piece on it, facing south: the nave and the domed
     * cathedral each stand as a gothic cathedral, on a cross plan under spires over the hollow spire's tallest with a rose
     * window in its front; the nave's apse holds a large cache and switched-on tech; the domed cathedral's dome stands
     * over its crossing on alien pillars and its chapels hold a cache and switched-on tech; the twisted cathedral lands
     * fewer than two thirds of its solid blocks on solid blocks mirrored across its nave's long axis.
     *
     * @param helper the gametest helper
     */
    public static void eldritchCathedralsBuildTheirVarietals(GameTestHelper helper) {
        ServerLevel lunar = LunarRuinTests.lunar(helper);
        EldritchCityTests.layFloor(lunar, FLOOR_CORNER, FLOOR_LENGTH, FLOOR_DEPTH, FLOOR_THICKNESS, AIR_HEIGHT);
        BoundingBox nave = EldritchCityTests.build(lunar, BuildingVarietal.NAVE, NAVE, 0L, NAVE_SPAN);
        BoundingBox domed = EldritchCityTests.build(lunar, BuildingVarietal.DOMED, DOMED, 0L, CATHEDRAL_SPAN);
        BoundingBox twisted = EldritchCityTests.build(lunar, BuildingVarietal.TWISTED, TWISTED, 0L, CATHEDRAL_SPAN);
        assertGothic(helper, lunar, nave, NAVE);
        BlockPos cache = NAVE.offset(EldritchCathedrals.NAVE_AXIS - EldritchCathedrals.CACHE_WEST, 1,
                EldritchCathedrals.CACHE_SOUTH);
        BlockPos tech = NAVE.offset(EldritchCathedrals.NAVE_AXIS, EldritchCathedrals.ON_THE_ALTAR,
                EldritchCathedrals.ALTAR_SOUTH);
        boolean large = lunar.getBlockEntity(cache) instanceof RandomizableContainerBlockEntity container
                && EldritchBuildingPiece.LARGE_CACHE_LOOT.equals(container.getLootTable());
        helper.assertTrue(large && EldritchRuinFieldTests.isTech(lunar.getBlockState(tech)), String.format(ALTAR, cache,
                tech, lunar.getBlockState(cache), lunar.getBlockState(tech)));
        assertGothic(helper, lunar, domed, DOMED);
        assertDomed(helper, lunar);
        assertAsymmetric(helper, lunar, twisted);
        helper.succeed();
    }

    /**
     * Asserts a cathedral stands as a gothic cathedral in the world: its spires topping out over the hollow spire's
     * tallest, its transepts reaching past its nave's walls with open ground beside them, and a rose window in its front.
     * decision eldritch-cathedrals-are-grand-gothic-cathedrals
     */
    private static void assertGothic(GameTestHelper helper, ServerLevel lunar, BoundingBox box, BlockPos origin) {
        int top = Integer.MIN_VALUE;
        for (BlockPos at : LunarRuinTests.blocksIn(box)) {
            if (!lunar.getBlockState(at).isAir()) {
                top = Math.max(top, at.getY());
            }
        }
        int height = top - origin.getY();
        helper.assertTrue(height > EldritchSpires.TALLEST_HOLLOW && height <= HIGHEST_SPIRE, String.format(SPIRES,
                origin, HIGHEST_SPIRE, height));
        int axis = EldritchCathedrals.NAVE_AXIS;
        for (int side : new int[] {-1, 1}) {
            BlockPos transeptEnd = origin.offset(axis + side * EldritchCathedrals.TRANSEPT_REACH, 1,
                    EldritchCathedrals.TRANSEPT_NORTH + 1);
            BlockPos naveWall = origin.offset(axis + side * EldritchCathedrals.NAVE_HALF, 1, BETWEEN_BAYS);
            BlockPos pastTheWall = naveWall.offset(side, 0, 0);
            boolean cross = !lunar.getBlockState(transeptEnd).isAir() && !lunar.getBlockState(naveWall).isAir()
                    && lunar.getBlockState(pastTheWall).isAir();
            helper.assertTrue(cross, String.format(CROSS, origin, transeptEnd, naveWall, pastTheWall));
        }
        BlockPos hub = origin.offset(axis, EldritchCathedrals.ROSE_HUB, EldritchCathedrals.FRONT_WALL);
        BlockPos rim = hub.above(EldritchCathedrals.ROSE_REACH);
        BlockPos open = hub.offset(1, 1, 0);
        boolean rose = !lunar.getBlockState(hub).isAir() && !lunar.getBlockState(rim).isAir()
                && lunar.getBlockState(open).isAir();
        helper.assertTrue(rose, String.format(ROSE, origin, hub, rim, open));
    }

    /**
     * Asserts the domed cathedral's dome stands over its crossing on alien pillars, open under its apex, and its chapels
     * hold a cache and switched-on tech.
     * decision eldritch-cathedrals-come-as-nave-dome-and-twisted
     */
    private static void assertDomed(GameTestHelper helper, ServerLevel lunar) {
        BlockPos middle = DOMED.offset(EldritchCathedrals.NAVE_AXIS, 0, EldritchCathedrals.CROSSING_MIDDLE);
        BlockPos apex = middle.above(EldritchCathedrals.DOME_SPRING + EldritchCathedrals.DOME_RADIUS);
        BlockPos under = middle.above(EldritchCathedrals.DOME_SPRING);
        BlockPos pillar = middle.offset(EldritchCathedrals.DOME_PILLAR_EAST, EldritchCathedrals.DOME_SPRING - 1,
                EldritchCathedrals.DOME_PILLAR_SOUTH);
        BlockPos lowest = pillar.above();
        boolean dome = !lunar.getBlockState(apex).isAir() && lunar.getBlockState(under).isAir()
                && !lunar.getBlockState(lowest).isAir() && lunar.getBlockState(pillar).is(GooBlocks.ALIEN_PILLAR.get());
        helper.assertTrue(dome, String.format(DOME, DOMED, apex, under, lowest, pillar, lunar.getBlockState(apex),
                lunar.getBlockState(under), lunar.getBlockState(lowest), lunar.getBlockState(pillar)));
        BlockPos cache = DOMED.offset(EldritchCathedrals.NAVE_AXIS - EldritchCathedrals.CHAPEL_OUT, 1,
                EldritchCathedrals.CHAPEL_HOLDS_SOUTH);
        BlockPos tech = DOMED.offset(EldritchCathedrals.NAVE_AXIS + EldritchCathedrals.CHAPEL_OUT,
                EldritchCathedrals.ON_THE_ALTAR, EldritchCathedrals.CHAPEL_HOLDS_SOUTH);
        helper.assertTrue(lunar.getBlockState(cache).is(GooBlocks.ALIEN_CACHE.get())
                && EldritchRuinFieldTests.isTech(lunar.getBlockState(tech)), String.format(CHAPELS, cache, tech,
                lunar.getBlockState(cache), lunar.getBlockState(tech)));
    }

    /**
     * Asserts the twisted cathedral stands out of human symmetry: fewer than two thirds of its solid blocks over the
     * ground land on solid blocks mirrored east to west across its nave's long axis.
     * decision eldritch-cathedrals-come-as-nave-dome-and-twisted
     */
    private static void assertAsymmetric(GameTestHelper helper, ServerLevel lunar, BoundingBox box) {
        int mirror = 2 * (TWISTED.getX() + EldritchCathedrals.TWIST_AXIS);
        int solid = 0;
        int landing = 0;
        for (BlockPos at : LunarRuinTests.blocksIn(box)) {
            if (at.getY() > TWISTED.getY() && !lunar.getBlockState(at).isAir()) {
                solid++;
                BlockPos mirrored = new BlockPos(mirror - at.getX(), at.getY(), at.getZ());
                if (!lunar.getBlockState(mirrored).isAir()) {
                    landing++;
                }
            }
        }
        helper.assertTrue(landing * THIRDS < solid * MIRRORED_THIRDS, String.format(SYMMETRIC, TWISTED, landing,
                solid));
    }
}
