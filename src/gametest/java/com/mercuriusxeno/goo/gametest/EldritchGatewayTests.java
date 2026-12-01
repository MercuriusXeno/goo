package com.mercuriusxeno.goo.gametest;

import com.mercuriusxeno.goo.block.alientech.FaceMountedBlock;
import com.mercuriusxeno.goo.lunar.BuildingLook;
import com.mercuriusxeno.goo.lunar.BuildingVarietal;
import com.mercuriusxeno.goo.lunar.EldritchBuildingPiece;
import com.mercuriusxeno.goo.lunar.EldritchBuildings;
import com.mercuriusxeno.goo.lunar.EldritchCityPlan;
import com.mercuriusxeno.goo.lunar.EldritchCityPlan.Building;
import com.mercuriusxeno.goo.lunar.EldritchGateways;
import com.mercuriusxeno.goo.lunar.EldritchLotPiece;
import com.mercuriusxeno.goo.lunar.EldritchPlazas;
import com.mercuriusxeno.goo.registry.GooBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.List;
import java.util.function.Consumer;

/**
 * Gametests for eldritch ground's gateways and plazas: each gateway laid over a road and each plaza built from its piece
 * on a flat floor in goo:lunar stands its shape, and the city generated over eldritch ground stands gateways over its
 * roads.
 * decision eldritch-gateways-come-as-plain-tech-and-broken
 * decision eldritch-plazas-center-an-obelisk-ring-a-machine-or-a-goo-fountain
 */
@RegistersGameTests
public final class EldritchGatewayTests {

    private static final String GATEWAYS_AND_PLAZAS_BUILD_THEIR_VARIETALS = "gateways_and_plazas_build_their_varietals";
    private static final String GATEWAYS_STAND_OVER_CITY_ROADS = "gateways_stand_over_city_roads";
    /** The flat floor, far from every other lunar test's ground. */
    private static final BlockPos FLOOR_CORNER = new BlockPos(7200, 100, 6000);
    private static final int FLOOR_LENGTH = 72;
    private static final int FLOOR_DEPTH = 16;
    private static final int FLOOR_THICKNESS = 4;
    private static final BlockPos PLAIN = FLOOR_CORNER.offset(6, 0, 8);
    private static final BlockPos TECH = FLOOR_CORNER.offset(14, 0, 8);
    private static final BlockPos BROKEN = FLOOR_CORNER.offset(22, 0, 8);
    private static final BlockPos RING = FLOOR_CORNER.offset(34, 0, 8);
    private static final BlockPos MACHINE = FLOOR_CORNER.offset(46, 0, 8);
    private static final BlockPos FOUNTAIN = FLOOR_CORNER.offset(58, 0, 8);
    /** Each gateway's road runs this far north and south of its arch. */
    private static final int ROAD_REACH = 3;
    private static final int RING_REACH = 3;
    private static final int PIT_HOLDS = -1;
    private static final int FULL_LIGHT = 15;
    /** The generated city is read this far round a spot deep in eldritch ground, and a road lies this far under a top. */
    private static final int CITY_REACH = 40;
    private static final int LOAD_MARGIN = 16;
    private static final int ROAD_UNDER_ARCH = 8;

    private static final String ARCH = "The %s gateway at %s should stand %s at %s, stands %s";
    private static final String KEYSTONE = "The tech gateway's keystone at %s should hang a light beacon giving light %d, "
            + "holds %s giving %d";
    private static final String CENTREPIECE = "The %s at %s should hold %s at %s, holds %s";
    private static final String NO_SPOT = "goo:lunar should hold a spot deep in eldritch ground";
    private static final String NO_GATEWAY = "The city round %s should stand a gateway over a road; its gateways' spans "
            + "read %s";

    private EldritchGatewayTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, GATEWAYS_AND_PLAZAS_BUILD_THEIR_VARIETALS,
                EldritchGatewayTests::gatewaysAndPlazasBuildTheirVarietals);
        GooTestFunctions.registerTest(registrar, GATEWAYS_STAND_OVER_CITY_ROADS,
                EldritchGatewayTests::gatewaysStandOverCityRoads);
    }

    /**
     * Lays a flat floor in goo:lunar, lays each gateway over a tile road running north and south and builds each plaza:
     * the plain arch's legs stand either side of the road with its span over it; the tech arch's keystone hangs a light
     * beacon giving full light; the broken gateway stands one leg with its arch's pieces lying across the road; the
     * plazas lay their tiled squares round an obelisk ring's marker, a switched-on machine and a basin of xeno goo.
     *
     * @param helper the gametest helper
     */
    public static void gatewaysAndPlazasBuildTheirVarietals(GameTestHelper helper) {
        ServerLevel lunar = LunarRuinTests.lunar(helper);
        EldritchCityTests.layFloor(lunar, FLOOR_CORNER, FLOOR_LENGTH, FLOOR_DEPTH, FLOOR_THICKNESS);
        layGateway(lunar, PLAIN, EldritchGateways.Kind.PLAIN);
        layGateway(lunar, TECH, EldritchGateways.Kind.TECH);
        layGateway(lunar, BROKEN, EldritchGateways.Kind.BROKEN);
        EldritchCityTests.build(lunar, BuildingVarietal.RING_PLAZA, RING, 0L, 1);
        EldritchCityTests.build(lunar, BuildingVarietal.MACHINE_PLAZA, MACHINE, 0L, 1);
        EldritchCityTests.build(lunar, BuildingVarietal.FOUNTAIN_PLAZA, FOUNTAIN, 0L, 1);
        for (int dy = 1; dy <= EldritchGateways.LEG_TOP; dy++) {
            assertLeg(helper, lunar, PLAIN.offset(-EldritchGateways.LEG_OUT, dy, 0));
            assertLeg(helper, lunar, PLAIN.offset(EldritchGateways.LEG_OUT, dy, 0));
            assertStands(helper, lunar, PLAIN.above(dy), Blocks.AIR);
            assertLeg(helper, lunar, BROKEN.offset(-EldritchGateways.LEG_OUT, dy, 0));
        }
        assertStands(helper, lunar, PLAIN, GooBlocks.ALIEN_TILE.get());
        assertStands(helper, lunar, PLAIN.above(EldritchGateways.SPAN_COURSE), GooBlocks.ALIEN_TILE.get());
        for (int dx = 0; dx <= EldritchGateways.LEG_OUT; dx++) {
            assertStands(helper, lunar, BROKEN.offset(dx, 1, 0), GooBlocks.ALIEN_TILE.get());
        }
        assertStands(helper, lunar, BROKEN.offset(EldritchGateways.LEG_OUT, EldritchGateways.LEG_TOP, 0),
                Blocks.AIR);
        assertPlazas(helper, lunar);
        BlockPos keystone = TECH.above(EldritchGateways.SPAN_COURSE);
        List<ChunkPos> ticking = ChunkPos.rangeClosed(ChunkPos.containing(TECH.offset(-FLOOR_DEPTH, 0, -FLOOR_DEPTH)),
                ChunkPos.containing(TECH.offset(FLOOR_DEPTH, 0, FLOOR_DEPTH))).toList();
        ticking.forEach(chunk -> lunar.setChunkForced(chunk.x(), chunk.z(), true));
        helper.succeedWhen(() -> {
            BlockState hung = lunar.getBlockState(keystone);
            int light = lunar.getBrightness(LightLayer.BLOCK, keystone);
            boolean shining = hung.is(GooBlocks.LIGHT_BEACON.get())
                    && hung.getValue(FaceMountedBlock.FACING) == Direction.DOWN && light == FULL_LIGHT;
            helper.assertTrue(shining, String.format(KEYSTONE, keystone, FULL_LIGHT, hung, light));
            ticking.forEach(chunk -> lunar.setChunkForced(chunk.x(), chunk.z(), false));
        });
    }

    /**
     * Generates eldritch ground's city round a spot deep in it and asserts that a building the plan stands a gateway
     * for has its arch over its road: at the gateway's span, its tile cap, alien stone or a light beacon over the road's alien
     * tile.
     *
     * @param helper the gametest helper
     */
    public static void gatewaysStandOverCityRoads(GameTestHelper helper) {
        ServerLevel lunar = LunarRuinTests.lunar(helper);
        BlockPos spot = LunarSurfaceBiomes.spotIn(lunar, LunarSurfaceBiomes.ELDRITCH_GROUND);
        helper.assertTrue(spot != null, NO_SPOT);
        BoundingBox read = new BoundingBox(spot.getX() - CITY_REACH - LOAD_MARGIN, 0,
                spot.getZ() - CITY_REACH - LOAD_MARGIN, spot.getX() + CITY_REACH + LOAD_MARGIN, 0,
                spot.getZ() + CITY_REACH + LOAD_MARGIN);
        EldritchCityTests.generateCity(lunar, read);
        List<Building> gated = EldritchCityPlan.buildingsIn(lunar.getSeed(), spot.getX() - CITY_REACH,
                spot.getZ() - CITY_REACH, spot.getX() + CITY_REACH, spot.getZ() + CITY_REACH,
                (x, z) -> LunarSurfaceBiomes.surfaceBiomeAt(lunar, x, z).is(LunarSurfaceBiomes.ELDRITCH_GROUND))
                .stream().filter(building -> EldritchGateways.kindFor(building).isPresent()).toList();
        List<String> spans = gated.stream().map(building -> spanTop(lunar, EldritchGateways.spanFor(building)))
                .toList();
        boolean standing = gated.stream().anyMatch(building -> archesRoad(lunar, EldritchGateways.spanFor(building)));
        helper.assertTrue(standing, String.format(NO_GATEWAY, spot, spans));
        helper.succeed();
    }

    /**
     * Whether a span's column stands an arch at its top, the tile capping its span, alien stone or a light beacon, over
     * the road's alien tile under it.
     */
    private static boolean archesRoad(ServerLevel lunar, EldritchGateways.Span span) {
        int top = lunar.getHeight(Heightmap.Types.WORLD_SURFACE, span.x(), span.z()) - 1;
        BlockState arch = lunar.getBlockState(new BlockPos(span.x(), top, span.z()));
        boolean archBlock = arch.is(GooBlocks.ALIEN_TILE.get()) || arch.is(GooBlocks.ALIEN_STONE.get())
                || arch.is(GooBlocks.LIGHT_BEACON.get());
        for (int y = top - 1; archBlock && y > top - ROAD_UNDER_ARCH; y--) {
            if (lunar.getBlockState(new BlockPos(span.x(), y, span.z())).is(GooBlocks.ALIEN_TILE.get())) {
                return true;
            }
        }
        return false;
    }

    private static String spanTop(ServerLevel lunar, EldritchGateways.Span span) {
        int top = lunar.getHeight(Heightmap.Types.WORLD_SURFACE, span.x(), span.z()) - 1;
        return span + " " + lunar.getBlockState(new BlockPos(span.x(), top, span.z()));
    }

    /** Lays a tile road north and south through a spot on the floor, and a gateway over it at the spot. */
    private static void layGateway(ServerLevel lunar, BlockPos at, EldritchGateways.Kind kind) {
        BuildingLook look = BuildingLook.of(0L);
        BlockState road = EldritchBuildingPiece.stateOf(EldritchBuildings.Part.FLOOR, look);
        for (int dz = -ROAD_REACH; dz <= ROAD_REACH; dz++) {
            lunar.setBlock(at.offset(0, 0, dz), road, Block.UPDATE_CLIENTS);
        }
        EldritchLotPiece.layGateway(lunar, BoundingBox.infinite(), at, kind, true, look);
    }

    private static void assertPlazas(GameTestHelper helper, ServerLevel lunar) {
        assertStands(helper, lunar, RING.above(PIT_HOLDS), GooBlocks.MONOLITH_MARKER.get());
        assertStands(helper, lunar, RING.offset(RING_REACH, 1, 0), GooBlocks.ALIEN_STONE.get());
        BlockPos machine = MACHINE.above(EldritchPlazas.MACHINE_COURSE);
        BlockState holds = lunar.getBlockState(machine);
        helper.assertTrue(EldritchRuinFieldTests.isTech(holds), String.format(CENTREPIECE, "machine plaza", MACHINE,
                "alien tech", machine, holds));
        for (BlockPos basin : List.of(FOUNTAIN, FOUNTAIN.east(), FOUNTAIN.west(), FOUNTAIN.north(), FOUNTAIN.south())) {
            assertStands(helper, lunar, basin, GooBlocks.XENO_OOZE.get());
        }
        for (BlockPos plaza : List.of(RING, MACHINE, FOUNTAIN)) {
            assertStands(helper, lunar, plaza.offset(EldritchPlazas.SQUARE_REACH, 0, EldritchPlazas.SQUARE_REACH),
                    GooBlocks.ALIEN_TILE.get());
        }
    }

    /** Asserts a gateway's leg stands filler stone at a course, or the glyph its gateway marks in it. */
    private static void assertLeg(GameTestHelper helper, ServerLevel lunar, BlockPos at) {
        BlockState stands = lunar.getBlockState(at);
        helper.assertTrue(stands.is(GooBlocks.ALIEN_STONE.get()) || stands.is(GooBlocks.ALIEN_GLYPH.get()),
                String.format(ARCH, "leg's", at, "alien stone or a glyph", at, stands));
    }

    private static void assertStands(GameTestHelper helper, ServerLevel lunar, BlockPos at, Block block) {
        BlockState stands = lunar.getBlockState(at);
        helper.assertTrue(stands.is(block), String.format(ARCH, block, at, block, at, stands));
    }
}
