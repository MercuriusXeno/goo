package com.mercuriusxeno.goo.lunar;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mercuriusxeno.goo.block.alienstructure.AlienLooks;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.FieldSource;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Lunar's landmark and eldritch loot tables, read from the shipped JSON on the classpath: what each rolls, what it
 * leaves out, and which of its entries are its rarest.
 * decision each-lunar-landmark-holds-its-own-prize
 * decision eldritch-drop-exorite-ingredients-xeno-goo-and-rare-infinity
 */
class LunarLootTablesTest {

    private static final String GOO_ITEM = "goo:goo";
    private static final String GOO_TYPE = "goo:goo_type";

    /**
     * One entry of a table: the item it names, a goo entry named by its goo type, and its share of its pool's rolls.
     */
    record Entry(String item, double chance) {
    }

    private static JsonObject table(String path) throws IOException {
        try (InputStream stream = LunarLootTablesTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, path + " is not on the classpath");
            return JsonParser.parseString(new String(stream.readAllBytes(), StandardCharsets.UTF_8))
                    .getAsJsonObject();
        }
    }

    /** Each entry of every pool, a goo entry named by its goo type, its chance its weight over its pool's. */
    static List<Entry> entriesOf(JsonObject table) {
        List<Entry> entries = new ArrayList<>();
        for (JsonElement pool : table.getAsJsonArray("pools")) {
            List<JsonObject> poolEntries = new ArrayList<>();
            pool.getAsJsonObject().getAsJsonArray("entries").forEach(entry -> poolEntries.add(entry.getAsJsonObject()));
            double total = poolEntries.stream().mapToInt(LunarLootTablesTest::weightOf).sum();
            for (JsonObject entry : poolEntries) {
                if (entry.has("name")) {
                    entries.add(new Entry(itemOf(entry), weightOf(entry) / total));
                } else if (entry.has("value")) {
                    entries.add(new Entry(nestedItemOf(entry), weightOf(entry) / total));
                }
            }
        }
        return entries;
    }

    private static int weightOf(JsonObject entry) {
        return entry.has("weight") ? entry.get("weight").getAsInt() : 1;
    }

    private static String itemOf(JsonObject entry) {
        String name = entry.get("name").getAsString();
        if (!GOO_ITEM.equals(name)) {
            return name;
        }
        JsonElement functions = entry.has("functions") ? entry.get("functions") : entry.get("modifier");
        for (JsonElement function : functions.isJsonArray() ? functions.getAsJsonArray().asList()
                : List.of(functions)) {
            JsonObject components = function.getAsJsonObject().getAsJsonObject("components");
            if (components != null && components.has(GOO_TYPE)) {
                return components.get(GOO_TYPE).getAsString();
            }
        }
        return name;
    }

    /** Every entry of every pool of a table. */
    static List<JsonObject> allEntries(JsonObject table) {
        List<JsonObject> entries = new ArrayList<>();
        table.getAsJsonArray("pools").forEach(pool -> pool.getAsJsonObject().getAsJsonArray("entries")
                .forEach(entry -> entries.add(entry.getAsJsonObject())));
        return entries;
    }

    /** The one item a minecraft:loot_table entry's table rolls, in whatever look. */
    private static String nestedItemOf(JsonObject entry) {
        try {
            return allEntries(table(nestedTablePath(entry))).getFirst().get("name").getAsString();
        } catch (IOException missing) {
            throw new java.io.UncheckedIOException(missing);
        }
    }

    /** The table a minecraft:loot_table entry rolls, as a classpath path. */
    private static String nestedTablePath(JsonObject entry) {
        String id = entry.get("value").getAsString();
        return "/data/" + id.substring(0, id.indexOf(':')) + "/loot_table/" + id.substring(id.indexOf(':') + 1)
                + ".json";
    }

    /** The modifiers an entry applies, one or a list. */
    private static List<JsonElement> modifiersOf(JsonObject entry) {
        JsonElement modifiers = entry.has("functions") ? entry.get("functions") : entry.get("modifier");
        if (modifiers == null) {
            return List.of();
        }
        return modifiers.isJsonArray() ? modifiers.getAsJsonArray().asList() : List.of(modifiers);
    }

    /**
     * Gathers the look each alien entry sets, following minecraft:loot_table entries into the tables they roll, and
     * the alien entries setting none.
     */
    static void collectAlienLooks(JsonObject entry, Map<String, Set<Map<String, String>>> rolled, List<String> bare)
            throws IOException {
        if (entry.has("value") && "minecraft:loot_table".equals(entry.get("type").getAsString())) {
            for (JsonObject nested : allEntries(table(nestedTablePath(entry)))) {
                collectAlienLooks(nested, rolled, bare);
            }
            return;
        }
        String name = entry.has("name") ? entry.get("name").getAsString() : "";
        if (!name.startsWith("goo:alien_") || "goo:alien_cache".equals(name)) {
            return;
        }
        Map<String, String> look = null;
        for (JsonElement modifier : modifiersOf(entry)) {
            JsonObject components = modifier.getAsJsonObject().getAsJsonObject("components");
            if (components != null && components.has("minecraft:block_state")) {
                look = components.getAsJsonObject("minecraft:block_state").entrySet().stream()
                        .collect(Collectors.toMap(Map.Entry::getKey, field -> field.getValue().getAsString()));
            }
        }
        if (look == null) {
            bare.add(name);
        } else {
            rolled.computeIfAbsent(name, key -> new java.util.HashSet<>()).add(look);
        }
    }

    /** The items a table names, each once. */
    static Set<String> itemsOf(List<Entry> entries) {
        return entries.stream().map(Entry::item).collect(Collectors.toSet());
    }

    /** Each item's chance summed over the pools naming it. */
    static Map<String, Double> chancesOf(List<Entry> entries) {
        return entries.stream().collect(Collectors.groupingBy(Entry::item, Collectors.summingDouble(Entry::chance)));
    }

    /** The items holding the least chances, rarest first. */
    static List<String> rarest(List<Entry> entries, int count) {
        return chancesOf(entries).entrySet().stream().sorted(Map.Entry.comparingByValue())
                .limit(count).map(Map.Entry::getKey).toList();
    }

    /** The eldritch nest's cache. */
    @Nested
    class NestCache {
        private static final String NEST = "/data/goo/loot_table/chests/lunar_nest.json";

        @Test
        void cacheRollsXenoGooEchoShardsAndNetheriteScrap() throws IOException {
            Set<String> items = itemsOf(entriesOf(table(NEST)));
            assertTrue(items.containsAll(Set.of("goo:xeno", "minecraft:echo_shard", "minecraft:netherite_scrap")),
                    NEST + " should roll xeno goo, echo shards and netherite scrap, rolls " + items);
        }
    }

    /** The ruin's chests. */
    @Nested
    class RuinChests {
        private static final String RUIN = "/data/goo/loot_table/chests/lunar_ruin.json";
        private static final String MOONROCK = "goo:moonrock";

        @Test
        void chestsRollAstralCrystalAncientDebrisAndMoonrock() throws IOException {
            Set<String> items = itemsOf(entriesOf(table(RUIN)));
            assertTrue(items.containsAll(Set.of("goo:astral_crystal", "minecraft:ancient_debris", MOONROCK)),
                    RUIN + " should roll astral crystal, ancient debris and Moonrock, rolls " + items);
        }

        @Test
        void chestsRollNoOpulenceAndNoMundaneLunarBlock() throws IOException {
            Set<String> items = itemsOf(entriesOf(table(RUIN)));
            List<String> barred = items.stream().filter(item -> item.contains("diamond") || item.contains("gold")
                    || Set.of("goo:meteoric_iron", "goo:impact_glass", "goo:crater_ice", "goo:breccia")
                            .contains(item)).toList();
            assertEquals(List.of(), barred, RUIN + " should roll no diamond, gold or mundane lunar block");
        }

        @Test
        void moonrockIsTheRarestEntry() throws IOException {
            List<Entry> entries = entriesOf(table(RUIN));
            Map<String, Double> chances = chancesOf(entries);
            Double moonrock = chances.get(MOONROCK);
            assertNotNull(moonrock, RUIN + " should roll Moonrock, rolls " + chances);
            assertTrue(chances.entrySet().stream().filter(chance -> !MOONROCK.equals(chance.getKey()))
                    .allMatch(chance -> chance.getValue() > moonrock),
                    RUIN + " should roll Moonrock under every other entry, rolls " + chances);
        }
    }

    /**
     * Eldritch ground's caches, the small one and the large one the big buildings hold: xeno-rich alien finds, loose
     * alien tech, the ruin table's prizes and the eldritch's own exorite ingredients and infinity droplets, and no
     * diamond or gold.
     * decision eldritch-caches-hold-alien-finds-tech-ruin-rewards-and-exorite-ingredients
     */
    @Nested
    class EldritchCaches {
        static final List<String> CACHES = List.of("/data/goo/loot_table/chests/eldritch_cache.json",
                "/data/goo/loot_table/chests/eldritch_cache_large.json");
        private static final Set<String> NAMED = Set.of("goo:monolith_marker", "goo:alien_stone", "goo:alien_pillar",
                "goo:alien_glyph", "goo:alien_tile", "goo:xeno", "goo:relay", "goo:reflector", "goo:oculus",
                "goo:light_beacon", "goo:metronome", "goo:astral_crystal", "minecraft:ancient_debris",
                "goo:moonrock", "minecraft:echo_shard", "minecraft:netherite_scrap", "goo:infinity");

        @ParameterizedTest
        @FieldSource("CACHES")
        void cacheRollsEveryNamedFind(String cache) throws IOException {
            Set<String> items = itemsOf(entriesOf(table(cache)));
            Set<String> missing = NAMED.stream().filter(item -> !items.contains(item)).collect(Collectors.toSet());
            assertEquals(Set.of(), missing, cache + " should roll every named find, rolls " + items);
        }

        /** Each alien block a cache rolls, beside every look that block holds. */
        private static final Map<String, List<Map<String, String>>> ALIEN_LOOKS = Map.of(
                "goo:alien_stone", AlienLooks.materialLooks(), "goo:alien_pillar", AlienLooks.pillarLooks(),
                "goo:alien_glyph", AlienLooks.glyphLooks(), "goo:alien_tile", AlienLooks.materialLooks());

        /**
         * A cache rolls each alien block across every look it holds, each stack carrying its look, so none reads a
         * bare block name.
         * decision alien-looks-read-the-names-i-submitted
         */
        @ParameterizedTest
        @FieldSource("CACHES")
        void cacheRollsEveryLookOfEachAlienBlockEachCarryingItsLook(String cache) throws IOException {
            Map<String, Set<Map<String, String>>> rolled = new java.util.TreeMap<>();
            List<String> bare = new ArrayList<>();
            for (JsonObject entry : allEntries(table(cache))) {
                collectAlienLooks(entry, rolled, bare);
            }
            Map<String, Set<Map<String, String>>> expected = new java.util.TreeMap<>();
            ALIEN_LOOKS.forEach((block, looks) -> expected.put(block, Set.copyOf(looks)));
            assertEquals(List.of(), bare, cache + " should roll no alien block without its look");
            assertEquals(expected, rolled, cache + " should roll every look of each alien block");
        }

        @ParameterizedTest
        @FieldSource("CACHES")
        void cacheRollsNoDiamondOrGold(String cache) throws IOException {
            List<String> barred = itemsOf(entriesOf(table(cache))).stream()
                    .filter(item -> item.contains("diamond") || item.contains("gold")).toList();
            assertEquals(List.of(), barred, cache + " should roll no diamond or gold");
        }
    }

    /** The eldritch monstrosity's drops. */
    @Nested
    class MonstrosityDrops {
        private static final String MONSTROSITY = "/data/goo/loot_table/entities/eldritch_monstrosity.json";

        @Test
        void monstrosityDropsExoriteIngredientsXenoInfinityAndMoonrock() throws IOException {
            Set<String> items = itemsOf(entriesOf(table(MONSTROSITY)));
            assertTrue(items.containsAll(Set.of("minecraft:echo_shard", "minecraft:netherite_scrap", "goo:xeno",
                    "goo:infinity", "goo:moonrock")), MONSTROSITY + " should drop echo shards, netherite scrap, xeno "
                    + "goo, infinity goo and Moonrock, drops " + items);
        }

        @Test
        void infinityAndMoonrockAreTheTwoRarest() throws IOException {
            List<Entry> entries = entriesOf(table(MONSTROSITY));
            assertEquals(Set.of("goo:infinity", "goo:moonrock"), Set.copyOf(rarest(entries, 2)),
                    MONSTROSITY + " should drop infinity goo and Moonrock rarest, drops " + chancesOf(entries));
        }
    }
}
