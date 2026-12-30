package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import android.annotation.SuppressLint;
import android.content.Context;
import android.view.FocusFinder;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.leanback.widget.HorizontalGridView;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.liskovsoft.sharedutils.helpers.KeyHelpers;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter;
import com.liskovsoft.smartyoutubetv2.tv.R;

import java.util.Collections;
import java.util.List;

/**
 * The chapters of the playing video, one picture each. The controls are below it.
 */
@SuppressLint("ViewConstructor")
public class ChapterStrip extends FrameLayout {
    private static final int MOVE_MS = 250;
    private static final int PICTURE_WIDTH = 192;
    private final PlaybackPresenter mPlayer;
    private final OnClosed mOnClosed;
    private final LinearLayout mSheet;
    private final HorizontalGridView mList;
    private final ChapterAdapter mAdapter = new ChapterAdapter();
    private List<Video> mChapters = Collections.emptyList();
    private int mCurrent;
    private int mProgress;
    private Tone mTone = Tone.current();

    public interface OnClosed {
        void onClosed(boolean toControls);
    }

    public ChapterStrip(Context context, PlaybackPresenter player, OnClosed onClosed) {
        super(context);
        mPlayer = player;
        mOnClosed = onClosed;
        setBackground(ModernUi.createShade(context));

        mSheet = new LinearLayout(context);
        mSheet.setOrientation(LinearLayout.VERTICAL);
        mSheet.setClipChildren(false);
        TextView title = ModernUi.createText(context, R.font.archivo_title, 26, 1);
        title.setText(R.string.chapters);
        title.setPadding(dp(48), 0, dp(48), dp(8));
        mSheet.addView(title);

        mList = new HorizontalGridView(context);
        mList.setPadding(dp(38), dp(6), dp(38), dp(6));
        mList.setClipToPadding(false);
        mList.setClipChildren(false);
        mList.setItemAnimator(null);
        mList.setHorizontalSpacing(dp(4));
        mList.setWindowAlignment(HorizontalGridView.WINDOW_ALIGN_BOTH_EDGE);
        mList.setAdapter(mAdapter);
        mSheet.addView(mList, LayoutParams.MATCH_PARENT, dp(200));

        LayoutParams params = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM);
        params.bottomMargin = dp(20);
        addView(mSheet, params);
        setVisibility(GONE);
    }

    public void setTone(Tone tone) {
        mTone = tone;
        mAdapter.notifyDataSetChanged();
    }

    public boolean isOpen() {
        return getVisibility() == VISIBLE;
    }

    @SuppressLint("NotifyDataSetChanged")
    public void open(List<Video> chapters, long positionMs, long durationMs) {
        mChapters = chapters;
        mCurrent = findCurrent(chapters, positionMs);
        long startMs = chapters.get(mCurrent).startTimeMs;
        long endMs = mCurrent + 1 < chapters.size() ? chapters.get(mCurrent + 1).startTimeMs : durationMs;
        mProgress = endMs > startMs ? (int) Math.min(100, (positionMs - startMs) * 100 / (endMs - startMs)) : 0;
        mAdapter.notifyDataSetChanged();
        setVisibility(VISIBLE);
        mList.setSelectedPosition(mCurrent);
        mList.requestFocus();
        mSheet.setTranslationY(dp(60));
        mSheet.animate().translationY(0).setDuration(MOVE_MS).setInterpolator(new DecelerateInterpolator(2));
        setAlpha(0);
        animate().alpha(1).setDuration(MOVE_MS);
    }

    static int findCurrent(List<Video> chapters, long positionMs) {
        int result = 0;
        for (int i = 0; i < chapters.size() && chapters.get(i).startTimeMs <= positionMs; i++) {
            result = i;
        }
        return result;
    }

    public void close() {
        close(false);
    }

    private void close(boolean toControls) {
        if (isOpen()) {
            setVisibility(GONE);
            mOnClosed.onClosed(toControls);
        }
    }

    @SuppressLint("ClickableViewAccessibility") // Back does the same
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_UP) {
            close();
        }
        return true;
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (!isOpen()) {
            return super.dispatchKeyEvent(event);
        }

        int keyCode = event.getKeyCode();

        // On release, or the player gets the rest of the press
        if (KeyHelpers.isBackKey(keyCode) || keyCode == KeyEvent.KEYCODE_DPAD_DOWN) {
            if (event.getAction() == KeyEvent.ACTION_UP) {
                close(keyCode == KeyEvent.KEYCODE_DPAD_DOWN);
            }
            return true;
        }

        return (KeyHelpers.isStopKey(keyCode) || keyCode == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
                && event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0 && mPlayer.onKeyDown(keyCode)
                || super.dispatchKeyEvent(event);
    }

    @Override
    public View focusSearch(View focused, int direction) {
        View next = FocusFinder.getInstance().findNextFocus(this, focused, direction);
        return next != null ? next : focused; // never leave with the arrows
    }

    private int dp(float value) {
        return ModernUi.dp(getContext(), value);
    }

    private static class Holder extends RecyclerView.ViewHolder {
        ImageView picture;
        ProgressBar progress;
        TextView time;
        TextView title;

        Holder(View view) {
            super(view);
        }
    }

    private class ChapterAdapter extends RecyclerView.Adapter<Holder> {
        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            LinearLayout card = new LinearLayout(getContext());
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(10), dp(10), dp(10), dp(8));
            card.setFocusable(true);
            ModernUi.zoom(card, 1.04f);
            card.setLayoutParams(new ViewGroup.LayoutParams(dp(PICTURE_WIDTH + 20), ViewGroup.LayoutParams.MATCH_PARENT));

            Holder holder = new Holder(card);
            FrameLayout frame = new FrameLayout(getContext());
            ModernUi.clip(frame, 8);
            frame.setBackgroundColor(0x33FFFFFF); // some chapters have no picture
            holder.picture = new ImageView(getContext());
            holder.picture.setScaleType(ImageView.ScaleType.CENTER_CROP);
            frame.addView(holder.picture);
            holder.progress = new ProgressBar(getContext(), null, android.R.attr.progressBarStyleHorizontal);
            frame.addView(holder.progress, new LayoutParams(LayoutParams.MATCH_PARENT, dp(4), Gravity.BOTTOM));
            holder.time = ModernUi.createText(getContext(), R.font.archivo_medium, 13, 1);
            holder.time.setBackground(ModernUi.createShape(getContext(), 0xCC000000, 4));
            holder.time.setPadding(dp(4), 0, dp(4), 0);
            LayoutParams time = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.END);
            time.setMargins(dp(6), 0, dp(6), dp(7));
            frame.addView(holder.time, time);
            card.addView(frame, dp(PICTURE_WIDTH), dp(PICTURE_WIDTH * 9 / 16f));

            holder.title = ModernUi.createText(getContext(), R.font.archivo_medium, 16, 2);
            holder.title.setPadding(0, dp(8), 0, 0);
            card.addView(holder.title);
            return holder;
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            Video chapter = mChapters.get(position);
            boolean isCurrent = position == mCurrent;
            holder.itemView.setBackground(ModernUi.createRowBackground(getContext(), mTone, 14));
            holder.title.setText(chapter.getTitle());
            holder.title.setTextColor(isCurrent ? mTone.accent : ModernUi.TEXT);
            ModernUi.setFont(holder.title, isCurrent ? R.font.archivo_bold : R.font.archivo_medium);
            holder.time.setText(chapter.badge);
            holder.progress.setProgressDrawable(ModernUi.createProgress(getContext(), mTone.accent, 0x80000000, 0));
            holder.progress.setProgress(mProgress);
            holder.progress.setVisibility(isCurrent ? VISIBLE : GONE);
            holder.itemView.setSelected(isCurrent); // read aloud
            holder.itemView.setOnClickListener(v -> {
                close();
                mPlayer.onSuggestionItemClicked(chapter);
            });
            holder.itemView.setOnLongClickListener(v -> {
                mPlayer.onSuggestionItemLongClicked(chapter);
                return true;
            });

            if (ModernUi.isUsable(getContext())) {
                Glide.with(holder.picture).load(chapter.getCardImageUrl()).into(holder.picture);
            }
        }

        @Override
        public int getItemCount() {
            return mChapters.size();
        }
    }
}
