package com.mercuriusxeno.goo.registry;

import com.mercuriusxeno.goo.Goo;
import net.minecraft.resources.Identifier;
import java.util.List;
import java.util.stream.IntStream;

/**
 * The ids of goo's own sound events, held apart from {@link GooSounds} so
 * code naming a sound reads its id without binding the sound registry.
 */
public final class GooSoundIds {

    /**
     * The shared ability-down cue every held effect naming no down sound of
     * its own plays when it ends: a descending woosh.
     * held-effects-sound-up-and-down
     */
    public static final Identifier ABILITY_DOWN = Identifier.fromNamespaceAndPath(Goo.MODID, "effects.ability_down");

    /**
     * Decay's gnat buzz: one bee loop clip, so every play sounds
     * alike where the bee's own event picks among five
     * (decision decay-gnats-degrade-each-block-once).
     */
    public static final Identifier GNAT_BUZZ = Identifier.fromNamespaceAndPath(Goo.MODID, "effects.gnat_buzz");


    /**
     * The slime coat's boing, each bounce: the vanilla slime's own squelches,
     * short and dry (decision bounce-ramps-jump-height-while-jump-is-held).
     */
    public static final Identifier BOING = Identifier.fromNamespaceAndPath(Goo.MODID, "effects.boing");

    /**
     * Build's rise: the mod's own synthesized dull earthquake rumble, looped
     * at the rising stone for the whole climb
     * (decision spire-rumbles-like-a-dull-earthquake).
     */
    public static final Identifier EARTH_RUMBLE = Identifier.fromNamespaceAndPath(Goo.MODID, "effects.earth_rumble");

    /**
     * Click's click: vanilla's comparator click under an id of the mod's own,
     * so Sculker's sub-rank table rings it at 15 and a real comparator keeps
     * its own rank (decision sculker-echo-intensity-follows-vibration-rank).
     */
    public static final Identifier CLICK = Identifier.fromNamespaceAndPath(Goo.MODID, "ability.click");

    /**
     * The echo Click's wave sheds on its way: the same comparator click under
     * an id of its own, so Sculker's sub-rank table rings it at 5 and leaves
     * the landing's click at 15.
     * decision click-travel-echoes-ring-at-rank-five
     */
    public static final Identifier CLICK_TRAIL = Identifier.fromNamespaceAndPath(Goo.MODID, "ability.click_trail");

    /**
     * A portal standing: the mod's own synthesized zap opening into a brief
     * hum, like a portal gun shot landing
     * (decision portal-placement-plays-a-zap-that-opens-into-a-hum).
     */
    public static final Identifier PORTAL_PLACE = Identifier.fromNamespaceAndPath(Goo.MODID, "effects.portal_place");

    /**
     * A body stepping through a portal or a wormhole mouth: the mod's own
     * synthesized quick soft airy whoosh, at both ends
     * (decision stepping-through-plays-a-soft-whoosh-at-both-ends).
     */
    public static final Identifier PORTAL_CROSS = Identifier.fromNamespaceAndPath(Goo.MODID, "effects.portal_cross");

    /**
     * A standing portal or wormhole mouth: the mod's own synthesized soft
     * ambient hum, one seamless loop
     * (decision standing-portals-loop-a-soft-ambient-hum).
     */
    public static final Identifier PORTAL_HUM = Identifier.fromNamespaceAndPath(Goo.MODID, "effects.portal_hum");

    /**
     * A Zone room gaining a full block on every side: a dull low wub,
     * a synthesized placeholder the operator may swap
     * (decision full-block-growth-wubs-and-raises-void-motes).
     */
    public static final Identifier ZONE_WUB = Identifier.fromNamespaceAndPath(Goo.MODID, "effects.zone_wub");

    /**
     * A sized charge reaching a stage: the Zone wub's first take alone,
     * so every stage pitches one base tone and the stages stand 0.125 apart
     * on one harmonic series (decision blast-charge-wubs-higher-at-each-stage).
     */
    public static final Identifier CHARGE_WUB = Identifier.fromNamespaceAndPath(Goo.MODID, "effects.charge_wub");

    /**
     * A door conjured before a player channeling Zone toward the pocket:
     * a rising shimmer, a synthesized placeholder the operator may swap
     * (decision channeling-to-the-pocket-conjures-a-door-that-envelops-the-player).
     */
    public static final Identifier ZONE_CONJURE =
            Identifier.fromNamespaceAndPath(Goo.MODID, "effects.zone_conjure");

    /**
     * The conjured door carrying a player into the pocket, sent to them as it
     * envelops them and again as they arrive, in place of the nether portal's
     * travel sound: the conjuring shimmer's sample for now, its own event so
     * the operator may swap it
     * (decision door-carries-its-own-sound-through-the-change).
     */
    public static final Identifier ZONE_DOOR = Identifier.fromNamespaceAndPath(Goo.MODID, "effects.zone_door");

    /**
     * Void's hole opening: the Zone room's wub under a subtitle naming the
     * hole, played pitched up (decision hole-opens-with-the-outsider-wub-pitched-up).
     */
    public static final Identifier HOLE_OPEN = Identifier.fromNamespaceAndPath(Goo.MODID, "effects.hole_open");

    /**
     * Void's hole closing on a punch or when its time runs out: the Zone
     * room's wub reversed, played pitched down
     * (decision hole-closes-with-the-outsider-wub-reversed-and-pitched-down).
     */
    public static final Identifier HOLE_CLOSE = Identifier.fromNamespaceAndPath(Goo.MODID, "effects.hole_close");

    /**
     * A residual Vacuum takes: a short wet slurp built from vanilla's slime
     * and honey samples, pitched up along the wave
     * (decision vacuum-sounds-a-suction-wind-and-rising-slurps).
     */
    public static final Identifier VACUUM_SLURP = Identifier.fromNamespaceAndPath(Goo.MODID, "effects.vacuum_slurp");

    /**
     * Lunar's rising tone: sent to the caster as the fixation begins, rising over the whole trip to peak as
     * the white floods the view and Lunar carries them
     * (decision gate-fixates-your-view-on-the-moon-until-it-takes-you).
     */
    public static final Identifier LUNAR_TONE = Identifier.fromNamespaceAndPath(Goo.MODID, "effects.lunar_tone");

    /** The takes each of Blade's growing shotel's layers plays, one a stretch. */
    private static final int SHOTEL_GROWTH_TAKES = 4;

    /**
     * Blade's growing shotel's creaks: vanilla's four creaking sways, one per take, in take order
     * (decision blade-shotel-grows-to-a-creak-and-knock).
     */
    public static final List<Identifier> SHOTEL_GROWS_SWAYS = takesOf("effects.shotel_grows_sway");

    /**
     * Blade's growing shotel's knocks: vanilla's first four bone block steps, one per take, in take order
     * (decision blade-shotel-grows-to-a-creak-and-knock).
     */
    public static final List<Identifier> SHOTEL_GROWS_KNOCKS = takesOf("effects.shotel_grows_knock");

    private static List<Identifier> takesOf(String prefix) {
        return IntStream.rangeClosed(1, SHOTEL_GROWTH_TAKES)
                .mapToObj(take -> Identifier.fromNamespaceAndPath(Goo.MODID, prefix + take)).toList();
    }

    private GooSoundIds() {
    }
}
