package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class SearchHintTest {
    @Test
    public void saysWhyThereAreNoVideos() {
        assertEquals(SearchHint.IDLE, SearchHint.getState(null, null, false, null, ""));
        assertEquals(SearchHint.NOTHING_FOUND, SearchHint.getState(null, null, false, "xqzv", "xqzv"));
        assertEquals(SearchHint.OFFLINE, SearchHint.getState("java.net.UnknownHostException: youtube.com", "cats", false, null, "cats"));
        assertEquals(SearchHint.FAILED, SearchHint.getState("java.lang.IllegalStateException", "cats", false, null, "cats"));
        assertEquals(SearchHint.OFFLINE, SearchHint.getState("result is null", "cats", true, null, "cats"));
    }

    @Test
    public void newWordsStartAgain() {
        assertEquals(SearchHint.IDLE, SearchHint.getState(null, null, false, "xqzv", "xqz"));
        assertEquals(SearchHint.IDLE, SearchHint.getState("java.net.UnknownHostException", "cats", false, null, "cat"));
    }
}
