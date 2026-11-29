package com.mercuriusxeno.goo.block.alienstructure;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Every earthen state of the alien stone, glyph, tile and pillar and of the monolith marker resolves: a blockstate
 * variant and an item model case name a block model that ships, and every texture that model names ships too; read
 * from the shipped assets on the classpath.
 * decision polished-glass-is-renamed-earthen
 */
class EarthenLooksResolveTest {

    private static final String ASSETS = "/assets/goo/";
    private static final String GOO = "goo:";

    static Stream<Arguments> earthenStates() {
        return Stream.of(
                Arguments.of("alien_stone", Map.of("material", "earthen")),
                Arguments.of("alien_glyph", Map.of("material", "earthen")),
                Arguments.of("alien_tile", Map.of("material", "earthen")),
                Arguments.of("alien_pillar", Map.of("material", "earthen", "style", "fluted")),
                Arguments.of("alien_pillar", Map.of("material", "earthen", "style", "banded")),
                Arguments.of("alien_pillar", Map.of("material", "earthen", "style", "runed")),
                Arguments.of("monolith_marker", Map.of("look", "earthen")));
    }

    private static JsonObject asset(String path) throws IOException {
        try (InputStream stream = EarthenLooksResolveTest.class.getResourceAsStream(ASSETS + path)) {
            assertNotNull(stream, ASSETS + path + " is not on the classpath");
            return JsonParser.parseString(new String(stream.readAllBytes(), StandardCharsets.UTF_8))
                    .getAsJsonObject();
        }
    }

    private static boolean ships(String path) {
        return EarthenLooksResolveTest.class.getResource(ASSETS + path) != null;
    }

    @ParameterizedTest
    @MethodSource("earthenStates")
    void theBlockstateNamesAShippedModelForTheState(String block, Map<String, String> state) throws IOException {
        List<String> models = new ArrayList<>();
        for (Map.Entry<String, JsonElement> variant : asset("blockstates/" + block + ".json")
                .getAsJsonObject("variants").entrySet()) {
            if (stateOf(variant.getKey()).entrySet().containsAll(state.entrySet())) {
                JsonElement body = variant.getValue();
                (body.isJsonArray() ? body.getAsJsonArray().asList() : List.of(body))
                        .forEach(model -> models.add(model.getAsJsonObject().get("model").getAsString()));
            }
        }
        assertFalse(models.isEmpty(), block + "'s blockstate holds no variant for " + state);
        for (String model : models) {
            assertModelResolves(block, state, model);
        }
    }

    @ParameterizedTest
    @MethodSource("earthenStates")
    void theItemDefinitionNamesAShippedModelForTheState(String block, Map<String, String> state) throws IOException {
        List<String> models = new ArrayList<>();
        collectCases(asset("items/" + block + ".json").getAsJsonObject("model"), new HashMap<>(), state, models);
        assertFalse(models.isEmpty(), block + "'s item definition holds no case for " + state);
        for (String model : models) {
            assertModelResolves(block, state, model);
        }
    }

    private static void collectCases(JsonObject node, Map<String, String> path, Map<String, String> state,
            List<String> models) {
        if ("minecraft:select".equals(node.get("type").getAsString())) {
            String property = node.get("block_state_property").getAsString();
            for (JsonElement entry : node.getAsJsonArray("cases")) {
                Map<String, String> deeper = new HashMap<>(path);
                deeper.put(property, entry.getAsJsonObject().get("when").getAsString());
                collectCases(entry.getAsJsonObject().getAsJsonObject("model"), deeper, state, models);
            }
        } else if (path.entrySet().containsAll(state.entrySet())) {
            models.add(node.get("model").getAsString());
        }
    }

    private static Map<String, String> stateOf(String variantKey) {
        Map<String, String> state = new HashMap<>();
        for (String pair : variantKey.split(",")) {
            String[] parts = pair.split("=");
            state.put(parts[0], parts[1]);
        }
        return state;
    }

    private static void assertModelResolves(String block, Map<String, String> state, String model)
            throws IOException {
        String modelPath = "models/" + model.substring(GOO.length()) + ".json";
        assertFalse(!ships(modelPath), block + " " + state + " names " + model + ", which does not ship");
        JsonObject textures = asset(modelPath).getAsJsonObject("textures");
        if (textures == null) {
            return;
        }
        for (Map.Entry<String, JsonElement> texture : textures.entrySet()) {
            String id = texture.getValue().getAsString();
            if (id.startsWith(GOO)) {
                assertFalse(!ships("textures/" + id.substring(GOO.length()) + ".png"),
                        model + " names texture " + id + ", which does not ship");
            }
        }
    }
}
