package com.mercuriusxeno.goo.lab;

import java.util.List;

/**
 * One varietal the lunar gallery shows: the sign naming it, the ground it generates on, what it places and how far that
 * reaches across from the plot's centre, and the row it stands in.
 * decision lab-builds-a-lunar-gallery-of-every-structure-varietal
 *
 * @param sign    the sign's lines, the entry's name first and its varietal under it
 * @param ground  the ground it generates on, which floors its plot
 * @param exhibit what it places
 * @param reach   how far it reaches across from the plot's centre, each way
 * @param row     the row it stands in; the gallery starts a new row where this changes
 */
public record GalleryEntry(List<String> sign, GalleryGround ground, GalleryExhibit exhibit, int reach, String row) {

    /**
     * Holds the sign lines as an unmodifiable copy.
     */
    public GalleryEntry {
        sign = List.copyOf(sign);
    }
}
