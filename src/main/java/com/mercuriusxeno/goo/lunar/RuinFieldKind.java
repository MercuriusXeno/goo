package com.mercuriusxeno.goo.lunar;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;
import java.util.Locale;

/**
 * The four kinds of ruin field filling eldritch ground between its buildings, as if the city was fought over: rubble
 * and broken walls, building foundations, scattered debris to loot, and blast scars of scorched ground. Each kind is a
 * placed feature of its own, so each is placed at its own rate.
 * decision eldritch-ruin-fields-hold-rubble-foundations-debris-and-scorch
 */
public enum RuinFieldKind implements StringRepresentable {
    /** Piles of alien block rubble, wall stubs a few blocks high and fallen pillars. */
    RUBBLE,
    /** Tiled floor outlines and footings with no walls. */
    FOUNDATION,
    /** A loose alien block, a small xeno goo puddle or a broken alien tech block to mine. */
    DEBRIS,
    /** A small blast scar of scorched ground. */
    SCORCH;

    /** The data codec, reading the kind's lower-case name. */
    public static final Codec<RuinFieldKind> CODEC = StringRepresentable.fromEnum(RuinFieldKind::values);

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
