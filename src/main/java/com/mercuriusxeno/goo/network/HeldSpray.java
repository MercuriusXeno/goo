package com.mercuriusxeno.goo.network;

import com.mercuriusxeno.goo.ability.Delivery;
import com.mercuriusxeno.goo.item.SprayerNozzle;
import com.mercuriusxeno.goo.item.SprayerSetting;
import com.mercuriusxeno.goo.throwing.ConeShape;

/**
 * What a held spray carries beside its ability: where it pays from, how much it throws a tick and the cone it
 * throws in, the glove's at the inventory, its residual's own rate and its residual's own round cone, the
 * sprayer's at its canister, its wheel's flow and its nozzle's shape.
 * decision sprayer-holds-a-canister-sideways-like-a-caulk-gun
 * decision spray-item-sprays-more-or-less-per-tick
 * decision spray-item-takes-different-nozzles-doing-different-things
 * decision mister-draws-mist-and-lays-one-layer-on-bare-spots
 *
 * decision flow-halves-a-sprayed-abilitys-interval-each-step
 *
 * @param paysFrom        where what the spray lays pays from
 * @param flowRate        the multiple of the residual's drips a tick the spray throws
 * @param nozzle          the nozzle, which shapes the cone, scales the drips and the reach, or mists
 * @param intervalDivisor what a sprayed coned stream's coded intervals are divided by, the beats of each tick
 */
public record HeldSpray(PaysFrom paysFrom, double flowRate, SprayerNozzle nozzle, int intervalDivisor) {

    /**
     * The glove's spray: the inventory pays, the residual throws its own drips a tick in its own cone, and a coned
     * stream keeps its coded intervals.
     */
    public static final HeldSpray GLOVE = new HeldSpray(PaysFrom.INVENTORY, 1.0, SprayerNozzle.SPRAY, 1);

    /**
     * The spray a sprayer's setting makes of an ability's delivery.
     *
     * @param setting  what the sprayer's wheel set on it
     * @param delivery the sprayed ability's delivery
     * @return the held spray, paying from the canister
     */
    public static HeldSpray ofSprayer(SprayerSetting setting, Delivery delivery) {
        // flow-halves-a-sprayed-abilitys-interval-each-step: a residual's flow scales its drips, a coned stream's
        // its beats
        int divisor = delivery.throwsDrips() ? 1 : setting.flow().intervalDivisor();
        return new HeldSpray(PaysFrom.SPRAYER_CANISTER, setting.flow().rate(), setting.nozzle(), divisor);
    }

    /**
     * The delivery a sprayed coned stream reaches by through this spray: its range and living reach times the
     * nozzle's reach multiple, the multiple the nozzle carries a residual's drips by; a residual's drips carry by
     * their exit speed instead, so its delivery stands.
     * decision nozzles-scale-a-sprayed-abilitys-cone-and-reach
     *
     * @param delivery the ability's delivery
     * @return the delivery as the spray carries it
     */
    public Delivery reaching(Delivery delivery) {
        return delivery.throwsDrips() ? delivery : delivery.reachingFarther(nozzle.reachScale());
    }

    /**
     * The cone this spray throws through: the nozzle's shape of the ability's own cone, the round cone for the
     * glove's, which a sprayed coned stream strikes through as a residual's drips are thrown in it.
     * decision nozzles-scale-a-sprayed-abilitys-cone-and-reach
     *
     * @param delivery the sprayed ability's delivery
     * @return the cone's widths across and up and down
     */
    public ConeShape shapeOf(Delivery delivery) {
        return nozzle.shape(delivery.coneDegrees());
    }

    /**
     * @return the multiple of the residual's drips a tick the spray throws: the flow's times the nozzle's
     */
    public double dripRate() {
        return flowRate * nozzle.dripScale();
    }

    /**
     * @return the multiple of the residual's exit speed the spray throws at
     */
    public double reachScale() {
        return nozzle.reachScale();
    }

    /**
     * @return whether the spray mists, laying a layer on each bare spot its cone covers, in place of drips
     */
    public boolean mists() {
        return nozzle.mists();
    }
}
