package com.mercuriusxeno.goo.block.alienstructure;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Every look the alien structure blocks carry, as the block state properties each look's stack places: the creative
 * tab lists one stack per look from here, and a test reads the looks without the game's registries.
 * decision alien-looks-are-block-states-never-separate-blocks
 */
public final class AlienLooks {

    /** The material state's name on every alien structure block. */
    public static final String MATERIAL = "material";
    /** The carving style state's name on alien_pillar. */
    public static final String STYLE = "style";

    /** The material an alien structure block wears in its default state. */
    public static final AlienMaterial DEFAULT_MATERIAL = AlienMaterial.GLAZED;
    /** The carving style an alien pillar wears in its default state. */
    public static final PillarStyle DEFAULT_STYLE = PillarStyle.FLUTED;

    private AlienLooks() {
    }

    /**
     * The look alien_stone, alien_glyph, alien_tile and alien_facing show and place from a stack carrying none.
     * decision alien-looks-read-the-names-i-submitted
     *
     * @return the default state's look
     */
    public static Map<String, String> defaultMaterialLook() {
        return Map.of(MATERIAL, DEFAULT_MATERIAL.getSerializedName());
    }

    /**
     * The look alien_pillar shows and places from a stack carrying none.
     * decision alien-looks-read-the-names-i-submitted
     *
     * @return the default state's look
     */
    public static Map<String, String> defaultPillarLook() {
        Map<String, String> look = new LinkedHashMap<>();
        look.put(MATERIAL, DEFAULT_MATERIAL.getSerializedName());
        look.put(STYLE, DEFAULT_STYLE.getSerializedName());
        return look;
    }

    /**
     * The looks of alien_stone and alien_tile: one per material.
     *
     * @return each look's state properties
     */
    public static List<Map<String, String>> materialLooks() {
        List<Map<String, String>> looks = new ArrayList<>();
        for (AlienMaterial material : AlienMaterial.values()) {
            looks.add(Map.of(MATERIAL, material.getSerializedName()));
        }
        return looks;
    }

    /**
     * The materials alien_facing is cut from: the nine whose stone was redrawn as a flat filler, every material but
     * Lustrous, whose stone stayed as it was.
     * decision nine-alien-stones-are-redrawn-as-flat-fillers
     *
     * @param material the material
     * @return whether a Facing is cut from it
     */
    public static boolean isFacingMaterial(AlienMaterial material) {
        return material != AlienMaterial.IRIDESCENT;
    }

    /**
     * The looks of alien_facing: one per material its state holds.
     * decision nine-alien-stones-are-redrawn-as-flat-fillers
     *
     * @return each look's state properties
     */
    public static List<Map<String, String>> facingLooks() {
        List<Map<String, String>> looks = new ArrayList<>();
        for (AlienMaterial material : AlienMaterial.values()) {
            if (isFacingMaterial(material)) {
                looks.add(Map.of(MATERIAL, material.getSerializedName()));
            }
        }
        return looks;
    }

    /**
     * The looks of alien_glyph: one per material, each material bearing its own rune.
     * decision alien-looks-are-block-states-never-separate-blocks
     *
     * @return each look's state properties
     */
    public static List<Map<String, String>> glyphLooks() {
        return materialLooks();
    }

    /**
     * The looks of alien_pillar: one per material and carving style.
     *
     * @return each look's state properties
     */
    public static List<Map<String, String>> pillarLooks() {
        List<Map<String, String>> looks = new ArrayList<>();
        for (AlienMaterial material : AlienMaterial.values()) {
            for (PillarStyle style : PillarStyle.values()) {
                Map<String, String> look = new LinkedHashMap<>();
                look.put(MATERIAL, material.getSerializedName());
                look.put(STYLE, style.getSerializedName());
                looks.add(look);
            }
        }
        return looks;
    }
}
