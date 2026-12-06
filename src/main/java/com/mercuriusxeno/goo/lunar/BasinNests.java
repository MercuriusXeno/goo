package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.lunar.EldritchBuildings.Block;
import com.mercuriusxeno.goo.lunar.EldritchBuildings.Part;
import java.util.List;

/**
 * Eldritch ground's four nests as the shadowed basins build them: each is the nest eldritch ground builds, its
 * anorthosite laid as crater ice and impact glass course by course and its regolith as crater ice, its breccia kept, so
 * a basin nest stands in breccia, impact glass and crater ice.
 * decision eldritch-nests-come-as-burrow-building-hive-and-pit
 * decision shadowed-basins-hold-void-ruins-ice-caverns-crashed-craft-and-nests
 */
public final class BasinNests {

    private BasinNests() {
    }

    /**
     * A nest of the basins' sites, each as likely as the others.
     */
    public enum Varietal implements BasinSitePlan.Feature {
        /** A burrow nest dug into the ground. */
        BURROW(BuildingVarietal.BURROW),
        /** A building nest, a ruin marked only by its cache. */
        BUILDING_NEST(BuildingVarietal.BUILDING_NEST),
        /** A hive mound tunnelled into chambers. */
        HIVE(BuildingVarietal.HIVE),
        /** A pit nest, a deep shaft. */
        PIT(BuildingVarietal.PIT);

        private final BuildingVarietal building;

        Varietal(BuildingVarietal building) {
            this.building = building;
        }

        /**
         * The eldritch ground nest it builds in the basins' palette.
         *
         * @return the nest's building varietal
         */
        public BuildingVarietal building() {
            return building;
        }

        @Override
        public int weight() {
            return 1;
        }

        @Override
        public String spoken() {
            return building.spoken();
        }
    }

    /**
     * The part a nest's block plays in the basins: anorthosite turns to crater ice on even courses and impact glass on
     * odd ones, regolith to crater ice, and every other part stays.
     *
     * @param part the part it plays on eldritch ground
     * @param dy   its course, up from the nest's floor
     * @return the part it plays in the basins
     */
    public static Part inTheBasins(Part part, int dy) {
        return switch (part) {
            case ANORTHOSITE -> (dy & 1) == 0 ? Part.CRATER_ICE : Part.IMPACT_GLASS;
            case REGOLITH -> Part.CRATER_ICE;
            default -> part;
        };
    }

    /**
     * A nest's blocks as the basins lay them.
     *
     * @param blocks the blocks it lays on eldritch ground
     * @return the same blocks, each playing its part in the basins
     */
    public static List<Block> inTheBasins(List<Block> blocks) {
        return blocks.stream().map(block -> new Block(block.dx(), block.dy(), block.dz(),
                inTheBasins(block.part(), block.dy()))).toList();
    }
}
