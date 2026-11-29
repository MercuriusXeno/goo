package com.mercuriusxeno.goo.registry;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.Map;
import java.util.stream.Stream;
import static com.mercuriusxeno.goo.registry.SpritePixels.gooBlock;
import static com.mercuriusxeno.goo.registry.SpritePixels.storedArgb;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Anorthosite and breccia draw darker than they stood at 26.3, each sprite's mean luminance below its old mean.
 * decision breccia-anorthosite-and-meteoric-iron-go-back-to-drafts
 */
class LunarRockDarknessTest {

    /** Each sprite's mean Rec. 709 luminance at 26.3 (da6c3d5ae), floored to one decimal. */
    private static final Map<String, Double> MEAN_AT_26_3 = Map.of(
            "anorthosite", 143.0, "anorthosite_2", 143.9, "anorthosite_3", 143.4, "anorthosite_4", 141.8,
            "breccia", 151.2, "breccia_2", 150.1, "breccia_3", 153.4, "breccia_4", 147.8);

    static double meanLuminance(BufferedImage image) {
        double sum = 0;
        int opaque = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int argb = storedArgb(image, x, y);
                if (argb >>> 24 != 0) {
                    sum += 0.2126 * (argb >> 16 & 0xff) + 0.7152 * (argb >> 8 & 0xff) + 0.0722 * (argb & 0xff);
                    opaque++;
                }
            }
        }
        return sum / opaque;
    }

    static Stream<String> anorthositeAndBrecciaSprites() {
        return Stream.of("anorthosite", "breccia").flatMap(block -> LunarPaletteTest.variantsOf(block).stream());
    }

    @ParameterizedTest
    @MethodSource("anorthositeAndBrecciaSprites")
    void eachAnorthositeAndBrecciaSpriteIsDarkerThanAtTheBase(String sprite) throws IOException {
        double mean = meanLuminance(gooBlock(sprite));
        double before = MEAN_AT_26_3.get(sprite);
        assertTrue(mean < before, sprite + " has mean luminance " + mean + ", not below " + before + " at 26.3");
    }
}
