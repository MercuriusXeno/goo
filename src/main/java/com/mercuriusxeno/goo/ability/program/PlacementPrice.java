package com.mercuriusxeno.goo.ability.program;

import com.mercuriusxeno.goo.ability.AbilityPrice;
import com.mercuriusxeno.goo.data.GooFraction;

/**
 * What a held stream pays as each thing it does happens, for a stream whose
 * delivery drains on placement rather than by the ticks it is held: a share
 * of the ability's cost for each thing it lays, or a step's own price for a
 * unit the cost does not price, such as a hit on a mob. Any other stream has
 * paid by the tick already, so what it does is free.
 * goop-drains-per-cubic-meter-of-slime-placed
 * decay-pays-per-block-degraded-and-bite
 */
public interface PlacementPrice {

    /** The parts of a point a points price reads its points in, a power of two so a float's points read exactly. */
    long POINT_PARTS = 1L << 20;

    /** The price of a stream paying by the tick: everything it does happens unpaid. */
    PlacementPrice FREE = new PlacementPrice() {
        @Override
        public boolean pay(int placementsPerCost) {
            return true;
        }

        @Override
        public GooFraction placementShare(int placementsPerCost) {
            return GooFraction.ZERO;
        }

        @Override
        public boolean affords(GooFraction unitPrice) {
            return true;
        }

        @Override
        public boolean pay(GooFraction unitPrice) {
            return true;
        }
    };

    /**
     * Charges one placement's share of the ability's cost, where the player covers it.
     *
     * @param placementsPerCost the placements one whole cost buys, so one placement costs the cost over this
     * @return true where the placement was paid for and may land
     */
    boolean pay(int placementsPerCost);

    /**
     * One placement's share of the ability's cost, as the exact mB it charges, so a step whose unit may or may not
     * happen asks whether the player covers it before acting and pays it once the unit happened.
     * growth-pays-per-plant-stage-grown
     *
     * @param placementsPerCost the placements one whole cost buys
     * @return the exact mB one placement costs, nothing for a stream paying by the tick
     */
    GooFraction placementShare(int placementsPerCost);

    /**
     * A step's own price field for one unit, as the exact mB this price charges for it: its numbers as they
     * stand, its items and $prefabs read in the ability's goo type where this price prices one, nothing for
     * them where it prices none.
     * decision ability-cost-builds-as-a-one-type-by-type-value
     *
     * @param unitPrice the step's price field
     * @return the exact mB one unit costs
     */
    default GooFraction priced(Expr unitPrice) {
        return unitPrice.variables().isEmpty() ? AbilityPrice.exactUnitPrice(unitPrice) : GooFraction.ZERO;
    }

    /**
     * Whether the player covers a step's own price for one unit, charging nothing.
     *
     * @param unitPrice the exact mB of the step's price field
     * @return true where the unit may happen
     */
    boolean affords(GooFraction unitPrice);

    /**
     * Charges a step's own price for one unit that happened, where the player covers it.
     *
     * @param unitPrice the exact mB of the step's price field
     * @return true where the unit was paid for
     */
    boolean pay(GooFraction unitPrice);

    /**
     * The most points, up to an amount, whose price the player covers: the whole amount where it does, else the
     * most whole points short of it, so a player holding one point's price buys one point.
     * heal-pays-per-health-restored-and-gauge-drained
     *
     * @param perPoint the exact mB one point costs
     * @param points   the points a step would make
     * @return the points the player covers, zero for none
     */
    default float affordablePoints(GooFraction perPoint, float points) {
        if (points <= 0 || affords(pointsPriced(perPoint, points))) {
            return Math.max(0, points);
        }
        for (int whole = (int) Math.ceil(points) - 1; whole > 0; whole--) {
            if (affords(pointsPriced(perPoint, whole))) {
                return whole;
            }
        }
        return 0;
    }

    /**
     * The exact price of a number of points, the price of one point times the points, the points read in
     * {@link #POINT_PARTS} parts so the price stays an exact fraction.
     * petrify-pays-per-block-calcified-and-gauge-point
     * heal-pays-per-health-restored-and-gauge-drained
     *
     * @param perPoint the exact mB one point costs
     * @param points   the points
     * @return the exact mB they cost
     */
    static GooFraction pointsPriced(GooFraction perPoint, float points) {
        return perPoint.times(GooFraction.of(Math.round((double) points * POINT_PARTS), POINT_PARTS));
    }
}
