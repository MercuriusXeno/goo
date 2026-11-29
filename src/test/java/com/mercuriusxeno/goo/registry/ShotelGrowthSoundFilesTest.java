package com.mercuriusxeno.goo.registry;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Blade's growing sound plays the eight vanilla files sampler pick D played, each event listing its one file, and
 * GooSounds registers every event.
 * decision blade-shotel-grows-to-a-creak-and-knock
 */
class ShotelGrowthSoundFilesTest {

    private static final String SOUNDS_JSON = "/assets/goo/sounds.json";
    private static final int TAKES = 4;

    @Test
    void eachSwayPlaysItsCreakingSway() throws IOException {
        for (int take = 0; take < TAKES; take++) {
            assertOneFile(GooSoundIds.SHOTEL_GROWS_SWAYS.get(take), "minecraft:mob/creaking/creaking_sway" + (take + 1));
        }
    }

    @Test
    void eachKnockPlaysItsBoneBlockStep() throws IOException {
        for (int take = 0; take < TAKES; take++) {
            assertOneFile(GooSoundIds.SHOTEL_GROWS_KNOCKS.get(take), "minecraft:block/bone_block/step" + (take + 1));
        }
    }

    @Test
    void gooSoundsRegistersEveryTake() {
        for (int take = 0; take < TAKES; take++) {
            assertEquals(GooSoundIds.SHOTEL_GROWS_SWAYS.get(take), GooSounds.SHOTEL_GROWS_SWAYS.get(take).getId());
            assertEquals(GooSoundIds.SHOTEL_GROWS_KNOCKS.get(take), GooSounds.SHOTEL_GROWS_KNOCKS.get(take).getId());
        }
    }

    private static void assertOneFile(Identifier id, String file) throws IOException {
        try (InputStream in = ShotelGrowthSoundFilesTest.class.getResourceAsStream(SOUNDS_JSON)) {
            assertNotNull(in, SOUNDS_JSON + " is not on the classpath");
            JsonObject sounds = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
                    .getAsJsonObject();
            assertTrue(sounds.has(id.getPath()), "sounds.json names no " + id.getPath());
            JsonArray files = sounds.getAsJsonObject(id.getPath()).getAsJsonArray("sounds");
            assertEquals(1, files.size(), id + " should list one file");
            assertEquals(file, files.get(0).getAsJsonObject().get("name").getAsString());
        }
    }
}
