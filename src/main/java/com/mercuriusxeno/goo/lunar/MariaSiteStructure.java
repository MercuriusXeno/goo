package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.lunar.MariaSitePlan.Site;
import com.mercuriusxeno.goo.registry.GooStructures;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureType;
import java.util.List;
import java.util.Optional;

/**
 * Maria's sites: every chunk starts the sites whose origins maria's plan puts inside it, each on the ground at its
 * origin, wherever the structure's biomes hold maria. Its structure set places it in every chunk, since the plan, not
 * the chunk grid, spaces its sites 30 to 50 blocks apart.
 * decision maria-hold-skylights-impact-sites-ruins-and-basalt-formations
 * decision maria-ruins-come-as-outpost-lone-building-buried-and-road-marker
 * decision maria-skylights-come-as-pit-chain-sinkhole-and-lit
 */
public final class MariaSiteStructure extends Structure {

    /** The data codec, which takes only the shared settings. */
    public static final MapCodec<MariaSiteStructure> CODEC = simpleCodec(MariaSiteStructure::new);

    private MariaSiteStructure(Structure.StructureSettings settings) {
        super(settings);
    }

    @Override
    public Optional<Structure.GenerationStub> findGenerationPoint(Structure.GenerationContext context) {
        ChunkPos chunk = context.chunkPos();
        MariaSitePlan.MariaGround maria = CityGround.of(context.chunkGenerator(), context.randomState(),
                context.validBiome())::holds;
        EldritchCityPlan.EldritchGround eldritch = CityGround.of(context.chunkGenerator(), context.randomState(),
                biome -> biome.is(LunarGooPockets.ELDRITCH_GROUND));
        List<Site> sites = MariaSitePlan.sitesIn(context.seed(), chunk.getMinBlockX(), chunk.getMinBlockZ(),
                chunk.getMaxBlockX(), chunk.getMaxBlockZ(), maria);
        if (sites.isEmpty()) {
            return Optional.empty();
        }
        Site first = sites.getFirst();
        BlockPos stub = new BlockPos(first.originX(), groundAt(context, first.originX(), first.originZ()),
                first.originZ());
        return Optional.of(new Structure.GenerationStub(stub, builder -> sites.forEach(site ->
                builder.addPiece(pieceOf(site, groundAt(context, site.originX(), site.originZ()),
                        frontOf(site, eldritch))))));
    }

    /**
     * The way a site's front faces: a road marker's toward the nearest eldritch ground, and every other site's along
     * its axis.
     *
     * @param site     the site
     * @param eldritch the eldritch ground
     * @return the way
     */
    static Direction frontOf(Site site, EldritchCityPlan.EldritchGround eldritch) {
        if (site.kind() == MariaSite.RUIN_ROAD) {
            return MariaRuins.headingToEldritch(site.originX(), site.originZ(), eldritch);
        }
        return site.alongX() ? Direction.EAST : Direction.SOUTH;
    }

    /**
     * The piece a site builds on its ground: a ruin's in eldritch ground's building parts, facing its front, and every
     * other site's from its design along its axis.
     *
     * @param site    the site
     * @param groundY the top of its ground at its origin
     * @param front   the way its front faces, which a ruin reads
     * @return the piece
     */
    public static StructurePiece pieceOf(Site site, int groundY, Direction front) {
        BlockPos origin = new BlockPos(site.originX(), groundY, site.originZ());
        if (site.kind().family() == MariaSite.Family.RUIN) {
            return new MariaRuinPiece(site.kind(), origin, front, site.seed());
        }
        return new MariaSitePiece(site.kind(), origin, site.alongX(), site.seed());
    }

    private static int groundAt(Structure.GenerationContext context, int x, int z) {
        return context.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG,
                context.heightAccessor(), context.randomState());
    }

    @Override
    public StructureType<?> type() {
        return GooStructures.MARIA_SITE.get();
    }
}
