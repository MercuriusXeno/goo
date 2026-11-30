package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.lunar.EldritchBuildings.Part;
import java.util.Locale;

/**
 * The buildings eldritch ground's city builds, each a varietal of its family, with the weight a lot standing one
 * building draws it by and the block it stands on: the huts, the most common buildings, a dome hut, a stilt hut, a
 * ruined hut and a row of huts; the shrines, an altar shrine, a sunken shrine, a monolith shrine and a roofed shrine;
 * the obelisks, a glyph needle, a broken obelisk, an obelisk ring and a humming obelisk; and the bunkers, a half-buried
 * bunker, a bunker with a shaft, a breached bunker and a bunker cluster.
 * A row takes two lots side by side, so the plan draws it apart from the rest.
 * decision eldritch-huts-come-as-dome-stilt-ruined-and-row
 * decision eldritch-shrines-come-as-altar-sunken-monolith-and-roofed
 * decision eldritch-obelisks-come-as-needle-broken-ring-and-humming
 * decision eldritch-bunkers-come-as-buried-shaft-breached-and-cluster
 * decision eldritch-spires-come-as-hollow-thorn-split-and-fallen
 */
public enum BuildingVarietal {
    /** A dome 5 to 7 across with a low door and one room holding a small alien cache. */
    DOME(Family.HUT, 4, Part.END_STONE),
    /** A hut raised on alien pillars and reached by a ramp. */
    STILT(Family.HUT, 3, Part.OBSIDIAN),
    /** Broken walls and floor with no roof, a few things scattered inside. */
    RUINED(Family.HUT, 3, Part.DIORITE),
    /** Three to five huts in a line along a path. */
    ROW(Family.HUT, 0, Part.ANORTHOSITE),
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
    FALLEN(Family.SPIRE, 1, Part.DIORITE);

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
        SPIRE
    }

    private final Family family;
    private final int weight;
    private final Part footing;

    BuildingVarietal(Family family, int weight, Part footing) {
        this.family = family;
        this.weight = weight;
        this.footing = footing;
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
     * @return any varietal but the row
     */
    static BuildingVarietal single(long roll) {
        int total = 0;
        for (BuildingVarietal varietal : values()) {
            total += varietal.weight;
        }
        int pick = (int) Math.floorMod(roll, (long) total);
        for (BuildingVarietal varietal : values()) {
            pick -= varietal.weight;
            if (pick < 0) {
                return varietal;
            }
        }
        return DOME;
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
