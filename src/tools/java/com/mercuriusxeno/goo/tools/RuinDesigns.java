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
        return List.of(sunkenVault());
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
