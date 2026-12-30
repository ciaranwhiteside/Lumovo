package com.liskovsoft.smartyoutubetv2.common.misc;

import com.liskovsoft.sharedutils.helpers.FileHelpers;

import java.io.File;
import java.io.FileFilter;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Copies for backups. They fail where {@link FileHelpers#copy} only writes to the log.
 */
class SafeFiles {
    /**
     * @param filter what to take from the folder itself, null for everything. Its subfolders are copied whole.
     */
    static void copy(File source, File target, FileFilter filter) throws IOException {
        if (source.isDirectory()) {
            File[] children = source.listFiles(filter);

            if (children == null || !target.isDirectory() && !target.mkdirs()) {
                throw new IOException("Can't copy " + source);
            }

            for (File child : children) {
                copy(child, new File(target, child.getName()), null);
            }
            return;
        }

        try (InputStream in = new FileInputStream(source)) {
            copy(in, target);
        } catch (FileNotFoundException e) {
            if (source.exists()) { // otherwise a temporary file that has been renamed meanwhile
                throw e;
            }
        }
    }

    static void copy(InputStream source, File target) throws IOException {
        try (OutputStream out = new FileOutputStream(target)) {
            byte[] buffer = new byte[8192];
            int length;
            while ((length = source.read(buffer)) != -1) {
                out.write(buffer, 0, length);
            }
        }
    }

    /**
     * Moves the replacement to the target, which stays as it was if that fails. Without a replacement, the target is removed.
     * @param replacement on the same storage and in the same data folder: some devices refuse to move files out of the cache
     */
    static void replace(File target, File replacement) throws IOException {
        File old = new File(target.getPath() + ".old");

        if (target.exists()) {
            FileHelpers.delete(old);
            if (!target.renameTo(old)) {
                throw new IOException("Can't replace " + target);
            }
        }

        if (replacement.exists() && !replacement.renameTo(target)) {
            old.renameTo(target);
            throw new IOException("Can't replace " + target);
        }

        FileHelpers.delete(old);
    }
}
