package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import androidx.core.view.ViewCompat;
import android.animation.ObjectAnimator;
import android.app.Fragment;
import android.app.FragmentManager;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.leanback.widget.VerticalGridView;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.exoplayer2.text.Cue;
import com.google.android.exoplayer2.ui.SubtitleView;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.sharedutils.helpers.KeyHelpers;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.SettingsItem;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.controllers.QualityOptions;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionCategory;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.menu.VideoMenuPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.settings.AccountSettingsPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.AppDialogView;
import com.liskovsoft.smartyoutubetv2.common.app.views.PlaybackView;
import com.liskovsoft.smartyoutubetv2.common.app.views.ViewManager;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.other.SubtitleManager;
import com.liskovsoft.smartyoutubetv2.common.misc.AppDataSourceManager;
import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerTweaksData;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.dialogs.AppDialogFragment;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Options of the New look: the settings screen, a side menu or a card that floats over the video
 */
@SuppressWarnings("deprecation")
public class OptionsFragment extends AppDialogFragment {
    static final int FRAME_SETTINGS = 0;
    static final int FRAME_PANEL = 1;
    static final int FRAME_FLOAT = 2;
    /** Skip a segment, next chapter */
    static final int FRAME_NOTICE = 3;
    static final int FRAME_MESSAGES = 4;
    static final int FLOAT_WIDTH = 378;
    private static final int PANEL_WIDTH = 398;
    /** The video is resized to leave this room */
    private static final int MESSAGES_WIDTH = 355;
    private static final int RAIL_WIDTH = 247;
    private static final int OPTIONS_WIDTH = 369;
    private static final int PREVIEW_WIDTH = 284;
    private static final int PREVIEW_HEIGHT = 159;
    private static final int LOAD_DELAY_MS = 300;
    private static boolean sOpenSettings;
    private final Map<OptionCategory, OptionItem> mSelection = new HashMap<>();
    private FrameLayout mContainer;
    private boolean mIsSettings;
    private boolean mIsOverlay;
    private boolean mIsTransparent;
    private boolean mIsOverVideo;
    private boolean mReplaceRoot;
    private int mFrame = -1;
    private int mId;
    // Settings
    private List<SettingsItem> mItems = Collections.emptyList();
    private VerticalGridView mRail;
    private ImageView mVideoPicture;
    private SceneView mScene;
    private SubtitleView mSubtitles;
    @SuppressWarnings("FieldCanBeLocal") // listens to the changes
    private SubtitleManager mSubtitleManager;
    private TextView mDescription;
    private boolean mIsRailFocused = true;
    private boolean mEnterWhenShown;
    private boolean mIsRunning;
    private int mCurrent = -1;
    /** The options are being loaded (accounts) */
    private int mAwaited = -1;
    private final Runnable mLoadCurrent = () -> openItem(mRail.getSelectedPosition(), false);

    public static void openSettings(Context context) {
        sOpenSettings = true;
        ViewManager.instance(context).startView(AppDialogView.class, true);
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mIsSettings = sOpenSettings;
        sOpenSettings = false;
        mIsOverVideo = ViewManager.instance(getActivity()).getTopView() == PlaybackView.class;
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        FrameLayout root = (FrameLayout) super.onCreateView(inflater, container, savedInstanceState);
        mContainer = root.findViewById(R.id.settings_preference_fragment_container);
        mContainer.setBackground(null);

        if (mIsSettings) {
            root.setBackground(new ToneBackground());
            createSettings(root);
            setFrame(FRAME_SETTINGS);
        }

        return root;
    }

    @Override
    public void onPreferenceStartInitialScreen() {
        if (!mIsSettings) {
            super.onPreferenceStartInitialScreen();
        } else if (Utils.checkActivity(getActivity())) {
            mPresenter.setView(this);
            setRailFocused(true);
            mRail.post(mRail::requestFocus);
            openItem(0, false);
        }
    }

    // Where the options are

    int getDefaultFrame() {
        return mIsSettings ? FRAME_SETTINGS : mIsOverlay ? FRAME_NOTICE : mIsOverVideo ? FRAME_FLOAT : FRAME_PANEL;
    }

    boolean isFloating() {
        return mFrame == FRAME_FLOAT || mFrame == FRAME_NOTICE;
    }

    /** Left edge of the rows */
    int getStart() {
        return mIsSettings ? 24 : 36;
    }

    void setFrame(int frame) {
        if (mFrame == frame) {
            return;
        }

        boolean isFirst = mFrame == -1;
        mFrame = frame;
        Tone tone = Tone.current();
        Drawable background = ModernUi.createSheet(getActivity(), tone);
        FrameLayout.LayoutParams params = (FrameLayout.LayoutParams) mContainer.getLayoutParams();
        params.height = ViewGroup.LayoutParams.MATCH_PARENT;
        params.gravity = Gravity.START;
        params.setMarginStart(0);
        params.setMarginEnd(0);
        params.topMargin = params.bottomMargin = 0;

        switch (frame) {
            case FRAME_SETTINGS:
                params.width = column(OPTIONS_WIDTH);
                params.setMarginStart(column(RAIL_WIDTH));
                background = null;
                break;
            case FRAME_PANEL:
                params.width = dp(PANEL_WIDTH);
                break;
            case FRAME_MESSAGES:
                params.width = dp(MESSAGES_WIDTH);
                params.gravity = PlayerTweaksData.instance(getActivity()).isCommentsPlacedLeft() ? Gravity.START : Gravity.END;
                break;
            default:
                params.width = dp(FLOAT_WIDTH);
                params.height = ViewGroup.LayoutParams.WRAP_CONTENT;
                params.gravity = frame == FRAME_NOTICE ? Gravity.END | Gravity.BOTTOM : Gravity.START | Gravity.TOP;
                params.topMargin = params.bottomMargin = dp(24);
                params.setMarginStart(dp(24));
                params.setMarginEnd(dp(24));
                GradientDrawable rounded = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[] {tone.ground, tone.dark});
                rounded.setCornerRadius(dp(18));
                background = rounded;
        }

        mContainer.setLayoutParams(params);
        mContainer.setBackground(background);
        if (frame == FRAME_PANEL && !mIsOverVideo) { // the menu belongs to one of the videos behind it
            Drawable scrim = new ColorDrawable(0x5C000000);
            ((View) mContainer.getParent()).setBackground(scrim);
            ObjectAnimator.ofInt(scrim, "alpha", 0, 0xFF).setDuration(260).start();
        }
        ViewCompat.setElevation(mContainer, 0); // its shadow is square

        if (isFirst && frame != FRAME_SETTINGS) {
            boolean isRight = (params.gravity & Gravity.END) == Gravity.END;
            mContainer.setTranslationX((isRight != isRtl() ? 1 : -1) * (params.width + dp(48)));
            mContainer.animate().translationX(0).setDuration(260).setInterpolator(new DecelerateInterpolator(2));
        }
    }

    private boolean isRtl() {
        return getResources().getConfiguration().getLayoutDirection() == View.LAYOUT_DIRECTION_RTL;
    }

    // Pages

    @Override
    public void show(List<OptionCategory> categories, CharSequence title, boolean isExpandable, boolean isTransparent, boolean isOverlay, int id) {
        if (!Utils.checkActivity(getActivity())) {
            return;
        }

        if (mIsSettings && !beginSettings()) {
            return;
        }

        mIsTransparent = canGoBack() ? mIsTransparent : isTransparent;
        mIsOverlay = isOverlay;
        mId = id;

        if (isExpandable && categories != null && categories.size() == 1) {
            OptionCategory category = categories.get(0);
            if (category.type == OptionCategory.TYPE_SINGLE_BUTTON) {
                category.options.get(0).onSelect(true); // the same as in Legacy
            } else if (category.options != null) {
                openCategory(category);
            }
        } else {
            startPreferenceFragment(OptionsPage.create(categories, title, getMenuVideo(title)));
        }
    }

    void openCategory(OptionCategory category) {
        if (category.isMessages()) {
            if (!mIsSettings) {
                setFrame(FRAME_MESSAGES);
            }
            onPreferenceDisplayDialog(null, mManager.createPreference(category));
        } else {
            startPreferenceFragment(OptionsPage.create(category));
        }
    }

    private static Video getMenuVideo(CharSequence title) {
        Video video = VideoMenuPresenter.sVideoHolder.get();
        return video != null && title != null && title.toString().equals(video.getTitle()) && video.getCardImageUrl() != null ? video : null;
    }

    @Override
    public void startPreferenceFragment(@NonNull Fragment fragment) {
        if (!mReplaceRoot) {
            super.startPreferenceFragment(fragment);
            return;
        }

        mReplaceRoot = false;
        removePages();
        getChildFragmentManager().beginTransaction()
                .replace(R.id.settings_preference_fragment_container, fragment, PREFERENCE_FRAGMENT_TAG)
                .commitAllowingStateLoss();
    }

    private void removePages() {
        try {
            getChildFragmentManager().popBackStackImmediate(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        } catch (IllegalStateException e) { // state has been saved
            e.printStackTrace();
        }
    }

    /**
     * Chosen by the user or the initial one. The options themselves don't know about each other.
     */
    OptionItem getSelected(OptionCategory category) {
        OptionItem result = mSelection.get(category);

        if (result == null) {
            for (OptionItem item : category.options) {
                result = item.isSelected() && item.getData() != QualityOptions.MORE ? item : result;
            }
        }

        return result;
    }

    void select(OptionCategory category, OptionItem item) {
        if (item.getData() != QualityOptions.MORE) {
            mSelection.put(category, item);
        }
        item.onSelect(true);

        if (item.getData() != QualityOptions.MORE && !canGoBack()
                && Helpers.findFirst(category.options, option -> option.getData() == QualityOptions.MORE) != null) {
            mContainer.postDelayed(this::finish, 250); // the check mark has been seen
        }
    }

    boolean canPageFocus() {
        return !mIsSettings || !mIsRailFocused;
    }

    @Override
    public void clearBackstack() {
        mReplaceRoot = true;
    }

    @Override
    public boolean isTransparent() {
        return mIsTransparent;
    }

    @Override
    public boolean isOverlay() {
        return mIsOverlay;
    }

    @Override
    public int getViewId() {
        return mId;
    }

    /**
     * Back a page: Left. Close: Right, Menu.
     */
    public boolean onKey(KeyEvent event) {
        int keyCode = event.getKeyCode();
        boolean isPressed = event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0;

        if (KeyHelpers.isMenuKey(keyCode)) {
            if (isPressed) {
                finish();
            }
            return true;
        }

        if (mIsSettings && KeyHelpers.isBackKey(keyCode) && !mIsRailFocused && !canGoBack()) {
            if (event.getAction() == KeyEvent.ACTION_UP) {
                focusRail();
            }
            return true;
        }

        if (!KeyHelpers.isLeftRightKey(keyCode)) {
            return false;
        }

        if (!isPressed) {
            return true;
        }

        boolean isBackward = (keyCode == KeyEvent.KEYCODE_DPAD_LEFT) != isRtl();

        if (!mIsSettings) {
            if (isBackward) {
                goBack();
            } else {
                finish();
            }
        } else if (mIsRailFocused) {
            if (!isBackward) {
                mRail.removeCallbacks(mLoadCurrent);
                openItem(mRail.getSelectedPosition(), true);
            }
        } else if (isBackward) {
            if (canGoBack()) {
                goBack();
            } else {
                focusRail();
            }
        }

        return true;
    }

    // Settings

    private void createSettings(FrameLayout root) {
        Context context = root.getContext();
        // The home screen: some of the settings open a window after closing this one
        mItems = AppDataSourceManager.instance().getSettingItems(BrowsePresenter.instance(getActivity()).getContext());

        FrameLayout railBox = new FrameLayout(context);
        railBox.setBackgroundColor(0x47000000);
        mRail = ModernUi.createList(context, 36, 27, 16);
        mRail.setAdapter(new RailAdapter());
        railBox.addView(mRail);
        root.addView(railBox, new FrameLayout.LayoutParams(column(RAIL_WIDTH), ViewGroup.LayoutParams.MATCH_PARENT, Gravity.START));

        FrameLayout preview = new FrameLayout(context);
        ModernUi.clip(preview, 14);
        mScene = new SceneView(context);
        preview.addView(mScene);
        mVideoPicture = new ImageView(context);
        preview.addView(mVideoPicture);
        Video video = ModernUi.getLastVideo();
        if (video != null) { // behind the subtitles
            ModernUi.loadPicture(mVideoPicture, video);
        }

        // Laid out as on the whole screen, then made smaller
        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        float scale = column(PREVIEW_WIDTH) / (float) screenWidth;
        mSubtitles = new SubtitleView(context);
        mSubtitles.setPivotX(0);
        mSubtitles.setPivotY(0);
        mSubtitles.setScaleX(scale);
        mSubtitles.setScaleY(scale);
        FrameLayout subtitleBox = new FrameLayout(context) {
            @Override
            protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                super.onMeasure(widthMeasureSpec, heightMeasureSpec);
                mSubtitles.measure(MeasureSpec.makeMeasureSpec(screenWidth, MeasureSpec.EXACTLY),
                        MeasureSpec.makeMeasureSpec(screenWidth * 9 / 16, MeasureSpec.EXACTLY));
            }

            @Override
            protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
                mSubtitles.layout(0, 0, mSubtitles.getMeasuredWidth(), mSubtitles.getMeasuredHeight());
            }
        };
        subtitleBox.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        subtitleBox.addView(mSubtitles);
        preview.addView(subtitleBox);
        mSubtitleManager = new SubtitleManager(mSubtitles);
        mSubtitles.setCues(Collections.singletonList(new Cue(getString(R.string.subtitle_sample))));

        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(column(PREVIEW_WIDTH), column(PREVIEW_HEIGHT), Gravity.START);
        params.setMarginStart(column(628));
        params.topMargin = dp(75);
        root.addView(preview, params);

        mDescription = ModernUi.createText(context, R.font.archivo_regular, 16, 8);
        mDescription.setLineSpacing(0, 1.25f);
        params = new FrameLayout.LayoutParams(column(PREVIEW_WIDTH), ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.START);
        params.setMarginStart(column(628));
        params.topMargin = dp(75) + column(PREVIEW_HEIGHT) + dp(16);
        root.addView(mDescription, params);
    }

    /**
     * By name, so that settings added by SmartTube later simply have no description
     */
    private String getDescription(SettingsItem item) {
        int id = getResources().getIdentifier(getIconName(item) + "_desc", "string", getActivity().getPackageName());
        return id != 0 ? getString(id) : "";
    }

    /** What the focused option does, next to the settings */
    void showHelp(CharSequence title) {
        if (mIsSettings && mCurrent != -1) {
            int text = OptionHelp.getText(getActivity(), title);
            mDescription.setText(text != 0 ? getString(text) : getDescription(mItems.get(mCurrent)));
        }
    }

    private String getIconName(SettingsItem item) {
        return item.imageResId > 0 ? getResources().getResourceEntryName(item.imageResId) : "";
    }

    private int getIcon(SettingsItem item) {
        switch (getIconName(item)) {
            case "settings_account": return R.drawable.modern_ic_chan;
            case "settings_cast": return R.drawable.modern_ic_cast;
            case "settings_language": return R.drawable.modern_ic_globe;
            case "settings_app": return R.drawable.modern_ic_gear;
            case "settings_main_ui": return R.drawable.modern_ic_layout;
            case "settings_player": return R.drawable.modern_ic_play;
            case "settings_afr": return R.drawable.modern_ic_afr;
            case "settings_subtitles": return R.drawable.modern_ic_cc;
            case "settings_search": return R.drawable.modern_ic_search;
            case "settings_block": return R.drawable.modern_ic_skip;
            case "settings_dearrow": return R.drawable.modern_ic_eye;
            case "settings_backup": return R.drawable.modern_ic_cloud;
            case "settings_about": return R.drawable.modern_ic_info;
            default: return item.imageResId > 0 ? item.imageResId : R.drawable.modern_ic_gear; // added by SmartTube later
        }
    }

    private void openItem(int position, boolean enter) {
        if (position < 0 || position >= mItems.size() || !Utils.checkActivity(getActivity())) {
            return;
        }

        mEnterWhenShown = enter;
        boolean isNew = position != mCurrent;

        if (isNew) {
            mCurrent = position;
            mDescription.setText(getDescription(mItems.get(position)));
            int subtitles = getIconName(mItems.get(position)).equals("settings_subtitles") ? View.VISIBLE : View.GONE;
            mSubtitles.setVisibility(subtitles);
            mVideoPicture.setVisibility(subtitles);
            mScene.show(getIconName(mItems.get(position)), mItems.get(position).imageResId);
            mRail.getAdapter().notifyItemRangeChanged(0, mItems.size(), mItems);
            showTitleOnly(mItems.get(position).title);
        }

        if (isNew || enter && getRootPage() != null && getRootPage().isEmpty() && mAwaited != position) {
            mAwaited = position;
            AccountSettingsPresenter.cancel(); // it may still be loading
            mIsRunning = true;
            mItems.get(position).onClick.run();
            mIsRunning = false;
        } else if (enter && getRootPage() != null && !getRootPage().isEmpty()) {
            enterOptions();
        }
    }

    private void showTitleOnly(CharSequence title) {
        mReplaceRoot = true;
        startPreferenceFragment(OptionsPage.create((List<OptionCategory>) null, title, null));
        getChildFragmentManager().executePendingTransactions();
    }

    private OptionsPage getRootPage() {
        Fragment page = getChildFragmentManager().findFragmentByTag(PREFERENCE_FRAGMENT_TAG);
        return page instanceof OptionsPage ? (OptionsPage) page : null;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();

        if (mIsSettings) {
            AccountSettingsPresenter.cancel();
        }
    }

    /**
     * @return false if these options belong to the settings that the user has already left
     */
    private boolean beginSettings() {
        if (mAwaited == -1) {
            return !mIsRailFocused; // opened from an option, or too late
        }

        boolean isCurrent = mIsRunning || mAwaited == mCurrent;
        mAwaited = -1;

        if (isCurrent) {
            mReplaceRoot = true;
            if (mEnterWhenShown) {
                mEnterWhenShown = false;
                setRailFocused(false);
            }
        }

        return isCurrent;
    }

    private void enterOptions() {
        setRailFocused(false);
        getRootPage().requestFocus();
    }

    /**
     * With a mouse or a finger, the options can be used without entering them
     */
    void onOptionClicked() {
        if (mIsSettings && mIsRailFocused) {
            setRailFocused(false);
        }
    }

    private void focusRail() {
        showHelp(null);
        setRailFocused(true);
        mRail.requestFocus();
    }

    /**
     * Only one side can have the focus, even while the pages are changed
     */
    private void setRailFocused(boolean isFocused) {
        mIsRailFocused = isFocused;
        mRail.setDescendantFocusability(isFocused ? ViewGroup.FOCUS_AFTER_DESCENDANTS : ViewGroup.FOCUS_BLOCK_DESCENDANTS);
        mContainer.setDescendantFocusability(isFocused ? ViewGroup.FOCUS_BLOCK_DESCENDANTS : ViewGroup.FOCUS_AFTER_DESCENDANTS);
    }

    /**
     * The settings always share the whole width of the screen, however large the UI scale is
     */
    private int column(int value) {
        return Math.min(dp(value), getResources().getDisplayMetrics().widthPixels * value / 960);
    }

    private int dp(float value) {
        return ModernUi.dp(getActivity(), value);
    }

    private class RailAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            TextView view = ModernUi.createText(parent.getContext(), R.font.archivo_medium, 16, 1);
            view.setGravity(Gravity.CENTER_VERTICAL);
            view.setPadding(dp(12), 0, dp(12), 0);
            view.setFocusable(true);
            view.setBackground(ModernUi.createRowBackground(parent.getContext(), Tone.current(), 10));
            ModernUi.zoom(view, 1.05f);
            view.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(36)));
            view.setOnFocusChangeListener((v, hasFocus) -> {
                if (hasFocus) { // wait until the user stops
                    mRail.removeCallbacks(mLoadCurrent);
                    mRail.postDelayed(mLoadCurrent, LOAD_DELAY_MS);
                }
            });
            view.setOnClickListener(v -> {
                mRail.removeCallbacks(mLoadCurrent);
                openItem(mRail.getSelectedPosition(), true);
            });
            return new RecyclerView.ViewHolder(view) {};
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            TextView view = (TextView) holder.itemView;
            view.setText(mItems.get(position).title);
            ModernUi.setFont(view, position == mCurrent ? R.font.archivo_bold : R.font.archivo_medium);
            ColorStateList color = ColorStateList.valueOf(position == mCurrent ? ModernUi.TEXT : ModernUi.TEXT_SOFT);
            view.setTextColor(color);
            view.setCompoundDrawablePadding(dp(12));
            view.setCompoundDrawablesRelative(ModernUi.createIcon(getActivity(), getIcon(mItems.get(position)), 20, color), null, null, null);
        }

        @Override
        public int getItemCount() {
            return mItems.size();
        }
    }
}
