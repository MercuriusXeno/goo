package com.mercuriusxeno.goo.lunar;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.JsonOps;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.synth.Noise;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Lunar's biome source and the noises its climate reads, built from the shipped dimension and noise files on the
 * classpath with no registry: the source resolves a climate reading to a biome by the nearest parameter point, as the
 * dimension's multi noise source does.
 */
final class LunarBiomeSourceFixture {

    private static final String DATA = "/data/goo/";

    private LunarBiomeSourceFixture() {
    }

    /**
     * The JSON a shipped resource holds.
     *
     * @param path the resource's classpath path
     * @return its JSON object
     * @throws IOException where the resource cannot be read
     */
    static JsonObject resourceJson(String path) throws IOException {
        try (InputStream stream = LunarBiomeSourceFixture.class.getResourceAsStream(path)) {
            assertNotNull(stream, path + " is not on the classpath");
            return JsonParser.parseString(new String(stream.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    /**
     * The dimension's biome source, its entries read from lunar.json into the parameter list it resolves by.
     *
     * @return the parameter list, valued by biome id
     * @throws IOException where the dimension cannot be read
     */
    static Climate.ParameterList<String> biomeSource() throws IOException {
        List<Pair<Climate.ParameterPoint, String>> entries = new ArrayList<>();
        for (JsonElement entry : resourceJson(DATA + "dimension/lunar.json").getAsJsonObject("generator")
                .getAsJsonObject("biome_source").getAsJsonArray("biomes")) {
            JsonObject parameters = entry.getAsJsonObject().getAsJsonObject("parameters");
            entries.add(Pair.of(Climate.parameters(parameter(parameters, "temperature"),
                    parameter(parameters, "humidity"), parameter(parameters, "continentalness"),
                    parameter(parameters, "erosion"), parameter(parameters, "depth"), parameter(parameters, "weirdness"),
                    parameters.get("offset").getAsFloat()), entry.getAsJsonObject().get("biome").getAsString()));
        }
        return new Climate.ParameterList<>(entries);
    }

    /**
     * A shipped lunar noise, seeded from a fixed seed and its name.
     *
     * @param name the noise's file name under worldgen/noise
     * @param seed the seed
     * @return the seeded noise
     * @throws IOException where the noise cannot be read
     */
    static Noise lunarNoise(String name, long seed) throws IOException {
        NormalNoise noise = NormalNoise.DIRECT_CODEC.parse(JsonOps.INSTANCE,
                resourceJson(DATA + "worldgen/noise/" + name + ".json")).getOrThrow();
        return noise.create(RandomSource.create(seed + name.hashCode()));
    }

    private static Climate.Parameter parameter(JsonObject parameters, String name) {
        JsonElement range = parameters.get(name);
        return range.isJsonArray()
                ? Climate.Parameter.span(range.getAsJsonArray().get(0).getAsFloat(),
                        range.getAsJsonArray().get(1).getAsFloat())
                : Climate.Parameter.point(range.getAsFloat());
    }
}
