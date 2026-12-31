package com.liskovsoft.smartyoutubetv2.common.app.presenters.dialogs;

import android.content.Context;

import com.liskovsoft.sharedutils.helpers.MessageHelpers;
import com.liskovsoft.smartyoutubetv2.common.R;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.UiOptionItem;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.AppDialogPresenter;
import com.liskovsoft.smartyoutubetv2.common.app.presenters.BrowsePresenter;
import com.liskovsoft.smartyoutubetv2.common.prefs.FeedFilter;
import com.liskovsoft.smartyoutubetv2.common.utils.SimpleEditDialog;

import java.util.ArrayList;
import java.util.List;

/**
 * The words whose videos stay out of the feeds, see {@link FeedFilter}
 */
public class HiddenWordsPresenter {
    /** All hidden words, one can be typed */
    public static void showWords(Context context) {
        FeedFilter filter = FeedFilter.instance(context);
        List<String> words = filter.getWords();
        AppDialogPresenter dialog = AppDialogPresenter.instance(context);

        dialog.appendSingleButton(UiOptionItem.from(context.getString(R.string.add_hidden_word), option ->
                SimpleEditDialog.show(dialog.getContext(), context.getString(R.string.add_hidden_word), null, word -> { // above the settings
                    filter.setHidden(word, true);
                    dialog.goBack();
                    showWords(context); // with the new word
                    return true;
                })));

        if (!words.isEmpty()) {
            List<OptionItem> options = new ArrayList<>();
            for (String word : words) {
                options.add(UiOptionItem.from(word, option -> filter.setHidden(word, option.isSelected()), true));
            }
            dialog.appendCheckedCategory(context.getString(R.string.hidden_words), options);
        }

        dialog.enableExpandable(false); // a page, even with one button
        dialog.showDialog(context.getString(R.string.hide_by_words), () -> {
            if (!words.equals(filter.getWords())) {
                BrowsePresenter.instance(context).refresh(false);
            }
        });
    }

    /** No typing: the words of a title */
    public static void showWordsOf(Context context, Video video, Runnable onHidden) {
        AppDialogPresenter dialog = AppDialogPresenter.instance(context);

        for (String word : FeedFilter.getWords(video.title)) {
            dialog.appendSingleButton(UiOptionItem.from(word, option -> {
                FeedFilter.instance(context).setHidden(word, true);
                MessageHelpers.showLongMessage(context, context.getString(R.string.word_hidden, word));
                onHidden.run();
                dialog.closeDialog();
            }));
        }

        dialog.enableExpandable(false); // don't hide the only word without asking
        dialog.showDialog(context.getString(R.string.hide_by_word_of_title));
    }
}
