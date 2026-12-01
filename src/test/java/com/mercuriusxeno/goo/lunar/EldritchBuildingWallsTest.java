package com.mercuriusxeno.goo.lunar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mercuriusxeno.goo.lunar.EldritchBuildings.AlienBlock;
import com.mercuriusxeno.goo.lunar.EldritchBuildings.Block;
import com.mercuriusxeno.goo.lunar.EldritchBuildings.Part;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.LongStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Every eldritch building varietal's design and every gateway, laid for a spread of seeds and spans, builds its walls
 * of filler stone topped by a tile cap and edged by pillars, lays at most one glyph, and stacks no glyph or tile on
 * another. A design is read as the building lays it, a later block at a spot standing over an earlier one; a glyph is a
 * mark set in its wall, so a wall's column and run reach through it.
 * decision alien-walls-are-capped-filler-stone
 */
class EldritchBuildingWallsTest {

    /** The seeds every varietal is laid with, spread so each seed bit and each mixed roll a design reads varies. */
    private static final long[] SEEDS = LongStream.range(0, 32).map(index -> index * 0x9E3779B97F4A7C15L + index)
            .toArray();
    /** The hut counts a row is laid with: three to five. */
    private static final int[] ROW_SPANS = {3, 4, 5};
    /** The spans a cathedral is laid with, as far east as a grand building's lots let it reach. */
    private static final int[] CATHEDRAL_SPANS = {19, 24, 30};
    private static final String GATEWAY = "gateway ";
    private static final Set<AlienBlock> GLYPH_OR_TILE = EnumSet.of(AlienBlock.GLYPH, AlienBlock.TILE);
    private static final Set<AlienBlock> IN_A_WALL = EnumSet.of(AlienBlock.STONE, AlienBlock.GLYPH);

    private record Spot(int dx, int dy, int dz) {
        Spot moved(int east, int up, int south) {
            return new Spot(dx + east, dy + up, dz + south);
        }
    }

    /** One laid design: what it is, and the part standing at each spot. */
    private record Laid(String name, Map<Spot, Part> parts) {
        AlienBlock at(Spot spot) {
            Part part = parts.get(spot);
            return part == null ? AlienBlock.NONE : part.alienBlock();
        }

        String named(Spot spot) {
            return name + " at " + spot;
        }
    }

    /**
     * Every building the city lays: each varietal, and each gateway.
     *
     * @return the buildings' names
     */
    static Stream<String> buildings() {
        return Stream.concat(Arrays.stream(BuildingVarietal.values()).map(BuildingVarietal::name),
                Arrays.stream(EldritchGateways.Kind.values()).map(kind -> GATEWAY + kind.name()));
    }

    private static List<Laid> laidDesigns(String building) {
        if (building.startsWith(GATEWAY)) {
            EldritchGateways.Kind kind = EldritchGateways.Kind.valueOf(building.substring(GATEWAY.length()));
            return List.of(laid(building, EldritchGateways.design(kind)));
        }
        BuildingVarietal varietal = BuildingVarietal.valueOf(building);
        List<Laid> laid = new ArrayList<>();
        for (long seed : SEEDS) {
            for (int span : spans(varietal)) {
                laid.add(laid(building + " seed " + seed + " span " + span, EldritchBuildings.design(varietal, seed,
                        span)));
            }
        }
        return laid;
    }

    private static Laid laid(String name, List<Block> blocks) {
        Map<Spot, Part> parts = new HashMap<>();
        for (Block block : blocks) {
            parts.put(new Spot(block.dx(), block.dy(), block.dz()), block.part());
        }
        return new Laid(name, parts);
    }

    private static int[] spans(BuildingVarietal varietal) {
        if (varietal == BuildingVarietal.ROW) {
            return ROW_SPANS;
        }
        return varietal.family() == BuildingVarietal.Family.CATHEDRAL ? CATHEDRAL_SPANS : new int[] {1};
    }

    @Nested
    class GlyphsAndTiles {

        @ParameterizedTest
        @MethodSource("com.mercuriusxeno.goo.lunar.EldritchBuildingWallsTest#buildings")
        void layAtMostOneGlyph(String building) {
            for (Laid laid : laidDesigns(building)) {
                long glyphs = laid.parts().values().stream().filter(part -> part.alienBlock() == AlienBlock.GLYPH)
                        .count();
                assertTrue(glyphs <= 1, laid.name() + " lays " + glyphs + " glyphs");
            }
        }

        @ParameterizedTest
        @MethodSource("com.mercuriusxeno.goo.lunar.EldritchBuildingWallsTest#buildings")
        void stackNoGlyphOrTileOnAnother(String building) {
            for (Laid laid : laidDesigns(building)) {
                for (Spot spot : laid.parts().keySet()) {
                    boolean stacked = GLYPH_OR_TILE.contains(laid.at(spot))
                            && GLYPH_OR_TILE.contains(laid.at(spot.moved(0, 1, 0)));
                    assertTrue(!stacked, laid.named(spot) + " lays " + laid.at(spot) + " under "
                            + laid.at(spot.moved(0, 1, 0)));
                }
            }
        }
    }

    @Nested
    class FillerWalls {

        @ParameterizedTest
        @MethodSource("com.mercuriusxeno.goo.lunar.EldritchBuildingWallsTest#buildings")
        void topEveryWallColumnWithATileCap(String building) {
            for (Laid laid : laidDesigns(building)) {
                laid.parts().forEach((spot, part) -> {
                    if (part == Part.WALL) {
                        Spot over = spot.moved(0, 1, 0);
                        while (IN_A_WALL.contains(laid.at(over))) {
                            over = over.moved(0, 1, 0);
                        }
                        assertEquals(AlienBlock.TILE, laid.at(over), laid.named(spot) + " is a wall whose column ends at "
                                + over);
                    }
                });
            }
        }

        @ParameterizedTest
        @MethodSource("com.mercuriusxeno.goo.lunar.EldritchBuildingWallsTest#buildings")
        void endEveryWallRunOnAPillar(String building) {
            for (Laid laid : laidDesigns(building)) {
                laid.parts().forEach((spot, part) -> {
                    if (part == Part.WALL) {
                        assertRunEndsOnPillars(laid, spot, 1, 0);
                        assertRunEndsOnPillars(laid, spot, 0, 1);
                    }
                });
            }
        }

        /**
         * Asserts the run of wall a wall block stands in along one axis, where it runs two blocks or more, ends on a
         * pillar past each end; a run one block long along an axis is the wall's thickness, not its length.
         */
        private static void assertRunEndsOnPillars(Laid laid, Spot spot, int east, int south) {
            Spot first = spot;
            while (IN_A_WALL.contains(laid.at(first.moved(-east, 0, -south)))) {
                first = first.moved(-east, 0, -south);
            }
            Spot last = spot;
            while (IN_A_WALL.contains(laid.at(last.moved(east, 0, south)))) {
                last = last.moved(east, 0, south);
            }
            if (first.equals(last)) {
                return;
            }
            Spot before = first.moved(-east, 0, -south);
            Spot after = last.moved(east, 0, south);
            assertEquals(AlienBlock.PILLAR, laid.at(before), laid.named(spot) + " is a wall whose run ends at " + before);
            assertEquals(AlienBlock.PILLAR, laid.at(after), laid.named(spot) + " is a wall whose run ends at " + after);
        }
    }
}
