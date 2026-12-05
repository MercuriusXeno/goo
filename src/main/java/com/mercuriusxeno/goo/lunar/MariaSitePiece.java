package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.registry.GooBlocks;
import com.mercuriusxeno.goo.registry.GooStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.WorldGenRegion;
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
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import java.util.List;

/**
 * One site of maria, laid from its family's design round its origin on the ground's top, its axis running along x or
 * z. Every shape it lays is read from its seed, never from the chunk's random, so the parts it lays in each chunk
 * meet; a block riding the ground stands on its own column's ground as the chunk generated it.
 * decision maria-hold-skylights-impact-sites-ruins-and-basalt-formations
 * decision maria-skylights-come-as-pit-chain-sinkhole-and-lit
 * decision maria-impact-sites-come-as-fresh-buried-shattered-and-crystal
 */
public final class MariaSitePiece extends StructurePiece {

    /** Block flags for a site's placement: tell clients, and skip neighbour updates. */
    private static final int PLACE_FLAGS = Block.UPDATE_CLIENTS;
    /** A riding block's box reaches this far over and under the origin's ground, for the slopes round a site. */
    private static final int RIDING_HEADROOM = 8;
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
     * A site round its origin.
     *
     * @param kind   the site
     * @param origin its origin, the ground's top block at its centre
     * @param alongX whether its axis runs along x; along z otherwise
     * @param seed   its seed, which sizes and dresses it
     */
    public MariaSitePiece(MariaSite kind, BlockPos origin, boolean alongX, long seed) {
        super(GooStructures.MARIA_SITE_PIECE.get(), 0, box(MariaSites.design(kind, seed), origin, alongX));
        this.kind = kind;
        this.origin = origin.immutable();
        this.alongX = alongX;
        this.seed = seed;
    }

    /**
     * A site read back from its saved tag.
     *
     * @param tag the saved tag
     */
    public MariaSitePiece(CompoundTag tag) {
        super(GooStructures.MARIA_SITE_PIECE.get(), tag);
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
     * The world position of a design block standing on the origin's ground, its offsets turned onto the site's axis.
     *
     * @param origin the site's origin
     * @param alongX whether its axis runs along x
     * @param block  the design block
     * @return the position
     */
    public static BlockPos placed(BlockPos origin, boolean alongX, MariaSites.Block block) {
        return alongX ? origin.offset(block.along(), block.dy(), block.across())
                : origin.offset(block.across(), block.dy(), block.along());
    }

    private static BoundingBox box(List<MariaSites.Block> blocks, BlockPos origin, boolean alongX) {
        BoundingBox laid = BoundingBox.encapsulatingPositions(blocks.stream()
                .map(block -> placed(origin, alongX, block)).toList()).orElseThrow();
        boolean rides = blocks.stream().anyMatch(MariaSites.Block::riding);
        return rides ? new BoundingBox(laid.minX(), Math.min(laid.minY(), origin.getY() - RIDING_HEADROOM),
                laid.minZ(), laid.maxX(), Math.max(laid.maxY(), origin.getY() + RIDING_HEADROOM), laid.maxZ())
                : laid;
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator,
            RandomSource random, BoundingBox chunkBox, ChunkPos chunkPos, BlockPos referencePos) {
        for (MariaSites.Block block : MariaSites.design(kind, seed)) {
            BlockPos at = placed(origin, alongX, block);
            if (block.riding()) {
                int ground = level.getHeight(groundHeightmap(level), at.getX(), at.getZ()) - 1;
                at = at.atY(ground + block.dy());
            }
            if (chunkBox.isInside(at)) {
                level.setBlock(at, stateOf(block), PLACE_FLAGS);
            }
        }
    }

    /**
     * The heightmap a riding block reads its column's ground from: the generator's while the chunk generates, and the
     * live one in a loaded level, the gallery's or a test's, which keeps no generator's heightmap.
     *
     * @param level the level the site is laid in
     * @return the heightmap
     */
    private static Heightmap.Types groundHeightmap(WorldGenLevel level) {
        return level instanceof WorldGenRegion ? Heightmap.Types.WORLD_SURFACE_WG : Heightmap.Types.WORLD_SURFACE;
    }

    /**
     * The block a design block lays.
     *
     * @param block the design block
     * @return its state
     */
    static BlockState stateOf(MariaSites.Block block) {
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
     * The block a site's ore, crystal, glass or molten iron lays.
     *
     * @param part the part
     * @return its state
     */
    private static BlockState depositStateOf(MariaSites.Part part) {
        return switch (part) {
            case NATIVE_IRON -> GooBlocks.NATIVE_IRON.get().defaultBlockState();
            case CRYSTAL -> GooBlocks.ASTRAL_CRYSTAL.get().defaultBlockState()
                    .setValue(AmethystClusterBlock.FACING, Direction.UP);
            case METEORIC_IRON -> GooBlocks.METEORIC_IRON.get().defaultBlockState();
            case IMPACT_GLASS -> GooBlocks.IMPACT_GLASS.get().defaultBlockState();
            default -> GooBlocks.MOLTEN_IRON.get().defaultBlockState();
        };
    }
}
