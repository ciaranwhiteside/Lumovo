package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import android.animation.ValueAnimator;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.util.Pair;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.animation.LinearInterpolator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.leanback.widget.ImageCardView;
import androidx.leanback.widget.VerticalGridView;
import androidx.recyclerview.widget.RecyclerView;

import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.GridFragmentHelper;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.misc.ProgressBarManager;

import java.util.ArrayList;
import java.util.List;

/**
 * Empty cards after the last video while the next ones load, at the places where they will appear.<br/>
 * On a screen without videos they fill the place below the search field.
 */
public class MoreCards extends Drawable {
    private static final int DELAY_MS = 300;
    private static final int FADE_MS = 220;
    private final ProgressBarManager mSpinner;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final ValueAnimator mAnimator = ValueAnimator.ofFloat(0, 1).setDuration(TabScene.LOOP_MS);
    @Nullable
    private RecyclerView mList;

    public MoreCards(ProgressBarManager spinner) {
        mSpinner = spinner;
        mAnimator.setRepeatCount(ValueAnimator.INFINITE);
        mAnimator.setInterpolator(new LinearInterpolator());
        mAnimator.addUpdateListener(animation -> {
            if (mList != null && mList.isAttachedToWindow()) {
                mList.invalidate();
            } else {
                hide(); // the screen was closed
            }
        });
    }

    public void show(@Nullable View root) {
        mHandler.removeCallbacksAndMessages(null);
        mHandler.postDelayed(() -> { // a list that starts from scratch is empty by now
            View card = root != null ? findCard(root) : null;

            if (card != null) {
                start(getList(root.findFocus(), card));
            } else if (root != null && findGrid(root) != null) {
                start(findGrid(root));
            } else {
                mSpinner.show();
            }
        }, DELAY_MS);
    }

    public void hide() {
        mHandler.removeCallbacksAndMessages(null);
        mSpinner.hide();
        start(null);
    }

    private void start(@Nullable RecyclerView list) {
        if (list == mList) {
            return;
        }

        if (mList != null) {
            mList.getOverlay().remove(this);
        }

        mList = list;

        if (list != null) {
            list.getOverlay().add(this); // unlike a decoration it's allowed during a layout
            mAnimator.start();
        } else {
            mAnimator.cancel();
        }
    }

    /**
     * @return the list with the focus. Without it only a grid, because nobody knows which one of the rows continues.
     */
    @Nullable
    private static RecyclerView getList(@Nullable View focused, View card) {
        RecyclerView list = focused instanceof ImageCardView ? findList(focused) : findList(card);
        return focused instanceof ImageCardView || list instanceof VerticalGridView ? list : null;
    }

    @Nullable
    private static RecyclerView findList(View card) {
        ViewParent parent = card.getParent();
        while (parent != null && !(parent instanceof RecyclerView)) {
            parent = parent.getParent();
        }
        return (RecyclerView) parent;
    }

    /** The list of all rows, or of all cards */
    @Nullable
    private static VerticalGridView findGrid(View view) {
        if (view instanceof VerticalGridView) {
            return view.isShown() && view.getHeight() > 0 ? (VerticalGridView) view : null;
        }

        if (view instanceof ViewGroup) {
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
                VerticalGridView grid = findGrid(((ViewGroup) view).getChildAt(i));
                if (grid != null) {
                    return grid;
                }
            }
        }

        return null;
    }

    @Nullable
    private static View findCard(View view) {
        if (view instanceof ImageCardView) {
            return view;
        }

        if (view instanceof ViewGroup) {
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
                View card = findCard(((ViewGroup) view).getChildAt(i));
                if (card != null) {
                    return card;
                }
            }
        }

        return null;
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        RecyclerView list = mList;

        if (list == null || list.getAdapter() == null) {
            return;
        }

        Rect last = null;
        int start = Integer.MAX_VALUE;
        int height = 0;
        List<Rect> pictures = new ArrayList<>();

        int bottom = 0;

        for (int i = 0; i < list.getChildCount(); i++) {
            View child = list.getChildAt(i);
            bottom = Math.max(bottom, child.getBottom());

            if (!(child instanceof ImageCardView)) {
                continue;
            }

            View picture = ((ImageCardView) child).getMainImageView();
            Rect place = new Rect(0, 0, picture.getWidth(), picture.getHeight());
            list.offsetDescendantRectToMyCoords(picture, place);
            if (isRtl(list)) {
                place.set(list.getWidth() - place.right, place.top, list.getWidth() - place.left, place.bottom);
            }
            pictures.add(place);
            start = Math.min(start, place.left);

            if (list.getChildAdapterPosition(child) == list.getAdapter().getItemCount() - 1) {
                last = place;
                height = child.getHeight();
            }
        }

        boolean isEmpty = list instanceof VerticalGridView && pictures.isEmpty();
        boolean hasRows = isEmpty && list.getId() != R.id.browse_grid;

        if (isEmpty) {
            Pair<Integer, Integer> size = GridFragmentHelper.getCardDimensPx(list.getContext(), R.dimen.card_width, R.dimen.card_height,
                    MainUIData.instance(list.getContext()).getVideoGridScale());
            start = list.getResources().getDimensionPixelSize(R.dimen.modern_side);
            last = new Rect(0, 0, size.first, size.second); // before the first one
            last.offsetTo(start - size.first - list.getResources().getDimensionPixelSize(R.dimen.modern_card_margin) * 2,
                    hasRows ? bottom + ModernUi.dp(list.getContext(), 34) : list.getPaddingTop());
            height = size.second + ModernUi.dp(list.getContext(), hasRows ? 156 : 122);
        }

        if (last == null || last.isEmpty()) {
            return; // not scrolled to the end
        }

        int rowHeight = list instanceof VerticalGridView ? getRowHeight(last, pictures, height) : 0;
        int gap = list.getResources().getDimensionPixelSize(R.dimen.modern_card_margin) * 2;
        int radius = list.getResources().getDimensionPixelSize(R.dimen.modern_corner_radius);
        float fade = mAnimator.isRunning() ? Math.min(1, mAnimator.getCurrentPlayTime() / (float) FADE_MS) : 1; // may be turned off

        canvas.save();
        if (isRtl(list)) {
            canvas.scale(-1, 1, list.getWidth() / 2f, 0);
        }
        List<Rect> places = getPlaces(last, start, list.getWidth() + (hasRows ? last.width() : rowHeight > 0 ? -list.getPaddingEnd() : 0), list.getHeight(), gap, rowHeight);
        for (int i = 0; i < places.size(); i++) {
            Rect place = places.get(i);
            mPaint.setColor(TabLoading.getLight((float) mAnimator.getAnimatedValue(), i));
            mPaint.setAlpha((int) (mPaint.getAlpha() * fade));
            canvas.drawRoundRect(place.left, place.top, place.right, place.bottom, radius, radius, mPaint);
        }
        canvas.restore();
    }

    /**
     * @param height if there is no other row
     */
    static int getRowHeight(Rect last, List<Rect> places, int height) {
        int previousTop = Integer.MIN_VALUE;

        for (Rect place : places) {
            if (place.bottom <= last.top) { // the focused one of the same row may be a bit higher
                previousTop = Math.max(previousTop, place.top);
            }
        }

        return previousTop != Integer.MIN_VALUE ? last.top - previousTop : height;
    }

    /**
     * @param rowHeight 0 for a single row, which continues behind the edge
     */
    static List<Rect> getPlaces(Rect last, int start, int end, int bottom, int gap, int rowHeight) {
        List<Rect> result = new ArrayList<>();
        Rect place = new Rect(last);
        place.offset(last.width() + gap, 0);

        while (rowHeight > 0 ? place.top < bottom : place.left < end) {
            if (rowHeight > 0 && place.right > end) {
                place.offsetTo(start, place.top + rowHeight);
                if (place.right > end) {
                    break;
                }
                continue;
            }
            result.add(new Rect(place));
            place.offset(place.width() + gap, 0);
        }

        return result;
    }

    @Override
    public void setAlpha(int alpha) {
        // NOP
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter filter) {
        // NOP
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }

    private static boolean isRtl(View view) {
        return view.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
    }
}
