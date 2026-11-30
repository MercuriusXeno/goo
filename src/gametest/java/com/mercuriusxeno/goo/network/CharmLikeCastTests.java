package com.mercuriusxeno.goo.network;

import com.mercuriusxeno.goo.ability.AbilityDefinition;
import com.mercuriusxeno.goo.ability.AbilityRegistry;
import com.mercuriusxeno.goo.ability.OwnMinions;
import com.mercuriusxeno.goo.data.GooValues;
import com.mercuriusxeno.goo.gametest.GooTestFunctions;
import com.mercuriusxeno.goo.gametest.HeardSounds;
import com.mercuriusxeno.goo.gametest.KnownRecipes;
import com.mercuriusxeno.goo.gametest.PacketRecorder;
import com.mercuriusxeno.goo.gametest.RegistersGameTests;
import com.mercuriusxeno.goo.item.GooSourceScanner;
import com.mercuriusxeno.goo.item.GooStacks;
import com.mercuriusxeno.goo.type.GooTypeDefinition;
import com.mercuriusxeno.goo.type.GooTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Gametests casting a mob ability through the charm-like delivery the way the
 * glove's release does, through {@link GooThrowHandler#execute} naming the mob
 * the press took: the blob darts to a mob standing within reach rather than
 * touching it, so its program has not run on the cast's tick, and has once
 * the dart lands (decision charm-like-abilities-lock-the-highlighted-mob-on-right-click).
 */
@RegistersGameTests
public final class CharmLikeCastTests {

    private static final String LEAD_DARTS = "lead_darts_to_the_taken_mob_and_leads_it";
    private static final String SHULK_SPEWS = "shulk_spews_a_shulker_bullet_at_the_taken_mob";
    private static final String REVERT_STEPS = "revert_steps_a_cow_back_once_per_cast";
    private static final String REVERT_FIZZLES = "revert_at_a_mob_shrinking_into_its_egg_fizzles";
    /** Ticks past the first cast by which its dart has landed and the calf is shrinking into its egg. */
    private static final int SHRINKING_TICKS = 5;
    private static final Identifier FIZZLE_SOUND = Identifier.withDefaultNamespace("block.fire.extinguish");
    private static final String SHOULD_FIZZLE =
            "A Revert landing on a calf already shrinking into its egg should hiss once; hissed %d times";
    private static final Identifier REVERT = Identifier.parse("goo:xeno_revert");
    /** Goo enough for both casts whatever Revert's price, held beside the invoker's own. */
    private static final int REVERT_GOO = 20;
    /** Ticks a cast takes from the release until its step back has played out: the dart, then the shrink. */
    private static final int STEP_TAKEN_TICKS = 35;
    private static final double EGG_SEARCH_BLOCKS = 3;
    private static final String COW_SHOULD_BE_A_BABY = "The first Revert should leave the cow a baby";
    private static final String COW_SHOULD_BE_AN_EGG = "The second Revert should leave one cow spawn egg; found %d";
    private static final Identifier SHULK = Identifier.parse("goo:typhoon_shulk");
    /** How far around the zombie the test looks for the bullet, past the two blocks it starts from. */
    private static final double BULLET_SEARCH_BLOCKS = 8;
    private static final String SHOULD_SPEW_ONE_BULLET = "Shulk should spew one shulker bullet, found %d";
    private static final String BULLET_SHOULD_HOME_ON_THE_TAKEN_MOB = "The bullet should home on the zombie taken";
    private static final String BULLET_SHOULD_LEVITATE = "The bullet's hit should levitate the zombie";
    private static final String LEVITATION_SHOULD_WAIT_FOR_THE_HIT =
            "The zombie should levitate only once the bullet reaches it";

    /** Two blocks from where the caster stands, inside the reach a touch would land at. */
    private static final BlockPos MOB_POS = new BlockPos(3, 1, 3);
    /** The tick after spawning, once the level's entity index holds the spawned mob. */
    private static final int SETTLE_TICKS = 1;
    /** Ticks past the cast by which the dart has crossed the two blocks to the mob and landed. */
    private static final int DART_LANDED_TICKS = 5;
    /** The face a throw at an entity names: none. */
    private static final int NO_FACE = -1;
    private static final Identifier LEAD = Identifier.parse("goo:yarn_lead");
    private static final String ABILITY_REQUIRED = "The cast ability should load";
    private static final String SHOULD_DART_NOT_TOUCH =
            "%s should dart to a mob within reach, landing only once the dart arrives";
    private static final String SHOULD_LAND = "%s should land on the taken mob once its dart arrives";

    private CharmLikeCastTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, LEAD_DARTS, CharmLikeCastTests::leadDartsAndLeads);
        GooTestFunctions.registerTest(registrar, SHULK_SPEWS, CharmLikeCastTests::shulkSpewsAShulkerBulletAtTheTakenMob);
        GooTestFunctions.registerTest(registrar, REVERT_STEPS, CharmLikeCastTests::revertStepsACowBackOncePerCast);
        GooTestFunctions.registerTest(registrar, REVERT_FIZZLES, CharmLikeCastTests::revertAtAMobShrinkingIntoItsEggFizzles);
        GooTestFunctions.registerTest(registrar, REVERT_PAYS_PER_STEP, CharmLikeCastTests::revertPaysAStepPricePerStep);
        GooTestFunctions.registerTest(registrar, REVERT_PAYS_NOTHING_AT_NO_MOB, CharmLikeCastTests::revertPaysNothingAtNoMob);
        GooTestFunctions.registerTest(registrar, REVERT_LAYS_NO_UNPAID_STEP,
                CharmLikeCastTests::revertLaysNoStepItCannotPayFor);
        GooTestFunctions.registerTest(registrar, REVERT_PAYS_NOTHING_AT_A_SHRINKING_MOB,
                CharmLikeCastTests::revertPaysNothingAtAMobShrinkingIntoItsEgg);
        GooTestFunctions.registerTest(registrar, REVERT_PAYS_NOTHING_AT_AN_EGGLESS_MOB,
                CharmLikeCastTests::revertPaysNothingAtAMobWithNoSpawnEgg);
        GooTestFunctions.registerTest(registrar, REVERT_PAYS_ONE_STEP_FOR_TWO_IN_FLIGHT,
                CharmLikeCastTests::revertPaysOneStepForTwoCastsInFlightAtACalf);
        GooTestFunctions.registerTest(registrar, REVERT_LAYS_TWO_STEPS_FOR_TWO_IN_FLIGHT,
                CharmLikeCastTests::revertLaysTwoStepsForTwoCastsInFlightAtACow);
    }

    private static final String REVERT_PAYS_ONE_STEP_FOR_TWO_IN_FLIGHT =
            "revert_pays_one_step_for_two_casts_in_flight_at_a_calf";
    private static final String REVERT_LAYS_TWO_STEPS_FOR_TWO_IN_FLIGHT =
            "revert_lays_two_steps_for_two_casts_in_flight_at_a_cow";
    /** Ticks between the two releases: the second leaves while the first dart still flies. */
    private static final int IN_FLIGHT_GAP = 1;

    /**
     * Two Revert casts released at a calf one tick apart: the first takes it
     * into its egg, the second, released while the first dart still flies,
     * fizzles and pays nothing, so the goo falls by one step price.
     * revert-counts-its-casts-already-in-flight
     *
     * @param helper the gametest helper
     */
    public static void revertPaysOneStepForTwoCastsInFlightAtACalf(GameTestHelper helper) {
        Cow calf = helper.spawnWithNoFreeWill(EntityTypes.COW, MOB_POS);
        calf.setAge(AgeableMob.BABY_START_AGE);
        ServerPlayer caster = revertCaster(helper);
        int before = xenoHeld(caster);
        helper.runAfterDelay(SETTLE_TICKS, () -> castAt(caster, GooTypes.XENO, REVERT, calf));
        helper.runAfterDelay(SETTLE_TICKS + IN_FLIGHT_GAP, () -> castAt(caster, GooTypes.XENO, REVERT, calf));
        helper.runAfterDelay(SETTLE_TICKS + IN_FLIGHT_GAP + DART_LANDED_TICKS + SHRINKING_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(caster);
            int drained = before - xenoHeld(caster);
            helper.assertTrue(drained == stepPrice(helper), String.format(DRAINED_WRONG, stepPrice(helper), drained));
            helper.succeed();
        });
    }

    /**
     * Two Revert casts released at an adult cow one tick apart each lay a
     * step, the cow to a baby and the baby to its egg, and each pays one.
     * revert-counts-its-casts-already-in-flight
     *
     * @param helper the gametest helper
     */
    public static void revertLaysTwoStepsForTwoCastsInFlightAtACow(GameTestHelper helper) {
        Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, MOB_POS);
        ServerPlayer caster = revertCaster(helper);
        int before = xenoHeld(caster);
        Vec3 stood = cow.position();
        helper.runAfterDelay(SETTLE_TICKS, () -> castAt(caster, GooTypes.XENO, REVERT, cow));
        helper.runAfterDelay(SETTLE_TICKS + IN_FLIGHT_GAP, () -> castAt(caster, GooTypes.XENO, REVERT, cow));
        helper.runAfterDelay(SETTLE_TICKS + IN_FLIGHT_GAP + STEP_TAKEN_TICKS, () -> {
            List<ItemEntity> eggs = helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                    new AABB(stood, stood).inflate(EGG_SEARCH_BLOCKS), item -> item.getItem().is(Items.COW_SPAWN_EGG));
            helper.getLevel().getServer().getPlayerList().remove(caster);
            int drained = before - xenoHeld(caster);
            helper.assertTrue(cow.isRemoved() && eggs.size() == 1, String.format(COW_SHOULD_BE_AN_EGG, eggs.size()));
            helper.assertTrue(drained == 2 * stepPrice(helper),
                    String.format(DRAINED_WRONG, 2 * stepPrice(helper), drained));
            helper.succeed();
        });
    }

    private static final String REVERT_PAYS_NOTHING_AT_A_SHRINKING_MOB =
            "revert_pays_nothing_cast_at_a_mob_shrinking_into_its_egg";
    private static final String REVERT_PAYS_NOTHING_AT_AN_EGGLESS_MOB =
            "revert_pays_nothing_cast_at_a_mob_with_no_spawn_egg";
    private static final String SHOULD_HAVE_NO_EGG = "The test's mob should have no spawn egg";
    private static final String EGGLESS_SHOULD_STAND = "A mob Revert cannot take should stand alive";

    /**
     * A Revert cast at a calf already shrinking into its egg fizzles, the
     * hiss heard once, and drains no xeno goo for the step it cannot lay.
     * revert-charges-no-cast-that-lays-no-step
     *
     * @param helper the gametest helper
     */
    public static void revertPaysNothingAtAMobShrinkingIntoItsEgg(GameTestHelper helper) {
        Cow calf = helper.spawnWithNoFreeWill(EntityTypes.COW, MOB_POS);
        calf.setAge(AgeableMob.BABY_START_AGE);
        ServerPlayer caster = revertCaster(helper);
        PacketRecorder heard = PacketRecorder.attachTo(caster);
        int[] before = {0};
        helper.runAfterDelay(SETTLE_TICKS, () -> castAt(caster, GooTypes.XENO, REVERT, calf));
        helper.runAfterDelay(SETTLE_TICKS + SHRINKING_TICKS, () -> {
            before[0] = xenoHeld(caster);
            castAt(caster, GooTypes.XENO, REVERT, calf);
        });
        helper.runAfterDelay(SETTLE_TICKS + SHRINKING_TICKS + DART_LANDED_TICKS, () -> {
            int hisses = HeardSounds.of(heard, FIZZLE_SOUND).size();
            int drained = before[0] - xenoHeld(caster);
            helper.getLevel().getServer().getPlayerList().remove(caster);
            helper.assertTrue(hisses == 1, String.format(SHOULD_FIZZLE, hisses));
            helper.assertTrue(drained == 0, String.format(DRAINED_WRONG, 0, drained));
            helper.succeed();
        });
    }

    /**
     * A Revert cast at a mob with no spawn egg, which its target filter
     * refuses, drains no xeno goo and leaves the mob standing.
     * revert-charges-no-cast-that-lays-no-step
     *
     * @param helper the gametest helper
     */
    public static void revertPaysNothingAtAMobWithNoSpawnEgg(GameTestHelper helper) {
        Mob eggless = helper.spawnWithNoFreeWill(EntityTypes.ILLUSIONER, MOB_POS);
        helper.assertTrue(SpawnEggItem.byId(eggless.getType()).isEmpty(), SHOULD_HAVE_NO_EGG);
        ServerPlayer caster = revertCaster(helper);
        int before = xenoHeld(caster);
        helper.runAfterDelay(SETTLE_TICKS, () -> castAt(caster, GooTypes.XENO, REVERT, eggless));
        helper.runAfterDelay(SETTLE_TICKS + STEP_TAKEN_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(caster);
            int drained = before - xenoHeld(caster);
            helper.assertTrue(eggless.isAlive(), EGGLESS_SHOULD_STAND);
            helper.assertTrue(drained == 0, String.format(DRAINED_WRONG, 0, drained));
            eggless.discard();
            helper.succeed();
        });
    }

    private static final String REVERT_PAYS_PER_STEP = "revert_pays_a_step_price_per_step_of_rewind";
    private static final String REVERT_PAYS_NOTHING_AT_NO_MOB = "revert_pays_nothing_cast_at_no_mob";
    private static final String REVERT_LAYS_NO_UNPAID_STEP = "revert_pays_for_and_lays_no_step_it_cannot_afford";
    /** How far ahead along the look a cast at open air aims. */
    private static final double OPEN_AIR_REACH = 4;
    private static final String COW_SHOULD_STAY_A_BABY =
            "Revert holding one step price should leave the cow a baby, one step back; baby %s, removed %s";
    private static final String SHOULD_RUN_OUT = "The player should hold no xeno goo, holds %d";
    private static final String DRAINED_WRONG = "Revert should drain %s mb of xeno goo, drained %d";

    /**
     * A Revert cast at an adult cow takes it back one step, a baby: the
     * player's xeno goo falls by the step price, Revert's cost.
     * rewind-pays-per-step-of-rewind: 26.3 moved Rewind to xeno as Revert, a cast taking one step a cast
     *
     * @param helper the gametest helper
     */
    public static void revertPaysAStepPricePerStep(GameTestHelper helper) {
        Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, MOB_POS);
        ServerPlayer caster = revertCaster(helper);
        int before = xenoHeld(caster);
        helper.runAfterDelay(SETTLE_TICKS, () -> castAt(caster, GooTypes.XENO, REVERT, cow));
        helper.runAfterDelay(SETTLE_TICKS + STEP_TAKEN_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(caster);
            helper.assertTrue(cow.isAlive() && cow.isBaby(), COW_SHOULD_BE_A_BABY);
            int drained = before - xenoHeld(caster);
            helper.assertTrue(drained == stepPrice(helper), String.format(DRAINED_WRONG, stepPrice(helper), drained));
            helper.succeed();
        });
    }

    /**
     * A Revert cast at open air takes no mob, and leaves the player's xeno
     * goo as it started.
     * rewind-pays-per-step-of-rewind
     *
     * @param helper the gametest helper
     */
    public static void revertPaysNothingAtNoMob(GameTestHelper helper) {
        ServerPlayer caster = revertCaster(helper);
        int before = xenoHeld(caster);
        helper.runAfterDelay(SETTLE_TICKS, () -> {
            Vec3 ahead = caster.getEyePosition().add(caster.getLookAngle().scale(OPEN_AIR_REACH));
            GooThrowHandler.execute(caster, new GooThrowPayload(GooTypes.id(GooTypes.XENO), -1,
                    BlockPos.containing(ahead), NO_FACE, false, REVERT.toString(), caster.getEyePosition(), ahead));
        });
        helper.runAfterDelay(SETTLE_TICKS + STEP_TAKEN_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(caster);
            int drained = before - xenoHeld(caster);
            helper.assertTrue(drained == 0, String.format(DRAINED_WRONG, 0, drained));
            helper.succeed();
        });
    }

    /**
     * A player holding exactly one step price casts Revert twice at an adult
     * cow: the first cast takes it back to a baby, the second is not paid
     * for and leaves it a baby, and the xeno goo runs out.
     * rewind-pays-per-step-of-rewind
     *
     * @param helper the gametest helper
     */
    public static void revertLaysNoStepItCannotPayFor(GameTestHelper helper) {
        Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, MOB_POS);
        ServerPlayer caster = revertCaster(helper);
        GooSourceScanner.deplete(caster, GooTypes.XENO, xenoHeld(caster) - stepPrice(helper));
        helper.runAfterDelay(SETTLE_TICKS, () -> castAt(caster, GooTypes.XENO, REVERT, cow));
        helper.runAfterDelay(SETTLE_TICKS + STEP_TAKEN_TICKS, () -> castAt(caster, GooTypes.XENO, REVERT, cow));
        helper.runAfterDelay(SETTLE_TICKS + 2 * STEP_TAKEN_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(caster);
            helper.assertTrue(cow.isAlive() && cow.isBaby(),
                    String.format(COW_SHOULD_STAY_A_BABY, cow.isBaby(), cow.isRemoved()));
            helper.assertTrue(xenoHeld(caster) == 0, String.format(SHOULD_RUN_OUT, xenoHeld(caster)));
            helper.succeed();
        });
    }

    private static ServerPlayer revertCaster(GameTestHelper helper) {
        ServerPlayer caster = SelfDeliveryTests.invoker(helper, GooTypes.XENO, REVERT);
        caster.getInventory().add(GooStacks.createForOutput(GooTypes.XENO, REVERT_GOO * GooStacks.THOUSAND));
        AbilityDefinition revert = AbilityRegistry.of(helper.getLevel()).getAbility(REVERT);
        helper.assertTrue(revert != null, ABILITY_REQUIRED);
        KnownRecipes.teachRequires(caster, revert);
        return caster;
    }

    /**
     * Revert's price for each step of rewind, its cost, read from the loaded definition.
     *
     * @param helper the gametest helper
     * @return the price in mb
     */
    private static int stepPrice(GameTestHelper helper) {
        return AbilityRegistry.of(helper.getLevel()).getAbility(REVERT).cost().exactIn(GooValues.of(helper.getLevel()))
                .ceiling();
    }

    private static int xenoHeld(ServerPlayer player) {
        return GooSourceScanner.aggregateAvailable(player).getOrDefault(GooTypes.XENO, 0);
    }

    /**
     * Lead cast at a cow makes it the caster's minion once the dart lands.
     *
     * @param helper the gametest helper
     */
    public static void leadDartsAndLeads(GameTestHelper helper) {
        Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, MOB_POS);
        ServerPlayer[] caster = new ServerPlayer[1];
        caster[0] = castAndAssert(helper, GooTypes.YARN, LEAD, cow, mob -> OwnMinions.ownMinionOf(caster[0], mob));
    }

    /**
     * Shulk cast at a zombie spews one vanilla shulker bullet from the blob,
     * homing on the zombie the press took, and the bullet's hit levitates it,
     * a shulker's own attack (operator: "it's literally a shulker attack").
     *
     * @param helper the gametest helper
     */
    public static void shulkSpewsAShulkerBulletAtTheTakenMob(GameTestHelper helper) {
        Mob zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, MOB_POS);
        ServerPlayer caster = SelfDeliveryTests.invoker(helper, GooTypes.TYPHOON, SHULK);
        AbilityDefinition shulk = AbilityRegistry.of(helper.getLevel()).getAbility(SHULK);
        helper.assertTrue(shulk != null, ABILITY_REQUIRED);
        KnownRecipes.teachRequires(caster, shulk);
        helper.runAfterDelay(SETTLE_TICKS, () -> castAt(caster, GooTypes.TYPHOON, SHULK, zombie));
        helper.runAfterDelay(SETTLE_TICKS + 1, () -> {
            List<ShulkerBullet> bullets = helper.getLevel().getEntitiesOfClass(ShulkerBullet.class,
                    zombie.getBoundingBox().inflate(BULLET_SEARCH_BLOCKS));
            helper.assertTrue(bullets.size() == 1, String.format(SHOULD_SPEW_ONE_BULLET, bullets.size()));
            helper.assertTrue(targetOf(helper, bullets.getFirst()).filter(zombie.getUUID()::equals).isPresent(),
                    BULLET_SHOULD_HOME_ON_THE_TAKEN_MOB);
            helper.assertFalse(zombie.hasEffect(MobEffects.LEVITATION), LEVITATION_SHOULD_WAIT_FOR_THE_HIT);
            helper.succeedWhen(() -> {
                helper.assertTrue(zombie.hasEffect(MobEffects.LEVITATION), BULLET_SHOULD_LEVITATE);
                helper.getLevel().getServer().getPlayerList().remove(caster);
            });
        });
    }

    /**
     * Revert cast at a cow takes it back one step a cast: the first leaves a
     * baby cow, the second its spawn egg (operator: "A second cast takes them
     * to egg if possible").
     *
     * @param helper the gametest helper
     */
    public static void revertStepsACowBackOncePerCast(GameTestHelper helper) {
        Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, MOB_POS);
        ServerPlayer caster = SelfDeliveryTests.invoker(helper, GooTypes.XENO, REVERT);
        caster.getInventory().add(GooStacks.createForOutput(GooTypes.XENO, REVERT_GOO * GooStacks.THOUSAND));
        AbilityDefinition revert = AbilityRegistry.of(helper.getLevel()).getAbility(REVERT);
        helper.assertTrue(revert != null, ABILITY_REQUIRED);
        KnownRecipes.teachRequires(caster, revert);
        Vec3 stood = cow.position();
        helper.runAfterDelay(SETTLE_TICKS, () -> castAt(caster, GooTypes.XENO, REVERT, cow));
        helper.runAfterDelay(SETTLE_TICKS + STEP_TAKEN_TICKS, () -> {
            helper.assertTrue(cow.isAlive() && cow.isBaby(), COW_SHOULD_BE_A_BABY);
            castAt(caster, GooTypes.XENO, REVERT, cow);
        });
        helper.runAfterDelay(SETTLE_TICKS + 2 * STEP_TAKEN_TICKS, () -> {
            List<ItemEntity> eggs = helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                    new AABB(stood, stood).inflate(EGG_SEARCH_BLOCKS), item -> item.getItem().is(Items.COW_SPAWN_EGG));
            helper.getLevel().getServer().getPlayerList().remove(caster);
            helper.assertTrue(cow.isRemoved() && eggs.size() == 1, String.format(COW_SHOULD_BE_AN_EGG, eggs.size()));
            helper.succeed();
        });
    }

    /**
     * Revert cast at a calf already shrinking into its egg fails visibly: the
     * second cast lands while the first still shrinks it, and fizzles at the
     * calf, smoke and the extinguishing hiss, as Charm's missed roll does
     * (operator: "the attempt needs a fanfare, and a failure").
     *
     * @param helper the gametest helper
     */
    public static void revertAtAMobShrinkingIntoItsEggFizzles(GameTestHelper helper) {
        Cow calf = helper.spawnWithNoFreeWill(EntityTypes.COW, MOB_POS);
        calf.setAge(AgeableMob.BABY_START_AGE);
        ServerPlayer caster = SelfDeliveryTests.invoker(helper, GooTypes.XENO, REVERT);
        caster.getInventory().add(GooStacks.createForOutput(GooTypes.XENO, REVERT_GOO * GooStacks.THOUSAND));
        AbilityDefinition revert = AbilityRegistry.of(helper.getLevel()).getAbility(REVERT);
        helper.assertTrue(revert != null, ABILITY_REQUIRED);
        KnownRecipes.teachRequires(caster, revert);
        PacketRecorder heard = PacketRecorder.attachTo(caster);
        helper.runAfterDelay(SETTLE_TICKS, () -> castAt(caster, GooTypes.XENO, REVERT, calf));
        helper.runAfterDelay(SETTLE_TICKS + SHRINKING_TICKS, () -> castAt(caster, GooTypes.XENO, REVERT, calf));
        helper.runAfterDelay(SETTLE_TICKS + SHRINKING_TICKS + DART_LANDED_TICKS, () -> {
            int hisses = HeardSounds.of(heard, FIZZLE_SOUND).size();
            helper.getLevel().getServer().getPlayerList().remove(caster);
            helper.assertTrue(hisses == 1, String.format(SHOULD_FIZZLE, hisses));
            helper.succeed();
        });
    }

    /**
     * Sends a charm-like cast's release at the mob, as the glove sends it.
     *
     * @param caster  the casting player
     * @param gooType the ability's goo type
     * @param ability the cast ability
     * @param mob     the mob the press took
     */
    private static void castAt(ServerPlayer caster, ResourceKey<GooTypeDefinition> gooType, Identifier ability,
            Mob mob) {
        GooThrowHandler.execute(caster, new GooThrowPayload(GooTypes.id(gooType), mob.getId(), BlockPos.ZERO,
                NO_FACE, false, ability.toString(), caster.getEyePosition(), mob.getBoundingBox().getCenter()));
    }

    /**
     * The entity a shulker bullet homes on, as it saves it.
     *
     * @param helper the gametest helper
     * @param bullet the bullet
     * @return the target's UUID, empty where it homes on none
     */
    private static Optional<UUID> targetOf(GameTestHelper helper, ShulkerBullet bullet) {
        TagValueOutput saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING,
                helper.getLevel().registryAccess());
        bullet.saveWithoutId(saved);
        return saved.buildResult().read("Target", UUIDUtil.CODEC);
    }

    /**
     * Casts the ability at the mob as the glove's release names it, asserting
     * the program has not landed on the cast's tick and has once the dart arrives.
     *
     * @param helper  the gametest helper
     * @param gooType the ability's goo type, which the caster holds
     * @param ability the cast ability
     * @param mob     the mob the press took
     * @param landed  whether the ability's program stands on the mob
     * @return the caster
     */
    private static ServerPlayer castAndAssert(GameTestHelper helper, ResourceKey<GooTypeDefinition> gooType,
            Identifier ability, Mob mob, Predicate<Mob> landed) {
        ServerPlayer caster = SelfDeliveryTests.invoker(helper, gooType, ability);
        AbilityDefinition definition = AbilityRegistry.of(helper.getLevel()).getAbility(ability);
        helper.assertTrue(definition != null, ABILITY_REQUIRED);
        KnownRecipes.teachRequires(caster, definition);
        helper.runAfterDelay(SETTLE_TICKS, () -> {
            castAt(caster, gooType, ability, mob);
            helper.assertFalse(landed.test(mob), String.format(SHOULD_DART_NOT_TOUCH, ability));
            helper.runAfterDelay(DART_LANDED_TICKS, () -> {
                boolean stands = landed.test(mob);
                helper.getLevel().getServer().getPlayerList().remove(caster);
                helper.assertTrue(stands, String.format(SHOULD_LAND, ability));
                helper.succeed();
            });
        });
        return caster;
    }
}
