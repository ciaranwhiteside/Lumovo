package com.liskovsoft.smartyoutubetv2.tv.ui.widgets.complexcardview;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.text.Layout;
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

    /**
     * A long title gets a third line. The card has space for it.
     */
    private void showWholeTitle(boolean isWhole) {
        TextView title = findViewById(R.id.title_text);
        TextView content = findViewById(R.id.content_text);

        if (title.getMaxLines() < 2 || content.getVisibility() != VISIBLE) {
            return;
        }

        Layout text = title.getLayout();
        isWhole = isWhole && text != null && text.getLineCount() > 1 && text.getEllipsisCount(text.getLineCount() - 1) > 0;
        title.setMaxLines(isWhole ? 3 : 2);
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
            ModernUi.setFont(findViewById(R.id.title_text), selected ? R.font.archivo_bold : R.font.archivo_medium);
            ((TextView) findViewById(R.id.title_text)).setTextColor(selected ? ModernUi.TEXT : ModernUi.TEXT_SOFT);
        }

        if (mIsCardTextAutoScrollEnabled) {
            enableTitleAnimation(selected);
            enableContentAnimation(selected);
        } else if (mFocusRing != null && !selected) {
            showWholeTitle(false);
        } else if (mFocusRing != null) {
            post(() -> { // when the bold text has been laid out
                if (isSelected()) {
                    showWholeTitle(true);
                }
            });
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
     * The New look: a ring around the picture, plain text below. Call after the text has been set up.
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
        titleView.setTextSize(16);
        contentView.setTextSize(14);
        titleView.setIncludeFontPadding(false);
        contentView.setIncludeFontPadding(false);
        titleView.setTextColor(ModernUi.TEXT_SOFT);
        contentView.setTextColor(ModernUi.TEXT_SOFT);

        // Short titles leave the free space below the text instead of between the title and the content
        infoField.measure(0, 0);
        int extra = contentView.getVisibility() == VISIBLE ? titleView.getLineHeight() : 0; // see showWholeTitle
        infoField.setMinimumHeight(infoField.getMeasuredHeight() + extra); // all cards keep the same height
        titleView.setMinLines(0);
        contentView.setMinLines(0);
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
            ModernUi.fitWords(findViewById(R.id.title_text), isNarrow ? 13 : 16, textWidth);
            ModernUi.fitWords(findViewById(R.id.content_text), isNarrow ? 12 : 14, textWidth);
        }
    }
}
