package com.mercuriusxeno.goo.network;

import com.mercuriusxeno.goo.ability.AbilityDefinition;
import com.mercuriusxeno.goo.ability.AbilityRegistry;
import com.mercuriusxeno.goo.ability.program.TendFungiStep;
import com.mercuriusxeno.goo.data.GooFraction;
import com.mercuriusxeno.goo.data.GooValues;
import com.mercuriusxeno.goo.gametest.GooTestFunctions;
import com.mercuriusxeno.goo.gametest.KnownRecipes;
import com.mercuriusxeno.goo.gametest.RegistersGameTests;
import com.mercuriusxeno.goo.item.GooSourceScanner;
import com.mercuriusxeno.goo.item.GooStacks;
import com.mercuriusxeno.goo.registry.GooItems;
import com.mercuriusxeno.goo.registry.GooMobEffects;
import com.mercuriusxeno.goo.type.GooTypes;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.List;
import java.util.function.Consumer;

/**
 * Gametests for what a held Mycosis pays: its infection price, its cost, for
 * each mob it lays the mycosis effect on that did not carry it, its tending
 * price for each fungus it tends, and nothing for the ticks held; a mob the
 * player cannot pay for is not infected.
 * decision mycosis-pays-per-mob-infected-and-fungus-tended
 */
@RegistersGameTests
public final class MycosisPricingTests {
    private static final String MYCOSIS_PAYS_PER_MOB = "mycosis_pays_an_infection_price_per_mob_infected";
    private static final String MYCOSIS_PAYS_PER_FUNGUS = "mycosis_pays_a_tending_price_per_fungus_tended";
    private static final String MYCOSIS_PAYS_NOTHING_DOING_NOTHING = "mycosis_pays_nothing_doing_nothing";
    private static final String MYCOSIS_INFECTS_NO_UNPAID_MOB = "mycosis_pays_for_and_infects_no_mob_it_cannot_afford";

    private static final BlockPos STAND_POS = new BlockPos(0, 1, 2);
    /** The yaw a player faces east, toward +x, at. */
    private static final float FACING_EAST = -90f;
    /** Pitch down from the eye toward the fungus's middle three blocks off. */
    private static final float LOOKING_AT_FUNGUS = 20.5f;
    /** Pitch up into open air, the cone well clear of every block and mob. */
    private static final float LOOKING_AT_SKY = -80f;
    /** The two zombies, three blocks ahead of the player and a block to either side of its row. */
    private static final BlockPos NORTH_ZOMBIE = STAND_POS.east(3).north();
    private static final BlockPos SOUTH_ZOMBIE = STAND_POS.east(3).south();
    /** Sculk goo the player holds, thousands: enough to pay for the whole hold and then some. */
    private static final int HELD_GOO = 10;
    /** Three seconds of spraying the zombies, so a hold paying by the tick spends a price more than two infections. */
    private static final int SPRAYING_TICKS = 60;
    /** Ticks of tending, short of the wart's full age so none is reaped. */
    private static final int TENDING_TICKS = 2;
    /** Three seconds of a hold at the open sky. */
    private static final int OPEN_AIR_TICKS = 60;
    /** Ticks after a hold ends before its reading, so a last tick's charge stands. */
    private static final int SETTLE_TICKS = 2;
    private static final Identifier SCULK_MYCOSIS = Identifier.parse("goo:sculk_mycosis");
    private static final String ABILITY_REQUIRED = "Ability registry must hold sculk_mycosis";
    private static final String SHOULD_INFECT_BOTH = "Mycosis should infect both zombies, north %s, south %s";
    private static final String SHOULD_TEND = "Mycosis should tend the nether wart at least once";
    private static final String SHOULD_INFECT_ONE = "One zombie should carry mycosis and one stand free, north %s, south %s";
    private static final String SHOULD_RUN_OUT = "The player should hold no sculk goo, holds %d";
    private static final String DRAINED_WRONG = "The hold should drain %s mb of sculk goo, drained %d (%d units)";

    private MycosisPricingTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, MYCOSIS_PAYS_PER_MOB, MycosisPricingTests::mycosisPaysPerMobInfected);
        GooTestFunctions.registerTest(registrar, MYCOSIS_PAYS_PER_FUNGUS,
                MycosisPricingTests::mycosisPaysPerFungusTended);
        GooTestFunctions.registerTest(registrar, MYCOSIS_PAYS_NOTHING_DOING_NOTHING,
                MycosisPricingTests::mycosisPaysNothingAtTheOpenSky);
        GooTestFunctions.registerTest(registrar, MYCOSIS_INFECTS_NO_UNPAID_MOB,
                MycosisPricingTests::mycosisInfectsNoMobItCannotPayFor);
    }

    /**
     * A Mycosis hold on two zombies for three seconds infects both: the
     * player's sculk goo falls by two infection prices, and nothing more for
     * the ticks it keeps spraying the infected pair.
     * mycosis-pays-per-mob-infected-and-fungus-tended
     *
     * @param helper the gametest helper
     */
    public static void mycosisPaysPerMobInfected(GameTestHelper helper) {
        Mob north = helmetedZombie(helper, NORTH_ZOMBIE);
        Mob south = helmetedZombie(helper, SOUTH_ZOMBIE);
        ServerPlayer player = sprayer(helper, 0f);
        int before = sculkHeld(player);
        spray(helper, player, SPRAYING_TICKS);
        helper.runAfterDelay(SPRAYING_TICKS + SETTLE_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            boolean northInfected = north.hasEffect(GooMobEffects.MYCOSIS);
            boolean southInfected = south.hasEffect(GooMobEffects.MYCOSIS);
            helper.assertTrue(northInfected && southInfected,
                    String.format(SHOULD_INFECT_BOTH, northInfected, southInfected));
            assertDrained(helper, infectionPrice(helper).times(2), before - sculkHeld(player), 2);
            helper.succeed();
        });
    }

    /**
     * A Mycosis hold on a row of young nether wart tends each wart a stage a
     * tick, each draw held sure: the player's sculk goo falls by the tending
     * price for each stage the warts' ages rose.
     * mycosis-pays-per-mob-infected-and-fungus-tended
     *
     * @param helper the gametest helper
     */
    public static void mycosisPaysPerFungusTended(GameTestHelper helper) {
        List<BlockPos> warts = List.of(STAND_POS.east(3).north(), STAND_POS.east(3), STAND_POS.east(3).south());
        for (BlockPos wart : warts) {
            helper.setBlock(wart.below(), Blocks.SOUL_SAND);
            helper.setBlock(wart, Blocks.NETHER_WART);
        }
        ServerPlayer player = sprayer(helper, LOOKING_AT_FUNGUS);
        int before = sculkHeld(player);
        GooStreamPayload tick = payloadFor(player);
        for (int held = 1; held <= TENDING_TICKS; held++) {
            helper.runAfterDelay(held, () -> SureDraws.streamTick(player, tick));
        }
        helper.runAfterDelay(TENDING_TICKS + SETTLE_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            int tended = warts.stream().mapToInt(pos -> helper.getBlockState(pos).getValue(NetherWartBlock.AGE)).sum();
            helper.assertTrue(tended > 0, SHOULD_TEND);
            assertDrained(helper, tendingPrice(helper).times(tended), before - sculkHeld(player), tended);
            helper.succeed();
        });
    }

    /**
     * A Mycosis hold at the open sky for several seconds infects no mob and
     * tends no fungus, and leaves the player's sculk goo as it started.
     * mycosis-pays-per-mob-infected-and-fungus-tended
     *
     * @param helper the gametest helper
     */
    public static void mycosisPaysNothingAtTheOpenSky(GameTestHelper helper) {
        ServerPlayer player = sprayer(helper, LOOKING_AT_SKY);
        int before = sculkHeld(player);
        spray(helper, player, OPEN_AIR_TICKS);
        helper.runAfterDelay(OPEN_AIR_TICKS + SETTLE_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            assertDrained(helper, GooFraction.ZERO, before - sculkHeld(player), 0);
            helper.succeed();
        });
    }

    /**
     * A player holding exactly one infection price holds Mycosis on two
     * zombies: one carries the effect, the other stands free of it, and the
     * sculk goo runs out.
     * mycosis-pays-per-mob-infected-and-fungus-tended
     *
     * @param helper the gametest helper
     */
    public static void mycosisInfectsNoMobItCannotPayFor(GameTestHelper helper) {
        Mob north = helmetedZombie(helper, NORTH_ZOMBIE);
        Mob south = helmetedZombie(helper, SOUTH_ZOMBIE);
        ServerPlayer player = sprayer(helper, 0f);
        GooSourceScanner.deplete(player, GooTypes.SCULK, sculkHeld(player) - infectionPrice(helper).ceiling());
        spray(helper, player, SPRAYING_TICKS);
        helper.runAfterDelay(SPRAYING_TICKS + SETTLE_TICKS, () -> {
            helper.getLevel().getServer().getPlayerList().remove(player);
            boolean northInfected = north.hasEffect(GooMobEffects.MYCOSIS);
            boolean southInfected = south.hasEffect(GooMobEffects.MYCOSIS);
            helper.assertTrue(northInfected != southInfected,
                    String.format(SHOULD_INFECT_ONE, northInfected, southInfected));
            helper.assertTrue(sculkHeld(player) == 0, String.format(SHOULD_RUN_OUT, sculkHeld(player)));
            helper.succeed();
        });
    }

    private static AbilityDefinition mycosis(GameTestHelper helper) {
        AbilityDefinition mycosis = AbilityRegistry.of(helper.getLevel()).getAbility(SCULK_MYCOSIS);
        helper.assertTrue(mycosis != null, ABILITY_REQUIRED);
        return mycosis;
    }

    /**
     * Mycosis' price for each mob it infects, its cost, read from the loaded definition.
     *
     * @param helper the gametest helper
     * @return the exact price in mb
     */
    private static GooFraction infectionPrice(GameTestHelper helper) {
        return mycosis(helper).cost().exactIn(GooValues.of(helper.getLevel()));
    }

    /**
     * Mycosis' price for each fungus it tends, its tend step's tend cost, read from the loaded definition.
     *
     * @param helper the gametest helper
     * @return the exact price in mb
     */
    private static GooFraction tendingPrice(GameTestHelper helper) {
        AbilityDefinition mycosis = mycosis(helper);
        TendFungiStep tend = mycosis.behaviors().stream().filter(TendFungiStep.class::isInstance)
                .map(TendFungiStep.class::cast).findFirst().orElseThrow();
        return mycosis.cost().unitPriceIn(tend.tendCost(), () -> GooValues.of(helper.getLevel()));
    }

    private static int sculkHeld(ServerPlayer player) {
        return GooSourceScanner.aggregateAvailable(player).getOrDefault(GooTypes.SCULK, 0);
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

    private static Mob helmetedZombie(GameTestHelper helper, BlockPos at) {
        Mob zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, at);
        zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        return zombie;
    }

    private static GooStreamPayload payloadFor(ServerPlayer player) {
        return GooStreamPayload.unplaned(GooTypes.id(GooTypes.SCULK), SCULK_MYCOSIS.toString(),
                player.getEyePosition(), player.getEyePosition());
    }

    private static void spray(GameTestHelper helper, ServerPlayer player, int ticks) {
        GooStreamPayload tick = payloadFor(player);
        for (int held = 1; held <= ticks; held++) {
            helper.runAfterDelay(held, () -> GooStreamHandler.streamTick(player, tick));
        }
    }

    @SuppressWarnings("removal") // vanilla marks the mock server player helper for removal and names no replacement
    private static ServerPlayer sprayer(GameTestHelper helper, float pitch) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        Vec3 stand = Vec3.atBottomCenterOf(helper.absolutePos(STAND_POS));
        player.setPos(stand.x, stand.y, stand.z);
        player.setYRot(FACING_EAST);
        player.setXRot(pitch);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(GooItems.GOO_GLOVE.get()));
        player.getInventory().add(GooStacks.createForOutput(GooTypes.SCULK, HELD_GOO * GooStacks.THOUSAND));
        KnownRecipes.teachRequires(player, mycosis(helper));
        return player;
    }
}
