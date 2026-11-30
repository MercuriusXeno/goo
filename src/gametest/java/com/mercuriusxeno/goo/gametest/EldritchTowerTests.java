package com.mercuriusxeno.goo.gametest;

import com.mercuriusxeno.goo.lunar.BuildingVarietal;
import com.mercuriusxeno.goo.lunar.EldritchBuildingPiece;
import com.mercuriusxeno.goo.lunar.EldritchTowers;
import com.mercuriusxeno.goo.registry.GooBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.List;
import java.util.function.Consumer;

/**
 * Gametests for eldritch ground's towers: each of the four built from its piece on a flat floor in goo:lunar stands its
 * varietal's shape.
 * decision eldritch-towers-come-as-watch-ruined-beacon-and-twin
 */
@RegistersGameTests
public final class EldritchTowerTests {

    private static final String ELDRITCH_TOWERS_BUILD_THEIR_VARIETALS = "eldritch_towers_build_their_varietals";
    /** The towers' flat floor, far from every other lunar test's ground. */
    private static final BlockPos FLOOR_CORNER = new BlockPos(7100, 100, 6000);
    private static final int FLOOR_LENGTH = 56;
    private static final int FLOOR_DEPTH = 16;
    private static final int FLOOR_THICKNESS = 4;
    private static final BlockPos WATCH = FLOOR_CORNER.offset(6, 0, 8);
    private static final BlockPos RUINED = FLOOR_CORNER.offset(18, 0, 8);
    private static final BlockPos BEACON = FLOOR_CORNER.offset(30, 0, 8);
    private static final BlockPos TWIN = FLOOR_CORNER.offset(44, 0, 8);
    /** The ruined tower's walls stand six high; nothing stands over its room above its floor. */
    private static final int RUIN_STANDING = 6;
    private static final int ROOM_REACH = 1;
    private static final int TWIN_BRIDGE_REACH = 1;
    private static final int FULL_LIGHT = 15;

    private static final String WATCH_HEIGHT = "The watchtower at %s should stand %d to %d high, as its seed sets %d, "
            + "roofs at %s with %s";
    private static final String STAIR = "The watchtower at %s should wind a tile stair up to its lookout, its step at %s "
            + "reads %s";
    private static final String LOOKOUT_CACHE = "The watchtower's lookout should hold a cache rolling the small eldritch "
            + "cache at %s, holds %s";
    private static final String RUIN_OPEN = "The ruined tower at %s should stand open to the sky at %s, reads %s";
    private static final String RUIN_DEBRIS = "The ruined tower at %s should lie fallen round it at %s, reads %s";
    private static final String BEACON_LIGHT = "The beacon tower's crown at %s should hold a light beacon giving light "
            + "%d, holds %s giving %d";
    private static final String BRIDGE = "The twin towers at %s should be joined by a bridge at %s, reads %s";

    private EldritchTowerTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, ELDRITCH_TOWERS_BUILD_THEIR_VARIETALS,
                EldritchTowerTests::eldritchTowersBuildTheirVarietals);
    }

    /**
     * Lays a flat floor in goo:lunar and builds each tower's piece on it, facing south: the watchtower stands its seed's
     * height of 12 to 18 with a tile stair winding up to its lookout cache; the ruined tower stands open to the sky with
     * its fallen floors round it; the beacon tower's crown holds a light beacon giving full light, the floor's chunks
     * held ticking as a player there holds them; the twin towers' upper floors are joined by a bridge.
     *
     * @param helper the gametest helper
     */
    public static void eldritchTowersBuildTheirVarietals(GameTestHelper helper) {
        ServerLevel lunar = LunarRuinTests.lunar(helper);
        EldritchCityTests.layFloor(lunar, FLOOR_CORNER, FLOOR_LENGTH, FLOOR_DEPTH, FLOOR_THICKNESS);
        EldritchCityTests.build(lunar, BuildingVarietal.WATCH, WATCH, 0L, 1);
        EldritchCityTests.build(lunar, BuildingVarietal.RUINED_TOWER, RUINED, 0L, 1);
        EldritchCityTests.build(lunar, BuildingVarietal.BEACON_TOWER, BEACON, 0L, 1);
        EldritchCityTests.build(lunar, BuildingVarietal.TWIN, TWIN, 0L, 1);
        assertWatch(helper, lunar);
        assertRuined(helper, lunar);
        for (int dx = -TWIN_BRIDGE_REACH; dx <= TWIN_BRIDGE_REACH; dx++) {
            BlockPos span = TWIN.offset(dx, EldritchTowers.BRIDGE_COURSE, 0);
            helper.assertTrue(lunar.getBlockState(span).is(GooBlocks.ALIEN_TILE.get()), String.format(BRIDGE, TWIN, span,
                    lunar.getBlockState(span)));
        }
        BlockPos crown = BEACON.above(EldritchTowers.BEACON_SHAFT_TOP + 1);
        List<ChunkPos> ticking = ChunkPos.rangeClosed(ChunkPos.containing(BEACON.offset(-FLOOR_DEPTH, 0, -FLOOR_DEPTH)),
                ChunkPos.containing(BEACON.offset(FLOOR_DEPTH, 0, FLOOR_DEPTH))).toList();
        ticking.forEach(chunk -> lunar.setChunkForced(chunk.x(), chunk.z(), true));
        helper.succeedWhen(() -> {
            BlockState holds = lunar.getBlockState(crown);
            int light = lunar.getBrightness(LightLayer.BLOCK, crown);
            helper.assertTrue(holds.is(GooBlocks.LIGHT_BEACON.get()) && light == FULL_LIGHT, String.format(BEACON_LIGHT,
                    crown, FULL_LIGHT, holds, light));
            ticking.forEach(chunk -> lunar.setChunkForced(chunk.x(), chunk.z(), false));
        });
    }

    private static void assertWatch(GameTestHelper helper, ServerLevel lunar) {
        int height = EldritchTowers.watchHeight(0L);
        BlockState roof = lunar.getBlockState(WATCH.above(height));
        boolean inRange = height >= EldritchTowers.SHORTEST_WATCH && height <= EldritchTowers.TALLEST_WATCH;
        helper.assertTrue(inRange && roof.is(GooBlocks.ALIEN_STONE.get()) && lunar.getBlockState(WATCH.above(height + 1))
                .isAir(), String.format(WATCH_HEIGHT, WATCH, EldritchTowers.SHORTEST_WATCH, EldritchTowers.TALLEST_WATCH,
                height, WATCH.above(height), roof));
        int lookout = height - EldritchTowers.LOOKOUT_DEPTH;
        for (int step = 1; step < lookout; step++) {
            int[] cell = EldritchTowers.stairCell(step);
            BlockPos at = WATCH.offset(cell[0], step, cell[1]);
            helper.assertTrue(lunar.getBlockState(at).is(GooBlocks.ALIEN_TILE.get()), String.format(STAIR, WATCH, at,
                    lunar.getBlockState(at)));
        }
        BlockPos cache = WATCH.above(lookout + 1);
        Object rolled = lunar.getBlockEntity(cache) instanceof RandomizableContainerBlockEntity container
                ? container.getLootTable() : null;
        helper.assertTrue(EldritchBuildingPiece.CACHE_LOOT.equals(rolled), String.format(LOOKOUT_CACHE, cache, rolled));
    }

    private static void assertRuined(GameTestHelper helper, ServerLevel lunar) {
        for (int dx = -ROOM_REACH; dx <= ROOM_REACH; dx++) {
            for (int dz = -ROOM_REACH; dz <= ROOM_REACH; dz++) {
                for (int dy = 1; dy <= RUIN_STANDING + 1; dy++) {
                    BlockPos at = RUINED.offset(dx, dy, dz);
                    helper.assertTrue(lunar.getBlockState(at).isAir(), String.format(RUIN_OPEN, RUINED, at,
                            lunar.getBlockState(at)));
                }
            }
        }
        for (int[] fallen : EldritchTowers.FALLEN) {
            BlockPos at = RUINED.offset(fallen[0], 1, fallen[1]);
            helper.assertFalse(lunar.getBlockState(at).isAir(), String.format(RUIN_DEBRIS, RUINED, at,
                    lunar.getBlockState(at)));
        }
    }
}
