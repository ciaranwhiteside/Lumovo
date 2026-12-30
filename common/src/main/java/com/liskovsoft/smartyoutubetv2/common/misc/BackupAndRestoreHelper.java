package com.liskovsoft.smartyoutubetv2.common.misc;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import com.liskovsoft.sharedutils.helpers.DateHelper;
import com.liskovsoft.sharedutils.helpers.FileHelpers;
import com.liskovsoft.sharedutils.helpers.MessageHelpers;
import com.liskovsoft.smartyoutubetv2.common.R;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.settings.BackupSettingsPresenter;
import com.liskovsoft.smartyoutubetv2.common.misc.MediaServiceManager.OnError;
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

public class BackupAndRestoreHelper {
    public static final String BACKUP_FOLDER_NAME = "SmartTubeBackup";
    private final Context mContext;

    public BackupAndRestoreHelper(Context context) {
        mContext = context;
    }

    public void handleIncomingZip(Intent intent) {
        if (intent == null) {
            return;
        }

        Uri zipUri = null;

        if (Intent.ACTION_VIEW.equals(intent.getAction())) {
            zipUri = intent.getData();
        } else if (Intent.ACTION_SEND.equals(intent.getAction())) {
            zipUri = intent.getParcelableExtra(Intent.EXTRA_STREAM);
        }

        unpackTempZip(
                zipUri,
                () -> BackupSettingsPresenter.instance(mContext).showLocalRestoreDialogApi30(),
                error -> MessageHelpers.showLongMessage(mContext, "Failed to restore backup: " + error.getMessage())
        );
    }

    /**
     * @throws IllegalStateException if the zip is damaged
     */
    public void unpackTempZip(File tempZip) {
        if (!tempZip.exists()) {
            return;
        }

        if (!ZipHelper.isComplete(tempZip)) {
            throw new IllegalStateException(mContext.getString(R.string.backup_damaged));
        }

        // Target folder: /Android/media/<package>/data
        File mediaDir = FileHelpers.getExternalMediaDirectory(mContext);
        File dataDir = new File(mediaDir, "data");

        // Remove old data
        if (dataDir.exists()) FileHelpers.delete(dataDir);

        // Without the data folder: seems we've packed the contents of the data dir not data itself
        if (!ZipHelper.unzipToFolder(tempZip, ZipHelper2.hasRootDir(tempZip, "data") ? mediaDir : dataDir)) {
            throw new IllegalStateException(mContext.getString(R.string.backup_damaged));
        }

        // Delete the temporary ZIP
        tempZip.delete();
    }

    private void unpackTempZip(Uri zipUri, Runnable onSuccess, OnError onError) {
        if (zipUri == null) {
            MessageHelpers.showLongMessage(mContext, "No ZIP received");
            return;
        }

        // Cannot use async calls because the app usually isn't started yet.
        try {
            unpackTempZip(zipUri);
            if (onSuccess != null) {
                onSuccess.run();
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            if (onError != null) {
                onError.onError(ex);
            }
        }
    }

    private void unpackTempZip(Uri zipUri) {
        if (zipUri == null) {
            return;
        }

        File mediaDir = FileHelpers.getExternalMediaDirectory(mContext);

        // Copy ZIP from URI to the temporary file
        String backupZipName = getSavedBackupZipName();
        File tempZip = new File(mediaDir, backupZipName);
        try {
            copyUriToFile(zipUri, tempZip);

            unpackTempZip(tempZip);
        } finally {
            tempZip.delete();
        }
    }

    private void copyUriToFile(Uri uri, File outFile) {
        try {
            InputStream in = mContext.getContentResolver().openInputStream(uri);
            OutputStream out = new FileOutputStream(outFile);

            byte[] buffer = new byte[8192];
            int len;
            while ((len = in.read(buffer)) != -1) {
                out.write(buffer, 0, len);
            }

            in.close();
            out.close();

        } catch (Exception e) {
            e.printStackTrace();
            throw new IllegalStateException("Failed to copyUriToFile", e);
        }
    }

    private GeneralData getGeneralData() {
        return GeneralData.instance(mContext);
    }
    
    private String createBackupZipNameWithTimestamp() {
        return mContext.getPackageName() + "_" + getTimeStamp() + ".zip";
    }

    private String getTimeStamp() {
        File timestampFile = getTimestampFile();
        if (timestampFile.exists()) {
            return FileHelpers.getFileContents(timestampFile);
        }

        String timestamp = DateHelper.createTimestamp();
        FileHelpers.stringToFile(timestamp, timestampFile);
        return timestamp;
    }

    private File getTimestampFile() {
        File mediaDir = FileHelpers.getExternalMediaDirectory(mContext);
        File timestampFile = new File(mediaDir, "timestamp.txt");
        return timestampFile;
    }

    private String getSavedBackupZipName() {
        String oldBackupZipName = getGeneralData().getBackupZipName();
        if (oldBackupZipName == null || !oldBackupZipName.endsWith(".zip")) {
            oldBackupZipName = createBackupZipNameWithTimestamp();
            getGeneralData().setBackupZipName(oldBackupZipName);
        }
        return oldBackupZipName;
    }
}
