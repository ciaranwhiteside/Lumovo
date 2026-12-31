package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import android.graphics.Canvas;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.leanback.widget.ItemBridgeAdapter;
import androidx.leanback.widget.ListRow;
import androidx.leanback.widget.OnChildViewHolderSelectedListener;
import androidx.leanback.widget.VerticalGridView;
import androidx.recyclerview.widget.RecyclerView;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.adapter.VideoGroupObjectAdapter;

/**
 * The line below the last videos of a list, when nothing more is coming. While more load there are {@link MoreCards}.<br/>
 * It's only drawn: as an item of the list it could take the focus and would move the places of the others.
 */
public class EndNote extends RecyclerView.ItemDecoration {
    /** Asked again and again */
    public interface Source {
        /**
         * @return null while the list may be incomplete: it loads or that has failed
         */
        @Nullable
        String getText();
    }

    private static final int GAP = 28;
    private static final int FADE_MS = 220;
    private final Source mSource;
    private final OnChildViewHolderSelectedListener mAnnouncer = new OnChildViewHolderSelectedListener() {
        @Override
        public void onChildViewHolderSelectedAndPositioned(RecyclerView parent, RecyclerView.ViewHolder child, int position, int subposition) {
            announce();
        }
    };
    @Nullable
    private VerticalGridView mList;
    TextView mView;
    private long mShownMs;
    private boolean mIsAnnounced;

    public EndNote(Source source) {
        mSource = source;
    }

    /**
     * There is a new list, or something has been loaded, or not
     * @param list null if this screen has nothing to end, e.g. an error
     */
    public void update(@Nullable VerticalGridView list) {
        if (list == mList) {
            if (list != null) {
                list.invalidate();
                list.post(this::announce);
            }
            return;
        }

        if (mList != null) {
            mList.removeItemDecoration(this);
            mList.removeOnChildViewHolderSelectedListener(mAnnouncer);
        }

        mList = list;
        mShownMs = 0;
        mIsAnnounced = false;

        if (list != null) {
            mView = ModernUi.createText(list.getContext(), R.font.archivo_medium, 16, 1);
            mView.setLayoutParams(new ViewGroup.LayoutParams(0, 0)); // it has no parent, but another text needs them
            mView.setTextColor(ModernUi.TEXT_SOFT);
            mView.setTextAlignment(View.TEXT_ALIGNMENT_CENTER);
            if (list.getId() == R.id.browse_grid) { // as wide as its cards, the text isn't
                ((ViewGroup) list.getParent()).setClipChildren(false);
            }
            list.addItemDecoration(this);
            list.addOnChildViewHolderSelectedListener(mAnnouncer);
        }
    }

    private void announce() {
        View last = mList != null ? findLast(mList) : null;
        View selected = last != null ? mList.getLayoutManager().findViewByPosition(mList.getSelectedPosition()) : null;
        boolean isLastLine = selected != null && selected.getBottom() > last.getTop() + last.getHeight() / 2; // cards of a line differ a bit
        String text = isLastLine ? getText(last) : null;

        if (text != null && !mIsAnnounced && mList.hasFocus()) {
            mList.announceForAccessibility(text);
        }

        mIsAnnounced = text != null && (mIsAnnounced || mList.hasFocus());
    }

    @Override
    public void onDrawOver(@NonNull Canvas canvas, @NonNull RecyclerView list, @NonNull RecyclerView.State state) {
        View last = findLast(list);
        String text = last != null ? getText(last) : null;

        if (text == null) {
            mShownMs = 0;
            return;
        }

        if (mShownMs == 0) {
            mShownMs = SystemClock.uptimeMillis();
        }

        int bottom = 0;
        for (int i = 0; i < list.getChildCount(); i++) { // the cards of a line differ
            bottom = Math.max(bottom, list.getChildAt(i).getBottom());
        }

        if (!text.contentEquals(mView.getText())) {
            mView.setText(text);
        }
        int side = list.getResources().getDimensionPixelSize(R.dimen.modern_side);
        int width = ((View) list.getParent()).getWidth() - side * 2;
        mView.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY), View.MeasureSpec.UNSPECIFIED);
        mView.layout(0, 0, width, mView.getMeasuredHeight());

        float fade = Math.min(1, (SystemClock.uptimeMillis() - mShownMs) / (float) FADE_MS);
        canvas.save();
        canvas.translate(side - list.getLeft(), bottom + ModernUi.dp(list.getContext(), GAP));
        canvas.saveLayerAlpha(0, 0, width, mView.getHeight(), (int) (255 * fade));
        mView.draw(canvas);
        canvas.restore();
        canvas.restore();

        if (fade < 1) {
            list.postInvalidateOnAnimation();
        }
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
        RecyclerView.ViewHolder holder = mList != null ? mList.getChildViewHolder(last) : null;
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
