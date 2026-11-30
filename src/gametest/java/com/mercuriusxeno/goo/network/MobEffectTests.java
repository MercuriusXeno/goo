package com.mercuriusxeno.goo.network;

import com.mercuriusxeno.goo.ability.AbilityDefinition;
import com.mercuriusxeno.goo.ability.AbilityRegistry;
import com.mercuriusxeno.goo.ability.AbilityRegistrySource;
import com.mercuriusxeno.goo.ability.hex.CharmEvents;
import com.mercuriusxeno.goo.ability.seal.SealEvents;
import com.mercuriusxeno.goo.gametest.GooTestFunctions;
import com.mercuriusxeno.goo.gametest.KnownRecipes;
import com.mercuriusxeno.goo.gametest.RegistersGameTests;
import com.mercuriusxeno.goo.gametest.SurvivalPlayers;
import com.mercuriusxeno.goo.network.GooEffectScheduler.PendingEffect;
import com.mercuriusxeno.goo.registry.GooAttachments;
import com.mercuriusxeno.goo.type.GooTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.jspecify.annotations.Nullable;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Gametests for the mob abilities: each test spawns a mob, lands a goo of
 * the ability on it through {@link GooEffectScheduler#applyEffect} and
 * asserts the live entity's reaction (damage, status effect, fire, AI
 * state, a move). What a program asks of its host without an entity is
 * graded in MobProgramTest. They sit in the scheduler's package because
 * the scheduler is package-private.
 */
@RegistersGameTests
public final class MobEffectTests {
    private static final String FLOAT_LEVITATES_A_ZOMBIE = "float_levitates_a_zombie";
    private static final String CHARM_TURNS_ZOMBIE = "charm_turns_zombie_on_skeleton";
    private static final String CHARMED_SLIME_SPARES = "charmed_slime_spares_its_charmer";
    private static final String CHARM_HOLDS_THROUGH_A_SAVE = "charm_holds_through_a_save";
    private static final String CHARM_BREAKS_ON_THE_CHARMERS_HIT = "charm_breaks_on_the_charmers_hit";
    private static final String CHARMED_ZOMBIE_SPARES_A_CHARMED_ZOMBIE = "charmed_zombie_spares_a_charmed_zombie";
    private static final String CHARMED_ZOMBIES_HIT_LANDS_NOTHING_ON_A_CHARMED_ZOMBIE =
            "charmed_zombies_hit_lands_nothing_on_a_charmed_zombie";
    private static final String CHARMED_SKELETONS_ARROW_LANDS_NOTHING_ON_A_CHARMED_ZOMBIE =
            "charmed_skeletons_arrow_lands_nothing_on_a_charmed_zombie";
    private static final String CHARM_DARTS_TO_THE_TAKEN_MOB = "charm_darts_to_the_taken_mob_and_charms_it";
    private static final String SEAL_WARPS_THEN_EXILES = "seal_warps_then_exiles";
    private static final String SEAL_WARP_LANDS_PAST_THE_RADIUS = "seal_warp_lands_past_the_radius_on_every_draw";
    private static final String MOB_UNSTABLE = "mob_unstable_blast";

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, FLOAT_LEVITATES_A_ZOMBIE, MobEffectTests::floatLevitatesAZombie);
        GooTestFunctions.registerTest(registrar, CHARM_TURNS_ZOMBIE, MobEffectTests::charmTurnsZombieOnSkeleton);
        GooTestFunctions.registerTest(registrar, CHARMED_SLIME_SPARES, MobEffectTests::charmedSlimeSparesItsCharmer);
        GooTestFunctions.registerTest(registrar, CHARM_HOLDS_THROUGH_A_SAVE, MobEffectTests::charmHoldsThroughASave);
        GooTestFunctions.registerTest(registrar, CHARM_BREAKS_ON_THE_CHARMERS_HIT, MobEffectTests::charmBreaksOnTheCharmersHit);
        GooTestFunctions.registerTest(registrar, CHARMED_ZOMBIE_SPARES_A_CHARMED_ZOMBIE,
                MobEffectTests::charmedZombieSparesACharmedZombie);
        GooTestFunctions.registerTest(registrar, CHARMED_ZOMBIES_HIT_LANDS_NOTHING_ON_A_CHARMED_ZOMBIE,
                MobEffectTests::charmedZombiesHitLandsNothingOnACharmedZombie);
        GooTestFunctions.registerTest(registrar, CHARMED_SKELETONS_ARROW_LANDS_NOTHING_ON_A_CHARMED_ZOMBIE,
                MobEffectTests::charmedSkeletonsArrowLandsNothingOnACharmedZombie);
        GooTestFunctions.registerTest(registrar, CHARM_DARTS_TO_THE_TAKEN_MOB,
                MobEffectTests::charmDartsToTheTakenMobAndCharmsIt);
        GooTestFunctions.registerTest(registrar, SEAL_WARPS_THEN_EXILES, MobEffectTests::sealWarpsThenExiles);
        GooTestFunctions.registerTest(registrar, SEAL_WARP_LANDS_PAST_THE_RADIUS,
                MobEffectTests::sealWarpLandsPastTheRadiusOnEveryDraw);
        GooTestFunctions.registerTest(registrar, MOB_UNSTABLE, MobEffectTests::unstableExplode);
    }


    /**
     * Clear of the barrier shell the framework wraps the one-block empty
     * structure in: a mob spawned at (1, 1, 1) stands inside that shell's
     * corner, where an explosion's rays die on the barrier.
     */
    private static final BlockPos SPAWN_POS = new BlockPos(3, 1, 3);
    /** One block beside the spawn, where the charm tests stand their second mob. */
    private static final BlockPos BYSTANDER_POS = SPAWN_POS.east();
    /** The tick after spawning, once the level's entity index holds the spawned mobs. */
    private static final int SETTLE_TICKS = 1;
    private static final String SKELETON_SHOULD_STAND_IDLE = "The skeleton should target no one before the charm";
    private static final String ZOMBIE_SHOULD_TURN_ON_SKELETON = "The charmed zombie should target the skeleton";
    private static final String ZOMBIE_SHOULD_SPARE_CHARMER = "The charmed zombie should turn from its charmer";
    private static final String ZOMBIE_SHOULD_BE_CHARMED = "The zombie should hold the charm";
    private static final String CHARMED_SLIME_SHOULD_SPARE = "A charmed slime's hit should land nothing on its charmer";
    private static final String WILD_SLIME_SHOULD_HURT = "An uncharmed slime's hit should hurt the player";
    private static final float SLIME_HIT = 4f;
    /** A hit too light to kill the zombie, so the charm, not the mob, is what ends. */
    private static final float LIGHT_HIT = 1f;
    /**
     * The max health a charm test gives the mob it charms: half a zombie's twenty, low enough that the charm's
     * chance, which falls as max health rises, stands whole with a wide margin for its tuning.
     */
    private static final double CERTAIN_CHARM_HEALTH = 10;
    /** The face a throw at an entity names: none. */
    private static final int NO_FACE = -1;
    /** Ticks past the cast by which the dart has crossed the two blocks to the zombie and landed. */
    private static final int DART_LANDED_TICKS = 5;
    private static final String CHARM_SHOULD_DART_NOT_TOUCH =
            "Charm should dart to a zombie within reach, charming it only once the dart lands";
    private static final String CHARM_SHOULD_RELOAD ="The reloaded zombie should hold the charm for its charmer";
    private static final String CHARMERS_HIT_SHOULD_BREAK = "The charmer's hit should end the charm";
    /** Ticks a charmed zombie set on a charmed zombie is watched, past two of a zombie's melee swings. */
    private static final int MINION_WATCH_TICKS = 40;
    private static final String MINION_KEPT_AS_TARGET = "The charmed zombie should drop the charmed zombie it was set on";
    private static final String MINION_HURT = "The charmed zombie set upon should stand unhurt, reads %s of %s, last hit %s";
    private static final String CHARMS_SHOULD_STAND = "Both zombies should still hold their charm after the hit";
    /** An arrow's hit, well short of the zombie's 10 health. */
    private static final float ARROW_HIT = 3f;
    private static final String SHOULD_TAKE_DAMAGE = "Target should have taken damage";
    private static final String SHOULD_HAVE_LEVITATION = "Target should have levitation";
    private static final String ABILITIES_REQUIRED = "Ability registry must be loaded";
    /** The gametests' own ability carrying the float step, which no shipped ability carries. */
    private static final String ABILITY_TEST_FLOAT = "goo:test_float";
    private static final String LEVITATION_SHOULD_HIDE_PARTICLES = "The float's levitation should show no particles";
    private static final String FLOAT_SHOULD_END_WITH_LEVITATION = "The zombie's float should end when its levitation does";
    private static final String FLOAT_SHOULD_CLEAR_WITH_LEVITATION = "Removing the levitation should clear the float";
    /** The gametests' own thrown blast, today's Blast before it was drag-sized, struck at a mob. */
    private static final String ABILITY_UNSTABLE_BLAST = "goo:test_blast";
    private static final String ABILITY_HEX_CHARM = "goo:hex_charm";
    private static final String ABILITY_ENDER_SEAL = "goo:ender_seal";
    /** Well above Seal's radius, so the player sets nothing off until the test walks it in. */
    private static final double PLAYER_OUT_OF_REACH_ABOVE = 20.0;
    private static final String SEAL_STEP = "seal";
    private static final String SEAL_RADIUS = "radius";
    private static final String SEAL_RANGE = "range";
    /** A curse radius only a player standing on the zombie falls inside. */
    private static final double IN_BAY_RADIUS = 1.0;
    /** A warp range rolling spots two blocks either way, inside the six-block bay around the zombie. */
    private static final double IN_BAY_RANGE = 4.0;
    /**
     * The seed the cursed zombie's warp rolls draw from, so its warp lands on
     * the same spot every run rather than once a roll lands on open floor.
     * operator ruling 2026-11-19: seed the drawing random
     */
    private static final long SEAL_WARP_SEED = 0L;
    private static final String SHOULD_BE_CURSED = "The zombie should carry the curse after the first Seal";
    private static final String SHOULD_WARP = "The cursed zombie should warp away from the player standing on it";
    /**
     * How many shifts of the seeded stream the sweep warps on, one per tick:
     * the zombie's own tick spends a number of draws before the warp that
     * hangs on the level's time and light, and one shift in forty landed a
     * warp inside the radius (defect row 82).
     */
    private static final int SEAL_WARP_SHIFTS = 64;
    private static final String SHOULD_LAND_PAST_THE_RADIUS =
            "Each warp should land the cursed zombie past the curse's radius from the player standing on it";
    private static final String SHOULD_BE_EXILED = "A second Seal should exile the cursed zombie";
    /** Beside the cow, inside test_blast.json's blast of power 3. */
    private static final BlockPos BLAST_DIRT_POS = SPAWN_POS.south();

    private MobEffectTests() {
    }

    /**
     * Lands one goo of the named ability on the mob through the
     * scheduler's impact, the path an arrived throw takes, so the ability
     * resolves from the registry and its program runs on the struck
     * entity host (decision world-tests-assert-one-observation).
     *
     * @param helper    the gametest helper
     * @param mob       the struck mob
     * @param abilityId the ability the throw names
     */
    private static void strike(GameTestHelper helper, Mob mob, String abilityId) {
        strike(helper, mob, abilityId, null);
    }

    /**
     * Lands one goo of the named ability on the mob as a player's throw.
     *
     * @param helper    the gametest helper
     * @param mob       the struck mob
     * @param abilityId the ability the throw names
     * @param thrower   the throwing player, or null for none
     */
    private static void strike(GameTestHelper helper, Mob mob, String abilityId, @Nullable ServerPlayer thrower) {
        AbilityDefinition ability = AbilityRegistry.of(helper.getLevel()).getAbility(Identifier.parse(abilityId));
        helper.assertTrue(ability != null, ABILITIES_REQUIRED);
        GooEffectScheduler.applyEffect(new PendingEffect(0, helper.getLevel(), thrower, ability.gooType(),
                mob.getId(), mob.blockPosition(), Direction.UP, abilityId));
    }

    /**
     * Typhoon float lifts a zombie with levitation that shows no particles,
     * marks it floating until the levitation's last tick, and drops the mark
     * when the levitation is removed (decision float-blob-levitates-the-mob).
     *
     * @param helper the gametest helper
     */
    public static void floatLevitatesAZombie(GameTestHelper helper) {
        Mob zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, SPAWN_POS);
        helper.runAfterDelay(SETTLE_TICKS, () -> {
            strike(helper, zombie, ABILITY_TEST_FLOAT);
            MobEffectInstance levitation = zombie.getEffect(MobEffects.LEVITATION);
            helper.assertTrue(levitation != null, SHOULD_HAVE_LEVITATION);
            helper.assertFalse(levitation.isVisible(), LEVITATION_SHOULD_HIDE_PARTICLES);
            long endsAt = helper.getLevel().getGameTime() + levitation.getDuration();
            helper.assertTrue(zombie.hasData(GooAttachments.FLOATING)
                    && zombie.getData(GooAttachments.FLOATING).expiresAt() == endsAt, FLOAT_SHOULD_END_WITH_LEVITATION);
            zombie.removeEffect(MobEffects.LEVITATION);
            helper.assertFalse(zombie.hasData(GooAttachments.FLOATING), FLOAT_SHOULD_CLEAR_WITH_LEVITATION);
            helper.succeed();
        });
    }

    /**
     * Hex charm turns a zombie on a skeleton before the skeleton aggresses:
     * once it looks for a foe, the zombie targets the idle skeleton, and a
     * target of its survival charmer it would take turns to the skeleton
     * too (decision charm-glisten-and-icon-over-the-head). The zombie stands at a max
     * health low enough that the charm always takes.
     *
     * @param helper the gametest helper
     */
    public static void charmTurnsZombieOnSkeleton(GameTestHelper helper) {
        ServerPlayer charmer = SurvivalPlayers.placeIn(helper);
        Mob zombie = charmable(helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, SPAWN_POS));
        Mob skeleton = helper.spawnWithNoFreeWill(EntityTypes.SKELETON, BYSTANDER_POS);
        // spawnWithNoFreeWill leaves the target goals, which can lock the skeleton onto the survival
        // charmer on its first tick; the test stands a skeleton that has not aggressed
        skeleton.targetSelector.removeAllGoals(goal -> true);
        helper.runAfterDelay(SETTLE_TICKS, () -> {
            helper.assertTrue(skeleton.getTarget() == null, SKELETON_SHOULD_STAND_IDLE);
            strike(helper, zombie, ABILITY_HEX_CHARM, charmer);
            helper.assertTrue(zombie.hasData(GooAttachments.CHARMED), ZOMBIE_SHOULD_BE_CHARMED);
            helper.runAfterDelay(CharmEvents.LOOK_INTERVAL_TICKS, () -> {
                helper.assertTrue(zombie.getTarget() == skeleton, ZOMBIE_SHOULD_TURN_ON_SKELETON);
                zombie.setTarget(charmer);
                helper.assertTrue(zombie.getTarget() == skeleton, ZOMBIE_SHOULD_SPARE_CHARMER);
                helper.getLevel().getServer().getPlayerList().remove(charmer);
                helper.succeed();
            });
        });
    }

    /**
     * A charm holds through a save: the charmed zombie loaded back holds it
     * for the same charmer (decision charm-holds-until-struck).
     *
     * @param helper the gametest helper
     */
    public static void charmHoldsThroughASave(GameTestHelper helper) {
        ServerPlayer charmer = SurvivalPlayers.placeIn(helper);
        Mob zombie = charmable(helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, SPAWN_POS));
        helper.runAfterDelay(SETTLE_TICKS, () -> {
            strike(helper, zombie, ABILITY_HEX_CHARM, charmer);
            TagValueOutput saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING,
                    helper.getLevel().registryAccess());
            zombie.save(saved);
            zombie.discard();
            Entity loaded = EntityType.loadEntityRecursive(TagValueInput.create(ProblemReporter.DISCARDING,
                    helper.getLevel().registryAccess(), saved.buildResult()), helper.getLevel(),
                    EntitySpawnReason.LOAD, entity -> entity);
            helper.assertTrue(loaded != null && loaded.hasData(GooAttachments.CHARMED)
                    && loaded.getData(GooAttachments.CHARMED).charmer().equals(charmer.getUUID()),
                    CHARM_SHOULD_RELOAD);
            helper.getLevel().getServer().getPlayerList().remove(charmer);
            helper.succeed();
        });
    }

    /**
     * The charmer's own hit on a charmed zombie ends the charm
     * (decision charm-holds-until-struck).
     *
     * @param helper the gametest helper
     */
    public static void charmBreaksOnTheCharmersHit(GameTestHelper helper) {
        ServerPlayer charmer = SurvivalPlayers.placeIn(helper);
        Mob zombie = charmable(helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, SPAWN_POS));
        helper.runAfterDelay(SETTLE_TICKS, () -> {
            strike(helper, zombie, ABILITY_HEX_CHARM, charmer);
            helper.assertTrue(zombie.hasData(GooAttachments.CHARMED), ZOMBIE_SHOULD_BE_CHARMED);
            zombie.hurtServer(helper.getLevel(), zombie.damageSources().playerAttack(charmer), LIGHT_HIT);
            helper.assertFalse(zombie.hasData(GooAttachments.CHARMED), CHARMERS_HIT_SHOULD_BREAK);
            helper.getLevel().getServer().getPlayerList().remove(charmer);
            helper.succeed();
        });
    }

    /**
     * A charmed slime's touch, which hurts any player it bumps whatever it
     * targets, lands nothing on its charmer, while an uncharmed slime's
     * lands in full (decision charm-glisten-and-icon-over-the-head).
     *
     * @param helper the gametest helper
     */
    public static void charmedSlimeSparesItsCharmer(GameTestHelper helper) {
        ServerPlayer charmer = SurvivalPlayers.placeIn(helper);
        Slime charmed = charmable(helper.spawnWithNoFreeWill(EntityTypes.SLIME, SPAWN_POS));
        Slime wild = helper.spawnWithNoFreeWill(EntityTypes.SLIME, BYSTANDER_POS);
        helper.runAfterDelay(SETTLE_TICKS, () -> {
            strike(helper, charmed, ABILITY_HEX_CHARM, charmer);
            float before = charmer.getHealth();
            charmer.hurtServer(helper.getLevel(), charmer.damageSources().mobAttack(charmed), SLIME_HIT);
            helper.assertTrue(charmer.getHealth() == before, CHARMED_SLIME_SHOULD_SPARE);
            charmer.damageCooldownTime = 0;
            charmer.hurtServer(helper.getLevel(), charmer.damageSources().mobAttack(wild), SLIME_HIT);
            helper.assertTrue(charmer.getHealth() < before, WILD_SLIME_SHOULD_HURT);
            helper.getLevel().getServer().getPlayerList().remove(charmer);
            helper.succeed();
        });
    }

    /**
     * Two free-willed zombies charmed by one charmer, the first set on the
     * second: 40 ticks on, the first targets the second no longer and the
     * second stands at its max health
     * (decision diagnose-and-correct-minions-killing-each-other).
     *
     * @param helper the gametest helper
     */
    public static void charmedZombieSparesACharmedZombie(GameTestHelper helper) {
        ServerPlayer charmer = SurvivalPlayers.placeIn(helper);
        Mob striker = sunproof(charmable(helper.spawn(EntityTypes.ZOMBIE, SPAWN_POS)));
        Mob struck = sunproof(charmable(helper.spawn(EntityTypes.ZOMBIE, BYSTANDER_POS)));
        helper.runAfterDelay(SETTLE_TICKS, () -> {
            strike(helper, striker, ABILITY_HEX_CHARM, charmer);
            strike(helper, struck, ABILITY_HEX_CHARM, charmer);
            helper.assertTrue(striker.hasData(GooAttachments.CHARMED) && struck.hasData(GooAttachments.CHARMED),
                    ZOMBIE_SHOULD_BE_CHARMED);
            striker.setTarget(struck);
            helper.runAfterDelay(MINION_WATCH_TICKS, () -> {
                helper.getLevel().getServer().getPlayerList().remove(charmer);
                helper.assertTrue(striker.getTarget() != struck, MINION_KEPT_AS_TARGET);
                helper.assertTrue(struck.getHealth() == struck.getMaxHealth(),
                        String.format(MINION_HURT, struck.getHealth(), struck.getMaxHealth(), lastHitOf(struck)));
                helper.succeed();
            });
        });
    }

    /**
     * Charm cast through the charm-like delivery at a zombie within reach:
     * the blob darts to the zombie rather than touching it, so the zombie
     * stands uncharmed on the cast's tick, and once the dart lands it holds
     * the charm (decision charm-like-abilities-lock-the-highlighted-mob-on-right-click).
     *
     * @param helper the gametest helper
     */
    public static void charmDartsToTheTakenMobAndCharmsIt(GameTestHelper helper) {
        Identifier charmId = Identifier.parse(ABILITY_HEX_CHARM);
        ServerPlayer caster = SelfDeliveryTests.invoker(helper, GooTypes.HEX, charmId);
        AbilityDefinition charm = AbilityRegistry.of(helper.getLevel()).getAbility(charmId);
        helper.assertTrue(charm != null, ABILITIES_REQUIRED);
        KnownRecipes.teachRequires(caster, charm);
        Mob zombie = charmable(helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, SPAWN_POS));
        helper.runAfterDelay(SETTLE_TICKS, () -> {
            GooThrowHandler.execute(caster, new GooThrowPayload(GooTypes.id(GooTypes.HEX), zombie.getId(),
                    BlockPos.ZERO, NO_FACE, false, ABILITY_HEX_CHARM, caster.getEyePosition(),
                    zombie.getBoundingBox().getCenter()));
            helper.assertFalse(zombie.hasData(GooAttachments.CHARMED), CHARM_SHOULD_DART_NOT_TOUCH);
            helper.runAfterDelay(DART_LANDED_TICKS, () -> {
                helper.getLevel().getServer().getPlayerList().remove(caster);
                helper.assertTrue(zombie.hasData(GooAttachments.CHARMED), ZOMBIE_SHOULD_BE_CHARMED);
                helper.succeed();
            });
        });
    }

    /**
     * A charmed zombie strikes another charmed zombie with its own melee
     * attack: the struck zombie stands at its max health and both still hold
     * their charm (decision diagnose-and-correct-minions-killing-each-other).
     *
     * @param helper the gametest helper
     */
    public static void charmedZombiesHitLandsNothingOnACharmedZombie(GameTestHelper helper) {
        ServerPlayer charmer = SurvivalPlayers.placeIn(helper);
        Mob striker = sunproof(charmable(helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, SPAWN_POS)));
        Mob struck = sunproof(charmable(helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, BYSTANDER_POS)));
        helper.runAfterDelay(SETTLE_TICKS, () -> {
            strike(helper, striker, ABILITY_HEX_CHARM, charmer);
            strike(helper, struck, ABILITY_HEX_CHARM, charmer);
            striker.doHurtTarget(helper.getLevel(), struck);
            helper.getLevel().getServer().getPlayerList().remove(charmer);
            helper.assertTrue(struck.getHealth() == struck.getMaxHealth(), String.format(MINION_HURT,
                    struck.getHealth(), struck.getMaxHealth(), lastHitOf(struck)));
            helper.assertTrue(striker.hasData(GooAttachments.CHARMED) && struck.hasData(GooAttachments.CHARMED),
                    CHARMS_SHOULD_STAND);
            helper.succeed();
        });
    }

    /**
     * An arrow a charmed skeleton shot strikes a charmed zombie: the zombie
     * stands at its max health
     * (decision diagnose-and-correct-minions-killing-each-other).
     *
     * @param helper the gametest helper
     */
    public static void charmedSkeletonsArrowLandsNothingOnACharmedZombie(GameTestHelper helper) {
        ServerPlayer charmer = SurvivalPlayers.placeIn(helper);
        Mob skeleton = charmable(helper.spawnWithNoFreeWill(EntityTypes.SKELETON, SPAWN_POS));
        Mob zombie = sunproof(charmable(helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, BYSTANDER_POS)));
        helper.runAfterDelay(SETTLE_TICKS, () -> {
            strike(helper, skeleton, ABILITY_HEX_CHARM, charmer);
            strike(helper, zombie, ABILITY_HEX_CHARM, charmer);
            Arrow arrow = new Arrow(helper.getLevel(), skeleton, new ItemStack(Items.ARROW), null);
            zombie.hurtServer(helper.getLevel(), zombie.damageSources().arrow(arrow, skeleton), ARROW_HIT);
            helper.getLevel().getServer().getPlayerList().remove(charmer);
            helper.assertTrue(zombie.getHealth() == zombie.getMaxHealth(), String.format(MINION_HURT,
                    zombie.getHealth(), zombie.getMaxHealth(), lastHitOf(zombie)));
            helper.succeed();
        });
    }

    private static String lastHitOf(Mob mob) {
        return mob.getLastDamageSource() == null ? "none" : mob.getLastDamageSource().getMsgId();
    }

    /**
     * Crowns a zombie with a leather helmet, since the bay stands open to the
     * sky and a bare-headed zombie's sunburn would pass for a hit.
     *
     * @param zombie the zombie
     * @return the zombie, helmeted
     */
    private static Mob sunproof(Mob zombie) {
        zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        return zombie;
    }

    /**
     * Stands a mob a charm test charms at a max health its charm's chance stands whole at.
     *
     * @param mob the mob
     * @param <T> the mob's class
     * @return the mob, at full health
     */
    private static <T extends Mob> T charmable(T mob) {
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(CERTAIN_CHARM_HEALTH);
        mob.setHealth(mob.getMaxHealth());
        return mob;
    }

    /**
     * Seal's first hit curses a zombie: a player walked onto it sets off a
     * warp away, and a second Seal hit exiles it from existence
     * (decision zone-curses-with-ender-shimmer).
     *
     * @param helper the gametest helper
     */
    @SuppressWarnings("removal") // vanilla marks the mock server player helper for removal and names no replacement
    public static void sealWarpsThenExiles(GameTestHelper helper) {
        Mob zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, SPAWN_POS);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setPos(zombie.getX(), zombie.getY() + PLAYER_OUT_OF_REACH_ABOVE, zombie.getZ());
        helper.runAfterDelay(SETTLE_TICKS, () -> {
            strikeWithAWarpInTheBay(helper, zombie);
            helper.assertTrue(SealEvents.curseOf(zombie) != null, SHOULD_BE_CURSED);
            Vec3 home = zombie.position();
            zombie.getRandom().setSeed(SEAL_WARP_SEED);
            player.setPos(home);
            // the warp lands on the zombie's next tick, then the zombie is brought home, where the test's chunks
            // keep it ticking, and the second Seal lands on it
            helper.runAfterDelay(1, () -> {
                helper.assertTrue(zombie.position().distanceTo(home) > IN_BAY_RADIUS, SHOULD_WARP);
                player.setPos(home.add(0, PLAYER_OUT_OF_REACH_ABOVE, 0));
                zombie.teleportTo(home.x, home.y, home.z);
                strike(helper, zombie, ABILITY_ENDER_SEAL);
                helper.assertTrue(zombie.isRemoved(), SHOULD_BE_EXILED);
                helper.succeed();
            });
        });
    }

    /**
     * A cursed zombie's warp lands it past the curse's radius from the player
     * standing on it on every stream its random draws: the seeded stream is
     * shifted one draw further each tick, and each warp is read on the next.
     *
     * @param helper the gametest helper
     */
    @SuppressWarnings("removal") // vanilla marks the mock server player helper for removal and names no replacement
    public static void sealWarpLandsPastTheRadiusOnEveryDraw(GameTestHelper helper) {
        Mob zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, SPAWN_POS);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.setPos(zombie.getX(), zombie.getY() + PLAYER_OUT_OF_REACH_ABOVE, zombie.getZ());
        helper.runAfterDelay(SETTLE_TICKS, () -> {
            strikeWithAWarpInTheBay(helper, zombie);
            helper.assertTrue(SealEvents.curseOf(zombie) != null, SHOULD_BE_CURSED);
            warpOnShiftedDraws(helper, zombie, player, zombie.position(), 0);
        });
    }

    /**
     * Brings the cursed zombie home under the player with its random seeded
     * and then shifted, and reads on the next tick that its warp landed past
     * the radius, then sweeps the next shift.
     *
     * @param helper the gametest helper
     * @param zombie the cursed zombie
     * @param player the player standing on it
     * @param home   where the zombie warps from
     * @param shift  the draws spent after the seed
     */
    private static void warpOnShiftedDraws(GameTestHelper helper, Mob zombie, ServerPlayer player, Vec3 home,
            int shift) {
        zombie.teleportTo(home.x, home.y, home.z);
        zombie.setDeltaMovement(Vec3.ZERO);
        zombie.getRandom().setSeed(SEAL_WARP_SEED);
        for (int spent = 0; spent < shift; spent++) {
            zombie.getRandom().nextFloat();
        }
        player.setPos(home);
        helper.runAfterDelay(1, () -> {
            Vec3 landed = zombie.position();
            helper.assertTrue(landed.distanceTo(player.position()) > IN_BAY_RADIUS,
                    SHOULD_LAND_PAST_THE_RADIUS + ": shift " + shift + " landed " + landed.subtract(home));
            if (shift + 1 < SEAL_WARP_SHIFTS) {
                warpOnShiftedDraws(helper, zombie, player, home, shift + 1);
            } else {
                helper.succeed();
            }
        });
    }

    /**
     * Lands Seal's first hit with its curse's radius and range held small for
     * the call, so the warps it rolls land inside the test's own bay rather
     * than on whatever the bays around it hold.
     * gametests-waiting-on-a-random-draw-are-found-and-made-deterministic
     *
     * @param helper the gametest helper
     * @param zombie the zombie struck
     */
    private static void strikeWithAWarpInTheBay(GameTestHelper helper, Mob zombie) {
        AbilityRegistrySource held = (AbilityRegistrySource) helper.getLevel().getServer().getServerResources()
                .managers();
        AbilityRegistry shipped = held.abilityRegistry();
        held.holdAbilityRegistry(HeldAbilitySteps.withStepFields(shipped, Identifier.parse(ABILITY_ENDER_SEAL),
                SEAL_STEP, Map.of(SEAL_RADIUS, IN_BAY_RADIUS, SEAL_RANGE, IN_BAY_RANGE)));
        try {
            strike(helper, zombie, ABILITY_ENDER_SEAL);
        } finally {
            held.holdAbilityRegistry(shipped);
        }
    }

    /**
     * Unstable explode is a program of one explode step at the target,
     * whose tnt blast hurts the struck mob and breaks the dirt beside it.
     *
     * @param helper the gametest helper
     */
    public static void unstableExplode(GameTestHelper helper) {
        helper.setBlock(BLAST_DIRT_POS, Blocks.DIRT);
        Mob mob = helper.spawnWithNoFreeWill(EntityTypes.COW, SPAWN_POS);
        float before = mob.getHealth();
        helper.runAfterDelay(SETTLE_TICKS, () -> {
            strike(helper, mob, ABILITY_UNSTABLE_BLAST);
            helper.assertTrue(mob.getHealth() < before, SHOULD_TAKE_DAMAGE);
            helper.assertBlockNotPresent(Blocks.DIRT, BLAST_DIRT_POS);
            helper.succeed();
        });
    }
}
