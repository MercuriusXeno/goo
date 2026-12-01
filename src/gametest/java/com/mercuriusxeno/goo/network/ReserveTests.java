package com.mercuriusxeno.goo.network;

import com.mercuriusxeno.goo.ability.AbilityRegistry;
import com.mercuriusxeno.goo.ability.program.ReserveDrainStep;
import com.mercuriusxeno.goo.ability.program.Variables;
import com.mercuriusxeno.goo.ability.reserve.Reserve;
import com.mercuriusxeno.goo.data.GooFraction;
import com.mercuriusxeno.goo.data.GooValues;
import com.mercuriusxeno.goo.gametest.KnownRecipes;
import com.mercuriusxeno.goo.item.GooSourceScanner;
import com.mercuriusxeno.goo.item.GooStacks;
import com.mercuriusxeno.goo.registry.GooAttachments;
import com.mercuriusxeno.goo.type.GooTypes;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.function.Consumer;
import com.mercuriusxeno.goo.gametest.GooTestFunctions;
import com.mercuriusxeno.goo.gametest.RegistersGameTests;

/**
 * Gametests for Jelly Reserve held through the real stream delivery on a
 * survival mock player: health and hunger drain silently into reserve hearts
 * and shanks behind the bars while held, stop on release, the reserve hearts
 * take hits before health, the reserve shanks refill hunger the bar loses,
 * and a reserve stands beside Barkskin's bark without either ending the other
 * (decisions reserve-hearts-sit-behind-the-bar and reserve-channels-on-jelly).
 */
@RegistersGameTests
public final class ReserveTests {
    private static final String RESERVE_DRAINS_FIRST = "reserve_drains_first";
    private static final String RESERVE_DRAINS_WHILE_HELD = "reserve_drains_while_held";

    private static final String RESERVE_BANKS_SHANKS = "reserve_banks_shanks";
    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, RESERVE_DRAINS_FIRST, ReserveTests::reserveDrainsFirst);
        GooTestFunctions.registerTest(registrar, RESERVE_DRAINS_WHILE_HELD, ReserveTests::reserveDrainsWhileHeld);
        GooTestFunctions.registerTest(registrar, RESERVE_BANKS_SHANKS, ReserveTests::reserveBanksShanks);
        GooTestFunctions.registerTest(registrar, RESERVE_PAYS_PER_POINT, ReserveTests::reservePaysAPricePerPointBanked);
        GooTestFunctions.registerTest(registrar, RESERVE_PAYS_NOTHING_AT_ITS_CAP, ReserveTests::reservePaysNothingAtItsCap);
        GooTestFunctions.registerTest(registrar, RESERVE_BANKS_NO_UNPAID_POINT,
                ReserveTests::reserveBanksNoPointItCannotPayFor);
    }

    private static final String RESERVE_PAYS_PER_POINT = "reserve_pays_a_price_per_point_banked";
    private static final String RESERVE_PAYS_NOTHING_AT_ITS_CAP = "reserve_pays_nothing_at_its_cap";
    private static final String RESERVE_BANKS_NO_UNPAID_POINT = "reserve_pays_for_and_banks_no_point_it_cannot_afford";
    /** Ticks after a hold ends before its reading, so a last tick's charge stands. */
    private static final int PRICED_SETTLE_TICKS = 1;
    /** Three seconds of a hold. */
    private static final int PRICED_HOLD_TICKS = 60;
    private static final String SHOULD_BANK = "The hold should bank at least one reserve point";
    private static final String SHOULD_BANK_ONE = "Reserve holding one point's price should bank one point, banked %d";
    private static final String SHOULD_RUN_OUT = "The player should hold no jelly goo, holds %d";
    private static final String DRAINED_WRONG = "The hold should drain %s mb of jelly goo, drained %d (%d points)";

    /**
     * A hungry player holds Reserve for forty ticks: the player's jelly goo
     * falls by Reserve's price, its cost, for each point the reserves bank,
     * a half heart or a half shank, and nothing for the ticks held.
     * reserve-pays-per-point-banked
     *
     * @param helper the gametest helper
     */
    public static void reservePaysAPricePerPointBanked(GameTestHelper helper) {
        ServerPlayer player = reserver(helper);
        int before = jellyHeld(player);
        int pointsBefore = pointsOf(reserve(player));
        hold(helper, player, HOLD_TICKS);
        helper.runAfterDelay(HOLD_TICKS + PRICED_SETTLE_TICKS, () -> {
            int banked = pointsOf(reserve(player)) - pointsBefore;
            int drained = before - jellyHeld(player);
            helper.getLevel().getServer().getPlayerList().remove(player);
            helper.assertTrue(banked > 0, SHOULD_BANK);
            helper.assertTrue(drained == pointPrice(helper).times(banked).ceiling(),
                    String.format(DRAINED_WRONG, pointPrice(helper).times(banked), drained, banked));
            helper.succeed();
        });
    }

    /**
     * A player whose reserves stand at the step's cap holds Reserve for three
     * seconds: nothing banks, and the player's jelly goo stays as it started.
     * reserve-pays-per-point-banked
     *
     * @param helper the gametest helper
     */
    public static void reservePaysNothingAtItsCap(GameTestHelper helper) {
        ServerPlayer player = reserver(helper);
        int capHalves = Math.round(drainStep(helper).cap().evaluateFloat(Variables.NONE) * Reserve.HALVES_PER_SLOT);
        player.setData(GooAttachments.RESERVE, new Reserve(capHalves, 0f, capHalves, 0f, 0f,
                player.getFoodData().getFoodLevel()));
        int before = jellyHeld(player);
        hold(helper, player, PRICED_HOLD_TICKS);
        helper.runAfterDelay(PRICED_HOLD_TICKS + PRICED_SETTLE_TICKS, () -> {
            int drained = before - jellyHeld(player);
            helper.getLevel().getServer().getPlayerList().remove(player);
            helper.assertTrue(drained == 0, String.format(DRAINED_WRONG, 0, drained, 0));
            helper.succeed();
        });
    }

    /**
     * A hungry player holding exactly one point's price holds Reserve for
     * three seconds: the reserves stand one point higher and the jelly goo
     * runs out.
     * reserve-pays-per-point-banked
     *
     * @param helper the gametest helper
     */
    public static void reserveBanksNoPointItCannotPayFor(GameTestHelper helper) {
        ServerPlayer player = reserver(helper);
        GooSourceScanner.deplete(player, GooTypes.JELLY, jellyHeld(player) - pointPrice(helper).ceiling());
        int pointsBefore = pointsOf(reserve(player));
        hold(helper, player, PRICED_HOLD_TICKS);
        helper.runAfterDelay(PRICED_HOLD_TICKS + PRICED_SETTLE_TICKS, () -> {
            int banked = pointsOf(reserve(player)) - pointsBefore;
            int left = jellyHeld(player);
            helper.getLevel().getServer().getPlayerList().remove(player);
            helper.assertTrue(banked == 1, String.format(SHOULD_BANK_ONE, banked));
            helper.assertTrue(left == 0, String.format(SHOULD_RUN_OUT, left));
            helper.succeed();
        });
    }

    /**
     * The points a reserve holds: each half heart and each half shank banked is one point of health or hunger.
     *
     * @param reserve the reserve
     * @return the points banked
     */
    private static int pointsOf(Reserve reserve) {
        return reserve.heartHalves() + reserve.shankHalves();
    }

    private static ReserveDrainStep drainStep(GameTestHelper helper) {
        return AbilityRegistry.of(helper.getLevel()).getAbility(JELLY_RESERVE).behaviors().stream()
                .filter(ReserveDrainStep.class::isInstance).map(ReserveDrainStep.class::cast).findFirst()
                .orElseThrow();
    }

    /**
     * Reserve's price for each point it banks, its cost, read from the loaded definition.
     *
     * @param helper the gametest helper
     * @return the exact price in mb
     */
    private static GooFraction pointPrice(GameTestHelper helper) {
        return AbilityRegistry.of(helper.getLevel()).getAbility(JELLY_RESERVE).cost()
                .exactIn(GooValues.of(helper.getLevel()));
    }

    private static int jellyHeld(ServerPlayer player) {
        return GooSourceScanner.aggregateAvailable(player).getOrDefault(GooTypes.JELLY, 0);
    }


    private static final Identifier JELLY_RESERVE = Identifier.parse("goo:jelly_reserve");
    /** Thirty thousand mB more jelly, a point's price for every point these tests' holds bank. */
    private static final int EXTRA_GOO = 30 * GooStacks.THOUSAND;
    private static final float FULL_HEALTH = 20f;
    /** One short of the eighteen food natural regeneration needs, so nothing heals the drain back. */
    private static final int FOOD_BELOW_REGEN = 17;
    private static final int HOLD_TICKS = 40;
    /** A hold long enough to bank more reserve halves than the first hit spends. */
    private static final int LONG_HOLD_TICKS = 100;
    private static final float FIRST_HIT = 3f;
    /** Exhaustion that costs the bar two food points at no saturation: a point each time more than four stands. */
    private static final float TWO_POINTS_OF_EXHAUSTION = 9f;
    /** The food points that exhaustion costs the bar. */
    private static final int EXHAUSTED_POINTS = 2;
    private static final int TICKS_TO_SPEND_EXHAUSTION = 3;
    private static final String SHOULD_DRAIN =
            "%d held ticks should drain health into reserve halves: health %.3f, %d halves, stands %b";
    private static final String SHOULD_SPEND_RESERVE =
            "A %.1f hit should spend reserve at a full value, not health: health %.3f to %.3f, halves %d";
    private static final String SHOULD_BANK_SHANKS = "The hold should bank reserve shanks, banked %d halves";
    private static final String SHOULD_REFILL =
            "Hunger the bar loses should come back from the shanks: hunger %d from %d, halves %d to %d";

    private ReserveTests() {
    }

    /**
     * A full-health player holds Reserve for forty ticks: health leaves the
     * bar and banks reserve halves.
     *
     * @param helper the gametest helper
     */
    public static void reserveDrainsWhileHeld(GameTestHelper helper) {
        ServerPlayer player = reserver(helper);
        hold(helper, player, HOLD_TICKS);
        helper.runAfterDelay(HOLD_TICKS + 1, () -> {
            Reserve held = reserve(player);
            float heldHealth = player.getHealth();
            helper.getLevel().getServer().getPlayerList().remove(player);
            helper.assertTrue(heldHealth < FULL_HEALTH && held.heartHalves() > 0 && held.stands(),
                    String.format(SHOULD_DRAIN, HOLD_TICKS, heldHealth, held.heartHalves(), held.stands()));
            helper.succeed();
        });
    }

    /**
     * A player holds Reserve until five hearts have banked five reserve
     * halves, then takes a hit: it spends reserve halves a point each with
     * health untouched.
     *
     * @param helper the gametest helper
     */
    public static void reserveDrainsFirst(GameTestHelper helper) {
        ServerPlayer player = reserver(helper);
        hold(helper, player, LONG_HOLD_TICKS);
        helper.runAfterDelay(LONG_HOLD_TICKS + 1, () -> {
            float drained = player.getHealth();
            int banked = reserve(player).heartHalves();
            HeartOverlayTests.hurt(helper, player, player.damageSources().generic(), FIRST_HIT);
            float afterFirst = player.getHealth();
            int spending = reserve(player).heartHalves();

            helper.getLevel().getServer().getPlayerList().remove(player);

            helper.assertTrue(afterFirst == drained && spending == banked - (int) FIRST_HIT,
                    String.format(SHOULD_SPEND_RESERVE, FIRST_HIT, drained, afterFirst, spending));

            helper.succeed();
        });
    }

    /**
     * A player holds Reserve for forty ticks, banking half shanks from the
     * hunger bar; exhaustion then costs the bar two points, and the shanks
     * spend to put hunger back, so the bar loses less than the two.
     *
     * @param helper the gametest helper
     */
    public static void reserveBanksShanks(GameTestHelper helper) {
        ServerPlayer player = reserver(helper);
        hold(helper, player, HOLD_TICKS);
        helper.runAfterDelay(HOLD_TICKS + 1, () -> {
            int food = player.getFoodData().getFoodLevel();
            int banked = reserve(player).shankHalves();
            player.causeFoodExhaustion(TWO_POINTS_OF_EXHAUSTION);
            for (int tick = 0; tick < TICKS_TO_SPEND_EXHAUSTION; tick++) {
                player.doTick();
            }
            int refilled = player.getFoodData().getFoodLevel();
            int left = reserve(player).shankHalves();
            helper.getLevel().getServer().getPlayerList().remove(player);
            helper.assertTrue(banked > 0, String.format(SHOULD_BANK_SHANKS, banked));
            helper.assertTrue(refilled > food - EXHAUSTED_POINTS && left < banked,
                    String.format(SHOULD_REFILL, refilled, food, banked, left));
            helper.succeed();
        });
    }

    /**
     * A survival, hungry mock player holding a glove set to Reserve, with the
     * jelly goo to stream it and the recipes it requires.
     */
    private static ServerPlayer reserver(GameTestHelper helper) {
        ServerPlayer player = SelfDeliveryTests.invoker(helper, GooTypes.JELLY, JELLY_RESERVE);
        // the mock player helper makes a creative player, whom no hit lands on
        player.setGameMode(GameType.SURVIVAL);
        // a player whose client has not reported loaded is invulnerable, and no mock client reports
        player.connection.markClientLoaded();
        player.getInventory().add(GooStacks.createForOutput(GooTypes.JELLY, EXTRA_GOO));
        KnownRecipes.teachRequires(player, AbilityRegistry.of(player.level()).getAbility(JELLY_RESERVE));
        player.getFoodData().setFoodLevel(FOOD_BELOW_REGEN);
        player.getFoodData().setSaturation(0);
        return player;
    }

    /**
     * Streams Reserve one tick at a time for the hold, as the glove does while right click stays down.
     */
    private static void hold(GameTestHelper helper, ServerPlayer player, int ticks) {
        GooStreamPayload tick = GooStreamPayload.unplaned(GooTypes.id(GooTypes.JELLY), JELLY_RESERVE.toString(),
                player.getEyePosition(), player.getEyePosition());
        for (int held = 1; held <= ticks; held++) {
            helper.runAfterDelay(held, () -> GooStreamHandler.streamTick(player, tick));
        }
    }

    private static Reserve reserve(ServerPlayer player) {
        return player.getData(GooAttachments.RESERVE);
    }
}
