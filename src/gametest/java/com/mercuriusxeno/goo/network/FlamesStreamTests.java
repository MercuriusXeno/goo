package com.mercuriusxeno.goo.network;

import com.mercuriusxeno.goo.ability.AbilityDefinition;
import com.mercuriusxeno.goo.ability.AbilityPrice;
import com.mercuriusxeno.goo.ability.AbilityRegistry;
import com.mercuriusxeno.goo.ability.program.FlamesStep;
import com.mercuriusxeno.goo.data.GooFraction;
import com.mercuriusxeno.goo.data.GooValues;
import com.mercuriusxeno.goo.gametest.GooTestFunctions;
import com.mercuriusxeno.goo.gametest.KnownRecipes;
import com.mercuriusxeno.goo.gametest.RegistersGameTests;
import com.mercuriusxeno.goo.item.GooSourceScanner;
import com.mercuriusxeno.goo.item.GooStacks;
import com.mercuriusxeno.goo.registry.GooBlocks;
import com.mercuriusxeno.goo.registry.GooItems;
import com.mercuriusxeno.goo.type.GooTypes;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.function.Consumer;

/**
 * Gametest for blaze flames cooking: a held flame burns away the leaves its
 * aim line meets, turns the sand under the crosshair into glass, and lights
 * no fire (decision flames-absorbs-broil-and-cooks-blocks), and melts
 * obsidian, magma and iron core into the sources Molten melts them into.
 * flames-melts-obsidian-magma-and-iron-core-as-molten-does
 */
@RegistersGameTests
public final class FlamesStreamTests {
    private static final String FLAMES_COOKS_SAND = "flames_cooks_sand";

    private static final BlockPos STAND_POS = new BlockPos(0, 1, 2);
    /** Three blocks east of the player, at its feet. */
    private static final BlockPos SAND_POS = STAND_POS.east(3);
    private static final String FLAMES_RESTS_CHARCOAL_WHERE_THE_LOG_STOOD = "flames_rests_charcoal_where_the_log_stood";
    /** How far from the cell's horizontal center a resting item may stand. */
    private static final double AT_REST = 1e-6;
    private static final String CHARCOAL_AT_REST = "The charcoal should stand at rest at the log's cell center";
    /** One block east and one up, where the aim line toward the sand passes. */
    private static final BlockPos LEAVES_POS = STAND_POS.east(1).above();
    private static final float FACING_EAST = -90f;
    /** Pitch down from the eye toward the sand's center three blocks off. */
    private static final float LOOKING_AT_SAND = 20.5f;
    private static final int HELD_GOO = 6;
    /** Ticks held past the flame's cook ticks: the leaves burn on the first held tick, the block cooks after the rest. */
    private static final int HOLD_MARGIN = 4;
    private static final double ITEM_SEARCH_RADIUS = 4;
    private static final Identifier BLAZE_FLAMES = Identifier.parse("goo:blaze_flames");
    private static final String ABILITY_REQUIRED = "Ability registry must hold blaze_flames";
    private static final String FLAMES_MELTS_OBSIDIAN = "flames_melts_obsidian_into_lava";
    private static final String FLAMES_MELTS_MAGMA = "flames_melts_magma_into_lava";
    private static final String FLAMES_MELTS_IRON_CORE = "flames_melts_iron_core_into_molten_iron";
    private static final String NOT_MELTED = "Flames held on %s should leave a %s source, stands %s";

    private FlamesStreamTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, FLAMES_COOKS_SAND, FlamesStreamTests::flamesCooksSand);
        GooTestFunctions.registerTest(registrar, FLAMES_RESTS_CHARCOAL_WHERE_THE_LOG_STOOD,
                FlamesStreamTests::flamesRestsCharcoalWhereTheLogStood);
        GooTestFunctions.registerTest(registrar, FLAMES_MELTS_OBSIDIAN, FlamesStreamTests::flamesMeltsObsidianIntoLava);
        GooTestFunctions.registerTest(registrar, FLAMES_MELTS_MAGMA, FlamesStreamTests::flamesMeltsMagmaIntoLava);
        GooTestFunctions.registerTest(registrar, FLAMES_MELTS_IRON_CORE,
                FlamesStreamTests::flamesMeltsIronCoreIntoMoltenIron);
        GooTestFunctions.registerTest(registrar, FLAMES_PAYS_PER_BLOCK,
                FlamesStreamTests::flamesPaysABlocksPricePerBlockCooked);
        GooTestFunctions.registerTest(registrar, FLAMES_PAYS_PER_BURN, FlamesStreamTests::flamesPaysABurnsPricePerBurnLanded);
        GooTestFunctions.registerTest(registrar, FLAMES_PAYS_NOTHING_DOING_NOTHING,
                FlamesStreamTests::flamesPaysNothingCookingAndBurningNothing);
        GooTestFunctions.registerTest(registrar, FLAMES_COOKS_NO_UNPAID_BLOCK,
                FlamesStreamTests::flamesCooksNoBlockItCannotPayFor);
    }

    private static final String FLAMES_PAYS_PER_BLOCK = "flames_pays_a_blocks_price_per_block_cooked";
    private static final String FLAMES_PAYS_PER_BURN = "flames_pays_a_burns_price_per_burn_landed";
    private static final String FLAMES_PAYS_NOTHING_DOING_NOTHING = "flames_pays_nothing_cooking_and_burning_nothing";
    private static final String FLAMES_COOKS_NO_UNPAID_BLOCK = "flames_pays_for_and_cooks_no_block_it_cannot_afford";
    /** Two blocks north of the sand, a second sand the look turns onto. */
    private static final BlockPos SECOND_SAND_POS = SAND_POS.north(2);
    /** Two blocks east of the player, inside the cone, where the burned golem stands. */
    private static final BlockPos IN_THE_CONE = STAND_POS.east(2);
    /** Pitch up into open air, the cone well clear of every block. */
    private static final float LOOKING_AT_SKY = -80f;
    /** Two seconds of burning, room for several burns past each one's invulnerability. */
    private static final int BURNING_TICKS = 40;
    /** Three seconds of a hold at the open sky. */
    private static final int OPEN_AIR_TICKS = 60;
    /** A second at the open sky before the sand, what a hold paying by the tick would spend one price on. */
    private static final int SKY_LEAD_IN_TICKS = 20;
    /** Ticks after a hold ends before its reading, so a last tick's charge and hit both stand. */
    private static final int SETTLE_TICKS = 3;
    private static final String SHOULD_COOK = "Flames should cook at least one of the two sands";
    private static final String SHOULD_BURN = "Flames should burn the golem in its cone";
    private static final String SHOULD_RUN_OUT = "The player should hold no blaze goo, holds ";
    private static final String DRAINED_WRONG = "The hold should drain %s mb of blaze goo, drained %d";

    /**
     * A Flames hold with goo to spare cooks one sand, then turns onto a
     * second and cooks it: the player's blaze goo falls by the block price for
     * each block cooked, and nothing for the ticks held.
     * flames-pays-per-block-cooked-and-burn-hit
     *
     * @param helper the gametest helper
     */
    public static void flamesPaysABlocksPricePerBlockCooked(GameTestHelper helper) {
        laySand(helper, SAND_POS);
        laySand(helper, SECOND_SAND_POS);
        ServerPlayer player = flamer(helper);
        int before = blazeHeld(player);
        int ended = holdOnEachInTurn(helper, player, 1);
        helper.runAfterDelay(ended, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            int cooked = glassAt(helper, SAND_POS) + glassAt(helper, SECOND_SAND_POS);
            helper.assertTrue(cooked > 0, SHOULD_COOK);
            assertDrained(helper, blockPrice(helper).times(cooked), before - blazeHeld(player));
            helper.succeed();
        });
    }

    /**
     * A Flames hold on an iron golem two blocks out burns it while the hold
     * lasts: the player's blaze goo falls by the burn price for each burn that
     * damages it, a burn read as a tick the golem's health fell to in_fire
     * damage, its afterburn's on_fire ticks apart.
     * flames-pays-per-block-cooked-and-burn-hit
     *
     * @param helper the gametest helper
     */
    public static void flamesPaysABurnsPricePerBurnLanded(GameTestHelper helper) {
        helper.setBlock(IN_THE_CONE.below(), Blocks.BEDROCK);
        Mob golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, IN_THE_CONE);
        ServerPlayer player = flamer(helper);
        player.lookAt(EntityAnchorArgument.Anchor.EYES, golem.getBoundingBox().getCenter());
        int before = blazeHeld(player);
        int[] burns = {0};
        float[] health = {golem.getHealth()};
        helper.onEachTick(() -> {
            DamageSource last = golem.getLastDamageSource();
            if (golem.getHealth() < health[0] && last != null && last.is(DamageTypes.IN_FIRE)) {
                burns[0]++;
            }
            health[0] = golem.getHealth();
        });
        hold(helper, player, 1, BURNING_TICKS);
        helper.runAfterDelay(BURNING_TICKS + SETTLE_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            helper.assertTrue(burns[0] > 0, SHOULD_BURN);
            assertDrained(helper, burnPrice(helper).times(burns[0]), before - blazeHeld(player));
            helper.succeed();
        });
    }

    /**
     * A Flames hold aimed at the open sky for several seconds cooks no block
     * and burns no mob, and leaves the player's blaze goo as it started.
     * flames-pays-per-block-cooked-and-burn-hit
     *
     * @param helper the gametest helper
     */
    public static void flamesPaysNothingCookingAndBurningNothing(GameTestHelper helper) {
        ServerPlayer player = flamer(helper);
        player.setXRot(LOOKING_AT_SKY);
        int before = blazeHeld(player);
        hold(helper, player, 1, OPEN_AIR_TICKS);
        helper.runAfterDelay(OPEN_AIR_TICKS + SETTLE_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            assertDrained(helper, GooFraction.ZERO, before - blazeHeld(player));
            helper.succeed();
        });
    }

    /**
     * A player holding exactly one block price holds Flames at the open sky
     * for a second, then on one sand and then a second: the first cooks to
     * glass, the second stays sand, and the blaze goo runs out. The second at
     * the sky first spends what a hold paying by the tick would, so the one
     * price reaches the sand only where nothing is charged for time.
     * flames-pays-per-block-cooked-and-burn-hit
     *
     * @param helper the gametest helper
     */
    public static void flamesCooksNoBlockItCannotPayFor(GameTestHelper helper) {
        laySand(helper, SAND_POS);
        laySand(helper, SECOND_SAND_POS);
        ServerPlayer player = flamer(helper);
        GooSourceScanner.deplete(player, GooTypes.BLAZE, blazeHeld(player) - blockPrice(helper).ceiling());
        player.setXRot(LOOKING_AT_SKY);
        hold(helper, player, 1, SKY_LEAD_IN_TICKS);
        helper.runAfterDelay(SKY_LEAD_IN_TICKS, () -> player.setXRot(LOOKING_AT_SAND));
        int ended = SKY_LEAD_IN_TICKS + holdOnEachInTurn(helper, player, SKY_LEAD_IN_TICKS + 1);
        helper.runAfterDelay(ended, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            helper.assertBlockPresent(Blocks.GLASS, SAND_POS);
            helper.assertBlockPresent(Blocks.SAND, SECOND_SAND_POS);
            helper.assertTrue(blazeHeld(player) == 0, SHOULD_RUN_OUT + blazeHeld(player));
            helper.succeed();
        });
    }

    /**
     * Holds Flames on the sand long enough to cook it, then turns the look
     * onto the second sand and holds as long again.
     *
     * @param helper the gametest helper
     * @param player the flaming player, aimed at the sand
     * @param from   the first tick of the hold
     * @return the ticks from the hold's start to its reading, the second sand given time to cook
     */
    private static int holdOnEachInTurn(GameTestHelper helper, ServerPlayer player, int from) {
        int finish = holdTicks(helper);
        hold(helper, player, from, finish * 2);
        helper.runAfterDelay(from + finish, () -> player.lookAt(EntityAnchorArgument.Anchor.EYES,
                Vec3.atCenterOf(helper.absolutePos(SECOND_SAND_POS))));
        return finish * 2 + SETTLE_TICKS;
    }

    private static void laySand(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos.below(), Blocks.BEDROCK);
        helper.setBlock(pos, Blocks.SAND);
    }

    private static int glassAt(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockState(pos).is(Blocks.GLASS) ? 1 : 0;
    }

    private static FlamesStep flamesStep(GameTestHelper helper) {
        AbilityDefinition flames = AbilityRegistry.of(helper.getLevel()).getAbility(BLAZE_FLAMES);
        helper.assertTrue(flames != null, ABILITY_REQUIRED);
        return flames.behaviors().stream().filter(FlamesStep.class::isInstance).map(FlamesStep.class::cast)
                .findFirst().orElseThrow();
    }

    /**
     * Flames' price for each block it cooks or melts, its cost, read from the loaded definition.
     *
     * @param helper the gametest helper
     * @return the exact price in mb
     */
    private static GooFraction blockPrice(GameTestHelper helper) {
        AbilityDefinition flames = AbilityRegistry.of(helper.getLevel()).getAbility(BLAZE_FLAMES);
        helper.assertTrue(flames != null, ABILITY_REQUIRED);
        return flames.cost().exactIn(GooValues.of(helper.getLevel()));
    }

    /**
     * Flames' price for each burn that damages a living thing, its flames step's hit cost, read from the loaded
     * definition.
     *
     * @param helper the gametest helper
     * @return the exact price in mb
     */
    private static GooFraction burnPrice(GameTestHelper helper) {
        return AbilityPrice.exactUnitPrice(flamesStep(helper).hitCost());
    }

    private static int blazeHeld(ServerPlayer player) {
        return GooSourceScanner.aggregateAvailable(player).getOrDefault(GooTypes.BLAZE, 0);
    }

    /**
     * Asserts a hold drained the whole mb an exact price comes to, the part
     * of a mb overpaid banked in the player's remainder.
     *
     * @param helper  the gametest helper
     * @param price   the exact price the hold should pay
     * @param drained the mb the hold drained
     */
    private static void assertDrained(GameTestHelper helper, GooFraction price, int drained) {
        helper.assertTrue(drained == price.ceiling(), String.format(DRAINED_WRONG, price, drained));
    }

    /**
     * A mock player holds flames on an oak log, whose furnace result is an
     * item: the log is gone and its charcoal stands at rest at the center of
     * the cell it stood in, never thrown out of it.
     * decision blocks-that-cook-into-items-cook-like-blocks
     *
     * @param helper the gametest helper
     */
    public static void flamesRestsCharcoalWhereTheLogStood(GameTestHelper helper) {
        helper.setBlock(SAND_POS.below(), Blocks.BEDROCK);
        helper.setBlock(SAND_POS, Blocks.OAK_LOG);
        ServerPlayer player = flamer(helper);
        int holdTicks = holdTicks(helper);
        hold(helper, player, holdTicks);
        helper.runAfterDelay(holdTicks + 2, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            helper.assertBlockPresent(Blocks.AIR, SAND_POS);
            Vec3 center = Vec3.atCenterOf(helper.absolutePos(SAND_POS));
            helper.assertTrue(helper.getEntities(EntityTypes.ITEM, SAND_POS, ITEM_SEARCH_RADIUS).stream()
                    .anyMatch(item -> item.getItem().is(Items.CHARCOAL)
                            && Math.abs(item.getX() - center.x) < AT_REST
                            && Math.abs(item.getZ() - center.z) < AT_REST
                            && item.getDeltaMovement().horizontalDistance() < AT_REST), CHARCOAL_AT_REST);
            helper.succeed();
        });
    }

    /**
     * A mock player holds flames on obsidian for its cook ticks, and a lava
     * source stands where the obsidian stood, as Molten melts it.
     * flames-melts-obsidian-magma-and-iron-core-as-molten-does
     *
     * @param helper the gametest helper
     */
    public static void flamesMeltsObsidianIntoLava(GameTestHelper helper) {
        meltsUnderTheFlame(helper, Blocks.OBSIDIAN, Blocks.LAVA);
    }

    /**
     * A mock player holds flames on a magma block for its cook ticks, and a
     * lava source stands where it stood.
     * flames-melts-obsidian-magma-and-iron-core-as-molten-does
     *
     * @param helper the gametest helper
     */
    public static void flamesMeltsMagmaIntoLava(GameTestHelper helper) {
        meltsUnderTheFlame(helper, Blocks.MAGMA_BLOCK, Blocks.LAVA);
    }

    /**
     * A mock player holds flames on iron core for its cook ticks, and a
     * molten iron source stands where it stood.
     * flames-melts-obsidian-magma-and-iron-core-as-molten-does
     *
     * @param helper the gametest helper
     */
    public static void flamesMeltsIronCoreIntoMoltenIron(GameTestHelper helper) {
        meltsUnderTheFlame(helper, GooBlocks.IRON_CORE.get(), GooBlocks.MOLTEN_IRON.get());
    }

    private static void meltsUnderTheFlame(GameTestHelper helper, Block raw, Block meltedInto) {
        helper.setBlock(SAND_POS.below(), Blocks.BEDROCK);
        helper.setBlock(SAND_POS, raw);
        ServerPlayer player = flamer(helper);
        int holdTicks = holdTicks(helper);
        hold(helper, player, holdTicks);
        helper.runAfterDelay(holdTicks + 2, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            BlockState melted = helper.getBlockState(SAND_POS);
            helper.assertTrue(melted.is(meltedInto) && melted.getFluidState().isSource(),
                    String.format(NOT_MELTED, raw, meltedInto, melted));
            helper.succeed();
        });
    }

    /**
     * A mock player holds flames on sand past leaves on its aim line: the
     * leaves are gone and the sand becomes glass.
     *
     * @param helper the gametest helper
     */
    public static void flamesCooksSand(GameTestHelper helper) {
        helper.setBlock(SAND_POS.below(), Blocks.BEDROCK);
        helper.setBlock(SAND_POS, Blocks.SAND);
        helper.setBlock(LEAVES_POS, Blocks.OAK_LEAVES);
        ServerPlayer player = flamer(helper);
        int holdTicks = holdTicks(helper);
        hold(helper, player, holdTicks);
        helper.runAfterDelay(holdTicks + 2, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            helper.assertBlockPresent(Blocks.GLASS, SAND_POS);
            helper.assertBlockNotPresent(Blocks.OAK_LEAVES, LEAVES_POS);
            helper.succeed();
        });
    }

    /**
     * A hold past the flame's cook ticks, read live from the flames step.
     *
     * @param helper the gametest helper
     * @return the ticks to hold
     */
    private static int holdTicks(GameTestHelper helper) {
        return flamesStep(helper).cookTicks() + HOLD_MARGIN;
    }

    private static void hold(GameTestHelper helper, ServerPlayer player, int ticks) {
        hold(helper, player, 1, ticks);
    }

    /**
     * Streams flames every tick of a hold, aimed wherever the player looks that tick.
     *
     * @param helper the gametest helper
     * @param player the streaming player
     * @param from   the first tick of the hold
     * @param ticks  how many ticks it lasts
     */
    private static void hold(GameTestHelper helper, ServerPlayer player, int from, int ticks) {
        GooStreamPayload tick = GooStreamPayload.unplaned(GooTypes.id(GooTypes.BLAZE), BLAZE_FLAMES.toString(),
                player.getEyePosition(), player.getEyePosition());
        for (int held = 0; held < ticks; held++) {
            helper.runAfterDelay(from + held, () -> GooStreamHandler.streamTick(player, tick));
        }
    }

    @SuppressWarnings("removal") // vanilla marks the mock server player helper for removal and names no replacement
    private static ServerPlayer flamer(GameTestHelper helper) {
        AbilityDefinition flames = AbilityRegistry.of(helper.getLevel()).getAbility(BLAZE_FLAMES);
        helper.assertTrue(flames != null, ABILITY_REQUIRED);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        Vec3 stand = Vec3.atBottomCenterOf(helper.absolutePos(STAND_POS));
        player.setPos(stand.x, stand.y, stand.z);
        player.setYRot(FACING_EAST);
        player.setXRot(LOOKING_AT_SAND);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(GooItems.GOO_GLOVE.get()));
        player.getInventory().add(GooStacks.createForOutput(GooTypes.BLAZE, HELD_GOO * GooStacks.THOUSAND));
        KnownRecipes.teachRequires(player, flames);
        return player;
    }
}
