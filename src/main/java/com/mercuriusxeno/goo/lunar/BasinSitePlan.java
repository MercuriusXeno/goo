package com.mercuriusxeno.goo.lunar;

import java.util.ArrayList;
import java.util.List;

/**
 * Where the shadowed basins' sites stand: one in each 40 block cell of a grid over the world, shifted up to 4 blocks
 * each way from the cell's centre by the world's seed, so every site stands 32 to 49 blocks from its nearest
 * neighbour, and kept only where the basins lie. Each site holds an ice cavern, its varietal rolled from the seed.
 * decision shadowed-basins-hold-void-ruins-ice-caverns-crashed-craft-and-nests
 * decision basin-ice-caverns-come-as-lake-vault-fissure-and-frozen-creature
 */
public final class BasinSitePlan {

    /** The grid's cell, one site to each. */
    static final int CELL = 40;
    /** The farthest a site shifts from its cell's centre on x and on z. */
    static final int SHIFT = 4;
    private static final int SHIFTS = SHIFT * 2 + 1;
    private static final int HALVES = 2;
    private static final long SHIFT_X = 0x6C62272E07BB0142L;
    private static final long SHIFT_Z = 0x2545F4914F6CDD1DL;
    private static final long VARIETAL = 0x5851F42D4C957F2DL;

    private BasinSitePlan() {
    }

    /**
     * Answers whether a column lies in the shadowed basins.
     */
    @FunctionalInterface
    public interface BasinGround {
        /**
         * @param x the column's x
         * @param z the column's z
         * @return true in the basins
         */
        boolean holds(int x, int z);
    }

    /**
     * One site: the ice cavern it holds and its centre column.
     *
     * @param cavern the ice cavern's varietal
     * @param x      the centre's x
     * @param z      the centre's z
     */
    public record Site(IceCaverns.Varietal cavern, int x, int z) {
    }

    /**
     * Answers every site whose centre falls inside an area and in the basins.
     *
     * @param seed   the world's seed
     * @param minX   the area's west edge
     * @param minZ   the area's north edge
     * @param maxX   the area's east edge
     * @param maxZ   the area's south edge
     * @param ground which columns lie in the basins
     * @return the sites, west to east and north to south by cell
     */
    public static List<Site> sitesIn(long seed, int minX, int minZ, int maxX, int maxZ, BasinGround ground) {
        List<Site> sites = new ArrayList<>();
        for (int cellX = Math.floorDiv(minX, CELL) - 1; cellX <= Math.floorDiv(maxX, CELL) + 1; cellX++) {
            for (int cellZ = Math.floorDiv(minZ, CELL) - 1; cellZ <= Math.floorDiv(maxZ, CELL) + 1; cellZ++) {
                Site site = siteOf(seed, cellX, cellZ);
                if (inside(site, minX, minZ, maxX, maxZ) && ground.holds(site.x(), site.z())) {
                    sites.add(site);
                }
            }
        }
        return sites;
    }

    private static boolean inside(Site site, int minX, int minZ, int maxX, int maxZ) {
        boolean acrossX = site.x() >= minX && site.x() <= maxX;
        return acrossX && site.z() >= minZ && site.z() <= maxZ;
    }

    private static Site siteOf(long seed, int cellX, int cellZ) {
        int x = cellX * CELL + CELL / HALVES + shift(seed, cellX, cellZ, SHIFT_X);
        int z = cellZ * CELL + CELL / HALVES + shift(seed, cellX, cellZ, SHIFT_Z);
        IceCaverns.Varietal[] varietals = IceCaverns.Varietal.values();
        long roll = EldritchCityPlan.mix(seed ^ VARIETAL, cellX, cellZ);
        return new Site(varietals[(int) Math.floorMod(roll, (long) varietals.length)], x, z);
    }

    private static int shift(long seed, int cellX, int cellZ, long axis) {
        return (int) Math.floorMod(EldritchCityPlan.mix(seed ^ axis, cellX, cellZ), (long) SHIFTS) - SHIFT;
    }
}
