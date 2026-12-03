package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.lunar.EldritchBuildings.AlienBlock;
import com.mercuriusxeno.goo.lunar.EldritchBuildings.Block;
import com.mercuriusxeno.goo.lunar.EldritchBuildings.Part;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Shapes a structure's design into alien walls in the style its seed draws: every wall of filler stone topped by its
 * style's cap, a tile course, a worked facing course, a pillar lying along the wall, or glyphs alternating with facing
 * along a wall's line; every raised floor open to the sky laid as a roof; every door opening framed by an end column at
 * each side and a pillar lying across its head; every wall run ending at each vertical edge on its style's end, an
 * upright pillar or a stacked column of facing, and every end column finished by its style's capstone; every joint where
 * a pillar's end meets another pillar's side laid as its style's capstone; one seam line run
 * on one course through every wall three or more high; no glyph or tile stacked on another; and, for a building, one
 * glyph marked in a wall beside its door. Every building, gateway, city wall and ruin stub passes through it, so each
 * structure's walls follow one rule set however its design draws them.
 * decision alien-walls-are-capped-filler-stone
 * decision pillar-joints-take-a-capstone
 */
final class AlienWalls {

    /** The parts that end a wall run, carried down through the filler under them. */
    private static final Set<Part> ENDS = EnumSet.of(Part.PILLAR, Part.END_PILLAR, Part.FACING_END,
            Part.STACKING_END);
    /** The ends the pass stands at a wall's edges, whose columns take a capstone. */
    private static final Set<Part> WALL_ENDS = EnumSet.of(Part.END_PILLAR, Part.FACING_END, Part.STACKING_END);
    /** The caps an end column's capstone takes the place of. */
    private static final Set<Part> CAPS = EnumSet.of(Part.TRIM, Part.FLOOR, Part.FACING_CAP, Part.CAP_GLYPH,
            Part.PILLAR_ALONG_X, Part.PILLAR_ALONG_Z);
    /** The blocks that finish a wall standing over it, so it takes no cap of its own. */
    private static final Set<AlienBlock> FINISHING = EnumSet.of(AlienBlock.TILE, AlienBlock.FACING, AlienBlock.GLYPH,
            AlienBlock.PILLAR);
    /** A wall this many courses of filler high runs one seam line through it. */
    private static final int SEAMED_HEIGHT = 3;
    /** A cap with this many walls beside it spreads into a roof, where no band glyph stands. */
    private static final int ROOF_NEIGHBOURS = 3;

    private AlienWalls() {
    }

    /** A spot in a design, at offsets from the structure's origin. */
    private record Spot(int dx, int dy, int dz) {
        Spot moved(int east, int up, int south) {
            return new Spot(dx + east, dy + up, dz + south);
        }

        Spot above() {
            return new Spot(dx, dy + 1, dz);
        }

        Spot below() {
            return new Spot(dx, dy - 1, dz);
        }

        List<Spot> sides() {
            return List.of(new Spot(dx + 1, dy, dz), new Spot(dx - 1, dy, dz), new Spot(dx, dy, dz + 1),
                    new Spot(dx, dy, dz - 1));
        }

        List<Spot> neighbours() {
            List<Spot> neighbours = new ArrayList<>(sides());
            neighbours.add(above());
            neighbours.add(below());
            return neighbours;
        }

        int distanceSquared(Spot other) {
            int east = dx - other.dx;
            int up = dy - other.dy;
            int south = dz - other.dz;
            return east * east + up * up + south * south;
        }
    }

    /**
     * A building's design shaped into alien walls, one glyph marked beside its door, each spot laid once with the part
     * the design laid there last.
     *
     * @param design    every block the design lays, facing south
     * @param doorFront how far south of the origin the cell in front of the building lies, where its glyph is marked
     *                  nearest
     * @param style     how its walls are topped, ended and capped
     * @return every block the building lays, facing south
     */
    static List<Block> shape(List<Block> design, int doorFront, WallStyle style) {
        Map<Spot, Part> parts = shaped(design, style);
        markGlyph(parts, new Spot(0, 1, doorFront));
        return blocksOf(parts);
    }

    /**
     * A wall shaped into alien walls with no door glyph: a lot's city wall or a ruin field's stub.
     *
     * @param design every block the wall lays
     * @param style  how its walls are topped, ended and capped
     * @return every block it lays
     */
    static List<Block> capAndEdge(List<Block> design, WallStyle style) {
        return blocksOf(shaped(design, style));
    }

    private static Map<Spot, Part> shaped(List<Block> design, WallStyle style) {
        Map<Spot, Part> parts = new LinkedHashMap<>();
        design.forEach(block -> parts.put(new Spot(block.dx(), block.dy(), block.dz()), block.part()));
        Part end = endPart(style.end());
        layRoofs(parts);
        capWallTops(parts, style.top());
        fillUnderTiles(parts);
        frameDoorways(parts, end);
        endWallRuns(parts, end);
        carryEndsDown(parts);
        finishEndColumns(parts, style.capstone());
        capPillarJoints(parts, style.capstone());
        runSeamLines(parts);
        return parts;
    }

    private static List<Block> blocksOf(Map<Spot, Part> parts) {
        List<Block> shaped = new ArrayList<>(parts.size());
        parts.forEach((spot, part) -> shaped.add(new Block(spot.dx(), spot.dy(), spot.dz(), part)));
        return shaped;
    }

    private static Part endPart(WallStyle.End end) {
        return switch (end) {
            case PILLAR -> Part.END_PILLAR;
            case OWN_FACING -> Part.FACING_END;
            case STACKING_FACING -> Part.STACKING_END;
        };
    }

    private static AlienBlock alienAt(Map<Spot, Part> parts, Spot spot) {
        Part part = parts.get(spot);
        return part == null ? AlienBlock.NONE : part.alienBlock();
    }

    private static boolean isWall(Map<Spot, Part> parts, Spot spot) {
        return parts.get(spot) == Part.WALL;
    }

    private static boolean isInWall(Map<Spot, Part> parts, Spot spot) {
        Part part = parts.get(spot);
        return part == Part.WALL || part == Part.SEAM || part == Part.GLYPH;
    }

    private static boolean isGlyphOrTile(Map<Spot, Part> parts, Spot spot) {
        AlienBlock block = alienAt(parts, spot);
        return block == AlienBlock.GLYPH || block == AlienBlock.TILE;
    }

    private static boolean isOpen(Map<Spot, Part> parts, Spot spot) {
        Part part = parts.get(spot);
        return part == null || part == Part.AIR;
    }

    /**
     * Lays every floor raised over the ground and open to the sky as a roof's tile, which takes a cap's material.
     *
     * @param parts the design's parts, shaped in place
     */
    private static void layRoofs(Map<Spot, Part> parts) {
        List<Spot> roofs = parts.keySet().stream().filter(spot -> parts.get(spot) == Part.FLOOR && spot.dy() > 0)
                .filter(spot -> !parts.containsKey(spot.above())).toList();
        roofs.forEach(spot -> parts.put(spot, Part.TRIM));
    }

    /**
     * Whether a block over a wall already finishes it: more wall, or a tile, facing, glyph or pillar.
     *
     * @param parts the design's parts
     * @param over  the spot over the wall
     * @return true where the wall needs no cap of its own
     */
    private static boolean finishesAWall(Map<Spot, Part> parts, Spot over) {
        return isWall(parts, over) || FINISHING.contains(alienAt(parts, over));
    }

    /**
     * Lays its style's cap on the top block of every wall whose column ends on anything that does not finish it.
     *
     * @param parts the design's parts, shaped in place
     * @param top   how the walls are topped
     */
    private static void capWallTops(Map<Spot, Part> parts, WallStyle.Top top) {
        Map<Spot, Part> caps = new LinkedHashMap<>();
        parts.keySet().stream().filter(spot -> isWall(parts, spot)).filter(spot -> !finishesAWall(parts, spot.above()))
                .forEach(spot -> caps.put(spot, capOf(parts, spot, top)));
        parts.putAll(caps);
    }

    private static Part capOf(Map<Spot, Part> parts, Spot spot, WallStyle.Top top) {
        return switch (top) {
            case TILE -> Part.TRIM;
            case FACING -> Part.FACING_CAP;
            case LYING_PILLAR -> isWallAlong(parts, spot, 0, 1) && !isWallAlong(parts, spot, 1, 0)
                    ? Part.PILLAR_ALONG_Z : Part.PILLAR_ALONG_X;
            case GLYPH_BAND -> bandPart(parts, spot);
        };
    }

    /**
     * Whether a wall runs on from a spot along an axis, to either side of it.
     *
     * @param parts the design's parts
     * @param spot  the spot
     * @param east  the axis's step east
     * @param south the axis's step south
     * @return true where wall stands beside the spot along the axis
     */
    private static boolean isWallAlong(Map<Spot, Part> parts, Spot spot, int east, int south) {
        return isWall(parts, spot.moved(east, 0, south)) || isWall(parts, spot.moved(-east, 0, -south));
    }

    /**
     * A glyph-band top's block: a glyph on every other block of a wall's line standing on filler or tile, so no glyph
     * touches another, and facing between them, on a lone block, and wherever the cap spreads into a roof.
     *
     * @param parts the design's parts
     * @param spot  the wall's top block
     * @return the band's part there
     */
    private static Part bandPart(Map<Spot, Part> parts, Spot spot) {
        boolean onFiller = isWall(parts, spot.below()) || alienAt(parts, spot.below()) == AlienBlock.TILE;
        boolean even = ((spot.dx() + spot.dy() + spot.dz()) & 1) == 0;
        long beside = spot.sides().stream().filter(side -> isWall(parts, side)).count();
        return onFiller && even && beside < ROOF_NEIGHBOURS ? Part.CAP_GLYPH : Part.FACING_CAP;
    }

    /**
     * Lays filler stone in place of every tile standing under a tile, a glyph or a wall, so a column of wall and tile
     * stands as filler under its one cap, and a floor under a wall becomes that wall's footing.
     *
     * @param parts the design's parts, shaped in place
     */
    private static void fillUnderTiles(Map<Spot, Part> parts) {
        List<Spot> under = parts.keySet().stream().filter(spot -> alienAt(parts, spot) == AlienBlock.TILE)
                .filter(spot -> isGlyphOrTile(parts, spot.above()) || isWall(parts, spot.above())).toList();
        under.forEach(spot -> parts.put(spot, Part.WALL));
    }

    /**
     * Frames every door opening: a wall block or pillar standing over an open cell flanked by wall along an axis is laid
     * as a pillar lying across the opening's head, and the wall flanking each cell of the opening as its style's end.
     *
     * @param parts the design's parts, shaped in place
     * @param end   the end the opening's sides stand as
     */
    private static void frameDoorways(Map<Spot, Part> parts, Part end) {
        Map<Spot, Part> framed = new LinkedHashMap<>();
        for (Spot head : List.copyOf(parts.keySet())) {
            Part over = parts.get(head);
            Spot opening = head.below();
            if ((over != Part.WALL && over != Part.PILLAR) || parts.get(opening) != Part.AIR) {
                continue;
            }
            int[] axis = flankedAxis(parts, opening);
            if (axis.length == 0) {
                continue;
            }
            framed.put(head, axis[0] == 1 ? Part.LINTEL_ALONG_X : Part.LINTEL_ALONG_Z);
            for (Spot cell = opening; parts.get(cell) == Part.AIR; cell = cell.below()) {
                for (Spot side : List.of(cell.moved(axis[0], 0, axis[1]), cell.moved(-axis[0], 0, -axis[1]))) {
                    if (isWall(parts, side)) {
                        framed.put(side, end);
                    }
                }
            }
        }
        parts.putAll(framed);
    }

    /**
     * The axis an open cell is flanked by wall along, x first, as its step east and south, or none.
     *
     * @param parts the design's parts
     * @param cell  the open cell
     * @return the axis's step east and south, or an empty array
     */
    private static int[] flankedAxis(Map<Spot, Part> parts, Spot cell) {
        for (int[] axis : new int[][] {{1, 0}, {0, 1}}) {
            if (isSolidWall(parts, cell.moved(axis[0], 0, axis[1]))
                    && isSolidWall(parts, cell.moved(-axis[0], 0, -axis[1]))) {
                return axis;
            }
        }
        return new int[0];
    }

    private static boolean isSolidWall(Map<Spot, Part> parts, Spot spot) {
        return isWall(parts, spot) || ENDS.contains(parts.get(spot));
    }

    /**
     * Stands its style's end at each end of every wall run two blocks long or more along either axis, where the run
     * ends on anything but an end: a wall's corners, its door jambs and its broken ends.
     *
     * @param parts the design's parts, shaped in place
     * @param end   the end the walls stand
     */
    private static void endWallRuns(Map<Spot, Part> parts, Part end) {
        List<Spot> ends = new ArrayList<>();
        parts.keySet().stream().filter(spot -> isWall(parts, spot)).forEach(spot -> {
            addRunEnds(parts, spot, 1, 0, ends);
            addRunEnds(parts, spot, 0, 1, ends);
        });
        ends.forEach(spot -> parts.put(spot, end));
    }

    private static void addRunEnds(Map<Spot, Part> parts, Spot spot, int east, int south, List<Spot> ends) {
        Spot first = spot;
        while (isWall(parts, first.moved(-east, 0, -south))) {
            first = first.moved(-east, 0, -south);
        }
        Spot last = spot;
        while (isWall(parts, last.moved(east, 0, south))) {
            last = last.moved(east, 0, south);
        }
        if (first.equals(last)) {
            return;
        }
        if (!ENDS.contains(parts.get(first.moved(-east, 0, -south)))) {
            ends.add(first);
        }
        if (!ENDS.contains(parts.get(last.moved(east, 0, south)))) {
            ends.add(last);
        }
    }

    /**
     * Carries every upright end down through the wall under it, so no wall's column ends on an end.
     *
     * @param parts the design's parts, shaped in place
     */
    private static void carryEndsDown(Map<Spot, Part> parts) {
        List<Spot> ends = parts.keySet().stream().filter(spot -> ENDS.contains(parts.get(spot))).toList();
        for (Spot end : ends) {
            Part part = parts.get(end);
            Spot under = end.below();
            while (isWall(parts, under)) {
                parts.put(under, part);
                under = under.below();
            }
        }
    }

    /**
     * Finishes every end column the pass stood whose top meets its wall's cap: the cap over it gives way to its style's
     * capstone, or, risen, the column carries on through the cap line and a block over it.
     *
     * @param parts    the design's parts, shaped in place
     * @param capstone how the end columns are finished
     */
    private static void finishEndColumns(Map<Spot, Part> parts, WallStyle.Capstone capstone) {
        Map<Spot, Part> finished = new HashMap<>();
        parts.keySet().stream().filter(spot -> WALL_ENDS.contains(parts.get(spot)))
                .filter(spot -> CAPS.contains(parts.get(spot.above()))).forEach(top -> {
                    Spot cap = top.above();
                    if (capstone == WallStyle.Capstone.RISEN && isOpen(parts, cap.above())) {
                        finished.put(cap, parts.get(top));
                        finished.put(cap.above(), parts.get(top));
                    } else if (capstone == WallStyle.Capstone.RISEN) {
                        finished.put(cap, Part.INLAID_CAPSTONE_FACING);
                    } else {
                        finished.put(cap, capstonePart(capstone));
                    }
                });
        parts.putAll(finished);
    }

    /**
     * Lays its style's capstone in every joint, where a pillar's end touches a pillar standing on another axis: the
     * lying pillar whose side the end touches, or, against an upright pillar's side, the lying pillar ending there, so
     * two lying runs meeting at a corner meet on a capstone and upright columns stay whole.
     * decision pillar-joints-take-a-capstone
     *
     * @param parts    the design's parts, shaped in place
     * @param capstone how the joints are finished
     */
    private static void capPillarJoints(Map<Spot, Part> parts, WallStyle.Capstone capstone) {
        Set<Spot> joints = new HashSet<>();
        parts.forEach((spot, part) -> {
            Axis axis = axisOf(part);
            if (axis == null) {
                return;
            }
            for (Spot end : axis.ends(spot)) {
                Axis met = axisOf(parts.get(end));
                if (met != null && met != axis) {
                    joints.add(met == Axis.UPRIGHT ? spot : end);
                }
            }
        });
        joints.forEach(joint -> parts.put(joint, jointCapstone(parts, joint, capstone)));
    }

    /**
     * The capstone a joint takes: its style's, laid as the facing of the same family where a tile would stack on or
     * under a glyph or tile.
     * decision alien-walls-are-capped-filler-stone
     *
     * @param parts    the design's parts
     * @param joint    the joint's spot
     * @param capstone the style's capstone
     * @return the joint's part
     */
    private static Part jointCapstone(Map<Spot, Part> parts, Spot joint, WallStyle.Capstone capstone) {
        Part part = capstonePart(capstone);
        boolean stacksOnTile = isGlyphOrTile(parts, joint.above()) || isGlyphOrTile(parts, joint.below());
        if (part.alienBlock() != AlienBlock.TILE || !stacksOnTile) {
            return part;
        }
        return part == Part.FLOOR_CAPSTONE_TILE ? Part.FLOOR_CAPSTONE_FACING : Part.INLAID_CAPSTONE_FACING;
    }

    /** The axis a pillar stands on, each of its two ends a step along it. */
    private enum Axis {
        UPRIGHT(0, 1, 0),
        ALONG_X(1, 0, 0),
        ALONG_Z(0, 0, 1);

        private final int east;
        private final int up;
        private final int south;

        Axis(int east, int up, int south) {
            this.east = east;
            this.up = up;
            this.south = south;
        }

        List<Spot> ends(Spot spot) {
            return List.of(spot.moved(east, up, south), spot.moved(-east, -up, -south));
        }
    }

    private static Axis axisOf(Part part) {
        if (part == null) {
            return null;
        }
        return switch (part) {
            case PILLAR, END_PILLAR -> Axis.UPRIGHT;
            case PILLAR_ALONG_X, LINTEL_ALONG_X -> Axis.ALONG_X;
            case PILLAR_ALONG_Z, LINTEL_ALONG_Z -> Axis.ALONG_Z;
            default -> null;
        };
    }

    /**
     * The part a style's capstone lays: a risen style, whose end columns carry on through the cap line, lays an Inlaid
     * facing where a capstone must stand.
     *
     * @param capstone the style's capstone
     * @return the part
     */
    private static Part capstonePart(WallStyle.Capstone capstone) {
        return switch (capstone) {
            case FLOOR_TILE -> Part.FLOOR_CAPSTONE_TILE;
            case FLOOR_FACING -> Part.FLOOR_CAPSTONE_FACING;
            case INLAID_TILE -> Part.INLAID_CAPSTONE_TILE;
            default -> Part.INLAID_CAPSTONE_FACING;
        };
    }

    /**
     * Runs one seam line through the walls on one course: the course under the top of more of the structure's walls
     * three or more high than any other, lowest first, seams every such wall that reaches it, and a wall that does not
     * seams under its own top.
     *
     * @param parts the design's parts, shaped in place
     */
    private static void runSeamLines(Map<Spot, Part> parts) {
        List<Spot> tops = new ArrayList<>();
        Map<Spot, Integer> bottoms = new HashMap<>();
        parts.keySet().stream().filter(spot -> isWall(parts, spot)).filter(spot -> !isWall(parts, spot.above()))
                .forEach(top -> {
                    Spot bottom = top;
                    while (isWall(parts, bottom.below())) {
                        bottom = bottom.below();
                    }
                    if (top.dy() - bottom.dy() + 1 >= SEAMED_HEIGHT) {
                        tops.add(top);
                        bottoms.put(top, bottom.dy());
                    }
                });
        Map<Integer, Integer> under = new HashMap<>();
        tops.forEach(top -> under.merge(top.dy() - 1, 1, Integer::sum));
        int course = under.entrySet().stream().max(Comparator.comparingInt(Map.Entry<Integer, Integer>::getValue)
                .thenComparing(Map.Entry::getKey, Comparator.reverseOrder())).map(Map.Entry::getKey).orElse(0);
        for (Spot top : tops) {
            boolean reaches = bottoms.get(top) <= course && course <= top.dy();
            parts.put(reaches ? new Spot(top.dx(), course, top.dz()) : top.below(), Part.SEAM);
        }
    }

    /**
     * Marks one glyph in the wall block nearest the building's front that stands open to the air on a side, with wall
     * over and under it and no glyph beside it, so the glyph is seen, sits in its wall, and stacks on and touches no
     * glyph or tile; a building with no such wall marks none.
     *
     * @param parts  the design's parts, shaped in place
     * @param target the spot the glyph is marked nearest, over the cell in front of the building
     */
    private static void markGlyph(Map<Spot, Part> parts, Spot target) {
        parts.keySet().stream().filter(spot -> isWall(parts, spot))
                .filter(spot -> isInWall(parts, spot.above()) && isInWall(parts, spot.below()))
                .filter(spot -> spot.sides().stream().anyMatch(side -> isOpen(parts, side)))
                .filter(spot -> spot.neighbours().stream().noneMatch(next -> alienAt(parts, next) == AlienBlock.GLYPH))
                .min(Comparator.comparingInt(spot -> spot.distanceSquared(target)))
                .ifPresent(spot -> parts.put(spot, Part.GLYPH));
    }
}
