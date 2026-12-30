package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.widget.TextView;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import static org.junit.Assert.assertEquals;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = Application.class)
public class ModernUiTest {
    @Test
    public void testThatDatesAndViewsHaveOneStyle() {
        assertEquals("1y ago", ModernUi.shorten("1 year ago"));
        assertEquals("Streamed 2mo ago", ModernUi.shorten("Streamed 2 months ago"));
        assertEquals("30m ago", ModernUi.shorten("30 minutes ago"));
        assertEquals("7h ago", ModernUi.shorten("7h ago"));
        assertEquals("12M views", ModernUi.shorten("12,289,905 views"));
        assertEquals("4.9M views", ModernUi.shorten("4,994,758 views"));
        assertEquals("1K views", ModernUi.shorten("1,084 views"));
        assertEquals("378K views", ModernUi.shorten("378K views"));
        Date date = new Date(System.currentTimeMillis() - 4 * 86_400_000L - 3_600_000L);
        assertEquals("4d ago", ModernUi.shorten(new SimpleDateFormat("EEE MMM d yyyy", Locale.ENGLISH).format(date)));
        assertEquals("4d ago", ModernUi.shorten(new SimpleDateFormat("MMM d, yyyy", Locale.ENGLISH).format(date)));
        assertEquals("Nov 9, 2999", ModernUi.shorten("Nov 9, 2999"));
    }

    @Test
    public void longTextGetsTheFirstSizeThatShowsAllOfIt() {
        TextView view = new TextView(RuntimeEnvironment.application) {
            @Override
            protected void onMeasure(int width, int height) {
                setMeasuredDimension(500, Math.round(getTextSize() * 3)); // three lines
            }
        };
        ModernUi.fitText(view, 500, 60, 30, 20, 10);
        assertEquals(20, view.getTextSize(), 0);
        // Nothing fits: the smallest one, and "..." at the end
        ModernUi.fitText(view, 500, 1, 30, 20);
        assertEquals(20, view.getTextSize(), 0);
        assertEquals(1, view.getMaxLines());
    }

    @Test
    public void viewsAreNamedInEveryEnglish() {
        Locale.setDefault(Locale.UK);
        for (String views : new String[] {"2.6M", "2.6m", "2.6bn", "9k"}) {
            assertTrue(views, ModernUi.getDetails(new Video(), views + " \u2022 10d ago").contains(views + " views"));
        }
    }
}
