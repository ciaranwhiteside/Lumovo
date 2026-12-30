package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import static org.junit.Assert.assertEquals;

import android.app.Application;
import android.content.Context;

import com.liskovsoft.smartyoutubetv2.tv.R;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = Application.class)
public class OptionHelpTest {
    @Test
    public void explanationsAreFoundByTitle() {
        Context context = RuntimeEnvironment.application;
        assertEquals(R.string.help_context_menu, OptionHelp.getText(context, context.getString(R.string.context_menu)));
        assertEquals(R.drawable.modern_ic_next, OptionHelp.getIcon(context, context.getString(R.string.play_next)));
    }

    @Test
    public void optionsAddedLaterNeedNoExplanation() {
        assertEquals(0, OptionHelp.getText(RuntimeEnvironment.application, "New option"));
        assertEquals(0, OptionHelp.getText(RuntimeEnvironment.application, null));
        assertEquals(R.drawable.modern_ic_more, OptionHelp.getIcon(RuntimeEnvironment.application, "New option"));
    }
}
