package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.view.ContextThemeWrapper;
import android.view.View;
import android.widget.TextView;

import com.liskovsoft.smartyoutubetv2.tv.R;
import com.liskovsoft.smartyoutubetv2.tv.ui.widgets.complexcardview.ComplexImageCardView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = Application.class)
public class CardTitleTest {
    @Test
    public void aLongTitleGetsSmallerAndLeavesOneLineForTheDetails() {
        ComplexImageCardView card = new ComplexImageCardView(new ContextThemeWrapper(RuntimeEnvironment.application, R.style.App_Theme_Modern_Browse));
        card.setTitleLinesNum(4);
        card.setContentLinesNum(2);
        card.applyModernLook();
        TextView title = card.findViewById(R.id.title_text);
        TextView details = card.findViewById(R.id.content_text);
        View info = card.findViewById(R.id.info_field);
        int height = info.getMinimumHeight();

        card.setTitleText("Short");
        card.setMainImageDimensions(163, 90);
        float size = title.getTextSize();
        assertEquals(2, details.getMaxLines());

        StringBuilder text = new StringBuilder();
        for (int i = 0; i < 40; i++) {
            text.append("word\n"); // Robolectric doesn't break lines
        }
        card.setTitleText(text);
        card.setMainImageDimensions(163, 90);
        assertTrue(title.getTextSize() < size);
        assertEquals(1, details.getMaxLines());

        card.setTitleText("Short"); // the card is used again
        card.setMainImageDimensions(163, 90);
        assertEquals(size, title.getTextSize(), 0);
        assertEquals(2, details.getMaxLines());
        assertEquals(height, info.getMinimumHeight());
    }
}
