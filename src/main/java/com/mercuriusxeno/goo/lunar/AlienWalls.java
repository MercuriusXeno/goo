package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.lunar.EldritchBuildings.AlienBlock;
import com.mercuriusxeno.goo.lunar.EldritchBuildings.Block;
import com.mercuriusxeno.goo.lunar.EldritchBuildings.Part;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Shapes a building's design into alien walls: every wall of filler stone topped by a tile cap, every wall run ending
 * on a pillar at each vertical edge, so corners and door jambs stand pillar, no tile stacked on another, and one glyph
 * marked in a wall beside the door. Every family's design passes through it, so each building's walls follow one rule
 * set however its design draws them.
 * decision alien-walls-are-capped-filler-stone
 */
final class AlienWalls {

    private AlienWalls() {
    }

    /** A spot in a design, at offsets from the building's origin. */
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

        int distanceSquared(Spot other) {
            int east = dx - other.dx;
            int up = dy - other.dy;
            int south = dz - other.dz;
            return east * east + up * up + south * south;
        }
    }

    /**
     * A design shaped into alien walls, each spot laid once with the part the design laid there last.
     *
     * @param design    every block the design lays, facing south
     * @param doorFront how far south of the origin the cell in front of the building lies, where its glyph is marked
     *                  nearest
     * @return every block the building lays, facing south
     */
    static List<Block> shape(List<Block> design, int doorFront) {
        Map<Spot, Part> parts = new LinkedHashMap<>();
        design.forEach(block -> parts.put(new Spot(block.dx(), block.dy(), block.dz()), block.part()));
        capWallTops(parts);
        fillUnderTops(parts);
        edgeWallRuns(parts);
        carryPillarsDown(parts);
        markGlyph(parts, new Spot(0, 1, doorFront));
        List<Block> shaped = new ArrayList<>(parts.size());
        parts.forEach((spot, part) -> shaped.add(new Block(spot.dx(), spot.dy(), spot.dz(), part)));
        return shaped;
    }

    private static AlienBlock alienAt(Map<Spot, Part> parts, Spot spot) {
        Part part = parts.get(spot);
        return part == null ? AlienBlock.NONE : part.alienBlock();
    }

    private static boolean isTile(Map<Spot, Part> parts, Spot spot) {
        return alienAt(parts, spot) == AlienBlock.TILE;
    }

    private static boolean isWall(Map<Spot, Part> parts, Spot spot) {
        return parts.get(spot) == Part.WALL;
    }

    /**
     * Lays a tile cap on the top block of every wall whose column ends on anything but more wall, a tile or a pillar.
     *
     * @param parts the design's parts, shaped in place
     */
    private static void capWallTops(Map<Spot, Part> parts) {
        List<Spot> tops = parts.keySet().stream().filter(spot -> isWall(parts, spot)).filter(spot -> {
            Spot over = spot.above();
            return !isWall(parts, over) && !isTile(parts, over) && alienAt(parts, over) != AlienBlock.PILLAR;
        }).toList();
        tops.forEach(spot -> parts.put(spot, Part.TRIM));
    }

    /**
     * Lays filler stone under every tile and wall in place of a tile, so a column of wall and tile stands as filler
     * under its one tile cap, and a floor under a wall becomes that wall's footing.
     *
     * @param parts the design's parts, shaped in place
     */
    private static void fillUnderTops(Map<Spot, Part> parts) {
        List<Spot> under = parts.keySet().stream().filter(spot -> isTile(parts, spot)).filter(spot -> {
            Spot over = spot.above();
            return isTile(parts, over) || isWall(parts, over);
        }).toList();
        under.forEach(spot -> parts.put(spot, Part.WALL));
    }

    /**
     * Stands a pillar at each end of every wall run two blocks long or more along either axis, where the run ends on
     * anything but a pillar: a wall's corners, its door jambs and its broken ends.
     *
     * @param parts the design's parts, shaped in place
     */
    private static void edgeWallRuns(Map<Spot, Part> parts) {
        List<Spot> ends = new ArrayList<>();
        parts.keySet().stream().filter(spot -> isWall(parts, spot)).forEach(spot -> {
            addRunEnds(parts, spot, 1, 0, ends);
            addRunEnds(parts, spot, 0, 1, ends);
        });
        ends.forEach(spot -> parts.put(spot, Part.PILLAR));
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
        if (alienAt(parts, first.moved(-east, 0, -south)) != AlienBlock.PILLAR) {
            ends.add(first);
        }
        if (alienAt(parts, last.moved(east, 0, south)) != AlienBlock.PILLAR) {
            ends.add(last);
        }
    }

    /**
     * Carries every pillar down through the wall under it, so no wall's column ends on a pillar.
     *
     * @param parts the design's parts, shaped in place
     */
    private static void carryPillarsDown(Map<Spot, Part> parts) {
        List<Spot> pillars = parts.keySet().stream().filter(spot -> alienAt(parts, spot) == AlienBlock.PILLAR)
                .toList();
        for (Spot pillar : pillars) {
            Spot under = pillar.below();
            while (isWall(parts, under)) {
                parts.put(under, Part.PILLAR);
                under = under.below();
            }
        }
    }

    /**
     * Marks one glyph in the wall block nearest the building's front that stands open to the air on a side, with wall
     * over and under it, so the glyph is seen, sits in its wall, and stacks on no glyph or tile; a building with no
     * such wall marks none.
     *
     * @param parts  the design's parts, shaped in place
     * @param target the spot the glyph is marked nearest, over the cell in front of the building
     */
    private static void markGlyph(Map<Spot, Part> parts, Spot target) {
        parts.keySet().stream().filter(spot -> isWall(parts, spot))
                .filter(spot -> isWall(parts, spot.above()) && isWall(parts, spot.below()))
                .filter(spot -> isOpenBeside(parts, spot))
                .min(Comparator.comparingInt(spot -> spot.distanceSquared(target)))
                .ifPresent(spot -> parts.put(spot, Part.GLYPH));
    }

    private static boolean isOpenBeside(Map<Spot, Part> parts, Spot spot) {
        return spot.sides().stream().anyMatch(side -> isOpen(parts, side));
    }

    private static boolean isOpen(Map<Spot, Part> parts, Spot spot) {
        Part part = parts.get(spot);
        return part == null || part == Part.AIR;
    }
}
