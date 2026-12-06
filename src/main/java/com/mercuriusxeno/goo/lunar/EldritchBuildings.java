package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.lunar.BuildingVarietal.Family;
import net.minecraft.core.Direction;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The designs of eldritch ground's buildings, each laid out facing south with its floor on the ground's top, at offsets
 * from the building's origin, drawn from its family's designs. Each design names the part every block plays, so the
 * building's look cuts each part from one material family by design and never rolls a block, and each varietal's parts
 * make a block mix of its own. A test reads the designs without the game's registries.
 * decision buildings-place-material-families-by-design-never-by-roll
 * decision eldritch-buildings-are-built-from-alien-structure-blocks
 */
public final class EldritchBuildings {

    /** The least a building clears the ground to over its floor, past its own highest course. */
    static final int TOP = 6;

    /** Each family's designs. */
    private static final Map<Family, Designs> DESIGNS = new EnumMap<>(Map.ofEntries(
            Map.entry(Family.HUT, EldritchHuts::design),
            Map.entry(Family.SHRINE, (varietal, seed, span) -> EldritchShrines.design(varietal, seed)),
            Map.entry(Family.OBELISK, (varietal, seed, span) -> EldritchObelisks.design(varietal, seed)),
            Map.entry(Family.BUNKER, (varietal, seed, span) -> EldritchBunkers.design(varietal, seed)),
            Map.entry(Family.SPIRE, (varietal, seed, span) -> EldritchSpires.design(varietal, seed)),
            Map.entry(Family.WAREHOUSE, (varietal, seed, span) -> EldritchWarehouses.design(varietal)),
            Map.entry(Family.CATHEDRAL, (varietal, seed, span) -> EldritchCathedrals.design(varietal, span)),
            Map.entry(Family.TOWER, (varietal, seed, span) -> EldritchTowers.design(varietal, seed)),
            Map.entry(Family.PLAZA, (varietal, seed, span) -> EldritchPlazas.design(varietal, seed)),
            Map.entry(Family.MONOLITH, (varietal, seed, span) -> EldritchMonoliths.design(varietal)),
            Map.entry(Family.NEST, (varietal, seed, span) -> EldritchNests.design(varietal))));
    /** Each family's fronts. */
    private static final Map<Family, Fronts> FRONTS = new EnumMap<>(Map.ofEntries(
            Map.entry(Family.HUT, EldritchHuts::doorFront),
            Map.entry(Family.SHRINE, (varietal, seed) -> EldritchShrines.front(varietal)),
            Map.entry(Family.OBELISK, (varietal, seed) -> EldritchObelisks.front(varietal)),
            Map.entry(Family.BUNKER, (varietal, seed) -> EldritchBunkers.front(varietal)),
            Map.entry(Family.SPIRE, (varietal, seed) -> EldritchSpires.front()),
            Map.entry(Family.WAREHOUSE, (varietal, seed) -> EldritchWarehouses.front(varietal)),
            Map.entry(Family.CATHEDRAL, (varietal, seed) -> EldritchCathedrals.front(varietal)),
            Map.entry(Family.TOWER, (varietal, seed) -> EldritchTowers.front(varietal)),
            Map.entry(Family.PLAZA, (varietal, seed) -> EldritchPlazas.front()),
            Map.entry(Family.MONOLITH, (varietal, seed) -> EldritchMonoliths.front(varietal)),
            Map.entry(Family.NEST, (varietal, seed) -> EldritchNests.front(varietal))));

    private EldritchBuildings() {
    }

    /**
     * A family's designs.
     */
    @FunctionalInterface
    private interface Designs {
        /**
         * @param varietal the varietal
         * @param seed     the building's seed
         * @param span     a row's hut count, or how far east of its origin a cathedral reaches
         * @return every block it lays, facing south
         */
        List<Block> design(BuildingVarietal varietal, long seed, int span);
    }

    /**
     * A family's fronts.
     */
    @FunctionalInterface
    private interface Fronts {
        /**
         * @param varietal the varietal
         * @param seed     the building's seed
         * @return the distance south of its origin its path starts
         */
        int front(BuildingVarietal varietal, long seed);
    }

    /**
     * The part a block of a building plays: an alien part takes the material family its building's look gives that
     * part; every other part is its own block: open air, the foundations and rubble eldritch ground is built on, a
     * monolith marker, or alien tech.
     */
    public enum Part {
        /** A plain alien stone wall. */
        WALL(AlienBlock.STONE),
        /** An alien tile in its walls' material: the cap topping a wall, a rib or an accent. */
        TRIM(AlienBlock.TILE),
        /** The one alien glyph a building marks beside its door. */
        GLYPH(AlienBlock.GLYPH),
        /** An alien tile floor, ramp or path. */
        FLOOR(AlienBlock.TILE),
        /** An upright alien pillar. */
        PILLAR(AlienBlock.PILLAR),
        /** An alien pillar lying along x, a wall's lying cap. */
        PILLAR_ALONG_X(AlienBlock.PILLAR),
        /** An alien pillar lying along z, a wall's lying cap. */
        PILLAR_ALONG_Z(AlienBlock.PILLAR),
        /** A worked facing in its walls' material, topping a wall. */
        FACING_CAP(AlienBlock.FACING),
        /** A glyph in its walls' material, every other block of a glyph-band top. */
        CAP_GLYPH(AlienBlock.GLYPH),
        /** A worked facing in its walls' material, stacked at a wall's end. */
        FACING_END(AlienBlock.FACING),
        /** A Stacking facing, stacked at a wall's end. */
        STACKING_END(AlienBlock.FACING),
        /** A Seam facing, the one seam line run through a tall wall. */
        SEAM(AlienBlock.FACING),
        /** A pillar lying along x across a door opening's head. */
        LINTEL_ALONG_X(AlienBlock.PILLAR),
        /** A pillar lying along z across a door opening's head. */
        LINTEL_ALONG_Z(AlienBlock.PILLAR),
        /** An upright pillar ending a wall run, its column topped by its structure's capstone. */
        END_PILLAR(AlienBlock.PILLAR),
        /** A tile in its floor family topping an end column. */
        FLOOR_CAPSTONE_TILE(AlienBlock.TILE),
        /** A facing in its floor family topping an end column. */
        FLOOR_CAPSTONE_FACING(AlienBlock.FACING),
        /** An Inlaid tile topping an end column. */
        INLAID_CAPSTONE_TILE(AlienBlock.TILE),
        /** An Inlaid facing topping an end column. */
        INLAID_CAPSTONE_FACING(AlienBlock.FACING),
        /** The building's small alien cache. */
        CACHE(AlienBlock.CACHE),
        /** An alien cache rolling the large eldritch cache table, for the big buildings. */
        LARGE_CACHE(AlienBlock.CACHE),
        /** Open air inside the building. */
        AIR(AlienBlock.NONE),
        /** Anorthosite rubble, footing or lining, the moon's pale highland rock. */
        ANORTHOSITE(AlienBlock.NONE),
        /** Breccia rubble, footing, plinth or lining, the moon's dark rock. */
        BRECCIA(AlienBlock.NONE),
        /** Crater ice, a basin nest's lining or footing. */
        CRATER_ICE(AlienBlock.NONE),
        /** Impact glass, a basin nest's lining. */
        IMPACT_GLASS(AlienBlock.NONE),
        /** Regolith rubble or footing, the moon's dust. */
        REGOLITH(AlienBlock.NONE),
        /** Gloam alien stone, a monolith's black slab. */
        GLOAM_STONE(AlienBlock.STONE),
        /** A monolith marker standing upright. */
        MARKER(AlienBlock.NONE),
        /** One alien tech block, the one its building's look draws, standing switched on. */
        TECH(AlienBlock.NONE),
        /** A light beacon, standing switched on. */
        BEACON(AlienBlock.NONE),
        /** An alien elevator pointing up, at an up shaft's foot, held at its shaft's level by its wiring. */
        ELEVATOR_UP(AlienBlock.NONE),
        /** An attenuator hidden under an up elevator's floor, its dial and output its wiring's. */
        ATTENUATOR(AlienBlock.NONE),
        /** An alien elevator pointing down, at a down shaft's head. */
        ELEVATOR_DOWN(AlienBlock.NONE),
        /** A light beacon hung switched on under the block over it, shining down. */
        HUNG_BEACON(AlienBlock.NONE),
        /** A cell of xeno world goo, full. */
        XENO_GOO(AlienBlock.NONE),
        /** Astral crystal, grown on the ground. */
        ASTRAL_CRYSTAL(AlienBlock.NONE),
        /** Scorched blackstone. */
        BLACKSTONE(AlienBlock.NONE);

        private final AlienBlock alienBlock;

        Part(AlienBlock alienBlock) {
            this.alienBlock = alienBlock;
        }

        /**
         * Whether the part is an alien structure block, cut from a material family of its building's look.
         *
         * @return true for walls, trim, glyphs, floors, pillars and the caches
         */
        public boolean alien() {
            return alienBlock != AlienBlock.NONE;
        }

        /**
         * The alien structure block the part lays.
         *
         * @return the block, or none for a part that lays no alien structure block
         */
        public AlienBlock alienBlock() {
            return alienBlock;
        }
    }

    /**
     * The alien structure block a part lays, cut from a material family of its building's look.
     */
    public enum AlienBlock {
        /** No alien structure block. */
        NONE,
        /** Alien stone, the filler a wall is built of. */
        STONE,
        /** An alien glyph. */
        GLYPH,
        /** An alien tile. */
        TILE,
        /** An alien pillar, upright or lying. */
        PILLAR,
        /** An alien facing, a worked face. */
        FACING,
        /** An alien cache. */
        CACHE
    }

    /**
     * One block of a building's design, at an offset from its origin facing south.
     *
     * @param dx   the offset east
     * @param dy   the offset up from the floor, the ground's top
     * @param dz   the offset south
     * @param part   the part it plays
     * @param wiring the redstone it is laid with
     */
    public record Block(int dx, int dy, int dz, Part part, Wiring wiring) {

        /**
         * A block laid with no signal.
         *
         * @param dx   the offset east
         * @param dy   the offset up from the floor, the ground's top
         * @param dz   the offset south
         * @param part the part it plays
         */
        public Block(int dx, int dy, int dz, Part part) {
            this(dx, dy, dz, part, Wiring.NONE);
        }
    }

    /**
     * The design of one building, its family's design shaped into alien walls in the style its seed draws: filler stone
     * under its top style's cap, its end style at each wall run's end, one seam line through every wall three or more
     * high, and one glyph beside its door.
     * decision alien-walls-are-capped-filler-stone
     *
     * @param varietal the varietal
     * @param seed     the building's seed, which sizes and fills it
     * @param span     a row's hut count, or how far east of its origin a cathedral reaches; one for every other building
     * @return every block it lays, facing south
     */
    public static List<Block> design(BuildingVarietal varietal, long seed, int span) {
        return ElevatorWiring.wire(AlienWalls.shape(DESIGNS.get(varietal.family()).design(varietal, seed, span),
                doorFront(varietal, seed), WallStyle.of(seed)));
    }

    /**
     * A building's design turned about its origin so its front, designed facing south, faces its own way.
     *
     * @param varietal the building's varietal
     * @param door     the way its front faces
     * @param seed     the building's seed
     * @param span     a row's hut count, or how far east of its origin a cathedral reaches; one for every other building
     * @return every block it lays, turned
     */
    public static List<Block> turned(BuildingVarietal varietal, Direction door, long seed, int span) {
        return design(varietal, seed, span).stream().map(block -> turn(block, door)).toList();
    }

    private static Block turn(Block block, Direction door) {
        int dx = block.dx();
        int dz = block.dz();
        return switch (door) {
            case WEST -> new Block(-dz, block.dy(), dx, quarterTurned(block.part()),
                    block.wiring().turned(Direction::getClockWise));
            case NORTH -> new Block(-dx, block.dy(), -dz, block.part(), block.wiring().turned(Direction::getOpposite));
            case EAST -> new Block(dz, block.dy(), -dx, quarterTurned(block.part()),
                    block.wiring().turned(Direction::getCounterClockWise));
            default -> block;
        };
    }

    /**
     * The part a block plays once its design is turned a quarter: a pillar lying along x lies along z, and along z
     * lies along x; every other part stays.
     *
     * @param part the part
     * @return the part turned
     */
    static Part quarterTurned(Part part) {
        return switch (part) {
            case PILLAR_ALONG_X -> Part.PILLAR_ALONG_Z;
            case PILLAR_ALONG_Z -> Part.PILLAR_ALONG_X;
            case LINTEL_ALONG_X -> Part.LINTEL_ALONG_Z;
            case LINTEL_ALONG_Z -> Part.LINTEL_ALONG_X;
            default -> part;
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
        return FRONTS.get(varietal.family()).front(varietal, seed);
    }
}
