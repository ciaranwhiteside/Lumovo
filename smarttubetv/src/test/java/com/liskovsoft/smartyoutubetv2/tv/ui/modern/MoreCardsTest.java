package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.graphics.Rect;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.Arrays;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = Application.class)
public class MoreCardsTest {
    /** Three columns: at 0, 110 and 220 */
    @Test
    public void gridsAreFilledUpToTheBottom() {
        assertEquals(
                Arrays.asList(new Rect(220, 50, 320, 100), new Rect(0, 150, 100, 200), new Rect(110, 150, 210, 200), new Rect(220, 150, 320, 200)),
                MoreCards.getPlaces(new Rect(110, 50, 210, 100), 0, 320, 240, 10, 100));
    }

    @Test
    public void aFocusedCardIsNotAnotherRow() {
        Rect last = new Rect(110, 200, 210, 250);
        Rect focused = new Rect(0, 197, 100, 247);
        assertEquals(120, MoreCards.getRowHeight(last, Arrays.asList(new Rect(0, 80, 100, 130), focused, last), 90));
        assertEquals(90, MoreCards.getRowHeight(last, Arrays.asList(focused, last), 90));
    }

    @Test
    public void rowsContinueBehindTheEdge() {
        assertEquals(
                Arrays.asList(new Rect(110, 0, 210, 50), new Rect(220, 0, 320, 50)),
                MoreCards.getPlaces(new Rect(0, 0, 100, 50), 0, 250, 50, 10, 0));
    }

    /** The last card is one place before the screen: there are none yet */
    @Test
    public void emptyScreensAreFilledFromTheStart() {
        assertEquals(
                Arrays.asList(new Rect(20, 0, 120, 50), new Rect(130, 0, 230, 50), new Rect(20, 90, 120, 140), new Rect(130, 90, 230, 140)),
                MoreCards.getPlaces(new Rect(-90, 0, 10, 50), 20, 250, 150, 10, 90));
    }

    @Test(timeout = 1_000)
    public void cardsThatDoNotFitEnd() {
        assertTrue(MoreCards.getPlaces(new Rect(0, 0, 100, 50), 0, 90, 500, 10, 100).isEmpty());
    }
}
