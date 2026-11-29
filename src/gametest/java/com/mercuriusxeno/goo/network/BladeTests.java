package com.mercuriusxeno.goo.network;

import com.mercuriusxeno.goo.Goo;
import com.mercuriusxeno.goo.ability.AbilityDefinition;
import com.mercuriusxeno.goo.ability.AbilityRegistry;
import com.mercuriusxeno.goo.ability.program.BladeStep;
import com.mercuriusxeno.goo.gametest.GooTestFunctions;
import com.mercuriusxeno.goo.gametest.KnownRecipes;
import com.mercuriusxeno.goo.gametest.RegistersGameTests;
import com.mercuriusxeno.goo.ability.GloveSelection;
import com.mercuriusxeno.goo.item.GooGloveItem;
import com.mercuriusxeno.goo.item.GooSourceScanner;
import com.mercuriusxeno.goo.item.GooStacks;
import com.mercuriusxeno.goo.registry.GooItems;
import com.mercuriusxeno.goo.registry.GooServerState;
import com.mercuriusxeno.goo.type.GooTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * Gametests for Osseous's Blade: a player holding right click through Blade's form time holds a bone shotel, each
 * strike landed with it hurts the mob and drains the shotel's per-strike Osseous, and a strike with too little
 * Osseous left dissolves the shotel. The shotel lives in the hand that formed it: a slot switch or the player's death
 * dissolves it, a hit with another item lands as that item's, and an off-hand shotel strikes from an empty main hand.
 * decision blade-forms-a-bone-shotel-in-hand
 * decision blade-dissolves-when-it-leaves-the-hand
 */
@RegistersGameTests
public final class BladeTests {
    private static final String BLADE_STRIKE_DRAINS_OSSEOUS_AND_HURTS_A_COW =
            "blade_strike_drains_osseous_and_hurts_a_cow";
    private static final String BLADE_DISSOLVES_ON_A_STRIKE_SHORT_OF_OSSEOUS =
            "blade_dissolves_on_a_strike_short_of_osseous";
    private static final String BLADE_REFUSES_ANOTHER_CAST_WHILE_IT_STANDS =
            "blade_refuses_another_cast_while_it_stands";
    private static final String BLADE_DISSOLVES_ON_THE_NEXT_RIGHT_CLICK = "blade_dissolves_on_the_next_right_click";
    private static final String BLADE_DISSOLVES_ON_A_SLOT_SWITCH = "blade_dissolves_on_a_slot_switch";
    private static final String BLADE_DISSOLVES_ON_DEATH = "blade_dissolves_on_death";
    private static final String BLADE_SPARES_A_HIT_WITH_ANOTHER_ITEM = "blade_spares_a_hit_with_another_item";
    private static final String BLADE_IN_THE_OFF_HAND_STRIKES_BARE_HANDED = "blade_in_the_off_hand_strikes_bare_handed";
    private static final String BLADE_STAYS_WHILE_ITS_GOO_STAYS_IN_HAND = "blade_stays_while_its_goo_stays_in_hand";
    private static final String BLADE_SWEEPS_LIKE_A_SWORD = "blade_sweeps_like_a_sword";
    private static final String BLADE_SWEEPS_ONLY_WHERE_A_SWORD_WOULD = "blade_sweeps_only_where_a_sword_would";
    private static final String BLADE_SHORT_OF_OSSEOUS_SWEEPS_NOTHING = "blade_short_of_osseous_sweeps_nothing";
    /** The mB of raw Osseous the bare hand casts Blade from, enough for several strikes. */
    private static final int RAW_GOO = 2_000;
    /** The most player ticks a strike waits for the attack strength to fill. */
    private static final int MOST_TICKS_TO_FULL_STRENGTH = 100;
    /** The partial tick vanilla reads the attack strength at. */
    private static final float ATTACK_PARTIAL_TICK = 0.5f;
    /** The health two losses may differ by and still read the same, against float rounding. */
    private static final float SAME_LOSS = 1.0e-4f;

    private static final Identifier OSSEOUS_BLADE = Identifier.fromNamespaceAndPath(Goo.MODID, "osseous_blade");
    private static final Identifier OSSEOUS_SPEAR = Identifier.fromNamespaceAndPath(Goo.MODID, "osseous_spear");
    private static final BlockPos COW_POS = new BlockPos(1, 1, 2);
    private static final BlockPos CONTROL_COW_POS = new BlockPos(3, 1, 2);
    /** Beside COW_POS, inside the sweep box vanilla inflates around the struck cow. */
    private static final BlockPos BESIDE_COW_POS = new BlockPos(2, 1, 2);
    private static final int LAST_HOTBAR_SLOT = Inventory.getSelectionSize() - 1;

    private static final String NOT_LATCHED = "Blade held through its form time should latch a shotel";
    private static final String NOT_HURT = "A shotel strike should hurt the cow: health %s before, %s after";
    private static final String NOT_DRAINED = "A shotel strike should drain %d Osseous: %d before, %d after";
    private static final String STILL_STANDS = "A strike with %d Osseous, under the drain %d, should dissolve the"
            + " shotel";
    private static final String CAST_ANOTHER = "A hand holding the shotel should cast nothing else: Spear's hold"
            + " began %s";
    private static final String STANDS_PAST_THE_CLICK = "Blade's next right click should dissolve the shotel, and"
            + " it stands";
    private static final String STANDS_PAST_THE_SWITCH = "A slot switch moving the glove out of the main hand"
            + " should dissolve the shotel, and it stands";
    private static final String STANDS_PAST_DEATH = "The player's death should dissolve the shotel, and it stands";
    private static final String STRUCK_AS_THE_SHOTEL = "A hit with the %s should land as its own hit: the cow lost %s,"
            + " the same hit with no shotel %s";
    private static final String DRAINED_BY_ANOTHER_ITEM = "A hit with the %s should drain no Osseous: %d before, %d"
            + " after";
    private static final String DISSOLVED_BY_ANOTHER_ITEM = "A hit with a sword beside an off-hand shotel should leave"
            + " the shotel standing";
    private static final String OFF_HAND_MISSED = "A strike from an off-hand shotel with the main hand empty should"
            + " hurt the cow";
    private static final String GONE_ON_A_SCROLL = "A main-hand hotbar scroll onto another glove should leave the"
            + " off-hand shotel formed";
    private static final String GONE_WITH_ITS_GOO_IN_HAND = "A glove taken up in the off hand should leave a shotel"
            + " formed from main-hand goo standing, the goo still in hand";
    private static final String STRUCK_LOSS = "The struck cow should lose the shotel's damage %s, and lost %s";
    private static final String SWEPT_LOSS = "The cow beside should lose vanilla's sweep damage %s, and lost %s";
    private static final String DRAINED_PER_SWEEP = "A sweeping strike should drain %d Osseous once: %d before, %d"
            + " after";
    private static final String SWEPT_UNDER_STRENGTH = "A strike under full attack strength should sweep no cow: the"
            + " cow beside lost %s";
    private static final String STRUCK_UNDER_STRENGTH = "A strike under full attack strength should still hurt the"
            + " struck cow";
    private static final String SWEPT_SHORT_OF_OSSEOUS = "A strike short of Osseous should sweep no cow: the cow beside"
            + " lost %s";
    private static final String STANDS_SHORT_OF_OSSEOUS = "A full-strength strike short of Osseous should dissolve the"
            + " shotel, and it stands";

    private BladeTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, BLADE_STRIKE_DRAINS_OSSEOUS_AND_HURTS_A_COW,
                BladeTests::bladeStrikeDrainsOsseousAndHurtsACow);
        GooTestFunctions.registerTest(registrar, BLADE_DISSOLVES_ON_A_STRIKE_SHORT_OF_OSSEOUS,
                BladeTests::bladeDissolvesOnAStrikeShortOfOsseous);
        GooTestFunctions.registerTest(registrar, BLADE_REFUSES_ANOTHER_CAST_WHILE_IT_STANDS,
                BladeTests::bladeRefusesAnotherCastWhileItStands);
        GooTestFunctions.registerTest(registrar, BLADE_DISSOLVES_ON_THE_NEXT_RIGHT_CLICK,
                BladeTests::bladeDissolvesOnTheNextRightClick);
        GooTestFunctions.registerTest(registrar, BLADE_DISSOLVES_ON_A_SLOT_SWITCH,
                BladeTests::bladeDissolvesOnASlotSwitch);
        GooTestFunctions.registerTest(registrar, BLADE_DISSOLVES_ON_DEATH, BladeTests::bladeDissolvesOnDeath);
        GooTestFunctions.registerTest(registrar, BLADE_SPARES_A_HIT_WITH_ANOTHER_ITEM,
                BladeTests::bladeSparesAHitWithAnotherItem);
        GooTestFunctions.registerTest(registrar, BLADE_IN_THE_OFF_HAND_STRIKES_BARE_HANDED,
                BladeTests::bladeInTheOffHandStrikesBareHanded);
        GooTestFunctions.registerTest(registrar, BLADE_STAYS_WHILE_ITS_GOO_STAYS_IN_HAND,
                BladeTests::bladeStaysWhileItsGooStaysInHand);
        GooTestFunctions.registerTest(registrar, BLADE_SWEEPS_LIKE_A_SWORD, BladeTests::bladeSweepsLikeASword);
        GooTestFunctions.registerTest(registrar, BLADE_SWEEPS_ONLY_WHERE_A_SWORD_WOULD,
                BladeTests::bladeSweepsOnlyWhereASwordWould);
        GooTestFunctions.registerTest(registrar, BLADE_SHORT_OF_OSSEOUS_SWEEPS_NOTHING,
                BladeTests::bladeShortOfOsseousSweepsNothing);
    }

    /**
     * A full-strength shotel strike made standing still on the ground sweeps through vanilla's sweep attack: the
     * struck cow loses the shotel's damage, the cow beside it vanilla's sweep damage, and the strike drains its
     * Osseous once.
     * decision blade-shotel-sweeps-like-a-sword
     *
     * @param helper the gametest helper
     */
    public static void bladeSweepsLikeASword(GameTestHelper helper) {
        ServerPlayer player = bladed(helper);
        int drain = drainOf(helper);
        float shotelDamage = damageOf(helper);
        float sweepDamage = 1f + (float) (player.getAttributeValue(Attributes.SWEEPING_DAMAGE_RATIO)
                * player.getAttributeValue(Attributes.ATTACK_DAMAGE));
        readyAFullStrengthStrike(player);
        Cow struck = helper.spawn(EntityTypes.COW, COW_POS);
        Cow beside = helper.spawn(EntityTypes.COW, BESIDE_COW_POS);
        float struckBefore = struck.getHealth();
        float besideBefore = beside.getHealth();
        int osseousBefore = osseousOf(player);

        player.attack(struck);

        float struckLost = struckBefore - struck.getHealth();
        float besideLost = besideBefore - beside.getHealth();
        int osseousAfter = osseousOf(player);
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.assertTrue(Math.abs(struckLost - shotelDamage) < SAME_LOSS,
                String.format(STRUCK_LOSS, shotelDamage, struckLost));
        helper.assertTrue(Math.abs(besideLost - sweepDamage) < SAME_LOSS,
                String.format(SWEPT_LOSS, sweepDamage, besideLost));
        helper.assertTrue(osseousBefore - osseousAfter == drain,
                String.format(DRAINED_PER_SWEEP, drain, osseousBefore, osseousAfter));
        helper.succeed();
    }

    /**
     * A shotel strike a sword would not sweep, one made under full attack strength standing still on the ground, hits
     * the struck cow alone.
     * decision blade-shotel-sweeps-like-a-sword
     *
     * @param helper the gametest helper
     */
    public static void bladeSweepsOnlyWhereASwordWould(GameTestHelper helper) {
        ServerPlayer player = bladed(helper);
        player.resetAttackStrengthTicker();
        player.setOnGround(true);
        Cow struck = helper.spawn(EntityTypes.COW, COW_POS);
        Cow beside = helper.spawn(EntityTypes.COW, BESIDE_COW_POS);
        float struckBefore = struck.getHealth();
        float besideBefore = beside.getHealth();

        player.attack(struck);

        float struckLost = struckBefore - struck.getHealth();
        float besideLost = besideBefore - beside.getHealth();
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.assertTrue(struckLost > 0, STRUCK_UNDER_STRENGTH);
        helper.assertTrue(besideLost == 0, String.format(SWEPT_UNDER_STRENGTH, besideLost));
        helper.succeed();
    }

    /**
     * A full-strength strike with less Osseous left than the drain dissolves the shotel and sweeps no cow.
     * decision blade-shotel-sweeps-like-a-sword
     *
     * @param helper the gametest helper
     */
    public static void bladeShortOfOsseousSweepsNothing(GameTestHelper helper) {
        ServerPlayer player = bladed(helper);
        int drain = drainOf(helper);
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(GooItems.GOO_GLOVE.get()));
        player.getInventory().add(GooStacks.createForOutput(GooTypes.OSSEOUS, drain - 1));
        readyAFullStrengthStrike(player);
        Cow struck = helper.spawn(EntityTypes.COW, COW_POS);
        Cow beside = helper.spawn(EntityTypes.COW, BESIDE_COW_POS);
        float besideBefore = beside.getHealth();

        player.attack(struck);

        float besideLost = besideBefore - beside.getHealth();
        boolean stands = blades(helper).bladeOf(player.getUUID()).isPresent();
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.assertFalse(stands, STANDS_SHORT_OF_OSSEOUS);
        helper.assertTrue(besideLost == 0, String.format(SWEPT_SHORT_OF_OSSEOUS, besideLost));
        helper.succeed();
    }

    // Ticks the player until its attack strength is full, a mock player's starting low, and stands it still on the
    // ground, as a sword's sweep asks.
    private static void readyAFullStrengthStrike(ServerPlayer player) {
        for (int tick = 0; tick < MOST_TICKS_TO_FULL_STRENGTH
                && player.getAttackStrengthScale(ATTACK_PARTIAL_TICK) < 1f; tick++) {
            player.doTick();
        }
        player.setDeltaMovement(Vec3.ZERO);
        player.setOnGround(true);
    }

    /**
     * A slot switch to a hotbar slot holding a sword moves the glove out of the main hand, and the next player tick
     * dissolves the shotel.
     * decision blade-dissolves-when-it-leaves-the-hand
     *
     * @param helper the gametest helper
     */
    public static void bladeDissolvesOnASlotSwitch(GameTestHelper helper) {
        ServerPlayer player = bladed(helper);
        player.getInventory().setItem(LAST_HOTBAR_SLOT, new ItemStack(Items.IRON_SWORD));
        player.getInventory().setSelectedSlot(LAST_HOTBAR_SLOT);

        player.doTick();

        boolean stands = blades(helper).bladeOf(player.getUUID()).isPresent();
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.assertFalse(stands, STANDS_PAST_THE_SWITCH);
        helper.succeed();
    }

    /**
     * The player's death dissolves the shotel.
     * decision blade-dissolves-when-it-leaves-the-hand
     *
     * @param helper the gametest helper
     */
    public static void bladeDissolvesOnDeath(GameTestHelper helper) {
        ServerPlayer player = bladed(helper);

        player.kill(helper.getLevel());

        boolean stands = blades(helper).bladeOf(player.getUUID()).isPresent();
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.assertFalse(stands, STANDS_PAST_DEATH);
        helper.succeed();
    }

    /**
     * A hit made with a sword lands as the sword's own hit and drains no Osseous: switched to in the main hand within
     * the tick, before the tick handler dissolves the shotel, and held in the main hand beside a shotel in an off-hand
     * glove, which stands through the hit. The sword's own hit is the loss the same strike deals a second cow with the
     * shotel dissolved.
     * decision blade-dissolves-when-it-leaves-the-hand
     *
     * @param helper the gametest helper
     */
    public static void bladeSparesAHitWithAnotherItem(GameTestHelper helper) {
        ServerPlayer switched = bladed(helper);
        switched.getInventory().setItem(LAST_HOTBAR_SLOT, new ItemStack(Items.IRON_SWORD));
        switched.getInventory().setSelectedSlot(LAST_HOTBAR_SLOT);
        assertSparesTheHit(helper, switched, "sword switched to");

        ServerPlayer beside = bladed(helper, BladeTests::swordBesideAnOffHandGlove);
        boolean stands = assertSparesTheHit(helper, beside, "sword beside an off-hand shotel");
        helper.assertTrue(stands, DISSOLVED_BY_ANOTHER_ITEM);
        helper.succeed();
    }

    /**
     * A shotel formed in an off-hand glove, the main hand empty, strikes: the cow is hurt and the per-strike Osseous
     * drains; a main-hand hotbar scroll onto a slot holding another glove, and a tick after, leave it formed.
     * decision blade-dissolves-when-it-leaves-the-hand
     *
     * @param helper the gametest helper
     */
    public static void bladeInTheOffHandStrikesBareHanded(GameTestHelper helper) {
        ServerPlayer player = bladed(helper, BladeTests::gloveInTheOffHand);
        int drain = drainOf(helper);
        int osseousBefore = osseousOf(player);

        float lost = lossOfAStrike(helper, player, COW_POS);
        int osseousAfter = osseousOf(player);
        // a scroll onto a slot holding another glove, which takes no shotel out of the off hand
        player.getInventory().setItem(LAST_HOTBAR_SLOT, new ItemStack(GooItems.GOO_GLOVE.get()));
        player.getInventory().setSelectedSlot(LAST_HOTBAR_SLOT);
        player.doTick();

        boolean stands = blades(helper).bladeOf(player.getUUID()).isPresent();
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.assertTrue(lost > 0, OFF_HAND_MISSED);
        helper.assertTrue(osseousBefore - osseousAfter == drain,
                String.format(NOT_DRAINED, drain, osseousBefore, osseousAfter));
        helper.assertTrue(stands, GONE_ON_A_SCROLL);
        helper.succeed();
    }

    /**
     * A shotel formed from Osseous raw goo in the main hand stays formed when the off hand takes up a glove and a
     * tick runs: the goo has not left the hand that formed it.
     * decision blade-dissolves-when-it-leaves-the-hand
     *
     * @param helper the gametest helper
     */
    public static void bladeStaysWhileItsGooStaysInHand(GameTestHelper helper) {
        ServerPlayer player = bladed(helper, BladeTests::bladeSelectedOnRawGooInTheMainHand);

        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(GooItems.GOO_GLOVE.get()));
        player.doTick();

        boolean stands = blades(helper).bladeOf(player.getUUID()).isPresent();
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.assertTrue(stands, GONE_WITH_ITS_GOO_IN_HAND);
        helper.succeed();
    }

    // Puts Osseous raw goo selecting Blade in the main hand in the glove's place, so Blade casts bare handed.
    private static void bladeSelectedOnRawGooInTheMainHand(ServerPlayer player) {
        ItemStack goo = GooStacks.createForOutput(GooTypes.OSSEOUS, RAW_GOO);
        GooGloveItem.setSelection(goo, GloveSelection.ofAbility(GooTypes.OSSEOUS, OSSEOUS_BLADE));
        player.setItemInHand(InteractionHand.MAIN_HAND, goo);
    }

    // Strikes a cow, then a second with the shotel dissolved, and removes the player; asserts the two losses match and
    // no Osseous drained, answering whether the shotel stood through the first strike.
    private static boolean assertSparesTheHit(GameTestHelper helper, ServerPlayer player, String item) {
        int osseousBefore = osseousOf(player);
        float lost = lossOfAStrike(helper, player, COW_POS);
        int osseousAfter = osseousOf(player);
        boolean stands = blades(helper).bladeOf(player.getUUID()).isPresent();
        blades(helper).dissolve(player.getUUID());
        float bare = lossOfAStrike(helper, player, CONTROL_COW_POS);
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.assertTrue(lost == bare, String.format(STRUCK_AS_THE_SHOTEL, item, lost, bare));
        helper.assertTrue(osseousBefore == osseousAfter,
                String.format(DRAINED_BY_ANOTHER_ITEM, item, osseousBefore, osseousAfter));
        return stands;
    }

    // The health a fresh cow loses to one strike of the player's.
    private static float lossOfAStrike(GameTestHelper helper, ServerPlayer player, BlockPos at) {
        Cow cow = helper.spawn(EntityTypes.COW, at);
        float healthBefore = cow.getHealth();
        player.attack(cow);
        return healthBefore - cow.getHealth();
    }

    // Moves the main hand's glove to the off hand, leaving the main hand empty.
    private static void gloveInTheOffHand(ServerPlayer player) {
        player.setItemInHand(InteractionHand.OFF_HAND, player.getMainHandItem());
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
    }

    private static void swordBesideAnOffHandGlove(ServerPlayer player) {
        gloveInTheOffHand(player);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
    }

    /**
     * A hand holding the shotel casts nothing else: Spear's hold, sent through the server's hold handler by a player
     * who knows Spear and holds its goo, begins no hold.
     *
     * @param helper the gametest helper
     */
    public static void bladeRefusesAnotherCastWhileItStands(GameTestHelper helper) {
        ServerPlayer player = bladed(helper);
        KnownRecipes.teachRequires(player, AbilityRegistry.of(helper.getLevel()).getAbility(OSSEOUS_SPEAR));

        KnivesHoldHandler.hold(player, new KnivesHoldPayload(true, GooTypes.id(GooTypes.OSSEOUS),
                OSSEOUS_SPEAR.toString()));

        Optional<KnifeHolds.Held> spear = GooServerState.of(helper.getLevel().getServer()).knifeHolds().heldBy(player);
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.assertTrue(spear.isEmpty(), String.format(CAST_ANOTHER, spear.map(held -> held.ability().id())));
        helper.succeed();
    }

    /**
     * Blade's next right click, held through its form time and let go through the server's charge handler as the
     * first was, dissolves the shotel and forms no other.
     *
     * @param helper the gametest helper
     */
    public static void bladeDissolvesOnTheNextRightClick(GameTestHelper helper) {
        ServerPlayer player = bladed(helper);

        releaseBlade(helper, player);

        boolean stands = blades(helper).bladeOf(player.getUUID()).isPresent();
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.assertFalse(stands, STANDS_PAST_THE_CLICK);
        helper.succeed();
    }

    /**
     * A strike landed with the shotel hurts the cow and drains the per-strike Osseous, and the shotel stands.
     *
     * @param helper the gametest helper
     */
    public static void bladeStrikeDrainsOsseousAndHurtsACow(GameTestHelper helper) {
        ServerPlayer player = bladed(helper);
        int drain = drainOf(helper);
        Cow cow = helper.spawn(EntityTypes.COW, COW_POS);
        float healthBefore = cow.getHealth();
        int osseousBefore = osseousOf(player);

        player.attack(cow);

        float healthAfter = cow.getHealth();
        int osseousAfter = osseousOf(player);
        boolean stands = blades(helper).bladeOf(player.getUUID()).isPresent();
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.assertTrue(healthAfter < healthBefore, String.format(NOT_HURT, healthBefore, healthAfter));
        helper.assertTrue(osseousBefore - osseousAfter == drain,
                String.format(NOT_DRAINED, drain, osseousBefore, osseousAfter));
        helper.assertTrue(stands, NOT_LATCHED);
        helper.succeed();
    }

    /**
     * A strike with less Osseous left than the drain dissolves the shotel.
     *
     * @param helper the gametest helper
     */
    public static void bladeDissolvesOnAStrikeShortOfOsseous(GameTestHelper helper) {
        ServerPlayer player = bladed(helper);
        int drain = drainOf(helper);
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(GooItems.GOO_GLOVE.get()));
        int underTheDrain = drain - 1;
        player.getInventory().add(GooStacks.createForOutput(GooTypes.OSSEOUS, underTheDrain));
        Cow cow = helper.spawn(EntityTypes.COW, COW_POS);

        player.attack(cow);

        boolean stands = blades(helper).bladeOf(player.getUUID()).isPresent();
        helper.getLevel().getServer().getPlayerList().remove(player);
        helper.assertFalse(stands, String.format(STILL_STANDS, underTheDrain, drain));
        helper.succeed();
    }

    /**
     * A survival player holding Blade's glove, right click held through Blade's form time and let go.
     *
     * @param helper the gametest helper
     * @return the player, a shotel latched in its hand
     */
    private static ServerPlayer bladed(GameTestHelper helper) {
        return bladed(helper, player -> { });
    }

    /**
     * A survival player holding Blade's glove, its hands arranged, right click held through Blade's form time and let
     * go.
     *
     * @param helper   the gametest helper
     * @param arranged what the player's hands hold before the cast, from the glove in the main hand
     * @return the player, a shotel latched in its hand
     */
    private static ServerPlayer bladed(GameTestHelper helper, Consumer<ServerPlayer> arranged) {
        ServerPlayer player = SelfDeliveryTests.invoker(helper, GooTypes.OSSEOUS, OSSEOUS_BLADE);
        arranged.accept(player);
        // the mock player helper makes a creative player, whom the game treats apart in combat
        player.setGameMode(GameType.SURVIVAL);
        player.connection.markClientLoaded();
        KnownRecipes.teachRequires(player, AbilityRegistry.of(helper.getLevel()).getAbility(OSSEOUS_BLADE));
        releaseBlade(helper, player);
        helper.assertTrue(blades(helper).bladeOf(player.getUUID()).isPresent(), NOT_LATCHED);
        return player;
    }

    // Blade's right click held through its form time and let go, through the server's charge handler.
    private static void releaseBlade(GameTestHelper helper, ServerPlayer player) {
        AbilityDefinition blade = AbilityRegistry.of(helper.getLevel()).getAbility(OSSEOUS_BLADE);
        GooThrowHandler.releaseCharge(player, new GooChargePayload(GooTypes.id(GooTypes.OSSEOUS),
                OSSEOUS_BLADE.toString(), blade.delivery().chargeTicks()));
    }

    private static int drainOf(GameTestHelper helper) {
        AbilityDefinition blade = AbilityRegistry.of(helper.getLevel()).getAbility(OSSEOUS_BLADE);
        return BladeStep.in(blade.behaviors()).orElseThrow().drain();
    }

    private static float damageOf(GameTestHelper helper) {
        AbilityDefinition blade = AbilityRegistry.of(helper.getLevel()).getAbility(OSSEOUS_BLADE);
        return BladeStep.in(blade.behaviors()).orElseThrow().damage();
    }

    private static BoneBlades blades(GameTestHelper helper) {
        return GooServerState.of(helper.getLevel().getServer()).boneBlades();
    }

    private static int osseousOf(ServerPlayer player) {
        return GooSourceScanner.aggregateAvailable(player).getOrDefault(GooTypes.OSSEOUS, 0);
    }
}
