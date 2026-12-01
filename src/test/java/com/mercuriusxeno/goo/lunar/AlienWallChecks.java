package com.mercuriusxeno.goo.lunar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Reads a laid alien structure by the role each of its blocks plays and asserts the capped-filler rules: every filler
 * column ends upward on a cap, every wall run of two or more ends sideways on an end, every filler column three or more
 * high holds one seam, and no glyph or tile stands over a glyph or tile, nor any glyph beside another.
 * decision alien-walls-are-capped-filler-stone
 */
final class AlienWallChecks {

    private AlienWallChecks() {
    }

    /** The role a laid block plays in a wall. */
    enum Role {
        /** Filler stone. */
        FILLER,
        /** The one seam line's Seam facing. */
        SEAM,
        /** The glyph a building marks beside its door, set in its wall. */
        DOOR_GLYPH,
        /** A tile: a cap, a floor, a rib or an accent. */
        TILE,
        /** A worked facing topping a wall. */
        CAP_FACING,
        /** A glyph of a glyph-band top. */
        CAP_GLYPH,
        /** A pillar lying along a wall's top. */
        CAP_PILLAR,
        /** An upright pillar or a stacked facing ending a wall. */
        END,
        /** A facing that may top or end a wall. */
        FACING,
        /** Anything else. */
        OTHER;

        boolean inWall() {
            return this == FILLER || this == SEAM || this == DOOR_GLYPH;
        }

        boolean caps() {
            return this == TILE || this == CAP_FACING || this == CAP_GLYPH || this == CAP_PILLAR || this == FACING;
        }

        boolean ends() {
            return this == END || this == FACING;
        }

        boolean glyph() {
            return this == DOOR_GLYPH || this == CAP_GLYPH;
        }

        boolean glyphOrTile() {
            return glyph() || this == TILE;
        }
    }

    /** A spot in a laid structure. */
    record Spot(int dx, int dy, int dz) {
        Spot moved(int east, int up, int south) {
            return new Spot(dx + east, dy + up, dz + south);
        }

        List<Spot> neighbours() {
            return List.of(moved(1, 0, 0), moved(-1, 0, 0), moved(0, 1, 0), moved(0, -1, 0), moved(0, 0, 1),
                    moved(0, 0, -1));
        }
    }

    static Role at(Map<Spot, Role> roles, Spot spot) {
        return roles.getOrDefault(spot, Role.OTHER);
    }

    /** Asserts every filler column ends upward on a cap, every run on ends, and every tall column holds one seam. */
    static void assertCappedFillerWalls(String name, Map<Spot, Role> roles) {
        roles.forEach((spot, role) -> {
            if (role == Role.FILLER) {
                assertColumnCapped(name, roles, spot);
                assertRunEnded(name, roles, spot, 1, 0);
                assertRunEnded(name, roles, spot, 0, 1);
            }
        });
        assertOneSeamPerTallColumn(name, roles);
    }

    private static void assertColumnCapped(String name, Map<Spot, Role> roles, Spot spot) {
        Spot over = spot.moved(0, 1, 0);
        while (at(roles, over).inWall()) {
            over = over.moved(0, 1, 0);
        }
        assertTrue(at(roles, over).caps(), name + " at " + spot + " is filler whose column ends at " + over + " on "
                + at(roles, over));
    }

    /** A run one block long along an axis is the wall's thickness, not its length, and takes no end. */
    private static void assertRunEnded(String name, Map<Spot, Role> roles, Spot spot, int east, int south) {
        Spot first = spot;
        while (at(roles, first.moved(-east, 0, -south)).inWall()) {
            first = first.moved(-east, 0, -south);
        }
        Spot last = spot;
        while (at(roles, last.moved(east, 0, south)).inWall()) {
            last = last.moved(east, 0, south);
        }
        if (first.equals(last)) {
            return;
        }
        for (Spot past : List.of(first.moved(-east, 0, -south), last.moved(east, 0, south))) {
            assertTrue(at(roles, past).ends(), name + " at " + spot + " is filler whose run ends at " + past + " on "
                    + at(roles, past));
        }
    }

    /** Every vertical stack of wall three or more high holds one seam, and a seam stands in no other place. */
    private static void assertOneSeamPerTallColumn(String name, Map<Spot, Role> roles) {
        Set<Spot> seen = new HashSet<>();
        roles.forEach((spot, role) -> {
            if (!role.inWall() || at(roles, spot.moved(0, -1, 0)).inWall() || !seen.add(spot)) {
                return;
            }
            int high = 0;
            int seams = 0;
            for (Spot up = spot; at(roles, up).inWall(); up = up.moved(0, 1, 0)) {
                high++;
                seams += at(roles, up) == Role.SEAM ? 1 : 0;
            }
            assertEquals(high >= 3 ? 1 : 0, seams, name + " at " + spot + " stands a wall column " + high
                    + " high holding " + seams + " seams");
        });
    }

    /** Asserts no glyph or tile stands directly over a glyph or tile, and no glyph beside another. */
    static void assertNoGlyphOrTileStackedOrGlyphsTouching(String name, Map<Spot, Role> roles) {
        roles.forEach((spot, role) -> {
            Role over = at(roles, spot.moved(0, 1, 0));
            assertTrue(!(role.glyphOrTile() && over.glyphOrTile()), name + " at " + spot + " lays " + role + " under "
                    + over);
            if (role.glyph()) {
                for (Spot beside : spot.neighbours()) {
                    assertTrue(!at(roles, beside).glyph(), name + " at " + spot + " sets a glyph touching the glyph at "
                            + beside);
                }
            }
        });
    }
}
