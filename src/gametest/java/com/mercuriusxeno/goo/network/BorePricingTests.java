package com.mercuriusxeno.goo.network;

import com.mercuriusxeno.goo.ability.AbilityDefinition;
import com.mercuriusxeno.goo.ability.AbilityPrice;
import com.mercuriusxeno.goo.ability.AbilityRegistry;
import com.mercuriusxeno.goo.ability.program.BoreStep;
import com.mercuriusxeno.goo.ability.program.DamageStep;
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
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Gametests for what a held Bore pays: its block price for each block it
 * breaks, its strike's hit price for each strike that lands on a mob in the
 * tunnel, and nothing for the ticks held; a block the player cannot pay for
 * stands.
 * decision bore-pays-per-block-broken-and-hit
 */
@RegistersGameTests
public final class BorePricingTests {
    private static final String BORE_PAYS_PER_BLOCK = "bore_pays_a_blocks_price_per_block_broken";
    private static final String BORE_PAYS_PER_HIT = "bore_pays_a_hits_price_per_strike_landed";
    private static final String BORE_PAYS_NOTHING_DOING_NOTHING = "bore_pays_nothing_breaking_and_striking_nothing";
    private static final String BORE_BREAKS_NO_UNPAID_BLOCK = "bore_pays_for_and_breaks_no_block_it_cannot_afford";

    private static final BlockPos STAND_POS = new BlockPos(0, 1, 2);
    /** The row the eye line runs along: a standing player's eye sits in the block above its feet. */
    private static final BlockPos EYE_ROW = STAND_POS.above();
    /** The cow stands two blocks east, its head in the eye row. */
    private static final BlockPos TUNNEL_COW = EYE_ROW.east(2).below();
    private static final float FACING_EAST = -90f;
    /** Pitch up into open air, the bore's reach well clear of every block. */
    private static final float LOOKING_AT_SKY = -80f;
    private static final int HELD_GOO = 4;
    /** The blocks east of the player the block test lays stone at, deeper than the bore's reach. */
    private static final int WALL_DEPTH = 4;
    /** Two seconds of boring, room for several blocks to break. */
    private static final int BORING_TICKS = 40;
    /** Two seconds of striking. */
    private static final int STRIKING_TICKS = 40;
    /** Three seconds of a hold at the open sky. */
    private static final int OPEN_AIR_TICKS = 60;
    /** A second at the open sky before the wall, what a hold paying by the tick would spend one price on. */
    private static final int SKY_LEAD_IN_TICKS = 20;
    /** Ticks after a hold ends before its reading, so a last tick's charge and hit both stand. */
    private static final int SETTLE_TICKS = 3;
    private static final Identifier ROCK_BORE = Identifier.parse("goo:rock_bore");
    private static final String ABILITY_REQUIRED = "Ability registry must hold rock_bore";
    private static final String SHOULD_BREAK = "Bore should break at least one block of the wall";
    private static final String SHOULD_STRIKE = "Bore should strike the cow in its tunnel";
    private static final String SHOULD_RUN_OUT = "The player should hold no rock goo, holds ";
    private static final String DRAINED_WRONG = "The hold should drain %s mb of rock goo, drained %d (%d units)";

    private BorePricingTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, BORE_PAYS_PER_BLOCK, BorePricingTests::borePaysABlocksPricePerBlockBroken);
        GooTestFunctions.registerTest(registrar, BORE_PAYS_PER_HIT, BorePricingTests::borePaysAHitsPricePerStrikeLanded);
        GooTestFunctions.registerTest(registrar, BORE_PAYS_NOTHING_DOING_NOTHING,
                BorePricingTests::borePaysNothingBreakingAndStrikingNothing);
        GooTestFunctions.registerTest(registrar, BORE_BREAKS_NO_UNPAID_BLOCK,
                BorePricingTests::boreBreaksNoBlockItCannotPayFor);
    }

    /**
     * A Bore hold with goo to spare drills into a stone wall: the player's
     * rock goo falls by the block price for each block broken, and nothing
     * for the ticks held.
     * bore-pays-per-block-broken-and-hit
     *
     * @param helper the gametest helper
     */
    public static void borePaysABlocksPricePerBlockBroken(GameTestHelper helper) {
        List<BlockPos> wall = new ArrayList<>();
        for (int east = 1; east <= WALL_DEPTH; east++) {
            wall.addAll(slice(EYE_ROW.east(east)));
        }
        wall.forEach(pos -> helper.setBlock(pos, Blocks.STONE));
        ServerPlayer player = borer(helper);
        int before = rockHeld(player);
        hold(helper, player, 1, BORING_TICKS);
        helper.runAfterDelay(BORING_TICKS + SETTLE_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            int broken = (int) wall.stream().filter(pos -> helper.getBlockState(pos).isAir()).count();
            helper.assertTrue(broken > 0, SHOULD_BREAK);
            assertDrained(helper, blockPrice(helper).times(broken), before - rockHeld(player), broken);
            helper.succeed();
        });
    }

    /**
     * A Bore hold on a cow penned in glass inside the tunnel strikes it while
     * the hold lasts: the player's rock goo falls by the hit price for each
     * strike that lands, a landed strike being a tick the cow's health fell.
     * bore-pays-per-block-broken-and-hit
     *
     * @param helper the gametest helper
     */
    public static void borePaysAHitsPricePerStrikeLanded(GameTestHelper helper) {
        penTheCow(helper);
        Cow cow = helper.spawnWithNoFreeWill(EntityTypes.COW, TUNNEL_COW);
        ServerPlayer player = borer(helper);
        int before = rockHeld(player);
        int[] strikes = {0};
        float[] health = {cow.getHealth()};
        helper.onEachTick(() -> {
            if (cow.getHealth() < health[0]) {
                strikes[0]++;
            }
            health[0] = cow.getHealth();
        });
        hold(helper, player, 1, STRIKING_TICKS);
        helper.runAfterDelay(STRIKING_TICKS + SETTLE_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            helper.assertTrue(strikes[0] > 0, SHOULD_STRIKE);
            assertDrained(helper, hitPrice(helper).times(strikes[0]), before - rockHeld(player), strikes[0]);
            helper.succeed();
        });
    }

    /**
     * A Bore hold aimed at the open sky for several seconds breaks no block
     * and strikes no mob, and leaves the player's rock goo as it started.
     * bore-pays-per-block-broken-and-hit
     *
     * @param helper the gametest helper
     */
    public static void borePaysNothingBreakingAndStrikingNothing(GameTestHelper helper) {
        ServerPlayer player = borer(helper);
        player.setXRot(LOOKING_AT_SKY);
        int before = rockHeld(player);
        hold(helper, player, 1, OPEN_AIR_TICKS);
        helper.runAfterDelay(OPEN_AIR_TICKS + SETTLE_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            assertDrained(helper, GooFraction.ZERO, before - rockHeld(player), 0);
            helper.succeed();
        });
    }

    /**
     * A player holding exactly one block price holds Bore at the open sky for
     * a second, then into a wall two stones deep along the eye line: the
     * nearer stone breaks, the one behind it stands, and the rock goo runs
     * out. The second at the sky first spends what a hold paying by the tick
     * would, so the one price reaches the wall only where nothing is charged
     * for time.
     * bore-pays-per-block-broken-and-hit
     *
     * @param helper the gametest helper
     */
    public static void boreBreaksNoBlockItCannotPayFor(GameTestHelper helper) {
        BlockPos nearer = EYE_ROW.east(1);
        BlockPos behind = EYE_ROW.east(2);
        helper.setBlock(nearer, Blocks.STONE);
        helper.setBlock(behind, Blocks.STONE);
        ServerPlayer player = borer(helper);
        GooSourceScanner.deplete(player, GooTypes.ROCK, rockHeld(player) - blockPrice(helper).ceiling());
        player.setXRot(LOOKING_AT_SKY);
        hold(helper, player, 1, SKY_LEAD_IN_TICKS + BORING_TICKS);
        helper.runAfterDelay(SKY_LEAD_IN_TICKS, () -> player.setXRot(0f));
        helper.runAfterDelay(SKY_LEAD_IN_TICKS + BORING_TICKS + SETTLE_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            helper.assertBlockPresent(Blocks.AIR, nearer);
            helper.assertBlockPresent(Blocks.STONE, behind);
            helper.assertTrue(rockHeld(player) == 0, SHOULD_RUN_OUT + rockHeld(player));
            helper.succeed();
        });
    }

    /**
     * Walls the cow's cell in glass on both sides and ahead, two high, with a
     * glass floor that keeps its head in the eye row.
     *
     * @param helper the gametest helper
     */
    private static void penTheCow(GameTestHelper helper) {
        for (int east = 1; east <= 3; east++) {
            for (int up = 0; up <= 1; up++) {
                helper.setBlock(TUNNEL_COW.offset(east - 2, up, -1), Blocks.GLASS);
                helper.setBlock(TUNNEL_COW.offset(east - 2, up, 1), Blocks.GLASS);
            }
        }
        helper.setBlock(TUNNEL_COW.east(2), Blocks.GLASS);
        helper.setBlock(TUNNEL_COW.east(2).above(), Blocks.GLASS);
        helper.setBlock(TUNNEL_COW.below(), Blocks.GLASS);
    }

    /**
     * The 3x3 slice square to x about a block: the tunnel's middle and the stone around it.
     *
     * @param middle the slice's middle, relative
     * @return the nine blocks
     */
    private static List<BlockPos> slice(BlockPos middle) {
        List<BlockPos> slice = new ArrayList<>();
        for (int up = -1; up <= 1; up++) {
            for (int across = -1; across <= 1; across++) {
                slice.add(middle.offset(0, up, across));
            }
        }
        return slice;
    }

    private static AbilityDefinition bore(GameTestHelper helper) {
        AbilityDefinition bore = AbilityRegistry.of(helper.getLevel()).getAbility(ROCK_BORE);
        helper.assertTrue(bore != null, ABILITY_REQUIRED);
        return bore;
    }

    /**
     * Bore's price for each block it breaks, its cost, read from the loaded definition.
     *
     * @param helper the gametest helper
     * @return the exact price in mb
     */
    private static GooFraction blockPrice(GameTestHelper helper) {
        return bore(helper).cost().exactIn(GooValues.of(helper.getLevel()));
    }

    /**
     * Bore's price for each strike that lands, its strike's damage step's hit cost, read from the loaded definition.
     *
     * @param helper the gametest helper
     * @return the exact price in mb
     */
    private static GooFraction hitPrice(GameTestHelper helper) {
        BoreStep drill = bore(helper).behaviors().stream().filter(BoreStep.class::isInstance)
                .map(BoreStep.class::cast).findFirst().orElseThrow();
        DamageStep strike = drill.strike().stream().filter(DamageStep.class::isInstance)
                .map(DamageStep.class::cast).findFirst().orElseThrow();
        return AbilityPrice.exactUnitPrice(strike.hitCost());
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
     * @param units   the units the price counts, for the message
     */
    private static void assertDrained(GameTestHelper helper, GooFraction price, int drained, int units) {
        helper.assertTrue(drained == price.ceiling(), String.format(DRAINED_WRONG, price, drained, units));
    }

    /**
     * Streams bore every tick of a hold, aimed wherever the player looks that tick.
     *
     * @param helper the gametest helper
     * @param player the streaming player
     * @param from   the first tick of the hold
     * @param ticks  how many ticks it lasts
     */
    private static void hold(GameTestHelper helper, ServerPlayer player, int from, int ticks) {
        GooStreamPayload tick = GooStreamPayload.unplaned(GooTypes.id(GooTypes.ROCK), ROCK_BORE.toString(),
                player.getEyePosition(), player.getEyePosition());
        for (int held = 0; held < ticks; held++) {
            helper.runAfterDelay(from + held, () -> GooStreamHandler.streamTick(player, tick));
        }
    }

    @SuppressWarnings("removal") // vanilla marks the mock server player helper for removal and names no replacement
    private static ServerPlayer borer(GameTestHelper helper) {
        AbilityDefinition bore = bore(helper);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        Vec3 stand = Vec3.atBottomCenterOf(helper.absolutePos(STAND_POS));
        player.setPos(stand.x, stand.y, stand.z);
        player.setYRot(FACING_EAST);
        player.setXRot(0f);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(GooItems.GOO_GLOVE.get()));
        player.getInventory().add(GooStacks.createForOutput(GooTypes.ROCK, HELD_GOO * GooStacks.THOUSAND));
        KnownRecipes.teachRequires(player, bore);
        return player;
    }
}
