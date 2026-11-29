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
 * Blade's growing sound plays the two vanilla files the operator heard as pick F, each event listing its one file,
 * and GooSounds registers both events.
 * decision blade-shotel-grows-to-a-swept-bone-over-a-creak
 */
class ShotelGrowthSoundFilesTest {

    private static final String SOUNDS_JSON = "/assets/goo/sounds.json";

    @Test
    void theBoneLayerPlaysTheBoneBlocksFirstStep() throws IOException {
        assertOneFile(GooSoundIds.SHOTEL_GROWS_BONE, "minecraft:block/bone_block/step1");
    }

    @Test
    void theCreakLayerPlaysTheCreakingsSecondUnfreeze() throws IOException {
        assertOneFile(GooSoundIds.SHOTEL_GROWS_CREAK, "minecraft:mob/creaking/creaking_unfreeze2");
    }

    @Test
    void gooSoundsRegistersBothLayers() {
        assertEquals(GooSoundIds.SHOTEL_GROWS_BONE, GooSounds.SHOTEL_GROWS_BONE.getId());
        assertEquals(GooSoundIds.SHOTEL_GROWS_CREAK, GooSounds.SHOTEL_GROWS_CREAK.getId());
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
