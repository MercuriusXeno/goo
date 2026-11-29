package com.mercuriusxeno.goo.lab;

/**
 * One entry's plot in the lunar gallery, in offsets from the gallery's origin on its pad's top: the column its exhibit
 * centres on, the plot it floors, and the sign at its front.
 * decision lab-builds-a-lunar-gallery-of-every-structure-varietal
 *
 * @param entry  the entry shown
 * @param centre the pad-top block its exhibit centres over
 * @param plot   the plot, from the pad's bottom to the top of the cleared air, floored with its entry's ground
 * @param sign   the sign at the plot's front, standing on the walkway's pad
 */
public record GalleryPlot(GalleryEntry entry, LabOffset centre, LabBox plot, LabOffset sign) {
}
