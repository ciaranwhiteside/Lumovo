package com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.tweaks;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import com.liskovsoft.sharedutils.prefs.GlobalPreferences;
import com.liskovsoft.smartyoutubetv2.tv.R;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.Set;
import java.util.TreeSet;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = Application.class)
public class ModernPlayerRowTest {
    private final Application app = RuntimeEnvironment.getApplication();

    @Test
    public void theNewPlayerRowHasEveryViewTheLegacyRowHas() {
        GlobalPreferences.instance(app);
        app.setTheme(R.style.App_Theme_Modern_Player);

        Set<String> missing = ids(inflate(R.layout.lb_playback_transport_controls_row));
        missing.removeAll(ids(inflate(R.layout.modern_playback_controls_row)));
        // Containers that only the Legacy arrangement needs
        missing.remove("separate_time");
        missing.remove("current_time_wrapper");
        assertEquals(new TreeSet<String>(), missing);

        // The presenter casts the views while binding
        assertTrue(new PlaybackTransportRowPresenter().new ViewHolder(inflate(R.layout.modern_playback_controls_row), null).mProgressBar.isFocusable());
    }

    private View inflate(int layoutResId) {
        return LayoutInflater.from(app).inflate(layoutResId, new FrameLayout(app), false);
    }

    private Set<String> ids(View view) {
        Set<String> result = new TreeSet<>();
        if (view.getId() != View.NO_ID) {
            result.add(app.getResources().getResourceEntryName(view.getId()));
        }
        if (view instanceof ViewGroup) {
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
                result.addAll(ids(((ViewGroup) view).getChildAt(i)));
            }
        }
        return result;
    }
}
