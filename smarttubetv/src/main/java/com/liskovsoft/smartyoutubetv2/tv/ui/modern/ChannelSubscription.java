package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.liskovsoft.googlecommon.common.helpers.YouTubeHelper;
import com.liskovsoft.mediaserviceinterfaces.MediaItemService;
import com.liskovsoft.mediaserviceinterfaces.data.MediaItemMetadata;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.sharedutils.helpers.MessageHelpers;
import com.liskovsoft.sharedutils.mylogger.Log;
import com.liskovsoft.sharedutils.rx.RxHelper;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.CategoryEmptyError;
import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.youtubeapi.service.YouTubeServiceManager;

import io.reactivex.disposables.Disposable;

/**
 * The Subscribe button of a channel page. YouTube tells the state only together with a video of the channel.
 */
public class ChannelSubscription {
    private static final String TAG = ChannelSubscription.class.getSimpleName();
    private final MediaItemService mService = YouTubeServiceManager.instance().getMediaItemService();
    private Disposable mLoadAction;
    private Disposable mToggleAction;
    private String mChannelId;
    private String mName;
    private CharSequence mTitle;
    private boolean mIsSubscribed;
    private View mHeader;

    public static void addButton(ViewGroup header) {
        Context context = header.getContext();
        TextView button = new TextView(context);
        button.setId(R.id.action_subscribe);
        ModernUi.styleButton(button, R.drawable.modern_ic_bell);
        button.setVisibility(View.GONE);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.END);
        params.topMargin = ModernUi.dp(context, 30);
        params.setMarginEnd(ModernUi.dp(context, 48));
        header.addView(button, params);
    }

    public void bind(View header) {
        mHeader = header;
        View button = header.findViewById(R.id.action_subscribe);
        if (button != null) {
            button.setOnClickListener(v -> toggle());
        }
        update();
    }

    /**
     * @param channelId the opened channel. Its page may start with a video of someone else.
     * @param name musicians have a second channel with the same name
     */
    public void load(VideoGroup group, String channelId, String name) {
        Video video = mLoadAction == null && group.getVideos() != null ? Helpers.findFirst(group.getVideos(), item -> item.videoId != null) : null;

        if (video == null) {
            return;
        }

        mLoadAction = mService.getMetadataObserve(video.videoId).subscribe(
                metadata -> onLoaded(metadata, channelId, name),
                error -> Log.e(TAG, "Can't load the subscription: %s", error.getMessage())
        );
    }

    private void onLoaded(MediaItemMetadata metadata, String channelId, String name) {
        String id = metadata.getChannelId();

        if (id == null || Helpers.startsWith(channelId, "UC") && !id.equals(channelId)
                && (name == null || !name.equalsIgnoreCase(metadata.getAuthor()))) {
            return;
        }

        mChannelId = id;
        mIsSubscribed = metadata.isSubscribed();
        mName = metadata.getAuthor();
        mTitle = metadata.getAuthor() != null ? YouTubeHelper.createInfo(metadata.getAuthor(), metadata.getSubscriberCount()) : null;
        update();
    }

    /** @return null if it isn't loaded */
    @Nullable
    public String getName() {
        return mName;
    }

    private void toggle() {
        if (RxHelper.isAnyActionRunning(mToggleAction)) {
            return;
        }

        String channelId = mChannelId;
        boolean wasSubscribed = mIsSubscribed;
        mIsSubscribed = !wasSubscribed;
        update();

        mToggleAction = RxHelper.execute(wasSubscribed ? mService.unsubscribeObserve(channelId) : mService.subscribeObserve(channelId), error -> {
            Log.e(TAG, "Can't change the subscription: %s", error.getMessage());
            Context context = mHeader.getContext();
            MessageHelpers.showLongMessage(context, CategoryEmptyError.isDisconnected(context) ? R.string.error_offline : R.string.error_failed);

            if (channelId.equals(mChannelId)) { // still the same page
                mIsSubscribed = wasSubscribed;
                update();
            }
        });
    }

    private void update() {
        TextView button = mHeader != null ? mHeader.findViewById(R.id.action_subscribe) : null;

        if (button == null) {
            return;
        }

        button.setVisibility(mChannelId != null ? View.VISIBLE : View.GONE);
        button.setText(mIsSubscribed ? R.string.subscribed_to_channel : R.string.action_subscribe);
        ModernUi.setButtonIcon(button, mIsSubscribed ? R.drawable.modern_ic_ok : R.drawable.modern_ic_bell);

        if (mTitle != null) {
            ((TextView) mHeader.findViewById(android.R.id.title)).setText(mTitle);
        }
    }

    /**
     * Another channel or a closed page
     */
    public void reset() {
        RxHelper.disposeActions(mLoadAction);
        mLoadAction = null;
        mToggleAction = null; // goes on
        mChannelId = null;
        mName = null;
        mTitle = null;
        mIsSubscribed = false;
        update();
    }
}
