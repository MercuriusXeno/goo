package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.lunar.BasinSitePlan.Site;
import com.mercuriusxeno.goo.registry.GooStructures;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import java.util.List;
import java.util.Optional;

/**
 * The shadowed basins' sites: every chunk starts the sites whose centres the basins' site plan puts inside it, each on
 * the ground at its centre, wherever the structure's biomes hold it. Its structure set places it in every chunk, since
 * the plan, not the chunk grid, spaces the sites 30 to 50 blocks apart.
 * decision shadowed-basins-hold-void-ruins-ice-caverns-crashed-craft-and-nests
 * decision basin-ice-caverns-come-as-lake-vault-fissure-and-frozen-creature
 * decision basin-craft-come-as-nose-down-skid-broken-and-pod
 * decision eldritch-nests-come-as-burrow-building-hive-and-pit
 */
public final class BasinSitesStructure extends Structure {

    /** The data codec, which takes only the shared settings. */
    public static final MapCodec<BasinSitesStructure> CODEC = simpleCodec(BasinSitesStructure::new);
    /** Salts a nest's seed, which dresses it, from its site. */
    private static final long NEST_SEED = 0x2F6B1D93C5A8E417L;

    private BasinSitesStructure(Structure.StructureSettings settings) {
        super(settings);
    }

    @Override
    public Optional<Structure.GenerationStub> findGenerationPoint(Structure.GenerationContext context) {
        ChunkPos chunk = context.chunkPos();
        EldritchCityPlan.EldritchGround basins = CityGround.of(context.chunkGenerator(), context.randomState(),
                context.validBiome());
        List<Site> sites = BasinSitePlan.sitesIn(context.seed(), chunk.getMinBlockX(), chunk.getMinBlockZ(),
                chunk.getMaxBlockX(), chunk.getMaxBlockZ(), basins::holds);
        if (sites.isEmpty()) {
            return Optional.empty();
        }
        Site first = sites.getFirst();
        BlockPos stub = new BlockPos(first.x(), groundAt(context, first.x(), first.z()), first.z());
        return Optional.of(new Structure.GenerationStub(stub, builder -> sites.forEach(site ->
                builder.addPiece(pieceAt(site, groundAt(context, site.x(), site.z()))))));
    }

    /**
     * The piece a site's feature builds on its ground: a crashed craft lying wrecked, a nest in the basins' palette
     * with its door to the site's heading.
     *
     * @param site    the site
     * @param groundY the top of its centre's ground
     * @return the piece
     */
    static StructurePiece pieceAt(Site site, int groundY) {
        return switch (site.feature()) {
            case IceCaverns.Varietal cavern -> new IceCavernPiece(cavern, site.x(), groundY, site.z());
            case CrashedCraft.Varietal craft -> new CraftPiece(craft, site.heading(), true, site.x(), groundY,
                    site.z());
            case BasinNests.Varietal nest -> new EldritchBuildingPiece(nest.building(),
                    new BlockPos(site.x(), groundY, site.z()), site.heading(),
                    EldritchCityPlan.mix(NEST_SEED, site.x(), site.z()), 1, true);
        };
    }

    private static int groundAt(Structure.GenerationContext context, int x, int z) {
        return context.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG,
                context.heightAccessor(), context.randomState());
    }

    @Override
    public StructureType<?> type() {
        return GooStructures.BASIN_SITES.get();
    }
}
