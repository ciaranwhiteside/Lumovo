package com.liskovsoft.smartyoutubetv2.tv;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import android.app.Application;

import com.liskovsoft.sharedutils.prefs.GlobalPreferences;
import com.liskovsoft.smartyoutubetv2.common.prefs.AppPrefs;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.lang.reflect.Field;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = Application.class)
public class LookTest {
    private Application app;

    @Before
    public void setUp() throws Exception {
        app = RuntimeEnvironment.getApplication();
        GlobalPreferences.instance(app);
        restart();
    }

    /** Drops the cached instances, as a new process would. */
    private void restart() throws Exception {
        for (Class<?> type : new Class<?>[] {AppPrefs.class, MainUIData.class}) {
            Field instance = type.getDeclaredField("sInstance");
            instance.setAccessible(true);
            instance.set(null, null);
        }
    }

    @Test
    public void setupStaysPendingUntilFinished() throws Exception {
        assertTrue(AppPrefs.instance(app).isSetupPending());
        AppPrefs.instance(app).setProfileData("main_ui_data2", "written during the first run");
        restart();
        assertTrue(AppPrefs.instance(app).isSetupPending());

        AppPrefs.instance(app).finishSetup();
        restart();
        assertFalse(AppPrefs.instance(app).isSetupPending());
    }

    @Test
    public void aRestoredSmartTubeColorSchemeDoesNotReplaceTheNewLook() {
        MainUIData data = MainUIData.instance(app);
        MainUIData.ColorScheme red = data.getColorSchemes().get(2);
        data.setColorScheme(red);
        assertNotEquals(red, data.getColorScheme());
        assertTrue(data.getColorScheme().browseThemeResId > 0);
        assertTrue(data.getColorScheme().playerThemeResId > 0);
        assertTrue(data.getColorScheme().settingsThemeResId > 0);
    }
}
