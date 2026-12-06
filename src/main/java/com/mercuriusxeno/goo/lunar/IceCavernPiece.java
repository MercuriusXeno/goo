package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.lunar.IceCaverns.Extent;
import com.mercuriusxeno.goo.lunar.IceCaverns.Part;
import com.mercuriusxeno.goo.lunar.IceCaverns.Varietal;
import com.mercuriusxeno.goo.registry.GooBlocks;
import com.mercuriusxeno.goo.registry.GooStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The one piece of a basin ice cavern, centred on a column at the top of its ground: it lays its varietal's parts in
 * crater ice, astral crystal, native iron and the alien structure family, and the vault's cache rolls the small
 * eldritch cache table.
 * decision basin-ice-caverns-come-as-lake-vault-fissure-and-frozen-creature
 */
public final class IceCavernPiece extends LandmarkPiece {

    private static final String VARIETAL = "Varietal";
    /** The block each part lays. */
    private static final Map<Part, Supplier<? extends Block>> BLOCKS = Map.of(
            Part.ICE, GooBlocks.CRATER_ICE,
            Part.AIR, () -> Blocks.AIR,
            Part.CRYSTAL, GooBlocks.ASTRAL_CRYSTAL,
            Part.IRON, GooBlocks.NATIVE_IRON,
            Part.ALIEN_STONE, GooBlocks.ALIEN_STONE,
            Part.ALIEN_TILE, GooBlocks.ALIEN_TILE,
            Part.ALIEN_PILLAR, GooBlocks.ALIEN_PILLAR,
            Part.CACHE, GooBlocks.ALIEN_CACHE);

    private final Varietal varietal;

    /**
     * An ice cavern piece centred on a column.
     *
     * @param varietal the varietal it builds
     * @param centerX  the centre's x
     * @param groundY  the top of the centre's ground
     * @param centerZ  the centre's z
     */
    public IceCavernPiece(Varietal varietal, int centerX, int groundY, int centerZ) {
        super(GooStructures.ICE_CAVERN_PIECE.get(), box(varietal, centerX, groundY, centerZ), centerX, groundY,
                centerZ);
        this.varietal = varietal;
    }

    /**
     * An ice cavern piece read back from its saved tag.
     *
     * @param tag the saved tag
     */
    public IceCavernPiece(CompoundTag tag) {
        super(GooStructures.ICE_CAVERN_PIECE.get(), tag);
        this.varietal = Varietal.values()[tag.getIntOr(VARIETAL, 0)];
    }

    private static BoundingBox box(Varietal varietal, int centerX, int groundY, int centerZ) {
        Extent extent = IceCaverns.extent(varietal);
        return new BoundingBox(centerX - extent.across(), groundY + extent.down(), centerZ - extent.along(),
                centerX + extent.across(), groundY + extent.up(), centerZ + extent.along());
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        super.addAdditionalSaveData(context, tag);
        tag.putInt(VARIETAL, varietal.ordinal());
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator,
            RandomSource random, BoundingBox chunkBox, ChunkPos chunkPos, BlockPos referencePos) {
        Extent extent = IceCaverns.extent(varietal);
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int dx = -extent.across(); dx <= extent.across(); dx++) {
            for (int dz = -extent.along(); dz <= extent.along(); dz++) {
                for (int dy = extent.down(); dy <= extent.up(); dy++) {
                    Part part = IceCaverns.partAt(varietal, dx, dy, dz);
                    if (part != null && chunkBox.isInside(at.set(centerX + dx, groundY + dy, centerZ + dz))) {
                        lay(level, at, part, random);
                    }
                }
            }
        }
    }

    private static void lay(WorldGenLevel level, BlockPos at, Part part, RandomSource random) {
        level.setBlock(at, stateOf(part), PLACE_FLAGS);
        if (part == Part.CACHE && level.getBlockEntity(at) instanceof RandomizableContainerBlockEntity cache) {
            cache.setLootTable(EldritchBuildingPiece.CACHE_LOOT, random.nextLong());
        }
    }

    private static BlockState stateOf(Part part) {
        return BLOCKS.get(part).get().defaultBlockState();
    }
}
