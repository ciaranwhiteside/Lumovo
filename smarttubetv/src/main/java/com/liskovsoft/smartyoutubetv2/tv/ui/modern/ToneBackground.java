package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import android.animation.ValueAnimator;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Soft gradient in the colours of a thumbnail. Fades when they change.
 */
public class ToneBackground extends Drawable {
    private static final int FADE_MS = 600;
    private final Paint mPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private Tone mTone = Tone.current();
    private Bitmap mPicture = paint(mTone);
    private Bitmap mPrevious; // while fading
    private ValueAnimator mAnimator;

    public void setTone(Tone tone) {
        if (tone.ground == mTone.ground && tone.dark == mTone.dark) {
            return;
        }

        if (mAnimator != null) {
            mAnimator.cancel();
        }

        Bitmap shown = mPicture;
        if (mPrevious != null) { // still fading: go on from what's on the screen
            shown = Bitmap.createBitmap(shown.getWidth(), shown.getHeight(), Bitmap.Config.ARGB_8888);
            draw(new Canvas(shown), new Rect(0, 0, shown.getWidth(), shown.getHeight()));
        }

        mTone = tone;
        mPicture = paint(tone);
        mPrevious = shown;
        mPaint.setAlpha(0);
        mAnimator = ValueAnimator.ofInt(0, 255).setDuration(FADE_MS);
        mAnimator.addUpdateListener(animation -> {
            int alpha = (int) animation.getAnimatedValue();
            mPaint.setAlpha(alpha);
            if (alpha == 255) {
                mPrevious = null;
            }
            invalidateSelf();
        });
        mAnimator.start();
    }

    private static Bitmap paint(Tone tone) {
        return ModernUi.paintGradient(.3f, .7f, new int[] {tone.ground, tone.dark}, new float[] {.25f, 1});
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        draw(canvas, getBounds());
    }

    private void draw(Canvas canvas, Rect bounds) {
        if (mPrevious != null) {
            int alpha = mPaint.getAlpha();
            mPaint.setAlpha(255);
            canvas.drawBitmap(mPrevious, null, bounds, mPaint);
            mPaint.setAlpha(alpha);
        }

        canvas.drawBitmap(mPicture, null, bounds, mPaint);
    }

    @Override
    public void setAlpha(int alpha) {
        // NOP
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter colorFilter) {
        // NOP
    }

    @Override
    public int getOpacity() {
        return PixelFormat.OPAQUE;
    }
}
