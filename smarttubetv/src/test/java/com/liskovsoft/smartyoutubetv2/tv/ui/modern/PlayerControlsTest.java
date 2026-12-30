package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.liskovsoft.smartyoutubetv2.common.prefs.PlayerTweaksData;
import com.liskovsoft.smartyoutubetv2.tv.R;

import org.junit.Test;

import java.util.Arrays;

public class PlayerControlsTest {
    @Test
    public void buttonsAddedBySmartTubeLaterEndUpInTheLastGroup() {
        int[][] groups = PlayerControls.getGroups(Arrays.asList(R.id.action_pip, 2, 1));
        int last = groups.length - 1;
        int[] known = PlayerControls.GROUPS[last];

        assertEquals(known.length + 2, groups[last].length);
        assertEquals(1, groups[last][known.length]);
        assertEquals(2, groups[last][known.length + 1]);
        assertArrayEquals(PlayerControls.GROUPS[0], groups[0]);
    }

    /** The child mode hides buttons by their flag */
    @Test
    public void everyButtonHasItsOwnFlag() {
        int flags = 0;
        for (int[] group : PlayerControls.GROUPS) {
            for (int id : group) {
                int flag = PlayerControls.getFlag(id);
                assertTrue(flag != 0 && (flags & flag) == 0);
                flags |= flag;
            }
        }
        assertEquals(0, PlayerControls.getFlag(1));
    }

    @Test
    public void theSettingsListTheButtonsOfTheRow() {
        int flags = 0;
        for (int id : PlayerControls.ROW) {
            flags |= PlayerControls.getFlag(id);
        }
        assertEquals(PlayerTweaksData.PLAYER_BUTTON_MODERN_ROW, flags);
    }
}
