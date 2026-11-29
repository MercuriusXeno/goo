package com.mercuriusxeno.goo.ability.program;

/**
 * The field an ailment overlay draws over a model; the overlay shader picks
 * its pattern by the constant's ordinal, so the order here is the shader's
 * PATTERN_* numbering.
 * Decision ailment-overlay-shader-per-ailment.
 */
public enum AilmentPattern {
    /** Small pointed bone scales, each row lying over the row below, Chitin's (decision chitin-is-scales-moved-from-crystal). */
    SCALES,
    /** A swirling speckled shimmer, the ender warp's look. */
    SHIMMER,
    /** A rough opaque stone crust over the whole model. */
    STONE,
    /** Pale frost crystals rimming the model. */
    FROST,
    /**
     * A translucent gel shell that wobbles and stretches over the model
     * (decision weird-bounces-and-softens-harm).
     */
    WOBBLE,
    /**
     * The shimmer's speckle with its specks travelling: two layers wander on their own looping paths and cross,
     * so the light moves over the model rather than swelling in place
     * (decision undying-spends-dire-to-survive-a-killing-blow).
     */
    DRIFTING_SHIMMER
}
