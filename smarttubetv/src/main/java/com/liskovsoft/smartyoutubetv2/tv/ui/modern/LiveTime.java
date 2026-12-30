package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import android.content.Context;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.PlaybackPresenter;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.googlecommon.common.helpers.ServiceHelper;

/**
 * A live stream has no remaining time, only a distance to what happens now
 */
public class LiveTime {
    private static final long EDGE_MS = 40_000;

    public static boolean isLive(Context context) {
        Video video = PlaybackPresenter.instance(context).getVideo();
        return video != null && video.isLive;
    }

    public static boolean isBehind(long remainingMs) {
        return remainingMs > EDGE_MS;
    }

    public static String getText(Context context, long remainingMs) {
        return isBehind(remainingMs) ? context.getString(R.string.live_behind, ServiceHelper.millisToTimeText(remainingMs)) :
                context.getString(R.string.badge_live);
    }
}
