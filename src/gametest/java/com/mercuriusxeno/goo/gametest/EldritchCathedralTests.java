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
    private static final int CHAPELS = 4;

    private static final String SPIRES = "The nave at %s should top out over the hollow spire's tallest, at most %d over "
            + "the ground, tops out %d";
    private static final String CROSS = "The nave at %s should stand on a cross plan, its transept's end at %s and its "
            + "nave's wall at %s standing, the ground past the wall at %s open";
    private static final String ROSE = "The nave's front at %s should hold a rose window, its hub at %s and its rim at %s "
            + "standing round open air at %s";
    private static final String ALTAR = "The nave's apse should hold a large cache at %s and switched-on tech at %s, holds "
            + "%s and %s";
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
     * Lays a flat floor in goo:lunar and builds each cathedral's piece on it, facing south: the nave stands as a gothic
     * cathedral, on a cross plan under spires over the hollow spire's tallest, a rose window in its front and its apse
     * holding a large cache and switched-on tech; the domed hall's four chapels each hold a cache or switched-on tech; the twisted cathedral differs from its own mirror
     * east to west and north to south.
     *
     * @param helper the gametest helper
     */
    public static void eldritchCathedralsBuildTheirVarietals(GameTestHelper helper) {
        ServerLevel lunar = LunarRuinTests.lunar(helper);
        EldritchCityTests.layFloor(lunar, FLOOR_CORNER, FLOOR_LENGTH, FLOOR_DEPTH, FLOOR_THICKNESS, AIR_HEIGHT);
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

    /**
     * Asserts the nave stands as a gothic cathedral in the world: its spires topping out over the hollow spire's tallest,
     * its transepts reaching past its nave's walls with open ground beside them, a rose window in its front, and its
     * apse's altar holding switched-on tech beside a large cache.
     * decision eldritch-cathedrals-are-grand-gothic-cathedrals
     */
    private static void assertNave(GameTestHelper helper, ServerLevel lunar, BoundingBox box) {
        int top = Integer.MIN_VALUE;
        for (BlockPos at : LunarRuinTests.blocksIn(box)) {
            if (!lunar.getBlockState(at).isAir()) {
                top = Math.max(top, at.getY());
            }
        }
        int height = top - NAVE.getY();
        helper.assertTrue(height > EldritchSpires.TALLEST_HOLLOW && height <= HIGHEST_SPIRE, String.format(SPIRES,
                NAVE, HIGHEST_SPIRE, height));
        int axis = EldritchCathedrals.NAVE_AXIS;
        for (int side : new int[] {-1, 1}) {
            BlockPos transeptEnd = NAVE.offset(axis + side * EldritchCathedrals.TRANSEPT_REACH, 1,
                    EldritchCathedrals.TRANSEPT_NORTH + 1);
            BlockPos naveWall = NAVE.offset(axis + side * EldritchCathedrals.NAVE_HALF, 1, BETWEEN_BAYS);
            BlockPos pastTheWall = naveWall.offset(side, 0, 0);
            boolean cross = !lunar.getBlockState(transeptEnd).isAir() && !lunar.getBlockState(naveWall).isAir()
                    && lunar.getBlockState(pastTheWall).isAir();
            helper.assertTrue(cross, String.format(CROSS, NAVE, transeptEnd, naveWall, pastTheWall));
        }
        BlockPos hub = NAVE.offset(axis, EldritchCathedrals.ROSE_HUB, EldritchCathedrals.FRONT_WALL);
        BlockPos rim = hub.above(EldritchCathedrals.ROSE_REACH);
        BlockPos open = hub.offset(1, 1, 0);
        boolean rose = !lunar.getBlockState(hub).isAir() && !lunar.getBlockState(rim).isAir()
                && lunar.getBlockState(open).isAir();
        helper.assertTrue(rose, String.format(ROSE, NAVE, hub, rim, open));
        BlockPos cache = NAVE.offset(axis - EldritchCathedrals.CACHE_WEST, 1, EldritchCathedrals.CACHE_SOUTH);
        BlockPos tech = NAVE.offset(axis, EldritchCathedrals.ON_THE_ALTAR, EldritchCathedrals.ALTAR_SOUTH);
        boolean large = lunar.getBlockEntity(cache) instanceof RandomizableContainerBlockEntity container
                && EldritchBuildingPiece.LARGE_CACHE_LOOT.equals(container.getLootTable());
        helper.assertTrue(large && EldritchRuinFieldTests.isTech(lunar.getBlockState(tech)), String.format(ALTAR, cache,
                tech, lunar.getBlockState(cache), lunar.getBlockState(tech)));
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
