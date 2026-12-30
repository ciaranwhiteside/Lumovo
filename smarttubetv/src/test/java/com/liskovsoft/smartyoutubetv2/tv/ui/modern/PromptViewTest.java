package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.View;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerEngine;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.PlayerPrompt;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = Application.class)
public class PromptViewTest {
    private long mPositionMs = 5_000;
    private boolean mCanShow = true;
    private int mConfirmed;
    private final PlayerEngine mPlayer = (PlayerEngine) Proxy.newProxyInstance(PlayerEngine.class.getClassLoader(),
            new Class<?>[] {PlayerEngine.class}, (proxy, method, args) -> {
                switch (method.getName()) {
                    case "getPositionMs":
                        return mPositionMs;
                    case "getPlayWhenReady":
                        return true;
                    case "getSpeed":
                        return 1f;
                }
                throw new UnsupportedOperationException(method.getName());
            });
    private final PromptView mView = new PromptView(RuntimeEnvironment.getApplication(), mPlayer, () -> mCanShow);

    @Test
    public void okAnswersOnceAndTheReleaseIsKept() {
        show();
        assertTrue(press(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER, 1_000));
        assertEquals(1, mConfirmed);
        assertTrue(press(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_CENTER, 1_000)); // or the controls appear
        assertFalse(press(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER, 2_000));
        assertEquals(1, mConfirmed);
    }

    @Test
    public void backDismisses() {
        show();
        assertTrue(press(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK, 1_000));
        assertEquals(View.GONE, mView.getVisibility());
        assertEquals(0, mConfirmed);
    }

    @Test
    public void otherKeysAndSurprisedOnesGoToThePlayer() {
        show();
        assertFalse(press(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT, 1_000));
        assertFalse(press(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER, 100));
        assertEquals(0, mConfirmed);
    }

    @Test
    public void waitsBehindTheControlsAndEndsWithItsPart() {
        show();
        mCanShow = false;
        mView.update();
        assertFalse(press(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER, 1_000));
        mCanShow = true;
        mView.update();
        assertEquals(View.VISIBLE, mView.getVisibility());
        mPositionMs = 20_000;
        mView.update();
        assertEquals(View.GONE, mView.getVisibility());
    }

    @Test
    public void upNextWaitsForUndoAndSkip() {
        int[] cancelled = {0};
        Video next = chapter(0);
        next.title = "Next";
        PlayerPrompt card = new PlayerPrompt(next, "Play now", 0, 30_000, () -> {}, () -> cancelled[0]++);

        show(); // comes first
        mView.show(card);
        assertTrue(press(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER, 1_000));
        assertEquals(1, mConfirmed);
        assertEquals(View.VISIBLE, mView.getVisibility());

        show(); // comes later and ends by itself
        mPositionMs = 20_000;
        mView.update();
        assertEquals(View.VISIBLE, mView.getVisibility());
        assertTrue(press(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK, 1_000));
        assertEquals(1, cancelled[0]);
        assertEquals(View.GONE, mView.getVisibility());
    }

    @Test
    public void countsRealSeconds() {
        assertEquals(10, PromptView.getSeconds(10_000, 1));
        assertEquals(5, PromptView.getSeconds(10_000, 2));
        assertEquals(1, PromptView.getSeconds(0, 1));
    }

    @Test
    public void currentChapterIsTheLastStarted() {
        List<Video> chapters = Arrays.asList(chapter(0), chapter(10_000), chapter(20_000));
        assertEquals(0, ChapterStrip.findCurrent(chapters, 9_999));
        assertEquals(1, ChapterStrip.findCurrent(chapters, 10_000));
        assertEquals(2, ChapterStrip.findCurrent(chapters, 99_000));
    }

    private void show() {
        mView.show(new PlayerPrompt("Sponsor", "Skip", 0, 10_000, () -> mConfirmed++));
    }

    private boolean press(int action, int keyCode, long afterMs) {
        long time = SystemClock.uptimeMillis() + afterMs;
        return mView.onKey(new KeyEvent(time, time, action, keyCode, 0));
    }

    private static Video chapter(long startMs) {
        Video video = new Video();
        video.isChapter = true;
        video.startTimeMs = startMs;
        return video;
    }
}
