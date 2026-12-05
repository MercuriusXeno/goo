package com.mercuriusxeno.goo.lunar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mercuriusxeno.goo.lunar.EldritchBuildings.AlienBlock;
import com.mercuriusxeno.goo.lunar.EldritchBuildings.Part;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Every eldritch cathedral stands as a gothic cathedral, read from its design for seeds 0 to 7 at each span a grand
 * building's lots let it reach: a cross plan with transepts reaching past the nave and an apse narrowing to its far end,
 * spires topping out over the hollow spire's tallest, flying buttresses, a pointed vault narrowing to a one-block ridge,
 * and a front of a rose window over a deep, stepped doorway. The nave stays a ruin, its roof half caved in and its loot
 * and tech in its apse.
 * decision eldritch-cathedrals-are-grand-gothic-cathedrals
 * decision eldritch-cathedrals-come-as-nave-dome-and-twisted
 */
class EldritchCathedralsAreGothicTest {

    private static final long SEEDS = 8;
    private static final int[] SPANS = {19, 24, 30};
    /** A cathedral's spires top out 50 to 64 blocks over the ground. */
    private static final int LOWEST_SPIRE = 50;
    private static final int HIGHEST_SPIRE = 64;
    /** The apse narrows block by block over its last three blocks. */
    private static final int APSE_STEPS = 3;
    /** A flying buttress's arm joins its wall at least six courses up. */
    private static final int LOWEST_ARM = 6;
    private static final int FEWEST_BUTTRESSES = 4;
    /** A doorway runs at least three blocks deep and is at least a block wider outside than inside. */
    private static final int SHALLOWEST_DOORWAY = 3;
    /** The rose window: seven blocks across, at least two courses over the doorway's head, in the front's last rows. */
    private static final int WINDOW_REACH = 3;
    private static final double WINDOW_RADIUS_SQUARED = 12.25;
    private static final int OVER_THE_DOOR = 2;
    private static final int FRONT_ROWS = 4;
    private static final int SPOKE_REACH = 2;
    /** The parts a worked rim or spoke is cut as: a pillar, a lintel, a tile, a facing or a capstone. */
    private static final Set<AlienBlock> WORKED = Set.of(AlienBlock.PILLAR, AlienBlock.TILE, AlienBlock.FACING);
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    private static final int THIRDS = 3;

    /**
     * What a cathedral varietal's gothic checks read.
     *
     * @param varietal      the cathedral
     * @param transeptReach the least its transepts reach past the nave on each side
     * @param wallTop       the course its long walls top out at, where its vault springs
     */
    record Gothic(BuildingVarietal varietal, int transeptReach, int wallTop) {
        @Override
        public String toString() {
            return varietal.name();
        }
    }

    static Stream<Gothic> gothics() {
        return Stream.of(new Gothic(BuildingVarietal.NAVE, 4, EldritchCathedrals.NAVE_WALL_TOP),
                new Gothic(BuildingVarietal.DOMED, 4, EldritchCathedrals.NAVE_WALL_TOP),
                new Gothic(BuildingVarietal.TWISTED, 2, EldritchCathedrals.NAVE_WALL_TOP));
    }

    static Stream<BuildingVarietal> ruins() {
        return Stream.of(BuildingVarietal.NAVE);
    }

    private record Cell(int dx, int dy, int dz) {
    }

    /** One cathedral's design as it is laid, a later block at a cell standing over an earlier one. */
    private record Laid(String name, Map<Cell, Part> parts, int front) {

        Part at(int dx, int dy, int dz) {
            return parts.get(new Cell(dx, dy, dz));
        }

        boolean solid(int dx, int dy, int dz) {
            Part part = at(dx, dy, dz);
            return part != null && part != Part.AIR;
        }

        Stream<Cell> solidCells() {
            return parts.entrySet().stream().filter(entry -> entry.getValue() != Part.AIR).map(Map.Entry::getKey);
        }
    }

    private static List<Laid> laid(BuildingVarietal varietal) {
        List<Laid> laid = new ArrayList<>();
        for (long seed = 0; seed < SEEDS; seed++) {
            for (int span : SPANS) {
                Map<Cell, Part> parts = new HashMap<>();
                EldritchBuildings.design(varietal, seed, span)
                        .forEach(block -> parts.put(new Cell(block.dx(), block.dy(), block.dz()), block.part()));
                laid.add(new Laid(varietal + " seed " + seed + " span " + span, parts,
                        EldritchBuildings.doorFront(varietal, seed)));
            }
        }
        return laid;
    }

    /** The west and east ends of the ground course's solid cells, by row from north to south. */
    private static TreeMap<Integer, int[]> groundRows(Laid laid) {
        TreeMap<Integer, int[]> rows = new TreeMap<>();
        laid.solidCells().filter(cell -> cell.dy() == 0).forEach(cell -> rows.merge(cell.dz(),
                new int[] {cell.dx(), cell.dx()}, (one, other) -> new int[] {Math.min(one[0], other[0]),
                        Math.max(one[1], other[1])}));
        return rows;
    }

    private static int width(int[] row) {
        return row[1] - row[0] + 1;
    }

    /**
     * A cathedral's cross plan as its ground course reads: the transepts' west and east ends, from its widest rows, and
     * the nave's ground rows south of them.
     */
    private record Cross(int transeptWest, int transeptEast, Map<Integer, int[]> nave) {

        int naveWest() {
            return nave.values().stream().mapToInt(row -> row[0]).min().orElseThrow();
        }

        int naveEast() {
            return nave.values().stream().mapToInt(row -> row[1]).max().orElseThrow();
        }
    }

    private static Cross cross(Laid laid) {
        TreeMap<Integer, int[]> rows = groundRows(laid);
        int widest = rows.values().stream().mapToInt(EldritchCathedralsAreGothicTest::width).max().orElse(0);
        List<Integer> transept = rows.entrySet().stream().filter(row -> width(row.getValue()) == widest)
                .map(Map.Entry::getKey).toList();
        int transeptWest = transept.stream().mapToInt(z -> rows.get(z)[0]).min().orElseThrow();
        int transeptEast = transept.stream().mapToInt(z -> rows.get(z)[1]).max().orElseThrow();
        return new Cross(transeptWest, transeptEast, rows.tailMap(transept.get(transept.size() - 1), false));
    }

    @Nested
    class CrossPlan {

        @ParameterizedTest
        @MethodSource("com.mercuriusxeno.goo.lunar.EldritchCathedralsAreGothicTest#gothics")
        void transeptsReachPastTheNaveOnBothSides(Gothic gothic) {
            for (Laid laid : laid(gothic.varietal())) {
                Cross cross = cross(laid);
                assertFalse(cross.nave().isEmpty(), laid.name() + " stands no nave south of its transepts");
                assertTrue(cross.transeptWest() <= cross.naveWest() - gothic.transeptReach()
                        && cross.transeptEast() >= cross.naveEast() + gothic.transeptReach(), laid.name()
                        + " transepts reach " + cross.transeptWest() + " to " + cross.transeptEast() + " past a nave of "
                        + cross.naveWest() + " to " + cross.naveEast());
            }
        }

        @ParameterizedTest
        @MethodSource("com.mercuriusxeno.goo.lunar.EldritchCathedralsAreGothicTest#gothics")
        void apseNarrowsBlockByBlockOverItsLastThreeBlocks(Gothic gothic) {
            for (Laid laid : laid(gothic.varietal())) {
                TreeMap<Integer, int[]> rows = groundRows(laid);
                int far = rows.firstKey();
                for (int step = 0; step < APSE_STEPS; step++) {
                    int[] end = rows.get(far + step);
                    int[] next = rows.get(far + step + 1);
                    assertTrue(end != null && next != null && width(end) < width(next), laid.name()
                            + " apse should narrow toward its end at row " + (far + step));
                }
            }
        }

        @ParameterizedTest
        @MethodSource("com.mercuriusxeno.goo.lunar.EldritchCathedralsAreGothicTest#gothics")
        void spiresTopOutOverTheHollowSpire(Gothic gothic) {
            for (Laid laid : laid(gothic.varietal())) {
                int top = laid.solidCells().mapToInt(Cell::dy).max().orElse(0);
                assertTrue(top >= LOWEST_SPIRE && top <= HIGHEST_SPIRE && top > EldritchSpires.TALLEST_HOLLOW,
                        laid.name() + " tops out at " + top);
            }
        }
    }

    @Nested
    class ButtressesAndVault {

        @ParameterizedTest
        @MethodSource("com.mercuriusxeno.goo.lunar.EldritchCathedralsAreGothicTest#gothics")
        void longWallsCarryFlyingButtresses(Gothic gothic) {
            for (Laid laid : laid(gothic.varietal())) {
                List<String> buttresses = new ArrayList<>();
                laid.solidCells().filter(cell -> cell.dy() >= LOWEST_ARM)
                        .forEach(cell -> buttressFrom(laid, cell).ifPresent(buttresses::add));
                assertTrue(buttresses.stream().distinct().count() >= FEWEST_BUTTRESSES, laid.name()
                        + " stands flying buttresses " + buttresses);
            }
        }

        /** An arm cell: solid, with open air under it down through the ground course, outside the building's floor. */
        private static boolean isArm(Laid laid, int dx, int dy, int dz) {
            if (!laid.solid(dx, dy, dz)) {
                return false;
            }
            for (int under = 0; under < dy; under++) {
                if (laid.solid(dx, under, dz)) {
                    return false;
                }
            }
            return true;
        }

        /** A column solid from the ground course up to a course. */
        private static boolean standsFromTheGround(Laid laid, int dx, int top, int dz) {
            for (int dy = 0; dy <= top; dy++) {
                if (!laid.solid(dx, dy, dz)) {
                    return false;
                }
            }
            return true;
        }

        /**
         * The buttress whose arm starts east of a column, if any: a run of arm cells along x over open air, a column
         * standing from the ground at each end.
         */
        private static Optional<String> buttressFrom(Laid laid, Cell support) {
            int dy = support.dy();
            int dz = support.dz();
            if (!standsFromTheGround(laid, support.dx(), dy, dz)) {
                return Optional.empty();
            }
            int east = support.dx() + 1;
            while (isArm(laid, east, dy, dz)) {
                east++;
            }
            boolean arm = east > support.dx() + 1;
            if (arm && standsFromTheGround(laid, east, dy, dz)) {
                return Optional.of(dz + ":" + Math.min(support.dx(), east));
            }
            return Optional.empty();
        }

        @ParameterizedTest
        @MethodSource("com.mercuriusxeno.goo.lunar.EldritchCathedralsAreGothicTest#gothics")
        void vaultNarrowsCourseByCourseToAOneBlockRidge(Gothic gothic) {
            for (Laid laid : laid(gothic.varietal())) {
                List<Integer> ribs = laid.parts().entrySet().stream()
                        .filter(entry -> entry.getValue() == Part.PILLAR && entry.getKey().dy() > gothic.wallTop())
                        .map(entry -> entry.getKey().dz()).distinct()
                        .filter(dz -> isRibRow(laid, dz, gothic.wallTop())).sorted().toList();
                assertFalse(ribs.isEmpty(), laid.name() + " stands no rib over its walls");
                for (int rib : ribs) {
                    assertPointed(laid, rib, gothic.wallTop());
                }
            }
        }

        /**
         * Whether a row's cross-section holds a rib: the highest cell over its walls is a pillar, the rib's ridge, where
         * a pillar holding up something over it, a dome or a roof, tops out under that.
         */
        private static boolean isRibRow(Laid laid, int dz, int wallTop) {
            return laid.solidCells().filter(cell -> cell.dz() == dz && cell.dy() > wallTop)
                    .max(java.util.Comparator.comparingInt(Cell::dy))
                    .map(top -> laid.at(top.dx(), top.dy(), dz) == Part.PILLAR).orElse(false);
        }

        private static void assertPointed(Laid laid, int rib, int wallTop) {
            TreeMap<Integer, int[]> courses = new TreeMap<>();
            laid.solidCells().filter(cell -> cell.dz() == rib && cell.dy() >= wallTop).forEach(cell -> courses.merge(
                    cell.dy(), new int[] {cell.dx(), cell.dx()}, (one, other) -> new int[] {Math.min(one[0], other[0]),
                            Math.max(one[1], other[1])}));
            int ridge = courses.lastKey();
            for (int dy = wallTop + 1; dy <= ridge; dy++) {
                int[] course = courses.get(dy);
                int[] under = courses.get(dy - 1);
                assertTrue(course != null && under != null && width(course) < width(under), laid.name() + " vault at "
                        + "row " + rib + " should narrow on course " + dy + ", courses " + describe(courses));
            }
            assertEquals(1, width(courses.get(ridge)), laid.name() + " vault at row " + rib + " ridge");
        }

        private static String describe(TreeMap<Integer, int[]> courses) {
            StringBuilder text = new StringBuilder();
            courses.forEach((dy, course) -> text.append(dy).append('=').append(course[0]).append("..")
                    .append(course[1]).append(' '));
            return text.toString();
        }
    }

    @Nested
    class Front {

        /** The doorway: its middle column, the course its head reaches, and how deep it runs. */
        private record Doorway(int middle, int head, int depth) {
        }

        private static Doorway doorway(Laid laid) {
            int outer = laid.front() - 1;
            List<Integer> open = laid.parts().keySet().stream().filter(cell -> cell.dy() == 1 && cell.dz() == outer)
                    .filter(cell -> laid.at(cell.dx(), 1, outer) == Part.AIR).map(Cell::dx).sorted().toList();
            assertFalse(open.isEmpty(), laid.name() + " opens no doorway in its front row " + outer);
            int middle = (open.get(0) + open.get(open.size() - 1)) / 2;
            int depth = 0;
            int head = 0;
            while (laid.at(middle, 1, outer - depth) == Part.AIR) {
                int dy = 1;
                while (laid.at(middle, dy + 1, outer - depth) == Part.AIR) {
                    dy++;
                }
                head = Math.max(head, dy);
                depth++;
            }
            return new Doorway(middle, head, depth);
        }

        private static int openAcross(Laid laid, int middle, int dz) {
            int west = middle;
            while (laid.at(west - 1, 1, dz) == Part.AIR) {
                west--;
            }
            int east = middle;
            while (laid.at(east + 1, 1, dz) == Part.AIR) {
                east++;
            }
            return east - west + 1;
        }

        @ParameterizedTest
        @MethodSource("com.mercuriusxeno.goo.lunar.EldritchCathedralsAreGothicTest#gothics")
        void doorwayRunsDeepAndWidensOutward(Gothic gothic) {
            for (Laid laid : laid(gothic.varietal())) {
                Doorway doorway = doorway(laid);
                assertTrue(doorway.depth() >= SHALLOWEST_DOORWAY, laid.name() + " doorway runs " + doorway.depth()
                        + " deep");
                int outer = openAcross(laid, doorway.middle(), laid.front() - 1);
                int inner = openAcross(laid, doorway.middle(), laid.front() - doorway.depth());
                assertTrue(outer >= inner + 1, laid.name() + " doorway opens " + outer + " outside and " + inner
                        + " inside");
            }
        }

        @ParameterizedTest
        @MethodSource("com.mercuriusxeno.goo.lunar.EldritchCathedralsAreGothicTest#gothics")
        void roseWindowStandsOverTheDoorway(Gothic gothic) {
            for (Laid laid : laid(gothic.varietal())) {
                Doorway doorway = doorway(laid);
                int top = laid.solidCells().mapToInt(Cell::dy).max().orElse(0);
                int west = laid.solidCells().mapToInt(Cell::dx).min().orElse(0);
                int east = laid.solidCells().mapToInt(Cell::dx).max().orElse(0);
                boolean found = false;
                for (int dz = laid.front() - FRONT_ROWS; dz < laid.front() && !found; dz++) {
                    for (int middle = west; middle <= east && !found; middle++) {
                        int lowest = doorway.head() + OVER_THE_DOOR + WINDOW_REACH;
                        for (int hub = lowest; hub <= top && !found; hub++) {
                            found = isRoseWindow(laid, middle, hub, dz);
                        }
                    }
                }
                assertTrue(found, laid.name() + " holds no rose window 7 across over its doorway, whose head is on "
                        + "course " + doorway.head());
            }
        }

        private static boolean inDisc(int across, int up) {
            return across * across + up * up <= WINDOW_RADIUS_SQUARED;
        }

        private static boolean worked(Part part) {
            return part != null && part != Part.SEAM && WORKED.contains(part.alienBlock());
        }

        /**
         * Whether a round opening seven across centres on a hub in a row: its rim and four spokes through the hub
         * worked, every other cell of it open.
         */
        private static boolean isRoseWindow(Laid laid, int middle, int hub, int dz) {
            for (int across = -WINDOW_REACH; across <= WINDOW_REACH; across++) {
                for (int up = -WINDOW_REACH; up <= WINDOW_REACH; up++) {
                    if (!inDisc(across, up)) {
                        continue;
                    }
                    Part part = laid.at(middle + across, hub + up, dz);
                    boolean spoke = (across == 0 || up == 0) && Math.abs(across + up) <= SPOKE_REACH;
                    if (isRim(across, up) || spoke) {
                        if (!worked(part)) {
                            return false;
                        }
                    } else if (part != null && part != Part.AIR) {
                        return false;
                    }
                }
            }
            return true;
        }

        private static boolean isRim(int across, int up) {
            for (int[] side : SIDES) {
                if (!inDisc(across + side[0], up + side[1])) {
                    return true;
                }
            }
            return false;
        }
    }

    @Nested
    class Ruin {

        @ParameterizedTest
        @MethodSource("com.mercuriusxeno.goo.lunar.EldritchCathedralsAreGothicTest#ruins")
        void roofLiesHalfCavedIn(BuildingVarietal varietal) {
            for (Laid laid : laid(varietal)) {
                List<Cell> floor = laid.parts().entrySet().stream()
                        .filter(entry -> entry.getKey().dy() == 0 && entry.getValue() == Part.FLOOR)
                        .map(Map.Entry::getKey).toList();
                int top = laid.solidCells().mapToInt(Cell::dy).max().orElse(0);
                long open = floor.stream().filter(cell -> {
                    for (int dy = 1; dy <= top; dy++) {
                        if (laid.solid(cell.dx(), dy, cell.dz())) {
                            return false;
                        }
                    }
                    return true;
                }).count();
                assertTrue(open * THIRDS >= floor.size(), laid.name() + " opens " + open + " of " + floor.size()
                        + " floor cells to the sky");
            }
        }

        @ParameterizedTest
        @MethodSource("com.mercuriusxeno.goo.lunar.EldritchCathedralsAreGothicTest#ruins")
        void apseHoldsTheLargeCacheAndTheTech(BuildingVarietal varietal) {
            for (Laid laid : laid(varietal)) {
                int north = laid.solidCells().mapToInt(Cell::dz).min().orElse(0);
                int south = laid.solidCells().mapToInt(Cell::dz).max().orElse(0);
                double farThird = north + (south - north + 1) / (double) THIRDS;
                for (Part held : List.of(Part.LARGE_CACHE, Part.TECH)) {
                    List<Cell> cells = laid.parts().entrySet().stream().filter(entry -> entry.getValue() == held)
                            .map(Map.Entry::getKey).toList();
                    assertFalse(cells.isEmpty(), laid.name() + " holds no " + held);
                    cells.forEach(cell -> assertTrue(cell.dz() < farThird, laid.name() + " holds its " + held
                            + " at " + cell + ", outside the third of its plan furthest from its front"));
                }
            }
        }
    }

    @Nested
    class Dome {

        private static final int FEWEST_DOME_COURSES = 6;
        private static final int FEWEST_RING_PILLARS = 4;
        private static final int FEWEST_CHAPELS = 2;
        private static final int MIDDLE = EldritchCathedrals.NAVE_AXIS;
        private static final int CROSSING = (EldritchCathedrals.TRANSEPT_NORTH + EldritchCathedrals.TRANSEPT_SOUTH) / 2;
        private static final Set<Part> HELD = Set.of(Part.CACHE, Part.LARGE_CACHE, Part.TECH);

        static Stream<BuildingVarietal> domes() {
            return Stream.of(BuildingVarietal.DOMED);
        }

        /** The ends of a course's solid cells along the row through the crossing, or none. */
        private static int[] across(Laid laid, int dy) {
            int[] span = laid.solidCells().filter(cell -> cell.dy() == dy && cell.dz() == CROSSING)
                    .map(cell -> new int[] {cell.dx(), cell.dx()}).reduce((one, other) -> new int[] {
                            Math.min(one[0], other[0]), Math.max(one[1], other[1])}).orElse(null);
            return span;
        }

        @ParameterizedTest
        @MethodSource("com.mercuriusxeno.goo.lunar.EldritchCathedralsAreGothicTest$Dome#domes")
        void domeNarrowsCourseByCourseOverTheCrossingOnARingOfPillars(BuildingVarietal varietal) {
            for (Laid laid : laid(varietal)) {
                int apex = laid.solidCells().filter(cell -> cell.dx() == MIDDLE && cell.dz() == CROSSING)
                        .mapToInt(Cell::dy).max().orElse(0);
                int lowest = apex;
                while (across(laid, lowest - 1) != null && width(across(laid, lowest - 1)) > width(across(laid,
                        lowest))) {
                    lowest--;
                }
                assertEquals(1, width(across(laid, apex)), laid.name() + " dome's apex");
                assertTrue(apex - lowest + 1 >= FEWEST_DOME_COURSES, laid.name() + " dome narrows over "
                        + (apex - lowest + 1) + " courses, from " + lowest + " to " + apex);
                int spring = lowest;
                List<Cell> pillars = laid.solidCells().filter(cell -> cell.dy() == spring)
                        .filter(cell -> laid.at(cell.dx(), spring - 1, cell.dz()) == Part.PILLAR).toList();
                boolean ringed = pillars.stream().anyMatch(cell -> cell.dx() < MIDDLE)
                        && pillars.stream().anyMatch(cell -> cell.dx() > MIDDLE)
                        && pillars.stream().anyMatch(cell -> cell.dz() < CROSSING)
                        && pillars.stream().anyMatch(cell -> cell.dz() > CROSSING);
                assertTrue(pillars.size() >= FEWEST_RING_PILLARS && ringed, laid.name() + " dome rests on pillars "
                        + pillars);
            }
        }

        @ParameterizedTest
        @MethodSource("com.mercuriusxeno.goo.lunar.EldritchCathedralsAreGothicTest$Dome#domes")
        void chapelsOutsideTheCrossHoldACacheOrTech(BuildingVarietal varietal) {
            for (Laid laid : laid(varietal)) {
                List<Cell> held = laid.parts().entrySet().stream().filter(entry -> HELD.contains(entry.getValue()))
                        .map(Map.Entry::getKey)
                        .filter(cell -> Math.abs(cell.dx() - MIDDLE) > EldritchCathedrals.NAVE_HALF)
                        .filter(cell -> cell.dz() < EldritchCathedrals.TRANSEPT_NORTH
                                || cell.dz() > EldritchCathedrals.TRANSEPT_SOUTH).toList();
                assertTrue(held.size() >= FEWEST_CHAPELS, laid.name() + " holds caches or tech outside the cross's "
                        + "arms at " + held);
            }
        }
    }

    @Nested
    class Twist {

        /** A spire's tip stands this many courses or more over the walls' top, over every roof, gable and rib. */
        private static final int SPIRE_OVER_THE_WALLS = 12;
        private static final int FEWEST_SPIRES = 3;
        /** The transepts reach out from the nave by lengths at least this far apart. */
        private static final int UNEVEN_REACH = 3;
        /** A curved rib climbs across at least this many courses. */
        private static final int FEWEST_RIB_COURSES = 8;
        /** Fewer than two thirds of its solid cells land on solid cells mirrored across the nave's long axis. */
        private static final int MIRRORED_THIRDS = 2;
        private static final int WALL_TOP = EldritchCathedrals.NAVE_WALL_TOP;
        /** Each long wall stands at least this many blocks further east at its top than on the ground. */
        private static final int LEAN = 2;
        /** A long wall stands no further than this from the nave's middle line. */
        private static final int FURTHEST_WALL = 12;
        private static final Set<Part> RIB = Set.of(Part.TRIM, Part.PILLAR);
        private static final int[][] AROUND = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};

        static Stream<BuildingVarietal> twists() {
            return Stream.of(BuildingVarietal.TWISTED);
        }

        @ParameterizedTest
        @MethodSource("com.mercuriusxeno.goo.lunar.EldritchCathedralsAreGothicTest$Twist#twists")
        void transeptsReachOutUnevenly(BuildingVarietal varietal) {
            for (Laid laid : laid(varietal)) {
                Cross cross = cross(laid);
                int west = cross.naveWest() - cross.transeptWest();
                int east = cross.transeptEast() - cross.naveEast();
                assertTrue(Math.abs(west - east) >= UNEVEN_REACH, laid.name() + " transepts reach " + west + " west and "
                        + east + " east of the nave");
            }
        }

        @ParameterizedTest
        @MethodSource("com.mercuriusxeno.goo.lunar.EldritchCathedralsAreGothicTest$Twist#twists")
        void mirrorAcrossTheNavesAxisMissesAThirdOfIt(BuildingVarietal varietal) {
            for (Laid laid : laid(varietal)) {
                List<Integer> sums = cross(laid).nave().values().stream().map(row -> row[0] + row[1]).sorted().toList();
                int mirror = sums.get(sums.size() / 2);
                List<Cell> solid = laid.solidCells().toList();
                long landing = solid.stream().filter(cell -> laid.solid(mirror - cell.dx(), cell.dy(), cell.dz()))
                        .count();
                assertTrue(landing * THIRDS < solid.size() * MIRRORED_THIRDS, laid.name() + " lands " + landing + " of "
                        + solid.size() + " solid cells on solid cells mirrored across " + mirror / 2.0);
            }
        }

        @ParameterizedTest
        @MethodSource("com.mercuriusxeno.goo.lunar.EldritchCathedralsAreGothicTest$Twist#twists")
        void longWallsLeanEastAsTheyRise(BuildingVarietal varietal) {
            for (Laid laid : laid(varietal)) {
                for (int dz = EldritchCathedrals.TRANSEPT_SOUTH + 1; dz < EldritchCathedrals.FRONT_WALL; dz++) {
                    for (int out : new int[] {-1, 1}) {
                        int ground = wallOut(laid, 1, dz, out);
                        int top = wallOut(laid, WALL_TOP, dz, out);
                        assertTrue(top - ground >= LEAN, laid.name() + " row " + dz + " stands its "
                                + (out < 0 ? "west" : "east") + " wall at " + ground + " on the ground and " + top
                                + " at its top");
                    }
                }
            }
        }

        /**
         * The first wall cell on a course of a row, walking out from the nave's middle line one way: a solid cell of the
         * wall's shaped stone, past the rib's pillars springing inside it.
         */
        private static int wallOut(Laid laid, int dy, int dz, int out) {
            for (int dx = EldritchCathedrals.TWIST_AXIS; Math.abs(dx - EldritchCathedrals.TWIST_AXIS) <= FURTHEST_WALL;
                    dx += out) {
                if (laid.solid(dx, dy, dz) && !RIB.contains(laid.at(dx, dy, dz))) {
                    return dx;
                }
            }
            throw new AssertionError(laid.name() + " stands no wall on course " + dy + " of row " + dz);
        }

        @ParameterizedTest
        @MethodSource("com.mercuriusxeno.goo.lunar.EldritchCathedralsAreGothicTest$Twist#twists")
        void spiresTopOutAtUnevenHeights(BuildingVarietal varietal) {
            for (Laid laid : laid(varietal)) {
                List<Integer> tips = laid.solidCells().filter(cell -> cell.dy() >= WALL_TOP + SPIRE_OVER_THE_WALLS)
                        .filter(cell -> isTip(laid, cell)).map(Cell::dy).sorted().toList();
                assertTrue(tips.size() >= FEWEST_SPIRES && new HashSet<>(tips).size() == tips.size(), laid.name()
                        + " tops its spires out at " + tips);
            }
        }

        /** A spire's tip: open air over it and on every side of it, beside and between its sides. */
        private static boolean isTip(Laid laid, Cell cell) {
            if (laid.solid(cell.dx(), cell.dy() + 1, cell.dz())) {
                return false;
            }
            for (int[] side : AROUND) {
                if (laid.solid(cell.dx() + side[0], cell.dy(), cell.dz() + side[1])) {
                    return false;
                }
            }
            return true;
        }

        @ParameterizedTest
        @MethodSource("com.mercuriusxeno.goo.lunar.EldritchCathedralsAreGothicTest$Twist#twists")
        void ribCurvesAsItClimbs(BuildingVarietal varietal) {
            for (Laid laid : laid(varietal)) {
                Map<Integer, TreeMap<Integer, Integer>> rows = new HashMap<>();
                Map<Integer, TreeMap<Integer, Integer>> columns = new HashMap<>();
                laid.parts().forEach((cell, part) -> {
                    if (RIB.contains(part)) {
                        rows.computeIfAbsent(cell.dz(), row -> new TreeMap<>()).merge(cell.dx(), cell.dy(), Math::max);
                        columns.computeIfAbsent(cell.dx(), column -> new TreeMap<>()).merge(cell.dz(), cell.dy(),
                                Math::max);
                    }
                });
                boolean curved = Stream.concat(rows.values().stream(), columns.values().stream())
                        .anyMatch(Twist::climbsAlongACurve);
                assertTrue(curved, laid.name() + " arcs no curved rib over " + FEWEST_RIB_COURSES + " courses");
            }
        }

        /**
         * Whether a rib's tops along a row or a column climb a course or more at every step out, by steps of more than
         * one size, across enough courses.
         */
        private static boolean climbsAlongACurve(TreeMap<Integer, Integer> tops) {
            for (int out : new int[] {1, -1}) {
                for (int foot : tops.keySet()) {
                    List<Integer> climb = new ArrayList<>(List.of(tops.get(foot)));
                    Set<Integer> steps = new HashSet<>();
                    for (int at = foot + out; tops.containsKey(at) && tops.get(at) > climb.getLast(); at += out) {
                        steps.add(tops.get(at) - climb.getLast());
                        climb.add(tops.get(at));
                    }
                    if (climb.getLast() - climb.getFirst() + 1 >= FEWEST_RIB_COURSES && steps.size() > 1) {
                        return true;
                    }
                }
            }
            return false;
        }
    }
}
