package com.mercuriusxeno.goo.lunar;

import net.minecraft.core.Direction;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Where eldritch ground's buildings stand: the ground is cut into lots by a grid whose columns and rows each run 15 to
 * 20 blocks wide, drawn from the world's seed, and every lot on eldritch ground stands one building at its centre, so
 * neighbouring buildings stand 15 to 20 blocks apart and no closer. Tiled roads run round every built lot, broken
 * stretches of alien wall line them, and each building's door is joined to them by a path, so every building reaches
 * its neighbours by road and the field reads as one city. A wide building, a row of huts or a big warehouse,
 * takes a lot and the lot east of it, its origin at the first lot's centre. A test reads the plan without the game's registries.
 * decision eldritch-ground-is-a-massive-field-of-alien-buildings
 * decision eldritch-walls-and-roads-link-the-buildings-into-one-city
 */
public final class EldritchCityPlan {

    /** The narrowest and widest a lot runs on x or on z, in blocks. */
    public static final int NARROWEST_LOT = 15;
    public static final int WIDEST_LOT = 20;
    /** The grid repeats its widths in spans of four lots, 70 blocks, each span's widths drawn apart. */
    static final int LOTS_PER_SPAN = 4;
    static final int SPAN = 70;
    /** The blocks a span holds past four of the narrowest lots, handed out one at a time. */
    private static final int SPARE = SPAN - LOTS_PER_SPAN * NARROWEST_LOT;
    /** Keeps the columns', rows' and buildings' rolls apart. */
    private static final long COLUMNS = 0x6A09E667F3BCC909L;
    private static final long ROWS = 0xBB67AE8584CAA73BL;
    private static final long BUILDINGS = 0x3C6EF372FE94F82BL;
    private static final long ROW_ROLL = 0xA54FF53A5F1D36F1L;
    private static final long HUT_COUNT = 0x510E527FADE682D1L;
    /** The share of the lots that may start one which start a wide building, of a thousand. */
    private static final int ROW_SHARE = 250;
    /** The share of the lots that may start one which start a grand building, of a thousand. */
    private static final int GRAND_SHARE = 120;
    private static final long GRAND_ROLL = 0x9B05688C2B3E6C1FL;
    /** A big building starts only on a column whose index this masks to zero: every fourth. */
    private static final int BIG_COLUMNS = 3;
    /** A grand building's east walls keep this far in from its area's east edge: past the road, the wall and a gap. */
    private static final int GRAND_EAST_MARGIN = 3;
    private static final int PER_MILLE = 1000;
    /** A row holds three to five huts. */
    private static final int FEWEST_ROW_HUTS = 3;
    private static final int MOST_ROW_HUTS = 5;
    /** A row's last hut keeps this far in from its area's east edge: past the road and the wall. */
    private static final int ROW_EAST_MARGIN = EldritchHuts.HUT_REACH + 3;
    /** The doors a single hut faces, drawn from its roll. */
    private static final Direction[] DOORS = {Direction.SOUTH, Direction.WEST, Direction.NORTH, Direction.EAST};
    private static final int DOOR_BITS = 8;
    /** A run's width halved finds its centre. */
    private static final int HALVES = 2;
    /** SplitMix64's golden-ratio increment and its two mixing multipliers. */
    private static final long GOLDEN = 0x9E3779B97F4A7C15L;
    private static final long SECOND = 0xC2B2AE3D27D4EB4FL;
    private static final long MIX_ONE = 0xBF58476D1CE4E5B9L;
    private static final long MIX_TWO = 0x94D049BB133111EBL;
    private static final int SHIFT_ONE = 30;
    private static final int SHIFT_TWO = 27;
    private static final int SHIFT_THREE = 31;

    private EldritchCityPlan() {
    }

    /**
     * Answers whether a column lies on eldritch ground.
     */
    @FunctionalInterface
    public interface EldritchGround {
        /**
         * @param x the column's x
         * @param z the column's z
         * @return true on eldritch ground
         */
        boolean holds(int x, int z);
    }

    /**
     * One run of the grid on x or on z: a column or a row of lots.
     *
     * @param index the run's index along its axis
     * @param min   its first block
     * @param width its width, 15 to 20
     */
    record Run(int index, int min, int width) {
        /**
         * The run's centre block, where its buildings stand.
         *
         * @return the block's x or z
         */
        int centre() {
            return min + width / HALVES;
        }

        /**
         * The run's last block.
         *
         * @return the block's x or z
         */
        int max() {
            return min + width - 1;
        }
    }

    /**
     * The ground a building's road runs round, its edge blocks the road.
     *
     * @param minX the west edge
     * @param minZ the north edge
     * @param maxX the east edge
     * @param maxZ the south edge
     */
    public record Area(int minX, int minZ, int maxX, int maxZ) {
        /**
         * Whether a column lies on the area's edge, where its road runs.
         *
         * @param x the column's x
         * @param z the column's z
         * @return true on the edge
         */
        public boolean onEdge(int x, int z) {
            boolean westOrEast = x == minX || x == maxX;
            boolean northOrSouth = z == minZ || z == maxZ;
            return inside(x, z) && (westOrEast || northOrSouth);
        }

        /**
         * Whether a column lies one in from the area's edge, where its walls stand.
         *
         * @param x the column's x
         * @param z the column's z
         * @return true one in from the edge
         */
        public boolean onWallLine(int x, int z) {
            return new Area(minX + 1, minZ + 1, maxX - 1, maxZ - 1).onEdge(x, z);
        }

        private boolean inside(int x, int z) {
            return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
        }
    }

    /**
     * A straight run of path, west to east or north to south, its ends included.
     *
     * @param fromX the west or north end's x
     * @param fromZ the west or north end's z
     * @param toX   the east or south end's x
     * @param toZ   the east or south end's z
     */
    public record Path(int fromX, int fromZ, int toX, int toZ) {
        /**
         * Whether the path runs over a column.
         *
         * @param x the column's x
         * @param z the column's z
         * @return true on the path
         */
        public boolean holds(int x, int z) {
            return x >= Math.min(fromX, toX) && x <= Math.max(fromX, toX) && z >= Math.min(fromZ, toZ)
                    && z <= Math.max(fromZ, toZ);
        }
    }

    /**
     * One building of the city.
     *
     * @param varietal the hut it builds
     * @param originX  its origin's x, its lot's centre, where a row's first hut stands
     * @param originZ  its origin's z
     * @param area     the ground its road runs round: its lot, or a wide building's two lots
     * @param door     the way its door faces
     * @param seed     its seed, which sizes and dresses it
     * @param span     a row's hut count, or how far east of its origin a cathedral reaches; one for every other building
     */
    public record Building(BuildingVarietal varietal, int originX, int originZ, Area area, Direction door, long seed,
            int span) {

        /**
         * The column in front of the building's door, where its path starts.
         *
         * @return the column, at y 0
         */
        public Path doorFront() {
            int reach = EldritchBuildings.doorFront(varietal, seed);
            int x = originX + door.getStepX() * reach;
            int z = originZ + door.getStepZ() * reach;
            return new Path(x, z, x, z);
        }

        /**
         * The paths joining the building's door to the road round its area: a single hut's runs straight out of its
         * door to the edge; a row's runs along the huts' fronts to the edge at both ends, past the stretch the row
         * lays itself.
         *
         * @return the paths
         */
        public List<Path> paths() {
            return varietal == BuildingVarietal.ROW ? rowPaths(doorFront()) : List.of(doorPath(doorFront()));
        }

        /**
         * Whether the city builds on a column of the building's area: its road, its wall line, its paths, or the
         * building's footprint and a block round it.
         *
         * @param x the column's x
         * @param z the column's z
         * @return true where the city builds
         */
        public boolean covers(int x, int z) {
            boolean street = area.onEdge(x, z) || area.onWallLine(x, z);
            return street || paths().stream().anyMatch(path -> path.holds(x, z)) || footprint().holds(x, z);
        }

        /**
         * The building's footprint: the box its turned design covers on the ground, grown a block each way.
         *
         * @return the footprint, as a path from its north-west corner to its south-east one
         */
        public Path footprint() {
            List<EldritchBuildings.Block> blocks = EldritchBuildings.turned(varietal, door, seed, span);
            return new Path(originX + blocks.stream().mapToInt(EldritchBuildings.Block::dx).min().orElse(0) - 1,
                    originZ + blocks.stream().mapToInt(EldritchBuildings.Block::dz).min().orElse(0) - 1,
                    originX + blocks.stream().mapToInt(EldritchBuildings.Block::dx).max().orElse(0) + 1,
                    originZ + blocks.stream().mapToInt(EldritchBuildings.Block::dz).max().orElse(0) + 1);
        }

        private List<Path> rowPaths(Path front) {
            int westEnd = originX - EldritchHuts.HUT_REACH;
            int eastEnd = originX + (span - 1) * EldritchHuts.ROW_PITCH + EldritchHuts.HUT_REACH;
            return List.of(new Path(area.minX(), front.fromZ(), westEnd - 1, front.fromZ()),
                    new Path(eastEnd + 1, front.fromZ(), area.maxX(), front.fromZ()));
        }

        private Path doorPath(Path front) {
            int toX = door.getStepX() == 0 ? front.fromX() : edgeAlong(door.getStepX(), area.minX(), area.maxX());
            int toZ = door.getStepZ() == 0 ? front.fromZ() : edgeAlong(door.getStepZ(), area.minZ(), area.maxZ());
            return new Path(front.fromX(), front.fromZ(), toX, toZ);
        }

        private static int edgeAlong(int step, int min, int max) {
            return step > 0 ? max : min;
        }
    }

    /**
     * Every building whose origin lies in an area of the world, on eldritch ground.
     *
     * @param seed   the world's seed
     * @param minX   the area's west edge
     * @param minZ   the area's north edge
     * @param maxX   the area's east edge
     * @param maxZ   the area's south edge
     * @param ground answers which columns lie on eldritch ground
     * @return the buildings, west to east and north to south
     */
    public static List<Building> buildingsIn(long seed, int minX, int minZ, int maxX, int maxZ,
            EldritchGround ground) {
        List<Building> buildings = new ArrayList<>();
        for (int column = runAt(seed, COLUMNS, minX).index(); column <= runAt(seed, COLUMNS, maxX).index(); column++) {
            boolean columnInArea = within(run(seed, COLUMNS, column).centre(), minX, maxX);
            for (int row = runAt(seed, ROWS, minZ).index(); row <= runAt(seed, ROWS, maxZ).index(); row++) {
                if (columnInArea && within(run(seed, ROWS, row).centre(), minZ, maxZ)) {
                    buildingAt(seed, column, row, ground).ifPresent(buildings::add);
                }
            }
        }
        return buildings;
    }

    /**
     * Whether the city builds on a column: the column lies in a building's area on its road, its wall line, its paths
     * or the building's footprint, so the ground's ruin fields keep off it.
     * decision eldritch-ruin-fields-hold-rubble-foundations-debris-and-scorch
     *
     * @param seed   the world's seed
     * @param x      the column's x
     * @param z      the column's z
     * @param ground answers which columns lie on eldritch ground
     * @return true where the city builds
     */
    public static boolean builtUp(long seed, int x, int z, EldritchGround ground) {
        int column = runAt(seed, COLUMNS, x).index();
        int row = runAt(seed, ROWS, z).index();
        Optional<Building> standing = buildingAt(seed, column, row, ground)
                .or(() -> buildingAt(seed, column - 1, row, ground).filter(building -> building.varietal().layout()
                        != BuildingVarietal.Layout.SINGLE))
                .or(() -> grandAt(seed, column, row - 1, ground))
                .or(() -> grandAt(seed, column - 1, row - 1, ground));
        return standing.map(building -> building.covers(x, z)).orElse(false);
    }

    private static Optional<Building> grandAt(long seed, int column, int row, EldritchGround ground) {
        return buildingAt(seed, column, row, ground).filter(building -> building.varietal().layout()
                == BuildingVarietal.Layout.GRAND);
    }

    private static boolean within(int coordinate, int min, int max) {
        return coordinate >= min && coordinate <= max;
    }

    /**
     * The building a lot stands, if any: none off eldritch ground or where a row from the lot west of it reaches in;
     * a wide building where one starts; else one building, its varietal and door drawn from the lot's roll.
     *
     * @param seed   the world's seed
     * @param column the lot's column
     * @param row    the lot's row
     * @param ground answers which columns lie on eldritch ground
     * @return the building, or none
     */
    static Optional<Building> buildingAt(long seed, int column, int row, EldritchGround ground) {
        Run across = run(seed, COLUMNS, column);
        Run down = run(seed, ROWS, row);
        if (!ground.holds(across.centre(), down.centre()) || takenByAnother(seed, column, row, ground)) {
            return Optional.empty();
        }
        long roll = mix(seed ^ BUILDINGS, column, row);
        if (startsGrand(seed, column, row, ground)) {
            return Optional.of(grand(seed, column, row, roll));
        }
        if (startsWide(seed, column, row, ground)) {
            Run next = run(seed, COLUMNS, column + 1);
            Area area = new Area(across.min(), down.min(), next.max(), down.max());
            BuildingVarietal wide = BuildingVarietal.draw(roll, BuildingVarietal.Layout.WIDE);
            int span = wide == BuildingVarietal.ROW ? rowHuts(roll, across.centre(), area) : 1;
            return Optional.of(new Building(wide, across.centre(), down.centre(), area, Direction.SOUTH, roll, span));
        }
        Area lot = new Area(across.min(), down.min(), across.max(), down.max());
        Direction door = DOORS[(int) Math.floorMod(roll >>> DOOR_BITS, (long) DOORS.length)];
        return Optional.of(new Building(BuildingVarietal.draw(roll, BuildingVarietal.Layout.SINGLE), across.centre(), down.centre(), lot, door, roll, 1));
    }

    /**
     * Whether a lot starts a wide building: wide buildings start only where a big one may, and not where a grand one takes
     * the lot, and both its lots lie on eldritch ground.
     *
     * @param seed   the world's seed
     * @param column the lot's column
     * @param row    the lot's row
     * @param ground answers which columns lie on eldritch ground
     * @return true where a row starts
     */
    private static boolean startsWide(long seed, int column, int row, EldritchGround ground) {
        boolean rolled = Math.floorMod(mix(seed ^ ROW_ROLL, column, row), (long) PER_MILLE) < ROW_SHARE;
        boolean grandHere = startsGrand(seed, column, row, ground) || startsGrand(seed, column, row - 1, ground);
        if (!startsBig(column) || !rolled || grandHere) {
            return false;
        }
        int centreZ = run(seed, ROWS, row).centre();
        return ground.holds(run(seed, COLUMNS, column).centre(), centreZ)
                && ground.holds(run(seed, COLUMNS, column + 1).centre(), centreZ);
    }

    /**
     * Whether a column may start a building of more than one lot: every fourth does, so the lot west of one never lies
     * in another, and every building keeps a neighbour 15 to 20 blocks off.
     *
     * @param column the lot's column
     * @return true on every fourth column
     */
    private static boolean startsBig(int column) {
        return (column & BIG_COLUMNS) == 0;
    }

    /**
     * Whether a lot starts a grand building, two lots by two: grand buildings start only where a big one may, on even
     * rows, its roll among the grand share, and all four of its lots on eldritch ground.
     *
     * @param seed   the world's seed
     * @param column the lot's column
     * @param row    the lot's row
     * @param ground answers which columns lie on eldritch ground
     * @return true where a grand building starts
     */
    private static boolean startsGrand(long seed, int column, int row, EldritchGround ground) {
        boolean rolled = Math.floorMod(mix(seed ^ GRAND_ROLL, column, row), (long) PER_MILLE) < GRAND_SHARE;
        if (!startsBig(column) || (row & 1) != 0 || !rolled) {
            return false;
        }
        return holdsAllFour(seed, column, row, ground);
    }

    private static boolean holdsAllFour(long seed, int column, int row, EldritchGround ground) {
        int westX = run(seed, COLUMNS, column).centre();
        int eastX = run(seed, COLUMNS, column + 1).centre();
        int northZ = run(seed, ROWS, row).centre();
        int southZ = run(seed, ROWS, row + 1).centre();
        boolean north = ground.holds(westX, northZ) && ground.holds(eastX, northZ);
        return north && ground.holds(westX, southZ) && ground.holds(eastX, southZ);
    }

    /**
     * Whether a lot lies in a building of more than one lot starting west, north or north-west of it.
     *
     * @param seed   the world's seed
     * @param column the lot's column
     * @param row    the lot's row
     * @param ground answers which columns lie on eldritch ground
     * @return true where another building takes the lot
     */
    private static boolean takenByAnother(long seed, int column, int row, EldritchGround ground) {
        boolean west = startsWide(seed, column - 1, row, ground) || startsGrand(seed, column - 1, row, ground);
        return west || startsGrand(seed, column, row - 1, ground) || startsGrand(seed, column - 1, row - 1, ground);
    }

    /**
     * A grand building on its four lots, a cathedral drawn from its roll, its origin at its first lot's centre and its
     * span as far east of the origin as its area lets its walls stand.
     *
     * @param seed   the world's seed
     * @param column its first lot's column
     * @param row    its first lot's row
     * @param roll   its roll
     * @return the building
     */
    private static Building grand(long seed, int column, int row, long roll) {
        Run across = run(seed, COLUMNS, column);
        Run down = run(seed, ROWS, row);
        Area area = new Area(across.min(), down.min(), run(seed, COLUMNS, column + 1).max(),
                run(seed, ROWS, row + 1).max());
        return new Building(BuildingVarietal.draw(roll, BuildingVarietal.Layout.GRAND), across.centre(), down.centre(),
                area, Direction.SOUTH, roll, area.maxX() - GRAND_EAST_MARGIN - across.centre());
    }

    /**
     * How many huts a row holds: three to five, as many as its area fits east of its first hut.
     *
     * @param roll    the row's roll
     * @param originX its first hut's x
     * @param area    its area
     * @return the count
     */
    private static int rowHuts(long roll, int originX, Area area) {
        int fits = 1 + (area.maxX() - ROW_EAST_MARGIN - originX) / EldritchHuts.ROW_PITCH;
        int most = Math.max(FEWEST_ROW_HUTS, Math.min(MOST_ROW_HUTS, fits));
        return FEWEST_ROW_HUTS + (int) Math.floorMod(mix(roll ^ HUT_COUNT, 0, 0),
                (long) (most - FEWEST_ROW_HUTS + 1));
    }

    /**
     * The run of the grid holding a block on an axis.
     *
     * @param seed       the world's seed
     * @param axis       the axis's roll, columns' or rows'
     * @param coordinate the block's x or z
     * @return the run
     */
    static Run runAt(long seed, long axis, int coordinate) {
        int span = Math.floorDiv(coordinate, SPAN);
        int[] widths = widths(seed, axis, span);
        int min = span * SPAN;
        int lot = 0;
        while (lot < LOTS_PER_SPAN - 1 && coordinate >= min + widths[lot]) {
            min += widths[lot];
            lot++;
        }
        return new Run(span * LOTS_PER_SPAN + lot, min, widths[lot]);
    }

    /**
     * The run of the grid at an index on an axis.
     *
     * @param seed  the world's seed
     * @param axis  the axis's roll, columns' or rows'
     * @param index the run's index
     * @return the run
     */
    static Run run(long seed, long axis, int index) {
        int span = Math.floorDiv(index, LOTS_PER_SPAN);
        int lot = Math.floorMod(index, LOTS_PER_SPAN);
        int[] widths = widths(seed, axis, span);
        int min = span * SPAN;
        for (int before = 0; before < lot; before++) {
            min += widths[before];
        }
        return new Run(index, min, widths[lot]);
    }

    /**
     * The widths of one span's four runs: each starts at the narrowest, and the span's spare blocks go one at a time to
     * a run its roll draws, passing over a run already at the widest.
     *
     * @param seed the world's seed
     * @param axis the axis's roll, columns' or rows'
     * @param span the span's index
     * @return the four widths, west to east or north to south
     */
    private static int[] widths(long seed, long axis, int span) {
        int[] widths = new int[LOTS_PER_SPAN];
        Arrays.fill(widths, NARROWEST_LOT);
        long roll = mix(seed ^ axis, span, 0);
        for (int spare = 0; spare < SPARE; spare++) {
            roll = mix(roll, spare, 1);
            int lot = (int) Math.floorMod(roll, (long) LOTS_PER_SPAN);
            while (widths[lot] == WIDEST_LOT) {
                lot = (lot + 1) % LOTS_PER_SPAN;
            }
            widths[lot]++;
        }
        return widths;
    }

    /**
     * Mixes a value and two indices into a roll, SplitMix64's finaliser over their sum.
     *
     * @param value  the value
     * @param first  the first index
     * @param second the second index
     * @return the roll, any long
     */
    static long mix(long value, long first, long second) {
        long mixed = value + GOLDEN * (first + 1) + SECOND * (second + 1);
        mixed = (mixed ^ (mixed >>> SHIFT_ONE)) * MIX_ONE;
        mixed = (mixed ^ (mixed >>> SHIFT_TWO)) * MIX_TWO;
        return mixed ^ (mixed >>> SHIFT_THREE);
    }
}
