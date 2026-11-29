package com.mercuriusxeno.goo.client.sound;

import com.mercuriusxeno.goo.client.ability.HeldBlades;
import com.mercuriusxeno.goo.client.throwing.GloveUseTracker;
import com.mercuriusxeno.goo.registry.GooSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * One layer of Blade's growing shotel's sound, heard by the holder alone at the ears as the holder alone sees the
 * shotel form: a bone hit on the bone block's first step, its pitch swept from 0.5 to 0.8 across the hold, over a
 * creaking unfreeze at a fixed pitch. Both layers start on a Blade hold's first tick; a hold ending short of Blade's
 * charge stops both on the tick it ends, and a hold that fills it lets them play out.
 * decision blade-shotel-grows-to-a-swept-bone-over-a-creak
 */
public final class ShotelGrowthSound extends AbstractTickableSoundInstance {

    /** The bone layer's volume. */
    static final float BONE_VOLUME = 0.8f;
    /** The bone layer's pitch on the hold's first tick. */
    static final float BONE_LOW_PITCH = 0.5f;
    /** The bone layer's pitch from the hold's last tick before the latch on. */
    static final float BONE_HIGH_PITCH = 0.8f;
    /** The hold's tick, counted from 0 on the first, whose bone pitch reaches the top of the sweep. */
    static final int SWEEP_LAST_TICK = 19;
    /** The creak layer's pitch. */
    static final float CREAK_PITCH = 1.1f;
    /** The creak layer's volume. */
    static final float CREAK_VOLUME = 0.4f;

    /** The layers sounding for the local player's live hold, the bone's and the creak's, or null for none. */
    private static ShotelGrowthSound @Nullable [] playing;

    private final boolean sweeps;
    private final int chargeTicks;
    private int lastHeldTicks;

    private ShotelGrowthSound(SoundEvent sound, float volume, float pitch, boolean sweeps, int chargeTicks) {
        super(sound, SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
        this.volume = volume;
        this.pitch = pitch;
        this.sweeps = sweeps;
        this.chargeTicks = chargeTicks;
        this.lastHeldTicks = 1;
        this.looping = false;
        this.delay = 0;
        this.relative = true;
        this.attenuation = SoundInstance.Attenuation.NONE;
    }

    /**
     * The bone layer's pitch on a tick of the hold.
     *
     * @param k the hold's tick, 0 on the first held tick
     * @return the pitch, 0.5 swept to 0.8 by tick 19 and held there after
     */
    static float bonePitchAt(int k) {
        return BONE_LOW_PITCH + (BONE_HIGH_PITCH - BONE_LOW_PITCH) * Math.clamp(k, 0, SWEEP_LAST_TICK)
                / SWEEP_LAST_TICK;
    }

    /**
     * The creak layer's pitch on a tick of the hold.
     *
     * @param k the hold's tick, 0 on the first held tick
     * @return the pitch, the same on every tick
     */
    static float creakPitchAt(int k) {
        return CREAK_PITCH;
    }

    /**
     * Whether the growing sound starts on a tick: a Blade hold's first held tick.
     *
     * @param formsAShotel whether the held caster selects Blade
     * @param heldTicks    the ticks right click has been held, the first counted 1
     * @return true where both layers start
     */
    static boolean startsOn(boolean formsAShotel, int heldTicks) {
        return formsAShotel && heldTicks == 1;
    }

    /**
     * Whether the growing sound keeps playing on a tick: while the Blade hold runs, and on once a hold that filled
     * Blade's charge is let go; a hold let go short of the charge stops it.
     *
     * @param heldTicks     the ticks the Blade hold has run, 0 once it ends
     * @param lastHeldTicks the ticks the hold had run on the tick before
     * @param chargeTicks   the ticks Blade's charge takes to fill
     * @return true where both layers keep playing
     */
    static boolean keepsPlaying(int heldTicks, int lastHeldTicks, int chargeTicks) {
        return heldTicks > 0 || lastHeldTicks >= chargeTicks;
    }

    /**
     * Starts both layers on the local player's Blade hold's first tick.
     *
     * @param player the local player
     */
    public static void tick(Player player) {
        int heldTicks = GloveUseTracker.heldTicks();
        if (!startsOn(HeldBlades.selectionFormsAShotel(player), heldTicks)) {
            return;
        }
        int chargeTicks = HeldBlades.selectionChargeTicks(player);
        stopPlaying();
        playing = new ShotelGrowthSound[] {
            new ShotelGrowthSound(GooSounds.SHOTEL_GROWS_BONE.get(), BONE_VOLUME, bonePitchAt(0), true, chargeTicks),
            new ShotelGrowthSound(GooSounds.SHOTEL_GROWS_CREAK.get(), CREAK_VOLUME, creakPitchAt(0), false,
                    chargeTicks),
        };
        for (ShotelGrowthSound layer : playing) {
            Minecraft.getInstance().getSoundManager().play(layer);
        }
    }

    private static void stopPlaying() {
        if (playing != null) {
            for (ShotelGrowthSound layer : playing) {
                layer.stop();
            }
            playing = null;
        }
    }

    /** Sweeps the bone's pitch on with the hold, and stops both layers where the hold ends short of the charge. */
    @Override
    public void tick() {
        Player player = Minecraft.getInstance().player;
        int heldTicks = player != null && HeldBlades.selectionFormsAShotel(player) ? GloveUseTracker.heldTicks() : 0;
        if (!keepsPlaying(heldTicks, lastHeldTicks, chargeTicks)) {
            stop();
            return;
        }
        int k = heldTicks > 0 ? heldTicks - 1 : SWEEP_LAST_TICK;
        pitch = sweeps ? bonePitchAt(k) : creakPitchAt(k);
        lastHeldTicks = heldTicks > 0 ? heldTicks : lastHeldTicks;
    }
}
