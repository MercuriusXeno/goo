package com.mercuriusxeno.goo.network;

import com.mercuriusxeno.goo.ability.AbilityDefinition;
import com.mercuriusxeno.goo.ability.AbilityRegistry;
import com.mercuriusxeno.goo.block.reactor.ReactorBlock;
import com.mercuriusxeno.goo.data.GooFraction;
import com.mercuriusxeno.goo.data.GooValues;
import com.mercuriusxeno.goo.gametest.FedPlexer;
import com.mercuriusxeno.goo.gametest.GooTestFunctions;
import com.mercuriusxeno.goo.gametest.KnownRecipes;
import com.mercuriusxeno.goo.gametest.RegistersGameTests;
import com.mercuriusxeno.goo.item.GooSourceScanner;
import com.mercuriusxeno.goo.item.GooStacks;
import com.mercuriusxeno.goo.registry.GooBlocks;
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
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntUnaryOperator;

/**
 * Gametest for Tick: a hold aimed at a lever flips it again and again for
 * as long as the hold runs, and one aimed at a plexer, a reactor or dust
 * powers it on and off again and again.
 * pulser-toggles-rapidly-while-held
 * tick-pulses-anything-a-signal-runs-while-held
 */
@RegistersGameTests
public final class TickTests {
    private static final String TICK_FLIPS_REPEATEDLY = "tick_flips_repeatedly";
    private static final String TICK_ON_A_PLEXER_CRAFTS_REPEATEDLY = "tick_on_a_plexer_crafts_repeatedly";
    private static final String TICK_ON_A_REACTOR_TRIGGERS_IT_REPEATEDLY = "tick_on_a_reactor_triggers_it_repeatedly";
    private static final String TICK_PULSES_DUST_REPEATEDLY = "tick_pulses_dust_repeatedly";

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, TICK_FLIPS_REPEATEDLY, TickTests::tickFlipsRepeatedly);
        GooTestFunctions.registerTest(registrar, TICK_ON_A_PLEXER_CRAFTS_REPEATEDLY, TickTests::tickOnAPlexerCraftsRepeatedly);
        GooTestFunctions.registerTest(registrar, TICK_ON_A_REACTOR_TRIGGERS_IT_REPEATEDLY,
                TickTests::tickOnAReactorTriggersItRepeatedly);
        GooTestFunctions.registerTest(registrar, TICK_PULSES_DUST_REPEATEDLY, TickTests::tickPulsesDustRepeatedly);
        GooTestFunctions.registerTest(registrar, TICK_PAYS_PER_TOGGLE, TickTests::tickPaysAPricePerToggle);
        GooTestFunctions.registerTest(registrar, TICK_PAYS_NOTHING_AT_A_BARE_WALL, TickTests::tickPaysNothingAtABareWall);
        GooTestFunctions.registerTest(registrar, TICK_TOGGLES_NO_UNPAID_DEVICE, TickTests::tickTogglesNoDeviceItCannotPayFor);
    }

    private static final String TICK_PAYS_PER_TOGGLE = "tick_pays_a_price_per_toggle";
    private static final String TICK_PAYS_NOTHING_AT_A_BARE_WALL = "tick_pays_nothing_at_a_bare_wall";
    private static final String TICK_TOGGLES_NO_UNPAID_DEVICE = "tick_pays_for_and_toggles_no_device_it_cannot_afford";
    /** Pulse goo the pricing tests' player holds, thousands: enough for every toggle a hold makes. */
    private static final int PRICED_GOO = 20;
    /** A second of the hold, several toggle periods. */
    private static final int PRICED_HOLD_TICKS = 20;
    /** Three seconds of a hold at a bare wall. */
    private static final int BARE_WALL_TICKS = 60;
    /** Ticks after a hold ends before its reading, so a last tick's charge stands. */
    private static final int PRICED_SETTLE_TICKS = 2;
    private static final String SHOULD_FLIP = "Tick should flip the lever at least once";
    private static final String SHOULD_FLIP_ONCE = "Tick holding one toggle's price should flip the lever once, flipped %d";
    private static final String SHOULD_RUN_OUT = "The player should hold no pulse goo, holds %d";
    private static final String DRAINED_WRONG = "The hold should drain %s mb of pulse goo, drained %d (%d toggles)";


    private static final Identifier TICK = Identifier.parse("goo:pulse_tick");
    private static final BlockPos STAND_POS = new BlockPos(1, 1, 3);
    /** Three blocks ahead of the player, a lever on a stone post at eye height. */
    private static final BlockPos LEVER = STAND_POS.east(3).above();
    private static final float FACING_EAST = -90f;
    private static final float LEVEL_LOOK = 0f;
    /** Pulse goo the holder holds, thousands: a toggle's price for every toggle a forty-tick hold makes. */
    private static final int HELD_GOO = 20;
    private static final int HOLD_TICKS = 40;
    /** More than one flip: the lever flips again, not once, whatever the toggle's cadence. */
    private static final int REPEATED_FLIPS = 2;
    private static final String ABILITY_REQUIRED = "Ability registry must hold pulse_tick";
    private static final String FLIPS_SEVERAL = "The lever should flip again and again in the hold, flipped %d times";
    /** The fed plexer's goo pays for this many stones, more than a hold could craft. */
    private static final int PLEXER_CRAFTS = 16;
    /** Ticks past the hold for the plexer's last delayed craft to land. */
    private static final int PAST_THE_LAST_CRAFT = 10;
    private static final String CRAFTS_SEVERAL = "A Tick hold on a plexer should craft more than one stone, crafted %d";
    private static final String TRIGGERS_SEVERAL = "A Tick hold on a reactor should change TRIGGERED several times, changed %d";
    private static final String DUST_SEVERAL = "A Tick hold on dust should power and unpower it several times, changed %d";

    private TickTests() {
    }

    /**
     * A mock player holds Tick at a lever for forty ticks: the lever flips
     * again and again.
     *
     * @param helper the gametest helper
     */
    public static void tickFlipsRepeatedly(GameTestHelper helper) {
        holdAtTheLever(helper, held -> 1);
    }

    private static void holdAtTheLever(GameTestHelper helper, IntUnaryOperator streamTicksAt) {
        ServerPlayer player = tickAt(helper, LEVER);
        watchFlips(helper, player, GooStreamPayload.unplaned(GooTypes.id(GooTypes.PULSE), TICK.toString(),
                player.getEyePosition(), player.getEyePosition()), LEVER, streamTicksAt);
    }

    /**
     * A mock player holds Tick at a fed plexer for forty ticks: the plexer
     * crafts more than one stone in the hold.
     *
     * @param helper the gametest helper
     */
    public static void tickOnAPlexerCraftsRepeatedly(GameTestHelper helper) {
        helper.setBlock(LEVER.below(), Blocks.STONE);
        FedPlexer.place(helper, LEVER, Direction.SOUTH, PLEXER_CRAFTS);
        ServerPlayer player = holdAt(helper);
        helper.runAfterDelay(HOLD_TICKS + PAST_THE_LAST_CRAFT, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            int crafted = FedPlexer.ejected(helper);
            helper.assertTrue(crafted > 1, String.format(CRAFTS_SEVERAL, crafted));
            helper.succeed();
        });
    }

    /**
     * A mock player holds Tick at a reactor for forty ticks: the reactor's
     * TRIGGERED state turns on and off several times.
     *
     * @param helper the gametest helper
     */
    public static void tickOnAReactorTriggersItRepeatedly(GameTestHelper helper) {
        helper.setBlock(LEVER.below(), Blocks.STONE);
        helper.setBlock(LEVER, GooBlocks.REACTOR.get());
        countChanges(helper, () -> helper.getBlockState(LEVER).getValue(ReactorBlock.TRIGGERED), TRIGGERS_SEVERAL);
    }

    /**
     * A mock player holds Tick at dust on a stone post for forty ticks: the
     * dust powers and unpowers several times.
     *
     * @param helper the gametest helper
     */
    public static void tickPulsesDustRepeatedly(GameTestHelper helper) {
        helper.setBlock(LEVER.below(), Blocks.STONE);
        helper.setBlock(LEVER, Blocks.REDSTONE_WIRE);
        countChanges(helper, () -> helper.getBlockState(LEVER).getValue(RedstoneWireBlock.POWER) > 0, DUST_SEVERAL);
    }

    private static ServerPlayer holdAt(GameTestHelper helper) {
        AbilityDefinition tickAbility = AbilityRegistry.of(helper.getLevel()).getAbility(TICK);
        helper.assertTrue(tickAbility != null, ABILITY_REQUIRED);
        ServerPlayer player = tickHolder(helper);
        KnownRecipes.teachRequires(player, tickAbility);
        GooStreamPayload tick = GooStreamPayload.unplaned(GooTypes.id(GooTypes.PULSE), TICK.toString(),
                player.getEyePosition(), player.getEyePosition());
        for (int held = 1; held <= HOLD_TICKS; held++) {
            helper.runAfterDelay(held, () -> GooStreamHandler.streamTick(player, tick));
        }
        return player;
    }

    private static void countChanges(GameTestHelper helper, BooleanSupplier reading, String several) {
        ServerPlayer player = holdAt(helper);
        int[] changes = {0};
        boolean[] last = {reading.getAsBoolean()};
        for (int held = 1; held <= HOLD_TICKS; held++) {
            helper.runAfterDelay(held, () -> {
                boolean now = reading.getAsBoolean();
                if (now != last[0]) {
                    changes[0]++;
                    last[0] = now;
                }
            });
        }
        helper.runAfterDelay(HOLD_TICKS + 1, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            helper.assertTrue(changes[0] >= REPEATED_FLIPS, String.format(several, changes[0]));
            helper.succeed();
        });
    }

    private static ServerPlayer tickAt(GameTestHelper helper, BlockPos lever) {
        AbilityDefinition tickAbility = AbilityRegistry.of(helper.getLevel()).getAbility(TICK);
        helper.assertTrue(tickAbility != null, ABILITY_REQUIRED);
        helper.setBlock(lever.below(), Blocks.STONE);
        helper.setBlock(lever, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR));
        ServerPlayer player = tickHolder(helper);
        KnownRecipes.teachRequires(player, tickAbility);
        return player;
    }

    private static void watchFlips(GameTestHelper helper, ServerPlayer player, GooStreamPayload tick,
                                   BlockPos lever, IntUnaryOperator streamTicksAt) {
        int[] flips = {0};
        boolean[] last = {powered(helper, lever)};
        for (int held = 1; held <= HOLD_TICKS; held++) {
            int at = held;
            helper.runAfterDelay(held, () -> {
                for (int sent = 0; sent < streamTicksAt.applyAsInt(at); sent++) {
                    GooStreamHandler.streamTick(player, tick);
                }
                boolean now = powered(helper, lever);
                if (now != last[0]) {
                    flips[0]++;
                    last[0] = now;
                }
            });
        }
        helper.runAfterDelay(HOLD_TICKS + 1, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            helper.assertTrue(flips[0] >= REPEATED_FLIPS, String.format(FLIPS_SEVERAL, flips[0]));
            helper.succeed();
        });
    }

    /**
     * A Tick hold at a lever flips it each toggle period: the player's pulse
     * goo falls by Tick's price, its cost, for each flip, and nothing for the
     * ticks held.
     * pulser-pays-per-device-toggled: 26.3 renamed Pulser to Tick, pulse_pulser.json to pulse_tick.json
     *
     * @param helper the gametest helper
     */
    public static void tickPaysAPricePerToggle(GameTestHelper helper) {
        ServerPlayer player = pricedTickAt(helper, LEVER);
        int before = pulseHeld(player);
        int[] flips = holdCountingFlips(helper, player, LEVER, PRICED_HOLD_TICKS);
        helper.runAfterDelay(PRICED_HOLD_TICKS + PRICED_SETTLE_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            helper.assertTrue(flips[0] > 0, SHOULD_FLIP);
            assertDrained(helper, togglePrice(helper).times(flips[0]), before - pulseHeld(player), flips[0]);
            helper.succeed();
        });
    }

    /**
     * A Tick hold at a bare stone wall for several seconds toggles nothing,
     * and leaves the player's pulse goo as it started.
     * pulser-pays-per-device-toggled
     *
     * @param helper the gametest helper
     */
    public static void tickPaysNothingAtABareWall(GameTestHelper helper) {
        helper.setBlock(LEVER, Blocks.STONE);
        helper.setBlock(LEVER.below(), Blocks.STONE);
        ServerPlayer player = pricedTickAt(helper, null);
        int before = pulseHeld(player);
        GooStreamPayload tick = GooStreamPayload.unplaned(GooTypes.id(GooTypes.PULSE), TICK.toString(),
                player.getEyePosition(), player.getEyePosition());
        for (int held = 1; held <= BARE_WALL_TICKS; held++) {
            helper.runAfterDelay(held, () -> GooStreamHandler.streamTick(player, tick));
        }
        helper.runAfterDelay(BARE_WALL_TICKS + PRICED_SETTLE_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            assertDrained(helper, GooFraction.ZERO, before - pulseHeld(player), 0);
            helper.succeed();
        });
    }

    /**
     * A player holding exactly one toggle's price holds Tick at a lever
     * through several toggle periods: the lever flips once and the pulse goo
     * runs out.
     * pulser-pays-per-device-toggled
     *
     * @param helper the gametest helper
     */
    public static void tickTogglesNoDeviceItCannotPayFor(GameTestHelper helper) {
        ServerPlayer player = pricedTickAt(helper, LEVER);
        GooSourceScanner.deplete(player, GooTypes.PULSE, pulseHeld(player) - togglePrice(helper).ceiling());
        int[] flips = holdCountingFlips(helper, player, LEVER, PRICED_HOLD_TICKS);
        helper.runAfterDelay(PRICED_HOLD_TICKS + PRICED_SETTLE_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            helper.assertTrue(flips[0] == 1, String.format(SHOULD_FLIP_ONCE, flips[0]));
            helper.assertTrue(pulseHeld(player) == 0, String.format(SHOULD_RUN_OUT, pulseHeld(player)));
            helper.succeed();
        });
    }

    /**
     * A Tick holder with pulse goo to spare, facing a lever on a stone post, or a bare wall where none is laid.
     *
     * @param helper the gametest helper
     * @param lever  where the lever stands, or null for none
     * @return the holder
     */
    private static ServerPlayer pricedTickAt(GameTestHelper helper, BlockPos lever) {
        ServerPlayer player = lever == null ? tickHolder(helper) : tickAt(helper, lever);
        if (lever == null) {
            KnownRecipes.teachRequires(player, AbilityRegistry.of(helper.getLevel()).getAbility(TICK));
        }
        player.getInventory().add(GooStacks.createForOutput(GooTypes.PULSE, PRICED_GOO * GooStacks.THOUSAND));
        return player;
    }

    /**
     * Holds Tick at a lever, counting each held tick the lever's power flipped across its stream tick.
     *
     * @param helper the gametest helper
     * @param player the holder
     * @param lever  the lever
     * @param ticks  how many ticks the hold lasts
     * @return a one-cell counter the test reads once the hold ends
     */
    private static int[] holdCountingFlips(GameTestHelper helper, ServerPlayer player, BlockPos lever, int ticks) {
        GooStreamPayload tick = GooStreamPayload.unplaned(GooTypes.id(GooTypes.PULSE), TICK.toString(),
                player.getEyePosition(), player.getEyePosition());
        int[] flips = {0};
        for (int held = 1; held <= ticks; held++) {
            helper.runAfterDelay(held, () -> {
                boolean before = powered(helper, lever);
                GooStreamHandler.streamTick(player, tick);
                if (powered(helper, lever) != before) {
                    flips[0]++;
                }
            });
        }
        return flips;
    }

    /**
     * Tick's price for each device it toggles, its cost, read from the loaded definition.
     *
     * @param helper the gametest helper
     * @return the exact price in mb
     */
    private static GooFraction togglePrice(GameTestHelper helper) {
        return AbilityRegistry.of(helper.getLevel()).getAbility(TICK).cost().exactIn(GooValues.of(helper.getLevel()));
    }

    private static int pulseHeld(ServerPlayer player) {
        return GooSourceScanner.aggregateAvailable(player).getOrDefault(GooTypes.PULSE, 0);
    }

    /**
     * Asserts a hold drained the whole mb an exact price comes to, the part
     * of a mb overpaid banked in the player's remainder.
     *
     * @param helper  the gametest helper
     * @param price   the exact price the hold should pay
     * @param drained the mb the hold drained
     * @param toggles the toggles the price counts, for the message
     */
    private static void assertDrained(GameTestHelper helper, GooFraction price, int drained, int toggles) {
        helper.assertTrue(drained == price.ceiling(), String.format(DRAINED_WRONG, price, drained, toggles));
    }

    private static boolean powered(GameTestHelper helper, BlockPos lever) {
        return helper.getBlockState(lever).getValue(LeverBlock.POWERED);
    }

    @SuppressWarnings("removal") // vanilla marks the mock server player helper for removal and names no replacement
    private static ServerPlayer tickHolder(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        Vec3 stand = Vec3.atBottomCenterOf(helper.absolutePos(STAND_POS));
        player.setPos(stand.x, stand.y, stand.z);
        player.setYRot(FACING_EAST);
        player.setXRot(LEVEL_LOOK);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(GooItems.GOO_GLOVE.get()));
        player.getInventory().add(GooStacks.createForOutput(GooTypes.PULSE, HELD_GOO * GooStacks.THOUSAND));
        return player;
    }
}
