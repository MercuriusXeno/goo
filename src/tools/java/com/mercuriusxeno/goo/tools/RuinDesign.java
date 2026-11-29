package com.mercuriusxeno.goo.tools;

import java.util.Map;

/**
 * One structure template drawn layer by layer: each layer, bottom up, is a list of rows along z, each row a string of
 * cells along x, every cell a character the legend names.
 *
 * @param path   the template's path under its namespace's structure folder, such as {@code lunar_ruin/vault}
 * @param legend each character's cell
 * @param layers the layers, bottom up; every layer holds as many rows, and every row as many cells, as the first
 */
record RuinDesign(String path, Map<Character, Cell> legend, String[][] layers) {

    /**
     * One cell a character stands for: a block state, and the loot table a chest standing there reads.
     *
     * @param block      the block id
     * @param properties the state properties, in pairs of name and value
     * @param lootTable  the loot table a container reads, or null
     */
    record Cell(String block, String[] properties, String lootTable) {

        /**
         * A cell of a block state.
         *
         * @param block      the block id
         * @param properties the state properties, in pairs of name and value
         * @return the cell
         */
        static Cell of(String block, String... properties) {
            return new Cell(block, properties, null);
        }

        /**
         * A chest reading a loot table.
         *
         * @param facing    the way the chest faces
         * @param lootTable the loot table it reads
         * @return the cell
         */
        static Cell chest(String facing, String lootTable) {
            return new Cell("minecraft:chest", new String[] {"facing", facing, "type", "single", "waterlogged", "false"},
                    lootTable);
        }
    }

    int width() {
        return layers[0][0].length();
    }

    int height() {
        return layers.length;
    }

    int depth() {
        return layers[0].length;
    }

    char at(int x, int y, int z) {
        return layers[y][z].charAt(x);
    }
}
