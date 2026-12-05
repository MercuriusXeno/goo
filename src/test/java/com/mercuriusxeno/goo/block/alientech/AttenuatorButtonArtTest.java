package com.mercuriusxeno.goo.block.alientech;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.IntPredicate;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The attenuator's blockstate draws a red button bearing a pink + while adding and a blue one bearing a cyan - while
 * subtracting, lit or not: the button model it applies per mode names its own texture, and the button's top, read
 * from that texture where the model maps it, holds a field of the mode's hue and a sign in the sign's colour. Its
 * item sprite's button bears the pink + too.
 * decision attenuator-works-like-the-metronome
 * operator ruling 2026-12-05: the signs are pink on the red button and cyan on the blue one, not white
 */
class AttenuatorButtonArtTest {

    private static final String BUTTON = "button";
    private static final int CELL = 16;
    /** How far a hue's channel stands above the others for a pixel to read as that hue. */
    private static final int HUE_LEAD = 40;
    private static final IntPredicate RED = argb -> red(argb) > green(argb) + HUE_LEAD
            && red(argb) > blue(argb) + HUE_LEAD;
    private static final IntPredicate BLUE = argb -> blue(argb) > red(argb) + HUE_LEAD;
    /** Pink: red strongest, blue well over green, and bright. */
    private static final IntPredicate PINK = argb -> red(argb) > blue(argb) && blue(argb) > green(argb) + HUE_LEAD / 2
            && green(argb) > HUE_LEAD * 2;
    /** Cyan: green and blue both bright, red well under them. */
    private static final IntPredicate CYAN = argb -> green(argb) > red(argb) + HUE_LEAD
            && blue(argb) > red(argb) + HUE_LEAD && green(argb) > HUE_LEAD * 4;
    private static final String ITEM_SPRITE = "/assets/goo/textures/item/attenuator.png";
    /** The fewest pink pixels a + on the sprite's button draws. */
    private static final int SPRITE_PLUS = 5;

    @Test
    void addingButtonsAreRedBearingAPlus() {
        for (boolean powered : new boolean[] {false, true}) {
            Top top = buttonTop(false, powered);
            assertTrue(top.fieldIs(RED), top.texture() + " should be a red field");
            assertTrue(top.bearsAPlus(PINK), top.texture() + " should bear a pink + across its top");
        }
    }

    @Test
    void subtractingButtonsAreBlueBearingAMinus() {
        for (boolean powered : new boolean[] {false, true}) {
            Top top = buttonTop(true, powered);
            assertTrue(top.fieldIs(BLUE), top.texture() + " should be a blue field");
            assertTrue(top.bearsAMinus(CYAN), top.texture() + " should bear a cyan - across its middle alone");
        }
    }

    @Test
    void itemSpritesButtonBearsAPinkPlus() {
        BufferedImage sprite = image(ITEM_SPRITE);
        int pink = 0;
        for (int y = 0; y < sprite.getHeight(); y++) {
            for (int x = 0; x < sprite.getWidth(); x++) {
                pink += PINK.test(sprite.getRGB(x, y)) ? 1 : 0;
            }
        }
        assertTrue(pink >= SPRITE_PLUS, ITEM_SPRITE + " should draw a pink + on its button, drew " + pink + " pink");
    }

    @Test
    void eachModeNamesItsOwnButtonTexture() {
        for (boolean powered : new boolean[] {false, true}) {
            assertNotEquals(buttonTop(false, powered).texture(), buttonTop(true, powered).texture());
        }
    }

    /** The top face of the button the blockstate applies to a south-backed attenuator in a mode. */
    private static Top buttonTop(boolean subtracting, boolean powered) {
        List<AttenuatorBlockstate.Applied> buttons = AttenuatorBlockstate.appliedTo(Direction.SOUTH,
                AttenuatorAmount.ONE, subtracting, powered).stream()
                .filter(applied -> applied.model().contains(BUTTON)).toList();
        assertEquals(1, buttons.size(), "one button model per state, subtracting=" + subtracting);
        JsonObject model = AttenuatorBlockstate.model(buttons.getFirst().model());
        JsonObject up = null;
        List<JsonArray> faceUvs = new ArrayList<>();
        for (JsonElement element : model.getAsJsonArray("elements")) {
            JsonObject faces = element.getAsJsonObject().getAsJsonObject("faces");
            faces.asMap().values().forEach(face -> faceUvs.add(face.getAsJsonObject().getAsJsonArray("uv")));
            if (faces.has("up")) {
                up = faces.getAsJsonObject("up");
            }
        }
        assertNotNull(up, buttons.getFirst().model() + " should draw a top");
        String key = up.get("texture").getAsString().substring(1);
        String texture = model.getAsJsonObject("textures").get(key).getAsString();
        return new Top(texture, image(AttenuatorBlockstate.texturePath(texture)), up.getAsJsonArray("uv"), faceUvs);
    }

    private static BufferedImage image(String path) {
        try (InputStream in = AttenuatorButtonArtTest.class.getResourceAsStream(path)) {
            assertNotNull(in, path + " should be on the classpath");
            return ImageIO.read(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static int red(int argb) {
        return argb >> 16 & 0xFF;
    }

    private static int green(int argb) {
        return argb >> 8 & 0xFF;
    }

    private static int blue(int argb) {
        return argb & 0xFF;
    }

    /**
     * A button as its texture paints it: its top, the pixels inside the top face's uv, and every face it draws.
     *
     * @param texture the texture's id
     * @param image   the texture
     * @param uv      the top face's uv, in sixteenths
     * @param faceUvs the uv of every face the button draws, its top and its sides
     */
    private record Top(String texture, BufferedImage image, JsonArray uv, List<JsonArray> faceUvs) {

        private int scale() {
            return image.getWidth() / CELL;
        }

        private int left() {
            return (int) (uv.get(0).getAsDouble() * scale());
        }

        private int upper() {
            return (int) (uv.get(1).getAsDouble() * scale());
        }

        private int width() {
            return (int) (uv.get(2).getAsDouble() * scale()) - left();
        }

        private int height() {
            return (int) (uv.get(3).getAsDouble() * scale()) - upper();
        }

        /** Whether most of the pixels the button's faces draw wear the hue, its sides and its top together. */
        boolean fieldIs(IntPredicate hue) {
            int wearing = 0;
            int drawn = 0;
            for (JsonArray face : faceUvs) {
                for (int y = (int) (face.get(1).getAsDouble() * scale()); y < face.get(3).getAsDouble() * scale();
                     y++) {
                    for (int x = (int) (face.get(0).getAsDouble() * scale());
                         x < face.get(2).getAsDouble() * scale(); x++) {
                        wearing += hue.test(image.getRGB(x, y)) ? 1 : 0;
                        drawn++;
                    }
                }
            }
            return wearing * 2 > drawn;
        }

        /** The rows of the top holding a sign pixel, one in the sign's colour. */
        Set<Integer> signRows(IntPredicate sign) {
            Set<Integer> rows = new HashSet<>();
            for (int y = 0; y < height(); y++) {
                for (int x = 0; x < width(); x++) {
                    if (sign.test(image.getRGB(left() + x, upper() + y))) {
                        rows.add(y);
                    }
                }
            }
            return rows;
        }

        /** The columns of the top holding a sign pixel. */
        Set<Integer> signColumns(IntPredicate sign) {
            Set<Integer> columns = new HashSet<>();
            for (int y = 0; y < height(); y++) {
                for (int x = 0; x < width(); x++) {
                    if (sign.test(image.getRGB(left() + x, upper() + y))) {
                        columns.add(x);
                    }
                }
            }
            return columns;
        }

        /** A + spans the top from edge to edge both ways and leaves its corners to the field. */
        boolean bearsAPlus(IntPredicate sign) {
            int last = width() - 1;
            boolean cornersClear = !sign.test(image.getRGB(left(), upper()))
                    && !sign.test(image.getRGB(left() + last, upper() + height() - 1));
            return signRows(sign).size() == height() && signColumns(sign).size() == width() && cornersClear;
        }

        /** A - spans the top from side to side and leaves its first and last rows to the field. */
        boolean bearsAMinus(IntPredicate sign) {
            Set<Integer> rows = signRows(sign);
            return signColumns(sign).size() == width() && !rows.isEmpty() && !rows.contains(0)
                    && !rows.contains(height() - 1);
        }
    }
}
