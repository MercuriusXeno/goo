package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.lunar.EldritchBuildings.Block;
import com.mercuriusxeno.goo.lunar.EldritchBuildings.Part;
import java.util.ArrayList;
import java.util.List;

/**
 * The designs of eldritch ground's four nests, each laid out facing south at offsets from its origin on the ground's top,
 * a cache in each: a burrow nest, a building nest, a hive mound and a pit nest.
 * decision eldritch-nests-come-as-burrow-building-hive-and-pit
 * decision eldritch-buildings-hold-loot-and-alien-tech-in-place
 */
public final class EldritchNests {

    /** The burrow's hollow reaches this far from its centre, its lining a block past it; its floor, under two open courses. */
    public static final int BURROW_REACH = 2;
    public static final int BURROW_FLOOR = -3;
    /** The building nest's cache stands on its ruin's floor, at its centre. */
    public static final int RUIN_CACHE_COURSE = 1;
    /** The hive mound reaches this far from its centre and rises this high at it; its crust is breccia. */
    public static final int MOUND_REACH = 5;
    public static final int MOUND_TOP = 4;
    /** The mound slopes a course lower for each eight of a cell's distance squared from its centre. */
    private static final int MOUND_SLOPE = 8;
    /** The hive's chambers, south to north from its entrance, each the southern row of two; the cache in the last. */
    public static final int[] HIVE_CHAMBERS = {3, 0, -3};
    /** The hive's entrance tunnel opens at the mound's south edge. */
    public static final int HIVE_ENTRANCE = MOUND_REACH;
    /** The hive's tunnels and chambers are open on the ground's course and the one over it, floored a course under. */
    public static final int HIVE_FLOOR = -1;
    private static final int HIVE_OPEN_TOP = 1;
    private static final int CHAMBER_REACH = 1;
    /** The pit's shaft reaches a block from its middle, its lining a block past it, its floor this deep. */
    public static final int PIT_REACH = 1;
    public static final int PIT_DEPTH = 12;
    /** The ledges down the pit's walls, each at an offset east, up and south of its origin. */
    public static final int[][] PIT_LEDGES = {{-1, -3, -1}, {1, -6, -1}, {1, -9, 1}};
    private static final int EAST = 0;
    private static final int UP = 1;
    private static final int SOUTH = 2;
    /** Each nest's front, where its path starts, south of its origin. */
    private static final int BURROW_FRONT = BURROW_REACH + 4;
    private static final int RUIN_FRONT = EldritchHuts.HUT_REACH + 1;
    private static final int HIVE_FRONT = MOUND_REACH + 1;
    private static final int PIT_FRONT = PIT_REACH + 2;

    private EldritchNests() {
    }

    /**
     * The design of one nest.
     *
     * @param varietal the nest's varietal
     * @return every block it lays, facing south
     */
    static List<Block> design(BuildingVarietal varietal) {
        return switch (varietal) {
            case BURROW -> burrow();
            case BUILDING_NEST -> buildingNest();
            case HIVE -> hive();
            default -> pit();
        };
    }

    /**
     * How far south of a nest's origin the cell in front of it lies, where its path starts.
     *
     * @param varietal the nest's varietal
     * @return the distance south, facing south
     */
    static int front(BuildingVarietal varietal) {
        return switch (varietal) {
            case BURROW -> BURROW_FRONT;
            case BUILDING_NEST -> RUIN_FRONT;
            case HIVE -> HIVE_FRONT;
            default -> PIT_FRONT;
        };
    }

    /**
     * The lining a nest's dug walls take, breccia and anorthosite in turn by the cell.
     *
     * @param dx the cell's offset east
     * @param dy its offset up
     * @param dz its offset south
     * @return breccia or anorthosite
     */
    public static Part lining(int dx, int dy, int dz) {
        return (dx + dy + dz & 1) == 0 ? Part.BRECCIA : Part.ANORTHOSITE;
    }

    /**
     * A burrow nest: a hollow dug into the ground under a roof at the ground's course, its walls, floor and roof lined in
     * breccia and anorthosite, a cache at its centre, and a ramp dug down to its doorway from the south.
     *
     * @return every block it lays
     */
    private static List<Block> burrow() {
        List<Block> blocks = new ArrayList<>();
        int lined = BURROW_REACH + 1;
        for (int dx = -lined; dx <= lined; dx++) {
            for (int dz = -lined; dz <= lined; dz++) {
                addBurrowColumn(blocks, dx, dz, lined);
            }
        }
        for (int step = 1; step < -BURROW_FLOOR; step++) {
            int dy = BURROW_FLOOR + step;
            blocks.add(new Block(0, dy, lined + step, Part.ANORTHOSITE));
            for (int open = dy + 1; open <= 0; open++) {
                blocks.add(new Block(0, open, lined + step, Part.AIR));
            }
        }
        blocks.add(new Block(0, BURROW_FLOOR + 1, 0, Part.CACHE));
        return blocks;
    }

    private static void addBurrowColumn(List<Block> blocks, int dx, int dz, int lined) {
        blocks.add(new Block(dx, BURROW_FLOOR, dz, lining(dx, BURROW_FLOOR, dz)));
        for (int dy = BURROW_FLOOR + 1; dy <= 0; dy++) {
            boolean shell = isBurrowShell(dx, dy, dz, lined);
            blocks.add(new Block(dx, dy, dz, shell && !isBurrowDoorway(dx, dz, lined) ? lining(dx, dy, dz) : Part.AIR));
        }
    }

    private static boolean isBurrowShell(int dx, int dy, int dz, int lined) {
        return dy == 0 || Math.abs(dx) == lined || Math.abs(dz) == lined;
    }

    private static boolean isBurrowDoorway(int dx, int dz, int lined) {
        return dx == 0 && dz == lined;
    }

    /**
     * A building nest: a ruined hut like any other, marked as a nest only by the cache standing at its centre.
     *
     * @return every block it lays
     */
    private static List<Block> buildingNest() {
        List<Block> blocks = new ArrayList<>(EldritchHuts.ruined().stream()
                .filter(block -> !isRuinCentre(block)).toList());
        blocks.add(new Block(0, RUIN_CACHE_COURSE, 0, Part.CACHE));
        return blocks;
    }

    private static boolean isRuinCentre(Block block) {
        return block.dx() == 0 && block.dz() == 0 && block.dy() == RUIN_CACHE_COURSE;
    }

    /**
     * A hive mound: a mound of anorthosite crusted in breccia raised over the ground, a tunnel from its south edge
     * running north through chambers dug into it, the cache in the chamber deepest in.
     *
     * @return every block it lays
     */
    private static List<Block> hive() {
        List<Block> blocks = new ArrayList<>();
        for (int dx = -MOUND_REACH; dx <= MOUND_REACH; dx++) {
            for (int dz = -MOUND_REACH; dz <= MOUND_REACH; dz++) {
                if (moundHeight(dx, dz) > 0) {
                    addMoundColumn(blocks, dx, dz, moundHeight(dx, dz));
                }
            }
        }
        blocks.add(new Block(0, 0, HIVE_CHAMBERS[HIVE_CHAMBERS.length - 1], Part.CACHE));
        return blocks;
    }

    /**
     * How high the hive's mound rises over a column, its top course; below one where the column lies off the mound.
     *
     * @param dx the column's offset east
     * @param dz its offset south
     * @return the mound's top course over it
     */
    public static int moundHeight(int dx, int dz) {
        int distanceSquared = dx * dx + dz * dz;
        return distanceSquared > MOUND_REACH * MOUND_REACH ? 0 : MOUND_TOP - distanceSquared / MOUND_SLOPE;
    }

    private static void addMoundColumn(List<Block> blocks, int dx, int dz, int height) {
        boolean dug = isDug(dx, dz);
        if (dug) {
            blocks.add(new Block(dx, HIVE_FLOOR, dz, Part.ANORTHOSITE));
        }
        for (int dy = 0; dy <= height; dy++) {
            blocks.add(new Block(dx, dy, dz, dug && dy <= HIVE_OPEN_TOP ? Part.AIR : moundPart(dy, height)));
        }
    }

    private static Part moundPart(int dy, int height) {
        return dy == height ? Part.BRECCIA : Part.ANORTHOSITE;
    }

    /**
     * Whether a column of the hive is dug out: one of its chambers, or its tunnel down its middle from the south edge.
     *
     * @param dx the column's offset east
     * @param dz its offset south
     * @return true for a chamber or the tunnel
     */
    public static boolean isDug(int dx, int dz) {
        for (int chamber : HIVE_CHAMBERS) {
            if (inChamber(dx, dz, chamber)) {
                return true;
            }
        }
        return dx == 0 && dz >= HIVE_CHAMBERS[HIVE_CHAMBERS.length - 1] && dz <= HIVE_ENTRANCE;
    }

    /**
     * Whether a column of the hive lies in one of its chambers, three across and two deep, north of its southern row.
     *
     * @param dx      the column's offset east
     * @param dz      its offset south
     * @param chamber the chamber's southern row
     * @return true inside the chamber
     */
    public static boolean inChamber(int dx, int dz, int chamber) {
        boolean across = Math.abs(dx) <= CHAMBER_REACH;
        return across && dz >= chamber - 1 && dz <= chamber;
    }

    /**
     * A pit nest: a deep shaft lined in breccia and anorthosite, ledges standing out from its walls on the way down and
     * the cache on its floor.
     *
     * @return every block it lays
     */
    private static List<Block> pit() {
        List<Block> blocks = new ArrayList<>();
        int lined = PIT_REACH + 1;
        for (int dx = -lined; dx <= lined; dx++) {
            for (int dz = -lined; dz <= lined; dz++) {
                addPitColumn(blocks, dx, dz, Math.abs(dx) == lined || Math.abs(dz) == lined);
            }
        }
        for (int[] ledge : PIT_LEDGES) {
            blocks.add(new Block(ledge[EAST], ledge[UP], ledge[SOUTH], Part.FLOOR));
        }
        blocks.add(new Block(0, 1 - PIT_DEPTH, 0, Part.CACHE));
        return blocks;
    }

    private static void addPitColumn(List<Block> blocks, int dx, int dz, boolean wall) {
        blocks.add(new Block(dx, -PIT_DEPTH, dz, lining(dx, -PIT_DEPTH, dz)));
        for (int dy = 1 - PIT_DEPTH; dy <= 0; dy++) {
            blocks.add(new Block(dx, dy, dz, wall ? lining(dx, dy, dz) : Part.AIR));
        }
    }
}
