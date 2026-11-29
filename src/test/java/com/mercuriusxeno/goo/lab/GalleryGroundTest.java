package com.mercuriusxeno.goo.lab;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Every lunar gallery entry's floor block is the block lunar's surface rule lays on its ground: the rule walked for the
 * ground's biome at its floor's height, on a floor, under no ceiling, with every noise reading below its threshold, so
 * the rule's plain block for that biome answers.
 * decision lab-builds-a-lunar-gallery-of-every-structure-varietal
 */
class GalleryGroundTest {

    private static final String NOISE_SETTINGS = "/data/goo/worldgen/noise_settings/lunar.json";
    private static final String TYPE = "type";

    @Test
    void everyEntryIsFlooredWithTheBlockTheSurfaceRuleLaysOnItsGround() throws IOException {
        JsonObject rule = surfaceRule();
        for (GalleryEntry entry : LunarGallery.entries()) {
            GalleryGround ground = entry.ground();
            assertEquals(new SurfaceRuleWalk(ground).lay(rule), ground.floor(),
                    () -> entry.sign() + " on " + ground.biome());
        }
    }

    private static JsonObject surfaceRule() throws IOException {
        try (InputStream stream = GalleryGroundTest.class.getResourceAsStream(NOISE_SETTINGS)) {
            assertNotNull(stream, NOISE_SETTINGS + " is not on the classpath");
            return JsonParser.parseString(new String(stream.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject()
                    .getAsJsonObject("material_rule");
        }
    }

    /**
     * One walk of the surface rule for a ground: answers the first block the rule lays there, in command syntax.
     *
     * @param ground the ground walked
     */
    private record SurfaceRuleWalk(GalleryGround ground) {

        String lay(JsonObject rule) {
            return switch (rule.get(TYPE).getAsString()) {
                case "minecraft:sequence" -> first(rule.getAsJsonArray("sequence"));
                case "minecraft:condition" -> holds(rule.getAsJsonObject("if_true"))
                        ? lay(rule.getAsJsonObject("then_run")) : null;
                case "minecraft:block" -> state(rule.get("result_state"));
                default -> throw new IllegalArgumentException("Unread rule " + rule.get(TYPE));
            };
        }

        private String first(JsonArray sequence) {
            for (JsonElement child : sequence) {
                String laid = lay(child.getAsJsonObject());
                if (laid != null) {
                    return laid;
                }
            }
            return null;
        }

        private boolean holds(JsonObject condition) {
            return switch (condition.get(TYPE).getAsString()) {
                case "minecraft:not" -> !holds(condition.getAsJsonObject("invert"));
                case "minecraft:y_above" -> ground.floorY() >= condition.getAsJsonObject("anchor").get("absolute")
                        .getAsInt();
                case "minecraft:biome" -> condition.getAsJsonArray("biome_is").asList().stream()
                        .anyMatch(biome -> biome.getAsString().equals(ground.biome()));
                case "minecraft:above_preliminary_surface" -> ground.surface();
                case "minecraft:stone_depth" -> "floor".equals(condition.get("surface_type").getAsString());
                case "minecraft:noise_threshold", "goo:crater_rays", "goo:crater_band", "goo:sea_cavern" -> false;
                default -> throw new IllegalArgumentException("Unread condition " + condition.get(TYPE));
            };
        }

        private static String state(JsonElement state) {
            if (state.isJsonPrimitive()) {
                return state.getAsString();
            }
            JsonObject block = state.getAsJsonObject();
            if (!block.has("properties")) {
                return block.get("id").getAsString();
            }
            Map<String, String> properties = new TreeMap<>();
            block.getAsJsonObject("properties").entrySet()
                    .forEach(property -> properties.put(property.getKey(), property.getValue().getAsString()));
            return block.get("id").getAsString() + properties.entrySet().stream()
                    .map(property -> property.getKey() + "=" + property.getValue())
                    .collect(Collectors.joining(",", "[", "]"));
        }
    }
}
