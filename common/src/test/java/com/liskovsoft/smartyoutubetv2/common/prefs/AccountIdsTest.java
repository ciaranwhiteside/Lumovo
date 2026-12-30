package com.liskovsoft.smartyoutubetv2.common.prefs;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import android.app.Application;

import com.liskovsoft.googlecommon.service.oauth.YouTubeAccount;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.sharedutils.prefs.GlobalPreferences;
import com.liskovsoft.youtubeapi.service.YouTubeSignInService;
import com.liskovsoft.youtubeapi.service.internal.YouTubeAccountManager;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.lang.reflect.Field;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = Application.class)
public class AccountIdsTest {
    private final Application app = RuntimeEnvironment.getApplication();

    @Before
    public void startWithTheDataOfSmartTube() throws Exception {
        GlobalPreferences.sInstance = null;
        signIn();
        restart();
        AppPrefs prefs = AppPrefs.instance(app);
        prefs.putString("last_profile_name", "Sam");
        prefs.setData("Sam_state_updater_data", "history of Sam");
        prefs.setData("accounts_data", Helpers.mergeData(true, null, null, Helpers.mergeArray(Helpers.mergeObj("Sam", "1234"))));
    }

    @After
    public void tearDown() throws Exception {
        signIn();
        restart();
    }

    /** The first one is in use */
    private void signIn(String... accounts) {
        GlobalPreferences.instance(app).setMediaServiceAccountData(Helpers.mergeArray((Object[]) accounts));
        YouTubeAccountManager.instance(YouTubeSignInService.instance()).init();
    }

    private static String account(boolean inUse, String name, String email, String page) {
        return Helpers.mergeData(0, name, null, inUse, "token of " + email, email, true, page, null);
    }

    private void restart() throws Exception {
        for (Class<?> type : new Class<?>[] {AppPrefs.class, AccountsData.class}) {
            Field instance = type.getDeclaredField("sInstance");
            instance.setAccessible(true);
            instance.set(null, null);
        }
    }

    private void check(String password, String history) {
        AppPrefs.instance(app).onAccountChanged(YouTubeSignInService.instance().getSelectedAccount());
        assertEquals(password, AccountsData.instance(app).getAccountPassword());
        assertEquals(history, AppPrefs.instance(app).getStateUpdaterData());
    }

    @Test
    public void oldLockAndHistoryAreThereRightAfterTheUpdate() throws Exception {
        signIn(account(true, "Sam", "sam@example.com", null), account(false, "Shop", null, "222"));
        restart();
        assertEquals("history of Sam", AppPrefs.instance(app).getStateUpdaterData());
        assertEquals("1234", AccountsData.instance(app).getAccountPassword());

        // Renamed
        signIn(account(true, "Samuel", "sam@example.com", null), account(false, "Shop", null, "222"));
        restart();
        check("1234", "history of Sam");

        signIn(account(false, "Samuel", "sam@example.com", null), account(true, "Shop", null, "222"));
        check(null, null);
    }

    @Test
    public void accountsWithTheSameNameAreSeparate() throws Exception {
        String main = account(false, "Sam", "sam@example.com", null);
        signIn(account(true, "Sam", "@samsband", "111"), main);
        restart();
        check("1234", "history of Sam"); // was locked before, so it stays locked

        AccountsData.instance(app).setAccountPassword(null);
        AppPrefs.instance(app).setStateUpdaterData("history of the band");
        restart();
        check(null, "history of the band");

        signIn(account(false, "Sam", "@samsband", "111"), account(true, "Sam", "sam@example.com", null));
        check("1234", "history of Sam");

        // Signs in later
        signIn(main, account(true, "Sam", "other@example.com", null));
        restart();
        check(null, null);
    }

    @Test
    public void anAccountWithoutAddressIsKnownByItsName() {
        assertEquals("Sam_No channel", AccountIds.getId(YouTubeAccount.from(account(true, "Sam", "No channel", null))));
        assertNull(YouTubeSignInService.instance().getSelectedAccount());
    }
}
