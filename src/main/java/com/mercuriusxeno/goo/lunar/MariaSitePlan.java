package com.mercuriusxeno.goo.lunar;

import java.util.ArrayList;
import java.util.List;

/**
 * Where maria's sites stand: the ground is cut into square cells 40 blocks a side, and every cell whose site falls on
 * maria stands one site, its origin the cell's centre nudged up to 5 blocks each way by the world's seed, so
 * neighbouring sites stand 30 to 50 blocks apart. Each site's kind is drawn from {@link MariaSite}'s weighted set. A
 * test reads the plan without the game's registries.
 * decision maria-hold-skylights-impact-sites-ruins-and-basalt-formations
 */
public final class MariaSitePlan {

    /** A cell's side in blocks, the distance between neighbouring sites before their nudges. */
    public static final int CELL = 40;
    /** The farthest a site is nudged from its cell's centre on each axis. */
    static final int NUDGE = 5;
    /**
     * The farthest any site's blocks reach from its origin across: under half the least gap between two sites, so no two
     * sites' blocks meet.
     */
    public static final int SITE_REACH = (CELL - NUDGE - NUDGE) / 2 - 1;
    /** Keeps the nudges', kinds' and tube axes' rolls apart. */
    private static final long NUDGE_X = 0x7137449123EF65CDL;
    private static final long NUDGE_Z = 0x428A2F98D728AE22L;
    private static final long SITES = 0xB5C0FBCFEC4D3B2FL;
    private static final long AXES = 0xE9B5DBA58189DBBCL;
    private static final int NUDGES = NUDGE + NUDGE + 1;
    private static final int HALVES = 2;

    private MariaSitePlan() {
    }

    /**
     * Answers whether a column lies on maria.
     */
    @FunctionalInterface
    public interface MariaGround {
        /**
         * @param x the column's x
         * @param z the column's z
         * @return true on maria
         */
        boolean holds(int x, int z);
    }

    /**
     * One site of maria.
     *
     * @param kind    the site it builds
     * @param originX its origin's x
     * @param originZ its origin's z
     * @param alongX  whether its tube runs along x; along z otherwise
     * @param seed    its seed, which shapes and dresses it
     */
    public record Site(MariaSite kind, int originX, int originZ, boolean alongX, long seed) {
        /**
         * Whether the site's origin lies in an area of the world.
         *
         * @param minX the area's west edge
         * @param minZ the area's north edge
         * @param maxX the area's east edge
         * @param maxZ the area's south edge
         * @return true inside the area, its edges included
         */
        boolean standsIn(int minX, int minZ, int maxX, int maxZ) {
            boolean acrossX = originX >= minX && originX <= maxX;
            return acrossX && originZ >= minZ && originZ <= maxZ;
        }
    }

    /**
     * Every site whose origin lies in an area of the world, on maria.
     *
     * @param seed   the world's seed
     * @param minX   the area's west edge
     * @param minZ   the area's north edge
     * @param maxX   the area's east edge
     * @param maxZ   the area's south edge
     * @param ground answers which columns lie on maria
     * @return the sites, west to east and north to south
     */
    public static List<Site> sitesIn(long seed, int minX, int minZ, int maxX, int maxZ, MariaGround ground) {
        List<Site> sites = new ArrayList<>();
        for (int cellX = Math.floorDiv(minX, CELL) - 1; cellX <= Math.floorDiv(maxX, CELL) + 1; cellX++) {
            for (int cellZ = Math.floorDiv(minZ, CELL) - 1; cellZ <= Math.floorDiv(maxZ, CELL) + 1; cellZ++) {
                Site site = siteIn(seed, cellX, cellZ);
                if (site.standsIn(minX, minZ, maxX, maxZ) && ground.holds(site.originX(), site.originZ())) {
                    sites.add(site);
                }
            }
        }
        return sites;
    }

    /**
     * The site a cell would stand were its origin on maria: its origin the cell's centre nudged by the seed, its kind
     * drawn from the weighted set and its tube's axis from its roll.
     *
     * @param seed  the world's seed
     * @param cellX the cell's x
     * @param cellZ the cell's z
     * @return the site
     */
    static Site siteIn(long seed, int cellX, int cellZ) {
        int originX = cellX * CELL + CELL / HALVES + nudge(seed ^ NUDGE_X, cellX, cellZ);
        int originZ = cellZ * CELL + CELL / HALVES + nudge(seed ^ NUDGE_Z, cellX, cellZ);
        long roll = EldritchCityPlan.mix(seed ^ SITES, cellX, cellZ);
        boolean alongX = (EldritchCityPlan.mix(seed ^ AXES, cellX, cellZ) & 1L) == 0L;
        return new Site(MariaSite.draw(roll), originX, originZ, alongX, roll);
    }

    private static int nudge(long axisSeed, int cellX, int cellZ) {
        return (int) Math.floorMod(EldritchCityPlan.mix(axisSeed, cellX, cellZ), (long) NUDGES) - NUDGE;
    }
}
