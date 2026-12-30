package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.complexcardview;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.util.AttributeSet;
import android.view.View;
import android.widget.ImageView.ScaleType;
import android.widget.TextView;
import androidx.leanback.widget.ImageCardView;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.modern.ModernUi;
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil;

public class ComplexImageCardView extends ImageCardView {
    private ComplexImageView mComplexImageView;
    private Handler mHandler;
    private boolean mIsCardTextAutoScrollEnabled;
    private boolean mIsBadgeEnabled;
    private GradientDrawable mFocusRing; // the New look only
    private int mTitleHeight;
    private int mContentLines;

    public ComplexImageCardView(Context context) {
        super(context);

        init();
    }

    public ComplexImageCardView(Context context, AttributeSet attrs) {
        super(context, attrs);

        init();
    }

    public ComplexImageCardView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);

        init();
    }

    private void init() {
        mComplexImageView = findViewById(R.id.main_image_wrapper);
        mHandler = new Handler(Looper.getMainLooper());
    }

    private void enableTitleAnimation(boolean enable) {
        enableTextAnimation(findViewById(R.id.title_text), enable);
    }

    private void enableContentAnimation(boolean enable) {
        enableTextAnimation(findViewById(R.id.content_text), enable);
    }

    private void enableTextAnimation(TextView view, boolean enable) {
        if (view == null) {
            return;
        }

        if (enable) {
            Runnable enableMarquee = () -> ViewUtil.enableMarquee(view);

            mHandler.postDelayed(enableMarquee, 1_000);

            view.setTag(enableMarquee);
        } else {
            if (view.getTag() instanceof Runnable) {
                mHandler.removeCallbacks((Runnable) view.getTag());
                view.setTag(null);
            }

            ViewUtil.disableMarquee(view);
        }
    }

    /**
     * Sets the badge text.
     */
    public void setBadgeText(String text) {
        if (mIsBadgeEnabled) {
            mComplexImageView.setBadgeText(text);
        }
    }

    public void setBadgeColor(int color) {
        mComplexImageView.setBadgeColor(color);
    }

    /**
     * Sets the progress.
     */
    public void setProgress(int percent) {
        mComplexImageView.setProgress(percent);
    }

    @Override
    public void setSelected(boolean selected) {
        super.setSelected(selected);

        if (mFocusRing != null) {
            ((TextView) findViewById(R.id.title_text)).setTextColor(selected ? ModernUi.TEXT : ModernUi.TEXT_SOFT);
        }

        if (mIsCardTextAutoScrollEnabled) {
            enableTitleAnimation(selected);
            enableContentAnimation(selected);
        }

        enableVideoPreview(selected);
    }

    @Override
    public boolean performClick() {
        mComplexImageView.stopPlayback(true);

        return super.performClick();
    }

    @Override
    public boolean performLongClick() {
        mComplexImageView.stopPlayback(true);

        return super.performLongClick();
    }

    private void enableVideoPreview(boolean selected) {
        if (selected) {
            mComplexImageView.startPlayback();
        } else {
            mComplexImageView.stopPlayback();
        }
    }

    public void setPreview(Video video) {
        mComplexImageView.setPreview(video);
    }

    public void setMute(boolean muted) {
        mComplexImageView.setMute(muted);
    }

    public void setTitleLinesNum(int lines) {
        TextView titleView = findViewById(R.id.title_text);

        if (titleView == null || lines <= 0) {
            return;
        }

        titleView.setMaxLines(lines);
        titleView.setLines(lines);
    }

    public void setContentLinesNum(int lines) {
        TextView contentView = findViewById(R.id.content_text);

        if (contentView == null || lines <= 0) {
            return;
        }

        contentView.setMaxLines(lines);
        contentView.setLines(lines);
    }

    /**
     * The New look: larger with a ring around the picture when selected, plain text below. Call after the text has been set up.
     */
    public void applyModernLook() {
        TextView titleView = findViewById(R.id.title_text);
        TextView contentView = findViewById(R.id.content_text);
        View infoField = findViewById(R.id.info_field);

        if (titleView == null || contentView == null || infoField == null) {
            return;
        }

        int margin = getResources().getDimensionPixelSize(R.dimen.modern_card_margin);
        setPadding(margin, margin, margin, margin);
        setBackgroundColor(Color.TRANSPARENT);
        mFocusRing = ModernUi.createShape(getContext(), Color.TRANSPARENT, 16);
        mFocusRing.setStroke(margin / 2, Color.WHITE);
        setForeground(null); // a square flash when pressed

        ModernUi.setFont(titleView, R.font.archivo_medium);
        ModernUi.setFont(contentView, R.font.archivo_regular);
        titleView.setTextSize(15);
        contentView.setTextSize(14);
        titleView.setIncludeFontPadding(false);
        contentView.setIncludeFontPadding(false);
        titleView.setTextColor(ModernUi.TEXT_SOFT);
        contentView.setTextColor(ModernUi.TEXT_SOFT);

        mContentLines = contentView.getMaxLines();
        contentView.setLines(1); // a long title uses the place of the second one

        // Short titles leave the free space below the text instead of between the title and the content
        infoField.measure(0, 0);
        infoField.setMinimumHeight(infoField.getMeasuredHeight()); // all cards keep the same height
        mTitleHeight = titleView.getMeasuredHeight();
        titleView.setMinLines(0);
        contentView.setMinLines(0);
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);

        if (mFocusRing != null) { // grow around the picture: below the text is more space than above
            setPivotX(getWidth() / 2f);
            setPivotY(getPaddingTop() + mComplexImageView.getHeight() / 2f);
        }
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        super.dispatchDraw(canvas);

        if (mFocusRing != null && isSelected()) {
            mFocusRing.setBounds(0, 0, getWidth(), getPaddingTop() + mComplexImageView.getHeight() + getPaddingTop());
            mFocusRing.draw(canvas);
        }
    }

    public void enableBadge(boolean enabled) {
        mIsBadgeEnabled = enabled;
    }

    public void enableTextAutoScroll(boolean enabled) {
        mIsCardTextAutoScrollEnabled = enabled;
    }

    public void setTextScrollSpeed(float speed) {
        ViewUtil.setTextScrollSpeed(findViewById(R.id.title_text), speed);
        ViewUtil.setTextScrollSpeed(findViewById(R.id.content_text), speed);
    }

    public void enableTitle(boolean enabled) {
        ViewUtil.enableView(findViewById(R.id.title_text), enabled);
    }

    public void enableContent(boolean enabled) {
        ViewUtil.enableView(findViewById(R.id.content_text), enabled);
    }

    /**
     * Enables or disables adjustment of view bounds on the main image.
     */
    @Override
    public void setMainImageAdjustViewBounds(boolean adjustViewBounds) {
        super.setMainImageAdjustViewBounds(adjustViewBounds);
        mComplexImageView.setMainImageAdjustViewBounds(adjustViewBounds);
    }

    /**
     * Sets the ScaleType of the main image.
     */
    @Override
    public void setMainImageScaleType(ScaleType scaleType) {
        super.setMainImageScaleType(scaleType);
        mComplexImageView.setMainImageScaleType(scaleType);
    }

    /**
     * Sets the layout dimensions of the ImageView.
     */
    @Override
    public void setMainImageDimensions(int width, int height) {
        super.setMainImageDimensions(width, height);
        mComplexImageView.setMainImageDimensions(width, height);

        if (mFocusRing != null) {
            View info = findViewById(R.id.info_field);
            int textWidth = width - info.getPaddingLeft() - info.getPaddingRight() - getPaddingLeft() - getPaddingRight(); // see BaseCardView
            boolean isNarrow = textWidth < ModernUi.dp(getContext(), 110); // Shorts
            TextView title = findViewById(R.id.title_text);
            TextView content = findViewById(R.id.content_text);
            ModernUi.fitWords(title, isNarrow ? 13 : 15, textWidth);
            ModernUi.fitWords(content, isNarrow ? 12 : 14, textWidth);
            if (title.getMaxLines() > 1) { // the whole title
                float size = title.getTextSize() / getResources().getDisplayMetrics().scaledDensity;
                ModernUi.fitText(title, textWidth, mTitleHeight, size, size * .93f, size * .87f, size * .8f);
                content.setMaxLines(title.getMeasuredHeight() + content.getLineHeight() > mTitleHeight ? 1 : mContentLines);
            }
        }
    }
}
