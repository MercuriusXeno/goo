package com.mercuriusxeno.goo.lunar;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The basin ruins' templates are built from the alien structure blocks, with end stone, obsidian, anorthosite and
 * diorite only as foundation and rubble, and no processor list their pool names rolls an alien block. Read from the
 * shipped templates and pool on the classpath.
 * decision basin-ruin-is-rebuilt-from-alien-structure-blocks
 * decision buildings-place-material-families-by-design-never-by-roll
 */
class LunarRuinTemplatesTest {

    private static final String DATA = "/data/goo/";
    private static final String POOL = DATA + "worldgen/template_pool/lunar_ruin.json";
    private static final String VAULT = "goo:lunar_ruin/vault";
    private static final Set<String> ALIEN_BLOCKS = Set.of("goo:alien_stone", "goo:alien_pillar", "goo:alien_glyph",
            "goo:alien_tile");
    /** Every block a ruin may stand besides the alien blocks: the empty cells, its loot, its foundation and rubble. */
    private static final Set<String> FOUNDATION_RUBBLE_AND_LOOT = Set.of("minecraft:air", "minecraft:structure_void",
            "minecraft:chest", "minecraft:end_stone", "minecraft:obsidian", "goo:anorthosite", "minecraft:diorite");

    private static InputStream resource(String path) {
        InputStream stream = LunarRuinTemplatesTest.class.getResourceAsStream(path);
        assertNotNull(stream, path + " is not on the classpath");
        return stream;
    }

    private static JsonObject resourceJson(String path) throws IOException {
        try (InputStream stream = resource(path)) {
            return JsonParser.parseString(new String(stream.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    /** The path a namespaced id's file sits at under a data folder. */
    private static String file(String id, String folder, String extension) {
        return DATA + folder + "/" + id.substring(id.indexOf(':') + 1) + extension;
    }

    /** The block names a template's palette holds, under this game's id key or an older template's Name. */
    static Set<String> paletteBlocks(String template) throws IOException {
        CompoundTag root;
        try (InputStream stream = resource(file(template, "structure", ".nbt"))) {
            root = NbtIo.readCompressed(stream, NbtAccounter.unlimitedHeap());
        }
        Set<String> blocks = new HashSet<>();
        ListTag palette = root.getListOrEmpty("palette");
        for (int entry = 0; entry < palette.size(); entry++) {
            CompoundTag state = palette.getCompoundOrEmpty(entry);
            blocks.add(state.getStringOr("id", state.getStringOr("Name", "")));
        }
        return blocks;
    }

    /** The pool element placing a template. */
    static JsonObject poolElement(String template) throws IOException {
        for (JsonElement element : resourceJson(POOL).getAsJsonArray("elements")) {
            JsonObject placed = element.getAsJsonObject().getAsJsonObject("element");
            if (template.equals(placed.get("location").getAsString())) {
                return placed;
            }
        }
        throw new AssertionError(POOL + " places no element at " + template);
    }

    /** The blocks the rules of a pool element's processor list output, delegates included. */
    static Set<String> processorOutputs(String template) throws IOException {
        Set<String> outputs = new HashSet<>();
        String list = poolElement(template).get("processors").getAsString();
        if (!"minecraft:empty".equals(list)) {
            collectOutputs(resourceJson(file(list, "worldgen/processor_list", ".json")), outputs);
        }
        return outputs;
    }

    private static void collectOutputs(JsonElement json, Set<String> outputs) {
        if (json.isJsonArray()) {
            json.getAsJsonArray().forEach(child -> collectOutputs(child, outputs));
        } else if (json.isJsonObject()) {
            for (var field : json.getAsJsonObject().entrySet()) {
                if ("output_state".equals(field.getKey())) {
                    outputs.add(blockName(field.getValue()));
                } else {
                    collectOutputs(field.getValue(), outputs);
                }
            }
        }
    }

    private static String blockName(JsonElement state) {
        if (state.isJsonPrimitive()) {
            String text = state.getAsString();
            int properties = text.indexOf('[');
            return properties < 0 ? text : text.substring(0, properties);
        }
        JsonObject object = state.getAsJsonObject();
        return (object.has("id") ? object.get("id") : object.get("Name")).getAsString();
    }

    /** Asserts a template holds every alien block and nothing besides them but foundation, rubble and loot. */
    static void assertBuiltFromAlienBlocks(String template) throws IOException {
        Set<String> palette = paletteBlocks(template);
        assertTrue(palette.containsAll(ALIEN_BLOCKS), template + " should hold all of " + ALIEN_BLOCKS + ", holds "
                + palette);
        List<String> strays = palette.stream().filter(block -> !ALIEN_BLOCKS.contains(block)
                && !FOUNDATION_RUBBLE_AND_LOOT.contains(block)).sorted().toList();
        assertTrue(strays.isEmpty(), template + " should stand nothing but the alien blocks and "
                + FOUNDATION_RUBBLE_AND_LOOT + ", stands " + strays);
    }

    /** Asserts no rule a template's pool element runs outputs an alien block. */
    static void assertRollsNoAlienBlock(String template) throws IOException {
        Set<String> rolled = new HashSet<>(processorOutputs(template));
        rolled.retainAll(ALIEN_BLOCKS);
        assertTrue(rolled.isEmpty(), template + "'s processors should roll no alien block, roll " + rolled);
    }

    @Nested
    class SunkenVault {

        @Test
        void isBuiltFromTheAlienBlocksOverFoundationAndRubble() throws IOException {
            assertBuiltFromAlienBlocks(VAULT);
        }

        @Test
        void rollsNoAlienBlock() throws IOException {
            assertRollsNoAlienBlock(VAULT);
        }
    }
}
