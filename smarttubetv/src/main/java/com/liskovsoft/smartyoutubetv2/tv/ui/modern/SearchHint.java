package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * The search screen without videos: what can be searched, or why nothing was found
 */
public class SearchHint {
    static final int IDLE = 0;
    static final int NOTHING_FOUND = 1;
    static final int OFFLINE = 2;
    static final int FAILED = 3;
    /** Results that are replaced by others are gone for a moment */
    private static final int DELAY_MS = 300;
    private static final int FADE_MS = 220;
    private final FrameLayout mRoot;
    private final TabScene mScene;
    private final TextView mTitle;
    private final TextView mDetails;
    private boolean mIsLoading;
    private boolean mIsShown;
    private String mError;
    private String mErrorQuery;
    private final Runnable mAppear;

    public SearchHint(Context context) {
        mRoot = new FrameLayout(context);
        mRoot.setAlpha(0);
        mAppear = () -> mRoot.animate().alpha(1).setDuration(FADE_MS);
        int side = context.getResources().getDimensionPixelSize(R.dimen.modern_side);
        int top = ModernUi.dp(context, 218); // below the suggestions
        int screen = context.getResources().getDisplayMetrics().widthPixels;
        int width = screen * 400 / 960;
        int height = width * 9 / 16;

        mScene = new TabScene(context);
        ModernUi.clip(mScene, 16);
        FrameLayout.LayoutParams scene = new FrameLayout.LayoutParams(width, height, Gravity.END);
        scene.topMargin = top;
        scene.setMarginEnd(side);
        mRoot.addView(mScene, scene);

        LinearLayout texts = new LinearLayout(context);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setGravity(Gravity.CENTER_VERTICAL);
        texts.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        mTitle = ModernUi.createText(context, R.font.archivo_title, 31, 3);
        texts.addView(mTitle);
        mDetails = ModernUi.createText(context, R.font.archivo_regular, 16, 4);
        mDetails.setLineSpacing(0, 1.15f);
        mDetails.setPadding(0, ModernUi.dp(context, 12), 0, 0);
        texts.addView(mDetails);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(screen - 2 * side - width - ModernUi.dp(context, 32), height, Gravity.START);
        params.topMargin = top;
        params.setMarginStart(side);
        mRoot.addView(texts, params);
    }

    public void attach(ViewGroup parent) {
        parent.addView(mRoot, 0, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    public void setLoading(boolean isLoading) {
        mIsLoading = isLoading;
        if (isLoading) {
            mError = null;
        }
    }

    public void setError(String error, String query) {
        mError = error;
        mErrorQuery = query;
    }

    /**
     * @param searched the last words that were searched
     * @param current the words in the search field
     */
    public void update(boolean hasVideos, String searched, String current) {
        if (mIsLoading || hasVideos) {
            if (mIsShown) {
                mIsShown = false;
                mRoot.removeCallbacks(mAppear);
                mRoot.animate().cancel();
                mRoot.setAlpha(0);
                mScene.pause();
            }
            return;
        }

        Context context = mRoot.getContext();
        int state = getState(mError, mErrorQuery, TabError.isDisconnected(context), searched, current);
        mTitle.setText(state == NOTHING_FOUND ? context.getString(R.string.search_nothing, current) :
                context.getString(state == IDLE ? R.string.search_idle : R.string.search_failed));
        mDetails.setText(state == IDLE ? R.string.search_idle_desc : state == NOTHING_FOUND ? R.string.search_nothing_desc :
                state == OFFLINE ? R.string.error_offline : R.string.error_failed);

        if (!mIsShown) {
            mIsShown = true;
            mScene.loop("search", R.drawable.modern_ic_search);
            mRoot.postDelayed(mAppear, DELAY_MS);
        }
    }

    static int getState(String error, String errorQuery, boolean isDisconnected, String searched, String current) {
        if (error != null && Helpers.equals(errorQuery, current)) {
            return isDisconnected || TabError.isOffline(error) ? OFFLINE : FAILED;
        }

        return searched != null && searched.equals(current) ? NOTHING_FOUND : IDLE; // other words are being typed
    }
}
