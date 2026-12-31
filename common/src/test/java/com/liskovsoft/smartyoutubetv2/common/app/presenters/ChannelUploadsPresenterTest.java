package com.liskovsoft.smartyoutubetv2.common.app.presenters;

import static org.junit.Assert.assertEquals;

import android.app.Activity;

import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.mediaserviceinterfaces.data.MediaItem;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SimpleMediaItem;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.views.ChannelUploadsView;
import com.liskovsoft.youtubeapi.service.data.YouTubeMediaGroup;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class ChannelUploadsPresenterTest {
    @Test
    public void newVideosComeFirstAfterReload() {
        Screen view = Robolectric.setupActivity(Screen.class);
        ChannelUploadsPresenter presenter = new ChannelUploadsPresenter(RuntimeEnvironment.getApplication());
        presenter.setView(view);
        presenter.update(page("old", "removed"));
        assertEquals(Arrays.asList("old", "removed"), view.mIds);

        presenter.reload();
        presenter.update(page("new", "old"));
        assertEquals(Arrays.asList("new", "old"), view.mIds);
    }

    private static MediaGroup page(String... ids) {
        List<MediaItem> items = new ArrayList<>();
        for (String id : ids) {
            Video video = new Video();
            video.videoId = id;
            video.title = id;
            items.add(SimpleMediaItem.from(video));
        }
        YouTubeMediaGroup page = new YouTubeMediaGroup(MediaGroup.TYPE_CHANNEL_UPLOADS);
        page.setMediaItems(items);
        return page;
    }

    public static class Screen extends Activity implements ChannelUploadsView {
        private final List<String> mIds = new ArrayList<>();

        @Override
        public void update(VideoGroup group) {
            mIds.clear();
            for (Video video : group.getVideos()) {
                mIds.add(video.videoId);
            }
        }

        @Override
        public void showProgressBar(boolean show) {
            // NOP
        }

        @Override
        public void clear() {
            // NOP
        }
    }
}
