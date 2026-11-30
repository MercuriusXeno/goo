package com.mercuriusxeno.goo.network;

import com.mercuriusxeno.goo.ability.AbilityDefinition;
import com.mercuriusxeno.goo.ability.AbilityRegistry;
import com.mercuriusxeno.goo.ability.program.DamageStep;
import com.mercuriusxeno.goo.ability.program.LeechStep;
import com.mercuriusxeno.goo.ability.program.PlacementPrice;
import com.mercuriusxeno.goo.ability.program.Step;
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
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * Gametests for what a held Drain pays: its price, its cost, for each point
 * of health its leech's strike takes from a creature, and nothing for the
 * ticks held; a strike the player cannot pay for does not land.
 * decision drain-pays-per-health-leeched
 */
@RegistersGameTests
public final class DrainPricingTests {
    private static final String DRAIN_PAYS_PER_POINT = "drain_pays_a_price_per_point_leeched";
    private static final String DRAIN_PAYS_NOTHING_STRIKING_NOTHING = "drain_pays_nothing_striking_nothing";
    private static final String DRAIN_LANDS_NO_UNPAID_STRIKE = "drain_pays_for_and_lands_no_strike_it_cannot_afford";

    private static final BlockPos STAND_POS = new BlockPos(1, 1, 3);
    /** Two blocks east of the player, inside Drain's short cone. */
    private static final BlockPos GOLEM_POS = STAND_POS.east(2);
    /** The yaw a player faces east, toward +x, at. */
    private static final float FACING_EAST = -90f;
    /** Pitch up into open air, the cone well clear of every mob. */
    private static final float LOOKING_AT_SKY = -80f;
    /** Hex goo the player holds, thousands: enough to pay for every strike a hold lands. */
    private static final int HELD_GOO = 60;
    /** A second of the hold, several strike windows. */
    private static final int DRAINING_TICKS = 20;
    /** Three seconds of a hold at the open sky. */
    private static final int OPEN_AIR_TICKS = 60;
    /** Ticks after a hold ends before its reading, so a last tick's charge stands. */
    private static final int SETTLE_TICKS = 2;
    private static final Identifier HEX_DRAIN = Identifier.parse("goo:hex_drain");
    private static final String ABILITY_REQUIRED = "Ability registry must hold hex_drain";
    private static final String SHOULD_LEECH = "Drain should leech some of the golem's health";
    private static final String SHOULD_STRIKE_ONCE = "Drain holding one strike's price should strike once, struck %d";
    private static final String SHOULD_RUN_OUT = "The player should hold no hex goo, holds %d";
    private static final String DRAINED_WRONG = "The hold should drain %s mb of hex goo, drained %d (%s points)";

    private DrainPricingTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, DRAIN_PAYS_PER_POINT, DrainPricingTests::drainPaysAPricePerPointLeeched);
        GooTestFunctions.registerTest(registrar, DRAIN_PAYS_NOTHING_STRIKING_NOTHING,
                DrainPricingTests::drainPaysNothingAtTheOpenSky);
        GooTestFunctions.registerTest(registrar, DRAIN_LANDS_NO_UNPAID_STRIKE,
                DrainPricingTests::drainLandsNoStrikeItCannotPayFor);
    }

    /**
     * A Drain hold on an iron golem strikes it through the hold: the
     * player's hex goo falls by Drain's price for each point of health the
     * strikes took, and nothing for the ticks held.
     * drain-pays-per-health-leeched
     *
     * @param helper the gametest helper
     */
    public static void drainPaysAPricePerPointLeeched(GameTestHelper helper) {
        Mob golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, GOLEM_POS);
        ServerPlayer player = drainer(helper, 0f);
        int before = hexHeld(player);
        hold(helper, player, DRAINING_TICKS, golem, new int[1]);
        helper.runAfterDelay(DRAINING_TICKS + SETTLE_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            float leeched = golem.getMaxHealth() - golem.getHealth();
            helper.assertTrue(leeched > 0, SHOULD_LEECH);
            assertDrained(helper, PlacementPrice.pointsPriced(pointPrice(helper), leeched), before - hexHeld(player),
                    leeched);
            helper.succeed();
        });
    }

    /**
     * A Drain hold at the open sky for several seconds strikes no creature,
     * and leaves the player's hex goo as it started.
     * drain-pays-per-health-leeched
     *
     * @param helper the gametest helper
     */
    public static void drainPaysNothingAtTheOpenSky(GameTestHelper helper) {
        ServerPlayer player = drainer(helper, LOOKING_AT_SKY);
        int before = hexHeld(player);
        hold(helper, player, OPEN_AIR_TICKS, null, new int[1]);
        helper.runAfterDelay(OPEN_AIR_TICKS + SETTLE_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            assertDrained(helper, GooFraction.ZERO, before - hexHeld(player), 0);
            helper.succeed();
        });
    }

    /**
     * A player holding exactly one strike's price, the price per point times
     * the strike's damage, holds Drain on an iron golem through several
     * strike windows: the golem is struck once and the hex goo runs out.
     * drain-pays-per-health-leeched
     *
     * @param helper the gametest helper
     */
    public static void drainLandsNoStrikeItCannotPayFor(GameTestHelper helper) {
        Mob golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, GOLEM_POS);
        ServerPlayer player = drainer(helper, 0f);
        GooFraction strikePrice = PlacementPrice.pointsPriced(pointPrice(helper), strikeDamage(helper));
        GooSourceScanner.deplete(player, GooTypes.HEX, hexHeld(player) - strikePrice.ceiling());
        int[] strikes = new int[1];
        hold(helper, player, DRAINING_TICKS, golem, strikes);
        helper.runAfterDelay(DRAINING_TICKS + SETTLE_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            helper.assertTrue(strikes[0] == 1, String.format(SHOULD_STRIKE_ONCE, strikes[0]));
            helper.assertTrue(hexHeld(player) == 0, String.format(SHOULD_RUN_OUT, hexHeld(player)));
            helper.succeed();
        });
    }

    private static AbilityDefinition drain(GameTestHelper helper) {
        AbilityDefinition drain = AbilityRegistry.of(helper.getLevel()).getAbility(HEX_DRAIN);
        helper.assertTrue(drain != null, ABILITY_REQUIRED);
        return drain;
    }

    /**
     * Drain's price for each point of health it leeches, its cost, read from the loaded definition.
     *
     * @param helper the gametest helper
     * @return the exact price in mb
     */
    private static GooFraction pointPrice(GameTestHelper helper) {
        return drain(helper).cost().exactIn(GooValues.of(helper.getLevel()));
    }

    /**
     * The damage one of Drain's strikes deals, its leech's damage step's amount, read from the loaded definition.
     *
     * @param helper the gametest helper
     * @return the strike's damage
     */
    private static float strikeDamage(GameTestHelper helper) {
        LeechStep leech = drain(helper).behaviors().stream().flatMap(DrainPricingTests::withDescendants)
                .filter(LeechStep.class::isInstance).map(LeechStep.class::cast).findFirst().orElseThrow();
        return (float) leech.strike().stream().filter(DamageStep.class::isInstance).map(DamageStep.class::cast)
                .mapToDouble(hit -> hit.amount().evaluate(Variables.NONE)).sum();
    }

    private static Stream<Step> withDescendants(Step step) {
        return Stream.concat(Stream.of(step), step.children().flatMap(DrainPricingTests::withDescendants));
    }

    private static int hexHeld(ServerPlayer player) {
        return GooSourceScanner.aggregateAvailable(player).getOrDefault(GooTypes.HEX, 0);
    }

    /**
     * Asserts a hold drained the whole mb an exact price comes to, the part
     * of a mb overpaid banked in the player's remainder.
     *
     * @param helper  the gametest helper
     * @param price   the exact price the hold should pay
     * @param drained the mb the hold drained
     * @param points  the points the price counts, for the message
     */
    private static void assertDrained(GameTestHelper helper, GooFraction price, int drained, float points) {
        helper.assertTrue(drained == price.ceiling(), String.format(DRAINED_WRONG, price, drained, points));
    }

    /**
     * Holds Drain each tick of a hold, counting each tick whose stream tick took a mob's health.
     *
     * @param helper  the gametest helper
     * @param player  the draining player
     * @param ticks   how many ticks the hold lasts
     * @param struck  the mob whose strikes are counted, or null for none
     * @param strikes a one-cell counter of the strikes that landed
     */
    private static void hold(GameTestHelper helper, ServerPlayer player, int ticks, Mob struck, int[] strikes) {
        GooStreamPayload tick = GooStreamPayload.unplaned(GooTypes.id(GooTypes.HEX), HEX_DRAIN.toString(),
                player.getEyePosition(), player.getEyePosition());
        for (int held = 1; held <= ticks; held++) {
            helper.runAfterDelay(held, () -> {
                float before = struck == null ? 0 : struck.getHealth();
                GooStreamHandler.streamTick(player, tick);
                if (struck != null && struck.getHealth() < before) {
                    strikes[0]++;
                }
            });
        }
    }

    @SuppressWarnings("removal") // vanilla marks the mock server player helper for removal and names no replacement
    private static ServerPlayer drainer(GameTestHelper helper, float pitch) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        Vec3 stand = Vec3.atBottomCenterOf(helper.absolutePos(STAND_POS));
        player.setPos(stand.x, stand.y, stand.z);
        player.setYRot(FACING_EAST);
        player.setXRot(pitch);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(GooItems.GOO_GLOVE.get()));
        player.getInventory().add(GooStacks.createForOutput(GooTypes.HEX, HELD_GOO * GooStacks.THOUSAND));
        KnownRecipes.teachRequires(player, drain(helper));
        return player;
    }
}
