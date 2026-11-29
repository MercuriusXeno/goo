package com.mercuriusxeno.goo.ability.held;

import com.mercuriusxeno.goo.Goo;
import com.mercuriusxeno.goo.ability.AbilityDefinition;
import com.mercuriusxeno.goo.ability.AbilityRegistry;
import com.mercuriusxeno.goo.ability.dire.Dreading;
import com.mercuriusxeno.goo.ability.gluttony.GluttonyEvents;
import com.mercuriusxeno.goo.ability.hearts.HeartOverlay;
import com.mercuriusxeno.goo.ability.nether.Invert;
import com.mercuriusxeno.goo.ability.nether.Undead;
import com.mercuriusxeno.goo.ability.program.PlayerHost;
import com.mercuriusxeno.goo.ability.program.SoundCue;
import com.mercuriusxeno.goo.ability.quantum.OutOfPhase;
import com.mercuriusxeno.goo.ability.sculk.Sculker;
import com.mercuriusxeno.goo.ability.seal.Elude;
import com.mercuriusxeno.goo.ability.seal.EludeEvents;
import com.mercuriusxeno.goo.ability.typhoon.Airborn;
import com.mercuriusxeno.goo.ability.xeno.EldritchEvents;
import com.mercuriusxeno.goo.ability.yarn.Herd;
import com.mercuriusxeno.goo.data.GooFraction;
import com.mercuriusxeno.goo.data.GooRemainders;
import com.mercuriusxeno.goo.data.GooValues;
import com.mercuriusxeno.goo.item.GooSourceScanner;
import com.mercuriusxeno.goo.registry.GooAttachments;
import com.mercuriusxeno.goo.registry.GooMobEffects;
import com.mercuriusxeno.goo.type.GooTypeDefinition;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Holds a player's durative effects on the server: starts one when the
 * glove's cast lands, ends one when the player invokes it again, and each
 * tick draws every effect's upkeep from the inventory, ending one the
 * inventory can no longer pay. Ending an effect clears the state its program
 * laid, and its goo type's held mob effect with it. While an effect stands,
 * the type's held mob effect stands too, its time the ticks the player's goo
 * pays for, so the effect list shows the effect and how long it has left.
 * self-effects-trickle-until-ended
 */
@EventBusSubscriber(modid = Goo.MODID)
public final class HeldEffectsEvents {

    /** A glove effect's time resyncs only when it drifts past a second from the goo's, as goo is spent or gained. */
    static final int RESYNC_TICKS = 20;
    /** The longest a glove effect shows its time for, 999 hours, before it shows as endless. */
    static final int LONGEST_SHOWN_TICKS = 999 * 60 * 60 * 20;
    private static final int NO_AMPLIFIER = 0;
    private static final boolean NOT_AMBIENT = false;
    private static final boolean NO_PARTICLES = false;
    private static final boolean SHOWS_ICON = true;

    private HeldEffectsEvents() {
    }

    /**
     * Starts a held effect for an ability, ending any heart-changing effect a
     * heart-changing one replaces. The caller runs the program after, so the
     * state it lays outlives the clearing of what it replaced.
     * one-heart-overlay-at-a-time
     *
     * @param player  the player
     * @param gooType the goo type its upkeep draws
     * @param ability the durative ability
     */
    public static void start(ServerPlayer player, ResourceKey<GooTypeDefinition> gooType, AbilityDefinition ability) {
        HeldEffects.Held started = new HeldEffects.Held(ability.id(), gooType, upkeepOf(player, ability),
                LaidState.laidBy(ability.behaviors()), player.level().getGameTime(), downSoundOf(ability));
        apply(player, player.getData(GooAttachments.HELD_EFFECTS).start(started));
        showTimeLeft(player, player.getData(GooAttachments.HELD_EFFECTS));
    }


    /**
     * The upkeep a held effect stands on, its items priced in the server's goo values as it starts.
     * ability-cost-builds-as-a-one-type-by-type-value
     *
     * @param player  the player
     * @param ability the durative ability
     * @return the exact upkeep in mB a tick
     */
    private static GooFraction upkeepOf(ServerPlayer player, AbilityDefinition ability) {
        return ability.upkeep().exactIn(GooValues.of(player.level()));
    }

    /**
     * Ends a held effect deliberately, clearing the state it laid.
     *
     * @param player  the player
     * @param ability the ability to end
     */
    public static void end(ServerPlayer player, Identifier ability) {
        apply(player, player.getData(GooAttachments.HELD_EFFECTS).end(ability));
    }

    /**
     * Ends every held effect laying a state, clearing what each laid.
     *
     * @param player the player
     * @param state  the laid state whose effects end
     */
    public static void endLaying(ServerPlayer player, LaidState state) {
        player.getData(GooAttachments.HELD_EFFECTS).held().stream()
                .filter(effect -> effect.lays().contains(state))
                .map(HeldEffects.Held::ability)
                .toList()
                .forEach(ability -> end(player, ability));
    }

    /**
     * Answers whether a player holds an effect laying a state.
     *
     * @param player the player
     * @param state  the laid state
     * @return true while a held effect laying it stands
     */
    public static boolean laysState(ServerPlayer player, LaidState state) {
        return player.hasData(GooAttachments.HELD_EFFECTS) && player.getData(GooAttachments.HELD_EFFECTS).held()
                .stream().anyMatch(effect -> effect.lays().contains(state));
    }

    /**
     * Answers whether a player holds an ability.
     *
     * @param player  the player
     * @param ability the ability
     * @return true while the ability stands on the player
     */
    public static boolean holds(ServerPlayer player, Identifier ability) {
        return player.hasData(GooAttachments.HELD_EFFECTS) && player.getData(GooAttachments.HELD_EFFECTS).holds(ability);
    }

    /**
     * Draws each held effect's upkeep on the server, ending one the
     * inventory can no longer pay, and first ending one whose ability is no
     * longer known. A heart effect whose shields are all
     * broken stays held, its crawl regrowing them.
     *
     * @param event the player tick event
     */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.hasData(GooAttachments.HELD_EFFECTS)) {
            return;
        }
        HeldEffects held = player.getData(GooAttachments.HELD_EFFECTS);
        if (held.isEmpty()) {
            return;
        }
        // dive-is-renamed-sculker: an effect saved under an ability no longer shipped ends rather than standing on
        AbilityRegistry registry = AbilityRegistry.of(player.level());
        held = apply(player, held.endUnknown(ability -> registry.getAbility(ability) != null));
        GooRemainders remainders = player.getData(GooAttachments.REMAINDERS);
        HeldEffects.Ticked ticked = held.tick(type -> GooSourceScanner.aggregateAvailable(player)
                .getOrDefault(type, 0), remainders, player.level().getGameTime());
        for (Map.Entry<ResourceKey<GooTypeDefinition>, Integer> draw : ticked.drawn().entrySet()) {
            GooSourceScanner.deplete(player, draw.getKey(), draw.getValue());
        }
        // goo-is-an-int-and-only-the-remainder-is-a-fraction: a fractional upkeep banks its part under 1 mB
        if (!ticked.remainders().equals(remainders)) {
            player.setData(GooAttachments.REMAINDERS, ticked.remainders());
        }
        HeldEffects after = apply(player, new HeldEffects.Changed(ticked.after(), ticked.ended()));
        showTimeLeft(player, after);
    }

    /**
     * Lays each held effect's goo type's held mob effect for the ticks the
     * player's goo pays for, with its icon and no particles, so the effect
     * list shows it and its time left. The time counts down on its own as the
     * upkeep drains, and is laid again when spent or gained goo moves it more
     * than a second.
     *
     * @param player the player
     * @param held   the effects standing
     */
    private static void showTimeLeft(ServerPlayer player, HeldEffects held) {
        Map<ResourceKey<GooTypeDefinition>, Integer> left = held.ticksLeft(type ->
                GooSourceScanner.aggregateAvailable(player).getOrDefault(type, 0));
        left.forEach((type, ticks) -> {
            Holder<MobEffect> shownEffect = GooMobEffects.HELD_EFFECTS.get(type);
            MobEffectInstance standing = player.getEffect(shownEffect);
            int shown = shownDuration(ticks);
            if (standing != null && (standing.getDuration() == shown
                    || shown != MobEffectInstance.INFINITE_DURATION
                    && Math.abs(standing.getDuration() - shown) <= RESYNC_TICKS)) {
                return;
            }
            player.removeEffect(shownEffect);
            player.addEffect(new MobEffectInstance(shownEffect, shown, NO_AMPLIFIER, NOT_AMBIENT, NO_PARTICLES,
                    SHOWS_ICON));
        });
    }

    /**
     * The duration a glove effect shows for the ticks its goo pays for:
     * those ticks, or vanilla's infinite duration, shown as an infinity sign,
     * once the goo would last past 999 hours, so a vast store reads as
     * endless rather than an absurd figure. What drains is unchanged.
     *
     * @param ticks the ticks the player's goo pays for
     * @return the duration the effect is laid with
     */
    static int shownDuration(int ticks) {
        return ticks > LONGEST_SHOWN_TICKS ? MobEffectInstance.INFINITE_DURATION : ticks;
    }

    /**
     * Stores the effects a change leaves and clears what each ended effect laid.
     *
     * @param player  the player
     * @param changed the change
     * @return the effects standing after it
     */
    private static HeldEffects apply(ServerPlayer player, HeldEffects.Changed changed) {
        if (player.getData(GooAttachments.HELD_EFFECTS) != changed.after()) {
            player.setData(GooAttachments.HELD_EFFECTS, changed.after());
        }
        clearLaid(player, changed.ended());
        HeldEffects.soundEnds(changed.ended(), new PlayerHost(player.level(), player)::playSound);
        return changed.after();
    }

    /**
     * The cue an ability's held effect plays when it ends: its own where its
     * JSON names one, the shared ability-down cue otherwise.
     * held-effects-sound-up-and-down
     *
     * @param ability the held ability
     * @return the cue its end plays
     */
    private static SoundCue downSoundOf(AbilityDefinition ability) {
        return ability.downSound().orElse(HeldEffects.Held.SHARED_DOWN_SOUND);
    }

    private static void clearLaid(ServerPlayer player, List<HeldEffects.Held> ended) {
        for (HeldEffects.Held effect : ended) {
            clearBodyStates(player, effect.lays());
            clearMindStates(player, effect.lays());
            clearMotionStates(player, effect.lays());
            player.removeEffect(GooMobEffects.HELD_EFFECTS.get(effect.gooType()));
        }
    }

    /**
     * Clears the states an ended effect laid on the player's body: its heart
     * overlay, its gluttony, its counting as undead, then its overlays.
     *
     * @param player the player
     * @param lays   the states the ended effect laid
     */
    private static void clearBodyStates(ServerPlayer player, Set<LaidState> lays) {
        if (lays.contains(LaidState.HEART_OVERLAY)) {
            player.setData(GooAttachments.HEART_OVERLAY, HeartOverlay.NONE);
        }
        if (lays.contains(LaidState.GLUTTONY)) {
            GluttonyEvents.end(player);
        }
        if (lays.contains(LaidState.UNDEAD)) {
            // undead-nether-hearts-burn-in-sunlight: the player counts as undead no longer
            player.setData(GooAttachments.UNDEAD, Undead.NONE);
        }
        clearOverlays(player, lays);
    }

    /**
     * Clears the overlays an ended effect laid on the player's model: its
     * undying overlay.
     *
     * @param player the player
     * @param lays   the states the ended effect laid
     */
    private static void clearOverlays(ServerPlayer player, Set<LaidState> lays) {
        if (lays.contains(LaidState.UNDYING)) {
            // undying-spends-dire-to-survive-a-killing-blow: Undying's overlay ends with the held effect
            Undying.clear(player);
        }
    }

    /**
     * Clears the state an ended effect laid on how the player moves and on
     * the mobs around it: its turned gravity, its flight, its Herd and its Dread.
     *
     * @param player the player
     * @param lays   the states the ended effect laid
     */
    private static void clearMotionStates(ServerPlayer player, Set<LaidState> lays) {
        if (lays.contains(LaidState.INVERT)) {
            // invert-flips-your-gravity-and-lets-you-walk-on-ceilings: the player falls back down under its own gravity
            Invert.clear(player);
        }
        if (lays.contains(LaidState.AIRBORN)) {
            // tailwind-and-airborn-merge-into-float: Float's flight ends with its held effect
            player.setData(GooAttachments.AIRBORN, Airborn.NONE);
        }
        if (lays.contains(LaidState.HERD)) {
            // leader-is-zoos-brew-ability: Herd stops sensing and leading with its held effect
            player.setData(GooAttachments.HERD, Herd.NONE);
        }
        if (lays.contains(LaidState.DREAD)) {
            // dread-makes-the-mobs-around-you-run: the mobs around stop running with Dread's held effect
            player.setData(GooAttachments.DREADING, Dreading.NONE);
        }
    }

    /**
     * Clears the states an ended effect laid on the player's senses and
     * draws: its Elude and its Lux.
     *
     * @param player the player
     * @param lays   the states the ended effect laid
     */
    static void clearMindStates(ServerPlayer player, Set<LaidState> lays) {
        clearAbilityState(player, lays);
    }

    /**
     * Clears the player state an ability's own step laid: Elude and Lux, then the rest.
     *
     * @param player the player
     * @param lays   the state the effect laid
     */
    private static void clearAbilityState(ServerPlayer player, Set<LaidState> lays) {
        if (lays.contains(LaidState.ELUDE)) {
            // elude-moves-you-to-a-random-safe-spot-on-mob-or-projectile-damage: Elude ends with its held effect
            player.setData(GooAttachments.ELUDE, Elude.NONE);
            EludeEvents.clearShimmer(player);
        }
        if (lays.contains(LaidState.LUX)) {
            // lux-night-vision-without-particles: Lux and the night vision it kept up end with its held effect
            LuxEvents.end(player);
        }
        clearSensesAndReach(player, lays);
    }

    /**
     * Clears the player state an ability's own step laid on the player's
     * draws, reach and senses: Remote's reach, the eldritch state, Sculker.
     *
     * @param player the player
     * @param lays   the state the effect laid
     */
    static void clearSensesAndReach(ServerPlayer player, Set<LaidState> lays) {
        if (lays.contains(LaidState.PHASE)) {
            // phase-shares-a-plane-between-the-phased: the player steps back into phase with its held effect
            player.setData(GooAttachments.OUT_OF_PHASE, OutOfPhase.NONE);
        }
        if (lays.contains(LaidState.REMOTE)) {
            // telekinesis-enacts-at-extended-reach: the reach returns to its own with the held effect
            Remote.clear(player);
        }
        if (lays.contains(LaidState.UNVEIL)) {
            // eldritch-sight-reveals-the-out-of-phase: the eldritch state ends with its held effect
            EldritchEvents.end(player);
        }
        if (lays.contains(LaidState.SCULKER)) {
            // dive-is-a-brew-of-warden-senses-and-free-swimming-through-solid-blocks: the swim and the vision end with its held effect
            player.setData(GooAttachments.SCULKER, Sculker.NONE);
        }
    }
}
