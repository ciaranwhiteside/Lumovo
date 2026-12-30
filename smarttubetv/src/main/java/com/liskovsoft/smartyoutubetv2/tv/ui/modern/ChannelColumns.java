package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import android.content.Context;
import android.util.Pair;

import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.GridFragmentHelper;

/**
 * The sizes in the Channels tab: the list of the channels, and next to it the videos of one of them
 */
public class ChannelColumns {
    /** The height of a channel with the gap below it */
    static final int ROW_DP = 50;
    static final int GAP_DP = 4;

    /** Enough for most of the names */
    public static int getListWidth(Context context) {
        return Math.min(ModernUi.dp(context, 240), Math.round(getScreenWidth(context) * .27f));
    }

    /** Two less than in the other grids */
    public static int getVideoColumns(Context context) {
        return Math.max(1, GridFragmentHelper.getMaxColsNum(context, R.dimen.card_width, MainUIData.instance(context).getVideoGridScale()) - 2);
    }

    /** They fill the space next to the list */
    public static Pair<Integer, Integer> getVideoSize(Context context) {
        int columns = getVideoColumns(context);
        int margins = context.getResources().getDimensionPixelSize(R.dimen.modern_card_margin) * 2 * (columns - 1);
        int side = context.getResources().getDimensionPixelSize(R.dimen.modern_side);
        int width = (getScreenWidth(context) - side - getVideosStart(context) - margins) / columns;
        return new Pair<>(width, width * 9 / 16);
    }

    /** The left edge of the first video */
    static int getVideosStart(Context context) {
        int side = context.getResources().getDimensionPixelSize(R.dimen.modern_grid_side);
        return side + getListWidth(context) + side / 3 * 2 // see MultiVideoGridFragment.removePadding
                + context.getResources().getDimensionPixelSize(R.dimen.modern_card_margin);
    }

    private static int getScreenWidth(Context context) {
        return context.getResources().getDisplayMetrics().widthPixels;
    }
}
