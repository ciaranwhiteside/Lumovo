package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import android.graphics.Bitmap;
import android.graphics.Color;

/**
 * The New look's colours, taken from a thumbnail.<br/>
 * Lightness is fixed (OKLab), so white text stays readable whatever the picture is.
 */
public class Tone {
    static final int COLS = 16;
    static final int ROWS = 9;
    private static final int HUES = 24;
    /** Before any thumbnail has been loaded, and for black and white pictures */
    static final Tone NEUTRAL = new Tone(.022, 265);
    private static Tone sCurrent = NEUTRAL;

    /** Top of the screen */
    public final int ground;
    /** Bottom of the screen */
    public final int dark;
    /** Focused row */
    public final int focus;
    /** Progress bars, headings */
    public final int accent;

    private Tone(double chroma, double hueDeg) {
        ground = rgb(.31, chroma, hueDeg);
        dark = rgb(.25, chroma * .85, hueDeg);
        focus = rgb(.42, chroma * 1.1, hueDeg);
        accent = rgb(.87, Math.min(.1, chroma * 1.1), hueDeg);
    }

    /**
     * Last used colours. New screens and panels start with them.
     */
    public static Tone current() {
        return sCurrent;
    }

    public static void setCurrent(Tone tone) {
        sCurrent = tone;
    }

    public static Tone from(Bitmap bitmap) {
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        int[] pixels = new int[width * height];
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height);
        return from(pixels, width, height);
    }

    static Tone from(int[] pixels, int width, int height) {
        double[] votes = new double[HUES];
        double chromaSum = 0;

        for (int row = 0; row < ROWS; row++) {
            for (int col = 0; col < COLS; col++) {
                double[] ab = lab(average(pixels, width, height, col, row));
                double chroma = Math.hypot(ab[0], ab[1]);
                double hue = hue(ab[0], ab[1]);
                // Skin and wood say nothing about a video
                votes[(int) (hue / 15) % HUES] += chroma * chroma * (hue > 20 && hue < 85 ? .12 : 1);
                chromaSum += chroma;
            }
        }

        double chroma = chromaSum / (COLS * ROWS);

        if (chroma < .008) {
            return NEUTRAL;
        }

        // The strongest hue wins. An average of clashing colours would be brown.
        int best = 0;
        double bestVote = -1;
        for (int i = 0; i < HUES; i++) {
            double vote = votes[i] + .6 * (votes[(i + HUES - 1) % HUES] + votes[(i + 1) % HUES]);
            if (vote > bestVote) {
                bestVote = vote;
                best = i;
            }
        }

        double hue = (best + .5) * 15;
        if (hue > 20 && hue < 130) {
            hue = hue < 70 ? 10 : 145; // dark orange and yellow are just brown: use wine or pine
        }

        return new Tone(Math.max(.03, Math.min(hue > 110 && hue < 230 ? .062 : .09, chroma * 1.6)), hue);
    }

    private static int average(int[] pixels, int width, int height, int col, int row) {
        int left = col * width / COLS;
        int right = Math.max(left + 1, (col + 1) * width / COLS);
        int top = row * height / ROWS;
        int bottom = Math.max(top + 1, (row + 1) * height / ROWS);
        int r = 0;
        int g = 0;
        int b = 0;

        for (int y = top; y < bottom; y++) {
            for (int x = left; x < right; x++) {
                int pixel = pixels[y * width + x];
                r += Color.red(pixel);
                g += Color.green(pixel);
                b += Color.blue(pixel);
            }
        }

        int count = (right - left) * (bottom - top);
        return Color.rgb(r / count, g / count, b / count);
    }

    private static double hue(double a, double b) {
        return (Math.toDegrees(Math.atan2(b, a)) + 360) % 360;
    }

    /** The a and b of OKLab */
    private static double[] lab(int color) {
        double r = linear(Color.red(color));
        double g = linear(Color.green(color));
        double b = linear(Color.blue(color));
        double l = Math.cbrt(.4122214708 * r + .5363325363 * g + .0514459929 * b);
        double m = Math.cbrt(.2119034982 * r + .6806995451 * g + .1073969566 * b);
        double s = Math.cbrt(.0883024619 * r + .2817188376 * g + .6299787005 * b);
        return new double[] {
                1.9779984951 * l - 2.428592205 * m + .4505937099 * s,
                .0259040371 * l + .7827717662 * m - .808675766 * s
        };
    }

    private static int rgb(double lightness, double chroma, double hueDeg) {
        double a = chroma * Math.cos(Math.toRadians(hueDeg));
        double b = chroma * Math.sin(Math.toRadians(hueDeg));
        double l = Math.pow(lightness + .3963377774 * a + .2158037573 * b, 3);
        double m = Math.pow(lightness - .1055613458 * a - .0638541728 * b, 3);
        double s = Math.pow(lightness - .0894841775 * a - 1.291485548 * b, 3);
        return Color.rgb(
                gamma(4.0767416621 * l - 3.3077115913 * m + .2309699292 * s),
                gamma(-1.2684380046 * l + 2.6097574011 * m - .3413193965 * s),
                gamma(-.0041960863 * l - .7034186147 * m + 1.707614701 * s));
    }

    private static double linear(int channel) {
        double c = channel / 255d;
        return c <= .04045 ? c / 12.92 : Math.pow((c + .055) / 1.055, 2.4);
    }

    private static int gamma(double c) {
        c = Math.max(0, Math.min(1, c));
        return (int) Math.round(255 * (c <= .0031308 ? 12.92 * c : 1.055 * Math.pow(c, 1 / 2.4) - .055));
    }
}
