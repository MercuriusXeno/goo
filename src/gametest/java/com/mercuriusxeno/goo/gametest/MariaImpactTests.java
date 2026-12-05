package com.mercuriusxeno.goo.gametest;

import com.mercuriusxeno.goo.lunar.ImpactSites;
import com.mercuriusxeno.goo.lunar.MariaSite;
import com.mercuriusxeno.goo.lunar.MariaSitePiece;
import com.mercuriusxeno.goo.registry.GooBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.function.Consumer;

/**
 * Gametests for maria's meteorite impact sites, each varietal built by its piece on flat basalt ground in goo:lunar:
 * the fresh impact splashes impact glass and meteoric iron ejecta out past its blast; the buried meteorite shows its top
 * at the ground over a core below it, its dig reaching the core; the shattered meteorite strews its chunks along a skid
 * trench; and the crystal meteorite grows astral crystal out of its lump.
 * decision maria-impact-sites-come-as-fresh-buried-shattered-and-crystal
 * decision maria-hold-skylights-impact-sites-ruins-and-basalt-formations
 */
@RegistersGameTests
public final class MariaImpactTests {
    private static final String FRESH_SPLASHES_GLASS_AND_EJECTA = "maria_impact_fresh_splashes_glass_and_ejecta";
    private static final String BURIED_SHOWS_ITS_TOP_OVER_ITS_CORE = "maria_impact_buried_shows_its_top_over_its_core";
    private static final String SHATTERED_STREWS_CHUNKS_ALONG_ITS_TRENCH =
            "maria_impact_shattered_strews_chunks_along_its_trench";
    private static final String CRYSTAL_GROWS_ASTRAL_CRYSTAL = "maria_impact_crystal_grows_astral_crystal";
    /** The buried meteorite's lode lies beside its dig at the dig's deep end, this far under the ground's top. */
    private static final int BURIED_CORE_DEPTH = 2;
    /** The trench between the first two chunks, open to the sky. */
    private static final int BETWEEN_CHUNKS = -5;
    private static final long SITE_SEED = 7L;

    private static final String CORE_AT_HEART = "The %s meteorite should hold its native iron core at its heart %s, "
            + "holds %s";
    private static final String SPLASHED = "The fresh impact should splash %s past its blast's rim on the ground at y "
            + "%d, finds none in its box %s";
    private static final String TOP_SHOWS = "The buried meteorite's top should show at the ground's top %s, holds %s";
    private static final String CORE_BURIED = "The buried meteorite's core should lie below the ground's top at y %d, "
            + "finds native iron at %s";
    private static final String DIG_REACHES_CORE = "The buried meteorite's dig should open beside its core at %s, "
            + "holds %s";
    private static final String CHUNK_RESTS = "The shattered meteorite's chunk %d should rest in its trench at %s, "
            + "holds %s";
    private static final String TRENCH_OPEN = "The shattered meteorite's trench should run open between its chunks at "
            + "%s, holds %s";
    private static final String LODE_IN_LARGEST = "The shattered meteorite's largest chunk should hold its native iron "
            + "lode at %s, holds %s";
    private static final String CRYSTAL_GROWN = "The crystal meteorite should grow astral crystal out of its lump, "
            + "finds none in its box %s";

    private MariaImpactTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, FRESH_SPLASHES_GLASS_AND_EJECTA,
                MariaImpactTests::freshSplashesGlassAndEjecta);
        GooTestFunctions.registerTest(registrar, BURIED_SHOWS_ITS_TOP_OVER_ITS_CORE,
                MariaImpactTests::buriedShowsItsTopOverItsCore);
        GooTestFunctions.registerTest(registrar, SHATTERED_STREWS_CHUNKS_ALONG_ITS_TRENCH,
                MariaImpactTests::shatteredStrewsChunksAlongItsTrench);
        GooTestFunctions.registerTest(registrar, CRYSTAL_GROWS_ASTRAL_CRYSTAL,
                MariaImpactTests::crystalGrowsAstralCrystal);
    }

    /**
     * The fresh impact holds its lode at the lump's heart, splashes impact glass on the ground past its blast's rim,
     * and rests meteoric iron ejecta on the ground past the rim.
     *
     * @param helper the gametest helper
     */
    public static void freshSplashesGlassAndEjecta(GameTestHelper helper) {
        ServerLevel lunar = LunarRuinTests.lunar(helper);
        BlockPos origin = MariaSkylightTests.build(lunar, MariaSite.IMPACT_FRESH);
        assertCoreAtHeart(helper, lunar, MariaSite.IMPACT_FRESH, origin);
        BoundingBox box = boxOf(MariaSite.IMPACT_FRESH, origin);
        helper.assertTrue(pastTheRimHolds(lunar, box, origin, origin.getY(), GooBlocks.IMPACT_GLASS.get()),
                String.format(SPLASHED, GooBlocks.IMPACT_GLASS.get(), origin.getY(), box));
        helper.assertTrue(pastTheRimHolds(lunar, box, origin, origin.getY() + 1, GooBlocks.METEORIC_IRON.get()),
                String.format(SPLASHED, GooBlocks.METEORIC_IRON.get(), origin.getY() + 1, box));
        helper.succeed();
    }

    /**
     * The buried meteorite shows its top at the ground's top over its origin, every block of its native iron core lies
     * below the ground's top, and its dig opens beside the core.
     *
     * @param helper the gametest helper
     */
    public static void buriedShowsItsTopOverItsCore(GameTestHelper helper) {
        ServerLevel lunar = LunarRuinTests.lunar(helper);
        BlockPos origin = MariaSkylightTests.build(lunar, MariaSite.IMPACT_BURIED);
        BlockState top = lunar.getBlockState(origin);
        helper.assertTrue(top.is(GooBlocks.METEORIC_IRON.get()) || top.is(GooBlocks.IMPACT_GLASS.get()),
                String.format(TOP_SHOWS, origin, top));
        BoundingBox box = boxOf(MariaSite.IMPACT_BURIED, origin);
        boolean anyCore = false;
        for (BlockPos at : LunarRuinTests.blocksIn(box)) {
            if (lunar.getBlockState(at).is(GooBlocks.NATIVE_IRON.get())) {
                anyCore = true;
                helper.assertTrue(at.getY() < origin.getY(), String.format(CORE_BURIED, origin.getY(), at));
            }
        }
        BlockPos core = origin.below(BURIED_CORE_DEPTH);
        helper.assertTrue(anyCore, String.format(CORE_AT_HEART, MariaSite.IMPACT_BURIED.spoken(), core,
                lunar.getBlockState(core)));
        BlockPos dig = core.east(ImpactSites.DIG_START);
        helper.assertTrue(lunar.getBlockState(dig).isAir(), String.format(DIG_REACHES_CORE, dig,
                lunar.getBlockState(dig)));
        helper.succeed();
    }

    /**
     * The shattered meteorite rests each of its chunks on its trench's floor, meteoric iron at each chunk's centre and
     * native iron at the largest's, the trench running open to the sky between them.
     *
     * @param helper the gametest helper
     */
    public static void shatteredStrewsChunksAlongItsTrench(GameTestHelper helper) {
        ServerLevel lunar = LunarRuinTests.lunar(helper);
        BlockPos origin = MariaSkylightTests.build(lunar, MariaSite.IMPACT_SHATTERED);
        int resting = 0;
        for (int index = 0; index < ImpactSites.SHATTERED_CHUNKS; index++) {
            int along = ImpactSites.chunkAlong(index);
            BlockPos centre = origin.east(along).above(ImpactSites.chunkRest(along));
            BlockState holds = lunar.getBlockState(centre);
            boolean iron = holds.is(GooBlocks.METEORIC_IRON.get()) || holds.is(GooBlocks.NATIVE_IRON.get());
            helper.assertTrue(iron, String.format(CHUNK_RESTS, index, centre, holds));
            resting += iron ? 1 : 0;
        }
        int largest = ImpactSites.chunkAlong(ImpactSites.SHATTERED_CHUNKS - 1);
        BlockPos lode = origin.east(largest).above(ImpactSites.chunkRest(largest));
        helper.assertTrue(lunar.getBlockState(lode).is(GooBlocks.NATIVE_IRON.get()), String.format(LODE_IN_LARGEST,
                lode, lunar.getBlockState(lode)));
        BlockPos open = origin.east(BETWEEN_CHUNKS);
        helper.assertTrue(lunar.getBlockState(open).isAir() && resting == ImpactSites.SHATTERED_CHUNKS,
                String.format(TRENCH_OPEN, open, lunar.getBlockState(open)));
        helper.succeed();
    }

    /**
     * The crystal meteorite holds its lode at its heart, and astral crystal stands in its box.
     *
     * @param helper the gametest helper
     */
    public static void crystalGrowsAstralCrystal(GameTestHelper helper) {
        ServerLevel lunar = LunarRuinTests.lunar(helper);
        BlockPos origin = MariaSkylightTests.build(lunar, MariaSite.IMPACT_CRYSTAL);
        assertCoreAtHeart(helper, lunar, MariaSite.IMPACT_CRYSTAL, origin);
        BoundingBox box = boxOf(MariaSite.IMPACT_CRYSTAL, origin);
        boolean grown = false;
        for (BlockPos at : LunarRuinTests.blocksIn(box)) {
            grown |= lunar.getBlockState(at).is(GooBlocks.ASTRAL_CRYSTAL.get());
        }
        helper.assertTrue(grown, String.format(CRYSTAL_GROWN, box));
        helper.succeed();
    }

    private static BoundingBox boxOf(MariaSite kind, BlockPos origin) {
        return new MariaSitePiece(kind, origin, true, SITE_SEED).getBoundingBox();
    }

    /** Asserts the lump resting in a blast holds native iron at its heart, at the ground's top over the origin. */
    private static void assertCoreAtHeart(GameTestHelper helper, ServerLevel lunar, MariaSite kind, BlockPos origin) {
        helper.assertTrue(lunar.getBlockState(origin).is(GooBlocks.NATIVE_IRON.get()), String.format(CORE_AT_HEART,
                kind.spoken(), origin, lunar.getBlockState(origin)));
    }

    /** Whether one course of a box holds a block past the blast's rim. */
    private static boolean pastTheRimHolds(ServerLevel lunar, BoundingBox box, BlockPos origin, int y, Block block) {
        for (BlockPos at : BlockPos.betweenClosed(box.minX(), y, box.minZ(), box.maxX(), y, box.maxZ())) {
            boolean pastRim = Math.hypot(at.getX() - origin.getX(), at.getZ() - origin.getZ())
                    > ImpactSites.BLAST_RADIUS;
            if (pastRim && lunar.getBlockState(at).is(block)) {
                return true;
            }
        }
        return false;
    }
}
