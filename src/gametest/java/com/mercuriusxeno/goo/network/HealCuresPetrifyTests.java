package com.mercuriusxeno.goo.network;

import com.mercuriusxeno.goo.Goo;
import com.mercuriusxeno.goo.ability.AbilityDefinition;
import com.mercuriusxeno.goo.ability.AbilityRegistry;
import com.mercuriusxeno.goo.ability.petrify.Petrification;
import com.mercuriusxeno.goo.ability.petrify.PetrifyEvents;
import com.mercuriusxeno.goo.ability.petrify.Statues;
import com.mercuriusxeno.goo.ability.program.DrainPetrifyStep;
import com.mercuriusxeno.goo.ability.program.PlacementPrice;
import com.mercuriusxeno.goo.data.GooFraction;
import com.mercuriusxeno.goo.data.GooValues;
import com.mercuriusxeno.goo.block.statue.StatueBlockEntity;
import com.mercuriusxeno.goo.gametest.GooTestFunctions;
import com.mercuriusxeno.goo.gametest.KnownRecipes;
import com.mercuriusxeno.goo.gametest.RegistersGameTests;
import com.mercuriusxeno.goo.item.GooSourceScanner;
import com.mercuriusxeno.goo.item.GooStacks;
import com.mercuriusxeno.goo.registry.GooAttachments;
import com.mercuriusxeno.goo.registry.GooBlocks;
import com.mercuriusxeno.goo.registry.GooItems;
import com.mercuriusxeno.goo.type.GooTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Gametests for jelly Heal on petrification: a held stream drains a penned
 * zombie's petrify gauge faster than the fog's own drain, and empties a
 * nearly full one, taking its slow with it
 * (decision heal-stream-drains-the-petrify-gauge); its first touch wakes a
 * statue into its mob, nearly stone, which the held stream then drains
 * (decision heal-wakes-a-statue-at-a-nearly-full-gauge); and the mob it wakes
 * is the mob the statue was, name, gear, owner and trades, or a fresh one of
 * its type for a statue saved before statues kept the mob
 * (decision statue-keeps-the-whole-mob).
 */
@RegistersGameTests
public final class HealCuresPetrifyTests {
    private static final String HEAL_DRAINS_IN_CONE = "heal_drains_the_petrify_gauge_in_its_cone";
    private static final String HEAL_EMPTIES_NEARLY_FULL = "heal_empties_a_nearly_full_petrify_gauge";
    private static final String HEAL_WAKES_STATUE = "heal_wakes_a_statue_into_its_mob";
    private static final String HEAL_DRAINS_WOKEN_STONE = "heal_drains_the_stone_off_a_woken_mob";
    private static final String HEAL_RETURNS_NAMED_ARMED = "heal_returns_the_named_armed_zombie";
    private static final String HEAL_RETURNS_OWNER_AND_TRADES = "heal_returns_the_owned_wolf_and_the_trading_villager";
    private static final String HEAL_WAKES_OLD_STATUE = "heal_wakes_an_old_statue_as_a_fresh_mob";
    private static final String HEAL_RETURNS_BOATED_VILLAGER = "heal_returns_the_villager_that_rode_a_boat";
    private static final String COPIED_STATUE_STAYS = "heal_leaves_a_copied_statue_whose_mob_lives";
    private static final String HEAL_DRAINS_BETWEEN_PULSES = "heal_drains_the_petrify_gauge_between_pulses";
    /** The second of the two held ticks after the first pulse that the gauge test reads. */
    private static final int LAST_BETWEEN_TICK = 3;
    private static final String SHOULD_SPAN_BETWEEN =
            "Heal's pulse interval should leave held ticks 2 through %d between pulses, reads %d";
    private static final String SHOULD_DRAIN_BETWEEN = "On held tick %d the gauge should drop from %s, reads %s";
    private static final String SHOULD_PULSE_FIRST =
            "Heal's pulse should harm the zombie on held tick 1 alone of the first three; on tick %d it harmed: %s";

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, HEAL_DRAINS_IN_CONE, HealCuresPetrifyTests::healDrainsTheGaugeInItsCone);
        GooTestFunctions.registerTest(registrar, HEAL_EMPTIES_NEARLY_FULL, HealCuresPetrifyTests::healEmptiesANearlyFullGauge);
        GooTestFunctions.registerTest(registrar, HEAL_WAKES_STATUE, HealCuresPetrifyTests::healWakesAStatueIntoItsMob);
        GooTestFunctions.registerTest(registrar, HEAL_DRAINS_WOKEN_STONE, HealCuresPetrifyTests::healDrainsTheStoneOffAWokenMob);
        GooTestFunctions.registerTest(registrar, HEAL_RETURNS_NAMED_ARMED, HealCuresPetrifyTests::healReturnsTheNamedArmedZombie);
        GooTestFunctions.registerTest(registrar, HEAL_RETURNS_OWNER_AND_TRADES,
                HealCuresPetrifyTests::healReturnsTheOwnedWolfAndTheTradingVillager);
        GooTestFunctions.registerTest(registrar, HEAL_WAKES_OLD_STATUE, HealCuresPetrifyTests::healWakesAnOldStatueAsAFreshMob);
        GooTestFunctions.registerTest(registrar, HEAL_RETURNS_BOATED_VILLAGER,
                HealCuresPetrifyTests::healReturnsTheVillagerThatRodeABoat);
        GooTestFunctions.registerTest(registrar, COPIED_STATUE_STAYS, HealCuresPetrifyTests::aCopiedStatueStaysWhenItsMobLives);
        GooTestFunctions.registerTest(registrar, HEAL_DRAINS_BETWEEN_PULSES,
                HealCuresPetrifyTests::healDrainsTheGaugeBetweenPulses);
        GooTestFunctions.registerTest(registrar, HEAL_PAYS_PER_HEALTH, HealCuresPetrifyTests::healPaysAPricePerHealthPoint);
        GooTestFunctions.registerTest(registrar, HEAL_PAYS_PER_GAUGE_POINT,
                HealCuresPetrifyTests::healPaysAPricePerGaugePointDrained);
        GooTestFunctions.registerTest(registrar, HEAL_PAYS_NOTHING_ON_THE_WHOLE,
                HealCuresPetrifyTests::healPaysNothingOnTargetsAtFullHealth);
        GooTestFunctions.registerTest(registrar, HEAL_RESTORES_NO_UNPAID_HEALTH,
                HealCuresPetrifyTests::healRestoresNoHealthItCannotPayFor);
    }

    private static final String HEAL_PAYS_PER_HEALTH = "heal_pays_a_price_per_health_point_restored";
    private static final String HEAL_PAYS_PER_GAUGE_POINT = "heal_pays_a_price_per_gauge_point_drained";
    private static final String HEAL_PAYS_NOTHING_ON_THE_WHOLE = "heal_pays_nothing_on_targets_at_full_health";
    private static final String HEAL_RESTORES_NO_UNPAID_HEALTH = "heal_pays_for_and_restores_no_health_it_cannot_afford";
    /** The health a wounded cow stands at, well short of its full health. */
    private static final float WOUNDED_HEALTH = 2;
    /** Three of Heal's pulses on the cow. */
    private static final int HEALING_TICKS = 30;
    /** Three seconds of a hold on targets at full health. */
    private static final int WHOLE_HOLD_TICKS = 60;
    /** Ticks after a hold ends before its reading, so a last tick's charge stands. */
    private static final int PRICED_SETTLE_TICKS = 2;
    private static final String SHOULD_RESTORE = "Heal should restore the wounded cow some health";
    private static final String SHOULD_DRAIN_SOME = "Heal should drain some of the cow's stone gauge";
    private static final String SHOULD_RESTORE_ONE = "Heal holding one point's price should restore one point, restored %s";
    private static final String SHOULD_RUN_OUT = "The player should hold no jelly goo, holds %d";
    private static final String DRAINED_WRONG = "The hold should drain %s mb of jelly goo, drained %d (%s points)";

    /**
     * A Heal hold on a badly wounded cow restores health with each pulse:
     * the player's jelly goo falls by the health price for each point
     * restored, and nothing for the ticks held.
     * heal-pays-per-health-restored-and-gauge-drained
     *
     * @param helper the gametest helper
     */
    public static void healPaysAPricePerHealthPoint(GameTestHelper helper) {
        Mob cow = pennedCow(helper, TARGET_POS);
        cow.setHealth(WOUNDED_HEALTH);
        ServerPlayer player = healer(helper);
        int before = jellyHeld(player);
        hold(helper, player, 1, HEALING_TICKS);
        helper.runAfterDelay(HEALING_TICKS + PRICED_SETTLE_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            float restored = cow.getHealth() - WOUNDED_HEALTH;
            helper.assertTrue(restored > 0, SHOULD_RESTORE);
            assertJellyDrained(helper, PlacementPrice.pointsPriced(healthPrice(helper), restored),
                    before - jellyHeld(player), restored);
            helper.succeed();
        });
    }

    /**
     * A Heal hold on a cow at full health with its stone gauge half full
     * drains the gauge: the player's jelly goo falls by the gauge price for
     * each point drained, and nothing for the health the cow already has.
     * heal-pays-per-health-restored-and-gauge-drained
     *
     * @param helper the gametest helper
     */
    public static void healPaysAPricePerGaugePointDrained(GameTestHelper helper) {
        Mob cow = pennedCow(helper, TARGET_POS);
        petrifyPartway(helper, cow, HALF_GAUGE);
        ServerPlayer player = healer(helper);
        int before = jellyHeld(player);
        hold(helper, player, 1, SHORT_HOLD_TICKS);
        helper.runAfterDelay(SHORT_HOLD_TICKS + PRICED_SETTLE_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            float drained = HALF_GAUGE - cow.getData(GooAttachments.PETRIFICATION).gauge();
            helper.assertTrue(drained > 0, SHOULD_DRAIN_SOME);
            assertJellyDrained(helper, PlacementPrice.pointsPriced(gaugePrice(helper), drained),
                    before - jellyHeld(player), drained);
            helper.succeed();
        });
    }

    /**
     * A Heal hold from a player at full health on a cow at full health with
     * no stone gauge, the stream reaching both, for several seconds restores
     * and drains nothing, and leaves the player's jelly goo as it started.
     * heal-pays-per-health-restored-and-gauge-drained
     *
     * @param helper the gametest helper
     */
    public static void healPaysNothingOnTargetsAtFullHealth(GameTestHelper helper) {
        pennedCow(helper, TARGET_POS);
        ServerPlayer player = healer(helper);
        int before = jellyHeld(player);
        hold(helper, player, 1, WHOLE_HOLD_TICKS);
        helper.runAfterDelay(WHOLE_HOLD_TICKS + PRICED_SETTLE_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            assertJellyDrained(helper, GooFraction.ZERO, before - jellyHeld(player), 0);
            helper.succeed();
        });
    }

    /**
     * A full-health player holding exactly one health point's price holds
     * Heal on a badly wounded cow through three pulses: the cow stands one
     * point healthier and the jelly goo runs out.
     * heal-pays-per-health-restored-and-gauge-drained
     *
     * @param helper the gametest helper
     */
    public static void healRestoresNoHealthItCannotPayFor(GameTestHelper helper) {
        Mob cow = pennedCow(helper, TARGET_POS);
        cow.setHealth(WOUNDED_HEALTH);
        ServerPlayer player = healer(helper);
        GooSourceScanner.deplete(player, GooTypes.JELLY, jellyHeld(player) - healthPrice(helper).ceiling());
        hold(helper, player, 1, HEALING_TICKS);
        helper.runAfterDelay(HEALING_TICKS + PRICED_SETTLE_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            float restored = cow.getHealth() - WOUNDED_HEALTH;
            helper.assertTrue(restored == 1, String.format(SHOULD_RESTORE_ONE, restored));
            helper.assertTrue(jellyHeld(player) == 0, String.format(SHOULD_RUN_OUT, jellyHeld(player)));
            helper.succeed();
        });
    }

    /**
     * Rings a cell with glass two high, floors it with stone and stands a cow in it with no will of its own.
     *
     * @param helper the gametest helper
     * @param pos    the cell
     * @return the cow
     */
    private static Mob pennedCow(GameTestHelper helper, BlockPos pos) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            helper.setBlock(pos.relative(side), Blocks.GLASS);
            helper.setBlock(pos.relative(side).above(), Blocks.GLASS);
        }
        helper.setBlock(pos.below(), Blocks.STONE);
        return helper.spawnWithNoFreeWill(EntityTypes.COW, pos);
    }

    /**
     * Heal's price for each point of health it restores, its cost, read from the loaded definition.
     *
     * @param helper the gametest helper
     * @return the exact price in mb
     */
    private static GooFraction healthPrice(GameTestHelper helper) {
        return StreamDeliveryTests.jellyHeal(helper).cost().exactIn(GooValues.of(helper.getLevel()));
    }

    /**
     * Heal's price for each point of stone gauge it drains, its drain step's point cost, read from the loaded
     * definition.
     *
     * @param helper the gametest helper
     * @return the exact price in mb
     */
    private static GooFraction gaugePrice(GameTestHelper helper) {
        AbilityDefinition heal = StreamDeliveryTests.jellyHeal(helper);
        DrainPetrifyStep drain = heal.behaviors().stream().filter(DrainPetrifyStep.class::isInstance)
                .map(DrainPetrifyStep.class::cast).findFirst().orElseThrow();
        return heal.cost().unitPriceIn(drain.pointCost(), () -> GooValues.of(helper.getLevel()));
    }

    private static int jellyHeld(ServerPlayer player) {
        return GooSourceScanner.aggregateAvailable(player).getOrDefault(GooTypes.JELLY, 0);
    }

    /**
     * Asserts a hold drained the whole mb an exact price comes to, the part
     * of a mb overpaid banked in the player's remainder.
     *
     * @param helper  the gametest helper
     * @param price   the exact price the hold should pay
     * @param drained the mb the hold drained
     * @param points  the points the price counts, for the message
     */
    private static void assertJellyDrained(GameTestHelper helper, GooFraction price, int drained, float points) {
        helper.assertTrue(drained == price.ceiling(), String.format(DRAINED_WRONG, price, drained, points));
    }

    /**
     * A part-petrified zombie in Heal's cone through the hold's first three
     * ticks: the first is a pulse, harming it, and the two after it fall
     * between pulses, leaving its health, yet on each of the three the
     * zombie's gauge reads lower after the tick's stream than before it.
     * diagnose-and-correct-heal-spamming-zombie-noises
     *
     * @param helper the gametest helper
     */
    public static void healDrainsTheGaugeBetweenPulses(GameTestHelper helper) {
        Mob zombie = pennedZombie(helper, TARGET_POS);
        petrifyPartway(helper, zombie, HALF_GAUGE);
        ServerPlayer player = healer(helper);
        int every = StreamDeliveryTests.healPulseOf(StreamDeliveryTests.jellyHeal(helper)).every();
        helper.assertTrue(every > LAST_BETWEEN_TICK, String.format(SHOULD_SPAN_BETWEEN, LAST_BETWEEN_TICK, every));
        for (int held = 1; held <= LAST_BETWEEN_TICK; held++) {
            int tick = held;
            helper.runAfterDelay(held, () -> {
                float before = zombie.getData(GooAttachments.PETRIFICATION).gauge();
                float healthBefore = zombie.getHealth();
                GooStreamHandler.streamTick(player, healTick(player));
                float after = zombie.getData(GooAttachments.PETRIFICATION).gauge();
                helper.assertTrue(after < before, String.format(SHOULD_DRAIN_BETWEEN, tick, before, after));
                // the zombie's health shows the pulse: the first tick harms it, the two after it fall between pulses
                boolean pulsed = zombie.getHealth() < healthBefore;
                helper.assertTrue(pulsed == (tick == 1), String.format(SHOULD_PULSE_FIRST, tick, pulsed));
            });
        }
        helper.runAfterDelay(LAST_BETWEEN_TICK + 1, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            helper.succeed();
        });
    }

    private static final BlockPos STAND_POS = new BlockPos(0, 1, 2);
    /** Three blocks east of the player, at its height, on a block the test lays. */
    private static final BlockPos TARGET_POS = STAND_POS.east(3);
    /** Beside the player, some seventy degrees off the cone's axis, so the stream never reaches it. */
    private static final BlockPos OUTSIDE_POS = STAND_POS.east().south(3);
    /** The yaw a player faces east, toward +x, at. */
    private static final float FACING_EAST = -90f;
    /** Pitch down from the eye toward the zombie's middle three blocks off. */
    private static final float LOOKING_AT_ZOMBIE = 12f;
    private static final int HELD_GOO = 6;
    /** A gauge halfway to a statue. */
    private static final float HALF_GAUGE = Petrification.FULL / 2;
    /** A gauge one short of a statue. */
    private static final float NEARLY_FULL_GAUGE = Petrification.FULL - 1;
    /** Held ticks inside the fog's own drain delay, so only the stream lowers a gauge. */
    private static final int SHORT_HOLD_TICKS = 10;
    /**
     * Held ticks well short of the 200 the fog's own drain takes over a full
     * gauge; the fog's drain alone leaves a nearly full gauge near seventy here.
     */
    private static final int EMPTYING_HOLD_TICKS = 80;
    private static final Identifier JELLY_HEAL = Identifier.parse("goo:jelly_heal");
    private static final Identifier SLOW_ID = Identifier.fromNamespaceAndPath(Goo.MODID, "petrify_slow");
    private static final String ABILITY_REQUIRED = "Ability registry must hold jelly_heal";
    private static final String SHOULD_DRAIN_FASTER =
            "The streamed zombie's gauge should read below the unstreamed one's %s, reads %s";
    private static final String SHOULD_EMPTY = "Heal should empty a nearly full gauge within %d ticks, it reads %s";
    private static final String SHOULD_LOSE_SLOW = "A zombie whose gauge Heal emptied should wear no petrify slow";
    /** A yaw no zombie faces by chance, so the woken zombie facing it faces the statue's way. */
    private static final float STATUE_YAW = 37f;
    private static final float YAW_TOLERANCE = 0.01f;
    /** The tick the test turns its zombie to a statue, and the tick Heal's stream first reaches it. */
    private static final int ENCASE_TICK = 1;
    private static final int WAKE_TICK = 2;
    /** Held ticks after the wake, inside the 200 the fog's own drain takes over a full gauge. */
    private static final int DRAIN_AFTER_WAKE_TICKS = 100;
    private static final String SHOULD_WAKE_ONE = "Heal should wake the statue into one %s in its cell, found %d";
    private static final String SHOULD_FACE = "The woken zombie should face the statue's yaw %s, faces %s";
    private static final String SHOULD_BE_BABY = "The woken zombie should be a baby as its statue was";
    private static final String SHOULD_BE_ALONE =
            "The woken zombie should be the only entity the statue leaves, the bay holds %s";
    private static final String SHOULD_WAKE_NEARLY_FULL =
            "The woken zombie's gauge should stand above zero and below full on waking, reads %s";
    private static final String SHOULD_WAKE_SLOWED = "The woken zombie should wear the petrify slow on waking";
    private static final String SHOULD_DRAIN_WOKEN =
            "Heal held on the woken zombie should empty its gauge within %d ticks, it reads %s";

    /** One cell north of the target, still inside Heal's cone, for a second statue beside the first. */
    private static final BlockPos BESIDE_TARGET_POS = TARGET_POS.north();
    private static final String ZOMBIE_NAME = "Gerald";
    private static final String SHOULD_KEEP_UUID = "The woken zombie should keep the UUID %s, holds %s";
    private static final String SHOULD_KEEP_NAME = "The woken zombie should keep the name %s, holds %s";
    private static final String SHOULD_KEEP_HELD = "The woken zombie should hold the %s it held, holds %s";
    private static final String SHOULD_KEEP_OWNER = "The woken wolf should be owned by %s, is owned by %s";
    private static final String SHOULD_KEEP_TRADES = "The woken villager should offer %s, offers %s";
    private static final String SHOULD_OFFER_BEFORE = "The librarian should offer trades before it is petrified";
    private static final String TAG_ENTITY = "entity";
    private static final String TAG_YAW = "yaw";
    private static final String TAG_BABY = "baby";
    private static final String TAG_EXPERIENCE = "experience";
    private static final int OLD_STATUE_EXPERIENCE = 5;
    private static final String SHOULD_HOLD_STATUE = "The placed statue block should hold a statue block entity";

    private static final String VILLAGER_NAME = "Edna";
    private static final String SHOULD_RIDE = "The villager should sit in its boat before it is petrified";
    private static final String SHOULD_KEEP_VILLAGER_UUID = "The woken villager should keep the UUID %s, holds %s";
    private static final String SHOULD_KEEP_VILLAGER_NAME = "The woken villager should keep the name %s, holds %s";
    private static final String SHOULD_LEAVE_ONE_STATUE =
            "Of two statues holding one mob, the one whose mob already lives should stay standing; %d stand";
    private static final String SHOULD_WAKE_ONE_ZOMBIE = "Two statues holding one mob should wake one zombie, woke %d";

    private HealCuresPetrifyTests() {
    }

    /**
     * A named librarian seated in a boat becomes a statue, and Heal's stream
     * wakes it: the villager standing in the cell holds the UUID, the name
     * and the trades it held in the boat.
     *
     * @param helper the gametest helper
     */
    public static void healReturnsTheVillagerThatRodeABoat(GameTestHelper helper) {
        ServerPlayer player = healer(helper);
        helper.setBlock(TARGET_POS.below(), Blocks.STONE);
        Boat boat = helper.spawn(EntityTypes.OAK_BOAT, TARGET_POS);
        Villager villager = helper.spawnWithNoFreeWill(EntityTypes.VILLAGER, TARGET_POS);
        villager.setCustomName(Component.literal(VILLAGER_NAME));
        villager.setVillagerData(villager.getVillagerData()
                .withProfession(helper.getLevel().registryAccess(), VillagerProfession.LIBRARIAN));
        helper.assertTrue(villager.startRiding(boat, true, true), SHOULD_RIDE);
        List<String> offers = offersOf(villager);
        helper.assertFalse(offers.isEmpty(), SHOULD_OFFER_BEFORE);
        UUID uuid = villager.getUUID();
        Component name = villager.getCustomName();
        helper.runAfterDelay(ENCASE_TICK, () -> Statues.encase(helper.getLevel(), villager, null));
        helper.runAfterDelay(WAKE_TICK, () -> {
            GooStreamHandler.streamTick(player, healTick(player));
            helper.getLevel().getServer().getPlayerList().remove(player);
            Villager woken = wokenIn(helper, Villager.class, TARGET_POS);
            helper.assertTrue(uuid.equals(woken.getUUID()),
                    String.format(SHOULD_KEEP_VILLAGER_UUID, uuid, woken.getUUID()));
            helper.assertTrue(Objects.equals(name, woken.getCustomName()),
                    String.format(SHOULD_KEEP_VILLAGER_NAME, name, woken.getCustomName()));
            List<String> wokenOffers = offersOf(woken);
            helper.assertTrue(offers.equals(wokenOffers), String.format(SHOULD_KEEP_TRADES, offers, wokenOffers));
            helper.succeed();
        });
    }

    /**
     * A zombie's statue copied, block entity data and all, into a second
     * cell, and both woken by one tick of Heal's stream: one zombie wakes,
     * and the statue whose mob the level already holds stays standing rather
     * than vanishing with its mob.
     *
     * @param helper the gametest helper
     */
    public static void aCopiedStatueStaysWhenItsMobLives(GameTestHelper helper) {
        Mob zombie = standingZombie(helper, TARGET_POS);
        helper.setBlock(BESIDE_TARGET_POS.below(), Blocks.STONE);
        ServerPlayer player = healer(helper);
        helper.runAfterDelay(ENCASE_TICK, () -> {
            Statues.encase(helper.getLevel(), zombie, null);
            CompoundTag statueData = helper.getBlockEntity(TARGET_POS, StatueBlockEntity.class)
                    .saveCustomOnly(helper.getLevel().registryAccess());
            helper.setBlock(BESIDE_TARGET_POS, GooBlocks.STATUE.get());
            helper.getBlockEntity(BESIDE_TARGET_POS, StatueBlockEntity.class).loadCustomOnly(
                    TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), statueData));
        });
        helper.runAfterDelay(WAKE_TICK, () -> {
            GooStreamHandler.streamTick(player, healTick(player));
            helper.getLevel().getServer().getPlayerList().remove(player);
            int statues = statueAt(helper, TARGET_POS) + statueAt(helper, BESIDE_TARGET_POS);
            int zombies = helper.getLevel().getEntitiesOfClass(Zombie.class, helper.getBounds(), Zombie::isAlive).size();
            helper.assertTrue(zombies == 1, String.format(SHOULD_WAKE_ONE_ZOMBIE, zombies));
            helper.assertTrue(statues == 1, String.format(SHOULD_LEAVE_ONE_STATUE, statues));
            helper.succeed();
        });
    }

    private static int statueAt(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockState(pos).is(GooBlocks.STATUE.get()) ? 1 : 0;
    }

    /**
     * A zombie named and armed with a sword becomes a statue, and Heal's
     * stream wakes it: the zombie standing in the cell holds the UUID, the
     * name and the sword it held before.
     *
     * @param helper the gametest helper
     */
    public static void healReturnsTheNamedArmedZombie(GameTestHelper helper) {
        Mob zombie = standingZombie(helper, TARGET_POS);
        zombie.setCustomName(Component.literal(ZOMBIE_NAME));
        zombie.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        UUID uuid = zombie.getUUID();
        Component name = zombie.getCustomName();
        ItemStack held = zombie.getMainHandItem().copy();
        ServerPlayer player = healer(helper);
        helper.runAfterDelay(ENCASE_TICK, () -> Statues.encase(helper.getLevel(), zombie, null));
        helper.runAfterDelay(WAKE_TICK, () -> {
            GooStreamHandler.streamTick(player, healTick(player));
            helper.getLevel().getServer().getPlayerList().remove(player);
            Zombie woken = wokenIn(helper, Zombie.class, TARGET_POS);
            helper.assertTrue(uuid.equals(woken.getUUID()), String.format(SHOULD_KEEP_UUID, uuid, woken.getUUID()));
            helper.assertTrue(Objects.equals(name, woken.getCustomName()),
                    String.format(SHOULD_KEEP_NAME, name, woken.getCustomName()));
            helper.assertTrue(ItemStack.matches(held, woken.getMainHandItem()),
                    String.format(SHOULD_KEEP_HELD, held, woken.getMainHandItem()));
            helper.succeed();
        });
    }

    /**
     * A wolf tamed to the player and a librarian with its trades become
     * statues side by side, and Heal's stream wakes both: the wolf is owned
     * by the player it was, and the villager offers the trades it offered.
     *
     * @param helper the gametest helper
     */
    public static void healReturnsTheOwnedWolfAndTheTradingVillager(GameTestHelper helper) {
        ServerPlayer player = healer(helper);
        helper.setBlock(TARGET_POS.below(), Blocks.STONE);
        Wolf wolf = helper.spawnWithNoFreeWill(EntityTypes.WOLF, TARGET_POS);
        wolf.tame(player);
        helper.setBlock(BESIDE_TARGET_POS.below(), Blocks.STONE);
        Villager villager = helper.spawnWithNoFreeWill(EntityTypes.VILLAGER, BESIDE_TARGET_POS);
        villager.setVillagerData(villager.getVillagerData()
                .withProfession(helper.getLevel().registryAccess(), VillagerProfession.LIBRARIAN));
        List<String> offers = offersOf(villager);
        helper.assertFalse(offers.isEmpty(), SHOULD_OFFER_BEFORE);
        UUID owner = player.getUUID();
        helper.runAfterDelay(ENCASE_TICK, () -> {
            Statues.encase(helper.getLevel(), wolf, null);
            Statues.encase(helper.getLevel(), villager, null);
        });
        helper.runAfterDelay(WAKE_TICK, () -> {
            GooStreamHandler.streamTick(player, healTick(player));
            Wolf wokenWolf = wokenIn(helper, Wolf.class, TARGET_POS);
            Villager wokenVillager = wokenIn(helper, Villager.class, BESIDE_TARGET_POS);
            UUID wokenOwner = wokenWolf.getOwnerReference() == null ? null : wokenWolf.getOwnerReference().getUUID();
            helper.getLevel().getServer().getPlayerList().remove(player);
            helper.assertTrue(owner.equals(wokenOwner), String.format(SHOULD_KEEP_OWNER, owner, wokenOwner));
            List<String> wokenOffers = offersOf(wokenVillager);
            helper.assertTrue(offers.equals(wokenOffers), String.format(SHOULD_KEEP_TRADES, offers, wokenOffers));
            helper.succeed();
        });
    }

    /**
     * A statue block whose save holds the mob's type, yaw, baby flag and
     * experience and no saved mob, as statues saved before statues kept the
     * mob do, wakes under Heal's stream as a living zombie in its cell.
     *
     * @param helper the gametest helper
     */
    public static void healWakesAnOldStatueAsAFreshMob(GameTestHelper helper) {
        helper.setBlock(TARGET_POS, GooBlocks.STATUE.get());
        BlockEntity placed = helper.getBlockEntity(TARGET_POS, BlockEntity.class);
        helper.assertTrue(placed instanceof StatueBlockEntity, SHOULD_HOLD_STATUE);
        CompoundTag old = new CompoundTag();
        old.putString(TAG_ENTITY, BuiltInRegistries.ENTITY_TYPE.getKey(EntityTypes.ZOMBIE).toString());
        old.putFloat(TAG_YAW, STATUE_YAW);
        old.putBoolean(TAG_BABY, false);
        old.putInt(TAG_EXPERIENCE, OLD_STATUE_EXPERIENCE);
        placed.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), old));
        ServerPlayer player = healer(helper);
        helper.runAfterDelay(WAKE_TICK, () -> {
            GooStreamHandler.streamTick(player, healTick(player));
            helper.getLevel().getServer().getPlayerList().remove(player);
            wokenIn(helper, Zombie.class, TARGET_POS);
            helper.assertBlockPresent(Blocks.AIR, TARGET_POS);
            helper.succeed();
        });
    }

    /**
     * A villager's offers, each read as what it costs and what it gives, so
     * two villagers' offers compare.
     *
     * @param villager the villager
     * @return one line per offer
     */
    private static List<String> offersOf(Villager villager) {
        return villager.getOffers().stream()
                .map(offer -> offer.getCostA() + " + " + offer.getCostB() + " -> " + offer.getResult()
                        + " " + offer.getResult().getComponentsPatch())
                .toList();
    }

    /**
     * A baby zombie turned to face an odd yaw becomes a statue, and Heal's
     * stream reaches it once: on that tick one baby zombie stands in the
     * statue's cell facing that yaw, the cell holds air, and nothing else the
     * statue would drop lies in the bay.
     *
     * @param helper the gametest helper
     */
    public static void healWakesAStatueIntoItsMob(GameTestHelper helper) {
        Mob zombie = pennedZombie(helper, TARGET_POS);
        zombie.setBaby(true);
        faceStatueYaw(zombie);
        ServerPlayer player = healer(helper);
        helper.runAfterDelay(ENCASE_TICK, () -> Statues.encase(helper.getLevel(), zombie, null));
        helper.runAfterDelay(WAKE_TICK, () -> {
            GooStreamHandler.streamTick(player, healTick(player));
            helper.getLevel().getServer().getPlayerList().remove(player);
            Mob woken = wokenIn(helper, Zombie.class, TARGET_POS);
            helper.assertTrue(Math.abs(woken.yBodyRot - STATUE_YAW) < YAW_TOLERANCE,
                    String.format(SHOULD_FACE, STATUE_YAW, woken.yBodyRot));
            helper.assertTrue(woken.isBaby(), SHOULD_BE_BABY);
            helper.assertBlockPresent(Blocks.AIR, TARGET_POS);
            List<Entity> left = helper.getLevel().getEntities((Entity) null, helper.getBounds(), entity -> true);
            helper.assertTrue(left.equals(List.of(woken)), String.format(SHOULD_BE_ALONE, left));
            helper.succeed();
        });
    }

    /**
     * A zombie turned to a statue and woken by Heal's stream stands nearly
     * stone and slowed on the waking tick; Heal held on it empties its gauge
     * inside the fog's own 200-tick drain.
     *
     * @param helper the gametest helper
     */
    public static void healDrainsTheStoneOffAWokenMob(GameTestHelper helper) {
        Mob zombie = pennedZombie(helper, TARGET_POS);
        ServerPlayer player = healer(helper);
        helper.runAfterDelay(ENCASE_TICK, () -> Statues.encase(helper.getLevel(), zombie, null));
        Mob[] woken = new Mob[1];
        helper.runAfterDelay(WAKE_TICK, () -> {
            GooStreamHandler.streamTick(player, healTick(player));
            woken[0] = wokenIn(helper, Zombie.class, TARGET_POS);
            Petrification waking = woken[0].getData(GooAttachments.PETRIFICATION);
            helper.assertTrue(waking.started() && !waking.full(), String.format(SHOULD_WAKE_NEARLY_FULL, waking));
            helper.assertTrue(woken[0].getAttribute(Attributes.MOVEMENT_SPEED).getModifier(SLOW_ID) != null,
                    SHOULD_WAKE_SLOWED);
        });
        hold(helper, player, WAKE_TICK + 1, DRAIN_AFTER_WAKE_TICKS - 1);
        helper.runAfterDelay(WAKE_TICK + DRAIN_AFTER_WAKE_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            Petrification now = woken[0].getData(GooAttachments.PETRIFICATION);
            helper.assertTrue(now.equals(Petrification.NONE),
                    String.format(SHOULD_DRAIN_WOKEN, DRAIN_AFTER_WAKE_TICKS, now));
            helper.succeed();
        });
    }

    /**
     * The one living mob of a kind standing in a cell, failing the test where
     * the cell holds none or several.
     *
     * @param helper the gametest helper
     * @param kind   the mob's class
     * @param pos    the cell
     * @param <T>    the mob's class
     * @return the mob
     */
    private static <T extends Mob> T wokenIn(GameTestHelper helper, Class<T> kind, BlockPos pos) {
        List<T> inCell = helper.getLevel().getEntitiesOfClass(kind, new AABB(helper.absolutePos(pos)), Mob::isAlive);
        helper.assertTrue(inCell.size() == 1, String.format(SHOULD_WAKE_ONE, kind.getSimpleName(), inCell.size()));
        return inCell.getFirst();
    }

    private static void faceStatueYaw(Mob mob) {
        mob.setYRot(STATUE_YAW);
        mob.setYBodyRot(STATUE_YAW);
        mob.setYHeadRot(STATUE_YAW);
    }

    /**
     * Two zombies stand at the same half gauge, one in Heal's cone and one
     * beside the player: after a short hold the streamed one reads lower.
     *
     * @param helper the gametest helper
     */
    public static void healDrainsTheGaugeInItsCone(GameTestHelper helper) {
        Mob streamed = pennedZombie(helper, TARGET_POS);
        Mob unstreamed = standingZombie(helper, OUTSIDE_POS);
        petrifyPartway(helper, streamed, HALF_GAUGE);
        petrifyPartway(helper, unstreamed, HALF_GAUGE);
        ServerPlayer player = healer(helper);
        hold(helper, player, 1, SHORT_HOLD_TICKS);
        helper.runAfterDelay(SHORT_HOLD_TICKS + 1, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            float streamedGauge = streamed.getData(GooAttachments.PETRIFICATION).gauge();
            float unstreamedGauge = unstreamed.getData(GooAttachments.PETRIFICATION).gauge();
            helper.assertTrue(streamedGauge < unstreamedGauge,
                    String.format(SHOULD_DRAIN_FASTER, unstreamedGauge, streamedGauge));
            helper.succeed();
        });
    }

    /**
     * A zombie one short of a statue, slowed by its gauge, held in Heal's
     * stream: well inside the fog's own 200-tick drain its gauge reads empty
     * and its petrify slow is gone.
     *
     * @param helper the gametest helper
     */
    public static void healEmptiesANearlyFullGauge(GameTestHelper helper) {
        Mob zombie = pennedZombie(helper, TARGET_POS);
        petrifyPartway(helper, zombie, NEARLY_FULL_GAUGE);
        ServerPlayer player = healer(helper);
        hold(helper, player, 1, EMPTYING_HOLD_TICKS);
        helper.runAfterDelay(EMPTYING_HOLD_TICKS + 1, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            Petrification now = zombie.getData(GooAttachments.PETRIFICATION);
            helper.assertTrue(now.equals(Petrification.NONE), String.format(SHOULD_EMPTY, EMPTYING_HOLD_TICKS, now));
            helper.assertTrue(zombie.getAttribute(Attributes.MOVEMENT_SPEED).getModifier(SLOW_ID) == null,
                    SHOULD_LOSE_SLOW);
            helper.succeed();
        });
    }

    /**
     * Sets a zombie's gauge as though the fog filled it this tick, and slows it to match.
     *
     * @param helper the gametest helper
     * @param zombie the zombie
     * @param gauge  the gauge it stands at
     */
    private static void petrifyPartway(GameTestHelper helper, Mob zombie, float gauge) {
        Petrification petrification = new Petrification(gauge, helper.getLevel().getGameTime());
        zombie.setData(GooAttachments.PETRIFICATION, petrification);
        PetrifyEvents.slowBy(zombie, petrification);
    }

    /**
     * Rings a cell with glass two high and stands a zombie in it; the stream
     * strikes the entities in its cone whatever stands between.
     *
     * @param helper the gametest helper
     * @param pos    the cell
     * @return the zombie
     */
    private static Mob pennedZombie(GameTestHelper helper, BlockPos pos) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            helper.setBlock(pos.relative(side), Blocks.GLASS);
            helper.setBlock(pos.relative(side).above(), Blocks.GLASS);
        }
        return standingZombie(helper, pos);
    }

    /**
     * Floors a cell with stone and stands a helmeted zombie there with no
     * will of its own; the bay's edge leaves no room to pen it.
     *
     * @param helper the gametest helper
     * @param pos    the cell
     * @return the zombie
     */
    private static Mob standingZombie(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos.below(), Blocks.STONE);
        Mob zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, pos);
        zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        return zombie;
    }

    /**
     * Streams Heal every tick of a hold.
     *
     * @param helper the gametest helper
     * @param player the streaming player
     * @param from   the first tick of the hold
     * @param ticks  how many ticks it lasts
     */
    private static void hold(GameTestHelper helper, ServerPlayer player, int from, int ticks) {
        GooStreamPayload tick = healTick(player);
        for (int held = 0; held < ticks; held++) {
            helper.runAfterDelay(from + held, () -> GooStreamHandler.streamTick(player, tick));
        }
    }

    /**
     * One tick of Heal's stream from where the player stands; a test calls
     * it inside the same scheduled task as the assertions on its tick, since
     * tasks scheduled on one tick run in no fixed order.
     *
     * @param player the streaming player
     * @return the stream tick's payload
     */
    private static GooStreamPayload healTick(ServerPlayer player) {
        return GooStreamPayload.unplaned(GooTypes.id(GooTypes.JELLY), JELLY_HEAL.toString(),
                player.getEyePosition(), player.getEyePosition());
    }

    @SuppressWarnings("removal") // vanilla marks the mock server player helper for removal and names no replacement
    private static ServerPlayer healer(GameTestHelper helper) {
        AbilityDefinition heal = AbilityRegistry.of(helper.getLevel()).getAbility(JELLY_HEAL);
        helper.assertTrue(heal != null, ABILITY_REQUIRED);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        Vec3 stand = Vec3.atBottomCenterOf(helper.absolutePos(STAND_POS));
        player.setPos(stand.x, stand.y, stand.z);
        player.setYRot(FACING_EAST);
        player.setXRot(LOOKING_AT_ZOMBIE);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(GooItems.GOO_GLOVE.get()));
        player.getInventory().add(GooStacks.createForOutput(GooTypes.JELLY, HELD_GOO * GooStacks.THOUSAND));
        KnownRecipes.teachRequires(player, heal);
        return player;
    }
}
