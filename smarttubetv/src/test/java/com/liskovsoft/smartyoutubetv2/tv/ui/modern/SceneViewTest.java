package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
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
public class SceneViewTest {
    /** Only the picture for unknown settings uses the icon, so there an icon that doesn't exist fails */
    private static final int NO_ICON = Integer.MAX_VALUE;

    @Test
    public void everyDescribedSettingHasItsOwnPicture() {
        SceneView view = createView();
        Context context = view.getContext();
        int count = 0;

        for (Field icon : R.drawable.class.getFields()) {
            if (icon.getName().startsWith("settings_")
                    && context.getResources().getIdentifier(icon.getName() + "_desc", "string", context.getPackageName()) > 0) {
                draw(view, icon.getName());
                count++;
            }
        }

        assertTrue("Found " + count, count >= 13);
        draw(view, SceneView.SETUP);
    }

    @Test(expected = Resources.NotFoundException.class)
    public void unknownSettingsShowTheirIcon() {
        draw(createView(), "settings_new");
    }

    private SceneView createView() {
        Activity activity = Robolectric.buildActivity(Activity.class).get();
        activity.setTheme(R.style.Theme_AppCompat);
        SceneView view = new SceneView(activity);
        view.layout(0, 0, 640, 360);
        return view;
    }

    private void draw(SceneView view, String scene) {
        view.show(scene, NO_ICON);
        view.stop(); // the last frame
        view.onDraw(new Canvas( // Robolectric's draw() doesn't call it
                Bitmap.createBitmap(640, 360, Bitmap.Config.ARGB_8888)));
    }
}
