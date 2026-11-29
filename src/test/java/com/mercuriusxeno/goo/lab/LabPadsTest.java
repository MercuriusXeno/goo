package com.mercuriusxeno.goo.lab;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Reads where the Goo Lab's pads carry a player: the lab pad to the gallery and the gallery pad to the lab, in the Goo
 * Lab save's dev launch alone, where LabFirstJoin.fitsOut answers true.
 * decision lab-pad-takes-you-to-the-lunar-gallery
 */
class LabPadsTest {

    private static final boolean DEV = false;
    private static final boolean PRODUCTION = true;
    private static final boolean OVERWORLD = false;
    private static final boolean LUNAR = true;

    private static Optional<LabPads.Route> routeOn(boolean production, String levelName, boolean inLunar,
            LabOffset pad) {
        return LabPads.routeFrom(production, levelName, inLunar, pad.x(), pad.y(), pad.z());
    }

    @Nested
    class InTheGooLabSave {

        @Test
        void labPadCarriesToTheGallery() {
            assertEquals(Optional.of(LabPads.Route.TO_GALLERY), routeOn(DEV, LabFirstJoin.LAB_LEVEL_NAME, OVERWORLD,
                    LabPads.labPad()));
        }

        @Test
        void galleryPadCarriesToTheLab() {
            assertEquals(Optional.of(LabPads.Route.TO_LAB), routeOn(DEV, LabFirstJoin.LAB_LEVEL_NAME, LUNAR,
                    LabPads.galleryPad()));
        }

        @Test
        void labPadsBlockInLunarCarriesNowhere() {
            assertEquals(Optional.empty(), routeOn(DEV, LabFirstJoin.LAB_LEVEL_NAME, LUNAR, LabPads.labPad()));
        }

        @Test
        void arrivalSpotsCarryNowhere() {
            assertEquals(Optional.empty(), routeOn(DEV, LabFirstJoin.LAB_LEVEL_NAME, LUNAR,
                    LabPads.galleryArrival().shifted(0, -1, 0)));
            assertEquals(Optional.empty(), routeOn(DEV, LabFirstJoin.LAB_LEVEL_NAME, OVERWORLD,
                    LabPads.labArrival().shifted(0, -1, 0)));
        }
    }

    @Nested
    class WhereFitsOutRefuses {

        @Test
        void productionLaunchCarriesNowhere() {
            assertEquals(Optional.empty(), routeOn(PRODUCTION, LabFirstJoin.LAB_LEVEL_NAME, OVERWORLD,
                    LabPads.labPad()));
        }

        @Test
        void anotherSaveCarriesNowhere() {
            assertEquals(Optional.empty(), routeOn(DEV, "New World", OVERWORLD, LabPads.labPad()));
            assertEquals(Optional.empty(), routeOn(DEV, "New World", LUNAR, LabPads.galleryPad()));
        }
    }
}
