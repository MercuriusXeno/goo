package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.Goo;
import com.mercuriusxeno.goo.block.ability.VolumeCellBlock;
import com.mercuriusxeno.goo.block.alienstructure.AlienCacheBlock;
import com.mercuriusxeno.goo.block.alienstructure.AlienFacingBlock;
import com.mercuriusxeno.goo.block.alienstructure.AlienLooks;
import com.mercuriusxeno.goo.block.alienstructure.AlienMaterial;
import com.mercuriusxeno.goo.block.alienstructure.AlienMaterialBlock;
import com.mercuriusxeno.goo.block.alienstructure.AlienPillarBlock;
import com.mercuriusxeno.goo.block.alientech.AlienElevatorBlock;
import com.mercuriusxeno.goo.block.alientech.AttenuatorBlock;
import com.mercuriusxeno.goo.block.alientech.FaceMountedBlock;
import com.mercuriusxeno.goo.lunar.EldritchBuildings.Part;
import com.mercuriusxeno.goo.registry.GooBlocks;
import com.mercuriusxeno.goo.registry.GooStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.LootTable;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * One hut of eldritch ground's city, built from its design on the ground at its origin, turned to face its door: it
 * clears the ground over its footprint, fills under its floor and footings down to the ground in its varietal's footing
 * block, and lays every block of its design in its look's material families. A dome building's cache rolls the small
 * eldritch cache table.
 * decision eldritch-huts-come-as-dome-stilt-ruined-and-row
 * decision eldritch-buildings-are-built-from-alien-structure-blocks
 * decision eldritch-buildings-hold-loot-and-alien-tech-in-place
 * decision eldritch-nests-come-as-burrow-building-hive-and-pit
 */
public final class EldritchBuildingPiece extends StructurePiece {

    /** The small eldritch cache table a building's cache rolls. */
    public static final ResourceKey<LootTable> CACHE_LOOT = ResourceKey.create(Registries.LOOT_TABLE,
            Identifier.fromNamespaceAndPath(Goo.MODID, "chests/eldritch_cache"));
    /** The large eldritch cache table a big building's cache rolls. */
    public static final ResourceKey<LootTable> LARGE_CACHE_LOOT = ResourceKey.create(Registries.LOOT_TABLE,
            Identifier.fromNamespaceAndPath(Goo.MODID, "chests/eldritch_cache_large"));
    /** The footing fills at most this far under a building's floor to meet lower ground. */
    static final int FOOTING_DEPTH = 8;
    /** Block flags for a building's placement: tell clients, and skip neighbour updates. */
    private static final int PLACE_FLAGS = Block.UPDATE_CLIENTS;
    private static final String VARIETAL = "Varietal";
    private static final String ORIGIN_X = "OX";
    private static final String GROUND_Y = "OY";
    private static final String ORIGIN_Z = "OZ";
    private static final String DOOR = "Door";
    private static final String SEED = "Seed";
    private static final String SPAN = "Span";
    private static final String BASINS = "Basins";

    private final BuildingVarietal varietal;
    private final int originX;
    private final int groundY;
    private final int originZ;
    private final Direction door;
    private final long seed;
    private final int span;
    private final boolean basins;

    /**
     * A hut on the ground at its origin.
     *
     * @param varietal the building's varietal
     * @param origin   its origin on the ground's top, where its floor lies
     * @param door     the way its door faces
     * @param seed     the building's seed, which sizes and dresses it
     * @param span     a row's hut count, or how far east of its origin a cathedral reaches; one for every other building
     */
    public EldritchBuildingPiece(BuildingVarietal varietal, BlockPos origin, Direction door, long seed, int span) {
        this(varietal, origin, door, seed, span, false);
    }

    /**
     * A building on the ground at its origin, laid in eldritch ground's palette or, for a nest in the shadowed basins,
     * in the basins' breccia, impact glass and crater ice.
     *
     * @param varietal the building's varietal
     * @param origin   its origin on the ground's top, where its floor lies
     * @param door     the way its door faces
     * @param seed     the building's seed, which sizes and dresses it
     * @param span     a row's hut count, or how far east of its origin a cathedral reaches; one for every other building
     * @param basins   whether it stands in the shadowed basins
     */
    public EldritchBuildingPiece(BuildingVarietal varietal, BlockPos origin, Direction door, long seed, int span,
            boolean basins) {
        super(GooStructures.ELDRITCH_BUILDING_PIECE.get(), 0, box(EldritchBuildings.turned(varietal, door, seed, span), origin));
        this.varietal = varietal;
        this.originX = origin.getX();
        this.groundY = origin.getY();
        this.originZ = origin.getZ();
        this.door = door;
        this.seed = seed;
        this.span = span;
        this.basins = basins;
    }

    /**
     * A hut read back from its saved tag.
     *
     * @param tag the saved tag
     */
    public EldritchBuildingPiece(CompoundTag tag) {
        super(GooStructures.ELDRITCH_BUILDING_PIECE.get(), tag);
        this.varietal = BuildingVarietal.values()[tag.getIntOr(VARIETAL, 0)];
        this.originX = tag.getIntOr(ORIGIN_X, 0);
        this.groundY = tag.getIntOr(GROUND_Y, 0);
        this.originZ = tag.getIntOr(ORIGIN_Z, 0);
        this.door = Direction.from2DDataValue(tag.getIntOr(DOOR, 0));
        this.seed = tag.getLongOr(SEED, 0L);
        this.span = tag.getIntOr(SPAN, 1);
        this.basins = tag.getBooleanOr(BASINS, false);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt(VARIETAL, varietal.ordinal());
        tag.putInt(ORIGIN_X, originX);
        tag.putInt(GROUND_Y, groundY);
        tag.putInt(ORIGIN_Z, originZ);
        tag.putInt(DOOR, door.get2DDataValue());
        tag.putLong(SEED, seed);
        tag.putInt(SPAN, span);
        tag.putBoolean(BASINS, basins);
    }

    /**
     * The highest course a building clears the ground to over its floor: its design's highest, or the least every
     * building clears to, whichever is higher.
     *
     * @param blocks the building's blocks
     * @return the course, up from the floor
     */
    private static int top(List<EldritchBuildings.Block> blocks) {
        return Math.max(EldritchBuildings.TOP, blocks.stream().mapToInt(EldritchBuildings.Block::dy).max().orElse(0));
    }

    private static BoundingBox box(List<EldritchBuildings.Block> blocks, BlockPos origin) {
        return new BoundingBox(origin.getX() + blocks.stream().mapToInt(EldritchBuildings.Block::dx).min().orElse(0),
                origin.getY() + Math.min(-FOOTING_DEPTH, blocks.stream().mapToInt(EldritchBuildings.Block::dy).min().orElse(0)),
                origin.getZ() + blocks.stream().mapToInt(EldritchBuildings.Block::dz).min().orElse(0),
                origin.getX() + blocks.stream().mapToInt(EldritchBuildings.Block::dx).max().orElse(0),
                origin.getY() + top(blocks),
                origin.getZ() + blocks.stream().mapToInt(EldritchBuildings.Block::dz).max().orElse(0));
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator,
            RandomSource random, BoundingBox chunkBox, ChunkPos chunkPos, BlockPos referencePos) {
        List<EldritchBuildings.Block> turned = EldritchBuildings.turned(varietal, door, seed, span);
        List<EldritchBuildings.Block> blocks = basins ? BasinNests.inTheBasins(turned) : turned;
        BuildingLook look = BuildingLook.of(seed);
        clearOver(level, chunkBox, blocks);
        fillUnder(level, chunkBox, blocks, stateOf(footing(), look));
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (EldritchBuildings.Block block : blocks) {
            at.set(originX + block.dx(), groundY + block.dy(), originZ + block.dz());
            if (chunkBox.isInside(at)) {
                place(level, at, block, look, random);
            }
        }
    }

    private Part footing() {
        return basins ? BasinNests.inTheBasins(varietal.footing(), 0) : varietal.footing();
    }

    /**
     * Places one block of the building: alien tech stood switched on, a cache set to roll the small eldritch cache
     * table, and every other block as its look cuts it.
     *
     * @param level  the level being built in
     * @param at     where the block goes
     * @param block  the block, its part and wiring
     * @param look   the building's look
     * @param random the cache's loot seed
     */
    private void place(WorldGenLevel level, BlockPos at, EldritchBuildings.Block block, BuildingLook look,
            RandomSource random) {
        Part part = block.part();
        BlockState state = wired(stateOf(part, look), block);
        if (isTech(part)) {
            AlienTech.stand(level, at, state, PLACE_FLAGS);
            return;
        }
        level.setBlock(at, state, PLACE_FLAGS);
        if (level.getBlockEntity(at) instanceof RandomizableContainerBlockEntity cache) {
            rollLoot(cache, part, random);
        }
    }

    /**
     * Whether a part is alien tech, stood switched on through the buildings' tech placement.
     *
     * @param part the part
     * @return true for tech and light beacons
     */
    static boolean isTech(Part part) {
        return part == Part.TECH || part == Part.BEACON || part == Part.HUNG_BEACON;
    }

    private static void rollLoot(RandomizableContainerBlockEntity cache, Part part, RandomSource random) {
        if (part == Part.CACHE || part == Part.LARGE_CACHE) {
            cache.setLootTable(part == Part.LARGE_CACHE ? LARGE_CACHE_LOOT : CACHE_LOOT, random.nextLong());
        }
    }

    /**
     * Clears the ground over the building's footprint, from its floor's course up to its top, where it lays nothing.
     *
     * @param level    the level being built in
     * @param chunkBox the chunk being built
     * @param blocks   the building's blocks, turned
     */
    private void clearOver(WorldGenLevel level, BoundingBox chunkBox, List<EldritchBuildings.Block> blocks) {
        Set<BlockPos> designed = new HashSet<>();
        blocks.forEach(block -> designed.add(new BlockPos(block.dx(), block.dy(), block.dz())));
        Set<BlockPos> columns = new HashSet<>();
        blocks.forEach(block -> columns.add(new BlockPos(block.dx(), 0, block.dz())));
        int top = top(blocks);
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (BlockPos column : columns) {
            for (int dy = 1; dy <= top; dy++) {
                at.set(originX + column.getX(), groundY + dy, originZ + column.getZ());
                if (chunkBox.isInside(at) && !designed.contains(column.atY(dy))) {
                    level.setBlock(at, Blocks.AIR.defaultBlockState(), PLACE_FLAGS);
                }
            }
        }
    }

    /**
     * Fills under every block on the building's floor course down to the ground, in its footing block.
     *
     * @param level    the level being built in
     * @param chunkBox the chunk being built
     * @param blocks   the building's blocks, turned
     * @param footing  the varietal's footing block
     */
    private void fillUnder(WorldGenLevel level, BoundingBox chunkBox, List<EldritchBuildings.Block> blocks,
            BlockState footing) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (EldritchBuildings.Block block : blocks) {
            if (block.dy() == 0 && block.part() != Part.AIR) {
                fillColumnUnder(level, chunkBox, at.set(originX + block.dx(), groundY, originZ + block.dz()), footing);
            }
        }
    }

    private static void fillColumnUnder(WorldGenLevel level, BoundingBox chunkBox, BlockPos.MutableBlockPos at,
            BlockState footing) {
        for (int depth = 1; depth <= FOOTING_DEPTH; depth++) {
            at.move(Direction.DOWN);
            if (!chunkBox.isInside(at) || !level.getBlockState(at).canBeReplaced()) {
                return;
            }
            level.setBlock(at, footing, PLACE_FLAGS);
        }
    }

    /**
     * The block a part lays in a building's look.
     *
     * @param part the part
     * @param look the building's look
     * @return the block
     */
    public static BlockState stateOf(Part part, BuildingLook look) {
        if (part.alien()) {
            return alienState(part, look);
        }
        return switch (part) {
            case MARKER -> GooBlocks.MONOLITH_MARKER.get().defaultBlockState();
            case TECH, BEACON, HUNG_BEACON -> techState(part, look);
            case XENO_GOO -> GooBlocks.XENO_OOZE.get().defaultBlockState().setValue(VolumeCellBlock.LAYERS,
                    VolumeCellBlock.MAX_LAYERS);
            case ELEVATOR_UP -> elevator(Direction.UP);
            case ELEVATOR_DOWN -> elevator(Direction.DOWN);
            case ATTENUATOR -> GooBlocks.ATTENUATOR.get().defaultBlockState();
            default -> groundState(part);
        };
    }

    /**
     * A block's state set to the redstone it is laid with, since worldgen places with no neighbour update: an up
     * elevator holds its level, and an attenuator its back, its dial and the output its chain gives.
     * decision tall-eldritch-buildings-climb-by-elevator-shafts
     *
     * @param state the part's state
     * @param block the block, its part and wiring
     * @return the wired state
     */
    static BlockState wired(BlockState state, EldritchBuildings.Block block) {
        Wiring wiring = block.wiring();
        return switch (block.part()) {
            case ELEVATOR_UP -> state.setValue(AlienElevatorBlock.POWER, wiring.signal());
            case ATTENUATOR -> AttenuatorBlock.withOutput(state.setValue(AttenuatorBlock.FACING, wiring.back())
                    .setValue(AttenuatorBlock.AMOUNT, wiring.amount())
                    .setValue(AttenuatorBlock.SUBTRACTING, wiring.subtracting()), wiring.signal());
            default -> state;
        };
    }

    /**
     * An alien elevator pointing up its shaft or down it, unpowered at full strength until its wiring sets its level.
     * decision tall-eldritch-buildings-climb-by-elevator-shafts
     *
     * @param facing the way it points
     * @return the block
     */
    private static BlockState elevator(Direction facing) {
        return GooBlocks.ALIEN_ELEVATOR.get().defaultBlockState().setValue(AlienElevatorBlock.FACING, facing);
    }

    private static BlockState techState(Part part, BuildingLook look) {
        return switch (part) {
            case BEACON -> AlienTech.LIGHT_BEACON.block().defaultBlockState();
            case HUNG_BEACON -> AlienTech.LIGHT_BEACON.block().defaultBlockState().setValue(FaceMountedBlock.FACING,
                    Direction.DOWN);
            default -> look.tech().block().defaultBlockState();
        };
    }

    private static BlockState alienState(Part part, BuildingLook look) {
        AlienMaterial material = look.materialOf(part);
        return switch (part.alienBlock()) {
            case STONE -> alien(GooBlocks.ALIEN_STONE.get().defaultBlockState(), material);
            case GLYPH -> alien(GooBlocks.ALIEN_GLYPH.get().defaultBlockState(), material);
            case TILE -> alien(GooBlocks.ALIEN_TILE.get().defaultBlockState(), material);
            case PILLAR -> alien(GooBlocks.ALIEN_PILLAR.get().defaultBlockState(), material)
                    .setValue(AlienPillarBlock.STYLE, look.styleOf(part)).setValue(RotatedPillarBlock.AXIS,
                            pillarAxis(part));
            case FACING -> facing(facingMaterial(material));
            default -> GooBlocks.ALIEN_CACHE.get().defaultBlockState().setValue(AlienCacheBlock.LOOK, look.cache());
        };
    }

    private static Direction.Axis pillarAxis(Part part) {
        return switch (part) {
            case PILLAR_ALONG_X, LINTEL_ALONG_X -> Direction.Axis.X;
            case PILLAR_ALONG_Z, LINTEL_ALONG_Z -> Direction.Axis.Z;
            default -> Direction.Axis.Y;
        };
    }

    /**
     * The material a facing is cut from: the one its look gives its part, or Stacking where no facing is cut from that.
     *
     * @param material the material its look gives its part
     * @return the facing's material
     */
    static AlienMaterial facingMaterial(AlienMaterial material) {
        return AlienLooks.isFacingMaterial(material) ? material : AlienMaterial.FRAMED_PANELS;
    }

    private static BlockState facing(AlienMaterial material) {
        return GooBlocks.ALIEN_FACING.get().defaultBlockState().setValue(AlienFacingBlock.MATERIAL, material);
    }

    private static BlockState groundState(Part part) {
        return switch (part) {
            case ASTRAL_CRYSTAL -> GooBlocks.ASTRAL_CRYSTAL.get().defaultBlockState();
            case BLACKSTONE -> Blocks.BLACKSTONE.defaultBlockState();
            case AIR -> Blocks.AIR.defaultBlockState();
            default -> rockState(part);
        };
    }

    private static BlockState rockState(Part part) {
        return switch (part) {
            case BRECCIA -> GooBlocks.BRECCIA.get().defaultBlockState();
            case REGOLITH -> GooBlocks.REGOLITH.get().defaultBlockState();
            case ANORTHOSITE -> GooBlocks.ANORTHOSITE.get().defaultBlockState();
            case CRATER_ICE -> GooBlocks.CRATER_ICE.get().defaultBlockState();
            case IMPACT_GLASS -> GooBlocks.IMPACT_GLASS.get().defaultBlockState();
            default -> Blocks.AIR.defaultBlockState();
        };
    }

    private static BlockState alien(BlockState block, AlienMaterial material) {
        return block.setValue(AlienMaterialBlock.MATERIAL, material);
    }
}
