package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import android.annotation.SuppressLint;
import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.leanback.widget.BrowseFrameLayout;

import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection;
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.CategoryEmptyError;
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.ErrorFragmentData;
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.PasswordError;
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.SignInError;
import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * A tab without videos: what belongs here or what went wrong, and what to do about it.<br/>
 * It's next to the picture of the tab, at the place of the text of {@link TabLoading}.
 */
@SuppressLint("ValidFragment") // the sections are always created from scratch, see HomeFragment.onCreate
public class TabError extends Fragment {
    private final ErrorFragmentData mData;
    private final BrowseSection mSection;
    private final Runnable mRetry;
    private final int mWidth;
    private final int mHeight;
    private boolean mIsDisconnected;

    public TabError() {
        this(null, null, null, 0, 0);
    }

    TabError(ErrorFragmentData data, BrowseSection section, Runnable retry, int width, int height) {
        mData = data;
        mSection = section;
        mRetry = retry;
        mWidth = width;
        mHeight = height;
    }

    /** SmartTube tries again every 30 seconds */
    boolean isSame(ErrorFragmentData data) {
        return mData != null && (getContext() == null || mIsDisconnected == isDisconnected(getContext())) && mData.getClass() == data.getClass() && Helpers.equals(mData.getActionText(), data.getActionText());
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        Context context = requireContext();
        BrowseFrameLayout root = new BrowseFrameLayout(context);
        root.setClipChildren(false);

        if (mData == null) {
            return root;
        }

        mIsDisconnected = isDisconnected(context);
        LinearLayout texts = new LinearLayout(context);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setClipChildren(false);
        texts.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = ModernUi.createText(context, R.font.archivo_title, 31, 2);
        title.setText(mSection.getTitle());
        texts.addView(title);
        TextView message = ModernUi.createText(context, R.font.archivo_regular, 16, 5);
        message.setLineSpacing(0, 1.15f);
        message.setText(getMessage(context, mData, mSection));
        message.setPadding(0, ModernUi.dp(context, 12), 0, ModernUi.dp(context, 20));
        texts.addView(message);

        LinearLayout buttons = new LinearLayout(context);
        texts.addView(buttons);

        if (mData.getActionText() != null && !mIsDisconnected) {
            addButton(buttons, mData.getActionText(), mData instanceof PasswordError ? R.drawable.modern_ic_lock : R.drawable.modern_ic_chan, v -> mData.onAction());
        }

        if (!(mData instanceof SignInError) || getEmptyText(context, mSection) == 0 || mIsDisconnected) { // otherwise signing in is what helps
            addButton(buttons, getString(R.string.error_retry), R.drawable.modern_ic_retry, v -> mRetry.run());
        }

        String error = getTechnicalError(context, mData);
        if (error != null) {
            // Below the picture, for people who report the problem
            TextView details = ModernUi.createText(context, R.font.archivo_regular, 13, 10);
            details.setText(error);
            details.setAlpha(.7f);
            details.setVisibility(View.GONE);
            BrowseFrameLayout.LayoutParams params = new BrowseFrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            int side = getResources().getDimensionPixelSize(R.dimen.modern_side);
            params.setMargins(side, getTop() + mHeight + ModernUi.dp(context, 20), side, 0);
            root.addView(details, params);
            addButton(buttons, getString(R.string.error_details), R.drawable.modern_ic_info, v -> {
                boolean isShown = details.getVisibility() == View.VISIBLE;
                details.setVisibility(isShown ? View.GONE : View.VISIBLE);
                ((TextView) v).setText(isShown ? R.string.error_details : R.string.error_details_hide);
            });
        }

        // The home screen keeps Left and Right for itself
        root.setOnFocusSearchListener((focused, direction) -> {
            boolean isForward = direction == (root.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL ? View.FOCUS_LEFT : View.FOCUS_RIGHT);
            return direction == View.FOCUS_LEFT || direction == View.FOCUS_RIGHT ?
                    buttons.getChildAt(buttons.indexOfChild(focused) + (isForward ? 1 : -1)) : null;
        });

        BrowseFrameLayout.LayoutParams params = new BrowseFrameLayout.LayoutParams(mWidth, mHeight);
        params.topMargin = getTop();
        params.setMarginStart(getResources().getDimensionPixelSize(R.dimen.modern_side));
        root.addView(texts, params);
        return root;
    }

    /** The picture starts higher than the content of the tabs */
    private int getTop() {
        return getResources().getDimensionPixelSize(R.dimen.modern_stage_top) - getResources().getDimensionPixelSize(R.dimen.modern_header_height);
    }

    private void addButton(LinearLayout parent, String text, @DrawableRes int iconResId, View.OnClickListener listener) {
        TextView button = new TextView(parent.getContext());
        button.setText(text);
        ModernUi.styleButton(button, iconResId);
        button.setMaxLines(1);
        button.setOnClickListener(listener);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMarginEnd(ModernUi.dp(parent.getContext(), 10));
        parent.addView(button, params);
    }

    static String getMessage(Context context, ErrorFragmentData data, BrowseSection section) {
        String error = getTechnicalError(context, data);

        if (CategoryEmptyError.isOffline(error) || isDisconnected(context)) {
            return context.getString(R.string.error_offline);
        }

        if (error != null) {
            return context.getString(R.string.error_failed);
        }

        if (data.getActionText() != null && !(data instanceof SignInError)) {
            return data.getMessage(); // signed out by YouTube
        }

        int empty = getEmptyText(context, section);

        if (data instanceof SignInError) {
            return empty > 0 ? context.getString(empty) + " " + context.getString(R.string.empty_signin) : context.getString(R.string.empty_other_signin);
        }

        return empty > 0 ? context.getString(R.string.empty_none) + " " + context.getString(empty) : context.getString(R.string.empty_other);
    }

    /** @return 0 if the tab has no text of its own */
    private static int getEmptyText(Context context, BrowseSection section) {
        return context.getResources().getIdentifier("empty_" + TabLoading.getName(context, section), "string", context.getPackageName());
    }

    /** SmartTube shows it as the message */
    @Nullable
    private static String getTechnicalError(Context context, ErrorFragmentData data) {
        String message = data.getMessage();
        return data.getActionText() != null || message == null || message.equals(context.getString(R.string.msg_cant_load_content)) ? null : message;
    }

    /** SmartTube often has no error, only no videos */
    static boolean isDisconnected(Context context) {
        NetworkInfo network = ((ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE)).getActiveNetworkInfo();
        return network == null || !network.isConnected();
    }
}
