package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.lunar.EldritchBuildings.Block;
import com.mercuriusxeno.goo.lunar.EldritchBuildings.Part;
import java.util.ArrayList;
import java.util.List;

/**
 * The designs of eldritch ground's four shrines, each laid out facing south with its floor on the ground's top, at
 * offsets from the shrine's origin: an altar shrine, a sunken shrine, a monolith shrine and a roofed shrine.
 * decision eldritch-shrines-come-as-altar-sunken-monolith-and-roofed
 * decision eldritch-buildings-hold-loot-and-alien-tech-in-place
 */
public final class EldritchShrines {

    /** A square shrine's reach past its centre: 5 across. */
    static final int REACH = 2;
    /** The altar stands a block over the platform, what it holds a block over that. */
    static final int ALTAR_TOP = 1;
    static final int ON_THE_ALTAR = 2;
    /** The altar's two short pillars stand two blocks high. */
    private static final int PILLAR_HEIGHT = 2;
    /** The sunken shrine's chamber floor, its chamber's lowest open course, and the chamber's back row. */
    static final int CHAMBER_FLOOR = -4;
    private static final int CHAMBER_BOTTOM = -3;
    static final int CHAMBER_BACK = -2;
    /** The sunken shrine's back wall, and the south end of its stair. */
    private static final int BACK_WALL = -3;
    private static final int STAIR_END = 3;
    /** The roofed shrine's canopy course, over its pillars. */
    static final int CANOPY = 4;
    /** The monolith shrine's ring of glyphs reaches a block round its marker. */
    private static final int RING = 1;
    /** Each shrine's front, where its path starts, south of its origin. */
    private static final int SQUARE_FRONT = REACH + 1;
    private static final int SUNKEN_FRONT = STAIR_END + 1;
    private static final int MONOLITH_FRONT = RING + 1;
    /** The seed's bit that sets an altar holding alien tech rather than a cache. */
    private static final int ALTAR_BIT = 1;

    private EldritchShrines() {
    }

    /**
     * The design of one shrine.
     *
     * @param varietal the shrine's varietal
     * @param seed     the building's seed, which sets what an altar holds
     * @return every block it lays, facing south
     */
    static List<Block> design(BuildingVarietal varietal, long seed) {
        return switch (varietal) {
            case ALTAR -> altar(holdsTech(seed));
            case SUNKEN -> sunken();
            case MONOLITH -> monolith();
            default -> roofed();
        };
    }

    /**
     * How far south of a shrine's origin the cell in front of it lies, where its path starts.
     *
     * @param varietal the shrine's varietal
     * @return the distance south, facing south
     */
    static int front(BuildingVarietal varietal) {
        return switch (varietal) {
            case SUNKEN -> SUNKEN_FRONT;
            case MONOLITH -> MONOLITH_FRONT;
            default -> SQUARE_FRONT;
        };
    }

    /**
     * Whether an altar shrine's altar holds alien tech rather than a cache: half the altars do.
     *
     * @param seed the building's seed
     * @return true where the altar holds tech
     */
    public static boolean holdsTech(long seed) {
        return (seed >>> ALTAR_BIT & 1L) == 1L;
    }

    /**
     * An altar shrine: an open platform of glyphs, an altar of plain stone at its centre holding a cache or alien tech,
     * framed by two short pillars east and west.
     *
     * @param tech whether the altar holds alien tech rather than a cache
     * @return every block it lays
     */
    private static List<Block> altar(boolean tech) {
        List<Block> blocks = square(0, Part.TRIM);
        blocks.add(new Block(0, ALTAR_TOP, 0, Part.WALL));
        blocks.add(new Block(0, ON_THE_ALTAR, 0, tech ? Part.TECH : Part.CACHE));
        for (int dy = 1; dy <= PILLAR_HEIGHT; dy++) {
            blocks.add(new Block(-REACH, dy, 0, Part.PILLAR));
            blocks.add(new Block(REACH, dy, 0, Part.PILLAR));
        }
        return blocks;
    }

    /**
     * A sunken shrine: a pit chamber walled in plain stone, its tile floor four blocks down and a cache at its back,
     * reached by a stair of tile steps down from the south, a rim of glyphs round its mouth at the ground.
     *
     * @return every block it lays
     */
    private static List<Block> sunken() {
        List<Block> blocks = new ArrayList<>();
        for (int dx = -REACH; dx <= REACH; dx++) {
            for (int dz = BACK_WALL; dz <= STAIR_END; dz++) {
                addSunkenColumn(blocks, dx, dz);
            }
        }
        blocks.add(new Block(0, CHAMBER_BOTTOM, CHAMBER_BACK, Part.CACHE));
        return blocks;
    }

    /**
     * Adds one column of the sunken shrine: the chamber's, the stair's, or a wall's under its glyph rim.
     *
     * @param blocks the shrine's blocks so far
     * @param dx     the column's offset east
     * @param dz     the column's offset south
     */
    private static void addSunkenColumn(List<Block> blocks, int dx, int dz) {
        if (inChamber(dx, dz)) {
            blocks.add(new Block(dx, CHAMBER_FLOOR, dz, Part.FLOOR));
            addOpen(blocks, dx, dz, CHAMBER_BOTTOM);
        } else if (dx == 0 && dz > 0) {
            addStep(blocks, dz);
        } else if (Math.abs(dx) < REACH || dz <= 0) {
            addWall(blocks, dx, dz);
        }
    }

    private static boolean inChamber(int dx, int dz) {
        return Math.abs(dx) < REACH && dz > BACK_WALL && dz <= 0;
    }

    /**
     * Adds one step of the sunken shrine's stair, a block higher each block south, open to the sky over it.
     *
     * @param blocks the shrine's blocks so far
     * @param dz     the step's offset south
     */
    private static void addStep(List<Block> blocks, int dz) {
        int step = CHAMBER_BOTTOM + dz - 1;
        for (int dy = CHAMBER_FLOOR; dy <= step; dy++) {
            blocks.add(new Block(0, dy, dz, Part.FLOOR));
        }
        addOpen(blocks, 0, dz, step + 1);
    }

    private static void addWall(List<Block> blocks, int dx, int dz) {
        for (int dy = CHAMBER_FLOOR; dy < 0; dy++) {
            blocks.add(new Block(dx, dy, dz, Part.WALL));
        }
        blocks.add(new Block(dx, 0, dz, Part.TRIM));
    }

    private static void addOpen(List<Block> blocks, int dx, int dz, int from) {
        for (int dy = from; dy <= 0; dy++) {
            blocks.add(new Block(dx, dy, dz, Part.AIR));
        }
    }

    /**
     * A monolith shrine: a monolith marker standing on a plain stone base, a ring of glyphs laid round it.
     *
     * @return every block it lays
     */
    private static List<Block> monolith() {
        List<Block> blocks = new ArrayList<>();
        for (int dx = -RING; dx <= RING; dx++) {
            for (int dz = -RING; dz <= RING; dz++) {
                blocks.add(new Block(dx, 0, dz, dx == 0 && dz == 0 ? Part.WALL : Part.TRIM));
            }
        }
        blocks.add(new Block(0, 1, 0, Part.MARKER));
        return blocks;
    }

    /**
     * A roofed shrine: a tile floor, four alien pillars at its corners holding up a tile canopy, a cache at its heart.
     *
     * @return every block it lays
     */
    private static List<Block> roofed() {
        List<Block> blocks = square(0, Part.FLOOR);
        blocks.addAll(square(CANOPY, Part.FLOOR));
        for (int dx = -REACH; dx <= REACH; dx += REACH + REACH) {
            for (int dz = -REACH; dz <= REACH; dz += REACH + REACH) {
                for (int dy = 1; dy < CANOPY; dy++) {
                    blocks.add(new Block(dx, dy, dz, Part.PILLAR));
                }
            }
        }
        blocks.add(new Block(0, 1, 0, Part.CACHE));
        return blocks;
    }

    private static List<Block> square(int dy, Part part) {
        List<Block> blocks = new ArrayList<>();
        for (int dx = -REACH; dx <= REACH; dx++) {
            for (int dz = -REACH; dz <= REACH; dz++) {
                blocks.add(new Block(dx, dy, dz, part));
            }
        }
        return blocks;
    }
}
