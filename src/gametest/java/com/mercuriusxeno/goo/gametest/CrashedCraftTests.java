package com.mercuriusxeno.goo.gametest;

import com.mercuriusxeno.goo.lunar.AlienTech;
import com.mercuriusxeno.goo.lunar.CraftPiece;
import com.mercuriusxeno.goo.lunar.CrashedCraft;
import com.mercuriusxeno.goo.lunar.CrashedCraft.Varietal;
import com.mercuriusxeno.goo.registry.GooBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Gametests for the shadowed basins' crashed alien craft: each of the four built wrecked from its piece on a thick flat
 * floor in goo:lunar, facing east, stands its varietal's shape, and the pod built unwrecked stands level on the floor.
 * decision basin-craft-come-as-nose-down-skid-broken-and-pod
 */
@RegistersGameTests
public final class CrashedCraftTests {

    private static final String CRASHED_CRAFT_BUILD_THEIR_VARIETALS = "crashed_craft_build_their_varietals";
    /** The craft's flat floor, beside the ice caverns' and far from every other lunar test's ground. */
    private static final BlockPos FLOOR_CORNER = new BlockPos(7600, 100, 6440);
    private static final int FLOOR_LENGTH = 110;
    private static final int FLOOR_DEPTH = 20;
    private static final int FLOOR_THICKNESS = 10;
    private static final BlockPos NOSE = FLOOR_CORNER.offset(12, 0, 10);
    private static final BlockPos SKID = FLOOR_CORNER.offset(45, 0, 10);
    private static final BlockPos BROKEN = FLOOR_CORNER.offset(75, 0, 10);
    private static final BlockPos POD = FLOOR_CORNER.offset(95, 0, 10);
    private static final BlockPos LEVEL_POD = FLOOR_CORNER.offset(103, 0, 10);
    private static final long SEED = 11L;
    /** The broken halves' partitions stand at these offsets east of the craft's centre. */
    private static final int WEST_PARTITION = -6;
    private static final int EAST_PARTITION = 5;
    private static final int WEST_FAR_ROOM = -8;
    private static final int EAST_FAR_ROOM = 7;

    private static final String CRAFT_BLOCK = "The %s at %s should stand %s at %s, stands %s";
    private static final String NOT_HULL = "The %s at %s should end before %s, stands %s there";
    private static final String CACHES = "The %s at %s should hold caches at %s holding loot to roll; holds caches at %s";
    private static final String DEBRIS = "The skid wreck at %s should strew debris along its trench";
    private static final String TILT = "The nose-down wreck at %s should bury its nose under the floor's top and raise "
            + "its tail over it, its nose lower than its tail; its hull tops out %d up at the nose and %d up at the tail";
    /** The hull's columns are scanned this far up and down from the floor's top for their highest alien stone. */
    private static final int TILT_SCAN = 12;

    private CrashedCraftTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, CRASHED_CRAFT_BUILD_THEIR_VARIETALS,
                CrashedCraftTests::crashedCraftBuildTheirVarietals);
    }

    /**
     * Lays a thick flat floor in goo:lunar and builds each craft wrecked on it, facing east: the nose-down wreck 20
     * long, its middle climbing from its buried nose to its tail, torn open over its hold, its console in its cockpit
     * and its two caches, light beacon and relay in its hold; the skid wreck on its belly at the east end of its
     * gouged trench, debris strewn along it; the broken craft's two halves apart, each with its partition, doorway and
     * cache in its far room; and the pod five across, half buried, one cache inside. A pod built unwrecked stands level
     * on the floor.
     *
     * @param helper the gametest helper
     */
    public static void crashedCraftBuildTheirVarietals(GameTestHelper helper) {
        ServerLevel lunar = LunarRuinTests.lunar(helper);
        EldritchCityTests.layFloor(lunar, FLOOR_CORNER, FLOOR_LENGTH, FLOOR_DEPTH, FLOOR_THICKNESS);
        assertNoseDown(helper, lunar, build(lunar, Varietal.NOSE_DOWN, NOSE, true));
        assertSkid(helper, lunar, build(lunar, Varietal.SKID, SKID, true));
        assertBroken(helper, lunar, build(lunar, Varietal.BROKEN, BROKEN, true));
        assertPod(helper, lunar, build(lunar, Varietal.POD, POD, true));
        build(lunar, Varietal.POD, LEVEL_POD, false);
        assertStands(helper, lunar, "level pod", LEVEL_POD, GooBlocks.ALIEN_STONE.get());
        assertStands(helper, lunar, "level pod", LEVEL_POD.below(), GooBlocks.ANORTHOSITE.get());
        assertStands(helper, lunar, "level pod", LEVEL_POD.above(CrashedCraft.podCacheCourse(false)),
                GooBlocks.ALIEN_CACHE.get());
        helper.succeed();
    }

    private static BoundingBox build(ServerLevel lunar, Varietal varietal, BlockPos centre, boolean wrecked) {
        CraftPiece piece = new CraftPiece(varietal, Direction.EAST, wrecked, centre.getX(), centre.getY(),
                centre.getZ());
        piece.postProcess(lunar, lunar.structureManager(), lunar.getChunkSource().getGenerator(),
                RandomSource.create(SEED), piece.getBoundingBox(), ChunkPos.containing(centre), centre);
        return piece.getBoundingBox();
    }

    private static BlockPos noseSpot(int along, int fromMiddle, int dz) {
        return NOSE.offset(CrashedCraft.NOSE_WEST + along, CrashedCraft.noseMiddle(along) + fromMiddle, dz);
    }

    private static void assertNoseDown(GameTestHelper helper, ServerLevel lunar, BoundingBox box) {
        String craft = "nose-down wreck";
        int tail = CrashedCraft.NOSE_LENGTH - 1;
        assertStands(helper, lunar, craft, noseSpot(0, 0, 0), GooBlocks.ALIEN_STONE.get());
        assertStands(helper, lunar, craft, noseSpot(tail, 0, 0), GooBlocks.ALIEN_STONE.get());
        assertNotHull(helper, lunar, craft, noseSpot(-1, 0, 0));
        assertNotHull(helper, lunar, craft, noseSpot(tail + 1, 0, 0));
        assertStands(helper, lunar, craft, noseSpot(1, -CrashedCraft.HULL_HALF, 0), GooBlocks.ALIEN_TILE.get());
        assertStands(helper, lunar, craft, noseSpot(tail - 1, -CrashedCraft.HULL_HALF, 0), GooBlocks.ALIEN_TILE.get());
        assertStands(helper, lunar, craft, noseSpot(1, -1, 0), GooBlocks.ALIEN_GLYPH.get());
        assertStands(helper, lunar, craft, noseSpot((CrashedCraft.COCKPIT_END + CrashedCraft.NOSE_LENGTH) / 2,
                CrashedCraft.HULL_HALF, 0), Blocks.AIR);
        List<BlockPos> caches = new ArrayList<>();
        for (int[] cache : CrashedCraft.HOLD_CACHES) {
            caches.add(noseSpot(cache[0], -1, cache[1]));
        }
        assertCaches(helper, lunar, craft, box, caches);
        assertTilt(helper, lunar);
        assertStands(helper, lunar, craft, noseSpot(CrashedCraft.HOLD_BEACON[0], -1, CrashedCraft.HOLD_BEACON[1]),
                AlienTech.LIGHT_BEACON.block());
        assertStands(helper, lunar, craft, noseSpot(CrashedCraft.HOLD_RELAY[0], -1, CrashedCraft.HOLD_RELAY[1]),
                AlienTech.RELAY.block());
    }

    /**
     * Asserts the nose-down wreck's tilt from the blocks it lays at fixed offsets from its centre, read apart from its
     * design's courses: the hull's top at its nose column lies under the floor's top with the floor standing over it,
     * its top at its tail column stands over the floor's top, and the nose lies lower than the tail.
     *
     * @param helper the gametest helper
     * @param lunar  goo:lunar
     */
    private static void assertTilt(GameTestHelper helper, ServerLevel lunar) {
        BlockPos noseColumn = NOSE.west(-CrashedCraft.NOSE_WEST);
        BlockPos tailColumn = noseColumn.east(CrashedCraft.NOSE_LENGTH - 1);
        int noseTop = hullTop(lunar, noseColumn);
        int tailTop = hullTop(lunar, tailColumn);
        boolean buried = noseTop < 0 && lunar.getBlockState(noseColumn).is(GooBlocks.ANORTHOSITE.get());
        helper.assertTrue(buried && tailTop > 0 && noseTop < tailTop, String.format(TILT, NOSE, noseTop, tailTop));
    }

    private static int hullTop(ServerLevel lunar, BlockPos column) {
        for (int dy = TILT_SCAN; dy >= -TILT_SCAN; dy--) {
            if (lunar.getBlockState(column.above(dy)).is(GooBlocks.ALIEN_STONE.get())) {
                return dy;
            }
        }
        return -TILT_SCAN - 1;
    }

    private static void assertSkid(GameTestHelper helper, ServerLevel lunar, BoundingBox box) {
        String craft = "skid wreck";
        int tail = CrashedCraft.SKID_SLIDE - CrashedCraft.SKID_HALF_LENGTH;
        assertStands(helper, lunar, craft, SKID.offset(tail, CrashedCraft.HULL_HALF, 0), GooBlocks.ALIEN_STONE.get());
        assertStands(helper, lunar, craft, SKID.offset(CrashedCraft.SKID_SLIDE, 0, 0), GooBlocks.ALIEN_TILE.get());
        boolean debris = false;
        for (int dx = tail - 1; dx >= tail - CrashedCraft.TRENCH_LENGTH; dx--) {
            for (int dy = 1 - CrashedCraft.TRENCH_DEPTH; dy <= 0; dy++) {
                assertStands(helper, lunar, craft, SKID.offset(dx, dy, 0), Blocks.AIR);
            }
            for (int dz = -CrashedCraft.HULL_HALF; dz <= CrashedCraft.HULL_HALF; dz++) {
                debris |= lunar.getBlockState(SKID.offset(dx, 1 - CrashedCraft.TRENCH_DEPTH, dz))
                        .is(GooBlocks.ALIEN_TILE.get());
                debris |= lunar.getBlockState(SKID.offset(dx, 1, dz)).is(GooBlocks.ALIEN_TILE.get());
            }
        }
        helper.assertTrue(debris, String.format(DEBRIS, SKID));
        assertCaches(helper, lunar, craft, box, List.of(SKID.offset(tail + CrashedCraft.SKID_HALF_LENGTH * 2
                - 2, 1, 0)));
    }

    private static void assertBroken(GameTestHelper helper, ServerLevel lunar, BoundingBox box) {
        String craft = "broken craft";
        int offset = CrashedCraft.BREAK_OFFSET;
        for (int dx = -CrashedCraft.BREAK_GAP / 2; dx < CrashedCraft.BREAK_GAP / 2; dx++) {
            assertNotHull(helper, lunar, craft, BROKEN.offset(dx, 2, 0));
            assertNotHull(helper, lunar, craft, BROKEN.offset(dx, 2, offset));
        }
        assertStands(helper, lunar, craft, BROKEN.offset(WEST_PARTITION, 3, 1), GooBlocks.ALIEN_STONE.get());
        assertStands(helper, lunar, craft, BROKEN.offset(WEST_PARTITION, 1, 0), Blocks.AIR);
        assertStands(helper, lunar, craft, BROKEN.offset(EAST_PARTITION, 3, offset + 1), GooBlocks.ALIEN_STONE.get());
        assertStands(helper, lunar, craft, BROKEN.offset(EAST_PARTITION, 1, offset), Blocks.AIR);
        assertCaches(helper, lunar, craft, box, List.of(BROKEN.offset(WEST_FAR_ROOM, 1, 0),
                BROKEN.offset(EAST_FAR_ROOM, 1, offset)));
    }

    private static void assertPod(GameTestHelper helper, ServerLevel lunar, BoundingBox box) {
        String craft = "escape pod";
        int across = CrashedCraft.HULL_HALF;
        for (BlockPos edge : List.of(POD.east(across), POD.west(across), POD.south(across), POD.north(across),
                POD.below(across))) {
            assertStands(helper, lunar, craft, edge, GooBlocks.ALIEN_STONE.get());
        }
        assertNotHull(helper, lunar, craft, POD.east(across + 1));
        assertNotHull(helper, lunar, craft, POD.west(across + 1));
        assertCaches(helper, lunar, craft, box, List.of(POD.above(CrashedCraft.podCacheCourse(true))));
    }

    private static void assertCaches(GameTestHelper helper, ServerLevel lunar, String craft, BoundingBox box,
            List<BlockPos> expected) {
        Set<BlockPos> caches = new HashSet<>();
        boolean loot = true;
        for (BlockPos at : LunarRuinTests.blocksIn(box)) {
            if (lunar.getBlockState(at).is(GooBlocks.ALIEN_CACHE.get())) {
                caches.add(at.immutable());
                loot &= lunar.getBlockEntity(at) instanceof RandomizableContainerBlockEntity cache
                        && cache.getLootTable() != null;
            }
        }
        helper.assertTrue(loot && caches.equals(new HashSet<>(expected)), String.format(CACHES, craft, box, expected,
                caches));
    }

    private static void assertNotHull(GameTestHelper helper, ServerLevel lunar, String craft, BlockPos at) {
        BlockState stands = lunar.getBlockState(at);
        helper.assertFalse(stands.is(GooBlocks.ALIEN_STONE.get()), String.format(NOT_HULL, craft, at, at, stands));
    }

    private static void assertStands(GameTestHelper helper, ServerLevel lunar, String craft, BlockPos at,
            Block block) {
        BlockState stands = lunar.getBlockState(at);
        helper.assertTrue(stands.is(block), String.format(CRAFT_BLOCK, craft, at, block, at, stands));
    }
}
