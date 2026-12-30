package com.liskovsoft.smartyoutubetv2.common.app.presenters;

import com.liskovsoft.mediaserviceinterfaces.ContentService;
import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import io.reactivex.Observable;

/**
 * YouTube gives no Home without an account. Fill it with rows of the public sections.
 */
class PopularRows {
    static Observable<List<MediaGroup>> orElse(ContentService service) {
        return service.getHomeObserve()
                .filter(PopularRows::hasVideos)
                .switchIfEmpty(mixFirst(service.getMusicObserve(), service.getGamingObserve(), service.getSportsObserve()));
    }

    /** A section that fails must not empty the others: its error comes after their rows */
    static Observable<List<MediaGroup>> mixFirst(Observable<List<MediaGroup>> music, Observable<List<MediaGroup>> gaming, Observable<List<MediaGroup>> sports) {
        return Observable.defer(() -> {
            AtomicReference<Throwable> error = new AtomicReference<>();
            return Observable.zip(first(music, error), first(gaming, error), first(sports, error), PopularRows::<MediaGroup>mix)
                    .concatWith(Observable.defer(() -> error.get() != null ? Observable.error(error.get()) : Observable.empty()));
        });
    }

    private static Observable<List<MediaGroup>> first(Observable<List<MediaGroup>> section, AtomicReference<Throwable> error) {
        return section.filter(PopularRows::hasVideos).take(1).defaultIfEmpty(new ArrayList<>())
                .doOnError(error::set).onErrorReturnItem(new ArrayList<>());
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
