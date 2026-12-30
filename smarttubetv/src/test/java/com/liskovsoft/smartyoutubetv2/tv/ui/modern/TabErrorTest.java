package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.liskovsoft.smartyoutubetv2.common.app.models.errors.CategoryEmptyError;
import com.liskovsoft.smartyoutubetv2.tv.R;

import org.junit.Test;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.List;

public class TabErrorTest {
    /** As CategoryEmptyError writes them */
    @Test
    public void onlyConnectionErrorsBlameTheConnection() {
        assertTrue(CategoryEmptyError.isOffline("UnknownHostException: Unable to resolve host \"www.youtube.com\"\nat ..."));
        assertTrue(CategoryEmptyError.isOffline("ConnectException: Failed to connect"));
        assertFalse(CategoryEmptyError.isOffline("IllegalStateException: Unable to parse"));
    }

    /** Both are found by the name of the icon of the tab */
    @Test
    public void emptyTabsAreNamedAsTheLoadingOnes() {
        List<String> others = Arrays.asList("none", "signin", "other", "other_signin");
        int count = 0;

        for (Field text : R.string.class.getFields()) {
            String name = text.getName().replace("empty_", "");
            if (text.getName().startsWith("empty_") && !others.contains(name) && isOurs(name)) {
                count++;
            }
        }

        assertEquals(8, count);
    }

    private boolean isOurs(String name) {
        return Arrays.stream(R.string.class.getFields()).anyMatch(text -> text.getName().equals("loading_" + name));
    }
}
