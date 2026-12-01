package com.mercuriusxeno.goo.lunar;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mercuriusxeno.goo.block.alienstructure.AlienLooks;
import com.mercuriusxeno.goo.block.alienstructure.AlienMaterial;
import com.mercuriusxeno.goo.block.alienstructure.PillarStyle;
import com.mercuriusxeno.goo.lunar.AlienWallChecks.Laid;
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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Every eldritch building varietal's design and every gateway, laid for a spread of seeds and spans and read as its
 * look cuts each block, builds its walls of filler stone topped by its top style's cap, ended on its end style, each
 * end column finished by a capstone unlike the cap beside it, every door opening framed by ends and a lintel, and run
 * through by one seam line on one course where three or more high; stacks no glyph or tile on another; sets no glyph
 * beside another; lays glyphs only as its one door mark or in a glyph-band top off its roofs; and cuts no cap, roof,
 * trim or capstone from Runic or Seam. A design is read as the building lays it, a later block at a spot standing over
 * an earlier one; a door glyph is a mark set in its wall, so a wall's column and run reach through it.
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

    /** One laid design: what it is, and how each spot stands. */
    private record Design(String name, Map<Spot, Laid> laid, boolean risen) {
    }

    /**
     * The role a building's part plays in its walls.
     *
     * @param part the part
     * @return its role
     */
    static Role roleOf(Part part) {
        return switch (part) {
            case WALL -> Role.FILLER;
            case SEAM -> Role.SEAM;
            case GLYPH -> Role.DOOR_GLYPH;
            case TRIM -> Role.TILE;
            case FLOOR -> Role.FLOOR;
            case FACING_CAP -> Role.CAP_FACING;
            case CAP_GLYPH -> Role.CAP_GLYPH;
            case PILLAR_ALONG_X -> Role.LYING_X;
            case PILLAR_ALONG_Z -> Role.LYING_Z;
            case LINTEL_ALONG_X, LINTEL_ALONG_Z -> Role.LINTEL;
            case END_PILLAR, FACING_END, STACKING_END -> Role.END;
            case PILLAR -> Role.POST;
            case FLOOR_CAPSTONE_TILE, INLAID_CAPSTONE_TILE -> Role.CAPSTONE_TILE;
            case FLOOR_CAPSTONE_FACING, INLAID_CAPSTONE_FACING -> Role.CAPSTONE_FACING;
            case AIR -> Role.AIR;
            default -> part.alienBlock() == AlienBlock.TILE ? Role.TILE : Role.OTHER;
        };
    }

    /**
     * A look's materials alone, drawn from a seed as a building draws them, its tech and carving left out.
     *
     * @param seed the seed
     * @return the look
     */
    static BuildingLook materialsOf(long seed) {
        return new BuildingLook(BuildingLook.wallsOf(seed), BuildingLook.floorsOf(seed), BuildingLook.pillarsOf(seed),
                null, null, null);
    }

    /**
     * How a part stands in a look: its role, its block, and the material it is cut from.
     *
     * @param part the part
     * @param look the look
     * @return the laid block
     */
    static Laid laidAs(Part part, BuildingLook look) {
        AlienMaterial material = look.materialOf(part);
        if (part.alienBlock() == AlienBlock.FACING && !AlienLooks.isFacingMaterial(material)) {
            material = AlienMaterial.FRAMED_PANELS;
        }
        return new Laid(roleOf(part), part.alienBlock().name(), material);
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

    private static List<Design> laidDesigns(String building) {
        List<Design> laid = new ArrayList<>();
        if (building.startsWith(GATEWAY)) {
            EldritchGateways.Kind kind = EldritchGateways.Kind.valueOf(building.substring(GATEWAY.length()));
            for (long seed : SEEDS) {
                laid.add(design(building + " seed " + seed, EldritchGateways.design(kind, seed), seed));
            }
            return laid;
        }
        BuildingVarietal varietal = BuildingVarietal.valueOf(building);
        for (long seed : SEEDS) {
            for (int span : spans(varietal)) {
                laid.add(design(building + " seed " + seed + " span " + span, EldritchBuildings.design(varietal, seed,
                        span), seed));
            }
        }
        return laid;
    }

    private static Design design(String name, List<Block> blocks, long seed) {
        BuildingLook look = materialsOf(seed);
        Map<Spot, Laid> laid = new HashMap<>();
        for (Block block : blocks) {
            laid.put(new Spot(block.dx(), block.dy(), block.dz()), laidAs(block.part(), look));
        }
        return new Design(name, laid, WallStyle.of(seed).capstone() == WallStyle.Capstone.RISEN);
    }

    private static final java.util.Set<Part> LYING = java.util.EnumSet.of(Part.PILLAR_ALONG_X, Part.PILLAR_ALONG_Z,
            Part.LINTEL_ALONG_X, Part.LINTEL_ALONG_Z);

    private static List<Block> blocksOf(String building, long seed) {
        if (building.startsWith(GATEWAY)) {
            return EldritchGateways.design(EldritchGateways.Kind.valueOf(building.substring(GATEWAY.length())), seed);
        }
        BuildingVarietal varietal = BuildingVarietal.valueOf(building);
        List<Block> blocks = new ArrayList<>();
        for (int span : spans(varietal)) {
            blocks.addAll(EldritchBuildings.design(varietal, seed, span));
        }
        return blocks;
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
            for (Design design : laidDesigns(building)) {
                AlienWallChecks.assertNoGlyphOrTileStackedOrGlyphsTouching(design.name(), design.laid());
            }
        }

        @ParameterizedTest
        @MethodSource("com.mercuriusxeno.goo.lunar.EldritchBuildingWallsTest#buildings")
        void layGlyphsOnlyAsTheDoorMarkOrInABandTop(String building) {
            for (Design design : laidDesigns(building)) {
                Map<Spot, Laid> laid = design.laid();
                long doorMarks = laid.values().stream().filter(block -> block.role() == Role.DOOR_GLYPH).count();
                assertTrue(doorMarks <= 1, design.name() + " marks " + doorMarks + " door glyphs");
                laid.forEach((spot, block) -> {
                    if (block.role() == Role.CAP_GLYPH) {
                        Role under = AlienWallChecks.at(laid, spot.moved(0, -1, 0));
                        boolean onTop = (under.inWall() || under.ends())
                                && !AlienWallChecks.at(laid, spot.moved(0, 1, 0)).inWall();
                        assertTrue(onTop, design.name() + " at " + spot + " lays a band glyph off a wall's top course");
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
            for (Design design : laidDesigns(building)) {
                AlienWallChecks.assertCappedFillerWalls(design.name(), design.laid());
            }
        }
    }

    @Nested
    class Roofs {

        @ParameterizedTest
        @MethodSource("com.mercuriusxeno.goo.lunar.EldritchBuildingWallsTest#buildings")
        void cutNoCapRoofOrTrimFromRunicOrSeam(String building) {
            for (Design design : laidDesigns(building)) {
                AlienWallChecks.assertCapsAvoidRunicAndSeam(design.name(), design.laid());
            }
        }
    }

    @Nested
    class Doorways {

        @ParameterizedTest
        @MethodSource("com.mercuriusxeno.goo.lunar.EldritchBuildingWallsTest#buildings")
        void frameEveryDoorOpeningWithEndsAndALintel(String building) {
            for (Design design : laidDesigns(building)) {
                AlienWallChecks.assertDoorwaysFramed(design.name(), design.laid());
            }
        }
    }

    @Nested
    class SeamCourse {

        @ParameterizedTest
        @MethodSource("com.mercuriusxeno.goo.lunar.EldritchBuildingWallsTest#buildings")
        void runTheSeamOnOneCourse(String building) {
            for (Design design : laidDesigns(building)) {
                AlienWallChecks.assertSeamOnOneCourse(design.name(), design.laid());
            }
        }

        @Test
        void drawNoLookFamilyFromSeam() {
            for (long seed : SEEDS) {
                for (AlienMaterial family : List.of(BuildingLook.wallsOf(seed), BuildingLook.floorsOf(seed),
                        BuildingLook.pillarsOf(seed))) {
                    assertNotEquals(AlienMaterial.XENO_SEAM, family, "seed " + seed + " draws a Seam family");
                }
            }
        }
    }

    @Nested
    class LyingPillars {

        @ParameterizedTest
        @MethodSource("com.mercuriusxeno.goo.lunar.EldritchBuildingWallsTest#buildings")
        void carveNoLyingPillarRuned(String building) {
            for (long seed : SEEDS) {
                BuildingLook look = new BuildingLook(BuildingLook.wallsOf(seed), BuildingLook.floorsOf(seed),
                        BuildingLook.pillarsOf(seed), BuildingLook.styleOf(seed), null, null);
                for (Block block : blocksOf(building, seed)) {
                    if (LYING.contains(block.part())) {
                        assertNotEquals(PillarStyle.RUNED, look.styleOf(block.part()), building + " seed " + seed
                                + " carves its lying pillar at " + block + " Runed");
                    }
                }
            }
        }
    }

    @Nested
    class Capstones {

        @ParameterizedTest
        @MethodSource("com.mercuriusxeno.goo.lunar.EldritchBuildingWallsTest#buildings")
        void finishEveryEndColumnWithACapstoneUnlikeItsCap(String building) {
            for (Design design : laidDesigns(building)) {
                AlienWallChecks.assertEndColumnsFinished(design.name(), design.laid(), design.risen());
            }
        }
    }
}
