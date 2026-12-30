package com.liskovsoft.smartyoutubetv2.common.misc;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.os.Environment;

import com.liskovsoft.sharedutils.helpers.FileHelpers;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowEnvironment;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = Application.class)
public class ZipHelperTest {
    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();
    private File data;
    private File zip;

    @Before
    public void setUp() throws IOException {
        data = folder.newFolder("data");
        write(new File(data, "files/app_prefs/history"), "videos");
        write(new File(data, "shared_prefs/app.xml"), "settings");
        zip = new File(folder.getRoot(), "backup.zip");
    }

    private static void write(File file, String text) throws IOException {
        file.getParentFile().mkdirs();
        Files.write(file.toPath(), text.getBytes());
    }

    private static String read(File file) throws IOException {
        return new String(Files.readAllBytes(file.toPath()));
    }

    @Test
    public void aBackupComesBackComplete() throws IOException {
        File result = folder.newFolder("result");
        assertTrue(ZipHelper.zipFolder(data, zip, null));
        assertTrue(ZipHelper.isComplete(zip));
        assertTrue(ZipHelper.unzipToFolder(zip, result));
        assertEquals("videos", read(new File(result, "files/app_prefs/history")));
        assertEquals("settings", read(new File(result, "shared_prefs/app.xml")));

        assertTrue(ZipHelper2.zipDirectory(data, zip));
        assertTrue(ZipHelper.isComplete(zip));
        assertTrue(ZipHelper.unzipToFolder(zip, result));
        assertEquals("videos", read(new File(result, "data/files/app_prefs/history")));
    }

    @Test
    public void aBackupThatWasCutOffIsRefusedAtEveryLength() throws IOException {
        assertTrue(ZipHelper2.zipDirectory(data, zip));
        byte[] bytes = Files.readAllBytes(zip.toPath());
        for (int length = 0; length < bytes.length - 22; length++) { // the last record has 22 bytes
            Files.write(zip.toPath(), Arrays.copyOf(bytes, length));
            assertFalse("cut off at " + length, ZipHelper.isComplete(zip));
        }
    }

    @Test
    public void leftoversOfALongerBackupDontMatter() throws IOException {
        assertTrue(ZipHelper2.zipDirectory(data, zip));
        byte[] shorter = Files.readAllBytes(zip.toPath());
        write(new File(data, "files/more"), "0123456789 and more");
        assertTrue(ZipHelper2.zipDirectory(data, zip));
        byte[] longer = Files.readAllBytes(zip.toPath());
        System.arraycopy(shorter, 0, longer, 0, shorter.length);
        Files.write(zip.toPath(), longer);
        assertTrue(ZipHelper.isComplete(zip));
    }

    @Test
    public void aDamagedBackupChangesNothing() throws IOException {
        Application app = RuntimeEnvironment.getApplication();
        ShadowEnvironment.setExternalStorageState(Environment.MEDIA_MOUNTED);
        File media = FileHelpers.getExternalMediaDirectory(app);
        write(new File(media, "data/keep"), "me");
        File damaged = new File(media, "backup.zip");
        assertTrue(ZipHelper2.zipDirectory(data, damaged));
        byte[] good = Files.readAllBytes(damaged.toPath());
        Files.write(damaged.toPath(), Arrays.copyOf(good, good.length / 2));

        new BackupAndRestoreManager(app, true).getBackupNames(names -> {});
        assertEquals("me", read(new File(media, "data/keep")));
        assertTrue(damaged.exists());

        Files.write(damaged.toPath(), good);
        new BackupAndRestoreManager(app, true).getBackupNames(names -> {});
        assertEquals("videos", read(new File(media, "data/files/app_prefs/history")));
        assertFalse(new File(media, "data/keep").exists());
        assertFalse(damaged.exists());
    }

    @Test
    public void aFailedBackupIsReported() {
        assertFalse(ZipHelper2.zipDirectory(data, new File(folder.getRoot(), "missing/backup.zip")));
        assertFalse(ZipHelper2.zipDirectory(new File(data, "missing"), zip));
        assertFalse(ZipHelper.zipFolder(new File(data, "missing"), zip, null));
    }
}
