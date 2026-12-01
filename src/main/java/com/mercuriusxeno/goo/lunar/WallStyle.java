package com.mercuriusxeno.goo.lunar;

/**
 * How one structure tops, ends and caps the ends of its alien walls, drawn once from its seed and fixed for the whole
 * structure: a building, a gateway, a lot's city wall or a ruin field's stub.
 * decision alien-walls-are-capped-filler-stone
 *
 * @param top      how its walls are topped
 * @param end      how its walls end at each vertical edge
 * @param capstone how each end column is finished, apart from its walls' top
 */
public record WallStyle(Top top, End end, Capstone capstone) {

    /** Rolls a structure's wall style apart from the rest of its seed's rolls. */
    private static final long TOP_ROLL = 0x5DEECE66DA3B1F27L;
    private static final long END_ROLL = 0x7C3E9A1F05B8D263L;
    private static final long CAPSTONE_ROLL = 0x3A0F8B6E21C9D457L;

    /**
     * The ways a wall is topped.
     */
    public enum Top {
        /** A course of tile. */
        TILE,
        /** A course of worked facing in the wall's material. */
        FACING,
        /** A pillar lying along the wall. */
        LYING_PILLAR,
        /** Glyphs alternating with facing every other block. */
        GLYPH_BAND
    }

    /**
     * The ways a wall ends at each vertical edge.
     */
    public enum End {
        /** An upright pillar. */
        PILLAR,
        /** A stacked column of facing in the wall's material. */
        OWN_FACING,
        /** A stacked column of Stacking facing. */
        STACKING_FACING
    }

    /**
     * The ways an end column is finished.
     */
    public enum Capstone {
        /** The end column rises a block over its wall's cap line. */
        RISEN,
        /** A tile in the structure's floor family. */
        FLOOR_TILE,
        /** A facing in the structure's floor family. */
        FLOOR_FACING,
        /** An Inlaid tile. */
        INLAID_TILE,
        /** An Inlaid facing. */
        INLAID_FACING
    }

    /**
     * The wall style a seed draws.
     *
     * @param seed the structure's seed
     * @return its style
     */
    public static WallStyle of(long seed) {
        return new WallStyle(pick(Top.values(), seed, TOP_ROLL), pick(End.values(), seed, END_ROLL),
                pick(Capstone.values(), seed, CAPSTONE_ROLL));
    }

    private static <T> T pick(T[] values, long seed, long roll) {
        return values[(int) Math.floorMod(EldritchCityPlan.mix(seed ^ roll, 0, 0), (long) values.length)];
    }
}
