package com.mercuriusxeno.goo.network;

import com.mercuriusxeno.goo.gametest.GooTestFunctions;
import com.mercuriusxeno.goo.gametest.RegistersGameTests;
import com.mercuriusxeno.goo.item.GooStacks;
import com.mercuriusxeno.goo.registry.GooItems;
import com.mercuriusxeno.goo.type.GooTypes;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.RegisterEvent;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Gametests for Dire's Dread: a goal-driven zombie and a brain-driven piglin brute hunting a player under Dread drop
 * their target and end farther from the player than they started, and hunting a player without Dread they keep it
 * and close in.
 * decision dread-makes-the-mobs-around-you-run
 */
@RegistersGameTests
public final class DreadTests {
    private static final String DREAD_SENDS_A_ZOMBIE_RUNNING = "dread_sends_a_zombie_running";
    private static final String DREAD_SENDS_A_PIGLIN_BRUTE_RUNNING = "dread_sends_a_piglin_brute_running";
    private static final String ZOMBIE_HUNTS_A_PLAYER_WITHOUT_DREAD = "zombie_hunts_a_player_without_dread";
    private static final String BRUTE_HUNTS_A_PLAYER_WITHOUT_DREAD = "brute_hunts_a_player_without_dread";
    private static final Identifier DIRE_DREAD = Identifier.parse("goo:dire_dread");
    /** Mid-bay, near three blocks from the player in its corner, with the far corner open to run toward. */
    private static final BlockPos MOB_POS = new BlockPos(2, 1, 2);
    private static final int RUN_TICKS = 60;
    /** The player stands in the bay's corner, so a dreaded mob has the bay's floor to run across. */
    private static final BlockPos STAND_POS = new BlockPos(0, 1, 0);
    /** Thousands of dire goo held, past a few casts' cost. */
    private static final int HELD_GOO = 2;
    /** Resistance V, which takes every hit whole. */
    private static final int IMMUNE_RESISTANCE = 4;
    private static final String STILL_HUNTS = "Under Dread the %s should drop its target, holds %s";
    private static final String DID_NOT_RUN = "Under Dread the %s should end farther off: %.2f then %.2f";
    private static final String LOST_TARGET = "Without Dread the %s should keep its target; player alive %s at %.1f";
    private static final String DID_NOT_CLOSE = "Without Dread the %s should close in: %.2f then %.2f";

    private DreadTests() {
    }

    /**
     * Registers this class's gametest functions, found and called by GooTestFunctions.
     *
     * @param registrar the test function registrar
     */
    public static void register(RegisterEvent.RegisterHelper<Consumer<GameTestHelper>> registrar) {
        GooTestFunctions.registerTest(registrar, DREAD_SENDS_A_ZOMBIE_RUNNING,
                helper -> runsFromDread(helper, EntityTypes.ZOMBIE, "zombie"));
        GooTestFunctions.registerTest(registrar, DREAD_SENDS_A_PIGLIN_BRUTE_RUNNING,
                helper -> runsFromDread(helper, EntityTypes.PIGLIN_BRUTE, "piglin brute"));
        GooTestFunctions.registerTest(registrar, ZOMBIE_HUNTS_A_PLAYER_WITHOUT_DREAD,
                helper -> huntsWithoutDread(helper, EntityTypes.ZOMBIE, "zombie"));
        GooTestFunctions.registerTest(registrar, BRUTE_HUNTS_A_PLAYER_WITHOUT_DREAD,
                helper -> huntsWithoutDread(helper, EntityTypes.PIGLIN_BRUTE, "piglin brute"));
    }

    private static void runsFromDread(GameTestHelper helper, EntityType<? extends Mob> kind, String name) {
        ServerPlayer player = huntablePlayer(helper);
        HeartOverlayTests.invoke(player, GooTypes.DIRE, DIRE_DREAD);
        Mob mob = hunting(helper, kind, player);
        double start = mob.distanceTo(player);
        helper.runAfterDelay(RUN_TICKS, () -> {
            double end = mob.distanceTo(player);
            Optional<LivingEntity> target = targetOf(mob);
            helper.getLevel().getServer().getPlayerList().remove(player);
            helper.assertTrue(target.isEmpty(), String.format(STILL_HUNTS, name, target));
            helper.assertTrue(end > start, String.format(DID_NOT_RUN, name, start, end));
            helper.succeed();
        });
    }

    private static void huntsWithoutDread(GameTestHelper helper, EntityType<? extends Mob> kind, String name) {
        ServerPlayer player = huntablePlayer(helper);
        Mob mob = hunting(helper, kind, player);
        double start = mob.distanceTo(player);
        helper.runAfterDelay(RUN_TICKS, () -> {
            double end = mob.distanceTo(player);
            boolean hunts = targetOf(mob).isPresent();
            boolean alive = player.isAlive();
            float health = player.getHealth();
            helper.getLevel().getServer().getPlayerList().remove(player);
            helper.assertTrue(hunts, String.format(LOST_TARGET, name, alive, health));
            helper.assertTrue(end < start, String.format(DID_NOT_CLOSE, name, start, end));
            helper.succeed();
        });
    }

    /**
     * A survival player standing where the invoker stands, holding a glove and dire goo, built as GameTestHelper's
     * mock player is but without its game mode pinned to creative, whom vanilla's Mob.asValidTarget refuses every
     * mob, so a goal-driven zombie can hunt it.
     */
    private static ServerPlayer huntablePlayer(GameTestHelper helper) {
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(
                new GameProfile(UUID.randomUUID(), "dread-test-player"), false);
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), cookie.gameProfile(),
                cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        helper.getLevel().getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        // a player whose client has not reported loaded is invulnerable, and no mock client reports
        player.connection.markClientLoaded();
        Vec3 stand = Vec3.atBottomCenterOf(helper.absolutePos(STAND_POS));
        player.setPos(stand.x, stand.y, stand.z);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(GooItems.GOO_GLOVE.get()));
        player.getInventory().add(GooStacks.createForOutput(GooTypes.DIRE, HELD_GOO * GooStacks.THOUSAND));
        return player;
    }

    private static Mob hunting(GameTestHelper helper, EntityType<? extends Mob> kind, ServerPlayer player) {
        // the hunted player takes no harm, so a brute's blows leave it standing as the mob's target
        player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, RUN_TICKS * 2, IMMUNE_RESISTANCE));
        Mob mob = helper.spawn(kind, MOB_POS);
        // the bay stands open to the sky, and a bare-headed zombie's sunburn would pass for harm
        mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        mob.setTarget(player);
        mob.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, player);
        return mob;
    }

    private static Optional<LivingEntity> targetOf(Mob mob) {
        if (mob.getTarget() != null) {
            return Optional.of(mob.getTarget());
        }
        return mob.getBrain().hasMemoryValue(MemoryModuleType.ATTACK_TARGET)
                ? mob.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET) : Optional.empty();
    }
}
