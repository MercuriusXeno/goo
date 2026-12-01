package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.Goo;
import com.mercuriusxeno.goo.block.ability.VolumeCellBlock;
import com.mercuriusxeno.goo.block.alienstructure.AlienFacingBlock;
import com.mercuriusxeno.goo.block.alienstructure.AlienLooks;
import com.mercuriusxeno.goo.block.alienstructure.AlienMaterial;
import com.mercuriusxeno.goo.block.alienstructure.AlienMaterialBlock;
import com.mercuriusxeno.goo.lunar.EldritchCityPlan.EldritchGround;
import com.mercuriusxeno.goo.lunar.RuinFields.Laid;
import com.mercuriusxeno.goo.lunar.RuinFields.Varietal;
import com.mercuriusxeno.goo.registry.GooBlocks;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import java.util.List;

/**
 * One ruin field on eldritch ground, between the city's buildings: a shape of its kind drawn at random, turned along x
 * or z, cut from one alien material family throughout, each block laid on its own column's ground so the field follows
 * the terrain. It tries a few spots round its origin for one where no block it lays falls on a column the city builds
 * on, a building's footprint and the block round it, its road, its wall line or its door's path, and lays nothing where
 * none is open.
 * decision eldritch-ruin-fields-hold-rubble-foundations-debris-and-scorch
 * decision buildings-place-material-families-by-design-never-by-roll
 */
public final class EldritchRuinFieldFeature implements Feature {

    /** The feature type's codec, naming the kind of ruin field it lays. */
    public static final MapCodec<EldritchRuinFieldFeature> CODEC = RecordCodecBuilder.mapCodec(instance -> instance
            .group(RuinFieldKind.CODEC.fieldOf("kind").forGetter(EldritchRuinFieldFeature::kind))
            .apply(instance, EldritchRuinFieldFeature::new));
    /** The biomes eldritch ground's city stands in, which its ruin fields read its plan over. */
    public static final TagKey<Biome> CITY_BIOMES = TagKey.create(Registries.BIOME,
            Identifier.fromNamespaceAndPath(Goo.MODID, "has_structure/eldritch_city"));
    /** A xeno goo puddle stands one to three layers deep. */
    private static final int MOST_PUDDLE_LAYERS = 3;
    /** A field tries this many spots round its origin, each up to this far off, for ground the city leaves open. */
    private static final int SPOT_TRIES = 6;
    private static final int SPOT_REACH = 3;
    private static final int SPOT_SPREAD = 2 * SPOT_REACH + 1;
    private static final int PLACE_FLAGS = Block.UPDATE_CLIENTS;

    private final RuinFieldKind kind;

    /**
     * A ruin field feature of one kind.
     *
     * @param kind the kind it lays
     */
    public EldritchRuinFieldFeature(RuinFieldKind kind) {
        this.kind = kind;
    }

    private RuinFieldKind kind() {
        return kind;
    }

    @Override
    public MapCodec<EldritchRuinFieldFeature> codec() {
        return CODEC;
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator chunkGenerator, RandomSource random, BlockPos origin) {
        List<Varietal> shapes = Varietal.of(kind);
        Varietal varietal = shapes.get(random.nextInt(shapes.size()));
        List<Laid> blocks = RuinFields.laid(varietal, random.nextBoolean(), random.nextLong());
        EldritchGround ground = CityGround.of(chunkGenerator, level.getLevel().getChunkSource().randomState(),
                biome -> biome.is(CITY_BIOMES));
        for (int tryAt = 0; tryAt < SPOT_TRIES; tryAt++) {
            BlockPos spot = origin.offset(random.nextInt(SPOT_SPREAD) - SPOT_REACH, 0,
                    random.nextInt(SPOT_SPREAD) - SPOT_REACH);
            if (RuinFields.keepsOffTheCity(level.getSeed(), spot.getX(), spot.getZ(), blocks, ground)) {
                lay(level, spot, blocks, random, Heightmap.Types.WORLD_SURFACE_WG);
                return true;
            }
        }
        return false;
    }

    /**
     * Lays a ruin field's blocks round a spot, each on its own column's ground top, cut from one material family the
     * random draws; the lab's lunar gallery lays its ruin fields through it.
     * decision lab-builds-a-lunar-gallery-of-every-structure-varietal
     *
     * @param level  the level to lay in
     * @param spot   the spot, its column's x and z
     * @param blocks the field's blocks
     * @param random draws the field's family, its tech and its goo's depth
     * @param ground the heightmap each column's ground top is read from
     */
    public static void lay(WorldGenLevel level, BlockPos spot, List<Laid> blocks, RandomSource random,
            Heightmap.Types ground) {
        AlienMaterial field = RuinLook.pickOf(RuinFields.FIELD_MATERIALS.toArray(AlienMaterial[]::new), random);
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (Laid block : blocks) {
            int x = spot.getX() + block.dx();
            int z = spot.getZ() + block.dz();
            int top = level.getHeight(ground, x, z) - 1;
            level.setBlock(at.set(x, top + block.dy(), z), stateOf(block, RuinFields.materialOf(block, field), random),
                    PLACE_FLAGS);
        }
    }

    private static BlockState stateOf(Laid block, AlienMaterial material, RandomSource random) {
        return switch (block.part()) {
            case STONE -> alien(GooBlocks.ALIEN_STONE.get().defaultBlockState(), material);
            case PILLAR_ALONG_X -> pillar(material, Direction.Axis.X);
            case PILLAR_ALONG_Z -> pillar(material, Direction.Axis.Z);
            case PILLAR -> pillar(material, Direction.Axis.Y);
            case FACING -> facing(AlienLooks.isFacingMaterial(material) ? material : AlienMaterial.FRAMED_PANELS);
            case STACKING, SEAM, CAPSTONE_FACING -> facing(AlienLooks.isFacingMaterial(material) ? material
                    : AlienMaterial.FRAMED_PANELS);
            case CAPSTONE_TILE -> alien(GooBlocks.ALIEN_TILE.get().defaultBlockState(), material);
            case GLYPH -> alien(GooBlocks.ALIEN_GLYPH.get().defaultBlockState(), material);
            case TILE -> alien(GooBlocks.ALIEN_TILE.get().defaultBlockState(), material);
            default -> groundState(block, random);
        };
    }

    private static BlockState groundState(Laid block, RandomSource random) {
        return switch (block.part()) {
            case XENO_GOO -> GooBlocks.XENO_OOZE.get().defaultBlockState().setValue(VolumeCellBlock.LAYERS,
                    1 + random.nextInt(MOST_PUDDLE_LAYERS));
            case TECH -> RuinLook.pickOf(AlienTech.values(), random).block().defaultBlockState();
            case BLACKSTONE -> Blocks.BLACKSTONE.defaultBlockState();
            default -> Blocks.AIR.defaultBlockState();
        };
    }

    private static BlockState pillar(AlienMaterial material, Direction.Axis axis) {
        return alien(GooBlocks.ALIEN_PILLAR.get().defaultBlockState(), material).setValue(RotatedPillarBlock.AXIS, axis);
    }

    private static BlockState facing(AlienMaterial material) {
        return GooBlocks.ALIEN_FACING.get().defaultBlockState().setValue(AlienFacingBlock.MATERIAL, material);
    }

    private static BlockState alien(BlockState block, AlienMaterial material) {
        return block.setValue(AlienMaterialBlock.MATERIAL, material);
    }
}
