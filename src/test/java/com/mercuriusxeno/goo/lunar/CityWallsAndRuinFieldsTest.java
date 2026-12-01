package com.mercuriusxeno.goo.lunar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import com.mercuriusxeno.goo.block.alienstructure.AlienLooks;
import com.mercuriusxeno.goo.block.alienstructure.AlienMaterial;
import com.mercuriusxeno.goo.lunar.AlienWallChecks.Laid;
import com.mercuriusxeno.goo.lunar.AlienWallChecks.Role;
import com.mercuriusxeno.goo.lunar.AlienWallChecks.Spot;
import com.mercuriusxeno.goo.lunar.EldritchBuildings.Block;
import com.mercuriusxeno.goo.lunar.EldritchCityPlan.Area;
import com.mercuriusxeno.goo.lunar.EldritchCityPlan.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.LongStream;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * The alien walls the eldritch city lays outside its buildings, a lot's city wall across a spread of seeds and every
 * height its stretches stand, and every ruin field shape laid both ways across seeds and every field family, build their
 * walls of filler stone topped by a cap, ended on pillars or facing, each end column finished by a capstone unlike the
 * cap beside it, run through by one seam line on one course where three or more high; stack no glyph or tile on
 * another; cut no cap, roof or capstone from Runic or Seam; and draw no family from Seam.
 * decision alien-walls-are-capped-filler-stone
 * decision eldritch-walls-and-roads-link-the-buildings-into-one-city
 * decision eldritch-ruin-fields-hold-rubble-foundations-debris-and-scorch
 */
class CityWallsAndRuinFieldsTest {

    private static final long[] SEEDS = LongStream.range(0, 64).map(index -> index * 0x9E3779B97F4A7C15L + index)
            .toArray();
    /** A lot two runs wide, a door path from its building's front crossing its south wall line to the road. */
    private static final Area AREA = new Area(-3, 5, 18, 23);
    private static final List<Path> PATHS = List.of(new Path(7, 14, 7, 23));

    @Nested
    class CityWall {

        private Map<Spot, Laid> laid(long seed) {
            BuildingLook look = new BuildingLook(CityWalls.wallFamily(seed), BuildingLook.floorsOf(seed),
                    BuildingLook.pillarsOf(seed), null, null, null);
            Map<Spot, Laid> laid = new HashMap<>();
            for (Block block : CityWalls.wall(seed, AREA, PATHS)) {
                laid.put(new Spot(block.dx(), block.dy(), block.dz()), EldritchBuildingWallsTest.laidAs(block.part(),
                        look));
            }
            return laid;
        }

        @Test
        void capEndSeamAndFinishEveryStretchAcrossSeeds() {
            for (long seed : SEEDS) {
                Map<Spot, Laid> laid = laid(seed);
                String name = "city wall seed " + seed;
                AlienWallChecks.assertCappedFillerWalls(name, laid);
                AlienWallChecks.assertNoGlyphOrTileStackedOrGlyphsTouching(name, laid);
                AlienWallChecks.assertCapsAvoidRunicAndSeam(name, laid);
                AlienWallChecks.assertSeamOnOneCourse(name, laid);
                AlienWallChecks.assertEndColumnsFinished(name, laid, isRisen(seed));
                assertNotEquals(AlienMaterial.XENO_SEAM, CityWalls.wallFamily(seed), name + " draws a Seam family");
            }
        }

        @Test
        void paveNoCityRoadInSeam() {
            for (long seed = 0; seed < 512; seed++) {
                assertNotEquals(AlienMaterial.XENO_SEAM, CityWalls.roadFamily(seed), "world seed " + seed
                        + " paves its city's roads in Seam");
            }
        }

        @Test
        void standEveryHeightTheStretchesDraw() {
            Set<Integer> heights = new TreeSet<>();
            for (long seed : SEEDS) {
                for (int x = AREA.minX(); x <= AREA.maxX(); x++) {
                    for (int z = AREA.minZ(); z <= AREA.maxZ(); z++) {
                        if (AREA.onWallLine(x, z)) {
                            heights.add(CityWalls.wallHeight(seed, x, z));
                        }
                    }
                }
            }
            assertEquals(Set.of(0, 1, 2), heights, "the seeds laid should draw every wall height");
        }
    }

    @Nested
    class RuinFieldShapes {

        @ParameterizedTest
        @EnumSource(RuinFields.Varietal.class)
        void capEndSeamAndFinishEveryStubAndStackNoGlyphOrTile(RuinFields.Varietal varietal) {
            for (long seed : SEEDS) {
                for (boolean alongZ : new boolean[] {false, true}) {
                    List<RuinFields.Laid> blocks = RuinFields.laid(varietal, alongZ, seed);
                    for (AlienMaterial field : RuinFields.FIELD_MATERIALS) {
                        Map<Spot, Laid> laid = new HashMap<>();
                        for (RuinFields.Laid block : blocks) {
                            laid.put(new Spot(block.dx(), block.dy(), block.dz()), laidAs(varietal, block, field));
                        }
                        String name = varietal + (alongZ ? " along z" : " along x") + " seed " + seed + " in " + field;
                        AlienWallChecks.assertCappedFillerWalls(name, laid);
                        AlienWallChecks.assertNoGlyphOrTileStackedOrGlyphsTouching(name, laid);
                        AlienWallChecks.assertCapsAvoidRunicAndSeam(name, laid);
                        AlienWallChecks.assertSeamOnOneCourse(name, laid);
                        AlienWallChecks.assertEndColumnsFinished(name, laid, isRisen(seed));
                    }
                }
            }
        }

        @Test
        void drawNoFieldFamilyFromSeam() {
            assertFalse(RuinFields.FIELD_MATERIALS.contains(AlienMaterial.XENO_SEAM), "a ruin field draws Seam");
        }
    }

    private static boolean isRisen(long seed) {
        return WallStyle.of(seed).capstone() == WallStyle.Capstone.RISEN;
    }

    private static Laid laidAs(RuinFields.Varietal varietal, RuinFields.Laid block, AlienMaterial field) {
        AlienMaterial material = RuinFields.materialOf(block, field);
        Role role = roleOf(varietal, block);
        if ((role == Role.FACING || role == Role.CAPSTONE_FACING) && !AlienLooks.isFacingMaterial(material)) {
            material = AlienMaterial.FRAMED_PANELS;
        }
        return new Laid(role, block.part().name(), material);
    }

    private static Role roleOf(RuinFields.Varietal varietal, RuinFields.Laid block) {
        return switch (block.part()) {
            case STONE -> Role.FILLER;
            case SEAM -> Role.SEAM;
            case TILE -> block.dy() > 0 ? Role.TILE : Role.FLOOR;
            case FACING -> Role.FACING;
            case GLYPH -> Role.CAP_GLYPH;
            case PILLAR_ALONG_X -> Role.LYING_X;
            case PILLAR_ALONG_Z -> Role.LYING_Z;
            case PILLAR -> varietal == RuinFields.Varietal.FOUNDATION ? Role.POST : Role.END;
            case STACKING -> Role.END;
            case CAPSTONE_TILE -> Role.CAPSTONE_TILE;
            case CAPSTONE_FACING -> Role.CAPSTONE_FACING;
            case AIR -> Role.AIR;
            default -> Role.OTHER;
        };
    }
}
