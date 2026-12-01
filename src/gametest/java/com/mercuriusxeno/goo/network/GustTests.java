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
import com.mercuriusxeno.goo.type.GooTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.function.Consumer;

/**
 * Gametests for typhoon Gust streamed through the real stream delivery: its
 * rushing wind flings a mob in its cone out past its reach while held
 * (decision repel-cone-flings-with-frost-wind-lines).
 */
@RegistersGameTests
public final class GustTests {
    private static final String GUST_FLINGS_A_ZOMBIE = "gust_flings_a_zombie";

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, GUST_FLINGS_A_ZOMBIE, GustTests::gustFlingsAZombie);
        GooTestFunctions.registerTest(registrar, GUST_PAYS_PER_PUSH, GustTests::gustPaysAPricePerPush);
        GooTestFunctions.registerTest(registrar, GUST_PAYS_NOTHING_AT_THE_SKY, GustTests::gustPaysNothingAtTheOpenSky);
        GooTestFunctions.registerTest(registrar, GUST_LAYS_NO_UNPAID_PUSH, GustTests::gustLaysNoPushItCannotPayFor);
    }

    private static final String GUST_PAYS_PER_PUSH = "gust_pays_a_price_per_push_on_a_mob";
    private static final String GUST_PAYS_NOTHING_AT_THE_SKY = "gust_pays_nothing_at_the_open_sky";
    private static final String GUST_LAYS_NO_UNPAID_PUSH = "gust_pays_for_and_lays_no_push_it_cannot_afford";
    /** Typhoon goo the pricing tests' streamer holds, thousands: enough for every push a hold lays. */
    private static final int PRICED_GOO = 20;
    /** Pitch up into open air, the cone well clear of every mob. */
    private static final float AT_THE_SKY = -80f;
    /** Three seconds of a hold at the open sky. */
    private static final int OPEN_AIR_TICKS = 60;
    /** The speed a push leaves a stilled golem at, well short of the push's own strength. */
    private static final double PUSHED_SPEED = 0.5;
    private static final int PRICED_SETTLE_TICKS = 2;
    private static final String SHOULD_PUSH = "Gust should push the golem at least once";
    private static final String SHOULD_PUSH_ONCE = "Gust holding one push price should push once, pushed %d";
    private static final String SHOULD_RUN_OUT = "The player should hold no typhoon goo, holds %d";
    private static final String DRAINED_WRONG = "The hold should drain %s mb of typhoon goo, drained %d (%d pushes)";


    private static final Identifier TYPHOON_GUST = Identifier.parse("goo:typhoon_gust");
    /** In the sixteen-block light bay, with room east of the zombie to fling it. */
    private static final BlockPos LONG_RUN_STREAMER_POS = new BlockPos(1, 1, 8);
    private static final BlockPos LONG_RUN_ZOMBIE_POS = new BlockPos(4, 1, 8);
    private static final float FACING_EAST = -90f;
    /** Level, so a body three blocks off stands inside the stream's cone. */
    private static final float LEVEL = 0f;
    private static final int HOLD_TICKS = 10;
    private static final String ABILITY_REQUIRED = "Ability registry must hold typhoon_gust";
    private static final String SHOULD_FLING_OUT =
            "Ten held ticks of Gust should fling the zombie away from %.2f off, stands %.2f from the streamer";

    private GustTests() {
    }

    /**
     * A player streams Gust east at a zombie three blocks off: within ten
     * held ticks the zombie stands farther from the streamer than it stood.
     *
     * @param helper the gametest helper
     */
    public static void gustFlingsAZombie(GameTestHelper helper) {
        Mob zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, LONG_RUN_ZOMBIE_POS);
        ServerPlayer streamer = streamer(helper, LONG_RUN_STREAMER_POS);
        Vec3 eye = streamer.getEyePosition();
        double stood = zombie.position().distanceTo(eye);
        hold(helper, streamer);
        helper.runAfterDelay(HOLD_TICKS + 1, () -> {
            double away = zombie.position().distanceTo(eye);
            helper.getLevel().getServer().getPlayerList().remove(streamer);
            helper.assertTrue(away > stood, String.format(SHOULD_FLING_OUT, stood, away));
            helper.succeed();
        });
    }

    /**
     * A Gust hold on an iron golem stilled before each stream tick pushes it
     * each tick the golem stands in the cone: the player's typhoon goo falls
     * by Gust's price, its cost, for each push, and nothing for the ticks held.
     * gust-pays-per-push-on-a-mob
     *
     * @param helper the gametest helper
     */
    public static void gustPaysAPricePerPush(GameTestHelper helper) {
        Mob golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, LONG_RUN_ZOMBIE_POS);
        ServerPlayer streamer = pricedStreamer(helper, LEVEL);
        int before = typhoonHeld(streamer);
        int[] pushes = holdCountingPushes(helper, streamer, golem, HOLD_TICKS);
        helper.runAfterDelay(HOLD_TICKS + PRICED_SETTLE_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(streamer);
            helper.assertTrue(pushes[0] > 0, SHOULD_PUSH);
            assertDrained(helper, pushPrice(helper).times(pushes[0]), before - typhoonHeld(streamer), pushes[0]);
            helper.succeed();
        });
    }

    /**
     * A Gust hold at the open sky for several seconds pushes no mob, and
     * leaves the player's typhoon goo as it started.
     * gust-pays-per-push-on-a-mob
     *
     * @param helper the gametest helper
     */
    public static void gustPaysNothingAtTheOpenSky(GameTestHelper helper) {
        ServerPlayer streamer = pricedStreamer(helper, AT_THE_SKY);
        int before = typhoonHeld(streamer);
        holdCountingPushes(helper, streamer, null, OPEN_AIR_TICKS);
        helper.runAfterDelay(OPEN_AIR_TICKS + PRICED_SETTLE_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(streamer);
            assertDrained(helper, GooFraction.ZERO, before - typhoonHeld(streamer), 0);
            helper.succeed();
        });
    }

    /**
     * A player holding exactly one push price holds Gust on an iron golem,
     * stilled before each stream tick, for several ticks: one push is laid on
     * the golem and the typhoon goo runs out.
     * gust-pays-per-push-on-a-mob
     *
     * @param helper the gametest helper
     */
    public static void gustLaysNoPushItCannotPayFor(GameTestHelper helper) {
        Mob golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, LONG_RUN_ZOMBIE_POS);
        ServerPlayer streamer = pricedStreamer(helper, LEVEL);
        GooSourceScanner.deplete(streamer, GooTypes.TYPHOON, typhoonHeld(streamer) - pushPrice(helper).ceiling());
        int[] pushes = holdCountingPushes(helper, streamer, golem, HOLD_TICKS);
        helper.runAfterDelay(HOLD_TICKS + PRICED_SETTLE_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(streamer);
            helper.assertTrue(pushes[0] == 1, String.format(SHOULD_PUSH_ONCE, pushes[0]));
            helper.assertTrue(typhoonHeld(streamer) == 0, String.format(SHOULD_RUN_OUT, typhoonHeld(streamer)));
            helper.succeed();
        });
    }

    /**
     * Holds Gust each tick of a hold, stilling the mob and putting it back where it stood before each stream tick
     * and counting each stream tick that left it moving at a push's speed.
     *
     * @param helper   the gametest helper
     * @param streamer the streaming player
     * @param pushed   the mob whose pushes are counted, or null for none
     * @param ticks    how many ticks the hold lasts
     * @return a one-cell counter the test reads once the hold ends
     */
    private static int[] holdCountingPushes(GameTestHelper helper, ServerPlayer streamer, Mob pushed, int ticks) {
        GooStreamPayload tick = tick(streamer);
        Vec3 stood = pushed == null ? Vec3.ZERO : pushed.position();
        int[] pushes = {0};
        for (int held = 1; held <= ticks; held++) {
            helper.runAfterDelay(held, () -> {
                if (pushed != null) {
                    pushed.setPos(stood);
                    pushed.setDeltaMovement(Vec3.ZERO);
                }
                GooStreamHandler.streamTick(streamer, tick);
                if (pushed != null && pushed.getDeltaMovement().length() > PUSHED_SPEED) {
                    pushes[0]++;
                }
            });
        }
        return pushes;
    }

    /**
     * Gust's price for each push it lays on a mob, its cost, read from the loaded definition.
     *
     * @param helper the gametest helper
     * @return the exact price in mb
     */
    private static GooFraction pushPrice(GameTestHelper helper) {
        return AbilityRegistry.of(helper.getLevel()).getAbility(TYPHOON_GUST).cost()
                .exactIn(GooValues.of(helper.getLevel()));
    }

    private static int typhoonHeld(ServerPlayer player) {
        return GooSourceScanner.aggregateAvailable(player).getOrDefault(GooTypes.TYPHOON, 0);
    }

    /**
     * Asserts a hold drained the whole mb an exact price comes to, the part
     * of a mb overpaid banked in the player's remainder.
     *
     * @param helper  the gametest helper
     * @param price   the exact price the hold should pay
     * @param drained the mb the hold drained
     * @param pushes  the pushes the price counts, for the message
     */
    private static void assertDrained(GameTestHelper helper, GooFraction price, int drained, int pushes) {
        helper.assertTrue(drained == price.ceiling(), String.format(DRAINED_WRONG, price, drained, pushes));
    }

    private static ServerPlayer pricedStreamer(GameTestHelper helper, float pitch) {
        ServerPlayer streamer = streamer(helper, LONG_RUN_STREAMER_POS);
        streamer.setXRot(pitch);
        streamer.getInventory().add(GooStacks.createForOutput(GooTypes.TYPHOON, PRICED_GOO * GooStacks.THOUSAND));
        return streamer;
    }

    private static ServerPlayer streamer(GameTestHelper helper, BlockPos standing) {
        AbilityDefinition gust = AbilityRegistry.of(helper.getLevel()).getAbility(TYPHOON_GUST);
        helper.assertTrue(gust != null, ABILITY_REQUIRED);
        ServerPlayer streamer = SelfDeliveryTests.invoker(helper, GooTypes.TYPHOON, TYPHOON_GUST);
        Vec3 stand = Vec3.atBottomCenterOf(helper.absolutePos(standing));
        streamer.setPos(stand.x, stand.y, stand.z);
        streamer.setYRot(FACING_EAST);
        streamer.setXRot(LEVEL);
        KnownRecipes.teachRequires(streamer, gust);
        return streamer;
    }

    private static GooStreamPayload tick(ServerPlayer streamer) {
        return GooStreamPayload.unplaned(GooTypes.id(GooTypes.TYPHOON), TYPHOON_GUST.toString(),
                streamer.getEyePosition(), streamer.getEyePosition());
    }

    private static void hold(GameTestHelper helper, ServerPlayer streamer) {
        GooStreamPayload tick = tick(streamer);
        for (int held = 1; held <= HOLD_TICKS; held++) {
            helper.runAfterDelay(held, () -> GooStreamHandler.streamTick(streamer, tick));
        }
    }
}
