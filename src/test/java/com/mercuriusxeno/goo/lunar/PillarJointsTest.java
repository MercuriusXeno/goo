package com.mercuriusxeno.goo.lunar;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mercuriusxeno.goo.lunar.EldritchBuildings.Block;
import com.mercuriusxeno.goo.lunar.EldritchBuildings.Part;
import com.mercuriusxeno.goo.lunar.EldritchCityPlan.Area;
import com.mercuriusxeno.goo.lunar.EldritchCityPlan.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.LongStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Every lunar design laying pillar parts, each eldritch building varietal, gateway, city wall, ruin field shape and
 * warren ruin across seeds, and walls shaped in every wall style, ends no pillar against another pillar's side: no
 * pillar's end, along its axis, touches a pillar standing on another axis, and a capstone stands at each corner where
 * two lying-pillar wall tops meet.
 * decision pillar-joints-take-a-capstone
 */
class PillarJointsTest {

    /** The seeds every design is laid with, spread so each seed bit and each mixed roll a design reads varies. */
    private static final long[] SEEDS = LongStream.range(0, 48).map(index -> index * 0x9E3779B97F4A7C15L + index)
            .toArray();
    private static final int[] ROW_SPANS = {3, 4, 5};
    private static final int[] CATHEDRAL_SPANS = {19, 24, 30};
    private static final Area AREA = new Area(-3, 5, 18, 23);
    private static final List<Path> PATHS = List.of(new Path(7, 14, 7, 23));
    private static final char UPRIGHT = 'y';
    private static final char ALONG_X = 'x';
    private static final char ALONG_Z = 'z';

    /** A spot in a laid design. */
    private record Spot(int dx, int dy, int dz) {
        Spot moved(char axis, int step) {
            return switch (axis) {
                case ALONG_X -> new Spot(dx + step, dy, dz);
                case ALONG_Z -> new Spot(dx, dy, dz + step);
                default -> new Spot(dx, dy + step, dz);
            };
        }
    }

    /**
     * A design as its pillars stand: each pillar's axis by its spot, each capstone's spot, and every spot laid.
     */
    private static final class Pillars {
        private final Map<Spot, Character> axes = new HashMap<>();
        private final Set<Spot> capstones = new HashSet<>();
        private final Map<Spot, String> laid = new HashMap<>();

        void lay(int dx, int dy, int dz, String part, Character axis, boolean capstone) {
            Spot spot = new Spot(dx, dy, dz);
            axes.remove(spot);
            capstones.remove(spot);
            laid.put(spot, part);
            if (axis != null) {
                axes.put(spot, axis);
            }
            if (capstone) {
                capstones.add(spot);
            }
        }

        boolean lies(Spot spot, char axis) {
            Character standing = axes.get(spot);
            return standing != null && standing == axis;
        }

        void assertNoJoint(String name) {
            axes.forEach((spot, axis) -> {
                for (int step : new int[] {-1, 1}) {
                    Spot end = spot.moved(axis, step);
                    Character met = axes.get(end);
                    assertTrue(met == null || met == axis, name + " ends its pillar at " + spot + " along " + axis
                            + " against the side of the pillar at " + end + " along " + met);
                }
            });
        }

        /**
         * A corner is where a run lying along x and one lying along z reach one spot on the course they top: the spot
         * holds a pillar or a capstone, where filler or an end column carried on through the cap line would leave each
         * run ending on stone.
         */
        void assertCornersCapped(String name) {
            for (Spot corner : laid.keySet()) {
                boolean onTheCourse = axes.containsKey(corner) || capstones.contains(corner);
                boolean xRunMeets = lies(corner.moved(ALONG_X, 1), ALONG_X) || lies(corner.moved(ALONG_X, -1), ALONG_X);
                boolean zRunMeets = lies(corner.moved(ALONG_Z, 1), ALONG_Z) || lies(corner.moved(ALONG_Z, -1), ALONG_Z);
                if (onTheCourse && xRunMeets && zRunMeets) {
                    assertTrue(capstones.contains(corner), name + " meets two lying-pillar runs at " + corner
                            + " on " + laid.get(corner) + " with no capstone there");
                }
            }
        }

        void assertJointsCapped(String name) {
            assertNoJoint(name);
            assertCornersCapped(name);
        }
    }

    private static Character axisOf(Part part) {
        return switch (part) {
            case PILLAR, END_PILLAR -> UPRIGHT;
            case PILLAR_ALONG_X, LINTEL_ALONG_X -> ALONG_X;
            case PILLAR_ALONG_Z, LINTEL_ALONG_Z -> ALONG_Z;
            default -> null;
        };
    }

    private static boolean isCapstone(Part part) {
        return switch (part) {
            case FLOOR_CAPSTONE_TILE, FLOOR_CAPSTONE_FACING, INLAID_CAPSTONE_TILE, INLAID_CAPSTONE_FACING -> true;
            default -> false;
        };
    }

    private static Pillars pillarsOf(List<Block> blocks) {
        Pillars pillars = new Pillars();
        blocks.forEach(block -> pillars.lay(block.dx(), block.dy(), block.dz(), block.part().name(),
                axisOf(block.part()), isCapstone(block.part())));
        return pillars;
    }

    static Stream<BuildingVarietal> varietals() {
        return Arrays.stream(BuildingVarietal.values());
    }

    private static int[] spans(BuildingVarietal varietal) {
        if (varietal == BuildingVarietal.ROW) {
            return ROW_SPANS;
        }
        return varietal.family() == BuildingVarietal.Family.CATHEDRAL ? CATHEDRAL_SPANS : new int[] {1};
    }

    @Nested
    class Buildings {

        @ParameterizedTest
        @MethodSource("com.mercuriusxeno.goo.lunar.PillarJointsTest#varietals")
        void endNoPillarAgainstAnotherPillarsSide(BuildingVarietal varietal) {
            for (long seed : SEEDS) {
                for (int span : spans(varietal)) {
                    pillarsOf(EldritchBuildings.design(varietal, seed, span)).assertJointsCapped(varietal + " seed "
                            + seed + " span " + span + " in " + WallStyle.of(seed));
                }
            }
        }

        @ParameterizedTest
        @EnumSource(EldritchGateways.Kind.class)
        void gatewaysEndNoPillarAgainstAnotherPillarsSide(EldritchGateways.Kind kind) {
            for (long seed : SEEDS) {
                pillarsOf(EldritchGateways.design(kind, seed)).assertJointsCapped("gateway " + kind + " seed " + seed
                        + " in " + WallStyle.of(seed));
            }
        }
    }

    @Nested
    class Walls {

        @Test
        void cityWallsEndNoPillarAgainstAnotherPillarsSide() {
            for (long seed : SEEDS) {
                pillarsOf(CityWalls.wall(seed, AREA, PATHS)).assertJointsCapped("city wall seed " + seed + " in "
                        + WallStyle.of(seed));
            }
        }

        /**
         * Walls shaped in every wall style: a square ring one to three high, a run meeting another's middle, and a run
         * ending against a post that rises past its top.
         */
        @Test
        void wallsInEveryStyleEndNoPillarAgainstAnotherPillarsSide() {
            for (WallStyle.Top top : WallStyle.Top.values()) {
                for (WallStyle.End end : WallStyle.End.values()) {
                    for (WallStyle.Capstone capstone : WallStyle.Capstone.values()) {
                        WallStyle style = new WallStyle(top, end, capstone);
                        for (int high = 1; high <= 3; high++) {
                            pillarsOf(AlienWalls.capAndEdge(ring(high), style)).assertJointsCapped("ring " + high
                                    + " high in " + style);
                            pillarsOf(AlienWalls.capAndEdge(tee(high), style)).assertJointsCapped("tee " + high
                                    + " high in " + style);
                            pillarsOf(AlienWalls.capAndEdge(postEnded(high), style)).assertJointsCapped("post-ended run "
                                    + high + " high in " + style);
                        }
                    }
                }
            }
        }

        private List<Block> ring(int high) {
            List<Block> blocks = new ArrayList<>();
            for (int x = 0; x <= 4; x++) {
                for (int z = 0; z <= 4; z++) {
                    if (x == 0 || x == 4 || z == 0 || z == 4) {
                        column(blocks, x, z, high, Part.WALL);
                    }
                }
            }
            return blocks;
        }

        private List<Block> tee(int high) {
            List<Block> blocks = new ArrayList<>();
            for (int x = 0; x <= 4; x++) {
                column(blocks, x, 0, high, Part.WALL);
            }
            for (int z = 1; z <= 3; z++) {
                column(blocks, 2, z, high, Part.WALL);
            }
            return blocks;
        }

        private List<Block> postEnded(int high) {
            List<Block> blocks = new ArrayList<>();
            for (int x = 0; x <= 3; x++) {
                column(blocks, x, 0, high, Part.WALL);
            }
            column(blocks, 4, 0, high + 2, Part.PILLAR);
            return blocks;
        }

        private void column(List<Block> blocks, int x, int z, int high, Part part) {
            for (int dy = 1; dy <= high; dy++) {
                blocks.add(new Block(x, dy, z, part));
            }
        }
    }

    @Nested
    class Ruins {

        @ParameterizedTest
        @EnumSource(RuinFields.Varietal.class)
        void ruinFieldsEndNoPillarAgainstAnotherPillarsSide(RuinFields.Varietal varietal) {
            for (long seed : SEEDS) {
                for (boolean alongZ : new boolean[] {false, true}) {
                    Pillars pillars = new Pillars();
                    for (RuinFields.Laid block : RuinFields.laid(varietal, alongZ, seed)) {
                        pillars.lay(block.dx(), block.dy(), block.dz(), block.part().name(), fieldAxisOf(block.part()),
                                block.part() == RuinFields.Part.CAPSTONE_TILE
                                        || block.part() == RuinFields.Part.CAPSTONE_FACING);
                    }
                    pillars.assertJointsCapped(varietal + (alongZ ? " along z" : " along x") + " seed " + seed + " in "
                            + WallStyle.of(seed));
                }
            }
        }

        @Test
        void warrenRuinsEndNoPillarAgainstAnotherPillarsSide() {
            for (WarrenRuinShapes.Shape shape : WarrenRuinShapes.ALL) {
                Pillars pillars = new Pillars();
                for (WarrenRuinShapes.Placement block : shape.blocks()) {
                    pillars.lay(block.dx(), block.dy(), block.dz(), block.part().name(), warrenAxisOf(block.part()),
                            false);
                }
                pillars.assertJointsCapped("warren ruin " + shape.name());
            }
        }

        private Character fieldAxisOf(RuinFields.Part part) {
            return switch (part) {
                case PILLAR -> UPRIGHT;
                case PILLAR_ALONG_X -> ALONG_X;
                case PILLAR_ALONG_Z -> ALONG_Z;
                default -> null;
            };
        }

        private Character warrenAxisOf(WarrenRuinShapes.Part part) {
            return switch (part) {
                case PILLAR -> UPRIGHT;
                case PILLAR_LYING -> ALONG_X;
                default -> null;
            };
        }
    }
}
