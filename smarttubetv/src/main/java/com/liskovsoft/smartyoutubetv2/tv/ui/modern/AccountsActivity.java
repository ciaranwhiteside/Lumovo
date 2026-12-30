package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;
import com.liskovsoft.googlecommon.service.oauth.YouTubeAccount;
import com.liskovsoft.mediaserviceinterfaces.oauth.Account;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.sharedutils.helpers.MessageHelpers;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.YTSignInPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs.AccountSelectionPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.settings.AccountSettingsPresenter;
import com.liskovsoft.smartyoutubetv2.common.misc.MediaServiceManager;
import com.liskovsoft.smartyoutubetv2.common.misc.MediaServiceManager.AccountChangeListener;
import com.liskovsoft.smartyoutubetv2.common.misc.MotherActivity;
import com.liskovsoft.smartyoutubetv2.common.prefs.HiddenAccounts;
import com.liskovsoft.smartyoutubetv2.tv.R;

import java.util.ArrayList;
import java.util.List;

/**
 * Who's watching? Also hides the accounts nobody uses.<br/>
 * Closes like a dialog, so a video that was opened from another app is still there.
 */
public class AccountsActivity extends MotherActivity implements AccountChangeListener {
    private final ToneBackground mBackground = new ToneBackground();
    private final List<Account> mAccounts = new ArrayList<>();
    private TextView mTitle;
    private TextView mHint;
    private ViewGroup mRow;
    private TextView mManage;
    private View mMore;
    private boolean mIsManaging;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.modern_accounts);

        findViewById(R.id.accounts_root).setBackground(mBackground);
        mTitle = findViewById(R.id.accounts_title);
        mHint = findViewById(R.id.accounts_hint);
        mRow = findViewById(R.id.accounts_row);
        mManage = findViewById(R.id.accounts_manage);
        mMore = findViewById(R.id.accounts_more);
        ModernUi.setTitleFont(mTitle);
        ModernUi.setFont(mHint, R.font.archivo_regular);
        ModernUi.styleButton(mManage, R.drawable.modern_ic_eye_off);
        ModernUi.styleButton((TextView) mMore, R.drawable.modern_ic_gear);
        mManage.setOnClickListener(v -> setManaging(!mIsManaging, null));
        mMore.setOnClickListener(v -> AccountSettingsPresenter.instance(this).show());
        MediaServiceManager.instance().addAccountListener(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        update(null); // signed in or out meanwhile
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        MediaServiceManager.instance().removeAccountListener(this);
    }

    @Override
    public void onAccountChanged(Account account) {
        if (!isFinishing()) {
            update(null);
        }
    }

    @Override
    public void onBackPressed() {
        if (mIsManaging) {
            setManaging(false, null);
        } else {
            super.onBackPressed();
        }
    }

    private void setManaging(boolean managing, Account focused) {
        mIsManaging = managing;
        mRow.requestFocus(); // the buttons change
        update(focused != null ? focused : MediaServiceManager.instance().getSelectedAccount());
        mTitle.announceForAccessibility(mTitle.getText() + ". " + mHint.getText());
    }

    /**
     * @param focused null: the same one as before or the one in use
     */
    private void update(@Nullable Account focused) {
        View oldFocus = getCurrentFocus();
        boolean isRowFocused = oldFocus == null || mRow.hasFocus();
        Object focusedTag = focused != null ? focused : isRowFocused && oldFocus != null ? oldFocus.getTag() : null;

        mAccounts.clear();
        MediaServiceManager.instance().loadAccounts(mAccounts::addAll);
        int hidden = mAccounts.size() - HiddenAccounts.getVisible(this, mAccounts).size();
        mIsManaging &= mAccounts.size() > 1;

        mTitle.setText(mIsManaging ? R.string.accounts_manage_title : R.string.accounts_title);
        mHint.setText(mIsManaging ? R.string.accounts_manage_hint : R.string.accounts_hint);
        mHint.setVisibility(mAccounts.size() > 1 ? View.VISIBLE : View.GONE);
        mManage.setText(mIsManaging ? getString(R.string.accounts_done) :
                hidden > 0 ? getString(R.string.accounts_manage_hidden, hidden) : getString(R.string.accounts_manage));
        ModernUi.setButtonIcon(mManage, mIsManaging ? R.drawable.modern_ic_ok : R.drawable.modern_ic_eye_off);
        mManage.setVisibility(mAccounts.size() > 1 ? View.VISIBLE : View.GONE);
        mMore.setVisibility(mIsManaging ? View.GONE : View.VISIBLE);

        mRow.removeAllViews();
        View current = null;
        for (Account account : mAccounts) {
            if (mIsManaging || !HiddenAccounts.isHidden(this, account)) {
                View tile = addAccount(account);
                current = account.isSelected() ? tile : current;
            }
        }
        if (!mIsManaging) {
            View none = addTile(R.string.accounts_none, R.drawable.modern_ic_chan, () -> select(null));
            if (current == null) {
                setBadge(none, R.drawable.modern_ic_ok, true);
                describe(none, getString(R.string.accounts_in_use));
                current = none;
            }
            addTile(R.string.accounts_add, R.drawable.modern_ic_plus, () -> YTSignInPresenter.instance(this).start());
        }

        if (isRowFocused) {
            View tile = focusedTag != null ? mRow.findViewWithTag(focusedTag) : null;
            View target = tile != null ? tile : current != null ? current : mRow.getChildAt(0);
            target.requestFocus();
            // Right-to-left: the first layout of Android's scroll view ends up at the wrong side
            target.post(() -> target.requestRectangleOnScreen(new Rect(0, 0, target.getWidth(), target.getHeight()), true));
        }
    }

    private View addAccount(Account account) {
        String name = Helpers.firstNonNull(account.getName(), account.getEmail(), "");
        String channel = account instanceof YouTubeAccount ? ((YouTubeAccount) account).getChannelName() : null;
        View tile = createTile(account, name);
        TextView letter = tile.findViewById(R.id.account_letter);
        letter.setText(name.isEmpty() ? "" : name.substring(0, name.offsetByCodePoints(0, 1)).toUpperCase());
        letter.setTextColor(ModernUi.TEXT_ON_FOCUS);
        letter.setBackground(ModernUi.createShape(this, Tone.current().accent, 56));
        ModernUi.setFont(letter, R.font.archivo_bold);
        loadPicture(tile, account.getAvatarImageUrl());
        ((TextView) tile.findViewById(R.id.account_detail)).setText(channel != null ? channel : account.getEmail());

        if (mIsManaging) {
            updateHidden(tile, account);
            tile.setOnClickListener(v -> {
                if (account.isSelected()) {
                    MessageHelpers.showLongMessage(this, R.string.accounts_switch_first);
                    return;
                }
                HiddenAccounts.setHidden(this, account, !HiddenAccounts.isHidden(this, account));
                updateHidden(tile, account);
                tile.announceForAccessibility(getString(HiddenAccounts.isHidden(this, account) ? R.string.accounts_hidden : R.string.accounts_shown));
            });
        } else {
            setBadge(tile, account.isSelected() ? R.drawable.modern_ic_ok : 0, true);
            describe(tile, account.isSelected() ? getString(R.string.accounts_in_use) : null);
            tile.setOnClickListener(v -> select(account));
            tile.setOnLongClickListener(v -> {
                setManaging(true, account);
                return true;
            });
        }

        return tile;
    }

    private void updateHidden(View tile, Account account) {
        boolean isHidden = HiddenAccounts.isHidden(this, account);
        setBadge(tile, account.isSelected() ? R.drawable.modern_ic_ok : isHidden ? R.drawable.modern_ic_eye_off : R.drawable.modern_ic_eye, !isHidden);
        tile.findViewById(R.id.account_letter).setAlpha(isHidden ? .3f : 1);
        tile.findViewById(R.id.account_picture).setAlpha(isHidden ? .3f : 1);
        describe(tile, getString(account.isSelected() ? R.string.accounts_in_use : isHidden ? R.string.accounts_hidden : R.string.accounts_shown));
    }

    private View addTile(int nameResId, @DrawableRes int iconResId, Runnable onClick) {
        View tile = createTile(nameResId, getString(nameResId));
        tile.findViewById(R.id.account_letter).setBackground(ModernUi.createShape(this, 0x29FFFFFF, 56));
        ImageView picture = tile.findViewById(R.id.account_picture);
        int padding = ModernUi.dp(this, 32);
        picture.setPadding(padding, padding, padding, padding);
        picture.setImageDrawable(ModernUi.createIcon(this, iconResId, 24, ColorStateList.valueOf(Color.WHITE)));
        tile.setOnClickListener(v -> onClick.run());
        describe(tile, null);
        return tile;
    }

    private View createTile(Object tag, String name) {
        View tile = LayoutInflater.from(this).inflate(R.layout.modern_account, mRow, false);
        tile.setTag(tag);
        GradientDrawable ring = ModernUi.createShape(this, Color.TRANSPARENT, 56);
        ring.setStroke(ModernUi.dp(this, 3), Color.WHITE);
        StateListDrawable background = new StateListDrawable();
        background.addState(new int[] {android.R.attr.state_focused}, ring);
        tile.findViewById(R.id.account_ring).setBackground(background);
        TextView title = tile.findViewById(R.id.account_name);
        title.setText(name);
        ModernUi.setFont(title, R.font.archivo_medium);
        ModernUi.setFont(tile.findViewById(R.id.account_detail), R.font.archivo_regular);
        tile.setOnFocusChangeListener((v, focused) -> {
            v.animate().scaleX(focused ? 1.08f : 1).scaleY(focused ? 1.08f : 1).setDuration(120);
            if (focused) {
                showTone(v);
            }
        });
        mRow.addView(tile);
        return tile;
    }

    private void setBadge(View tile, @DrawableRes int iconResId, boolean isOn) {
        ImageView badge = tile.findViewById(R.id.account_badge);
        badge.setVisibility(iconResId != 0 ? View.VISIBLE : View.GONE);
        if (iconResId != 0) {
            badge.setImageDrawable(ModernUi.createIcon(this, iconResId, 18, ColorStateList.valueOf(isOn ? ModernUi.TEXT_ON_FOCUS : Color.WHITE)));
            badge.setBackground(ModernUi.createShape(this, isOn ? Color.WHITE : ModernUi.TEXT_ON_FOCUS, 14));
        }
    }

    private void describe(View tile, @Nullable String state) {
        tile.setContentDescription(ModernUi.join(((TextView) tile.findViewById(R.id.account_name)).getText().toString(),
                ((TextView) tile.findViewById(R.id.account_detail)).getText().toString(), state));
    }

    private void loadPicture(View tile, String url) {
        if (url == null) {
            return;
        }

        Glide.with(this)
                .asBitmap()
                .load(url.replaceFirst("=s\\d+-", "=s240-")) // made for a small icon
                .circleCrop()
                .disallowHardwareConfig()
                .listener(new RequestListener<Bitmap>() {
                    @Override
                    public boolean onLoadFailed(@Nullable GlideException e, Object model, Target<Bitmap> target, boolean isFirst) {
                        return false; // the letter stays
                    }

                    @Override
                    public boolean onResourceReady(Bitmap picture, Object model, Target<Bitmap> target, DataSource source, boolean isFirst) {
                        tile.setTag(R.id.account_picture, Tone.from(picture));
                        ((TextView) tile.findViewById(R.id.account_letter)).setText(""); // seen through a hidden one
                        if (tile.isFocused()) {
                            showTone(tile);
                        }
                        return false;
                    }
                })
                .into((ImageView) tile.findViewById(R.id.account_picture));
    }

    /** The screen takes the colour of the account */
    private void showTone(View tile) {
        Tone tone = (Tone) tile.getTag(R.id.account_picture);
        mBackground.setTone(tone != null ? tone : Tone.NEUTRAL);
    }

    private void select(@Nullable Account account) {
        AccountSelectionPresenter.instance(this).selectAccount(account);
        finish();
    }
}
