package com.liskovsoft.smartyoutubetv2.common.app.models.playback.controllers;

import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionItem;

import java.util.ArrayList;
import java.util.List;

/**
 * The speeds that YouTube offers too
 */
class SpeedOptions {
    private static final float STEP = .25f;
    private static final float MAX = 2;

    /** @return without the speeds in between, except the current one */
    static List<OptionItem> shorten(List<OptionItem> options) {
        List<OptionItem> result = new ArrayList<>();

        for (OptionItem option : options) {
            float speed = (float) option.getData();
            boolean isCommon = speed <= MAX && Math.abs(speed / STEP - Math.round(speed / STEP)) < .01f;

            if (isCommon || option.isSelected()) {
                result.add(option);
            }
        }

        return result;
    }
}
