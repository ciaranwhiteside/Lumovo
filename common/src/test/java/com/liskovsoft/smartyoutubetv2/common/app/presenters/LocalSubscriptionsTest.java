package com.liskovsoft.smartyoutubetv2.common.app.presenters;

import com.liskovsoft.mediaserviceinterfaces.ContentService;
import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.mediaserviceinterfaces.data.MediaItem;
import com.liskovsoft.sharedutils.rx.RxHelper;
import com.liskovsoft.youtubeapi.service.data.YouTubeMediaGroup;

import org.junit.Test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import io.reactivex.Observable;

import static org.junit.Assert.assertEquals;

public class LocalSubscriptionsTest {
    @Test
    public void channelsWithoutFeedAreTakenFromTheirPages() {
        assertEquals(Arrays.asList("a", "b"), load(Observable.just(group("a")), false)); // the feed of b failed
        assertEquals(Arrays.asList("a", "b"), load(Observable.error(new IllegalStateException(RxHelper.NULL_RESULT)), false)); // both failed
        assertEquals(Collections.singletonList("a"), load(Observable.just(group("a")), true)); // YouTube knows best
    }

    private static List<String> load(Observable<MediaGroup> feeds, boolean isSigned) {
        ContentService service = (ContentService) Proxy.newProxyInstance(LocalSubscriptionsTest.class.getClassLoader(), new Class[] {ContentService.class},
                (proxy, method, args) -> method.getName().equals("getSubscriptionsObserve") ? feeds :
                        method.getName().equals("getSubscribedChannelsObserve") ? Observable.just(group("a", "b")) :
                                Observable.just(Collections.singletonList(group((String) args[0]))));
        List<String> result = new ArrayList<>();
        for (MediaItem item : LocalSubscriptions.complete(service, () -> isSigned).blockingFirst().getMediaItems()) {
            result.add(item.getChannelId());
        }
        return result;
    }

    private static MediaGroup group(String... channels) {
        List<MediaItem> items = new ArrayList<>();
        for (String channel : channels) {
            items.add((MediaItem) Proxy.newProxyInstance(LocalSubscriptionsTest.class.getClassLoader(), new Class[] {MediaItem.class},
                    (proxy, method, args) -> method.getName().equals("getChannelId") ? channel : null));
        }
        YouTubeMediaGroup group = new YouTubeMediaGroup(MediaGroup.TYPE_SUBSCRIPTIONS);
        group.setMediaItems(items);
        return group;
    }
}
