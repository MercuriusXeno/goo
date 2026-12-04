package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.lunar.EldritchBuildings.Block;
import com.mercuriusxeno.goo.lunar.EldritchBuildings.Part;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;

/**
 * The designs of eldritch ground's three cathedrals, the rarest and biggest buildings of its city, each laid out facing
 * south with its floor on the ground's top, at offsets from the cathedral's origin over its four lots: a ruined nave, a
 * domed cathedral and a twisted cathedral. Each stands as a gothic cathedral, its shapes drawn by the helpers here: a cross
 * plan, a pointed arch, a flying buttress, a spire, a rose window and a pointed doorway.
 * decision eldritch-cathedrals-are-grand-gothic-cathedrals
 * decision eldritch-cathedrals-come-as-nave-dome-and-twisted
 * decision eldritch-buildings-hold-loot-and-alien-tech-in-place
 */
public final class EldritchCathedrals {

    /** The nave's middle line, east of its origin: its plan stands mirrored about it. */
    public static final int NAVE_AXIS = 7;
    /** The long walls and the choir's walls stand this far either side of the middle line. */
    public static final int NAVE_HALF = 4;
    /** The long walls stand 22 courses, the pointed vault rising four more to its one-block ridge. */
    public static final int NAVE_WALL_TOP = 22;
    /** The plan's rows, north to south: the apse's far end, the transepts' walls and the front wall. */
    public static final int APSE_END = -5;
    public static final int TRANSEPT_NORTH = 0;
    public static final int TRANSEPT_SOUTH = 6;
    public static final int FRONT_WALL = 16;
    /** The porch's two rows in front of the front wall, the doorway cut through them. */
    private static final int PORCH_BACK = 17;
    public static final int PORCH_FRONT = 18;
    /** The transepts reach this far either side of the middle line, past the buttresses and the towers. */
    public static final int TRANSEPT_REACH = 12;
    /** A bay every three rows of the nave from its first rib: a rib over it and a flying buttress each side. */
    private static final int FIRST_BAY = 8;
    private static final int BAY = 3;
    /** The caved roof leaves every other bay's rib standing; a fallen rib's shafts stand broken this high. */
    private static final int STANDING_RIB_EVERY = 6;
    private static final int BROKEN_SHAFT = 12;
    /** A buttress's pier stands this far out from its long wall, its arm crossing to the wall on this course. */
    private static final int BUTTRESS_OUT = 3;
    private static final int BUTTRESS_ARM = 15;
    private static final int PIER_TOP = 19;
    /** The roofs left standing: the transepts' vault this far out from the crossing's lantern, east alone. */
    private static final int TRANSEPT_ROOF_PAST_THE_NAVE = 3;
    /** The towers flanking the front, centred this far either side of the middle line, each under its spire. */
    private static final int TOWER_OUT = 6;
    private static final int TOWER_SOUTH = 17;
    /** A spire's square reaches a block round its middle. */
    private static final int SPIRE_REACH = 1;
    private static final SpireCourses TOWER_SPIRE = new SpireCourses(1, 34, 44, 54);
    /** The lantern over the crossing: its centre row and reach, and its walls' top under its slab. */
    private static final int LANTERN_SOUTH = (TRANSEPT_NORTH + TRANSEPT_SOUTH) / 2;
    private static final int LANTERN_REACH = 2;
    private static final int LANTERN_TOP = 35;
    /** The crossing's spire, standing on the lantern's slab: the tallest of the cathedral's. */
    private static final SpireCourses CROSSING_SPIRE = new SpireCourses(LANTERN_TOP + 2, 46, 52, 60);
    /** A plan's row holding none of the plan answers this reach. */
    private static final int NO_ROW = -1;
    /** The ways out from the middle line, west and east. */
    private static final int WEST_OUT = -1;
    private static final int EAST_OUT = 1;
    /** A pointed opening's head steps down by triangle numbers toward its jambs, a product halved. */
    private static final int HALVES = 2;
    /** The porch's top: its eaves at its edges, rising to a point over the doorway. */
    private static final int PORCH_EAVES = 9;
    private static final int PORCH_RISE = 2;
    /** The doorway: its outer row's reach either side of the middle line and its head, then its inner rows'. */
    private static final int OUTER_DOOR_REACH = 2;
    public static final int OUTER_DOOR_HEAD = 8;
    private static final int INNER_DOOR_REACH = 1;
    private static final int INNER_DOOR_HEAD = 7;
    /** The rose window in the front wall: its hub's course, its reach and its spokes' reach from the hub. */
    public static final int ROSE_HUB = 15;
    public static final int ROSE_REACH = 3;
    private static final int ROSE_SPOKE_REACH = 2;
    private static final double ROSE_RADIUS_SQUARED = 12.25;
    /** The altar in the apse, holding the tech, and the large cache beside it in the choir. */
    public static final int ALTAR_SOUTH = -3;
    public static final int ON_THE_ALTAR = 2;
    public static final int CACHE_SOUTH = -2;
    public static final int CACHE_WEST = 2;
    /** Every seventh floor block of the caved roof's floor, counted across it, lies broken under a lump of it. */
    private static final int RUBBLE_EVERY = 7;
    private static final int RUBBLE_SKEW = 3;
    /** The crossing's middle row, between the transepts' walls. */
    public static final int CROSSING_MIDDLE = (TRANSEPT_NORTH + TRANSEPT_SOUTH) / 2;
    /**
     * The domed cathedral's dome over the crossing: its lowest course, over the choir's, the nave's and the transepts'
     * roofs, and its reach there east and west, a block in for every course up to its one-block apex. North to south
     * it reaches no further than the crossing's middle row does from the transepts' walls, so it hangs over the open
     * crossing and its pillars alone, a block's gap over a roof under it leaving a wall's end capped twice.
     */
    public static final int DOME_SPRING = 27;
    public static final int DOME_RADIUS = 5;
    private static final double DOME_SQUASH = (double) DOME_RADIUS / (CROSSING_MIDDLE - TRANSEPT_NORTH);
    /** Each course of the dome's shell is a band this deep in from its edge, so it meets the next course face to face. */
    private static final double SHELL_DEPTH = 1.5;
    private static final double HALF = 0.5;
    /**
     * The ring of alien pillars the dome rests on stands at the crossing's corners, this far from its middle.
     * decision eldritch-cathedrals-come-as-nave-dome-and-twisted
     */
    public static final int DOME_PILLAR_EAST = 4;
    public static final int DOME_PILLAR_SOUTH = 2;
    /** The four columns beside a column, east, west, south and north. */
    private static final int[][] FACES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    /**
     * The domed cathedral's two chapels, in the angles south of the transepts beside the nave: centred this far either
     * side of the middle line, five across, their rows from the transepts' south wall to their back wall, and the
     * course their walls stand to under a pointed roof.
     */
    public static final int CHAPEL_OUT = 10;
    private static final int CHAPEL_REACH = 2;
    private static final int CHAPEL_BACK = 10;
    private static final int CHAPEL_WALL_TOP = 6;
    /** A chapel's pointed doorway through the transepts' south wall, a block either side of its middle. */
    private static final int CHAPEL_DOOR_REACH = 1;
    private static final int CHAPEL_DOOR_HEAD = 4;
    /** The row a chapel's cache or its altar's tech stands in, before its back wall. */
    public static final int CHAPEL_HOLDS_SOUTH = 9;
    /**
     * The twisted cathedral's middle line, east of its origin, and its nave's long walls this far either side of it on
     * the ground: its plan stands bent out of symmetry about it.
     */
    public static final int TWIST_AXIS = 5;
    public static final int TWIST_HALF = 5;
    /**
     * Its apse narrows from its west side alone, two blocks a row to its far end, its east wall running straight on.
     * decision eldritch-cathedrals-come-as-nave-dome-and-twisted
     */
    private static final int TWIST_APSE_FAR_WEST = 7;
    private static final int TWIST_APSE_STEP = 2;
    /**
     * Its long walls lean east as they rise over the buttresses' arms, a block over from this course and a block more
     * every three courses after, to two blocks over; each step is laid two blocks wide so it meets the course under it
     * face to face.
     */
    private static final int LEAN_FIRST = BUTTRESS_ARM + 1;
    private static final int LEAN_EVERY = 3;
    private static final int LEAN_MOST = 2;
    /**
     * Its curved ribs, one in each bay: course by course up from the walls' top, how far in from its west foot the rib's
     * west side stands, the east side closing a block on each course the west side holds still, so the rib climbs
     * steeply from one foot and shallowly from the other to a one-block ridge.
     * decision eldritch-cathedrals-come-as-nave-dome-and-twisted
     */
    private static final int[] RIB_WEST_SIDE = {0, 1, 2, 2, 3, 3, 3, 4, 4};
    /** Its front: the doorway's and the rose window's middle, east of the middle line. */
    public static final int TWIST_DOOR = 6;
    /**
     * Its three spires, each at its own height: one flanking its front at its west corner, the tallest; one in its long
     * east transept; one at its short west transept's north-west corner.
     */
    private static final int TWIST_FRONT_TOWER = 0;
    private static final SpireCourses TWIST_FRONT_SPIRE = new SpireCourses(1, 36, 46, 58);
    private static final int TWIST_EAST_TOWER = 17;
    private static final int TWIST_EAST_TOWER_SOUTH = 3;
    private static final SpireCourses TWIST_EAST_SPIRE = new SpireCourses(1, 30, 38, 47);
    private static final int TWIST_WEST_TOWER = -4;
    private static final int TWIST_WEST_TOWER_SOUTH = 1;
    private static final SpireCourses TWIST_WEST_SPIRE = new SpireCourses(1, 26, 32, 40);
    /** Its altar in the apse, holding the tech, and its cache in the choir. */
    private static final int TWIST_ALTAR = 7;
    private static final int TWIST_CACHE = 4;
    /** Every cathedral's front, where its path starts, south of its origin. */
    private static final int CATHEDRAL_FRONT = PORCH_FRONT + 1;
    private static final int EAST = 0;
    private static final int SOUTH = 1;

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
            case NAVE -> nave();
            case DOMED -> domed();
            default -> twisted();
        };
    }

    /**
     * How far south of a cathedral's origin the cell in front of its door lies, where its path starts: every cathedral's
     * porch fronts the same row.
     *
     * @param varietal the cathedral's varietal
     * @return the distance south, facing south
     */
    static int front(BuildingVarietal varietal) {
        return CATHEDRAL_FRONT;
    }

    /**
     * The courses a spire stands over: its square's foot and top, its cross's top and its needle's tip.
     *
     * @param foot      the square's lowest course, one where it rests on the ground
     * @param squareTop the square's top course
     * @param crossTop  the cross's top course
     * @param needleTop the needle's tip
     */
    record SpireCourses(int foot, int squareTop, int crossTop, int needleTop) {
    }

    /** Whether a cathedral's plan holds a column. */
    @FunctionalInterface
    interface Plan {
        /**
         * @param dx the column's offset east
         * @param dz the column's offset south
         * @return true where the plan holds it
         */
        boolean holds(int dx, int dz);
    }

    /**
     * Lays one part at a spot across a row or a column of a design, so one shape helper draws along x or along z.
     */
    @FunctionalInterface
    interface Lay {
        /**
         * @param across the spot's offset across the row or column
         * @param dy     its course
         * @param part   the part it lays
         */
        void at(int across, int dy, Part part);
    }

    /**
     * A ruined nave, a gothic cathedral on a cross plan facing south: a long nave crossed by transepts reaching past it
     * each side, an apse narrowing to its far end, a lantern and spire over the crossing, flying buttresses down its
     * long walls, two towers and spires flanking its front, and a rose window over a deep, stepped doorway. Its roof lies
     * caved in over the nave and the transepts' ends, the ribs of every other bay standing over rubble, and its apse
     * holds an altar with switched-on alien tech and a large cache.
     * decision eldritch-cathedrals-are-grand-gothic-cathedrals
     * decision eldritch-cathedrals-come-as-nave-dome-and-twisted
     *
     * @return every block it lays
     */
    private static List<Block> nave() {
        List<Block> blocks = new ArrayList<>();
        addCrossPlan(blocks);
        addNaveBays(blocks, STANDING_RIB_EVERY);
        addTranseptVault(blocks, NAVE_AXIS - NAVE_HALF, NAVE_AXIS - LANTERN_REACH - 1);
        addTranseptVault(blocks, NAVE_AXIS + LANTERN_REACH + 1, NAVE_AXIS + NAVE_HALF + TRANSEPT_ROOF_PAST_THE_NAVE);
        addFront(blocks);
        addLantern(blocks);
        addSpire(blocks, NAVE_AXIS, LANTERN_SOUTH, CROSSING_SPIRE);
        addRubble(blocks);
        blocks.add(new Block(NAVE_AXIS, 1, ALTAR_SOUTH, Part.WALL));
        blocks.add(new Block(NAVE_AXIS, ON_THE_ALTAR, ALTAR_SOUTH, Part.TECH));
        blocks.add(new Block(NAVE_AXIS - CACHE_WEST, 1, CACHE_SOUTH, Part.LARGE_CACHE));
        return blocks;
    }

    /**
     * Adds a cathedral's cross plan: its floor, its walls up to their top round the plan's edge, and the apse's and the
     * choir's roof.
     *
     * @param blocks the cathedral's blocks so far
     */
    private static void addCrossPlan(List<Block> blocks) {
        for (int dx = NAVE_AXIS - TRANSEPT_REACH; dx <= NAVE_AXIS + TRANSEPT_REACH; dx++) {
            for (int dz = APSE_END; dz <= FRONT_WALL; dz++) {
                addPlanColumn(blocks, dx, dz);
            }
        }
        addApseRoof(blocks, dz -> NAVE_AXIS - planReach(dz), dz -> NAVE_AXIS + planReach(dz));
    }

    /**
     * Adds a cathedral's front and its gables: the pointed gables, the porch, the deep doorway, the rose window over it
     * and the two towers flanking it under their spires.
     *
     * @param blocks the cathedral's blocks so far
     */
    private static void addFront(List<Block> blocks) {
        addGables(blocks, NAVE_AXIS - NAVE_HALF, NAVE_AXIS + NAVE_HALF);
        addPorch(blocks, NAVE_AXIS);
        addDoorway(blocks, NAVE_AXIS);
        addRoseWindow(blocks, NAVE_AXIS, ROSE_HUB, FRONT_WALL);
        addSpire(blocks, NAVE_AXIS - TOWER_OUT, TOWER_SOUTH, TOWER_SPIRE);
        addSpire(blocks, NAVE_AXIS + TOWER_OUT, TOWER_SOUTH, TOWER_SPIRE);
    }

    /**
     * How far either side of the middle line the nave's plan reaches on a row: the apse narrowing a block a row to its
     * far end, the choir, the transepts and the nave.
     *
     * @param dz the row's offset south
     * @return the reach, or -1 where the plan holds no row
     */
    static int planReach(int dz) {
        if (dz < APSE_END || dz > FRONT_WALL) {
            return NO_ROW;
        }
        if (dz < TRANSEPT_NORTH) {
            return Math.min(NAVE_HALF, dz - APSE_END + 1);
        }
        return dz <= TRANSEPT_SOUTH ? TRANSEPT_REACH : NAVE_HALF;
    }

    private static boolean inPlan(int dx, int dz) {
        return Math.abs(dx - NAVE_AXIS) <= planReach(dz);
    }

    private static boolean onPlanEdge(int dx, int dz) {
        return onEdge(EldritchCathedrals::inPlan, dx, dz);
    }

    /**
     * Whether a column stands on a plan's edge: inside it, beside a column outside it.
     *
     * @param plan whether a column stands inside the plan
     * @param dx   the column's offset east
     * @param dz   the column's offset south
     * @return true on the edge
     */
    private static boolean onEdge(Plan plan, int dx, int dz) {
        if (!plan.holds(dx, dz)) {
            return false;
        }
        for (int[] face : FACES) {
            if (!plan.holds(dx + face[EAST], dz + face[SOUTH])) {
                return true;
            }
        }
        return false;
    }

    /**
     * Adds one column of the plan: its floor, and on the plan's edge a wall up to the walls' top.
     *
     * @param blocks the nave's blocks so far
     * @param dx     the column's offset east
     * @param dz     the column's offset south
     */
    private static void addPlanColumn(List<Block> blocks, int dx, int dz) {
        if (!inPlan(dx, dz)) {
            return;
        }
        blocks.add(new Block(dx, 0, dz, Part.FLOOR));
        if (onPlanEdge(dx, dz)) {
            addUpright(blocks, dx, dz, NAVE_WALL_TOP, Part.WALL);
        }
    }

    /**
     * Adds the apse's and the choir's roof, standing whole: stone stepped up a course for every block in from the walls,
     * to the vault's ridge.
     *
     * @param blocks the cathedral's blocks so far
     * @param west   the west wall's column on a row
     * @param east   the east wall's column on a row
     */
    private static void addApseRoof(List<Block> blocks, IntUnaryOperator west, IntUnaryOperator east) {
        for (int dz = APSE_END; dz < TRANSEPT_NORTH; dz++) {
            int westWall = west.applyAsInt(dz);
            int eastWall = east.applyAsInt(dz);
            for (int dx = westWall; dx <= eastWall; dx++) {
                int in = Math.min(Math.min(Math.min(dx - westWall, eastWall - dx), dz - APSE_END), NAVE_HALF);
                for (int dy = NAVE_WALL_TOP; dy <= NAVE_WALL_TOP + in; dy++) {
                    blocks.add(new Block(dx, dy, dz, Part.WALL));
                }
            }
        }
    }

    /**
     * Adds a pointed arch between two walls springing from their top: each side steps a block in and a course up to a
     * one-block ridge midway, each step laid two courses deep so it meets the next face to face, as a stair does.
     * decision eldritch-cathedrals-are-grand-gothic-cathedrals
     *
     * @param lay     lays a part across the arch's row or column
     * @param low     the first wall's offset across
     * @param high    the second wall's offset across, an even count of blocks from the first
     * @param springs the walls' top, where the arch springs
     * @param part    the part the arch is laid in
     */
    static void addPointedArch(Lay lay, int low, int high, int springs, Part part) {
        for (int in = 1; low + in <= high - in; in++) {
            int course = springs + in - 1;
            lay.at(low + in, course, part);
            lay.at(low + in, course + 1, part);
            lay.at(high - in, course, part);
            lay.at(high - in, course + 1, part);
        }
    }

    /**
     * Adds the nave's bays: in each, a rib of alien pillars, its shafts standing against the long walls and its pointed
     * arch over the nave, a fallen rib standing as broken shafts; and a flying buttress off each long wall.
     *
     * @param blocks        the cathedral's blocks so far
     * @param standingEvery how many rows apart the standing ribs are, a bay's rows where every rib stands
     */
    private static void addNaveBays(List<Block> blocks, int standingEvery) {
        int west = NAVE_AXIS - NAVE_HALF;
        int east = NAVE_AXIS + NAVE_HALF;
        for (int dz = FIRST_BAY; dz < FRONT_WALL; dz += BAY) {
            int bay = dz;
            boolean standing = (bay - FIRST_BAY) % standingEvery == 0;
            int shaft = standing ? NAVE_WALL_TOP - 1 : BROKEN_SHAFT;
            addUpright(blocks, west + 1, bay, shaft, Part.PILLAR);
            addUpright(blocks, east - 1, bay, shaft, Part.PILLAR);
            if (standing) {
                addPointedArch((across, dy, part) -> blocks.add(new Block(across, dy, bay, part)), west, east,
                        NAVE_WALL_TOP, Part.PILLAR);
            }
            addFlyingButtress(blocks, west, WEST_OUT, bay);
            addFlyingButtress(blocks, east, EAST_OUT, bay);
        }
    }

    /**
     * Adds a flying buttress: a pier standing out from a long wall, and an arm over open air joining it to the wall high
     * up.
     * decision eldritch-cathedrals-are-grand-gothic-cathedrals
     *
     * @param blocks the cathedral's blocks so far
     * @param wall   the long wall's offset east
     * @param out    the way out from the wall, -1 west or 1 east
     * @param dz     the buttress's row
     */
    static void addFlyingButtress(List<Block> blocks, int wall, int out, int dz) {
        int pier = wall + out * BUTTRESS_OUT;
        blocks.add(new Block(pier, 0, dz, Part.FLOOR));
        addUpright(blocks, pier, dz, PIER_TOP, Part.WALL);
        for (int dx = wall + out; dx != pier; dx += out) {
            blocks.add(new Block(dx, BUTTRESS_ARM, dz, Part.WALL));
        }
    }

    /**
     * Adds the transepts' vault over a run of columns: a pointed arch of stone across each, between the transepts'
     * walls.
     *
     * @param blocks the cathedral's blocks so far
     * @param west   the run's west column
     * @param east   the run's east column
     */
    private static void addTranseptVault(List<Block> blocks, int west, int east) {
        for (int dx = west; dx <= east; dx++) {
            int column = dx;
            addPointedArch((across, dy, part) -> blocks.add(new Block(column, dy, across, part)), TRANSEPT_NORTH,
                    TRANSEPT_SOUTH, NAVE_WALL_TOP, Part.WALL);
        }
    }

    /**
     * Adds the pointed gables over the front wall and the transepts' end walls, stepped up to the vault's ridge.
     *
     * @param blocks the cathedral's blocks so far
     * @param west   the front wall's west end
     * @param east   the front wall's east end
     */
    private static void addGables(List<Block> blocks, int west, int east) {
        addGable((across, dy, part) -> blocks.add(new Block(across, dy, FRONT_WALL, part)), west, east);
        for (int end : new int[] {NAVE_AXIS - TRANSEPT_REACH, NAVE_AXIS + TRANSEPT_REACH}) {
            addGable((across, dy, part) -> blocks.add(new Block(end, dy, across, part)), TRANSEPT_NORTH,
                    TRANSEPT_SOUTH);
        }
    }

    /**
     * Adds a pointed gable over a wall's top between its two ends, a course higher for every block in.
     *
     * @param lay  lays a part along the wall
     * @param low  the wall's first end
     * @param high the wall's second end
     */
    static void addGable(Lay lay, int low, int high) {
        for (int across = low + 1; across < high; across++) {
            int in = Math.min(across - low, high - across);
            for (int dy = NAVE_WALL_TOP + 1; dy <= NAVE_WALL_TOP + in; dy++) {
                lay.at(across, dy, Part.WALL);
            }
        }
    }

    /**
     * Adds the porch before the front wall, its top rising from its eaves to a point over the doorway.
     *
     * @param blocks the cathedral's blocks so far
     * @param middle the doorway's middle, its offset east
     */
    private static void addPorch(List<Block> blocks, int middle) {
        for (int dz = PORCH_BACK; dz <= PORCH_FRONT; dz++) {
            for (int dx = middle - NAVE_HALF; dx <= middle + NAVE_HALF; dx++) {
                int in = NAVE_HALF - Math.abs(dx - middle);
                blocks.add(new Block(dx, 0, dz, Part.FLOOR));
                addUpright(blocks, dx, dz, PORCH_EAVES + Math.min(in, PORCH_RISE), Part.WALL);
            }
        }
    }

    /**
     * Adds the deep doorway through the porch and the front wall: each row's opening pointed, the outer one wider and
     * higher than the two inside it, so its jambs step in.
     * decision eldritch-cathedrals-are-grand-gothic-cathedrals
     *
     * @param blocks the cathedral's blocks so far
     * @param middle the doorway's middle, its offset east
     */
    private static void addDoorway(List<Block> blocks, int middle) {
        addPointedOpening(blocks, middle, PORCH_FRONT, OUTER_DOOR_REACH, OUTER_DOOR_HEAD);
        addPointedOpening(blocks, middle, PORCH_BACK, INNER_DOOR_REACH, INNER_DOOR_HEAD);
        addPointedOpening(blocks, middle, FRONT_WALL, INNER_DOOR_REACH, INNER_DOOR_HEAD);
    }

    /**
     * Cuts a pointed opening through a wall along x: open air from the floor up, its head at its middle and stepping
     * lower toward its jambs.
     *
     * @param blocks the cathedral's blocks so far
     * @param middle the opening's middle, its offset east
     * @param dz     the wall's row
     * @param reach  how far either side of its middle it opens
     * @param head   its head's course at its middle
     */
    static void addPointedOpening(List<Block> blocks, int middle, int dz, int reach, int head) {
        for (int out = -reach; out <= reach; out++) {
            int side = Math.abs(out);
            for (int dy = 1; dy <= head - side * (side + 1) / HALVES; dy++) {
                blocks.add(new Block(middle + out, dy, dz, Part.AIR));
            }
        }
    }

    /**
     * Adds a rose window in a wall along x: a round opening seven across, its rim and a cross of four spokes through its
     * hub of alien pillars, laid as tile where they stand on the wall's stone, so no tile stacks on another, and open air
     * between them.
     * decision eldritch-cathedrals-are-grand-gothic-cathedrals
     *
     * @param blocks the cathedral's blocks so far
     * @param middle the hub's offset east
     * @param hub    the hub's course
     * @param dz     the wall's row
     */
    static void addRoseWindow(List<Block> blocks, int middle, int hub, int dz) {
        for (int across = -ROSE_REACH; across <= ROSE_REACH; across++) {
            for (int up = -ROSE_REACH; up <= ROSE_REACH; up++) {
                if (inRose(across, up)) {
                    blocks.add(new Block(middle + across, hub + up, dz, rosePart(across, up)));
                }
            }
        }
    }

    /**
     * The part a cell of the rose window lays: open air, or a worked rim or spoke cell. A worked cell standing on the
     * wall's stone caps it with tile, on the window's lowest course or under another worked cell; a shoulder, standing
     * on stone with open air over it, is a pillar, since the stone under it ends a wall run and a risen end would carry
     * on through a tile cap into the window.
     * decision eldritch-cathedrals-are-grand-gothic-cathedrals
     *
     * @param across the cell's offset across from the hub
     * @param up     its offset up from the hub
     * @return the part
     */
    private static Part rosePart(int across, int up) {
        if (!isRoseWorked(across, up)) {
            return Part.AIR;
        }
        boolean onStone = !inRose(across, up - 1);
        boolean lowest = !inRose(0, up - 1);
        boolean underWork = isRoseWorked(across, up + 1);
        return onStone && (lowest || underWork) ? Part.TRIM : Part.PILLAR;
    }

    private static boolean isRoseWorked(int across, int up) {
        boolean spoke = (across == 0 || up == 0) && Math.abs(across + up) <= ROSE_SPOKE_REACH;
        return inRose(across, up) && (spoke || onRoseRim(across, up));
    }

    private static boolean inRose(int across, int up) {
        return across * across + up * up <= ROSE_RADIUS_SQUARED;
    }

    private static boolean onRoseRim(int across, int up) {
        for (int[] face : FACES) {
            if (!inRose(across + face[EAST], up + face[SOUTH])) {
                return true;
            }
        }
        return false;
    }

    /**
     * Adds a spire: three by three of stone from its foot to its square's top, narrowing to a cross and then to a
     * one-block needle tipped with tile. A spire resting on the ground lays its floor under it.
     * decision eldritch-cathedrals-are-grand-gothic-cathedrals
     *
     * @param blocks  the cathedral's blocks so far
     * @param dx      the spire's middle, its offset east
     * @param dz      the spire's middle, its offset south
     * @param courses the courses it stands over
     */
    static void addSpire(List<Block> blocks, int dx, int dz, SpireCourses courses) {
        for (int east = -SPIRE_REACH; east <= SPIRE_REACH; east++) {
            for (int south = -SPIRE_REACH; south <= SPIRE_REACH; south++) {
                if (courses.foot() == 1) {
                    blocks.add(new Block(dx + east, 0, dz + south, Part.FLOOR));
                }
                addCourses(blocks, dx + east, dz + south, courses.foot(), courses.squareTop(), Part.WALL);
                if (east == 0 || south == 0) {
                    addCourses(blocks, dx + east, dz + south, courses.squareTop() + 1, courses.crossTop(), Part.WALL);
                }
            }
        }
        addCourses(blocks, dx, dz, courses.crossTop() + 1, courses.needleTop() - 1, Part.WALL);
        blocks.add(new Block(dx, courses.needleTop(), dz, Part.TRIM));
    }

    private static void addCourses(List<Block> blocks, int dx, int dz, int from, int to, Part part) {
        for (int dy = from; dy <= to; dy++) {
            blocks.add(new Block(dx, dy, dz, part));
        }
    }

    /**
     * Adds the lantern over the crossing: four pillar piers at its corners up to the walls' top, and its walls rising
     * round the crossing over them under a stone slab, where the crossing's spire stands.
     *
     * @param blocks the nave's blocks so far
     */
    private static void addLantern(List<Block> blocks) {
        for (int east = -LANTERN_REACH; east <= LANTERN_REACH; east++) {
            for (int south = -LANTERN_REACH; south <= LANTERN_REACH; south++) {
                int dx = NAVE_AXIS + east;
                int dz = LANTERN_SOUTH + south;
                boolean eastOrWest = Math.abs(east) == LANTERN_REACH;
                boolean northOrSouth = Math.abs(south) == LANTERN_REACH;
                if (eastOrWest && northOrSouth) {
                    addUpright(blocks, dx, dz, NAVE_WALL_TOP, Part.PILLAR);
                }
                int from = eastOrWest || northOrSouth ? NAVE_WALL_TOP + 1 : LANTERN_TOP + 1;
                addCourses(blocks, dx, dz, from, LANTERN_TOP + 1, Part.WALL);
            }
        }
    }

    /**
     * Adds the fallen roof's rubble where the roof lies caved in, over the nave and the transepts' ends: every seventh
     * block of the floor there, counted across it, broken into a lump of regolith or anorthosite.
     *
     * @param blocks the nave's blocks so far
     */
    private static void addRubble(List<Block> blocks) {
        for (int dx = NAVE_AXIS - TRANSEPT_REACH + 1; dx < NAVE_AXIS + TRANSEPT_REACH; dx++) {
            for (int dz = TRANSEPT_NORTH + 1; dz < FRONT_WALL; dz++) {
                if (isCavedIn(dx, dz) && Math.floorMod(dx * RUBBLE_SKEW + dz, RUBBLE_EVERY) == 0) {
                    Part rubble = (dx & 1) == 0 ? Part.REGOLITH : Part.ANORTHOSITE;
                    blocks.add(new Block(dx, 0, dz, rubble));
                    blocks.add(new Block(dx, 1, dz, rubble));
                }
            }
        }
    }

    /**
     * Whether the roof lies caved in over a column inside the walls: over the nave between its bays' ribs, and over the
     * transepts west of the crossing and at their far east end.
     *
     * @param dx the column's offset east
     * @param dz the column's offset south
     * @return true where the roof lies caved in
     */
    private static boolean isCavedIn(int dx, int dz) {
        if (!inPlan(dx, dz) || onPlanEdge(dx, dz)) {
            return false;
        }
        if (dz > TRANSEPT_SOUTH) {
            return Math.abs(dx - NAVE_AXIS) < NAVE_HALF - 1 && (dz - FIRST_BAY) % BAY != 0;
        }
        boolean west = dx < NAVE_AXIS - NAVE_HALF;
        boolean farEast = dx > NAVE_AXIS + NAVE_HALF + TRANSEPT_ROOF_PAST_THE_NAVE;
        return west || farEast;
    }

    private static void addUpright(List<Block> blocks, int dx, int dz, int top, Part part) {
        for (int dy = 1; dy <= top; dy++) {
            blocks.add(new Block(dx, dy, dz, part));
        }
    }

    /**
     * A domed cathedral, a gothic cathedral on the nave's cross plan standing whole: its nave roofed by a pointed vault
     * with a rib of alien pillars in every bay, the transepts vaulted out from the crossing, and a great dome over the
     * crossing resting on a ring of alien pillars. Two chapels open off the transepts into the angles beside the nave,
     * the west one holding a cache and the east one switched-on alien tech on its altar.
     * decision eldritch-cathedrals-are-grand-gothic-cathedrals
     * decision eldritch-cathedrals-come-as-nave-dome-and-twisted
     *
     * @return every block it lays
     */
    private static List<Block> domed() {
        List<Block> blocks = new ArrayList<>();
        addCrossPlan(blocks);
        for (int dz = TRANSEPT_SOUTH + 1; dz < FRONT_WALL; dz++) {
            int row = dz;
            addPointedArch((across, dy, part) -> blocks.add(new Block(across, dy, row, part)), NAVE_AXIS - NAVE_HALF,
                    NAVE_AXIS + NAVE_HALF, NAVE_WALL_TOP, Part.WALL);
        }
        addNaveBays(blocks, BAY);
        addTranseptVault(blocks, NAVE_AXIS - TRANSEPT_REACH + 1, NAVE_AXIS - DOME_RADIUS - 1);
        addTranseptVault(blocks, NAVE_AXIS + DOME_RADIUS + 1, NAVE_AXIS + TRANSEPT_REACH - 1);
        addFront(blocks);
        addDome(blocks);
        addChapel(blocks, NAVE_AXIS - CHAPEL_OUT, Part.CACHE);
        addChapel(blocks, NAVE_AXIS + CHAPEL_OUT, Part.TECH);
        return blocks;
    }

    /**
     * Adds the dome over the crossing: four alien pillars at the crossing's corners rising to its lowest course, and its
     * shell over them, each course a band a block narrower than the one under it, up to a tile apex.
     * decision eldritch-cathedrals-come-as-nave-dome-and-twisted
     *
     * @param blocks the cathedral's blocks so far
     */
    private static void addDome(List<Block> blocks) {
        for (int east : new int[] {-DOME_PILLAR_EAST, DOME_PILLAR_EAST}) {
            for (int south : new int[] {-DOME_PILLAR_SOUTH, DOME_PILLAR_SOUTH}) {
                addUpright(blocks, NAVE_AXIS + east, CROSSING_MIDDLE + south, DOME_SPRING - 1, Part.PILLAR);
            }
        }
        for (int rise = 0; rise <= DOME_RADIUS; rise++) {
            addShellCourse(blocks, DOME_RADIUS - rise, DOME_SPRING + rise);
        }
    }

    /**
     * Adds one course of the dome's shell: an oval band round the crossing's middle out to its reach east and west on
     * that course, the apex a single tile.
     *
     * @param blocks the cathedral's blocks so far
     * @param reach  how far from the crossing's middle the course reaches
     * @param dy     its course
     */
    private static void addShellCourse(List<Block> blocks, int reach, int dy) {
        Part part = reach == 0 ? Part.TRIM : Part.WALL;
        for (int east = -reach; east <= reach; east++) {
            for (int south = -reach; south <= reach; south++) {
                double out = Math.hypot(east, south * DOME_SQUASH);
                if (out > reach - SHELL_DEPTH && out <= reach + HALF) {
                    blocks.add(new Block(NAVE_AXIS + east, dy, CROSSING_MIDDLE + south, part));
                }
            }
        }
    }

    /**
     * Adds a chapel in an angle south of the transepts: five across, walled on its sides and its back under a pointed
     * roof, opening into the transept through a pointed doorway, holding a cache, or switched-on tech on an altar.
     * decision eldritch-cathedrals-come-as-nave-dome-and-twisted
     *
     * @param blocks the cathedral's blocks so far
     * @param middle the chapel's middle, its offset east
     * @param holds  what it holds, a cache or tech
     */
    private static void addChapel(List<Block> blocks, int middle, Part holds) {
        for (int dz = TRANSEPT_SOUTH + 1; dz <= CHAPEL_BACK; dz++) {
            int row = dz;
            for (int dx = middle - CHAPEL_REACH; dx <= middle + CHAPEL_REACH; dx++) {
                blocks.add(new Block(dx, 0, dz, Part.FLOOR));
                if (Math.abs(dx - middle) == CHAPEL_REACH || dz == CHAPEL_BACK) {
                    addUpright(blocks, dx, dz, CHAPEL_WALL_TOP, Part.WALL);
                }
            }
            addPointedArch((across, dy, part) -> blocks.add(new Block(across, dy, row, part)), middle - CHAPEL_REACH,
                    middle + CHAPEL_REACH, CHAPEL_WALL_TOP, Part.WALL);
        }
        addPointedOpening(blocks, middle, TRANSEPT_SOUTH, CHAPEL_DOOR_REACH, CHAPEL_DOOR_HEAD);
        if (holds == Part.TECH) {
            blocks.add(new Block(middle, 1, CHAPEL_HOLDS_SOUTH, Part.WALL));
            blocks.add(new Block(middle, ON_THE_ALTAR, CHAPEL_HOLDS_SOUTH, Part.TECH));
        } else {
            blocks.add(new Block(middle, 1, CHAPEL_HOLDS_SOUTH, holds));
        }
    }

    /**
     * A twisted cathedral, a gothic cathedral bent out of human symmetry: a cross plan whose west transept reaches a
     * little way past its nave and its east transept far, an apse narrowing from one side alone, long walls leaning
     * east as they rise, a curved rib of alien pillars arcing over each bay from a steep foot to a shallow one, flying
     * buttresses, three spires at three heights, and a rose window over a deep doorway east of its middle line.
     * decision eldritch-cathedrals-are-grand-gothic-cathedrals
     * decision eldritch-cathedrals-come-as-nave-dome-and-twisted
     *
     * @return every block it lays
     */
    private static List<Block> twisted() {
        List<Block> blocks = new ArrayList<>();
        for (int dx = NAVE_AXIS - TRANSEPT_REACH; dx <= NAVE_AXIS + TRANSEPT_REACH; dx++) {
            for (int dz = APSE_END; dz <= FRONT_WALL; dz++) {
                addTwistedColumn(blocks, dx, dz);
            }
        }
        addApseRoof(blocks, EldritchCathedrals::twistedWest, EldritchCathedrals::twistedEast);
        int west = TWIST_AXIS - TWIST_HALF;
        int east = TWIST_AXIS + TWIST_HALF;
        for (int bay = FIRST_BAY; bay < FRONT_WALL; bay += BAY) {
            addCurvedRib(blocks, bay);
            addFlyingButtress(blocks, west, WEST_OUT, bay);
            addFlyingButtress(blocks, east, EAST_OUT, bay);
        }
        addTranseptVault(blocks, NAVE_AXIS - TRANSEPT_REACH + 1, NAVE_AXIS + TRANSEPT_REACH - 1);
        addGables(blocks, west, east);
        addPorch(blocks, TWIST_DOOR);
        addDoorway(blocks, TWIST_DOOR);
        addRoseWindow(blocks, TWIST_DOOR, ROSE_HUB, FRONT_WALL);
        addSpire(blocks, TWIST_FRONT_TOWER, TOWER_SOUTH, TWIST_FRONT_SPIRE);
        addSpire(blocks, TWIST_EAST_TOWER, TWIST_EAST_TOWER_SOUTH, TWIST_EAST_SPIRE);
        addSpire(blocks, TWIST_WEST_TOWER, TWIST_WEST_TOWER_SOUTH, TWIST_WEST_SPIRE);
        blocks.add(new Block(TWIST_ALTAR, 1, ALTAR_SOUTH, Part.WALL));
        blocks.add(new Block(TWIST_ALTAR, ON_THE_ALTAR, ALTAR_SOUTH, Part.TECH));
        blocks.add(new Block(TWIST_CACHE, 1, CACHE_SOUTH, Part.CACHE));
        return blocks;
    }

    /**
     * The twisted plan's west wall on a row: the apse stepping out from its far end, the west transept's end, or the
     * nave's west wall.
     *
     * @param dz the row's offset south
     * @return the column
     */
    private static int twistedWest(int dz) {
        if (dz < TRANSEPT_NORTH) {
            return Math.max(TWIST_AXIS - TWIST_HALF, TWIST_APSE_FAR_WEST - TWIST_APSE_STEP * (dz - APSE_END));
        }
        return dz <= TRANSEPT_SOUTH ? NAVE_AXIS - TRANSEPT_REACH : TWIST_AXIS - TWIST_HALF;
    }

    /**
     * The twisted plan's east wall on a row: the east transept's end, or the apse's and the nave's straight east wall.
     *
     * @param dz the row's offset south
     * @return the column
     */
    private static int twistedEast(int dz) {
        boolean transept = dz >= TRANSEPT_NORTH && dz <= TRANSEPT_SOUTH;
        return transept ? NAVE_AXIS + TRANSEPT_REACH : TWIST_AXIS + TWIST_HALF;
    }

    private static boolean inTwistedPlan(int dx, int dz) {
        return dz >= APSE_END && dz <= FRONT_WALL && dx >= twistedWest(dz) && dx <= twistedEast(dz);
    }

    /**
     * Adds one column of the twisted plan: its floor, and on the plan's edge a wall up to the walls' top, leaning east
     * where it is one of the nave's long walls.
     *
     * @param blocks the cathedral's blocks so far
     * @param dx     the column's offset east
     * @param dz     the column's offset south
     */
    private static void addTwistedColumn(List<Block> blocks, int dx, int dz) {
        if (!inTwistedPlan(dx, dz)) {
            return;
        }
        blocks.add(new Block(dx, 0, dz, Part.FLOOR));
        if (!onEdge(EldritchCathedrals::inTwistedPlan, dx, dz)) {
            return;
        }
        boolean longWall = dz > TRANSEPT_SOUTH && dz < FRONT_WALL;
        for (int dy = 1; dy <= NAVE_WALL_TOP; dy++) {
            int lean = longWall ? lean(dy) : 0;
            blocks.add(new Block(dx + lean, dy, dz, Part.WALL));
            if (lean > lean(dy - 1)) {
                blocks.add(new Block(dx + lean - 1, dy, dz, Part.WALL));
            }
        }
    }

    /**
     * How far east a long wall of the twisted cathedral stands on a course.
     *
     * @param dy the course
     * @return the blocks east of its foot
     */
    private static int lean(int dy) {
        return dy < LEAN_FIRST ? 0 : Math.min(LEAN_MOST, (dy - LEAN_FIRST) / LEAN_EVERY + 1);
    }

    /**
     * Adds a curved rib of alien pillars over a bay of the twisted nave, springing beside its leaning walls' tops: each
     * course runs from its side's place on that course to its place on the next, so each step meets the next face to
     * face, as a stair does, the ridge a single pillar.
     * decision eldritch-cathedrals-come-as-nave-dome-and-twisted
     *
     * @param blocks the cathedral's blocks so far
     * @param dz     the bay's row
     */
    private static void addCurvedRib(List<Block> blocks, int dz) {
        int foot = TWIST_AXIS - TWIST_HALF + LEAN_MOST + 1;
        int ridge = RIB_WEST_SIDE.length - 1;
        for (int course = 0; course <= ridge; course++) {
            int next = Math.min(course + 1, ridge);
            int westSide = foot + RIB_WEST_SIDE[course];
            int westNext = foot + RIB_WEST_SIDE[next];
            int eastSide = westSide + ridge - course;
            int eastNext = westNext + ridge - next;
            for (int dx = westSide; dx <= westNext; dx++) {
                blocks.add(new Block(dx, NAVE_WALL_TOP + course, dz, Part.PILLAR));
            }
            for (int dx = eastNext; dx <= eastSide; dx++) {
                blocks.add(new Block(dx, NAVE_WALL_TOP + course, dz, Part.PILLAR));
            }
        }
    }
}
