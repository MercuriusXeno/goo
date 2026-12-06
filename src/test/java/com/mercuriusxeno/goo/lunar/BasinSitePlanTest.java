package com.mercuriusxeno.goo.lunar;

import com.google.gson.JsonElement;
import com.mercuriusxeno.goo.lunar.BasinSitePlan.BasinGround;
import com.mercuriusxeno.goo.lunar.BasinSitePlan.Site;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.synth.Noise;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The shadowed basins' sites stand 30 to 50 blocks apart, in the basins alone: the site plan is read for a fixed seed
 * over 256 block areas of lunar's biome source, built from the shipped dimension and noises. Over an area lying wholly
 * in the basins, each site's nearest neighbour stands 30 to 50 blocks off; over an area across the basins' edge, no
 * site falls in another biome; every ice cavern varietal, crashed craft and eldritch nests stand among the sites, the
 * escape pod the craft's heaviest weight; and the sites' structure names the basins alone as its biomes.
 * decision shadowed-basins-hold-void-ruins-ice-caverns-crashed-craft-and-nests
 * decision basin-craft-come-as-nose-down-skid-broken-and-pod
 * decision eldritch-nests-come-as-burrow-building-hive-and-pit
 */
class BasinSitePlanTest {

    private static final long SEED = 20_261_204L;
    private static final String BASINS = "goo:lunar_shadowed_basins";
    private static final int AREA = 256;
    /** A 256 block area wholly in the basins for the seed, every 16th column read. */
    private static final int WHOLLY_BASINS_X = -15_360;
    private static final int WHOLLY_BASINS_Z = -10_752;
    /** A 256 block area across the basins' edge for the seed, about half of it basins. */
    private static final int ACROSS_THE_EDGE_X = -16_384;
    private static final int ACROSS_THE_EDGE_Z = -11_520;
    private static final int SAMPLE_STEP = 16;
    private static final double NEAREST_LEAST = 30.0;
    private static final double NEAREST_MOST = 50.0;
    private static final String DATA = "/data/goo/";
    private static final String GOO_TAG = "#goo:";

    private static Climate.ParameterList<String> biomes;
    private static Noise eldritch;
    private static Noise maria;
    private static Noise basins;

    @BeforeAll
    static void readTheBiomeSource() throws IOException {
        biomes = LunarBiomeSourceFixture.biomeSource();
        eldritch = LunarBiomeSourceFixture.lunarNoise("lunar_eldritch_ground", SEED);
        maria = LunarBiomeSourceFixture.lunarNoise("lunar_maria", SEED);
        basins = LunarBiomeSourceFixture.lunarNoise("lunar_basins", SEED);
    }

    /** The surface biome at a column, read as the noise router feeds the climate. */
    private static String surfaceBiome(int x, int z) {
        return biomes.findValue(Climate.target(eldritch.get(x, 0.0, z), 0.0F, maria.get(x, 0.0, z),
                basins.get(x, 0.0, z), 0.0F, 0.0F));
    }

    private static final BasinGround IN_THE_BASINS = (x, z) -> BASINS.equals(surfaceBiome(x, z));

    private static List<Site> sitesFrom(int minX, int minZ) {
        return BasinSitePlan.sitesIn(SEED, minX, minZ, minX + AREA - 1, minZ + AREA - 1, IN_THE_BASINS);
    }

    private static int basinsShare(int minX, int minZ) {
        int basinColumns = 0;
        int columns = 0;
        for (int x = minX; x < minX + AREA; x += SAMPLE_STEP) {
            for (int z = minZ; z < minZ + AREA; z += SAMPLE_STEP) {
                columns++;
                basinColumns += IN_THE_BASINS.holds(x, z) ? 1 : 0;
            }
        }
        return basinColumns * 100 / columns;
    }

    @Test
    void eachSiteStandsThirtyToFiftyBlocksFromItsNearestNeighbour() {
        assertEquals(100, basinsShare(WHOLLY_BASINS_X, WHOLLY_BASINS_Z), "the area should lie wholly in the basins");
        List<Site> sites = sitesFrom(WHOLLY_BASINS_X, WHOLLY_BASINS_Z);
        assertTrue(sites.size() > 1, "the area should hold sites, holds " + sites.size());
        for (Site site : sites) {
            double nearest = sites.stream().filter(other -> other != site)
                    .mapToDouble(other -> Math.hypot(other.x() - site.x(), other.z() - site.z())).min()
                    .orElse(Double.MAX_VALUE);
            assertTrue(nearest >= NEAREST_LEAST && nearest <= NEAREST_MOST, "the " + site.feature() + " at "
                    + site.x() + ", " + site.z() + " stands " + nearest + " blocks from its nearest neighbour");
        }
    }

    @Test
    void everyIceCavernVarietalStandsAmongTheSites() {
        List<BasinSitePlan.Feature> held = sitesFrom(WHOLLY_BASINS_X, WHOLLY_BASINS_Z).stream().map(Site::feature)
                .distinct().toList();
        for (IceCaverns.Varietal varietal : IceCaverns.Varietal.values()) {
            assertTrue(held.contains(varietal), "the area's sites should hold a " + varietal.spoken());
        }
    }

    @Test
    void crashedCraftStandAmongTheSites() {
        long craft = sitesFrom(WHOLLY_BASINS_X, WHOLLY_BASINS_Z).stream()
                .filter(site -> site.feature() instanceof CrashedCraft.Varietal).count();
        assertTrue(craft > 0, "the area's sites should hold crashed craft, hold " + craft);
    }

    @Test
    void eldritchNestsStandAmongTheSites() {
        long nests = sitesFrom(WHOLLY_BASINS_X, WHOLLY_BASINS_Z).stream()
                .filter(site -> site.feature() instanceof BasinNests.Varietal).count();
        assertTrue(nests > 0, "the area's sites should hold eldritch nests, hold " + nests);
    }

    @Test
    void theEscapePodIsTheCraftsHeaviestWeight() {
        for (CrashedCraft.Varietal craft : CrashedCraft.Varietal.values()) {
            assertTrue(craft == CrashedCraft.Varietal.POD || craft.weight() < CrashedCraft.Varietal.POD.weight(),
                    "the escape pod should outweigh the " + craft.spoken() + ", weighs "
                            + CrashedCraft.Varietal.POD.weight() + " to its " + craft.weight());
        }
    }

    @Test
    void noSiteStandsOutsideTheBasins() {
        int share = basinsShare(ACROSS_THE_EDGE_X, ACROSS_THE_EDGE_Z);
        assertTrue(share > 0 && share < 100, "the area should lie across the basins' edge, lies " + share
                + " percent in them");
        List<Site> sites = sitesFrom(ACROSS_THE_EDGE_X, ACROSS_THE_EDGE_Z);
        assertTrue(sites.size() > 1, "the area should hold sites, holds " + sites.size());
        for (Site site : sites) {
            String biome = surfaceBiome(site.x(), site.z());
            assertEquals(BASINS, biome, "the " + site.feature() + " at " + site.x() + ", " + site.z() + " stands in "
                    + biome);
        }
    }

    @Test
    void theSitesStructureStandsInTheBasinsAlone() throws IOException {
        String tag = LunarBiomeSourceFixture.resourceJson(DATA + "worldgen/structure/basin_sites.json").get("biomes")
                .getAsString();
        assertTrue(tag.startsWith(GOO_TAG), "goo:basin_sites should name its biomes by a goo tag, names " + tag);
        List<String> homes = new ArrayList<>();
        for (JsonElement biome : LunarBiomeSourceFixture.resourceJson(DATA + "tags/worldgen/biome/"
                + tag.substring(GOO_TAG.length()) + ".json").getAsJsonArray("values")) {
            homes.add(biome.getAsString());
        }
        assertEquals(List.of(BASINS), homes, "goo:basin_sites should stand in the shadowed basins alone");
    }
}
