package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.lunar.EldritchBuildings.Part;
import java.util.Locale;

/**
 * The buildings eldritch ground's city builds, each a varietal of its family, with the weight its lots draw it by and
 * the block it stands on: the huts, the most common buildings; the shrines; the obelisks; the bunkers; the spires; and
 * the warehouses; the cathedrals; the towers; the plazas; the monoliths; and the nests. A wide building, a row of huts or a big warehouse, takes a lot and the lot east of
 * it, and a grand building, a cathedral, two lots by two, so the plan draws each apart from the buildings one lot stands.
 * decision eldritch-huts-come-as-dome-stilt-ruined-and-row
 * decision eldritch-shrines-come-as-altar-sunken-monolith-and-roofed
 * decision eldritch-obelisks-come-as-needle-broken-ring-and-humming
 * decision eldritch-bunkers-come-as-buried-shaft-breached-and-cluster
 * decision eldritch-spires-come-as-hollow-thorn-split-and-fallen
 * decision eldritch-warehouses-come-as-hall-collapsed-depot-and-yard
 * decision eldritch-cathedrals-come-as-nave-dome-and-twisted
 * decision eldritch-towers-come-as-watch-ruined-beacon-and-twin
 * decision eldritch-plazas-center-an-obelisk-ring-a-machine-or-a-goo-fountain
 * decision lunar-monoliths-come-as-slab-pair-floating-and-toppled
 * decision eldritch-nests-come-as-burrow-building-hive-and-pit
 */
public enum BuildingVarietal {
    /** A dome 5 to 7 across with a low door and one room holding a small alien cache. */
    DOME(Family.HUT, Layout.SINGLE, 4, Part.END_STONE),
    /** A hut raised on alien pillars and reached by a ramp. */
    STILT(Family.HUT, Layout.SINGLE, 3, Part.OBSIDIAN),
    /** Broken walls and floor with no roof, a few things scattered inside. */
    RUINED(Family.HUT, Layout.SINGLE, 3, Part.DIORITE),
    /** Three to five huts in a line along a path. */
    ROW(Family.HUT, Layout.WIDE, 3, Part.ANORTHOSITE),
    /** An open platform of tile with an altar holding a cache or alien tech, framed by two short pillars. */
    ALTAR(Family.SHRINE, Layout.SINGLE, 1, Part.OBSIDIAN),
    /** Steps down into a small pit chamber with a cache at its bottom. */
    SUNKEN(Family.SHRINE, Layout.SINGLE, 1, Part.ANORTHOSITE),
    /** A ring of tile round a monolith marker. */
    MONOLITH(Family.SHRINE, Layout.SINGLE, 1, Part.END_STONE),
    /** Four pillars under a canopy with a cache inside. */
    ROOFED(Family.SHRINE, Layout.SINGLE, 1, Part.DIORITE),
    /** A single tapering column of capped stone 12 to 20 high on an obsidian plinth. */
    NEEDLE(Family.OBELISK, Layout.SINGLE, 1, Part.OBSIDIAN),
    /** A toppled obelisk, its stump standing and its fallen sections half buried. */
    BROKEN(Family.OBELISK, Layout.SINGLE, 1, Part.DIORITE),
    /** Short obelisks round a sunken centre holding a monolith marker or a cache. */
    RING(Family.OBELISK, Layout.SINGLE, 1, Part.END_STONE),
    /** An obelisk with a light beacon glowing out of a recess in its base. */
    HUMMING(Family.OBELISK, Layout.SINGLE, 1, Part.ANORTHOSITE),
    /** A low thick-walled box half sunk in the ground, a ramp down to its door, two rooms holding caches. */
    BURIED(Family.BUNKER, Layout.SINGLE, 1, Part.ANORTHOSITE),
    /** A small hatch on the ground over a laddered shaft into rooms under it. */
    SHAFT(Family.BUNKER, Layout.SINGLE, 1, Part.END_STONE),
    /** A box bunker its front wall blown open, its rooms exposed and rubble spilling out. */
    BREACHED(Family.BUNKER, Layout.SINGLE, 1, Part.DIORITE),
    /** Three or four small bunkers linked by trenches cut into the ground. */
    CLUSTER(Family.BUNKER, Layout.SINGLE, 1, Part.OBSIDIAN),
    /** A hollow climbable spire 30 to 50 high, a top chamber holding a large cache. */
    HOLLOW(Family.SPIRE, Layout.SINGLE, 1, Part.END_STONE),
    /** A solid curved thorn of alien stone and obsidian narrowing to a point. */
    THORN(Family.SPIRE, Layout.SINGLE, 1, Part.OBSIDIAN),
    /** A spire forked into two or three prongs leaning apart. */
    SPLIT(Family.SPIRE, Layout.SINGLE, 1, Part.ANORTHOSITE),
    /** A spire snapped near its base, lying along the ground with rooms broken open. */
    FALLEN(Family.SPIRE, Layout.SINGLE, 1, Part.DIORITE),
    /** A storage hall of shelving and sealed crates, several large caches, the richest for loot but the cathedral. */
    HALL(Family.WAREHOUSE, Layout.WIDE, 1, Part.OBSIDIAN),
    /** A storage hall its roof fallen in, its caches buried under the rubble to dig out. */
    COLLAPSED(Family.WAREHOUSE, Layout.WIDE, 1, Part.DIORITE),
    /** A depot of alien tech stored in racks and on its floor, switched on. */
    DEPOT(Family.WAREHOUSE, Layout.SINGLE, 1, Part.END_STONE),
    /** A smaller hall opening onto a walled yard of stacked crates and broken machinery. */
    YARD(Family.WAREHOUSE, Layout.WIDE, 1, Part.ANORTHOSITE),
    /** The biggest building in the biome: a ruined nave under ribbed arches, its roof half caved in, an altar chamber at its far end. */
    NAVE(Family.CATHEDRAL, Layout.GRAND, 1, Part.OBSIDIAN),
    /** A round dome on a ring of alien pillars, chapels off its sides each holding a cache or a machine. */
    DOMED(Family.CATHEDRAL, Layout.GRAND, 1, Part.END_STONE),
    /** A twisted cathedral of leaning walls, uneven spires and curved ribs, with no sense of symmetry. */
    TWISTED(Family.CATHEDRAL, Layout.GRAND, 1, Part.DIORITE),
    /** A watchtower 12 to 18 high, a stair winding up inside to a lookout holding a small cache. */
    WATCH(Family.TOWER, Layout.SINGLE, 1, Part.OBSIDIAN),
    /** A tower its lower half standing open to the sky, its upper floors fallen round it. */
    RUINED_TOWER(Family.TOWER, Layout.SINGLE, 1, Part.DIORITE),
    /** A tower crowned with a switched-on light beacon lighting the ground round it. */
    BEACON_TOWER(Family.TOWER, Layout.SINGLE, 1, Part.END_STONE),
    /** Twin towers joined by a bridge between their upper floors. */
    TWIN(Family.TOWER, Layout.SINGLE, 1, Part.ANORTHOSITE),
    /** An open tiled square round an obelisk ring. */
    RING_PLAZA(Family.PLAZA, Layout.SINGLE, 1, Part.END_STONE),
    /** An open tiled square round a switched-on alien machine. */
    MACHINE_PLAZA(Family.PLAZA, Layout.SINGLE, 1, Part.OBSIDIAN),
    /** An open tiled square round a basin where xeno goo wells up. */
    FOUNTAIN_PLAZA(Family.PLAZA, Layout.SINGLE, 1, Part.ANORTHOSITE),
    /** A black slab three wide, one deep and nine tall, standing alone with astral crystal at its base. */
    SLAB(Family.MONOLITH, Layout.SINGLE, 1, Part.OBSIDIAN),
    /** Two slabs facing across a tiled gap. */
    PAIR(Family.MONOLITH, Layout.SINGLE, 1, Part.OBSIDIAN),
    /** A slab hovering two blocks over a scorched footing. */
    FLOATING(Family.MONOLITH, Layout.SINGLE, 1, Part.END_STONE),
    /** A slab fallen flat and cracked in two, its crystals scattered. */
    TOPPLED(Family.MONOLITH, Layout.SINGLE, 1, Part.DIORITE),
    /** A hollow dug into the ground, lined in obsidian and end stone, a cache at its centre. */
    BURROW(Family.NEST, Layout.SINGLE, 1, Part.OBSIDIAN),
    /** A ruined building like any ruin, marked only by the cache at its centre. */
    BUILDING_NEST(Family.NEST, Layout.SINGLE, 1, Part.DIORITE),
    /** A raised mound with a tunnel into chambers, the cache deepest in. */
    HIVE(Family.NEST, Layout.SINGLE, 1, Part.END_STONE),
    /** A deep shaft with ledges down its walls and the cache at its floor. */
    PIT(Family.NEST, Layout.SINGLE, 1, Part.OBSIDIAN);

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
        WAREHOUSE,
        /** The cathedrals. */
        CATHEDRAL,
        /** The towers. */
        TOWER,
        /** The plazas. */
        PLAZA,
        /** The monoliths. */
        MONOLITH,
        /** The nests. */
        NEST
    }

    /**
     * How many lots a building takes: one; two side by side, a wide building; or two by two, a grand one.
     */
    public enum Layout {
        /** One lot. */
        SINGLE,
        /** A lot and the lot east of it. */
        WIDE,
        /** A lot, the lot east of it, and the two south of those. */
        GRAND
    }

    private final Family family;
    private final Layout layout;
    private final int weight;
    private final Part footing;

    /**
     * A varietal of a family, drawn by its weight among the varietals of its layout.
     *
     * @param family  its family
     * @param layout  how many lots it takes
     * @param weight  the weight its lots draw it by among its layout's varietals
     * @param footing the block it stands on
     */
    BuildingVarietal(Family family, Layout layout, int weight, Part footing) {
        this.family = family;
        this.layout = layout;
        this.weight = weight;
        this.footing = footing;
    }

    /**
     * Whether the varietal takes a lot and the lot east of it, its origin at the first lot's centre.
     *
     * @return true for the wide varietals
     */
    public boolean wide() {
        return layout == Layout.WIDE;
    }

    /**
     * How many lots the varietal takes.
     *
     * @return its layout
     */
    public Layout layout() {
        return layout;
    }

    /**
     * The weight a building's lots draw the varietal by among the varietals of its layout.
     *
     * @return the weight
     */
    public int weight() {
        return weight;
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
     * The varietal a building's lots build, drawn by weight from a roll among the varietals of its layout.
     *
     * @param roll   a roll, any long
     * @param layout how many lots the building takes
     * @return a varietal of that layout
     */
    static BuildingVarietal draw(long roll, Layout layout) {
        int total = 0;
        for (BuildingVarietal varietal : values()) {
            total += varietal.layout == layout ? varietal.weight : 0;
        }
        int pick = (int) Math.floorMod(roll, (long) total);
        for (BuildingVarietal varietal : values()) {
            pick -= varietal.layout == layout ? varietal.weight : 0;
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
        return name().toLowerCase(Locale.ROOT).replace('_', ' ');
    }
}
