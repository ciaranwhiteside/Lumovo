package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import android.app.Application;
import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;

import com.liskovsoft.smartyoutubetv2.tv.R;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.Arrays;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = Application.class)
public class ButtonOrderTest {
    private static final int[] ROW = {R.id.lb_control_play_pause, R.id.action_video_speed, R.id.action_thumbs_up, R.id.action_playlist_add};
    private final Context mContext = RuntimeEnvironment.getApplication();

    @Test
    public void newButtonsComeAfterTheSavedOnes() {
        assertEquals(ids(0, 1, 2, 3), ButtonOrder.sort(ROW, null));
        assertEquals(ids(0, 3, 1, 2), ButtonOrder.sort(ROW, new String[] {flag(3), flag(1)}));
        // Pause stays, a button that doesn't exist anymore is left out
        assertEquals(ids(0, 2, 1, 3), ButtonOrder.sort(ROW, new String[] {"12345", flag(2), flag(0)}));
    }

    @Test
    public void survivesARestart() {
        assertEquals(PlayerControls.ROW.length, ButtonOrder.getRow(mContext).size());
        ButtonOrder.save(mContext, Arrays.asList(R.id.action_playlist_add, R.id.action_video_speed));
        List<Integer> row = ButtonOrder.getRow(mContext);
        assertEquals(PlayerControls.ROW.length, row.size());
        assertEquals(R.id.action_playlist_add, (int) row.get(3)); // after Previous, Pause, Next
        assertEquals(R.id.action_video_speed, (int) row.get(4));
    }

    @Test
    public void movesOneStepAndStopsAtTheEnds() {
        LinearLayout parent = new LinearLayout(mContext);
        View[] views = new View[4];
        for (int i = 0; i < views.length; i++) {
            views[i] = new View(mContext);
            views[i].setFocusable(true);
            parent.addView(views[i]);
        }

        assertSame(views[2], ButtonOrder.move(parent, views[1], true, 1, 2));
        assertEquals(2, parent.indexOfChild(views[1]));
        assertNull(ButtonOrder.move(parent, views[1], true, 1, 2));
        assertSame(views[2], ButtonOrder.move(parent, views[1], false, 1, 2));
        assertEquals(1, parent.indexOfChild(views[1]));
        assertNull(ButtonOrder.move(parent, views[1], false, 1, 2));
    }

    private static String flag(int index) {
        return String.valueOf(PlayerControls.getFlag(ROW[index]));
    }

    private static List<Integer> ids(int... indexes) {
        Integer[] result = new Integer[indexes.length];
        for (int i = 0; i < indexes.length; i++) {
            result[i] = ROW[indexes[i]];
        }
        return Arrays.asList(result);
    }
}
