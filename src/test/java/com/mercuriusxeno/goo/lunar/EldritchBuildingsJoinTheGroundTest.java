package com.mercuriusxeno.goo.lunar;

import org.junit.jupiter.api.Test;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Every eldritch building's design stands whole: each block that is not air reaches a block resting on the ground
 * through blocks touching face to face, so nothing hangs in the air meeting the rest at an edge or a corner alone. The
 * floating monolith's slab hovers by design and is excepted.
 * decision eldritch-spires-come-as-hollow-thorn-split-and-fallen
 * decision eldritch-cathedrals-come-as-nave-dome-and-twisted
 */
class EldritchBuildingsJoinTheGroundTest {

    /** Course 0 is the ground's top and course 1 rests on it, so a block at either stands on the ground. */
    private static final int RESTING_COURSE = 1;
    private static final long SEEDS = 8;
    private static final int GALLERY_ROW_HUTS = 4;
    private static final int NAVE_SPAN = 24;
    private static final int CATHEDRAL_SPAN = 19;
    private static final int[][] FACES = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};

    private record Cell(int dx, int dy, int dz) {
    }

    private static int span(BuildingVarietal varietal) {
        return switch (varietal) {
            case ROW -> GALLERY_ROW_HUTS;
            case NAVE -> NAVE_SPAN;
            case DOMED, TWISTED -> CATHEDRAL_SPAN;
            default -> 1;
        };
    }

    /** The cells a design leaves standing, a later block over an earlier one at the same cell, as the piece lays them. */
    private static Set<Cell> solidCells(List<EldritchBuildings.Block> blocks) {
        Map<Cell, EldritchBuildings.Part> laid = new HashMap<>();
        blocks.forEach(block -> laid.put(new Cell(block.dx(), block.dy(), block.dz()), block.part()));
        Set<Cell> solid = new HashSet<>();
        laid.forEach((cell, part) -> {
            if (part != EldritchBuildings.Part.AIR) {
                solid.add(cell);
            }
        });
        return solid;
    }

    /** The solid cells reaching no cell on the ground through face-touching solid cells. */
    private static List<Cell> hangingCells(Set<Cell> solid) {
        Set<Cell> joined = new HashSet<>();
        Deque<Cell> reach = new ArrayDeque<>();
        solid.stream().filter(cell -> cell.dy() <= RESTING_COURSE).forEach(cell -> {
            joined.add(cell);
            reach.add(cell);
        });
        while (!reach.isEmpty()) {
            Cell cell = reach.poll();
            for (int[] face : FACES) {
                Cell next = new Cell(cell.dx() + face[0], cell.dy() + face[1], cell.dz() + face[2]);
                if (solid.contains(next) && joined.add(next)) {
                    reach.add(next);
                }
            }
        }
        List<Cell> hanging = new ArrayList<>(solid);
        hanging.removeAll(joined);
        return hanging;
    }

    @Test
    void everyBuildingsBlocksJoinTheGroundFaceToFace() {
        Map<String, Integer> hanging = new TreeMap<>();
        for (BuildingVarietal varietal : BuildingVarietal.values()) {
            if (varietal == BuildingVarietal.FLOATING) {
                continue;
            }
            for (long seed = 0; seed < SEEDS; seed++) {
                int count = hangingCells(solidCells(EldritchBuildings.design(varietal, seed, span(varietal)))).size();
                if (count > 0) {
                    hanging.put(varietal + " seed " + seed, count);
                }
            }
        }
        assertEquals(Map.of(), hanging, "blocks hanging in the air, by building");
    }
}
