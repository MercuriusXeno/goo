package com.mercuriusxeno.goo.lunar;

/**
 * How one structure tops and ends its alien walls, drawn once from its seed and fixed for the whole structure: a
 * building, a gateway, a lot's city wall or a ruin field's stub.
 * decision alien-walls-are-capped-filler-stone
 *
 * @param top how its walls are topped
 * @param end how its walls end at each vertical edge
 */
public record WallStyle(Top top, End end) {

    /** Rolls a structure's wall style apart from the rest of its seed's rolls. */
    private static final long TOP_ROLL = 0x5DEECE66DA3B1F27L;
    private static final long END_ROLL = 0x2545F4914F6CDD1DL;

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
     * The wall style a seed draws.
     *
     * @param seed the structure's seed
     * @return its style
     */
    public static WallStyle of(long seed) {
        Top[] tops = Top.values();
        End[] ends = End.values();
        return new WallStyle(tops[(int) Math.floorMod(EldritchCityPlan.mix(seed ^ TOP_ROLL, 0, 0), (long) tops.length)],
                ends[(int) Math.floorMod(EldritchCityPlan.mix(seed ^ END_ROLL, 0, 0), (long) ends.length)]);
    }
}
