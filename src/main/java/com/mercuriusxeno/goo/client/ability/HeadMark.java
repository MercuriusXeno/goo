package com.mercuriusxeno.goo.client.ability;

import com.mercuriusxeno.goo.Goo;
import net.minecraft.resources.Identifier;
import java.util.Optional;

/**
 * The icon floating over a marked mob's head: Charm's dark purple heart,
 * Lead's red clenched fist or Doom's mark. A mob both charmed and led wears
 * the heart, the charm being the one that turns it, and a charm or a lead
 * shows over doom.
 * charm-glisten-and-icon-over-the-head
 * rallied-mobs-wear-a-red-clenched-fist
 */
public enum HeadMark {
    /** Charm's dark purple heart. */
    CHARMED_HEART("textures/entity/charmed_heart.png"),
    /** Lead's red clenched fist. */
    LEAD_FIST("textures/entity/lead_fist.png"),
    /** Doom's mark, held until the mob is struck (decision doom-makes-the-next-hit-deal-bonus-by-time-doomed). */
    DOOM_MARK("textures/entity/doom_mark.png");

    /** The texture's path, held as a string so the enum carries no unserializable instance field. */
    private final String texturePath;

    HeadMark(String texturePath) {
        this.texturePath = texturePath;
    }

    /** @return the texture the icon draws */
    public Identifier texture() {
        return Identifier.fromNamespaceAndPath(Goo.MODID, texturePath);
    }

    /**
     * The mark a mob wears over its head.
     *
     * @param charmed whether the mob holds a charm
     * @param led whether the mob holds a lead
     * @return the mark, empty for a mob holding neither
     */
    static Optional<HeadMark> of(boolean charmed, boolean led) {
        return of(charmed, led, false);
    }

    /**
     * The mark a mob wears over its head, doom counted.
     *
     * @param charmed whether the mob holds a charm
     * @param led     whether the mob holds a lead
     * @param doomed  whether the mob carries doom
     * @return the mark, empty for a mob holding none
     */
    static Optional<HeadMark> of(boolean charmed, boolean led, boolean doomed) {
        if (charmed) {
            return Optional.of(CHARMED_HEART);
        }
        if (led) {
            return Optional.of(LEAD_FIST);
        }
        return doomed ? Optional.of(DOOM_MARK) : Optional.empty();
    }
}
