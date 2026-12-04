package com.mercuriusxeno.goo.lunar;

import java.util.Locale;

/**
 * The shadowed basins' frozen ice caverns, each varietal a shape of parts round its centre on the ground: a frozen lake,
 * a sheet of crater ice over a cavern whose ice walls hold astral crystal and native iron; an ice-sealed vault, an alien
 * vault entombed in crater ice with an alien cache inside; and an ice fissure, a long crack dropping into a narrow ice
 * canyon with ledges down its sides.
 * decision basin-ice-caverns-come-as-lake-vault-fissure-and-frozen-creature
 */
public final class IceCaverns {

    /** The lake's ice sheet reaches this far round its centre. */
    public static final double LAKE_SHEET_RADIUS = 7.5;
    /** The lake's cavern opens this far round its centre, heights counted {@link #LAKE_SQUASH} times over. */
    static final double LAKE_CAVERN_RADIUS = 6.5;
    /** The lake cavern's ice wall runs out to this. */
    static final double LAKE_WALL_RADIUS = 8.0;
    /** The cavern's heights count this many times over, so it spreads wider than it stands tall. */
    static final double LAKE_SQUASH = 1.5;
    /** The lake cavern's floor, its lowest ice. */
    public static final int LAKE_FLOOR = -5;
    /** A wall block whose spot rolls zero on this holds astral crystal. */
    static final int CRYSTAL_ROLL = 13;
    /** A wall block whose spot rolls zero on this holds native iron, rarer than the crystal. */
    static final int IRON_ROLL = 41;
    /** The rolls' spot weights on x, y and z. */
    private static final int ROLL_X = 3;
    private static final int ROLL_Y = 7;
    private static final int ROLL_Z = 5;

    /** The vault's walls stand this far round its centre, its room inside them. */
    public static final int VAULT_WALL = 3;
    /** The vault's floor course, under the ground's top. */
    public static final int VAULT_FLOOR = -2;
    /** The vault's roof course, over the ground's top. */
    public static final int VAULT_ROOF = 2;
    /** The crater ice entombing the vault reaches this far round its centre. */
    public static final int VAULT_ICE = 5;
    /** The ice runs this far under the vault's floor and over its roof. */
    public static final int VAULT_ICE_COVER = 2;

    /** The fissure's crack runs this far east and west of its centre, its end walls one further. */
    public static final int FISSURE_REACH = 9;
    /** The fissure's depth under its middle. */
    public static final int FISSURE_DEPTH = 10;
    /** The fissure keeps its full depth this far each way, then shallows two blocks a step. */
    static final int FISSURE_DEEP_RUN = 5;
    static final int FISSURE_SHALLOWING = 2;
    /** The shallowest the fissure runs, at its ends. */
    static final int FISSURE_SHALLOWEST = 2;
    /** The canyon's half width, three blocks across, narrowing to one past {@link #FISSURE_WIDE_RUN}. */
    public static final int FISSURE_HALF_WIDTH = 1;
    static final int FISSURE_WIDE_RUN = 7;
    /** The ledges run this far east and west of the fissure's centre. */
    public static final int LEDGE_RUN = 4;
    /** The ledges down the canyon's sides: each one's course and the side it stands out from, -1 north, 1 south. */
    public static final int[][] LEDGES = {{-3, -1}, {-6, 1}, {-9, -1}};

    private IceCaverns() {
    }

    /**
     * The ice caverns' varietals.
     */
    public enum Varietal {
        /** A crater ice sheet over a cavern with crystal and iron frozen in its walls. */
        FROZEN_LAKE,
        /** An alien vault entombed in crater ice with an alien cache inside. */
        SEALED_VAULT,
        /** A long crack dropping into a narrow ice canyon with ledges down its sides. */
        ICE_FISSURE;

        /**
         * The varietal's name as a sign reads it.
         *
         * @return the name, such as {@code frozen lake}
         */
        public String spoken() {
            return name().toLowerCase(Locale.ROOT).replace('_', ' ');
        }
    }

    /**
     * What an ice cavern lays at one spot.
     */
    public enum Part {
        /** Crater ice. */
        ICE,
        /** Open air. */
        AIR,
        /** Astral crystal, frozen in the ice. */
        CRYSTAL,
        /** Native iron, frozen in the ice. */
        IRON,
        /** Alien stone, the vault's walls and roof. */
        ALIEN_STONE,
        /** Alien tile, the vault's floor. */
        ALIEN_TILE,
        /** An upright alien pillar, the vault's corners. */
        ALIEN_PILLAR,
        /** The alien cache in the vault. */
        CACHE
    }

    /**
     * How far a varietal reaches round its centre: east and west, north and south, under and over the ground's top.
     *
     * @param across how far east and west
     * @param along  how far north and south
     * @param down   how far under the ground's top, as a negative course
     * @param up     how far over the ground's top
     */
    public record Extent(int across, int along, int down, int up) {
    }

    /**
     * How far a varietal reaches round its centre.
     *
     * @param varietal the varietal
     * @return its extent
     */
    public static Extent extent(Varietal varietal) {
        return switch (varietal) {
            case FROZEN_LAKE -> new Extent((int) LAKE_SHEET_RADIUS, (int) LAKE_SHEET_RADIUS, LAKE_FLOOR, 0);
            case SEALED_VAULT -> new Extent(VAULT_ICE, VAULT_ICE, VAULT_FLOOR - VAULT_ICE_COVER,
                    VAULT_ROOF + VAULT_ICE_COVER);
            case ICE_FISSURE -> new Extent(FISSURE_REACH + 1, FISSURE_HALF_WIDTH + 1, -FISSURE_DEPTH, 0);
        };
    }

    /**
     * How far a varietal reaches round its centre on the ground, the farther of east-west and north-south.
     *
     * @param varietal the varietal
     * @return the reach
     */
    public static int reach(Varietal varietal) {
        Extent extent = extent(varietal);
        return Math.max(extent.across(), extent.along());
    }

    /**
     * What a varietal lays at an offset from its centre on the ground.
     *
     * @param varietal the varietal
     * @param dx       the offset east
     * @param dy       the offset up from the ground's top
     * @param dz       the offset south
     * @return the part, or null where the cavern leaves the world be
     */
    public static Part partAt(Varietal varietal, int dx, int dy, int dz) {
        return switch (varietal) {
            case FROZEN_LAKE -> lakePart(dx, dy, dz);
            case SEALED_VAULT -> vaultPart(dx, dy, dz);
            case ICE_FISSURE -> fissurePart(dx, dy, dz);
        };
    }

    private static Part lakePart(int dx, int dy, int dz) {
        double across = Math.hypot(dx, dz);
        if (across > LAKE_SHEET_RADIUS || dy > 0) {
            return null;
        }
        return dy == 0 ? Part.ICE : underTheSheet(dx, dy, dz, across);
    }

    private static Part underTheSheet(int dx, int dy, int dz, double across) {
        double distance = Math.sqrt(across * across + dy * LAKE_SQUASH * dy * LAKE_SQUASH);
        if (distance <= LAKE_CAVERN_RADIUS) {
            return Part.AIR;
        }
        if (distance > LAKE_WALL_RADIUS || dy < LAKE_FLOOR) {
            return null;
        }
        return lakeWall(dx, dy, dz);
    }

    private static Part lakeWall(int dx, int dy, int dz) {
        int spot = dx * ROLL_X + dy * ROLL_Y + dz * ROLL_Z;
        if (Math.floorMod(spot, IRON_ROLL) == 0) {
            return Part.IRON;
        }
        return Math.floorMod(spot, CRYSTAL_ROLL) == 0 ? Part.CRYSTAL : Part.ICE;
    }

    private static Part vaultPart(int dx, int dy, int dz) {
        int across = Math.max(Math.abs(dx), Math.abs(dz));
        boolean corner = Math.abs(dx) == VAULT_ICE && Math.abs(dz) == VAULT_ICE;
        if (!inVaultIce(dy, across, corner)) {
            return null;
        }
        if (across > VAULT_WALL || dy < VAULT_FLOOR || dy > VAULT_ROOF) {
            return Part.ICE;
        }
        return vaultShell(dx, dy, dz, across);
    }

    private static boolean inVaultIce(int dy, int across, boolean corner) {
        boolean tall = dy >= VAULT_FLOOR - VAULT_ICE_COVER && dy <= VAULT_ROOF + VAULT_ICE_COVER;
        boolean topRim = dy == VAULT_ROOF + VAULT_ICE_COVER && across == VAULT_ICE;
        return tall && across <= VAULT_ICE && !corner && !topRim;
    }

    private static Part vaultShell(int dx, int dy, int dz, int across) {
        if (Math.abs(dx) == VAULT_WALL && Math.abs(dz) == VAULT_WALL) {
            return Part.ALIEN_PILLAR;
        }
        if (across == VAULT_WALL || dy == VAULT_ROOF) {
            return Part.ALIEN_STONE;
        }
        return dy == VAULT_FLOOR ? Part.ALIEN_TILE : vaultRoom(dx, dy, dz);
    }

    private static Part vaultRoom(int dx, int dy, int dz) {
        boolean centre = dx == 0 && dz == 0;
        return centre && dy == VAULT_FLOOR + 1 ? Part.CACHE : Part.AIR;
    }

    private static Part fissurePart(int dx, int dy, int dz) {
        int run = Math.abs(dx);
        int side = Math.abs(dz);
        boolean reached = run <= FISSURE_REACH + 1 && side <= canyonHalfWidth(run) + 1;
        if (!reached || dy > 0 || dy < -fissureDepth(run)) {
            return null;
        }
        return canyonPart(run, side, dy, dz);
    }

    private static Part canyonPart(int run, int side, int dy, int dz) {
        boolean open = run <= FISSURE_REACH && side <= canyonHalfWidth(run) && dy > -fissureDepth(run);
        if (!open) {
            return Part.ICE;
        }
        return isLedge(run, dy, dz) ? Part.ICE : Part.AIR;
    }

    private static int canyonHalfWidth(int run) {
        return run > FISSURE_WIDE_RUN ? 0 : FISSURE_HALF_WIDTH;
    }

    private static boolean isLedge(int run, int dy, int dz) {
        if (run > LEDGE_RUN) {
            return false;
        }
        for (int[] ledge : LEDGES) {
            if (ledge[0] == dy && ledge[1] * FISSURE_HALF_WIDTH == dz) {
                return true;
            }
        }
        return false;
    }

    /**
     * How deep the fissure runs at a distance from its middle: its full depth in the middle, shallowing toward its
     * ends.
     *
     * @param run the distance east or west of the middle
     * @return the depth, the course of its icy floor under the ground's top
     */
    public static int fissureDepth(int run) {
        int shallowing = Math.max(0, run - FISSURE_DEEP_RUN) * FISSURE_SHALLOWING;
        return Math.max(FISSURE_SHALLOWEST, FISSURE_DEPTH - shallowing);
    }
}
