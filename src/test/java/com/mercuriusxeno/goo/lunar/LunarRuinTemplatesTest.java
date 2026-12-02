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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The basin ruins' templates are built from the alien structure blocks, with anorthosite, breccia and regolith only
 * as foundation and rubble, and no processor list their pool names rolls an alien block. Read from the
 * shipped templates and pool on the classpath.
 * decision basin-ruin-is-rebuilt-from-alien-structure-blocks
 * decision buildings-place-material-families-by-design-never-by-roll
 */
class LunarRuinTemplatesTest {

    private static final String DATA = "/data/goo/";
    private static final String POOL = DATA + "worldgen/template_pool/lunar_ruin.json";
    private static final String VAULT = "goo:lunar_ruin/vault";
    private static final String HALL = "goo:lunar_ruin/hall";
    private static final String TOWER = "goo:lunar_ruin/tower";
    private static final String SPLIT = "goo:lunar_ruin/split";
    private static final String GLYPH = "goo:alien_glyph";
    private static final String PILLAR = "goo:alien_pillar";
    private static final String TILE = "goo:alien_tile";
    private static final String STONE = "goo:alien_stone";
    private static final Set<String> ALIEN_BLOCKS = Set.of(STONE, PILLAR, GLYPH, TILE);
    /** The cells a template leaves open: air, or the world it is placed in. */
    private static final Set<String> OPEN = Set.of("minecraft:air", "minecraft:structure_void");
    /** The lunar rock a ruin lays as its foundation and rubble. */
    private static final Set<String> LUNAR_ROCK = Set.of("goo:anorthosite", "goo:breccia", "goo:regolith");
    /** Every block a ruin may stand besides the alien blocks: the empty cells, its loot, its foundation and rubble. */
    private static final Set<String> FOUNDATION_RUBBLE_AND_LOOT = Set.of("minecraft:air", "minecraft:structure_void",
            "minecraft:chest", "goo:anorthosite", "goo:breccia", "goo:regolith");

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

    private static CompoundTag templateRoot(String template) throws IOException {
        try (InputStream stream = resource(file(template, "structure", ".nbt"))) {
            return NbtIo.readCompressed(stream, NbtAccounter.unlimitedHeap());
        }
    }

    /** A template's palette, each entry's block name under this game's id key or an older template's Name. */
    private static List<String> palette(CompoundTag root) {
        ListTag palette = root.getListOrEmpty("palette");
        List<String> blocks = new ArrayList<>();
        for (int entry = 0; entry < palette.size(); entry++) {
            CompoundTag state = palette.getCompoundOrEmpty(entry);
            blocks.add(state.getStringOr("id", state.getStringOr("Name", "")));
        }
        return blocks;
    }

    /** The materials a template's palette holds for one alien block. */
    static Set<String> paletteMaterials(String template, String block) throws IOException {
        ListTag palette = templateRoot(template).getListOrEmpty("palette");
        Set<String> materials = new HashSet<>();
        for (int entry = 0; entry < palette.size(); entry++) {
            CompoundTag state = palette.getCompoundOrEmpty(entry);
            if (block.equals(state.getStringOr("id", state.getStringOr("Name", "")))) {
                materials.add(state.getCompoundOrEmpty("properties").getStringOr("material", ""));
            }
        }
        return materials;
    }

    /** The block names a template's palette holds. */
    static Set<String> paletteBlocks(String template) throws IOException {
        return new HashSet<>(palette(templateRoot(template)));
    }

    /** A template's size along x, y and z. */
    static int[] size(String template) throws IOException {
        ListTag size = templateRoot(template).getListOrEmpty("size");
        return new int[] {size.getIntOr(0, 0), size.getIntOr(1, 0), size.getIntOr(2, 0)};
    }

    /** Each cell's block name in a template, keyed x, y, z. */
    static Map<List<Integer>, String> cells(String template) throws IOException {
        CompoundTag root = templateRoot(template);
        List<String> palette = palette(root);
        Map<List<Integer>, String> cells = new HashMap<>();
        ListTag blocks = root.getListOrEmpty("blocks");
        for (int entry = 0; entry < blocks.size(); entry++) {
            CompoundTag block = blocks.getCompoundOrEmpty(entry);
            ListTag pos = block.getListOrEmpty("pos");
            cells.put(List.of(pos.getIntOr(0, 0), pos.getIntOr(1, 0), pos.getIntOr(2, 0)),
                    palette.get(block.getIntOr("state", 0)));
        }
        return cells;
    }

    /** Asserts a template's pool element weighs what every other element of the pool weighs. */
    static void assertWeighsAsEveryElement(String template) throws IOException {
        int weight = -1;
        List<String> weights = new ArrayList<>();
        for (JsonElement element : resourceJson(POOL).getAsJsonArray("elements")) {
            JsonObject entry = element.getAsJsonObject();
            weights.add(entry.getAsJsonObject("element").get("location").getAsString() + "=" + entry.get("weight"));
            if (template.equals(entry.getAsJsonObject("element").get("location").getAsString())) {
                weight = entry.get("weight").getAsInt();
            }
        }
        int named = weight;
        assertTrue(named > 0 && weights.stream().allMatch(entry -> entry.endsWith("=" + named)),
                template + " should weigh what every element of the pool weighs, weights " + weights);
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
        assertStandsNothingButAlienFoundationRubbleAndLoot(template, palette);
    }

    /** Asserts a palette holds nothing but the alien blocks, the empty cells, the loot, foundation and rubble. */
    static void assertStandsNothingButAlienFoundationRubbleAndLoot(String template, Set<String> palette) {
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

    @Nested
    class BrokenHall {

        @Test
        void isALongNaveOfGlyphWallsAndPillarRowsOverFoundationAndRubble() throws IOException {
            int[] size = size(HALL);
            assertTrue(Math.max(size[0], size[2]) > Math.min(size[0], size[2]), HALL + " should be longer than it is "
                    + "wide, is " + size[0] + " by " + size[2]);
            Set<String> palette = paletteBlocks(HALL);
            assertTrue(palette.contains(GLYPH) && palette.contains(PILLAR), HALL + " should hold " + GLYPH + " and "
                    + PILLAR + ", holds " + palette);
            assertStandsNothingButAlienFoundationRubbleAndLoot(HALL, palette);
        }

        @Test
        void standsOpenToTheSkyOverItsFloor() throws IOException {
            int top = size(HALL)[1] - 1;
            Map<List<Integer>, String> cells = cells(HALL);
            List<List<Integer>> floor = cells.entrySet().stream()
                    .filter(cell -> cell.getKey().get(1) == 0 && TILE.equals(cell.getValue()))
                    .map(Map.Entry::getKey).toList();
            assertTrue(!floor.isEmpty(), HALL + " should lay an " + TILE + " floor on its bottom layer");
            List<String> roofed = floor.stream()
                    .filter(cell -> !OPEN.contains(cells.get(List.of(cell.get(0), top, cell.get(2)))))
                    .map(cell -> cell.get(0) + "," + top + "," + cell.get(2)).toList();
            assertTrue(roofed.isEmpty(), HALL + " should stand open to the sky over its floor, roofed at " + roofed);
        }

        @Test
        void weighsAsEveryRuinAndRollsNoAlienBlock() throws IOException {
            assertWeighsAsEveryElement(HALL);
            assertRollsNoAlienBlock(HALL);
        }
    }

    @Nested
    class ToppledTower {

        @Test
        void liesFallenLongerThanItStandsTall() throws IOException {
            int[] size = size(TOWER);
            assertTrue(Math.max(size[0], size[2]) > size[1], TOWER + " should lie longer than it stands tall, lies "
                    + Math.max(size[0], size[2]) + " and stands " + size[1]);
        }

        @Test
        void isBuiltFromTheAlienBlocksOverFoundationAndRubble() throws IOException {
            assertBuiltFromAlienBlocks(TOWER);
        }

        @Test
        void weighsAsEveryRuinAndRollsNoAlienBlock() throws IOException {
            assertWeighsAsEveryElement(TOWER);
            assertRollsNoAlienBlock(TOWER);
        }

        /**
         * Its walls are Lustrous filler stone alone, capped by Gloam tile ribs, collar and crown, over Inlaid floors.
         * decision alien-walls-are-capped-filler-stone
         */
        @Test
        void capsItsLustrousWithGloamTileOverInlaidFloors() throws IOException {
            Set<String> stones = paletteMaterials(TOWER, STONE);
            Set<String> tiles = paletteMaterials(TOWER, TILE);
            assertTrue(stones.equals(Set.of("iridescent")), TOWER + "'s stone should be Lustrous alone, is " + stones);
            assertTrue(tiles.equals(Set.of("glazed", "inlaid")),
                    TOWER + "'s tile should be Gloam caps and Inlaid floors, is " + tiles);
        }
    }

    @Nested
    class CrystalSplit {

        @Test
        void isBuiltFromTheAlienBlocksOverFoundationAndRubble() throws IOException {
            assertBuiltFromAlienBlocks(SPLIT);
        }

        /** Its floor is the lowest layer laying alien tile; inside its walls each cell is tile or an open crack. */
        @Test
        void laysACrackedTileFloor() throws IOException {
            int[] size = size(SPLIT);
            Map<List<Integer>, String> cells = cells(SPLIT);
            int floor = cells.entrySet().stream().filter(cell -> TILE.equals(cell.getValue()))
                    .mapToInt(cell -> cell.getKey().get(1)).min().orElse(-1);
            assertTrue(floor >= 0, SPLIT + " should lay an " + TILE + " floor");
            List<String> neither = new ArrayList<>();
            int cracks = 0;
            for (int x = 1; x < size[0] - 1; x++) {
                for (int z = 1; z < size[2] - 1; z++) {
                    String cell = cells.get(List.of(x, floor, z));
                    cracks += OPEN.contains(cell) ? 1 : 0;
                    if (!TILE.equals(cell) && !OPEN.contains(cell)) {
                        neither.add(x + "," + floor + "," + z + "=" + cell);
                    }
                }
            }
            assertTrue(neither.isEmpty(), SPLIT + "'s floor inside its walls should be tile or open cracks, holds "
                    + neither);
            assertTrue(cracks > 0, SPLIT + "'s tile floor should be cracked open");
        }
    }

    /**
     * Each ruin's foundation and rubble is lunar rock: every block it stands besides the alien blocks, the empty cells
     * and its loot is anorthosite, breccia or regolith, and it lays at least one of them.
     * decision basin-ruin-is-rebuilt-from-alien-structure-blocks
     */
    @Test
    void everyBasinRuinLaysLunarRockAsFoundationAndRubble() throws IOException {
        for (String template : List.of(VAULT, HALL, TOWER, SPLIT)) {
            Set<String> palette = paletteBlocks(template);
            List<String> foundation = palette.stream().filter(block -> !ALIEN_BLOCKS.contains(block)
                    && !OPEN.contains(block) && !"minecraft:chest".equals(block)).sorted().toList();
            assertTrue(!foundation.isEmpty() && LUNAR_ROCK.containsAll(foundation), template
                    + " should lay its foundation and rubble from " + LUNAR_ROCK + ", lays " + foundation);
        }
    }

    @Test
    void theFourBasinRuinsGenerateAQuarterEachAndRollNoAlienBlock() throws IOException {
        List<String> locations = new ArrayList<>();
        for (JsonElement element : resourceJson(POOL).getAsJsonArray("elements")) {
            locations.add(element.getAsJsonObject().getAsJsonObject("element").get("location").getAsString());
        }
        assertTrue(locations.size() == 4 && locations.containsAll(List.of(VAULT, HALL, TOWER, SPLIT)),
                POOL + " should name the sunken vault, the broken hall, the toppled tower and the crystal-split ruin "
                        + "alone, names " + locations);
        for (String location : locations) {
            assertWeighsAsEveryElement(location);
            assertRollsNoAlienBlock(location);
        }
    }
}
