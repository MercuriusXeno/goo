package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.lunar.EldritchBuildings.Block;
import com.mercuriusxeno.goo.lunar.EldritchBuildings.Part;
import com.mercuriusxeno.goo.lunar.EldritchCityPlan.EldritchGround;
import net.minecraft.core.Direction;
import java.util.ArrayList;
import java.util.List;

/**
 * Maria's eldritch ruins on the plain, as the blocks each lays in eldritch ground's building parts, designed facing
 * south with its floor on the ground's top and turned to face its front: a walled outpost of two rooms under a roof
 * beside an open yard, a cache rolling the ruin table in one room and, at a lower chance, switched-on alien tech in the
 * other; a lone hut or shrine of eldritch ground's own set; a buried ruin, its top floor at the ground and two rooms
 * below it holding a cache, an elevator lifting out of them; and a road marker, a broken stretch of alien tile road
 * running from a marker pillar toward the nearest eldritch ground, a pillar lying on the marker's top pointing the way.
 * decision maria-ruins-come-as-outpost-lone-building-buried-and-road-marker
 * decision maria-hold-skylights-impact-sites-ruins-and-basalt-formations
 */
public final class MariaRuins {

    /** The outpost's walls reach this far east and west of its origin, and this far north and south. */
    public static final int OUTPOST_HALF_WIDTH = 5;
    public static final int OUTPOST_HALF_DEPTH = 4;
    /** The outpost's rooms run from its north wall to this row, the yard south of it. */
    public static final int ROOM_FRONT = 0;
    /** The outpost's walls stand this many courses over its floor, its rooms' roof the course above. */
    public static final int WALL_HEIGHT = 2;
    /** The outpost's cache stands in its west room, at this offset east and south. */
    public static final int CACHE_EAST = -4;
    public static final int CACHE_SOUTH = -3;
    /** The buried ruin's walls reach this far each way from its origin. */
    public static final int BURIED_REACH = 3;
    /** The buried ruin's lower floor lies this far under the ground's top, its rooms over it up to the top floor. */
    public static final int BURIED_FLOOR = -5;
    /** The buried ruin's cache stands in its west room below. */
    public static final int BURIED_CACHE_EAST = -2;
    public static final int BURIED_CACHE_SOUTH = -2;
    /** The road runs this far south of its marker, toward eldritch ground. */
    public static final int ROAD_LENGTH = 13;
    /** The road runs this far either side of its middle line. */
    public static final int ROAD_HALF_WIDTH = 1;
    /** The marker pillar stands this tall over the ground, the pointer lying on its top. */
    public static final int MARKER_HEIGHT = 4;
    /** A road marker reads for eldritch ground out to this far, a ring every step. */
    static final int SEARCH_REACH = 1024;
    static final int SEARCH_STEP = 32;
    private static final int SEARCH_RAYS = 32;
    /** The lone building's varietal is drawn from these, eldritch ground's single huts and shrines. */
    private static final BuildingVarietal[] LONE_VARIETALS = {BuildingVarietal.DOME, BuildingVarietal.STILT,
        BuildingVarietal.RUINED, BuildingVarietal.ALTAR, BuildingVarietal.SUNKEN, BuildingVarietal.MONOLITH,
        BuildingVarietal.ROOFED};
    /** One outpost in this many holds alien tech. */
    private static final int TECH_ODDS = 3;
    /** One block in this many of a ruin's broken top course, or of its road, has fallen away. */
    private static final int BROKEN_ODDS = 4;
    /** The outpost's rooms open onto the yard and each other through doorways at these offsets. */
    private static final int ROOM_DOOR_EAST = 3;
    private static final int INNER_DOOR_SOUTH = -2;
    private static final int TECH_EAST = 4;
    private static final int TECH_SOUTH = -3;
    /** The buried ruin's elevator lifts out of its east room through a hatch in its top floor. */
    private static final int HATCH = 2;
    private static final double FULL_TURN = 2.0 * Math.PI;
    private static final long LONE = 0x2545F4914F6CDD1DL;
    private static final long TECH = 0x9E3779B97F4A7C15L;
    private static final long BROKEN = 0xBF58476D1CE4E5B9L;
    private static final String NOT_A_RUIN = "MariaRuins design ruins alone, not ";

    private MariaRuins() {
    }

    /**
     * Every block a ruin lays, facing south, its walls shaped as eldritch ground's are.
     *
     * @param kind the ruin
     * @param seed its seed, which draws and dresses it
     * @return the blocks
     */
    public static List<Block> design(MariaSite kind, long seed) {
        return switch (kind) {
            case RUIN_OUTPOST -> AlienWalls.shape(outpost(seed), OUTPOST_HALF_DEPTH + 1, WallStyle.of(seed));
            case RUIN_LONE -> EldritchBuildings.design(loneVarietal(seed), seed, 1);
            case RUIN_BURIED -> AlienWalls.shape(buried(seed), BURIED_REACH + 1, WallStyle.of(seed));
            case RUIN_ROAD -> road(seed);
            default -> throw new IllegalArgumentException(NOT_A_RUIN + kind);
        };
    }

    /**
     * Every block a ruin lays, turned so its front faces its own way.
     *
     * @param kind  the ruin
     * @param front the way its front faces: a road marker's road runs that way
     * @param seed  its seed
     * @return the blocks
     */
    public static List<Block> turned(MariaSite kind, Direction front, long seed) {
        return design(kind, seed).stream().map(block -> EldritchBuildings.turn(block, front)).toList();
    }

    /**
     * How far a ruin's blocks reach from its origin, along either axis, however it turns.
     *
     * @param kind the ruin
     * @param seed its seed
     * @return the reach
     */
    public static int reach(MariaSite kind, long seed) {
        return design(kind, seed).stream().mapToInt(block -> Math.max(Math.abs(block.dx()), Math.abs(block.dz())))
                .max().orElse(0);
    }

    /**
     * The hut or shrine a lone building stands as.
     *
     * @param seed the ruin's seed
     * @return its varietal
     */
    public static BuildingVarietal loneVarietal(long seed) {
        return LONE_VARIETALS[(int) Math.floorMod(EldritchCityPlan.mix(seed ^ LONE, 0, 0), (long) LONE_VARIETALS.length)];
    }

    /**
     * Whether an outpost holds alien tech.
     *
     * @param seed the outpost's seed
     * @return true for one outpost in three
     */
    public static boolean holdsTech(long seed) {
        return Math.floorMod(EldritchCityPlan.mix(seed ^ TECH, 0, 0), (long) TECH_ODDS) == 0;
    }

    /**
     * The way from a column toward the nearest eldritch ground, read on rings out to the search's reach: the
     * horizontal direction nearest the first eldritch column met, nearest ring first, or south where none lies in reach.
     *
     * @param x      the column's x
     * @param z      the column's z
     * @param ground the eldritch ground
     * @return the way
     */
    public static Direction headingToEldritch(int x, int z, EldritchGround ground) {
        for (int ring = SEARCH_STEP; ring <= SEARCH_REACH; ring += SEARCH_STEP) {
            for (int ray = 0; ray < SEARCH_RAYS; ray++) {
                double angle = ray * FULL_TURN / SEARCH_RAYS;
                int east = (int) Math.round(Math.cos(angle) * ring);
                int south = (int) Math.round(Math.sin(angle) * ring);
                if (ground.holds(x + east, z + south)) {
                    return nearestWay(east, south);
                }
            }
        }
        return Direction.SOUTH;
    }

    private static Direction nearestWay(int east, int south) {
        if (Math.abs(east) >= Math.abs(south)) {
            return east > 0 ? Direction.EAST : Direction.WEST;
        }
        return south > 0 ? Direction.SOUTH : Direction.NORTH;
    }

    /**
     * The outpost: a tile floor walled two courses high round its footprint, a gate in its south wall; its north half
     * two rooms under a tile roof, parted by a wall with a doorway and opening south onto the yard through a doorway
     * each; a cache in the west room and, in one outpost of three, tech in the east; a block of its walls' top course
     * fallen away here and there.
     *
     * @param seed the outpost's seed
     * @return its blocks, facing south
     */
    private static List<Block> outpost(long seed) {
        List<Block> blocks = new ArrayList<>();
        for (int east = -OUTPOST_HALF_WIDTH; east <= OUTPOST_HALF_WIDTH; east++) {
            for (int south = -OUTPOST_HALF_DEPTH; south <= OUTPOST_HALF_DEPTH; south++) {
                blocks.add(new Block(east, 0, south, Part.FLOOR));
                for (int up = 1; up <= WALL_HEIGHT; up++) {
                    blocks.add(new Block(east, up, south, outpostPart(seed, east, up, south)));
                }
                if (south <= ROOM_FRONT) {
                    blocks.add(new Block(east, WALL_HEIGHT + 1, south, Part.FLOOR));
                }
            }
        }
        blocks.add(new Block(CACHE_EAST, 1, CACHE_SOUTH, Part.CACHE));
        if (holdsTech(seed)) {
            blocks.add(new Block(TECH_EAST, 1, TECH_SOUTH, Part.TECH));
        }
        return blocks;
    }

    private static Part outpostPart(long seed, int east, int up, int south) {
        boolean outer = Math.abs(east) == OUTPOST_HALF_WIDTH || Math.abs(south) == OUTPOST_HALF_DEPTH;
        boolean gate = south == OUTPOST_HALF_DEPTH && east == 0;
        boolean front = south == ROOM_FRONT && Math.abs(east) != ROOM_DOOR_EAST;
        boolean inner = east == 0 && south < ROOM_FRONT && south != INNER_DOOR_SOUTH;
        if (gate || !(outer || front || inner)) {
            return Part.AIR;
        }
        return up == WALL_HEIGHT && outer && broken(seed, east, south) ? Part.AIR : Part.WALL;
    }

    private static boolean broken(long seed, int east, int south) {
        return Math.floorMod(EldritchCityPlan.mix(seed ^ BROKEN, east, south), (long) BROKEN_ODDS) == 0;
    }

    /**
     * The buried ruin: a lower floor sunk under the ground, walled round with a wall parting its west and east rooms
     * through a doorway, its top floor at the ground's top over them with a hatch over the east room's elevator, and a
     * broken course of wall standing round the top floor; a cache stands in the west room.
     *
     * @param seed the ruin's seed
     * @return its blocks, facing south
     */
    private static List<Block> buried(long seed) {
        List<Block> blocks = new ArrayList<>();
        for (int east = -BURIED_REACH; east <= BURIED_REACH; east++) {
            for (int south = -BURIED_REACH; south <= BURIED_REACH; south++) {
                boolean outer = Math.abs(east) == BURIED_REACH || Math.abs(south) == BURIED_REACH;
                boolean inner = east == 0 && south != 0;
                blocks.add(new Block(east, BURIED_FLOOR, south, Part.FLOOR));
                for (int up = BURIED_FLOOR + 1; up < 0; up++) {
                    blocks.add(new Block(east, up, south, outer || inner ? Part.WALL : Part.AIR));
                }
                boolean hatch = east == HATCH && south == HATCH;
                blocks.add(new Block(east, 0, south, hatch ? Part.AIR : Part.FLOOR));
                blocks.add(new Block(east, 1, south, outer && !broken(seed, east, south) ? Part.WALL : Part.AIR));
            }
        }
        blocks.add(new Block(HATCH, BURIED_FLOOR, HATCH, Part.ELEVATOR_UP));
        blocks.add(new Block(BURIED_CACHE_EAST, BURIED_FLOOR + 1, BURIED_CACHE_SOUTH, Part.CACHE));
        return blocks;
    }

    /**
     * The road marker: an alien pillar standing over the ground at the origin, a pillar lying south on its top
     * pointing the way, and a road of alien tile running south from it in the ground's top, a block of it fallen
     * away here and there.
     *
     * @param seed the marker's seed
     * @return its blocks, facing south
     */
    private static List<Block> road(long seed) {
        List<Block> blocks = new ArrayList<>();
        for (int up = 1; up <= MARKER_HEIGHT; up++) {
            blocks.add(new Block(0, up, 0, Part.PILLAR));
        }
        blocks.add(new Block(0, MARKER_HEIGHT + 1, 0, Part.PILLAR_ALONG_Z));
        blocks.add(new Block(0, MARKER_HEIGHT + 1, 1, Part.PILLAR_ALONG_Z));
        blocks.add(new Block(0, 0, 0, Part.FLOOR));
        for (int south = 1; south <= ROAD_LENGTH; south++) {
            for (int east = -ROAD_HALF_WIDTH; east <= ROAD_HALF_WIDTH; east++) {
                if (!broken(seed, east, south)) {
                    blocks.add(new Block(east, 0, south, Part.FLOOR));
                }
            }
        }
        return blocks;
    }
}
