package com.mercuriusxeno.goo.gametest;

import com.mercuriusxeno.goo.Goo;
import com.mercuriusxeno.goo.lunar.Lunar;
import com.mercuriusxeno.goo.lunar.LunarDepths;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Gametests for redstone ore on the moon: chunks generated deep in each of goo:lunar's four surface biomes hold
 * minecraft:redstone_ore under the surface, in the stone of each surface biome and of the warrens under them.
 * decision redstone-ore-veins-the-lunar-rock
 */
@RegistersGameTests
public final class LunarRedstoneOreTests {
    private static final String LUNAR_STONE_HOLDS_REDSTONE_ORE_IN_EVERY_BIOME =
            "lunar_stone_holds_redstone_ore_in_every_biome";

    private static final ResourceKey<Biome> WARRENS = ResourceKey.create(Registries.BIOME,
            Identifier.fromNamespaceAndPath(Goo.MODID, "lunar_warrens"));
    /** The chunks each way of a biome's spot scanned for ore. */
    private static final int CHUNK_REACH = 1;
    /** The lowest course scanned, the sea zone's top, where the moon's stone over the iron sea begins. */
    private static final int LOWEST = LunarDepths.SEA_ZONE_TOP_Y;
    /** The highest course scanned, the shallow zone's top, under every surface. */
    private static final int HIGHEST = LunarDepths.SHALLOW_ZONE_TOP_Y;

    private static final String LUNAR_REQUIRED = "The server should hold goo:lunar";
    private static final String NO_SPOT = "No spot within the search lies deep in %s";
    private static final String NO_ORE = "Lunar's stone between y %d and %d should hold redstone ore in every lunar"
            + " biome, holds it in %s alone";

    private LunarRedstoneOreTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, LUNAR_STONE_HOLDS_REDSTONE_ORE_IN_EVERY_BIOME,
                LunarRedstoneOreTests::lunarStoneHoldsRedstoneOreInEveryBiome);
    }

    /**
     * Generates the chunks round a spot deep in each lunar surface biome and reads every block from the sea zone's
     * top up through the shallow zone, under every surface: redstone ore stands in blocks the biome source places in
     * each of the four surface biomes and in the warrens.
     *
     * @param helper the gametest helper
     */
    public static void lunarStoneHoldsRedstoneOreInEveryBiome(GameTestHelper helper) {
        ServerLevel lunar = helper.getLevel().getServer().getLevel(Lunar.LEVEL);
        helper.assertTrue(lunar != null, LUNAR_REQUIRED);
        Set<ResourceKey<Biome>> holding = new HashSet<>();
        for (ResourceKey<Biome> biome : LunarSurfaceBiomes.ALL) {
            BlockPos spot = LunarSurfaceBiomes.spotIn(lunar, biome);
            helper.assertTrue(spot != null, String.format(NO_SPOT, biome.identifier()));
            collectBiomesHoldingOre(lunar, spot.getX() >> 4, spot.getZ() >> 4, holding);
        }
        List<ResourceKey<Biome>> every = new ArrayList<>(LunarSurfaceBiomes.ALL);
        every.add(WARRENS);
        helper.assertTrue(holding.containsAll(every), String.format(NO_ORE, LOWEST, HIGHEST,
                holding.stream().map(key -> key.identifier().toString()).sorted().toList()));
        helper.succeed();
    }

    private static void collectBiomesHoldingOre(ServerLevel lunar, int centerX, int centerZ,
                                                Set<ResourceKey<Biome>> holding) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int chunkX = centerX - CHUNK_REACH; chunkX <= centerX + CHUNK_REACH; chunkX++) {
            for (int chunkZ = centerZ - CHUNK_REACH; chunkZ <= centerZ + CHUNK_REACH; chunkZ++) {
                lunar.getChunk(chunkX, chunkZ);
                for (int x = chunkX * 16; x < chunkX * 16 + 16; x++) {
                    for (int z = chunkZ * 16; z < chunkZ * 16 + 16; z++) {
                        for (int y = LOWEST; y <= HIGHEST; y++) {
                            if (lunar.getBlockState(at.set(x, y, z)).is(Blocks.REDSTONE_ORE)) {
                                lunar.getBiome(at).unwrapKey().ifPresent(holding::add);
                            }
                        }
                    }
                }
            }
        }
    }
}
