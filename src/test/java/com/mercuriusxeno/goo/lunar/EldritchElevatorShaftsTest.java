package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.block.alientech.ElevatorColumn;
import com.mercuriusxeno.goo.lunar.EldritchBuildings.Block;
import com.mercuriusxeno.goo.lunar.EldritchBuildings.Part;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.LongStream;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Eldritch buildings climb by alien elevator shafts: across seeds, the hollow spire, the twin towers and the shaft
 * bunker each stand an up shaft, its up elevator with open air over it, and a down shaft, its down elevator with open
 * air under it; and the rise from each up elevator's top face to feet on the floor its rider steps off onto is a
 * multiple of 4 that its elevator's reach meets, every hollow spire height included.
 * decision tall-eldritch-buildings-climb-by-elevator-shafts
 * decision building-shaft-heights-are-increments-of-four
 */
class EldritchElevatorShaftsTest {

    private static final long[] SEEDS = LongStream.range(0, 24).map(index -> index * 0x9E3779B97F4A7C15L + index)
            .toArray();
    /** Enough seeds that every height a hollow spire can roll comes up. */
    private static final long HOLLOW_SEEDS = 400;
    /** The least open air an elevator's shaft runs, room for a rider. */
    private static final int OPEN_SHAFT = 3;
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    @ParameterizedTest
    @EnumSource(value = BuildingVarietal.class, names = {"HOLLOW", "TWIN", "SHAFT"})
    void tallBuildingStandsAnUpShaftAndADownShaft(BuildingVarietal varietal) {
        for (long seed : SEEDS) {
            Map<List<Integer>, Part> parts = partsOf(EldritchBuildings.design(varietal, seed, 1));
            List<List<Integer>> ups = spotsOf(parts, Part.ELEVATOR_UP);
            List<List<Integer>> downs = spotsOf(parts, Part.ELEVATOR_DOWN);
            String building = varietal + " seed " + seed;

            assertTrue(!ups.isEmpty() && !downs.isEmpty(), building + " stands up elevators " + ups + " and down "
                    + downs);
            for (List<Integer> up : ups) {
                assertTrue(openRun(parts, up, 1) >= OPEN_SHAFT, building + " up shaft over " + up + " runs open "
                        + openRun(parts, up, 1));
            }
            for (List<Integer> down : downs) {
                assertTrue(openRun(parts, down, -1) >= OPEN_SHAFT, building + " down shaft under " + down
                        + " runs open " + openRun(parts, down, -1));
            }
        }
    }

    @ParameterizedTest
    @EnumSource(value = BuildingVarietal.class, names = {"HOLLOW", "TWIN", "SHAFT"})
    void everyUpElevatorsReachIsItsRiseToTheFloorItStepsOffOntoInFours(BuildingVarietal varietal) {
        for (long seed : SEEDS) {
            assertRisesInFours(varietal, seed);
        }
    }

    @Test
    void everyHollowSpireHeightRisesInFours() {
        Set<Integer> heights = new TreeSet<>();
        for (long seed = 0; seed < HOLLOW_SEEDS; seed++) {
            heights.add(EldritchSpires.hollowHeight(seed));
            assertRisesInFours(BuildingVarietal.HOLLOW, seed);
        }
        assertTrue(heights.size() > 1, "the seeds should roll more than one hollow spire height, rolled " + heights);
    }

    private static void assertRisesInFours(BuildingVarietal varietal, long seed) {
        List<Block> design = EldritchBuildings.design(varietal, seed, 1);
        Map<List<Integer>, Part> parts = partsOf(design);
        for (Block up : design.stream().filter(block -> block.part() == Part.ELEVATOR_UP).toList()) {
            String building = varietal + " seed " + seed + " up elevator at " + List.of(up.dx(), up.dy(), up.dz());
            int stepOff = stepOff(parts, up);
            assertTrue(stepOff > up.dy(), building + " should lift its rider to a floor it steps off onto");
            int rise = stepOff - (up.dy() + 1);
            assertEquals(0, rise % ElevatorColumn.BLOCKS_PER_LEVEL, building + " rises " + rise);
            assertEquals(rise, ElevatorColumn.reachOf(up.wiring().signal()), building + " holds level "
                    + up.wiring().signal() + " for a rise of " + rise);
        }
    }

    /**
     * The course a rider's feet stand on when stepping off an up shaft: the highest course in the open air over the
     * elevator beside which a floor stands with two courses of open air over it.
     */
    private static int stepOff(Map<List<Integer>, Part> parts, Block up) {
        int top = up.dy() + 1;
        while (parts.get(List.of(up.dx(), top + 1, up.dz())) == Part.AIR) {
            top++;
        }
        for (int course = top; course > up.dy(); course--) {
            for (int[] side : SIDES) {
                int x = up.dx() + side[0];
                int z = up.dz() + side[1];
                Part under = parts.get(List.of(x, course - 1, z));
                Part above = parts.get(List.of(x, course + 1, z));
                boolean floor = under != null && under != Part.AIR;
                if (floor && parts.get(List.of(x, course, z)) == Part.AIR && (above == null || above == Part.AIR)) {
                    return course;
                }
            }
        }
        return up.dy();
    }

    private static Map<List<Integer>, Part> partsOf(List<Block> design) {
        Map<List<Integer>, Part> parts = new HashMap<>();
        design.forEach(block -> parts.put(List.of(block.dx(), block.dy(), block.dz()), block.part()));
        return parts;
    }

    private static List<List<Integer>> spotsOf(Map<List<Integer>, Part> parts, Part part) {
        return parts.entrySet().stream().filter(entry -> entry.getValue() == part).map(Map.Entry::getKey).toList();
    }

    private static List<Integer> moved(List<Integer> spot, int up) {
        return List.of(spot.get(0), spot.get(1) + up, spot.get(2));
    }

    /** How many cells of open air run from beside a spot, up or down, before anything else. */
    private static int openRun(Map<List<Integer>, Part> parts, List<Integer> spot, int step) {
        int run = 0;
        for (List<Integer> at = moved(spot, step); parts.get(at) == Part.AIR; at = moved(at, step)) {
            run++;
        }
        return run;
    }
}
