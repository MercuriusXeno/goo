package com.mercuriusxeno.goo.block.alientech;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.Direction;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * The attenuator's multipart blockstate read from the classpath: the models it applies to a state, each with the
 * quarter turn it applies them at, and the model files themselves.
 */
final class AttenuatorBlockstate {

    private static final String BLOCKSTATE = "/assets/goo/blockstates/attenuator.json";
    private static final String MODEL_DIR = "/assets/goo/models/block/";
    private static final String TEXTURE_DIR = "/assets/goo/textures/";

    /** The four backs a placed attenuator holds. */
    static final List<Direction> BACKS = List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST);

    private AttenuatorBlockstate() {
    }

    /**
     * A model the blockstate applies, at the turn it applies it.
     *
     * @param model the model's id, as goo:block/name
     * @param y     the turn about the vertical, in degrees
     */
    record Applied(String model, int y) {
    }

    /**
     * The models the blockstate applies to one state.
     *
     * @param back        its back, the FACING it holds
     * @param amount      its amount
     * @param subtracting whether it subtracts
     * @param powered     whether its front is on
     * @return every model applied, in the blockstate's order
     */
    static List<Applied> appliedTo(Direction back, AttenuatorAmount amount, boolean subtracting, boolean powered) {
        Map<String, String> state = Map.of("facing", back.getSerializedName(), "amount", amount.getSerializedName(),
                "subtracting", Boolean.toString(subtracting), "powered", Boolean.toString(powered));
        List<Applied> applied = new ArrayList<>();
        for (JsonElement part : read(BLOCKSTATE).getAsJsonArray("multipart")) {
            JsonObject when = part.getAsJsonObject().getAsJsonObject("when");
            if (matches(when, state)) {
                JsonObject apply = part.getAsJsonObject().getAsJsonObject("apply");
                applied.add(new Applied(apply.get("model").getAsString(),
                        apply.has("y") ? apply.get("y").getAsInt() : 0));
            }
        }
        return applied;
    }

    /**
     * A model's file.
     *
     * @param model the model's id, as goo:block/name
     * @return its JSON
     */
    static JsonObject model(String model) {
        return read(MODEL_DIR + model.substring(model.indexOf('/') + 1) + ".json");
    }

    /**
     * A texture's path on the classpath.
     *
     * @param texture the texture's id, as goo:block/name
     * @return its path
     */
    static String texturePath(String texture) {
        return TEXTURE_DIR + texture.substring(texture.indexOf(':') + 1) + ".png";
    }

    private static boolean matches(JsonObject when, Map<String, String> state) {
        if (when == null) {
            return true;
        }
        return when.entrySet().stream().allMatch(condition -> Arrays.asList(
                condition.getValue().getAsString().split("\\|")).contains(state.get(condition.getKey())));
    }

    private static JsonObject read(String resource) {
        try (InputStream in = AttenuatorBlockstate.class.getResourceAsStream(resource)) {
            if (in == null) {
                throw new IllegalStateException(resource + " should be on the classpath");
            }
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
