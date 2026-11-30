package com.mercuriusxeno.goo.network;

import com.mercuriusxeno.goo.ability.AbilityDefinition;
import com.mercuriusxeno.goo.ability.AbilityRegistry;
import com.mercuriusxeno.goo.ability.program.SlashStep;
import com.mercuriusxeno.goo.ability.program.Variables;
import com.mercuriusxeno.goo.data.GooFraction;
import com.mercuriusxeno.goo.data.GooValues;
import com.mercuriusxeno.goo.gametest.GooTestFunctions;
import com.mercuriusxeno.goo.gametest.KnownRecipes;
import com.mercuriusxeno.goo.gametest.RegistersGameTests;
import com.mercuriusxeno.goo.item.GooSourceScanner;
import com.mercuriusxeno.goo.item.GooStacks;
import com.mercuriusxeno.goo.registry.GooItems;
import com.mercuriusxeno.goo.type.GooTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Gametests for what a held Reap pays: its crop price, its cost, for each
 * ripe crop its slashes harvest, its hit price for each cut a slash lands on
 * a mob, and nothing for the ticks held; a crop the player cannot pay for
 * stands ripe.
 * decision reap-pays-per-crop-harvested-and-hit
 */
@RegistersGameTests
public final class ReapPricingTests {
    private static final String REAP_PAYS_PER_CROP = "reap_pays_a_crop_price_per_crop_harvested";
    private static final String REAP_PAYS_PER_HIT = "reap_pays_a_hit_price_per_cut_landed";
    private static final String REAP_PAYS_NOTHING_CUTTING_NOTHING = "reap_pays_nothing_cutting_nothing";
    private static final String REAP_HARVESTS_NO_UNPAID_CROP = "reap_pays_for_and_harvests_no_crop_it_cannot_afford";

    private static final BlockPos STAND_POS = new BlockPos(1, 1, 3);
    /** The yaw a player faces east, toward +x, at. */
    private static final float FACING_EAST = -90f;
    /** Two cells east of the player, well inside the slash's area. */
    private static final int CROP_X = 3;
    /** Leaf goo the player holds, thousands: enough for every crop and hit and then some. */
    private static final int HELD_GOO = 10;
    /** A second of the hold, room for several swings. */
    private static final int REAPING_TICKS = 20;
    /** Three seconds of a hold over bare ground. */
    private static final int BARE_GROUND_TICKS = 60;
    /** Ticks after a hold ends before its reading, past the last slash's life. */
    private static final int SETTLE_TICKS = 10;
    private static final BlockPos GOLEM_POS = new BlockPos(CROP_X, 1, STAND_POS.getZ());
    private static final Identifier LEAF_REAP = Identifier.parse("goo:leaf_reap");
    private static final String ABILITY_REQUIRED = "Ability registry must hold leaf_reap";
    private static final String SHOULD_HARVEST = "Reap should harvest at least one ripe crop";
    private static final String SHOULD_CUT = "Reap should cut the golem at least once";
    private static final String SHOULD_LEAVE_ONE = "One crop should be harvested and one stand ripe, harvested %d";
    private static final String SHOULD_RUN_OUT = "The player should hold no leaf goo, holds %d";
    private static final String DRAINED_WRONG = "The hold should drain %s mb of leaf goo, drained %d (%d units)";

    private ReapPricingTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, REAP_PAYS_PER_CROP, ReapPricingTests::reapPaysACropPricePerCrop);
        GooTestFunctions.registerTest(registrar, REAP_PAYS_PER_HIT, ReapPricingTests::reapPaysAHitPricePerCut);
        GooTestFunctions.registerTest(registrar, REAP_PAYS_NOTHING_CUTTING_NOTHING,
                ReapPricingTests::reapPaysNothingOverBareGround);
        GooTestFunctions.registerTest(registrar, REAP_HARVESTS_NO_UNPAID_CROP,
                ReapPricingTests::reapHarvestsNoCropItCannotPayFor);
    }

    /**
     * A Reap hold over a row of ripe wheat harvests the crops its slashes
     * reach: the player's leaf goo falls by the crop price for each crop
     * harvested, and nothing for the ticks held.
     * reap-pays-per-crop-harvested-and-hit
     *
     * @param helper the gametest helper
     */
    public static void reapPaysACropPricePerCrop(GameTestHelper helper) {
        List<BlockPos> crops = plantRipeWheat(helper, List.of(-1, 0, 1));
        ServerPlayer player = reaper(helper);
        int before = leafHeld(player);
        hold(helper, player, REAPING_TICKS);
        helper.runAfterDelay(REAPING_TICKS + SETTLE_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            int harvested = harvestedOf(helper, crops);
            helper.assertTrue(harvested > 0, SHOULD_HARVEST);
            assertDrained(helper, cropPrice(helper).times(harvested), before - leafHeld(player), harvested);
            helper.succeed();
        });
    }

    /**
     * A Reap hold facing an iron golem cuts it with each slash: the player's
     * leaf goo falls by the hit price for each cut that lands, the cuts read
     * from the health the golem lost over the slash's damage.
     * reap-pays-per-crop-harvested-and-hit
     *
     * @param helper the gametest helper
     */
    public static void reapPaysAHitPricePerCut(GameTestHelper helper) {
        Mob golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, GOLEM_POS);
        ServerPlayer player = reaper(helper);
        int before = leafHeld(player);
        hold(helper, player, REAPING_TICKS);
        helper.runAfterDelay(REAPING_TICKS + SETTLE_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            int cuts = Math.round((golem.getMaxHealth() - golem.getHealth())
                    / slash(helper).damage().evaluateFloat(Variables.NONE));
            helper.assertTrue(cuts > 0, SHOULD_CUT);
            assertDrained(helper, hitPrice(helper).times(cuts), before - leafHeld(player), cuts);
            helper.succeed();
        });
    }

    /**
     * A Reap hold over bare ground for several seconds harvests no crop and
     * cuts no mob, and leaves the player's leaf goo as it started.
     * reap-pays-per-crop-harvested-and-hit
     *
     * @param helper the gametest helper
     */
    public static void reapPaysNothingOverBareGround(GameTestHelper helper) {
        ServerPlayer player = reaper(helper);
        int before = leafHeld(player);
        hold(helper, player, BARE_GROUND_TICKS);
        helper.runAfterDelay(BARE_GROUND_TICKS + SETTLE_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            assertDrained(helper, GooFraction.ZERO, before - leafHeld(player), 0);
            helper.succeed();
        });
    }

    /**
     * A player holding exactly one crop price holds Reap over two ripe crops:
     * one is harvested, the other stands ripe, and the leaf goo runs out.
     * reap-pays-per-crop-harvested-and-hit
     *
     * @param helper the gametest helper
     */
    public static void reapHarvestsNoCropItCannotPayFor(GameTestHelper helper) {
        List<BlockPos> crops = plantRipeWheat(helper, List.of(0, 1));
        ServerPlayer player = reaper(helper);
        GooSourceScanner.deplete(player, GooTypes.LEAF, leafHeld(player) - cropPrice(helper).ceiling());
        hold(helper, player, REAPING_TICKS);
        helper.runAfterDelay(REAPING_TICKS + SETTLE_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            int harvested = harvestedOf(helper, crops);
            helper.assertTrue(harvested == 1, String.format(SHOULD_LEAVE_ONE, harvested));
            helper.assertTrue(leafHeld(player) == 0, String.format(SHOULD_RUN_OUT, leafHeld(player)));
            helper.succeed();
        });
    }

    /**
     * Plants ripe wheat on moist farmland in the crop column, at each offset north or south of the player's row.
     *
     * @param helper  the gametest helper
     * @param offsets the cells' offsets along z from the player's row
     * @return the crop cells
     */
    private static List<BlockPos> plantRipeWheat(GameTestHelper helper, List<Integer> offsets) {
        List<BlockPos> crops = new ArrayList<>();
        for (int offset : offsets) {
            BlockPos pos = new BlockPos(CROP_X, 1, STAND_POS.getZ() + offset);
            helper.setBlock(pos.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE,
                    FarmlandBlock.MAX_MOISTURE));
            helper.setBlock(pos, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, CropBlock.MAX_AGE));
            crops.add(pos);
        }
        return crops;
    }

    /**
     * The crops a hold harvested: each reaped crop stands replanted short of ripe.
     *
     * @param helper the gametest helper
     * @param crops  the crop cells
     * @return how many were harvested
     */
    private static int harvestedOf(GameTestHelper helper, List<BlockPos> crops) {
        return (int) crops.stream().filter(pos -> helper.getBlockState(pos).getValue(CropBlock.AGE)
                < CropBlock.MAX_AGE).count();
    }

    private static AbilityDefinition reap(GameTestHelper helper) {
        AbilityDefinition reap = AbilityRegistry.of(helper.getLevel()).getAbility(LEAF_REAP);
        helper.assertTrue(reap != null, ABILITY_REQUIRED);
        return reap;
    }

    private static SlashStep slash(GameTestHelper helper) {
        return reap(helper).behaviors().stream().filter(SlashStep.class::isInstance).map(SlashStep.class::cast)
                .findFirst().orElseThrow();
    }

    /**
     * Reap's price for each crop it harvests, its cost, read from the loaded definition.
     *
     * @param helper the gametest helper
     * @return the exact price in mb
     */
    private static GooFraction cropPrice(GameTestHelper helper) {
        return reap(helper).cost().exactIn(GooValues.of(helper.getLevel()));
    }

    /**
     * Reap's price for each cut that lands, its slash step's hit cost, read from the loaded definition.
     *
     * @param helper the gametest helper
     * @return the exact price in mb
     */
    private static GooFraction hitPrice(GameTestHelper helper) {
        return reap(helper).cost().unitPriceIn(slash(helper).hitCost(), () -> GooValues.of(helper.getLevel()));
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
     * @param units   the units the price counts, for the message
     */
    private static void assertDrained(GameTestHelper helper, GooFraction price, int drained, int units) {
        helper.assertTrue(drained == price.ceiling(), String.format(DRAINED_WRONG, price, drained, units));
    }

    /**
     * Holds Reap each tick of a hold from the first tick on.
     *
     * @param helper the gametest helper
     * @param player the reaping player
     * @param ticks  how many ticks it lasts
     */
    private static void hold(GameTestHelper helper, ServerPlayer player, int ticks) {
        GooStreamPayload tick = GooStreamPayload.unplaned(GooTypes.id(GooTypes.LEAF), LEAF_REAP.toString(),
                player.getEyePosition(), player.getEyePosition());
        for (int held = 1; held <= ticks; held++) {
            helper.runAfterDelay(held, () -> GooStreamHandler.streamTick(player, tick));
        }
    }

    @SuppressWarnings("removal") // vanilla marks the mock server player helper for removal and names no replacement
    private static ServerPlayer reaper(GameTestHelper helper) {
        AbilityDefinition reap = reap(helper);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        Vec3 stand = Vec3.atBottomCenterOf(helper.absolutePos(STAND_POS));
        player.setPos(stand.x, stand.y, stand.z);
        player.setYRot(FACING_EAST);
        player.setYHeadRot(FACING_EAST);
        player.setXRot(0f);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(GooItems.GOO_GLOVE.get()));
        player.getInventory().add(GooStacks.createForOutput(GooTypes.LEAF, HELD_GOO * GooStacks.THOUSAND));
        KnownRecipes.teachRequires(player, reap);
        return player;
    }
}
