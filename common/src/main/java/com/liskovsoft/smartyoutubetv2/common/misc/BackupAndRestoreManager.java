package com.liskovsoft.smartyoutubetv2.common.misc;

import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build.VERSION;
import android.os.Environment;
import android.os.Handler;

import androidx.core.util.Consumer;

import com.liskovsoft.sharedutils.helpers.FileHelpers;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.sharedutils.helpers.MessageHelpers;
import com.liskovsoft.sharedutils.helpers.PermissionHelpers;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.sharedutils.rx.RxHelper;
import com.liskovsoft.smartyoutubetv2.common.R;
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData;
import com.liskovsoft.smartyoutubetv2.common.prefs.HiddenPrefs;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public class BackupAndRestoreManager implements MotherActivity.OnPermissions {
    private static final String TAG = BackupAndRestoreManager.class.getSimpleName();
    private static final String BACKUP_DIR_NAME = "Backup";
    private final Context mContext;
    private static final String SHARED_PREFS_SUBDIR = "shared_prefs";
    private static final String FILES_SUBDIR = "files";
    private final File mSharedPrefsDir;
    private final File mFilesDir;
    private final List<File> mBackupDirs;
    private final BackupAndRestoreHelper mHelper;
    private final boolean mForceApi30;
    private Runnable mPendingHandler;

    public interface OnBackupNames {
        void onBackupNames(List<String> backupNames);
    }

    public BackupAndRestoreManager(Context context) {
        this(context, false);
    }

    public BackupAndRestoreManager(Context context, boolean forceApi30) {
        mContext = context;
        mForceApi30 = forceApi30;

        mHelper = new BackupAndRestoreHelper(context);

        mSharedPrefsDir = new File(mContext.getApplicationInfo().dataDir, SHARED_PREFS_SUBDIR);
        mFilesDir = FileHelpers.getFilesDir(context);

        mBackupDirs = new ArrayList<>();
    }

    private void initBackupDirs() {
        if (!mBackupDirs.isEmpty()) {
            return;
        }

        File externalDir = getExternalStorageDirectory();
        // Main backup dir
        mBackupDirs.add(createBackupDir(new File(externalDir, String.format("data/%s", mContext.getPackageName()))));

        File dataDir = new File(externalDir, "data");

        if (!dataDir.exists()) {
            dataDir.mkdirs();
        }

        File[] appDirs = dataDir.listFiles();

        if (appDirs == null) {
            return;
        }

        // Fallback dirs: in case multiple app flavors installed
        for (File appDir : appDirs) {
            File backupDir = createBackupDir(appDir);
            if (!mBackupDirs.contains(backupDir)) {
                mBackupDirs.add(backupDir);
            }
        }
    }

    private File createBackupDir(File appDir) {
        return new File(appDir, BACKUP_DIR_NAME);
    }

    private File getExternalStorageDirectory() {
        File result;

        if (hasAccessOnlyToAppFolders()) {
            result = FileHelpers.getExternalMediaDirectory(mContext);
        } else {
            result = Environment.getExternalStorageDirectory();
        }

        return result;
    }

    public void checkPermAndRestore() {
        List<String> backupNames = getBackupNames();

        if (!backupNames.isEmpty()) {
            checkPermAndRestore(backupNames.get(0));
        }
    }

    public void checkPermAndRestore(String backupName) {
        if (backupName == null) {
            return;
        }

        if (FileHelpers.isExternalStorageReadable()) {
            if (hasStoragePermissions(mContext)) {
                restoreData(backupName);
            } else {
                mPendingHandler = () -> restoreData(backupName);
                verifyStoragePermissionsAndReturn();
            }
        }
    }

    /**
     * @param onResult gets true once the whole backup is saved
     */
    public void checkPermAndBackup(Consumer<Boolean> onResult) {
        if (!FileHelpers.isExternalStorageWritable()) {
            onResult.accept(false);
        } else if (hasStoragePermissions(mContext)) {
            RxHelper.execute(RxHelper.fromCallable(this::backupData), onResult::accept, error -> onResult.accept(false));
        } else {
            mPendingHandler = () -> checkPermAndBackup(onResult);
            verifyStoragePermissionsAndReturn();
        }
    }

    /**
     * Not for the main thread
     * @return false if the backup couldn't be saved. The previous one is still there then.
     */
    public boolean backupData() {
        synchronized (BackupAndRestoreManager.class) { // the automatic backup may start meanwhile
            File currentBackup = getBackup();
            boolean isSaved = currentBackup != null && hasStoragePermissions(mContext) && backupToDir(currentBackup) && saveDataToZip();
            HiddenPrefs.instance(mContext).setLocalBackupFailed(!isSaved);
            return isSaved;
        }
    }

    /**
     * @return false if the backup couldn't be saved. The target is unchanged then.
     */
    public boolean backupToDir(File target) {
        File copy = new File(target.getPath() + ".new");
        FileHelpers.delete(copy);

        try {
            if (mSharedPrefsDir.isDirectory()) {
                SafeFiles.copy(mSharedPrefsDir, new File(copy, SHARED_PREFS_SUBDIR), file -> Helpers.endsWithAny(file.getName(), Utils.BACKUP_PREFS)
                        && !file.getName().equals(HiddenPrefs.SHARED_PREFERENCES_NAME + ".xml")); // Don't store unique id
            }

            if (mFilesDir.isDirectory()) {
                SafeFiles.copy(mFilesDir, new File(copy, FILES_SUBDIR), file -> Helpers.equalsAny(file.getName(), Utils.BACKUP_DIRS));
            }

            if (FileHelpers.isEmpty(copy)) {
                throw new IOException("There are no settings to save");
            }

            SafeFiles.replace(target, copy);
            return true;
        } catch (IOException e) {
            Log.e(TAG, "Backup failed: %s", e.getMessage());
            return false;
        } finally {
            FileHelpers.delete(copy);
        }
    }

    private void restoreData(String backupName) {
        Log.d(TAG, "App just updated. Restoring data...");

        File currentBackup = getBackupCheck(backupName);

        if (FileHelpers.isEmpty(currentBackup)) {
            Log.d(TAG, "Oops. Backup folder is empty.");
            MessageHelpers.showLongMessage(mContext, "Oops. Backup folder is empty.");
            return;
        }

        try {
            restore(mContext, folder -> SafeFiles.copy(currentBackup, folder, null));
            closeAfterRestore(mContext);
        } catch (IOException e) {
            Log.e(TAG, "Restore failed: %s", e.getMessage());
            MessageHelpers.showLongMessage(mContext, R.string.restore_failed);
        }
    }

    interface Unpacker {
        void unpackTo(File folder) throws IOException;
    }

    /**
     * Replaces the settings once the whole backup is on the device. They stay as they are if it can't be read.
     * @param unpacker puts the folders "shared_prefs" and "files" of the backup into the given one
     */
    static void restore(Context context, Unpacker unpacker) throws IOException {
        File dataDir = new File(context.getApplicationInfo().dataDir);
        File backup = new File(dataDir, "restore");
        File sharedPrefs = new File(backup, SHARED_PREFS_SUBDIR);
        FileHelpers.delete(backup);

        try {
            unpacker.unpackTo(backup);

            if (FileHelpers.isEmpty(backup)) {
                throw new IOException(context.getString(R.string.backup_damaged));
            }

            fixFileNames(context, sharedPrefs);
            SafeFiles.replace(new File(dataDir, SHARED_PREFS_SUBDIR), sharedPrefs);

            // Also removes what the backup doesn't have: the app would prefer it to the older shared_prefs
            for (String name : Utils.BACKUP_DIRS) {
                SafeFiles.replace(new File(FileHelpers.getFilesDir(context), name), new File(backup, FILES_SUBDIR + "/" + name));
            }
        } finally {
            FileHelpers.delete(backup);
        }
    }

    static void closeAfterRestore(Context context) {
        MessageHelpers.showMessage(context, R.string.msg_done);

        // NOTE: Don't restart the app, just kill. The reboot will broke the files.
        // To apply settings we need to kill the app
        new Handler(context.getMainLooper()).postDelayed(() -> Runtime.getRuntime().exit(0), 1_000);
    }

    /**
     * Fix file names from other app versions
     */
    private static void fixFileNames(Context context, File dataDir) throws IOException {
        Collection<File> files = FileHelpers.listFileTree(dataDir);

        String suffix = "_preferences.xml";
        String targetName = context.getPackageName() + suffix;

        for (File file : files) {
            if (file.getName().endsWith(suffix) && !file.getName().endsWith(targetName)) {
                SafeFiles.replace(new File(file.getParentFile(), targetName), file);
            }
        }
    }

    private void verifyStoragePermissionsAndReturn() {
        if (mContext instanceof MotherActivity) {
            ((MotherActivity) mContext).addOnPermissions(this);

            PermissionHelpers.verifyStoragePermissions(mContext);
        }

        if (VERSION.SDK_INT >= 30) { // the system settings are opened, which don't tell the result
            MessageHelpers.showLongMessage(mContext, R.string.storage_permission_needed);
        }
    }

    private File getBackup() {
        File currentBackup = null;

        for (File backupDir : getBackupDirs()) {
            currentBackup = backupDir;
            break;
        }

        return currentBackup;
    }

    private File getBackupCheck(String backupName) {
        File currentBackup = null;

        for (File backupDir : getBackupDirs()) {
            File parentFile = backupDir.getParentFile(); // backupDir: /data/<app_id>/Backup

            if (parentFile == null) {
                continue;
            }

            if (backupDir.exists() && Helpers.equals(parentFile.getName(), backupName)) {
                currentBackup = backupDir;
                break;
            }
        }

        return currentBackup;
    }

    private File getBackupCheck() {
        for (File backupDir : getBackupDirs()) {
            if (backupDir.exists()) {
                return backupDir.getParentFile();
            }
        }

        return null;
    }

    @Override
    public void onPermissions(int requestCode, String[] permissions, int[] grantResults) {
        if (requestCode == PermissionHelpers.REQUEST_EXTERNAL_STORAGE) {
            if (grantResults.length >= 1 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Log.d(TAG, "REQUEST_EXTERNAL_STORAGE permission has been granted");

                if (mPendingHandler != null) {
                    mPendingHandler.run();
                    mPendingHandler = null;
                }
            } else {
                MessageHelpers.showLongMessage(mContext, R.string.storage_permission_needed);
            }
        }
    }

    public String getBackupRootPath() {
        // NOTE: Android 11+ only backup through the file manager (no shared dir)
        if (hasAccessOnlyToAppFolders() && VERSION.SDK_INT > 29) {
            String backupZipName = GeneralData.instance(mContext).getBackupZipName();
            backupZipName = backupZipName != null ? "/" + backupZipName : "";
            return Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS).getAbsolutePath()
                    + "/" + BackupAndRestoreHelper.BACKUP_FOLDER_NAME + backupZipName;
        }

        return getRestoreRootPath();
    }

    public String getRestoreRootPath() {
        // NOTE: Android 11+ only restore through the file manager (no shared dir)
        if (hasAccessOnlyToAppFolders()) {
            return getExternalStorageDirectory().toString();
        }

        return String.format("%s/data", getExternalStorageDirectory());
    }

    public void getBackupNames(OnBackupNames callback) {
        if (FileHelpers.isExternalStorageReadable()) {
            if (hasStoragePermissions(mContext)) {
                if (hasAccessOnlyToAppFolders()) {
                    // Try to restore externally copied backup zip (if any)
                    unpackBackupZip();
                }
                callback.onBackupNames(getBackupNames());
            } else {
                mPendingHandler = () -> callback.onBackupNames(getBackupNames());
                verifyStoragePermissionsAndReturn();
            }
        }
    }

    private List<String> getBackupNames() {
        List<String> names = new ArrayList<>();

        for (File backupDir : getBackupDirs()) {
            File parentFile = backupDir.getParentFile();

            if (parentFile == null) {
                continue;
            }

            if (backupDir.exists()) {
                names.add(parentFile.getName());
            }
        }

        return names;
    }

    private List<File> getBackupDirs() {
        initBackupDirs();

        return mBackupDirs;
    }

    private boolean hasStoragePermissions(Context context) {
        return hasAccessOnlyToAppFolders() || PermissionHelpers.hasStoragePermissions(context);
    }

    public boolean hasBackup() {
        return getBackupCheck() != null;
    }

    // Android 11+: only backup through the file manager (no shared dir)
    private boolean hasAccessOnlyToAppFolders() {
        //return AppInfoHelpers.getRealSdkVersion(mContext) > 29 || mForceApi30;
        return mForceApi30;
    }

    private boolean saveDataToZip() {
        File mediaDir = getExternalStorageDirectory();
        File zipFile = new File(mediaDir, "SmartTubeBackup.zip");
        File newZipFile = new File(mediaDir, "SmartTubeBackup.zip.new");

        try {
            if (!ZipHelper2.zipDirectory(new File(mediaDir, "data"), newZipFile) || !ZipHelper.isComplete(newZipFile)) {
                return false;
            }

            SafeFiles.replace(zipFile, newZipFile);
            return true;
        } catch (IOException e) {
            Log.e(TAG, "Backup failed: %s", e.getMessage());
            return false;
        } finally {
            newZipFile.delete();
        }
    }

    private void unpackBackupZip() {
        File[] files = FileHelpers.getExternalMediaDirectory(mContext).listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.getName().endsWith(".zip")) {
                    try {
                        mHelper.unpackTempZip(file);
                    } catch (IllegalStateException e) {
                        MessageHelpers.showLongMessage(mContext, file.getName() + ": " + e.getMessage());
                    }
                    // More than one zip file
                    //break;
                }
            }
        }
    }
}
