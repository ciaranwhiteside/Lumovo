package com.liskovsoft.smartyoutubetv2.common.prefs;

import android.annotation.SuppressLint;
import android.content.Context;

import com.liskovsoft.mediaserviceinterfaces.data.MediaGroup;
import com.liskovsoft.sharedutils.helpers.Helpers;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Keeps videos out of the feeds by the words of their title or because only members can watch them.
 * What the user opened or searched for stays complete.
 */
public class FeedFilter implements AppPrefs.ProfileChangeListener {
    private static final String FEED_FILTER = "feed_filter";
    /** shortcut: YouTube marks these videos with a text only, compare a style when MediaServiceCore passes it on */
    private static final String[] MEMBERS_LABELS = {"Members only", "Members first"};
    /** From Thai on, scripts don't put spaces between words */
    private static final char FIRST_UNSPACED = '\u0E00';
    @SuppressLint("StaticFieldLeak")
    private static FeedFilter sInstance;
    private final AppPrefs mPrefs;
    private final List<String> mWords = new ArrayList<>();
    private boolean mIsMembersOnlyHidden;

    private FeedFilter(Context context) {
        mPrefs = AppPrefs.instance(context);
        mPrefs.addListener(this);
        onProfileChanged();
    }

    public static FeedFilter instance(Context context) {
        if (sInstance == null) {
            sInstance = new FeedFilter(context.getApplicationContext());
        }

        return sInstance;
    }

    public List<String> getWords() {
        return new ArrayList<>(mWords);
    }

    public void setHidden(String word, boolean isHidden) {
        word = normalize(word);
        mWords.remove(word);
        if (isHidden && !word.isEmpty()) {
            mWords.add(word);
        }
        persist();
    }

    public boolean isMembersOnlyHidden() {
        return mIsMembersOnlyHidden;
    }

    public void setMembersOnlyHidden(boolean isHidden) {
        mIsMembersOnlyHidden = isHidden;
        persist();
    }

    public boolean isHidden(Video video, int groupType) {
        if (mWords.isEmpty() && !mIsMembersOnlyHidden || video.isChapter || !isFeed(groupType)
                || groupType == MediaGroup.TYPE_SUGGESTIONS && video.hasPlaylist()) { // the row of the playlist that is playing
            return false;
        }

        if (mIsMembersOnlyHidden && video.secondTitle != null) {
            for (String part : video.secondTitle.toString().split("[\u00A0" + Video.TERTIARY_TEXT_DELIM + "]")) {
                if (Helpers.equalsAny(part.trim(), (Object[]) MEMBERS_LABELS)) {
                    return true;
                }
            }
        }

        if (video.title != null && !mWords.isEmpty()) {
            String title = normalize(video.title);
            for (String word : mWords) {
                if (hasWord(title, word)) {
                    return true;
                }
            }
        }

        return false;
    }

    /** The words to choose from */
    public static List<String> getWords(String title) {
        Set<String> words = new LinkedHashSet<>();
        // An apostrophe belongs to the word, quotes around it don't
        for (String word : normalize(title).split("[^\\p{L}\\p{M}\\p{N}'’]+|(?<![\\p{L}\\p{M}\\p{N}])['’]+|['’]+(?![\\p{L}\\p{M}\\p{N}])")) {
            if (word.length() > 1) {
                words.add(word);
            }
        }
        return new ArrayList<>(words);
    }

    private static boolean isFeed(int groupType) {
        switch (groupType) {
            case MediaGroup.TYPE_UNDEFINED:
            case MediaGroup.TYPE_SEARCH:
            case MediaGroup.TYPE_HISTORY:
            case MediaGroup.TYPE_USER_PLAYLISTS:
            case MediaGroup.TYPE_CHANNEL:
            case MediaGroup.TYPE_CHANNEL_UPLOADS:
            case MediaGroup.TYPE_MY_VIDEOS:
            case MediaGroup.TYPE_PLAYBACK_QUEUE:
                return false;
        }
        return true;
    }

    /** Whole words only: "ai" isn't in "train" */
    private static boolean hasWord(String title, String word) {
        for (int i = title.indexOf(word); i != -1; i = title.indexOf(word, i + 1)) {
            if (!isLetter(title, i - 1) && !isLetter(title, i + word.length())) {
                return true;
            }
        }
        return false;
    }

    private static boolean isLetter(String text, int index) {
        if (index < 0 || index >= text.length()) {
            return false;
        }

        char c = text.charAt(index);
        boolean isSpaced = c < FIRST_UNSPACED || c >= '\u1E00' && c < '\u1F00'; // the second part is Latin, e.g. Vietnamese
        return isSpaced && String.valueOf(c).matches("[\\p{L}\\p{M}\\p{N}]");
    }

    private static String normalize(String text) {
        return text.trim().toLowerCase(Locale.ROOT);
    }

    private void persist() {
        mPrefs.setProfileData(FEED_FILTER, Helpers.mergeData(Helpers.mergeList(mWords), mIsMembersOnlyHidden));
    }

    @Override
    public void onProfileChanged() {
        String[] split = Helpers.splitData(mPrefs.getProfileData(FEED_FILTER));
        mWords.clear();
        mWords.addAll(Helpers.parseList(split, 0, word -> word.isEmpty() ? null : word));
        mIsMembersOnlyHidden = Helpers.parseBoolean(split, 1);
    }
}
