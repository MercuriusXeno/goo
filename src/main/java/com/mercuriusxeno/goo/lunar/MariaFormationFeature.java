package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.lunar.MariaFormations.Anchor;
import com.mercuriusxeno.goo.lunar.MariaFormations.Formation;
import com.mercuriusxeno.goo.lunar.MariaSitePlan.MariaGround;
import com.mercuriusxeno.goo.lunar.MariaSitePlan.Site;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import java.util.List;

/**
 * Lays one kind of maria's basalt formations over the chunk it runs in: every formation of its kind whose blocks reach
 * the chunk raises basalt over each of the chunk's columns lying on maria, save the columns on a site's footprint, which
 * it reads from maria's site plan on the world's seed. A formation reaching across chunks is laid a chunk at a time, each
 * chunk reading the same anchor.
 * decision maria-basalt-forms-ridges-columns-flow-fronts-and-domes
 * decision maria-hold-skylights-impact-sites-ruins-and-basalt-formations
 */
public final class MariaFormationFeature implements Feature {

    /** The feature type's codec, naming the formation it lays. */
    public static final MapCodec<MariaFormationFeature> CODEC = RecordCodecBuilder.mapCodec(instance -> instance
            .group(Formation.CODEC.fieldOf("kind").forGetter(MariaFormationFeature::kind))
            .apply(instance, MariaFormationFeature::new));
    /** A site's footprint reaches no farther than this from its origin, so the plan is read this far past the chunk. */
    private static final int SITE_READ_REACH = MariaSitePlan.SITE_REACH + MariaFormations.FOOTPRINT_MARGIN;
    private static final int PLACE_FLAGS = Block.UPDATE_CLIENTS;

    private final Formation kind;

    /**
     * A formation feature of one kind.
     *
     * @param kind the formation it lays
     */
    public MariaFormationFeature(Formation kind) {
        this.kind = kind;
    }

    private Formation kind() {
        return kind;
    }

    @Override
    public MapCodec<MariaFormationFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
        ChunkPos chunk = ChunkPos.containing(origin);
        int minX = chunk.getMinBlockX();
        int minZ = chunk.getMinBlockZ();
        int maxX = chunk.getMaxBlockX();
        int maxZ = chunk.getMaxBlockZ();
        List<Anchor> anchors = MariaFormations.anchorsNear(level.getSeed(), minX, minZ, maxX, maxZ).stream()
                .filter(anchor -> anchor.kind() == kind).toList();
        if (anchors.isEmpty()) {
            return false;
        }
        MariaGround maria = CityGround.of(chunkGenerator, level.getLevel().getChunkSource().randomState(),
                biome -> biome.is(LunarGooPockets.MARIA))::holds;
        List<Site> sites = MariaSitePlan.sitesIn(level.getSeed(), minX - SITE_READ_REACH, minZ - SITE_READ_REACH,
                maxX + SITE_READ_REACH, maxZ + SITE_READ_REACH, maria);
        return lay(level, anchors, sites, maria, new Area(minX, minZ, maxX, maxZ), Heightmap.Types.WORLD_SURFACE_WG)
                > 0;
    }

    /**
     * An area of columns, its edges included.
     *
     * @param minX its west edge
     * @param minZ its north edge
     * @param maxX its east edge
     * @param maxZ its south edge
     */
    public record Area(int minX, int minZ, int maxX, int maxZ) {
    }

    /**
     * Raises the formations' basalt over each column of an area lying on maria, each on its own column's ground top;
     * the lab's lunar gallery lays its formations through it.
     * decision thread-landing-a-structure-adds-it-to-the-gallery
     *
     * @param level   the level to lay in
     * @param anchors the formations
     * @param sites   the sites whose footprints stay clear
     * @param maria   answers which columns lie on maria
     * @param area    the columns to lay over
     * @param ground  the heightmap each column's ground top is read from
     * @return the blocks laid
     */
    public static int lay(WorldGenLevel level, List<Anchor> anchors, List<Site> sites, MariaGround maria, Area area,
            Heightmap.Types ground) {
        BlockState basalt = Blocks.BASALT.defaultBlockState();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        int laid = 0;
        for (int x = area.minX(); x <= area.maxX(); x++) {
            for (int z = area.minZ(); z <= area.maxZ(); z++) {
                int raise = MariaFormations.raiseAt(anchors, sites, x, z);
                if (raise == 0 || !maria.holds(x, z)) {
                    continue;
                }
                int top = level.getHeight(ground, x, z);
                for (int dy = 0; dy < raise; dy++) {
                    level.setBlock(at.set(x, top + dy, z), basalt, PLACE_FLAGS);
                }
                laid += raise;
            }
        }
        return laid;
    }
}
