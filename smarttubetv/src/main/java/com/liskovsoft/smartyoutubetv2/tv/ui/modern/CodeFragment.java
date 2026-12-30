package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.CategoryEmptyError;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AddDevicePresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.SignInPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.AddDeviceView;
import com.liskovsoft.smartyoutubetv2.common.app.views.SignInView;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil;

/**
 * A code to enter on the phone: sign in or link a device
 */
public class CodeFragment extends Fragment implements SignInView, AddDeviceView {
    private static final String IS_SIGN_IN = "is_sign_in";
    private boolean mIsSignIn;
    private String mFullSignInUrl;

    public static CodeFragment create(boolean isSignIn) {
        Bundle args = new Bundle();
        args.putBoolean(IS_SIGN_IN, isSignIn);
        CodeFragment result = new CodeFragment();
        result.setArguments(args);
        return result;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        mIsSignIn = requireArguments().getBoolean(IS_SIGN_IN);

        if (mIsSignIn) {
            SignInPresenter.instance(getContext()).setView(this);
        } else {
            AddDevicePresenter.instance(getContext()).setView(this);
        }
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.modern_code, container, false);
        TextView title = root.findViewById(R.id.code_title);
        TextView code = root.findViewById(R.id.code_text);
        TextView description = root.findViewById(R.id.code_description);
        TextView done = root.findViewById(R.id.code_done);
        TextView browser = root.findViewById(R.id.code_browser);

        title.setText(mIsSignIn ? R.string.setup_signin : R.string.dialog_add_device);
        ModernUi.setTitleFont(title);
        ModernUi.setTitleFont(code);
        ModernUi.setFont(description, R.font.archivo_regular);
        description.setText(mIsSignIn ? getString(R.string.signin_view_description, "") : getString(R.string.add_device_view_description));
        ModernUi.styleButton(done);
        ModernUi.styleButton(browser);
        done.setOnClickListener(v -> onDone());
        browser.setOnClickListener(v -> {
            if (mFullSignInUrl != null) {
                Utils.openLinkExt(getContext(), mFullSignInUrl);
            }
        });
        browser.setVisibility(mIsSignIn ? View.VISIBLE : View.GONE);
        ModernUi.clip(root.findViewById(R.id.code_picture), 20);
        done.requestFocus();
        return root;
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        if (mIsSignIn) {
            SignInPresenter.instance(getContext()).onViewInitialized();
        } else {
            AddDevicePresenter.instance(getContext()).onViewInitialized();
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();

        if (mIsSignIn) {
            SignInPresenter.instance(getContext()).onViewDestroyed();
        } else {
            AddDevicePresenter.instance(getContext()).onViewDestroyed();
        }
    }

    private void onDone() {
        if (mIsSignIn) {
            SignInPresenter.instance(getContext()).onActionClicked();
        } else {
            AddDevicePresenter.instance(getContext()).onActionClicked();
        }
    }

    @Override
    public void showCode(String userCode) {
        if (getView() == null || TextUtils.isEmpty(userCode)) {
            return;
        }

        boolean isCode = isCode(userCode);
        TextView code = getView().findViewById(R.id.code_text);
        code.setText(userCode);
        code.setVisibility(isCode ? View.VISIBLE : View.GONE);

        if (!isCode) {
            boolean isOffline = CategoryEmptyError.isOffline(userCode) || TabError.isDisconnected(getContext());
            ((TextView) getView().findViewById(R.id.code_description)).setText(isOffline ? R.string.error_offline : R.string.error_failed);
            getView().findViewById(R.id.code_picture).setVisibility(View.GONE);
            getView().findViewById(R.id.code_browser).setVisibility(View.GONE);
        }
    }

    /** The presenters send the text of an error in the same way */
    static boolean isCode(String text) {
        return text.matches("[A-Z0-9 -]{4,20}");
    }

    @Override
    public void showCode(String userCode, String signInUrl) {
        showCode(userCode, signInUrl, null);
    }

    @Override
    public void showCode(String userCode, String signInUrl, String fullSignInUrl) {
        if (getView() == null || TextUtils.isEmpty(userCode)) {
            return;
        }

        showCode(userCode);

        if (!isCode(userCode)) {
            return;
        }

        mFullSignInUrl = fullSignInUrl != null ? fullSignInUrl : signInUrl;

        String address = signInUrl.replaceFirst("^https?://", "").replace("/", "\u2060/\u2060"); // never on two lines
        String description = getString(R.string.signin_view_description, address);
        int start = description.indexOf(address);
        ((TextView) getView().findViewById(R.id.code_description)).setText(
                Utils.color(description, Tone.current().accent, start, start + address.length()));

        ImageView picture = getView().findViewById(R.id.code_picture);
        picture.setVisibility(View.VISIBLE);
        Glide.with(this)
                .load(Utils.toQrCodeLink(mFullSignInUrl))
                .apply(ViewUtil.glideOptions())
                .error(R.drawable.activate_account_qrcode)
                .into(picture);
    }

    @Override
    public void close() {
        if (getActivity() != null) {
            getActivity().finish();
        }
    }
}
