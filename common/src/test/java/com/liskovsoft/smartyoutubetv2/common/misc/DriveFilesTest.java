package com.liskovsoft.smartyoutubetv2.common.misc;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.app.Application;

import com.liskovsoft.googleapi.drive3.DriveApi;
import com.liskovsoft.googleapi.drive3.data.FileMetadata;
import com.liskovsoft.googleapi.drive3.data.ListResult;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Response;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = Application.class)
public class DriveFilesTest {
    private static final ListResult NOTHING = new ListResult(null, null, null, Collections.emptyList());
    private final List<String> requests = new ArrayList<>();
    private final List<Object> answers = new ArrayList<>();
    private final DriveFiles files = new DriveFiles((DriveApi) Proxy.newProxyInstance(getClass().getClassLoader(), new Class[]{DriveApi.class},
            (proxy, method, args) -> {
                requests.add(method.getName() + (args[0] instanceof String ? " " + args[0] : ""));
                return asCall(answers.remove(0));
            }));

    /** @param answer the number of an error, or what Google sent */
    private static Call<?> asCall(Object answer) {
        return (Call<?>) Proxy.newProxyInstance(DriveFilesTest.class.getClassLoader(), new Class[]{Call.class}, (proxy, method, args) ->
                answer instanceof Integer ? Response.error((int) answer, ResponseBody.create(null, "{}")) : Response.success(answer));
    }

    private static FileMetadata file(String id) {
        return new FileMetadata(id, "name", null, null, null);
    }

    private static ListResult found(String id) {
        return new ListResult(null, null, null, Collections.singletonList(file(id)));
    }

    private void upload(Object... answers) {
        this.answers.addAll(Arrays.asList(answers));
        files.upload(DriveFiles.asBody("text"), "folder/backup.zip");
    }

    @Test
    public void filesInTheBinAreIgnored() {
        upload(found("1"), found("2"), file("2"));
        assertEquals(Arrays.asList("getList name = 'folder' and trashed = false",
                "getList name = 'backup.zip' and trashed = false and '1' in parents", "updateFile 2"), requests);
    }

    @Test
    public void whatIsMissingIsCreated() {
        upload(NOTHING, file("1"), NOTHING, file("2"));
        assertEquals("createFolder", requests.get(1));
        assertEquals("uploadFile", requests.get(3));
    }

    @Test
    public void aRefusedUploadFails() {
        assertThrows(IllegalStateException.class, () -> upload(found("1"), found("2"), 403));
        assertThrows(IllegalStateException.class, () -> upload(found("1"), found("2"), 500));
    }

    @Test
    public void aFailedLookupCreatesNothing() {
        assertThrows(IllegalStateException.class, () -> upload(500));
        assertEquals(1, requests.size());
        assertTrue(answers.isEmpty());
    }
}
