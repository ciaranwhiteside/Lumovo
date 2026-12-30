package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;
import android.graphics.Canvas;
import android.view.ContextThemeWrapper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.leanback.widget.ArrayObjectAdapter;
import androidx.leanback.widget.ItemBridgeAdapter;
import androidx.leanback.widget.ListRow;
import androidx.leanback.widget.Presenter;
import androidx.leanback.widget.VerticalGridView;
import androidx.recyclerview.widget.RecyclerView;

import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.adapter.VideoGroupObjectAdapter;
import com.liskovsoft.smartyoutubetv2.tv.presenter.VideoCardPresenter;
import com.liskovsoft.youtubeapi.service.data.YouTubeMediaGroup;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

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
    public void theTextCanChange() {
        Context context = new ContextThemeWrapper(RuntimeEnvironment.getApplication(), R.style.App_Theme_Modern_Browse);
        FrameLayout screen = new FrameLayout(context);
        VerticalGridView list = new VerticalGridView(context);
        screen.addView(list);
        ArrayObjectAdapter rows = new ArrayObjectAdapter(new Presenter() {
            @Override
            public ViewHolder onCreateViewHolder(ViewGroup parent) {
                View row = new View(parent.getContext());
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
        rows.add(new ListRow(new VideoGroupObjectAdapter(new VideoCardPresenter())));
        list.setAdapter(new ItemBridgeAdapter(rows));

        List<String> drawn = new ArrayList<>();
        String[] text = {"Home"};
        EndNote note = new EndNote(() -> {
            drawn.add(text[0]);
            return text[0];
        });
        note.update(list);
        screen.measure(View.MeasureSpec.makeMeasureSpec(960, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(540, View.MeasureSpec.EXACTLY));
        screen.layout(0, 0, 960, 540);
        note.onDrawOver(new Canvas(), list, new RecyclerView.State());
        text[0] = "Music";
        note.onDrawOver(new Canvas(), list, new RecyclerView.State());
        assertTrue(drawn.containsAll(Arrays.asList("Home", "Music")));
    }

    @Test
    public void rowsEndWithVideos() {
        assertTrue(EndNote.isEnd(new ListRow(new VideoGroupObjectAdapter(new VideoCardPresenter()))));
        assertFalse(EndNote.isEnd(new ListRow(new ArrayObjectAdapter()))); // the suggested words of the search
        assertFalse(EndNote.isEnd(new Object())); // the name of a channel
        assertFalse(EndNote.isEnd(null));
    }
}
