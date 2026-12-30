package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.framedrops.PlaybackBaseControlGlue;
import androidx.leanback.widget.Presenter;

import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * Title and details above the New player's timeline
 */
public class PlayerTitlePresenter extends Presenter {
    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent) {
        LinearLayout view = new LinearLayout(parent.getContext());
        view.setOrientation(LinearLayout.VERTICAL);
        TextView title = ModernUi.createText(parent.getContext(), R.font.archivo_title, 26, 3);
        title.setMaxWidth(ModernUi.dp(parent.getContext(), 750));
        view.addView(title);
        TextView details = ModernUi.createText(parent.getContext(), R.font.archivo_regular, 16, 1);
        details.setPadding(0, ModernUi.dp(parent.getContext(), 7), 0, 0);
        view.addView(details);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(ViewHolder viewHolder, Object item) {
        PlaybackBaseControlGlue<?> glue = (PlaybackBaseControlGlue<?>) item;
        ((TextView) ((ViewGroup) viewHolder.view).getChildAt(0)).setText(glue.getTitle());
        ((TextView) ((ViewGroup) viewHolder.view).getChildAt(1)).setText(glue.getSubtitle());
    }

    @Override
    public void onUnbindViewHolder(ViewHolder viewHolder) {
        // NOP
    }
}
