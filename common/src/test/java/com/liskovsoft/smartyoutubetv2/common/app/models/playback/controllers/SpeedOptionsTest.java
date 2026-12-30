package com.liskovsoft.smartyoutubetv2.common.app.models.playback.controllers;

import static org.junit.Assert.assertEquals;

import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.UiOptionItem;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;

import android.app.Application;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = Application.class)
public class SpeedOptionsTest {
    @Test
    public void onlyCommonSpeedsAndTheCurrentOneAreShown() {
        List<Object> common = Arrays.asList(.25f, .5f, .75f, 1f, 1.25f, 1.5f, 1.75f, 2f);
        assertEquals(common, shorten(Utils.SPEED_LIST_SHORT, 1));
        assertEquals(common, shorten(Utils.SPEED_LIST_LONG, 1));
        assertEquals(common, shorten(Utils.SPEED_LIST_EXTRA_LONG, 1));
        assertEquals(Arrays.asList(.25f, .5f, .75f, 1f, 1.1f, 1.25f, 1.5f, 1.75f, 2f), shorten(Utils.SPEED_LIST_LONG, 1.1f));
    }

    private static List<Object> shorten(float[] speeds, float current) {
        List<OptionItem> options = new ArrayList<>();
        for (float speed : speeds) {
            options.add(UiOptionItem.from("", option -> {}, speed == current, speed));
        }
        List<Object> result = new ArrayList<>();
        for (OptionItem option : SpeedOptions.shorten(options)) {
            result.add(Math.round((float) option.getData() * 100) / 100f);
        }
        return result;
    }
}
