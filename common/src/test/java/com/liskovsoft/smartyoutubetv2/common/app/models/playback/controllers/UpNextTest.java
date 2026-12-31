package com.liskovsoft.smartyoutubetv2.common.app.models.playback.controllers;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import android.content.Context;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Playlist;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SimpleMediaItem;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.listener.PlayerEventListener;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerConstants;
import com.liskovsoft.smartyoutubetv2.common.app.views.PlaybackView;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerData;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.lang.reflect.Proxy;

/** The card is shown only if the next video would really start */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class UpNextTest {
    private final Context mContext = RuntimeEnvironment.getApplication();
    private final Video mCurrent = video("current");
    private final TestLoader mLoader = new TestLoader();

    @Before
    public void setUp() {
        Playlist.instance().clear();
        mCurrent.nextMediaItem = SimpleMediaItem.from(video("next"));
        mLoader.onInit();
        setMode(PlayerConstants.PLAYBACK_MODE_ALL);
    }

    @After
    public void tearDown() {
        Playlist.instance().clear();
        setMode(PlayerConstants.PLAYBACK_MODE_ALL);
    }

    @Test
    public void followsThePlaybackMode() {
        assertEquals("next", mLoader.getUpNext().videoId);

        for (int mode : new int[] {PlayerConstants.PLAYBACK_MODE_ONE, PlayerConstants.PLAYBACK_MODE_PAUSE,
                PlayerConstants.PLAYBACK_MODE_CLOSE, PlayerConstants.PLAYBACK_MODE_LIST}) {
            setMode(mode);
            assertNull("mode " + mode, mLoader.getUpNext());
        }
    }

    @Test
    public void queuePlaysOnInEveryModeExceptRepeat() {
        Playlist.instance().add(mCurrent);
        Playlist.instance().add(video("queued"));
        Playlist.instance().setCurrent(mCurrent);
        setMode(PlayerConstants.PLAYBACK_MODE_PAUSE);
        assertEquals("queued", mLoader.getUpNext().videoId);
        setMode(PlayerConstants.PLAYBACK_MODE_ONE);
        assertNull(mLoader.getUpNext());
    }

    @Test
    public void nothingFollowsAfterCancelUntilTheNextVideo() {
        mLoader.stopAfterVideo();
        assertNull(mLoader.getUpNext());
        mLoader.onNewVideo(mCurrent);
        assertEquals("next", mLoader.getUpNext().videoId);
    }

    private void setMode(int mode) {
        PlayerData.instance(mContext).setPlaybackMode(mode);
    }

    private static Video video(String videoId) {
        Video video = new Video();
        video.videoId = videoId;
        video.title = videoId;
        return video;
    }

    private final PlaybackView mPlayer = (PlaybackView) Proxy.newProxyInstance(PlaybackView.class.getClassLoader(),
            new Class<?>[] {PlaybackView.class}, (proxy, method, args) -> method.getReturnType() == boolean.class ? false : null);

    private class TestLoader extends VideoLoaderController {
        @Override
        public PlaybackView getPlayer() {
            return mPlayer;
        }

        @Override
        public Video getVideo() {
            return mCurrent;
        }

        @Override
        public Context getContext() {
            return mContext;
        }

        @SuppressWarnings("unchecked")
        @Override
        protected <T extends PlayerEventListener> T getController(Class<T> type) {
            return type == SuggestionsController.class ? (T) new SuggestionsController() {
                @Override
                public PlaybackView getPlayer() {
                    return mPlayer;
                }

                @Override
                public Video getVideo() {
                    return mCurrent;
                }
            } : null;
        }
    }
}
