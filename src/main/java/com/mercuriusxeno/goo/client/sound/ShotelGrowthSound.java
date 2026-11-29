package com.mercuriusxeno.goo.client.sound;

import com.mercuriusxeno.goo.client.ability.HeldBlades;
import com.mercuriusxeno.goo.client.throwing.GloveUseTracker;
import com.mercuriusxeno.goo.registry.GooSoundIds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import java.util.ArrayList;
import java.util.List;

/**
 * Blade's growing shotel's sound, sampler pick D, creak and knock, heard by the holder alone at the ears as the
 * holder alone sees the shotel form: the creaking's sway creaks alternate with bone block hits across the hold, both
 * rising, a stretch then a set, four times. A hold ending short of Blade's charge stops what still sounds and plays
 * no more; a hold that fills it lets them play out.
 * decision blade-shotel-grows-to-a-creak-and-knock
 */
public final class ShotelGrowthSound {

    /**
     * One sound of the hold.
     *
     * @param tick   the hold's tick it plays on, 0 on the first held tick
     * @param sound  the sound event
     * @param pitch  its pitch
     * @param volume its volume
     */
    record Cue(int tick, Identifier sound, float pitch, float volume) {
    }

    /** The creaks' volume. */
    private static final float SWAY_VOLUME = 0.5f;
    /** The knocks' volume. */
    private static final float KNOCK_VOLUME = 0.55f;

    /** The hold's sounds in the order they play, as the sampler built pick D. */
    static final List<Cue> CUES = List.of(
            new Cue(0, GooSoundIds.SHOTEL_GROWS_SWAYS.get(0), 0.9f, SWAY_VOLUME),
            new Cue(2, GooSoundIds.SHOTEL_GROWS_KNOCKS.get(0), 0.8f, KNOCK_VOLUME),
            new Cue(5, GooSoundIds.SHOTEL_GROWS_SWAYS.get(1), 1.0f, SWAY_VOLUME),
            new Cue(7, GooSoundIds.SHOTEL_GROWS_KNOCKS.get(1), 1.0f, KNOCK_VOLUME),
            new Cue(10, GooSoundIds.SHOTEL_GROWS_SWAYS.get(2), 1.1f, SWAY_VOLUME),
            new Cue(12, GooSoundIds.SHOTEL_GROWS_KNOCKS.get(2), 1.2f, KNOCK_VOLUME),
            new Cue(15, GooSoundIds.SHOTEL_GROWS_SWAYS.get(3), 1.2f, SWAY_VOLUME),
            new Cue(17, GooSoundIds.SHOTEL_GROWS_KNOCKS.get(3), 1.4f, KNOCK_VOLUME));

    /** The sounds the live hold has played, which a hold let go short of the charge stops. */
    private static final List<SoundInstance> PLAYING = new ArrayList<>();
    /** The ticks the Blade hold had run on the tick before, 0 for none. */
    private static int lastHeldTicks;
    /** The ticks the held selection's charge takes to fill. */
    private static int chargeTicks;
    /** Whether the live hold plays its cues: false for the right click dismissing a standing shotel. */
    private static boolean sounding;

    private ShotelGrowthSound() {
    }

    /**
     * The sounds playing on a tick of the hold.
     *
     * @param k the hold's tick, 0 on the first held tick
     * @return the cues on that tick, none for most
     */
    /**
     * Whether a hold sounds the shotel growing: a Blade hold that forms one, and never the right click dismissing a
     * shotel that already stands (operator UAT 2026-11-29).
     *
     * @param formsAShotel whether the held caster selects Blade
     * @param holdsAShotel whether the caster held a shotel as the hold began
     * @return true where the hold plays its cues
     */
    static boolean soundsThisHold(boolean formsAShotel, boolean holdsAShotel) {
        return formsAShotel && !holdsAShotel;
    }

    static List<Cue> cuesOn(int k) {
        return CUES.stream().filter(cue -> cue.tick() == k).toList();
    }

    /**
     * Whether the hold's sound keeps playing on a tick: while the Blade hold runs, and on once a hold that filled
     * Blade's charge is let go; a hold let go short of the charge stops it.
     *
     * @param heldTicks     the ticks the Blade hold has run, 0 once it ends
     * @param lastHeldTicks the ticks the hold had run on the tick before
     * @param chargeTicks   the ticks Blade's charge takes to fill
     * @return true where the sound keeps playing
     */
    static boolean keepsPlaying(int heldTicks, int lastHeldTicks, int chargeTicks) {
        return heldTicks > 0 || lastHeldTicks >= chargeTicks;
    }

    /**
     * Plays the hold's cues on each tick of the local player's Blade hold, and stops them where the hold ends short
     * of the charge.
     *
     * @param player the local player
     */
    public static void tick(Player player) {
        int heldTicks = HeldBlades.selectionFormsAShotel(player) ? GloveUseTracker.heldTicks() : 0;
        if (heldTicks == 1) {
            PLAYING.clear();
            chargeTicks = HeldBlades.selectionChargeTicks(player);
            sounding = soundsThisHold(true, HeldBlades.holds(player.getId()));
        }
        if (heldTicks > 0 && sounding) {
            cuesOn(heldTicks - 1).forEach(ShotelGrowthSound::play);
        } else if (lastHeldTicks > 0 && !keepsPlaying(heldTicks, lastHeldTicks, chargeTicks)) {
            PLAYING.forEach(Minecraft.getInstance().getSoundManager()::stop);
            PLAYING.clear();
        }
        lastHeldTicks = heldTicks;
    }

    private static void play(Cue cue) {
        SoundInstance sound = new SimpleSoundInstance(cue.sound(), SoundSource.PLAYERS, cue.volume(), cue.pitch(),
                SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true);
        PLAYING.add(sound);
        ListenerSounds.play(sound);
    }
}
