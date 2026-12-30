package com.liskovsoft.smartyoutubetv2.tv.presenter;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.leanback.widget.FocusHighlight;
import androidx.leanback.widget.ListRowPresenter;
import androidx.leanback.widget.Presenter;
import androidx.leanback.widget.RowHeaderPresenter;
import androidx.leanback.widget.RowPresenter;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.modern.ModernUi;
import com.liskovsoft.smartyoutubetv2.tv.util.ViewUtil;

public class CustomListRowPresenter extends ListRowPresenter {
    private final boolean mIsModernLook;

    public CustomListRowPresenter() {
        this(false);
    }

    public CustomListRowPresenter(boolean isModernLook) {
        super(isModernLook ? FocusHighlight.ZOOM_FACTOR_NONE : ViewUtil.FOCUS_ZOOM_FACTOR, ViewUtil.FOCUS_DIMMER_ENABLED);
        setSelectEffectEnabled(ViewUtil.ROW_SELECT_EFFECT_ENABLED);
        mIsModernLook = isModernLook;

        if (isModernLook) {
            setShadowEnabled(false);
            setHeaderPresenter(new RowHeaderPresenter() {
                @Override
                public Presenter.ViewHolder onCreateViewHolder(ViewGroup parent) {
                    Presenter.ViewHolder holder = super.onCreateViewHolder(parent);
                    TextView title = holder.view.findViewById(R.id.row_header);
                    if (title != null) {
                        ModernUi.setFont(title, R.font.archivo_bold);
                    }
                    return holder;
                }
            });
        }
    }

    @Override
    protected void onRowViewSelected(RowPresenter.ViewHolder holder, boolean selected) {
        super.onRowViewSelected(holder, selected);
        updatePadding(holder);
    }

    @Override
    protected void onRowViewExpanded(RowPresenter.ViewHolder holder, boolean expanded) {
        super.onRowViewExpanded(holder, expanded);
        updatePadding(holder);
    }

    private void updatePadding(RowPresenter.ViewHolder holder) {
        if (mIsModernLook) { // same height for all rows
            View grid = ((ViewHolder) holder).getGridView();
            grid.setPadding(grid.getPaddingLeft(), ModernUi.dp(grid.getContext(), 4), grid.getPaddingRight(), ModernUi.dp(grid.getContext(), 10));
        }
    }
}
