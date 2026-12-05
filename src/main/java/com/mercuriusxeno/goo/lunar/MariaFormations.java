package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.lunar.MariaSitePlan.Site;
import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Maria's basalt formations, as the blocks of basalt each raises over a column of maria's ground. The plain is cut into
 * square cells, each holding one formation round an anchor near its middle, its kind and shape rolled from the world's
 * seed: a wrinkle ridge, a long low ridge winding to either side of its line as a ridge noise traces it; a cluster of
 * basalt columns of varied height; a low rounded lava dome; or a lava flow front, a sheet of old flow raised a step over
 * the plain with a second step on its middle, each step's edge lobed as a flow noise traces it round the anchor. A
 * formation raises nothing on a site's footprint, so maria's sites stand clear of them.
 * decision maria-basalt-forms-ridges-columns-flow-fronts-and-domes
 * decision maria-hold-skylights-impact-sites-ruins-and-basalt-formations
 */
public final class MariaFormations {

    /** A formation cell's side, and how far its anchor strays from the cell's middle along each axis. */
    public static final int CELL = 48;
    static final int ANCHOR_STRAY = 8;
    /** A site's footprint reaches this far past its blocks' own reach, so a formation stands a block clear. */
    public static final int FOOTPRINT_MARGIN = 1;
    /** A wrinkle ridge runs this far either way of its anchor along its line, a block more each side as it tapers. */
    static final int RIDGE_HALF_LENGTH = 30;
    /** The ridge stands this many blocks high on its crest, falling a block a step to either side. */
    public static final int RIDGE_HEIGHT = 3;
    /** The ridge winds up to this far to either side of its line, once each wavelength along it. */
    static final double RIDGE_WIND = 4.0;
    static final double RIDGE_WAVELENGTH = 20.0;
    /** The ridge tapers down over this far at each end. */
    static final double RIDGE_TAPER = 8.0;
    /** A column cluster stands this many columns, up to this far from its anchor, each this tall. */
    static final int FEWEST_COLUMNS = 6;
    static final int COLUMN_SPREAD = 5;
    static final int COLUMN_REACH = 4;
    static final int SHORTEST_COLUMN = 2;
    static final int COLUMN_HEIGHT_SPREAD = 6;
    /** A lava dome's radius, and its top over the plain for each block of radius. */
    static final int LEAST_DOME_RADIUS = 4;
    static final int DOME_RADIUS_SPREAD = 4;
    static final double DOME_RISE = 0.5;
    /** A flow front's sheet reaches this far from its anchor, its lobes swelling and shrinking it by this share. */
    static final double FLOW_RADIUS = 13.0;
    static final double FLOW_LOBING = 0.35;
    /** A flow's edge swells into this many lobes round it. */
    static final int FLOW_LOBES = 5;
    /** Each of a flow's steps stands this many blocks over the one under it; its upper step spans this share of it. */
    public static final int FLOW_STEP = 2;
    static final double UPPER_STEP_SHARE = 0.5;
    /** The most any formation raises a column. */
    public static final int MOST_RAISE = SHORTEST_COLUMN + COLUMN_HEIGHT_SPREAD;
    private static final double FULL_TURN = 2.0 * Math.PI;
    private static final double SMOOTH_A = 3.0;
    private static final double SMOOTH_B = 2.0;
    private static final int PER_MILLE = 1000;
    /** A column's rolls in order past its first index: where east, where south, how tall. */
    private static final int ROLLS_PER_COLUMN = 3;
    private static final int EAST_ROLL = 1;
    private static final int SOUTH_ROLL = 2;
    private static final int HEIGHT_ROLL = 3;
    /** A roll in [0, 1) spans [-1, 1) once doubled less one. */
    private static final double SIGNED_SPAN = 2.0;
    private static final int SIDES = 2;
    private static final long KINDS = 0x6A09E667F3BCC909L;
    private static final long ANCHORS = 0xBB67AE8584CAA73BL;
    private static final long SHAPES = 0x3C6EF372FE94F82BL;
    private static final long TRACES = 0xA54FF53A5F1D36F1L;

    private MariaFormations() {
    }

    /**
     * A kind of basalt formation.
     */
    public enum Formation implements StringRepresentable {
        /** A long low ridge winding across the plain. */
        WRINKLE_RIDGE("wrinkle ridge"),
        /** A cluster of basalt columns of varied height. */
        BASALT_COLUMNS("basalt columns"),
        /** A low rounded lava dome. */
        LAVA_DOME("lava dome"),
        /** The lobed edge of an old flow, stepping the plain up a level and another. */
        FLOW_FRONT("flow front");

        /** The formation's codec, by its serialized name. */
        public static final Codec<Formation> CODEC = StringRepresentable.fromEnum(Formation::values);

        private final String spoken;

        Formation(String spoken) {
            this.spoken = spoken;
        }

        /**
         * The formation as a player says it.
         *
         * @return its name
         */
        public String spoken() {
            return spoken;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /**
     * One formation's anchor.
     *
     * @param kind the formation
     * @param x    its anchor's x
     * @param z    its anchor's z
     * @param seed its seed, which shapes it
     */
    public record Anchor(Formation kind, int x, int z, long seed) {
    }

    /**
     * The anchors of every formation whose blocks can reach an area of the world.
     *
     * @param worldSeed the world's seed
     * @param minX      the area's west edge
     * @param minZ      the area's north edge
     * @param maxX      the area's east edge
     * @param maxZ      the area's south edge
     * @return the anchors
     */
    public static List<Anchor> anchorsNear(long worldSeed, int minX, int minZ, int maxX, int maxZ) {
        int reach = mostReach() + ANCHOR_STRAY;
        List<Anchor> anchors = new ArrayList<>();
        for (int cellX = Math.floorDiv(minX - reach, CELL); cellX <= Math.floorDiv(maxX + reach, CELL); cellX++) {
            for (int cellZ = Math.floorDiv(minZ - reach, CELL); cellZ <= Math.floorDiv(maxZ + reach, CELL); cellZ++) {
                anchors.add(anchorIn(worldSeed, cellX, cellZ));
            }
        }
        return anchors;
    }

    private static Anchor anchorIn(long worldSeed, int cellX, int cellZ) {
        Formation[] kinds = Formation.values();
        Formation kind = kinds[(int) Math.floorMod(EldritchCityPlan.mix(worldSeed ^ KINDS, cellX, cellZ),
                (long) kinds.length)];
        long anchorRoll = EldritchCityPlan.mix(worldSeed ^ ANCHORS, cellX, cellZ);
        int spread = SIDES * ANCHOR_STRAY + 1;
        int x = cellX * CELL + CELL / SIDES + (int) Math.floorMod(anchorRoll, (long) spread) - ANCHOR_STRAY;
        int z = cellZ * CELL + CELL / SIDES + (int) Math.floorMod(anchorRoll >>> Integer.SIZE, (long) spread)
                - ANCHOR_STRAY;
        return new Anchor(kind, x, z, EldritchCityPlan.mix(worldSeed ^ SHAPES, cellX, cellZ));
    }

    /**
     * How far a formation's blocks reach from its anchor, along either axis.
     *
     * @param kind the formation
     * @return the reach
     */
    public static int reach(Formation kind) {
        return switch (kind) {
            case WRINKLE_RIDGE -> RIDGE_HALF_LENGTH + (int) Math.ceil(RIDGE_WIND) + RIDGE_HEIGHT;
            case BASALT_COLUMNS -> COLUMN_REACH;
            case LAVA_DOME -> LEAST_DOME_RADIUS + DOME_RADIUS_SPREAD - 1;
            case FLOW_FRONT -> (int) Math.ceil(FLOW_RADIUS * (1.0 + FLOW_LOBING));
        };
    }

    private static int mostReach() {
        int most = 0;
        for (Formation kind : Formation.values()) {
            most = Math.max(most, reach(kind));
        }
        return most;
    }

    /**
     * How many blocks of basalt a formation raises over a column of the plain.
     *
     * @param anchor the formation
     * @param x      the column's x
     * @param z      the column's z
     * @return the blocks raised, zero off the formation
     */
    public static int raise(Anchor anchor, int x, int z) {
        int east = x - anchor.x();
        int south = z - anchor.z();
        if (Math.max(Math.abs(east), Math.abs(south)) > reach(anchor.kind())) {
            return 0;
        }
        return switch (anchor.kind()) {
            case WRINKLE_RIDGE -> ridge(anchor.seed(), east, south);
            case BASALT_COLUMNS -> columns(anchor.seed(), east, south);
            case LAVA_DOME -> dome(anchor.seed(), east, south);
            case FLOW_FRONT -> flow(anchor.seed(), east, south);
        };
    }

    /**
     * How many blocks of basalt the formations raise over a column of the plain: the most any of them raises there,
     * and none on a site's footprint.
     *
     * @param anchors the formations near
     * @param sites   the sites near
     * @param x       the column's x
     * @param z       the column's z
     * @return the blocks raised
     */
    public static int raiseAt(List<Anchor> anchors, List<Site> sites, int x, int z) {
        int most = 0;
        for (Anchor anchor : anchors) {
            most = Math.max(most, raise(anchor, x, z));
        }
        return most > 0 && onAFootprint(sites, x, z) ? 0 : most;
    }

    /**
     * Whether a column lies on a site's footprint: within the site's reach, and the margin past it, of its origin.
     *
     * @param sites the sites near
     * @param x     the column's x
     * @param z     the column's z
     * @return true on a footprint
     */
    public static boolean onAFootprint(List<Site> sites, int x, int z) {
        for (Site site : sites) {
            int reach = MariaSites.reach(site.kind(), site.seed()) + FOOTPRINT_MARGIN;
            if (Math.abs(x - site.originX()) <= reach && Math.abs(z - site.originZ()) <= reach) {
                return true;
            }
        }
        return false;
    }

    /**
     * The wrinkle ridge: a crest along its line, turned by its seed, winding to either side as the ridge noise traces
     * it, falling a block a step from its crest and tapering at each end.
     *
     * @param seed  the ridge's seed
     * @param east  the column's blocks east of the anchor
     * @param south the column's blocks south of the anchor
     * @return the blocks raised
     */
    private static int ridge(long seed, int east, int south) {
        double angle = unit(seed, 0) * FULL_TURN;
        double along = east * Math.cos(angle) + south * Math.sin(angle);
        double across = -east * Math.sin(angle) + south * Math.cos(angle);
        if (Math.abs(along) > RIDGE_HALF_LENGTH) {
            return 0;
        }
        double crest = RIDGE_WIND * easedNoise(seed, along / RIDGE_WAVELENGTH, Integer.MAX_VALUE);
        double taper = Math.min(1.0, (RIDGE_HALF_LENGTH - Math.abs(along)) / RIDGE_TAPER);
        double height = (RIDGE_HEIGHT - Math.abs(across - crest)) * taper;
        return Math.max(0, (int) Math.round(height));
    }

    /**
     * The column cluster: columns rolled round the anchor, each its own height; a block standing under two takes the
     * taller.
     *
     * @param seed  the cluster's seed
     * @param east  the column's blocks east of the anchor
     * @param south the column's blocks south of the anchor
     * @return the blocks raised
     */
    private static int columns(long seed, int east, int south) {
        int count = FEWEST_COLUMNS + (int) Math.floorMod(EldritchCityPlan.mix(seed, 0, 0), (long) COLUMN_SPREAD);
        int spread = SIDES * COLUMN_REACH + 1;
        int tallest = 0;
        for (int column = 0; column < count; column++) {
            int at = column * ROLLS_PER_COLUMN;
            int columnEast = (int) Math.floorMod(EldritchCityPlan.mix(seed, at, EAST_ROLL), (long) spread)
                    - COLUMN_REACH;
            int columnSouth = (int) Math.floorMod(EldritchCityPlan.mix(seed, at, SOUTH_ROLL), (long) spread)
                    - COLUMN_REACH;
            if (columnEast == east && columnSouth == south) {
                tallest = Math.max(tallest, SHORTEST_COLUMN
                        + (int) Math.floorMod(EldritchCityPlan.mix(seed, at, HEIGHT_ROLL), (long) COLUMN_HEIGHT_SPREAD));
            }
        }
        return tallest;
    }

    /**
     * The lava dome: a low rounded cap over its radius, its top half its radius over the plain.
     *
     * @param seed  the dome's seed
     * @param east  the column's blocks east of the anchor
     * @param south the column's blocks south of the anchor
     * @return the blocks raised
     */
    private static int dome(long seed, int east, int south) {
        int radius = LEAST_DOME_RADIUS + (int) Math.floorMod(EldritchCityPlan.mix(seed, 0, 0),
                (long) DOME_RADIUS_SPREAD);
        double reach = Math.hypot(east, south) / radius;
        if (reach > 1.0) {
            return 0;
        }
        return (int) Math.round(radius * DOME_RISE * Math.sqrt(1.0 - reach * reach));
    }

    /**
     * The flow front: a step up wherever the column lies inside the flow's lobed edge, and a second inside the upper
     * step's, the flow noise swelling and shrinking the edge round the anchor.
     *
     * @param seed  the flow's seed
     * @param east  the column's blocks east of the anchor
     * @param south the column's blocks south of the anchor
     * @return the blocks raised
     */
    private static int flow(long seed, int east, int south) {
        double distance = Math.hypot(east, south);
        double turn = (Math.atan2(south, east) + Math.PI) / FULL_TURN;
        double edge = FLOW_RADIUS * (1.0 + FLOW_LOBING * easedNoise(seed, turn * FLOW_LOBES, FLOW_LOBES));
        int steps = 0;
        if (distance <= edge) {
            steps++;
        }
        if (distance <= edge * UPPER_STEP_SHARE) {
            steps++;
        }
        return steps * FLOW_STEP;
    }

    /**
     * A roll in [0, 1) from a seed and an index.
     *
     * @param seed  the seed
     * @param index the index
     * @return the roll
     */
    private static double unit(long seed, int index) {
        return Math.floorMod(EldritchCityPlan.mix(seed ^ TRACES, index, 0), (long) PER_MILLE) / (double) PER_MILLE;
    }

    /**
     * A smooth noise in [-1, 1) along a line of steps, eased between a roll at each whole step; the steps wrap round
     * after their count, so a loop's last step eases back into its first.
     *
     * @param seed  the seed
     * @param at    how far along the line, in steps
     * @param steps how many steps before they wrap
     * @return the noise
     */
    private static double easedNoise(long seed, double at, int steps) {
        int step = (int) Math.floor(at);
        double share = at - step;
        double eased = share * share * (SMOOTH_A - SMOOTH_B * share);
        double from = unit(seed, Math.floorMod(step, steps)) * SIGNED_SPAN - 1.0;
        double to = unit(seed, Math.floorMod(step + 1, steps)) * SIGNED_SPAN - 1.0;
        return from + (to - from) * eased;
    }
}
