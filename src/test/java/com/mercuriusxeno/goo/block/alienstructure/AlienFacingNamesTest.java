package com.mercuriusxeno.goo.block.alienstructure;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * The alien Facing stands in the nine materials whose stone is redrawn as a flat filler, each Facing stack the creative
 * tab offers reading its material before Facing: its state names a lang key through AlienLookNames, and en_us.json
 * reads that key. Read from the shipped lang on the classpath.
 * decision nine-alien-stones-are-redrawn-as-flat-fillers
 * decision alien-looks-read-the-names-i-submitted
 */
class AlienFacingNamesTest {

    private static JsonObject lang;

    /** Each Facing material and the name it reads: the name the operator submitted for that material, before Facing. */
    private static final Map<String, String> SUBMITTED = new LinkedHashMap<>();

    static {
        SUBMITTED.put("glazed", "Gloam Facing");
        SUBMITTED.put("polished_glass", "Earthen Facing");
        SUBMITTED.put("smooth", "Teal Facing");
        SUBMITTED.put("chiseled", "Green Facing");
        SUBMITTED.put("framed_panels", "Stacking Facing");
        SUBMITTED.put("hex_cells", "Lattice Facing");
        SUBMITTED.put("inlaid", "Inlaid Facing");
        SUBMITTED.put("xeno_runes", "Runic Facing");
        SUBMITTED.put("xeno_seam", "Seam Facing");
    }

    @BeforeAll
    static void readTheLang() throws IOException {
        try (InputStream stream = AlienFacingNamesTest.class.getResourceAsStream("/assets/goo/lang/en_us.json")) {
            assertNotNull(stream, "en_us.json is not on the classpath");
            lang = JsonParser.parseString(new String(stream.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    @Test
    void eachOfferedFacingStackReadsItsMaterialBeforeFacing() {
        Map<String, String> read = new LinkedHashMap<>();
        for (Map<String, String> look : AlienLooks.facingLooks()) {
            String key = AlienLookNames.translationKey("block.goo.alien_facing", look);
            read.put(look.get(AlienLooks.MATERIAL), lang.has(key) ? lang.get(key).getAsString() : key);
        }
        assertEquals(SUBMITTED, read);
    }
}
