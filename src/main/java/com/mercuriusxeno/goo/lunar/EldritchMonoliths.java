package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.lunar.EldritchBuildings.Block;
import com.mercuriusxeno.goo.lunar.EldritchBuildings.Part;
import java.util.ArrayList;
import java.util.List;

/**
 * The designs of eldritch ground's four monoliths, each laid out at offsets from its origin on the ground's top: a black
 * slab, a monolith pair, a floating monolith and a toppled monolith. A slab is three wide, one deep and nine tall, of
 * Gloam stone round a seam of tile.
 * decision lunar-monoliths-come-as-slab-pair-floating-and-toppled
 */
public final class EldritchMonoliths {

    /** A slab reaches a block either side of its middle, nine courses tall. */
    public static final int SLAB_REACH = 1;
    public static final int SLAB_HEIGHT = 9;
    /** The pair's slabs stand this far north and south of the origin, facing across a tiled gap. */
    public static final int PAIR_OUT = 2;
    /** The floating monolith hovers this many blocks over its scorched footing. */
    public static final int HOVER = 2;
    /** The toppled monolith lies cracked at its middle, each half four blocks long. */
    public static final int HALF_LENGTH = 4;
    /** The astral crystal grown round a slab's base, and scattered round a toppled one. */
    public static final int[][] BASE_CRYSTALS = {{-2, 0}, {2, 0}, {0, -1}, {0, 1}};
    public static final int[][] SCATTERED_CRYSTALS = {{-3, 2}, {2, -2}, {4, 2}};
    private static final int EAST = 0;
    private static final int SOUTH = 1;
    /** Each monolith's front, where its path starts, south of its origin. */
    private static final int SLAB_FRONT = 2;
    private static final int PAIR_FRONT = PAIR_OUT + 1;
    private static final int TOPPLED_FRONT = 3;

    private EldritchMonoliths() {
    }

    /**
     * The design of one monolith.
     *
     * @param varietal the monolith's varietal
     * @return every block it lays
     */
    static List<Block> design(BuildingVarietal varietal) {
        return switch (varietal) {
            case SLAB -> slab();
            case PAIR -> pair();
            case FLOATING -> floating();
            default -> toppled();
        };
    }

    /**
     * How far south of a monolith's origin the cell in front of it lies, where its path starts.
     *
     * @param varietal the monolith's varietal
     * @return the distance south
     */
    static int front(BuildingVarietal varietal) {
        return switch (varietal) {
            case PAIR -> PAIR_FRONT;
            case TOPPLED -> TOPPLED_FRONT;
            default -> SLAB_FRONT;
        };
    }

    /**
     * A black slab standing alone on an breccia foot, astral crystal grown round its base.
     *
     * @return every block it lays
     */
    private static List<Block> slab() {
        List<Block> blocks = standing(0, 1);
        for (int dx = -SLAB_REACH; dx <= SLAB_REACH; dx++) {
            blocks.add(new Block(dx, 0, 0, Part.BRECCIA));
        }
        for (int[] crystal : BASE_CRYSTALS) {
            blocks.add(new Block(crystal[EAST], 1, crystal[SOUTH], Part.ASTRAL_CRYSTAL));
        }
        return blocks;
    }

    /**
     * A monolith pair: two slabs north and south of the origin facing each other across a gap of tile.
     *
     * @return every block it lays
     */
    private static List<Block> pair() {
        List<Block> blocks = new ArrayList<>(standing(-PAIR_OUT, 1));
        blocks.addAll(standing(PAIR_OUT, 1));
        for (int dx = -SLAB_REACH; dx <= SLAB_REACH; dx++) {
            for (int dz = -PAIR_OUT; dz <= PAIR_OUT; dz++) {
                blocks.add(new Block(dx, 0, dz, Part.FLOOR));
            }
        }
        return blocks;
    }

    /**
     * A floating monolith: a slab hovering two blocks over a scorched footing of blackstone, open air under it.
     *
     * @return every block it lays
     */
    private static List<Block> floating() {
        List<Block> blocks = standing(0, 1 + HOVER);
        for (int dx = -SLAB_REACH; dx <= SLAB_REACH; dx++) {
            for (int dz = -SLAB_REACH; dz <= SLAB_REACH; dz++) {
                blocks.add(new Block(dx, 0, dz, Part.BLACKSTONE));
            }
            for (int dy = 1; dy <= HOVER; dy++) {
                blocks.add(new Block(dx, dy, 0, Part.AIR));
            }
        }
        return blocks;
    }

    /**
     * A toppled monolith: a slab fallen flat along the ground, cracked in two at its middle, its crystals scattered.
     *
     * @return every block it lays
     */
    private static List<Block> toppled() {
        List<Block> blocks = new ArrayList<>();
        for (int along = 1; along <= HALF_LENGTH; along++) {
            for (int dz = -SLAB_REACH; dz <= SLAB_REACH; dz++) {
                Part part = dz == 0 ? Part.TRIM : Part.GLOAM_STONE;
                blocks.add(new Block(-along, 1, dz, part));
                blocks.add(new Block(along, 1, dz, part));
            }
        }
        for (int[] crystal : SCATTERED_CRYSTALS) {
            blocks.add(new Block(crystal[EAST], 1, crystal[SOUTH], Part.ASTRAL_CRYSTAL));
        }
        return blocks;
    }

    /**
     * A slab standing upright from a course, three wide along x at an offset south: Gloam stone round a seam of tile up
     * its middle.
     *
     * @param south the slab's offset south
     * @param from  its lowest course
     * @return its blocks
     */
    private static List<Block> standing(int south, int from) {
        List<Block> blocks = new ArrayList<>();
        for (int dx = -SLAB_REACH; dx <= SLAB_REACH; dx++) {
            for (int course = 0; course < SLAB_HEIGHT; course++) {
                boolean seam = dx == 0 && course > 0 && course < SLAB_HEIGHT - 1;
                blocks.add(new Block(dx, from + course, south, seam ? Part.TRIM : Part.GLOAM_STONE));
            }
        }
        return blocks;
    }
}
