package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.lunar.MariaSitePlan.MariaGround;
import com.mercuriusxeno.goo.lunar.MariaSitePlan.Site;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.synth.Noise;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Maria's sites stand 30 to 50 blocks apart, on maria alone: the plan is read for a fixed seed over a 1,024 block area
 * of ground that is maria throughout, where each site's nearest neighbour stands 30 to 50 blocks off, and over a 1,024
 * block area of lunar's biome source across maria's edge, built from the shipped dimension and noises, where no
 * origin falls in another biome. No 1,024 block area of the shipped biome source lies wholly on maria for the seed.
 * decision maria-hold-skylights-impact-sites-ruins-and-basalt-formations
 * decision maria-skylights-come-as-pit-chain-sinkhole-and-lit
 * decision maria-impact-sites-come-as-fresh-buried-shattered-and-crystal
 * decision maria-ruins-come-as-outpost-lone-building-buried-and-road-marker
 */
class MariaSitePlanTest {

    private static final long SEED = 20_261_129L;
    private static final String MARIA = "goo:lunar_maria";
    private static final int AREA = 1024;
    /** A 1,024 block area across maria's edge for the seed, about half of it maria. */
    private static final int ACROSS_THE_EDGE_X = -32_768;
    private static final int ACROSS_THE_EDGE_Z = -30_720;
    private static final int SAMPLE_STEP = 16;
    private static final int PERCENT = 100;
    private static final double NEAREST_LEAST = 30.0;
    private static final double NEAREST_MOST = 50.0;
    private static final MariaGround MARIA_THROUGHOUT = (x, z) -> true;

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

    private static final MariaGround ON_MARIA = (x, z) -> MARIA.equals(surfaceBiome(x, z));

    private static List<Site> sitesFrom(int minX, int minZ, MariaGround ground) {
        return MariaSitePlan.sitesIn(SEED, minX, minZ, minX + AREA - 1, minZ + AREA - 1, ground);
    }

    private static int mariaShare(int minX, int minZ) {
        int mariaColumns = 0;
        int columns = 0;
        for (int x = minX; x < minX + AREA; x += SAMPLE_STEP) {
            for (int z = minZ; z < minZ + AREA; z += SAMPLE_STEP) {
                columns++;
                mariaColumns += ON_MARIA.holds(x, z) ? 1 : 0;
            }
        }
        return mariaColumns * PERCENT / columns;
    }

    @Test
    void eachSiteStandsThirtyToFiftyBlocksFromItsNearestNeighbour() {
        List<Site> sites = sitesFrom(0, 0, MARIA_THROUGHOUT);
        assertTrue(sites.size() > 1, "the area should hold sites, holds " + sites.size());
        for (Site site : sites) {
            double nearest = sites.stream().filter(other -> other != site)
                    .mapToDouble(other -> Math.hypot(other.originX() - site.originX(),
                            other.originZ() - site.originZ())).min().orElse(Double.MAX_VALUE);
            assertTrue(nearest >= NEAREST_LEAST && nearest <= NEAREST_MOST, "the " + site.kind() + " at "
                    + site.originX() + ", " + site.originZ() + " stands " + nearest
                    + " blocks from its nearest neighbour");
        }
    }

    @Test
    void sitesDrawEveryMariaSite() {
        Set<MariaSite> drawn = EnumSet.noneOf(MariaSite.class);
        sitesFrom(0, 0, MARIA_THROUGHOUT).forEach(site -> drawn.add(site.kind()));
        assertEquals(EnumSet.allOf(MariaSite.class), drawn, "the area's sites should draw every maria site");
    }

    @Test
    void ruinsStandAmongTheOrigins() {
        long ruins = sitesFrom(0, 0, MARIA_THROUGHOUT).stream()
                .filter(site -> site.kind().family() == MariaSite.Family.RUIN).count();
        assertTrue(ruins > 0, "the area's sites should hold ruins, hold " + ruins);
    }

    @Test
    void impactSitesStandAmongTheOrigins() {
        long impacts = sitesFrom(0, 0, MARIA_THROUGHOUT).stream()
                .filter(site -> site.kind().family() == MariaSite.Family.IMPACT).count();
        assertTrue(impacts > 0, "the area's sites should hold impact sites, hold " + impacts);
    }

    @Test
    void noSiteStandsOffMaria() {
        int share = mariaShare(ACROSS_THE_EDGE_X, ACROSS_THE_EDGE_Z);
        assertTrue(share > 0 && share < PERCENT, "the area should lie across maria's edge, lies " + share
                + " percent on it");
        List<Site> sites = sitesFrom(ACROSS_THE_EDGE_X, ACROSS_THE_EDGE_Z, ON_MARIA);
        assertTrue(sites.size() > 1, "the area should hold sites, holds " + sites.size());
        for (Site site : sites) {
            String biome = surfaceBiome(site.originX(), site.originZ());
            assertTrue(MARIA.equals(biome), "the " + site.kind() + " at " + site.originX() + ", "
                    + site.originZ() + " stands in " + biome);
        }
    }
}
