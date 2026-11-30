package com.mercuriusxeno.goo.block.alienstructure;

import java.util.Map;

/**
 * The lang key an alien look stack reads its name from, worked out from the block state the stack carries, so a test
 * reads the names without the game's registries.
 * decision alien-looks-read-the-names-i-submitted
 */
public final class AlienLookNames {

    /** Joins the block's key to the look's material and style, as lang keys join their parts. */
    private static final String KEY_SEPARATOR = ".";

    private AlienLookNames() {
    }

    /**
     * The lang key a stack of a block reads its name from: the block's key with the stack's material appended, and a
     * pillar's style after it, so block.goo.alien_pillar.earthen.fluted; a stack carrying no material reads the
     * block's own key, as a monolith marker's does.
     *
     * @param descriptionId the block's own lang key, such as block.goo.alien_stone
     * @param state         the block state properties the stack carries, empty where it carries none
     * @return the key naming the stack
     */
    public static String translationKey(String descriptionId, Map<String, String> state) {
        String material = state.get(AlienLooks.MATERIAL);
        if (material == null) {
            return descriptionId;
        }
        String style = state.get(AlienLooks.STYLE);
        String key = descriptionId + KEY_SEPARATOR + material;
        return style == null ? key : key + KEY_SEPARATOR + style;
    }
}
