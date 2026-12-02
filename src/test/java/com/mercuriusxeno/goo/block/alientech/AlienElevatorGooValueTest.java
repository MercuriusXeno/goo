package com.mercuriusxeno.goo.block.alientech;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The alien elevator is made from goo alone: base_values.json gives it a goo value of xeno, typhoon and pulse, which
 * a crucible learns and a plexer makes, and no shipped recipe yields it. Both are read from the classpath.
 * decision alien-elevator-is-plexed-from-its-goo-value
 */
class AlienElevatorGooValueTest {

    private static final String BASE_VALUES = "/data/goo/goo_values/base_values.json";
    private static final String RECIPES = "data/goo/recipe";
    private static final String ELEVATOR = "goo:alien_elevator";
    private static final String RESULT = "result";
    private static final String RESULT_ID = "id";

    @Test
    void elevatorsGooValueIsXenoTyphoonAndPulse() throws IOException {
        JsonObject values = parsed(AlienElevatorGooValueTest.class.getResourceAsStream(BASE_VALUES), BASE_VALUES)
                .getAsJsonObject();
        JsonElement elevator = values.get(ELEVATOR);

        assertNotNull(elevator, ELEVATOR + " in " + BASE_VALUES);
        assertTrue(elevator.isJsonObject(), ELEVATOR + " names its goo by type: " + elevator);
        assertEquals(Set.of("xeno", "typhoon", "pulse"), elevator.getAsJsonObject().keySet());
    }

    @Test
    void noRecipeYieldsTheElevator() throws IOException, URISyntaxException {
        List<String> yielding = recipes().stream().filter(AlienElevatorGooValueTest::yieldsTheElevator)
                .map(Path::toString).toList();

        assertEquals(List.of(), yielding, "recipes yielding " + ELEVATOR);
    }

    private static boolean yieldsTheElevator(Path recipe) {
        try (InputStream in = Files.newInputStream(recipe)) {
            JsonElement root = parsed(in, recipe.toString());
            if (!root.isJsonObject() || !root.getAsJsonObject().has(RESULT)) {
                return false;
            }
            JsonElement result = root.getAsJsonObject().get(RESULT);
            String id = result.isJsonObject() && result.getAsJsonObject().has(RESULT_ID)
                    ? result.getAsJsonObject().get(RESULT_ID).getAsString()
                    : result.isJsonPrimitive() ? result.getAsString() : "";
            return ELEVATOR.equals(id);
        } catch (IOException e) {
            throw new IllegalStateException(recipe.toString(), e);
        }
    }

    private static List<Path> recipes() throws IOException, URISyntaxException {
        URL folder = AlienElevatorGooValueTest.class.getClassLoader().getResource(RECIPES);
        assertNotNull(folder, RECIPES);
        try (Stream<Path> files = Files.walk(Path.of(folder.toURI()))) {
            return files.filter(file -> file.getFileName().toString().endsWith(".json")).toList();
        }
    }

    private static JsonElement parsed(InputStream in, String source) throws IOException {
        assertNotNull(in, source);
        try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader);
        }
    }
}
