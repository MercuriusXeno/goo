package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.lunar.EldritchBuildings.Block;
import com.mercuriusxeno.goo.lunar.EldritchBuildings.Part;
import java.util.ArrayList;
import java.util.List;

/**
 * The designs of eldritch ground's four warehouses, each laid out facing south with its floor on the ground's top, at
 * offsets from the warehouse's origin: a storage hall, a collapsed warehouse, a tech depot and a loading yard. The
 * hall, the collapsed warehouse and the yard are wide, reaching east over the lot east of their own.
 * decision eldritch-warehouses-come-as-hall-collapsed-depot-and-yard
 * decision eldritch-buildings-hold-loot-and-alien-tech-in-place
 */
public final class EldritchWarehouses {

    /** The storage hall's walls: 25 blocks west to east from a block west of its origin, 11 north to south. */
    public static final int HALL_WEST = -5;
    public static final int HALL_EAST = 19;
    public static final int HALL_REACH = 5;
    /** The hall's walls stand four courses, its roof the course over them. */
    static final int HALL_WALL_TOP = 4;
    /** The hall's shelving runs in two rows north and south of its middle, posts every four blocks along them. */
    public static final int SHELF_ROW = 2;
    private static final int POST_EVERY = 4;
    private static final int SHELF_WEST = -3;
    private static final int SHELF_EAST = 17;
    /** The courses a shelf's boards stand on, and the course its crates sit on between them. */
    private static final int BOTTOM_SHELF = 1;
    static final int CRATE_COURSE = 2;
    private static final int TOP_SHELF = 3;
    /** The hall's large caches sit on its shelves at these offsets east, in both rows. */
    public static final int[] HALL_CACHES_EAST = {-1, 7, 11};
    /** The collapsed warehouse's caches lie buried under rubble at these offsets east and south. */
    public static final int[][] BURIED_CACHES = {{1, 0}, {8, -2}, {14, 2}};
    /** The collapsed warehouse's walls stand broken over this course where their place along the rim says. */
    private static final int BROKEN_FROM = 3;
    private static final int BREAK_EVERY = 3;
    /** The tech depot's walls, three courses high under a roof, nine by seven. */
    static final int DEPOT_REACH_EAST = 4;
    static final int DEPOT_REACH_SOUTH = 3;
    private static final int DEPOT_WALL_TOP = 3;
    /** The depot's rack along its north wall, its tech standing on it at every other block. */
    static final int RACK_ROW = -2;
    /** The depot's light beacons stand on its floor at these offsets east, a block south of its middle. */
    public static final int[] DEPOT_BEACONS_EAST = {-2, 2};
    /** The loading yard's hall, eleven by nine, and its walled yard east of it. */
    static final int YARD_HALL_REACH_EAST = 5;
    static final int YARD_HALL_REACH_SOUTH = 4;
    public static final int YARD_EAST = 19;
    public static final int YARD_REACH = 5;
    private static final int YARD_WALL_TOP = 2;
    /** The yard's crate stacks and its broken machinery, at offsets east and south. */
    static final int[][] YARD_CRATES = {{9, -3}, {13, 3}};
    private static final int[][] YARD_SEALED = {{11, -3}, {11, 3}};
    static final int[][] YARD_MACHINES = {{16, -2}, {16, 2}};
    /** A door's height, and each warehouse's front, where its path starts, south of its origin. */
    private static final int DOOR_HEIGHT = 2;
    private static final int HALL_FRONT = HALL_REACH + 1;
    private static final int DEPOT_FRONT = DEPOT_REACH_SOUTH + 1;
    private static final int YARD_FRONT = YARD_HALL_REACH_SOUTH + 1;
    private static final int EAST = 0;
    private static final int SOUTH = 1;
    /** A doorway or an opening reaches a block either side of its middle. */
    private static final int NARROW = 1;

    private EldritchWarehouses() {
    }

    /**
     * The design of one warehouse.
     *
     * @param varietal the warehouse's varietal
     * @return every block it lays, facing south
     */
    static List<Block> design(BuildingVarietal varietal) {
        return switch (varietal) {
            case HALL -> hall();
            case COLLAPSED -> collapsed();
            case DEPOT -> depot();
            default -> yard();
        };
    }

    /**
     * How far south of a warehouse's origin the cell in front of its door lies, where its path starts.
     *
     * @param varietal the warehouse's varietal
     * @return the distance south, facing south
     */
    static int front(BuildingVarietal varietal) {
        return switch (varietal) {
            case DEPOT -> DEPOT_FRONT;
            case YARD -> YARD_FRONT;
            default -> HALL_FRONT;
        };
    }

    /**
     * A storage hall: a long hall of plain stone with its door in the south wall, two rows of shelving down its length,
     * posts of alien pillar holding tile boards, sealed glyph crates and large caches on them.
     *
     * @return every block it lays
     */
    private static List<Block> hall() {
        List<Block> blocks = box(HALL_WEST, HALL_EAST, HALL_REACH, HALL_WALL_TOP, true);
        for (int row : new int[]{-SHELF_ROW, SHELF_ROW}) {
            for (int dx = SHELF_WEST; dx <= SHELF_EAST; dx++) {
                addShelfColumn(blocks, dx, row);
            }
            for (int east : HALL_CACHES_EAST) {
                blocks.add(new Block(east, CRATE_COURSE, row, Part.LARGE_CACHE));
            }
        }
        return blocks;
    }

    private static void addShelfColumn(List<Block> blocks, int dx, int row) {
        if (Math.floorMod(dx - SHELF_WEST, POST_EVERY) == 0) {
            for (int dy = BOTTOM_SHELF; dy <= TOP_SHELF; dy++) {
                blocks.add(new Block(dx, dy, row, Part.PILLAR));
            }
            return;
        }
        blocks.add(new Block(dx, BOTTOM_SHELF, row, Part.FLOOR));
        blocks.add(new Block(dx, CRATE_COURSE, row, Part.TRIM));
        blocks.add(new Block(dx, TOP_SHELF, row, Part.FLOOR));
    }

    /**
     * A collapsed warehouse: the storage hall's walls with no roof, broken away over their lowest courses along stretches
     * of the rim, three large caches buried under mounds of rubble on its floor.
     *
     * @return every block it lays
     */
    private static List<Block> collapsed() {
        List<Block> blocks = new ArrayList<>();
        for (Block block : box(HALL_WEST, HALL_EAST, HALL_REACH, HALL_WALL_TOP, false)) {
            boolean broken = block.part() == Part.WALL && block.dy() >= BROKEN_FROM
                    && Math.floorMod(block.dx() + block.dz(), BREAK_EVERY) == 0;
            blocks.add(broken ? new Block(block.dx(), block.dy(), block.dz(), Part.AIR) : block);
        }
        for (int[] cache : BURIED_CACHES) {
            addRubbleMound(blocks, cache[EAST], cache[SOUTH]);
        }
        return blocks;
    }

    /**
     * Adds a mound of rubble heaped over a large cache: diorite and anorthosite round it and over it, two courses high.
     *
     * @param blocks the warehouse's blocks so far
     * @param cx     the cache's offset east
     * @param cz     the cache's offset south
     */
    private static void addRubbleMound(List<Block> blocks, int cx, int cz) {
        for (int dx = cx - NARROW; dx <= cx + NARROW; dx++) {
            for (int dz = cz - NARROW; dz <= cz + NARROW; dz++) {
                Part rubble = (dx + dz & 1) == 0 ? Part.DIORITE : Part.ANORTHOSITE;
                blocks.add(new Block(dx, 1, dz, dx == cx && dz == cz ? Part.LARGE_CACHE : rubble));
                blocks.add(new Block(dx, CRATE_COURSE, dz, rubble));
            }
        }
    }

    /**
     * A tech depot: a hall of plain stone nine by seven, a rack along its north wall holding the building's alien tech at
     * every other block, and light beacons standing on its floor, all switched on.
     *
     * @return every block it lays
     */
    private static List<Block> depot() {
        List<Block> blocks = box(-DEPOT_REACH_EAST, DEPOT_REACH_EAST, DEPOT_REACH_SOUTH, DEPOT_WALL_TOP, true);
        for (int dx = -DEPOT_REACH_EAST + 1; dx < DEPOT_REACH_EAST; dx++) {
            blocks.add(new Block(dx, 1, RACK_ROW, Part.WALL));
            if ((dx & 1) == 1) {
                blocks.add(new Block(dx, CRATE_COURSE, RACK_ROW, Part.TECH));
            }
        }
        for (int east : DEPOT_BEACONS_EAST) {
            blocks.add(new Block(east, 1, 1, Part.BEACON));
        }
        return blocks;
    }

    /**
     * A loading yard: a smaller hall of plain stone opening through its east wall onto a yard walled two courses high,
     * crates stacked in it, sealed glyph crates beside them, and broken alien machinery.
     *
     * @return every block it lays
     */
    private static List<Block> yard() {
        List<Block> blocks = new ArrayList<>();
        for (Block block : box(-YARD_HALL_REACH_EAST, YARD_HALL_REACH_EAST, YARD_HALL_REACH_SOUTH, DEPOT_WALL_TOP, true)) {
            blocks.add(isYardOpening(block) ? new Block(block.dx(), block.dy(), block.dz(), Part.AIR) : block);
        }
        for (int dx = YARD_HALL_REACH_EAST + 1; dx <= YARD_EAST; dx++) {
            for (int dz = -YARD_REACH; dz <= YARD_REACH; dz++) {
                addYardColumn(blocks, dx, dz);
            }
        }
        addYardStock(blocks);
        return blocks;
    }

    /**
     * Adds what the loading yard holds: crates stacked two high, sealed glyph crates beside them, broken machinery.
     *
     * @param blocks the warehouse's blocks so far
     */
    private static void addYardStock(List<Block> blocks) {
        for (int[] crate : YARD_CRATES) {
            blocks.add(new Block(crate[EAST], 1, crate[SOUTH], Part.CACHE));
            blocks.add(new Block(crate[EAST], CRATE_COURSE, crate[SOUTH], Part.CACHE));
        }
        for (int[] sealed : YARD_SEALED) {
            blocks.add(new Block(sealed[EAST], 1, sealed[SOUTH], Part.TRIM));
        }
        for (int[] machine : YARD_MACHINES) {
            blocks.add(new Block(machine[EAST], 1, machine[SOUTH], Part.TECH));
        }
    }

    private static boolean isYardOpening(Block block) {
        boolean eastWallMiddle = block.dx() == YARD_HALL_REACH_EAST && Math.abs(block.dz()) <= NARROW;
        return eastWallMiddle && block.dy() > 0 && block.dy() <= DOOR_HEIGHT;
    }

    private static void addYardColumn(List<Block> blocks, int dx, int dz) {
        boolean rim = dx == YARD_EAST || Math.abs(dz) == YARD_REACH;
        for (int dy = 1; dy <= YARD_WALL_TOP; dy++) {
            blocks.add(new Block(dx, dy, dz, rim ? Part.WALL : Part.AIR));
        }
    }

    /**
     * A hall's box: a tile floor, walls of plain stone round open air with a door in the middle of the south wall, and a
     * roof of plain stone over the walls where the hall has one.
     *
     * @param west    the west wall's offset
     * @param east    the east wall's offset
     * @param reach   the north and south walls' offset from the middle
     * @param wallTop the walls' highest course
     * @param roofed  whether a roof stands over the walls
     * @return the box's blocks
     */
    private static List<Block> box(int west, int east, int reach, int wallTop, boolean roofed) {
        List<Block> blocks = new ArrayList<>();
        for (int dx = west; dx <= east; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                boolean rim = dx == west || dx == east || Math.abs(dz) == reach;
                addBoxColumn(blocks, dx, dz, rim, isDoorColumn(dx, dz, reach), wallTop);
                blocks.add(new Block(dx, wallTop + 1, dz, roofed ? Part.WALL : Part.AIR));
            }
        }
        return blocks;
    }

    private static boolean isDoorColumn(int dx, int dz, int reach) {
        return dz == reach && dx >= 0 && dx <= NARROW;
    }

    private static void addBoxColumn(List<Block> blocks, int dx, int dz, boolean rim, boolean door, int wallTop) {
        blocks.add(new Block(dx, 0, dz, Part.FLOOR));
        for (int dy = 1; dy <= wallTop; dy++) {
            boolean doorway = door && dy <= DOOR_HEIGHT;
            blocks.add(new Block(dx, dy, dz, rim && !doorway ? Part.WALL : Part.AIR));
        }
    }
}
