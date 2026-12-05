package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.registry.GooBlocks;
import com.mercuriusxeno.goo.registry.GooStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import java.util.List;

/**
 * One lava tube skylight of maria, laid from its design round its origin on the ground's top, its tube running along x
 * or z. Every shape it lays is read from its seed, never from the chunk's random, so the parts it lays in each chunk
 * meet.
 * decision maria-skylights-come-as-pit-chain-sinkhole-and-lit
 * decision maria-hold-skylights-impact-sites-ruins-and-basalt-formations
 */
public final class SkylightPiece extends StructurePiece {

    /** Block flags for a skylight's placement: tell clients, and skip neighbour updates. */
    private static final int PLACE_FLAGS = Block.UPDATE_CLIENTS;
    private static final String KIND = "Kind";
    private static final String ORIGIN_X = "OX";
    private static final String GROUND_Y = "OY";
    private static final String ORIGIN_Z = "OZ";
    private static final String ALONG_X = "AlongX";
    private static final String SEED = "Seed";
    private static final Direction.Axis[] BROKEN_AXES = Direction.Axis.values();

    private final MariaSite kind;
    private final BlockPos origin;
    private final boolean alongX;
    private final long seed;

    /**
     * A skylight round its origin.
     *
     * @param kind   the skylight
     * @param origin its origin, the ground's top block at its centre
     * @param alongX whether its tube runs along x; along z otherwise
     * @param seed   its seed, which sizes and dresses it
     */
    public SkylightPiece(MariaSite kind, BlockPos origin, boolean alongX, long seed) {
        super(GooStructures.SKYLIGHT_PIECE.get(), 0, box(Skylights.design(kind, seed), origin, alongX));
        this.kind = kind;
        this.origin = origin.immutable();
        this.alongX = alongX;
        this.seed = seed;
    }

    /**
     * A skylight read back from its saved tag.
     *
     * @param tag the saved tag
     */
    public SkylightPiece(CompoundTag tag) {
        super(GooStructures.SKYLIGHT_PIECE.get(), tag);
        this.kind = MariaSite.values()[tag.getIntOr(KIND, 0)];
        this.origin = new BlockPos(tag.getIntOr(ORIGIN_X, 0), tag.getIntOr(GROUND_Y, 0), tag.getIntOr(ORIGIN_Z, 0));
        this.alongX = tag.getBooleanOr(ALONG_X, true);
        this.seed = tag.getLongOr(SEED, 0L);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putInt(KIND, kind.ordinal());
        tag.putInt(ORIGIN_X, origin.getX());
        tag.putInt(GROUND_Y, origin.getY());
        tag.putInt(ORIGIN_Z, origin.getZ());
        tag.putBoolean(ALONG_X, alongX);
        tag.putLong(SEED, seed);
    }

    /**
     * The world position of a design block, its offsets turned onto the tube's axis.
     *
     * @param origin the skylight's origin
     * @param alongX whether its tube runs along x
     * @param block  the design block
     * @return the position
     */
    public static BlockPos placed(BlockPos origin, boolean alongX, Skylights.Block block) {
        return alongX ? origin.offset(block.along(), block.dy(), block.across())
                : origin.offset(block.across(), block.dy(), block.along());
    }

    private static BoundingBox box(List<Skylights.Block> blocks, BlockPos origin, boolean alongX) {
        return BoundingBox.encapsulatingPositions(blocks.stream().map(block -> placed(origin, alongX, block)).toList())
                .orElseThrow();
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator,
            RandomSource random, BoundingBox chunkBox, ChunkPos chunkPos, BlockPos referencePos) {
        for (Skylights.Block block : Skylights.design(kind, seed)) {
            BlockPos at = placed(origin, alongX, block);
            if (chunkBox.isInside(at)) {
                level.setBlock(at, stateOf(block), PLACE_FLAGS);
            }
        }
    }

    /**
     * The block a design block lays.
     *
     * @param block the design block
     * @return its state
     */
    static BlockState stateOf(Skylights.Block block) {
        return switch (block.part()) {
            case AIR -> Blocks.AIR.defaultBlockState();
            case FLOOR -> Blocks.BASALT.defaultBlockState();
            case RUBBLE -> GooBlocks.BRECCIA.get().defaultBlockState();
            case BROKEN_BASALT -> Blocks.BASALT.defaultBlockState().setValue(RotatedPillarBlock.AXIS,
                    BROKEN_AXES[(int) Math.floorMod(block.roll(), (long) BROKEN_AXES.length)]);
            default -> depositStateOf(block.part());
        };
    }

    /**
     * The block a deposit on the tube's floor lays: a native iron lode, an astral crystal cluster grown upward, or a
     * pool of molten iron.
     *
     * @param part the deposit
     * @return its state
     */
    private static BlockState depositStateOf(Skylights.Part part) {
        return switch (part) {
            case NATIVE_IRON -> GooBlocks.NATIVE_IRON.get().defaultBlockState();
            case CRYSTAL -> GooBlocks.ASTRAL_CRYSTAL.get().defaultBlockState()
                    .setValue(AmethystClusterBlock.FACING, Direction.UP);
            default -> GooBlocks.MOLTEN_IRON.get().defaultBlockState();
        };
    }
}
