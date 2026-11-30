package com.mercuriusxeno.goo.gametest;

import com.mercuriusxeno.goo.Goo;
import com.mercuriusxeno.goo.ability.AbilityDefinition;
import com.mercuriusxeno.goo.ability.AbilityRegistry;
import com.mercuriusxeno.goo.ability.program.HealPulse;
import com.mercuriusxeno.goo.ability.program.LeafStep;
import com.mercuriusxeno.goo.ability.program.LeafSteps;
import com.mercuriusxeno.goo.block.ability.VolumeCellBlock;
import com.mercuriusxeno.goo.item.CanisterFluidContent;
import com.mercuriusxeno.goo.item.CanisterItem;
import com.mercuriusxeno.goo.item.GooSourceScanner;
import com.mercuriusxeno.goo.item.GooStacks;
import com.mercuriusxeno.goo.item.SprayerFlow;
import com.mercuriusxeno.goo.item.SprayerItem;
import com.mercuriusxeno.goo.item.SprayerNozzle;
import com.mercuriusxeno.goo.item.SprayerSetting;
import com.mercuriusxeno.goo.network.GooStreamHandler;
import com.mercuriusxeno.goo.network.SprayerSelectPayload;
import com.mercuriusxeno.goo.registry.GooAttachments;
import com.mercuriusxeno.goo.registry.GooBlocks;
import com.mercuriusxeno.goo.registry.GooItems;
import com.mercuriusxeno.goo.throwing.CoatRay;
import com.mercuriusxeno.goo.type.GooTypes;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Gametests for the sprayer's recipe: six gold ingots and a lever, three gold across the top, two
 * down the right side and the lever at the bottom middle, craft one sprayer
 * (decision sprayer-crafts-from-six-gold-ingots-and-a-lever).
 */
@RegistersGameTests
public final class SprayerTests {
    private static final String SPRAYER_CRAFTS = "sprayer_crafts_from_six_gold_ingots_and_a_lever";
    private static final int GRID_SIDE = 3;
    private static final String NOT_CRAFTED =
            "Six gold ingots and a lever in the caulk gun shape should craft one sprayer, but crafted ";
    private static final String SPRAYER_SPRAYS = "sprayer_sprays_the_residual_of_its_canisters_goo";
    private static final String SPRAYER_DRAINS = "sprayer_drains_its_own_canister_alone";
    private static final String NO_GOOP_AIMED_AT = "The cell over the floor block aimed at, %s, should hold Goop,"
            + " holds %s";
    private static final String DRAINED_WRONG = "The fitted canister should hold less than its %d mb of weird goo"
            + " and the spare canister all of it: fitted %d, spare %d";
    private static final String SPRAYER_SPRAYS_THE_PICK = "sprayer_sprays_the_type_picked_on_its_wheel";
    private static final String NO_SLICK_AIMED_AT = "The cell over the floor block aimed at, %s, should hold Slick,"
            + " holds %s";
    private static final String PICK_DRAINED_WRONG = "The canister should hold less than its %d mb of kinetic goo"
            + " and all %d mb of its weird goo: kinetic %d, weird %d";
    private static final String MISTER_LAYS_ONE_LAYER = "mister_lays_one_layer_and_no_more";
    private static final String MISTER_SPENDS_NOTHING = "mister_spends_nothing_on_covered_spots";
    private static final String MIST_LAID_NOTHING = "The mister should lay Goop on the bare floor, laid none";
    private static final String MIST_STACKED = "Every Goop cell the mister laid should hold one layer: %s";
    private static final String MIST_SPENT = "The first pass should spend weird goo and the second none: started %d,"
            + " after the first %d, after the second %d";
    /** The held ticks of a mister's pass over the floor. */
    private static final int MIST_TICKS = 40;
    /** The second pass's held ticks, its hold's first ticks drawing the same spots as the first pass's. */
    private static final int SECOND_MIST_TICKS = 20;
    /** Ticks between the two passes, past the gap a hold continues over, so the second starts a new hold. */
    private static final int BETWEEN_PASSES = 10;
    /** The kinetic goo the two-type canister holds, less than its weird goo, mB. */
    private static final int CANISTER_KINETIC = 300;
    /** The weird goo each canister starts with, mB. */
    private static final int CANISTER_WEIRD = 500;
    /** A hold long enough that every share of the cone has flown, the center one among them. */
    private static final int HOLD_TICKS = CoatRay.FAN_SHARES + 5;
    /** Ticks given the last drips to fall onto the floor. */
    private static final int FALL_TICKS = 40;
    private static final int FLOOR_SIDE = 8;
    private static final BlockPos STAND = new BlockPos(1, 1, 3);
    private static final float FACING_EAST = -90f;
    /** Pitched down so the look meets the floor a couple of blocks ahead. */
    private static final float DOWN_AT_THE_FLOOR = 45f;
    private static final double REACH = 8;
    private static final String SPRAYER_CASTS_FLAMES = "sprayer_casts_the_picked_flames";
    private static final String SPRAYED_FLAMES_PAY_FROM_THE_CANISTER = "sprayed_flames_pay_from_the_canister_alone";
    private static final String SPRAYER_HOLDS_FLAMES_BEHIND_ITS_RECIPE = "sprayer_holds_flames_behind_its_recipe";
    private static final Identifier BLAZE_FLAMES = Identifier.fromNamespaceAndPath(Goo.MODID, "blaze_flames");
    private static final String FLAMES_REQUIRED = "Ability registry must hold blaze_flames";
    private static final String PIG_UNLIT = "The pig in the sprayed Flames' cone should burn, burns no tick";
    private static final String FLAMES_PAID_WRONG = "The canister should hold less than its %d mb of blaze goo and"
            + " the inventory all its %d mb: canister %d, inventory %d";
    private static final String LOCKED_FLAMES_RAN = "Unlearned Flames should spend none of the canister's %d mb of"
            + " blaze goo and light no pig: canister %d, pig's fire ticks %d";
    private static final String SPRAYER_KEEPS_A_SPRAYABLE_KNOWN_PICK = "sprayer_keeps_a_sprayable_known_pick";
    private static final Identifier FROST_COLD = Identifier.fromNamespaceAndPath(Goo.MODID, "frost_cold");
    private static final String PICK_KEPT_WRONG = "The sprayer should keep the learned Flames at high flow after an"
            + " unlearned Cold pick, keeps %s";
    private static final String MEDIUM_FLOW_HEALS_TWICE_AS_OFTEN = "medium_flow_heals_twice_as_often_as_low";
    private static final Identifier JELLY_HEAL = Identifier.fromNamespaceAndPath(Goo.MODID, "jelly_heal");
    private static final String HEAL_REQUIRED = "Ability registry must hold jelly_heal";
    private static final String MEDIUM_HEALED_WRONG = "Medium flow should restore twice the health low flow does:"
            + " low %.2f, medium %.2f";
    private static final String MEDIUM_SPENT_WRONG = "Medium flow should spend twice the jelly goo low flow does:"
            + " low %d, medium %d";
    private static final String LINE_NOZZLE_FLATTENS_PETRIFY = "line_nozzle_flattens_petrifys_cone";
    private static final String JET_NOZZLE_CARRIES_PETRIFY = "jet_nozzle_carries_petrify_farther";
    private static final Identifier ROCK_PETRIFY = Identifier.fromNamespaceAndPath(Goo.MODID, "rock_petrify");
    private static final String PETRIFY_REQUIRED = "Ability registry must hold rock_petrify";
    private static final String LINE_STRUCK_WRONG = "Line should petrify the pig to the side and spare the pig over"
            + " the axis: side gauge %s, over gauge %s";
    private static final String JET_FELL_SHORT = "Jet should petrify the pig %.2f blocks out, past Petrify's %.2f"
            + " block range: gauge %s";
    /** The rock goo the canister holds, mB. */
    private static final int CANISTER_ROCK = 20_000;
    /** A hold long enough for Petrify to fill a struck pig's gauge some. */
    private static final int PETRIFY_TICKS = 10;
    /** Blocks ahead along the look the Line test's pigs stand. */
    private static final double LINE_AHEAD = 4;
    /** Blocks aside the side pig stands: past the round cone, inside the flattened one, inside the reach. */
    private static final double LINE_ASIDE = 3;
    /** Blocks over the axis the high pig's middle stands: inside the round cone, over the flattened one. */
    private static final double LINE_OVER = 0.75;
    /** The jelly goo the canister holds, mB: past what both holds spend. */
    private static final int CANISTER_JELLY = 20_000;
    /** A golem's health before the spray, far under its most. */
    private static final float HURT_GOLEM_HEALTH = 20f;
    private static final float HEALTH_TOLERANCE = 0.01f;
    /** The blaze goo the canister and the inventory each hold, mB. */
    private static final int CANISTER_BLAZE = 2000;
    /** A hold long enough for Flames' pulses to land on the pig. */
    private static final int FLAMES_TICKS = 20;
    /** How many blocks east of the player the pig stands. */
    private static final int PIG_AHEAD = 3;

    private SprayerTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, SPRAYER_CRAFTS, SprayerTests::sprayerCraftsFromSixGoldIngotsAndALever);
        GooTestFunctions.registerTest(registrar, SPRAYER_SPRAYS, SprayerTests::sprayerSpraysTheResidualOfItsCanistersGoo);
        GooTestFunctions.registerTest(registrar, SPRAYER_DRAINS, SprayerTests::sprayerDrainsItsOwnCanisterAlone);
        GooTestFunctions.registerTest(registrar, SPRAYER_SPRAYS_THE_PICK,
                SprayerTests::sprayerSpraysTheTypePickedOnItsWheel);
        GooTestFunctions.registerTest(registrar, MISTER_LAYS_ONE_LAYER, SprayerTests::misterLaysOneLayerAndNoMore);
        GooTestFunctions.registerTest(registrar, MISTER_SPENDS_NOTHING, SprayerTests::misterSpendsNothingOnCoveredSpots);
        GooTestFunctions.registerTest(registrar, SPRAYER_CASTS_FLAMES, SprayerTests::sprayerCastsThePickedFlames);
        GooTestFunctions.registerTest(registrar, SPRAYED_FLAMES_PAY_FROM_THE_CANISTER,
                SprayerTests::sprayedFlamesPayFromTheCanisterAlone);
        GooTestFunctions.registerTest(registrar, SPRAYER_HOLDS_FLAMES_BEHIND_ITS_RECIPE,
                SprayerTests::sprayerHoldsFlamesBehindItsRecipe);
        GooTestFunctions.registerTest(registrar, SPRAYER_KEEPS_A_SPRAYABLE_KNOWN_PICK,
                SprayerTests::sprayerKeepsASprayableKnownPick);
        GooTestFunctions.registerTest(registrar, MEDIUM_FLOW_HEALS_TWICE_AS_OFTEN,
                SprayerTests::mediumFlowHealsTwiceAsOftenAsLow);
        GooTestFunctions.registerTest(registrar, LINE_NOZZLE_FLATTENS_PETRIFY,
                SprayerTests::lineNozzleFlattensPetrifysCone);
        GooTestFunctions.registerTest(registrar, JET_NOZZLE_CARRIES_PETRIFY, SprayerTests::jetNozzleCarriesPetrifyFarther);
    }

    /**
     * Petrify sprayed through the Line nozzle along a level look: a pig off to the side past Petrify's own round cone
     * fills its gauge, and a pig just over the axis, inside the round cone and over the flattened one, keeps its
     * gauge empty.
     * decision nozzles-scale-a-sprayed-abilitys-cone-and-reach
     *
     * @param helper the gametest helper
     */
    public static void lineNozzleFlattensPetrifysCone(GameTestHelper helper) {
        ServerPlayer player = petrifySprayer(helper, SprayerNozzle.LINE);
        Vec3 eye = player.getEyePosition();
        Mob side = floatingPigCenteredAt(helper, eye.add(LINE_AHEAD, 0, LINE_ASIDE));
        Mob high = floatingPigCenteredAt(helper, eye.add(LINE_AHEAD, LINE_OVER, 0));
        player.lookAt(EntityAnchorArgument.Anchor.EYES, eye.add(1, 0, 0));
        holdTheSprayerFor(helper, player, 1, PETRIFY_TICKS);
        helper.runAfterDelay(PETRIFY_TICKS + 1, () -> {
            float sideGauge = side.getData(GooAttachments.PETRIFICATION).gauge();
            float highGauge = high.getData(GooAttachments.PETRIFICATION).gauge();
            helper.getLevel().getServer().getPlayerList().remove(player);
            helper.assertTrue(sideGauge > 0 && highGauge == 0, String.format(LINE_STRUCK_WRONG, sideGauge, highGauge));
            helper.succeed();
        });
    }

    /**
     * Petrify sprayed through the Jet nozzle at a pig on the axis past Petrify's own range and inside that range
     * times Jet's reach multiple: the pig's gauge fills.
     * decision nozzles-scale-a-sprayed-abilitys-cone-and-reach
     *
     * @param helper the gametest helper
     */
    public static void jetNozzleCarriesPetrifyFarther(GameTestHelper helper) {
        AbilityDefinition petrify = AbilityRegistry.of(helper.getLevel()).getAbility(ROCK_PETRIFY);
        helper.assertTrue(petrify != null, PETRIFY_REQUIRED);
        double range = petrify.delivery().range();
        double between = (range + range * SprayerNozzle.JET.reachScale()) / 2;
        ServerPlayer player = petrifySprayer(helper, SprayerNozzle.JET);
        Vec3 eye = player.getEyePosition();
        Mob far = floatingPigCenteredAt(helper, eye.add(between, 0, 0));
        player.lookAt(EntityAnchorArgument.Anchor.EYES, far.getBoundingBox().getCenter());
        holdTheSprayerFor(helper, player, 1, PETRIFY_TICKS);
        helper.runAfterDelay(PETRIFY_TICKS + 1, () -> {
            float gauge = far.getData(GooAttachments.PETRIFICATION).gauge();
            helper.getLevel().getServer().getPlayerList().remove(player);
            helper.assertTrue(gauge > 0, String.format(JET_FELL_SHORT, between, range, gauge));
            helper.succeed();
        });
    }

    /**
     * A mock player who knows Petrify, holding a sprayer whose canister holds rock goo, Petrify picked under a
     * nozzle at the middle flow, the floor cleared so nothing stands in the cone.
     *
     * @param helper the gametest helper
     * @param nozzle the nozzle picked
     * @return the player
     */
    private static ServerPlayer petrifySprayer(GameTestHelper helper, SprayerNozzle nozzle) {
        ServerPlayer player = sprayerOverAFloor(helper);
        ItemStack canister = new ItemStack(GooItems.CANISTER.get());
        CanisterItem.addGoo(canister, GooTypes.ROCK, CANISTER_ROCK);
        SprayerItem.fitCanister(player.getMainHandItem(), canister);
        SprayerItem.keepSetting(player.getMainHandItem(), new SprayerSetting(Optional.of(GooTypes.ROCK),
                Optional.of(ROCK_PETRIFY), SprayerFlow.MEDIUM, nozzle));
        AbilityDefinition petrify = AbilityRegistry.of(helper.getLevel()).getAbility(ROCK_PETRIFY);
        helper.assertTrue(petrify != null, PETRIFY_REQUIRED);
        KnownRecipes.teachRequires(player, petrify);
        return player;
    }

    /**
     * A pig held still and floating with its middle at a point.
     *
     * @param helper the gametest helper
     * @param middle where the pig's middle stands, absolute
     * @return the pig
     */
    private static Mob floatingPigCenteredAt(GameTestHelper helper, Vec3 middle) {
        Mob pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, STAND);
        pig.setNoGravity(true);
        pig.setPos(middle.x, middle.y - pig.getBbHeight() / 2, middle.z);
        return pig;
    }

    /**
     * Heal sprayed at a hurt golem for one pulse interval at low flow, then at a second hurt golem for as long at
     * medium flow: medium restores twice the health low does, each pulse its coded amount, and spends twice the
     * jelly goo from the canister, each pulse paying for itself.
     * decision flow-halves-a-sprayed-abilitys-interval-each-step
     *
     * @param helper the gametest helper
     */
    public static void mediumFlowHealsTwiceAsOftenAsLow(GameTestHelper helper) {
        ServerPlayer player = healSprayer(helper, SprayerFlow.LOW);
        float[] restored = new float[2];
        int[] spent = new int[2];
        int interval = healIntervalOf(helper);
        Mob first = hurtGolemInTheCone(helper, player);
        int[] before = {fittedJelly(player)};
        holdTheSprayerFor(helper, player, 1, interval);
        int secondStart = interval + BETWEEN_PASSES;
        Mob[] second = new Mob[1];
        helper.runAfterDelay(secondStart - 1, () -> {
            restored[0] = first.getHealth() - HURT_GOLEM_HEALTH;
            spent[0] = before[0] - fittedJelly(player);
            first.discard();
            SprayerItem.keepSetting(player.getMainHandItem(), healSetting(SprayerFlow.MEDIUM));
            second[0] = hurtGolemInTheCone(helper, player);
            before[0] = fittedJelly(player);
        });
        holdTheSprayerFor(helper, player, secondStart, interval);
        helper.runAfterDelay(secondStart + interval + 1, () -> {
            restored[1] = second[0].getHealth() - HURT_GOLEM_HEALTH;
            spent[1] = before[0] - fittedJelly(player);
            helper.getLevel().getServer().getPlayerList().remove(player);
            helper.assertTrue(restored[0] > 0 && Math.abs(restored[1] - 2 * restored[0]) < HEALTH_TOLERANCE,
                    String.format(MEDIUM_HEALED_WRONG, restored[0], restored[1]));
            helper.assertTrue(spent[0] > 0 && spent[1] == 2 * spent[0],
                    String.format(MEDIUM_SPENT_WRONG, spent[0], spent[1]));
            helper.succeed();
        });
    }

    private static ServerPlayer healSprayer(GameTestHelper helper, SprayerFlow flow) {
        ServerPlayer player = sprayerOverAFloor(helper);
        ItemStack canister = new ItemStack(GooItems.CANISTER.get());
        CanisterItem.addGoo(canister, GooTypes.JELLY, CANISTER_JELLY);
        SprayerItem.fitCanister(player.getMainHandItem(), canister);
        SprayerItem.keepSetting(player.getMainHandItem(), healSetting(flow));
        return player;
    }

    private static SprayerSetting healSetting(SprayerFlow flow) {
        return new SprayerSetting(Optional.of(GooTypes.JELLY), Optional.of(JELLY_HEAL), flow, SprayerNozzle.SPRAY);
    }

    /**
     * The ticks between Heal's pulses, read from its loaded heal step.
     *
     * @param helper the gametest helper
     * @return the pulse interval, in ticks
     */
    private static int healIntervalOf(GameTestHelper helper) {
        AbilityDefinition heal = AbilityRegistry.of(helper.getLevel()).getAbility(JELLY_HEAL);
        helper.assertTrue(heal != null, HEAL_REQUIRED);
        return heal.behaviors().stream()
                .filter(step -> step instanceof LeafStep<?> leaf && leaf.leaf() == LeafSteps.HEAL)
                .map(step -> ((HealPulse) ((LeafStep<?>) step).params()).every())
                .findFirst().orElseThrow();
    }

    /**
     * An iron golem held still a few blocks ahead of the player at low health, the player looking at its middle.
     *
     * @param helper the gametest helper
     * @param player the spraying player
     * @return the golem
     */
    private static Mob hurtGolemInTheCone(GameTestHelper helper, ServerPlayer player) {
        Mob golem = helper.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, STAND.east(PIG_AHEAD));
        golem.setHealth(HURT_GOLEM_HEALTH);
        player.lookAt(EntityAnchorArgument.Anchor.EYES, golem.getBoundingBox().getCenter());
        return golem;
    }

    private static int fittedJelly(ServerPlayer player) {
        return CanisterItem.getFluidContent(SprayerItem.fittedCanister(player.getMainHandItem()))
                .volumeOf(GooTypes.JELLY);
    }

    /**
     * A player who knows Flames and not Cold picks Flames on the sprayer's wheel, then Cold: the sprayer keeps
     * Flames, since the server writes only a pick the sprayer sprays and the player knows.
     * decision sprayer-wheel-keeps-ability-petals-around-an-inner-wheel
     * decision if-it-sprays-the-sprayer-sprays-it
     *
     * @param helper the gametest helper
     */
    public static void sprayerKeepsASprayableKnownPick(GameTestHelper helper) {
        ServerPlayer player = flamesSprayer(helper, true);
        SprayerSelectPayload.keepOnTheHeldSprayer(player, new SprayerSelectPayload(GooTypes.id(GooTypes.BLAZE),
                BLAZE_FLAMES.toString(), SprayerFlow.HIGH, SprayerNozzle.SPRAY));
        SprayerSelectPayload.keepOnTheHeldSprayer(player, new SprayerSelectPayload(GooTypes.id(GooTypes.FROST),
                FROST_COLD.toString(), SprayerFlow.LOW, SprayerNozzle.JET));
        SprayerSetting kept = SprayerItem.settingOf(player.getMainHandItem());
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.assertTrue(kept.pickedAbility().equals(Optional.of(BLAZE_FLAMES)) && kept.flow() == SprayerFlow.HIGH,
                String.format(PICK_KEPT_WRONG, kept));
        helper.succeed();
    }

    /**
     * A player who knows Flames holds a sprayer whose canister holds blaze goo and whose wheel picked Flames: the
     * pig standing in the cone burns.
     * decision if-it-sprays-the-sprayer-sprays-it
     *
     * @param helper the gametest helper
     */
    public static void sprayerCastsThePickedFlames(GameTestHelper helper) {
        ServerPlayer player = flamesSprayer(helper, true);
        Mob pig = pigInTheCone(helper, player);
        holdTheSprayerFor(helper, player, 1, FLAMES_TICKS);
        helper.runAfterDelay(FLAMES_TICKS + 1, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            helper.assertTrue(pig.getRemainingFireTicks() > 0, PIG_UNLIT);
            helper.succeed();
        });
    }

    /**
     * Flames sprayed from the sprayer pays from its canister alone: the canister's blaze goo falls and the blaze
     * goo the inventory carries stays as it stood.
     * decision sprayed-ability-pays-from-the-canister-alone
     *
     * @param helper the gametest helper
     */
    public static void sprayedFlamesPayFromTheCanisterAlone(GameTestHelper helper) {
        ServerPlayer player = flamesSprayer(helper, true);
        player.getInventory().add(GooStacks.createForOutput(GooTypes.BLAZE, CANISTER_BLAZE));
        int carried = inventoryBlaze(player);
        Mob pig = pigInTheCone(helper, player);
        holdTheSprayerFor(helper, player, 1, FLAMES_TICKS);
        helper.runAfterDelay(FLAMES_TICKS + 1, () -> {
            int canister = fittedBlaze(player);
            int inventory = inventoryBlaze(player);
            helper.getLevel().getServer().getPlayerList().remove(player);
            helper.assertTrue(pig.getRemainingFireTicks() > 0, PIG_UNLIT);
            helper.assertTrue(canister < CANISTER_BLAZE && inventory == carried,
                    String.format(FLAMES_PAID_WRONG, CANISTER_BLAZE, carried, canister, inventory));
            helper.succeed();
        });
    }

    /**
     * A player who has not learned Flames' recipe picks Flames on the sprayer: the hold spends no blaze goo and the
     * pig in the cone stays unlit.
     * decision if-it-sprays-the-sprayer-sprays-it: each keeps its recipe lock on the sprayer as on the glove
     *
     * @param helper the gametest helper
     */
    public static void sprayerHoldsFlamesBehindItsRecipe(GameTestHelper helper) {
        ServerPlayer player = flamesSprayer(helper, false);
        Mob pig = pigInTheCone(helper, player);
        holdTheSprayerFor(helper, player, 1, FLAMES_TICKS);
        helper.runAfterDelay(FLAMES_TICKS + 1, () -> {
            int canister = fittedBlaze(player);
            helper.getLevel().getServer().getPlayerList().remove(player);
            helper.assertTrue(canister == CANISTER_BLAZE && pig.getRemainingFireTicks() == 0,
                    String.format(LOCKED_FLAMES_RAN, CANISTER_BLAZE, canister, pig.getRemainingFireTicks()));
            helper.succeed();
        });
    }

    /**
     * A mock player on a stone floor holding a sprayer whose canister holds blaze goo and whose wheel picked Flames.
     *
     * @param helper  the gametest helper
     * @param learned whether the player has learned Flames' recipe
     * @return the player
     */
    private static ServerPlayer flamesSprayer(GameTestHelper helper, boolean learned) {
        ServerPlayer player = sprayerOverAFloor(helper);
        ItemStack canister = new ItemStack(GooItems.CANISTER.get());
        CanisterItem.addGoo(canister, GooTypes.BLAZE, CANISTER_BLAZE);
        SprayerItem.fitCanister(player.getMainHandItem(), canister);
        SprayerItem.keepSetting(player.getMainHandItem(), new SprayerSetting(Optional.of(GooTypes.BLAZE),
                Optional.of(BLAZE_FLAMES), SprayerFlow.MEDIUM, SprayerNozzle.SPRAY));
        if (learned) {
            AbilityDefinition flames = AbilityRegistry.of(helper.getLevel()).getAbility(BLAZE_FLAMES);
            helper.assertTrue(flames != null, FLAMES_REQUIRED);
            KnownRecipes.teachRequires(player, flames);
        }
        return player;
    }

    /**
     * A pig held still a few blocks ahead of the player, the player looking at its middle.
     *
     * @param helper the gametest helper
     * @param player the spraying player
     * @return the pig
     */
    private static Mob pigInTheCone(GameTestHelper helper, ServerPlayer player) {
        Mob pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, STAND.east(PIG_AHEAD));
        player.lookAt(EntityAnchorArgument.Anchor.EYES, pig.getBoundingBox().getCenter());
        return pig;
    }

    private static int fittedBlaze(ServerPlayer player) {
        return CanisterItem.getFluidContent(SprayerItem.fittedCanister(player.getMainHandItem()))
                .volumeOf(GooTypes.BLAZE);
    }

    private static int inventoryBlaze(ServerPlayer player) {
        return GooSourceScanner.aggregateAvailable(player).getOrDefault(GooTypes.BLAZE, 0);
    }

    /**
     * A player holding the sprayer, its canister filled with weird goo and nothing learned, holds its use down
     * aimed at a stone floor: once the drips have fallen, Goop stands in the floor block aimed at.
     * decision spray-item-sprays-residuals-beside-the-glove
     *
     * @param helper the gametest helper
     */
    public static void sprayerSpraysTheResidualOfItsCanistersGoo(GameTestHelper helper) {
        ServerPlayer sprayer = sprayerOverAFloor(helper);
        BlockPos aimed = cellAimedAt(helper, sprayer);
        holdTheSprayer(helper, sprayer);
        helper.runAfterDelay(HOLD_TICKS + FALL_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(sprayer);
            int layers = VolumeCellBlock.layersOf(helper.getLevel().getBlockState(aimed));
            helper.assertTrue(helper.getLevel().getBlockState(aimed).is(GooBlocks.SLIME_COAT.get()) && layers >= 1,
                    String.format(NO_GOOP_AIMED_AT, aimed, helper.getLevel().getBlockState(aimed)));
            helper.succeed();
        });
    }

    /**
     * The sprayer pays for the Goop it lays from its fitted canister alone: the fitted canister holds less weird
     * goo after the spray, and a second canister of weird goo in the inventory holds what it held.
     * decision sprayer-holds-a-canister-sideways-like-a-caulk-gun
     *
     * @param helper the gametest helper
     */
    public static void sprayerDrainsItsOwnCanisterAlone(GameTestHelper helper) {
        ServerPlayer sprayer = sprayerOverAFloor(helper);
        ItemStack spare = weirdCanister();
        sprayer.getInventory().add(spare);
        BlockPos aimed = cellAimedAt(helper, sprayer);
        holdTheSprayer(helper, sprayer);
        helper.runAfterDelay(HOLD_TICKS + FALL_TICKS, () -> {
            int fitted = CanisterItem.getFluidContent(SprayerItem.fittedCanister(sprayer.getMainHandItem()))
                    .volumeOf(GooTypes.WEIRD);
            int other = spareCanisterWeird(sprayer);
            int layers = VolumeCellBlock.layersOf(helper.getLevel().getBlockState(aimed));
            helper.getLevel().getServer().getPlayerList().remove(sprayer);
            helper.assertTrue(layers >= 1, String.format(NO_GOOP_AIMED_AT, aimed, layers));
            helper.assertTrue(fitted < CANISTER_WEIRD && other == CANISTER_WEIRD,
                    String.format(DRAINED_WRONG, CANISTER_WEIRD, fitted, other));
            helper.succeed();
        });
    }

    /**
     * A sprayer whose canister holds more weird goo than kinetic goo, kinetic picked on its wheel through the
     * sprayer's select handler: it lays Slick at the floor block aimed at and drains kinetic goo, its weird goo
     * untouched.
     * decision sprayer-wheel-picks-nozzle-flow-and-goo-type
     *
     * @param helper the gametest helper
     */
    public static void sprayerSpraysTheTypePickedOnItsWheel(GameTestHelper helper) {
        ServerPlayer sprayer = sprayerOverAFloor(helper);
        ItemStack canister = weirdCanister();
        CanisterItem.addGoo(canister, GooTypes.KINETIC, CANISTER_KINETIC);
        SprayerItem.fitCanister(sprayer.getMainHandItem(), canister);
        SprayerSelectPayload.keepOnTheHeldSprayer(sprayer,
                new SprayerSelectPayload(GooTypes.id(GooTypes.KINETIC), SprayerFlow.MEDIUM, SprayerNozzle.SPRAY));
        BlockPos aimed = cellAimedAt(helper, sprayer);
        holdTheSprayer(helper, sprayer);
        helper.runAfterDelay(HOLD_TICKS + FALL_TICKS, () -> {
            CanisterFluidContent left = CanisterItem.getFluidContent(
                    SprayerItem.fittedCanister(sprayer.getMainHandItem()));
            helper.getLevel().getServer().getPlayerList().remove(sprayer);
            BlockState cell = helper.getLevel().getBlockState(aimed);
            helper.assertTrue(cell.is(GooBlocks.KINETIC_SLICK.get()) && VolumeCellBlock.layersOf(cell) >= 1,
                    String.format(NO_SLICK_AIMED_AT, aimed, cell));
            int kinetic = left.volumeOf(GooTypes.KINETIC);
            int weird = left.volumeOf(GooTypes.WEIRD);
            helper.assertTrue(kinetic < CANISTER_KINETIC && weird == CANISTER_WEIRD,
                    String.format(PICK_DRAINED_WRONG, CANISTER_KINETIC, CANISTER_WEIRD, kinetic, weird));
            helper.succeed();
        });
    }

    /**
     * With the mister picked, a sprayer held over a bare stone floor for forty ticks lays Goop on the floor, every
     * cell of it one layer, however often the mist passes over it.
     * decision mister-nozzle-applies-one-layer-at-most
     * decision mister-draws-mist-and-lays-one-layer-on-bare-spots
     *
     * @param helper the gametest helper
     */
    public static void misterLaysOneLayerAndNoMore(GameTestHelper helper) {
        ServerPlayer sprayer = misterOverAFloor(helper);
        holdTheSprayerFor(helper, sprayer, 1, MIST_TICKS);
        helper.runAfterDelay(MIST_TICKS + FALL_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(sprayer);
            List<Integer> layers = goopLayersOnTheFloor(helper);
            helper.assertTrue(!layers.isEmpty(), MIST_LAID_NOTHING);
            helper.assertTrue(layers.stream().allMatch(layer -> layer == 1), String.format(MIST_STACKED, layers));
            helper.succeed();
        });
    }

    /**
     * The mister spends only for the layers it lays: a first pass over a bare floor spends weird goo, and a second
     * pass whose hold draws the same spots, every one already holding its layer, spends none.
     * decision mister-draws-mist-and-lays-one-layer-on-bare-spots
     *
     * @param helper the gametest helper
     */
    public static void misterSpendsNothingOnCoveredSpots(GameTestHelper helper) {
        ServerPlayer sprayer = misterOverAFloor(helper);
        int[] held = new int[3];
        held[0] = fittedWeird(sprayer);
        holdTheSprayerFor(helper, sprayer, 1, SECOND_MIST_TICKS);
        int secondStart = SECOND_MIST_TICKS + BETWEEN_PASSES;
        helper.runAfterDelay(secondStart, () -> held[1] = fittedWeird(sprayer));
        holdTheSprayerFor(helper, sprayer, secondStart + 1, SECOND_MIST_TICKS);
        helper.runAfterDelay(secondStart + SECOND_MIST_TICKS + 1, () -> {
            held[2] = fittedWeird(sprayer);
            helper.getLevel().getServer().getPlayerList().remove(sprayer);
            helper.assertTrue(held[1] < held[0] && held[2] == held[1],
                    String.format(MIST_SPENT, held[0], held[1], held[2]));
            helper.succeed();
        });
    }

    private static ServerPlayer misterOverAFloor(GameTestHelper helper) {
        ServerPlayer sprayer = sprayerOverAFloor(helper);
        SprayerSelectPayload.keepOnTheHeldSprayer(sprayer, new SprayerSelectPayload("", SprayerFlow.MEDIUM,
                SprayerNozzle.MIST));
        return sprayer;
    }

    private static int fittedWeird(ServerPlayer player) {
        return CanisterItem.getFluidContent(SprayerItem.fittedCanister(player.getMainHandItem()))
                .volumeOf(GooTypes.WEIRD);
    }

    /**
     * The layers of every Goop cell standing over the stone floor.
     *
     * @param helper the gametest helper
     * @return each cell's layers
     */
    private static List<Integer> goopLayersOnTheFloor(GameTestHelper helper) {
        List<Integer> layers = new java.util.ArrayList<>();
        for (int east = 0; east < FLOOR_SIDE; east++) {
            for (int south = 0; south < FLOOR_SIDE; south++) {
                BlockState cell = helper.getBlockState(new BlockPos(east, 1, south));
                if (cell.is(GooBlocks.SLIME_COAT.get())) {
                    layers.add(VolumeCellBlock.layersOf(cell));
                }
            }
        }
        return layers;
    }

    /**
     * Runs the sprayer's held tick every tick from a delay for a count of ticks.
     *
     * @param helper the gametest helper
     * @param player the spraying player
     * @param first  the delay of the first tick
     * @param ticks  how many ticks
     */
    private static void holdTheSprayerFor(GameTestHelper helper, ServerPlayer player, int first, int ticks) {
        for (int tick = first; tick < first + ticks; tick++) {
            helper.runAfterDelay(tick, () -> GooStreamHandler.sprayerTick(player, player.getEyePosition()));
        }
    }

    /**
     * A mock player standing on a stone floor, pitched down at it, holding a sprayer whose canister holds weird
     * goo, and holding no glove, no goo and no learned recipe.
     *
     * @param helper the gametest helper
     * @return the player
     */
    @SuppressWarnings("removal") // vanilla marks the mock server player helper for removal and names no replacement
    private static ServerPlayer sprayerOverAFloor(GameTestHelper helper) {
        for (int east = 0; east < FLOOR_SIDE; east++) {
            for (int south = 0; south < FLOOR_SIDE; south++) {
                helper.setBlock(new BlockPos(east, 0, south), Blocks.STONE);
            }
        }
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        Vec3 feet = Vec3.atBottomCenterOf(helper.absolutePos(STAND));
        player.setPos(feet.x, feet.y, feet.z);
        player.setYRot(FACING_EAST);
        player.setXRot(DOWN_AT_THE_FLOOR);
        ItemStack sprayer = new ItemStack(GooItems.SPRAYER.get());
        SprayerItem.fitCanister(sprayer, weirdCanister());
        player.setItemInHand(InteractionHand.MAIN_HAND, sprayer);
        return player;
    }

    private static ItemStack weirdCanister() {
        ItemStack canister = new ItemStack(GooItems.CANISTER.get());
        CanisterItem.addGoo(canister, GooTypes.WEIRD, CANISTER_WEIRD);
        return canister;
    }

    private static int spareCanisterWeird(ServerPlayer player) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(GooItems.CANISTER.get())) {
                return CanisterItem.getFluidContent(stack).volumeOf(GooTypes.WEIRD);
            }
        }
        return 0;
    }

    /**
     * The open cell over the floor block the player's look meets.
     *
     * @param helper the gametest helper
     * @param player the player
     * @return the cell, absolute
     */
    private static BlockPos cellAimedAt(GameTestHelper helper, ServerPlayer player) {
        Vec3 eye = player.getEyePosition();
        BlockHitResult hit = helper.getLevel().clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(REACH)),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        return hit.getBlockPos().relative(hit.getDirection());
    }

    /**
     * Runs the sprayer's held tick through GooStreamHandler every tick of a hold, the drips leaving the eye.
     *
     * @param helper the gametest helper
     * @param player the spraying player
     */
    private static void holdTheSprayer(GameTestHelper helper, ServerPlayer player) {
        for (int held = 1; held <= HOLD_TICKS; held++) {
            helper.runAfterDelay(held, () -> GooStreamHandler.sprayerTick(player, player.getEyePosition()));
        }
    }

    /**
     * The recipe manager, handed the sprayer's grid, answers one sprayer.
     *
     * @param helper the gametest helper
     */
    public static void sprayerCraftsFromSixGoldIngotsAndALever(GameTestHelper helper) {
        ItemStack gold = new ItemStack(Items.GOLD_INGOT);
        ItemStack lever = new ItemStack(Items.LEVER);
        CraftingInput grid = CraftingInput.of(GRID_SIDE, GRID_SIDE, List.of(
                gold, gold, gold,
                ItemStack.EMPTY, ItemStack.EMPTY, gold,
                ItemStack.EMPTY, lever, gold));
        ServerLevel level = helper.getLevel();
        ItemStack crafted = level.recipeAccess().getRecipeFor(RecipeType.CRAFTING, grid, level)
                .map(holder -> holder.value().assemble(grid))
                .orElse(ItemStack.EMPTY);
        helper.assertTrue(crafted.is(GooItems.SPRAYER.get()) && crafted.getCount() == 1, NOT_CRAFTED + crafted);
        helper.succeed();
    }
}
