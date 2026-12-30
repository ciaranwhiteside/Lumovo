package com.liskovsoft.smartyoutubetv2.common.app.presenters;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

public class PopularRowsTest {
    @Test
    public void takesOneRowOfEachSectionInTurn() {
        assertEquals(Arrays.asList("music1", "sport1", "music2", "music3"),
                PopularRows.mix(Arrays.asList("music1", "music2", "music3"), Collections.<String>emptyList(), Arrays.asList("sport1")));
    }

    @Test
    public void emptyHomeHasNoVideos() {
        assertFalse(PopularRows.hasVideos(Collections.emptyList()));
        assertFalse(PopularRows.hasVideos(Collections.singletonList(null)));
    }
}
