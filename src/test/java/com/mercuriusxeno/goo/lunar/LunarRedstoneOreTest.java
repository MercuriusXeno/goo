package com.mercuriusxeno.goo.lunar;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Every lunar biome lists goo:ore_lunar_redstone among its underground ores, so redstone ore veins the moon's stone
 * under each of them. Each biome JSON is read from the classpath.
 * decision redstone-ore-veins-the-lunar-rock
 */
class LunarRedstoneOreTest {

    private static final String BIOMES = "/data/goo/worldgen/biome/";
    private static final String LUNAR_REDSTONE = "goo:ore_lunar_redstone";
    /** The generation step vanilla places its underground ores in. */
    private static final int UNDERGROUND_ORES = 6;

    @ParameterizedTest
    @ValueSource(strings = {"lunar_eldritch_ground", "lunar_highlands", "lunar_maria", "lunar_shadowed_basins",
        "lunar_warrens"})
    void lunarBiomeListsLunarRedstoneAmongItsUndergroundOres(String biome) throws IOException {
        String path = BIOMES + biome + ".json";
        JsonArray steps = resourceJson(path).getAsJsonArray("features");
        List<String> ores = new ArrayList<>();
        for (JsonElement feature : steps.get(UNDERGROUND_ORES).getAsJsonArray()) {
            ores.add(feature.getAsString());
        }

        assertTrue(ores.contains(LUNAR_REDSTONE), path + " lists " + ores);
    }

    private static JsonObject resourceJson(String path) throws IOException {
        try (InputStream stream = LunarRedstoneOreTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, path + " is not on the classpath");
            return JsonParser.parseString(new String(stream.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }
}
