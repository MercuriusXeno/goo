package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.lunar.EldritchBuildings.Block;
import com.mercuriusxeno.goo.lunar.EldritchBuildings.Part;
import java.util.ArrayList;
import java.util.List;

/**
 * The designs of eldritch ground's three cathedrals, the rarest and biggest buildings of its city, each laid out facing
 * south with its floor on the ground's top, at offsets from the cathedral's origin over its four lots: a ruined nave, a
 * domed hall and a twisted cathedral.
 * decision eldritch-cathedrals-come-as-nave-dome-and-twisted
 * decision eldritch-buildings-hold-loot-and-alien-tech-in-place
 */
public final class EldritchCathedrals {

    /** The nave's west wall, and its long walls' offsets north and south: fifteen blocks across. */
    public static final int NAVE_WEST = -5;
    public static final int NAVE_NORTH = -5;
    public static final int NAVE_SOUTH = 9;
    /** The nave's walls of capped stone stand eighteen courses, its ribbed vault rising six more to its ridge. */
    public static final int NAVE_WALL_TOP = 18;
    public static final int NAVE_RIDGE = 24;
    /** The vault rises a course for every block in from a long wall, to the ridge. */
    private static final int VAULT_RISE = NAVE_RIDGE - NAVE_WALL_TOP - 1;
    /** A rib of alien pillars stands every four blocks along the nave, a block in from each long wall. */
    private static final int RIB_EVERY = 4;
    private static final int RIB_OFFSET = 2;
    /** The nave's east half, from midway along it, lies caved in. */
    private static final int HALVES = 2;
    /** The nave's door, three high and two wide in its south wall at the origin. */
    private static final int NAVE_DOOR_TOP = 3;
    /** The altar chamber: its west wall six blocks in from the nave's east end, its ceiling, altar and loot. */
    public static final int CHAMBER_DEPTH = 6;
    private static final int CHAMBER_CEILING = 9;
    public static final int ALTAR_IN = 3;
    public static final int ALTAR_SOUTH = 4;
    public static final int ON_THE_ALTAR = 2;
    public static final int CACHE_IN = 2;
    public static final int CACHE_SOUTH = 2;
    /** Every fifth block of the caved half's floor, counted across it, holds a lump of its fallen roof. */
    private static final int RUBBLE_EVERY = 5;
    private static final int RUBBLE_SKEW = 3;
    /** The domed hall's centre, its dome's radius and the course its shell rises from over its pillar ring. */
    public static final int DOME_CENTRE = 7;
    private static final int DOME_RADIUS = 6;
    /**
     * The pillar ring stands at the dome's radius, under its shell's lowest ring, so the dome rests on its pillars.
     * decision eldritch-cathedrals-come-as-nave-dome-and-twisted
     */
    private static final int PILLAR_RING = DOME_RADIUS;
    private static final int DOME_SPRING = 6;
    private static final double HALF = 0.5;
    /** The four columns beside a column, east, west, south and north. */
    private static final int[][] FACES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    /** The domed hall's four chapels stand this far from its centre, five blocks across, their roofs over three courses. */
    public static final int CHAPEL_OUT = 9;
    private static final int CHAPEL_REACH = 2;
    private static final int CHAPEL_ROOF = 4;
    /** The twisted cathedral's base: west, east and south wall offsets, its walls' height. */
    private static final int TWIST_WEST = -4;
    private static final int TWIST_EAST = 10;
    private static final int TWIST_SOUTH = 10;
    private static final int TWIST_TOP = 16;
    private static final int TWIST_TRIM_OVER = 8;
    /** How many courses each of its walls rises before it leans a block: each wall its own. */
    private static final int NORTH_LEAN = 5;
    private static final int SOUTH_LEAN = 4;
    private static final int WEST_LEAN = 6;
    /** Its uneven spires: east, south and height of each. */
    private static final int[][] TWIST_SPIRES = {{-2, 2, 22}, {8, 8, 13}, {1, 9, 18}};
    /** Its curved rib: the quarter circle's reach east and up, and the steps it is drawn in. */
    private static final int RIB_REACH = 10;
    private static final int RIB_RISE = 12;
    private static final int RIB_STEPS = 24;
    private static final int RIB_SOUTH = 5;
    /** Its cache and its machine. */
    private static final int[] TWIST_CACHE = {3, 5};
    private static final int[] TWIST_MACHINE = {5, 3};
    /** Each cathedral's front, where its path starts, south of its origin. */
    private static final int NAVE_FRONT = NAVE_SOUTH + 1;
    private static final int DOMED_FRONT = DOME_CENTRE + CHAPEL_OUT + CHAPEL_REACH + 1;
    private static final int TWIST_FRONT = TWIST_SOUTH + 1;
    private static final int EAST = 0;
    private static final int SOUTH = 1;
    private static final int HEIGHT = 2;

    private EldritchCathedrals() {
    }

    /**
     * The design of one cathedral.
     *
     * @param varietal the cathedral's varietal
     * @param span     how far east of its origin its walls may stand
     * @return every block it lays, facing south
     */
    static List<Block> design(BuildingVarietal varietal, int span) {
        return switch (varietal) {
            case NAVE -> nave(span);
            case DOMED -> domed();
            default -> twisted();
        };
    }

    /**
     * How far south of a cathedral's origin the cell in front of its door lies, where its path starts.
     *
     * @param varietal the cathedral's varietal
     * @return the distance south, facing south
     */
    static int front(BuildingVarietal varietal) {
        return switch (varietal) {
            case NAVE -> NAVE_FRONT;
            case DOMED -> DOMED_FRONT;
            default -> TWIST_FRONT;
        };
    }

    /**
     * A ruined nave: long walls of capped stone under a vault of alien pillar ribs and a stone roof, the roof's east half caved
     * in and its rubble on the floor, a door in its south wall, and at its east end an altar chamber under its own
     * ceiling holding a large cache and switched-on alien tech on an altar.
     *
     * @param span how far east of its origin its east wall stands
     * @return every block it lays
     */
    private static List<Block> nave(int span) {
        List<Block> blocks = new ArrayList<>();
        int caved = (NAVE_WEST + span) / HALVES;
        for (int dx = NAVE_WEST; dx <= span; dx++) {
            for (int dz = NAVE_NORTH; dz <= NAVE_SOUTH; dz++) {
                addNaveColumn(blocks, dx, dz, span, dx >= caved);
            }
        }
        addAltarChamber(blocks, span);
        return blocks;
    }

    /**
     * Adds one column of the nave: its floor, its walls or ribs, its vault, and its roof over the west half.
     *
     * @param blocks the nave's blocks so far
     * @param dx     the column's offset east
     * @param dz     the column's offset south
     * @param span   the nave's east wall
     * @param caved  whether the column lies under the caved half
     */
    private static void addNaveColumn(List<Block> blocks, int dx, int dz, int span, boolean caved) {
        blocks.add(new Block(dx, 0, dz, Part.FLOOR));
        int roof = vaultHeight(dz);
        boolean wall = addNaveFrame(blocks, dx, dz, span, roof);
        addNaveCover(blocks, dx, dz, roof, caved && !wall);
        if (!caved) {
            blocks.add(new Block(dx, roof + 1, dz, Part.WALL));
        }
    }

    /**
     * Adds a column's frame of the nave: its wall, up to the walls' top or, at an end wall, the vault; or its rib.
     *
     * @param blocks the nave's blocks so far
     * @param dx     the column's offset east
     * @param dz     the column's offset south
     * @param span   the nave's east wall
     * @param roof   the vault's course over the column
     * @return whether the column is a wall
     */
    private static boolean addNaveFrame(List<Block> blocks, int dx, int dz, int span, int roof) {
        boolean endWall = dx == NAVE_WEST || dx == span;
        boolean wall = endWall || isLongWall(dz);
        if (wall) {
            addNaveWall(blocks, dx, dz, endWall ? roof : NAVE_WALL_TOP);
        } else if (isRib(dx, dz)) {
            addUpright(blocks, dx, dz, roof, Part.PILLAR);
        }
        return wall;
    }

    /**
     * Adds the fallen roof's rubble under the caved half: a lump of regolith or anorthosite on every fifth block of its
     * floor.
     *
     * @param blocks the nave's blocks so far
     * @param dx     the column's offset east
     * @param dz     the column's offset south
     * @param roof   the vault's course over the column
     * @param rubble whether the column lies inside the walls under the caved half
     */
    private static void addNaveCover(List<Block> blocks, int dx, int dz, int roof, boolean rubble) {
        if (rubble && Math.floorMod(dx * RUBBLE_SKEW + dz + roof, RUBBLE_EVERY) == 0) {
            blocks.add(new Block(dx, 1, dz, (dx & 1) == 0 ? Part.REGOLITH : Part.ANORTHOSITE));
        }
    }

    private static boolean isLongWall(int dz) {
        return dz == NAVE_NORTH || dz == NAVE_SOUTH;
    }

    private static void addNaveWall(List<Block> blocks, int dx, int dz, int top) {
        for (int dy = 1; dy <= top; dy++) {
            blocks.add(new Block(dx, dy, dz, isNaveDoor(dx, dy, dz) ? Part.AIR : Part.TRIM));
        }
    }

    private static void addUpright(List<Block> blocks, int dx, int dz, int top, Part part) {
        for (int dy = 1; dy <= top; dy++) {
            blocks.add(new Block(dx, dy, dz, part));
        }
    }

    /**
     * The vault's height over a column across the nave: the walls' top at the long walls, a course higher for every
     * block in, to the ridge.
     *
     * @param dz the column's offset south
     * @return the vault's course
     */
    static int vaultHeight(int dz) {
        int in = Math.min(dz - NAVE_NORTH, NAVE_SOUTH - dz);
        return NAVE_WALL_TOP + Math.min(in, VAULT_RISE);
    }

    private static boolean isRib(int dx, int dz) {
        boolean ribRow = Math.floorMod(dx - NAVE_WEST, RIB_EVERY) == RIB_OFFSET;
        boolean besideWall = dz == NAVE_NORTH + 1 || dz == NAVE_SOUTH - 1;
        return ribRow && besideWall;
    }

    private static boolean isNaveDoor(int dx, int dy, int dz) {
        return dz == NAVE_SOUTH && dx >= 0 && dx <= 1 && dy <= NAVE_DOOR_TOP;
    }

    /**
     * Adds the altar chamber at the nave's east end: a wall of capped stone across the nave with a doorway, a ceiling, an
     * altar of plain stone holding switched-on alien tech, and a large cache.
     *
     * @param blocks the nave's blocks so far
     * @param span   the nave's east wall
     */
    private static void addAltarChamber(List<Block> blocks, int span) {
        int wall = span - CHAMBER_DEPTH;
        for (int dz = NAVE_NORTH + 1; dz < NAVE_SOUTH; dz++) {
            for (int dy = 1; dy < CHAMBER_CEILING; dy++) {
                blocks.add(new Block(wall, dy, dz, isChamberDoorway(dy, dz) ? Part.AIR : Part.TRIM));
            }
            for (int dx = wall; dx < span; dx++) {
                blocks.add(new Block(dx, CHAMBER_CEILING, dz, Part.WALL));
            }
        }
        blocks.add(new Block(span - ALTAR_IN, 1, ALTAR_SOUTH, Part.WALL));
        blocks.add(new Block(span - ALTAR_IN, ON_THE_ALTAR, ALTAR_SOUTH, Part.TECH));
        blocks.add(new Block(span - CACHE_IN, 1, CACHE_SOUTH, Part.LARGE_CACHE));
    }

    private static boolean isChamberDoorway(int dy, int dz) {
        return dz >= 1 && dz <= NAVE_DOOR_TOP && dy <= NAVE_DOOR_TOP;
    }

    /**
     * A domed hall: a round tile floor under a dome of plain stone on a ring of alien pillars, and four chapels off its
     * sides, the north and south ones each holding a cache, the east and west ones switched-on alien tech.
     *
     * @return every block it lays
     */
    private static List<Block> domed() {
        List<Block> blocks = new ArrayList<>();
        for (int dx = -DOME_RADIUS; dx <= DOME_RADIUS; dx++) {
            for (int dz = -DOME_RADIUS; dz <= DOME_RADIUS; dz++) {
                addDomeColumn(blocks, dx, dz);
            }
        }
        addChapel(blocks, CHAPEL_OUT, 0, Part.TECH);
        addChapel(blocks, -CHAPEL_OUT, 0, Part.TECH);
        addChapel(blocks, 0, CHAPEL_OUT, Part.CACHE);
        addChapel(blocks, 0, -CHAPEL_OUT, Part.CACHE);
        return blocks;
    }

    /**
     * Adds one column of the dome: its floor, a pillar where the ring stands, and the shell over it. The shell reaches
     * down each column to the top of the lowest column beside it, so where the dome climbs steeply each course meets the
     * next face to face, never at an edge alone.
     * decision eldritch-cathedrals-come-as-nave-dome-and-twisted
     *
     * @param blocks the hall's blocks so far
     * @param dx     the column's offset east of the dome's centre
     * @param dz     the column's offset south of the dome's centre
     */
    private static void addDomeColumn(List<Block> blocks, int dx, int dz) {
        double across = Math.sqrt(dx * dx + dz * dz);
        int x = DOME_CENTRE + dx;
        int z = DOME_CENTRE + dz;
        if (across <= DOME_RADIUS + HALF) {
            blocks.add(new Block(x, 0, z, Part.FLOOR));
        }
        if (Math.abs(across - PILLAR_RING) < HALF) {
            addUpright(blocks, x, z, DOME_SPRING, Part.PILLAR);
        }
        int top = shellTop(dx, dz);
        for (int rise = shellReachesDown(dx, dz); top > 0 && rise <= top; rise++) {
            blocks.add(new Block(x, DOME_SPRING + rise, z, rise == 1 ? Part.TRIM : Part.WALL));
        }
    }

    /**
     * The lowest course the dome's shell lays over a column: its own lowest, or the top of the lowest column beside it
     * where that lies lower, so the column meets that one face to face.
     * decision eldritch-cathedrals-come-as-nave-dome-and-twisted
     *
     * @param dx the column's offset east of the dome's centre
     * @param dz the column's offset south of the dome's centre
     * @return the course, counted from the dome's spring
     */
    private static int shellReachesDown(int dx, int dz) {
        int bottom = shellBottom(dx, dz);
        for (int[] face : FACES) {
            int beside = shellTop(dx + face[EAST], dz + face[SOUTH]);
            if (beside > 0) {
                bottom = Math.min(bottom, beside);
            }
        }
        return bottom;
    }

    /**
     * The highest course of the dome's shell over a column, counted from its spring, or zero where the shell passes over
     * none of it.
     *
     * @param dx the column's offset east of the dome's centre
     * @param dz the column's offset south of the dome's centre
     * @return the course
     */
    private static int shellTop(int dx, int dz) {
        for (int rise = DOME_RADIUS; rise >= 1; rise--) {
            if (inShell(Math.sqrt(dx * dx + dz * dz + rise * rise))) {
                return rise;
            }
        }
        return 0;
    }

    /**
     * The lowest course of the dome's shell over a column, counted from its spring; a column the shell passes over.
     *
     * @param dx the column's offset east of the dome's centre
     * @param dz the column's offset south of the dome's centre
     * @return the course
     */
    private static int shellBottom(int dx, int dz) {
        for (int rise = 1; rise <= DOME_RADIUS; rise++) {
            if (inShell(Math.sqrt(dx * dx + dz * dz + rise * rise))) {
                return rise;
            }
        }
        return DOME_RADIUS;
    }

    private static boolean inShell(double reach) {
        return reach > DOME_RADIUS - HALF && reach <= DOME_RADIUS + HALF;
    }

    /**
     * Adds one chapel off the dome: five by five of plain stone under a tile roof, its doorway toward the dome, holding
     * one thing at its heart.
     *
     * @param blocks the hall's blocks so far
     * @param east   the chapel's offset east of the dome's centre
     * @param south  the chapel's offset south of the dome's centre
     * @param holds  what its heart holds
     */
    private static void addChapel(List<Block> blocks, int east, int south, Part holds) {
        int cx = DOME_CENTRE + east;
        int cz = DOME_CENTRE + south;
        for (int dx = -CHAPEL_REACH; dx <= CHAPEL_REACH; dx++) {
            for (int dz = -CHAPEL_REACH; dz <= CHAPEL_REACH; dz++) {
                boolean rim = Math.abs(dx) == CHAPEL_REACH || Math.abs(dz) == CHAPEL_REACH;
                Part side = rim && !isTowardTheDome(dx, dz, east, south) ? Part.WALL : Part.AIR;
                addChapelColumn(blocks, cx + dx, cz + dz, side);
            }
        }
        blocks.add(new Block(cx, 1, cz, holds));
    }

    private static void addChapelColumn(List<Block> blocks, int x, int z, Part side) {
        blocks.add(new Block(x, 0, z, Part.FLOOR));
        for (int dy = 1; dy < CHAPEL_ROOF; dy++) {
            blocks.add(new Block(x, dy, z, side));
        }
        blocks.add(new Block(x, CHAPEL_ROOF, z, Part.FLOOR));
    }

    private static boolean isTowardTheDome(int dx, int dz, int east, int south) {
        boolean facingEastWest = dz == 0 && dx == -Integer.signum(east) * CHAPEL_REACH;
        boolean facingNorthSouth = dx == 0 && dz == -Integer.signum(south) * CHAPEL_REACH;
        return east != 0 ? facingEastWest : facingNorthSouth;
    }

    /**
     * A twisted cathedral: walls of plain stone and tile trim each leaning its own way as they rise, three spires of uneven
     * height, a rib of alien pillars curving over it, a door in its south wall, a cache and a switched-on machine inside,
     * built by something with no sense of symmetry.
     *
     * @return every block it lays
     */
    private static List<Block> twisted() {
        List<Block> blocks = new ArrayList<>();
        for (int dx = TWIST_WEST; dx <= TWIST_EAST; dx++) {
            for (int dz = 0; dz <= TWIST_SOUTH; dz++) {
                blocks.add(new Block(dx, 0, dz, Part.FLOOR));
            }
        }
        for (int dy = 1; dy <= TWIST_TOP; dy++) {
            addTwistedCourse(blocks, dy);
        }
        for (int[] spire : TWIST_SPIRES) {
            addUpright(blocks, spire[EAST], spire[SOUTH], spire[HEIGHT] - 1, Part.PILLAR);
            blocks.add(new Block(spire[EAST], spire[HEIGHT], spire[SOUTH], Part.TRIM));
        }
        addCurvedRib(blocks);
        blocks.add(new Block(TWIST_CACHE[EAST], 1, TWIST_CACHE[SOUTH], Part.CACHE));
        blocks.add(new Block(TWIST_MACHINE[EAST], 1, TWIST_MACHINE[SOUTH], Part.TECH));
        return blocks;
    }

    /**
     * Adds the twisted cathedral's curved rib, a quarter circle of alien pillars rising east from its west wall. Where
     * the curve moves both east and up from one step to the next, it lays a pillar at its new place a course lower, so
     * each step meets the last face to face, as a stair does, never at an edge alone.
     * decision eldritch-cathedrals-come-as-nave-dome-and-twisted
     *
     * @param blocks the cathedral's blocks so far
     */
    private static void addCurvedRib(List<Block> blocks) {
        int lastDx = TWIST_WEST + 1;
        int lastDy = 1;
        for (int step = 0; step <= RIB_STEPS; step++) {
            double angle = Math.PI * HALF * step / RIB_STEPS;
            int dx = TWIST_WEST + 1 + (int) Math.round(RIB_REACH * (1 - Math.cos(angle)));
            int dy = 1 + (int) Math.round(RIB_RISE * Math.sin(angle));
            if (dx != lastDx && dy != lastDy) {
                blocks.add(new Block(dx, lastDy, RIB_SOUTH, Part.PILLAR));
            }
            blocks.add(new Block(dx, dy, RIB_SOUTH, Part.PILLAR));
            lastDx = dx;
            lastDy = dy;
        }
    }

    /**
     * Adds one course of the twisted cathedral's walls: its north and south walls leaning north at their own paces,
     * its west wall leaning east and its east wall standing straight, tile trim over the eighth course, the south door
     * open over its lowest three.
     *
     * @param blocks the cathedral's blocks so far
     * @param dy     the course
     */
    private static void addTwistedCourse(List<Block> blocks, int dy) {
        Part part = dy > TWIST_TRIM_OVER ? Part.TRIM : Part.WALL;
        int north = -dy / NORTH_LEAN;
        int south = TWIST_SOUTH - dy / SOUTH_LEAN;
        int west = TWIST_WEST + dy / WEST_LEAN;
        for (int dx = west; dx <= TWIST_EAST; dx++) {
            blocks.add(new Block(dx, dy, north, part));
            boolean door = Math.abs(dx) <= 1 && dy <= NAVE_DOOR_TOP;
            blocks.add(new Block(dx, dy, south, door ? Part.AIR : part));
        }
        for (int dz = north; dz <= south; dz++) {
            blocks.add(new Block(west, dy, dz, part));
            blocks.add(new Block(TWIST_EAST, dy, dz, part));
        }
    }
}
