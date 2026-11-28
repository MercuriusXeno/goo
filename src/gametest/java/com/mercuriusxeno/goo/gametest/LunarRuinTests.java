package com.mercuriusxeno.goo.gametest;

import com.mercuriusxeno.goo.Goo;
import com.mercuriusxeno.goo.lunar.Lunar;
import com.mercuriusxeno.goo.registry.GooBlocks;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.valueproviders.IntProviders;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.function.Consumer;

/**
 * Gametests for the shadowed basins' ruins, each placing one element of the goo:lunar_ruin pool in goo:lunar the way
 * the ruin's jigsaw start places it, sunk into the surface with its processor list run: the sunken vault half buried
 * with its chest, a trace of void crystals on its floor, and its broken walls open onto the sky.
 * decision lunar-holds-meteorites-eldritch-nests-monoliths-and-ruins
 * decision basin-ruin-is-rebuilt-from-alien-structure-blocks
 */
@RegistersGameTests
public final class LunarRuinTests {
    private static final String RUIN_LIES_HALF_BURIED = "ruin_lies_half_buried";
    private static final String RUIN_HOLDS_A_TRACE_OF_VOID = "ruin_holds_a_trace_of_void";
    private static final String RUIN_OPENS_ONTO_THE_SKY = "ruin_opens_onto_the_sky";
    private static final String RUIN_HALL_HOLDS_ITS_LOOT_AND_TRACE = "ruin_hall_holds_its_loot_and_trace";
    private static final String RUIN_TOWER_HOLDS_ITS_LOOT_AND_TRACE = "ruin_tower_holds_its_loot_and_trace";
    private static final String CRYSTALS_BURST_THROUGH_THE_SPLIT_FLOOR = "crystals_burst_through_the_split_floor";
    private static final ResourceKey<StructureProcessorList> RUIN_CRYSTAL_SPLIT = ResourceKey.create(
            Registries.PROCESSOR_LIST, Identifier.fromNamespaceAndPath(Goo.MODID, "lunar_ruin_crystal_split"));
    /** The split's tile floor lies on its template's second layer, over its footing. */
    private static final int SPLIT_FLOOR_LAYER = 1;
    /** The fewest void crystals burst through the split's floor, where the other ruins hold one. */
    private static final int LEAST_SPLIT_CRYSTALS = 3;
    private static final String CRYSTAL_IN_A_CRACK = "The void crystal at %s should stand in a crack of the split's "
            + "tile floor at y %d, alien tile beside it";
    private static final String SPLIT_CRYSTALS = "The split at %s should hold %d to %d void crystals, holds %d";
    private static final ResourceKey<Structure> RUIN = ResourceKey.create(Registries.STRUCTURE,
            Identifier.fromNamespaceAndPath(Goo.MODID, "lunar_ruin"));
    private static final ResourceKey<StructureSet> RUINS = ResourceKey.create(Registries.STRUCTURE_SET,
            Identifier.fromNamespaceAndPath(Goo.MODID, "lunar_ruins"));
    private static final ResourceKey<StructureTemplatePool> RUIN_POOL = ResourceKey.create(Registries.TEMPLATE_POOL,
            Identifier.fromNamespaceAndPath(Goo.MODID, "lunar_ruin"));
    private static final ResourceKey<LootTable> RUIN_LOOT = ResourceKey.create(Registries.LOOT_TABLE,
            Identifier.fromNamespaceAndPath(Goo.MODID, "chests/lunar_ruin"));
    private static final ResourceKey<StructureProcessorList> RUIN_VOID_TRACE = ResourceKey.create(
            Registries.PROCESSOR_LIST, Identifier.fromNamespaceAndPath(Goo.MODID, "lunar_ruin_void_trace"));
    static final Identifier SUNKEN_VAULT = Identifier.fromNamespaceAndPath(Goo.MODID, "lunar_ruin/vault");
    static final Identifier BROKEN_HALL = Identifier.fromNamespaceAndPath(Goo.MODID, "lunar_ruin/hall");
    static final Identifier TOPPLED_TOWER = Identifier.fromNamespaceAndPath(Goo.MODID, "lunar_ruin/tower");
    static final Identifier CRYSTAL_SPLIT = Identifier.fromNamespaceAndPath(Goo.MODID, "lunar_ruin/split");
    /** How far the ruin's start sinks its piece under the surface: lunar_ruin.json's start_height. */
    private static final int SUNK = -4;
    /** Each test's ruin is placed at its own spot, far from the other lunar tests' ground. */
    private static final BlockPos BURIED_SPOT = new BlockPos(1200, 0, 1200);
    private static final BlockPos TRACE_SPOT = new BlockPos(1600, 0, 1400);
    private static final BlockPos SKY_SPOT = new BlockPos(1600, 0, 1000);
    private static final BlockPos HALL_SPOT = new BlockPos(1800, 0, 1200);
    private static final BlockPos TOWER_SPOT = new BlockPos(1800, 0, 1400);
    private static final BlockPos SPLIT_SPOT = new BlockPos(1800, 0, 1000);
    /** The surrounding surface is read this far outside the ruin's box. */
    private static final int OUTSIDE = 3;
    private static final String LIMIT = "limit";
    private static final String LUNAR_REQUIRED = "The server should hold goo:lunar";
    private static final String NO_ELEMENT = "Pool goo:lunar_ruin should hold an element at %s";
    private static final String RUIN_WALLS = "The ruin at %s should stand alien blocks both over and under the "
            + "surrounding surface at y %d, stands %d over and %d under";
    private static final String RUIN_CHEST = "The ruin at %s should hold a chest reading %s, holds %s";
    private static final String RUIN_HOLDS_VOID = "The ruin at %s should hold at least one void crystal, holds %d";
    private static final String RUIN_VOID_CAPPED = "The ruin at %s should hold at most the %d void crystals %s names, "
            + "holds %d";
    private static final String RUIN_TOP_COURSE = "The ruin's top course at y %d should read its alien walls or the "
            + "air over them, reads %s at %s";

    private LunarRuinTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, RUIN_LIES_HALF_BURIED, LunarRuinTests::ruinLiesHalfBuried);
        GooTestFunctions.registerTest(registrar, RUIN_HOLDS_A_TRACE_OF_VOID, LunarRuinTests::ruinHoldsATraceOfVoid);
        GooTestFunctions.registerTest(registrar, RUIN_OPENS_ONTO_THE_SKY, LunarRuinTests::ruinOpensOntoTheSky);
        GooTestFunctions.registerTest(registrar, RUIN_HALL_HOLDS_ITS_LOOT_AND_TRACE,
                LunarRuinTests::ruinHallHoldsItsLootAndTrace);
        GooTestFunctions.registerTest(registrar, RUIN_TOWER_HOLDS_ITS_LOOT_AND_TRACE,
                LunarRuinTests::ruinTowerHoldsItsLootAndTrace);
        GooTestFunctions.registerTest(registrar, CRYSTALS_BURST_THROUGH_THE_SPLIT_FLOOR,
                LunarRuinTests::crystalsBurstThroughTheSplitFloor);
    }

    /**
     * The crystal-split ruin placed at a spot in goo:lunar holds three to the limit its crystal split processor list
     * names of void crystals, each standing in a crack of its tile floor with alien tile beside it, and a chest
     * reading the lunar ruin loot table.
     *
     * @param helper the gametest helper
     */
    public static void crystalsBurstThroughTheSplitFloor(GameTestHelper helper) {
        ServerLevel lunar = lunar(helper);
        BoundingBox box = placeRuin(helper, lunar, CRYSTAL_SPLIT, SPLIT_SPOT);
        int floorY = box.minY() + SPLIT_FLOOR_LAYER;
        int crystals = 0;
        for (BlockPos at : blocksIn(box)) {
            if (!lunar.getBlockState(at).is(GooBlocks.VOID_CRYSTAL.get())) {
                continue;
            }
            crystals++;
            boolean tileBeside = false;
            for (Direction side : Direction.Plane.HORIZONTAL) {
                tileBeside |= lunar.getBlockState(at.relative(side)).is(GooBlocks.ALIEN_TILE.get());
            }
            helper.assertTrue(at.getY() == floorY && tileBeside, String.format(CRYSTAL_IN_A_CRACK, at.immutable(),
                    floorY));
        }
        int most = processorListLimit(lunar, RUIN_CRYSTAL_SPLIT);
        helper.assertTrue(crystals >= LEAST_SPLIT_CRYSTALS && crystals <= most,
                String.format(SPLIT_CRYSTALS, box.getCenter(), LEAST_SPLIT_CRYSTALS, most, crystals));
        assertHoldsTheRuinLoot(helper, lunar, box);
        helper.succeed();
    }

    /**
     * The toppled tower placed at a spot in goo:lunar holds a chest reading the lunar ruin loot table and one to three
     * void crystals.
     *
     * @param helper the gametest helper
     */
    public static void ruinTowerHoldsItsLootAndTrace(GameTestHelper helper) {
        ServerLevel lunar = lunar(helper);
        BoundingBox box = placeRuin(helper, lunar, TOPPLED_TOWER, TOWER_SPOT);
        assertHoldsTheRuinLoot(helper, lunar, box);
        assertHoldsATraceOfVoid(helper, lunar, box);
        helper.succeed();
    }

    /**
     * The broken hall placed at a spot in goo:lunar holds a chest reading the lunar ruin loot table and one to three
     * void crystals.
     *
     * @param helper the gametest helper
     */
    public static void ruinHallHoldsItsLootAndTrace(GameTestHelper helper) {
        ServerLevel lunar = lunar(helper);
        BoundingBox box = placeRuin(helper, lunar, BROKEN_HALL, HALL_SPOT);
        assertHoldsTheRuinLoot(helper, lunar, box);
        assertHoldsATraceOfVoid(helper, lunar, box);
        helper.succeed();
    }

    /**
     * The sunken vault placed at a spot in goo:lunar stands alien blocks both over and under the surface outside its
     * box, holds a chest reading the lunar ruin loot table and one to three void crystals; and the ruins' structure
     * set places the ruin in goo:lunar's biomes.
     *
     * @param helper the gametest helper
     */
    public static void ruinLiesHalfBuried(GameTestHelper helper) {
        ServerLevel lunar = lunar(helper);
        BoundingBox box = placeRuin(helper, lunar, SUNKEN_VAULT, BURIED_SPOT);
        BlockPos outside = new BlockPos(box.minX() - OUTSIDE, 0, box.getCenter().getZ());
        int surfaceY = lunar.getHeight(Heightmap.Types.WORLD_SURFACE, outside.getX(), outside.getZ()) - 1;
        int over = 0;
        int under = 0;
        for (BlockPos at : blocksIn(box)) {
            if (isAlien(lunar.getBlockState(at))) {
                over += at.getY() > surfaceY ? 1 : 0;
                under += at.getY() < surfaceY ? 1 : 0;
            }
        }
        helper.assertTrue(over > 0 && under > 0, String.format(RUIN_WALLS, box.getCenter(), surfaceY, over, under));
        assertHoldsTheRuinLoot(helper, lunar, box);
        assertHoldsATraceOfVoid(helper, lunar, box);
        LunarLandmarkTests.assertSetPlacesInLunar(helper, lunar, RUINS, RUIN);
        helper.succeed();
    }

    /**
     * The sunken vault placed at a spot in goo:lunar holds void crystals inside its box, at least one and at most the
     * limit its void trace processor list names.
     * decision light-side-holds-eldritch-everywhere-and-basin-ruins-with-a-trace-of-void
     *
     * @param helper the gametest helper
     */
    public static void ruinHoldsATraceOfVoid(GameTestHelper helper) {
        ServerLevel lunar = lunar(helper);
        assertHoldsATraceOfVoid(helper, lunar, placeRuin(helper, lunar, SUNKEN_VAULT, TRACE_SPOT));
        helper.succeed();
    }

    /**
     * The sunken vault placed at a spot in goo:lunar opens onto the sky over its broken walls: its box's top course
     * reads the alien walls where a wall stands that high and air everywhere else, the template's empty cells placing
     * nothing.
     *
     * @param helper the gametest helper
     */
    public static void ruinOpensOntoTheSky(GameTestHelper helper) {
        ServerLevel lunar = lunar(helper);
        BoundingBox box = placeRuin(helper, lunar, SUNKEN_VAULT, SKY_SPOT);
        for (BlockPos at : BlockPos.betweenClosed(box.minX(), box.maxY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            BlockState block = lunar.getBlockState(at);
            helper.assertTrue(block.isAir() || isAlien(block), String.format(RUIN_TOP_COURSE, box.maxY(), block,
                    at.immutable()));
        }
        helper.succeed();
    }

    /** Whether a block is one of the alien structure blocks the ruins are built from. */
    static boolean isAlien(BlockState block) {
        return block.is(GooBlocks.ALIEN_STONE.get()) || block.is(GooBlocks.ALIEN_PILLAR.get())
                || block.is(GooBlocks.ALIEN_GLYPH.get()) || block.is(GooBlocks.ALIEN_TILE.get());
    }

    /** Asserts a placed ruin holds a container reading the lunar ruin loot table. */
    static void assertHoldsTheRuinLoot(GameTestHelper helper, ServerLevel lunar, BoundingBox box) {
        String chestLoot = "no chest";
        for (BlockPos at : blocksIn(box)) {
            if (lunar.getBlockEntity(at) instanceof RandomizableContainerBlockEntity chest && chest.getLootTable() != null) {
                chestLoot = chest.getLootTable().identifier().toString();
            }
        }
        helper.assertTrue(chestLoot.equals(RUIN_LOOT.identifier().toString()),
                String.format(RUIN_CHEST, box.getCenter(), RUIN_LOOT.identifier(), chestLoot));
    }

    /** Asserts a placed ruin holds at least one void crystal and at most the void trace's limit. */
    static void assertHoldsATraceOfVoid(GameTestHelper helper, ServerLevel lunar, BoundingBox box) {
        int crystals = voidCrystalsIn(lunar, box);
        helper.assertTrue(crystals >= 1, String.format(RUIN_HOLDS_VOID, box.getCenter(), crystals));
        int most = processorListLimit(lunar, RUIN_VOID_TRACE);
        helper.assertTrue(crystals <= most, String.format(RUIN_VOID_CAPPED, box.getCenter(), most,
                RUIN_VOID_TRACE.identifier(), crystals));
    }

    /** Counts the void crystals inside a box. */
    static int voidCrystalsIn(ServerLevel lunar, BoundingBox box) {
        int crystals = 0;
        for (BlockPos at : blocksIn(box)) {
            crystals += lunar.getBlockState(at).is(GooBlocks.VOID_CRYSTAL.get()) ? 1 : 0;
        }
        return crystals;
    }

    /** Answers the most blocks a processor list's capped processors place, read from their limits. */
    static int processorListLimit(ServerLevel lunar, ResourceKey<StructureProcessorList> list) {
        StructureProcessorList processors = lunar.registryAccess().lookupOrThrow(Registries.PROCESSOR_LIST)
                .getOrThrow(list).value();
        return processors.list().stream()
                .map(processor -> StructureProcessorType.SINGLE_CODEC.encodeStart(JsonOps.INSTANCE, processor)
                        .getOrThrow().getAsJsonObject())
                .filter(processor -> processor.has(LIMIT))
                .mapToInt(processor -> IntProviders.POSITIVE_CODEC.parse(JsonOps.INSTANCE, processor.get(LIMIT))
                        .getOrThrow().maxInclusive())
                .sum();
    }

    static Iterable<BlockPos> blocksIn(BoundingBox box) {
        return BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ());
    }

    static ServerLevel lunar(GameTestHelper helper) {
        ServerLevel lunar = helper.getLevel().getServer().getLevel(Lunar.LEVEL);
        helper.assertTrue(lunar != null, LUNAR_REQUIRED);
        return lunar;
    }

    /**
     * Places one element of the goo:lunar_ruin pool at a spot in goo:lunar as the ruin's jigsaw start places it: its
     * corner at the spot, sunk under the first free height at its centre, unrotated, through the element's own place
     * path so its processor list runs. Answers the placed box.
     */
    static BoundingBox placeRuin(GameTestHelper helper, ServerLevel lunar, Identifier template, BlockPos spot) {
        StructureTemplatePool pool = lunar.registryAccess().lookupOrThrow(Registries.TEMPLATE_POOL)
                .getOrThrow(RUIN_POOL).value();
        StructurePoolElement element = pool.getTemplates().stream().map(Pair::getFirst)
                .filter(candidate -> candidate instanceof SinglePoolElement single
                        && single.getTemplateLocation().equals(template))
                .findFirst().orElse(null);
        helper.assertTrue(element != null, String.format(NO_ELEMENT, template));
        StructureTemplateManager templates = lunar.getServer().getStructureTemplateManager();
        ChunkGenerator generator = lunar.getChunkSource().getGenerator();
        BoundingBox flat = element.getBoundingBox(templates, spot.atY(0), Rotation.NONE);
        ChunkPos.rangeClosed(ChunkPos.containing(new BlockPos(flat.minX() - OUTSIDE, 0, flat.minZ() - OUTSIDE)),
                ChunkPos.containing(new BlockPos(flat.maxX() + OUTSIDE, 0, flat.maxZ() + OUTSIDE)))
                .forEach(chunk -> lunar.getChunk(chunk.x(), chunk.z()));
        int bottom = SUNK + generator.getFirstFreeHeight(flat.getCenter().getX(), flat.getCenter().getZ(),
                Heightmap.Types.WORLD_SURFACE_WG, lunar, lunar.getChunkSource().randomState());
        BlockPos position = spot.atY(bottom);
        BoundingBox box = element.getBoundingBox(templates, position, Rotation.NONE);
        element.place(templates, lunar, lunar.structureManager(), generator, position, position, Rotation.NONE, box,
                lunar.getRandom(), LiquidSettings.APPLY_WATERLOGGING, false);
        return box;
    }
}
