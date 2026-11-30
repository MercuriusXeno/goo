package com.mercuriusxeno.goo.network;

import com.mercuriusxeno.goo.ability.AbilityDefinition;
import com.mercuriusxeno.goo.ability.AbilityPrice;
import com.mercuriusxeno.goo.ability.AbilityRegistry;
import com.mercuriusxeno.goo.ability.program.DamageStep;
import com.mercuriusxeno.goo.ability.program.DegradeStep;
import com.mercuriusxeno.goo.data.GooFraction;
import com.mercuriusxeno.goo.data.GooValues;
import com.mercuriusxeno.goo.gametest.GooTestFunctions;
import com.mercuriusxeno.goo.gametest.KnownRecipes;
import com.mercuriusxeno.goo.gametest.RegistersGameTests;
import com.mercuriusxeno.goo.item.GooSourceScanner;
import com.mercuriusxeno.goo.item.GooStacks;
import com.mercuriusxeno.goo.registry.GooItems;
import com.mercuriusxeno.goo.type.GooTypes;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.function.Consumer;

/**
 * Gametests for zombie decay: a held stream of gnats paints the stone it
 * reaches, which keeps stepping toward cobblestone while the hold lasts
 * though the aim has left it, finishes alone once past nine tenths of its step even
 * after release, and within one hold steps no further than cobblestone
 * (decision decay-gnats-degrade-each-block-once).
 */
@RegistersGameTests
public final class DecayStreamTests {
    private static final String DECAY_PAINTED_STEPS_UNAIMED = "decay_painted_block_steps_unaimed";
    private static final String DECAY_PAST_NINE_TENTHS_FINISHES = "decay_past_nine_tenths_finishes_after_release";
    private static final String DECAY_STEPS_THROUGH_A_BITE = "decay_painted_block_steps_through_a_bite";

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, DECAY_PAINTED_STEPS_UNAIMED, DecayStreamTests::decayPaintedBlockStepsUnaimed);
        GooTestFunctions.registerTest(registrar, DECAY_PAST_NINE_TENTHS_FINISHES,
                DecayStreamTests::decayPastNineTenthsFinishesAfterRelease);
        GooTestFunctions.registerTest(registrar, DECAY_STEPS_THROUGH_A_BITE, DecayStreamTests::decayPaintedBlockStepsThroughABite);
        GooTestFunctions.registerTest(registrar, DECAY_HEALS_ZOMBIE, DecayStreamTests::decayHealsAWoundedZombie);
        GooTestFunctions.registerTest(registrar, DECAY_HEALS_UNDEAD_CASTER, DecayStreamTests::decayHealsItsUndeadCaster);
        GooTestFunctions.registerTest(registrar, DECAY_SPARES_LIVING_CASTER, DecayStreamTests::decaySparesItsLivingCaster);
        GooTestFunctions.registerTest(registrar, DECAY_PAYS_PER_BLOCK, DecayStreamTests::decayPaysABlocksPricePerBlockDegraded);
        GooTestFunctions.registerTest(registrar, DECAY_PAYS_PER_BITE, DecayStreamTests::decayPaysABitesPricePerBiteLanded);
        GooTestFunctions.registerTest(registrar, DECAY_PAYS_NOTHING_DOING_NOTHING,
                DecayStreamTests::decayPaysNothingDegradingAndBitingNothing);
        GooTestFunctions.registerTest(registrar, DECAY_DEGRADES_NO_UNPAID_BLOCK,
                DecayStreamTests::decayDegradesNoBlockItCannotPayFor);
    }

    /**
     * A Decay hold with goo to spare degrades one stone, then turns onto a
     * second and degrades it: the player's zombie goo falls by the block
     * price for each block degraded, and nothing for the ticks held.
     * decay-pays-per-block-degraded-and-bite
     *
     * @param helper the gametest helper
     */
    public static void decayPaysABlocksPricePerBlockDegraded(GameTestHelper helper) {
        ServerPlayer player = decayerOverStone(helper);
        BlockPos second = layStone(helper, SECOND_TARGET_POS);
        int before = zombieHeld(player);
        int ended = holdOnEachInTurn(helper, player, second, 1);
        helper.runAfterDelay(ended, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            int degraded = cobbled(helper, TARGET_POS) + cobbled(helper, second);
            helper.assertTrue(degraded > 0, SHOULD_DEGRADE);
            assertDrained(helper, blockPrice(helper).times(degraded), before - zombieHeld(player));
            helper.succeed();
        });
    }

    /**
     * A Decay hold on a vindicator two blocks out bites it while the hold
     * lasts: the player's zombie goo falls by the bite price for each bite
     * that lands, a landed bite being one the vindicator's health fell by.
     * decay-pays-per-block-degraded-and-bite
     *
     * @param helper the gametest helper
     */
    public static void decayPaysABitesPricePerBiteLanded(GameTestHelper helper) {
        helper.setBlock(IN_THE_CONE.below(), Blocks.BEDROCK);
        Mob vindicator = helper.spawnWithNoFreeWill(EntityTypes.VINDICATOR, IN_THE_CONE);
        ServerPlayer player = decayer(helper);
        player.lookAt(EntityAnchorArgument.Anchor.EYES, vindicator.getBoundingBox().getCenter());
        int before = zombieHeld(player);
        int[] bites = {0};
        float[] health = {vindicator.getHealth()};
        helper.onEachTick(() -> {
            if (vindicator.getHealth() < health[0]) {
                bites[0]++;
            }
            health[0] = vindicator.getHealth();
        });
        hold(helper, player, 1, BITING_TICKS);
        helper.runAfterDelay(BITING_TICKS + SETTLE_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            helper.assertTrue(bites[0] > 0, SHOULD_BITE);
            assertDrained(helper, bitePrice(helper).times(bites[0]), before - zombieHeld(player));
            helper.succeed();
        });
    }

    /**
     * A Decay hold aimed at the open sky for several seconds degrades no
     * block and bites no mob, and leaves the player's zombie goo as it
     * started.
     * decay-pays-per-block-degraded-and-bite
     *
     * @param helper the gametest helper
     */
    public static void decayPaysNothingDegradingAndBitingNothing(GameTestHelper helper) {
        ServerPlayer player = decayer(helper);
        player.setXRot(LOOKING_AT_SKY);
        int before = zombieHeld(player);
        hold(helper, player, 1, OPEN_AIR_TICKS);
        helper.runAfterDelay(OPEN_AIR_TICKS + SETTLE_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            assertDrained(helper, GooFraction.ZERO, before - zombieHeld(player));
            helper.succeed();
        });
    }

    /**
     * A player holding exactly one block price holds Decay at the open sky
     * for a second, then on one stone and then a second: the first degrades,
     * the second stays stone, and the zombie goo runs out. The second at the
     * sky first spends what a hold paying by the tick would, so the one
     * price reaches the stone only where nothing is charged for time.
     * decay-pays-per-block-degraded-and-bite
     *
     * @param helper the gametest helper
     */
    public static void decayDegradesNoBlockItCannotPayFor(GameTestHelper helper) {
        ServerPlayer player = decayerOverStone(helper);
        BlockPos second = layStone(helper, SECOND_TARGET_POS);
        GooSourceScanner.deplete(player, GooTypes.ZOMBIE, zombieHeld(player) - blockPrice(helper).ceiling());
        player.setXRot(LOOKING_AT_SKY);
        hold(helper, player, 1, SKY_LEAD_IN_TICKS);
        helper.runAfterDelay(SKY_LEAD_IN_TICKS, () -> player.setXRot(LOOKING_AT_BLOCK));
        int ended = SKY_LEAD_IN_TICKS + holdOnEachInTurn(helper, player, second, SKY_LEAD_IN_TICKS + 1);
        helper.runAfterDelay(ended, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            helper.assertBlockPresent(Blocks.COBBLESTONE, TARGET_POS);
            helper.assertBlockPresent(Blocks.STONE, second);
            helper.assertTrue(zombieHeld(player) == 0, SHOULD_RUN_OUT + zombieHeld(player));
            helper.succeed();
        });
    }

    /**
     * Holds Decay on the stone at the target long enough to step it, then
     * turns the look onto a second stone and holds as long again.
     *
     * @param helper the gametest helper
     * @param player the decaying player, aimed at the target
     * @param second the second stone
     * @param from   the first tick of the hold
     * @return the ticks from the hold's start to its reading, the second stone given time to finish
     */
    private static int holdOnEachInTurn(GameTestHelper helper, ServerPlayer player, BlockPos second, int from) {
        int finish = finishTicks(helper);
        hold(helper, player, from, finish * 2);
        helper.runAfterDelay(from + finish, () -> player.lookAt(EntityAnchorArgument.Anchor.EYES,
                Vec3.atCenterOf(helper.absolutePos(second))));
        return finish * 2 + SETTLE_TICKS;
    }

    /**
     * Lays stone on bedrock.
     *
     * @param helper the gametest helper
     * @param pos    where the stone stands
     * @return the stone's position
     */
    private static BlockPos layStone(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos.below(), Blocks.BEDROCK);
        helper.setBlock(pos, Blocks.STONE);
        return pos;
    }

    private static int cobbled(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockState(pos).is(Blocks.COBBLESTONE) ? 1 : 0;
    }

    /**
     * Decay's price for each block it degrades, its cost, read from the loaded definition.
     *
     * @param helper the gametest helper
     * @return the exact price in mb
     */
    private static GooFraction blockPrice(GameTestHelper helper) {
        AbilityDefinition decay = AbilityRegistry.of(helper.getLevel()).getAbility(ZOMBIE_DECAY);
        helper.assertTrue(decay != null, ABILITY_REQUIRED);
        return decay.cost().exactIn(GooValues.of(helper.getLevel()));
    }

    /**
     * Decay's price for each bite that lands, its damage step's hit cost, read from the loaded definition.
     *
     * @param helper the gametest helper
     * @return the exact price in mb
     */
    private static GooFraction bitePrice(GameTestHelper helper) {
        AbilityDefinition decay = AbilityRegistry.of(helper.getLevel()).getAbility(ZOMBIE_DECAY);
        helper.assertTrue(decay != null, ABILITY_REQUIRED);
        DamageStep bite = decay.behaviors().stream().filter(DamageStep.class::isInstance).map(DamageStep.class::cast)
                .findFirst().orElseThrow();
        return AbilityPrice.exactUnitPrice(bite.hitCost());
    }

    private static int zombieHeld(ServerPlayer player) {
        return GooSourceScanner.aggregateAvailable(player).getOrDefault(GooTypes.ZOMBIE, 0);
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
     * A mock player holds decay on a wounded zombie: the swarm heals the
     * zombie.
     * decay-and-hive-heal-an-undead-target
     *
     * @param helper the gametest helper
     */
    public static void decayHealsAWoundedZombie(GameTestHelper helper) {
        BlockPos zombiePos = TARGET_POS.east();
        helper.setBlock(zombiePos.below(), Blocks.BEDROCK);
        Mob zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, zombiePos);
        // the helmet keeps the noon sun off the zombie, so only the swarm touches its health
        zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        zombie.setHealth(WOUNDED_ZOMBIE_HEALTH);
        ServerPlayer player = decayer(helper);
        player.setXRot(LOOKING_AT_VINDICATOR);
        int finish = finishTicks(helper);
        hold(helper, player, 1, finish);
        helper.runAfterDelay(finish + 1, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            float healed = zombie.getHealth() - WOUNDED_ZOMBIE_HEALTH;
            helper.assertTrue(healed > 0, String.format(SHOULD_HEAL_ZOMBIE, healed));
            helper.succeed();
        });
    }

    /**
     * A wounded player under zombie's Undead holds decay at the open sky:
     * the spray takes its caster in, and its bite heals the undead caster.
     * undead-player-counts-as-undead-for-heal-and-decay
     *
     * @param helper the gametest helper
     */
    public static void decayHealsItsUndeadCaster(GameTestHelper helper) {
        ServerPlayer undead = UndeadTests.undeadAt(helper, STAND_POS);
        float health = holdDecayWounded(helper, undead);
        helper.runAfterDelay(finishTicks(helper) + 1, () -> {
            helper.getLevel().getServer().getPlayerList().remove(undead);
            helper.assertTrue(undead.getHealth() > health,
                    String.format(SHOULD_HEAL_UNDEAD_CASTER, health, undead.getHealth()));
            helper.succeed();
        });
    }

    /**
     * A wounded living survival player holds decay at the open sky: the
     * spray takes its caster in and bites it not at all.
     * undead-player-counts-as-undead-for-heal-and-decay
     *
     * @param helper the gametest helper
     */
    @SuppressWarnings("removal") // vanilla marks the mock server player helper for removal and names no replacement
    public static void decaySparesItsLivingCaster(GameTestHelper helper) {
        ServerPlayer living = helper.makeMockServerPlayerInLevel();
        // the mock player helper makes a creative player, whom no hit lands on
        living.setGameMode(GameType.SURVIVAL);
        // a player whose client has not reported loaded is invulnerable, and no mock client reports
        living.connection.markClientLoaded();
        float health = holdDecayWounded(helper, living);
        helper.runAfterDelay(finishTicks(helper) + 1, () -> {
            helper.getLevel().getServer().getPlayerList().remove(living);
            helper.assertTrue(living.getHealth() >= health,
                    String.format(SHOULD_SPARE_LIVING_CASTER, health, living.getHealth()));
            helper.succeed();
        });
    }

    /**
     * Wounds a caster, arms it with decay, stands it facing the open sky so
     * the spray strikes no mob, and holds decay from it.
     *
     * @param helper the gametest helper
     * @param caster the player to hold decay
     * @return the health the caster was wounded to
     */
    private static float holdDecayWounded(GameTestHelper helper, ServerPlayer caster) {
        AbilityDefinition decay = AbilityRegistry.of(helper.getLevel()).getAbility(ZOMBIE_DECAY);
        helper.assertTrue(decay != null, ABILITY_REQUIRED);
        Vec3 stand = Vec3.atBottomCenterOf(helper.absolutePos(STAND_POS));
        caster.setPos(stand.x, stand.y, stand.z);
        caster.setYRot(FACING_EAST);
        caster.setXRot(LOOKING_AT_SKY);
        caster.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(GooItems.GOO_GLOVE.get()));
        caster.getInventory().add(GooStacks.createForOutput(GooTypes.ZOMBIE, HELD_GOO * GooStacks.THOUSAND));
        KnownRecipes.teachRequires(caster, decay);
        // a fed player regenerates, which would heal the caster whatever the spray does
        caster.getFoodData().setFoodLevel(UNFED_FOOD);
        caster.setHealth(WOUNDED_PLAYER_HEALTH);
        hold(helper, caster, 1, finishTicks(helper));
        return WOUNDED_PLAYER_HEALTH;
    }

    /**
     * The ticks of swarm that step a block, read live from Decay's degrade step.
     *
     * @param helper the gametest helper
     * @return the step's ticks
     */
    private static int stepTicks(GameTestHelper helper) {
        AbilityDefinition decay = AbilityRegistry.of(helper.getLevel()).getAbility(ZOMBIE_DECAY);
        helper.assertTrue(decay != null, ABILITY_REQUIRED);
        return decay.behaviors().stream().filter(DegradeStep.class::isInstance).map(DegradeStep.class::cast)
                .findFirst().orElseThrow().ticks();
    }

    /**
     * Room for a block to finish its step, and then some.
     *
     * @param helper the gametest helper
     * @return the step's ticks and a margin
     */
    private static int finishTicks(GameTestHelper helper) {
        return stepTicks(helper) + FINISH_MARGIN;
    }

    /**
     * Aim on the stone past nine tenths of its step, short of the whole.
     *
     * @param helper the gametest helper
     * @return the ticks of the hold
     */
    private static int pastNineTenthsTicks(GameTestHelper helper) {
        return (int) Math.floor(stepTicks(helper) * PAST_NINE_TENTHS_SHARE);
    }


    private static final BlockPos STAND_POS = new BlockPos(0, 1, 2);
    /** Three blocks east of the player, at its height, on a block the test lays. */
    private static final BlockPos TARGET_POS = STAND_POS.east(3);
    /** The yaw a player faces east, toward +x, at. */
    private static final float FACING_EAST = -90f;
    /** Pitch down from the eye toward the block's center three blocks off. */
    private static final float LOOKING_AT_BLOCK = 20.5f;
    /** Pitch up into open air, the cone well clear of the stone. */
    private static final float LOOKING_AT_SKY = -80f;
    private static final int HELD_GOO = 6;
    /** A brush across the stone short of half its step. */
    private static final int BRUSH_TICKS = 3;
    /** The share of the step a hold past nine tenths, short of the whole, aims on the stone. */
    private static final double PAST_NINE_TENTHS_SHARE = 0.95;
    /** Ticks past the step a block is given to finish it. */
    private static final int FINISH_MARGIN = 10;
    private static final Identifier ZOMBIE_DECAY = Identifier.parse("goo:zombie_decay");
    private static final String ABILITY_REQUIRED = "Ability registry must hold zombie_decay";
    private static final String SHOULD_BITE = "Decay's swarm should bite the vindicator in its cone";
    private static final String DECAY_HEALS_ZOMBIE = "decay_heals_a_wounded_zombie";
    private static final String DECAY_HEALS_UNDEAD_CASTER = "decay_heals_its_undead_caster";
    private static final String DECAY_SPARES_LIVING_CASTER = "decay_spares_its_living_caster";
    /** Under the eighteen food a player regenerates at, and above starving. */
    private static final int UNFED_FOOD = 10;
    /** A zombie's twenty less sixteen, room to heal. */
    private static final float WOUNDED_ZOMBIE_HEALTH = 4f;
    /** Half a player's twenty, room to heal. */
    private static final float WOUNDED_PLAYER_HEALTH = 10f;
    private static final String SHOULD_HEAL_ZOMBIE = "Decay's swarm should heal the zombie, healed %.2f";
    private static final String SHOULD_HEAL_UNDEAD_CASTER =
            "An undead player's own decay should heal it from %.1f, stands at %.2f";
    private static final String SHOULD_SPARE_LIVING_CASTER =
            "A living player's own decay should not harm it from %.1f, stands at %.2f";
    /** A vindicator stands two blocks out, in the cone the player aims at the stone three out. */
    private static final BlockPos IN_THE_CONE = STAND_POS.east(2);
    /**
     * Pitch down onto the middle of a vindicator four blocks off; the stone five
     * off, behind it, lies under three degrees from that line, inside the cone.
     */
    private static final float LOOKING_AT_VINDICATOR = 9.2f;
    private static final String DECAY_PAYS_PER_BLOCK = "decay_pays_a_blocks_price_per_block_degraded";
    private static final String DECAY_PAYS_PER_BITE = "decay_pays_a_bites_price_per_bite_landed";
    private static final String DECAY_PAYS_NOTHING_DOING_NOTHING = "decay_pays_nothing_degrading_and_biting_nothing";
    private static final String DECAY_DEGRADES_NO_UNPAID_BLOCK = "decay_pays_for_and_degrades_no_block_it_cannot_afford";
    /** Two blocks north of the target, a second stone the look turns onto. */
    private static final BlockPos SECOND_TARGET_POS = TARGET_POS.north(2);
    /** Two seconds of biting, room for several bites at the bite's pace. */
    private static final int BITING_TICKS = 40;
    /** Three seconds of a hold at the open sky. */
    private static final int OPEN_AIR_TICKS = 60;
    /** A second at the open sky before the stones, what a hold paying by the tick would spend one price on. */
    private static final int SKY_LEAD_IN_TICKS = 20;
    /** Ticks after a hold ends before its reading, so a last tick's charge and hit both stand. */
    private static final int SETTLE_TICKS = 3;
    private static final String SHOULD_DEGRADE = "Decay should degrade at least one of the two stones";
    private static final String SHOULD_RUN_OUT = "The player should hold no zombie goo, holds ";
    private static final String DRAINED_WRONG = "The hold should drain %s mb of zombie goo, drained %d";

    private DecayStreamTests() {
    }

    /**
     * A mock player brushes decay across stone for a few ticks, then turns
     * its aim to the sky and keeps holding: the painted stone steps to
     * cobblestone with the aim off it.
     *
     * @param helper the gametest helper
     */
    public static void decayPaintedBlockStepsUnaimed(GameTestHelper helper) {
        ServerPlayer player = decayerOverStone(helper);
        int finish = finishTicks(helper);
        hold(helper, player, 1, BRUSH_TICKS + finish);
        helper.runAfterDelay(BRUSH_TICKS + 1, () -> player.setXRot(LOOKING_AT_SKY));
        helper.runAfterDelay(BRUSH_TICKS + finish + 1, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            helper.assertBlockPresent(Blocks.COBBLESTONE, TARGET_POS);
            helper.succeed();
        });
    }

    /**
     * A mock player holds decay on stone past nine tenths of its step and lets go:
     * the stone finishes its step to cobblestone on its own.
     *
     * @param helper the gametest helper
     */
    public static void decayPastNineTenthsFinishesAfterRelease(GameTestHelper helper) {
        ServerPlayer player = decayerOverStone(helper);
        int held = pastNineTenthsTicks(helper);
        hold(helper, player, 1, held);
        helper.runAfterDelay(held, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            helper.assertBlockPresent(Blocks.STONE, TARGET_POS);
        });
        helper.runAfterDelay(held + finishTicks(helper), () -> {
            helper.assertBlockPresent(Blocks.COBBLESTONE, TARGET_POS);
            helper.succeed();
        });
    }

    /**
     * A mock player brushes decay across stone for a few ticks, short of half
     * its step, then a vindicator steps into the cone and the swarm bites it while
     * the hold goes on: the painted stone keeps stepping to cobblestone
     * through the bite (the operator's ruling on decision
     * decay-gnats-degrade-each-block-once).
     *
     * @param helper the gametest helper
     */
    public static void decayPaintedBlockStepsThroughABite(GameTestHelper helper) {
        ServerPlayer player = decayerOverStone(helper);
        helper.setBlock(IN_THE_CONE.below(), Blocks.BEDROCK);
        int finish = finishTicks(helper);
        hold(helper, player, 1, BRUSH_TICKS + finish);
        Mob[] vindicator = new Mob[1];
        helper.runAfterDelay(BRUSH_TICKS + 1, () -> {
            vindicator[0] = helper.spawnWithNoFreeWill(EntityTypes.VINDICATOR, IN_THE_CONE);
        });
        helper.runAfterDelay(BRUSH_TICKS + finish + 1, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            helper.assertTrue(vindicator[0].getHealth() < vindicator[0].getMaxHealth(), SHOULD_BITE);
            helper.assertBlockPresent(Blocks.COBBLESTONE, TARGET_POS);
            helper.succeed();
        });
    }

    /**
     * Lays stone on bedrock at the target and stands a decaying player aimed at it.
     *
     * @param helper the gametest helper
     * @return the player
     */
    private static ServerPlayer decayerOverStone(GameTestHelper helper) {
        helper.setBlock(TARGET_POS.below(), Blocks.BEDROCK);
        helper.setBlock(TARGET_POS, Blocks.STONE);
        return decayer(helper);
    }

    /**
     * Streams decay every tick of a hold, aimed wherever the player looks that tick.
     *
     * @param helper the gametest helper
     * @param player the streaming player
     * @param from   the first tick of the hold
     * @param ticks  how many ticks it lasts
     */
    private static void hold(GameTestHelper helper, ServerPlayer player, int from, int ticks) {
        GooStreamPayload tick = GooStreamPayload.unplaned(GooTypes.id(GooTypes.ZOMBIE), ZOMBIE_DECAY.toString(),
                player.getEyePosition(), player.getEyePosition());
        for (int held = 0; held < ticks; held++) {
            helper.runAfterDelay(from + held, () -> GooStreamHandler.streamTick(player, tick));
        }
    }

    @SuppressWarnings("removal") // vanilla marks the mock server player helper for removal and names no replacement
    private static ServerPlayer decayer(GameTestHelper helper) {
        AbilityDefinition decay = AbilityRegistry.of(helper.getLevel()).getAbility(ZOMBIE_DECAY);
        helper.assertTrue(decay != null, ABILITY_REQUIRED);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        Vec3 stand = Vec3.atBottomCenterOf(helper.absolutePos(STAND_POS));
        player.setPos(stand.x, stand.y, stand.z);
        player.setYRot(FACING_EAST);
        player.setXRot(LOOKING_AT_BLOCK);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(GooItems.GOO_GLOVE.get()));
        player.getInventory().add(GooStacks.createForOutput(GooTypes.ZOMBIE, HELD_GOO * GooStacks.THOUSAND));
        KnownRecipes.teachRequires(player, decay);
        return player;
    }
}
