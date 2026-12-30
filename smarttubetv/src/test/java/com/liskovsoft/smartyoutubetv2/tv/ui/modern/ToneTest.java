package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.graphics.Color;

import androidx.core.graphics.ColorUtils;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = Application.class)
public class ToneTest {
    @Test
    public void whiteTextIsReadableOnTheColoursOfAnyPicture() {
        for (int r = 0; r <= 255; r += 51) {
            for (int g = 0; g <= 255; g += 51) {
                for (int b = 0; b <= 255; b += 51) {
                    Tone tone = tone(Color.rgb(r, g, b), Color.rgb(b, r, g));
                    String picture = r + "," + g + "," + b;
                    assertTrue(picture, ColorUtils.calculateContrast(Color.WHITE, tone.ground) > 10);
                    assertTrue(picture, ColorUtils.calculateContrast(Color.WHITE, tone.dark) > 12);
                    assertTrue(picture, ColorUtils.calculateContrast(Color.WHITE, tone.focus) > 7);
                    // Dark text on the accent (the account button), accent text on a panel
                    assertTrue(picture, ColorUtils.calculateContrast(Color.rgb(17, 17, 17), tone.accent) > 7);
                    assertTrue(picture, ColorUtils.calculateContrast(tone.accent, tone.ground) > 7);
                }
            }
        }
    }

    @Test
    public void theStrongestColourWins() {
        int blue = tone(Color.rgb(30, 60, 220), Color.rgb(120, 120, 120)).ground;
        assertTrue(Color.blue(blue) > Color.red(blue) + 20);

        // Skin tones around a small green sign: green, not brown
        int green = tone(Color.rgb(20, 190, 60), Color.rgb(224, 172, 140), Color.rgb(224, 172, 140)).ground;
        assertTrue(Color.green(green) > Color.red(green));
        assertNotEquals(blue, green);
    }

    @Test
    public void blackAndWhitePicturesAreNeutral() {
        assertEquals(tone(Color.BLACK).ground, tone(Color.WHITE, Color.GRAY).ground);
        assertTrue(Color.blue(tone(Color.BLACK).ground) - Color.red(tone(Color.BLACK).ground) < 20);
    }

    private static Tone tone(int... stripes) {
        int width = 64;
        int height = 36;
        int[] pixels = new int[width * height];
        for (int i = 0; i < pixels.length; i++) {
            pixels[i] = stripes[i % width * stripes.length / width];
        }
        return Tone.from(pixels, width, height);
    }
}
