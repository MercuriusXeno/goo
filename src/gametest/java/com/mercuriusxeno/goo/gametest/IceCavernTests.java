package com.mercuriusxeno.goo.gametest;

import com.mercuriusxeno.goo.lunar.IceCavernPiece;
import com.mercuriusxeno.goo.lunar.IceCaverns;
import com.mercuriusxeno.goo.lunar.IceCaverns.Varietal;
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
import java.util.List;
import java.util.function.Consumer;

/**
 * Gametests for the shadowed basins' ice caverns: each of the three built from its piece on a thick flat floor in
 * goo:lunar stands its varietal's shape.
 * decision basin-ice-caverns-come-as-lake-vault-fissure-and-frozen-creature
 */
@RegistersGameTests
public final class IceCavernTests {

    private static final String ICE_CAVERNS_BUILD_THEIR_VARIETALS = "ice_caverns_build_their_varietals";
    /** The caverns' flat floor, far from every other lunar test's ground, thick enough for the fissure. */
    private static final BlockPos FLOOR_CORNER = new BlockPos(7600, 100, 6400);
    private static final int FLOOR_LENGTH = 60;
    private static final int FLOOR_DEPTH = 20;
    private static final int FLOOR_THICKNESS = IceCaverns.FISSURE_DEPTH + 2;
    private static final BlockPos LAKE = FLOOR_CORNER.offset(9, 0, 10);
    private static final BlockPos VAULT = FLOOR_CORNER.offset(26, 0, 10);
    private static final BlockPos FISSURE = FLOOR_CORNER.offset(46, 0, 10);
    private static final long SEED = 7L;

    private static final String CAVERN_BLOCK = "The %s at %s should stand %s at %s, stands %s";
    private static final String DEPOSITS = "The frozen lake at %s should hold astral crystal and native iron in its "
            + "walls, holds %d crystal and %d iron";
    private static final String FROZEN = "The frozen lake's %s at %s should lie under the sheet, frozen against crater ice";
    private static final String CACHES = "The ice-sealed vault at %s should hold one cache, at %s; holds caches at %s";
    private static final String LOOT = "The ice-sealed vault's cache at %s should hold loot to roll";
    private static final String ENCLOSED = "The ice-sealed vault at %s should be enclosed by crater ice, stands %s at %s";

    private IceCavernTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, ICE_CAVERNS_BUILD_THEIR_VARIETALS,
                IceCavernTests::iceCavernsBuildTheirVarietals);
    }

    /**
     * Lays a thick flat floor in goo:lunar and builds each ice cavern's piece on it: the frozen lake's crater ice sheet
     * over its cavern's air, astral crystal and native iron frozen in the cavern's ice walls; the ice-sealed vault's
     * alien walls enclosed on every side by crater ice, one alien cache inside holding loot to roll; and the ice
     * fissure open to its depth, its floor crater ice and its ledges standing down its sides.
     *
     * @param helper the gametest helper
     */
    public static void iceCavernsBuildTheirVarietals(GameTestHelper helper) {
        ServerLevel lunar = LunarRuinTests.lunar(helper);
        EldritchCityTests.layFloor(lunar, FLOOR_CORNER, FLOOR_LENGTH, FLOOR_DEPTH, FLOOR_THICKNESS);
        BoundingBox lake = build(lunar, Varietal.FROZEN_LAKE, LAKE);
        BoundingBox vault = build(lunar, Varietal.SEALED_VAULT, VAULT);
        build(lunar, Varietal.ICE_FISSURE, FISSURE);
        assertLake(helper, lunar, lake);
        assertVault(helper, lunar, vault);
        assertFissure(helper, lunar);
        helper.succeed();
    }

    private static BoundingBox build(ServerLevel lunar, Varietal varietal, BlockPos centre) {
        IceCavernPiece piece = new IceCavernPiece(varietal, centre.getX(), centre.getY(), centre.getZ());
        piece.postProcess(lunar, lunar.structureManager(), lunar.getChunkSource().getGenerator(),
                RandomSource.create(SEED), piece.getBoundingBox(), ChunkPos.containing(centre), centre);
        return piece.getBoundingBox();
    }

    private static void assertLake(GameTestHelper helper, ServerLevel lunar, BoundingBox box) {
        int sheet = (int) IceCaverns.LAKE_SHEET_RADIUS;
        for (int dx = -sheet; dx <= sheet; dx++) {
            for (int dz = -sheet; dz <= sheet; dz++) {
                if (Math.hypot(dx, dz) <= IceCaverns.LAKE_SHEET_RADIUS) {
                    assertStands(helper, lunar, "frozen lake", LAKE.offset(dx, 0, dz), GooBlocks.CRATER_ICE.get());
                }
            }
        }
        for (int dy = -1; dy > IceCaverns.LAKE_FLOOR + 1; dy--) {
            assertStands(helper, lunar, "frozen lake", LAKE.above(dy), Blocks.AIR);
        }
        int crystal = 0;
        int iron = 0;
        for (BlockPos at : LunarRuinTests.blocksIn(box)) {
            BlockState state = lunar.getBlockState(at);
            boolean deposit = state.is(GooBlocks.ASTRAL_CRYSTAL.get()) || state.is(GooBlocks.NATIVE_IRON.get());
            if (deposit) {
                helper.assertTrue(at.getY() < LAKE.getY() && touchesIce(lunar, at), String.format(FROZEN,
                        state.getBlock(), at));
            }
            crystal += state.is(GooBlocks.ASTRAL_CRYSTAL.get()) ? 1 : 0;
            iron += state.is(GooBlocks.NATIVE_IRON.get()) ? 1 : 0;
        }
        helper.assertTrue(crystal > 0 && iron > 0, String.format(DEPOSITS, LAKE, crystal, iron));
    }

    private static boolean touchesIce(ServerLevel lunar, BlockPos at) {
        for (Direction side : Direction.values()) {
            if (lunar.getBlockState(at.relative(side)).is(GooBlocks.CRATER_ICE.get())) {
                return true;
            }
        }
        return false;
    }

    private static void assertVault(GameTestHelper helper, ServerLevel lunar, BoundingBox box) {
        BlockPos cache = VAULT.above(IceCaverns.VAULT_FLOOR + 1);
        List<BlockPos> caches = new ArrayList<>();
        for (BlockPos at : LunarRuinTests.blocksIn(box)) {
            if (lunar.getBlockState(at).is(GooBlocks.ALIEN_CACHE.get())) {
                caches.add(at.immutable());
            }
        }
        helper.assertTrue(caches.equals(List.of(cache)), String.format(CACHES, VAULT, cache, caches));
        boolean loot = lunar.getBlockEntity(cache) instanceof RandomizableContainerBlockEntity chest
                && chest.getLootTable() != null;
        helper.assertTrue(loot, String.format(LOOT, cache));
        assertStands(helper, lunar, "ice-sealed vault", VAULT.offset(IceCaverns.VAULT_WALL, 0, 0),
                GooBlocks.ALIEN_STONE.get());
        int out = IceCaverns.VAULT_WALL + 1;
        for (int dx = -out; dx <= out; dx++) {
            for (int dz = -out; dz <= out; dz++) {
                for (int dy = IceCaverns.VAULT_FLOOR - 1; dy <= IceCaverns.VAULT_ROOF + 1; dy++) {
                    boolean shell = Math.max(Math.abs(dx), Math.abs(dz)) == out || dy == IceCaverns.VAULT_FLOOR - 1
                            || dy == IceCaverns.VAULT_ROOF + 1;
                    BlockPos at = VAULT.offset(dx, dy, dz);
                    BlockState stands = lunar.getBlockState(at);
                    helper.assertTrue(!shell || stands.is(GooBlocks.CRATER_ICE.get()), String.format(ENCLOSED, VAULT,
                            stands, at));
                }
            }
        }
    }

    private static void assertFissure(GameTestHelper helper, ServerLevel lunar) {
        for (int dy = 0; dy > -IceCaverns.FISSURE_DEPTH; dy--) {
            assertStands(helper, lunar, "ice fissure", FISSURE.above(dy), Blocks.AIR);
        }
        assertStands(helper, lunar, "ice fissure", FISSURE.above(-IceCaverns.FISSURE_DEPTH), GooBlocks.CRATER_ICE.get());
        for (int[] ledge : IceCaverns.LEDGES) {
            for (int dx = -IceCaverns.LEDGE_RUN; dx <= IceCaverns.LEDGE_RUN; dx++) {
                BlockPos at = FISSURE.offset(dx, ledge[0], ledge[1] * IceCaverns.FISSURE_HALF_WIDTH);
                assertStands(helper, lunar, "ice fissure", at, GooBlocks.CRATER_ICE.get());
                assertStands(helper, lunar, "ice fissure", at.above(), Blocks.AIR);
            }
        }
    }

    private static void assertStands(GameTestHelper helper, ServerLevel lunar, String cavern, BlockPos at,
            Block block) {
        BlockState stands = lunar.getBlockState(at);
        helper.assertTrue(stands.is(block), String.format(CAVERN_BLOCK, cavern, at, block, at, stands));
    }
}
