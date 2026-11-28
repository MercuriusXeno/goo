package com.mercuriusxeno.goo.tools;

import com.mercuriusxeno.goo.tools.RuinDesign.Cell;
import java.util.List;
import java.util.Map;

/**
 * The shadowed basins' ruins, each drawn layer by layer from the alien structure blocks, its states fixed by design,
 * one material family per part; end stone, obsidian, anorthosite and diorite stand only as foundation and rubble.
 * decision basin-ruin-is-rebuilt-from-alien-structure-blocks
 * decision buildings-place-material-families-by-design-never-by-roll
 */
final class RuinDesigns {

    private static final String RUIN_LOOT = "goo:chests/lunar_ruin";
    private static final String MATERIAL = "material";
    private static final String STYLE = "style";
    private static final String AXIS = "axis";
    private static final Cell AIR = Cell.of("minecraft:air");
    /** A cell the template leaves to the world it is placed in. */
    private static final Cell KEEP = Cell.of("minecraft:structure_void");
    private static final Cell OBSIDIAN = Cell.of("minecraft:obsidian");
    private static final Cell END_STONE = Cell.of("minecraft:end_stone");
    private static final Cell ANORTHOSITE = Cell.of("goo:anorthosite");
    private static final Cell DIORITE = Cell.of("minecraft:diorite");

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

    /** The split ruin's side along x and z, and its height. */
    private static final int SPLIT_SIDE = 13;
    private static final int SPLIT_HEIGHT = 9;
    /** Its tile floor's layer, over the obsidian footing, and the layer its rune band runs at. */
    private static final int SPLIT_FLOOR = 1;
    private static final int SPLIT_BAND = 3;
    /** The top layer each wall cell reaches, one digit a cell along its wall. */
    private static final String SPLIT_NORTH = "8665456776568";
    private static final String SPLIT_SOUTH = "8576654456678";
    private static final String SPLIT_WEST = "8775666516568";
    private static final String SPLIT_EAST = "8656166776778";
    /** The crack running through the floor from the west wall to the east, its branches, each cell x then z. */
    private static final int[][] SPLIT_CRACK = {
        {1, 8}, {2, 8}, {3, 7}, {4, 7}, {5, 6}, {6, 6}, {7, 6}, {8, 5}, {9, 5}, {10, 4}, {11, 4},
        {6, 7}, {6, 8}, {5, 9}, {8, 4}, {8, 3},
    };

    /**
     * The crystal-split ruin: a square alien building on an obsidian footing, its smooth moon-carved stone walls
     * banded with smooth glyphs and hex celled runed pillars at its corners, broken to uneven heights and split
     * through where a crack runs across its inlaid tile floor from wall to wall; the crack cells are the floor's only
     * open cells, so the void crystals its own processor list places burst up through them, rubble and the chest on
     * the tiles beside.
     *
     * @return the design
     */
    static RuinDesign crystalSplit() {
        Map<Character, Cell> legend = Map.ofEntries(
                Map.entry('.', AIR),
                Map.entry('P', Cell.of("goo:alien_pillar", AXIS, "y", MATERIAL, "hex_cells", STYLE, "runed")),
                Map.entry('S', Cell.of("goo:alien_stone", MATERIAL, "smooth")),
                Map.entry('G', Cell.of("goo:alien_glyph", MATERIAL, "smooth")),
                Map.entry('T', Cell.of("goo:alien_tile", MATERIAL, "inlaid")),
                Map.entry('A', ANORTHOSITE), Map.entry('O', OBSIDIAN), Map.entry('E', END_STONE),
                Map.entry('D', DIORITE), Map.entry('C', Cell.chest("east", RUIN_LOOT)));
        int last = SPLIT_SIDE - 1;
        char[][][] split = filled(SPLIT_SIDE, SPLIT_HEIGHT, SPLIT_SIDE, '.');
        for (int x = 0; x <= last; x++) {
            for (int z = 0; z <= last; z++) {
                split[0][z][x] = 'O';
                boolean corner = (x == 0 || x == last) && (z == 0 || z == last);
                boolean wall = x == 0 || z == 0 || x == last || z == last;
                if (!wall) {
                    split[SPLIT_FLOOR][z][x] = 'T';
                    continue;
                }
                int top = splitWallTop(x, z, last);
                for (int y = SPLIT_FLOOR; y <= top; y++) {
                    split[y][z][x] = corner ? 'P' : y == SPLIT_BAND ? 'G' : 'S';
                }
            }
        }
        for (int[] crack : SPLIT_CRACK) {
            split[SPLIT_FLOOR][crack[1]][crack[0]] = '.';
        }
        split[2][3][3] = 'D';
        split[2][10][9] = 'A';
        split[2][9][10] = 'E';
        split[2][10][3] = 'C';
        return new RuinDesign("lunar_ruin/split", legend, layers(split));
    }

    /** The top layer a split wall cell reaches, read from the wall it stands in. */
    private static int splitWallTop(int x, int z, int last) {
        char digit;
        if (z == 0) {
            digit = SPLIT_NORTH.charAt(x);
        } else if (z == last) {
            digit = SPLIT_SOUTH.charAt(x);
        } else if (x == 0) {
            digit = SPLIT_WEST.charAt(z);
        } else {
            digit = SPLIT_EAST.charAt(z);
        }
        return digit - '0';
    }

    /** The fallen tower's length along x, and the side of its square shaft across y and z. */
    private static final int TOWER_LENGTH = 25;
    private static final int TOWER_SIDE = 9;
    /** Its old floors, now standing across the shaft between its rooms, and the hatch cut through each. */
    private static final int[] TOWER_FLOORS = {8, 16};
    private static final int HATCH_LOW = 3;
    private static final int HATCH_HIGH = 5;
    /** Every fourth course along its length is a rune band. */
    private static final int TOWER_BAND_EVERY = 4;

    /**
     * The toppled tower: a square alien tower fallen along the basin floor and half sunk in it, its iridescent
     * stone walls banded with iridescent runes every few courses, fluted pillars lying along its four edges, its old
     * framed panel floors now standing across the shaft between three rooms, each cut through by a hatch; its upper
     * side and one flank are broken open over the ground so a player walks into its rooms, its base end lies open
     * with rubble spilling out, and a rune cap closes its crown, the chest in the crown's room.
     *
     * @return the design
     */
    static RuinDesign toppledTower() {
        Map<Character, Cell> legend = Map.ofEntries(
                Map.entry('.', AIR),
                Map.entry('H', Cell.of("goo:alien_pillar", AXIS, "x", MATERIAL, "iridescent", STYLE, "fluted")),
                Map.entry('S', Cell.of("goo:alien_stone", MATERIAL, "iridescent")),
                Map.entry('G', Cell.of("goo:alien_glyph", MATERIAL, "iridescent")),
                Map.entry('T', Cell.of("goo:alien_tile", MATERIAL, "framed_panels")),
                Map.entry('A', ANORTHOSITE), Map.entry('O', OBSIDIAN), Map.entry('E', END_STONE),
                Map.entry('D', DIORITE), Map.entry('C', Cell.chest("west", RUIN_LOOT)));
        int last = TOWER_SIDE - 1;
        char[][][] tower = filled(TOWER_LENGTH, TOWER_SIDE, TOWER_SIDE, '.');
        for (int x = 0; x < TOWER_LENGTH; x++) {
            char course = x % TOWER_BAND_EVERY == 0 ? 'G' : 'S';
            for (int y = 0; y <= last; y++) {
                for (int z = 0; z <= last; z++) {
                    boolean edge = (y == 0 || y == last) && (z == 0 || z == last);
                    boolean side = y == 0 || y == last || z == 0 || z == last;
                    if (edge) {
                        tower[y][z][x] = 'H';
                    } else if (side) {
                        tower[y][z][x] = course;
                    } else if (x == TOWER_LENGTH - 1) {
                        tower[y][z][x] = 'G';
                    } else if (isTowerFloor(x) && !(y >= HATCH_LOW && y <= HATCH_HIGH && z >= HATCH_LOW
                            && z <= HATCH_HIGH)) {
                        tower[y][z][x] = 'T';
                    }
                }
            }
        }
        breakOpen(tower, last, 5, 11, 2, 6);
        breakOpen(tower, last, 18, 21, 3, 5);
        for (int x = 12; x <= 14; x++) {
            for (int y = 5; y <= 7; y++) {
                tower[y][last][x] = '.';
            }
        }
        tower[1][2][0] = 'D';
        tower[1][3][0] = 'A';
        tower[1][5][1] = 'E';
        tower[2][2][0] = 'O';
        tower[1][6][2] = 'D';
        tower[1][4][21] = 'C';
        return new RuinDesign("lunar_ruin/tower", legend, layers(tower));
    }

    private static boolean isTowerFloor(int x) {
        for (int floor : TOWER_FLOORS) {
            if (floor == x) {
                return true;
            }
        }
        return false;
    }

    /** Breaks a stretch of the fallen tower's upper side open, from x to x, across the cells from z to z. */
    private static void breakOpen(char[][][] tower, int top, int fromX, int toX, int fromZ, int toZ) {
        for (int x = fromX; x <= toX; x++) {
            for (int z = fromZ; z <= toZ; z++) {
                tower[top][z][x] = '.';
            }
        }
    }

    /** The hall's length along x, width along z and height, its floor on the bottom layer. */
    private static final int HALL_LENGTH = 23;
    private static final int HALL_WIDTH = 11;
    private static final int HALL_HEIGHT = 10;
    /** The ground stands at this layer of a ruin sunk four blocks by the ruin's start height. */
    private static final int GROUND = 4;
    /**
     * The top layer each wall cell reaches, one digit a cell, 0 an opening: the long walls along x, the end walls
     * along z. A wall stands at least to the ground unless it opens there.
     */
    private static final String HALL_NORTH = "79886547899876544678997";
    private static final String HALL_SOUTH = "86544456789887654456789";
    private static final String HALL_WEST = "75440004457";
    private static final String HALL_EAST = "98765156789";
    /** The two pillar rows down the nave, each pillar's x and the top layer it reaches. */
    private static final int[] HALL_PILLAR_ROWS = {3, 7};
    private static final int[] HALL_PILLAR_XS = {3, 7, 11, 15, 19};
    private static final int[][] HALL_PILLAR_TOPS = {{8, 5, 8, 3, 7}, {6, 8, 2, 8, 4}};

    /**
     * The broken hall: a long roofless nave sunk to its floor in the basin, its walls of chiseled glyphs over a
     * course of chiseled alien stone broken off to uneven heights, two rows of banded inlaid pillars down its length
     * standing to uneven heights and one fallen across its hex tile floor, rubble on the floor and the chest at its
     * east end; anorthosite footing under the walls.
     *
     * @return the design
     */
    static RuinDesign brokenHall() {
        Map<Character, Cell> legend = Map.ofEntries(
                Map.entry('.', AIR), Map.entry('~', KEEP),
                Map.entry('P', Cell.of("goo:alien_pillar", AXIS, "y", MATERIAL, "inlaid", STYLE, "banded")),
                Map.entry('H', Cell.of("goo:alien_pillar", AXIS, "x", MATERIAL, "inlaid", STYLE, "banded")),
                Map.entry('S', Cell.of("goo:alien_stone", MATERIAL, "chiseled")),
                Map.entry('G', Cell.of("goo:alien_glyph", MATERIAL, "chiseled")),
                Map.entry('T', Cell.of("goo:alien_tile", MATERIAL, "hex_cells")),
                Map.entry('A', ANORTHOSITE), Map.entry('O', OBSIDIAN), Map.entry('E', END_STONE),
                Map.entry('D', DIORITE), Map.entry('C', Cell.chest("west", RUIN_LOOT)));
        char[][][] hall = filled(HALL_LENGTH, HALL_HEIGHT, HALL_WIDTH, '.');
        int lastX = HALL_LENGTH - 1;
        int lastZ = HALL_WIDTH - 1;
        for (int x = 0; x <= lastX; x++) {
            for (int z = 0; z <= lastZ; z++) {
                boolean wall = x == 0 || z == 0 || x == lastX || z == lastZ;
                hall[0][z][x] = wall ? 'A' : 'T';
                if (wall) {
                    int top = wallTop(x, z, lastX, lastZ);
                    for (int y = 1; y <= top; y++) {
                        hall[y][z][x] = y == 1 ? 'S' : 'G';
                    }
                }
            }
        }
        for (int row = 0; row < HALL_PILLAR_ROWS.length; row++) {
            for (int pillar = 0; pillar < HALL_PILLAR_XS.length; pillar++) {
                for (int y = 0; y <= HALL_PILLAR_TOPS[row][pillar]; y++) {
                    hall[y][HALL_PILLAR_ROWS[row]][HALL_PILLAR_XS[pillar]] = 'P';
                }
            }
        }
        for (int x = 9; x <= 12; x++) {
            hall[1][5][x] = 'H';
        }
        hall[1][2][5] = 'D';
        hall[1][8][6] = 'E';
        hall[1][1][14] = 'A';
        hall[2][1][14] = 'D';
        hall[1][9][16] = 'O';
        hall[1][5][18] = 'C';
        return new RuinDesign("lunar_ruin/hall", legend, layers(hall));
    }

    /** The top layer a hall wall cell reaches, read from the wall it stands in; a wall stands at least to the ground. */
    private static int wallTop(int x, int z, int lastX, int lastZ) {
        char digit;
        if (z == 0) {
            digit = HALL_NORTH.charAt(x);
        } else if (z == lastZ) {
            digit = HALL_SOUTH.charAt(x);
        } else if (x == 0) {
            digit = HALL_WEST.charAt(z);
        } else {
            digit = HALL_EAST.charAt(z);
        }
        int top = digit - '0';
        return top == 0 ? 0 : Math.max(top, GROUND);
    }

    /** A grid of one cell, indexed layer, row along z, cell along x. */
    private static char[][][] filled(int width, int height, int depth, char cell) {
        char[][][] grid = new char[height][depth][width];
        for (char[][] layer : grid) {
            for (char[] row : layer) {
                java.util.Arrays.fill(row, cell);
            }
        }
        return grid;
    }

    /** A grid's layers as the rows of strings a design draws. */
    private static String[][] layers(char[][][] grid) {
        String[][] layers = new String[grid.length][];
        for (int y = 0; y < grid.length; y++) {
            layers[y] = new String[grid[y].length];
            for (int z = 0; z < grid[y].length; z++) {
                layers[y][z] = new String(grid[y][z]);
            }
        }
        return layers;
    }

    /**
     * The sunken vault: an eleven block square sunk four blocks into the basin floor on an obsidian footing, its
     * walls of seamed alien stone ringed inside by a band of xeno runes, runed pillars at its corners, a polished
     * glass tile floor and a tiled ceiling holed through at its middle, over a lower room holding the chest; over the
     * ground its upper room's walls break off to uneven stubs and its pillars to uneven heights, rubble on its floors.
     *
     * @return the design
     */
    static RuinDesign sunkenVault() {
        Map<Character, Cell> legend = Map.ofEntries(
                Map.entry('.', AIR), Map.entry('~', KEEP),
                Map.entry('P', Cell.of("goo:alien_pillar", AXIS, "y", MATERIAL, "xeno_runes", STYLE, "runed")),
                Map.entry('W', Cell.of("goo:alien_stone", MATERIAL, "xeno_seam")),
                Map.entry('G', Cell.of("goo:alien_glyph", MATERIAL, "xeno_runes")),
                Map.entry('T', Cell.of("goo:alien_tile", MATERIAL, "polished_glass")),
                Map.entry('O', OBSIDIAN), Map.entry('E', END_STONE), Map.entry('A', ANORTHOSITE),
                Map.entry('D', DIORITE), Map.entry('C', Cell.chest("south", RUIN_LOOT)));
        String[] footing = {
            "OOOOOOOOOOO",
            "OTTTTTTTTTO",
            "OTTTTTTTTTO",
            "OTTTTTTTTTO",
            "OTTTTTTTTTO",
            "OTTTTTTTTTO",
            "OTTTTTTTTTO",
            "OTTTTTTTTTO",
            "OTTTTTTTTTO",
            "OTTTTTTTTTO",
            "OOOOOOOOOOO",
        };
        String[] lowerRoomFloor = {
            "PWWWWWWWWWP",
            "W.........W",
            "W.C.......W",
            "W.........W",
            "W.........W",
            "W.........W",
            "W.........W",
            "W.......E.W",
            "W......DA.W",
            "W.........W",
            "PWWWWWWWWWP",
        };
        String[] runeBand = {
            "PGGGGGGGGGP",
            "G.........G",
            "G.........G",
            "G.........G",
            "G.........G",
            "G.........G",
            "G.........G",
            "G.........G",
            "G.........G",
            "G.........G",
            "PGGGGGGGGGP",
        };
        String[] lowerRoomTop = {
            "PWWWWWWWWWP",
            "W.........W",
            "W.........W",
            "W.........W",
            "W.........W",
            "W.........W",
            "W.........W",
            "W.........W",
            "W.........W",
            "W.........W",
            "PWWWWWWWWWP",
        };
        String[] holedCeiling = {
            "PWWWWWWWWWP",
            "WTTTTTTTTTW",
            "WTTTTTTTTTW",
            "WTTTTT.TTTW",
            "WTTT...TTTW",
            "WTTT...TTTW",
            "WTTT...TTTW",
            "WTTTTTTTTTW",
            "WTTTTTTTTTW",
            "WTTTTTTTTTW",
            "PWWWWWWWWWP",
        };
        String[] upperRoomFloor = {
            "PWWWW.WWWWP",
            "W.........W",
            "W......A..W",
            "W.........W",
            "W.........W",
            "W.........W",
            "W.........W",
            "W.........W",
            "W.D.......W",
            "W.........W",
            "PWWWWWWWWWP",
        };
        String[] upperRoomWindows = {
            "PWWWW.WWWWP",
            "W.........W",
            "W.........W",
            "W.........W",
            "W.........W",
            "...........",
            "W.........W",
            "W.........W",
            "W.........W",
            "W.........W",
            "PWWWW.WWWWP",
        };
        String[] brokenCourse = {
            "PWG~W~GW~WP",
            "W~~~~~~~~~W",
            "~~~~~~~~~~~",
            "W~~~~~~~~~W",
            "W~~~~~~~~~G",
            "~~~~~~~~~~~",
            "G~~~~~~~~~W",
            "~~~~~~~~~~~",
            "W~~~~~~~~~G",
            "W~~~~~~~~~W",
            "PWW~G~WW~WP",
        };
        String[] stubs = {
            "P~W~G~~W~WP",
            "W~~~~~~~~~W",
            "~~~~~~~~~~~",
            "W~~~~~~~~~W",
            "~~~~~~~~~~~",
            "~~~~~~~~~~~",
            "W~~~~~~~~~W",
            "~~~~~~~~~~~",
            "W~~~~~~~~~W",
            "~~~~~~~~~~~",
            "P~W~W~~W~W~",
        };
        String[] stubTops = {
            "P~W~~~~W~~~",
            "~~~~~~~~~~~",
            "~~~~~~~~~~~",
            "W~~~~~~~~~W",
            "~~~~~~~~~~~",
            "~~~~~~~~~~~",
            "~~~~~~~~~~~",
            "~~~~~~~~~~~",
            "W~~~~~~~~~W",
            "~~~~~~~~~~~",
            "~~W~~~~W~~~",
        };
        return new RuinDesign("lunar_ruin/vault", legend, new String[][] {footing, lowerRoomFloor, runeBand,
            lowerRoomTop, holedCeiling, upperRoomFloor, upperRoomWindows, brokenCourse, stubs, stubTops});
    }
}
