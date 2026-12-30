package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Shader;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;
import androidx.leanback.widget.ImageCardView;

import com.google.android.exoplayer2.Player;
import com.google.android.exoplayer2.SimpleExoPlayer;
import com.google.android.exoplayer2.video.VideoListener;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * The picture and the title until the first frame of a new video. The picture grows from where it was clicked.
 */
public class LoadingScreen extends FrameLayout implements VideoListener, Player.EventListener {
    private static final int FADE_MS = 250;
    private static final int DIM = 0x26000000;
    /** The sound may be ready before the picture. Without a picture there is no first frame. */
    private static final int SOUND_ONLY_MS = 700;
    private static final int GROW_MS = 420;
    private static final int DRIFT_MS = 15_000;
    private static final float DRIFT = 1.06f;
    private static final int SLOW_MS = 8_000;
    private static final int SPINNER_DELAY_MS = 500;
    private static final int ORIGIN_MS = 3_000;
    /** The picture on the last screen */
    @Nullable
    private static Rect sOrigin;
    private static long sOriginMs;
    private final Runnable mHide = this::hide;
    private final Runnable mSlow;
    private final View mSpinner;
    private final View mShade;
    private final Line mLine;
    private float mRadius;
    /** The picture is wider than a portrait that was clicked */
    private float mInset;
    private final ImageView mPicture;
    /** Behind a video that is narrower than the screen */
    private final ImageView mSides;
    private final LinearLayout mTexts;
    private final TextView mTitle;
    private final TextView mChannel;
    private Video mVideo;
    private boolean mHasSides;

    /** @param spinner of the player. Not needed together with the line. */
    public LoadingScreen(Context context, View spinner) {
        super(context);

        mSpinner = spinner;
        mPicture = new ImageView(context);
        mPicture.setScaleType(ImageView.ScaleType.CENTER_CROP);
        mPicture.setColorFilter(DIM);
        mPicture.setPivotX(0);
        mPicture.setPivotY(0);
        mPicture.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect((int) mInset, 0, view.getWidth() - (int) mInset, view.getHeight(), mRadius);
            }
        });
        addView(mPicture, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        mSides = new ImageView(context);
        mSides.setScaleType(ImageView.ScaleType.CENTER_CROP);
        mSides.setColorFilter(DIM);

        mShade = new View(context);
        mShade.setBackground(ModernUi.createShade(context));
        addView(mShade, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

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
        params.bottomMargin = ModernUi.dp(context, 64);
        addView(mTexts, params);

        mLine = new Line(context);
        LayoutParams line = new LayoutParams(LayoutParams.MATCH_PARENT, ModernUi.dp(context, 4), Gravity.BOTTOM);
        line.setMarginStart(ModernUi.dp(context, 48));
        line.setMarginEnd(ModernUi.dp(context, 48));
        line.bottomMargin = ModernUi.dp(context, 40);
        addView(mLine, line);

        mChannel.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
        mSlow = () -> mChannel.setText(R.string.loading_slow);

        setVisibility(GONE);
    }

    /** Called before the next screen opens */
    public static void setOrigin(Activity activity) {
        View picture = activity.findViewById(R.id.home_stage);
        int[] place = new int[2];
        float scale = 1; // the selected card is larger

        if (picture != null) {
            picture.getLocationInWindow(place);
        }

        if (picture == null || !picture.isShown() || picture.getAlpha() < 1 || place[1] < 0) {
            View focused = activity.getCurrentFocus();
            scale = focused != null ? focused.getScaleX() : 1;
            picture = focused instanceof ImageCardView ? ((ImageCardView) focused).getMainImageView() : null;
        }

        sOrigin = null;
        if (picture != null && picture.getHeight() > 0) {
            picture.getLocationInWindow(place);
            sOrigin = new Rect(place[0], place[1], place[0] + Math.round(picture.getWidth() * scale), place[1] + Math.round(picture.getHeight() * scale));
            sOriginMs = SystemClock.uptimeMillis();
        }
    }

    /** Below the subtitles and the controls */
    public void attach(ViewGroup root) {
        int surface = root.indexOfChild(root.findViewById(R.id.surface_root));
        root.addView(this, surface + 1, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        root.addView(mSides, surface, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    public void setPlayer(SimpleExoPlayer player) {
        mVideo = null; // the same video starts again, e.g. on return from its channel
        player.addVideoListener(this);
        player.addListener(this);
    }

    /** The same video is set again each time more is known about it */
    public void setVideo(Video video) {
        if (video.videoId == null) {
            return;
        }

        boolean isNew = mVideo == null || !video.videoId.equals(mVideo.videoId);
        mVideo = video;

        if (isNew) {
            removeCallbacks(mHide);
            removeCallbacks(mSlow);
            postDelayed(mSlow, SLOW_MS);
            animate().cancel();
            setAlpha(1);
            setVisibility(VISIBLE);
            setBackground(new ToneBackground());
            mPicture.setImageDrawable(null);
            ModernUi.loadPicture(mPicture, video, hasBlur());
            ModernUi.loadBlur(mSides, null);
            movePicture();
            mTitle.setText(null);
            mLine.start();
            updateSpinner();
        }

        // A longer title that arrives later would only distract
        if (getVisibility() == VISIBLE && mTitle.length() == 0) {
            mTitle.setText(video.getTitleFull());
            mChannel.setText(ModernUi.getChannel(video));
        }
    }

    private boolean hasBlur() {
        return ModernUi.hasBlur(getContext(), MainUIData.UI_TWEAK_NO_VIDEO_BLUR);
    }

    private void movePicture() {
        DisplayMetrics screen = getResources().getDisplayMetrics();
        Rect origin = SystemClock.uptimeMillis() - sOriginMs < ORIGIN_MS ? sOrigin : null;
        sOrigin = null;

        for (View part : new View[] {mPicture, mShade, mTexts, mLine}) {
            part.animate().cancel();
            part.setAlpha(1);
        }

        if (origin == null) {
            place(1, 0, 0);
            drift();
            return;
        }

        float scale = origin.height() / (float) screen.heightPixels; // a portrait is in the middle of the picture
        float radius = ModernUi.dp(getContext(), 16) / scale;
        place(scale, origin.exactCenterX() - screen.widthPixels * scale / 2, origin.top);
        float inset = Math.max(0, (screen.widthPixels - origin.width() / scale) / 2);
        mRadius = radius;
        mInset = inset;
        mPicture.setClipToOutline(true);
        mPicture.invalidateOutline();
        mPicture.animate().scaleX(1).scaleY(1).translationX(0).translationY(0)
                .setStartDelay(0).setDuration(GROW_MS).setInterpolator(new DecelerateInterpolator(2))
                .setUpdateListener(animation -> {
                    mRadius = radius * (1 - animation.getAnimatedFraction());
                    mInset = inset * (1 - animation.getAnimatedFraction());
                    mPicture.invalidateOutline();
                })
                .withEndAction(this::drift);

        for (View part : new View[] {mShade, mTexts, mLine}) {
            part.setAlpha(0);
            part.animate().alpha(1).setStartDelay(GROW_MS / 2).setDuration(FADE_MS);
        }
    }

    private void place(float scale, float x, float y) {
        mPicture.setScaleX(scale);
        mPicture.setScaleY(scale);
        mPicture.setTranslationX(x);
        mPicture.setTranslationY(y);
    }

    /** Slowly closer, so a longer wait doesn't look like a frozen app */
    private void drift() {
        DisplayMetrics screen = getResources().getDisplayMetrics();
        mPicture.setClipToOutline(false);
        mPicture.animate().scaleX(DRIFT).scaleY(DRIFT)
                .translationX(screen.widthPixels * (1 - DRIFT) / 2).translationY(screen.heightPixels * (1 - DRIFT) / 2)
                .setStartDelay(0).setDuration(DRIFT_MS).setInterpolator(new LinearInterpolator()).setUpdateListener(null);
    }

    /** Not with the controls, which have the same title, or behind the panel */
    public void showTitle(boolean show) {
        mTexts.setVisibility(show ? VISIBLE : INVISIBLE);
        mLine.setVisibility(show ? VISIBLE : INVISIBLE);
        updateSpinner();
    }

    /** Only one of them: the line or the spinner */
    private void updateSpinner() {
        boolean hasLine = getVisibility() == VISIBLE && mLine.getVisibility() == VISIBLE;
        mSpinner.animate().cancel();
        if (hasLine) {
            mSpinner.setAlpha(0);
        } else { // the player hides it a moment after the first frame
            mSpinner.animate().alpha(1).setStartDelay(SPINNER_DELAY_MS).setDuration(FADE_MS);
        }
    }

    public void hide() {
        removeCallbacks(mHide);
        removeCallbacks(mSlow);
        if (getVisibility() == VISIBLE) {
            mLine.moveTo(1, FADE_MS);
            animate().alpha(0).setDuration(FADE_MS).withEndAction(() -> {
                setVisibility(GONE);
                mPicture.animate().cancel();
                mPicture.setImageDrawable(null); // free the memory
                mLine.stop();
                updateSpinner();
            });
        }
    }

    @Override
    public void onVideoSizeChanged(int width, int height, int rotation, float pixelRatio) {
        float shape = width * pixelRatio / height;
        mHasSides = shape < 1.7f;
    }

    @Override
    public void onRenderedFirstFrame() {
        ModernUi.loadBlur(mSides, mHasSides && hasBlur() ? mVideo : null);
        hide();
    }

    @Override
    public void onPlayerStateChanged(boolean playWhenReady, int playbackState) {
        if (playbackState == Player.STATE_BUFFERING && getVisibility() == VISIBLE) {
            mLine.moveTo(.95f, Line.STEP_MS); // YouTube has answered
        }

        if (playbackState == Player.STATE_READY && getVisibility() == VISIBLE) {
            removeCallbacks(mHide);
            postDelayed(mHide, SOUND_ONLY_MS);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        removeCallbacks(mSlow);
        mLine.stop();
    }

    /** Moves quickly at first and slower and slower, but never back */
    private static class Line extends View {
        static final int STEP_MS = 9_000;
        private static final int LIGHT_MS = 1_400;
        private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint mLight = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Matrix mMatrix = new Matrix();
        private final ValueAnimator mRun = ValueAnimator.ofFloat(0, 1).setDuration(LIGHT_MS);
        private final float mLightWidth;
        private ValueAnimator mMove;
        private float mProgress;

        Line(Context context) {
            super(context);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            mLightWidth = ModernUi.dp(context, 160);
            mLight.setShader(new LinearGradient(0, 0, mLightWidth, 0, new int[] {0x00FFFFFF, 0xFFFFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP));
            mRun.setRepeatCount(ValueAnimator.INFINITE);
            mRun.setInterpolator(new LinearInterpolator());
            mRun.addUpdateListener(animation -> invalidate());
        }

        void start() {
            mProgress = 0;
            mRun.start();
            moveTo(.6f, STEP_MS);
        }

        void moveTo(float progress, int durationMs) {
            if (mMove != null) {
                mMove.cancel();
            }
            mMove = ValueAnimator.ofFloat(mProgress, Math.max(mProgress, progress)).setDuration(durationMs);
            mMove.setInterpolator(new DecelerateInterpolator(4));
            mMove.addUpdateListener(animation -> {
                mProgress = (float) animation.getAnimatedValue();
                invalidate();
            });
            mMove.start();
        }

        void stop() {
            mRun.cancel();
            if (mMove != null) {
                mMove.cancel();
            }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            if (getLayoutDirection() == LAYOUT_DIRECTION_RTL) {
                canvas.scale(-1, 1, getWidth() / 2f, 0);
            }

            float radius = getHeight() / 2f;
            float end = Math.max(getHeight(), getWidth() * mProgress);
            mPaint.setColor(0x40FFFFFF);
            canvas.drawRoundRect(0, 0, getWidth(), getHeight(), radius, radius, mPaint);
            mPaint.setColor(Tone.current().accent);
            canvas.drawRoundRect(0, 0, end, getHeight(), radius, radius, mPaint);
            if (mRun.isRunning()) { // animations can be turned off
                mMatrix.setTranslate((float) mRun.getAnimatedValue() * (end + mLightWidth) - mLightWidth, 0);
                mLight.getShader().setLocalMatrix(mMatrix);
                canvas.drawRoundRect(0, 0, end, getHeight(), radius, radius, mLight);
            }
        }
    }
}
