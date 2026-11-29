package com.mercuriusxeno.goo.lunar;

import net.minecraft.core.Direction;
import java.util.ArrayList;
import java.util.List;

/**
 * The designs of eldritch ground's four huts, each laid out with its door facing south and its floor on the ground's
 * top, at offsets from the hut's origin: a dome hut, a stilt hut, a ruined hut and a row of huts. Each design names
 * the part every block plays, so the hut's look cuts each part from one material family by design and never rolls a
 * block; each varietal's parts make a block mix of its own. A test reads the designs without the game's registries.
 * decision eldritch-huts-come-as-dome-stilt-ruined-and-row
 * decision buildings-place-material-families-by-design-never-by-roll
 * decision eldritch-buildings-are-built-from-alien-structure-blocks
 */
public final class EldritchHuts {

    /** A dome hut's radius past its centre: 2 for a hut 5 across, 3 for one 7 across. */
    static final int SMALL_DOME_RADIUS = 2;
    static final int LARGE_DOME_RADIUS = 3;
    /** A dome's top course over its floor, tall enough to stand in under its shell. */
    static final int DOME_TOP = 4;
    /** A dome door's height over the floor: a low door, a player's height. */
    static final int DOOR_HEIGHT = 2;
    /** Half a block, which rounds a dome's shell to whole blocks. */
    private static final double HALF = 0.5;
    /** A square hut's reach past its centre: 5 across. */
    static final int HUT_REACH = 2;
    /** The stilt hut's platform course over the ground, and its walls' height over the platform. */
    static final int PLATFORM = 3;
    private static final int STILT_WALL_HEIGHT = 2;
    private static final int STILT_ROOF = PLATFORM + STILT_WALL_HEIGHT + 1;
    /** The ramp's foot lies this far south of the stilt hut's centre. */
    static final int RAMP_FOOT = 5;
    /** A row hut's walls' height over its floor, its roof the course above. */
    private static final int ROW_WALL_HEIGHT = 2;
    /** A row's huts stand this far apart, centre to centre: five across and a gap of one. */
    public static final int ROW_PITCH = 6;
    /** The path in front of a row lies this far south of its huts' centres. */
    public static final int ROW_PATH = 3;
    /** Every hut's highest course over its floor, which the hut clears the ground to. */
    static final int TOP = 6;
    /** The rows of the ruined hut's three courses, north to south, each read west to east. */
    private static final String[] RUIN_FLOOR = {"TTDTT", "TATTT", "TTTDT", "DTTTT", "TTTAT"};
    private static final String[] RUIN_LOW_WALL = {"WWW.W", "W..rW", "Wg...", "W...W", "WW.WW"};
    private static final String[] RUIN_HIGH_WALL = {"WW..W", "W....", ".....", "....W", "W...W"};
    private static final String[][] RUIN_COURSES = {RUIN_FLOOR, RUIN_LOW_WALL, RUIN_HIGH_WALL};

    private EldritchHuts() {
    }

    /**
     * The part a block of a hut plays: an alien part takes the material family its hut's look gives that part, a
     * ground part is its own block, the foundations and rubble eldritch ground is built on.
     */
    public enum Part {
        /** A plain alien stone wall. */
        WALL(true),
        /** An alien glyph, the trim a design marks with its walls' rune. */
        TRIM(true),
        /** An alien tile floor, ramp or path. */
        FLOOR(true),
        /** An upright alien pillar. */
        PILLAR(true),
        /** The hut's small alien cache. */
        CACHE(true),
        /** Open air inside the hut. */
        AIR(false),
        /** End stone rubble or footing. */
        END_STONE(false),
        /** Obsidian rubble or footing. */
        OBSIDIAN(false),
        /** Anorthosite rubble or footing. */
        ANORTHOSITE(false),
        /** Diorite rubble or footing. */
        DIORITE(false);

        private final boolean alien;

        Part(boolean alien) {
            this.alien = alien;
        }

        /**
         * Whether the part is an alien structure block, cut from a material family of its hut's look.
         *
         * @return true for walls, trim, floors, pillars and the cache
         */
        public boolean alien() {
            return alien;
        }
    }

    /**
     * One block of a hut's design, at an offset from its origin with its door facing south.
     *
     * @param dx   the offset east
     * @param dy   the offset up from the floor, the ground's top
     * @param dz   the offset south
     * @param part the part it plays
     */
    public record Block(int dx, int dy, int dz, Part part) {
    }

    /**
     * The design of one hut.
     *
     * @param varietal the varietal
     * @param seed     the building's seed, which sizes a dome
     * @param huts     how many huts a row holds; one for every other varietal
     * @return every block it lays, door facing south
     */
    public static List<Block> design(HutVarietal varietal, long seed, int huts) {
        return switch (varietal) {
            case DOME -> dome(domeRadius(seed));
            case STILT -> stilt();
            case RUINED -> ruined();
            case ROW -> row(huts);
        };
    }

    /**
     * A hut's design turned about its origin so its door, designed facing south, faces its own way.
     *
     * @param varietal the hut's varietal
     * @param door     the way its door faces
     * @param seed     the building's seed
     * @param huts     how many huts a row holds
     * @return every block it lays, turned
     */
    public static List<Block> turned(HutVarietal varietal, Direction door, long seed, int huts) {
        return design(varietal, seed, huts).stream().map(block -> turn(block, door)).toList();
    }

    private static Block turn(Block block, Direction door) {
        int dx = block.dx();
        int dz = block.dz();
        return switch (door) {
            case WEST -> new Block(-dz, block.dy(), dx, block.part());
            case NORTH -> new Block(-dx, block.dy(), -dz, block.part());
            case EAST -> new Block(dz, block.dy(), -dx, block.part());
            default -> block;
        };
    }

    /**
     * The block each varietal stands on, filling under its floor down to the ground.
     *
     * @param varietal the varietal
     * @return its footing
     */
    public static Part footing(HutVarietal varietal) {
        return switch (varietal) {
            case DOME -> Part.END_STONE;
            case STILT -> Part.OBSIDIAN;
            case RUINED -> Part.DIORITE;
            case ROW -> Part.ANORTHOSITE;
        };
    }

    /**
     * How far south of the origin the cell in front of a hut's door lies, where its path starts.
     *
     * @param varietal the varietal
     * @param seed     the building's seed, which sizes a dome
     * @return the distance south, door facing south
     */
    public static int doorFront(HutVarietal varietal, long seed) {
        return switch (varietal) {
            case DOME -> domeRadius(seed) + 1;
            case STILT -> RAMP_FOOT + 1;
            case RUINED -> HUT_REACH + 1;
            case ROW -> ROW_PATH;
        };
    }

    /**
     * A dome hut's radius: half of the domes are 5 across, half 7.
     *
     * @param seed the building's seed
     * @return the radius
     */
    static int domeRadius(long seed) {
        return (seed & 1L) == 0 ? SMALL_DOME_RADIUS : LARGE_DOME_RADIUS;
    }

    /**
     * A dome hut: a tile floor, a shell of plain stone over one room with a band of glyphs round its foot, a low door
     * in its south face and a cache against its back wall.
     *
     * @param radius the dome's radius past its centre
     * @return every block it lays
     */
    private static List<Block> dome(int radius) {
        List<Block> blocks = new ArrayList<>();
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                addDomeColumn(blocks, radius, dx, dz);
            }
        }
        blocks.replaceAll(block -> isCacheSpot(block, radius) ? new Block(block.dx(), block.dy(), block.dz(),
                Part.CACHE) : block);
        return blocks;
    }

    /**
     * Adds one column of a dome: its floor inside the dome's round, and each course of its shell or its room over it.
     *
     * @param blocks the dome's blocks so far
     * @param radius the dome's radius
     * @param dx     the column's offset east
     * @param dz     the column's offset south
     */
    private static void addDomeColumn(List<Block> blocks, int radius, int dx, int dz) {
        int across = dx * dx + dz * dz;
        double outer = radius + HALF;
        if (across <= outer * outer) {
            blocks.add(new Block(dx, 0, dz, Part.FLOOR));
        }
        for (int dy = 1; dy <= DOME_TOP; dy++) {
            double rise = (double) dy * radius / DOME_TOP;
            double reach = Math.sqrt(across + rise * rise);
            if (reach <= outer) {
                blocks.add(new Block(dx, dy, dz, domePart(reach <= radius - HALF, dx, dy, dz)));
            }
        }
    }

    private static Part domePart(boolean inside, int dx, int dy, int dz) {
        boolean door = dx == 0 && dz > 0 && dy <= DOOR_HEIGHT;
        if (inside || door) {
            return Part.AIR;
        }
        return dy == 1 ? Part.TRIM : Part.WALL;
    }

    private static boolean isCacheSpot(Block block, int radius) {
        return block.dx() == 0 && block.dy() == 1 && block.dz() == 1 - radius;
    }

    /**
     * A stilt hut: a square room of plain stone walls and roof on a tile platform, raised on four alien pillars, its
     * door reached from the south by a ramp of tile steps.
     *
     * @return every block it lays
     */
    private static List<Block> stilt() {
        List<Block> blocks = new ArrayList<>();
        for (int dx = -HUT_REACH; dx <= HUT_REACH; dx++) {
            for (int dz = -HUT_REACH; dz <= HUT_REACH; dz++) {
                addStiltColumn(blocks, dx, dz);
            }
        }
        for (int step = 1; step <= PLATFORM; step++) {
            for (int dy = 0; dy <= PLATFORM - step; dy++) {
                blocks.add(new Block(0, dy, HUT_REACH + step, Part.FLOOR));
            }
        }
        return blocks;
    }

    /**
     * Adds one column of a stilt hut: a pillar at a corner and open air elsewhere under the platform, the platform's
     * tile, the room's wall or air, and the roof.
     *
     * @param blocks the hut's blocks so far
     * @param dx     the column's offset east
     * @param dz     the column's offset south
     */
    private static void addStiltColumn(List<Block> blocks, int dx, int dz) {
        Part under = isCorner(dx, dz) ? Part.PILLAR : Part.AIR;
        if (under == Part.PILLAR) {
            blocks.add(new Block(dx, 0, dz, Part.PILLAR));
        }
        for (int dy = 1; dy < PLATFORM; dy++) {
            blocks.add(new Block(dx, dy, dz, under));
        }
        blocks.add(new Block(dx, PLATFORM, dz, Part.FLOOR));
        Part room = roomPart(dx, dz);
        for (int dy = PLATFORM + 1; dy < STILT_ROOF; dy++) {
            blocks.add(new Block(dx, dy, dz, room));
        }
        blocks.add(new Block(dx, STILT_ROOF, dz, Part.WALL));
    }

    /**
     * What a square hut's room stands on a column: wall round its rim, air inside and in its south door.
     *
     * @param dx the column's offset east of the hut's centre
     * @param dz the column's offset south
     * @return the wall or the air
     */
    private static Part roomPart(int dx, int dz) {
        boolean door = dx == 0 && dz == HUT_REACH;
        return isRim(dx, dz) && !door ? Part.WALL : Part.AIR;
    }

    private static boolean isCorner(int dx, int dz) {
        return Math.abs(dx) == HUT_REACH && Math.abs(dz) == HUT_REACH;
    }

    private static boolean isRim(int dx, int dz) {
        return Math.abs(dx) == HUT_REACH || Math.abs(dz) == HUT_REACH;
    }

    /**
     * A ruined hut: a square of broken plain stone walls standing one and two courses high on a cracked tile floor
     * patched with rubble, open to the sky, a fallen glyph and a lump of rubble lying inside.
     *
     * @return every block it lays
     */
    private static List<Block> ruined() {
        List<Block> blocks = new ArrayList<>();
        for (int course = 0; course < RUIN_COURSES.length; course++) {
            addRuinCourse(blocks, course, RUIN_COURSES[course]);
        }
        for (int dy = RUIN_COURSES.length; dy <= TOP; dy++) {
            for (int dx = -HUT_REACH; dx <= HUT_REACH; dx++) {
                for (int dz = -HUT_REACH; dz <= HUT_REACH; dz++) {
                    blocks.add(new Block(dx, dy, dz, Part.AIR));
                }
            }
        }
        return blocks;
    }

    /**
     * Adds one course of the ruined hut from its rows, north to south, each read west to east.
     *
     * @param blocks the hut's blocks so far
     * @param course the course, up from the floor
     * @param rows   the course's rows
     */
    private static void addRuinCourse(List<Block> blocks, int course, String[] rows) {
        for (int row = 0; row < rows.length; row++) {
            for (int column = 0; column < rows[row].length(); column++) {
                blocks.add(new Block(column - HUT_REACH, course, row - HUT_REACH, ruinPart(rows[row].charAt(column))));
            }
        }
    }

    private static Part ruinPart(char mark) {
        return switch (mark) {
            case 'T' -> Part.FLOOR;
            case 'D', 'r' -> Part.DIORITE;
            case 'A' -> Part.ANORTHOSITE;
            case 'W' -> Part.WALL;
            case 'g' -> Part.TRIM;
            default -> Part.AIR;
        };
    }

    /**
     * A row of huts: square huts of plain stone walls under glyph roofs, side by side a block apart, their doors
     * facing south onto a tile path running the row's length.
     *
     * @param huts how many huts the row holds
     * @return every block it lays
     */
    private static List<Block> row(int huts) {
        List<Block> blocks = new ArrayList<>();
        for (int hut = 0; hut < huts; hut++) {
            for (int dx = -HUT_REACH; dx <= HUT_REACH; dx++) {
                for (int dz = -HUT_REACH; dz <= HUT_REACH; dz++) {
                    addRowHutColumn(blocks, hut * ROW_PITCH + dx, dz, roomPart(dx, dz));
                }
            }
        }
        for (int dx = -HUT_REACH; dx <= (huts - 1) * ROW_PITCH + HUT_REACH; dx++) {
            for (int dz = HUT_REACH + 1; dz <= ROW_PATH; dz++) {
                blocks.add(new Block(dx, 0, dz, Part.FLOOR));
            }
        }
        return blocks;
    }

    private static void addRowHutColumn(List<Block> blocks, int dx, int dz, Part room) {
        blocks.add(new Block(dx, 0, dz, Part.FLOOR));
        for (int dy = 1; dy <= ROW_WALL_HEIGHT; dy++) {
            blocks.add(new Block(dx, dy, dz, room));
        }
        blocks.add(new Block(dx, ROW_WALL_HEIGHT + 1, dz, Part.TRIM));
    }
}
