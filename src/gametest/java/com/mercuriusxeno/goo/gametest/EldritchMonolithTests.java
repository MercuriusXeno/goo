package com.mercuriusxeno.goo.gametest;

import com.mercuriusxeno.goo.lunar.BuildingVarietal;
import com.mercuriusxeno.goo.lunar.EldritchMonoliths;
import com.mercuriusxeno.goo.registry.GooBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.function.Consumer;

/**
 * Gametests for eldritch ground's monoliths: each of the four built from its piece on a flat floor in goo:lunar stands
 * its varietal's shape.
 * decision lunar-monoliths-come-as-slab-pair-floating-and-toppled
 */
@RegistersGameTests
public final class EldritchMonolithTests {

    private static final String ELDRITCH_MONOLITHS_BUILD_THEIR_VARIETALS = "eldritch_monoliths_build_their_varietals";
    /** The monoliths' flat floor, far from every other lunar test's ground. */
    private static final BlockPos FLOOR_CORNER = new BlockPos(7300, 100, 6000);
    private static final int FLOOR_LENGTH = 48;
    private static final int FLOOR_DEPTH = 16;
    private static final int FLOOR_THICKNESS = 4;
    private static final BlockPos SLAB = FLOOR_CORNER.offset(6, 0, 8);
    private static final BlockPos PAIR = FLOOR_CORNER.offset(16, 0, 8);
    private static final BlockPos FLOATING = FLOOR_CORNER.offset(26, 0, 8);
    private static final BlockPos TOPPLED = FLOOR_CORNER.offset(38, 0, 8);

    private static final String SLAB_SHAPE = "The slab at %s should stand %d wide, 1 deep and %d tall, stands %d by %d by %d";
    private static final String MONOLITH_BLOCK = "The %s monolith at %s should stand %s at %s, stands %s";
    private static final String TOPPLED_SHAPE = "The toppled monolith at %s should lie in two halves at %s, reads %s";

    private EldritchMonolithTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, ELDRITCH_MONOLITHS_BUILD_THEIR_VARIETALS,
                EldritchMonolithTests::eldritchMonolithsBuildTheirVarietals);
    }

    /**
     * Lays a flat floor in goo:lunar and builds each monolith's piece on it: the slab stands 3 wide, 1 deep and 9 tall of
     * Gloam stone round a seam of tile-capped stone with astral crystal at its base; the pair's slabs face across a tiled gap; the floating slab
     * hovers over open air on a blackstone footing; the toppled slab lies flat in two halves, cracked at its middle.
     *
     * @param helper the gametest helper
     */
    public static void eldritchMonolithsBuildTheirVarietals(GameTestHelper helper) {
        ServerLevel lunar = LunarRuinTests.lunar(helper);
        EldritchCityTests.layFloor(lunar, FLOOR_CORNER, FLOOR_LENGTH, FLOOR_DEPTH, FLOOR_THICKNESS);
        EldritchCityTests.build(lunar, BuildingVarietal.SLAB, SLAB, 0L, 1);
        EldritchCityTests.build(lunar, BuildingVarietal.PAIR, PAIR, 0L, 1);
        EldritchCityTests.build(lunar, BuildingVarietal.FLOATING, FLOATING, 0L, 1);
        EldritchCityTests.build(lunar, BuildingVarietal.TOPPLED, TOPPLED, 0L, 1);
        assertSlab(helper, lunar);
        for (int[] crystal : EldritchMonoliths.BASE_CRYSTALS) {
            assertStands(helper, lunar, "slab", SLAB.offset(crystal[0], 1, crystal[1]), GooBlocks.ASTRAL_CRYSTAL.get());
        }
        for (int dz = 1 - EldritchMonoliths.PAIR_OUT; dz < EldritchMonoliths.PAIR_OUT; dz++) {
            assertStands(helper, lunar, "pair", PAIR.offset(0, 0, dz), GooBlocks.ALIEN_TILE.get());
            assertStands(helper, lunar, "pair", PAIR.offset(0, 1, dz), Blocks.AIR);
        }
        assertStands(helper, lunar, "pair", PAIR.offset(0, 1, -EldritchMonoliths.PAIR_OUT), GooBlocks.ALIEN_STONE.get());
        assertStands(helper, lunar, "pair", PAIR.offset(0, 1, EldritchMonoliths.PAIR_OUT), GooBlocks.ALIEN_STONE.get());
        assertStands(helper, lunar, "floating", FLOATING, Blocks.BLACKSTONE);
        for (int dy = 1; dy <= EldritchMonoliths.HOVER; dy++) {
            assertStands(helper, lunar, "floating", FLOATING.above(dy), Blocks.AIR);
        }
        assertStands(helper, lunar, "floating", FLOATING.above(EldritchMonoliths.HOVER + 1), GooBlocks.ALIEN_STONE.get());
        assertToppled(helper, lunar);
        helper.succeed();
    }

    private static void assertSlab(GameTestHelper helper, ServerLevel lunar) {
        int wide = 0;
        for (int dx = -EldritchMonoliths.SLAB_REACH - 1; dx <= EldritchMonoliths.SLAB_REACH + 1; dx++) {
            wide += isSlab(lunar.getBlockState(SLAB.offset(dx, EldritchMonoliths.SLAB_HEIGHT / 2, 0))) ? 1 : 0;
        }
        int deep = 0;
        for (int dz = -1; dz <= 1; dz++) {
            deep += isSlab(lunar.getBlockState(SLAB.offset(0, EldritchMonoliths.SLAB_HEIGHT / 2, dz))) ? 1 : 0;
        }
        int tall = 0;
        while (isSlab(lunar.getBlockState(SLAB.offset(-EldritchMonoliths.SLAB_REACH, 1 + tall, 0)))) {
            tall++;
        }
        boolean shaped = wide == EldritchMonoliths.SLAB_REACH * 2 + 1 && deep == 1 && tall == EldritchMonoliths.SLAB_HEIGHT;
        helper.assertTrue(shaped, String.format(SLAB_SHAPE, SLAB, EldritchMonoliths.SLAB_REACH * 2 + 1,
                EldritchMonoliths.SLAB_HEIGHT, wide, deep, tall));
    }

    private static boolean isSlab(BlockState state) {
        return state.is(GooBlocks.ALIEN_STONE.get()) || state.is(GooBlocks.ALIEN_GLYPH.get())
                || state.is(GooBlocks.ALIEN_TILE.get());
    }

    private static void assertToppled(GameTestHelper helper, ServerLevel lunar) {
        for (int along = 1; along <= EldritchMonoliths.HALF_LENGTH; along++) {
            for (BlockPos half : new BlockPos[]{TOPPLED.offset(-along, 1, 0), TOPPLED.offset(along, 1, 0)}) {
                helper.assertTrue(isSlab(lunar.getBlockState(half)) && lunar.getBlockState(half.above()).isAir(),
                        String.format(TOPPLED_SHAPE, TOPPLED, half, lunar.getBlockState(half)));
            }
        }
        BlockPos crack = TOPPLED.above();
        helper.assertTrue(lunar.getBlockState(crack).isAir(), String.format(TOPPLED_SHAPE, TOPPLED, crack,
                lunar.getBlockState(crack)));
    }

    private static void assertStands(GameTestHelper helper, ServerLevel lunar, String varietal, BlockPos at,
            Block block) {
        BlockState stands = lunar.getBlockState(at);
        helper.assertTrue(stands.is(block), String.format(MONOLITH_BLOCK, varietal, at, block, at, stands));
    }
}
