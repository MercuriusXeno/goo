package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.lunar.EldritchBuildings.Block;
import com.mercuriusxeno.goo.lunar.EldritchBuildings.Part;
import java.util.ArrayList;
import java.util.List;

/**
 * The designs of eldritch ground's four bunkers, each laid out facing south at offsets from the bunker's origin on the
 * ground's top, most of each sunk under it: a half-buried bunker, a bunker with a shaft, a breached bunker and a
 * bunker cluster.
 * decision eldritch-bunkers-come-as-buried-shaft-breached-and-cluster
 * decision eldritch-buildings-hold-loot-and-alien-tech-in-place
 */
public final class EldritchBunkers {

    /** A box bunker's walls reach this far east and west of its centre, and from its back to its front. */
    static final int BOX_REACH = 4;
    static final int BOX_BACK = -3;
    static final int BOX_FRONT = 1;
    /** A box bunker's floor, its rooms' lowest open course, and its thick roof standing a block over the ground. */
    public static final int BOX_FLOOR = -3;
    static final int ROOM_BOTTOM = -2;
    private static final int BOX_ROOF = 1;
    /** Its rooms' back row, where their caches stand, a cache at each side of its middle wall. */
    static final int CACHE_ROW = -2;
    static final int CACHE_EAST = 2;
    /** The half-buried bunker's door, west of its middle, and the ramp sloping down to it from the south. */
    static final int DOOR_EAST = -2;
    private static final int RAMP_FOOT = 4;
    /** The breached bunker's blown-open stretch of its front wall, and its rubble's reach out of the breach. */
    static final int BREACH_WEST = -1;
    static final int BREACH_EAST = 2;
    private static final int RUBBLE_REACH = 3;
    /** The shaft's rooms: floor, lowest open course, highest open course and ceiling; the shaft's column. */
    public static final int SHAFT_ROOM_FLOOR = -8;
    private static final int SHAFT_ROOM_BOTTOM = -7;
    private static final int SHAFT_ROOM_TOP = -6;
    private static final int SHAFT_ROOM_CEILING = -5;
    private static final int SHAFT_ROOM_REACH = 2;
    static final int SHAFT_COLUMN = -2;
    /** The up shaft stands on the shaft's column, the down shaft east of it, the hatch a block round both. */
    public static final int UP_SHAFT_EAST = 0;
    public static final int DOWN_SHAFT_EAST = 1;
    private static final int HATCH_WEST = UP_SHAFT_EAST - 1;
    private static final int HATCH_EAST = DOWN_SHAFT_EAST + 1;
    /** The hatch's roof, high enough over the ground for a rider to step out under it. */
    public static final int HATCH_ROOF = 3;
    /** The cluster's small bunkers stand at these corners from its centre, their floors and roofs. */
    static final int CLUSTER_CORNER = 3;
    private static final int SMALL_FLOOR = -3;
    private static final int SMALL_ROOF = 0;
    /** A cluster holds three or four small bunkers. */
    public static final int FEWEST_CLUSTER_BUNKERS = 3;
    public static final int MOST_CLUSTER_BUNKERS = 4;
    /** Each bunker's front, where its path starts, south of its origin. */
    private static final int BOX_PATH = RAMP_FOOT + 1;
    private static final int SHAFT_PATH = SHAFT_ROOM_REACH + 1;
    private static final int CLUSTER_PATH = CLUSTER_CORNER + 2;
    /** The corners a cluster's small bunkers stand at, in the order it fills them. */
    private static final int[][] CORNERS = {{-CLUSTER_CORNER, -CLUSTER_CORNER}, {CLUSTER_CORNER, -CLUSTER_CORNER},
        {CLUSTER_CORNER, CLUSTER_CORNER}, {-CLUSTER_CORNER, CLUSTER_CORNER}};
    /** A shaft's walls, a small bunker's walls and a trench's arms reach a block from their middle. */
    private static final int ARM = 1;
    private static final int EAST = 0;
    private static final int SOUTH = 1;
    /** Rolls a cluster's size apart from the rest of its building's rolls. */
    private static final long CLUSTER_SIZE = 0x2C1B3C6D0F8A9E57L;

    private EldritchBunkers() {
    }

    /**
     * The design of one bunker.
     *
     * @param varietal the bunker's varietal
     * @param seed     the building's seed, which sets a cluster's size
     * @return every block it lays, facing south
     */
    static List<Block> design(BuildingVarietal varietal, long seed) {
        return switch (varietal) {
            case BURIED -> box(false);
            case SHAFT -> shaft();
            case BREACHED -> box(true);
            default -> cluster(clusterBunkers(seed));
        };
    }

    /**
     * How far south of a bunker's origin the cell in front of it lies, where its path starts.
     *
     * @param varietal the bunker's varietal
     * @return the distance south, facing south
     */
    static int front(BuildingVarietal varietal) {
        return switch (varietal) {
            case SHAFT -> SHAFT_PATH;
            case CLUSTER -> CLUSTER_PATH;
            default -> BOX_PATH;
        };
    }

    /**
     * How many small bunkers a cluster holds: three or four, its seed setting which.
     *
     * @param seed the building's seed
     * @return the count
     */
    public static int clusterBunkers(long seed) {
        return (EldritchCityPlan.mix(seed ^ CLUSTER_SIZE, 0, 0) & 1L) == 0L ? FEWEST_CLUSTER_BUNKERS
                : MOST_CLUSTER_BUNKERS;
    }

    /**
     * A box bunker, low and thick-walled, sunk into the ground under a roof standing a block over it: two rooms either
     * side of a middle wall, a cache at each one's back. Whole, its door opens west of its middle onto a ramp sloping
     * down from the south; breached, its front wall lies blown open, its rooms exposed and rubble spilling out.
     *
     * @param breached whether its front wall is blown open
     * @return every block it lays
     */
    private static List<Block> box(boolean breached) {
        List<Block> blocks = new ArrayList<>();
        for (int dx = -BOX_REACH; dx <= BOX_REACH; dx++) {
            for (int dz = BOX_BACK; dz <= BOX_FRONT; dz++) {
                addBoxColumn(blocks, dx, dz, breached);
            }
        }
        blocks.add(new Block(-CACHE_EAST, ROOM_BOTTOM, CACHE_ROW, Part.CACHE));
        blocks.add(new Block(CACHE_EAST, ROOM_BOTTOM, CACHE_ROW, Part.CACHE));
        blocks.addAll(breached ? rubble() : ramp());
        return blocks;
    }

    /**
     * Adds one column of a box bunker: its floor, wall or room, and its roof.
     *
     * @param blocks   the bunker's blocks so far
     * @param dx       the column's offset east
     * @param dz       the column's offset south
     * @param breached whether its front wall is blown open
     */
    private static void addBoxColumn(List<Block> blocks, int dx, int dz, boolean breached) {
        boolean blown = breached && inBreach(dx, dz);
        blocks.add(new Block(dx, BOX_FLOOR, dz, Part.FLOOR));
        for (int dy = ROOM_BOTTOM; dy < BOX_ROOF; dy++) {
            blocks.add(new Block(dx, dy, dz, boxPart(dx, dz, dy, breached)));
        }
        blocks.add(new Block(dx, BOX_ROOF, dz, blown ? Part.AIR : Part.WALL));
    }

    private static Part boxPart(int dx, int dz, int dy, boolean breached) {
        boolean open = breached && inBreach(dx, dz) || isDoorway(dx, dz, dy, breached);
        return isBoxWall(dx, dz) && !open ? Part.WALL : Part.AIR;
    }

    private static boolean isBoxWall(int dx, int dz) {
        boolean eastWestOrMiddle = Math.abs(dx) == BOX_REACH || dx == 0;
        return eastWestOrMiddle || dz == BOX_BACK || dz == BOX_FRONT;
    }

    private static boolean inBreach(int dx, int dz) {
        return dz == BOX_FRONT && dx >= BREACH_WEST && dx <= BREACH_EAST;
    }

    private static boolean isDoorway(int dx, int dz, int dy, boolean breached) {
        boolean frontDoor = !breached && dx == DOOR_EAST && dz == BOX_FRONT;
        boolean middleDoor = dx == 0 && dz == BOX_FRONT - 1;
        return (frontDoor || middleDoor) && dy < 0;
    }

    /**
     * The ramp sloping down to a whole bunker's door from the ground south of it, a tile step a block lower each block
     * north, open to the sky.
     *
     * @return its blocks
     */
    private static List<Block> ramp() {
        List<Block> blocks = new ArrayList<>();
        for (int dz = BOX_FRONT + 1; dz <= RAMP_FOOT; dz++) {
            int step = BOX_FLOOR + dz - BOX_FRONT - 1;
            blocks.add(new Block(DOOR_EAST, step, dz, Part.FLOOR));
            for (int dy = step + 1; dy <= 0; dy++) {
                blocks.add(new Block(DOOR_EAST, dy, dz, Part.AIR));
            }
        }
        return blocks;
    }

    /**
     * The rubble a breached bunker spills: blocks of regolith and anorthosite heaped on the ground out of the breach.
     *
     * @return its blocks
     */
    private static List<Block> rubble() {
        List<Block> blocks = new ArrayList<>();
        for (int dx = BREACH_WEST; dx <= BREACH_EAST; dx++) {
            for (int dz = BOX_FRONT + 1; dz <= RUBBLE_REACH; dz++) {
                Part part = (dx + dz & 1) == 0 ? Part.REGOLITH : Part.ANORTHOSITE;
                blocks.add(new Block(dx, 1, dz, part));
            }
        }
        blocks.add(new Block(BREACH_WEST, ROOM_BOTTOM, BOX_FRONT - ARM, Part.REGOLITH));
        return blocks;
    }

    /**
     * A bunker with shafts: a small hatch of plain stone standing on the ground over two shafts side by side down into
     * two rooms under it, a middle wall between them, a cache in each. The up shaft's elevator lies in the rooms' floor
     * on a redstone block under it, lifting a rider to the hatch's roof, where its south side opens onto the ground;
     * the down shaft's elevator hangs in the hatch's roof under a redstone block over it, pushing a rider down to the
     * rooms' floor.
     * decision tall-eldritch-buildings-climb-by-elevator-shafts
     *
     * @return every block it lays
     */
    private static List<Block> shaft() {
        List<Block> blocks = new ArrayList<>();
        int roomEdge = SHAFT_ROOM_REACH + 1;
        for (int dx = -roomEdge; dx <= roomEdge; dx++) {
            for (int dz = -roomEdge; dz <= roomEdge; dz++) {
                addShaftRoomColumn(blocks, dx, dz, roomEdge);
            }
        }
        for (int dx = HATCH_WEST; dx <= HATCH_EAST; dx++) {
            for (int dz = SHAFT_COLUMN - ARM; dz <= SHAFT_COLUMN + ARM; dz++) {
                addHatchColumn(blocks, dx, dz);
            }
        }
        blocks.add(new Block(UP_SHAFT_EAST, SHAFT_ROOM_FLOOR - 1, SHAFT_COLUMN, Part.REDSTONE_BLOCK));
        blocks.add(new Block(UP_SHAFT_EAST, SHAFT_ROOM_FLOOR, SHAFT_COLUMN, Part.ELEVATOR_UP));
        blocks.add(new Block(DOWN_SHAFT_EAST, HATCH_ROOF, SHAFT_COLUMN, Part.ELEVATOR_DOWN));
        blocks.add(new Block(DOWN_SHAFT_EAST, HATCH_ROOF + 1, SHAFT_COLUMN, Part.REDSTONE_BLOCK));
        blocks.add(new Block(-SHAFT_ROOM_REACH, SHAFT_ROOM_BOTTOM, -SHAFT_ROOM_REACH, Part.CACHE));
        blocks.add(new Block(SHAFT_ROOM_REACH, SHAFT_ROOM_BOTTOM, SHAFT_ROOM_REACH, Part.CACHE));
        return blocks;
    }

    /**
     * Adds one column of the shaft bunker's hatch, from the rooms' ceiling up to its roof: plain stone round its two
     * shafts, open down the shafts, and open on its south side over the ground beside them.
     *
     * @param blocks the bunker's blocks so far
     * @param dx     the column's offset east
     * @param dz     the column's offset south
     */
    private static void addHatchColumn(List<Block> blocks, int dx, int dz) {
        for (int dy = SHAFT_ROOM_CEILING; dy < HATCH_ROOF; dy++) {
            blocks.add(new Block(dx, dy, dz, hatchPart(dx, dy, dz)));
        }
        blocks.add(new Block(dx, HATCH_ROOF, dz, Part.WALL));
    }

    private static Part hatchPart(int dx, int dy, int dz) {
        if (dx != UP_SHAFT_EAST && dx != DOWN_SHAFT_EAST) {
            return Part.WALL;
        }
        boolean shaft = dz == SHAFT_COLUMN;
        boolean opening = dz == SHAFT_COLUMN + ARM && dy > 0;
        return shaft || opening ? Part.AIR : Part.WALL;
    }

    /**
     * Adds one column of the shaft bunker's rooms: their tile floor, plain stone walls and the middle wall's door, the
     * open rooms, and the ceiling, which the shaft comes down through.
     *
     * @param blocks   the bunker's blocks so far
     * @param dx       the column's offset east
     * @param dz       the column's offset south
     * @param roomEdge the rooms' walls' reach from their centre
     */
    private static void addShaftRoomColumn(List<Block> blocks, int dx, int dz, int roomEdge) {
        Part room = isShaftRoomWall(dx, dz, roomEdge) ? Part.WALL : Part.AIR;
        blocks.add(new Block(dx, SHAFT_ROOM_FLOOR, dz, Part.FLOOR));
        for (int dy = SHAFT_ROOM_BOTTOM; dy <= SHAFT_ROOM_TOP; dy++) {
            blocks.add(new Block(dx, dy, dz, room));
        }
        blocks.add(new Block(dx, SHAFT_ROOM_CEILING, dz, Part.WALL));
    }

    private static boolean isShaftRoomWall(int dx, int dz, int roomEdge) {
        boolean outer = Math.abs(dx) == roomEdge || Math.abs(dz) == roomEdge;
        return outer || dz == 0 && dx != 0;
    }

    /**
     * A bunker cluster: three or four small bunkers at its corners, each a room under a flat roof of plain stone,
     * linked by trenches cut into the ground, a tile floor at their foot, along its middle row east to west and up and
     * down its east and west sides to each bunker's door.
     *
     * @param bunkers how many small bunkers it holds
     * @return every block it lays
     */
    private static List<Block> cluster(int bunkers) {
        List<Block> blocks = new ArrayList<>();
        for (int bunker = 0; bunker < bunkers; bunker++) {
            addSmallBunker(blocks, CORNERS[bunker][EAST], CORNERS[bunker][SOUTH]);
        }
        for (int dx = -CLUSTER_CORNER; dx <= CLUSTER_CORNER; dx++) {
            addTrench(blocks, dx, 0);
        }
        addTrench(blocks, -CLUSTER_CORNER, -ARM);
        addTrench(blocks, CLUSTER_CORNER, -ARM);
        addTrench(blocks, -CLUSTER_CORNER, ARM);
        addTrench(blocks, CLUSTER_CORNER, ARM);
        return blocks;
    }

    /**
     * Adds one small bunker round a corner: a room a block across and two high, walled in plain stone under a flat
     * roof, its door opening toward the cluster's middle row.
     *
     * @param blocks the cluster's blocks so far
     * @param cx     the bunker's room's offset east
     * @param cz     the bunker's room's offset south
     */
    private static void addSmallBunker(List<Block> blocks, int cx, int cz) {
        int doorZ = cz - Integer.signum(cz);
        for (int dx = cx - ARM; dx <= cx + ARM; dx++) {
            for (int dz = cz - ARM; dz <= cz + ARM; dz++) {
                boolean door = dx == cx && dz == doorZ;
                addSmallBunkerColumn(blocks, dx, dz, door || dx == cx && dz == cz, door);
            }
        }
    }

    private static void addSmallBunkerColumn(List<Block> blocks, int dx, int dz, boolean open, boolean door) {
        blocks.add(new Block(dx, SMALL_FLOOR, dz, Part.FLOOR));
        for (int dy = SMALL_FLOOR + 1; dy < SMALL_ROOF; dy++) {
            blocks.add(new Block(dx, dy, dz, open ? Part.AIR : Part.WALL));
        }
        blocks.add(new Block(dx, SMALL_ROOF, dz, door ? Part.AIR : Part.WALL));
    }

    private static void addTrench(List<Block> blocks, int dx, int dz) {
        blocks.add(new Block(dx, SMALL_FLOOR, dz, Part.FLOOR));
        for (int dy = SMALL_FLOOR + 1; dy <= 0; dy++) {
            blocks.add(new Block(dx, dy, dz, Part.AIR));
        }
    }
}
