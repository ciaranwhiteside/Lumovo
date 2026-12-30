package com.liskovsoft.smartyoutubetv2.common.misc;

import com.liskovsoft.sharedutils.helpers.Helpers;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

public class ZipHelper {
    public static boolean zipFolder(File sourceFolder, File zipFile, String[] backupPatterns) {
        try (ZipOutputStream zipOut = new ZipOutputStream(new BufferedOutputStream(new FileOutputStream(zipFile)))) {
            zipFolderRecursive(sourceFolder, sourceFolder, zipOut, backupPatterns);
            return true;
        } catch (IOException e) {
            e.printStackTrace();
            return false;
        }
    }

    private static void zipFolderRecursive(File rootFolder, File currentFile, ZipOutputStream zipOut, String[] backupPatterns) throws IOException {
        String entryName = rootFolder.toURI().relativize(currentFile.toURI()).getPath();

        if (currentFile.isDirectory()) {
            if (!entryName.isEmpty()) {
                zipOut.putNextEntry(new ZipEntry(entryName + "/"));
                zipOut.closeEntry();
            }
            File[] children = currentFile.listFiles();
            if (children != null) {
                for (File child : children) {
                    if (Helpers.endsWithAny(child.getName(), backupPatterns))
                        zipFolderRecursive(rootFolder, child, zipOut, backupPatterns);
                }
            }
        } else {
            zipOut.putNextEntry(new ZipEntry(entryName));
            try (FileInputStream input = new FileInputStream(currentFile)) {
                byte[] buffer = new byte[1024];
                int length;
                while ((length = input.read(buffer)) >= 0) {
                    zipOut.write(buffer, 0, length);
                }
            }
            zipOut.closeEntry();
        }
    }

    public static boolean unzipToFolder(File zipFile, File outputFolder) {
        if (!outputFolder.exists()) {
            outputFolder.mkdirs();
        }

        try (ZipInputStream zipIn = new ZipInputStream(new BufferedInputStream(new FileInputStream(zipFile)))) {
            String canonicalOutputPath = outputFolder.getCanonicalPath() + File.separator;
            ZipEntry entry;
            while ((entry = zipIn.getNextEntry()) != null) {
                File filePath = new File(outputFolder, entry.getName());

                String canonicalFilePath = filePath.getCanonicalPath();

                // Zip Slip protection
                if (!canonicalFilePath.startsWith(canonicalOutputPath)) {
                    throw new IOException("Blocked Zip Slip entry: " + entry.getName());
                }

                if (entry.isDirectory()) {
                    filePath.mkdirs();
                } else {
                    if (filePath.getParentFile() != null) {
                        filePath.getParentFile().mkdirs();
                    }
                    try (FileOutputStream output = new FileOutputStream(filePath)) {
                        byte[] buffer = new byte[1024];
                        int length;
                        while ((length = zipIn.read(buffer)) > 0) {
                            output.write(buffer, 0, length);
                        }
                    }
                }
                zipIn.closeEntry();
            }
            return true;
        } catch (IOException e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Reads the whole archive without unpacking it. Check this before replacing any data with it.
     */
    public static boolean isComplete(File zipFile) {
        try (ZipInputStream zipIn = new ZipInputStream(new BufferedInputStream(new FileInputStream(zipFile)));
             RandomAccessFile file = new RandomAccessFile(zipFile, "r")) {
            if (zipIn.getNextEntry() == null) {
                return false;
            }

            byte[] buffer = new byte[8192];
            do {
                while (zipIn.read(buffer) >= 0) { // fails on wrong checksums
                }
            } while (zipIn.getNextEntry() != null);

            // A file that was cut off between two entries can be read, but its last record is missing.
            // Not ZipFile: older backups may have leftovers of a longer one at the end.
            byte[] end = new byte[(int) Math.min(file.length(), 65_557)];
            file.seek(file.length() - end.length);
            file.readFully(end);
            return new String(end, StandardCharsets.ISO_8859_1).contains("PK\5\6");
        } catch (IOException | IllegalArgumentException e) {
            e.printStackTrace();
            return false;
        }
    }

    public static boolean hasDirectories(File zipFile) {
        try (ZipInputStream zipIn = new ZipInputStream(new BufferedInputStream(new FileInputStream(zipFile)))) {
            ZipEntry entry;

            while ((entry = zipIn.getNextEntry()) != null) {
                String name = entry.getName();

                if (entry.isDirectory() || name.contains("/")) {
                    return true;
                }

                zipIn.closeEntry();
            }

        } catch (IOException e) {
            e.printStackTrace();
        }

        return false;
    }
}
