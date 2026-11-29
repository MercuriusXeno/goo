package com.mercuriusxeno.goo.network;

import com.mercuriusxeno.goo.ability.AbilityDefinition;
import com.mercuriusxeno.goo.ability.AbilityRegistry;
import com.mercuriusxeno.goo.ability.program.PneumaStep;
import com.mercuriusxeno.goo.ability.program.Variables;
import com.mercuriusxeno.goo.ability.typhoon.Breath;
import com.mercuriusxeno.goo.data.GooFraction;
import com.mercuriusxeno.goo.data.GooValues;
import com.mercuriusxeno.goo.gametest.GooTestFunctions;
import com.mercuriusxeno.goo.gametest.KnownRecipes;
import com.mercuriusxeno.goo.gametest.RegistersGameTests;
import com.mercuriusxeno.goo.item.GooSourceScanner;
import com.mercuriusxeno.goo.item.GooStacks;
import com.mercuriusxeno.goo.registry.GooAttachments;
import com.mercuriusxeno.goo.type.GooTypes;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.function.Consumer;

/**
 * Gametests for what a held Pneuma pays: its price, its cost, for each point
 * of air, a tick of breath, it refills into the air meter or banks into the
 * reserve, and nothing for the ticks held; air the player cannot pay for is
 * not refilled.
 * decision pneuma-pays-per-point-of-air
 */
@RegistersGameTests
public final class PneumaPricingTests {
    private static final String PNEUMA_PAYS_PER_POINT = "pneuma_pays_a_price_per_point_of_air";
    private static final String PNEUMA_PAYS_NOTHING_FULL = "pneuma_pays_nothing_with_air_and_reserve_full";
    private static final String PNEUMA_REFILLS_NO_UNPAID_AIR = "pneuma_pays_for_and_refills_no_air_it_cannot_afford";

    private static final Identifier TYPHOON_PNEUMA = Identifier.parse("goo:typhoon_pneuma");
    /** Typhoon goo the player holds, thousands: a price for every point a second's hold refills and banks. */
    private static final int HELD_GOO = 80;
    /** A second of the hold, long enough to refill the meter from empty and bank into the reserve. */
    private static final int BREATHING_TICKS = 20;
    /** Three seconds of a hold with air and reserve both full. */
    private static final int FULL_HOLD_TICKS = 60;
    /** Ticks after a hold ends before its reading, so a last tick's charge stands. */
    private static final int SETTLE_TICKS = 2;
    private static final String ABILITY_REQUIRED = "Ability registry must hold typhoon_pneuma";
    private static final String SHOULD_REFILL = "Pneuma should refill some air";
    private static final String SHOULD_REFILL_ONE = "Pneuma holding one point's price should refill one point, refilled %d";
    private static final String SHOULD_RUN_OUT = "The player should hold no typhoon goo, holds %d";
    private static final String DRAINED_WRONG = "The hold should drain %s mb of typhoon goo, drained %d (%d points)";

    private PneumaPricingTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, PNEUMA_PAYS_PER_POINT, PneumaPricingTests::pneumaPaysAPricePerPoint);
        GooTestFunctions.registerTest(registrar, PNEUMA_PAYS_NOTHING_FULL,
                PneumaPricingTests::pneumaPaysNothingWithAirAndReserveFull);
        GooTestFunctions.registerTest(registrar, PNEUMA_REFILLS_NO_UNPAID_AIR,
                PneumaPricingTests::pneumaRefillsNoAirItCannotPayFor);
    }

    /**
     * A player out of air holds Pneuma for a second: the player's typhoon goo
     * falls by Pneuma's price for each point of air refilled or banked, and
     * nothing for the ticks held.
     * pneuma-pays-per-point-of-air
     *
     * @param helper the gametest helper
     */
    public static void pneumaPaysAPricePerPoint(GameTestHelper helper) {
        ServerPlayer player = breather(helper);
        player.setAirSupply(0);
        int before = typhoonHeld(player);
        int[] gained = holdCountingAir(helper, player, BREATHING_TICKS);
        helper.runAfterDelay(BREATHING_TICKS + SETTLE_TICKS, () -> {
            int drained = before - typhoonHeld(player);
            helper.getLevel().getServer().getPlayerList().remove(player);
            helper.assertTrue(gained[0] > 0, SHOULD_REFILL);
            helper.assertTrue(drained == pointPrice(helper).times(gained[0]).ceiling(),
                    String.format(DRAINED_WRONG, pointPrice(helper).times(gained[0]), drained, gained[0]));
            helper.succeed();
        });
    }

    /**
     * A player whose air meter and reserve both stand full holds Pneuma for
     * three seconds: nothing refills, and the player's typhoon goo stays as
     * it started.
     * pneuma-pays-per-point-of-air
     *
     * @param helper the gametest helper
     */
    public static void pneumaPaysNothingWithAirAndReserveFull(GameTestHelper helper) {
        ServerPlayer player = breather(helper);
        int cap = reserveCap(helper);
        player.setAirSupply(player.getMaxAirSupply());
        player.setData(GooAttachments.BREATH, new Breath(cap, cap, 0L, 0));
        int before = typhoonHeld(player);
        holdCountingAir(helper, player, FULL_HOLD_TICKS);
        helper.runAfterDelay(FULL_HOLD_TICKS + SETTLE_TICKS, () -> {
            int drained = before - typhoonHeld(player);
            helper.getLevel().getServer().getPlayerList().remove(player);
            helper.assertTrue(drained == 0, String.format(DRAINED_WRONG, 0, drained, 0));
            helper.succeed();
        });
    }

    /**
     * A player out of air holding exactly one point's price holds Pneuma for
     * a second: the air stands one point higher and the typhoon goo runs out.
     * pneuma-pays-per-point-of-air
     *
     * @param helper the gametest helper
     */
    public static void pneumaRefillsNoAirItCannotPayFor(GameTestHelper helper) {
        ServerPlayer player = breather(helper);
        player.setAirSupply(0);
        GooSourceScanner.deplete(player, GooTypes.TYPHOON, typhoonHeld(player) - pointPrice(helper).ceiling());
        int[] gained = holdCountingAir(helper, player, BREATHING_TICKS);
        helper.runAfterDelay(BREATHING_TICKS + SETTLE_TICKS, () -> {
            int left = typhoonHeld(player);
            helper.getLevel().getServer().getPlayerList().remove(player);
            helper.assertTrue(gained[0] == 1, String.format(SHOULD_REFILL_ONE, gained[0]));
            helper.assertTrue(left == 0, String.format(SHOULD_RUN_OUT, left));
            helper.succeed();
        });
    }

    /**
     * Holds Pneuma each tick of a hold, summing the air and reserve each stream tick adds, read on either side
     * of it inside its own runnable, so the air the player regains by breathing between ticks counts for nothing.
     *
     * @param helper the gametest helper
     * @param player the player holding Pneuma
     * @param ticks  how many ticks the hold lasts
     * @return a one-cell counter of the points the stream refilled and banked
     */
    private static int[] holdCountingAir(GameTestHelper helper, ServerPlayer player, int ticks) {
        GooStreamPayload tick = GooStreamPayload.unplaned(GooTypes.id(GooTypes.TYPHOON), TYPHOON_PNEUMA.toString(),
                player.getEyePosition(), player.getEyePosition());
        int[] gained = {0};
        for (int held = 1; held <= ticks; held++) {
            helper.runAfterDelay(held, () -> {
                int before = airOf(player);
                GooStreamHandler.streamTick(player, tick);
                gained[0] += Math.max(0, airOf(player) - before);
            });
        }
        return gained;
    }

    private static int airOf(ServerPlayer player) {
        return player.getAirSupply() + player.getData(GooAttachments.BREATH).reserve();
    }

    private static AbilityDefinition pneuma(GameTestHelper helper) {
        AbilityDefinition pneuma = AbilityRegistry.of(helper.getLevel()).getAbility(TYPHOON_PNEUMA);
        helper.assertTrue(pneuma != null, ABILITY_REQUIRED);
        return pneuma;
    }

    /**
     * Pneuma's price for each point of air, its cost, read from the loaded definition.
     *
     * @param helper the gametest helper
     * @return the exact price in mb
     */
    private static GooFraction pointPrice(GameTestHelper helper) {
        return pneuma(helper).cost().exactIn(GooValues.of(helper.getLevel()));
    }

    private static int reserveCap(GameTestHelper helper) {
        return pneuma(helper).behaviors().stream().filter(PneumaStep.class::isInstance).map(PneumaStep.class::cast)
                .findFirst().orElseThrow().reserveCap().evaluateInt(Variables.NONE);
    }

    private static int typhoonHeld(ServerPlayer player) {
        return GooSourceScanner.aggregateAvailable(player).getOrDefault(GooTypes.TYPHOON, 0);
    }

    private static ServerPlayer breather(GameTestHelper helper) {
        ServerPlayer player = SelfDeliveryTests.invoker(helper, GooTypes.TYPHOON, TYPHOON_PNEUMA);
        player.getInventory().add(GooStacks.createForOutput(GooTypes.TYPHOON, HELD_GOO * GooStacks.THOUSAND));
        KnownRecipes.teachRequires(player, pneuma(helper));
        return player;
    }
}
