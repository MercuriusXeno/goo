package com.mercuriusxeno.goo.lunar;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.mercuriusxeno.goo.lunar.EldritchBuildings.Block;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * Eldritch ground and the city on it lay lunar rock alone: the ground's surface rule lays no obsidian, end stone or
 * diorite, and no building, gateway or footing lays them, their rock anorthosite, breccia and regolith.
 * decision eldritch-ground-lies-on-end-stone-obsidian-anorthosite-and-diorite
 * decision eldritch-buildings-are-built-from-alien-structure-blocks
 */
class EldritchLunarRockTest {

    private static final String SURFACE_RULE = "data/goo/worldgen/noise_settings/lunar.json";
    private static final Set<String> NOT_LUNAR = Set.of("minecraft:obsidian", "minecraft:end_stone",
            "minecraft:diorite");
    private static final Set<String> NOT_LUNAR_PARTS = Set.of("OBSIDIAN", "END_STONE", "DIORITE");
    private static final long[] SEEDS = LongStream.range(0, 32).map(index -> index * 0x9E3779B97F4A7C15L + index)
            .toArray();

    @Test
    void layNoObsidianEndStoneOrDioriteOnTheSurface() throws IOException {
        String rule;
        try (InputStream in = getClass().getClassLoader().getResourceAsStream(SURFACE_RULE)) {
            assertNotNull(in, "the classpath should hold " + SURFACE_RULE);
            rule = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        for (String block : NOT_LUNAR) {
            assertFalse(rule.contains("\"" + block + "\""), SURFACE_RULE + " lays " + block);
        }
    }

    @ParameterizedTest
    @EnumSource(BuildingVarietal.class)
    void layNoObsidianEndStoneOrDioriteInABuilding(BuildingVarietal varietal) {
        assertFalse(NOT_LUNAR_PARTS.contains(varietal.footing().name()), varietal + " stands on "
                + varietal.footing());
        for (long seed : SEEDS) {
            for (int span : List.of(1, 3, 19)) {
                for (Block block : EldritchBuildings.design(varietal, seed, span)) {
                    assertFalse(NOT_LUNAR_PARTS.contains(block.part().name()), varietal + " seed " + seed + " lays "
                            + block);
                }
            }
        }
    }
}
