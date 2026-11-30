package com.mercuriusxeno.goo.lunar;

import net.minecraft.core.Direction;
import java.util.List;

/**
 * The designs of eldritch ground's buildings, each laid out facing south with its floor on the ground's top, at offsets
 * from the building's origin, drawn from its family's designs: the huts', the shrines', the obelisks' and the bunkers'. Each design names the part
 * every block plays, so the building's look cuts each part from one material family by design and never rolls a block,
 * and each varietal's parts make a block mix of its own. A test reads the designs without the game's registries.
 * decision buildings-place-material-families-by-design-never-by-roll
 * decision eldritch-buildings-are-built-from-alien-structure-blocks
 */
public final class EldritchBuildings {

    /** The least a building clears the ground to over its floor, past its own highest course. */
    static final int TOP = 6;

    private EldritchBuildings() {
    }

    /**
     * The part a block of a building plays: an alien part takes the material family its building's look gives that
     * part; every other part is its own block: open air, the foundations and rubble eldritch ground is built on, a
     * monolith marker, or alien tech.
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
        /** The building's small alien cache. */
        CACHE(true),
        /** An alien cache rolling the large eldritch cache table, for the big buildings. */
        LARGE_CACHE(true),
        /** Open air inside the building. */
        AIR(false),
        /** End stone rubble or footing. */
        END_STONE(false),
        /** Obsidian rubble or footing. */
        OBSIDIAN(false),
        /** Anorthosite rubble or footing. */
        ANORTHOSITE(false),
        /** Diorite rubble or footing. */
        DIORITE(false),
        /** A monolith marker standing upright. */
        MARKER(false),
        /** One alien tech block, the one its building's look draws, standing switched on. */
        TECH(false),
        /** A light beacon, standing switched on. */
        BEACON(false),
        /** A ladder up a wall, facing the building's front. */
        LADDER(false);

        private final boolean alien;

        Part(boolean alien) {
            this.alien = alien;
        }

        /**
         * Whether the part is an alien structure block, cut from a material family of its building's look.
         *
         * @return true for walls, trim, floors, pillars and the cache
         */
        public boolean alien() {
            return alien;
        }
    }

    /**
     * One block of a building's design, at an offset from its origin facing south.
     *
     * @param dx   the offset east
     * @param dy   the offset up from the floor, the ground's top
     * @param dz   the offset south
     * @param part the part it plays
     */
    public record Block(int dx, int dy, int dz, Part part) {
    }

    /**
     * The design of one building.
     *
     * @param varietal the varietal
     * @param seed     the building's seed, which sizes and fills it
     * @param huts     how many huts a row holds; one for every other varietal
     * @return every block it lays, facing south
     */
    public static List<Block> design(BuildingVarietal varietal, long seed, int huts) {
        return switch (varietal.family()) {
            case SHRINE -> EldritchShrines.design(varietal, seed);
            case OBELISK -> EldritchObelisks.design(varietal, seed);
            case BUNKER -> EldritchBunkers.design(varietal, seed);
            case SPIRE -> EldritchSpires.design(varietal, seed);
            case WAREHOUSE -> EldritchWarehouses.design(varietal);
            default -> EldritchHuts.design(varietal, seed, huts);
        };
    }

    /**
     * A building's design turned about its origin so its front, designed facing south, faces its own way.
     *
     * @param varietal the building's varietal
     * @param door     the way its front faces
     * @param seed     the building's seed
     * @param huts     how many huts a row holds
     * @return every block it lays, turned
     */
    public static List<Block> turned(BuildingVarietal varietal, Direction door, long seed, int huts) {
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
     * How far south of the origin the cell in front of a building lies, where its path starts.
     *
     * @param varietal the varietal
     * @param seed     the building's seed, which sizes a dome
     * @return the distance south, facing south
     */
    public static int doorFront(BuildingVarietal varietal, long seed) {
        return switch (varietal.family()) {
            case SHRINE -> EldritchShrines.front(varietal);
            case OBELISK -> EldritchObelisks.front(varietal);
            case BUNKER -> EldritchBunkers.front(varietal);
            case SPIRE -> EldritchSpires.front();
            case WAREHOUSE -> EldritchWarehouses.front(varietal);
            default -> EldritchHuts.doorFront(varietal, seed);
        };
    }
}
