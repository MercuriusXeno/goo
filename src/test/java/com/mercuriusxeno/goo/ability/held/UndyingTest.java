package com.mercuriusxeno.goo.ability.held;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Undying's cap on a hit: the player takes as much of it as leaves half a heart of health and absorption standing.
 * decision undying-spends-dire-to-survive-a-killing-blow
 */
class UndyingTest {

    private static final float DELTA = 1e-6f;
    private static final float FULL_HEALTH = 20f;
    private static final float LETHAL_HIT = 1000f;

    @Test
    void lethalHitLeavesHalfAHeart() {
        assertEquals(FULL_HEALTH - Undying.HALF_HEART,
                Undying.survivableDamage(FULL_HEALTH, 0f, LETHAL_HIT), DELTA);
    }

    @Test
    void lethalHitSpendsAbsorptionToo() {
        assertEquals(FULL_HEALTH + 4f - Undying.HALF_HEART,
                Undying.survivableDamage(FULL_HEALTH, 4f, LETHAL_HIT), DELTA);
    }

    @Test
    void survivableHitLandsWhole() {
        assertEquals(3f, Undying.survivableDamage(FULL_HEALTH, 0f, 3f), DELTA);
    }

    @Test
    void hitOnHalfAHeartTakesNothing() {
        assertEquals(0f, Undying.survivableDamage(Undying.HALF_HEART, 0f, 5f), DELTA);
    }
}
