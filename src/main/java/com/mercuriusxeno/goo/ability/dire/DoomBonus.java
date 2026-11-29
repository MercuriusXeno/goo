package com.mercuriusxeno.goo.ability.dire;

/**
 * The bonus damage a doomed mob's next hit deals: the seconds it carried doom times the rate, up to the cap, both
 * read from the ability that laid the mark.
 * decision doom-makes-the-next-hit-deal-bonus-by-time-doomed
 */
public final class DoomBonus {

    private static final float TICKS_PER_SECOND = 20f;

    private DoomBonus() {
    }

    /**
     * The bonus for a time doomed.
     *
     * @param ticksDoomed the ticks the mob carried doom
     * @param perSecond   the bonus each second doomed adds
     * @param cap         the most bonus doom can grow to
     * @return the bonus damage, zero for a mob doomed no time
     */
    public static float of(long ticksDoomed, float perSecond, float cap) {
        return Math.min(cap, Math.max(0L, ticksDoomed) / TICKS_PER_SECOND * perSecond);
    }
}
