package com.mercuriusxeno.goo.lunar;

import java.util.Arrays;

/**
 * The weighted set maria's sites are drawn from: every site the maria plan places is one of these, drawn by weight from
 * its roll: lava tube skylights, meteorite impact sites and eldritch ruins; later maria sites join it here.
 * decision maria-hold-skylights-impact-sites-ruins-and-basalt-formations
 * decision maria-skylights-come-as-pit-chain-sinkhole-and-lit
 * decision maria-impact-sites-come-as-fresh-buried-shattered-and-crystal
 * decision maria-ruins-come-as-outpost-lone-building-buried-and-road-marker
 */
public enum MariaSite {
    /** A collapsed pit: a ragged hole 5 to 12 across over its tube, a rubble cone below to climb down. */
    SKYLIGHT_PIT(Family.SKYLIGHT, "collapsed pit", 1),
    /** A chain of smaller skylights in a line along the tube's path. */
    SKYLIGHT_CHAIN(Family.SKYLIGHT, "chain", 1),
    /** A sinkhole slope: a wide shallow sink, a walkable ramp of broken basalt into the tube mouth. */
    SKYLIGHT_SINKHOLE(Family.SKYLIGHT, "sinkhole slope", 1),
    /** A lit skylight, its tube floor glowing from molten iron and crystal under the opening. */
    SKYLIGHT_LIT(Family.SKYLIGHT, "lit", 1),
    /** A fresh impact: a meteorite in a shallow scorched blast, impact glass and meteoric iron ejecta round it. */
    IMPACT_FRESH(Family.IMPACT, "fresh", 1),
    /** A buried meteorite, only its top showing, dug down to its core. */
    IMPACT_BURIED(Family.IMPACT, "buried", 1),
    /** A shattered meteorite, broken into chunks strewn along a skid trench. */
    IMPACT_SHATTERED(Family.IMPACT, "shattered", 1),
    /** A crystal meteorite, astral crystal growing out of its cracks. */
    IMPACT_CRYSTAL(Family.IMPACT, "crystal", 1),
    /** A small walled eldritch outpost of two rooms, a ruin-table cache and sometimes alien tech. */
    RUIN_OUTPOST(Family.RUIN, "outpost", 1),
    /** A lone hut or shrine of eldritch ground's set, standing alone on the plain. */
    RUIN_LONE(Family.RUIN, "lone building", 1),
    /** A buried ruin, half sunk in the basalt, its top floor showing and rooms below holding a cache. */
    RUIN_BURIED(Family.RUIN, "buried", 1),
    /** A road marker, a broken stretch of alien road from a marker pillar toward eldritch ground. */
    RUIN_ROAD(Family.RUIN, "road marker", 1);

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
        SKYLIGHT("Skylight"),
        /** A meteorite's impact site. */
        IMPACT("Impact site"),
        /** An eldritch ruin on the plain. */
        RUIN("Ruin");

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
