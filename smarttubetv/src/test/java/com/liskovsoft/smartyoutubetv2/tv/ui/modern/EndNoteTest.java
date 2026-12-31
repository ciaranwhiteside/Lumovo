package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.view.ContextThemeWrapper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.leanback.widget.ArrayObjectAdapter;
import androidx.leanback.widget.ItemBridgeAdapter;
import androidx.leanback.widget.ListRow;
import androidx.leanback.widget.Presenter;
import androidx.leanback.widget.VerticalGridView;

import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.adapter.VideoGroupObjectAdapter;
import com.liskovsoft.smartyoutubetv2.tv.presenter.VideoCardPresenter;
import com.liskovsoft.youtubeapi.service.data.YouTubeMediaGroup;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowLooper;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = Application.class)
public class EndNoteTest {
    @Test
    public void aGridEndsWithItsLastPage() {
        YouTubeMediaGroup page = new YouTubeMediaGroup(MediaGroup.TYPE_HISTORY);
        page.mNextPageKey = "2";
        Video last = new Video();
        last.setGroup(VideoGroup.from(page));
        assertFalse(EndNote.isEnd(last));

        page.mNextPageKey = null;
        assertTrue(EndNote.isEnd(last));
    }

    @Test
    public void saysWhatIsOverAndOffersToRefresh() {
        Context context = new ContextThemeWrapper(RuntimeEnvironment.getApplication(), R.style.App_Theme_Modern_Browse);
        FrameLayout screen = new FrameLayout(context);
        VerticalGridView list = new VerticalGridView(context);
        screen.addView(list);
        list.setAdapter(new ItemBridgeAdapter(createRows(1)));

        String[] text = {null};
        int[] refreshed = {0};
        EndNote note = new EndNote(context, () -> text[0], R.string.end_refresh, R.drawable.modern_ic_retry, () -> refreshed[0]++);
        note.update(list);
        screen.measure(View.MeasureSpec.makeMeasureSpec(960, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(540, View.MeasureSpec.EXACTLY));
        screen.layout(0, 0, 960, 540);
        note.onPreDraw();
        assertEquals("still loading", View.INVISIBLE, note.getVisibility());

        text[0] = "Home";
        note.onPreDraw();
        assertEquals(View.VISIBLE, note.getVisibility());
        assertTrue("below the last row", note.getTop() >= 100);
        TextView button = (TextView) note.getChildAt(1);
        assertEquals("Home. Refresh", button.getContentDescription().toString());
        text[0] = "Music";
        note.onPreDraw();
        assertEquals("Music", ((TextView) note.getChildAt(0)).getText().toString());

        list.setTranslationY(-12); // moved up for the button
        note.onPreDraw();
        assertEquals(12, list.getClipBounds().top);
        list.setTranslationY(0);
        text[0] = null; // loads again
        note.onPreDraw();
        assertNull("nothing stays cut off", list.getClipBounds());

        assertSame("Up goes back to the videos", list, note.focusSearch(button, View.FOCUS_UP));
        button.performClick();
        assertEquals(1, refreshed[0]);

        note.update(null);
        assertNull(note.getParent());
    }

    @Test
    public void downDoesNotSkipALastLineThatIsNotFull() {
        Activity activity = Robolectric.setupActivity(Activity.class);
        Context context = new ContextThemeWrapper(activity, R.style.App_Theme_Modern_Browse);
        FrameLayout screen = new FrameLayout(context);
        VerticalGridView list = new VerticalGridView(context);
        list.setNumColumns(2);
        list.setAdapter(new ItemBridgeAdapter(createRows(3)));
        screen.addView(list, 960, 540);
        activity.setContentView(screen);
        EndNote note = new EndNote(context, () -> "Home", R.string.end_refresh, R.drawable.modern_ic_retry, () -> {});
        note.update(list);
        ShadowLooper.idleMainLooper();
        note.onPreDraw();

        View button = note.getChildAt(1);
        list.setSelectedPosition(1); // nothing below it
        list.requestFocus();
        button.requestFocus();
        ShadowLooper.idleMainLooper();
        assertEquals(2, list.getSelectedPosition());
        assertTrue(list.hasFocus());

        button.requestFocus();
        assertTrue(button.hasFocus());
    }

    @Test
    public void rowsEndWithVideos() {
        assertTrue(EndNote.isEnd(new ListRow(new VideoGroupObjectAdapter(new VideoCardPresenter()))));
        assertFalse(EndNote.isEnd(new ListRow(new ArrayObjectAdapter()))); // the suggested words of the search
        assertFalse(EndNote.isEnd(new Object())); // the name of a channel
        assertFalse(EndNote.isEnd(null));
    }

    private static ArrayObjectAdapter createRows(int count) {
        ArrayObjectAdapter rows = new ArrayObjectAdapter(new Presenter() {
            @Override
            public ViewHolder onCreateViewHolder(ViewGroup parent) {
                View row = new View(parent.getContext());
                row.setFocusable(true);
                row.setLayoutParams(new ViewGroup.LayoutParams(100, 100));
                return new ViewHolder(row);
            }

            @Override
            public void onBindViewHolder(ViewHolder viewHolder, Object item) {
                // NOP
            }

            @Override
            public void onUnbindViewHolder(ViewHolder viewHolder) {
                // NOP
            }
        });
        for (int i = 0; i < count; i++) {
            rows.add(new ListRow(new VideoGroupObjectAdapter(new VideoCardPresenter())));
        }
        return rows;
    }
}
