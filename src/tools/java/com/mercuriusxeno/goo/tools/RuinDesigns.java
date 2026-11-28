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
        return List.of(sunkenVault(), brokenHall());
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
