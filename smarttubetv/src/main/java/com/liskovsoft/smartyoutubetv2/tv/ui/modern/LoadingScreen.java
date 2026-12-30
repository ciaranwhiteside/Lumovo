package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.exoplayer2.Player;
import com.google.android.exoplayer2.SimpleExoPlayer;
import com.google.android.exoplayer2.video.VideoListener;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * The picture and the title until the first frame of a new video
 */
public class LoadingScreen extends FrameLayout implements VideoListener, Player.EventListener {
    private static final int FADE_MS = 250;
    /** The sound may be ready before the picture. Without a picture there is no first frame. */
    private static final int SOUND_ONLY_MS = 700;
    private final Runnable mHide = this::hide;
    private final ImageView mPicture;
    private final LinearLayout mTexts;
    private final TextView mTitle;
    private final TextView mChannel;
    private String mVideoId;

    public LoadingScreen(Context context) {
        super(context);

        mPicture = new ImageView(context);
        mPicture.setScaleType(ImageView.ScaleType.CENTER_CROP);
        mPicture.setColorFilter(0x73000000);
        addView(mPicture, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        View shade = new View(context);
        shade.setBackground(ModernUi.createShade(context));
        addView(shade, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        mTexts = new LinearLayout(context);
        mTexts.setOrientation(LinearLayout.VERTICAL);
        mTitle = ModernUi.createText(context, R.font.archivo_title, 32, 2);
        mTexts.addView(mTitle);
        mChannel = ModernUi.createText(context, R.font.archivo_medium, 16, 1);
        mChannel.setPadding(0, ModernUi.dp(context, 8), 0, 0);
        mTexts.addView(mChannel);
        LayoutParams params = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        params.setMarginStart(ModernUi.dp(context, 48));
        params.setMarginEnd(ModernUi.dp(context, 240));
        params.bottomMargin = ModernUi.dp(context, 48);
        addView(mTexts, params);

        setVisibility(GONE);
    }

    /** Below the subtitles and the controls */
    public void attach(ViewGroup root) {
        root.addView(this, root.indexOfChild(root.findViewById(R.id.surface_root)) + 1,
                new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    public void setPlayer(SimpleExoPlayer player) {
        mVideoId = null; // the same video starts again, e.g. on return from its channel
        player.addVideoListener(this);
        player.addListener(this);
    }

    /** The same video is set again each time more is known about it */
    public void setVideo(Video video) {
        if (video.videoId == null) {
            return;
        }

        boolean isNew = !video.videoId.equals(mVideoId);
        mVideoId = video.videoId;

        if (isNew) {
            removeCallbacks(mHide);
            animate().cancel();
            setAlpha(1);
            setVisibility(VISIBLE);
            mPicture.setImageDrawable(null);
            ModernUi.loadPicture(mPicture, video);
        }

        if (getVisibility() == VISIBLE) {
            mTitle.setText(video.getTitleFull());
            mChannel.setText(ModernUi.getChannel(video));
        }
    }

    /** Not with the controls, which have the same title, or behind the panel */
    public void showTitle(boolean show) {
        mTexts.setVisibility(show ? VISIBLE : INVISIBLE);
    }

    public void hide() {
        removeCallbacks(mHide);
        if (getVisibility() == VISIBLE) {
            animate().alpha(0).setDuration(FADE_MS).withEndAction(() -> {
                setVisibility(GONE);
                mPicture.setImageDrawable(null); // free the memory
            });
        }
    }

    @Override
    public void onRenderedFirstFrame() {
        hide();
    }

    @Override
    public void onPlayerStateChanged(boolean playWhenReady, int playbackState) {
        if (playbackState == Player.STATE_READY && getVisibility() == VISIBLE) {
            removeCallbacks(mHide);
            postDelayed(mHide, SOUND_ONLY_MS);
        }
    }
}
