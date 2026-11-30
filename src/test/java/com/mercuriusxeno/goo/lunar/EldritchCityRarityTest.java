package com.mercuriusxeno.goo.lunar;

import com.mercuriusxeno.goo.lunar.EldritchCityPlan.Building;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import java.util.EnumMap;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Cathedrals are the rarest buildings eldritch ground's city stands: the city's plan is read for a fixed seed over an
 * 8,192 block square lying wholly on eldritch ground, and every cathedral varietal stands fewer times there than every
 * varietal of any other family.
 * decision eldritch-cathedrals-come-as-nave-dome-and-twisted
 */
class EldritchCityRarityTest {

    private static final long SEED = 20_261_129L;
    private static final int AREA = 8192;

    private static Map<BuildingVarietal, Integer> counts;

    @BeforeAll
    static void countTheBuildings() {
        counts = new EnumMap<>(BuildingVarietal.class);
        for (Building building : EldritchCityPlan.buildingsIn(SEED, 0, 0, AREA - 1, AREA - 1, (x, z) -> true)) {
            counts.merge(building.varietal(), 1, Integer::sum);
        }
    }

    @Test
    void everyCathedralStandsRarerThanEveryOtherBuilding() {
        int commonestCathedral = 0;
        int rarestOther = Integer.MAX_VALUE;
        for (BuildingVarietal varietal : BuildingVarietal.values()) {
            int count = counts.getOrDefault(varietal, 0);
            if (varietal.family() == BuildingVarietal.Family.CATHEDRAL) {
                commonestCathedral = Math.max(commonestCathedral, count);
                assertTrue(count > 0, varietal + " should stand somewhere in the square; counts " + counts);
            } else {
                rarestOther = Math.min(rarestOther, count);
            }
        }
        assertTrue(commonestCathedral < rarestOther, "every cathedral should stand rarer than every other building, "
                + "the commonest cathedral " + commonestCathedral + ", the rarest other " + rarestOther + "; counts "
                + counts);
    }
}
