package com.liskovsoft.smartyoutubetv2.common.app.models.errors;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;

import androidx.annotation.Nullable;

import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.sharedutils.rx.RxHelper;
import com.liskovsoft.smartyoutubetv2.common.R;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.YTSignInPresenter;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;

public class CategoryEmptyError implements ErrorFragmentData {
    private final Context mContext;
    private final Throwable mError;

    public CategoryEmptyError(Context context, @Nullable Throwable error) {
        mContext = context;
        mError = error;
    }

    @Override
    public void onAction() {
        YTSignInPresenter.instance(mContext).start();
    }

    @Override
    public String getMessage() {
        if (isSignInError()) {
            return mContext.getString(R.string.signin_again);
        }

        String result = mContext.getString(R.string.msg_cant_load_content);
        if (mError != null && !Helpers.containsAny(mError.getMessage(), RxHelper.NULL_RESULT)) {
            String className = mError.getClass().getSimpleName();
            result = String.format("%s: %s", className, Utils.getStackTraceAsString(mError));
            //result = mError.getMessage();
        }
        return result;
    }

    @Override
    public String getActionText() {
        return isSignInError() ? mContext.getString(R.string.action_signin) : null;
    }

    /** The error as text, with its class name */
    public static boolean isOffline(String error) {
        return error != null && Helpers.containsAny(error, "UnknownHostException", "ConnectException", "SocketTimeoutException", "NoRouteToHostException");
    }

    /** SmartTube often has no error, only no videos */
    public static boolean isDisconnected(Context context) {
        NetworkInfo network = ((ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE)).getActiveNetworkInfo();
        return network == null || !network.isConnected();
    }

    private boolean isSignInError() {
        return mError != null && Helpers.startsWith(mError.getMessage(), "AuthError");
    }
}
