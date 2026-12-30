package com.liskovsoft.smartyoutubetv2.common.utils;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.Arrays;

public class GlideIconFetcherTest {
    @Test
    public void accountsWithoutPicturesAreShown() {
        int[] calls = new int[1];
        GlideIconFetcher.fetchDrawables(null, Arrays.asList(null, null), icons -> calls[0] += icons.size());
        assertEquals(2, calls[0]);
    }
}
