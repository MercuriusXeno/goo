package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.lunar.EldritchCityPlan.EldritchGround;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The shapes of eldritch ground's ruin fields, each laid at offsets from its spot on the ground's top, turned along x
 * or z, and each kept off every column the city builds on. A test reads the shapes without the
 * game's registries.
 * decision eldritch-ruin-fields-hold-rubble-foundations-debris-and-scorch
 */
public final class RuinFields {

    private static final int[][] NONE = {};
    /** Where a shape's cell holds its offset east, up and south. */
    private static final int EAST = 0;
    private static final int UP = 1;
    private static final int SOUTH = 2;

    private RuinFields() {
    }

    /**
     * The part a block of a ruin field plays.
     */
    public enum Part {
        /** Plain alien stone, in the field's one material family. */
        STONE,
        /** An alien pillar lying along x, in the field's family. */
        PILLAR_ALONG_X,
        /** An alien pillar lying along z, in the field's family. */
        PILLAR_ALONG_Z,
        /** An alien glyph, in the field's family. */
        GLYPH,
        /** An alien tile, in the field's family. */
        TILE,
        /** A layer or more of xeno goo. */
        XENO_GOO,
        /** One alien tech block. */
        TECH,
        /** Scorched blackstone. */
        BLACKSTONE,
        /** Open air, blasted out. */
        AIR
    }

    /**
     * One shape of a ruin field kind, laid along x: the part its blocks play, each block's offset east, up from its
     * column's ground top (which 0 replaces) and south, and any cells it blasts open.
     */
    public enum Varietal {
        /** A heap of alien stone rubble over a square but two opposite corners, two blocks heaped on it. */
        RUBBLE_PILE(RuinFieldKind.RUBBLE, Part.STONE, new int[][]{{-1, 1, 0}, {-1, 1, 1}, {0, 1, -1}, {0, 1, 0},
            {0, 1, 1}, {1, 1, -1}, {1, 1, 0}, {0, 2, 0}, {1, 2, 0}}, NONE),
        /** A stub of alien wall standing one to three blocks high. */
        WALL_STUB(RuinFieldKind.RUBBLE, Part.STONE, new int[][]{{-1, 1, 0}, {0, 1, 0}, {0, 2, 0}, {0, 3, 0},
            {1, 1, 0}, {1, 2, 0}}, NONE),
        /** An alien pillar fallen on its side. */
        FALLEN_PILLAR(RuinFieldKind.RUBBLE, Part.PILLAR_ALONG_X, new int[][]{{-1, 1, 0}, {0, 1, 0}, {1, 1, 0}}, NONE),
        /** A ring of tile laid in the ground round a square, a tile footing standing a block over each corner. */
        FOUNDATION(RuinFieldKind.FOUNDATION, Part.TILE, new int[][]{{-1, 0, -1}, {0, 0, -1}, {1, 0, -1}, {-1, 0, 0},
            {1, 0, 0}, {-1, 0, 1}, {0, 0, 1}, {1, 0, 1}, {-1, 1, -1}, {1, 1, -1}, {-1, 1, 1}, {1, 1, 1}}, NONE),
        /** One loose alien glyph lying on the ground. */
        LOOSE_BLOCK(RuinFieldKind.DEBRIS, Part.GLYPH, new int[][]{{0, 1, 0}}, NONE),
        /** A small puddle of xeno goo. */
        GOO_PUDDLE(RuinFieldKind.DEBRIS, Part.XENO_GOO, new int[][]{{0, 1, 0}, {1, 1, 0}}, NONE),
        /** One broken alien tech block, left to mine. */
        BROKEN_TECH(RuinFieldKind.DEBRIS, Part.TECH, new int[][]{{0, 1, 0}}, NONE),
        /** Blackstone laid in the ground over a three by three square, its heart blasted a block deeper. */
        BLAST_SCAR(RuinFieldKind.SCORCH, Part.BLACKSTONE, new int[][]{{-1, 0, -1}, {0, 0, -1}, {1, 0, -1},
            {-1, 0, 0}, {1, 0, 0}, {-1, 0, 1}, {0, 0, 1}, {1, 0, 1}, {0, -1, 0}}, new int[][]{{0, 0, 0}});

        private final RuinFieldKind kind;
        private final Part part;
        private final int[][] cells;
        private final int[][] blasted;

        Varietal(RuinFieldKind kind, Part part, int[][] cells, int[][] blasted) {
            this.kind = kind;
            this.part = part;
            this.cells = cells;
            this.blasted = blasted;
        }

        /**
         * The kind this shape belongs to.
         *
         * @return the kind
         */
        public RuinFieldKind kind() {
            return kind;
        }

        /**
         * The shape's name as a sign reads it.
         *
         * @return the name, lower case, its words apart
         */
        public String spoken() {
            return name().toLowerCase(Locale.ROOT).replace('_', ' ');
        }

        /**
         * Every shape of a kind.
         *
         * @param kind the kind
         * @return its shapes
         */
        public static List<Varietal> of(RuinFieldKind kind) {
            List<Varietal> shapes = new ArrayList<>();
            for (Varietal varietal : values()) {
                if (varietal.kind == kind) {
                    shapes.add(varietal);
                }
            }
            return shapes;
        }

        private List<Laid> blocks() {
            List<Laid> blocks = new ArrayList<>();
            for (int[] cell : cells) {
                blocks.add(new Laid(cell[EAST], cell[UP], cell[SOUTH], part));
            }
            for (int[] cell : blasted) {
                blocks.add(new Laid(cell[EAST], cell[UP], cell[SOUTH], Part.AIR));
            }
            return blocks;
        }
    }

    /**
     * One block of a ruin field, at an offset from its spot.
     *
     * @param dx   the offset east
     * @param dy   the offset up from its column's ground top, which 0 replaces
     * @param dz   the offset south
     * @param part the part it plays
     */
    public record Laid(int dx, int dy, int dz, Part part) {
    }

    /**
     * A shape's blocks, laid along x or turned to lie along z.
     *
     * @param varietal the shape
     * @param alongZ   whether it is turned to lie along z
     * @return its blocks
     */
    public static List<Laid> laid(Varietal varietal, boolean alongZ) {
        List<Laid> blocks = varietal.blocks();
        return alongZ ? blocks.stream().map(RuinFields::turned).toList() : blocks;
    }

    private static Laid turned(Laid block) {
        Part part = block.part() == Part.PILLAR_ALONG_X ? Part.PILLAR_ALONG_Z : block.part();
        return new Laid(block.dz(), block.dy(), block.dx(), part);
    }

    /**
     * Whether a ruin field laid at a spot keeps off the city: no column it lays on is one the city builds on, whose
     * buildings' footprints already reach a block past their walls.
     *
     * @param seed   the world's seed
     * @param spotX  the spot's x
     * @param spotZ  the spot's z
     * @param blocks the field's blocks
     * @param ground answers which columns lie on eldritch ground
     * @return true where it keeps off the city
     */
    public static boolean keepsOffTheCity(long seed, int spotX, int spotZ, List<Laid> blocks, EldritchGround ground) {
        return blocks.stream().noneMatch(block -> EldritchCityPlan.builtUp(seed, spotX + block.dx(), spotZ + block.dz(),
                ground));
    }
}
