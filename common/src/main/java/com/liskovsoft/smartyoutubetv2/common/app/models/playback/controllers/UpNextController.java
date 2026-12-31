package com.liskovsoft.smartyoutubetv2.common.app.models.playback.controllers;

import com.liskovsoft.smartyoutubetv2.common.R;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.BasePlayerController;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.PlayerPrompt;
import com.liskovsoft.smartyoutubetv2.common.app.views.PlaybackView;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;

/**
 * Tells which video follows before it starts, so that it can be stopped
 */
public class UpNextController extends BasePlayerController {
    private static final int CHECK_MS = 1_000;
    private static final int CARD_MS = 10_000;
    /** The card would be there most of the time */
    private static final int MIN_DURATION_MS = 60_000;
    private final Runnable mCheck = this::check;
    private boolean mIsShown;

    @Override
    public void onPlay() {
        Utils.postDelayed(mCheck, CHECK_MS);
    }

    @Override
    public void onPause() {
        Utils.removeCallbacks(mCheck);
    }

    @Override
    public void onEngineReleased() {
        Utils.removeCallbacks(mCheck);
        mIsShown = false;
    }

    @Override
    public void onNewVideo(Video item) {
        mIsShown = false;
    }

    private void check() {
        PlaybackView player = getPlayer();
        Video video = getVideo();

        if (player == null || video == null) {
            return;
        }

        Utils.postDelayed(mCheck, CHECK_MS);

        long durationMs = player.getDurationMs();
        long startMs = durationMs - (long) (CARD_MS * player.getSpeed());

        if (durationMs < MIN_DURATION_MS || player.getPositionMs() < startMs) {
            mIsShown = false; // sought back
            return;
        }

        VideoLoaderController loader = getController(VideoLoaderController.class);
        Video next = mIsShown ? null : loader.getUpNext();

        if (next != null && next.getTitle() != null) {
            mIsShown = true;
            player.showPrompt(new PlayerPrompt(next, getContext().getString(R.string.play_now), startMs, durationMs,
                    loader::loadNext, loader::stopAfterVideo));
        }
    }
}
