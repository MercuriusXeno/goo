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
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.function.Consumer;

/**
 * Gametests for what a held Laser pays: its hit price, its cost, for each
 * hit its ray lands that damages a living thing, and nothing for the ticks
 * held; a hit the player cannot pay for does not land.
 * decision sunbeam-pays-per-hit-dealt: 26.3 renamed Sunbeam to Laser, glow_sunbeam.json to glow_laser.json
 */
@RegistersGameTests
public final class LaserPricingTests {
    private static final String LASER_PAYS_PER_HIT = "laser_pays_a_hit_price_per_hit_dealt";
    private static final String LASER_PAYS_NOTHING_AT_A_BARE_WALL = "laser_pays_nothing_at_a_bare_wall";
    private static final String LASER_LANDS_NO_UNPAID_HIT = "laser_pays_for_and_lands_no_hit_it_cannot_afford";

    private static final BlockPos STAND_POS = new BlockPos(1, 1, 3);
    /** Three blocks east of the player, the golem the ray strikes. */
    private static final BlockPos GOLEM_POS = new BlockPos(4, 1, 3);
    /** A block level with the standing player's eye, east of where the player stands. */
    private static final BlockPos WALL_POS = new BlockPos(4, 2, 3);
    /** The height up the golem's body the cursor rests at. */
    private static final double BODY_HEIGHT = 1.0;
    /** Glow goo the player holds, thousands: enough to pay for every hit a hold lands. */
    private static final int HELD_GOO = 10;
    /** A second of the hold, two of the ray's hit periods. */
    private static final int BEAMING_TICKS = 20;
    /** Three seconds of a hold at a bare wall. */
    private static final int BARE_WALL_TICKS = 60;
    /** Ticks after a hold ends before its reading, so a last tick's charge stands. */
    private static final int SETTLE_TICKS = 2;
    private static final Identifier LASER = Identifier.parse("goo:glow_laser");
    private static final String ABILITY_REQUIRED = "Ability registry must hold glow_laser";
    private static final String SHOULD_HIT = "Laser should land at least one hit on the golem";
    private static final String SHOULD_HIT_ONCE = "Laser holding one hit price should hit once, hit %d";
    private static final String SHOULD_RUN_OUT = "The player should hold no glow goo, holds %d";
    private static final String DRAINED_WRONG = "The hold should drain %s mb of glow goo, drained %d (%d hits)";

    private LaserPricingTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, LASER_PAYS_PER_HIT, LaserPricingTests::laserPaysAHitPricePerHit);
        GooTestFunctions.registerTest(registrar, LASER_PAYS_NOTHING_AT_A_BARE_WALL,
                LaserPricingTests::laserPaysNothingAtABareWall);
        GooTestFunctions.registerTest(registrar, LASER_LANDS_NO_UNPAID_HIT,
                LaserPricingTests::laserLandsNoHitItCannotPayFor);
    }

    /**
     * A Laser hold on an iron golem lands a hit each hit period: the
     * player's glow goo falls by the hit price for each hit that damaged the
     * golem, and nothing for the ticks held.
     * sunbeam-pays-per-hit-dealt
     *
     * @param helper the gametest helper
     */
    public static void laserPaysAHitPricePerHit(GameTestHelper helper) {
        Mob golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, GOLEM_POS);
        ServerPlayer player = laserer(helper);
        int before = glowHeld(player);
        int[] hits = holdCountingHits(helper, player, atTheGolem(helper), BEAMING_TICKS, golem);
        helper.runAfterDelay(BEAMING_TICKS + SETTLE_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            helper.assertTrue(hits[0] > 0, SHOULD_HIT);
            assertDrained(helper, hitPrice(helper).times(hits[0]), before - glowHeld(player), hits[0]);
            helper.succeed();
        });
    }

    /**
     * A Laser hold at a bare stone wall for several seconds strikes no living
     * thing, and leaves the player's glow goo as it started.
     * sunbeam-pays-per-hit-dealt
     *
     * @param helper the gametest helper
     */
    public static void laserPaysNothingAtABareWall(GameTestHelper helper) {
        helper.setBlock(WALL_POS.below(), Blocks.STONE);
        helper.setBlock(WALL_POS, Blocks.STONE);
        ServerPlayer player = laserer(helper);
        int before = glowHeld(player);
        holdCountingHits(helper, player, Vec3.atCenterOf(helper.absolutePos(WALL_POS)), BARE_WALL_TICKS, null);
        helper.runAfterDelay(BARE_WALL_TICKS + SETTLE_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            assertDrained(helper, GooFraction.ZERO, before - glowHeld(player), 0);
            helper.succeed();
        });
    }

    /**
     * A player holding exactly one hit price holds Laser on an iron golem
     * through two hit periods: the golem is hit once and the glow goo runs
     * out.
     * sunbeam-pays-per-hit-dealt
     *
     * @param helper the gametest helper
     */
    public static void laserLandsNoHitItCannotPayFor(GameTestHelper helper) {
        Mob golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, GOLEM_POS);
        ServerPlayer player = laserer(helper);
        GooSourceScanner.deplete(player, GooTypes.GLOW, glowHeld(player) - hitPrice(helper).ceiling());
        int[] hits = holdCountingHits(helper, player, atTheGolem(helper), BEAMING_TICKS, golem);
        helper.runAfterDelay(BEAMING_TICKS + SETTLE_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            helper.assertTrue(hits[0] == 1, String.format(SHOULD_HIT_ONCE, hits[0]));
            helper.assertTrue(glowHeld(player) == 0, String.format(SHOULD_RUN_OUT, glowHeld(player)));
            helper.succeed();
        });
    }

    private static Vec3 atTheGolem(GameTestHelper helper) {
        return Vec3.atBottomCenterOf(helper.absolutePos(GOLEM_POS)).add(0, BODY_HEIGHT, 0);
    }

    /**
     * Laser's price for each hit it deals, its cost, read from the loaded definition.
     *
     * @param helper the gametest helper
     * @return the exact price in mb
     */
    private static GooFraction hitPrice(GameTestHelper helper) {
        return laser(helper).cost().exactIn(GooValues.of(helper.getLevel()));
    }

    private static AbilityDefinition laser(GameTestHelper helper) {
        AbilityDefinition laser = AbilityRegistry.of(helper.getLevel()).getAbility(LASER);
        helper.assertTrue(laser != null, ABILITY_REQUIRED);
        return laser;
    }

    private static int glowHeld(ServerPlayer player) {
        return GooSourceScanner.aggregateAvailable(player).getOrDefault(GooTypes.GLOW, 0);
    }

    /**
     * Asserts a hold drained the whole mb an exact price comes to, the part
     * of a mb overpaid banked in the player's remainder.
     *
     * @param helper  the gametest helper
     * @param price   the exact price the hold should pay
     * @param drained the mb the hold drained
     * @param hits    the hits the price counts, for the message
     */
    private static void assertDrained(GameTestHelper helper, GooFraction price, int drained, int hits) {
        helper.assertTrue(drained == price.ceiling(), String.format(DRAINED_WRONG, price, drained, hits));
    }

    /**
     * Holds Laser at a point each tick of a hold, counting each tick whose stream tick took a mob's health.
     *
     * @param helper the gametest helper
     * @param player the player holding Laser
     * @param aim    the point the cursor rests on
     * @param ticks  how many ticks the hold lasts
     * @param struck the mob whose hits are counted, or null for none
     * @return a one-cell counter the test reads once the hold ends
     */
    private static int[] holdCountingHits(GameTestHelper helper, ServerPlayer player, Vec3 aim, int ticks,
                                          Mob struck) {
        GooStreamPayload tick = new GooStreamPayload(GooTypes.id(GooTypes.GLOW), LASER.toString(),
                player.getEyePosition(), aim, helper.absolutePos(STAND_POS.below()), Direction.UP.get3DDataValue());
        int[] hits = {0};
        for (int held = 1; held <= ticks; held++) {
            helper.runAfterDelay(held, () -> {
                float before = struck == null ? 0 : struck.getHealth();
                GooStreamHandler.streamTick(player, tick);
                if (struck != null && struck.getHealth() < before) {
                    hits[0]++;
                }
            });
        }
        return hits;
    }

    @SuppressWarnings("removal") // vanilla marks the mock server player helper for removal and names no replacement
    private static ServerPlayer laserer(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        Vec3 stand = Vec3.atBottomCenterOf(helper.absolutePos(STAND_POS));
        player.setPos(stand.x, stand.y, stand.z);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(GooItems.GOO_GLOVE.get()));
        player.getInventory().add(GooStacks.createForOutput(GooTypes.GLOW, HELD_GOO * GooStacks.THOUSAND));
        KnownRecipes.teachRequires(player, laser(helper));
        return player;
    }
}
