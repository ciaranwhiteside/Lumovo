package com.liskovsoft.smartyoutubetv2.common.prefs;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;

import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.Arrays;
import java.util.Collections;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class FeedFilterTest {
    private final FeedFilter mFilter = FeedFilter.instance(RuntimeEnvironment.getApplication());

    @After
    public void tearDown() {
        for (String word : mFilter.getWords()) {
            mFilter.setHidden(word, false);
        }
        mFilter.setMembersOnlyHidden(false);
    }

    @Test
    public void hidesWholeWordsInAnyCase() {
        mFilter.setHidden(" AI ", true);
        assertTrue(isHidden("Is ai the end?"));
        assertTrue(isHidden("(AI)"));
        assertFalse(isHidden("Train to Spain"));
        assertTrue(isHidden("A train with AI")); // the first match isn't a word
    }

    @Test
    public void knowsTheLettersOfOtherLanguages() {
        mFilter.setHidden("राम", true);
        mFilter.setHidden("vi", true);
        assertTrue(isHidden("जय राम"));
        assertFalse(isHidden("रामायण"));
        assertFalse(isHidden("Việt Nam"));
    }

    @Test
    public void hidesPhrasesAndScriptsWithoutSpaces() {
        mFilter.setHidden("live reaction", true);
        mFilter.setHidden("反応", true);
        assertTrue(isHidden("My LIVE REACTION!"));
        assertFalse(isHidden("My reaction, live"));
        assertTrue(isHidden("海外の反応まとめ"));
    }

    @Test
    public void whatTheUserOpenedStaysComplete() {
        mFilter.setHidden("cats", true);
        for (int type : new int[] {MediaGroup.TYPE_SEARCH, MediaGroup.TYPE_HISTORY, MediaGroup.TYPE_CHANNEL, MediaGroup.TYPE_USER_PLAYLISTS}) {
            assertFalse(mFilter.isHidden(video("Cats", null), type));
        }
        assertTrue(mFilter.isHidden(video("Cats", null), MediaGroup.TYPE_SUBSCRIPTIONS));

        Video video = video("Cats", null);
        assertTrue(mFilter.isHidden(video, MediaGroup.TYPE_SUGGESTIONS));
        video.playlistId = "playlist";
        assertFalse(mFilter.isHidden(video, MediaGroup.TYPE_SUGGESTIONS));
    }

    @Test
    public void membersOnlyIsALabelNotAnyText() {
        Video video = video("Extra", "Members only • Channel • 2K views");
        assertFalse(mFilter.isHidden(video, MediaGroup.TYPE_HOME));
        mFilter.setMembersOnlyHidden(true);
        assertTrue(mFilter.isHidden(video, MediaGroup.TYPE_HOME));
        assertFalse(mFilter.isHidden(video("Members only clubs", "Channel • 2K views"), MediaGroup.TYPE_HOME));
    }

    @Test
    public void survivesARestart() {
        mFilter.onProfileChanged();
        assertEquals(Collections.emptyList(), mFilter.getWords());
        mFilter.setHidden("one", true);
        mFilter.setHidden("two words", true);
        mFilter.setMembersOnlyHidden(true);
        mFilter.onProfileChanged();
        assertEquals(Arrays.asList("one", "two words"), mFilter.getWords());
        assertTrue(mFilter.isMembersOnlyHidden());
    }

    @Test
    public void offersTheWordsOfATitle() {
        assertEquals(Arrays.asList("don't", "watch", "this", "ai", "video"), FeedFilter.getWords("Don't WATCH this | AI video & a video!"));
        assertEquals(Arrays.asList("dune", "review", "rock", "roll"), FeedFilter.getWords("'Dune' review: rock 'n' ‘roll’"));
    }

    private boolean isHidden(String title) {
        return mFilter.isHidden(video(title, null), MediaGroup.TYPE_HOME);
    }

    private static Video video(String title, String secondTitle) {
        Video video = new Video();
        video.videoId = title;
        video.title = title;
        video.secondTitle = secondTitle;
        return video;
    }
}
