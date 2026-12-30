package com.liskovsoft.smartyoutubetv2.common.app.models.playback.controllers;

import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.FormatItem;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.TrackSelectorUtil;
import com.liskovsoft.smartyoutubetv2.common.exoplayer.selector.track.MediaTrack;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One format for each resolution of the video
 */
public class QualityOptions {
    /** Data of an option that opens something and can't be chosen */
    public static final Object MORE = new Object();

    /**
     * Keeps the codec of the current format where possible
     */
    static Map<String, FormatItem> create(List<FormatItem> formats, FormatItem current) {
        Map<String, FormatItem> result = new LinkedHashMap<>(); // the best is first
        int codec = getCodec(current);

        if (formats == null) {
            return result;
        }

        for (FormatItem format : formats) {
            MediaTrack track = format.getTrack();
            String label = track != null && track.format != null ? TrackSelectorUtil.getResolutionLabel(track.format) : null;

            if (label == null) { // video is disabled
                continue;
            }

            label = label.replaceFirst("^\\((\\w+)\\) (.+)", "$2 $1"); // (4K) 2160p

            FormatItem last = result.get(label);
            if (last == null || format.isSelected() || !last.isSelected() && getCodec(last) != codec && getCodec(format) == codec) {
                result.put(label, format);
            }
        }

        return result;
    }

    private static int getCodec(FormatItem format) {
        return MediaTrack.getCodecWeight(FormatItem.toMediaTrack(format));
    }
}
