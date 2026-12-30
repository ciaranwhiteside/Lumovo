package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewGroup.MarginLayoutParams;
import android.widget.EditText;
import android.widget.RelativeLayout;

import androidx.annotation.DrawableRes;
import androidx.leanback.widget.SearchBar;
import androidx.leanback.widget.SearchOrbView;
import androidx.leanback.widget.SearchOrbView.Colors;
import androidx.leanback.widget.SpeechOrbView;

import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * The search bar of the search screen and of the channels
 */
public class SearchStyle {
    private static final int HEIGHT = 44;
    private static final int SIDE = 48;

    public static void apply(SearchBar bar) {
        Context context = bar.getContext();
        SpeechOrbView mic = bar.findViewById(R.id.lb_search_bar_speech_orb);
        SearchOrbView settings = bar.findViewById(R.id.search_settings_orb);
        SearchOrbView search = bar.findViewById(R.id.lb_search_bar_search_orb);
        View box = bar.findViewById(R.id.lb_search_bar_items);
        EditText text = bar.findViewById(R.id.lb_search_text_editor);

        bar.getLayoutParams().width = ViewGroup.LayoutParams.MATCH_PARENT;

        // Before the icons: these colors would tint them
        mic.setListeningOrbColors(new Colors(Color.TRANSPARENT, Color.TRANSPARENT, Color.TRANSPARENT));
        mic.setNotListeningOrbColors(new Colors(Color.TRANSPARENT, Color.TRANSPARENT, Color.TRANSPARENT));
        styleButton(mic);
        mic.setMicLook(createIcon(context, R.drawable.modern_ic_mic), createButtonBackground(context),
                ModernUi.createShape(context, 0xFFD93636, HEIGHT / 2f));
        styleButton(settings);
        settings.setOrbIcon(createIcon(context, R.drawable.modern_ic_filter));
        styleButton(search);
        search.setOrbIcon(createIcon(context, R.drawable.modern_ic_search));
        setMargins(mic, SIDE, 0);
        setMargins(settings, 0, 12);
        setMargins(search, 0, SIDE);

        RelativeLayout.LayoutParams params = (RelativeLayout.LayoutParams) box.getLayoutParams();
        params.width = 0;
        params.height = ModernUi.dp(context, HEIGHT);
        params.addRule(RelativeLayout.START_OF, R.id.search_settings_orb);
        setMargins(box, 12, 12);
        box.setBackground(createBoxBackground(context));
        ((ViewGroup) box).setAddStatesFromChildren(true); // the ring around the text field

        bar.setTextColors(ModernUi.TEXT, ModernUi.TEXT_SOFT);
        ModernUi.setFont(text, R.font.archivo_medium);
        ((MarginLayoutParams) text.getLayoutParams()).setMarginStart(ModernUi.dp(context, 18));
    }

    private static void styleButton(SearchOrbView button) {
        Context context = button.getContext();
        View circle = button.findViewById(R.id.search_orb);
        int size = ModernUi.dp(context, HEIGHT);
        circle.getLayoutParams().width = size;
        circle.getLayoutParams().height = size;
        circle.setBackground(createButtonBackground(context));

        // The button passes its focused state only to the children that ask for it when added
        for (View child : new View[] {circle, button.findViewById(R.id.icon)}) {
            button.removeView(child);
            child.setDuplicateParentStateEnabled(true);
            button.addView(child);
        }

        button.setOrbColors(new Colors(Color.TRANSPARENT, Color.TRANSPARENT, Color.TRANSPARENT));
    }

    private static Drawable createIcon(Context context, @DrawableRes int resId) {
        return ModernUi.createIcon(context, resId, 24, ModernUi.createButtonText());
    }

    private static Drawable createButtonBackground(Context context) {
        return ModernUi.createButtonBackground(context, 0x24FFFFFF, HEIGHT / 2f);
    }

    private static Drawable createBoxBackground(Context context) {
        GradientDrawable focused = ModernUi.createShape(context, 0x24FFFFFF, HEIGHT / 2f);
        focused.setStroke(ModernUi.dp(context, 2.5f), Color.WHITE);
        StateListDrawable result = new StateListDrawable();
        result.addState(new int[] {android.R.attr.state_focused}, focused);
        result.addState(new int[0], ModernUi.createShape(context, 0x24FFFFFF, HEIGHT / 2f));
        return result;
    }

    private static void setMargins(View view, int start, int end) {
        MarginLayoutParams params = (MarginLayoutParams) view.getLayoutParams();
        params.setMarginStart(ModernUi.dp(view.getContext(), start));
        params.setMarginEnd(ModernUi.dp(view.getContext(), end));
    }
}
