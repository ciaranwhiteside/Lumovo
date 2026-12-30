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

import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;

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
    /** Channels that are faster don't need it */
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
    /** Instead of the videos of a channel */
    private final TextView mChannelMessage;
    private boolean mIsSplit;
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

        mChannelMessage = ModernUi.createText(context, R.font.archivo_medium, 18, 3);
        mChannelMessage.setTextAlignment(TEXT_ALIGNMENT_CENTER);
        mChannelMessage.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
        LayoutParams message = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        // Between the first two rows of the videos
        message.topMargin = getResources().getDimensionPixelSize(R.dimen.modern_header_height)
                + ChannelColumns.getVideoSize(context).second + ModernUi.dp(context, 30);
        message.setMarginStart(ChannelColumns.getVideosStart(context));
        message.setMarginEnd(getResources().getDimensionPixelSize(R.dimen.modern_side));
        addView(mChannelMessage, message);

        mSlow = () -> (mIsSplit ? mChannelMessage : mDetails).setText(R.string.loading_slow);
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
        reset();

        if (section.getType() == BrowseSection.TYPE_ERROR) {
            setVisibility(GONE);
            return;
        }

        String name = getName(getContext(), section);
        int details = getResources().getIdentifier("loading_" + name, "string", getContext().getPackageName());
        mTitle.setText(section.getTitle());
        mDetails.setText(details > 0 ? details : R.string.loading_other);
        setSplit(section.getType() == BrowseSection.TYPE_MULTI_GRID, true);
        mCards.type = section.getType();
        mScene.loop(name, section.getResId());
        setVisibility(VISIBLE); // at once: the tab answers to the remote
        postDelayed(mSlow, SLOW_MS);
    }

    /** The list of the channels is there, but not the videos of the selected one */
    void showChannel() {
        boolean isVisible = getVisibility() == VISIBLE && getAlpha() > 0;
        reset();
        setSplit(true, false);
        mCards.type = BrowseSection.TYPE_MULTI_GRID;
        mScene.loop("channels", 0);
        if (!isVisible) {
            appear(DELAY_MS);
        }
        postDelayed(mSlow, SLOW_MS);
    }

    void showChannelMessage(@StringRes int text) {
        reset();
        mScene.stop();
        setSplit(true, false);
        mCards.setAlpha(0);
        mChannelMessage.setText(text);
        appear(0);
    }

    /** Only the picture of the tab, resting. The text next to it is {@link TabError}. */
    void showPicture(BrowseSection section) {
        boolean isVisible = getVisibility() == VISIBLE && !mIsSplit;
        float alpha = getAlpha();
        reset();
        setSplit(false, false);
        mTexts.setAlpha(0);
        mCards.setAlpha(0);
        if (!isVisible) {
            mScene.loop(getName(getContext(), section), section.getResId());
            appear(0);
        } else {
            setAlpha(alpha);
            animate().alpha(1).setStartDelay(0).setDuration(FADE_MS);
        }
        mScene.pause();
    }

    private void reset() {
        removeCallbacks(mSlow);
        for (View part : new View[] {this, mScene, mTexts, mCards}) {
            part.animate().cancel();
            part.setAlpha(1);
        }
        mChannelMessage.setText("");
    }

    /** The tab of the channels has a list instead of a picture */
    private void setSplit(boolean isSplit, boolean hasList) {
        mIsSplit = isSplit;
        mCards.hasList = hasList;
        mScene.setVisibility(isSplit ? INVISIBLE : VISIBLE);
        mTexts.setVisibility(isSplit ? INVISIBLE : VISIBLE);
    }

    private void appear(int delay) {
        setAlpha(0);
        setVisibility(VISIBLE);
        animate().alpha(1).setStartDelay(delay).setDuration(FADE_MS);
    }

    /**
     * @param pictureDelay the picture stays until the one of the first video is there. 0 if there won't be one.
     */
    void hide(int pictureDelay) {
        removeCallbacks(mSlow);
        mChannelMessage.setText("");
        animate().cancel(); // may not have appeared yet
        int fade = pictureDelay > 0 ? FADE_MS : TEXT_FADE_MS;
        mTexts.animate().alpha(0).setDuration(getAlpha() < 1 ? 0 : TEXT_FADE_MS);
        mCards.animate().alpha(0).setDuration(fade);
        mScene.animate().alpha(0).setStartDelay(pictureDelay).setDuration(fade).withEndAction(() -> {
            setVisibility(GONE);
            mScene.stop();
        });
    }

    /** @param time 0 to 1 */
    static int getLight(float time, int place) {
        double wave = Math.cos(2 * Math.PI * (time * 2 - place * .09));
        return Color.argb((int) (28 + 14 * wave), 255, 255, 255);
    }

    @DrawableRes
    static int getIcon(Context context, BrowseSection section) {
        switch (getName(context, section)) {
            case "home": return R.drawable.modern_ic_home;
            case "shorts": return R.drawable.modern_ic_shorts;
            case "trending": return R.drawable.modern_ic_trend;
            case "kids_home": return R.drawable.modern_ic_kids;
            case "sports": return R.drawable.modern_ic_sports;
            case "live": return R.drawable.modern_ic_live;
            case "gaming": return R.drawable.modern_ic_game;
            case "news": return R.drawable.modern_ic_news;
            case "music": return R.drawable.modern_ic_music;
            case "channels": return R.drawable.modern_ic_chan;
            case "blocked_channels": return R.drawable.modern_ic_eye_off;
            case "subscriptions": return R.drawable.modern_ic_subs;
            case "history": return R.drawable.modern_ic_clock;
            case "my_videos": return R.drawable.modern_ic_camera;
            case "notification": return R.drawable.modern_ic_bell;
            case "pin": return R.drawable.modern_ic_pin;
            case "playlist":
            case "queue": return R.drawable.modern_ic_list;
            default: return section.getResId() > 0 ? section.getResId() : R.drawable.modern_ic_play; // added by SmartTube later
        }
    }

    /** The icon of the tab without its prefix */
    static String getName(Context context, BrowseSection section) {
        if (section.getId() == MediaGroup.TYPE_MY_VIDEOS) {
            return "my_videos"; // has the icon of the playlists
        }

        return section.getResId() > 0 ? context.getResources().getResourceEntryName(section.getResId()).replace("icon_", "") : "";
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        removeCallbacks(mSlow);
    }

    private class Cards extends View {
        private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        int type;
        /** Of the channels */
        boolean hasList;
        /** The bottom of the picture */
        int top;

        Cards(Context context) {
            super(context);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            if (getLayoutDirection() == LAYOUT_DIRECTION_RTL) {
                canvas.scale(-1, 1, getWidth() / 2f, 0);
            }

            int margin = getResources().getDimensionPixelSize(R.dimen.modern_card_margin);
            int start = getResources().getDimensionPixelSize(R.dimen.modern_side);
            int gridTop = getResources().getDimensionPixelSize(R.dimen.modern_grid_top);

            if (type == BrowseSection.TYPE_MULTI_GRID) {
                if (hasList) {
                    drawChannels(canvas);
                }
                int header = getResources().getDimensionPixelSize(R.dimen.modern_header_height);
                drawCards(canvas, ChannelColumns.getVideosStart(getContext()), header + gridTop + margin, ChannelColumns.getVideoSize(getContext()), false);
                return;
            }

            boolean isShorts = type == BrowseSection.TYPE_SHORTS_GRID;
            boolean isRow = type == BrowseSection.TYPE_ROW;
            Pair<Integer, Integer> size = GridFragmentHelper.getCardDimensPx(getContext(),
                    isShorts ? R.dimen.shorts_card_width : R.dimen.card_width,
                    isShorts ? R.dimen.shorts_card_height : R.dimen.card_height,
                    MainUIData.instance(getContext()).getVideoGridScale());
            drawCards(canvas, start, top + ModernUi.dp(getContext(), isRow ? 19 : 24), size, isRow);
        }

        private void drawCards(Canvas canvas, int start, int y, Pair<Integer, Integer> size, boolean isRow) {
            int gap = getResources().getDimensionPixelSize(R.dimen.modern_card_margin) * 2;
            int radius = getResources().getDimensionPixelSize(R.dimen.modern_corner_radius);

            for (int row = 0; y < getHeight(); row++) {
                int x = start;
                // Rows continue behind the edge, grids don't
                for (int column = 0; isRow ? x < getWidth() : x + size.first < getWidth() - gap; column++) {
                    setLight(column + row);
                    canvas.drawRoundRect(x, y, x + size.first, y + size.second, radius, radius, mPaint);
                    x += size.first + gap;
                }
                y += size.second + ModernUi.dp(getContext(), isRow ? 132 : type == BrowseSection.TYPE_SHORTS_GRID ? 114 : 98);
            }
        }

        /** Round pictures and names, below the field that filters them */
        private void drawChannels(Canvas canvas) {
            int x = getResources().getDimensionPixelSize(R.dimen.modern_grid_side);
            int width = ChannelColumns.getListWidth(getContext());
            float y = getResources().getDimensionPixelSize(R.dimen.modern_header_height) + getResources().getDimensionPixelSize(R.dimen.modern_grid_top);
            float step = ModernUi.dp(getContext(), ChannelColumns.ROW_DP);
            float height = step - ModernUi.dp(getContext(), ChannelColumns.GAP_DP);
            float gap = ModernUi.dp(getContext(), 7);
            float line = ModernUi.dp(getContext(), 6);

            for (int row = 0; y < getHeight(); row++, y += step) {
                setLight(row);
                if (row == 0 && MainUIData.instance(getContext()).isChannelsFilterEnabled()) {
                    float filter = ModernUi.dp(getContext(), 41);
                    canvas.drawRoundRect(x, y, x + width, y + filter, filter / 2, filter / 2, mPaint);
                    y -= height - filter;
                    continue;
                }
                float text = x + height + gap;
                canvas.drawRoundRect(text, y + height / 2 - line, text + width * (.38f + row * 7 % 5 * .06f), y + height / 2 + line, line, line, mPaint);
                mScene.film(canvas, TabScene.getFilm(row), x + gap, y + gap, x + height - gap, y + height - gap, height, 1.25f, 150);
            }
        }

        /** A light runs over all of them */
        private void setLight(int place) {
            mPaint.setColor(getLight(mScene.mTime, place));
        }
    }
}
