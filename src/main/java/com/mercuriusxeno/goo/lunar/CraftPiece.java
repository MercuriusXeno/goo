package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.lunar.CrashedCraft.Part;
import com.mercuriusxeno.goo.lunar.CrashedCraft.Spot;
import com.mercuriusxeno.goo.lunar.CrashedCraft.Varietal;
import com.mercuriusxeno.goo.registry.GooBlocks;
import com.mercuriusxeno.goo.registry.GooStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;

/**
 * The one piece of a crashed alien craft, centred on a column at the top of its ground and turned so its front faces
 * its heading: it lays its varietal's parts in the alien structure family, its tech stood switched on and its caches
 * rolling the small eldritch cache table. A hangar lays a pod or a skid craft unwrecked, level on its floor.
 * decision basin-craft-come-as-nose-down-skid-broken-and-pod
 */
public final class CraftPiece extends LandmarkPiece {

    private static final String VARIETAL = "Varietal";
    private static final String HEADING = "Heading";
    private static final String WRECKED = "Wrecked";
    /** The block each part lays, tech aside. */
    private static final Map<Part, Supplier<? extends Block>> BLOCKS = Map.of(
            Part.HULL, GooBlocks.ALIEN_STONE,
            Part.DECK, GooBlocks.ALIEN_TILE,
            Part.CONSOLE, GooBlocks.ALIEN_GLYPH,
            Part.AIR, () -> Blocks.AIR,
            Part.CACHE, GooBlocks.ALIEN_CACHE,
            Part.BEACON, AlienTech.LIGHT_BEACON::block,
            Part.RELAY, AlienTech.RELAY::block,
            Part.DEBRIS, GooBlocks.ALIEN_TILE);

    private final Varietal varietal;
    private final Direction heading;
    private final boolean wrecked;

    /**
     * A craft piece centred on a column.
     *
     * @param varietal the craft it builds
     * @param heading  the way its front faces
     * @param wrecked  whether it lies wrecked; a hangar lays a pod or a skid craft unwrecked
     * @param centerX  the centre's x
     * @param groundY  the top of the centre's ground
     * @param centerZ  the centre's z
     */
    public CraftPiece(Varietal varietal, Direction heading, boolean wrecked, int centerX, int groundY, int centerZ) {
        super(GooStructures.CRAFT_PIECE.get(), box(CrashedCraft.design(varietal, wrecked), heading, centerX, groundY,
                centerZ), centerX, groundY, centerZ);
        this.varietal = varietal;
        this.heading = heading;
        this.wrecked = wrecked;
    }

    /**
     * A craft piece read back from its saved tag.
     *
     * @param tag the saved tag
     */
    public CraftPiece(CompoundTag tag) {
        super(GooStructures.CRAFT_PIECE.get(), tag);
        this.varietal = Varietal.values()[tag.getIntOr(VARIETAL, 0)];
        this.heading = Direction.from2DDataValue(tag.getIntOr(HEADING, 0));
        this.wrecked = tag.getBooleanOr(WRECKED, true);
    }

    /**
     * Where a spot of a craft facing east lands once the craft is turned to face a heading.
     *
     * @param spot    the spot, its craft facing east
     * @param heading the way the craft faces
     * @return the spot turned
     */
    public static Spot turned(Spot spot, Direction heading) {
        return switch (heading) {
            case SOUTH -> new Spot(-spot.dz(), spot.dy(), spot.dx());
            case WEST -> new Spot(-spot.dx(), spot.dy(), -spot.dz());
            case NORTH -> new Spot(spot.dz(), spot.dy(), -spot.dx());
            default -> spot;
        };
    }

    private static BoundingBox box(Map<Spot, Part> design, Direction heading, int centerX, int groundY, int centerZ) {
        List<Spot> spots = design.keySet().stream().map(spot -> turned(spot, heading)).toList();
        return new BoundingBox(centerX + least(spots, Spot::dx), groundY + least(spots, Spot::dy),
                centerZ + least(spots, Spot::dz), centerX + most(spots, Spot::dx), groundY + most(spots, Spot::dy),
                centerZ + most(spots, Spot::dz));
    }

    private static int least(List<Spot> spots, ToIntFunction<Spot> axis) {
        return spots.stream().mapToInt(axis).min().orElse(0);
    }

    private static int most(List<Spot> spots, ToIntFunction<Spot> axis) {
        return spots.stream().mapToInt(axis).max().orElse(0);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        super.addAdditionalSaveData(context, tag);
        tag.putInt(VARIETAL, varietal.ordinal());
        tag.putInt(HEADING, heading.get2DDataValue());
        tag.putBoolean(WRECKED, wrecked);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator,
            RandomSource random, BoundingBox chunkBox, ChunkPos chunkPos, BlockPos referencePos) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (Map.Entry<Spot, Part> laid : CrashedCraft.design(varietal, wrecked).entrySet()) {
            Spot spot = turned(laid.getKey(), heading);
            if (chunkBox.isInside(at.set(centerX + spot.dx(), groundY + spot.dy(), centerZ + spot.dz()))) {
                lay(level, at, laid.getValue(), random);
            }
        }
    }

    private static void lay(WorldGenLevel level, BlockPos at, Part part, RandomSource random) {
        BlockState state = BLOCKS.get(part).get().defaultBlockState();
        if (part == Part.BEACON || part == Part.RELAY) {
            AlienTech.stand(level, at, state, PLACE_FLAGS);
            return;
        }
        level.setBlock(at, state, PLACE_FLAGS);
        if (part == Part.CACHE && level.getBlockEntity(at) instanceof RandomizableContainerBlockEntity cache) {
            cache.setLootTable(EldritchBuildingPiece.CACHE_LOOT, random.nextLong());
        }
    }
}
