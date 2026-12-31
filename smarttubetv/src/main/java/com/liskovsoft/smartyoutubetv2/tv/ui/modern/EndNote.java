package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Rect;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.leanback.widget.ItemBridgeAdapter;
import androidx.leanback.widget.ListRow;
import androidx.leanback.widget.VerticalGridView;
import androidx.recyclerview.widget.RecyclerView;

import com.liskovsoft.sharedutils.helpers.MessageHelpers;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.CategoryEmptyError;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.adapter.VideoGroupObjectAdapter;

/**
 * Below the last videos of a list, when nothing more is coming: says so and offers what to do next.
 * While more load there are {@link MoreCards}.<br/>
 * It's next to the list and follows it: as an item it would move the places of the others.
 */
@SuppressLint("ViewConstructor")
public class EndNote extends LinearLayout implements ViewTreeObserver.OnPreDrawListener {
    /** Asked again and again */
    public interface Source {
        /**
         * @return null while the list may be incomplete: it loads or that has failed
         */
        @Nullable
        String getText();
    }

    private static final int GAP = 18;
    /** To the edge of the screen, some TVs cut it off */
    private static final int BOTTOM = 27;
    private static final int MOVE_MS = 220;
    private final Source mSource;
    private final TextView mText;
    private final TextView mButton;
    @Nullable
    private VerticalGridView mList;

    /**
     * @param action the list has the focus again and is at its start
     */
    public EndNote(Context context, Source source, @StringRes int buttonResId, @DrawableRes int iconResId, Runnable action) {
        super(context);
        mSource = source;
        setGravity(Gravity.CENTER_VERTICAL);
        setClipChildren(false);
        setVisibility(INVISIBLE);

        mText = ModernUi.createText(context, R.font.archivo_medium, 16, 1);
        mText.setTextColor(ModernUi.TEXT_SOFT);
        LayoutParams params = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, 1); // a long name leaves space for the button
        params.setMarginEnd(ModernUi.dp(context, 20));
        addView(mText, params);

        mButton = new TextView(context);
        mButton.setText(buttonResId);
        ModernUi.styleButton(mButton, iconResId);
        mButton.setMaxLines(1);
        mButton.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus || !focusOnLastLine()) {
                moveList(hasFocus);
            }
        });
        mButton.setOnClickListener(v -> {
            if (CategoryEmptyError.isDisconnected(context)) { // keep the videos
                MessageHelpers.showMessage(context, R.string.error_offline);
                return;
            }
            mList.setSelectedPosition(0);
            mList.requestFocus();
            action.run();
        });
        addView(mButton, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
    }

    /**
     * There is a new list, or something has been loaded, or not
     * @param list null if this screen has nothing to end, e.g. an error
     */
    public void update(@Nullable VerticalGridView list) {
        if (list != null && list.getParent() == null) {
            list = null; // not on the screen yet
        }

        if (list == mList) {
            if (list != null) {
                list.invalidate(); // calls onPreDraw
            }
            return;
        }

        if (mList != null) {
            mList.animate().cancel();
            mList.setTranslationY(0);
            mList.setClipBounds(null);
        }
        if (getParent() != null) {
            ((ViewGroup) getParent()).removeView(this);
        }

        mList = list;
        setVisibility(INVISIBLE);

        if (list != null) {
            FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
            int side = getResources().getDimensionPixelSize(R.dimen.modern_side);
            params.setMargins(side, 0, side, 0);
            ((ViewGroup) list.getParent()).addView(this, params);
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        getViewTreeObserver().addOnPreDrawListener(this);
    }

    @Override
    protected void onDetachedFromWindow() {
        getViewTreeObserver().removeOnPreDrawListener(this);
        super.onDetachedFromWindow();
    }

    /** The list may have been scrolled, changed or moved */
    @Override
    public boolean onPreDraw() {
        float offset = mList != null ? mList.getTranslationY() : 0;
        if (mList != null) { // moved up it must not cover what is above it, also on its way back without an end
            mList.setClipBounds(offset < 0 ? new Rect(-mList.getWidth(), Math.round(-offset), mList.getWidth() * 2, mList.getHeight() * 2) : null);
        }

        View last = mList != null ? findLast(mList) : null;
        String text = last != null ? getText(last) : null;

        if (text == null) {
            if (hasFocus()) {
                mList.requestFocus();
            }
            setVisibility(INVISIBLE);
            return true;
        }

        if (!text.contentEquals(mText.getText())) {
            mText.setText(text);
            mButton.setContentDescription(text + ". " + mButton.getText());
        }

        int bottom = 0;
        for (int i = 0; i < mList.getChildCount(); i++) { // the cards of a line differ
            bottom = Math.max(bottom, mList.getChildAt(i).getBottom());
        }
        int top = mList.getTop() + Math.round(offset) + bottom + ModernUi.dp(getContext(), GAP);
        offsetTopAndBottom(top - getTop()); // the search for the next focus ignores a translation

        if (getVisibility() != VISIBLE) {
            setVisibility(VISIBLE);
            setAlpha(0);
            animate().alpha(1).setDuration(MOVE_MS);
        }

        return true;
    }

    /**
     * If the last line of a grid isn't full, Down goes from the line above it to the button
     * @return false if the last line had the focus
     */
    private boolean focusOnLastLine() {
        View last = mList != null ? findLast(mList) : null;
        View selected = last != null ? mList.getLayoutManager().findViewByPosition(mList.getSelectedPosition()) : null;

        if (selected == null || selected.getBottom() > last.getTop() + last.getHeight() / 2) { // the cards of a line differ a bit
            return false;
        }

        mList.setSelectedPositionSmooth(mList.getAdapter().getItemCount() - 1);
        mList.requestFocus();
        return true;
    }

    /** The last videos may leave too little space for the button */
    private void moveList(boolean hasFocus) {
        if (mList == null) {
            return;
        }

        int[] place = new int[2];
        getLocationInWindow(place);
        float bottom = place[1] - mList.getTranslationY() + getHeight() + ModernUi.dp(getContext(), BOTTOM);
        mList.animate().translationY(hasFocus ? Math.min(0, getRootView().getHeight() - bottom) : 0).setDuration(MOVE_MS);
    }

    @Override
    public View focusSearch(View focused, int direction) {
        return direction == FOCUS_UP ? mList : focused;
    }

    /**
     * @return null if it isn't on the screen
     */
    @Nullable
    private static View findLast(RecyclerView list) {
        for (int i = list.getChildCount() - 1; i >= 0; i--) {
            int position = list.getChildAdapterPosition(list.getChildAt(i));
            if (position != RecyclerView.NO_POSITION && position == list.getAdapter().getItemCount() - 1) {
                return list.getChildAt(i);
            }
        }

        return null;
    }

    @Nullable
    private String getText(View last) {
        RecyclerView.ViewHolder holder = mList.getChildViewHolder(last);
        return holder instanceof ItemBridgeAdapter.ViewHolder && isEnd(((ItemBridgeAdapter.ViewHolder) holder).getItem()) ? mSource.getText() : null;
    }

    /**
     * @param last a row of videos, or a video of a grid
     */
    static boolean isEnd(@Nullable Object last) {
        if (last instanceof ListRow) { // continues sideways, a next row would be there
            return ((ListRow) last).getAdapter() instanceof VideoGroupObjectAdapter;
        }

        VideoGroup group = last instanceof Video ? ((Video) last).getGroup() : null;
        return group != null && group.isEnd();
    }
}
