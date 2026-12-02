package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.lunar.EldritchBuildings.Block;
import com.mercuriusxeno.goo.lunar.EldritchBuildings.Part;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.LongStream;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Eldritch buildings climb by alien elevator shafts and lay no ladder: across seeds, no varietal's shaped design lays
 * a ladder, and the hollow spire, the twin towers and the shaft bunker each stand an up shaft, its up elevator on a
 * redstone block under it with open air over it, and a down shaft, its down elevator under a redstone block with open
 * air under it.
 * decision tall-eldritch-buildings-climb-by-elevator-shafts
 */
class EldritchElevatorShaftsTest {

    private static final long[] SEEDS = LongStream.range(0, 24).map(index -> index * 0x9E3779B97F4A7C15L + index)
            .toArray();
    /** The least open air an elevator's shaft runs, room for a rider. */
    private static final int OPEN_SHAFT = 3;

    @Test
    void noBuildingLaysALadder() {
        List<String> laddered = new ArrayList<>();
        for (BuildingVarietal varietal : BuildingVarietal.values()) {
            for (long seed : SEEDS) {
                EldritchBuildings.design(varietal, seed, 1).stream().filter(block -> "LADDER".equals(block.part().name()))
                        .findFirst().ifPresent(block -> laddered.add(varietal + " seed " + seed + " at " + block));
            }
        }

        assertEquals(List.of(), laddered);
    }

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
                assertEquals(Part.REDSTONE_BLOCK, parts.get(moved(up, -1)), building + " up elevator at " + up
                        + " stands on");
                assertTrue(openRun(parts, up, 1) >= OPEN_SHAFT, building + " up shaft over " + up + " runs open "
                        + openRun(parts, up, 1));
            }
            for (List<Integer> down : downs) {
                assertEquals(Part.REDSTONE_BLOCK, parts.get(moved(down, 1)), building + " down elevator at " + down
                        + " hangs under");
                assertTrue(openRun(parts, down, -1) >= OPEN_SHAFT, building + " down shaft under " + down
                        + " runs open " + openRun(parts, down, -1));
            }
        }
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
