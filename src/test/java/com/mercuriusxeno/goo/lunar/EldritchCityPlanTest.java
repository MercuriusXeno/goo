package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.lunar.EldritchCityPlan.Building;
import com.mercuriusxeno.goo.lunar.EldritchCityPlan.EldritchGround;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.synth.Noise;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Eldritch ground's buildings stand 15 to 20 blocks apart, on eldritch ground alone: the city's plan is read for a
 * fixed seed over 1,024 block areas of lunar's biome source, built from the shipped dimension and noises. Over an area
 * lying wholly on eldritch ground, each building's origin has its nearest neighbour 15 to 20 blocks off; over an area
 * across eldritch ground's edge, no origin falls in another biome.
 * decision eldritch-ground-is-a-massive-field-of-alien-buildings
 */
class EldritchCityPlanTest {

    private static final long SEED = 20_261_129L;
    private static final String ELDRITCH = "goo:lunar_eldritch_ground";
    private static final int AREA = 1024;
    /** A 1,024 block area wholly on eldritch ground for the seed, every 16th column read. */
    private static final int WHOLLY_ELDRITCH_X = -15_872;
    private static final int WHOLLY_ELDRITCH_Z = -8704;
    /** A 1,024 block area across eldritch ground's edge for the seed, about three fifths of it eldritch. */
    private static final int ACROSS_THE_EDGE_X = -16_384;
    private static final int ACROSS_THE_EDGE_Z = -8192;
    private static final int SAMPLE_STEP = 16;
    private static final double NEAREST_LEAST = 15.0;
    private static final double NEAREST_MOST = 20.0;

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

    private static final EldritchGround ON_ELDRITCH_GROUND = (x, z) -> ELDRITCH.equals(surfaceBiome(x, z));

    private static List<Building> buildingsFrom(int minX, int minZ) {
        return EldritchCityPlan.buildingsIn(SEED, minX, minZ, minX + AREA - 1, minZ + AREA - 1, ON_ELDRITCH_GROUND);
    }

    private static int eldritchShare(int minX, int minZ) {
        int eldritchColumns = 0;
        int columns = 0;
        for (int x = minX; x < minX + AREA; x += SAMPLE_STEP) {
            for (int z = minZ; z < minZ + AREA; z += SAMPLE_STEP) {
                columns++;
                eldritchColumns += ON_ELDRITCH_GROUND.holds(x, z) ? 1 : 0;
            }
        }
        return eldritchColumns * 100 / columns;
    }

    @Test
    void eachBuildingStandsFifteenToTwentyBlocksFromItsNearestNeighbour() {
        assertTrue(eldritchShare(WHOLLY_ELDRITCH_X, WHOLLY_ELDRITCH_Z) == 100,
                "the area should lie wholly on eldritch ground");
        List<Building> buildings = buildingsFrom(WHOLLY_ELDRITCH_X, WHOLLY_ELDRITCH_Z);
        assertTrue(buildings.size() > 1, "the area should hold buildings, holds " + buildings.size());
        for (Building building : buildings) {
            double nearest = buildings.stream().filter(other -> other != building)
                    .mapToDouble(other -> Math.hypot(other.originX() - building.originX(),
                            other.originZ() - building.originZ())).min().orElse(Double.MAX_VALUE);
            assertTrue(nearest >= NEAREST_LEAST && nearest <= NEAREST_MOST, "the " + building.varietal()
                    + " at " + building.originX() + ", " + building.originZ() + " stands " + nearest
                    + " blocks from its nearest neighbour");
        }
    }

    @Test
    void monolithsStandAmongTheBuildings() {
        long monoliths = buildingsFrom(WHOLLY_ELDRITCH_X, WHOLLY_ELDRITCH_Z).stream()
                .filter(building -> building.varietal().family() == BuildingVarietal.Family.MONOLITH).count();
        assertTrue(monoliths > 0, "the area's buildings should hold monoliths, hold " + monoliths);
    }

    @Test
    void nestsStandAmongTheBuildings() {
        long nests = buildingsFrom(WHOLLY_ELDRITCH_X, WHOLLY_ELDRITCH_Z).stream()
                .filter(building -> building.varietal().family() == BuildingVarietal.Family.NEST).count();
        assertTrue(nests > 0, "the area's buildings should hold nests, hold " + nests);
    }

    @Test
    void noBuildingStandsOffEldritchGround() {
        int share = eldritchShare(ACROSS_THE_EDGE_X, ACROSS_THE_EDGE_Z);
        assertTrue(share > 0 && share < 100, "the area should lie across eldritch ground's edge, lies "
                + share + " percent on it");
        List<Building> buildings = buildingsFrom(ACROSS_THE_EDGE_X, ACROSS_THE_EDGE_Z);
        assertTrue(buildings.size() > 1, "the area should hold buildings, holds " + buildings.size());
        for (Building building : buildings) {
            String biome = surfaceBiome(building.originX(), building.originZ());
            assertTrue(ELDRITCH.equals(biome), "the " + building.varietal() + " at " + building.originX() + ", "
                    + building.originZ() + " stands in " + biome);
        }
    }
}
