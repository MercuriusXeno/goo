package com.mercuriusxeno.goo.lunar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mercuriusxeno.goo.block.alienstructure.AlienMaterial;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Reads a laid alien structure by the role each of its blocks plays and asserts the capped-filler rules: every filler
 * column ends upward on a cap, every wall run of two or more ends sideways on an end, every filler column three or more
 * high holds one seam on the structure's one seam course, every door opening is framed by ends and a lintel, every end
 * column is finished by a capstone unlike the cap beside it, no cap is cut from Runic or Seam, and no glyph or tile
 * stands over a glyph or tile, nor any glyph beside another.
 * decision alien-walls-are-capped-filler-stone
 */
final class AlienWallChecks {

    private static final Set<AlienMaterial> BARRED_FROM_CAPS = Set.of(AlienMaterial.XENO_RUNES,
            AlienMaterial.XENO_SEAM);
    private static final int ROOF_NEIGHBOURS = 3;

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
        /** A tile topping a wall: a cap, a roof, a rib or an accent. */
        TILE,
        /** A floor tile. */
        FLOOR,
        /** A worked facing topping a wall. */
        CAP_FACING,
        /** A glyph of a glyph-band top. */
        CAP_GLYPH,
        /** A pillar lying along x, a lying cap or a lintel. */
        LYING_X,
        /** A pillar lying along z, a lying cap or a lintel. */
        LYING_Z,
        /** A pillar lying across a door opening's head. */
        LINTEL,
        /** An upright pillar or a stacked facing the pass stood at a wall's edge. */
        END,
        /** An upright pillar a design stands, holding up what it holds. */
        POST,
        /** A facing that may top or end a wall. */
        FACING,
        /** A tile finishing an end column. */
        CAPSTONE_TILE,
        /** A facing finishing an end column. */
        CAPSTONE_FACING,
        /** Open air a design carves. */
        AIR,
        /** Anything else. */
        OTHER;

        boolean inWall() {
            return this == FILLER || this == SEAM || this == DOOR_GLYPH;
        }

        boolean caps() {
            return wallCap() || capstone();
        }

        boolean wallCap() {
            return this == TILE || this == FLOOR || this == CAP_FACING || this == CAP_GLYPH || lying()
                    || this == FACING;
        }

        boolean lying() {
            return this == LYING_X || this == LYING_Z;
        }

        boolean capstone() {
            return this == CAPSTONE_TILE || this == CAPSTONE_FACING;
        }

        boolean ends() {
            return this == END || this == POST || this == FACING;
        }

        boolean glyph() {
            return this == DOOR_GLYPH || this == CAP_GLYPH;
        }

        boolean glyphOrTile() {
            return glyph() || this == TILE || this == FLOOR || this == CAPSTONE_TILE;
        }
    }

    /** A spot in a laid structure. */
    record Spot(int dx, int dy, int dz) {
        Spot moved(int east, int up, int south) {
            return new Spot(dx + east, dy + up, dz + south);
        }

        List<Spot> sides() {
            return List.of(moved(1, 0, 0), moved(-1, 0, 0), moved(0, 0, 1), moved(0, 0, -1));
        }

        List<Spot> neighbours() {
            return List.of(moved(1, 0, 0), moved(-1, 0, 0), moved(0, 1, 0), moved(0, -1, 0), moved(0, 0, 1),
                    moved(0, 0, -1));
        }
    }

    /** One block as it stands: its role, and the block and material it is cut as. */
    record Laid(Role role, String block, AlienMaterial material) {
    }

    static Role at(Map<Spot, Laid> laid, Spot spot) {
        Laid block = laid.get(spot);
        return block == null ? Role.OTHER : block.role();
    }

    /** Asserts every filler column ends upward on a cap, every run on ends, and every tall column holds one seam. */
    static void assertCappedFillerWalls(String name, Map<Spot, Laid> laid) {
        laid.forEach((spot, block) -> {
            if (block.role() == Role.FILLER) {
                assertColumnCapped(name, laid, spot);
                assertRunEnded(name, laid, spot, 1, 0);
                assertRunEnded(name, laid, spot, 0, 1);
            }
        });
        assertOneSeamPerTallColumn(name, laid);
    }

    private static void assertColumnCapped(String name, Map<Spot, Laid> laid, Spot spot) {
        Spot over = spot.moved(0, 1, 0);
        while (at(laid, over).inWall()) {
            over = over.moved(0, 1, 0);
        }
        assertTrue(at(laid, over).caps(), name + " at " + spot + " is filler whose column ends at " + over + " on "
                + at(laid, over));
    }

    /** A run one block long along an axis is the wall's thickness, not its length, and takes no end. */
    private static void assertRunEnded(String name, Map<Spot, Laid> laid, Spot spot, int east, int south) {
        Spot first = spot;
        while (at(laid, first.moved(-east, 0, -south)).inWall()) {
            first = first.moved(-east, 0, -south);
        }
        Spot last = spot;
        while (at(laid, last.moved(east, 0, south)).inWall()) {
            last = last.moved(east, 0, south);
        }
        if (first.equals(last)) {
            return;
        }
        for (Spot past : List.of(first.moved(-east, 0, -south), last.moved(east, 0, south))) {
            assertTrue(at(laid, past).ends(), name + " at " + spot + " is filler whose run ends at " + past + " on "
                    + at(laid, past));
        }
    }

    /** Every vertical stack of wall three or more high holds one seam, and a seam stands in no other place. */
    private static void assertOneSeamPerTallColumn(String name, Map<Spot, Laid> laid) {
        tallColumns(laid).forEach((bottom, high) -> {
            int seams = 0;
            for (int up = 0; up < high; up++) {
                seams += at(laid, bottom.moved(0, up, 0)) == Role.SEAM ? 1 : 0;
            }
            assertEquals(high >= 3 ? 1 : 0, seams, name + " at " + bottom + " stands a wall column " + high
                    + " high holding " + seams + " seams");
        });
    }

    /** Every vertical stack of wall, by its bottom block, and how high it stands. */
    private static Map<Spot, Integer> tallColumns(Map<Spot, Laid> laid) {
        Map<Spot, Integer> columns = new HashMap<>();
        laid.forEach((spot, block) -> {
            if (block.role().inWall() && !at(laid, spot.moved(0, -1, 0)).inWall()) {
                int high = 0;
                while (at(laid, spot.moved(0, high, 0)).inWall()) {
                    high++;
                }
                columns.put(spot, high);
            }
        });
        return columns;
    }

    /** Asserts every wall column three or more high spanning the most common seam course holds its seam there. */
    static void assertSeamOnOneCourse(String name, Map<Spot, Laid> laid) {
        Map<Integer, Integer> seams = new HashMap<>();
        laid.forEach((spot, block) -> {
            if (block.role() == Role.SEAM) {
                seams.merge(spot.dy(), 1, Integer::sum);
            }
        });
        if (seams.isEmpty()) {
            return;
        }
        int course = seams.entrySet().stream().max(Comparator.comparingInt(Map.Entry<Integer, Integer>::getValue)
                .thenComparing(Map.Entry::getKey, Comparator.reverseOrder())).orElseThrow().getKey();
        tallColumns(laid).forEach((bottom, high) -> {
            if (high >= 3 && bottom.dy() <= course && course < bottom.dy() + high) {
                Spot seam = new Spot(bottom.dx(), course, bottom.dz());
                assertEquals(Role.SEAM, at(laid, seam), name + " at " + seam + " should seam its column on the seam "
                        + "course " + course);
            }
        });
    }

    /** Asserts no glyph or tile stands directly over a glyph or tile, and no glyph beside another. */
    static void assertNoGlyphOrTileStackedOrGlyphsTouching(String name, Map<Spot, Laid> laid) {
        laid.forEach((spot, block) -> {
            Role over = at(laid, spot.moved(0, 1, 0));
            assertTrue(!(block.role().glyphOrTile() && over.glyphOrTile()), name + " at " + spot + " lays "
                    + block.role() + " under " + over);
            if (block.role().glyph()) {
                for (Spot beside : spot.neighbours()) {
                    assertTrue(!at(laid, beside).glyph(), name + " at " + spot + " sets a glyph touching the glyph at "
                            + beside);
                }
            }
        });
    }

    /**
     * Asserts no cap, roof, trim or capstone, and no tile raised off the ground open to the sky, is cut from Runic or
     * Seam, and no band glyph stands where the cap spreads into a roof.
     */
    static void assertCapsAvoidRunicAndSeam(String name, Map<Spot, Laid> laid) {
        laid.forEach((spot, block) -> {
            boolean roof = block.role() == Role.FLOOR && spot.dy() > 0 && !laid.containsKey(spot.moved(0, 1, 0));
            if ((block.role().caps() && block.role() != Role.FLOOR) || roof) {
                assertTrue(!BARRED_FROM_CAPS.contains(block.material()), name + " at " + spot + " cuts its "
                        + block.role() + " from " + block.material());
            }
            if (block.role() == Role.CAP_GLYPH) {
                long beside = spot.sides().stream().filter(side -> at(laid, side).caps()).count();
                assertTrue(beside < ROOF_NEIGHBOURS, name + " at " + spot + " lays a band glyph in a roof");
            }
        });
    }

    /**
     * Asserts every open cell flanked by wall along an axis, with wall standing over it, is framed: a pillar lying along
     * that axis over it, and ends at its sides.
     */
    static void assertDoorwaysFramed(String name, Map<Spot, Laid> laid) {
        laid.forEach((spot, block) -> {
            if (block.role() != Role.AIR) {
                return;
            }
            Role over = at(laid, spot.moved(0, 1, 0));
            if (!over.inWall() && !over.ends() && over != Role.LINTEL) {
                return;
            }
            for (int[] axis : new int[][] {{1, 0}, {0, 1}}) {
                Spot one = spot.moved(axis[0], 0, axis[1]);
                Spot other = spot.moved(-axis[0], 0, -axis[1]);
                if (isWallish(at(laid, one)) && isWallish(at(laid, other))) {
                    assertTrue(over == Role.LINTEL, name + " at " + spot + " is a door opening whose head is "
                            + over);
                    assertTrue(!at(laid, one).inWall() && !at(laid, other).inWall(), name + " at " + spot
                            + " is a door opening flanked by plain filler");
                    return;
                }
            }
        });
    }

    private static boolean isWallish(Role role) {
        return role.inWall() || role.ends();
    }

    /**
     * Asserts every end column the pass stood is finished: where its top meets the structure's top, a capstone unlike
     * the cap beside it, or, in a risen style, the column carried on through the cap line; never the wall's own cap,
     * and never bare in a style that lays capstones.
     */
    static void assertEndColumnsFinished(String name, Map<Spot, Laid> laid, boolean risen) {
        laid.forEach((spot, block) -> {
            if (block.role() != Role.END || at(laid, spot.moved(0, 1, 0)) == Role.END) {
                return;
            }
            Spot over = spot.moved(0, 1, 0);
            Role above = at(laid, over);
            assertTrue(!above.wallCap(), name + " at " + spot + " tops an end column with its wall's cap " + above);
            if (above.capstone()) {
                Laid capstone = laid.get(over);
                for (Spot side : over.sides()) {
                    Laid cap = laid.get(side);
                    if (cap != null && cap.role().wallCap()) {
                        assertNotEquals(cap.block() + " " + cap.material(), capstone.block() + " " + capstone.material(),
                                name + " at " + over + " sets a capstone repeating the cap beside it");
                    }
                }
            } else if (above == Role.AIR || !laid.containsKey(over)) {
                boolean carried = risen && at(laid, spot.moved(0, -1, 0)) == Role.END;
                assertTrue(carried, name + " at " + spot + " leaves an end column bare below its wall's top");
            }
        });
    }
}
