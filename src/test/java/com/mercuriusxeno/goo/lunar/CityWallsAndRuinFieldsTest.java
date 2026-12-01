package com.mercuriusxeno.goo.lunar;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
 * height its stretches stand, and every ruin field shape laid both ways across seeds, build their walls of filler stone
 * topped by a cap, ended on pillars or facing and run through by one seam line where three or more high, and stack no
 * glyph or tile on another.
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

        @Test
        void capEndAndSeamEveryStretchAcrossSeeds() {
            for (long seed : SEEDS) {
                Map<Spot, Role> roles = new HashMap<>();
                for (Block block : CityWalls.wall(seed, AREA, PATHS)) {
                    roles.put(new Spot(block.dx(), block.dy(), block.dz()), EldritchBuildingWallsTest.roleOf(block.part()));
                }
                String name = "city wall seed " + seed;
                AlienWallChecks.assertCappedFillerWalls(name, roles);
                AlienWallChecks.assertNoGlyphOrTileStackedOrGlyphsTouching(name, roles);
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
        void capEndAndSeamEveryStubAndStackNoGlyphOrTile(RuinFields.Varietal varietal) {
            for (long seed : SEEDS) {
                for (boolean alongZ : new boolean[] {false, true}) {
                    Map<Spot, Role> roles = new HashMap<>();
                    for (RuinFields.Laid block : RuinFields.laid(varietal, alongZ, seed)) {
                        roles.put(new Spot(block.dx(), block.dy(), block.dz()), roleOf(block.part()));
                    }
                    String name = varietal + (alongZ ? " along z" : " along x") + " seed " + seed;
                    AlienWallChecks.assertCappedFillerWalls(name, roles);
                    AlienWallChecks.assertNoGlyphOrTileStackedOrGlyphsTouching(name, roles);
                }
            }
        }
    }

    private static Role roleOf(RuinFields.Part part) {
        return switch (part) {
            case STONE -> Role.FILLER;
            case SEAM -> Role.SEAM;
            case TILE -> Role.TILE;
            case FACING -> Role.FACING;
            case GLYPH -> Role.CAP_GLYPH;
            case PILLAR_ALONG_X, PILLAR_ALONG_Z -> Role.CAP_PILLAR;
            case PILLAR, STACKING -> Role.END;
            default -> Role.OTHER;
        };
    }
}
