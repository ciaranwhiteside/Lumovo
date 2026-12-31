package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.liskovsoft.sharedutils.helpers.KeyHelpers;
import com.liskovsoft.sharedutils.helpers.MessageHelpers;
import com.liskovsoft.mediaserviceinterfaces.oauth.Account;
import com.liskovsoft.sharedutils.locale.LocaleUtility;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SearchPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.AccountSelectionPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.settings.AccountSettingsPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.settings.LanguageSettingsPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.PlaybackView;
import com.liskovsoft.smartyoutubetv2.common.app.views.ViewManager;
import com.liskovsoft.smartyoutubetv2.common.misc.MediaServiceManager;
import com.liskovsoft.smartyoutubetv2.common.misc.MediaServiceManager.AccountChangeListener;
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.common.prefs.common.DataChangeBase.OnDataChange;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.time.DateTimeView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The top bar: search, sections, clock, settings, account
 */
public class HomeNav extends LinearLayout implements OnDataChange, AccountChangeListener {
    private ImageView mSearch;
    private HorizontalScrollView mScroll;
    private ViewGroup mTabs;
    private TextView mBackgroundVideo;
    private DateTimeView mClock;
    private ImageView mLanguage;
    private View mSettings;
    private View mAccount;
    private TextView mAccountLetter;
    private ImageView mAccountIcon;
    private Listener mListener;
    private int mCurrentId = -1;
    /** Follows Left and Right until it's put down */
    private TextView mMoving;

    public interface Listener {
        void onTabFocused(BrowseSection section);
        void onTabClicked(BrowseSection section);
        void onTabLongClicked(BrowseSection section);
        /** Takes the place of the other one */
        void onTabMoved(BrowseSection section, BrowseSection other);
        void onSettingsClicked();
    }

    public HomeNav(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        LayoutInflater.from(context).inflate(R.layout.modern_home_nav, this);
        init();
    }

    private void init() {
        Context context = getContext();
        mSearch = findViewById(R.id.nav_search);
        mScroll = findViewById(R.id.nav_scroll);
        mTabs = findViewById(R.id.nav_tabs);
        mBackgroundVideo = findViewById(R.id.nav_background_video);
        mClock = findViewById(R.id.nav_clock);
        mLanguage = findViewById(R.id.nav_language);
        mSettings = findViewById(R.id.nav_settings);
        mAccount = findViewById(R.id.nav_account);
        mAccountLetter = findViewById(R.id.nav_account_letter);
        mAccountIcon = findViewById(R.id.nav_account_icon);

        setIcon(mSearch, R.drawable.modern_ic_search);
        setIcon((ImageView) mSettings, R.drawable.modern_ic_gear);
        mLanguage.setBackground(ModernUi.createButtonBackground(context, Color.TRANSPARENT, 16));
        ModernUi.zoom(mLanguage, 1.15f);
        mSearch.setOnClickListener(v -> SearchPresenter.instance(context).startSearch(null));
        mSettings.setOnClickListener(v -> mListener.onSettingsClicked());
        mLanguage.setOnClickListener(v -> LanguageSettingsPresenter.instance(context).show());

        ModernUi.setFont(mBackgroundVideo, R.font.archivo_medium);
        mBackgroundVideo.setBackground(ModernUi.createButtonBackground(context, 0x29FFFFFF, 16));
        ModernUi.zoom(mBackgroundVideo, 1.06f);
        mBackgroundVideo.setTextColor(ModernUi.createButtonText());
        mBackgroundVideo.setCompoundDrawablesRelative(
                ModernUi.createIcon(context, R.drawable.modern_ic_play, 16, ModernUi.createButtonText()), null, null, null);
        mBackgroundVideo.setOnClickListener(v -> ViewManager.instance(context).startView(PlaybackView.class));

        ModernUi.setFont(mClock, R.font.archivo_medium);
        mClock.showDate(false);
        mClock.onTickle(); // replace the initial text

        mAccount.setBackground(ModernUi.createButtonBackground(context, Color.TRANSPARENT, 16));
        ModernUi.zoom(mAccount, 1.25f);
        mAccount.setOnClickListener(v -> AccountSelectionPresenter.instance(context).nextAccountOrDialog());
        mAccount.setOnLongClickListener(v -> {
            AccountSettingsPresenter.instance(context).show();
            return true;
        });
        ModernUi.setFont(mAccountLetter, R.font.archivo_bold);
        setTone(Tone.current());

        MainUIData.instance(context).setOnChange(this);
        updateButtons();
    }

    private void setIcon(ImageView view, int iconResId) {
        view.setImageDrawable(ModernUi.createIcon(getContext(), iconResId, 20, ModernUi.createButtonText()));
        view.setBackground(ModernUi.createButtonBackground(getContext(), Color.TRANSPARENT, 16));
        ModernUi.zoom(view, 1.15f);
    }

    public void setListener(Listener listener) {
        mListener = listener;
    }

    public void setTone(Tone tone) {
        mAccountLetter.setBackground(ModernUi.createShape(getContext(), tone.accent, 16));
    }

    /**
     * Recreates the tabs
     */
    public void setSections(List<BrowseSection> sections) {
        boolean hadFocus = mTabs.hasFocus();

        if (hadFocus) { // don't jump to the neighbour buttons while the tabs are recreated
            mSearch.requestFocus();
        }

        stopMoving();
        mTabs.removeAllViews();
        mSettings.setVisibility(View.GONE);

        for (BrowseSection section : sections) {
            if (section.getType() == BrowseSection.TYPE_SETTINGS_GRID) {
                mSettings.setVisibility(View.VISIBLE);
            } else {
                mTabs.addView(createTab(section));
            }
        }

        updateTabs();

        if (hadFocus) {
            requestTabFocus();
        }
    }

    public void setCurrentSection(BrowseSection section) {
        mCurrentId = section != null ? section.getId() : -1;
        updateTabs();
    }

    private TextView createTab(BrowseSection section) {
        Context context = getContext();
        TextView tab = ModernUi.createText(context, R.font.archivo_medium, 16, 1);
        tab.setText(section.getTitle());
        tab.setTag(section);
        tab.setGravity(Gravity.CENTER_VERTICAL);
        tab.setMaxWidth(ModernUi.dp(context, 220));
        tab.setPadding(ModernUi.dp(context, 12), 0, ModernUi.dp(context, 12), 0);
        tab.setBackground(ModernUi.createButtonBackground(context, Color.TRANSPARENT, 16));
        setCurrent(tab, false);
        tab.setFocusable(true);
        ModernUi.zoom(tab, 1.1f);
        tab.setLayoutParams(new LayoutParams(LayoutParams.WRAP_CONTENT, ModernUi.dp(context, 32)));
        tab.setOnFocusChangeListener((v, focused) -> {
            if (focused) {
                mListener.onTabFocused(section);
            }
        });
        tab.setOnClickListener(v -> mListener.onTabClicked(section));
        tab.setOnLongClickListener(v -> {
            mListener.onTabLongClicked(section);
            return true;
        });
        tab.setOnKeyListener((v, keyCode, event) -> {
            if (!KeyHelpers.isMenuKey(keyCode)) {
                return false;
            }
            if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
                mListener.onTabLongClicked(section);
            }
            return true;
        });
        return tab;
    }

    private void updateTabs() {
        for (int i = 0; i < mTabs.getChildCount(); i++) {
            TextView tab = (TextView) mTabs.getChildAt(i);
            boolean current = ((BrowseSection) tab.getTag()).getId() == mCurrentId;
            if (tab.isSelected() != current) { // otherwise all of them are measured again
                setCurrent(tab, current);
            }
        }
    }

    private static void setCurrent(TextView tab, boolean current) {
        ModernUi.setFont(tab, current ? R.font.archivo_bold : R.font.archivo_medium);
        tab.setTextColor(ModernUi.createButtonText(current ? ModernUi.TEXT : 0xCCFFFFFF));
        tab.setSelected(current);
    }

    /**
     * @return the current tab
     */
    public View findTab() {
        for (int i = 0; i < mTabs.getChildCount(); i++) {
            View tab = mTabs.getChildAt(i);
            if (((BrowseSection) tab.getTag()).getId() == mCurrentId) {
                return tab;
            }
        }

        return mTabs.getChildCount() > 0 ? mTabs.getChildAt(0) : mSettings;
    }

    public void requestTabFocus() {
        findTab().requestFocus();
    }

    /**
     * Step through everything in order. The scrolled tabs would keep the focus otherwise.
     */
    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        int keyCode = event.getKeyCode();

        if (mMoving != null && onMoveKey(event)) {
            return true;
        }

        if (keyCode != KeyEvent.KEYCODE_DPAD_LEFT && keyCode != KeyEvent.KEYCODE_DPAD_RIGHT) {
            return super.dispatchKeyEvent(event);
        }

        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            List<View> views = new ArrayList<>();
            addViews(views, this);
            boolean isRtl = getLayoutDirection() == LAYOUT_DIRECTION_RTL;
            int next = views.indexOf(findFocus()) + ((keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) != isRtl ? 1 : -1);
            if (event.getRepeatCount() == 0) { // the settings are far away otherwise
                next = (next + views.size()) % views.size();
            }
            if (next >= 0 && next < views.size()) {
                views.get(next).requestFocus();
            }
        }

        return true;
    }

    public void startMoving(BrowseSection section) {
        for (int i = 0; i < mTabs.getChildCount(); i++) {
            TextView tab = (TextView) mTabs.getChildAt(i);
            if (((BrowseSection) tab.getTag()).getId() == section.getId()) {
                tab.requestFocus();
                mMoving = tab;
                tab.setCompoundDrawablePadding(ModernUi.dp(getContext(), 7));
                tab.setCompoundDrawablesRelative(ModernUi.createIcon(getContext(), R.drawable.modern_ic_move, 18, tab.getTextColors()), null, null, null);
                MessageHelpers.showMessage(getContext(), R.string.move_tab_hint);
            }
        }
    }

    private void stopMoving() {
        if (mMoving != null) {
            mMoving.setCompoundDrawablesRelative(null, null, null, null);
            mMoving = null;
        }
    }

    private boolean onMoveKey(KeyEvent event) {
        int keyCode = event.getKeyCode();
        if (!mMoving.hasFocus() || !KeyHelpers.isNavigationKey(keyCode) && !KeyHelpers.isConfirmKey(keyCode) && !KeyHelpers.isBackKey(keyCode)) {
            return false; // e.g. the volume
        }

        if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT || keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
            if (event.getAction() == KeyEvent.ACTION_DOWN) {
                View other = ButtonOrder.move(mTabs, mMoving, keyCode == KeyEvent.KEYCODE_DPAD_RIGHT, 0, mTabs.getChildCount() - 1);
                if (other != null) {
                    mListener.onTabMoved((BrowseSection) mMoving.getTag(), (BrowseSection) other.getTag());
                }
            }
        } else if (event.getAction() == KeyEvent.ACTION_UP) { // the whole key belongs to the move
            stopMoving();
        }
        return true;
    }

    private static void addViews(List<View> views, ViewGroup parent) {
        for (int i = 0; i < parent.getChildCount(); i++) {
            View child = parent.getChildAt(i);
            if (child.getVisibility() != VISIBLE) {
                continue;
            }
            if (child.isFocusable() && !(child instanceof HorizontalScrollView)) {
                views.add(child);
            } else if (child instanceof ViewGroup) {
                addViews(views, (ViewGroup) child);
            }
        }
    }

    private void updateButtons() {
        MainUIData data = MainUIData.instance(getContext());
        boolean isAccountEnabled = data.isTopButtonEnabled(MainUIData.TOP_BUTTON_BROWSE_ACCOUNTS);
        boolean isLanguageEnabled = data.isTopButtonEnabled(MainUIData.TOP_BUTTON_CHANGE_LANGUAGE);

        mSearch.setVisibility(data.isTopButtonEnabled(MainUIData.TOP_BUTTON_SEARCH) ? View.VISIBLE : View.GONE);
        mAccount.setVisibility(isAccountEnabled ? View.VISIBLE : View.GONE);
        mLanguage.setVisibility(isLanguageEnabled ? View.VISIBLE : View.GONE);
        mClock.setVisibility(GeneralData.instance(getContext()).isGlobalClockEnabled() ? View.VISIBLE : View.GONE);

        if (isAccountEnabled) {
            updateAccount();
            Utils.postDelayed(this::updateAccount, 1_000); // give a time to engine to fetch an updated icon url
        }

        if (isLanguageEnabled) {
            Locale locale = LocaleUtility.getCurrentLocale(getContext());
            loadCircle(mLanguage, Utils.getCountryFlagUrl(locale.getCountry()), DiskCacheStrategy.ALL);
        }
    }

    private void updateAccount() {
        Account account = MediaServiceManager.instance().getSelectedAccount();
        String name = account == null ? null : account.getName() != null ? account.getName() : account.getEmail();

        mAccountLetter.setText(name != null && !name.isEmpty() ? name.substring(0, name.offsetByCodePoints(0, 1)).toUpperCase() : "");
        mAccount.setContentDescription(getContext().getString(R.string.settings_accounts) + ": " +
                (name != null ? name : getContext().getString(R.string.dialog_account_none)));

        if (account != null && account.getAvatarImageUrl() != null) {
            loadCircle(mAccountIcon, account.getAvatarImageUrl(), DiskCacheStrategy.NONE);
        } else {
            mAccountIcon.setImageDrawable(name != null ? null :
                    ModernUi.createIcon(getContext(), R.drawable.modern_ic_chan, 20, ColorStateList.valueOf(0xFF111111)));
        }
    }

    private void loadCircle(ImageView view, String url, DiskCacheStrategy cache) {
        if (ModernUi.isUsable(getContext())) {
            Glide.with(getContext()).load(url).diskCacheStrategy(cache).circleCrop().into(view);
        }
    }

    private void updateBackgroundVideo() {
        PlaybackPresenter presenter = PlaybackPresenter.instance(getContext());
        Video video = presenter.isRunningInBackground() ? presenter.getVideo() : null;
        mBackgroundVideo.setVisibility(video != null ? View.VISIBLE : View.GONE);
        if (video != null) {
            mBackgroundVideo.setText(video.getTitle());
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasWindowFocus) {
        super.onWindowFocusChanged(hasWindowFocus);

        if (hasWindowFocus) { // pip window closed, dialog closed
            updateBackgroundVideo();
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        MediaServiceManager.instance().addAccountListener(this);
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        MediaServiceManager.instance().removeAccountListener(this);
    }

    @Override
    public void onAccountChanged(Account account) {
        updateAccount();
    }

    @Override
    public void onDataChange() {
        updateButtons();
    }
}
