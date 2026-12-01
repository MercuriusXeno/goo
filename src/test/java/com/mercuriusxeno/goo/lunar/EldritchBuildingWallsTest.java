package com.mercuriusxeno.goo.lunar;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mercuriusxeno.goo.lunar.AlienWallChecks.Role;
import com.mercuriusxeno.goo.lunar.AlienWallChecks.Spot;
import com.mercuriusxeno.goo.lunar.EldritchBuildings.AlienBlock;
import com.mercuriusxeno.goo.lunar.EldritchBuildings.Block;
import com.mercuriusxeno.goo.lunar.EldritchBuildings.Part;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.LongStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Every eldritch building varietal's design and every gateway, laid for a spread of seeds and spans, builds its walls
 * of filler stone topped by its top style's cap, ended on its end style and run through by one seam line where three
 * or more high, stacks no glyph or tile on another, sets no glyph beside another, and lays glyphs only as its one door
 * mark or in a glyph-band top. A design is read as the building lays it, a later block at a spot standing over an
 * earlier one; a door glyph is a mark set in its wall, so a wall's column and run reach through it.
 * decision alien-walls-are-capped-filler-stone
 */
class EldritchBuildingWallsTest {

    /** The seeds every varietal is laid with, spread so each seed bit and each mixed roll a design reads varies. */
    private static final long[] SEEDS = LongStream.range(0, 48).map(index -> index * 0x9E3779B97F4A7C15L + index)
            .toArray();
    /** The hut counts a row is laid with: three to five. */
    private static final int[] ROW_SPANS = {3, 4, 5};
    /** The spans a cathedral is laid with, as far east as a grand building's lots let it reach. */
    private static final int[] CATHEDRAL_SPANS = {19, 24, 30};
    private static final String GATEWAY = "gateway ";

    /** One laid design: what it is, and the part standing at each spot. */
    private record Laid(String name, Map<Spot, Part> parts) {
        Map<Spot, Role> roles() {
            Map<Spot, Role> roles = new HashMap<>();
            parts.forEach((spot, part) -> roles.put(spot, roleOf(part)));
            return roles;
        }
    }

    /**
     * The role a building's part plays in its walls.
     *
     * @param part the part
     * @return its role
     */
    static Role roleOf(Part part) {
        if (part.alienBlock() == AlienBlock.TILE) {
            return Role.TILE;
        }
        return switch (part) {
            case WALL -> Role.FILLER;
            case SEAM -> Role.SEAM;
            case GLYPH -> Role.DOOR_GLYPH;
            case FACING_CAP -> Role.CAP_FACING;
            case CAP_GLYPH -> Role.CAP_GLYPH;
            case PILLAR_ALONG_X, PILLAR_ALONG_Z -> Role.CAP_PILLAR;
            case PILLAR, FACING_END, STACKING_END -> Role.END;
            default -> Role.OTHER;
        };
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
        List<Laid> laid = new ArrayList<>();
        if (building.startsWith(GATEWAY)) {
            EldritchGateways.Kind kind = EldritchGateways.Kind.valueOf(building.substring(GATEWAY.length()));
            for (long seed : SEEDS) {
                laid.add(laid(building + " seed " + seed, EldritchGateways.design(kind, seed)));
            }
            return laid;
        }
        BuildingVarietal varietal = BuildingVarietal.valueOf(building);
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
        void stackNoGlyphOrTileOnAnotherAndSetNoGlyphBesideAnother(String building) {
            for (Laid laid : laidDesigns(building)) {
                AlienWallChecks.assertNoGlyphOrTileStackedOrGlyphsTouching(laid.name(), laid.roles());
            }
        }

        @ParameterizedTest
        @MethodSource("com.mercuriusxeno.goo.lunar.EldritchBuildingWallsTest#buildings")
        void layGlyphsOnlyAsTheDoorMarkOrInABandTop(String building) {
            for (Laid laid : laidDesigns(building)) {
                Map<Spot, Role> roles = laid.roles();
                long doorMarks = roles.values().stream().filter(role -> role == Role.DOOR_GLYPH).count();
                assertTrue(doorMarks <= 1, laid.name() + " marks " + doorMarks + " door glyphs");
                roles.forEach((spot, role) -> {
                    if (role == Role.CAP_GLYPH) {
                        Role under = AlienWallChecks.at(roles, spot.moved(0, -1, 0));
                        boolean onTop = (under.inWall() || under.ends())
                                && !AlienWallChecks.at(roles, spot.moved(0, 1, 0)).inWall();
                        assertTrue(onTop, laid.name() + " at " + spot + " lays a band glyph off a wall's top course");
                    }
                });
            }
        }
    }

    @Nested
    class FillerWalls {

        @ParameterizedTest
        @MethodSource("com.mercuriusxeno.goo.lunar.EldritchBuildingWallsTest#buildings")
        void capEndAndSeamEveryFillerWall(String building) {
            for (Laid laid : laidDesigns(building)) {
                AlienWallChecks.assertCappedFillerWalls(laid.name(), laid.roles());
            }
        }
    }
}
