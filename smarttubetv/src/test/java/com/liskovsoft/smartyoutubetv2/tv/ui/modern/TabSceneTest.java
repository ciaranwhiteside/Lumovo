package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;

import com.liskovsoft.smartyoutubetv2.tv.R;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.lang.reflect.Field;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = Application.class)
public class TabSceneTest {
    /** Only the picture for other tabs uses the icon, so there an icon that doesn't exist fails */
    private static final int NO_ICON = Integer.MAX_VALUE;

    @Test
    public void everyDescribedTabHasItsOwnPicture() {
        int count = 0;

        for (Field text : R.string.class.getFields()) {
            String name = text.getName().replace("loading_", "");
            if (text.getName().startsWith("loading_") && !name.equals("other") && !name.equals("slow")) {
                draw(name);
                count++;
            }
        }

        assertTrue("Found " + count, count >= 17);
    }

    @Test(expected = Resources.NotFoundException.class)
    public void pinnedTabsShowTheirIcon() {
        draw("pin");
    }

    private void draw(String name) {
        Activity activity = Robolectric.buildActivity(Activity.class).get();
        activity.setTheme(R.style.Theme_AppCompat);
        TabScene view = new TabScene(activity);
        view.layout(0, 0, 640, 360);
        view.loop(name, NO_ICON);

        for (int i = 0; i <= 20; i++) { // one loop, up to its last moment
            view.mTime = i / 20f;
            view.onDraw(new Canvas( // Robolectric's draw() doesn't call it
                    Bitmap.createBitmap(640, 360, Bitmap.Config.ARGB_8888)));
        }
        view.stop();
    }
}
