package com.liskovsoft.smartyoutubetv2.tv.ui.setup;

import android.os.Bundle;
import android.view.ViewGroup;

import androidx.annotation.Nullable;

import com.liskovsoft.smartyoutubetv2.common.app.presenters.YTSignInPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.ViewManager;
import com.liskovsoft.smartyoutubetv2.common.prefs.AppPrefs;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.common.misc.MotherActivity;
import com.liskovsoft.smartyoutubetv2.tv.ui.modern.ModernUi;
import com.liskovsoft.smartyoutubetv2.tv.ui.modern.SceneView;

/**
 * First boot: sign in or skip.<br/>
 * Shown on every launch until finished (see AppPrefs#isSetupPending).
 */
public class SetupActivity extends MotherActivity {
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_setup);

        SceneView scene = new SceneView(this);
        ((ViewGroup) findViewById(R.id.setup_root)).addView(scene, 0);
        scene.show(SceneView.SETUP, 0);
        ModernUi.setFont(findViewById(R.id.setup_name), R.font.archivo_medium);
        ModernUi.setTitleFont(findViewById(R.id.setup_title));
        ModernUi.setFont(findViewById(R.id.setup_desc), R.font.archivo_regular);
        ModernUi.styleButton(findViewById(R.id.setup_signin), R.drawable.modern_ic_chan);
        ModernUi.styleButton(findViewById(R.id.setup_skip), R.drawable.modern_ic_play);

        findViewById(R.id.setup_signin).setOnClickListener(v -> finishSetup(true));
        findViewById(R.id.setup_skip).setOnClickListener(v -> finishSetup(false));
        findViewById(R.id.setup_signin).requestFocus();
    }

    private void finishSetup(boolean signIn) {
        AppPrefs.instance(this).finishSetup();

        if (signIn) {
            YTSignInPresenter.instance(this).start(); // returns to the home screen when closed
        } else {
            ViewManager.instance(this).startDefaultView();
        }

        finish();
    }
}
