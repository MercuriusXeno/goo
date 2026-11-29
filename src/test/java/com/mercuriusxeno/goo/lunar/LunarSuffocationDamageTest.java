package com.mercuriusxeno.goo.lunar;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * goo:lunar_suffocation's death message: the shipped damage type names goo.lunar_suffocation, and en_us reads it
 * "suffocated in the void", with the attacker named when something hit the player. Reads the shipped data through
 * the classpath.
 * decision diagnose-and-correct-the-drowning-sound-on-moon-suffocation
 */
class LunarSuffocationDamageTest {
    private static final String DAMAGE_TYPE = "/data/goo/damage_type/lunar_suffocation.json";
    private static final String LANG = "/assets/goo/lang/en_us.json";
    private static final String MESSAGE_ID = "goo.lunar_suffocation";
    private static final String DEATH_KEY = "death.attack." + MESSAGE_ID;

    @Test
    void deathMessageReadsSuffocatedInTheVoid() throws IOException {
        assertEquals(MESSAGE_ID, read(DAMAGE_TYPE).getAsJsonObject().get("message_id").getAsString());
        JsonObject lang = read(LANG).getAsJsonObject();
        assertNotNull(lang.get(DEATH_KEY), DEATH_KEY + " should stand in en_us");
        assertEquals("%1$s suffocated in the void", lang.get(DEATH_KEY).getAsString());
        assertNotNull(lang.get(DEATH_KEY + ".player"), DEATH_KEY + ".player should stand in en_us");
        assertEquals("%1$s suffocated in the void while fighting %2$s",
                lang.get(DEATH_KEY + ".player").getAsString());
    }

    private static JsonElement read(String path) throws IOException {
        try (InputStream stream = LunarSuffocationDamageTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, path + " should ship");
            return JsonParser.parseString(new String(stream.readAllBytes(), StandardCharsets.UTF_8));
        }
    }
}
