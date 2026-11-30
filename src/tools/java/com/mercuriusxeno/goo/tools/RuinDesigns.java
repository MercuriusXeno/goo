package com.mercuriusxeno.goo.tools;

import com.mercuriusxeno.goo.tools.RuinDesign.Cell;
import java.util.List;
import java.util.Map;

/**
 * The shadowed basins' ruins, each drawn in three dimensions from the alien structure blocks, its states fixed by
 * design: a body stone, a trim that frames it in courses, ledges and plinths, pillars standing at its bays, tile
 * floors, and glyphs set only where a lintel, a keystone or a crown calls for one. Each ruin is broken along one
 * direction, its rubble lying where its walls fell; end stone, obsidian, anorthosite and diorite stand only as
 * foundation and rubble.
 * decision basin-ruin-is-rebuilt-from-alien-structure-blocks
 * decision buildings-place-material-families-by-design-never-by-roll
 */
final class RuinDesigns {

    private static final String RUIN_LOOT = "goo:chests/lunar_ruin";
    private static final String MATERIAL = "material";
    private static final String STYLE = "style";
    private static final String AXIS = "axis";
    private static final char OPEN = '.';
    /** A cell the template leaves to the world it is placed in. */
    private static final char KEEP = '~';
    /** The first open layer over the surface, for a ruin its start sinks four blocks. */
    private static final int GROUND = 4;
    private static final Map<Character, Cell> COMMON = Map.of(
            OPEN, Cell.of("minecraft:air"),
            KEEP, Cell.of("minecraft:structure_void"),
            'O', Cell.of("minecraft:obsidian"),
            'E', Cell.of("minecraft:end_stone"),
            'A', Cell.of("goo:anorthosite"),
            'D', Cell.of("minecraft:diorite"));

    private RuinDesigns() {
    }

    /**
     * Every ruin design.
     *
     * @return the designs
     */
    static List<RuinDesign> all() {
        return List.of(sunkenVault(), brokenHall(), toppledTower(), crystalSplit());
    }

    private static Map<Character, Cell> legend(Map<Character, Cell> own) {
        Map<Character, Cell> legend = new java.util.HashMap<>(COMMON);
        legend.putAll(own);
        return legend;
    }

    private static Cell stone(String material) {
        return Cell.of("goo:alien_stone", MATERIAL, material);
    }

    private static Cell glyph(String material) {
        return Cell.of("goo:alien_glyph", MATERIAL, material);
    }

    private static Cell tile(String material) {
        return Cell.of("goo:alien_tile", MATERIAL, material);
    }

    private static Cell pillar(String axis, String material, String style) {
        return Cell.of("goo:alien_pillar", AXIS, axis, MATERIAL, material, STYLE, style);
    }

    private static boolean solid(char cell) {
        return cell != OPEN && cell != KEEP && cell != 0;
    }

    /** Lays rubble on the ground at each cell of a list, x then z then the legend character. */
    private static void scatterRubble(RuinCanvas canvas, int y, Object[][] rubble) {
        for (Object[] piece : rubble) {
            canvas.set((int) piece[0], y, (int) piece[1], (char) piece[2]);
        }
    }

    // ---------------------------------------------------------------------------------------------------------------
    // The broken hall

    private static final int HALL_LENGTH = 30;
    private static final int HALL_HEIGHT = 16;
    private static final int HALL_WIDTH = 17;
    private static final int HALL_WEST = 3;
    private static final int HALL_EAST = 23;
    private static final int HALL_NORTH = 2;
    private static final int HALL_SOUTH = 14;
    private static final int HALL_AXIS = 8;
    /** The course the long walls' cornice lies at where they still stand whole. */
    private static final int HALL_CORNICE = 11;
    /** The bay lines down the nave, a pillar in each long wall and a buttress outside it. */
    private static final int[] HALL_BAYS = {3, 7, 11, 15, 19, 23};
    private static final int[] HALL_ARCADE_ROWS = {5, 11};
    private static final int[] HALL_ARCADE_XS = {7, 11, 15, 19};
    private static final int HALL_ARCADE_TOP = 9;
    /** The apse past the east wall, each row x, the first and last interior z, and the walls closing it. */
    private static final int[][] HALL_APSE = {{23, 5, 11}, {24, 5, 11}, {25, 6, 10}, {26, 7, 9}};
    private static final int[][] HALL_APSE_WALLS = {{24, 4}, {24, 12}, {25, 4}, {25, 5}, {25, 11}, {25, 12},
        {26, 5}, {26, 6}, {26, 10}, {26, 11}, {27, 6}, {27, 7}, {27, 8}, {27, 9}, {27, 10}};
    private static final int HALL_APSE_TOP = 8;

    /**
     * The broken hall: a long nave sunk to its floor in the basin, its west front still standing to a stepped gable
     * over a glyph-lintelled door, a stair climbing from the door to the ground; its long walls stand in bays between
     * banded pillars, buttressed outside, framed by a trim course at the floor, at the ground and at the cornice, one
     * glyph set at eye height in each bay; two arcades of pillars carry pointed arches down the nave, one arch still
     * spans it, and a stepped apse holds the chest on a raised dais. The north wall has slumped from the middle of the
     * nave eastward, its stones lying outside it, and the south wall is breached; one arcade pillar has fallen.
     *
     * @return the design
     */
    static RuinDesign brokenHall() {
        Map<Character, Cell> legend = legend(Map.of(
                'S', stone("smooth"),
                'R', tile("chiseled"),
                'G', glyph("chiseled"),
                'P', pillar("y", "inlaid", "banded"),
                'H', pillar("x", "inlaid", "banded"),
                'T', tile("hex_cells"),
                'L', tile("polished_glass"),
                'C', Cell.chest("west", RUIN_LOOT)));
        RuinCanvas hall = new RuinCanvas(HALL_LENGTH, HALL_HEIGHT, HALL_WIDTH, KEEP);
        layHallFloor(hall);
        raiseHallWalls(hall);
        raiseHallBays(hall);
        raiseHallArcades(hall);
        openHallFront(hall);
        dressHallApse(hall);
        ruinHall(hall);
        return new RuinDesign("lunar_ruin/hall", legend, hall.layers());
    }

    private static void layHallFloor(RuinCanvas hall) {
        for (int x = HALL_WEST + 1; x < HALL_EAST; x++) {
            hall.fill(x, 0, HALL_NORTH + 1, x, 0, HALL_SOUTH - 1, 'T');
            hall.fill(x, 1, HALL_NORTH + 1, x, HALL_HEIGHT - 1, HALL_SOUTH - 1, OPEN);
        }
        for (int[] row : HALL_APSE) {
            hall.fill(row[0], 0, row[1], row[0], 0, row[2], 'T');
            hall.fill(row[0], 1, row[1], row[0], HALL_HEIGHT - 1, row[2], OPEN);
        }
        for (int x = HALL_WEST + 1; x <= HALL_APSE[HALL_APSE.length - 1][0]; x++) {
            hall.set(x, 0, HALL_AXIS, 'L');
        }
    }

    /** The top course a hall wall cell reaches once broken. */
    private static int hallWallTop(int x, int z) {
        if (x == HALL_WEST) {
            return HALL_CORNICE + Math.max(0, 3 - Math.abs(z - HALL_AXIS));
        }
        if (z == HALL_NORTH && x > 9) {
            if (x >= 16 && x <= 18) {
                return x == 17 ? GROUND - 1 : GROUND;
            }
            return Math.max(GROUND + 1, HALL_CORNICE - (x - 9) * 2 / 3 - RuinCanvas.scatter(x, z, 1, 2));
        }
        if (z == HALL_SOUTH) {
            return Math.min(HALL_CORNICE, GROUND + 1 + Math.abs(x - 10) * 2 + RuinCanvas.scatter(x, z, 2, 2));
        }
        return HALL_CORNICE;
    }

    private static void raiseHallWall(RuinCanvas hall, int x, int z, int top) {
        hall.set(x, 0, z, 'A');
        for (int y = 1; y <= top; y++) {
            boolean course = y == 1 || y == GROUND + 1 || (y == top && top >= HALL_CORNICE);
            hall.set(x, y, z, course ? 'R' : 'S');
        }
    }

    private static void raiseHallWalls(RuinCanvas hall) {
        for (int x = HALL_WEST; x <= HALL_EAST; x++) {
            raiseHallWall(hall, x, HALL_NORTH, hallWallTop(x, HALL_NORTH));
            raiseHallWall(hall, x, HALL_SOUTH, hallWallTop(x, HALL_SOUTH));
        }
        for (int z = HALL_NORTH; z <= HALL_SOUTH; z++) {
            raiseHallWall(hall, HALL_WEST, z, hallWallTop(HALL_WEST, z));
        }
        int slumpedCorner = hallWallTop(HALL_EAST, HALL_NORTH);
        for (int z = HALL_NORTH + 1; z < HALL_APSE[0][1]; z++) {
            raiseHallWall(hall, HALL_EAST, z, Math.min(HALL_CORNICE, slumpedCorner + 2 * (z - HALL_NORTH)));
        }
        for (int z = HALL_APSE[0][2] + 1; z < HALL_SOUTH; z++) {
            raiseHallWall(hall, HALL_EAST, z, HALL_CORNICE);
        }
        for (int[] wall : HALL_APSE_WALLS) {
            int top = wall[1] < HALL_AXIS ? HALL_APSE_TOP - 2 - RuinCanvas.scatter(wall[0], wall[1], 3, 2)
                    : HALL_APSE_TOP;
            raiseHallWall(hall, wall[0], wall[1], top);
        }
    }

    /** Raises the pillar standing in each long wall at each bay, the buttress outside it, and a bay's glyph. */
    private static void raiseHallBays(RuinCanvas hall) {
        for (int bay : HALL_BAYS) {
            for (int[] side : new int[][] {{HALL_NORTH, -1}, {HALL_SOUTH, 1}}) {
                int wallTop = hallWallTop(bay, side[0]);
                int top = wallTop >= HALL_CORNICE ? wallTop + 2 : wallTop + RuinCanvas.scatter(bay, side[0], 4, 2);
                hall.fill(bay, 1, side[0], bay, top, side[0], 'P');
                raiseButtress(hall, bay, side[0] + side[1], bay, side[0] + 2 * side[1], wallTop);
            }
        }
        for (int z : new int[] {5, 11}) {
            hall.fill(HALL_WEST, 1, z, HALL_WEST, hallWallTop(HALL_WEST, z) + 2, z, 'P');
            raiseButtress(hall, HALL_WEST - 1, z, HALL_WEST - 2, z, HALL_CORNICE);
        }
        for (int bay = 0; bay < HALL_BAYS.length - 1; bay++) {
            int middle = (HALL_BAYS[bay] + HALL_BAYS[bay + 1]) / 2;
            for (int z : new int[] {HALL_NORTH, HALL_SOUTH}) {
                if (hallWallTop(middle, z) > GROUND) {
                    hall.set(middle, 3, z, 'G');
                }
            }
        }
    }

    /** A buttress stepping out from a wall: its inner cell stands four courses over the ground, its outer two. */
    private static void raiseButtress(RuinCanvas hall, int innerX, int innerZ, int outerX, int outerZ, int wallTop) {
        int innerTop = Math.min(GROUND + 4, wallTop);
        int outerTop = Math.min(GROUND + 1, wallTop);
        for (int y = GROUND; y <= innerTop; y++) {
            hall.set(innerX, y, innerZ, y == innerTop ? 'R' : 'S');
        }
        for (int y = GROUND; y <= outerTop; y++) {
            hall.set(outerX, y, outerZ, y == outerTop ? 'R' : 'S');
        }
    }

    /** Two arcades of pillars carrying pointed arches down the nave, and one arch still spanning it. */
    private static void raiseHallArcades(RuinCanvas hall) {
        int crossing = 15;
        for (int row : HALL_ARCADE_ROWS) {
            for (int x : HALL_ARCADE_XS) {
                hall.fill(x, 1, row, x, x == crossing ? HALL_ARCADE_TOP + 1 : HALL_ARCADE_TOP, row, 'P');
            }
            for (int arch = 0; arch < HALL_ARCADE_XS.length - 1; arch++) {
                int from = HALL_ARCADE_XS[arch];
                hall.set(from + 1, HALL_ARCADE_TOP - 1, row, 'S');
                hall.set(from + 3, HALL_ARCADE_TOP - 1, row, 'S');
                hall.fill(from + 1, HALL_ARCADE_TOP, row, from + 3, HALL_ARCADE_TOP, row, 'S');
                hall.set(from + 2, HALL_ARCADE_TOP, row, 'G');
            }
        }
        int spring = HALL_ARCADE_TOP + 1;
        hall.set(crossing, spring, 6, 'S');
        hall.set(crossing, spring, 10, 'S');
        hall.fill(crossing, spring + 1, 6, crossing, spring + 1, 7, 'S');
        hall.fill(crossing, spring + 1, 9, crossing, spring + 1, 10, 'S');
        hall.fill(crossing, spring + 2, 7, crossing, spring + 2, 9, 'S');
        hall.set(crossing, spring + 2, HALL_AXIS, 'G');
        int apse = HALL_EAST;
        hall.set(apse, 8, 5, 'S');
        hall.set(apse, 8, 11, 'S');
        hall.fill(apse, 9, 5, apse, 9, 6, 'S');
        hall.fill(apse, 9, 10, apse, 9, 11, 'S');
        hall.fill(apse, 10, 5, apse, 10, 11, 'S');
        hall.set(apse, 10, HALL_AXIS, 'G');
        hall.fill(apse, HALL_CORNICE, 5, apse, HALL_CORNICE, 11, 'R');
    }

    /** The west front: a glyph-lintelled door, a lancet over it, and a stair climbing from the door to the ground. */
    private static void openHallFront(RuinCanvas hall) {
        hall.fill(HALL_WEST, 1, 7, HALL_WEST, GROUND, 9, OPEN);
        hall.set(HALL_WEST, GROUND + 1, HALL_AXIS, 'G');
        hall.fill(HALL_WEST, 8, HALL_AXIS, HALL_WEST, 10, HALL_AXIS, OPEN);
        hall.fill(HALL_WEST, 8, 7, HALL_WEST, 10, 7, 'R');
        hall.fill(HALL_WEST, 8, 9, HALL_WEST, 10, 9, 'R');
        for (int step = 1; step <= 3; step++) {
            int x = HALL_WEST - step;
            hall.fill(x, step, 7, x, step, 9, 'R');
            hall.fill(x, step + 1, 7, x, GROUND - 1, 9, OPEN);
        }
    }

    /** The apse's raised dais holding the chest, under a glyph in the apse's end wall. */
    private static void dressHallApse(RuinCanvas hall) {
        for (int[] row : HALL_APSE) {
            if (row[0] > HALL_EAST) {
                hall.fill(row[0], 1, row[1], row[0], 1, row[2], 'T');
            }
        }
        hall.set(25, 2, HALL_AXIS, 'C');
        hall.set(27, 3, HALL_AXIS, 'G');
    }

    /** One arcade pillar fallen along the nave with its arch, and the slumped north wall's stones outside it. */
    private static void ruinHall(RuinCanvas hall) {
        int fallen = HALL_ARCADE_XS[3];
        int row = HALL_ARCADE_ROWS[1];
        hall.fill(fallen, 3, row, fallen, HALL_ARCADE_TOP, row, OPEN);
        hall.fill(fallen - 2, HALL_ARCADE_TOP - 1, row, fallen - 1, HALL_ARCADE_TOP, row, OPEN);
        hall.fill(fallen - 3, 1, row - 1, fallen + 1, 1, row - 1, 'H');
        scatterRubble(hall, 1, new Object[][] {
            {16, 3, 'S'}, {17, 3, 'R'}, {17, 4, 'D'}, {18, 3, 'A'}, {20, 3, 'S'}, {10, 13, 'S'}, {11, 13, 'A'},
            {9, 12, 'R'}, {21, 12, 'S'}});
        hall.set(16, 2, 3, 'S');
        for (int x = 13; x <= 22; x++) {
            for (int z = 0; z < HALL_NORTH; z++) {
                if (hall.at(x, GROUND, z) == KEEP) {
                    int pick = RuinCanvas.scatter(x, z, 5, 5);
                    hall.set(x, GROUND, z, pick == 0 ? 'S' : pick == 1 ? 'R' : pick == 2 ? 'A' : KEEP);
                }
            }
        }
        hall.set(17, GROUND + 1, 1, 'S');
        hall.set(16, GROUND, 0, 'D');
        scatterRubble(hall, GROUND, new Object[][] {
            {9, 15, 'S'}, {10, 15, 'R'}, {11, 16, 'D'}, {10, 16, 'S'}, {12, 15, 'A'}});
    }

    // ---------------------------------------------------------------------------------------------------------------
    // The sunken vault

    private static final int VAULT_SIDE = 17;
    private static final int VAULT_HEIGHT = 17;
    private static final int VAULT_OUTER = 2;
    private static final int VAULT_INNER = 5;
    private static final int VAULT_MIDDLE = 8;
    private static final int VAULT_CORNICE = 9;
    private static final int VAULT_CROWN_CORNICE = 14;

    /**
     * The sunken vault: a stepped tomb of seamed alien stone, its lower room buried under the basin floor round the
     * chest, a polished glass ceiling holed through over it; over the ground the first tier stands framed by a glazed
     * plinth and a projecting cornice, runed pillars at its corners and bays, a glyph over its door; the second tier
     * steps in over a tiled roof, a glyph on each face and pillars rising at its corners, open down to the room
     * below. It has collapsed from its south-east corner, its stones spilling out there.
     *
     * @return the design
     */
    static RuinDesign sunkenVault() {
        Map<Character, Cell> legend = legend(Map.of(
                'S', stone("xeno_seam"),
                'V', stone("glazed"),
                'G', glyph("xeno_runes"),
                'P', pillar("y", "xeno_runes", "runed"),
                'L', tile("polished_glass"),
                'C', Cell.chest("north", RUIN_LOOT)));
        RuinCanvas vault = new RuinCanvas(VAULT_SIDE, VAULT_HEIGHT, VAULT_SIDE, KEEP);
        int far = VAULT_SIDE - 1 - VAULT_OUTER;
        buildVaultLowerRoom(vault, far);
        buildVaultFirstTier(vault, far);
        buildVaultSecondTier(vault);
        collapseVault(vault);
        return new RuinDesign("lunar_ruin/vault", legend, vault.layers());
    }

    private static boolean onRing(int x, int z, int near, int far) {
        boolean inside = x >= near && x <= far && z >= near && z <= far;
        return inside && (x == near || x == far || z == near || z == far);
    }

    private static boolean ringCorner(int x, int z, int near, int far) {
        return (x == near || x == far) && (z == near || z == far);
    }

    private static void buildVaultLowerRoom(RuinCanvas vault, int far) {
        int near = VAULT_OUTER;
        vault.fill(near, 0, near, far, 0, far, 'O');
        vault.fill(near + 1, 0, near + 1, far - 1, 0, far - 1, 'L');
        vault.fill(near + 1, 1, near + 1, far - 1, GROUND - 1, far - 1, OPEN);
        for (int x = near; x <= far; x++) {
            for (int z = near; z <= far; z++) {
                if (!onRing(x, z, near, far)) {
                    continue;
                }
                boolean bay = x == 5 || x == 11 || z == 5 || z == 11 || ringCorner(x, z, near, far);
                vault.fill(x, 1, z, x, GROUND - 1, z, bay ? 'P' : 'S');
            }
        }
        vault.set(VAULT_MIDDLE, 2, near, 'G');
        vault.set(VAULT_MIDDLE, 2, far, 'G');
        vault.set(near, 2, VAULT_MIDDLE, 'G');
        vault.set(far, 2, VAULT_MIDDLE, 'G');
        vault.fill(near + 1, GROUND, near + 1, far - 1, GROUND, far - 1, 'L');
        for (int x = near + 1; x < far; x++) {
            for (int z = near + 1; z < far; z++) {
                int reach = (x - VAULT_MIDDLE) * (x - VAULT_MIDDLE) + (z - VAULT_MIDDLE) * (z - VAULT_MIDDLE);
                if (reach + RuinCanvas.scatter(x, z, 6, 3) <= 3) {
                    vault.set(x, GROUND, z, OPEN);
                }
            }
        }
        scatterRubble(vault, 1, new Object[][] {
            {8, 8, 'A'}, {7, 8, 'L'}, {8, 9, 'S'}, {9, 7, 'D'}, {4, 4, 'E'}});
        vault.set(VAULT_MIDDLE, 2, VAULT_MIDDLE, 'D');
        vault.set(VAULT_MIDDLE, 1, far - 1, 'C');
    }

    private static void buildVaultFirstTier(RuinCanvas vault, int far) {
        int near = VAULT_OUTER;
        vault.fill(near + 1, GROUND + 1, near + 1, far - 1, VAULT_CORNICE - 1, far - 1, OPEN);
        for (int x = near - 1; x <= far + 1; x++) {
            for (int z = near - 1; z <= far + 1; z++) {
                if (onRing(x, z, near - 1, far + 1)) {
                    vault.set(x, GROUND, z, 'V');
                    vault.set(x, VAULT_CORNICE, z, 'V');
                }
                if (!onRing(x, z, near, far)) {
                    continue;
                }
                boolean corner = ringCorner(x, z, near, far);
                boolean bay = x == 5 || x == 11 || z == 5 || z == 11;
                vault.set(x, GROUND, z, corner || bay ? 'P' : 'V');
                for (int y = GROUND + 1; y < VAULT_CORNICE; y++) {
                    vault.set(x, y, z, corner || bay ? 'P' : 'S');
                }
                vault.set(x, VAULT_CORNICE, z, corner || bay ? 'P' : 'V');
                if (corner || bay) {
                    vault.fill(x, VAULT_CORNICE + 1, z, x, VAULT_CORNICE + (corner ? 2 : 1), z, 'P');
                }
            }
        }
        vault.fill(7, GROUND + 1, near, 9, GROUND + 3, near, OPEN);
        vault.set(7, GROUND + 4, near, 'V');
        vault.set(VAULT_MIDDLE, GROUND + 4, near, 'G');
        vault.set(9, GROUND + 4, near, 'V');
        vault.fill(VAULT_MIDDLE, GROUND + 2, far, VAULT_MIDDLE, GROUND + 3, far, OPEN);
        vault.fill(near, GROUND + 2, VAULT_MIDDLE, near, GROUND + 3, VAULT_MIDDLE, OPEN);
        vault.fill(far, GROUND + 2, VAULT_MIDDLE, far, GROUND + 3, VAULT_MIDDLE, OPEN);
        for (int x = near + 1; x < far; x++) {
            for (int z = near + 1; z < far; z++) {
                boolean inWell = x > VAULT_INNER && x < VAULT_SIDE - 1 - VAULT_INNER && z > VAULT_INNER
                        && z < VAULT_SIDE - 1 - VAULT_INNER;
                if (!inWell) {
                    vault.set(x, VAULT_CORNICE, z, 'L');
                }
            }
        }
        vault.set(5, GROUND + 1, 13, 'A');
        vault.set(12, GROUND + 1, 4, 'D');
    }

    private static void buildVaultSecondTier(RuinCanvas vault) {
        int near = VAULT_INNER;
        int far = VAULT_SIDE - 1 - VAULT_INNER;
        vault.fill(near + 1, VAULT_CORNICE, near + 1, far - 1, VAULT_HEIGHT - 2, far - 1, OPEN);
        for (int x = near; x <= far; x++) {
            for (int z = near; z <= far; z++) {
                if (!onRing(x, z, near, far)) {
                    continue;
                }
                boolean corner = ringCorner(x, z, near, far);
                for (int y = VAULT_CORNICE + 1; y <= VAULT_CROWN_CORNICE; y++) {
                    vault.set(x, y, z, corner ? 'P' : y == VAULT_CROWN_CORNICE ? 'V' : 'S');
                }
                if (corner) {
                    vault.fill(x, VAULT_CROWN_CORNICE + 1, z, x, VAULT_CROWN_CORNICE + 2, z, 'P');
                }
            }
        }
        int crest = VAULT_CORNICE + 2;
        vault.set(VAULT_MIDDLE, crest, near, 'G');
        vault.set(VAULT_MIDDLE, crest, far, 'G');
        vault.set(near, crest, VAULT_MIDDLE, 'G');
        vault.set(far, crest, VAULT_MIDDLE, 'G');
    }

    /** The vault falls in from its south-east corner: the further a cell lies that way, the lower it is cut. */
    private static void collapseVault(RuinCanvas vault) {
        for (int x = 0; x < VAULT_SIDE; x++) {
            for (int z = 0; z < VAULT_SIDE; z++) {
                int toward = Math.max(0, x + z - 17);
                int limit = VAULT_HEIGHT - 1 - 2 * toward - RuinCanvas.scatter(x, z, 7, 2);
                for (int y = Math.max(GROUND + 1, limit + 1); y < VAULT_HEIGHT; y++) {
                    vault.set(x, y, z, KEEP);
                }
            }
        }
        for (int x = 9; x < VAULT_SIDE; x++) {
            for (int z = 9; z < VAULT_SIDE; z++) {
                boolean outside = x > VAULT_SIDE - 1 - VAULT_OUTER || z > VAULT_SIDE - 1 - VAULT_OUTER;
                if (outside && vault.at(x, GROUND, z) == KEEP && x + z >= 22) {
                    int pick = RuinCanvas.scatter(x, z, 8, 6);
                    vault.set(x, GROUND, z, pick == 0 ? 'S' : pick == 1 ? 'V' : pick == 2 ? 'D' : KEEP);
                }
            }
        }
        scatterRubble(vault, GROUND + 1, new Object[][] {{12, 12, 'S'}, {13, 11, 'V'}, {11, 13, 'A'}});
    }

    // ---------------------------------------------------------------------------------------------------------------
    // The toppled tower

    private static final int TOWER_LENGTH = 31;
    private static final int TOWER_HEIGHT = 10;
    private static final int TOWER_ACROSS = 11;
    /** The fallen shaft's axis lies on the ground layer, so the tower lies half sunk. */
    private static final int TOWER_AXIS_Y = GROUND;
    private static final int TOWER_AXIS_Z = 5;
    private static final int TOWER_BASE = 3;
    private static final int TOWER_CROWN = 28;
    private static final int TOWER_COLLAR = 25;
    private static final int[] TOWER_RIBS = {6, 12, 18};
    private static final int[] TOWER_FLOORS = {10, 19};
    private static final int[] TOWER_WINDOWS = {7, 17, 23};

    /** Whether an offset from the shaft's axis lies inside the chamfered square of a radius. */
    private static boolean inOctagon(int radius, int dy, int dz) {
        return Math.max(Math.abs(dy), Math.abs(dz)) <= radius && Math.abs(dy) + Math.abs(dz) <= radius + radius / 2;
    }

    /**
     * The toppled tower: an octagonal alien tower fallen along the basin floor and half sunk in it, its Lustrous shaft
     * framed into bays by Gloam tile ribs run through its wall and lined with fluted pillars down its edges, so no
     * Lustrous wall ends bare; its old Inlaid floors stand across it between three rooms, each cut by a hatch, a
     * tile-jambed window under a glyph keystone into each room; a flared collar and a Gloam tile crown close its top
     * end, glyphs set round the crown and on its cap, its spire snapped off beside it. Two bays of its upper side lie
     * broken open down to its edge pillars over the middle room and the crown room, a flank bay opens the base room, and
     * the base lies broken off at a chipped tile ring with rubble spilt round it.
     * decision alien-walls-are-capped-filler-stone
     *
     * @return the design
     */
    static RuinDesign toppledTower() {
        Map<Character, Cell> legend = legend(Map.of(
                'S', stone("iridescent"),
                'V', tile("glazed"),
                'G', glyph("iridescent"),
                'H', pillar("x", "iridescent", "fluted"),
                'T', tile("inlaid"),
                'C', Cell.chest("west", RUIN_LOOT)));
        RuinCanvas tower = new RuinCanvas(TOWER_LENGTH, TOWER_HEIGHT, TOWER_ACROSS, KEEP);
        for (int x = TOWER_BASE; x <= TOWER_CROWN; x++) {
            for (int y = 0; y < TOWER_HEIGHT; y++) {
                for (int z = 0; z < TOWER_ACROSS; z++) {
                    tower.set(x, y, z, towerCell(x, y - TOWER_AXIS_Y, z - TOWER_AXIS_Z));
                }
            }
        }
        dressTower(tower);
        breakTower(tower);
        return new RuinDesign("lunar_ruin/tower", legend, tower.layers());
    }

    private static char towerCell(int x, int dy, int dz) {
        boolean crown = x >= TOWER_COLLAR;
        if (x == TOWER_CROWN) {
            if (!inOctagon(4, dy, dz)) {
                return KEEP;
            }
            return Math.abs(dy) + Math.abs(dz) == 0 ? 'G' : 'V';
        }
        if (inOctagon(3, dy, dz)) {
            boolean floor = isOneOf(x, TOWER_FLOORS) && !(Math.abs(dy) <= 1 && Math.abs(dz) <= 1);
            return floor ? 'T' : OPEN;
        }
        boolean rib = x == TOWER_BASE || x == TOWER_COLLAR || isOneOf(x, TOWER_RIBS);
        if (inOctagon(4, dy, dz)) {
            if (isTowerEdge(dy, dz) && !crown) {
                return 'H';
            }
            return rib ? 'V' : 'S';
        }
        if (inOctagon(5, dy, dz)) {
            if (rib || x == TOWER_CROWN - 1) {
                return 'V';
            }
            return crown ? 'S' : KEEP;
        }
        return KEEP;
    }

    /** Whether an offset from the shaft's axis is one of the eight edges a fluted pillar runs down. */
    private static boolean isTowerEdge(int dy, int dz) {
        return Math.abs(dy) == 4 && Math.abs(dz) == 2 || Math.abs(dy) == 2 && Math.abs(dz) == 4;
    }

    private static boolean isOneOf(int value, int[] values) {
        for (int candidate : values) {
            if (candidate == value) {
                return true;
            }
        }
        return false;
    }

    private static void dressTower(RuinCanvas tower) {
        int crownRing = TOWER_CROWN - 2;
        tower.set(crownRing, TOWER_AXIS_Y + 5, TOWER_AXIS_Z, 'G');
        tower.set(crownRing, TOWER_AXIS_Y, TOWER_AXIS_Z + 5, 'G');
        tower.set(crownRing, TOWER_AXIS_Y, TOWER_AXIS_Z - 5, 'G');
        tower.fill(TOWER_CROWN + 1, TOWER_AXIS_Y, TOWER_AXIS_Z, TOWER_CROWN + 2, TOWER_AXIS_Y, TOWER_AXIS_Z, 'H');
        for (int window : TOWER_WINDOWS) {
            for (int side : new int[] {-4, 4}) {
                int z = TOWER_AXIS_Z + side;
                tower.fill(window, TOWER_AXIS_Y, z, window, TOWER_AXIS_Y + 1, z, OPEN);
                tower.fill(window - 1, TOWER_AXIS_Y, z, window - 1, TOWER_AXIS_Y + 1, z, 'V');
                tower.fill(window + 1, TOWER_AXIS_Y, z, window + 1, TOWER_AXIS_Y + 1, z, 'V');
                tower.set(window, TOWER_AXIS_Y + 2, z, 'G');
            }
        }
        tower.set(24, 1, TOWER_AXIS_Z, 'C');
    }

    /**
     * The tower broke at its base and lies split along its upper side, its rubble round the broken base; every break
     * spans whole bays, so it ends on a tile rib along the shaft and on the edge pillars across it.
     */
    private static void breakTower(RuinCanvas tower) {
        breakTowerTop(tower, TOWER_RIBS[1] + 1, TOWER_RIBS[2] - 1);
        breakTowerTop(tower, TOWER_RIBS[2] + 1, TOWER_COLLAR - 1);
        for (int x = TOWER_RIBS[0] + 1; x < TOWER_RIBS[1]; x++) {
            for (int dy = 0; dy <= 1; dy++) {
                for (int z = TOWER_AXIS_Z + 3; z < TOWER_ACROSS; z++) {
                    tower.set(x, TOWER_AXIS_Y + dy, z, KEEP);
                }
            }
        }
        for (int y = GROUND; y < TOWER_HEIGHT; y++) {
            for (int z = 0; z < TOWER_ACROSS; z++) {
                boolean ring = !inOctagon(4, y - TOWER_AXIS_Y, z - TOWER_AXIS_Z);
                if (ring && RuinCanvas.scatter(y, z, 11, 2) == 0 && solid(tower.at(TOWER_BASE, y, z))) {
                    tower.set(TOWER_BASE, y, z, KEEP);
                }
            }
        }
        for (int x = 0; x < TOWER_BASE; x++) {
            for (int z = 1; z < TOWER_ACROSS - 1; z++) {
                int pick = RuinCanvas.scatter(x, z, 13, 7);
                char piece = pick == 0 ? 'S' : pick == 1 ? 'V' : pick == 2 ? 'A' : pick == 3 ? 'D' : KEEP;
                tower.set(x, GROUND, z, piece);
            }
        }
        tower.set(2, GROUND + 1, 4, 'S');
        tower.set(1, GROUND + 1, 6, 'O');
        tower.set(11, GROUND, 0, 'S');
        tower.set(13, GROUND, 10, 'V');
        scatterRubble(tower, 1, new Object[][] {{4, 5, 'D'}, {5, 4, 'A'}, {4, 6, 'S'}, {13, 5, 'S'}, {14, 4, 'E'}});
    }

    /**
     * Breaks the tower's upper side open from x to x, two courses over the axis up, sparing that course's edge pillar
     * line and the window keystones set in it.
     */
    private static void breakTowerTop(RuinCanvas tower, int fromX, int toX) {
        int pillarCourse = TOWER_AXIS_Y + 2;
        for (int x = fromX; x <= toX; x++) {
            for (int y = pillarCourse; y < TOWER_HEIGHT; y++) {
                for (int z = 0; z < TOWER_ACROSS; z++) {
                    boolean edgeLine = y == pillarCourse && isTowerEdge(2, z - TOWER_AXIS_Z);
                    if (!edgeLine && solid(tower.at(x, y, z))) {
                        tower.set(x, y, z, KEEP);
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------------------------------------------------------
    // The crystal-split ruin

    private static final int SPLIT_SIDE = 17;
    private static final int SPLIT_HEIGHT = 13;
    private static final int SPLIT_NEAR = 2;
    private static final int SPLIT_FAR = SPLIT_SIDE - 1 - SPLIT_NEAR;
    /** The tile floor's layer, over the obsidian footing. */
    private static final int SPLIT_FLOOR = 1;
    /** How many courses the split's north half has lifted over its south half. */
    private static final int SPLIT_LIFT = 2;
    private static final int SPLIT_WALL = 6;
    private static final int SPLIT_TOWER = 8;
    private static final int SPLIT_BEAM_X = 8;
    /** The crack's middle z at each x across the floor, from the west wall to the east. */
    private static final int[] SPLIT_CRACK = {9, 9, 8, 8, 8, 7, 7, 8, 8, 9, 9, 10, 10};
    /** Cells the crack widens or branches into, each x then z. */
    private static final int[][] SPLIT_BRANCH = {{5, 9}, {6, 7}, {9, 7}, {9, 6}, {10, 5}, {12, 10}};

    /**
     * The crystal-split ruin: a square alien shrine of smooth moon-carved stone on an obsidian footing, banded by hex
     * tile courses, its corners standing as buttressed towers on runed pillars, split in two by a crack running across
     * its inlaid tile floor from wall to wall and up through both walls in a widening gap, glyphs set along the gap's
     * edges. The north half has lifted two courses over the south, its walls, floor and the roof beam it carries standing
     * higher across the split; the crack cells are the floor's only open cells, so the void crystals its own
     * processor list places burst up through them.
     *
     * @return the design
     */
    static RuinDesign crystalSplit() {
        Map<Character, Cell> legend = legend(Map.of(
                'S', stone("smooth"),
                'V', tile("hex_cells"),
                'G', glyph("smooth"),
                'P', pillar("y", "hex_cells", "runed"),
                'Z', pillar("z", "hex_cells", "runed"),
                'T', tile("inlaid"),
                'C', Cell.chest("north", RUIN_LOOT)));
        RuinCanvas split = new RuinCanvas(SPLIT_SIDE, SPLIT_HEIGHT, SPLIT_SIDE, KEEP);
        laySplitFloor(split);
        raiseSplitWalls(split);
        raiseSplitTowers(split);
        splitTheWalls(split);
        laySplitBeam(split);
        scatterRubble(split, SPLIT_FLOOR + 1, new Object[][] {{10, 11, 'A'}, {11, 12, 'E'}, {9, 12, 'Z'}});
        scatterRubble(split, SPLIT_FLOOR + 2, new Object[][] {{4, 4, 'D'}, {11, 5, 'S'}, {12, 4, 'V'}});
        split.set(5, SPLIT_FLOOR + 1, 12, 'C');
        return new RuinDesign("lunar_ruin/split", legend, split.layers());
    }

    private static int crackZ(int x) {
        int index = Math.max(0, Math.min(SPLIT_CRACK.length - 1, x - SPLIT_NEAR));
        return SPLIT_CRACK[index];
    }

    private static boolean isCrack(int x, int z) {
        if (x <= SPLIT_NEAR || x >= SPLIT_FAR) {
            return false;
        }
        if (z == crackZ(x)) {
            return true;
        }
        for (int[] branch : SPLIT_BRANCH) {
            if (branch[0] == x && branch[1] == z) {
                return true;
            }
        }
        return false;
    }

    /** The highest course of the floor a cell stands on: the north half lifted over the south. */
    private static int splitFloorTop(int x, int z) {
        return z < crackZ(x) ? SPLIT_FLOOR + SPLIT_LIFT : SPLIT_FLOOR;
    }

    private static void laySplitFloor(RuinCanvas split) {
        split.fill(SPLIT_NEAR, 0, SPLIT_NEAR, SPLIT_FAR, 0, SPLIT_FAR, 'O');
        for (int x = SPLIT_NEAR; x <= SPLIT_FAR; x++) {
            for (int z = SPLIT_NEAR; z <= SPLIT_FAR; z++) {
                int top = splitFloorTop(x, z);
                split.fill(x, SPLIT_FLOOR, z, x, top, z, 'T');
                split.fill(x, top + 1, z, x, SPLIT_HEIGHT - 1, z, OPEN);
                if (isCrack(x, z)) {
                    split.fill(x, SPLIT_FLOOR, z, x, SPLIT_FLOOR + 1, z, OPEN);
                }
            }
        }
    }

    private static void raiseSplitWalls(RuinCanvas split) {
        for (int x = SPLIT_NEAR; x <= SPLIT_FAR; x++) {
            for (int z = SPLIT_NEAR; z <= SPLIT_FAR; z++) {
                if (!onRing(x, z, SPLIT_NEAR, SPLIT_FAR)) {
                    continue;
                }
                int base = splitFloorTop(x, z) + 1;
                int top = base + SPLIT_WALL;
                for (int y = base; y <= SPLIT_HEIGHT - 1; y++) {
                    boolean course = y == base || y == top;
                    split.set(x, y, z, y > top ? KEEP : course ? 'V' : 'S');
                }
            }
        }
        for (int middle : new int[] {5, 11}) {
            raiseSplitButtress(split, middle, SPLIT_NEAR - 1);
            raiseSplitButtress(split, middle, SPLIT_FAR + 1);
            raiseSplitButtress(split, SPLIT_NEAR - 1, middle);
            raiseSplitButtress(split, SPLIT_FAR + 1, middle);
        }
    }

    private static void raiseSplitButtress(RuinCanvas split, int x, int z) {
        for (int y = GROUND; y <= GROUND + 3; y++) {
            split.set(x, y, z, y == GROUND + 3 ? 'V' : 'S');
        }
    }

    /** A two-by-two tower at each corner on a runed pillar at its outer corner; the south-east tower is broken. */
    private static void raiseSplitTowers(RuinCanvas split) {
        for (int cornerX : new int[] {SPLIT_NEAR, SPLIT_FAR}) {
            for (int cornerZ : new int[] {SPLIT_NEAR, SPLIT_FAR}) {
                int outX = cornerX == SPLIT_NEAR ? cornerX - 1 : cornerX + 1;
                int outZ = cornerZ == SPLIT_NEAR ? cornerZ - 1 : cornerZ + 1;
                int base = splitFloorTop(cornerX, cornerZ) + 1;
                boolean broken = cornerX == SPLIT_FAR && cornerZ == SPLIT_FAR;
                int top = base + (broken ? 4 : SPLIT_TOWER);
                for (int x : new int[] {cornerX, outX}) {
                    for (int z : new int[] {cornerZ, outZ}) {
                        boolean pillar = x == outX && z == outZ;
                        int from = x == cornerX && z == cornerZ ? base : GROUND;
                        for (int y = from; y <= top; y++) {
                            split.set(x, y, z, pillar ? 'P' : y == top ? 'V' : 'S');
                        }
                    }
                }
            }
        }
    }

    /** Opens the gap the crack climbs through each wall it meets, widening upward, glyphs lining its edges. */
    private static void splitTheWalls(RuinCanvas split) {
        for (int wall : new int[] {SPLIT_NEAR, SPLIT_FAR}) {
            int middle = crackZ(wall);
            for (int y = SPLIT_FLOOR + 1; y < SPLIT_HEIGHT; y++) {
                int reach = (y - SPLIT_FLOOR - 1) / 3;
                split.fill(wall, y, middle - reach, wall, y, middle + reach, KEEP);
                if (y == GROUND + 1 || y == GROUND + 4) {
                    for (int side : new int[] {-1, 1}) {
                        int edge = middle + side * (reach + 1);
                        if (solid(split.at(wall, y, edge))) {
                            split.set(wall, y, edge, 'G');
                        }
                    }
                }
            }
        }
        for (int[] spill : new int[][] {{0, 8}, {1, 10}, {0, 10}, {15, 10}, {16, 11}, {15, 8}}) {
            split.set(spill[0], GROUND, spill[1], (spill[0] + spill[1]) % 2 == 0 ? 'S' : 'A');
        }
    }

    /** The roof beam across the shrine, carried higher on the lifted north half, broken over the crack. */
    private static void laySplitBeam(RuinCanvas split) {
        int crack = crackZ(SPLIT_BEAM_X);
        int northY = splitFloorTop(SPLIT_BEAM_X, SPLIT_NEAR) + 1 + SPLIT_WALL + 1;
        int southY = splitFloorTop(SPLIT_BEAM_X, SPLIT_FAR) + 1 + SPLIT_WALL + 1;
        split.fill(SPLIT_BEAM_X, northY, SPLIT_NEAR, SPLIT_BEAM_X, northY, crack - 2, 'Z');
        split.fill(SPLIT_BEAM_X, southY, crack + 3, SPLIT_BEAM_X, southY, SPLIT_FAR, 'Z');
    }
}
