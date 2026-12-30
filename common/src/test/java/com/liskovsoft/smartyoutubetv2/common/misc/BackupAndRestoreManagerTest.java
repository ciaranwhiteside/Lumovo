package com.liskovsoft.smartyoutubetv2.common.misc;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.Manifest;
import android.app.Application;
import android.os.Environment;

import com.liskovsoft.smartyoutubetv2.common.prefs.HiddenPrefs;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = Application.class)
public class BackupAndRestoreManagerTest {
    private Application app;
    private File sharedPrefs;
    private File appPrefs;
    private File storage;

    @Before
    public void setUp() throws IOException {
        app = RuntimeEnvironment.getApplication();
        sharedPrefs = new File(app.getApplicationInfo().dataDir, "shared_prefs/yt_service_prefs.xml");
        appPrefs = new File(app.getFilesDir(), "app_prefs/history");
        write(sharedPrefs, "account");
        write(appPrefs, "videos");
        storage = Environment.getExternalStorageDirectory();
    }

    private static void write(File file, String text) throws IOException {
        file.getParentFile().mkdirs();
        Files.write(file.toPath(), text.getBytes());
    }

    private static String read(File file) throws IOException {
        return new String(Files.readAllBytes(file.toPath()));
    }

    @Test
    public void aFailedBackupIsReportedAndKeepsTheOldOne() throws IOException {
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE);
        BackupAndRestoreManager manager = new BackupAndRestoreManager(app);
        File zip = new File(storage, "SmartTubeBackup.zip");
        assertTrue(manager.backupData());
        assertTrue(ZipHelper.isComplete(zip));
        assertFalse(HiddenPrefs.instance(app).isLocalBackupFailed());
        byte[] old = Files.readAllBytes(zip.toPath());

        File obstacle = new File(storage, "SmartTubeBackup.zip.new/file");
        write(obstacle, "in the way");
        write(appPrefs, "more videos");
        assertFalse(manager.backupData());
        assertTrue(HiddenPrefs.instance(app).isLocalBackupFailed());
        assertEquals(old.length, zip.length());
        assertTrue(ZipHelper.isComplete(zip));

        obstacle.delete();
        obstacle.getParentFile().delete();
        assertTrue(manager.backupData());
        assertFalse(HiddenPrefs.instance(app).isLocalBackupFailed());
    }

    @Test
    public void withoutPermissionNothingIsSaved() {
        assertFalse(new BackupAndRestoreManager(app).backupData());
        assertTrue(HiddenPrefs.instance(app).isLocalBackupFailed());
    }

    @Test
    public void aBackupReplacesTheSettings() throws IOException {
        File backup = new File(storage, "backup");
        assertTrue(new BackupAndRestoreManager(app).backupToDir(backup));
        write(sharedPrefs, "another account");
        write(appPrefs, "other videos");
        write(new File(app.getFilesDir(), "global_prefs/newer"), "setting");
        write(new File(app.getFilesDir(), "something_else"), "stays");

        BackupAndRestoreManager.restore(app, folder -> SafeFiles.copy(backup, folder, null));
        assertEquals("account", read(sharedPrefs));
        assertEquals("videos", read(appPrefs));
        assertFalse(new File(app.getFilesDir(), "global_prefs").exists());
        assertEquals("stays", read(new File(app.getFilesDir(), "something_else")));
    }

    @Test
    public void aRestoreThatStopsHalfwayChangesNothing() throws IOException {
        assertThrows(IOException.class, () -> BackupAndRestoreManager.restore(app, folder -> {
            write(new File(folder, "shared_prefs/yt_service_prefs.xml"), "half");
            throw new IOException("no space left");
        }));
        assertThrows(IOException.class, () -> BackupAndRestoreManager.restore(app, folder -> {}));
        assertEquals("account", read(sharedPrefs));
        assertEquals("videos", read(appPrefs));
    }

    @Test
    public void aCopyThatFailsSaysSo() throws IOException {
        File file = new File(storage, "file");
        write(file, "not a folder");
        assertThrows(IOException.class, () -> SafeFiles.copy(app.getFilesDir(), new File(file, "copy"), null));
        assertFalse(new BackupAndRestoreManager(app).backupToDir(new File(file, "backup")));
    }
}
