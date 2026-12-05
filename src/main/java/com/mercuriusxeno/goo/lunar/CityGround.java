package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.lunar.EldritchCityPlan.EldritchGround;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeResolver;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import java.util.function.Predicate;

/**
 * The ground eldritch ground's city plans on: a column holds the city where its surface biome, read from the
 * generator's biome source at a height over every underground band, passes the city's biome test. The city's structure
 * and the ruin fields between its buildings read the same ground, so they agree on every lot. Maria's sites read their
 * ground through it the same way, tested by their own structure's biomes.
 * decision eldritch-ground-is-a-massive-field-of-alien-buildings
 * decision maria-hold-skylights-impact-sites-ruins-and-basalt-formations
 */
public final class CityGround {

    /** A column's biome is read at this height, over every underground band. */
    private static final int SURFACE_PROBE_Y = 64;

    private CityGround() {
    }

    /**
     * The ground a generator's biome source lays, tested by a biome test.
     *
     * @param generator   the chunk generator
     * @param randomState the world's random state, whose climate the biome source reads
     * @param city        the biomes the city stands in
     * @return the ground
     */
    public static EldritchGround of(ChunkGenerator generator, RandomState randomState,
            Predicate<Holder<Biome>> city) {
        Climate.Sampler climate = randomState.createClimateSampler(SamplerContext.EMPTY_UNCACHED);
        BiomeResolver biomes = generator.getBiomeSource().createResolver(climate);
        return (x, z) -> city.test(biomes.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(SURFACE_PROBE_Y),
                QuartPos.fromBlock(z)));
    }
}
