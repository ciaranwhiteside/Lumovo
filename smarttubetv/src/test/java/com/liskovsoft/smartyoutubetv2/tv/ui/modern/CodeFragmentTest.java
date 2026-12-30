package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CodeFragmentTest {
    @Test
    public void errorsAreNotShownAsCodes() {
        assertTrue(CodeFragment.isCode("ABCD-EFGH"));
        assertTrue(CodeFragment.isCode("ABC-DEF-GHI"));
        assertTrue(CodeFragment.isCode("123 456 789 012"));
        assertFalse(CodeFragment.isCode("timeout"));
        assertFalse(CodeFragment.isCode("java.net.UnknownHostException: Unable to resolve host"));
    }

    @Test
    public void thePictureIsForYouTubeOnly() {
        assertTrue(CodeFragment.isYouTube("https://yt.be/activate"));
        assertFalse(CodeFragment.isYouTube("https://www.google.com/device"));
    }
}
