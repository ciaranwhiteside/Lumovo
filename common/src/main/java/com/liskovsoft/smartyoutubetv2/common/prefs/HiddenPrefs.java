package com.liskovsoft.smartyoutubetv2.common.prefs;

import android.annotation.SuppressLint;
import android.content.Context;

import com.liskovsoft.sharedutils.prefs.SharedPreferencesBase;

public class HiddenPrefs extends SharedPreferencesBase {
    @SuppressLint("StaticFieldLeak")
    private static HiddenPrefs sInstance;
    public static final String SHARED_PREFERENCES_NAME = HiddenPrefs.class.getName();
    private static final String UNIQUE_ID = "unique_id";
    private static final String LOCAL_BACKUP_FAILED = "local_backup_failed";
    private static final String DRIVE_BACKUP_FAILED = "drive_backup_failed";

    private HiddenPrefs(Context context) {
        super(context, SHARED_PREFERENCES_NAME);
    }

    public static HiddenPrefs instance(Context context) {
        if (sInstance == null) {
            sInstance = new HiddenPrefs(context.getApplicationContext());
        }

        return sInstance;
    }

    public String getUniqueId() {
        return getString(UNIQUE_ID, null);
    }

    public void setUniqueId(String id) {
        putString(UNIQUE_ID, id);
    }

    public boolean isLocalBackupFailed() {
        return getBoolean(LOCAL_BACKUP_FAILED, false);
    }

    public void setLocalBackupFailed(boolean failed) {
        putBoolean(LOCAL_BACKUP_FAILED, failed);
    }

    public boolean isDriveBackupFailed() {
        return getBoolean(DRIVE_BACKUP_FAILED, false);
    }

    public void setDriveBackupFailed(boolean failed) {
        putBoolean(DRIVE_BACKUP_FAILED, failed);
    }
}
