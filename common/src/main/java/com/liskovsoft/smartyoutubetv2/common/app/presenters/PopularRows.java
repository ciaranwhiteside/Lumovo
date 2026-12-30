package com.liskovsoft.smartyoutubetv2.common.app.presenters;

import com.liskovsoft.mediaserviceinterfaces.ContentService;
import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;

import java.util.ArrayList;
import java.util.List;

import io.reactivex.Observable;

/**
 * YouTube gives no Home without an account. Fill it with rows of the public sections.
 */
class PopularRows {
    static Observable<List<MediaGroup>> orElse(ContentService service) {
        return service.getHomeObserve()
                .filter(PopularRows::hasVideos)
                .switchIfEmpty(Observable.zip(
                        first(service.getMusicObserve()), first(service.getGamingObserve()), first(service.getSportsObserve()),
                        PopularRows::mix));
    }

    /** A section that fails must not empty the others */
    private static Observable<List<MediaGroup>> first(Observable<List<MediaGroup>> section) {
        return section.filter(PopularRows::hasVideos).take(1).defaultIfEmpty(new ArrayList<>()).onErrorReturnItem(new ArrayList<>());
    }

    static boolean hasVideos(List<MediaGroup> groups) {
        for (MediaGroup group : groups) {
            if (group != null && !group.isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /** One row of each in turn */
    @SafeVarargs
    static <T> List<T> mix(List<T>... sections) {
        List<T> result = new ArrayList<>();
        int size = 0;
        for (List<T> section : sections) {
            size = Math.max(size, section.size());
        }
        for (int i = 0; i < size; i++) {
            for (List<T> section : sections) {
                if (i < section.size()) {
                    result.add(section.get(i));
                }
            }
        }
        return result;
    }
}
