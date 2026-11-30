package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.lunar.EldritchBuildings.Part;
import java.util.Locale;

/**
 * The buildings eldritch ground's city builds, each a varietal of its family, with the weight its lots draw it by and
 * the block it stands on: the huts, the most common buildings; the shrines; the obelisks; the bunkers; the spires; and
 * the warehouses. A wide building, a row of huts or a big warehouse, takes a lot and the lot east of it, so the plan
 * draws it apart from the buildings one lot stands.
 * decision eldritch-huts-come-as-dome-stilt-ruined-and-row
 * decision eldritch-shrines-come-as-altar-sunken-monolith-and-roofed
 * decision eldritch-obelisks-come-as-needle-broken-ring-and-humming
 * decision eldritch-bunkers-come-as-buried-shaft-breached-and-cluster
 * decision eldritch-spires-come-as-hollow-thorn-split-and-fallen
 * decision eldritch-warehouses-come-as-hall-collapsed-depot-and-yard
 */
public enum BuildingVarietal {
    /** A dome 5 to 7 across with a low door and one room holding a small alien cache. */
    DOME(Family.HUT, 4, Part.END_STONE),
    /** A hut raised on alien pillars and reached by a ramp. */
    STILT(Family.HUT, 3, Part.OBSIDIAN),
    /** Broken walls and floor with no roof, a few things scattered inside. */
    RUINED(Family.HUT, 3, Part.DIORITE),
    /** Three to five huts in a line along a path. */
    ROW(Family.HUT, Part.ANORTHOSITE, 3),
    /** An open platform of glyphs with an altar holding a cache or alien tech, framed by two short pillars. */
    ALTAR(Family.SHRINE, 1, Part.OBSIDIAN),
    /** Steps down into a small pit chamber with a cache at its bottom. */
    SUNKEN(Family.SHRINE, 1, Part.ANORTHOSITE),
    /** A ring of glyphs round a monolith marker. */
    MONOLITH(Family.SHRINE, 1, Part.END_STONE),
    /** Four pillars under a canopy with a cache inside. */
    ROOFED(Family.SHRINE, 1, Part.DIORITE),
    /** A single tapering column of glyphs 12 to 20 high on an obsidian plinth. */
    NEEDLE(Family.OBELISK, 1, Part.OBSIDIAN),
    /** A toppled obelisk, its stump standing and its fallen sections half buried. */
    BROKEN(Family.OBELISK, 1, Part.DIORITE),
    /** Short obelisks round a sunken centre holding a monolith marker or a cache. */
    RING(Family.OBELISK, 1, Part.END_STONE),
    /** An obelisk with a light beacon glowing out of a recess in its base. */
    HUMMING(Family.OBELISK, 1, Part.ANORTHOSITE),
    /** A low thick-walled box half sunk in the ground, a ramp down to its door, two rooms holding caches. */
    BURIED(Family.BUNKER, 1, Part.ANORTHOSITE),
    /** A small hatch on the ground over a laddered shaft into rooms under it. */
    SHAFT(Family.BUNKER, 1, Part.END_STONE),
    /** A box bunker its front wall blown open, its rooms exposed and rubble spilling out. */
    BREACHED(Family.BUNKER, 1, Part.DIORITE),
    /** Three or four small bunkers linked by trenches cut into the ground. */
    CLUSTER(Family.BUNKER, 1, Part.OBSIDIAN),
    /** A hollow climbable spire 30 to 50 high, a top chamber holding a large cache. */
    HOLLOW(Family.SPIRE, 1, Part.END_STONE),
    /** A solid curved thorn of alien stone and obsidian narrowing to a point. */
    THORN(Family.SPIRE, 1, Part.OBSIDIAN),
    /** A spire forked into two or three prongs leaning apart. */
    SPLIT(Family.SPIRE, 1, Part.ANORTHOSITE),
    /** A spire snapped near its base, lying along the ground with rooms broken open. */
    FALLEN(Family.SPIRE, 1, Part.DIORITE),
    /** A storage hall of shelving and sealed crates, several large caches, the richest for loot but the cathedral. */
    HALL(Family.WAREHOUSE, Part.OBSIDIAN, 1),
    /** A storage hall its roof fallen in, its caches buried under the rubble to dig out. */
    COLLAPSED(Family.WAREHOUSE, Part.DIORITE, 1),
    /** A depot of alien tech stored in racks and on its floor, switched on. */
    DEPOT(Family.WAREHOUSE, 1, Part.END_STONE),
    /** A smaller hall opening onto a walled yard of stacked crates and broken machinery. */
    YARD(Family.WAREHOUSE, Part.ANORTHOSITE, 1);

    /**
     * The family a building belongs to, whose designs it is drawn from.
     */
    public enum Family {
        /** The huts. */
        HUT,
        /** The shrines. */
        SHRINE,
        /** The obelisks. */
        OBELISK,
        /** The bunkers. */
        BUNKER,
        /** The spires. */
        SPIRE,
        /** The warehouses. */
        WAREHOUSE
    }

    private final Family family;
    private final int weight;
    private final int wideWeight;
    private final Part footing;

    /**
     * A varietal one lot stands, drawn by its weight.
     *
     * @param family  its family
     * @param weight  the weight a lot draws it by
     * @param footing the block it stands on
     */
    BuildingVarietal(Family family, int weight, Part footing) {
        this.family = family;
        this.weight = weight;
        this.wideWeight = 0;
        this.footing = footing;
    }

    /**
     * A wide varietal, taking a lot and the lot east of it, drawn by its weight among the wide.
     *
     * @param family     its family
     * @param footing    the block it stands on
     * @param wideWeight the weight a wide building's lots draw it by
     */
    BuildingVarietal(Family family, Part footing, int wideWeight) {
        this.family = family;
        this.weight = 0;
        this.wideWeight = wideWeight;
        this.footing = footing;
    }

    /**
     * Whether the varietal takes two lots side by side, its origin at the first lot's centre.
     *
     * @return true for the wide varietals
     */
    public boolean wide() {
        return wideWeight > 0;
    }

    /**
     * The family the varietal belongs to.
     *
     * @return the family
     */
    public Family family() {
        return family;
    }

    /**
     * The block the varietal stands on, filling under its floor down to the ground.
     *
     * @return its footing
     */
    public Part footing() {
        return footing;
    }

    /**
     * The varietal a lot standing one building builds, drawn by weight from a roll.
     *
     * @param roll a roll, any long
     * @return a varietal one lot stands
     */
    static BuildingVarietal drawSingle(long roll) {
        return drawn(roll, false);
    }

    /**
     * The varietal a wide building's two lots build, drawn by weight from a roll.
     *
     * @param roll a roll, any long
     * @return a wide varietal
     */
    static BuildingVarietal drawWide(long roll) {
        return drawn(roll, true);
    }

    private static BuildingVarietal drawn(long roll, boolean wide) {
        int total = 0;
        for (BuildingVarietal varietal : values()) {
            total += varietal.weightAmong(wide);
        }
        int pick = (int) Math.floorMod(roll, (long) total);
        for (BuildingVarietal varietal : values()) {
            pick -= varietal.weightAmong(wide);
            if (pick < 0) {
                return varietal;
            }
        }
        return wide ? ROW : DOME;
    }

    private int weightAmong(boolean wide) {
        return wide ? wideWeight : weight;
    }

    /**
     * The varietal's name as a sign or a key reads it.
     *
     * @return the name, lower case
     */
    public String spoken() {
        return name().toLowerCase(Locale.ROOT);
    }
}
