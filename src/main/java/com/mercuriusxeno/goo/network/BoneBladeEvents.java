package com.mercuriusxeno.goo.network;

import com.mercuriusxeno.goo.Goo;
import com.mercuriusxeno.goo.ability.program.BladeStep;
import com.mercuriusxeno.goo.data.GooFraction;
import com.mercuriusxeno.goo.item.GooCasters;
import com.mercuriusxeno.goo.registry.GooServerState;
import com.mercuriusxeno.goo.type.GooTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.SweepAttackEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Osseous's bone shotel on the server: it latches in the casting hand with the bone block's place sound and every
 * watcher draws it; a cast from the hand while it stands is refused, the press dissolving the shotel with the bone
 * block's break sound; each strike the caster lands with it drains the shotel's Osseous and deals its damage in
 * place of the bare hit, and a strike finding too little Osseous dissolves it, landing as the bare hit. The shotel
 * lives in the hand that formed it: it strikes only from there, and leaving that hand or dying dissolves it. A
 * strike a sword would sweep sweeps, through vanilla's sweep attack.
 * decision blade-forms-a-bone-shotel-in-hand
 * decision blade-dissolves-when-it-leaves-the-hand
 * decision blade-shotel-sweeps-like-a-sword
 */
@EventBusSubscriber(modid = Goo.MODID)
public final class BoneBladeEvents {

    private static final float SOUND_VOLUME = 0.8f;
    private static final float FORM_PITCH = 1.0f;
    private static final float DISSOLVE_PITCH = 0.8f;
    /** The partial tick vanilla's attack reads its attack strength at. */
    private static final float ATTACK_PARTIAL_TICK = 0.5f;
    /** The attack strength over which vanilla counts an attack full strength. */
    private static final float FULL_STRENGTH = 0.9f;
    /** How many times the attacker's speed vanilla's sweep allows its horizontal movement. */
    private static final double SWEEP_SPEED_OVER_WALKING = 2.5;

    private BoneBladeEvents() {
    }

    /**
     * Latches a shotel in the player's casting hand and tells the players watching.
     *
     * @param player the casting player
     * @param step   the Blade step laying it
     */
    public static void latchOn(ServerPlayer player, BladeStep step) {
        boolean rightHand = GooCasters.casterOnTheRight(player);
        bladesOf(player).latch(player.getUUID(), BoneBlades.Blade.of(step, rightHand, BoneBlades.Grip.of(player)));
        EntityVisuals.sendToWatchers(player, new BoneBladePayload(player.getId(), true, rightHand));
        sound(player, SoundEvents.BONE_BLOCK_PLACE, FORM_PITCH);
    }

    /**
     * Refuses a cast from a hand holding a shotel, the press dissolving it.
     *
     * @param player the casting player
     * @return true where the cast is refused
     */
    static boolean refusesCast(ServerPlayer player) {
        if (!bladesOf(player).refusesCast(player.getUUID())) {
            return false;
        }
        dissolveFrom(player);
        return true;
    }

    /**
     * Lands a strike made with the shotel: its drain is charged and its damage stands for the hit's, or, short of
     * the drain, the shotel dissolves and the hit lands bare. A hit made with another item lands as that item's own
     * and drains nothing, a hit landing in the tick a slot switch made before the tick dissolves the shotel included.
     * Only the entity the attack strikes takes the shotel's damage: a mob its sweep catches is hurt by the same
     * player attack and takes vanilla's sweep damage, so a strike drains once however many mobs it sweeps.
     * decision blade-dissolves-when-it-leaves-the-hand
     * decision blade-shotel-sweeps-like-a-sword
     *
     * @param event the incoming damage event, before the damage lands
     */
    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof ServerPlayer player) || source.getDirectEntity() != player
                || !source.is(DamageTypes.PLAYER_ATTACK)) {
            return;
        }
        BoneBlades blades = bladesOf(player);
        blades.bladeOf(player.getUUID()).filter(blade -> blade.grip().strikesFor(player)
                        && blades.strikes(player.getUUID(), event.getEntity().getId()))
                .ifPresent(blade -> {
                    if (AbilityCharges.charge(player, GooTypes.OSSEOUS, GooFraction.of(blade.drain()))) {
                        event.setAmount(blade.damage());
                    } else {
                        dissolveFrom(player);
                    }
                });
    }

    /**
     * Records the attack a shotel's caster makes, the entity struck and whether its critical hit bars the sweep,
     * read once every other listener has settled the hit.
     * decision blade-shotel-sweeps-like-a-sword
     *
     * @param event the critical hit event, which every attack fires before its sweep and its hit
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onCriticalHit(CriticalHitEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && bladesOf(player).bladeOf(player.getUUID())
                .isPresent()) {
            bladesOf(player).strike(player.getUUID(), new BoneBlades.Strike(wholeOf(event.getTarget()).getId(),
                    event.isCriticalHit() && event.disableSweep()));
        }
    }

    /**
     * Sweeps a shotel strike a sword would sweep: the hand striking holds the shotel and the strike affords its
     * drain. Vanilla's sweep then hurts the mobs beside the target with its sweep damage, its sound and its particle;
     * a strike short of bone sweeps nothing, since it dissolves the shotel and lands bare.
     * decision blade-shotel-sweeps-like-a-sword
     *
     * @param event the sweep attack event, whose vanilla verdict a glove or raw goo always fails
     */
    @SubscribeEvent
    public static void onSweepAttack(SweepAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        BoneBlades blades = bladesOf(player);
        boolean shotelStrikes = blades.bladeOf(player.getUUID()).filter(blade -> blade.grip().strikesFor(player)
                && AbilityCharges.affords(player, GooTypes.OSSEOUS, GooFraction.of(blade.drain()))).isPresent();
        if (shotelStrikes && sweepsAsASwordWould(player, blades)) {
            event.setSweeping(true);
        }
    }

    // Every rule vanilla's Player.isSweepAttack checks but its SWORD_SWEEP item check.
    private static boolean sweepsAsASwordWould(ServerPlayer player, BoneBlades blades) {
        boolean critBarsTheSweep = blades.strikeOf(player.getUUID()).filter(BoneBlades.Strike::critBarsTheSweep)
                .isPresent();
        return !critBarsTheSweep && strikesAtFullStrengthUnsprinted(player) && standsForASweep(player);
    }

    // Vanilla's sweep asks a full-strength attack and no sprint, whose full-strength attack knocks back instead.
    private static boolean strikesAtFullStrengthUnsprinted(ServerPlayer player) {
        return player.getAttackStrengthScale(ATTACK_PARTIAL_TICK) > FULL_STRENGTH && !player.isSprinting();
    }

    // Vanilla's sweep asks the attacker on the ground and moving under its sweep speed.
    private static boolean standsForASweep(ServerPlayer player) {
        double sweepSpeed = player.getSpeed() * SWEEP_SPEED_OVER_WALKING;
        return player.onGround() && player.getKnownMovement().horizontalDistanceSqr() < sweepSpeed * sweepSpeed;
    }

    // The entity a hit on a part of a multipart entity hurts.
    private static Entity wholeOf(Entity target) {
        return target instanceof PartEntity<?> part ? part.getParent() : target;
    }

    /**
     * Dissolves the shotel once its hand no longer holds the caster it formed from, as a slot switch leaves it.
     * decision blade-dissolves-when-it-leaves-the-hand
     *
     * @param event the player tick
     */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && bladesOf(player).bladeOf(player.getUUID())
                .filter(blade -> !blade.grip().heldBy(player)).isPresent()) {
            dissolveFrom(player);
        }
    }

    /**
     * Dissolves the shotel of a dying player.
     * decision blade-dissolves-when-it-leaves-the-hand
     *
     * @param event the death
     */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            dissolveFrom(player);
        }
    }

    /**
     * Dissolves the shotel of a player logging out.
     *
     * @param event the logout
     */
    @SubscribeEvent
    public static void onLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.level().getServer() != null) {
            bladesOf(player).dissolve(player.getUUID());
        }
    }

    // Dissolves the player's shotel, telling the players watching.
    private static void dissolveFrom(ServerPlayer player) {
        if (bladesOf(player).dissolve(player.getUUID())) {
            EntityVisuals.sendToWatchers(player, new BoneBladePayload(player.getId(), false,
                    GooCasters.casterOnTheRight(player)));
            sound(player, SoundEvents.BONE_BLOCK_BREAK, DISSOLVE_PITCH);
        }
    }

    private static void sound(ServerPlayer player, SoundEvent event, float pitch) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), event, SoundSource.PLAYERS,
                SOUND_VOLUME, pitch);
    }

    private static BoneBlades bladesOf(ServerPlayer player) {
        return GooServerState.of(player.level().getServer()).boneBlades();
    }
}
