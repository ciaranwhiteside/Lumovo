package com.liskovsoft.smartyoutubetv2.common.utils;

import android.content.Context;

import com.liskovsoft.smartyoutubetv2.common.R;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.UiOptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.YTSignInPresenter;

/**
 * Something needs an account: offer to sign in
 */
public class SignInPrompt {
    public static void show(Context context) {
        AppDialogPresenter dialog = AppDialogPresenter.instance(context);
        dialog.appendSingleButton(UiOptionItem.from(context.getString(R.string.setup_signin), item -> {
            dialog.closeDialog();
            YTSignInPresenter.instance(context).start();
        }));
        dialog.appendSingleButton(UiOptionItem.from(context.getString(R.string.cancel), item -> dialog.closeDialog()));
        dialog.showDialog(context.getString(R.string.signin_needed));
    }
}
