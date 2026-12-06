package com.mercuriusxeno.goo.gametest;

import com.mercuriusxeno.goo.lunar.BuildingVarietal;
import com.mercuriusxeno.goo.registry.GooBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Gametest for the laid states of the eldritch buildings' elevator chains: the hollow spire, the twin towers and the
 * shaft bunker, each built across seeds on a flat floor of goo:lunar, lay no redstone block anywhere in their bounds,
 * lay attenuators, and stand a solid block over every attenuator they lay, so each chain is hidden.
 * decision tall-eldritch-buildings-climb-by-elevator-shafts
 */
@RegistersGameTests
public final class EldritchElevatorChainTests {

    private static final String ELDRITCH_BUILDINGS_LAY_HIDDEN_CHAINS_AND_NO_REDSTONE_BLOCK =
            "eldritch_buildings_lay_hidden_chains_and_no_redstone_block";

    private static final List<BuildingVarietal> CLIMBED = List.of(BuildingVarietal.HOLLOW, BuildingVarietal.TWIN,
            BuildingVarietal.SHAFT);
    private static final long[] SEEDS = {0L, 1L, 2L};
    /** The first floor's corner, in chunks of its own apart from every other lunar test's ground. */
    private static final BlockPos FIRST_FLOOR_CORNER = new BlockPos(6704, 100, 6384);
    /** Each floor's span, and the step from one floor's corner to the next, east by varietal and south by seed. */
    private static final int FLOOR_SIZE = 23;
    private static final int FLOOR_STEP = 32;
    private static final int FLOOR_THICKNESS = 12;
    private static final int BUILDING_IN = 11;

    private static final String REDSTONE_LAID = "%s seed %d lays a redstone block at %s";
    private static final String NO_ATTENUATOR = "%s seed %d lays no attenuator under its up elevator";
    private static final String EXPOSED = "%s seed %d leaves its attenuator at %s exposed under %s";

    private EldritchElevatorChainTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, ELDRITCH_BUILDINGS_LAY_HIDDEN_CHAINS_AND_NO_REDSTONE_BLOCK,
                EldritchElevatorChainTests::layHiddenChainsAndNoRedstoneBlock);
    }

    private static void layHiddenChainsAndNoRedstoneBlock(GameTestHelper helper) {
        ServerLevel lunar = LunarRuinTests.lunar(helper);
        for (int east = 0; east < CLIMBED.size(); east++) {
            for (int south = 0; south < SEEDS.length; south++) {
                BlockPos corner = FIRST_FLOOR_CORNER.offset(east * FLOOR_STEP, 0, south * FLOOR_STEP);
                EldritchCityTests.layFloor(lunar, corner, FLOOR_SIZE, FLOOR_SIZE, FLOOR_THICKNESS);
                BuildingVarietal varietal = CLIMBED.get(east);
                long seed = SEEDS[south];
                BoundingBox box = EldritchCityTests.build(lunar, varietal,
                        corner.offset(BUILDING_IN, 0, BUILDING_IN), seed, 1);
                assertChainsHiddenAndNoRedstoneBlock(helper, lunar, box, varietal, seed);
            }
        }
        helper.succeed();
    }

    private static void assertChainsHiddenAndNoRedstoneBlock(GameTestHelper helper, ServerLevel lunar,
            BoundingBox box, BuildingVarietal varietal, long seed) {
        List<BlockPos> attenuators = new ArrayList<>();
        for (BlockPos at : LunarRuinTests.blocksIn(box)) {
            BlockState state = lunar.getBlockState(at);
            helper.assertFalse(state.is(Blocks.REDSTONE_BLOCK), String.format(REDSTONE_LAID, varietal, seed, at));
            if (state.is(GooBlocks.ATTENUATOR.get())) {
                attenuators.add(at.immutable());
            }
        }
        helper.assertFalse(attenuators.isEmpty(), String.format(NO_ATTENUATOR, varietal, seed));
        for (BlockPos attenuator : attenuators) {
            BlockState over = lunar.getBlockState(attenuator.above());
            helper.assertTrue(over.isSolidRender(), String.format(EXPOSED, varietal, seed, attenuator, over));
        }
    }
}
