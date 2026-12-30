package com.liskovsoft.smartyoutubetv2.common.misc;

import com.liskovsoft.googleapi.drive3.DriveApi;
import com.liskovsoft.googleapi.drive3.data.FileMetadata;
import com.liskovsoft.googleapi.drive3.data.ListResult;
import com.liskovsoft.googleapi.oauth2.impl.GoogleSignInService;
import com.liskovsoft.googlecommon.common.helpers.RetrofitHelper;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.RequestBody;
import retrofit2.Call;

/**
 * Files on Google Drive by their path. Unlike SmartTube's DriveService, it ignores the bin and fails if Google refuses something.
 */
class DriveFiles {
    static final String FILE_TYPE = "text/plain";
    static final String FOLDER_TYPE = "application/vnd.google-apps.folder";
    private final DriveApi mApi;

    DriveFiles(DriveApi api) {
        mApi = api;
    }

    /**
     * @throws IllegalStateException if the sign-in isn't valid anymore
     */
    static DriveFiles signedIn() {
        GoogleSignInService.instance().checkAuth();
        return new DriveFiles(RetrofitHelper.create(DriveApi.class));
    }

    static RequestBody asBody(String text) {
        return RequestBody.create(MediaType.parse(FILE_TYPE), text);
    }

    void upload(RequestBody content, String path) {
        String[] names = path.split("/");
        String folderId = null;

        for (int i = 0; i < names.length - 1; i++) {
            String id = findId(names[i], folderId);
            folderId = id != null ? id : get(mApi.createFolder(describe(names[i], FOLDER_TYPE, folderId))).getId();
        }

        String name = names[names.length - 1];
        String id = findId(name, folderId);
        get(id != null ? mApi.updateFile(id, content) : mApi.uploadFile(describe(name, FILE_TYPE, folderId), content));
    }

    InputStream open(String path) {
        return get(mApi.getFile(getId(path))).byteStream();
    }

    /**
     * @param type {@link #FILE_TYPE} or {@link #FOLDER_TYPE}
     */
    List<String> getNames(String path, String type) {
        List<String> names = new ArrayList<>();
        for (FileMetadata file : find("mimeType = '" + type + "'", getId(path))) {
            names.add(file.getName());
        }
        return names;
    }

    private String getId(String path) {
        String id = null;
        for (String name : path.split("/")) {
            id = findId(name, id);
            if (id == null) {
                throw new IllegalStateException("Google Drive has no " + path);
            }
        }
        return id;
    }

    private String findId(String name, String folderId) {
        List<FileMetadata> files = find("name = '" + name.replace("'", "\\'") + "'", folderId);
        return files.isEmpty() ? null : files.get(0).getId();
    }

    private List<FileMetadata> find(String query, String folderId) {
        ListResult result = get(mApi.getList(query + " and trashed = false" + (folderId != null ? " and '" + folderId + "' in parents" : "")));
        return result.getFiles() != null ? result.getFiles() : Collections.emptyList();
    }

    private static FileMetadata describe(String name, String type, String folderId) {
        return new FileMetadata(null, name, folderId != null ? Collections.singletonList(folderId) : null, type, null);
    }

    private static <T> T get(Call<T> call) {
        T result = RetrofitHelper.getWithErrors(call);
        if (result == null) {
            throw new IllegalStateException("Google Drive didn't answer as expected. Try again in a moment.");
        }
        return result;
    }
}
