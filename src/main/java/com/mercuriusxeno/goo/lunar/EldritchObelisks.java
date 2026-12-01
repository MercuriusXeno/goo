package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.lunar.EldritchBuildings.Block;
import com.mercuriusxeno.goo.lunar.EldritchBuildings.Part;
import java.util.ArrayList;
import java.util.List;

/**
 * The designs of eldritch ground's four obelisks, each laid out facing south with its foot on the ground's top, at
 * offsets from the obelisk's origin: a needle, a broken obelisk, an obelisk ring and a humming obelisk.
 * decision eldritch-obelisks-come-as-needle-broken-ring-and-humming
 */
public final class EldritchObelisks {

    /** A needle stands 12 to 20 blocks high, its seed setting where. */
    public static final int SHORTEST_NEEDLE = 12;
    public static final int TALLEST_NEEDLE = 20;
    /** A needle's plinth, a base and a short obelisk reach a block round their centre: three by three. */
    private static final int NARROW = 1;
    /** A needle's plinth of obsidian, two courses of three by three. */
    static final int PLINTH_COURSES = 2;
    /** A needle's shaft tapers: three by three for its first courses, a cross for its next, then one block wide. */
    private static final int SQUARE_COURSES = 3;
    private static final int CROSS_COURSES = 4;
    /** The broken obelisk's stump stands this high over its plinth. */
    private static final int STUMP_TOP = 4;
    /** The broken obelisk's fallen sections lie from a block under the ground to a block over it. */
    static final int BURIED = -1;
    private static final int SECTION_LENGTH = 3;
    private static final int FIRST_SECTION_EAST = 2;
    private static final int SECOND_SECTION_SOUTH = 3;
    /** The obelisk ring's short obelisks stand this far from its centre, this tall. */
    static final int RING_REACH = 3;
    private static final int SHORT_OBELISK_TOP = 3;
    /** The ring's sunken centre: its floor two blocks down, what it holds a block down. */
    static final int PIT_FLOOR = -2;
    static final int PIT_HOLDS = -1;
    /** The humming obelisk's base of plain stone, three courses high over its plinth, and its shaft's top. */
    private static final int BASE_TOP = 3;
    private static final int HUMMING_TOP = 9;
    /** Each obelisk's front, where its path starts, south of its origin. */
    private static final int NARROW_FRONT = 2;
    private static final int BROKEN_FRONT = SECOND_SECTION_SOUTH + 1;
    private static final int RING_FRONT = RING_REACH + 1;
    /** Rolls a needle's height apart from the rest of its building's rolls. */
    private static final long NEEDLE_HEIGHT = 0x9FB21C651E98DF25L;

    private EldritchObelisks() {
    }

    /**
     * The design of one obelisk.
     *
     * @param varietal the obelisk's varietal
     * @param seed     the building's seed, which sets a needle's height and what a ring holds
     * @return every block it lays, facing south
     */
    static List<Block> design(BuildingVarietal varietal, long seed) {
        return switch (varietal) {
            case NEEDLE -> needle(needleHeight(seed));
            case BROKEN -> broken();
            case RING -> ring(ringHoldsMarker(seed));
            default -> humming();
        };
    }

    /**
     * How far south of an obelisk's origin the cell in front of it lies, where its path starts.
     *
     * @param varietal the obelisk's varietal
     * @return the distance south, facing south
     */
    static int front(BuildingVarietal varietal) {
        return switch (varietal) {
            case BROKEN -> BROKEN_FRONT;
            case RING -> RING_FRONT;
            default -> NARROW_FRONT;
        };
    }

    /**
     * A needle's height over the ground's top, its top course included: 12 to 20 blocks.
     *
     * @param seed the building's seed
     * @return the height
     */
    public static int needleHeight(long seed) {
        int span = TALLEST_NEEDLE - SHORTEST_NEEDLE + 1;
        return SHORTEST_NEEDLE + (int) Math.floorMod(EldritchCityPlan.mix(seed ^ NEEDLE_HEIGHT, 0, 0), (long) span);
    }

    /**
     * Whether an obelisk ring's sunken centre holds a monolith marker rather than a cache: half the rings do.
     *
     * @param seed the building's seed
     * @return true where it holds a marker
     */
    public static boolean ringHoldsMarker(long seed) {
        return (seed & 1L) == 0L;
    }

    /**
     * A needle: an obsidian plinth, and a shaft of capped stone tapering from three by three through a cross to a
     * single block, its top course as high as the needle stands.
     *
     * @param height the needle's height over the ground's top
     * @return every block it lays
     */
    private static List<Block> needle(int height) {
        List<Block> blocks = new ArrayList<>();
        for (int dy = 0; dy < PLINTH_COURSES; dy++) {
            blocks.addAll(square(dy, Part.OBSIDIAN));
        }
        for (int dy = PLINTH_COURSES; dy < height; dy++) {
            int course = dy - PLINTH_COURSES;
            if (course < SQUARE_COURSES) {
                blocks.addAll(square(dy, Part.TRIM));
            } else if (course < SQUARE_COURSES + CROSS_COURSES) {
                blocks.addAll(cross(dy));
            } else {
                blocks.add(new Block(0, dy, 0, Part.TRIM));
            }
        }
        return blocks;
    }

    /**
     * A broken obelisk: its stump of capped stone standing on an obsidian plinth, two fallen sections of its shaft lying
     * half buried beside it.
     *
     * @return every block it lays
     */
    private static List<Block> broken() {
        List<Block> blocks = square(0, Part.OBSIDIAN);
        for (int dy = 1; dy <= STUMP_TOP; dy++) {
            blocks.add(new Block(0, dy, 0, Part.TRIM));
        }
        for (int along = 0; along < SECTION_LENGTH; along++) {
            for (int dy = BURIED; dy <= 1; dy++) {
                blocks.add(new Block(FIRST_SECTION_EAST + along, dy, 0, Part.TRIM));
                blocks.add(new Block(-along, dy, SECOND_SECTION_SOUTH, Part.TRIM));
            }
        }
        return blocks;
    }

    /**
     * An obelisk ring: four short obelisks of capped stone on obsidian feet round a sunken centre, a tile pit whose heart
     * holds a monolith marker or a cache.
     *
     * @param marker whether the centre holds a marker rather than a cache
     * @return every block it lays
     */
    private static List<Block> ring(boolean marker) {
        List<Block> blocks = new ArrayList<>();
        addShortObelisk(blocks, RING_REACH, 0);
        addShortObelisk(blocks, -RING_REACH, 0);
        addShortObelisk(blocks, 0, RING_REACH);
        addShortObelisk(blocks, 0, -RING_REACH);
        for (Block floor : square(PIT_FLOOR, Part.FLOOR)) {
            blocks.add(floor);
            boolean heart = floor.dx() == 0 && floor.dz() == 0;
            blocks.add(new Block(floor.dx(), PIT_HOLDS, floor.dz(), heart ? centre(marker) : Part.AIR));
            blocks.add(new Block(floor.dx(), 0, floor.dz(), Part.AIR));
        }
        return blocks;
    }

    private static void addShortObelisk(List<Block> blocks, int dx, int dz) {
        blocks.add(new Block(dx, 0, dz, Part.OBSIDIAN));
        for (int dy = 1; dy <= SHORT_OBELISK_TOP; dy++) {
            blocks.add(new Block(dx, dy, dz, Part.TRIM));
        }
    }

    private static Part centre(boolean marker) {
        return marker ? Part.MARKER : Part.CACHE;
    }

    /**
     * A humming obelisk: a base of plain stone on an obsidian plinth, a light beacon glowing out of a recess in the base's
     * south face, and a shaft of capped stone rising over it.
     *
     * @return every block it lays
     */
    private static List<Block> humming() {
        List<Block> blocks = square(0, Part.OBSIDIAN);
        for (int dy = 1; dy <= BASE_TOP; dy++) {
            square(dy, Part.WALL).forEach(block -> blocks.add(isRecess(block) ? new Block(block.dx(), block.dy(),
                    block.dz(), Part.BEACON) : block));
        }
        for (int dy = BASE_TOP + 1; dy <= HUMMING_TOP; dy++) {
            blocks.add(new Block(0, dy, 0, Part.TRIM));
        }
        return blocks;
    }

    private static boolean isRecess(Block block) {
        return block.dx() == 0 && block.dz() == NARROW && block.dy() == 1;
    }

    private static List<Block> square(int dy, Part part) {
        List<Block> blocks = new ArrayList<>();
        for (int dx = -NARROW; dx <= NARROW; dx++) {
            for (int dz = -NARROW; dz <= NARROW; dz++) {
                blocks.add(new Block(dx, dy, dz, part));
            }
        }
        return blocks;
    }

    private static List<Block> cross(int dy) {
        return List.of(new Block(0, dy, 0, Part.TRIM), new Block(NARROW, dy, 0, Part.TRIM),
                new Block(-NARROW, dy, 0, Part.TRIM), new Block(0, dy, NARROW, Part.TRIM), new Block(0, dy, -NARROW, Part.TRIM));
    }
}
