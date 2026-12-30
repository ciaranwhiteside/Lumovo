package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.graphics.Rect;

import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, manifest = Config.NONE)
public class WholePictureTest {
    private static final int BROWN = 0xFF5A3500;
    private static final Rect FRAME = new Rect(0, 45, 480, 315); // the 16:9 part of a 4:3 thumbnail

    @Test
    public void findsSquareCoverBetweenBars() {
        Rect cover = WholePicture.findPicture((x, y) -> x >= 105 && x < 375 ? picture(x, y) : BROWN, FRAME);
        assertEquals(105, cover.left, 3);
        assertEquals(375, cover.right, 3);
        assertEquals(FRAME.height(), cover.height());
    }

    @Test
    public void findsWideFilmBetweenBars() {
        Rect film = WholePicture.findPicture((x, y) -> y >= 80 && y < 280 ? picture(x, y) : 0xFF000000, FRAME);
        assertEquals(80, film.top, 4);
        assertEquals(280, film.bottom, 4);
        assertEquals(FRAME.width(), film.width());
    }

    @Test
    public void findsPictureWithDarkEdge() {
        Rect film = WholePicture.findPicture((x, y) -> x < 60 || x >= 420 || x >= 380 && y > 65 ? 0xFF000000 : picture(x, y), FRAME);
        assertEquals(60, film.left, 3);
        assertEquals(420, film.right, 3);
    }

    @Test
    public void leavesOtherPicturesAlone() {
        assertEquals(FRAME, WholePicture.findPicture(WholePictureTest::picture, FRAME));
        assertEquals("one colour", FRAME, WholePicture.findPicture((x, y) -> BROWN, FRAME));
        assertEquals("bar at one side", FRAME, WholePicture.findPicture((x, y) -> x >= 105 ? picture(x, y) : BROWN, FRAME));
        assertEquals("round logo in front of a plain background", FRAME,
                WholePicture.findPicture((x, y) -> Math.hypot(x - 240, y - 180) < 120 ? picture(x, y) : BROWN, FRAME));
        assertEquals("line of text", FRAME,
                WholePicture.findPicture((x, y) -> x >= 80 && x < 400 && y >= 150 && y < 210 ? 0xFFFFFFFF : BROWN, FRAME));
    }

    @Test
    public void blurIsOnUntilSwitchedOff() {
        Context context = RuntimeEnvironment.getApplication();
        assertTrue(ModernUi.hasBlur(context, MainUIData.UI_TWEAK_NO_VIDEO_BLUR));
        assertTrue(ModernUi.createThumbnailFrame(context) instanceof WholePicture);

        MainUIData.instance(context).setUiTweakEnabled(MainUIData.UI_TWEAK_NO_THUMB_BLUR);
        assertTrue(ModernUi.hasBlur(context, MainUIData.UI_TWEAK_NO_VIDEO_BLUR));
        assertFalse(ModernUi.createThumbnailFrame(context) instanceof WholePicture);
    }

    private static int picture(int x, int y) {
        return 0xFF000000 | (x * 7 + y * 3) % 200 + 55 << 8 | 0xC0;
    }
}
