package com.mercuriusxeno.goo.network;

import com.mercuriusxeno.goo.ability.AbilityDefinition;
import com.mercuriusxeno.goo.ability.AbilityRegistry;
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
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Gametests for what a held Level, the ability 26.3 renamed from Flatten,
 * pays: its block price for each block its swath breaks, and nothing for the
 * ticks held; a block the player cannot pay for stands while the rest of the
 * swath goes on.
 * decision flatten-pays-per-block-broken
 */
@RegistersGameTests
public final class LevelPricingTests {
    private static final String LEVEL_PAYS_PER_BLOCK = "level_pays_a_blocks_price_per_block_broken";
    private static final String LEVEL_PAYS_NOTHING_ON_A_LEVEL_FLOOR = "level_pays_nothing_holding_on_a_level_floor";
    private static final String LEVEL_BREAKS_NO_UNPAID_BLOCK = "level_pays_for_and_breaks_no_block_it_cannot_afford";

    private static final BlockPos STAND_POS = new BlockPos(1, 1, 3);
    /** The ground block the cursor rests on: the swath starts above it. */
    private static final BlockPos GROUND = new BlockPos(3, 0, 3);
    /** The block the cursor aims at, the one above the ground. */
    private static final BlockPos AIMED = GROUND.above();
    /** A second block above the plane, inside the swath beside the aimed one. */
    private static final BlockPos BESIDE = AIMED.east();
    private static final int HELD_GOO = 3;
    private static final double FACE_CENTER = 0.5;
    /** Two seconds of levelling, room for the swath to clear. */
    private static final int LEVELLING_TICKS = 40;
    /** Three seconds held on a floor already level. */
    private static final int LEVEL_FLOOR_TICKS = 60;
    /** Ticks after a hold ends before its reading, so a last tick's charge stands. */
    private static final int SETTLE_TICKS = 3;
    private static final Identifier ROCK_LEVEL = Identifier.parse("goo:rock_level");
    private static final String ABILITY_REQUIRED = "Ability registry must hold rock_level";
    private static final String SHOULD_BREAK = "Level should break at least one block above the plane";
    private static final String SHOULD_LEAVE_ONE = "One of the two blocks should stand and one break: %s and %s";
    private static final String SHOULD_RUN_OUT = "The player should hold no rock goo, holds ";
    private static final String DRAINED_WRONG = "The hold should drain %s mb of rock goo, drained %d (%d blocks)";

    private LevelPricingTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, LEVEL_PAYS_PER_BLOCK, LevelPricingTests::levelPaysABlocksPricePerBlockBroken);
        GooTestFunctions.registerTest(registrar, LEVEL_PAYS_NOTHING_ON_A_LEVEL_FLOOR,
                LevelPricingTests::levelPaysNothingHoldingOnALevelFloor);
        GooTestFunctions.registerTest(registrar, LEVEL_BREAKS_NO_UNPAID_BLOCK,
                LevelPricingTests::levelBreaksNoBlockItCannotPayFor);
    }

    /**
     * A Level hold with goo to spare clears a one-block dirt layer over the
     * swath: the player's rock goo falls by the block price for each block
     * broken, and nothing for the ticks held.
     * flatten-pays-per-block-broken
     *
     * @param helper the gametest helper
     */
    public static void levelPaysABlocksPricePerBlockBroken(GameTestHelper helper) {
        List<BlockPos> layer = new ArrayList<>();
        for (BlockPos column : columns()) {
            helper.setBlock(column, Blocks.DIRT);
            helper.setBlock(column.above(), Blocks.DIRT);
            layer.add(column.above());
        }
        ServerPlayer player = leveler(helper);
        int before = rockHeld(player);
        hold(helper, player, LEVELLING_TICKS);
        helper.runAfterDelay(LEVELLING_TICKS + SETTLE_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            int broken = (int) layer.stream().filter(pos -> helper.getBlockState(pos).isAir()).count();
            helper.assertTrue(broken > 0, SHOULD_BREAK);
            assertDrained(helper, blockPrice(helper).times(broken), before - rockHeld(player), broken);
            helper.succeed();
        });
    }

    /**
     * A Level hold on a floor with nothing above its plane for several
     * seconds breaks nothing, and leaves the player's rock goo as it started.
     * flatten-pays-per-block-broken
     *
     * @param helper the gametest helper
     */
    public static void levelPaysNothingHoldingOnALevelFloor(GameTestHelper helper) {
        for (BlockPos column : columns()) {
            helper.setBlock(column, Blocks.DIRT);
        }
        ServerPlayer player = leveler(helper);
        int before = rockHeld(player);
        hold(helper, player, LEVEL_FLOOR_TICKS);
        helper.runAfterDelay(LEVEL_FLOOR_TICKS + SETTLE_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            assertDrained(helper, GooFraction.ZERO, before - rockHeld(player), 0);
            helper.succeed();
        });
    }

    /**
     * A player holding exactly one block price holds Level under two dirt
     * blocks above the plane, which the swath brings to breaking together:
     * one breaks, the other stands, and the rock goo runs out.
     * flatten-pays-per-block-broken
     *
     * @param helper the gametest helper
     */
    public static void levelBreaksNoBlockItCannotPayFor(GameTestHelper helper) {
        for (BlockPos column : columns()) {
            helper.setBlock(column, Blocks.DIRT);
        }
        helper.setBlock(AIMED, Blocks.DIRT);
        helper.setBlock(BESIDE, Blocks.DIRT);
        ServerPlayer player = leveler(helper);
        GooSourceScanner.deplete(player, GooTypes.ROCK, rockHeld(player) - blockPrice(helper).ceiling());
        hold(helper, player, LEVELLING_TICKS);
        helper.runAfterDelay(LEVELLING_TICKS + SETTLE_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            boolean aimedAir = helper.getBlockState(AIMED).isAir();
            boolean besideAir = helper.getBlockState(BESIDE).isAir();
            helper.assertTrue(aimedAir != besideAir, String.format(SHOULD_LEAVE_ONE,
                    helper.getBlockState(AIMED), helper.getBlockState(BESIDE)));
            helper.assertTrue(rockHeld(player) == 0, SHOULD_RUN_OUT + rockHeld(player));
            helper.succeed();
        });
    }

    /**
     * Holds Level every tick with the cursor on the west face of the block
     * above the ground and the plane on the ground's top.
     *
     * @param helper the gametest helper
     * @param player the levelling player
     * @param ticks  how many ticks it lasts
     */
    private static void hold(GameTestHelper helper, ServerPlayer player, int ticks) {
        BlockPos aimed = helper.absolutePos(AIMED);
        Vec3 westFace = new Vec3(aimed.getX(), aimed.getY() + FACE_CENTER, aimed.getZ() + FACE_CENTER);
        GooStreamPayload tick = new GooStreamPayload(GooTypes.id(GooTypes.ROCK), ROCK_LEVEL.toString(),
                player.getEyePosition(), westFace, helper.absolutePos(GROUND), Direction.UP.get3DDataValue());
        for (int held = 1; held <= ticks; held++) {
            helper.runAfterDelay(held, () -> GooStreamHandler.streamTick(player, tick));
        }
    }

    /**
     * The swath's nine columns at the ground's height.
     *
     * @return the ground blocks of the 3x3
     */
    private static List<BlockPos> columns() {
        List<BlockPos> columns = new ArrayList<>();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                columns.add(GROUND.offset(dx, 0, dz));
            }
        }
        return columns;
    }

    private static AbilityDefinition level(GameTestHelper helper) {
        AbilityDefinition level = AbilityRegistry.of(helper.getLevel()).getAbility(ROCK_LEVEL);
        helper.assertTrue(level != null, ABILITY_REQUIRED);
        return level;
    }

    /**
     * Level's price for each block it breaks, its cost, read from the loaded definition.
     *
     * @param helper the gametest helper
     * @return the exact price in mb
     */
    private static GooFraction blockPrice(GameTestHelper helper) {
        return level(helper).cost().exactIn(GooValues.of(helper.getLevel()));
    }

    private static int rockHeld(ServerPlayer player) {
        return GooSourceScanner.aggregateAvailable(player).getOrDefault(GooTypes.ROCK, 0);
    }

    /**
     * Asserts a hold drained the whole mb an exact price comes to, the part
     * of a mb overpaid banked in the player's remainder.
     *
     * @param helper  the gametest helper
     * @param price   the exact price the hold should pay
     * @param drained the mb the hold drained
     * @param blocks  the blocks the price counts, for the message
     */
    private static void assertDrained(GameTestHelper helper, GooFraction price, int drained, int blocks) {
        helper.assertTrue(drained == price.ceiling(), String.format(DRAINED_WRONG, price, drained, blocks));
    }

    @SuppressWarnings("removal") // vanilla marks the mock server player helper for removal and names no replacement
    private static ServerPlayer leveler(GameTestHelper helper) {
        AbilityDefinition level = level(helper);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        Vec3 stand = Vec3.atBottomCenterOf(helper.absolutePos(STAND_POS));
        player.setPos(stand.x, stand.y, stand.z);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(GooItems.GOO_GLOVE.get()));
        player.getInventory().add(GooStacks.createForOutput(GooTypes.ROCK, HELD_GOO * GooStacks.THOUSAND));
        KnownRecipes.teachRequires(player, level);
        return player;
    }
}
