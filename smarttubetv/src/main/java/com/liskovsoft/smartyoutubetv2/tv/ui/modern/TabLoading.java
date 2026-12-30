package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.util.Pair;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.GridFragmentHelper;

/**
 * Until the videos of a tab are there: a picture of the tab, what is being loaded, and empty cards.<br/>
 * Everything is where its replacement will be, so nothing jumps.
 */
public class TabLoading extends FrameLayout {
    /** Tabs that are faster don't need it */
    private static final int DELAY_MS = 300;
    private static final int FADE_MS = 220;
    /** Before the new text is readable at the same place */
    private static final int TEXT_FADE_MS = 90;
    private static final int SLOW_MS = 8_000;
    private final TabScene mScene;
    private final LinearLayout mTexts;
    private final TextView mTitle;
    private final TextView mDetails;
    private final Cards mCards;
    private final Runnable mSlow;

    public TabLoading(Context context, AttributeSet attrs) {
        super(context, attrs);

        mCards = new Cards(context);
        addView(mCards, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        mScene = new TabScene(context) {
            @Override
            void onFrame() {
                super.onFrame();
                mCards.invalidate();
            }
        };
        ModernUi.clip(mScene, 16);
        addView(mScene);

        mTexts = new LinearLayout(context);
        mTexts.setOrientation(LinearLayout.VERTICAL);
        mTexts.setGravity(Gravity.CENTER_VERTICAL);
        mTitle = ModernUi.createText(context, R.font.archivo_title, 31, 2);
        mTexts.addView(mTitle);
        mDetails = ModernUi.createText(context, R.font.archivo_regular, 16, 3);
        mDetails.setPadding(0, ModernUi.dp(context, 12), 0, 0);
        mDetails.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
        mTexts.addView(mDetails);
        addView(mTexts);

        mSlow = () -> mDetails.setText(R.string.loading_slow);
    }

    /** The sizes of the picture and of the text next to it */
    void resize(int width, int height, int textWidth) {
        int side = getResources().getDimensionPixelSize(R.dimen.modern_side);
        int top = getResources().getDimensionPixelSize(R.dimen.modern_stage_top);

        LayoutParams scene = new LayoutParams(width, height, Gravity.END);
        scene.topMargin = top;
        scene.setMarginEnd(side);
        mScene.setLayoutParams(scene);

        LayoutParams texts = new LayoutParams(textWidth, height, Gravity.START);
        texts.topMargin = top;
        texts.setMarginStart(side);
        mTexts.setLayoutParams(texts);

        mCards.top = top + height;
    }

    void show(BrowseSection section) {
        removeCallbacks(mSlow);
        for (View part : new View[] {this, mScene, mTexts, mCards}) {
            part.animate().cancel();
            part.setAlpha(1);
        }

        if (section.getType() == BrowseSection.TYPE_ERROR) {
            setVisibility(GONE);
            return;
        }

        String name = getName(section);
        int details = getResources().getIdentifier("loading_" + name, "string", getContext().getPackageName());
        mTitle.setText(section.getTitle());
        mDetails.setText(details > 0 ? details : R.string.loading_other);
        mCards.type = section.getType();
        mScene.loop(name, section.getResId());

        setAlpha(0);
        setVisibility(VISIBLE);
        animate().alpha(1).setStartDelay(DELAY_MS).setDuration(FADE_MS);
        postDelayed(mSlow, SLOW_MS);
    }

    /**
     * @param pictureDelay the picture stays until the one of the first video is there. 0 if there won't be one.
     */
    void hide(int pictureDelay) {
        removeCallbacks(mSlow);
        animate().cancel(); // may not have appeared yet
        int fade = pictureDelay > 0 ? FADE_MS : TEXT_FADE_MS;
        mTexts.animate().alpha(0).setDuration(getAlpha() < 1 ? 0 : TEXT_FADE_MS);
        mCards.animate().alpha(0).setDuration(fade);
        mScene.animate().alpha(0).setStartDelay(pictureDelay).setDuration(fade).withEndAction(() -> {
            setVisibility(GONE);
            mScene.stop();
        });
    }

    /** The icon of the tab without its prefix */
    private String getName(BrowseSection section) {
        if (section.getId() == MediaGroup.TYPE_MY_VIDEOS) {
            return "my_videos"; // has the icon of the playlists
        }

        return section.getResId() > 0 ? getResources().getResourceEntryName(section.getResId()).replace("icon_", "") : "";
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        removeCallbacks(mSlow);
    }

    private class Cards extends View {
        private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        int type;
        /** The bottom of the picture */
        int top;

        Cards(Context context) {
            super(context);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            boolean isShorts = type == BrowseSection.TYPE_SHORTS_GRID;
            boolean isRow = type == BrowseSection.TYPE_ROW;
            Pair<Integer, Integer> size = GridFragmentHelper.getCardDimensPx(getContext(),
                    isShorts ? R.dimen.shorts_card_width : R.dimen.card_width,
                    isShorts ? R.dimen.shorts_card_height : R.dimen.card_height,
                    MainUIData.instance(getContext()).getVideoGridScale());
            int gap = getResources().getDimensionPixelSize(R.dimen.modern_card_margin) * 2;
            int radius = getResources().getDimensionPixelSize(R.dimen.modern_corner_radius);
            int y = top + ModernUi.dp(getContext(), isRow ? 19 : 15);

            if (getLayoutDirection() == LAYOUT_DIRECTION_RTL) {
                canvas.scale(-1, 1, getWidth() / 2f, 0);
            }

            for (int row = 0; y < getHeight(); row++) {
                int x = getResources().getDimensionPixelSize(R.dimen.modern_side);
                // Rows continue behind the edge, grids don't
                for (int column = 0; isRow ? x < getWidth() : x + size.first < getWidth() - gap; column++) {
                    // A light runs over them
                    double wave = Math.cos(2 * Math.PI * (mScene.mTime * 2 - (column + row) * .09));
                    mPaint.setColor(Color.argb((int) (28 + 14 * wave), 255, 255, 255));
                    canvas.drawRoundRect(x, y, x + size.first, y + size.second, radius, radius, mPaint);
                    x += size.first + gap;
                }
                y += size.second + ModernUi.dp(getContext(), isRow ? 103 : 69);
            }
        }
    }
}
