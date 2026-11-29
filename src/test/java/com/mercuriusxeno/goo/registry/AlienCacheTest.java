package com.mercuriusxeno.goo.registry;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * goo:alien_cache, the sealed alien crate the moon's loot sits in, registers as a block, an item and a block entity,
 * names itself in the lang, drops itself keeping its look, and carries the two looks the operator picked; read from the
 * registers and the shipped JSON on the classpath.
 * decision lunar-loot-sits-in-a-new-alien-cache-block
 */
class AlienCacheTest {

    private static final Identifier ALIEN_CACHE = Identifier.fromNamespaceAndPath("goo", "alien_cache");

    private static Set<Identifier> registeredIds(DeferredRegister<?> register) {
        return register.getEntries().stream().map(DeferredHolder::getId).collect(Collectors.toSet());
    }

    private static JsonObject resourceJson(String path) throws IOException {
        try (InputStream stream = AlienCacheTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, path + " is not on the classpath");
            return JsonParser.parseString(new String(stream.readAllBytes(), StandardCharsets.UTF_8))
                    .getAsJsonObject();
        }
    }

    @Test
    void theCacheRegistersAsABlockAnItemAndABlockEntity() {
        assertTrue(registeredIds(GooBlocks.BLOCKS).contains(ALIEN_CACHE), "no block answers " + ALIEN_CACHE);
        assertTrue(registeredIds(GooItems.ITEMS).contains(ALIEN_CACHE), "no item answers " + ALIEN_CACHE);
        assertTrue(registeredIds(GooBlockEntities.BLOCK_ENTITIES).contains(ALIEN_CACHE),
                "no block entity type answers " + ALIEN_CACHE);
    }

    @Test
    void theCacheNamesItselfInTheLang() throws IOException {
        JsonObject lang = resourceJson("/assets/goo/lang/en_us.json");
        assertTrue(lang.has("block.goo.alien_cache"), "en_us.json should name block.goo.alien_cache");
        assertTrue(lang.has("container.goo.alien_cache"), "en_us.json should name container.goo.alien_cache");
    }

    @Test
    void theCacheDropsItselfKeepingItsLook() throws IOException {
        JsonObject entry = resourceJson("/data/goo/loot_table/blocks/alien_cache.json").getAsJsonArray("pools").get(0)
                .getAsJsonObject().getAsJsonArray("entries").get(0).getAsJsonObject();
        assertEquals(ALIEN_CACHE.toString(), entry.get("name").getAsString());
        Set<String> copied = new HashSet<>();
        JsonElement modifier = entry.get("modifier");
        assertNotNull(modifier, "the cache's drop should carry a modifier");
        for (JsonElement function : modifier.isJsonArray() ? modifier.getAsJsonArray().asList() : List.of(modifier)) {
            if ("minecraft:copy_state".equals(function.getAsJsonObject().get("type").getAsString())) {
                function.getAsJsonObject().getAsJsonArray("properties").forEach(p -> copied.add(p.getAsString()));
            }
        }
        assertTrue(copied.contains("look"), "the cache's drop should keep its look, copies " + copied);
    }

    @Test
    void theCacheCarriesTheGlazedAndHexCellsLooks() throws IOException {
        Set<String> looks = new HashSet<>();
        resourceJson("/assets/goo/blockstates/alien_cache.json").getAsJsonObject("variants").keySet()
                .forEach(variant -> looks.add(variant.replace("look=", "")));
        assertEquals(Set.of("glazed", "hex_cells"), looks, "alien_cache's blockstate should hold its two looks");
    }
}
