package com.liskovsoft.smartyoutubetv2.common.prefs;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;

import com.liskovsoft.googlecommon.service.oauth.YouTubeAccount;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.sharedutils.prefs.GlobalPreferences;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.Arrays;
import java.util.Collections;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = Application.class)
public class HiddenAccountsTest {
    private final YouTubeAccount main = account("Sam", "token", "sam@example.com", null);
    private final YouTubeAccount band = account("Sam", "token", "sam@example.com", "111");
    private final YouTubeAccount shop = account("Shop", "token", null, "222");
    private Application app;

    @Before
    public void setUp() {
        app = RuntimeEnvironment.getApplication();
        GlobalPreferences.instance(app);
        for (YouTubeAccount account : Arrays.asList(main, band, shop)) {
            HiddenAccounts.setHidden(app, account, false);
        }
    }

    private static YouTubeAccount account(String name, String token, String email, String page) {
        return YouTubeAccount.from(Helpers.mergeData(0, name, null, false, token, email, true, page, null));
    }

    @Test
    public void hidesOnlyTheChosenOne() {
        HiddenAccounts.setHidden(app, main, true);
        assertEquals(Arrays.asList(band, shop).toString(), HiddenAccounts.getVisible(app, Arrays.asList(main, band, shop)).toString());

        HiddenAccounts.setHidden(app, main, false);
        assertFalse(HiddenAccounts.isHidden(app, main));
    }

    @Test
    public void staysHiddenAfterRenamingAndSigningInAgain() {
        HiddenAccounts.setHidden(app, band, true);
        HiddenAccounts.setHidden(app, main, true);
        assertTrue(HiddenAccounts.isHidden(app, account("The Band", "new token", "sam@example.com", "111")));
        assertTrue(HiddenAccounts.isHidden(app, account("Sam", "new token", "sam@example.com", null)));
        assertFalse(HiddenAccounts.isHidden(app, account("Sam", "new token", "other@example.com", null)));
    }

    @Test
    public void theAccountInUseIsAlwaysOffered() {
        HiddenAccounts.setHidden(app, shop, true);
        shop.setSelected(true);
        assertEquals(1, HiddenAccounts.getVisible(app, Collections.singletonList(shop)).size());
    }
}
