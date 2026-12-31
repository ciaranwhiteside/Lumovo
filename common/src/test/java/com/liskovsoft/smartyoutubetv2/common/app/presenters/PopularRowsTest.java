package com.liskovsoft.smartyoutubetv2.common.app.presenters;

import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.youtubeapi.service.data.YouTubeMediaGroup;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import io.reactivex.Observable;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

public class PopularRowsTest {
    @Test
    public void takesOneRowOfEachSectionInTurn() {
        assertEquals(Arrays.asList("music1", "sport1", "music2", "music3"),
                PopularRows.mix(Arrays.asList("music1", "music2", "music3"), Collections.<String>emptyList(), Arrays.asList("sport1")));
    }

    @Test
    public void aFailedSectionComesAfterTheRowsOfTheOthers() {
        YouTubeMediaGroup row = new YouTubeMediaGroup(MediaGroup.TYPE_MUSIC);
        row.setMediaItems(Collections.singletonList(null));
        Observable<List<MediaGroup>> works = Observable.just(Collections.singletonList(row));
        IllegalStateException error = new IllegalStateException("timeout");

        PopularRows.mixFirst(works, Observable.error(error), works).test().assertValue(Arrays.asList(row, row)).assertError(error);
        PopularRows.mixFirst(works, Observable.empty(), works).test().assertValue(Arrays.asList(row, row)).assertComplete();
    }

    @Test
    public void emptyHomeHasNoVideos() {
        assertFalse(PopularRows.hasVideos(Collections.emptyList()));
        assertFalse(PopularRows.hasVideos(Collections.singletonList(null)));
    }
}
