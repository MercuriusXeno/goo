package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.block.alientech.ElevatorColumn;
import com.mercuriusxeno.goo.lunar.EldritchBuildings.Block;
import com.mercuriusxeno.goo.lunar.EldritchBuildings.Part;
import java.util.ArrayList;
import java.util.List;

/**
 * The designs of eldritch ground's four spires, each laid out facing south with its foot on the ground's top, at
 * offsets from the spire's origin: a hollow spire, a thorn spire, a split spire and a fallen spire.
 * decision eldritch-spires-come-as-hollow-thorn-split-and-fallen
 * decision eldritch-buildings-hold-loot-and-alien-tech-in-place
 */
public final class EldritchSpires {

    /**
     * A hollow spire stands 30 to 50 blocks high, its seed setting where: the tallest of the spires, only the cathedrals'
     * spires rising over it.
     */
    public static final int SHORTEST_HOLLOW = 30;
    public static final int TALLEST_HOLLOW = 50;
    /**
     * Its heights step by the blocks an elevator's level reaches, so its chamber floor's rise over the up elevator is
     * a whole number of levels.
     * decision building-shaft-heights-are-increments-of-four
     */
    private static final int HEIGHT_STEP = ElevatorColumn.BLOCKS_PER_LEVEL;
    /** A hollow spire's walls reach this far round its centre, its open shaft a block less. */
    static final int HOLLOW_REACH = 2;
    private static final int SHAFT_REACH = HOLLOW_REACH - 1;
    /** Its top chamber's floor lies this far under its roof, the shafts rising through it to the chamber. */
    static final int CHAMBER_DEPTH = 4;
    /** Its up shaft stands against the north wall, its down shaft beside it to the west. */
    private static final int UP_SHAFT_EAST = 0;
    private static final int DOWN_SHAFT_EAST = -1;
    /** Its door's height in its south face. */
    private static final int DOOR_HEIGHT = 2;
    /** The thorn: its height, and the courses at which it narrows from three by three to a cross and to a point. */
    static final int THORN_HEIGHT = 16;
    private static final int THORN_CROSS_FROM = 5;
    /**
     * The point starts on the course the curve steps east, so its first block rests on the cross arm under it, face to
     * face, and the thorn still narrows course by course.
     * decision eldritch-spires-come-as-hollow-thorn-split-and-fallen
     */
    private static final int THORN_POINT_FROM = 12;
    /** The thorn curves a block east every this many courses. */
    private static final int THORN_CURVE = 4;
    /** The split spire's trunk height, its prongs' height over it and how far each leans out over that. */
    static final int TRUNK_HEIGHT = 6;
    private static final int PRONG_HEIGHT = 8;
    private static final int PRONG_LEAN_EVERY = 3;
    /** A split spire forks into two or three prongs. */
    public static final int FEWEST_PRONGS = 2;
    public static final int MOST_PRONGS = 3;
    /** The fallen spire: its stump's height, and its length lying east of the stump along the ground. */
    private static final int STUMP_HEIGHT = 3;
    public static final int FALLEN_LENGTH = 8;
    /** The fallen spire's stump stands west of its origin, so the length lying east of it keeps inside its lot. */
    public static final int STUMP_EAST = -4;
    /** The fallen spire lies three blocks high over the ground, its hollow heart the middle course. */
    private static final int FALLEN_TOP = 3;
    private static final int FALLEN_HEART = 2;
    /** Every third course along the fallen spire is a room broken open to the sky. */
    private static final int ROOM_EVERY = 3;
    /** Each spire's front, where its path starts, south of its origin. */
    private static final int SPIRE_FRONT = HOLLOW_REACH + 1;
    /** A narrow part reaches a block round its middle. */
    private static final int NARROW = 1;
    /** Rolls a hollow spire's height and a split spire's prongs apart from the rest of its building's rolls. */
    private static final long HOLLOW_HEIGHT = 0x7C3F1B2E5D4A6980L;
    private static final long PRONGS = 0x1E2D3C4B5A697887L;
    /** The ways a split spire's prongs lean, east, west and north, in the order it fills them. */
    private static final int[][] LEANS = {{1, 0}, {-1, 0}, {0, -1}};
    private static final int EAST = 0;
    private static final int SOUTH = 1;

    private EldritchSpires() {
    }

    /**
     * The design of one spire.
     *
     * @param varietal the spire's varietal
     * @param seed     the building's seed, which sets a hollow spire's height and a split spire's prongs
     * @return every block it lays, facing south
     */
    static List<Block> design(BuildingVarietal varietal, long seed) {
        return switch (varietal) {
            case HOLLOW -> hollow(hollowHeight(seed));
            case THORN -> thorn();
            case SPLIT -> split(prongs(seed));
            default -> fallen();
        };
    }

    /**
     * How far south of a spire's origin the cell in front of it lies, where its path starts.
     *
     * @return the distance south, facing south
     */
    static int front() {
        return SPIRE_FRONT;
    }

    /**
     * A hollow spire's height over the ground's top, its roof included: within 30 to 50 blocks, at a height whose
     * chamber floor rises a multiple of 4 over its up elevator's top face, so the elevator's reach meets that floor.
     * decision building-shaft-heights-are-increments-of-four
     *
     * @param seed the building's seed
     * @return the height
     */
    public static int hollowHeight(long seed) {
        int lowestRise = Math.ceilDiv(SHORTEST_HOLLOW - CHAMBER_DEPTH, HEIGHT_STEP);
        int highestRise = Math.floorDiv(TALLEST_HOLLOW - CHAMBER_DEPTH, HEIGHT_STEP);
        long rises = highestRise - lowestRise + 1L;
        int rise = lowestRise + (int) Math.floorMod(EldritchCityPlan.mix(seed ^ HOLLOW_HEIGHT, 0, 0), rises);
        return CHAMBER_DEPTH + rise * HEIGHT_STEP;
    }

    /**
     * How many prongs a split spire forks into: two or three, its seed setting which.
     *
     * @param seed the building's seed
     * @return the count
     */
    public static int prongs(long seed) {
        return (EldritchCityPlan.mix(seed ^ PRONGS, 0, 0) & 1L) == 0L ? FEWEST_PRONGS : MOST_PRONGS;
    }

    /**
     * A hollow spire: walls of plain stone five by five round an open shaft, a door in its south face, and two shafts
     * side by side along its north wall rising through a chamber floor four blocks under its roof, the chamber holding
     * a cache on the large eldritch cache table. The up shaft's elevator lies in the floor, lifting a rider to the
     * chamber floor's edge, held at that rise's level by attenuators hidden under the floor (ElevatorWiring); the down
     * shaft's elevator hangs in the roof, unpowered at full strength, pushing a rider down from the chamber to the
     * floor.
     * decision tall-eldritch-buildings-climb-by-elevator-shafts
     *
     * @param height the spire's height over the ground's top
     * @return every block it lays
     */
    private static List<Block> hollow(int height) {
        List<Block> blocks = new ArrayList<>();
        int chamberFloor = height - CHAMBER_DEPTH;
        for (int dx = -HOLLOW_REACH; dx <= HOLLOW_REACH; dx++) {
            for (int dz = -HOLLOW_REACH; dz <= HOLLOW_REACH; dz++) {
                addHollowColumn(blocks, dx, dz, height, chamberFloor);
            }
        }
        blocks.add(new Block(UP_SHAFT_EAST, 0, -SHAFT_REACH, Part.ELEVATOR_UP));
        blocks.add(new Block(DOWN_SHAFT_EAST, height - 1, -SHAFT_REACH, Part.ELEVATOR_DOWN));
        blocks.add(new Block(SHAFT_REACH, chamberFloor + 1, SHAFT_REACH, Part.LARGE_CACHE));
        return blocks;
    }

    /**
     * Adds one column of the hollow spire: its floor, its wall or open shaft, the chamber floor, and its roof.
     *
     * @param blocks       the spire's blocks so far
     * @param dx           the column's offset east
     * @param dz           the column's offset south
     * @param height       the spire's height
     * @param chamberFloor the chamber floor's course
     */
    private static void addHollowColumn(List<Block> blocks, int dx, int dz, int height, int chamberFloor) {
        boolean wall = Math.abs(dx) == HOLLOW_REACH || Math.abs(dz) == HOLLOW_REACH;
        blocks.add(new Block(dx, 0, dz, Part.FLOOR));
        for (int dy = 1; dy < height; dy++) {
            blocks.add(new Block(dx, dy, dz, hollowPart(wall, dx, dy, dz, chamberFloor)));
        }
        blocks.add(new Block(dx, height, dz, Part.WALL));
    }

    private static Part hollowPart(boolean wall, int dx, int dy, int dz, int chamberFloor) {
        if (wall) {
            return isDoor(dx, dy, dz) ? Part.AIR : Part.WALL;
        }
        return dy == chamberFloor && !isShaft(dx, dz) ? Part.FLOOR : Part.AIR;
    }

    private static boolean isShaft(int dx, int dz) {
        return dz == -SHAFT_REACH && (dx == UP_SHAFT_EAST || dx == DOWN_SHAFT_EAST);
    }

    private static boolean isDoor(int dx, int dy, int dz) {
        return dx == 0 && dz == HOLLOW_REACH && dy <= DOOR_HEIGHT;
    }

    /**
     * A thorn spire: a solid thorn on an breccia foot, three by three of plain stone narrowing to a cross of tile
     * and then to a single tile at its point, curving a block east every four courses.
     *
     * @return every block it lays
     */
    private static List<Block> thorn() {
        List<Block> blocks = new ArrayList<>(square(0, 0, Part.BRECCIA));
        for (int dy = 1; dy < THORN_HEIGHT; dy++) {
            int curve = dy / THORN_CURVE;
            if (dy < THORN_CROSS_FROM) {
                blocks.addAll(square(curve, dy, Part.WALL));
            } else if (dy < THORN_POINT_FROM) {
                blocks.addAll(cross(curve, dy, Part.TRIM));
            } else {
                blocks.add(new Block(curve, dy, 0, Part.TRIM));
            }
        }
        return blocks;
    }

    /**
     * A split spire: a trunk of plain stone three by three on an breccia foot, forking at its top into two or three
     * prongs of tile each leaning a block further out every three courses.
     *
     * @param prongs how many prongs it forks into
     * @return every block it lays
     */
    private static List<Block> split(int prongs) {
        List<Block> blocks = new ArrayList<>(square(0, 0, Part.BRECCIA));
        for (int dy = 1; dy <= TRUNK_HEIGHT; dy++) {
            blocks.addAll(square(0, dy, Part.WALL));
        }
        for (int prong = 0; prong < prongs; prong++) {
            for (int rise = 1; rise <= PRONG_HEIGHT; rise++) {
                int lean = prongLean(rise);
                int course = TRUNK_HEIGHT + rise;
                if (lean != prongLean(rise - 1)) {
                    blocks.add(new Block(LEANS[prong][EAST] * lean, course - 1, LEANS[prong][SOUTH] * lean, Part.TRIM));
                }
                blocks.add(new Block(LEANS[prong][EAST] * lean, course, LEANS[prong][SOUTH] * lean, Part.TRIM));
            }
        }
        return blocks;
    }

    /**
     * How far a split spire's prong stands out from its trunk's centre at a rise over the trunk, a block further every
     * three courses. Where it moves out, the prong lays its new place a course lower too, so each step meets the one
     * under it face to face, as a stair does, never at an edge alone.
     * decision eldritch-spires-come-as-hollow-thorn-split-and-fallen
     *
     * @param rise the course over the trunk's top, zero at the trunk's top
     * @return the lean
     */
    private static int prongLean(int rise) {
        return NARROW + rise / PRONG_LEAN_EVERY;
    }

    /**
     * A fallen spire: its stump standing on an breccia foot, the rest of it snapped off and lying east along the
     * ground, three by three of plain stone with every third course a room broken open to the sky.
     *
     * @return every block it lays
     */
    private static List<Block> fallen() {
        List<Block> blocks = new ArrayList<>(square(STUMP_EAST, 0, Part.BRECCIA));
        for (int dy = 1; dy <= STUMP_HEIGHT; dy++) {
            blocks.addAll(square(STUMP_EAST, dy, Part.WALL));
        }
        for (int along = 1; along <= FALLEN_LENGTH; along++) {
            boolean room = along % ROOM_EVERY == 0;
            for (int dz = -NARROW; dz <= NARROW; dz++) {
                for (int dy = 1; dy <= FALLEN_TOP; dy++) {
                    blocks.add(new Block(STUMP_EAST + NARROW + along, dy, dz, fallenPart(dy, dz, room)));
                }
            }
        }
        return blocks;
    }

    /**
     * What a course of the fallen spire lays across it: a shell of plain stone round a hollow heart, a room's open
     * heart and its top broken away.
     *
     * @param dy   the cell's height over the ground's top
     * @param dz   the cell's offset across the spire
     * @param room whether the course is a room broken open
     * @return the wall or the air
     */
    private static Part fallenPart(int dy, int dz, boolean room) {
        boolean heart = dz == 0 && dy == FALLEN_HEART;
        boolean brokenTop = room && dy == FALLEN_TOP;
        return heart || brokenTop ? Part.AIR : Part.WALL;
    }

    private static List<Block> square(int east, int dy, Part part) {
        List<Block> blocks = new ArrayList<>();
        for (int dx = -NARROW; dx <= NARROW; dx++) {
            for (int dz = -NARROW; dz <= NARROW; dz++) {
                blocks.add(new Block(east + dx, dy, dz, part));
            }
        }
        return blocks;
    }

    private static List<Block> cross(int east, int dy, Part part) {
        return List.of(new Block(east, dy, 0, part), new Block(east + NARROW, dy, 0, part),
                new Block(east - NARROW, dy, 0, part), new Block(east, dy, NARROW, part),
                new Block(east, dy, -NARROW, part));
    }
}
