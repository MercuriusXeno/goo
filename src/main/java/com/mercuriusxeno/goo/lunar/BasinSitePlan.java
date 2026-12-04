package com.mercuriusxeno.goo.lunar;

import net.minecraft.core.Direction;
import java.util.ArrayList;
import java.util.List;

/**
 * Where the shadowed basins' sites stand: one in each 40 block cell of a grid over the world, shifted up to 4 blocks
 * each way from the cell's centre by the world's seed, so every site stands 32 to 49 blocks from its nearest
 * neighbour, and kept only where the basins lie. Each site holds one of the basins' features: its family rolled from
 * the seed at even odds, an ice cavern, a crashed craft or an eldritch nest, then its varietal by the varietals' weights, and the way it
 * faces.
 * decision shadowed-basins-hold-void-ruins-ice-caverns-crashed-craft-and-nests
 * decision basin-ice-caverns-come-as-lake-vault-fissure-and-frozen-creature
 * decision basin-craft-come-as-nose-down-skid-broken-and-pod
 * decision eldritch-nests-come-as-burrow-building-hive-and-pit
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
    private static final long FAMILY = 0x14057B7EF767814FL;
    private static final long HEADING = 0x7FB5D329728EA185L;
    /** Each family of the basins' features, its varietals. */
    private static final List<List<Feature>> FAMILIES = List.of(
            List.<Feature>of(IceCaverns.Varietal.values()),
            List.<Feature>of(CrashedCraft.Varietal.values()),
            List.<Feature>of(BasinNests.Varietal.values()));
    private static final Direction[] HEADINGS = {Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH};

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
     * One varietal of a feature the basins' sites hold.
     */
    public sealed interface Feature permits IceCaverns.Varietal, CrashedCraft.Varietal, BasinNests.Varietal {
        /**
         * The varietal's weight among its family's.
         *
         * @return the weight
         */
        int weight();

        /**
         * The varietal's name as a sign reads it.
         *
         * @return the name, such as {@code escape pod}
         */
        String spoken();
    }

    /**
     * One site: the feature it holds, its centre column and the way its front faces.
     *
     * @param feature the feature's varietal
     * @param x       the centre's x
     * @param z       the centre's z
     * @param heading the way its front faces
     */
    public record Site(Feature feature, int x, int z, Direction heading) {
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
        List<Feature> family = FAMILIES.get(roll(seed ^ FAMILY, cellX, cellZ, FAMILIES.size()));
        Feature feature = weighed(family, roll(seed ^ VARIETAL, cellX, cellZ, totalWeight(family)));
        return new Site(feature, x, z, HEADINGS[roll(seed ^ HEADING, cellX, cellZ, HEADINGS.length)]);
    }

    /**
     * The varietal a roll under a family's total weight lands on, each varietal taking its weight's share.
     *
     * @param family the family's varietals
     * @param roll   the roll, at least zero and under the family's total weight
     * @return the varietal
     */
    static Feature weighed(List<Feature> family, int roll) {
        int left = roll;
        for (Feature feature : family) {
            if (left < feature.weight()) {
                return feature;
            }
            left -= feature.weight();
        }
        return family.getLast();
    }

    private static int totalWeight(List<Feature> family) {
        return family.stream().mapToInt(Feature::weight).sum();
    }

    private static int roll(long salted, int cellX, int cellZ, int bound) {
        return (int) Math.floorMod(EldritchCityPlan.mix(salted, cellX, cellZ), (long) bound);
    }

    private static int shift(long seed, int cellX, int cellZ, long axis) {
        return roll(seed ^ axis, cellX, cellZ, SHIFTS) - SHIFT;
    }
}
