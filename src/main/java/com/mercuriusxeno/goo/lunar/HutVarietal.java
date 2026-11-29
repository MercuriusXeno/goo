package com.mercuriusxeno.goo.lunar;

import java.util.Locale;

/**
 * The four huts eldritch ground's city builds, its most common buildings: a dome hut, a stilt hut, a ruined hut and a
 * row of huts. A lot standing one hut draws it by the weights here; a row takes two lots side by side, so the plan
 * draws it apart from them.
 * decision eldritch-huts-come-as-dome-stilt-ruined-and-row
 */
public enum HutVarietal {
    /** A dome 5 to 7 across with a low door and one room holding a small alien cache. */
    DOME(4),
    /** A hut raised on alien pillars and reached by a ramp. */
    STILT(3),
    /** Broken walls and floor with no roof, a few things scattered inside. */
    RUINED(3),
    /** Three to five huts in a line along a path. */
    ROW(0);

    private final int weight;

    HutVarietal(int weight) {
        this.weight = weight;
    }

    /**
     * The varietal a lot standing one hut builds, drawn by weight from a roll.
     *
     * @param roll a roll, any long
     * @return the dome, stilt or ruined hut
     */
    static HutVarietal single(long roll) {
        int total = 0;
        for (HutVarietal varietal : values()) {
            total += varietal.weight;
        }
        int pick = (int) Math.floorMod(roll, (long) total);
        for (HutVarietal varietal : values()) {
            pick -= varietal.weight;
            if (pick < 0) {
                return varietal;
            }
        }
        return DOME;
    }

    /**
     * The varietal's name as a sign or a key reads it.
     *
     * @return the name, lower case
     */
    public String spoken() {
        return name().toLowerCase(Locale.ROOT);
    }
}
