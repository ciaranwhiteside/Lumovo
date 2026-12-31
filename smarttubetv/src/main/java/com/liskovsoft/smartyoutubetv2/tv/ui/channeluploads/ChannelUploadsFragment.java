package com.liskovsoft.smartyoutubetv2.tv.ui.channeluploads;

import android.text.TextUtils;
import android.widget.TextView;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.leanback.widget.VerticalGridView;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.ChannelUploadsPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.interfaces.VideoGroupPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.views.ChannelUploadsView;
import com.liskovsoft.smartyoutubetv2.tv.ui.browse.video.VideoGridFragment;
import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.misc.ProgressBarManager;
import com.liskovsoft.smartyoutubetv2.tv.ui.modern.EndNote;
import com.liskovsoft.smartyoutubetv2.tv.ui.modern.MoreCards;

public class ChannelUploadsFragment extends VideoGridFragment implements ChannelUploadsView {
    private static final String SELECTED_ITEM_INDEX = "SelectedItemIndex";
    private ProgressBarManager mProgressBarManager;
    private MoreCards mMoreCards;
    private EndNote mEndNote;
    private String mTitle;
    private ChannelUploadsPresenter mChannelUploadsPresenter;
    private boolean mIsFragmentCreated;
    private int mRestoredItemIndex = -1;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(null); // Real restore takes place in the presenter

        mRestoredItemIndex = savedInstanceState != null ? savedInstanceState.getInt(SELECTED_ITEM_INDEX, -1) : -1;
        mIsFragmentCreated = true;
        mChannelUploadsPresenter = ChannelUploadsPresenter.instance(getContext());
        mChannelUploadsPresenter.setView(this);

        mProgressBarManager = new ProgressBarManager();
        mMoreCards = new MoreCards(mProgressBarManager);
        mEndNote = new EndNote(getContext(), this::getEndText, R.string.end_refresh, R.drawable.modern_ic_retry, mChannelUploadsPresenter::reload);
    }

    @Override
    protected VideoGroupPresenter getMainPresenter() {
        return ChannelUploadsPresenter.instance(getContext());
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);

        // Not robust. Because tab content often changed after reloading.
        outState.putInt(SELECTED_ITEM_INDEX, getPosition());
    }

    @Override
    public void onActivityCreated(@Nullable Bundle savedInstanceState) {
        super.onActivityCreated(savedInstanceState);

        // Don't move to onCreateView
        mProgressBarManager.setRootView((ViewGroup) getActivity().findViewById(android.R.id.content).getRootView());

        mChannelUploadsPresenter.onViewInitialized();

        // Restore state after crash
        setPosition(mRestoredItemIndex);
        mRestoredItemIndex = -1;
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        removeTopPadding();
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        mChannelUploadsPresenter.onViewDestroyed();
    }

    public void onFinish() {
        mChannelUploadsPresenter.onFinish();
    }

    @Override
    public void onResume() {
        super.onResume();

        if (!mIsFragmentCreated) {
            mChannelUploadsPresenter.onViewResumed();
        }

        mIsFragmentCreated = false;
    }

    @Override
    public void update(VideoGroup group) {
        super.update(group);
        if (group.getAction() == VideoGroup.ACTION_SYNC) {
            return; // watched videos, maybe of another list
        }
        mTitle = group.getTitle();

        TextView title = getActivity() != null ? getActivity().findViewById(R.id.channel_uploads_title) : null;
        if (title != null && !TextUtils.isEmpty(group.getTitle())) {
            title.setText(group.getTitle());
        }
    }

    @Override
    public void showProgressBar(boolean show) {
        if (show) {
            mMoreCards.show(getView());
        } else {
            mMoreCards.hide();
        }
        mEndNote.update(getBrowseGrid());
    }

    private String getEndText() {
        return TextUtils.isEmpty(mTitle) ? getString(R.string.end_of_list) : getString(R.string.end_of_tab, mTitle);
    }

    /**
     * https://stackoverflow.com/questions/9685658/add-padding-on-view-programmatically
     */
    private void removeTopPadding() {
        VerticalGridView browseGrid = getBrowseGrid();

        if (browseGrid == null) {
            return;
        }

        browseGrid.setPadding(browseGrid.getPaddingLeft(), browseGrid.getPaddingTop() / 3, browseGrid.getPaddingRight(), browseGrid.getPaddingBottom());
    }
}
