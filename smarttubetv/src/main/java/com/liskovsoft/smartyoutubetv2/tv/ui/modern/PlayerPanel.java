package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.ColorStateList;
import android.view.FocusFinder;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.leanback.widget.ArrayObjectAdapter;
import androidx.leanback.widget.HeaderItem;
import androidx.leanback.widget.ListRow;
import androidx.leanback.widget.Presenter;
import androidx.leanback.widget.VerticalGridView;
import androidx.recyclerview.widget.RecyclerView;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.ErrorFragmentData;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.VideoActionPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.BrowseView;
import com.liskovsoft.smartyoutubetv2.common.misc.MediaServiceManager;
import com.liskovsoft.sharedutils.helpers.KeyHelpers;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.adapter.VideoGroupObjectAdapter;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The New player's side panel. The video goes on next to it.<br/>
 * Shows what's up next and all sections of the app, or all controls of the player.
 */
@SuppressLint("ViewConstructor")
public class PlayerPanel extends FrameLayout implements BrowseView, VideoListAdapter.Listener {
    public static final int LIST_WIDTH = 400;
    private static final int SECTIONS_WIDTH = 224;
    public static final int CONTROLS_WIDTH = 606;
    private static final int COLUMNS = 4;
    private static final int SECTION_DELAY_MS = 300;
    private static final int MOVE_MS = 300;
    private final PlaybackPresenter mPlayer;
    private final OnClosed mOnClosed;
    private final LinearLayout mSheet;
    private final FrameLayout mSectionBox;
    private final VerticalGridView mSectionList;
    private final FrameLayout mListBox;
    private final TextView mTitle;
    private final ImageView mBackIcon;
    private final VerticalGridView mList;
    private final TextView mMessage;
    private final ProgressBar mProgress;
    private final ScrollView mControlsBox;
    private final TextView mPlaying;
    private final VideoListAdapter mVideos = new VideoListAdapter(this);
    private final SectionAdapter mSectionAdapter = new SectionAdapter();

    private final List<BrowseSection> mSections = new ArrayList<>();
    private final Map<Integer, VideoGroupObjectAdapter> mGroups = new LinkedHashMap<>();
    private ArrayObjectAdapter mSectionRows;
    private ArrayObjectAdapter mUpNext;
    private Video mUpNextFocus;
    private BrowsePresenter mBrowse;
    /** Null: Up next */
    private BrowseSection mSection;
    private boolean mIsLoading;
    private boolean mFocusWhenLoaded;
    private PlayerControls mControls;
    private boolean mIsControlsShown;
    private Tone mTone = Tone.current();
    private final Runnable mOpenSection = this::openFocusedSection;

    public interface OnClosed {
        void onClosed(boolean backToControls);
    }

    public PlayerPanel(Context context, PlaybackPresenter player, OnClosed onClosed) {
        super(context);

        mPlayer = player;
        mOnClosed = onClosed;

        mPlaying = ModernUi.createText(context, R.font.archivo_medium, 16, 4);
        mPlaying.setBackground(ModernUi.createShape(context, 0xDB050609, 9));
        mPlaying.setPadding(dp(13), dp(8), dp(13), dp(8));
        mPlaying.setMaxWidth(dp(300));
        LayoutParams playingParams = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.END);
        playingParams.setMarginEnd(dp(48));
        playingParams.bottomMargin = dp(27);
        addView(mPlaying, playingParams);

        mSheet = new LinearLayout(context);
        mSheet.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            if (right - left != oldRight - oldLeft) { // only beside the sheet
                int free = getWidth() - (right - left) - dp(48 + 16);
                mPlaying.post(() -> {
                    mPlaying.setMaxWidth(Math.min(free, dp(300)));
                    mPlaying.setAlpha(free < dp(140) ? 0 : 1);
                });
            }
        });
        mSheet.setClickable(true); // don't pass touches to the player
        addView(mSheet, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.MATCH_PARENT, Gravity.START));

        mSectionBox = new FrameLayout(context);
        mSectionBox.setBackgroundColor(0x47000000);
        mSectionList = ModernUi.createList(context, 36, 25, 16);
        mSectionList.setAdapter(mSectionAdapter);
        mSectionBox.addView(mSectionList);
        mSheet.addView(mSectionBox, dp(SECTIONS_WIDTH), LayoutParams.MATCH_PARENT);

        mListBox = new FrameLayout(context);
        mTitle = ModernUi.createText(context, R.font.archivo_title, 26, 1);
        LayoutParams titleParams = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        titleParams.topMargin = dp(27);
        titleParams.setMarginStart(dp(48));
        titleParams.setMarginEnd(dp(20));
        mListBox.addView(mTitle, titleParams);
        mBackIcon = new ImageView(context);
        mBackIcon.setImageDrawable(ModernUi.createIcon(context, R.drawable.modern_ic_left, 22, ModernUi.createButtonText()));
        LayoutParams iconParams = new LayoutParams(dp(22), dp(22));
        iconParams.topMargin = dp(31);
        iconParams.setMarginStart(dp(17));
        mListBox.addView(mBackIcon, iconParams);
        mList = ModernUi.createList(context, 36, 5, 16);
        mList.setAdapter(mVideos);
        LayoutParams listParams = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT);
        listParams.topMargin = dp(70);
        mListBox.addView(mList, listParams);
        mMessage = ModernUi.createText(context, R.font.archivo_regular, 16, 8);
        LayoutParams messageParams = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        messageParams.topMargin = dp(88);
        messageParams.setMarginStart(dp(48));
        messageParams.setMarginEnd(dp(28));
        mListBox.addView(mMessage, messageParams);
        mProgress = new ProgressBar(context);
        mListBox.addView(mProgress, new LayoutParams(dp(40), dp(40), Gravity.CENTER));
        mSheet.addView(mListBox, dp(LIST_WIDTH), LayoutParams.MATCH_PARENT);

        mControlsBox = new ScrollView(context);
        mControlsBox.setVerticalScrollBarEnabled(false);
        mControlsBox.setFocusable(false);
        mSheet.addView(mControlsBox, dp(CONTROLS_WIDTH), LayoutParams.MATCH_PARENT);

        mProgress.setVisibility(GONE);
        setTone(mTone);
        setVisibility(GONE);
    }

    public void setTone(Tone tone) {
        mTone = tone;
        mSheet.setBackground(ModernUi.createSheet(getContext(), tone));
        mVideos.setTone(tone);
        mProgress.setIndeterminateTintList(ColorStateList.valueOf(tone.accent));
        mSectionAdapter.notifyDataSetChanged();
        if (mControls != null) {
            createControls();
        }
    }

    // Open, close

    public boolean isOpen() {
        return getVisibility() == VISIBLE;
    }

    public boolean isBrowsing() {
        return isOpen() && !mIsControlsShown;
    }

    public void openUpNext(ArrayObjectAdapter rows, Video playing) {
        mIsControlsShown = false;
        mSection = null;
        mUpNext = rows;
        setPlaying(playing);
        mSectionBox.setVisibility(GONE);
        mListBox.setVisibility(VISIBLE);
        mBackIcon.setScaleX(isRtl() ? -1 : 1);
        mControlsBox.setVisibility(GONE);
        showUpNext();
        slideIn();
        mFocusWhenLoaded = true;
        focusOnListIfNeeded();
    }

    public void setPlaying(Video video) {
        boolean isVisible = !mIsControlsShown && video != null && video.getTitleFull() != null;
        mPlaying.setText(isVisible ? getContext().getString(R.string.now_playing, video.getTitleFull()) : "");
        mPlaying.setVisibility(isVisible ? VISIBLE : GONE);
    }

    /**
     * The player has been restarted
     */
    public void setUpNext(ArrayObjectAdapter rows) {
        mUpNext = rows;
        if (isBrowsing() && mSection == null) {
            showUpNext();
        }
    }

    public void setUpNextFocus(Video video) {
        mUpNextFocus = video;
    }

    public void openControls(PlayerControls controls) {
        mIsControlsShown = true;
        mControls = controls;
        mSectionBox.setVisibility(GONE);
        mListBox.setVisibility(GONE);
        mControlsBox.setVisibility(VISIBLE);
        setPlaying(null);
        slideIn();
        createControls();
        mControlsBox.scrollTo(0, 0);
    }

    public void focusOnControl(int id) {
        View tile = mControlsBox.findViewById(id);
        if (tile != null) {
            tile.requestFocus();
        }
    }

    private void slideIn() {
        // Android may have reset the UI scale since the last time
        mSectionBox.getLayoutParams().width = dp(SECTIONS_WIDTH);
        mListBox.getLayoutParams().width = dp(LIST_WIDTH);
        mControlsBox.getLayoutParams().width = dp(CONTROLS_WIDTH);
        mSheet.requestLayout();
        mSheet.animate().cancel();
        if (!isOpen()) {
            setVisibility(VISIBLE);
            mSheet.setTranslationX(getHiddenX());
        }
        mSheet.animate().translationX(0).setDuration(MOVE_MS).setInterpolator(new DecelerateInterpolator(2)).withEndAction(null);
    }

    private int getHiddenX() {
        int width = dp(CONTROLS_WIDTH + 25);
        return isRtl() ? width : -width;
    }

    private boolean isRtl() {
        return getLayoutDirection() == LAYOUT_DIRECTION_RTL;
    }

    public void close() {
        close(false);
    }

    private void close(boolean backToControls) {
        if (!isOpen()) {
            return;
        }

        removeCallbacks(mOpenSection);
        releaseBrowse();
        mSectionRows = null;
        mVideos.setRows(null);
        mSheet.animate().cancel();
        mSheet.setTranslationX(getHiddenX());
        setVisibility(GONE);
        mOnClosed.onClosed(backToControls);
    }

    private void releaseBrowse() {
        if (mBrowse != null) {
            mBrowse.onViewDestroyed();
            mBrowse = null;
        }
        mSections.clear();
        mGroups.clear();
    }

    public void release() {
        close();
        releaseBrowse();
    }

    /** Beside the sheet, or the player shows its controls behind it */
    @SuppressLint("ClickableViewAccessibility") // Back does the same
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_UP) {
            close();
        }
        return true;
    }

    // Keys

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (!isOpen()) {
            return super.dispatchKeyEvent(event);
        }

        int keyCode = event.getKeyCode();
        boolean isDown = event.getAction() == KeyEvent.ACTION_DOWN;
        boolean isBack = KeyHelpers.isBackKey(keyCode);
        int forward = isRtl() ? KeyEvent.KEYCODE_DPAD_LEFT : KeyEvent.KEYCODE_DPAD_RIGHT;
        int backward = isRtl() ? KeyEvent.KEYCODE_DPAD_RIGHT : KeyEvent.KEYCODE_DPAD_LEFT;

        if (isBack) {
            if (!isDown) { // on release, or the player gets the rest of the press
                close(mIsControlsShown);
            }
            return true;
        }

        boolean isPlayerKey = keyCode >= KeyEvent.KEYCODE_0 && keyCode <= KeyEvent.KEYCODE_9
                || KeyHelpers.isStopKey(keyCode) || keyCode == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE;
        if (isPlayerKey && isDown && event.getRepeatCount() == 0 && mPlayer.onKeyDown(keyCode)) {
            return true;
        }

        if (!mIsControlsShown && (keyCode == forward || keyCode == backward)) {
            if (isDown && event.getRepeatCount() == 0) {
                if (mSectionList.hasFocus()) {
                    if (keyCode == forward) {
                        enterSection();
                    }
                } else if (keyCode == backward) {
                    openSections();
                } else {
                    mCloseOnRelease = true;
                }
            } else if (!isDown && keyCode == forward && mCloseOnRelease) {
                close();
            }
            if (!isDown) {
                mCloseOnRelease = false;
            }
            return true;
        }

        return super.dispatchKeyEvent(event);
    }

    private boolean mCloseOnRelease;

    @Override
    public View focusSearch(View focused, int direction) {
        View next = FocusFinder.getInstance().findNextFocus(this, focused, direction);
        return next != null ? next : focused; // never leave the panel with the arrows
    }

    private void focusOnListIfNeeded() {
        if (!mFocusWhenLoaded) {
            return;
        }

        if (mVideos.getItemCount() > 0) {
            mFocusWhenLoaded = false;
            int position = mSection == null && mUpNextFocus != null ? mVideos.indexOf(mUpNextFocus) : -1;
            if (position != -1 && mUpNextFocus.equals(PlaybackPresenter.instance(getContext()).getVideo()) && mVideos.getVideo(position + 1) != null) {
                position++; // the current video is already playing
            }
            mList.setSelectedPosition(position != -1 ? position : mVideos.getFirstPosition());
            mList.requestFocus();
        } else if (!mList.hasFocus()) {
            mSheet.setFocusable(true); // keep the keys
            mSheet.requestFocus();
        }
    }

    // Lists

    private void showUpNext() {
        mSection = null;
        mTitle.setText(R.string.up_next);
        showProgressBar(false);
        mVideos.setRows(mUpNext);
        updateUpNextMessage();
    }

    private void updateUpNextMessage() {
        mMessage.setText(mVideos.getItemCount() == 0 ? getContext().getString(R.string.up_next_empty) : "");
    }

    private void openSections() {
        mSectionBox.setVisibility(VISIBLE);

        if (mBrowse == null) {
            mBrowse = BrowsePresenter.createDetached(getContext());
            mBrowse.setView(this);
            mBrowse.updateSections();
        }

        mSectionList.setSelectedPosition(mSection != null ? mSections.indexOf(mSection) + 1 : 0);
        mSectionList.requestFocus();
    }

    private void enterSection() {
        BrowseSection last = mSection;
        removeCallbacks(mOpenSection);
        openFocusedSection();

        if (mSection == last && mVideos.getItemCount() > 0) {
            mList.requestFocus();
            return;
        }

        mFocusWhenLoaded = true;
        if (mVideos.getItemCount() > 0) {
            focusOnListIfNeeded();
        }
    }

    private void openFocusedSection() {
        int position = mSectionList.getSelectedPosition();
        BrowseSection section = position > 0 && position <= mSections.size() ? mSections.get(position - 1) : null;

        if (section == mSection || mBrowse == null) {
            return;
        }

        mSection = section;

        if (section == null) {
            showUpNext();
        } else {
            mTitle.setText(section.getTitle());
            mMessage.setText("");
            mGroups.clear();
            mSectionRows = new ArrayObjectAdapter();
            mVideos.setRows(mSectionRows);
            mBrowse.onSectionFocused(section.getId());
        }

        for (int i = 0; i < mSectionList.getChildCount(); i++) {
            mSectionAdapter.updateCurrent((TextView) mSectionList.getChildAt(i));
        }
    }

    @Override
    public void onVideoClicked(Video video) {
        if (mSection == null) {
            mPlayer.onSuggestionItemClicked(video);
        } else {
            VideoActionPresenter.instance(getContext()).apply(video);
        }

        if (video.hasVideo()) {
            close();
        }
    }

    @Override
    public boolean onVideoLongClicked(Video video) {
        if (mSection == null) {
            mPlayer.onSuggestionItemLongClicked(video);
        } else if (mBrowse != null) {
            mBrowse.onVideoItemLongClicked(video);
        }
        return true;
    }

    @Override
    public void onContinue(Video last) {
        if (mSection == null) {
            mPlayer.onScrollEnd(last);
        } else if (mBrowse != null) {
            mBrowse.onScrollEnd(last);
        }
    }

    @Override
    public void onListChanged() {
        if (isBrowsing()) {
            if (mSection == null) {
                updateUpNextMessage();
            }
            focusOnListIfNeeded();
        }
    }

    // All controls

    private void createControls() {
        View focused = mControlsBox.findFocus();
        int focusedId = focused != null ? focused.getId() : -1;
        GridLayout grid = new GridLayout(getContext());
        grid.setColumnCount(COLUMNS);
        grid.setPaddingRelative(dp(36), dp(27), dp(20), dp(27));
        grid.setClipToPadding(false);

        TextView title = ModernUi.createText(getContext(), R.font.archivo_title, 26, 1);
        title.setText(R.string.controls_all);
        title.setPaddingRelative(dp(2), 0, 0, dp(2));
        addWide(grid, title);

        int[][] groups = mControls.getGroups();
        for (int i = 0; i < groups.length; i++) {
            if (groups[i].length == 0) {
                continue;
            }

            TextView heading = ModernUi.createText(getContext(), R.font.archivo_bold, 16, 1);
            heading.setText(PlayerControls.GROUP_TITLES[i]);
            heading.setTextColor(mTone.accent);
            heading.setPaddingRelative(dp(2), dp(6), 0, dp(4));
            addWide(grid, heading);

            for (int id : groups[i]) {
                addTile(grid, id);
            }
            for (int empty = groups[i].length % COLUMNS; empty != 0 && empty < COLUMNS; empty++) {
                GridLayout.LayoutParams params = new GridLayout.LayoutParams();
                params.width = 0;
                params.height = 0;
                grid.addView(new View(getContext()), params);
            }
        }

        if (mControls.canArrange()) {
            addTile(grid, R.id.controls_arrange);
            TextView arrange = grid.findViewById(R.id.controls_arrange);
            arrange.setText(R.string.arrange_buttons);
            arrange.setTextColor(ModernUi.createButtonText());
            arrange.setCompoundDrawablesRelative(ModernUi.createIcon(getContext(), R.drawable.modern_ic_move, 19, ModernUi.createButtonText()), null, null, null);
            arrange.setOnClickListener(v -> mControls.arrangeButtons());
            arrange.setOnLongClickListener(null);
        }

        mControlsBox.removeAllViews();
        mControlsBox.addView(grid);
        updateControls();
        View target = grid.findViewById(focusedId != -1 ? focusedId : R.id.lb_control_play_pause);
        if (target != null && mIsControlsShown && isOpen()) {
            target.requestFocus();
        }
    }

    private void addWide(GridLayout grid, View view) {
        GridLayout.LayoutParams params = new GridLayout.LayoutParams();
        params.columnSpec = GridLayout.spec(0, COLUMNS);
        params.width = dp(CONTROLS_WIDTH - 56);
        grid.addView(view, params);
    }

    private void addTile(GridLayout grid, int id) {
        TextView tile = ModernUi.createText(getContext(), R.font.archivo_medium, 16, 2);
        tile.setId(id);
        tile.setFocusable(true);
        tile.setGravity(Gravity.CENTER_VERTICAL);
        tile.setLineSpacing(0, .92f);
        tile.setCompoundDrawablePadding(dp(5));
        tile.setPadding(dp(7), 0, dp(3), 0);
        tile.setBackground(ModernUi.createToggleBackground(getContext(), mTone, 10));
        ModernUi.zoom(tile, 1.06f);
        tile.setOnClickListener(v -> mControls.click(id));
        tile.setOnLongClickListener(v -> mControls.longClick(id));
        GridLayout.LayoutParams params = new GridLayout.LayoutParams();
        params.rowSpec = GridLayout.spec(GridLayout.UNDEFINED, GridLayout.TOP); // by default, aligned by the text
        params.width = (dp(CONTROLS_WIDTH - 56) - dp(4) * COLUMNS) / COLUMNS;
        params.height = dp(46);
        params.setMargins(dp(2), dp(2), dp(2), dp(2));
        grid.addView(tile, params);
    }

    public void updateControls() {
        if (mControls == null || !mIsControlsShown) {
            return;
        }

        for (int[] group : mControls.getGroups()) {
            for (int id : group) {
                TextView tile = mControlsBox.findViewById(id);
                if (tile != null) {
                    boolean isOn = mControls.isOn(id);
                    String value = mControls.getValue(id);
                    tile.setText(value != null ? mControls.getLabel(id) + "\n" + value : mControls.getLabel(id));
                    tile.setTextColor(ModernUi.createButtonText(isOn ? mTone.dark : ModernUi.TEXT));
                    tile.setSelected(isOn); // lit, and spoken by TalkBack
                    tile.setAlpha(mControls.isDisabled(id) ? .5f : 1);
                    tile.setCompoundDrawablesRelative(ModernUi.createIcon(getContext(), mControls.getIcon(id), 19,
                            ModernUi.createButtonText(isOn ? mTone.dark : ModernUi.TEXT)), null, null, null);
                }
            }
        }
    }

    // Sections of the app

    private class SectionAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            TextView view = ModernUi.createText(getContext(), R.font.archivo_medium, 16, 1);
            view.setGravity(Gravity.CENTER_VERTICAL);
            view.setPadding(dp(12), 0, dp(12), 0);
            view.setCompoundDrawablePadding(dp(10));
            view.setFocusable(true);
            ModernUi.zoom(view, 1.05f);
            view.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(36)));
            view.setOnFocusChangeListener((v, hasFocus) -> {
                updateCurrent(view);
                if (hasFocus) { // wait until the user stops
                    mFocusWhenLoaded = false; // the focus stays here
                    removeCallbacks(mOpenSection);
                    postDelayed(mOpenSection, SECTION_DELAY_MS);
                }
            });
            view.setOnClickListener(v -> enterSection());
            return new RecyclerView.ViewHolder(view) {};
        }

        private void updateCurrent(TextView view) {
            boolean isCurrent = view.isFocused() || view.getText().equals(mTitle.getText());
            ModernUi.setFont(view, isCurrent ? R.font.archivo_bold : R.font.archivo_medium);
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            TextView view = (TextView) holder.itemView;
            view.setText(position == 0 ? getContext().getString(R.string.up_next) : mSections.get(position - 1).getTitle());
            view.setCompoundDrawablesRelative(ModernUi.createIcon(getContext(), position == 0 ? R.drawable.modern_ic_next : TabLoading.getIcon(getContext(), mSections.get(position - 1)),
                    20, ColorStateList.valueOf(ModernUi.TEXT)), null, null, null);
            updateCurrent(view);
            view.setBackground(ModernUi.createRowBackground(getContext(), mTone, 10));
        }

        @Override
        public int getItemCount() {
            return mSections.size() + 1;
        }
    }

    @Override
    public void addSection(int index, BrowseSection section) {
        if (section != null && !mSections.contains(section)
                && section.getType() != BrowseSection.TYPE_SETTINGS_GRID && section.getType() != BrowseSection.TYPE_ERROR) {
            mSections.add(section);
            mSectionAdapter.notifyDataSetChanged();
        }
    }

    @Override
    public void removeSection(BrowseSection section) {
        if (mSections.remove(section)) {
            mSectionAdapter.notifyDataSetChanged();
        }
    }

    @Override
    public void removeAllSections() {
        mSections.clear();
        mSectionAdapter.notifyDataSetChanged();
    }

    @Override
    public void selectSection(int index, boolean focusOnContent) {
        // NOP. Always starts with Up next.
    }

    @Override
    public void updateSection(VideoGroup group) {
        if (mSectionRows == null || group == null) {
            return;
        }

        switch (group.getAction()) {
            case VideoGroup.ACTION_REPLACE:
                mGroups.clear();
                mSectionRows.clear();
                break;
            case VideoGroup.ACTION_REMOVE:
                for (VideoGroupObjectAdapter adapter : mGroups.values()) {
                    adapter.remove(group);
                }
                return;
            case VideoGroup.ACTION_REMOVE_AUTHOR:
                for (VideoGroupObjectAdapter adapter : mGroups.values()) {
                    adapter.removeAuthor(group);
                }
                return;
            case VideoGroup.ACTION_SYNC:
                for (VideoGroupObjectAdapter adapter : mGroups.values()) {
                    adapter.sync(group);
                }
                return;
        }

        if (group.isEmpty()) {
            return;
        }

        VideoGroupObjectAdapter adapter = mGroups.get(group.getId());

        if (adapter == null) {
            adapter = new VideoGroupObjectAdapter(group, (Presenter) null);
            mGroups.put(group.getId(), adapter);
            mSectionRows.add(new ListRow(new HeaderItem(group.getTitle()), adapter));
        } else {
            adapter.add(group);
        }
        mMessage.setText("");
    }

    @Override
    public void updateSection(SettingsGroup group) {
        // NOP
    }

    @Override
    public void clearSection(BrowseSection section) {
        mGroups.clear();
        if (mSectionRows != null) {
            mSectionRows.clear();
        }
    }

    @Override
    public void selectSectionItem(int index) {
        // NOP
    }

    @Override
    public void selectSectionItem(Video item) {
        // NOP
    }

    @Override
    public void showError(ErrorFragmentData data) {
        mFocusWhenLoaded = false;
        if (mSection != null && data != null) {
            mMessage.setText(TabError.getMessage(getContext(), data, mSection));
        }
    }

    @Override
    public void showProgressBar(boolean show) {
        mIsLoading = show;
        post(() -> mProgress.setVisibility(mIsLoading ? VISIBLE : GONE));
    }

    @Override
    public boolean isProgressBarShowing() {
        return mIsLoading;
    }

    @Override
    public void focusOnContent() {
        // NOP
    }

    @Override
    public boolean isEmpty() {
        return mGroups.isEmpty();
    }

    @Override
    public void updateBadge() {
        // NOP
    }

    private int dp(float value) {
        return ModernUi.dp(getContext(), value);
    }
}
