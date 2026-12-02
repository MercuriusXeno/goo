package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.lunar.EldritchBuildings.Block;
import com.mercuriusxeno.goo.lunar.EldritchBuildings.Part;
import java.util.ArrayList;
import java.util.List;

/**
 * The designs of eldritch ground's four towers, each laid out facing south with its floor on the ground's top, at
 * offsets from the tower's origin: a watchtower, a ruined tower, a beacon tower and twin towers.
 * decision eldritch-towers-come-as-watch-ruined-beacon-and-twin
 */
public final class EldritchTowers {

    /** A watchtower stands 12 to 18 blocks high, its seed setting where. */
    public static final int SHORTEST_WATCH = 12;
    public static final int TALLEST_WATCH = 18;
    /** A square tower's walls reach this far round its centre: five across, a three by three room inside. */
    static final int TOWER_REACH = 2;
    private static final int ROOM_REACH = TOWER_REACH - 1;
    /** The watchtower's lookout floor lies this far under its roof, its windows a course over the floor. */
    public static final int LOOKOUT_DEPTH = 4;
    private static final int WINDOW_OVER_FLOOR = 2;
    /** A door's height in a tower's south face. */
    private static final int DOOR_HEIGHT = 2;
    /** The stair winds round the newel at the tower's centre, a step up each turn of a cell. */
    public static final int[][] STAIR_CELLS = {{-1, 1}, {-1, 0}, {-1, -1}, {0, -1}, {1, -1}, {1, 0}, {1, 1}, {0, 1}};
    private static final int EAST = 0;
    private static final int SOUTH = 1;
    /** The ruined tower: its walls' standing height, and where its fallen upper floors lie round it. */
    static final int RUIN_STANDING = 6;
    public static final int[][] FALLEN = {{-4, 1}, {-3, 3}, {3, -3}, {4, 0}, {3, 3}, {0, -4}, {-4, -2}};
    /** The beacon tower: three by three, its shaft's top and its crown. */
    private static final int BEACON_REACH = 1;
    public static final int BEACON_SHAFT_TOP = 10;
    /** The twin towers: their centres east and west of the origin, their height and their bridge's course. */
    public static final int TWIN_OUT = 3;
    private static final int TWIN_REACH = 1;
    public static final int TWIN_TOP = 12;
    public static final int BRIDGE_COURSE = 9;
    /** Each twin's down shaft stands behind its south door, its up shaft north of it, its back wall north of both. */
    public static final int DOWN_SHAFT_SOUTH = 0;
    public static final int UP_SHAFT_SOUTH = -1;
    private static final int TWIN_NORTH = UP_SHAFT_SOUTH - 1;
    /** The course under a twin's floor, where its up shaft's redstone block lies. */
    private static final int UNDER_FLOOR = -1;
    /** Each tower's front, where its path starts, south of its origin. */
    private static final int SQUARE_FRONT = TOWER_REACH + 1;
    private static final int RUIN_FRONT = TOWER_REACH + 3;
    private static final int NARROW_FRONT = BEACON_REACH + 1;
    /** Rolls a watchtower's height apart from the rest of its building's rolls. */
    private static final long WATCH_HEIGHT = 0x4F1BBCDCBFA53E0AL;

    private EldritchTowers() {
    }

    /**
     * The design of one tower.
     *
     * @param varietal the tower's varietal
     * @param seed     the building's seed, which sets a watchtower's height
     * @return every block it lays, facing south
     */
    static List<Block> design(BuildingVarietal varietal, long seed) {
        return switch (varietal) {
            case WATCH -> watch(watchHeight(seed));
            case RUINED_TOWER -> ruined();
            case BEACON_TOWER -> beacon();
            default -> twins();
        };
    }

    /**
     * How far south of a tower's origin the cell in front of its door lies, where its path starts.
     *
     * @param varietal the tower's varietal
     * @return the distance south, facing south
     */
    static int front(BuildingVarietal varietal) {
        return switch (varietal) {
            case RUINED_TOWER -> RUIN_FRONT;
            case BEACON_TOWER -> NARROW_FRONT;
            default -> SQUARE_FRONT;
        };
    }

    /**
     * A watchtower's height over the ground's top, its roof included: 12 to 18 blocks.
     *
     * @param seed the building's seed
     * @return the height
     */
    public static int watchHeight(long seed) {
        int span = TALLEST_WATCH - SHORTEST_WATCH + 1;
        return SHORTEST_WATCH + (int) Math.floorMod(EldritchCityPlan.mix(seed ^ WATCH_HEIGHT, 0, 0), (long) span);
    }

    /**
     * A watchtower: walls of plain stone five by five, a door in the south face, a tile stair winding up round an alien
     * pillar newel to a lookout floor four blocks under the roof, windows round the lookout and a small cache on its
     * floor.
     *
     * @param height the tower's height over the ground's top
     * @return every block it lays
     */
    private static List<Block> watch(int height) {
        List<Block> blocks = new ArrayList<>();
        int lookout = height - LOOKOUT_DEPTH;
        for (int dx = -TOWER_REACH; dx <= TOWER_REACH; dx++) {
            for (int dz = -TOWER_REACH; dz <= TOWER_REACH; dz++) {
                addWatchColumn(blocks, dx, dz, height, lookout);
            }
        }
        for (int step = 1; step < lookout; step++) {
            int[] cell = stairCell(step);
            blocks.add(new Block(cell[EAST], step, cell[SOUTH], Part.FLOOR));
        }
        blocks.add(new Block(0, lookout + 1, 0, Part.CACHE));
        return blocks;
    }

    /**
     * Adds one column of a watchtower: its floor, its wall with its door and windows, the newel at its centre, the
     * lookout floor with the stair's last cell open through it, and its roof.
     *
     * @param blocks  the tower's blocks so far
     * @param dx      the column's offset east
     * @param dz      the column's offset south
     * @param height  the tower's height
     * @param lookout the lookout floor's course
     */
    private static void addWatchColumn(List<Block> blocks, int dx, int dz, int height, int lookout) {
        boolean wall = Math.abs(dx) == TOWER_REACH || Math.abs(dz) == TOWER_REACH;
        blocks.add(new Block(dx, 0, dz, Part.FLOOR));
        for (int dy = 1; dy < height; dy++) {
            blocks.add(new Block(dx, dy, dz, watchPart(wall, dx, dy, dz, lookout)));
        }
        blocks.add(new Block(dx, height, dz, Part.WALL));
    }

    private static Part watchPart(boolean wall, int dx, int dy, int dz, int lookout) {
        if (wall) {
            return isOpening(dx, dy, dz, lookout) ? Part.AIR : Part.WALL;
        }
        if (isNewel(dx, dy, dz, lookout)) {
            return Part.PILLAR;
        }
        return dy == lookout && !isStairHole(dx, dz, lookout) ? Part.FLOOR : Part.AIR;
    }

    private static boolean isNewel(int dx, int dy, int dz, int lookout) {
        return dx == 0 && dz == 0 && dy < lookout;
    }

    private static boolean isStairHole(int dx, int dz, int lookout) {
        int[] last = stairCell(lookout - 1);
        return dx == last[EAST] && dz == last[SOUTH];
    }

    /**
     * The cell a step of the watchtower's stair stands on, winding round the newel a cell a step.
     *
     * @param step the step, its course over the floor
     * @return the cell's offsets east and south
     */
    public static int[] stairCell(int step) {
        return STAIR_CELLS[(step - 1) % STAIR_CELLS.length];
    }

    private static boolean isOpening(int dx, int dy, int dz, int lookout) {
        boolean middle = dx == 0 || dz == 0;
        boolean door = dx == 0 && dz == TOWER_REACH && dy <= DOOR_HEIGHT;
        return door || middle && dy == lookout + WINDOW_OVER_FLOOR;
    }

    /**
     * A ruined tower: the lower half of a five by five tower of plain stone, open to the sky, its door in the south
     * face, the blocks of its fallen upper floors lying round it on the ground.
     *
     * @return every block it lays
     */
    private static List<Block> ruined() {
        List<Block> blocks = new ArrayList<>();
        for (int dx = -TOWER_REACH; dx <= TOWER_REACH; dx++) {
            for (int dz = -TOWER_REACH; dz <= TOWER_REACH; dz++) {
                addRuinColumn(blocks, dx, dz);
            }
        }
        for (int[] fallen : FALLEN) {
            blocks.add(new Block(fallen[EAST], 1, fallen[SOUTH], (fallen[EAST] & 1) == 0 ? Part.WALL : Part.FLOOR));
        }
        return blocks;
    }

    private static void addRuinColumn(List<Block> blocks, int dx, int dz) {
        blocks.add(new Block(dx, 0, dz, Part.FLOOR));
        for (int dy = 1; dy <= RUIN_STANDING; dy++) {
            boolean wall = isRim(dx, dz) && !isSouthDoor(dx, dy, dz, TOWER_REACH);
            blocks.add(new Block(dx, dy, dz, wall ? Part.WALL : Part.AIR));
        }
    }

    private static boolean isRim(int dx, int dz) {
        return Math.abs(dx) == TOWER_REACH || Math.abs(dz) == TOWER_REACH;
    }

    private static boolean isSouthDoor(int dx, int dy, int dz, int southWall) {
        return dx == 0 && dz == southWall && dy <= DOOR_HEIGHT;
    }

    /**
     * A beacon tower: a shaft of plain stone three by three crowned with a ring of tile and a light beacon standing
     * switched on at its top, lighting the ground round it.
     *
     * @return every block it lays
     */
    private static List<Block> beacon() {
        List<Block> blocks = new ArrayList<>();
        for (int dx = -BEACON_REACH; dx <= BEACON_REACH; dx++) {
            for (int dz = -BEACON_REACH; dz <= BEACON_REACH; dz++) {
                for (int dy = 0; dy <= BEACON_SHAFT_TOP; dy++) {
                    blocks.add(new Block(dx, dy, dz, dy == BEACON_SHAFT_TOP ? Part.TRIM : Part.WALL));
                }
            }
        }
        blocks.add(new Block(0, BEACON_SHAFT_TOP + 1, 0, Part.BEACON));
        return blocks;
    }

    /**
     * Twin towers: two towers of plain stone three blocks across and four deep east and west of the origin, each
     * holding two shafts side by side from a door in its south face, joined by a tile bridge two blocks wide between
     * their upper floors.
     *
     * @return every block it lays
     */
    private static List<Block> twins() {
        List<Block> blocks = new ArrayList<>();
        addTwin(blocks, -TWIN_OUT);
        addTwin(blocks, TWIN_OUT);
        for (int dx = -TWIN_OUT + TWIN_REACH + 1; dx < TWIN_OUT - TWIN_REACH; dx++) {
            blocks.add(new Block(dx, BRIDGE_COURSE, DOWN_SHAFT_SOUTH, Part.FLOOR));
            blocks.add(new Block(dx, BRIDGE_COURSE, UP_SHAFT_SOUTH, Part.FLOOR));
        }
        return blocks;
    }

    /**
     * Adds one twin: three blocks across and four deep of plain stone, a door south. Inside stand two shafts side by
     * side, each open from the floor to the roof and onto the bridge through a doorway over it. The down shaft, behind
     * the door, hangs its elevator in the roof under a redstone block over it; the up shaft, north of it, lays its
     * elevator in the floor on a redstone block under it, lifting a rider to the roof beside the bridge's doorway.
     * decision tall-eldritch-buildings-climb-by-elevator-shafts
     *
     * @param blocks the towers' blocks so far
     * @param east   the twin's centre's offset east of the origin
     */
    private static void addTwin(List<Block> blocks, int east) {
        int towardBridge = east - Integer.signum(east) * TWIN_REACH;
        for (int dx = east - TWIN_REACH; dx <= east + TWIN_REACH; dx++) {
            for (int dz = TWIN_NORTH; dz <= TWIN_REACH; dz++) {
                addTwinColumn(blocks, dx, dz, east, towardBridge);
            }
        }
        blocks.add(new Block(east, UNDER_FLOOR, UP_SHAFT_SOUTH, Part.REDSTONE_BLOCK));
        blocks.add(new Block(east, 0, UP_SHAFT_SOUTH, Part.ELEVATOR_UP));
        blocks.add(new Block(east, TWIN_TOP, DOWN_SHAFT_SOUTH, Part.ELEVATOR_DOWN));
        blocks.add(new Block(east, TWIN_TOP + 1, DOWN_SHAFT_SOUTH, Part.REDSTONE_BLOCK));
    }

    private static void addTwinColumn(List<Block> blocks, int dx, int dz, int east, int towardBridge) {
        blocks.add(new Block(dx, 0, dz, Part.FLOOR));
        for (int dy = 1; dy < TWIN_TOP; dy++) {
            blocks.add(new Block(dx, dy, dz, twinPart(dx, dy, dz, east, towardBridge)));
        }
        blocks.add(new Block(dx, TWIN_TOP, dz, Part.WALL));
    }

    private static Part twinPart(int dx, int dy, int dz, int east, int towardBridge) {
        if (dx == east && isShaft(dz)) {
            return Part.AIR;
        }
        boolean door = isSouthDoor(dx - east, dy, dz, TWIN_REACH);
        return door || isBridgeDoor(dx, dy, dz, towardBridge) ? Part.AIR : Part.WALL;
    }

    private static boolean isShaft(int dz) {
        return dz == DOWN_SHAFT_SOUTH || dz == UP_SHAFT_SOUTH;
    }

    private static boolean isBridgeDoor(int dx, int dy, int dz, int towardBridge) {
        boolean overTheBridge = dy > BRIDGE_COURSE && dy <= BRIDGE_COURSE + DOOR_HEIGHT;
        return dx == towardBridge && isShaft(dz) && overTheBridge;
    }
}
