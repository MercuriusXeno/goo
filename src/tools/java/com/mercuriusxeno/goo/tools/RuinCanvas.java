package com.mercuriusxeno.goo.tools;

import java.util.Arrays;

/**
 * A ruin drawn in three dimensions, one legend character a cell, indexed x along its length, y up and z across; a
 * cell outside the canvas is never drawn.
 */
final class RuinCanvas {

    private final char[][][] grid;
    private final int width;
    private final int height;
    private final int depth;

    RuinCanvas(int width, int height, int depth, char fill) {
        this.width = width;
        this.height = height;
        this.depth = depth;
        grid = new char[height][depth][width];
        for (char[][] layer : grid) {
            for (char[] row : layer) {
                Arrays.fill(row, fill);
            }
        }
    }

    int width() {
        return width;
    }

    int height() {
        return height;
    }

    int depth() {
        return depth;
    }

    boolean holds(int x, int y, int z) {
        return x >= 0 && y >= 0 && z >= 0 && x < width && y < height && z < depth;
    }

    void set(int x, int y, int z, char cell) {
        if (holds(x, y, z)) {
            grid[y][z][x] = cell;
        }
    }

    char at(int x, int y, int z) {
        return holds(x, y, z) ? grid[y][z][x] : 0;
    }

    /** Fills the box between two corners, both inclusive, in any order. */
    void fill(int x0, int y0, int z0, int x1, int y1, int z1, char cell) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
            for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) {
                for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
                    set(x, y, z, cell);
                }
            }
        }
    }

    /** Replaces every cell holding one character with another. */
    void replace(char from, char to) {
        for (char[][] layer : grid) {
            for (char[] row : layer) {
                for (int x = 0; x < row.length; x++) {
                    if (row[x] == from) {
                        row[x] = to;
                    }
                }
            }
        }
    }

    /** The canvas's layers as the rows of strings a design draws, bottom layer first, each row one z. */
    String[][] layers() {
        String[][] layers = new String[height][depth];
        for (int y = 0; y < height; y++) {
            for (int z = 0; z < depth; z++) {
                layers[y][z] = new String(grid[y][z]);
            }
        }
        return layers;
    }

    /**
     * A fixed scatter in 0 to bound, exclusive, read from a cell's place and a salt, so a design breaks its walls the
     * same way on every run.
     */
    static int scatter(int x, int z, int salt, int bound) {
        int hash = x * 73_856_093 ^ z * 19_349_663 ^ salt * 83_492_791;
        hash ^= hash >>> 13;
        hash *= 0x5bd1e995;
        hash ^= hash >>> 15;
        return Math.floorMod(hash, bound);
    }
}
