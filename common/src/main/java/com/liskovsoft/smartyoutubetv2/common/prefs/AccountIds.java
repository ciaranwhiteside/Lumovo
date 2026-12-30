package com.liskovsoft.smartyoutubetv2.common.prefs;

import android.content.Context;

import com.liskovsoft.googlecommon.service.oauth.YouTubeAccount;
import com.liskovsoft.mediaserviceinterfaces.oauth.Account;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.sharedutils.prefs.GlobalPreferences;

import java.util.ArrayList;
import java.util.List;

/**
 * SmartTube keeps locks, history and separate settings by the name of the account. Names change and can be the same.
 */
class AccountIds {
    private static final String IS_MOVED = "profiles_by_id";
    private static final String[] PROFILE_KEYS = {
            "state_updater_data", "channel_group_data", "sidebar_data", "blocked_channel_data",
            "general_data", "main_ui_data2", "video_player_data", "video_player_tweaks_data"
    };

    /**
     * Has to be the same after signing in again. Only the first account of a Google account has no page.
     */
    static String getId(Account account) {
        String page = account instanceof YouTubeAccount ? ((YouTubeAccount) account).getPageIdToken() : null;
        if (page != null) {
            return page;
        }

        String email = account.getEmail(); // or a text like "No channel"
        return email != null && email.contains("@") ? email : account.getName() + "_" + email;
    }

    /**
     * The sign in service reads them later, on its own thread
     */
    static List<Account> getStored(Context context) {
        List<Account> result = new ArrayList<>();
        String[] specs = Helpers.splitArray(GlobalPreferences.instance(context).getMediaServiceAccountData());

        if (specs != null) {
            for (String spec : specs) {
                Account account = YouTubeAccount.from(spec);
                if (account != null && account.getName() != null) {
                    result.add(account);
                }
            }
        }

        return result;
    }

    /**
     * Every account gets a copy of what was kept under its name, once
     * @return whether something may have been copied
     */
    static boolean copyProfiles(AppPrefs prefs) {
        if (prefs.getBoolean(IS_MOVED, false)) {
            return false;
        }

        List<Account> accounts = getStored(prefs.getContext());

        if (accounts.isEmpty()) {
            return false; // nobody has signed in yet
        }

        for (Account account : accounts) {
            for (String key : PROFILE_KEYS) {
                String data = prefs.getData(toFileName(account.getName()) + "_" + key);
                if (data != null) {
                    prefs.setData(toFileName(getId(account)) + "_" + key, data);
                }
            }
        }

        prefs.putBoolean(IS_MOVED, true);
        return true;
    }

    static String toFileName(String name) {
        return name.replace(" ", "_").replace("/", "_");
    }
}
