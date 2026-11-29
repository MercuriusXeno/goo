package com.mercuriusxeno.goo.ability.dire;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Doom's bonus grows with the ticks a mob has carried doom, at the rate and up to the cap the shipped
 * dire_doom.json names, and a mob doomed no time takes none.
 * decision doom-makes-the-next-hit-deal-bonus-by-time-doomed
 * decision dire-costs-and-values-are-spitballed-then-adjusted
 */
class DoomBonusTest {

    private static final String DIRE_DOOM = "/data/goo/goo_abilities/dire_doom.json";
    private static final float DELTA = 1e-6f;
    private static float perSecond;
    private static float cap;

    @BeforeAll
    static void readTheShippedRateAndCap() throws IOException {
        try (InputStream in = DoomBonusTest.class.getResourceAsStream(DIRE_DOOM)) {
            assertNotNull(in, DIRE_DOOM + " is not on the classpath");
            JsonObject doom = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
                    .getAsJsonObject().getAsJsonArray("behaviors").get(0).getAsJsonObject()
                    .getAsJsonArray("steps").get(0).getAsJsonObject();
            perSecond = doom.get("per_second").getAsFloat();
            cap = doom.get("cap").getAsFloat();
        }
    }

    @Test
    void mobDoomedNoTimeTakesNoBonus() {
        assertEquals(0f, DoomBonus.of(0L, perSecond, cap), DELTA);
    }

    @Test
    void mobDoomedLongerTakesMore() {
        float shorter = DoomBonus.of(40L, perSecond, cap);
        float longer = DoomBonus.of(200L, perSecond, cap);
        assertTrue(shorter > 0f, () -> "two seconds doomed gives no bonus: " + shorter);
        assertTrue(longer > shorter, () -> "ten seconds " + longer + " is not above two " + shorter);
    }

    @Test
    void bonusStopsAtTheCap() {
        assertEquals(cap, DoomBonus.of(1_000_000L, perSecond, cap), DELTA);
    }
}
