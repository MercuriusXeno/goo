package com.mercuriusxeno.goo.lunar;

import java.util.Arrays;

/**
 * The weighted set maria's sites are drawn from: every site the maria plan places is one of these, drawn by weight from
 * its roll. Lava tube skylights are the set's first members; later maria sites join it here.
 * decision maria-hold-skylights-impact-sites-ruins-and-basalt-formations
 * decision maria-skylights-come-as-pit-chain-sinkhole-and-lit
 */
public enum MariaSite {
    /** A collapsed pit: a ragged hole 5 to 12 across over its tube, a rubble cone below to climb down. */
    SKYLIGHT_PIT(Family.SKYLIGHT, "collapsed pit", 1),
    /** A chain of smaller skylights in a line along the tube's path. */
    SKYLIGHT_CHAIN(Family.SKYLIGHT, "chain", 1),
    /** A sinkhole slope: a wide shallow sink, a walkable ramp of broken basalt into the tube mouth. */
    SKYLIGHT_SINKHOLE(Family.SKYLIGHT, "sinkhole slope", 1),
    /** A lit skylight, its tube floor glowing from molten iron and crystal under the opening. */
    SKYLIGHT_LIT(Family.SKYLIGHT, "lit", 1);

    private static final String DRAW_MISSED = "A draw under the set's whole weight always lands on a site";
    private static final int TOTAL_WEIGHT = Arrays.stream(values()).mapToInt(MariaSite::weight).sum();

    private final Family family;
    private final String spoken;
    private final int weight;

    MariaSite(Family family, String spoken, int weight) {
        this.family = family;
        this.spoken = spoken;
        this.weight = weight;
    }

    /**
     * The kinds of site maria holds, each of several varietals.
     */
    public enum Family {
        /** A lava tube skylight. */
        SKYLIGHT("Skylight");

        private final String spoken;

        Family(String spoken) {
            this.spoken = spoken;
        }

        /**
         * The family's name as a sign reads it.
         *
         * @return the name
         */
        public String spoken() {
            return spoken;
        }
    }

    /**
     * The family the site belongs to.
     *
     * @return the family
     */
    public Family family() {
        return family;
    }

    /**
     * The varietal's name as a sign reads it.
     *
     * @return the name
     */
    public String spoken() {
        return spoken;
    }

    /**
     * The varietal's share of the draw, against the set's whole weight.
     *
     * @return the weight
     */
    public int weight() {
        return weight;
    }

    /**
     * Draws a site from the set by weight.
     *
     * @param roll the site's roll, any long
     * @return the site drawn
     */
    public static MariaSite draw(long roll) {
        int pick = (int) Math.floorMod(roll, (long) TOTAL_WEIGHT);
        for (MariaSite site : values()) {
            pick -= site.weight;
            if (pick < 0) {
                return site;
            }
        }
        throw new IllegalStateException(DRAW_MISSED);
    }
}
