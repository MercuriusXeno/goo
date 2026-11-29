package com.mercuriusxeno.goo.ability.dire;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * The Dread a player holds: how near a mob comes before Dread runs it off, how far it runs, and how fast. A range of
 * zero is no Dread.
 * decision dread-makes-the-mobs-around-you-run
 * decision dire-costs-and-values-are-spitballed-then-adjusted
 *
 * @param range the blocks around the player a mob is filled with dread within
 * @param flee  the blocks a dreaded mob runs off to
 * @param speed the speed it runs at, against its walking speed
 */
public record Dreading(double range, double flee, double speed) {

    /** No Dread. */
    public static final Dreading NONE = new Dreading(0, 0, 0);

    /** Saves the Dread with the player while it stands. */
    public static final MapCodec<Dreading> CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
            Codec.DOUBLE.fieldOf("range").forGetter(Dreading::range),
            Codec.DOUBLE.fieldOf("flee").forGetter(Dreading::flee),
            Codec.DOUBLE.fieldOf("speed").forGetter(Dreading::speed)
    ).apply(inst, Dreading::new));

    /**
     * Whether a Dread stands.
     *
     * @return true while its range reaches past the player
     */
    public boolean stands() {
        return range > 0;
    }
}
