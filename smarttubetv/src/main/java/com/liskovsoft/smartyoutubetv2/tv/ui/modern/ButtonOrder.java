package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import android.content.Context;
import android.graphics.Rect;
import android.view.View;
import android.view.ViewGroup;

import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.smartyoutubetv2.common.prefs.AppPrefs;

import java.util.ArrayList;
import java.util.List;

/**
 * The user's order of the player's buttons. Saved by their flags, the ids differ between builds.
 */
class ButtonOrder {
    private static final String BUTTON_ORDER = "player_button_order";
    private static final int MOVE_MS = 160;

    static List<Integer> getRow(Context context) {
        return sort(PlayerControls.ROW, Helpers.splitArray(AppPrefs.instance(context).getData(BUTTON_ORDER)));
    }

    static void save(Context context, List<Integer> ids) {
        List<Integer> flags = new ArrayList<>();
        for (int id : ids) {
            flags.add(PlayerControls.getFlag(id));
        }
        AppPrefs.instance(context).setData(BUTTON_ORDER, Helpers.mergeArray(flags.toArray()));
    }

    /** Previous, Pause and Next stay where they are, new buttons go to the end */
    static List<Integer> sort(int[] row, String[] flags) {
        List<Integer> fixed = new ArrayList<>();
        List<Integer> rest = new ArrayList<>();
        for (int id : row) {
            (PlayerButtons.isRound(id) ? fixed : rest).add(id);
        }
        if (flags != null) {
            for (String flag : flags) {
                for (int id : row) {
                    if (rest.contains(id) && flag.equals(String.valueOf(PlayerControls.getFlag(id)))) {
                        rest.remove((Integer) id);
                        fixed.add(id);
                    }
                }
            }
        }
        fixed.addAll(rest);
        return fixed;
    }

    /**
     * Swaps the view with its neighbour. Only the neighbour is taken out, the view keeps the focus.
     * @return the neighbour, or null at the end
     */
    static View move(ViewGroup parent, View view, boolean toRight, int first, int last) {
        int index = parent.indexOfChild(view);
        int other = index + (toRight != (parent.getLayoutDirection() == View.LAYOUT_DIRECTION_RTL) ? 1 : -1);
        if (index < first || other < first || other > last) {
            return null;
        }

        View neighbour = parent.getChildAt(other);
        parent.removeView(neighbour);
        parent.addView(neighbour, index);
        neighbour.setTranslationX(toRight ? view.getWidth() : -view.getWidth());
        neighbour.animate().translationX(0).setDuration(MOVE_MS);
        view.post(() -> view.requestRectangleOnScreen(new Rect(0, 0, view.getWidth(), view.getHeight()), false));
        return neighbour;
    }
}
