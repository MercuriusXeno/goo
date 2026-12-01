package com.mercuriusxeno.goo.gametest;

import com.mercuriusxeno.goo.block.alientech.MetronomeBlock;
import com.mercuriusxeno.goo.lunar.AlienTech;
import com.mercuriusxeno.goo.lunar.BuildingLook;
import com.mercuriusxeno.goo.lunar.BuildingVarietal;
import com.mercuriusxeno.goo.lunar.EldritchBuildingPiece;
import com.mercuriusxeno.goo.lunar.EldritchShrines;
import com.mercuriusxeno.goo.registry.GooBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.List;
import java.util.function.Consumer;

/**
 * Gametests for eldritch ground's shrines and the alien tech its buildings hold: each of the four shrines built from
 * its piece on a flat floor in goo:lunar stands its varietal's shape, and an altar's light beacon and a metronome stood
 * through the buildings' tech placement run as a player's powered ones do and drop themselves when mined.
 * decision eldritch-shrines-come-as-altar-sunken-monolith-and-roofed
 * decision alien-tech-in-buildings-runs-and-can-be-mined
 */
@RegistersGameTests
public final class EldritchShrineTests {

    private static final String ELDRITCH_SHRINES_BUILD_THEIR_VARIETALS = "eldritch_shrines_build_their_varietals";
    private static final String ALIEN_TECH_STANDS_SWITCHED_ON_AND_DROPS_ITSELF =
            "alien_tech_stands_switched_on_and_drops_itself";
    /** The shrines' flat floor, far from every other lunar test's ground, deep enough for the sunken shrine. */
    private static final BlockPos FLOOR_CORNER = new BlockPos(6200, 120, 6000);
    private static final int FLOOR_LENGTH = 48;
    private static final int FLOOR_DEPTH = 24;
    private static final int FLOOR_THICKNESS = 8;
    private static final BlockPos ALTAR = FLOOR_CORNER.offset(6, 0, 8);
    private static final BlockPos SUNKEN = FLOOR_CORNER.offset(16, 0, 8);
    private static final BlockPos MONOLITH = FLOOR_CORNER.offset(26, 0, 8);
    private static final BlockPos ROOFED = FLOOR_CORNER.offset(36, 0, 8);
    /** The tech test's own floor, and the metronome's place on it beside the shrine. */
    private static final BlockPos TECH_FLOOR_CORNER = new BlockPos(6300, 120, 6000);
    private static final int TECH_FLOOR_SIDE = 16;
    private static final BlockPos TECH_ALTAR = TECH_FLOOR_CORNER.offset(6, 0, 6);
    /** The metronome stands on a stone floor in the test's own bay, whose chunk ticks. */
    private static final BlockPos METRONOME_IN_BAY = new BlockPos(1, 2, 1);
    /** The designs' places, from each shrine's origin. */
    private static final int REACH = 2;
    private static final int ON_THE_ALTAR = 2;
    private static final int PILLAR_HEIGHT = 2;
    private static final int CHAMBER_FLOOR = -4;
    private static final int CHAMBER_BOTTOM = -3;
    private static final int CHAMBER_BACK = -2;
    private static final int CANOPY = 4;
    /** The most seeds searched for an altar holding a light beacon. */
    private static final long SEEDS_SEARCHED = 256L;
    private static final int FULL_LIGHT = 15;

    private static final String SHRINE_BLOCK = "The %s shrine at %s should stand %s at %s, stands %s";
    private static final String CACHE = "The %s shrine should hold its cache at %s rolling the small eldritch cache, holds %s";
    private static final String BELOW_GROUND = "The sunken shrine's floor at %s should lie under the ground's top at y %d";
    private static final String NO_BEACON_SEED = "Some seed should set an altar holding a light beacon";
    private static final String BEACON_LIGHT = "The altar's light beacon at %s should give light %d, gives %d";
    private static final String BEACON_RAIL = "The altar's light beacon at %s should lay light rail over it at %s, finds %s";
    private static final String METRONOME_PULSE = "The metronome at %s should turn its front on and back off, on %b off %b";
    private static final String DROPS = "The %s mined at %s should drop itself, drops %s";

    private EldritchShrineTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, ELDRITCH_SHRINES_BUILD_THEIR_VARIETALS,
                EldritchShrineTests::eldritchShrinesBuildTheirVarietals);
        GooTestFunctions.registerTest(registrar, ALIEN_TECH_STANDS_SWITCHED_ON_AND_DROPS_ITSELF,
                EldritchShrineTests::alienTechStandsSwitchedOnAndDropsItself);
    }

    /**
     * Lays a flat floor in goo:lunar and builds each shrine's piece on it, facing south: an altar shrine's
     * platform holds an altar capped in its seed's style with a cache on it between two short pillars; a sunken shrine's
     * tile floor lies four blocks under the ground with a cache on it; a monolith shrine's marker stands in a ring of
     * tile; a roofed
     * shrine's four pillars hold up a tile canopy over a cache.
     *
     * @param helper the gametest helper
     */
    public static void eldritchShrinesBuildTheirVarietals(GameTestHelper helper) {
        ServerLevel lunar = LunarRuinTests.lunar(helper);
        EldritchCityTests.layFloor(lunar, FLOOR_CORNER, FLOOR_LENGTH, FLOOR_DEPTH, FLOOR_THICKNESS);
        EldritchCityTests.build(lunar, BuildingVarietal.ALTAR, ALTAR, 0L, 1);
        EldritchCityTests.build(lunar, BuildingVarietal.SUNKEN, SUNKEN, 0L, 1);
        EldritchCityTests.build(lunar, BuildingVarietal.MONOLITH, MONOLITH, 0L, 1);
        EldritchCityTests.build(lunar, BuildingVarietal.ROOFED, ROOFED, 0L, 1);
        for (int dx = -REACH; dx <= REACH; dx++) {
            for (int dz = -REACH; dz <= REACH; dz++) {
                assertWall(helper, lunar, BuildingVarietal.ALTAR, ALTAR.offset(dx, 0, dz));
                assertStands(helper, lunar, BuildingVarietal.ROOFED, ROOFED.offset(dx, CANOPY, dz),
                        GooBlocks.ALIEN_TILE.get());
            }
        }
        assertWall(helper, lunar, BuildingVarietal.ALTAR, ALTAR.above());
        assertCache(helper, lunar, BuildingVarietal.ALTAR, ALTAR.above(ON_THE_ALTAR));
        for (int dy = 1; dy <= PILLAR_HEIGHT; dy++) {
            assertStands(helper, lunar, BuildingVarietal.ALTAR, ALTAR.offset(-REACH, dy, 0), GooBlocks.ALIEN_PILLAR.get());
            assertStands(helper, lunar, BuildingVarietal.ALTAR, ALTAR.offset(REACH, dy, 0), GooBlocks.ALIEN_PILLAR.get());
        }
        BlockPos sunkenFloor = SUNKEN.offset(0, CHAMBER_FLOOR, CHAMBER_BACK);
        assertStands(helper, lunar, BuildingVarietal.SUNKEN, sunkenFloor, GooBlocks.ALIEN_TILE.get());
        helper.assertTrue(sunkenFloor.getY() < SUNKEN.getY(), String.format(BELOW_GROUND, sunkenFloor, SUNKEN.getY()));
        assertCache(helper, lunar, BuildingVarietal.SUNKEN, SUNKEN.offset(0, CHAMBER_BOTTOM, CHAMBER_BACK));
        assertStands(helper, lunar, BuildingVarietal.MONOLITH, MONOLITH.above(), GooBlocks.MONOLITH_MARKER.get());
        for (BlockPos ring : List.of(MONOLITH.north(), MONOLITH.south(), MONOLITH.east(), MONOLITH.west(),
                MONOLITH.north().east(), MONOLITH.south().west())) {
            assertStands(helper, lunar, BuildingVarietal.MONOLITH, ring, GooBlocks.ALIEN_TILE.get());
        }
        for (int dy = 1; dy < CANOPY; dy++) {
            assertStands(helper, lunar, BuildingVarietal.ROOFED, ROOFED.offset(REACH, dy, -REACH),
                    GooBlocks.ALIEN_PILLAR.get());
            assertStands(helper, lunar, BuildingVarietal.ROOFED, ROOFED.offset(-REACH, dy, REACH),
                    GooBlocks.ALIEN_PILLAR.get());
        }
        assertCache(helper, lunar, BuildingVarietal.ROOFED, ROOFED.above());
        helper.succeed();
    }

    /**
     * Builds an altar shrine holding a light beacon through its piece on a flat floor in goo:lunar, and stands a
     * metronome through the buildings' tech placement in the test's bay: the beacon gives full light and, once it ticks, lays light
     * rail in the air over it; the metronome turns its front on and back off; then a player mines each and each drops
     * itself. The floor's chunks are held ticking for the test, as a player standing there holds them.
     *
     * @param helper the gametest helper
     */
    public static void alienTechStandsSwitchedOnAndDropsItself(GameTestHelper helper) {
        ServerLevel lunar = LunarRuinTests.lunar(helper);
        EldritchCityTests.layFloor(lunar, TECH_FLOOR_CORNER, TECH_FLOOR_SIDE, TECH_FLOOR_SIDE, FLOOR_THICKNESS);
        long seed = beaconAltarSeed(helper);
        EldritchCityTests.build(lunar, BuildingVarietal.ALTAR, TECH_ALTAR, seed, 1);
        BlockPos beacon = TECH_ALTAR.above(ON_THE_ALTAR);
        helper.setBlock(METRONOME_IN_BAY.below(), Blocks.STONE);
        BlockPos metronome = helper.absolutePos(METRONOME_IN_BAY);
        AlienTech.stand(helper.getLevel(), metronome, GooBlocks.METRONOME.get().defaultBlockState(), Block.UPDATE_ALL);
        List<ChunkPos> ticking = ChunkPos.rangeClosed(ChunkPos.containing(TECH_FLOOR_CORNER),
                ChunkPos.containing(TECH_FLOOR_CORNER.offset(TECH_FLOOR_SIDE, 0, TECH_FLOOR_SIDE))).toList();
        ticking.forEach(chunk -> lunar.setChunkForced(chunk.x(), chunk.z(), true));
        boolean[] pulsed = new boolean[2];
        helper.startSequence()
                .thenWaitUntil(() -> {
                    boolean powered = helper.getLevel().getBlockState(metronome).getValue(MetronomeBlock.POWERED);
                    pulsed[0] |= powered;
                    pulsed[1] |= pulsed[0] && !powered;
                    int light = lunar.getBrightness(LightLayer.BLOCK, beacon);
                    helper.assertTrue(light == FULL_LIGHT, String.format(BEACON_LIGHT, beacon, FULL_LIGHT, light));
                    BlockState over = lunar.getBlockState(beacon.above());
                    helper.assertTrue(over.is(GooBlocks.LIGHT_RAIL.get()), String.format(BEACON_RAIL, beacon,
                            beacon.above(), over));
                    helper.assertTrue(pulsed[1], String.format(METRONOME_PULSE, metronome, pulsed[0], pulsed[1]));
                })
                .thenExecute(() -> {
                    assertMinedDropsItself(helper, lunar, beacon, GooBlocks.LIGHT_BEACON.get());
                    assertMinedDropsItself(helper, helper.getLevel(), metronome, GooBlocks.METRONOME.get());
                    ticking.forEach(chunk -> lunar.setChunkForced(chunk.x(), chunk.z(), false));
                })
                .thenSucceed();
    }

    /** The first seed setting an altar that holds a light beacon. */
    private static long beaconAltarSeed(GameTestHelper helper) {
        for (long seed = 0L; seed < SEEDS_SEARCHED; seed++) {
            if (EldritchShrines.holdsTech(seed) && BuildingLook.of(seed).tech() == AlienTech.LIGHT_BEACON) {
                return seed;
            }
        }
        helper.fail(NO_BEACON_SEED);
        return 0L;
    }

    /** Asserts a block of a shrine's wall stands at a spot, in whatever cap, end or filler its seed draws. */
    private static void assertWall(GameTestHelper helper, ServerLevel lunar, BuildingVarietal varietal, BlockPos at) {
        BlockState stands = lunar.getBlockState(at);
        helper.assertTrue(EldritchCityTests.isCityBlock(stands), String.format(SHRINE_BLOCK, varietal.spoken(), at,
                "an alien block", at, stands));
    }

    private static void assertStands(GameTestHelper helper, ServerLevel lunar, BuildingVarietal varietal, BlockPos at,
            Block block) {
        BlockState stands = lunar.getBlockState(at);
        helper.assertTrue(stands.is(block), String.format(SHRINE_BLOCK, varietal.spoken(), at, block, at, stands));
    }

    private static void assertCache(GameTestHelper helper, ServerLevel lunar, BuildingVarietal varietal, BlockPos at) {
        Object rolled = lunar.getBlockEntity(at) instanceof RandomizableContainerBlockEntity cache
                && lunar.getBlockState(at).is(GooBlocks.ALIEN_CACHE.get()) ? cache.getLootTable() : null;
        helper.assertTrue(EldritchBuildingPiece.CACHE_LOOT.equals(rolled), String.format(CACHE, varietal.spoken(), at,
                rolled));
    }

    private static void assertMinedDropsItself(GameTestHelper helper, ServerLevel lunar, BlockPos at, Block block) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
        lunar.destroyBlock(at, true, player);
        List<ItemEntity> drops = lunar.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(1.0));
        boolean itself = drops.stream().anyMatch(drop -> drop.getItem().is(block.asItem()));
        helper.assertTrue(itself, String.format(DROPS, block, at, drops.stream().map(ItemEntity::getItem).toList()));
        drops.forEach(ItemEntity::discard);
    }
}
