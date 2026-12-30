package com.liskovsoft.smartyoutubetv2.common.misc;

import android.content.Context;
import android.os.Build.VERSION;

import androidx.annotation.NonNull;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import com.liskovsoft.leanbackassistant.utils.SafeWorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.sharedutils.helpers.MessageHelpers;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.sharedutils.rx.RxHelper;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.settings.BackupSettingsPresenter;
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData;
import com.liskovsoft.smartyoutubetv2.common.prefs.HiddenPrefs;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;

import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.TimeUnit;

import io.reactivex.disposables.Disposable;

/**
 * Work to synchronize the TV provider database with the desired list of channels and
 * programs. This sample app runs this once at install time to publish an initial set of channels
 * and programs, however in a real-world setting this might be run at other times to synchronize
 * a server's database with the TV provider database.
 * This code will ensure that the channels from "SampleClipApi.getDesiredPublishedChannelSet()"
 * appear in the TV provider database, and that these and all other programs are synchronized with
 * TV provider database.
 */
public class GDriveBackupWorker extends Worker {
    private static final String TAG = GDriveBackupWorker.class.getSimpleName();
    private static final String WORK_NAME = TAG;
    private static final String BLOCKED_FILE_NAME = "blocked";
    private static Disposable sAction;
    private final GDriveBackupManager mTask;

    public GDriveBackupWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);

        mTask = GDriveBackupManager.instance(context);
    }

    public static void schedule(Context context) {
        if (GeneralData.instance(context).getGDriveBackupFreqDays() > 0) {
            scheduleReal(context);
        } else {
            cancel(context);
        }
    }

    private static void scheduleReal(Context context) {
        if (VERSION.SDK_INT < 23) {
            return;
        }

        SafeWorkManager workManager = SafeWorkManager.getInstance(context);

        // https://stackoverflow.com/questions/50943056/avoiding-duplicating-periodicworkrequest-from-workmanager
        workManager.enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE, // fix duplicates (when old worker is running)
                new PeriodicWorkRequest.Builder(
                        GDriveBackupWorker.class,
                        GeneralData.instance(context).getGDriveBackupFreqDays(),
                        TimeUnit.DAYS).addTag(WORK_NAME)
                        .build()
        );
    }

    public static void forceSchedule(Context context) {
        RxHelper.disposeActions(sAction);

        // get local id
        String id = Utils.getUniqueId(context);

        // get backup path
        String backupDir = GDriveBackupManager.instance(context).getBackupDir();

        // then persist id to gdrive
        sAction = RxHelper.execute(
                RxHelper.fromRunnable(() -> DriveFiles.signedIn().upload(DriveFiles.asBody(id), String.format("%s/%s", backupDir, BLOCKED_FILE_NAME))),
                error -> {
                    HiddenPrefs.instance(context).setDriveBackupFailed(true);
                    MessageHelpers.showLongMessage(context, error.getMessage());
                },
                () -> scheduleReal(context)); // then run schedule
    }

    public static void cancel(Context context) {
        RxHelper.disposeActions(sAction);

        if (VERSION.SDK_INT < 23) {
            return;
        }

        Log.d(TAG, "Unregistering worker job...");

        SafeWorkManager workManager = SafeWorkManager.getInstance(context);
        workManager.cancelUniqueWork(WORK_NAME);
    }

    @NonNull
    @Override
    public Result doWork() {
        if (BackupSettingsPresenter.hasInstance()) {
            return Result.retry();
        }

        Log.d(TAG, "Starting worker %s...", this);

        try {
            checkedRunBackup();
            return Result.success();
        } catch (IOException | RuntimeException e) {
            Log.e(TAG, "Backup failed: %s", e.getMessage());
            HiddenPrefs.instance(getApplicationContext()).setDriveBackupFailed(true);
            return Result.failure();
        }
    }

    private void runBackup() {
        mTask.backupBlocking();
        GDriveBackupManager.unhold();
    }

    private void checkedRunBackup() throws IOException {
        // get local id
        String id = Utils.getUniqueId(getApplicationContext());

        // get backup path
        String backupDir = GDriveBackupManager.instance(getApplicationContext()).getBackupDir();

        // get id form gdrive
        try (InputStream inputStream = DriveFiles.signedIn().open(String.format("%s/%s", backupDir, BLOCKED_FILE_NAME))) {
            // if id match run work as usual
            if (Helpers.equals(id, Helpers.toString(inputStream))) {
                runBackup();
            } else {
                // if id not found then disable auto backup in settings
                GeneralData.instance(getApplicationContext()).setGDriveBackupFreqDays(-1);
            }
        }
    }
}
