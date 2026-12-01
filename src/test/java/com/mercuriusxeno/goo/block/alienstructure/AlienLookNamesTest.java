package com.mercuriusxeno.goo.block.alienstructure;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mercuriusxeno.goo.lunar.MarkerLook;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Each of the 60 alien look stacks the creative tab offers reads the name the operator submitted: its state, as
 * AlienLooks hands it to the stack, names a lang key through AlienLookNames, and en_us.json reads that key as the name
 * below; a monolith marker stack, any look, reads "Monolith Marker". Read from the shipped lang on the classpath.
 * decision alien-looks-read-the-names-i-submitted
 */
class AlienLookNamesTest {

    private static JsonObject lang;

    /** One look's expected name: its block, material, pillar style or null, and the name the operator submitted. */
    private record Row(String block, String material, String style, String name) {
    }

    private static Row row(String block, String material, String style, String name) {
        return new Row(block, material, style, name);
    }

    private static final List<Row> SUBMITTED = List.of(
            row("alien_stone", "glazed", null, "Gloam Stone"),
            row("alien_stone", "iridescent", null, "Lustrous Stone"),
            row("alien_stone", "earthen", null, "Earthen Stone"),
            row("alien_stone", "xeno_runes", null, "Runic Stone"),
            row("alien_stone", "xeno_seam", null, "Seam Stone"),
            row("alien_stone", "framed_panels", null, "Stacking Stone"),
            row("alien_stone", "smooth", null, "Teal Stone"),
            row("alien_stone", "chiseled", null, "Green Stone"),
            row("alien_stone", "inlaid", null, "Inlaid Stone"),
            row("alien_stone", "hex_cells", null, "Lattice Stone"),
            row("alien_pillar", "glazed", "fluted", "Gloam Pillar · Fluted"),
            row("alien_pillar", "glazed", "banded", "Gloam Pillar · Banded"),
            row("alien_pillar", "glazed", "runed", "Gloam Pillar · Runed"),
            row("alien_pillar", "iridescent", "fluted", "Lustrous Pillar · Fluted"),
            row("alien_pillar", "iridescent", "banded", "Lustrous Pillar · Banded"),
            row("alien_pillar", "iridescent", "runed", "Lustrous Pillar · Runed"),
            row("alien_pillar", "earthen", "fluted", "Earthen Pillar · Fluted"),
            row("alien_pillar", "earthen", "banded", "Earthen Pillar · Banded"),
            row("alien_pillar", "earthen", "runed", "Earthen Pillar · Runed"),
            row("alien_pillar", "xeno_runes", "fluted", "Runic Pillar · Fluted"),
            row("alien_pillar", "xeno_runes", "banded", "Runic Pillar · Banded"),
            row("alien_pillar", "xeno_runes", "runed", "Runic Pillar"),
            row("alien_pillar", "xeno_seam", "fluted", "Seam Pillar · Fluted"),
            row("alien_pillar", "xeno_seam", "banded", "Seam Pillar · Banded"),
            row("alien_pillar", "xeno_seam", "runed", "Seam Pillar · Runed"),
            row("alien_pillar", "framed_panels", "fluted", "Stacking Pillar · Fluted"),
            row("alien_pillar", "framed_panels", "banded", "Stacking Pillar · Banded"),
            row("alien_pillar", "framed_panels", "runed", "Stacking Pillar · Runed"),
            row("alien_pillar", "smooth", "fluted", "Teal Pillar · Fluted"),
            row("alien_pillar", "smooth", "banded", "Teal Pillar · Banded"),
            row("alien_pillar", "smooth", "runed", "Teal Pillar · Runed"),
            row("alien_pillar", "chiseled", "fluted", "Green Pillar · Fluted"),
            row("alien_pillar", "chiseled", "banded", "Green Pillar · Banded"),
            row("alien_pillar", "chiseled", "runed", "Green Pillar · Runed"),
            row("alien_pillar", "inlaid", "fluted", "Inlaid Pillar · Fluted"),
            row("alien_pillar", "inlaid", "banded", "Inlaid Pillar · Banded"),
            row("alien_pillar", "inlaid", "runed", "Inlaid Pillar · Runed"),
            row("alien_pillar", "hex_cells", "fluted", "Lattice Pillar · Fluted"),
            row("alien_pillar", "hex_cells", "banded", "Lattice Pillar · Banded"),
            row("alien_pillar", "hex_cells", "runed", "Lattice Pillar · Runed"),
            row("alien_glyph", "glazed", null, "Gloam Glyph"),
            row("alien_glyph", "iridescent", null, "Lustrous Glyph"),
            row("alien_glyph", "earthen", null, "Earthen Glyph"),
            row("alien_glyph", "xeno_runes", null, "Runic Glyph"),
            row("alien_glyph", "xeno_seam", null, "Seam Glyph"),
            row("alien_glyph", "framed_panels", null, "Stacking Glyph"),
            row("alien_glyph", "smooth", null, "Teal Glyph"),
            row("alien_glyph", "chiseled", null, "Green Glyph"),
            row("alien_glyph", "inlaid", null, "Inlaid Glyph"),
            row("alien_glyph", "hex_cells", null, "Lattice Glyph"),
            row("alien_tile", "glazed", null, "Gloam Tile"),
            row("alien_tile", "iridescent", null, "Lustrous Tile"),
            row("alien_tile", "earthen", null, "Earthen Tile"),
            row("alien_tile", "xeno_runes", null, "Runic Tile"),
            row("alien_tile", "xeno_seam", null, "Seam Tile"),
            row("alien_tile", "framed_panels", null, "Stacking Tile"),
            row("alien_tile", "smooth", null, "Teal Tile"),
            row("alien_tile", "chiseled", null, "Green Tile"),
            row("alien_tile", "inlaid", null, "Inlaid Tile"),
            row("alien_tile", "hex_cells", null, "Lattice Tile"));

    @BeforeAll
    static void readTheLang() throws IOException {
        try (InputStream stream = AlienLookNamesTest.class.getResourceAsStream("/assets/goo/lang/en_us.json")) {
            assertNotNull(stream, "en_us.json is not on the classpath");
            lang = JsonParser.parseString(new String(stream.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    /** The name a stack of a block reads with a state on it, resolved through the lang. */
    private static String nameOf(String block, Map<String, String> state) {
        String key = AlienLookNames.translationKey("block.goo." + block, state);
        return lang.has(key) ? lang.get(key).getAsString() : key;
    }

    /** Every look stack the creative tab offers, block by block as acceptAlienStructureLooks offers them. */
    private static Map<String, Map<String, String>> offeredStacks() {
        Map<String, Map<String, String>> stacks = new LinkedHashMap<>();
        AlienLooks.materialLooks().forEach(look -> stacks.put("alien_stone " + look, look));
        AlienLooks.pillarLooks().forEach(look -> stacks.put("alien_pillar " + look, look));
        AlienLooks.glyphLooks().forEach(look -> stacks.put("alien_glyph " + look, look));
        AlienLooks.materialLooks().forEach(look -> stacks.put("alien_tile " + look, look));
        return stacks;
    }

    @Test
    void eachOfferedLookStackReadsItsSubmittedName() {
        Map<String, String> expected = new LinkedHashMap<>();
        for (Row row : SUBMITTED) {
            Map<String, String> state = new LinkedHashMap<>();
            state.put(AlienLooks.MATERIAL, row.material());
            if (row.style() != null) {
                state.put(AlienLooks.STYLE, row.style());
            }
            expected.put(row.block() + " " + state, row.name());
        }
        Map<String, String> read = new LinkedHashMap<>();
        offeredStacks().forEach((stack, look) -> read.put(stack, nameOf(stack.substring(0, stack.indexOf(' ')), look)));
        assertEquals(expected, read);
    }

    @Test
    void theSixtyNamesAreDistinct() {
        Set<String> names = new HashSet<>();
        offeredStacks().forEach((stack, look) -> names.add(nameOf(stack.substring(0, stack.indexOf(' ')), look)));
        assertEquals(60, names.size(), "the 60 look stacks should read 60 names, read " + names);
    }

    /**
     * A stack carrying no look, from a cache, /give or a recipe, reads the look it shows and places, its block's
     * default.
     * decision alien-looks-read-the-names-i-submitted
     */
    @Test
    void aStackCarryingNoLookReadsItsBlocksDefaultLook() {
        Map<String, String> expected = Map.of("alien_stone", "Gloam Stone", "alien_pillar", "Gloam Pillar · Fluted",
                "alien_glyph", "Gloam Glyph", "alien_tile", "Gloam Tile", "alien_facing", "Gloam Facing");
        Map<String, String> read = new LinkedHashMap<>();
        expected.keySet().forEach(block -> {
            String key = AlienLookNames.translationKey("block.goo." + block, Map.of(),
                    "alien_pillar".equals(block) ? AlienLooks.defaultPillarLook() : AlienLooks.defaultMaterialLook());
            read.put(block, lang.has(key) ? lang.get(key).getAsString() : key);
        });
        assertEquals(expected, read);
        assertEquals("Monolith Marker", lang.get(AlienLookNames.translationKey("block.goo.monolith_marker", Map.of(),
                Map.of())).getAsString());
    }

    @Test
    void everyMonolithMarkerStackReadsMonolithMarker() {
        Stream.of(MarkerLook.values()).forEach(look -> assertEquals("Monolith Marker",
                nameOf("monolith_marker", Map.of("look", look.getSerializedName())), look + " marker"));
    }
}
