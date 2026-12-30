package com.liskovsoft.smartyoutubetv2.common.misc;

import android.annotation.SuppressLint;
import android.content.Context;
import android.os.Build;

import com.liskovsoft.googleapi.oauth2.impl.GoogleSignInService;
import com.liskovsoft.sharedutils.helpers.FileHelpers;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.sharedutils.helpers.MessageHelpers;
import com.liskovsoft.sharedutils.rx.RxHelper;
import com.liskovsoft.smartyoutubetv2.common.R;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.UiOptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.GoogleSignInPresenter;
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData;
import com.liskovsoft.smartyoutubetv2.common.prefs.HiddenPrefs;
import com.liskovsoft.smartyoutubetv2.common.utils.AppDialogUtil;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import io.reactivex.disposables.Disposable;
import okhttp3.MediaType;
import okhttp3.RequestBody;

public class GDriveBackupManager {
    @SuppressLint("StaticFieldLeak")
    private static GDriveBackupManager sInstance;
    private final Context mContext;
    private static final String SHARED_PREFS_SUBDIR = "shared_prefs";
    private static final String BACKUP_NAME = "backup.zip";
    private final GoogleSignInService mSignInService;
    private final String mBackupDir;
    private final String mRootBackupDir;
    private final GeneralData mGeneralData;
    private Disposable mBackupAction;
    private Disposable mRestoreAction;

    private GDriveBackupManager(Context context) {
        mContext = context;
        mGeneralData = GeneralData.instance(context);
        mBackupDir = String.format("SmartTubeBackup/%s", context.getPackageName());
        mRootBackupDir = "SmartTubeBackup";
        mSignInService = GoogleSignInService.instance();
    }

    public static GDriveBackupManager instance(Context context) {
        if (sInstance == null) {
            sInstance = new GDriveBackupManager(context);
        }

        return sInstance;
    }

    public static void unhold() {
        sInstance = null;
    }

    public void backup() {
        if (RxHelper.isAnyActionRunning(mBackupAction, mRestoreAction)) {
            MessageHelpers.showMessage(mContext, R.string.wait_data_loading);
            return;
        }

        if (mSignInService.isSigned()) {
            startBackupConfirm();
        } else {
            logIn(this::startBackupConfirm);
        }
    }

    /**
     * Not for the main thread
     * @throws IllegalStateException if the backup couldn't be saved. The previous one is still there then.
     */
    public void backupBlocking() {
        File source = new File(FileHelpers.getExternalMediaDirectory(mContext), "data");
        File zipFile = new File(mContext.getCacheDir(), BACKUP_NAME);
        // don't replace the previous backup with a half one
        if (!new BackupAndRestoreManager(mContext).backupToDir(source) || !ZipHelper.zipFolder(source, zipFile, null)) {
            throw new IllegalStateException(mContext.getString(R.string.backup_failed));
        }

        DriveFiles.signedIn().upload(RequestBody.create(MediaType.parse(DriveFiles.FILE_TYPE), zipFile),
                String.format("%s/%s", getBackupDir(), BACKUP_NAME));
        HiddenPrefs.instance(mContext).setDriveBackupFailed(false);
    }

    public void restore() {
        if (RxHelper.isAnyActionRunning(mBackupAction, mRestoreAction)) {
            MessageHelpers.showMessage(mContext, R.string.wait_data_loading);
            return;
        }

        if (mSignInService.isSigned()) {
            startRestoreConfirm();
        } else {
            logIn(this::startRestoreConfirm);
        }
    }

    private void startBackupConfirm() {
        AppDialogUtil.showConfirmationDialog(mContext, mContext.getString(R.string.app_backup), this::startBackup);
    }

    private void startBackup() {
        MessageHelpers.showLongMessage(mContext, mContext.getString(R.string.app_backup));
        mBackupAction = RxHelper.execute(RxHelper.fromRunnable(this::backupBlocking),
                error -> {
                    MessageHelpers.showLongMessage(mContext, error.getMessage());
                    if (Helpers.startsWith(error.getMessage(), "AuthError")) {
                        logIn(this::startBackupConfirm); // auth data outdated (AuthError: invalid_grant)
                    }
                },
                () -> MessageHelpers.showMessage(mContext, R.string.msg_done));
    }

    private void startRestoreConfirm() {
        //AppDialogUtil.showConfirmationDialog(mContext, mContext.getString(R.string.app_restore), this::startRestoreWrapper);
        showRestoreChooserDialog();
    }

    private void startRestoreOld(String backupDir) {
        startRestore(folder -> {
            DriveFiles drive = DriveFiles.signedIn();
            List<String> names = drive.getNames(backupDir, DriveFiles.FILE_TYPE);

            // The new format is here, but couldn't be used
            if (names.isEmpty() || names.contains(BACKUP_NAME))
                throw new IOException(mContext.getString(R.string.backup_damaged));

            File sharedPrefs = new File(folder, SHARED_PREFS_SUBDIR);
            sharedPrefs.mkdirs();

            for (String name : names) {
                MessageHelpers.showLongMessage(mContext, mContext.getString(R.string.app_restore) + "\n" + name);

                try (InputStream file = drive.open(String.format("%s/%s", backupDir, name))) {
                    SafeFiles.copy(file, new File(sharedPrefs, fixAltPackageName(name)));
                }
            }
        }, null);
    }

    private void startRestore(String backupDir) {
        MessageHelpers.showLongMessage(mContext, mContext.getString(R.string.app_restore));
        startRestore(folder -> {
            File zipFile = new File(mContext.getCacheDir(), BACKUP_NAME);
            try (InputStream file = DriveFiles.signedIn().open(String.format("%s/%s", backupDir, BACKUP_NAME))) {
                SafeFiles.copy(file, zipFile);
            }

            if (!ZipHelper.isComplete(zipFile))
                throw new IOException(mContext.getString(R.string.backup_damaged));

            // the new format, dirs: /files /share_prefs
            // the old format: only xml files
            if (!ZipHelper.unzipToFolder(zipFile, ZipHelper.hasDirectories(zipFile) ? folder : new File(folder, SHARED_PREFS_SUBDIR)))
                throw new IOException(mContext.getString(R.string.restore_failed));
        }, () -> startRestoreOld(backupDir));
    }

    private void startRestore(BackupAndRestoreManager.Unpacker unpacker, Runnable onError) {
        mRestoreAction = RxHelper.execute(RxHelper.fromCallable(() -> {
            BackupAndRestoreManager.restore(mContext, unpacker);
            return true;
        }), done -> BackupAndRestoreManager.closeAfterRestore(mContext), error -> {
            if (onError != null)
                onError.run();
            else MessageHelpers.showLongMessage(mContext, error.getMessage());
        });
    }

    private void logIn(Runnable onDone) {
        GoogleSignInPresenter.instance(mContext).start(onDone);
    }

    private String fixAltPackageName(String name) {
        String altPackageName = getAltPackageName();
        return name.replace(altPackageName, mContext.getPackageName());
    }

    private String getAltPackageName() {
        String[] altPackages = Utils.KNOWN_PACKAGES;
        // TODO: don't hard code ids. show all existed.
        return mContext.getPackageName().equals(altPackages[0]) ? altPackages[1] : altPackages[0];
    }

    private String getDeviceSuffix() {
        return mGeneralData.isDeviceSpecificBackupEnabled() ? "_" + Build.MODEL.replace(" ", "_") : "";
    }

    private String getAltBackupDir() {
        String backupDir = getBackupDir();
        String altPackageName = getAltPackageName();
        return backupDir.replace(mContext.getPackageName(), altPackageName);
    }

    public String getBackupDir() {
        return mBackupDir + getDeviceSuffix();
    }

    private void showRestoreChooserDialog() {
        mRestoreAction = RxHelper.execute(
                RxHelper.fromCallable(() -> DriveFiles.signedIn().getNames(mRootBackupDir, DriveFiles.FOLDER_TYPE)),
                this::showLocalRestoreDialog,
                error -> {
                    MessageHelpers.showLongMessage(mContext, error.getMessage());
                    if (Helpers.startsWith(error.getMessage(), "AuthError")) {
                        logIn(this::startRestoreConfirm); // auth data outdated (AuthError: invalid_grant)
                    }
                });
    }

    private void showLocalRestoreDialog(List<String> backups) {
        if (backups != null && !backups.isEmpty()) {
            showLocalRestoreSelectorDialog(backups);
        } else {
            MessageHelpers.showLongMessage(mContext, R.string.nothing_found);
        }
    }

    private void showLocalRestoreSelectorDialog(List<String> backups) {
        AppDialogPresenter dialog = AppDialogPresenter.instance(mContext);
        List<OptionItem> options = new ArrayList<>();

        for (String name : backups) {
            options.add(UiOptionItem.from(name, optionItem -> {
                AppDialogUtil.showConfirmationDialog(mContext, mContext.getString(R.string.app_restore), () -> {
                    String backupDir = String.format("%s/%s", mRootBackupDir, name);
                    startRestore(backupDir);
                });
            }));
        }

        dialog.appendStringsCategory(mContext.getString(R.string.app_restore), options);
        dialog.showDialog();
    }
}
