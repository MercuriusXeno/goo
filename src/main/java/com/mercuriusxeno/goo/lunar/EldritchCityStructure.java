package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.block.alienstructure.AlienMaterial;
import com.mercuriusxeno.goo.lunar.EldritchCityPlan.Building;
import com.mercuriusxeno.goo.registry.GooStructures;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import java.util.List;
import java.util.Optional;

/**
 * Eldritch ground's city: every chunk starts the buildings whose origins its city plan puts inside it, each on the
 * ground at its origin with the street round its area, wherever the structure's biomes hold its lots. Its structure
 * set places it in every chunk, since the plan, not the chunk grid, spaces its buildings 15 to 20 blocks apart.
 * decision eldritch-ground-is-a-massive-field-of-alien-buildings
 * decision eldritch-walls-and-roads-link-the-buildings-into-one-city
 */
public final class EldritchCityStructure extends Structure {

    /** The data codec, which takes only the shared settings. */
    public static final MapCodec<EldritchCityStructure> CODEC = simpleCodec(EldritchCityStructure::new);
    /** A lot's biome is read at this height, over every underground band. */
    private static final int SURFACE_PROBE_Y = 64;
    /** Keeps the city's road family's roll apart from its buildings'. */
    private static final long ROAD_FAMILY = 0x1F83D9ABFB41BD6BL;

    private EldritchCityStructure(Structure.StructureSettings settings) {
        super(settings);
    }

    @Override
    public Optional<Structure.GenerationStub> findGenerationPoint(Structure.GenerationContext context) {
        ChunkPos chunk = context.chunkPos();
        Climate.Sampler climate = context.randomState().createClimateSampler(SamplerContext.EMPTY_UNCACHED);
        var biomes = context.chunkGenerator().getBiomeSource().createResolver(climate);
        List<Building> buildings = EldritchCityPlan.buildingsIn(context.seed(), chunk.getMinBlockX(),
                chunk.getMinBlockZ(), chunk.getMaxBlockX(), chunk.getMaxBlockZ(), (x, z) -> context.validBiome()
                        .test(biomes.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(SURFACE_PROBE_Y),
                                QuartPos.fromBlock(z))));
        if (buildings.isEmpty()) {
            return Optional.empty();
        }
        Building first = buildings.getFirst();
        BlockPos stub = new BlockPos(first.originX(), groundAt(context, first.originX(), first.originZ()),
                first.originZ());
        AlienMaterial road = roadFamily(context.seed());
        return Optional.of(new Structure.GenerationStub(stub, builder -> buildings.forEach(building ->
                addPieces(builder, building, groundAt(context, building.originX(), building.originZ()), road))));
    }

    /**
     * Adds one building's pieces to a start: the street round its area first, then the building on its ground.
     *
     * @param builder  the start's pieces
     * @param building the building
     * @param groundY  the top of its ground at its origin
     * @param road     the family the city's roads are cut from
     */
    static void addPieces(StructurePiecesBuilder builder, Building building, int groundY, AlienMaterial road) {
        builder.addPiece(new EldritchLotPiece(building, groundY, road));
        builder.addPiece(new EldritchHutPiece(building.varietal(), new BlockPos(building.originX(), groundY,
                building.originZ()), building.door(), building.seed(), building.huts()));
    }

    /**
     * The family a world's city roads are cut from, one for the whole city, drawn from the world's seed.
     *
     * @param seed the world's seed
     * @return the family
     */
    public static AlienMaterial roadFamily(long seed) {
        AlienMaterial[] families = AlienMaterial.values();
        return families[(int) Math.floorMod(EldritchCityPlan.mix(seed ^ ROAD_FAMILY, 0, 0), (long) families.length)];
    }

    private static int groundAt(Structure.GenerationContext context, int x, int z) {
        return context.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG,
                context.heightAccessor(), context.randomState());
    }

    @Override
    public StructureType<?> type() {
        return GooStructures.ELDRITCH_CITY.get();
    }
}
