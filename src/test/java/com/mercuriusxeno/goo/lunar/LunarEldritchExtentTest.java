package com.mercuriusxeno.goo.lunar;

import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.synth.Noise;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A patch of eldritch ground runs well over a thousand blocks across, longer than a patch of any other lunar surface
 * biome: the biome source, built from the shipped dimension and noises for a fixed seed, is sampled along lines across
 * a 32,768 block area, and each surface biome's mean run along them is measured. A run cut off by a line's end is left
 * out, so the area's edge shortens no run.
 * decision eldritch-ground-is-a-massive-field-of-alien-buildings
 */
class LunarEldritchExtentTest {

    private static final long SEED = 20_261_129L;
    private static final String ELDRITCH = "goo:lunar_eldritch_ground";
    /** The area's side, its lines spread evenly across it each way, a sample every step along each. */
    private static final int AREA = 32_768;
    private static final int LINES_EACH_WAY = 8;
    private static final int STEP = 8;
    private static final double LEAST_ELDRITCH_RUN = 1_000.0;

    private static Map<String, Double> meanRuns;

    @BeforeAll
    static void measureTheRuns() throws IOException {
        Climate.ParameterList<String> biomes = LunarBiomeSourceFixture.biomeSource();
        Noise eldritch = LunarBiomeSourceFixture.lunarNoise("lunar_eldritch_ground", SEED);
        Noise maria = LunarBiomeSourceFixture.lunarNoise("lunar_maria", SEED);
        Noise basins = LunarBiomeSourceFixture.lunarNoise("lunar_basins", SEED);
        RunTally tally = new RunTally();
        int half = AREA / 2;
        int spacing = AREA / LINES_EACH_WAY;
        for (int line = -half + spacing / 2; line < half; line += spacing) {
            tally.startLine();
            for (int along = -half; along < half; along += STEP) {
                tally.step(true, surfaceBiome(biomes, eldritch, maria, basins, along, line));
                tally.step(false, surfaceBiome(biomes, eldritch, maria, basins, line, along));
            }
        }
        meanRuns = tally.meanRuns();
    }

    /** The surface biome at a column, read as the noise router feeds the climate: depth reads zero over the warrens. */
    private static String surfaceBiome(Climate.ParameterList<String> biomes, Noise eldritch, Noise maria, Noise basins,
            int x, int z) {
        return biomes.findValue(Climate.target(eldritch.get(x, 0.0, z), 0.0F, maria.get(x, 0.0, z),
                basins.get(x, 0.0, z), 0.0F, 0.0F));
    }

    @Test
    void aPatchOfEldritchGroundRunsOverAThousandBlocks() {
        double run = meanRuns.getOrDefault(ELDRITCH, 0.0);
        assertTrue(run > LEAST_ELDRITCH_RUN, "eldritch ground's mean run should exceed " + LEAST_ELDRITCH_RUN
                + " blocks, runs " + run + "; every mean run " + meanRuns);
    }

    @ParameterizedTest
    @ValueSource(strings = {"goo:lunar_maria", "goo:lunar_highlands", "goo:lunar_shadowed_basins"})
    void aPatchOfEldritchGroundRunsLongerThanAnotherSurfaceBiomes(String other) {
        double run = meanRuns.getOrDefault(ELDRITCH, 0.0);
        double otherRun = meanRuns.getOrDefault(other, 0.0);
        assertTrue(run > otherRun, "eldritch ground's mean run " + run + " should exceed " + other + "'s "
                + otherRun + "; every mean run " + meanRuns);
    }

    /** The runs each biome makes along two lines walked at once, closed where the biome changes. */
    private static final class RunTally {
        private final Map<String, double[]> totals = new HashMap<>();
        private final String[] current = new String[2];
        private final int[] length = new int[2];
        private final boolean[] cutByLineStart = new boolean[2];

        void startLine() {
            for (int lane = 0; lane < 2; lane++) {
                current[lane] = null;
                length[lane] = 0;
                cutByLineStart[lane] = true;
            }
        }

        void step(boolean westToEast, String biome) {
            int lane = westToEast ? 0 : 1;
            if (!biome.equals(current[lane])) {
                if (current[lane] != null && !cutByLineStart[lane]) {
                    double[] total = totals.computeIfAbsent(current[lane], key -> new double[2]);
                    total[0] += (double) length[lane] * STEP;
                    total[1]++;
                }
                cutByLineStart[lane] = current[lane] == null;
                current[lane] = biome;
                length[lane] = 0;
            }
            length[lane]++;
        }

        Map<String, Double> meanRuns() {
            Map<String, Double> means = new HashMap<>();
            totals.forEach((biome, total) -> means.put(biome, total[0] / total[1]));
            return means;
        }
    }
}
