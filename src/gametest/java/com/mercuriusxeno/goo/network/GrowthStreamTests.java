package com.mercuriusxeno.goo.network;

import com.mercuriusxeno.goo.ability.AbilityDefinition;
import com.mercuriusxeno.goo.ability.AbilityRegistry;
import com.mercuriusxeno.goo.data.GooFraction;
import com.mercuriusxeno.goo.data.GooValues;
import com.mercuriusxeno.goo.gametest.KnownRecipes;
import com.mercuriusxeno.goo.item.GooSourceScanner;
import com.mercuriusxeno.goo.item.GooStacks;
import com.mercuriusxeno.goo.registry.GooItems;
import com.mercuriusxeno.goo.type.GooTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.List;
import java.util.function.Consumer;
import com.mercuriusxeno.goo.gametest.GooTestFunctions;
import com.mercuriusxeno.goo.gametest.RegistersGameTests;

/**
 * Gametests for leaf growth: a held stream random-ticks the plants in its
 * cone, so wheat planted three blocks ahead of the player ripens a stage a
 * tick while each draw is held sure, and a vine there spreads (decision
 * growth-breeze-ticks-plants).
 */
@RegistersGameTests
public final class GrowthStreamTests {
    private static final String GROWTH_MATURES_WHEAT = "growth_matures_wheat";
    private static final String GROWTH_SPREADS_A_VINE = "growth_spreads_a_vine";

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, GROWTH_MATURES_WHEAT, GrowthStreamTests::growthMaturesWheat);
        GooTestFunctions.registerTest(registrar, GROWTH_SPREADS_A_VINE, GrowthStreamTests::growthSpreadsAVine);
        GooTestFunctions.registerTest(registrar, GROWTH_PAYS_PER_STAGE, GrowthStreamTests::growthPaysAPricePerStage);
        GooTestFunctions.registerTest(registrar, GROWTH_PAYS_NOTHING_GROWING_NOTHING,
                GrowthStreamTests::growthPaysNothingOverFullGrownCrops);
        GooTestFunctions.registerTest(registrar, GROWTH_GROWS_NO_UNPAID_STAGE,
                GrowthStreamTests::growthGrowsNoStageItCannotPayFor);
    }

    private static final String GROWTH_PAYS_PER_STAGE = "growth_pays_a_price_per_stage_grown";
    private static final String GROWTH_PAYS_NOTHING_GROWING_NOTHING = "growth_pays_nothing_over_full_grown_crops";
    private static final String GROWTH_GROWS_NO_UNPAID_STAGE = "growth_pays_for_and_grows_no_stage_it_cannot_afford";
    /** Ticks of the pricing hold over young wheat, a stage a tick for each crop. */
    private static final int PRICED_HOLD_TICKS = 3;
    /** Three seconds of a hold over full grown wheat. */
    private static final int FULL_GROWN_HOLD_TICKS = 60;
    /** Ticks after a hold ends before its reading, so a last tick's charge stands. */
    private static final int PRICED_SETTLE_TICKS = 2;
    private static final String SHOULD_GROW = "Growth should grow the young wheat at least a stage";
    private static final String SHOULD_GROW_ONE_STAGE = "Growth holding one stage's price should grow one stage, grew %d";
    private static final String SHOULD_RUN_OUT = "The player should hold no leaf goo, holds %d";
    private static final String DRAINED_WRONG = "The hold should drain %s mb of leaf goo, drained %d (%d stages)";


    private static final BlockPos STAND_POS = new BlockPos(0, 1, 2);
    /** Three blocks east of the player, at its height, on farmland the test lays. */
    private static final BlockPos WHEAT_POS = STAND_POS.east(3);
    /** The yaw a player faces east, toward +x, at. */
    private static final float FACING_EAST = -90f;
    /** Pitch down from the eye toward the wheat's middle three blocks off. */
    private static final float LOOKING_AT_WHEAT = 20.5f;
    /** Leaf goo the player holds, thousands: enough to pay for the whole hold and then some. */
    private static final int HELD_GOO = 10;
    private static final Identifier LEAF_GROWTH = Identifier.parse("goo:leaf_growth");
    private static final String ABILITY_REQUIRED = "Ability registry must hold leaf_growth";
    private static final String SHOULD_SPREAD = "A crowded vine patch under the breeze should grow from %d, stands %d";
    /** The wall the vines hang on runs from the floor four blocks up, three wide. */
    private static final int VINE_WALL_TOP = 4;
    private static final int VINE_PATCH_MIN_Z = 1;
    private static final int VINE_PATCH_MAX_Z = 3;
    /** The patch's two rows of three: six vines, past the five vanilla's random tick spreads within. */
    private static final int VINE_PATCH_LOW = 2;
    private static final int VINE_PATCH_HIGH = 3;
    private static final String SHOULD_RIPEN = "Wheat under the breeze should ripen within the hold, stands at age %d";

    private GrowthStreamTests() {
    }

    /**
     * A mock player holds Growth on freshly planted wheat on moist farmland
     * for a tick per age the wheat has to grow, each random tick the stream
     * deals drawing sure, and the wheat stands at its full age on the tick
     * after the hold ends.
     * gametests-waiting-on-a-random-draw-are-found-and-made-deterministic
     *
     * @param helper the gametest helper
     */
    public static void growthMaturesWheat(GameTestHelper helper) {
        helper.setBlock(WHEAT_POS.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE,
                FarmlandBlock.MAX_MOISTURE));
        helper.setBlock(WHEAT_POS, Blocks.WHEAT);
        ServerPlayer player = grower(helper);
        holdGrowth(helper, player, CropBlock.MAX_AGE);
        helper.runAtTickTime(CropBlock.MAX_AGE + 1, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            BlockState wheat = helper.getBlockState(WHEAT_POS);
            helper.assertTrue(wheat.is(Blocks.WHEAT) && wheat.getValue(CropBlock.AGE) == CropBlock.MAX_AGE,
                    String.format(SHOULD_RIPEN, wheat.getValue(CropBlock.AGE)));
            helper.succeed();
        });
    }

    // Holds Growth for a number of ticks from the first, each stream tick's plants drawing sure.
    private static void holdGrowth(GameTestHelper helper, ServerPlayer player, int ticks) {
        GooStreamPayload tick = GooStreamPayload.unplaned(GooTypes.id(GooTypes.LEAF), LEAF_GROWTH.toString(),
                player.getEyePosition(), player.getEyePosition());
        for (int held = 1; held <= ticks; held++) {
            helper.runAfterDelay(held, () -> SureDraws.streamTick(player, tick));
        }
    }

    /**
     * A mock player holds Growth for one tick on a patch of six vines on a
     * stone wall, a patch crowded past the five vanilla's random tick lets
     * spread, its random tick drawing sure, and the patch has grown on the
     * tick after: hanging longer below or creeping along the wall.
     * gametests-waiting-on-a-random-draw-are-found-and-made-deterministic
     *
     * @param helper the gametest helper
     */
    public static void growthSpreadsAVine(GameTestHelper helper) {
        for (int z = VINE_PATCH_MIN_Z; z <= VINE_PATCH_MAX_Z; z++) {
            for (int y = 1; y <= VINE_WALL_TOP; y++) {
                helper.setBlock(new BlockPos(WHEAT_POS.getX() + 1, y, z), Blocks.STONE);
            }
            for (int y = VINE_PATCH_LOW; y <= VINE_PATCH_HIGH; y++) {
                helper.setBlock(new BlockPos(WHEAT_POS.getX(), y, z),
                        Blocks.VINE.defaultBlockState().setValue(VineBlock.EAST, true));
            }
        }
        int planted = vinesIn(helper);
        ServerPlayer player = grower(helper);
        holdGrowth(helper, player, 1);
        helper.runAtTickTime(2, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            int grown = vinesIn(helper);
            helper.assertTrue(grown > planted, String.format(SHOULD_SPREAD, planted, grown));
            helper.succeed();
        });
    }

    /**
     * A Growth hold over a row of young wheat grows each crop a stage a tick:
     * the player's leaf goo falls by Growth's price, its cost, for each stage
     * the crops' ages rose, and nothing for the ticks held.
     * growth-pays-per-plant-stage-grown
     *
     * @param helper the gametest helper
     */
    public static void growthPaysAPricePerStage(GameTestHelper helper) {
        List<BlockPos> wheat = plantWheat(helper, 0);
        ServerPlayer player = grower(helper);
        int before = leafHeld(player);
        int agesBefore = agesOf(helper, wheat);
        holdGrowth(helper, player, PRICED_HOLD_TICKS);
        helper.runAtTickTime(PRICED_HOLD_TICKS + PRICED_SETTLE_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            int stages = agesOf(helper, wheat) - agesBefore;
            helper.assertTrue(stages > 0, SHOULD_GROW);
            assertDrained(helper, stagePrice(helper).times(stages), before - leafHeld(player), stages);
            helper.succeed();
        });
    }

    /**
     * A Growth hold over full grown wheat for several seconds grows nothing,
     * and leaves the player's leaf goo as it started.
     * growth-pays-per-plant-stage-grown
     *
     * @param helper the gametest helper
     */
    public static void growthPaysNothingOverFullGrownCrops(GameTestHelper helper) {
        plantWheat(helper, CropBlock.MAX_AGE);
        ServerPlayer player = grower(helper);
        int before = leafHeld(player);
        holdGrowth(helper, player, FULL_GROWN_HOLD_TICKS);
        helper.runAtTickTime(FULL_GROWN_HOLD_TICKS + PRICED_SETTLE_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            assertDrained(helper, GooFraction.ZERO, before - leafHeld(player), 0);
            helper.succeed();
        });
    }

    /**
     * A player holding exactly one stage's price holds Growth over a row of
     * young wheat: the crops' ages rise by one stage in all and the leaf goo
     * runs out.
     * growth-pays-per-plant-stage-grown
     *
     * @param helper the gametest helper
     */
    public static void growthGrowsNoStageItCannotPayFor(GameTestHelper helper) {
        List<BlockPos> wheat = plantWheat(helper, 0);
        ServerPlayer player = grower(helper);
        GooSourceScanner.deplete(player, GooTypes.LEAF, leafHeld(player) - stagePrice(helper).ceiling());
        int agesBefore = agesOf(helper, wheat);
        holdGrowth(helper, player, PRICED_HOLD_TICKS);
        helper.runAtTickTime(PRICED_HOLD_TICKS + PRICED_SETTLE_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            int stages = agesOf(helper, wheat) - agesBefore;
            helper.assertTrue(stages == 1, String.format(SHOULD_GROW_ONE_STAGE, stages));
            helper.assertTrue(leafHeld(player) == 0, String.format(SHOULD_RUN_OUT, leafHeld(player)));
            helper.succeed();
        });
    }

    /**
     * Plants wheat at an age on moist farmland in the wheat cell and the cell on either side of it.
     *
     * @param helper the gametest helper
     * @param age    the age the wheat is planted at
     * @return the wheat cells
     */
    private static List<BlockPos> plantWheat(GameTestHelper helper, int age) {
        List<BlockPos> wheat = List.of(WHEAT_POS.north(), WHEAT_POS, WHEAT_POS.south());
        for (BlockPos pos : wheat) {
            helper.setBlock(pos.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE,
                    FarmlandBlock.MAX_MOISTURE));
            helper.setBlock(pos, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, age));
        }
        return wheat;
    }

    private static int agesOf(GameTestHelper helper, List<BlockPos> wheat) {
        return wheat.stream().mapToInt(pos -> helper.getBlockState(pos).getValue(CropBlock.AGE)).sum();
    }

    /**
     * Growth's price for each stage it grows, its cost, read from the loaded definition.
     *
     * @param helper the gametest helper
     * @return the exact price in mb
     */
    private static GooFraction stagePrice(GameTestHelper helper) {
        AbilityDefinition growth = AbilityRegistry.of(helper.getLevel()).getAbility(LEAF_GROWTH);
        helper.assertTrue(growth != null, ABILITY_REQUIRED);
        return growth.cost().exactIn(GooValues.of(helper.getLevel()));
    }

    private static int leafHeld(ServerPlayer player) {
        return GooSourceScanner.aggregateAvailable(player).getOrDefault(GooTypes.LEAF, 0);
    }

    /**
     * Asserts a hold drained the whole mb an exact price comes to, the part
     * of a mb overpaid banked in the player's remainder.
     *
     * @param helper  the gametest helper
     * @param price   the exact price the hold should pay
     * @param drained the mb the hold drained
     * @param stages  the stages the price counts, for the message
     */
    private static void assertDrained(GameTestHelper helper, GooFraction price, int drained, int stages) {
        helper.assertTrue(drained == price.ceiling(), String.format(DRAINED_WRONG, price, drained, stages));
    }

    private static int vinesIn(GameTestHelper helper) {
        int vines = 0;
        for (int y = 0; y <= VINE_WALL_TOP + 1; y++) {
            for (int z = VINE_PATCH_MIN_Z - 1; z <= VINE_PATCH_MAX_Z + 1; z++) {
                vines += helper.getBlockState(new BlockPos(WHEAT_POS.getX(), y, z)).is(Blocks.VINE) ? 1 : 0;
            }
        }
        return vines;
    }

    @SuppressWarnings("removal") // vanilla marks the mock server player helper for removal and names no replacement
    private static ServerPlayer grower(GameTestHelper helper) {
        AbilityDefinition growth = AbilityRegistry.of(helper.getLevel()).getAbility(LEAF_GROWTH);
        helper.assertTrue(growth != null, ABILITY_REQUIRED);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        Vec3 stand = Vec3.atBottomCenterOf(helper.absolutePos(STAND_POS));
        player.setPos(stand.x, stand.y, stand.z);
        player.setYRot(FACING_EAST);
        player.setXRot(LOOKING_AT_WHEAT);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(GooItems.GOO_GLOVE.get()));
        player.getInventory().add(GooStacks.createForOutput(GooTypes.LEAF, HELD_GOO * GooStacks.THOUSAND));
        KnownRecipes.teachRequires(player, growth);
        return player;
    }
}
