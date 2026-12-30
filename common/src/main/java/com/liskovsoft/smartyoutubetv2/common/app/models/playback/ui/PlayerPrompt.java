package com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;

/**
 * A question over the playing video. OK answers it, Back dismisses it, the other keys still control the player.
 */
public class PlayerPrompt {
    @Nullable
    public final Video video;
    @Nullable
    public final String message;
    @NonNull
    public final String action;
    /** Shown while the position is between these two */
    public final long startMs;
    public final long endMs;
    @NonNull
    public final Runnable onConfirm;
    @Nullable
    public final Runnable onDismiss;

    /** A small button */
    public PlayerPrompt(@Nullable String message, @NonNull String action, long startMs, long endMs, @NonNull Runnable onConfirm) {
        this(null, message, action, startMs, endMs, onConfirm, null);
    }

    /** A card with the video that follows and the seconds until then */
    public PlayerPrompt(@NonNull Video video, @NonNull String action, long startMs, long endMs, @NonNull Runnable onConfirm, @NonNull Runnable onDismiss) {
        this(video, null, action, startMs, endMs, onConfirm, onDismiss);
    }

    private PlayerPrompt(Video video, String message, String action, long startMs, long endMs, Runnable onConfirm, Runnable onDismiss) {
        this.video = video;
        this.message = message;
        this.action = action;
        this.startMs = startMs;
        this.endMs = endMs;
        this.onConfirm = onConfirm;
        this.onDismiss = onDismiss;
    }

    public boolean isAt(long positionMs) {
        return positionMs >= startMs && positionMs <= endMs;
    }
}
