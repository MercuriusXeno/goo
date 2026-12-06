package com.mercuriusxeno.goo.lunar;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The shadowed basins' crashed alien craft, each varietal a shape of parts in the alien structure family round its
 * centre on the ground, its front pointing east: a nose-down wreck buried nose-first at an angle, its hull torn open to
 * a cockpit and a hold of caches and switched-on tech; a skid wreck on its belly at the end of a gouged trench strewn
 * with debris; a craft broken in two, each half holding its own rooms; and a half-buried escape pod holding one cache,
 * the most common craft. The pod and the skid wreck also lay level and unwrecked, for a hangar to place them.
 * decision basin-craft-come-as-nose-down-skid-broken-and-pod
 */
public final class CrashedCraft {

    /** The nose-down wreck's length, its nose at its west end. */
    public static final int NOSE_LENGTH = 20;
    /** The nose-down wreck's nose end, west of its centre. */
    public static final int NOSE_WEST = -NOSE_LENGTH / 2;
    /** The course of the nose's middle under the ground's top. */
    public static final int NOSE_DEPTH = -6;
    /** The wreck's middle climbs a course every this many blocks east of its nose. */
    public static final int NOSE_RUN_PER_RISE = 2;
    /** A hull's half width and half height round its middle. */
    public static final int HULL_HALF = 2;
    /** The bulkhead between the cockpit and the hold, this far east of the nose. */
    public static final int COCKPIT_END = 5;
    /** The tear in the hull's top runs between these, east of the nose. */
    static final int TEAR_FROM = 8;
    static final int TEAR_TO = 13;
    /** The hold's caches, each as {along, across}, along counted east of the nose. */
    public static final int[][] HOLD_CACHES = {{15, -1}, {16, 1}};
    /** The hold's switched-on tech: a light beacon and a relay, each as {along, across}. */
    public static final int[] HOLD_BEACON = {10, 1};
    public static final int[] HOLD_RELAY = {12, -1};

    /** The skid wreck's half length; it is three blocks longer than its hull is tall. */
    public static final int SKID_HALF_LENGTH = 6;
    /** The skid hull's height over its belly. */
    public static final int SKID_HEIGHT = 4;
    /** How far a wrecked skid craft slid east of its centre, its trench behind it. */
    public static final int SKID_SLIDE = 5;
    /** The trench runs this long west of the wreck's tail. */
    public static final int TRENCH_LENGTH = 13;
    /** The trench's depth, gouged under the ground's top. */
    public static final int TRENCH_DEPTH = 2;
    /** Debris lies in the trench every this many blocks. */
    static final int DEBRIS_EVERY = 3;

    /** Each half of the broken craft runs this long. */
    public static final int HALF_LENGTH = 7;
    /** The gap between the halves. */
    public static final int BREAK_GAP = 4;
    /** The east half lies this far south of the west half. */
    public static final int BREAK_OFFSET = 2;
    /** A half's hull height over its floor, tall enough for its rooms. */
    public static final int HALF_HEIGHT = 5;

    /** The pod's outer radius, five blocks across, and its room's radius. */
    static final double POD_RADIUS = 2.6;
    static final double POD_ROOM = 1.5;

    private static final int HALVES = 2;
    private static final int DOOR_HEIGHT = 2;
    /** A one block half width: a console row, a trench, a broken half's partition. */
    private static final int NARROW = 1;
    /** Sides and ends: north or west, south or east. */
    private static final int NORTH = -1;
    private static final int SOUTH = 1;
    /** The debris between the broken halves. */
    private static final List<Spot> BREAK_DEBRIS = List.of(new Spot(-1, 1, 1), new Spot(0, 1, -1));
    /** The east half's beacon stands this far in from its west end. */
    private static final int BEACON_IN = 2;

    private CrashedCraft() {
    }

    /**
     * The crashed craft's varietals, each with its weight among the craft.
     */
    public enum Varietal implements BasinSitePlan.Feature {
        /** A wreck buried nose-first at an angle, torn open to its cockpit and hold. */
        NOSE_DOWN(2),
        /** A wreck on its belly at the end of a gouged trench strewn with debris. */
        SKID(2),
        /** A craft broken in two, each half holding its own rooms. */
        BROKEN(2),
        /** A half-buried escape pod holding one cache, the most common craft. */
        POD(4);

        private final int weight;

        Varietal(int weight) {
            this.weight = weight;
        }

        @Override
        public int weight() {
            return weight;
        }

        @Override
        public String spoken() {
            return name().toLowerCase(Locale.ROOT).replace('_', ' ');
        }
    }

    /**
     * What a craft lays at one spot.
     */
    public enum Part {
        /** Alien stone, the hull. */
        HULL,
        /** Alien tile, a deck. */
        DECK,
        /** An alien glyph, the cockpit's console. */
        CONSOLE,
        /** Open air. */
        AIR,
        /** An alien cache. */
        CACHE,
        /** A light beacon, switched on. */
        BEACON,
        /** A relay, switched on. */
        RELAY,
        /** Alien tile strewn as debris. */
        DEBRIS
    }

    /**
     * One spot round a craft's centre, its front pointing east.
     *
     * @param dx the offset east
     * @param dy the offset up from the ground's top
     * @param dz the offset south
     */
    public record Spot(int dx, int dy, int dz) {
    }

    /**
     * Every part a varietal lays round its centre, its front pointing east.
     *
     * @param varietal the varietal
     * @param wrecked  whether it lies wrecked; a level, unwrecked pod or skid craft is what a hangar places
     * @return each spot's part, in laying order
     */
    public static Map<Spot, Part> design(Varietal varietal, boolean wrecked) {
        Map<Spot, Part> parts = new LinkedHashMap<>();
        switch (varietal) {
            case NOSE_DOWN -> noseDown(parts);
            case SKID -> skid(parts, wrecked);
            case BROKEN -> broken(parts);
            case POD -> pod(parts, wrecked);
        }
        return parts;
    }

    /**
     * The course of the nose-down wreck's middle at a distance east of its nose.
     *
     * @param along the distance east of the nose
     * @return the course
     */
    public static int noseMiddle(int along) {
        return NOSE_DEPTH + along / NOSE_RUN_PER_RISE;
    }

    private static void noseDown(Map<Spot, Part> parts) {
        for (int along = 0; along < NOSE_LENGTH; along++) {
            boolean cap = isNoseCap(along);
            int middle = noseMiddle(along);
            int dx = NOSE_WEST + along;
            for (int dz = -HULL_HALF; dz <= HULL_HALF; dz++) {
                for (int up = -HULL_HALF; up <= HULL_HALF; up++) {
                    parts.put(new Spot(dx, middle + up, dz), noseSection(along, up, dz, cap));
                }
            }
        }
        for (int dz = -NARROW; dz <= NARROW; dz++) {
            parts.put(new Spot(NOSE_WEST + 1, noseMiddle(1) - 1, dz), Part.CONSOLE);
        }
        for (int[] cache : HOLD_CACHES) {
            parts.put(holdSpot(cache), Part.CACHE);
        }
        parts.put(holdSpot(HOLD_BEACON), Part.BEACON);
        parts.put(holdSpot(HOLD_RELAY), Part.RELAY);
    }

    private static boolean isNoseCap(int along) {
        return along == 0 || along == NOSE_LENGTH - 1;
    }

    private static Spot holdSpot(int[] spot) {
        return new Spot(NOSE_WEST + spot[0], noseMiddle(spot[0]) - 1, spot[1]);
    }

    private static Part noseSection(int along, int up, int dz, boolean cap) {
        boolean side = Math.abs(dz) == HULL_HALF;
        if (up == -HULL_HALF) {
            return keel(side);
        }
        if (isTorn(along, up, side)) {
            return Part.AIR;
        }
        return side || cap || isNoseShell(along, up, dz) ? Part.HULL : Part.AIR;
    }

    private static Part keel(boolean side) {
        return side ? Part.HULL : Part.DECK;
    }

    private static boolean isTorn(int along, int up, boolean side) {
        boolean topMiddle = up == HULL_HALF && !side;
        return topMiddle && along >= TEAR_FROM && along <= TEAR_TO;
    }

    private static boolean isNoseShell(int along, int up, int dz) {
        return up == HULL_HALF || isBulkhead(along, up, dz);
    }

    private static boolean isBulkhead(int along, int up, int dz) {
        boolean doorway = dz == 0 && up < 1;
        return along == COCKPIT_END && !doorway;
    }

    private static void skid(Map<Spot, Part> parts, boolean wrecked) {
        int slide = wrecked ? SKID_SLIDE : 0;
        if (wrecked) {
            trench(parts, slide - SKID_HALF_LENGTH - 1);
        }
        box(parts, slide - SKID_HALF_LENGTH, slide + SKID_HALF_LENGTH, 0, SKID_HEIGHT, 0);
        for (int dy = 1; dy <= DOOR_HEIGHT; dy++) {
            parts.put(new Spot(slide, dy, HULL_HALF), Part.AIR);
        }
        parts.put(new Spot(slide + SKID_HALF_LENGTH - HALVES, 1, 0), Part.CACHE);
    }

    /**
     * Gouges the skid wreck's trench west from its tail, debris strewn in it and along its sides.
     *
     * @param parts the craft's parts
     * @param east  the trench's east end, under the wreck's tail
     */
    private static void trench(Map<Spot, Part> parts, int east) {
        for (int dx = east; dx > east - TRENCH_LENGTH; dx--) {
            for (int dz = -NARROW; dz <= NARROW; dz++) {
                for (int dy = 1 - TRENCH_DEPTH; dy <= 0; dy++) {
                    parts.put(new Spot(dx, dy, dz), Part.AIR);
                }
            }
            int step = east - dx;
            if (step % DEBRIS_EVERY == 1) {
                int side = step / DEBRIS_EVERY % HALVES == 0 ? SOUTH : NORTH;
                parts.put(new Spot(dx, 1 - TRENCH_DEPTH, side), Part.DEBRIS);
                parts.put(new Spot(dx, 1, side * HULL_HALF), Part.DEBRIS);
            }
        }
    }

    private static void broken(Map<Spot, Part> parts) {
        int westEnd = -BREAK_GAP / HALVES - HALF_LENGTH;
        int eastEnd = BREAK_GAP - BREAK_GAP / HALVES + HALF_LENGTH - 1;
        half(parts, westEnd, westEnd + HALF_LENGTH - 1, 0, SOUTH);
        half(parts, eastEnd - HALF_LENGTH + 1, eastEnd, BREAK_OFFSET, NORTH);
        BREAK_DEBRIS.forEach(debris -> parts.put(debris, Part.DEBRIS));
        parts.put(new Spot(eastEnd - HALF_LENGTH + BEACON_IN, 1, BREAK_OFFSET + NARROW), Part.BEACON);
    }

    /**
     * Lays one half of the broken craft: a hull open at its broken end, a bulkhead with a doorway splitting it into two
     * rooms, and a cache in the room at its far end.
     *
     * @param parts  the craft's parts
     * @param from   its west end
     * @param to     its east end
     * @param across how far south of the craft's line it lies
     * @param open   which end stands open, broken: {@link #SOUTH} east, {@link #NORTH} west
     */
    private static void half(Map<Spot, Part> parts, int from, int to, int across, int open) {
        box(parts, from, to, across, HALF_HEIGHT, open);
        int middle = (from + to) / HALVES;
        for (int dz = across - NARROW; dz <= across + NARROW; dz++) {
            for (int dy = 1; dy < HALF_HEIGHT; dy++) {
                boolean doorway = dz == across && dy <= DOOR_HEIGHT;
                parts.put(new Spot(middle, dy, dz), doorway ? Part.AIR : Part.HULL);
            }
        }
        int far = open > 0 ? from + 1 : to - 1;
        parts.put(new Spot(far, 1, across), Part.CACHE);
    }

    /**
     * Lays a level hull along x: its deck on the ground's top, its walls, roof and end caps, its inside air.
     *
     * @param parts  the craft's parts
     * @param from   its west end
     * @param to     its east end
     * @param across how far south of the craft's line its middle lies
     * @param height its roof's course over its deck
     * @param open   which end stands open, broken: 1 east, -1 west, 0 neither
     */
    private static void box(Map<Spot, Part> parts, int from, int to, int across, int height, int open) {
        for (int dx = from; dx <= to; dx++) {
            boolean cap = isCap(dx, from, to, open);
            for (int dz = across - HULL_HALF; dz <= across + HULL_HALF; dz++) {
                boolean side = Math.abs(dz - across) == HULL_HALF;
                for (int dy = 0; dy <= height; dy++) {
                    parts.put(new Spot(dx, dy, dz), boxPart(dy, height, side, cap));
                }
            }
        }
    }

    private static boolean isCap(int dx, int from, int to, int open) {
        boolean west = dx == from && open >= 0;
        return west || dx == to && open <= 0;
    }

    private static Part boxPart(int dy, int height, boolean side, boolean cap) {
        if (dy == 0) {
            return keel(side);
        }
        return side || cap || dy == height ? Part.HULL : Part.AIR;
    }

    private static void pod(Map<Spot, Part> parts, boolean wrecked) {
        int centre = podCentre(wrecked);
        int reach = (int) POD_RADIUS;
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                podColumn(parts, dx, dz, centre);
            }
        }
        parts.put(new Spot(0, centre + HULL_HALF, 0), Part.AIR);
        parts.put(new Spot(0, centre - 1, 0), Part.CACHE);
    }

    /**
     * The pod's room's floor course: the cache stands on it.
     *
     * @param wrecked whether the pod lies half buried
     * @return the cache's course over the ground's top
     */
    public static int podCacheCourse(boolean wrecked) {
        return podCentre(wrecked) - 1;
    }

    private static void podColumn(Map<Spot, Part> parts, int dx, int dz, int centre) {
        int reach = (int) POD_RADIUS;
        for (int up = -reach; up <= reach; up++) {
            double distance = Math.sqrt(dx * dx + up * up + dz * dz);
            if (distance <= POD_RADIUS) {
                parts.put(new Spot(dx, centre + up, dz), distance <= POD_ROOM ? Part.AIR : Part.HULL);
            }
        }
    }

    private static int podCentre(boolean wrecked) {
        return wrecked ? 0 : HULL_HALF;
    }
}
