package com.mercuriusxeno.goo.gametest;

import com.mercuriusxeno.goo.lunar.BasinNests;
import com.mercuriusxeno.goo.lunar.EldritchBuildingPiece;
import com.mercuriusxeno.goo.lunar.EldritchBuildings;
import com.mercuriusxeno.goo.lunar.EldritchNests;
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
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Gametests for the shadowed basins' eldritch nests: each of the four built in the basins' palette on a thick flat floor
 * in goo:lunar lays its design in breccia, impact glass and crater ice, with no anorthosite, obsidian or end stone, and
 * holds its cache.
 * decision eldritch-nests-come-as-burrow-building-hive-and-pit
 * decision shadowed-basins-hold-void-ruins-ice-caverns-crashed-craft-and-nests
 */
@RegistersGameTests
public final class BasinNestTests {

    private static final String BASIN_NESTS_BUILD_THEIR_VARIETALS = "basin_nests_build_their_varietals";
    /** The basin nests' flat floor, south of eldritch ground's nests' and thick enough for the pit. */
    private static final BlockPos FLOOR_CORNER = new BlockPos(7400, 100, 6040);
    private static final int FLOOR_LENGTH = 60;
    private static final int FLOOR_DEPTH = 20;
    private static final int FLOOR_THICKNESS = EldritchNests.PIT_DEPTH + 2;
    /** Each nest's origin along the floor, in the varietals' order. */
    private static final int[] ALONG = {6, 20, 34, 50};
    private static final int ACROSS = 10;
    private static final long SEED = 0L;
    /** The blocks a basin nest lays none of: eldritch ground's lining, and the old nests' obsidian and end stone. */
    private static final List<Block> NOT_IN_THE_BASINS = List.of(GooBlocks.ANORTHOSITE.get(), Blocks.OBSIDIAN,
            Blocks.END_STONE);

    private static final String ICE_OR_GLASS = "The basin %s at %s should lay impact glass or crater ice; lays %s";
    private static final String BRECCIA = "The basin %s at %s should keep its breccia; lays %s";
    private static final String NOT_LAID = "The basin %s at %s should lay no %s; lays %s";
    private static final String CACHE = "The basin %s at %s should hold its cache rolling loot";

    private BasinNestTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, BASIN_NESTS_BUILD_THEIR_VARIETALS,
                BasinNestTests::basinNestsBuildTheirVarietals);
    }

    /**
     * Lays a thick flat floor in goo:lunar and builds each basin nest on it, its door facing south, then reads every
     * block its design lays: impact glass or crater ice among them, breccia where eldritch ground's nest lays breccia,
     * no anorthosite, obsidian or end stone, and its cache rolling loot.
     *
     * @param helper the gametest helper
     */
    public static void basinNestsBuildTheirVarietals(GameTestHelper helper) {
        ServerLevel lunar = LunarRuinTests.lunar(helper);
        EldritchCityTests.layFloor(lunar, FLOOR_CORNER, FLOOR_LENGTH, FLOOR_DEPTH, FLOOR_THICKNESS);
        BasinNests.Varietal[] nests = BasinNests.Varietal.values();
        for (int index = 0; index < nests.length; index++) {
            BlockPos origin = FLOOR_CORNER.offset(ALONG[index], 0, ACROSS);
            build(lunar, nests[index], origin);
            assertLaysTheBasinsPalette(helper, lunar, nests[index], origin);
        }
        helper.succeed();
    }

    private static void build(ServerLevel lunar, BasinNests.Varietal nest, BlockPos origin) {
        EldritchBuildingPiece piece = new EldritchBuildingPiece(nest.building(), origin, Direction.SOUTH, SEED, 1, true);
        piece.postProcess(lunar, lunar.structureManager(), lunar.getChunkSource().getGenerator(),
                RandomSource.create(SEED), piece.getBoundingBox(), ChunkPos.containing(origin), origin);
    }

    private static void assertLaysTheBasinsPalette(GameTestHelper helper, ServerLevel lunar, BasinNests.Varietal nest,
            BlockPos origin) {
        List<EldritchBuildings.Block> design = EldritchBuildings.turned(nest.building(), Direction.SOUTH, SEED, 1);
        Set<Block> laid = new HashSet<>();
        boolean cache = false;
        for (EldritchBuildings.Block block : design) {
            BlockPos at = origin.offset(block.dx(), block.dy(), block.dz());
            laid.add(lunar.getBlockState(at).getBlock());
            cache |= lunar.getBlockEntity(at) instanceof RandomizableContainerBlockEntity container
                    && container.getLootTable() != null;
        }
        String spoken = nest.spoken();
        helper.assertTrue(laid.contains(GooBlocks.IMPACT_GLASS.get()) || laid.contains(GooBlocks.CRATER_ICE.get()),
                String.format(ICE_OR_GLASS, spoken, origin, laid));
        boolean brecciaDesigned = design.stream().anyMatch(block -> block.part() == EldritchBuildings.Part.BRECCIA);
        helper.assertTrue(!brecciaDesigned || laid.contains(GooBlocks.BRECCIA.get()), String.format(BRECCIA, spoken,
                origin, laid));
        for (Block barred : NOT_IN_THE_BASINS) {
            helper.assertFalse(laid.contains(barred), String.format(NOT_LAID, spoken, origin, barred, laid));
        }
        helper.assertTrue(cache, String.format(CACHE, spoken, origin));
    }
}
