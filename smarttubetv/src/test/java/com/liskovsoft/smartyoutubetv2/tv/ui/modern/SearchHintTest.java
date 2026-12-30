package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import static org.junit.Assert.assertEquals;

import com.liskovsoft.sharedutils.rx.RxHelper;

import org.junit.Test;

public class SearchHintTest {
    @Test
    public void saysWhyThereAreNoVideos() {
        assertEquals(SearchHint.IDLE, SearchHint.getState(null, null, false, ""));
        assertEquals(SearchHint.NOTHING_FOUND, SearchHint.getState("xqzv", null, false, "xqzv"));
        assertEquals(SearchHint.OFFLINE, SearchHint.getState("cats", "java.net.UnknownHostException: youtube.com", false, "cats"));
        assertEquals(SearchHint.FAILED, SearchHint.getState("cats", "java.lang.IllegalStateException", false, "cats"));
        String empty = "java.lang.IllegalStateException: " + RxHelper.NULL_RESULT;
        assertEquals(SearchHint.OFFLINE, SearchHint.getState("cats", empty, true, "cats"));
        assertEquals(SearchHint.NOTHING_FOUND, SearchHint.getState("cats", empty, false, "cats"));
    }

    @Test
    public void newWordsStartAgain() {
        assertEquals(SearchHint.IDLE, SearchHint.getState("xqzv", null, false, "xqz"));
        assertEquals(SearchHint.IDLE, SearchHint.getState("cats", "java.net.UnknownHostException", false, "cat"));
    }
}
