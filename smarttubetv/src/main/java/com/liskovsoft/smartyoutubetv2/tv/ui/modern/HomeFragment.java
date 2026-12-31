package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import android.view.KeyEvent;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;
import androidx.leanback.app.RowsSupportFragment;
import androidx.leanback.widget.BrowseFrameLayout;
import androidx.leanback.widget.HorizontalGridView;
import androidx.leanback.widget.ListRowPresenter;
import androidx.leanback.widget.PageRow;
import androidx.leanback.widget.RowPresenter;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.MultiVideoGridFragment;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.VideoGridFragment;
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.ErrorFragmentData;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.BrowseView;
import com.liskovsoft.smartyoutubetv2.common.misc.CrashRestorer;
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;
import com.liskovsoft.smartyoutubetv2.common.utils.SimpleEditDialog;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.BrowseSectionFragmentFactory;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.SectionHeaderItem;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.dialog.ErrorDialogFragment;
import com.liskovsoft.smartyoutubetv2.tv.ui.common.LeanbackActivity;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.misc.ProgressBarManager;

import java.util.ArrayList;
import java.util.List;

/**
 * The New look's home: the selected video on top, rows below.<br/>
 * The rows use the whole screen while they are being browsed.
 */
public class HomeFragment extends Fragment implements BrowseView, HomeNav.Listener {
    private static final int SECTION_DELAY_MS = 250;
    private static final int STAGE_DELAY_MS = 150;
    private static final int MOVE_MS = 260;
    private static final int PREVIEW_MS = 120;
    /** Room for the heading above the selected row */
    private static final int ROW_HEADING = 30;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final List<BrowseSection> mSections = new ArrayList<>();
    private BrowsePresenter mPresenter;
    private BrowseSectionFragmentFactory mFactory;
    private ProgressBarManager mProgressBarManager;
    private MoreCards mMoreCards;
    private EndNote mEndNote;
    private CrashRestorer mCrashRestorer;
    private BrowseSection mCurrent;
    /** The focused tab, until the user stops there. Only its loading screen is shown, building its videos would make the tabs stutter. */
    private BrowseSection mPreview;
    private Fragment mShownFragment;
    private boolean mIsFragmentCreated;
    private boolean mFocusOnContent;
    private boolean mIsContentFocused;
    /** The videos use the whole screen */
    private boolean mIsBrowsing;
    private Video mVideo;
    /** The selected video belongs to the last section */
    private boolean mIsLoading;
    private Runnable mOpenSection;
    private final Runnable mLoadStage = this::loadStage;
    /** Neither videos nor an error */
    private final Runnable mEndIfEmpty = () -> {
        if (isEmpty() && !(mShownFragment instanceof TabError)) {
            endLoading(0);
        }
    };
    private final Runnable mCheckChannel = this::checkChannel;
    private int mRowsOffset;
    private int mStageHeight;
    /** Without a connection it's there before the sizes are known */
    private ErrorFragmentData mEarlyError;

    private HomeNav mNav;
    private FrameLayout mContent;
    private TabLoading mLoading;
    private View mStage;
    private ImageView mStageImage;
    private View mInfo;
    private TextView mTitle;
    private TextView mChannel;
    private TextView mDetails;
    private ProgressBar mProgress;
    private View mHeader;
    private TextView mHeaderTitle;
    private TextView mHeaderDetails;
    private OnBackPressedCallback mBackCallback;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(null); // the sections are always created from scratch

        mCrashRestorer = new CrashRestorer(requireContext(), savedInstanceState);
        mIsFragmentCreated = true;
        mPresenter = BrowsePresenter.instance(getContext());
        mPresenter.setView(this);
        getChildFragmentManager().registerFragmentLifecycleCallbacks(new FragmentManager.FragmentLifecycleCallbacks() {
            @Override
            public void onFragmentResumed(@NonNull FragmentManager fm, @NonNull Fragment f) {
                focusOnContentIfNeeded(); // the button of an error appears when it's started
            }
        }, false);
        mProgressBarManager = new ProgressBarManager();
        mMoreCards = new MoreCards(mProgressBarManager);
        mEndNote = new EndNote(requireContext(), this::getEndText, R.string.end_refresh, R.drawable.modern_ic_retry, mPresenter::refresh);
        mFactory = new BrowseSectionFragmentFactory(row -> {
            if (mCurrent != null && mPreview == null) {
                focusOnContentIfNeeded();
                mPresenter.onSectionFocused(mCurrent.getId());
            }
        });
        mBackCallback = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                onBack();
            }
        };
        requireActivity().getOnBackPressedDispatcher().addCallback(this, mBackCallback);
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        BrowseFrameLayout root = (BrowseFrameLayout) inflater.inflate(R.layout.modern_home, container, false);
        mNav = root.findViewById(R.id.home_nav);
        mContent = root.findViewById(R.id.home_content);
        mLoading = root.findViewById(R.id.home_loading);
        mStage = root.findViewById(R.id.home_stage);
        mStageImage = root.findViewById(R.id.home_stage_image);
        mInfo = root.findViewById(R.id.home_info);
        mTitle = root.findViewById(R.id.home_title);
        mChannel = root.findViewById(R.id.home_channel);
        mDetails = root.findViewById(R.id.home_details);
        mProgress = root.findViewById(R.id.home_progress);
        mHeader = root.findViewById(R.id.home_header);
        mHeaderTitle = root.findViewById(R.id.home_header_title);
        mHeaderDetails = root.findViewById(R.id.home_header_details);

        ModernUi.setTitleFont(mTitle);
        ModernUi.setTitleFont(mHeaderTitle);
        ModernUi.setFont(mChannel, R.font.archivo_bold);
        ModernUi.setFont(mDetails, R.font.archivo_regular);
        ModernUi.setFont(mHeaderDetails, R.font.archivo_regular);
        ModernUi.clip(mStage, 16);
        mNav.setListener(this);
        setTone(Tone.current());

        root.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            if (right - left != oldRight - oldLeft || bottom - top != oldBottom - oldTop) {
                v.post(() -> resize(right - left, bottom - top));
            }
        });
        root.setOnFocusSearchListener((focused, direction) -> {
            if (direction == View.FOCUS_UP && mContent.hasFocus()) {
                return mNav.findTab();
            }
            if (direction == View.FOCUS_DOWN && mNav.hasFocus()) {
                if (mPreview != null) {
                    onTabClicked(mPreview);
                    return focused;
                }
                return mContent.getChildCount() > 0 ? mContent : focused;
            }
            // Don't fall from the edges into another part of the screen
            return direction == View.FOCUS_LEFT || direction == View.FOCUS_RIGHT ? focused : null;
        });
        root.setOnDispatchKeyListener((v, keyCode, event) -> {
            // The rows ignore Up while they are moving
            boolean isUp = keyCode == KeyEvent.KEYCODE_DPAD_UP && event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0;
            if (isUp && mIsContentFocused && mShownFragment instanceof RowsSupportFragment
                    && ((RowsSupportFragment) mShownFragment).getSelectedPosition() == 0) {
                mNav.requestTabFocus();
                return true;
            }
            return false;
        });
        root.setOnChildFocusListener(new BrowseFrameLayout.OnChildFocusListener() {
            @Override
            public boolean onRequestFocusInDescendants(int direction, Rect previouslyFocusedRect) {
                return mContent.requestFocus(direction, previouslyFocusedRect);
            }

            @Override
            public void onRequestChildFocus(View child, View focused) {
                if (mIsContentFocused != (child == mContent)) {
                    mIsContentFocused = child == mContent;
                    mBackCallback.setEnabled(mIsContentFocused);
                    updateState();
                }
            }
        });

        ((LeanbackActivity) requireActivity()).getBackgroundManager().setOnVideoSelected(this::onVideoSelected);
        ((LeanbackActivity) requireActivity()).getBackgroundManager().setOnTone(this::setTone);
        mProgressBarManager.setRootView(root);

        return root;
    }

    @Override
    public void onActivityCreated(Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        mPresenter.onViewInitialized();

        // Restore state after crash
        mCrashRestorer.restoreHeader((idx, video) -> {
            selectSection(idx, true);
            selectSectionItem(video);
        });
        mCrashRestorer.restorePlayback();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);

        mCrashRestorer.persistHeaderIndex(outState, mCurrent != null ? indexOf(mCurrent) : -1);
        mCrashRestorer.persistVideo(outState, mPresenter.getCurrentVideo());
    }

    /**
     * Keep the proportions of the 960x540 design when the UI is scaled or the screen isn't 16:9
     */
    private void resize(int width, int height) {
        if (getContext() == null || height <= 0) {
            return;
        }

        int stageTop = getResources().getDimensionPixelSize(R.dimen.modern_stage_top);
        int rowHeight = ModernUi.dp(getContext(), 239);
        mStageHeight = Math.max(ModernUi.dp(getContext(), 90), Math.min(Math.round(width * 460 / 960f * 9 / 16), height - stageTop - rowHeight));
        mRowsOffset = stageTop + mStageHeight + ModernUi.dp(getContext(), 9) - getResources().getDimensionPixelSize(R.dimen.modern_header_height);
        resizeStage();
        mLoading.resize(getStageWidth(), mStageHeight, getInfoWidth());
        updateState();

        if (mEarlyError != null) {
            showError(mEarlyError);
            mEarlyError = null;
        }
    }

    private void resizeStage() {
        mStage.getLayoutParams().width = getStageWidth();
        mStage.getLayoutParams().height = mStageHeight;
        mStage.requestLayout();
        mInfo.getLayoutParams().width = getInfoWidth();
        mInfo.getLayoutParams().height = mStageHeight;
        mInfo.requestLayout();
        fitTitles();
    }

    /** Upright in Shorts */
    private int getStageWidth() {
        BrowseSection section = mPreview != null ? mPreview : mCurrent;
        boolean isUpright = section != null && section.getType() == BrowseSection.TYPE_SHORTS_GRID;
        return isUpright ? mStageHeight * 9 / 16 : mStageHeight * 16 / 9;
    }

    private int getInfoWidth() {
        return ((View) mStage.getParent()).getWidth() - getStageWidth()
                - getResources().getDimensionPixelSize(R.dimen.modern_side) * 2 - ModernUi.dp(getContext(), 28);
    }

    /** Without videos the space next to the list would stay blank */
    private void checkChannel() {
        if (isSplit() && !mIsLoading && mPreview == null && mShownFragment instanceof MultiVideoGridFragment && !((MultiVideoGridFragment) mShownFragment).hasVideos()) {
            mLoading.showChannelMessage(MainUIData.instance(getContext()).isUploadsAutoLoadEnabled() ? R.string.channels_no_videos : R.string.channels_hint_load);
        }
    }

    /** A list of channels and the videos of one of them, without the big picture */
    private boolean isSplit() {
        return mCurrent != null && mCurrent.getType() == BrowseSection.TYPE_MULTI_GRID;
    }

    private void setTone(Tone tone) {
        mNav.setTone(tone);
        mProgress.setProgressDrawable(ModernUi.createProgress(getContext(), tone.accent, 0x47FFFFFF, 3));
    }

    // Selected video

    private void onVideoSelected(Video video) {
        if (mNav == null || mPreview != null || mShownFragment instanceof ErrorDialogFragment || mShownFragment instanceof TabError) {
            return;
        }

        boolean isNewSection = mIsLoading;
        endLoading(isSplit() ? 1 : STAGE_DELAY_MS + 300);

        if (video != mVideo) {
            mVideo = video;
            if (isNewSection) {
                mStageImage.setImageDrawable(null); // from the last section
                resizeStage();
            }
            String title = video.getTitle() != null ? video.getTitle() : "";
            String channel = title.equals(ModernUi.getChannel(video)) ? "" : ModernUi.getChannel(video);
            String details = ModernUi.getDetails(video);
            if (isSplit() && !video.hasVideo()) {
                details = getString(MainUIData.instance(getContext()).isUploadsAutoLoadEnabled() ? R.string.channels_hint : R.string.channels_hint_load);
            }

            setText(mTitle, title);
            setText(mChannel, channel);
            setText(mDetails, details);
            setText(mHeaderTitle, title);
            setText(mHeaderDetails, ModernUi.join(channel, details));
            mProgress.setProgress(Math.round(video.percentWatched));
            mProgress.setVisibility(video.percentWatched > 0 ? View.VISIBLE : View.GONE);
            fitTitles();

            mHandler.removeCallbacks(mLoadStage);
            mHandler.postDelayed(mLoadStage, STAGE_DELAY_MS);
        }

        updateState();
    }

    /**
     * A large UI scale leaves little space next to the picture
     */
    private void fitTitles() {
        boolean isSmall = mInfo.getLayoutParams().height < ModernUi.dp(getContext(), 180);
        mInfo.setPadding(0, 0, 0, isSmall ? ModernUi.dp(getContext(), 28) : 0); // the title of the row
        int below = ModernUi.dp(getContext(), mProgress.getVisibility() == View.VISIBLE ? 80 : 62); // the channel, the details, the progress
        float[] sizes = isSmall ? new float[] {22, 18, 15} : mTitle.length() > 60 ? new float[] {26, 23, 20, 17} : new float[] {31, 26, 23, 20};
        ModernUi.fitText(mTitle, mInfo.getLayoutParams().width, mInfo.getLayoutParams().height - mInfo.getPaddingBottom() - below, sizes);
        // One large line or two smaller ones
        int headerWidth = ((View) mHeader.getParent()).getWidth() - getResources().getDimensionPixelSize(R.dimen.modern_side) * 2;
        ModernUi.fitText(mHeaderTitle, headerWidth, ModernUi.dp(getContext(), 48), 24, 20, 17);
    }

    private static void setText(TextView view, String text) {
        view.setText(text);
        view.setVisibility(text.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void loadStage() {
        if (mVideo != null && getContext() != null) {
            ModernUi.loadPicture(mStageImage, mVideo);
        }
    }

    /**
     * Picture + the first row, or the rows only
     */
    private void updateState() {
        if (mNav == null || mRowsOffset == 0 || mPreview != null) {
            return;
        }

        boolean hasVideo = mVideo != null;
        boolean isBrowsing = hasVideo && mIsContentFocused && !isEmpty()
                && (!(mShownFragment instanceof RowsSupportFragment) || ((RowsSupportFragment) mShownFragment).getSelectedPosition() > 0);

        int heading = mShownFragment instanceof RowsSupportFragment ? ModernUi.dp(requireContext(), ROW_HEADING) : 0;
        mIsBrowsing = isBrowsing;
        mHandler.post(this::updateEndNote); // may be in a layout
        move(mContent, hasVideo && !isBrowsing && !isSplit() ? mRowsOffset - heading : 0, 1);
        move(mNav, isBrowsing ? -mRowsOffset / 4f : 0, isBrowsing ? 0 : 1);
        boolean isStageShown = hasVideo && !isBrowsing && !mIsLoading && !isSplit();
        move(mStage, isBrowsing ? -mRowsOffset : 0, isStageShown ? 1 : 0);
        move(mInfo, isBrowsing ? -mRowsOffset : 0, isStageShown ? 1 : 0);
        move(mHeader, isBrowsing ? 0 : mRowsOffset / 4f, isBrowsing ? 1 : 0);
        mStage.setVisibility(View.VISIBLE);
        mInfo.setVisibility(View.VISIBLE);
    }

    private static void move(View view, float translationY, float alpha) {
        view.animate().translationY(translationY).alpha(alpha).setDuration(MOVE_MS).setInterpolator(new DecelerateInterpolator(2));
    }

    // Navigation

    private void onBack() {
        RowPresenter.ViewHolder row = mShownFragment instanceof RowsSupportFragment ?
                ((RowsSupportFragment) mShownFragment).getRowViewHolder(((RowsSupportFragment) mShownFragment).getSelectedPosition()) : null;
        HorizontalGridView grid = row instanceof ListRowPresenter.ViewHolder ? ((ListRowPresenter.ViewHolder) row).getGridView() : null;

        if (grid != null && grid.getSelectedPosition() > 0 && !mEndNote.hasFocus()) {
            if (grid.getSelectedPosition() > 15) {
                grid.setSelectedPosition(0);
            } else {
                grid.setSelectedPositionSmooth(0);
            }
        } else if (!(mShownFragment instanceof MultiVideoGridFragment) || !((MultiVideoGridFragment) mShownFragment).returnToChannels()) {
            mNav.requestTabFocus();
        }
    }

    @Override
    public void onTabFocused(BrowseSection section) {
        mHandler.removeCallbacks(mOpenSection);

        if (section == mCurrent) {
            endPreview();
        } else { // wait until the user stops on a tab
            preview(section);
            mOpenSection = () -> openSection(section);
            mHandler.postDelayed(mOpenSection, SECTION_DELAY_MS);
        }
    }

    @Override
    public void onTabClicked(BrowseSection section) {
        mHandler.removeCallbacks(mOpenSection);

        if (section != mCurrent) {
            mFocusOnContent = true;
            openSection(section);
        } else {
            endPreview();
            focusOnContent(); // before the content is replaced
            mPresenter.onSectionFocused(section.getId()); // refresh
        }
    }

    @Override
    public void onTabLongClicked(BrowseSection section) {
        mPresenter.onSectionLongPressed(section.getId());
    }

    @Override
    public void startMoving(BrowseSection section) {
        mNav.startMoving(section);
    }

    @Override
    public void onTabMoved(BrowseSection section, BrowseSection other) {
        int index = indexOf(other);
        mSections.remove(section);
        mSections.add(index, section);
        mPresenter.moveSection(section, other);
    }

    @Override
    public void onSettingsClicked() {
        String password = GeneralData.instance(getContext()).getSettingsPassword();

        if (password == null) {
            OptionsFragment.openSettings(getContext());
            return;
        }

        SimpleEditDialog.showPassword(getContext(), getString(R.string.enter_settings_password), null, newValue -> {
            if (Utils.passwordMatch(password, newValue)) {
                OptionsFragment.openSettings(getContext());
                return true;
            }
            return false;
        });
    }

    // Sections

    private void preview(BrowseSection section) {
        mPreview = section;
        mHandler.removeCallbacks(mEndIfEmpty);
        showLoading(section);
        mInfo.animate().cancel();
        mInfo.setAlpha(0); // the new text is at the same place
        for (View old : new View[] {mContent, mStage}) {
            old.animate().alpha(0).setDuration(PREVIEW_MS);
        }
    }

    /** Back on the open tab */
    private void endPreview() {
        if (mPreview == null) {
            return;
        }

        mPreview = null;
        if (mIsLoading) { // its videos have been ignored
            openSection(mCurrent);
        } else {
            mLoading.hide(1);
            updateState();
            checkChannel();
        }
    }

    private void showLoading(BrowseSection section) {
        if (mStageHeight > 0) {
            mLoading.resize(getStageWidth(), mStageHeight, getInfoWidth());
        }
        mLoading.show(section);
    }

    private void openSection(BrowseSection section) {
        if (getActivity() == null || getActivity().isFinishing()) {
            return;
        }

        mCurrent = section;
        mIsLoading = true;
        mHandler.removeCallbacks(mEndIfEmpty);
        mMoreCards.hide(); // more videos of the last section
        mProgressBarManager.disableProgressBar();
        if (section != mPreview) {
            mPreview = null;
            showLoading(section);
        }
        mPreview = null;
        mNav.setCurrentSection(section);
        mFactory.createFragment(new PageRow(new SectionHeaderItem(section)));
        show(mFactory.getCurrentFragment());
        updateState();
    }

    private void endLoading(int pictureDelay) {
        if (mIsLoading) {
            mIsLoading = false;
            mProgressBarManager.enableProgressBar();
            mLoading.hide(pictureDelay);
        }
    }

    private void show(Fragment fragment) {
        if (fragment == null || fragment == mShownFragment || mNav == null) {
            return;
        }

        if (fragment instanceof RowsSupportFragment) {
            ((RowsSupportFragment) fragment).setAlignment(ModernUi.dp(requireContext(), ROW_HEADING));
        }

        mFocusOnContent |= mContent.hasFocus(); // the focus is lost with the old fragment
        mShownFragment = fragment;
        FragmentTransaction ft = getChildFragmentManager().beginTransaction();
        ft.replace(R.id.home_content, fragment);
        ft.runOnCommit(this::focusOnContentIfNeeded);
        ft.commitAllowingStateLoss(); // FIX: "Can not perform this action after onSaveInstanceState"
    }

    private int indexOf(BrowseSection section) {
        for (int i = 0; i < mSections.size(); i++) {
            if (mSections.get(i).getId() == section.getId()) {
                return i;
            }
        }

        return -1;
    }

    @Override
    public void addSection(int index, BrowseSection section) {
        if (section == null) {
            return;
        }

        int oldIndex = indexOf(section);

        if (oldIndex != -1) {
            if (index == -1 || index == oldIndex) {
                return;
            }
            mSections.remove(oldIndex);
        }

        mSections.add(index == -1 || index > mSections.size() ? mSections.size() : index, section);
        updateNav();
    }

    @Override
    public void removeSection(BrowseSection section) {
        int index = section != null ? indexOf(section) : -1;

        if (index == -1) {
            return;
        }

        mSections.remove(index);
        updateNav();

        if (mCurrent != null && mCurrent.getId() == section.getId()) {
            mCurrent = null;
            selectSection(Math.max(0, index - 1), false);
        }
    }

    @Override
    public void removeAllSections() {
        mSections.clear();
        mCurrent = null;
        updateNav();
    }

    /**
     * Once for any number of changes
     */
    private void updateNav() {
        mHandler.removeCallbacks(mUpdateNav);
        mHandler.post(mUpdateNav);
    }

    private final Runnable mUpdateNav = () -> {
        if (mNav != null) {
            mNav.setSections(mSections);
        }
    };

    @Override
    public void selectSection(int index, boolean focusOnContent) {
        BrowseSection section = findSection(index);

        if (section == null) {
            return;
        }

        mFocusOnContent = focusOnContent;
        mHandler.removeCallbacks(mOpenSection);

        if (mCurrent != null && mCurrent.getId() == section.getId() && mFactory.getCurrentFragment() != null) {
            endPreview();
            focusOnContentIfNeeded();
            mPresenter.onSectionFocused(section.getId()); // refresh
        } else {
            openSection(section);
        }
    }

    /**
     * Fallback to the nearest section. The settings are a separate screen.
     */
    private BrowseSection findSection(int index) {
        for (int i = Math.min(index, mSections.size() - 1); i >= 0; i--) {
            if (mSections.get(i).getType() != BrowseSection.TYPE_SETTINGS_GRID) {
                return mSections.get(i);
            }
        }

        return null;
    }

    @Override
    public void updateSection(VideoGroup group) {
        if (isIgnored()) {
            return;
        }

        boolean isSync = group.getAction() == VideoGroup.ACTION_SYNC; // a watched video, maybe of another tab
        if (!(mShownFragment instanceof TabError) || !group.isEmpty() && !isSync) { // the message stays while SmartTube tries again
            show(mFactory.getCurrentFragment()); // restore after the error fragment
        }
        mFactory.updateCurrentFragment(group);

        if (isSync && mVideo != null && !mIsLoading && group.getVideos() != null && group.getVideos().contains(mVideo)) { // the progress, a better title
            Video video = mVideo;
            mVideo = null;
            onVideoSelected(video);
        }

        if (isSplit() && group.getPosition() == 1) {
            mHandler.removeCallbacks(mCheckChannel);
            if (!group.isEmpty()) {
                mLoading.hide(1);
            } else if (group.getAction() == VideoGroup.ACTION_REPLACE) {
                mLoading.showChannel();
                mHandler.post(mMoreCards::hide);
            }
        }
    }

    /** The user has moved on before the tab was loaded. See {@link #endPreview()}. */
    private boolean isIgnored() {
        return mPreview != null && mIsLoading;
    }

    @Override
    public void updateSection(SettingsGroup group) {
        // NOP. The settings are a separate screen.
    }

    @Override
    public void clearSection(BrowseSection section) {
        mFactory.clearCurrentFragment();
    }

    @Override
    public void selectSectionItem(int index) {
        mFactory.setCurrentFragmentItemIndex(index);
    }

    @Override
    public void selectSectionItem(Video item) {
        mFactory.selectCurrentFragmentItem(item);
    }

    @Override
    public void showError(ErrorFragmentData data) {
        if (mStageHeight == 0) {
            mEarlyError = data;
            return;
        }

        if (mPreview != null) {
            return;
        }

        if (isSplit() && !isEmpty()) { // only the videos of one channel
            mHandler.removeCallbacks(mCheckChannel);
            mLoading.showChannelMessage(R.string.channels_failed);
            return;
        }

        if (mCurrent == null || mShownFragment instanceof TabError && ((TabError) mShownFragment).isSame(data)) {
            return;
        }

        mVideo = null;
        mIsLoading = true; // until SmartTube tries again with success
        mLoading.showPicture(mCurrent);
        show(new TabError(data, mCurrent, () -> openSection(mCurrent), getInfoWidth(), mStageHeight));
        updateState();
    }

    @Override
    public void focusOnContent() {
        if (mContent != null && mContent.hasFocus()) {
            return; // don't jump to its start
        }

        mFocusOnContent = mContent != null && mContent.getChildCount() > 0 && !mContent.requestFocus(); // try again when it's ready
    }

    private void focusOnContentIfNeeded() {
        if (mFocusOnContent) {
            focusOnContent();
        }
    }

    @Override
    public void showProgressBar(boolean show) {
        if (show && mShownFragment instanceof TabError) { // SmartTube tries again
            return;
        }

        // Essential. Need to run on the main thread.
        mHandler.post(show && !mIsLoading ? () -> mMoreCards.show(mContent) : mMoreCards::hide); // a new tab has the cards of mLoading
        mHandler.post(this::updateEndNote);
        mHandler.removeCallbacks(mEndIfEmpty);
        if (!show && mPreview == null) {
            mHandler.postDelayed(mEndIfEmpty, 1_000);
            mHandler.removeCallbacks(mCheckChannel);
            mHandler.postDelayed(mCheckChannel, 400);
        }
    }

    private String getEndText() {
        // Below the big picture it would be cut off
        return mIsLoading || !mIsBrowsing || mCurrent == null || mPresenter.isIncomplete() ? null : getString(R.string.end_of_tab, mCurrent.getTitle());
    }

    private void updateEndNote() {
        mEndNote.update(mShownFragment instanceof RowsSupportFragment ? ((RowsSupportFragment) mShownFragment).getVerticalGridView() :
                mShownFragment instanceof VideoGridFragment ? ((VideoGridFragment) mShownFragment).getBrowseGrid() : null);
    }

    @Override
    public boolean isProgressBarShowing() {
        return mProgressBarManager.isShowing();
    }

    @Override
    public boolean isEmpty() {
        return mFactory == null || mFactory.isEmpty();
    }

    @Override
    public void updateBadge() {
        // NOP. There is no logo.
    }

    @Override
    public void onPause() {
        super.onPause();

        if (!mIsFragmentCreated) {
            mPresenter.onViewPaused();
        }
    }

    @Override
    public void onResume() {
        super.onResume();

        if (!mIsFragmentCreated) {
            mPresenter.onViewResumed();
        }

        mIsFragmentCreated = false;
    }

    @Override
    public void onDestroyView() {
        mHandler.removeCallbacksAndMessages(null);
        ((LeanbackActivity) requireActivity()).getBackgroundManager().setOnVideoSelected(null);
        ((LeanbackActivity) requireActivity()).getBackgroundManager().setOnTone(null);
        mFactory.cleanup();
        mNav = null;

        super.onDestroyView();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        mPresenter.onViewDestroyed();
    }
}
