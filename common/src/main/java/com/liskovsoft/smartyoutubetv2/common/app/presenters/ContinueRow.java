package com.liskovsoft.smartyoutubetv2.common.app.presenters;

import android.content.Context;

import com.liskovsoft.smartyoutubetv2.common.R;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.service.VideoStateService;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.service.VideoStateService.State;
import com.liskovsoft.smartyoutubetv2.common.prefs.GeneralData;

import java.util.List;

/**
 * Home's row of unfinished videos, the last watched first. Comes from the positions saved on this device.
 */
public class ContinueRow {
    /** Home's own first row stays the first */
    static final int POSITION = 1;
    private static final int ID = ContinueRow.class.getName().hashCode();
    private static final int MAX_VIDEOS = 20;
    /** Shorter videos start from the beginning, see VideoStateController */
    private static final long MIN_DURATION_MS = 6 * 60_000;
    private static final long MIN_POSITION_MS = 60_000;

    static VideoGroup create(Context context, BrowseSection section) {
        VideoGroup group = VideoGroup.from(section, POSITION);
        group.setId(ID);
        group.setTitle(context.getString(R.string.continue_watching));
        group.setAction(VideoGroup.ACTION_REPLACE);

        if (GeneralData.instance(context).getHistoryState() == GeneralData.HISTORY_DISABLED) {
            return group;
        }

        List<State> states = VideoStateService.instance(context).getStates();
        for (int i = states.size() - 1; i >= 0 && group.getSize() < MAX_VIDEOS; i--) {
            State state = states.get(i);
            if (isUnfinished(state)) {
                Video video = Video.fromString(state.video.toString()); // the player still uses the original
                video.percentWatched = getPercent(state);
                group.add(video);
            }
        }

        return group;
    }

    public static boolean contains(Video video) {
        return video.getGroup() != null && video.getGroup().getId() == ID;
    }

    static boolean isUnfinished(State state) {
        return !state.isPrivate && state.video.hasVideo() && state.video.getTitle() != null && !state.video.isLive
                && state.durationMs >= MIN_DURATION_MS && state.positionMs >= MIN_POSITION_MS && getPercent(state) <= 95;
    }

    private static float getPercent(State state) {
        return state.positionMs * 100f / state.durationMs;
    }
}
