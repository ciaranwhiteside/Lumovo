package com.liskovsoft.smartyoutubetv2.common.app.presenters;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.service.VideoStateService;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.service.VideoStateService.State;
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerTweaksData;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class ContinueRowTest {
    private static final long MINUTE = 60_000;
    private final Context mContext = RuntimeEnvironment.getApplication();
    private final BrowseSection mHome = new BrowseSection(MediaGroup.TYPE_HOME, "Home", BrowseSection.TYPE_ROW, 0);
    private VideoStateService mStates;

    @Before
    public void setUp() {
        mStates = VideoStateService.instance(mContext);
        mStates.clear();
    }

    @After
    public void tearDown() {
        mStates.clear();
        GeneralData.instance(mContext).setHistoryState(GeneralData.HISTORY_ENABLED);
    }

    @Test
    public void lastWatchedIsFirstAndNeverLeadsHome() {
        Video old = video("old");
        mStates.save(new State(old, 5 * MINUTE, 20 * MINUTE));
        mStates.save(new State(video("new"), 10 * MINUTE, 20 * MINUTE));

        VideoGroup row = ContinueRow.create(mContext, mHome);
        assertEquals(1, row.getPosition());
        assertEquals(2, row.getSize());
        assertEquals("new", row.get(0).videoId);
        assertEquals(50, row.get(0).percentWatched, 0);
        assertTrue(ContinueRow.contains(row.get(1)));
        assertNotSame(old, row.get(1)); // the group of a playing video must not change
        assertFalse(ContinueRow.contains(old));
    }

    @Test
    public void onlyUnfinishedLongVideos() {
        assertTrue(ContinueRow.isUnfinished(new State(video("a"), 5 * MINUTE, 20 * MINUTE)));
        assertFalse(ContinueRow.isUnfinished(new State(video("just opened"), MINUTE / 2, 20 * MINUTE)));
        assertFalse(ContinueRow.isUnfinished(new State(video("credits"), 98 * MINUTE, 100 * MINUTE)));
        assertFalse(ContinueRow.isUnfinished(new State(video("song"), 2 * MINUTE, 4 * MINUTE)));
        assertFalse(ContinueRow.isUnfinished(new State(video("unknown length"), 5 * MINUTE)));
        Video live = video("live");
        live.isLive = true;
        assertFalse(ContinueRow.isUnfinished(new State(live, 5 * MINUTE, 20 * MINUTE)));
    }

    @Test
    public void incognitoStaysPrivateAfterRestart() {
        State state = State.from(new State(video("a"), 5 * MINUTE, 20 * MINUTE, 1, true).toString());
        assertEquals(5 * MINUTE, state.positionMs);
        assertFalse(ContinueRow.isUnfinished(state));
        assertTrue(ContinueRow.isUnfinished(State.from(new State(video("a"), 5 * MINUTE, 20 * MINUTE).toString().replace("&sf;false", "")))); // saved by an older version
    }

    @Test
    public void removedVideosKeepTheirPosition() {
        mStates.save(new State(video("a"), 5 * MINUTE, 20 * MINUTE));
        mStates.save(new State(video("b"), 5 * MINUTE, 20 * MINUTE));
        mStates.hideFromContinueRow("a");
        VideoGroup row = ContinueRow.create(mContext, mHome);
        assertEquals(1, row.getSize());
        assertEquals("b", row.get(0).videoId);
        assertEquals(5 * MINUTE, mStates.getByVideoId("a").positionMs);
        assertEquals("b", mStates.getLastState().video.videoId); // the order of the history

        mStates.save(new State(video("a"), 6 * MINUTE, 20 * MINUTE)); // watched again
        assertEquals(2, ContinueRow.create(mContext, mHome).getSize());
    }

    @Test
    public void isNotAPlaylist() {
        PlayerTweaksData.instance(mContext).setSectionPlaylistEnabled(true);
        Video other = video("other");
        assertTrue(other.isSectionPlaylistEnabled(mContext));
        mStates.save(new State(other, 5 * MINUTE, 20 * MINUTE));
        assertFalse(ContinueRow.create(mContext, mHome).get(0).isSectionPlaylistEnabled(mContext));
    }

    @Test
    public void emptyWithoutHistory() {
        mStates.save(new State(video("a"), 5 * MINUTE, 20 * MINUTE));
        GeneralData.instance(mContext).setHistoryState(GeneralData.HISTORY_DISABLED);
        assertTrue(ContinueRow.create(mContext, mHome).isEmpty());
    }

    private static Video video(String videoId) {
        Video video = new Video();
        video.videoId = videoId;
        video.title = videoId;
        return video;
    }
}
