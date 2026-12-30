package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import com.liskovsoft.smartyoutubetv2.tv.ui.mod.leanback.playerglue.seekpreview.ThumbsBar;

/**
 * Seek previews with rounded corners. The middle one has a white frame.
 */
public class PlayerThumbsBar extends ThumbsBar {
    public PlayerThumbsBar(Context context, AttributeSet attrs) {
        super(context, attrs);
        setHeroThumbSize(ModernUi.dp(context, 174), ModernUi.dp(context, 98));
        setThumbSize(ModernUi.dp(context, 142), ModernUi.dp(context, 80));
    }

    @Override
    protected View createThumbView(ViewGroup parent) {
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(ModernUi.TEXT);
        paint.setStrokeWidth(ModernUi.dp(getContext(), 5)); // the outer half is cut
        RectF bounds = new RectF();
        ImageView result = new ImageView(getContext()) {
            @Override
            protected void onDraw(Canvas canvas) {
                super.onDraw(canvas);

                if (parent.indexOfChild(this) == getHeroIndex()) {
                    bounds.set(0, 0, getWidth(), getHeight());
                    canvas.drawRoundRect(bounds, ModernUi.dp(getContext(), 9), ModernUi.dp(getContext(), 9), paint);
                }
            }
        };
        result.setScaleType(ImageView.ScaleType.CENTER_CROP);
        ModernUi.clip(result, 9);
        return result;
    }
}
