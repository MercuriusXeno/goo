package com.mercuriusxeno.goo.lab;

/**
 * The lunar ground a gallery entry generates on: its biome, the height its floor lies at, and the block the lunar
 * surface rule lays there, which floors the entry's plot. A surface ground's floor is the rule's top block in its biome;
 * an underground ground's floor is the block the rule lays on a cave floor at its depth.
 * decision lab-builds-a-lunar-gallery-of-every-structure-varietal
 *
 * @param biome   the biome, as its id
 * @param surface whether the floor is the biome's surface, over the preliminary surface
 * @param floorY  a height the floor lies at
 * @param floor   the floor block, in command syntax
 */
public record GalleryGround(String biome, boolean surface, int floorY, String floor) {

    /** The height a surface ground's floor is read at, over every underground band. */
    private static final int SURFACE_Y = 64;
    /** A height inside the warrens' band, y -64 to -33. */
    private static final int WARREN_Y = -48;
    /** The prefix every lunar biome's path carries. */
    private static final String LUNAR_PREFIX = "lunar_";

    /** The maria's basalt plains. */
    public static final GalleryGround MARIA = new GalleryGround("goo:lunar_maria", true, SURFACE_Y,
            "minecraft:basalt[axis=y]");
    /** The highlands' regolith. */
    public static final GalleryGround HIGHLANDS = new GalleryGround("goo:lunar_highlands", true, SURFACE_Y,
            "goo:regolith");
    /** The shadowed basins' breccia, where the surface noise lays no impact glass. */
    public static final GalleryGround SHADOWED_BASINS = new GalleryGround("goo:lunar_shadowed_basins", true, SURFACE_Y,
            "goo:breccia");
    /** The eldritch ground's end stone, where its patch noise lays no obsidian, anorthosite or diorite. */
    public static final GalleryGround ELDRITCH_GROUND = new GalleryGround("goo:lunar_eldritch_ground", true, SURFACE_Y,
            "minecraft:end_stone");
    /** The warrens' tunnel floor of sculk. */
    public static final GalleryGround WARRENS = new GalleryGround("goo:lunar_warrens", false, WARREN_Y,
            "minecraft:sculk");

    /**
     * The name a sign gives this ground: its biome's path past the lunar prefix.
     *
     * @return the ground's name
     */
    public String signName() {
        return biome.substring(biome.indexOf(LUNAR_PREFIX) + LUNAR_PREFIX.length()).replace('_', ' ');
    }
}
