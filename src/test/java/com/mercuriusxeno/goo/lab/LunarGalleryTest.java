package com.mercuriusxeno.goo.lab;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mercuriusxeno.goo.lab.GalleryExhibit.CityBuilding;
import com.mercuriusxeno.goo.lunar.BuildingVarietal;
import com.mercuriusxeno.goo.lunar.EldritchBuildings;
import com.mercuriusxeno.goo.lunar.EldritchSpires;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * The lunar gallery shows every exhibit whole: each city building, the cathedrals at their gallery spans and the hollow
 * spire at its tallest, stands under the lunar world's top, read from its dimension type, and inside the gallery's
 * cleared air.
 * decision lab-builds-a-lunar-gallery-of-every-structure-varietal
 * decision eldritch-cathedrals-are-grand-gothic-cathedrals
 */
class LunarGalleryTest {

    private static final String LUNAR_TYPE = "/data/goo/dimension_type/lunar.json";

    @Nested
    class Heights {

        @Test
        void everyCityBuildingStandsWholeUnderTheWorldsTop() throws IOException {
            int worldTop = lunarTop();
            for (GalleryEntry entry : LunarGallery.entries()) {
                if (entry.exhibit() instanceof CityBuilding building) {
                    int high = highest(building);
                    assertTrue(LunarGallery.WORLD_ORIGIN.y() + high <= worldTop, entry.sign() + " rises " + high
                            + " over the pad at y " + LunarGallery.WORLD_ORIGIN.y() + ", past the world's top at y "
                            + worldTop);
                    assertTrue(high <= LunarGallery.AIR_HEIGHT, entry.sign() + " rises " + high + " past the "
                            + LunarGallery.AIR_HEIGHT + " courses of cleared air");
                }
            }
        }

        private static int highest(CityBuilding building) {
            if (building.varietal() == BuildingVarietal.HOLLOW) {
                return EldritchSpires.TALLEST_HOLLOW;
            }
            return EldritchBuildings.design(building.varietal(), building.seed(), building.span()).stream()
                    .filter(block -> block.part() != EldritchBuildings.Part.AIR)
                    .mapToInt(EldritchBuildings.Block::dy).max().orElse(0);
        }

        /** The lunar world's highest block: its floor plus its height, less one. */
        private static int lunarTop() throws IOException {
            try (InputStream stream = LunarGalleryTest.class.getResourceAsStream(LUNAR_TYPE)) {
                assertNotNull(stream, LUNAR_TYPE + " is not on the classpath");
                JsonObject type = JsonParser.parseString(new String(stream.readAllBytes(), StandardCharsets.UTF_8))
                        .getAsJsonObject();
                return type.get("min_y").getAsInt() + type.get("height").getAsInt() - 1;
            }
        }
    }
}
