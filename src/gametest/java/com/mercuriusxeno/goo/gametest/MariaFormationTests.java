package com.mercuriusxeno.goo.gametest;

import com.mercuriusxeno.goo.lunar.CityGround;
import com.mercuriusxeno.goo.lunar.LunarGooPockets;
import com.mercuriusxeno.goo.lunar.MariaFormations;
import com.mercuriusxeno.goo.lunar.MariaFormations.Anchor;
import com.mercuriusxeno.goo.lunar.MariaFormations.Formation;
import com.mercuriusxeno.goo.lunar.MariaSitePlan;
import com.mercuriusxeno.goo.lunar.MariaSitePlan.MariaGround;
import com.mercuriusxeno.goo.lunar.MariaSitePlan.Site;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.List;
import java.util.function.Consumer;

/**
 * Gametests for maria's basalt formations in goo:lunar's own generated ground: each of the four formations raises its
 * basalt over maria's plain and none raises any on a site's footprint, and the highlands hold none of them.
 * decision maria-basalt-forms-ridges-columns-flow-fronts-and-domes
 * decision maria-hold-skylights-impact-sites-ruins-and-basalt-formations
 */
@RegistersGameTests
public final class MariaFormationTests {
    private static final String FORMATIONS_RISE_ON_MARIA_OFF_THE_SITES = "maria_formations_rise_on_maria_off_the_sites";
    private static final String HIGHLANDS_HOLD_NO_FORMATIONS = "maria_formations_keep_off_the_highlands";
    /** Formations are sought outward from maria's spot in rings a formation cell apart, this many rings out. */
    private static final int SEARCH_RINGS = 8;
    /** The highlands sample is this many blocks either way of the highlands' spot. */
    private static final int HIGHLANDS_REACH = 48;
    private static final int SITE_READ_REACH = MariaSitePlan.SITE_REACH + MariaFormations.FOOTPRINT_MARGIN;

    private static final String NO_SPOT = "goo:lunar should hold a spot deep in %s";
    private static final String UNFOUND = "Maria round %s should hold a %s off its sites";
    private static final String UNRAISED = "The %s at %s should raise basalt %d over the plain's ground at y %d to %s, "
            + "holds %s with the ground's top at %d";
    private static final String ON_A_FOOTPRINT = "The %s at %s should raise nothing on the footprint of the %s at %d, %d,"
            + " raises %d at %d, %d";
    private static final String IN_THE_HIGHLANDS = "The highlands should hold no formation's basalt, hold %s at %s";

    private MariaFormationTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, FORMATIONS_RISE_ON_MARIA_OFF_THE_SITES,
                MariaFormationTests::formationsRiseOnMariaOffTheSites);
        GooTestFunctions.registerTest(registrar, HIGHLANDS_HOLD_NO_FORMATIONS,
                MariaFormationTests::highlandsHoldNoFormations);
    }

    /**
     * Each formation's tallest column on maria, off every site's footprint, stands its basalt in the generated ground,
     * and no formation raises any on the footprint of a site near it.
     *
     * @param helper the gametest helper
     */
    public static void formationsRiseOnMariaOffTheSites(GameTestHelper helper) {
        ServerLevel lunar = LunarRuinTests.lunar(helper);
        BlockPos spot = LunarSurfaceBiomes.spotIn(lunar, LunarSurfaceBiomes.MARIA);
        helper.assertTrue(spot != null, String.format(NO_SPOT, LunarSurfaceBiomes.MARIA));
        MariaGround maria = mariaOf(lunar);
        for (Formation kind : Formation.values()) {
            Tallest tallest = tallestNear(lunar.getSeed(), spot, kind, maria);
            helper.assertTrue(tallest != null, String.format(UNFOUND, spot, kind.spoken()));
            assertOffTheFootprints(helper, lunar.getSeed(), tallest.anchor(), maria);
            assertStandsInTheGround(helper, lunar, tallest);
        }
        helper.succeed();
    }

    /**
     * No column of a highlands sample where a formation would rise holds basalt over its generated ground.
     *
     * @param helper the gametest helper
     */
    public static void highlandsHoldNoFormations(GameTestHelper helper) {
        ServerLevel lunar = LunarRuinTests.lunar(helper);
        BlockPos spot = LunarSurfaceBiomes.spotIn(lunar, LunarSurfaceBiomes.HIGHLANDS);
        helper.assertTrue(spot != null, String.format(NO_SPOT, LunarSurfaceBiomes.HIGHLANDS));
        List<Anchor> anchors = MariaFormations.anchorsNear(lunar.getSeed(), spot.getX() - HIGHLANDS_REACH,
                spot.getZ() - HIGHLANDS_REACH, spot.getX() + HIGHLANDS_REACH, spot.getZ() + HIGHLANDS_REACH);
        for (int x = spot.getX() - HIGHLANDS_REACH; x <= spot.getX() + HIGHLANDS_REACH; x++) {
            for (int z = spot.getZ() - HIGHLANDS_REACH; z <= spot.getZ() + HIGHLANDS_REACH; z++) {
                if (MariaFormations.raiseAt(anchors, List.of(), x, z) > 0) {
                    BlockPos first = new BlockPos(x, groundTopOf(lunar, x, z), z);
                    lunar.getChunk(x >> 4, z >> 4);
                    helper.assertFalse(lunar.getBlockState(first).is(Blocks.BASALT), String.format(IN_THE_HIGHLANDS,
                            lunar.getBlockState(first), first));
                }
            }
        }
        helper.succeed();
    }

    /**
     * A formation's tallest column on maria, off every site's footprint.
     *
     * @param anchor the formation
     * @param x      the column's x
     * @param z      the column's z
     * @param raise  the basalt it raises there
     */
    private record Tallest(Anchor anchor, int x, int z, int raise) {
    }

    private static MariaGround mariaOf(ServerLevel lunar) {
        return CityGround.of(lunar.getChunkSource().getGenerator(), lunar.getChunkSource().randomState(),
                biome -> biome.is(LunarGooPockets.MARIA))::holds;
    }

    /**
     * The tallest column of the nearest formation of a kind round a spot, its anchor on maria.
     */
    private static Tallest tallestNear(long seed, BlockPos spot, Formation kind, MariaGround maria) {
        for (int ring = 0; ring <= SEARCH_RINGS; ring++) {
            int reach = ring * MariaFormations.CELL;
            for (Anchor anchor : MariaFormations.anchorsNear(seed, spot.getX() - reach, spot.getZ() - reach,
                    spot.getX() + reach, spot.getZ() + reach)) {
                if (anchor.kind() == kind && maria.holds(anchor.x(), anchor.z())) {
                    Tallest tallest = tallestOf(seed, anchor, maria);
                    if (tallest != null) {
                        return tallest;
                    }
                }
            }
        }
        return null;
    }

    private static Tallest tallestOf(long seed, Anchor anchor, MariaGround maria) {
        int reach = MariaFormations.reach(anchor.kind());
        List<Site> sites = sitesNear(seed, anchor, maria);
        Tallest tallest = null;
        for (int x = anchor.x() - reach; x <= anchor.x() + reach; x++) {
            for (int z = anchor.z() - reach; z <= anchor.z() + reach; z++) {
                int raise = MariaFormations.raiseAt(List.of(anchor), sites, x, z);
                if (raise > 0 && (tallest == null || raise > tallest.raise()) && maria.holds(x, z)) {
                    tallest = new Tallest(anchor, x, z, raise);
                }
            }
        }
        return tallest;
    }

    private static List<Site> sitesNear(long seed, Anchor anchor, MariaGround maria) {
        int reach = MariaFormations.reach(anchor.kind()) + SITE_READ_REACH;
        return MariaSitePlan.sitesIn(seed, anchor.x() - reach, anchor.z() - reach, anchor.x() + reach,
                anchor.z() + reach, maria);
    }

    private static void assertOffTheFootprints(GameTestHelper helper, long seed, Anchor anchor, MariaGround maria) {
        for (Site site : sitesNear(seed, anchor, maria)) {
            int reach = MariaSitePlan.SITE_REACH + MariaFormations.FOOTPRINT_MARGIN;
            for (int x = site.originX() - reach; x <= site.originX() + reach; x++) {
                for (int z = site.originZ() - reach; z <= site.originZ() + reach; z++) {
                    int raise = MariaFormations.raiseAt(List.of(anchor), List.of(site), x, z);
                    boolean onIt = MariaFormations.onAFootprint(List.of(site), x, z);
                    helper.assertTrue(!onIt || raise == 0, String.format(ON_A_FOOTPRINT, anchor.kind().spoken(),
                            anchor, site.kind().spoken(), site.originX(), site.originZ(), raise, x, z));
                }
            }
        }
    }

    private static void assertStandsInTheGround(GameTestHelper helper, ServerLevel lunar, Tallest tallest) {
        lunar.getChunk(tallest.x() >> 4, tallest.z() >> 4);
        int ground = groundTopOf(lunar, tallest.x(), tallest.z());
        BlockPos top = new BlockPos(tallest.x(), ground + tallest.raise() - 1, tallest.z());
        int standing = lunar.getHeight(Heightmap.Types.WORLD_SURFACE, tallest.x(), tallest.z());
        helper.assertTrue(lunar.getBlockState(top).is(Blocks.BASALT) && standing >= ground + tallest.raise(),
                String.format(UNRAISED, tallest.anchor().kind().spoken(), tallest.anchor(), tallest.raise(), ground,
                        top, lunar.getBlockState(top), standing));
    }

    /** The first air over a column's ground as the generator's noise lays it, before any feature. */
    private static int groundTopOf(ServerLevel lunar, int x, int z) {
        return lunar.getChunkSource().getGenerator().getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, lunar,
                lunar.getChunkSource().randomState());
    }
}
