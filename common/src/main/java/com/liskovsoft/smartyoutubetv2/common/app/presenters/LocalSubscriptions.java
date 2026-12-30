package com.liskovsoft.smartyoutubetv2.common.app.presenters;

import java.util.concurrent.Callable;
import com.liskovsoft.mediaserviceinterfaces.ContentService;
import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.mediaserviceinterfaces.data.MediaItem;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.sharedutils.rx.RxHelper;
import com.liskovsoft.youtubeapi.service.data.YouTubeMediaGroup;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import io.reactivex.Observable;

/**
 * Without an account the subscriptions come from the RSS feeds of the channels, which often fail (503).
 * Take the videos of the missing channels from their pages then.
 */
class LocalSubscriptions {
    private static final int MAX_CHANNELS = 20; // shortcut: each one is a request, show more when the feeds are gone for good
    private static final int MAX_VIDEOS = 12;

    static Observable<MediaGroup> complete(ContentService service, Callable<Boolean> isSigned) {
        return Observable.defer(() -> isSigned.call() ? service.getSubscriptionsObserve() : service.getSubscriptionsObserve()
                .map(MediaGroup::getMediaItems)
                .onErrorResumeNext((Throwable e) -> Helpers.containsAny(e.getMessage(), RxHelper.NULL_RESULT) ? Observable.empty() : Observable.error(e))
                .first(Collections.emptyList()).toObservable()
                .flatMap(videos -> addMissing(service, videos != null ? videos : Collections.emptyList())));
    }

    private static Observable<MediaGroup> addMissing(ContentService service, List<MediaItem> videos) {
        return service.getSubscribedChannelsObserve()
                .flatMapIterable(MediaGroup::getMediaItems)
                .filter(channel -> channel.getChannelId() != null && !hasChannel(videos, channel.getChannelId()))
                .take(MAX_CHANNELS)
                .concatMapEager(channel -> service.getChannelObserve(channel.getChannelId())
                        .take(1).map(LocalSubscriptions::getLatest).onErrorReturnItem(Collections.emptyList()), 5, 1)
                .startWith(Observable.just(videos))
                .toList().toObservable()
                .map(LocalSubscriptions::toGroup);
    }

    static boolean hasChannel(List<MediaItem> videos, String channelId) {
        return Helpers.findFirst(videos, video -> channelId.equals(video.getChannelId())) != null;
    }

    /** The first row of a channel is its newest videos */
    private static List<MediaItem> getLatest(List<MediaGroup> rows) {
        for (MediaGroup row : rows) {
            if (row != null && !row.isEmpty()) {
                return new ArrayList<>(row.getMediaItems().subList(0, Math.min(MAX_VIDEOS, row.getMediaItems().size())));
            }
        }
        return Collections.emptyList();
    }

    @SuppressWarnings("unchecked")
    private static MediaGroup toGroup(List<List<MediaItem>> channels) {
        List<MediaItem> videos = PopularRows.mix(channels.toArray(new List[0]));
        if (videos.isEmpty()) {
            throw new IllegalStateException(RxHelper.NULL_RESULT); // shown as "Sign in"
        }

        YouTubeMediaGroup result = new YouTubeMediaGroup(MediaGroup.TYPE_SUBSCRIPTIONS);
        result.setMediaItems(videos);
        return result;
    }
}
