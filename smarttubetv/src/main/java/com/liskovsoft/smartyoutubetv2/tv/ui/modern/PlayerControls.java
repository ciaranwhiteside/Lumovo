package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerTweaksData;
import com.liskovsoft.smartyoutubetv2.tv.R;

import java.util.Arrays;
import java.util.Collection;
import java.util.Set;
import java.util.TreeSet;

/**
 * What the New player's buttons do. Implemented by the player glue, which owns the buttons of both looks.
 */
public interface PlayerControls {
    int[] ROW = {
            R.id.lb_control_skip_previous, R.id.lb_control_play_pause, R.id.lb_control_skip_next,
            R.id.lb_control_high_quality, R.id.action_video_speed, R.id.lb_control_closed_captioning,
            R.id.action_thumbs_up, R.id.action_playlist_add
    };
    int[] GROUP_TITLES = {R.string.controls_playback, R.string.controls_picture, R.string.controls_video, R.string.controls_tools};
    int[][] GROUPS = {
            {
                    R.id.lb_control_play_pause, R.id.lb_control_skip_previous, R.id.lb_control_skip_next, R.id.action_repeat,
                    R.id.action_video_speed, R.id.action_seek_interval, R.id.action_playback_queue
            },
            {
                    R.id.lb_control_high_quality, R.id.lb_control_closed_captioning, R.id.action_sound_off, R.id.action_afr,
                    R.id.action_video_zoom, R.id.action_rotate, R.id.action_flip, R.id.action_screen_dimming
            },
            {
                    R.id.action_thumbs_up, R.id.action_thumbs_down, R.id.action_subscribe, R.id.action_channel,
                    R.id.action_playlist_add, R.id.action_info, R.id.action_chat, R.id.action_share
            },
            {
                    R.id.action_content_block, R.id.action_pip, R.id.action_search, R.id.action_video_stats
            }
    };

    /**
     * GROUPS, with the buttons that they don't know (added by SmartTube later) at the end of the last one
     */
    static int[][] getGroups(Collection<Integer> ids) {
        Set<Integer> unknown = new TreeSet<>(ids);
        for (int[] group : GROUPS) {
            for (int id : group) {
                unknown.remove(id);
            }
        }

        int[][] result = Arrays.copyOf(GROUPS, GROUPS.length); // clone() in an interface crashes on Android 14
        int last = result.length - 1;
        int count = result[last].length;
        result[last] = Arrays.copyOf(result[last], count + unknown.size());
        for (int id : unknown) {
            result[last][count++] = id;
        }
        return result;
    }

    /**
     * @return the button's flag in the settings, or 0 if it's unknown
     */
    static int getFlag(int id) {
        return id == R.id.lb_control_play_pause ? PlayerTweaksData.PLAYER_BUTTON_PLAY_PAUSE :
                id == R.id.lb_control_skip_previous ? PlayerTweaksData.PLAYER_BUTTON_PREVIOUS :
                id == R.id.lb_control_skip_next ? PlayerTweaksData.PLAYER_BUTTON_NEXT :
                id == R.id.action_repeat ? PlayerTweaksData.PLAYER_BUTTON_REPEAT_MODE :
                id == R.id.action_video_speed ? PlayerTweaksData.PLAYER_BUTTON_VIDEO_SPEED :
                id == R.id.action_seek_interval ? PlayerTweaksData.PLAYER_BUTTON_SEEK_INTERVAL :
                id == R.id.action_playback_queue ? PlayerTweaksData.PLAYER_BUTTON_PLAYBACK_QUEUE :
                id == R.id.lb_control_high_quality ? PlayerTweaksData.PLAYER_BUTTON_HIGH_QUALITY :
                id == R.id.lb_control_closed_captioning ? PlayerTweaksData.PLAYER_BUTTON_SUBTITLES :
                id == R.id.action_sound_off ? PlayerTweaksData.PLAYER_BUTTON_SOUND_OFF :
                id == R.id.action_afr ? PlayerTweaksData.PLAYER_BUTTON_AFR :
                id == R.id.action_video_zoom ? PlayerTweaksData.PLAYER_BUTTON_VIDEO_ZOOM :
                id == R.id.action_rotate ? PlayerTweaksData.PLAYER_BUTTON_VIDEO_ROTATE :
                id == R.id.action_flip ? PlayerTweaksData.PLAYER_BUTTON_VIDEO_FLIP :
                id == R.id.action_screen_dimming ? PlayerTweaksData.PLAYER_BUTTON_SCREEN_DIMMING :
                id == R.id.action_thumbs_up ? PlayerTweaksData.PLAYER_BUTTON_LIKE :
                id == R.id.action_thumbs_down ? PlayerTweaksData.PLAYER_BUTTON_DISLIKE :
                id == R.id.action_subscribe ? PlayerTweaksData.PLAYER_BUTTON_SUBSCRIBE :
                id == R.id.action_channel ? PlayerTweaksData.PLAYER_BUTTON_OPEN_CHANNEL :
                id == R.id.action_playlist_add ? PlayerTweaksData.PLAYER_BUTTON_ADD_TO_PLAYLIST :
                id == R.id.action_info ? PlayerTweaksData.PLAYER_BUTTON_VIDEO_INFO :
                id == R.id.action_chat ? PlayerTweaksData.PLAYER_BUTTON_CHAT :
                id == R.id.action_share ? PlayerTweaksData.PLAYER_BUTTON_SHARE :
                id == R.id.action_content_block ? PlayerTweaksData.PLAYER_BUTTON_CONTENT_BLOCK :
                id == R.id.action_pip ? PlayerTweaksData.PLAYER_BUTTON_PIP :
                id == R.id.action_search ? PlayerTweaksData.PLAYER_BUTTON_SEARCH :
                id == R.id.action_video_stats ? PlayerTweaksData.PLAYER_BUTTON_VIDEO_STATS :
                0;
    }

    int[][] getGroups();
    /** Can be hidden from the row in the settings */
    boolean isInRow(int id);
    boolean isOn(int id);
    boolean isDisabled(int id);
    int getIcon(int id);
    CharSequence getLabel(int id);
    /** The current value (e.g. 1080p), or null */
    String getValue(int id);
    void click(int id);
    boolean longClick(int id);
    void openAllControls();
    /** @return false in the child mode */
    boolean canArrange();
    void arrangeButtons();
}
