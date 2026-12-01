package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.block.alienstructure.AlienLooks;
import com.mercuriusxeno.goo.block.alienstructure.AlienMaterial;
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
    /** The families a ruin field is cut from: every material but Seam, which stands only as a seam line. */
    public static final List<AlienMaterial> FIELD_MATERIALS = List.of(BuildingLook.FAMILIES);
    /** What a stub's capstone is cut from, in order, the first that repeats no cap beside it. */
    private static final List<AlienMaterial> CAPSTONES = List.of(AlienMaterial.INLAID, AlienMaterial.EARTHEN,
            AlienMaterial.GLAZED, AlienMaterial.CHISELED);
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
        /** An upright alien pillar, in the field's family. */
        PILLAR,
        /** A worked alien facing, in the field's family or Stacking where its family holds none. */
        FACING,
        /** A Stacking facing. */
        STACKING,
        /** A Seam facing, the one seam line through a tall stub. */
        SEAM,
        /** A tile finishing a stub's end column. */
        CAPSTONE_TILE,
        /** A facing finishing a stub's end column. */
        CAPSTONE_FACING,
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
     * column's ground top (which 0 replaces) and south, any upright pillar posts it stands, and any cells it blasts
     * open. A shape of alien stone is a stretch of wall, topped, ended and seamed in the style its field's seed draws.
     * decision alien-walls-are-capped-filler-stone
     */
    public enum Varietal {
        /** A heap of alien stone rubble over a square but two opposite corners, two blocks heaped on it. */
        RUBBLE_PILE(RuinFieldKind.RUBBLE, Part.STONE, new int[][]{{-1, 1, 0}, {-1, 1, 1}, {0, 1, -1}, {0, 1, 0},
            {0, 1, 1}, {1, 1, -1}, {1, 1, 0}, {0, 2, 0}, {1, 2, 0}}, NONE, NONE),
        /** A stub of alien wall standing one to three blocks high. */
        WALL_STUB(RuinFieldKind.RUBBLE, Part.STONE, new int[][]{{-1, 1, 0}, {0, 1, 0}, {0, 2, 0}, {0, 3, 0},
            {1, 1, 0}, {1, 2, 0}}, NONE, NONE),
        /** An alien pillar fallen on its side. */
        FALLEN_PILLAR(RuinFieldKind.RUBBLE, Part.PILLAR_ALONG_X, new int[][]{{-1, 1, 0}, {0, 1, 0}, {1, 1, 0}}, NONE,
            NONE),
        /** A ring of tile laid in the ground round a square, the stub of an upright pillar standing on each corner. */
        FOUNDATION(RuinFieldKind.FOUNDATION, Part.TILE, new int[][]{{-1, 0, -1}, {0, 0, -1}, {1, 0, -1}, {-1, 0, 0},
            {1, 0, 0}, {-1, 0, 1}, {0, 0, 1}, {1, 0, 1}}, new int[][]{{-1, 1, -1}, {1, 1, -1}, {-1, 1, 1}, {1, 1, 1}},
            NONE),
        /** One loose alien glyph lying on the ground. */
        LOOSE_BLOCK(RuinFieldKind.DEBRIS, Part.GLYPH, new int[][]{{0, 1, 0}}, NONE, NONE),
        /** A small puddle of xeno goo. */
        GOO_PUDDLE(RuinFieldKind.DEBRIS, Part.XENO_GOO, new int[][]{{0, 1, 0}, {1, 1, 0}}, NONE, NONE),
        /** One broken alien tech block, left to mine. */
        BROKEN_TECH(RuinFieldKind.DEBRIS, Part.TECH, new int[][]{{0, 1, 0}}, NONE, NONE),
        /** Blackstone laid in the ground over a three by three square, its heart blasted a block deeper. */
        BLAST_SCAR(RuinFieldKind.SCORCH, Part.BLACKSTONE, new int[][]{{-1, 0, -1}, {0, 0, -1}, {1, 0, -1},
            {-1, 0, 0}, {1, 0, 0}, {-1, 0, 1}, {0, 0, 1}, {1, 0, 1}, {0, -1, 0}}, NONE, new int[][]{{0, 0, 0}});

        private final RuinFieldKind kind;
        private final Part part;
        private final int[][] cells;
        private final int[][] posts;
        private final int[][] blasted;

        Varietal(RuinFieldKind kind, Part part, int[][] cells, int[][] posts, int[][] blasted) {
            this.kind = kind;
            this.part = part;
            this.cells = cells;
            this.posts = posts;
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

        private List<Laid> blocks(long seed) {
            List<Laid> blocks = new ArrayList<>(part == Part.STONE ? walled(seed) : laidAs(cells, part));
            blocks.addAll(laidAs(posts, Part.PILLAR));
            for (int[] cell : blasted) {
                blocks.add(new Laid(cell[EAST], cell[UP], cell[SOUTH], Part.AIR));
            }
            return blocks;
        }

        /**
         * The shape's stone laid as a stretch of wall, shaped in the style its field's seed draws.
         *
         * @param seed the field's seed
         * @return its blocks
         */
        private List<Laid> walled(long seed) {
            List<EldritchBuildings.Block> wall = new ArrayList<>();
            for (int[] cell : cells) {
                wall.add(new EldritchBuildings.Block(cell[EAST], cell[UP], cell[SOUTH], EldritchBuildings.Part.WALL));
            }
            return AlienWalls.capAndEdge(wall, WallStyle.of(seed)).stream()
                    .map(block -> new Laid(block.dx(), block.dy(), block.dz(), fieldPartOf(block.part()))).toList();
        }

        private static List<Laid> laidAs(int[][] cells, Part part) {
            List<Laid> blocks = new ArrayList<>();
            for (int[] cell : cells) {
                blocks.add(new Laid(cell[EAST], cell[UP], cell[SOUTH], part));
            }
            return blocks;
        }
    }

    /**
     * The part a ruin field lays for a block a wall's shaping laid.
     *
     * @param part the wall's part
     * @return the field's part
     */
    private static Part fieldPartOf(EldritchBuildings.Part part) {
        return switch (part) {
            case TRIM, FLOOR -> Part.TILE;
            case FACING_CAP, FACING_END -> Part.FACING;
            case STACKING_END -> Part.STACKING;
            case SEAM -> Part.SEAM;
            case GLYPH, CAP_GLYPH -> Part.GLYPH;
            case PILLAR, END_PILLAR -> Part.PILLAR;
            case FLOOR_CAPSTONE_TILE, INLAID_CAPSTONE_TILE -> Part.CAPSTONE_TILE;
            case FLOOR_CAPSTONE_FACING, INLAID_CAPSTONE_FACING -> Part.CAPSTONE_FACING;
            case PILLAR_ALONG_X, LINTEL_ALONG_X -> Part.PILLAR_ALONG_X;
            case PILLAR_ALONG_Z, LINTEL_ALONG_Z -> Part.PILLAR_ALONG_Z;
            default -> Part.STONE;
        };
    }

    /**
     * The material a ruin field's block is cut from in the field's family: a tile, facing, glyph or lying pillar
     * raised off the ground tops it, so it takes the family where Runic or Seam would not, else Earthen; a capstone the
     * first of Inlaid, Earthen, Gloam and Green that repeats no cap beside it; a Stacking end Stacking; a seam line
     * Seam; and every other block the field's family.
     * decision alien-walls-are-capped-filler-stone
     *
     * @param block the block
     * @param field the field's family
     * @return the block's material
     */
    public static AlienMaterial materialOf(Laid block, AlienMaterial field) {
        AlienMaterial cap = BuildingLook.topping(field, AlienMaterial.EARTHEN);
        return switch (block.part()) {
            case TILE, FACING, GLYPH, PILLAR_ALONG_X, PILLAR_ALONG_Z -> block.dy() > 0 ? cap : field;
            case CAPSTONE_TILE, CAPSTONE_FACING -> CAPSTONES.stream().filter(material -> material != cap)
                    .filter(material -> block.part() == Part.CAPSTONE_TILE || AlienLooks.isFacingMaterial(material))
                    .findFirst().orElse(AlienMaterial.HEX_CELLS);
            case STACKING -> AlienMaterial.FRAMED_PANELS;
            case SEAM -> AlienMaterial.XENO_SEAM;
            default -> field;
        };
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
        return laid(varietal, alongZ, 0L);
    }

    /**
     * A shape's blocks, laid along x or turned to lie along z, its walls topped and ended in the style its seed draws.
     *
     * @param varietal the shape
     * @param alongZ   whether it is turned to lie along z
     * @param seed     the field's seed, which draws its wall style
     * @return its blocks
     */
    public static List<Laid> laid(Varietal varietal, boolean alongZ, long seed) {
        List<Laid> blocks = varietal.blocks(seed);
        return alongZ ? blocks.stream().map(RuinFields::turned).toList() : blocks;
    }

    private static Laid turned(Laid block) {
        Part part = switch (block.part()) {
            case PILLAR_ALONG_X -> Part.PILLAR_ALONG_Z;
            case PILLAR_ALONG_Z -> Part.PILLAR_ALONG_X;
            default -> block.part();
        };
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
