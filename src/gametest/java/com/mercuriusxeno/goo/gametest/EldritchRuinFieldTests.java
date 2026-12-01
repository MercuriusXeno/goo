package com.mercuriusxeno.goo.gametest;

import com.mercuriusxeno.goo.lunar.CityGround;
import com.mercuriusxeno.goo.lunar.EldritchCityPlan;
import com.mercuriusxeno.goo.lunar.EldritchCityPlan.EldritchGround;
import com.mercuriusxeno.goo.lunar.EldritchRuinFieldFeature;
import com.mercuriusxeno.goo.lunar.RuinFieldKind;
import com.mercuriusxeno.goo.lunar.RuinFields;
import com.mercuriusxeno.goo.registry.GooBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Gametests for eldritch ground's ruin fields: goo:lunar generated over an area deep in eldritch ground holds each of
 * the four kinds, rubble, foundations, debris and blast scars, none on a column the city builds on, and an area of maria
 * holds none.
 * decision eldritch-ruin-fields-hold-rubble-foundations-debris-and-scorch
 */
@RegistersGameTests
public final class EldritchRuinFieldTests {

    private static final String RUIN_FIELDS_FILL_ELDRITCH_GROUND_BETWEEN_BUILDINGS =
            "ruin_fields_fill_eldritch_ground_between_buildings";
    /** The area is read this far each way round its centre, and generated a chunk past it. */
    private static final int READ_REACH = 48;
    private static final int LOAD_MARGIN = 16;
    /** The eldritch area's centre stands this far from the spot the city's road test builds round. */
    private static final int CLEAR_OF_THE_ROAD_TEST = 256;
    /** The ways the eldritch area may lie from that spot, east, west, south and north. */
    private static final List<BlockPos> SHIFTS = List.of(new BlockPos(CLEAR_OF_THE_ROAD_TEST, 0, 0),
            new BlockPos(-CLEAR_OF_THE_ROAD_TEST, 0, 0), new BlockPos(0, 0, CLEAR_OF_THE_ROAD_TEST),
            new BlockPos(0, 0, -CLEAR_OF_THE_ROAD_TEST));

    private static final String NO_SPOT = "goo:lunar should hold a spot deep in %s";
    private static final String NO_CLEAR_AREA = "goo:lunar should hold an eldritch area %d blocks from %s";
    private static final String ON_THE_CITY = "The %s ruin field's %s at %s should keep off the columns the city builds"
            + " on";
    private static final String MISSING = "The eldritch area round %s should hold every ruin field kind, holds %s";
    private static final String IN_MARIA = "The maria round %s should hold no ruin field, holds %s %s at %s";

    private EldritchRuinFieldTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, RUIN_FIELDS_FILL_ELDRITCH_GROUND_BETWEEN_BUILDINGS,
                EldritchRuinFieldTests::ruinFieldsFillEldritchGroundBetweenBuildings);
    }

    /**
     * Whether a block marks a ruin field of a kind on the ground's top: rubble's alien stone, pillar or the caps and
     * ends its stubs are shaped with, a foundation's tile or pillar post, debris's loose glyph or broken tech, a blast
     * scar's blackstone.
     *
     * @param kind  the kind
     * @param state the block
     * @return true where the block marks that kind
     */
    static boolean marks(RuinFieldKind kind, BlockState state) {
        return switch (kind) {
            case RUBBLE -> EldritchCityTests.isCityBlock(state) || state.is(GooBlocks.ALIEN_FACING.get());
            case FOUNDATION -> state.is(GooBlocks.ALIEN_TILE.get()) || state.is(GooBlocks.ALIEN_PILLAR.get());
            case DEBRIS -> state.is(GooBlocks.ALIEN_GLYPH.get()) || isTech(state);
            case SCORCH -> state.is(Blocks.BLACKSTONE);
        };
    }

    /**
     * Whether a block marks one ruin field shape: its kind's mark, or a goo puddle's xeno goo.
     *
     * @param varietal the shape
     * @param state    the block
     * @return true where the block marks that shape
     */
    static boolean marks(RuinFields.Varietal varietal, BlockState state) {
        return varietal == RuinFields.Varietal.GOO_PUDDLE ? state.is(GooBlocks.XENO_OOZE.get())
                : marks(varietal.kind(), state);
    }

    /**
     * Whether a block is one of the alien tech blocks.
     *
     * @param state the block
     * @return true for the metronome, reflector, light beacon, relay and oculus
     */
    static boolean isTech(BlockState state) {
        return state.is(GooBlocks.METRONOME.get()) || state.is(GooBlocks.REFLECTOR.get())
                || state.is(GooBlocks.LIGHT_BEACON.get()) || isRelayOrOculus(state);
    }

    private static boolean isRelayOrOculus(BlockState state) {
        return state.is(GooBlocks.RELAY.get()) || state.is(GooBlocks.OCULUS.get());
    }

    /**
     * Generates goo:lunar over an area deep in eldritch ground, away from the city's road test, and reads the ground's
     * top of every column in it: each of the four ruin field kinds stands there, and no column a ruin field marks is
     * one the city builds on for the world's seed. Generated over an area of maria, no column's top marks a ruin field.
     *
     * @param helper the gametest helper
     */
    public static void ruinFieldsFillEldritchGroundBetweenBuildings(GameTestHelper helper) {
        ServerLevel lunar = LunarRuinTests.lunar(helper);
        BlockPos centre = eldritchAreaClearOfTheRoadTest(helper, lunar);
        generate(lunar, centre);
        EldritchGround ground = CityGround.of(lunar.getChunkSource().getGenerator(),
                lunar.getChunkSource().randomState(), biome -> biome.is(EldritchRuinFieldFeature.CITY_BIOMES));
        Map<RuinFieldKind, Integer> found = new EnumMap<>(RuinFieldKind.class);
        for (BlockPos top : tops(lunar, centre)) {
            BlockState state = lunar.getBlockState(top);
            for (RuinFieldKind kind : RuinFieldKind.values()) {
                if (marks(kind, state)) {
                    found.merge(kind, 1, Integer::sum);
                    helper.assertFalse(EldritchCityPlan.builtUp(lunar.getSeed(), top.getX(), top.getZ(), ground),
                            String.format(ON_THE_CITY, kind.getSerializedName(), state, top));
                }
            }
        }
        helper.assertTrue(found.size() == RuinFieldKind.values().length, String.format(MISSING, centre, found));
        BlockPos maria = spot(helper, lunar, LunarSurfaceBiomes.MARIA);
        generate(lunar, maria);
        for (BlockPos top : tops(lunar, maria)) {
            BlockState state = lunar.getBlockState(top);
            for (RuinFieldKind kind : RuinFieldKind.values()) {
                helper.assertFalse(marks(kind, state), String.format(IN_MARIA, maria, kind.getSerializedName(), state,
                        top));
            }
        }
        helper.succeed();
    }

    private static BlockPos spot(GameTestHelper helper, ServerLevel lunar, ResourceKey<Biome> biome) {
        BlockPos spot = LunarSurfaceBiomes.spotIn(lunar, biome);
        helper.assertTrue(spot != null, String.format(NO_SPOT, biome.identifier()));
        return spot;
    }

    /** The centre of an area wholly on eldritch ground at its corners and centre, away from the road test's spot. */
    private static BlockPos eldritchAreaClearOfTheRoadTest(GameTestHelper helper, ServerLevel lunar) {
        BlockPos spot = spot(helper, lunar, LunarSurfaceBiomes.ELDRITCH_GROUND);
        for (BlockPos shift : SHIFTS) {
            BlockPos centre = spot.offset(shift);
            if (wholly(lunar, centre)) {
                return centre;
            }
        }
        helper.fail(String.format(NO_CLEAR_AREA, CLEAR_OF_THE_ROAD_TEST, spot));
        return spot;
    }

    private static boolean wholly(ServerLevel lunar, BlockPos centre) {
        int reach = READ_REACH + LOAD_MARGIN;
        for (int dx = -reach; dx <= reach; dx += reach) {
            for (int dz = -reach; dz <= reach; dz += reach) {
                Holder<Biome> biome = LunarSurfaceBiomes.surfaceBiomeAt(lunar, centre.getX() + dx, centre.getZ() + dz);
                if (!biome.is(LunarSurfaceBiomes.ELDRITCH_GROUND)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Generates every chunk round a centre, a chunk past the area read, so every chunk read is decorated. */
    private static void generate(ServerLevel lunar, BlockPos centre) {
        int reach = READ_REACH + LOAD_MARGIN;
        ChunkPos.rangeClosed(ChunkPos.containing(centre.offset(-reach, 0, -reach)),
                ChunkPos.containing(centre.offset(reach, 0, reach))).forEach(chunk -> lunar.getChunk(chunk.x(),
                chunk.z()));
    }

    /** The ground's top of every column in the area read round a centre. */
    private static List<BlockPos> tops(ServerLevel lunar, BlockPos centre) {
        List<BlockPos> tops = new ArrayList<>();
        for (int dx = -READ_REACH; dx <= READ_REACH; dx++) {
            for (int dz = -READ_REACH; dz <= READ_REACH; dz++) {
                int x = centre.getX() + dx;
                int z = centre.getZ() + dz;
                tops.add(new BlockPos(x, lunar.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1, z));
            }
        }
        return tops;
    }
}
