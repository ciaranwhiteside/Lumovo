package com.liskovsoft.smartyoutubetv2.common.prefs;

import android.content.Context;

import com.liskovsoft.googlecommon.service.oauth.YouTubeAccount;
import com.liskovsoft.mediaserviceinterfaces.oauth.Account;
import com.liskovsoft.sharedutils.helpers.Helpers;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Accounts that stay signed in but aren't offered anymore: signing in adds every YouTube account of a Google account.
 */
public class HiddenAccounts {
    private static final String HIDDEN_ACCOUNTS = "hidden_accounts";

    /**
     * The account in use is never hidden
     */
    public static boolean isHidden(Context context, Account account) {
        return !account.isSelected() && getIds(context).contains(getId(account));
    }

    public static void setHidden(Context context, Account account, boolean hidden) {
        Set<String> ids = getIds(context);

        if (hidden ? ids.add(getId(account)) : ids.remove(getId(account))) {
            AppPrefs.instance(context).setData(HIDDEN_ACCOUNTS, Helpers.mergeArray(ids.toArray()));
        }
    }

    public static List<Account> getVisible(Context context, List<Account> accounts) {
        List<Account> result = new ArrayList<>();
        for (Account account : accounts) {
            if (!isHidden(context, account)) {
                result.add(account);
            }
        }
        return result;
    }

    private static Set<String> getIds(Context context) {
        String[] ids = Helpers.splitArray(AppPrefs.instance(context).getData(HIDDEN_ACCOUNTS));
        return new LinkedHashSet<>(Arrays.asList(ids != null ? ids : new String[0]));
    }

    /**
     * Has to be the same after signing in again. Only the first account of a Google account has no page.
     */
    private static String getId(Account account) {
        String page = account instanceof YouTubeAccount ? ((YouTubeAccount) account).getPageIdToken() : null;
        return page != null ? page : Helpers.mergeObj(account.getName(), account.getEmail());
    }
}
