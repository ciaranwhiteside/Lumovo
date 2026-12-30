package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.leanback.widget.ArrayObjectAdapter;
import androidx.leanback.widget.HeaderItem;
import androidx.leanback.widget.ListRow;
import androidx.leanback.widget.ObjectAdapter;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.liskovsoft.sharedutils.helpers.KeyHelpers;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.adapter.VideoGroupObjectAdapter;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Shows rows of videos as one vertical list: titles, videos and "Show more" after the groups that can be continued.<br/>
 * The last group is continued while scrolling.
 */
class VideoListAdapter extends RecyclerView.Adapter<VideoListAdapter.Holder> {
    private static final int TYPE_VIDEO = 0;
    private static final int TYPE_TITLE = 1;
    private static final int TYPE_MORE = 2;
    private static final int PRELOAD = 4;
    /** Titles are strings, "Show more" is the last video of the group */
    private List<Object> mItems = new ArrayList<>();
    private final Set<ObjectAdapter> mObserved = new HashSet<>();
    private final Listener mListener;
    private ArrayObjectAdapter mRows;
    private Tone mTone = Tone.current();
    private RecyclerView mList;

    interface Listener {
        void onVideoClicked(Video video);
        boolean onVideoLongClicked(Video video);
        void onContinue(Video last);
        void onListChanged();
    }

    static class Holder extends RecyclerView.ViewHolder {
        ImageView image;
        ProgressBar progress;
        TextView title;
        TextView details;
        TextView badge;

        Holder(View view) {
            super(view);
        }
    }

    private static class More {
        final Video last;

        More(Video last) {
            this.last = last;
        }
    }

    private boolean mIsChanged;
    private final Runnable mUpdate = this::update;
    private final ObjectAdapter.DataObserver mObserver = new ObjectAdapter.DataObserver() {
        @Override
        public void onChanged() {
            postUpdate();
        }

        @Override
        public void onItemRangeChanged(int positionStart, int itemCount) {
            mIsChanged = true; // e.g. a better title
            postUpdate();
        }

        @Override
        public void onItemRangeInserted(int positionStart, int itemCount) {
            postUpdate();
        }

        @Override
        public void onItemRangeRemoved(int positionStart, int itemCount) {
            postUpdate();
        }
    };

    VideoListAdapter(Listener listener) {
        mListener = listener;
    }

    void setTone(Tone tone) {
        mTone = tone;
        notifyDataSetChanged();
    }

    void setRows(ArrayObjectAdapter rows) {
        if (mRows == rows) {
            return;
        }

        for (ObjectAdapter adapter : mObserved) {
            adapter.unregisterObserver(mObserver);
        }
        mObserved.clear();
        mRows = rows;
        mLastContinued = null; // try again if it failed
        update();
    }

    @Override
    public void onAttachedToRecyclerView(@NonNull RecyclerView recyclerView) {
        mList = recyclerView;
    }

    private void postUpdate() {
        if (mList != null) {
            mList.removeCallbacks(mUpdate);
            mList.post(mUpdate);
        }
    }

    private void observe(ObjectAdapter adapter) {
        if (mObserved.add(adapter)) {
            adapter.registerObserver(mObserver);
        }
    }

    private void update() {
        List<Object> items = new ArrayList<>();

        if (mRows != null) {
            observe(mRows);

            for (int i = 0; i < mRows.size(); i++) {
                if (mRows.get(i) instanceof ListRow) {
                    observe(((ListRow) mRows.get(i)).getAdapter());
                }
            }
            items = flatten(mRows);
        }

        List<Object> old = mItems;
        mItems = items;
        // By reference: the same video may appear more than once
        DiffUtil.calculateDiff(new DiffUtil.Callback() {
            @Override
            public int getOldListSize() {
                return old.size();
            }

            @Override
            public int getNewListSize() {
                return mItems.size();
            }

            @Override
            public boolean areItemsTheSame(int oldPosition, int newPosition) {
                Object oldItem = old.get(oldPosition);
                Object newItem = mItems.get(newPosition);
                return oldItem == newItem || oldItem instanceof String && oldItem.equals(newItem)
                        || oldItem instanceof More && newItem instanceof More && ((More) oldItem).last == ((More) newItem).last;
            }

            @Override
            public boolean areContentsTheSame(int oldPosition, int newPosition) {
                return !mIsChanged;
            }
        }, false).dispatchUpdatesTo(this);
        mIsChanged = false;
        mListener.onListChanged();
    }

    static List<Object> flatten(ArrayObjectAdapter rows) {
        List<Object> result = new ArrayList<>();
        List<ListRow> groups = new ArrayList<>();

        for (int i = 0; i < rows.size(); i++) {
            ObjectAdapter videos = rows.get(i) instanceof ListRow ? ((ListRow) rows.get(i)).getAdapter() : null;
            if (videos != null && videos.size() > 0 && !((Video) videos.get(0)).isChapter) { // they have their own strip
                groups.add((ListRow) rows.get(i));
            }
        }

        String previousTitle = null;
        for (ListRow row : groups) {
            VideoGroupObjectAdapter adapter = (VideoGroupObjectAdapter) row.getAdapter();
            HeaderItem header = row.getHeaderItem();
            String title = header != null ? header.getName() : null;

            if (groups.size() > 1 && title != null && !title.isEmpty() && !title.equals(previousTitle)) {
                result.add(title);
                previousTitle = title;
            }

            result.addAll(adapter.getAll());

            if (row != groups.get(groups.size() - 1) && canContinue(adapter)) {
                result.add(new More(adapter.getAll().get(adapter.size() - 1)));
            }
        }

        return result;
    }

    private static boolean canContinue(VideoGroupObjectAdapter adapter) {
        List<VideoGroup> groups = adapter.getAllGroups();
        return !groups.isEmpty() && groups.get(groups.size() - 1).getNextPageKey() != null;
    }

    int indexOf(Video video) {
        for (int i = 0; i < mItems.size(); i++) {
            if (mItems.get(i) == video) {
                return i;
            }
        }

        return -1;
    }

    int getFirstPosition() {
        return mItems.size() > 1 && mItems.get(0) instanceof String ? 1 : 0;
    }

    Video getVideo(int position) {
        return position >= 0 && position < mItems.size() && mItems.get(position) instanceof Video ? (Video) mItems.get(position) : null;
    }

    @Override
    public int getItemCount() {
        return mItems.size();
    }

    @Override
    public int getItemViewType(int position) {
        Object item = mItems.get(position);
        return item instanceof Video ? TYPE_VIDEO : item instanceof More ? TYPE_MORE : TYPE_TITLE;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType != TYPE_VIDEO) {
            TextView text = ModernUi.createText(parent.getContext(), R.font.archivo_bold, 16, 1);
            boolean isMore = viewType == TYPE_MORE;
            text.setGravity(isMore ? Gravity.CENTER_VERTICAL : Gravity.BOTTOM);
            text.setPadding(dp(parent, 12), 0, dp(parent, 12), isMore ? 0 : dp(parent, 6));
            text.setFocusable(isMore);
            ModernUi.zoom(text, 1.04f);
            text.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(parent, isMore ? 40 : 34)));
            Holder holder = new Holder(text);
            holder.title = text;
            return holder;
        }

        LinearLayout row = new LinearLayout(parent.getContext());
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(parent, 10), dp(parent, 9), dp(parent, 10), dp(parent, 9));
        row.setMinimumHeight(dp(parent, 87)); // more for long titles
        row.setFocusable(true);
        ModernUi.zoom(row, 1.04f);
        row.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        Holder holder = new Holder(row);
        FrameLayout frame = new FrameLayout(parent.getContext());
        ModernUi.clip(frame, 7);
        holder.image = new ImageView(parent.getContext());
        holder.image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        frame.addView(holder.image);
        holder.progress = new ProgressBar(parent.getContext(), null, android.R.attr.progressBarStyleHorizontal);
        frame.addView(holder.progress, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(parent, 4), Gravity.BOTTOM));
        holder.badge = ModernUi.createText(parent.getContext(), R.font.archivo_medium, 13, 1);
        holder.badge.setBackground(ModernUi.createShape(parent.getContext(), 0xCC000000, 4));
        holder.badge.setPadding(dp(parent, 4), 0, dp(parent, 4), 0);
        FrameLayout.LayoutParams badge = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.END);
        badge.setMargins(dp(parent, 5), 0, dp(parent, 5), dp(parent, 6));
        frame.addView(holder.badge, badge);
        row.addView(frame, dp(parent, 120), dp(parent, 67.5f));

        LinearLayout texts = new LinearLayout(parent.getContext());
        texts.setOrientation(LinearLayout.VERTICAL);
        holder.title = ModernUi.createText(parent.getContext(), R.font.archivo_medium, 16, 7);
        holder.details = ModernUi.createText(parent.getContext(), R.font.archivo_regular, 16, 1);
        holder.details.setTextDirection(View.TEXT_DIRECTION_LOCALE);
        holder.details.setTextColor(ModernUi.TEXT_SOFT);
        holder.details.setPadding(0, dp(parent, 4), 0, 0);
        texts.addView(holder.title);
        texts.addView(holder.details);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        params.setMarginStart(dp(parent, 12));
        row.addView(texts, params);
        return holder;
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Object item = mItems.get(position);

        if (item instanceof String) {
            holder.title.setText((String) item);
            holder.title.setTextColor(mTone.accent);
            return;
        }

        holder.itemView.setBackground(ModernUi.createRowBackground(holder.itemView.getContext(), mTone, 13));

        if (item instanceof More) {
            holder.title.setText(R.string.show_more);
            holder.itemView.setOnClickListener(v -> mListener.onContinue(((More) item).last));
            holder.itemView.setOnLongClickListener(null);
            holder.itemView.setOnKeyListener(null);
            return;
        }

        Video video = (Video) item;
        String title = video.getTitle() != null ? video.getTitle() : "";
        String channel = title.equals(ModernUi.getChannel(video)) ? "" : ModernUi.getChannel(video);
        holder.title.setText(title);
        holder.details.setText(ModernUi.join(channel, ModernUi.getDetails(video)));
        holder.badge.setText(video.badge);
        holder.badge.setVisibility(holder.badge.length() > 0 ? View.VISIBLE : View.GONE);
        holder.details.setVisibility(holder.details.length() > 0 ? View.VISIBLE : View.GONE);
        holder.progress.setProgressDrawable(ModernUi.createProgress(holder.itemView.getContext(), mTone.accent, 0x80000000, 0));
        holder.progress.setProgress(Math.round(video.percentWatched));
        holder.progress.setVisibility(video.percentWatched > 0 ? View.VISIBLE : View.GONE);
        holder.itemView.setOnClickListener(v -> mListener.onVideoClicked(video));
        holder.itemView.setOnLongClickListener(v ->
                !GeneralData.instance(v.getContext()).isOkButtonLongPressDisabled() && mListener.onVideoLongClicked(video));
        holder.itemView.setOnKeyListener((v, keyCode, event) -> KeyHelpers.isMenuKey(keyCode)
                && (event.getAction() != KeyEvent.ACTION_DOWN || event.getRepeatCount() > 0 || mListener.onVideoLongClicked(video)));

        if (ModernUi.isUsable(holder.image.getContext())) {
            Glide.with(holder.image).load(ModernUi.getThumbnail(holder.image.getContext(), video)).transform(ModernUi.createThumbnailFrame(holder.image.getContext())).into(holder.image);
        }

        if (position >= mItems.size() - PRELOAD) {
            Video last = getVideo(mItems.size() - 1);
            if (last != null && mList != null && last != mLastContinued) {
                mLastContinued = last;
                mList.post(() -> mListener.onContinue(last));
            }
        }
    }

    /** Ask once for every end of the list */
    private Video mLastContinued;

    private static int dp(View view, float value) {
        return ModernUi.dp(view.getContext(), value);
    }
}
