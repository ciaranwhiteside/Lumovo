package com.liskovsoft.smartyoutubetv2.common.app.models.playback.controllers;

import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.ExoFormatItem;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.FormatItem;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class QualityOptionsTest {
    @Test
    public void keepsOneFormatOfEachResolutionInTheCurrentCodec() {
        FormatItem vp9 = ExoFormatItem.fromVideoSpec("1920,1080,30,vp9", false);
        FormatItem avc = ExoFormatItem.fromVideoSpec("1920,1080,30,avc", false);
        FormatItem large = ExoFormatItem.fromVideoSpec("3840,2160,30,vp9", false);
        List<FormatItem> formats = Arrays.asList(FormatItem.NO_VIDEO, large, vp9, avc);

        Map<String, FormatItem> result = QualityOptions.create(formats, FormatItem.VIDEO_HD_AVC_30);

        assertEquals(Arrays.asList("2160p 4K", "1080p"), new ArrayList<>(result.keySet()));
        assertSame(avc, result.get("1080p"));
        assertSame(large, result.get("2160p 4K")); // there's no other
        assertSame(vp9, QualityOptions.create(formats, null).get("1080p"));
    }

    @Test
    public void nothingBeforeTheVideoIsLoaded() {
        assertTrue(QualityOptions.create(null, null).isEmpty());
    }
}
