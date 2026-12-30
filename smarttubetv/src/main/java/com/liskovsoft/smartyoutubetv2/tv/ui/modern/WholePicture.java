package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;

import androidx.annotation.NonNull;

import com.bumptech.glide.load.engine.bitmap_recycle.BitmapPool;
import com.bumptech.glide.load.resource.bitmap.BitmapTransformation;
import com.bumptech.glide.load.resource.bitmap.TransformationUtils;

import java.security.MessageDigest;

/**
 * Fills a wide frame. Covers of music are square, sometimes with bars of one colour next to them: they lie on a blurred copy of
 * themselves instead. So do old videos with black bars. Everything else is cropped as usual.
 */
public class WholePicture extends BitmapTransformation {
    private static final String ID = "WholePicture.2";
    private static final int SAMPLES = 24;
    private static final int TOLERANCE = 20;
    private static final float SQUARE = 1.2f;
    private static final int BLUR_WIDTH = 64;
    private static final int BLUR_RADIUS = 4;

    private final boolean mIsBlurOnly;

    interface Pixels {
        int get(int x, int y);
    }

    public WholePicture() {
        this(false);
    }

    /** @param isBlurOnly only what lies behind the picture */
    WholePicture(boolean isBlurOnly) {
        mIsBlurOnly = isBlurOnly;
    }

    @Override
    protected Bitmap transform(@NonNull BitmapPool pool, @NonNull Bitmap source, int width, int height) {
        float shape = source.getWidth() / (float) source.getHeight();

        if (width <= height) { // the cards of Shorts
            return TransformationUtils.centerCrop(pool, source, width, height);
        }

        Rect picture = new Rect(0, 0, source.getWidth(), source.getHeight());

        if (shape >= SQUARE) {
            Rect frame = crop(picture, width / (float) height); // 4:3 thumbnails have black bars above and below
            picture = findPicture(source::getPixel, frame);

            if (picture.equals(frame) && !mIsBlurOnly) {
                return TransformationUtils.centerCrop(pool, source, width, height);
            }
        }

        // Not RGB_565, which would show steps in the blurred colours
        Bitmap result = pool.get(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(result);
        Bitmap blurred = blur(source, crop(picture, width / (float) height), height * BLUR_WIDTH / width);
        ColorMatrix colors = new ColorMatrix();
        colors.setSaturation(1.6f); // blurring makes them grey
        Paint smooth = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.DITHER_FLAG);
        smooth.setColorFilter(new ColorMatrixColorFilter(colors));
        canvas.drawBitmap(blurred, null, new Rect(0, 0, width, height), smooth);
        blurred.recycle();
        canvas.drawColor(0x40000000);

        if (mIsBlurOnly) {
            return result;
        }

        boolean isCover = picture.width() < picture.height() * SQUARE && shape > 1 / SQUARE; // a portrait is as high as its video
        float scale = Math.min(width / (float) picture.width(), height / (float) picture.height()) * (isCover ? .84f : 1);
        RectF place = new RectF(0, 0, picture.width() * scale, picture.height() * scale);
        place.offset((width - place.width()) / 2, (height - place.height()) / 2);

        BitmapShader shader = new BitmapShader(source, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        Matrix matrix = new Matrix();
        matrix.setRectToRect(new RectF(picture), place, Matrix.ScaleToFit.FILL);
        shader.setLocalMatrix(matrix);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        float radius = isCover ? height * .04f : 0;

        if (isCover) {
            Paint shadow = new Paint(Paint.ANTI_ALIAS_FLAG);
            shadow.setShadowLayer(height * .06f, 0, height * .015f, 0x99000000);
            canvas.drawRoundRect(place, radius, radius, shadow);
        }

        paint.setShader(shader);
        canvas.drawRoundRect(place, radius, radius, paint);
        return result;
    }

    /** The largest part of this shape, in the middle */
    private static Rect crop(Rect all, float shape) {
        int width = Math.min(all.width(), Math.round(all.height() * shape));
        int height = Math.min(all.height(), Math.round(all.width() / shape));
        int left = all.left + (all.width() - width) / 2;
        int top = all.top + (all.height() - height) / 2;
        return new Rect(left, top, left + width, top + height);
    }

    /** @return the frame without the bars at the sides, or above and below */
    static Rect findPicture(Pixels pixels, Rect frame) {
        int side = findBar(pixels, frame.left, frame.top, frame.width(), frame.height());
        if (side > 0) {
            return new Rect(frame.left + side, frame.top, frame.right - side, frame.bottom);
        }

        int above = findBar((x, y) -> pixels.get(y, x), frame.top, frame.left, frame.height(), frame.width());
        return new Rect(frame.left, frame.top + above, frame.right, frame.bottom - above);
    }

    /**
     * @return the width of two equal bars of the same colour. 0 for something in front of a plain background:
     * that has no straight edge from the top to the bottom.
     */
    private static int findBar(Pixels pixels, int left, int top, int width, int height) {
        int color = pixels.get(left, top + height / 2);
        int max = width * 3 / 8;
        int first = 0;
        while (first < max && countOther(pixels, left + first, top, height, color) == 0) {
            first++;
        }

        if (first < width / 25 || first == max) {
            return 0;
        }

        int last = 0;
        while (last < max && countOther(pixels, left + width - 1 - last, top, height, color) == 0) {
            last++;
        }

        int blur = width / 100 + 1; // of the edge, by the compression
        boolean isSquare = Math.abs(width - first - last - height) <= blur * 2;
        int enough = SAMPLES * (isSquare ? 4 : 8) / 10;

        int leftEdge = countOther(pixels, left + first + blur, top, height, color);
        int rightEdge = countOther(pixels, left + width - 1 - last - blur, top, height, color);

        // Something dark in the picture may hide most of the other edge
        return Math.abs(first - last) <= blur && Math.max(leftEdge, rightEdge) >= enough ? Math.max(first, last) + blur / 2 : 0;
    }

    private static int countOther(Pixels pixels, int x, int top, int height, int color) {
        int count = 0;
        for (int i = 0; i < SAMPLES; i++) {
            int other = pixels.get(x, top + (2 * i + 1) * height / (2 * SAMPLES));
            if (Math.abs(Color.red(other) - Color.red(color)) > TOLERANCE || Math.abs(Color.green(other) - Color.green(color)) > TOLERANCE
                    || Math.abs(Color.blue(other) - Color.blue(color)) > TOLERANCE) {
                count++;
            }
        }
        return count;
    }

    /** Small, it's stretched later */
    private static Bitmap blur(Bitmap source, Rect part, int height) {
        Bitmap result = Bitmap.createBitmap(BLUR_WIDTH, height, Bitmap.Config.ARGB_8888);
        new Canvas(result).drawBitmap(source, part, new Rect(0, 0, BLUR_WIDTH, height), new Paint(Paint.FILTER_BITMAP_FLAG));
        int[] colors = new int[BLUR_WIDTH * height];
        result.getPixels(colors, 0, BLUR_WIDTH, 0, 0, BLUR_WIDTH, height);

        for (int i = 0; i < 2; i++) { // twice looks round instead of square
            colors = blurLines(colors, BLUR_WIDTH, height); // these also swap the sides
            colors = blurLines(colors, height, BLUR_WIDTH);
        }

        result.setPixels(colors, 0, BLUR_WIDTH, 0, 0, BLUR_WIDTH, height);
        return result;
    }

    private static int[] blurLines(int[] colors, int width, int height) {
        int[] result = new int[colors.length];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int red = 0, green = 0, blue = 0;
                for (int i = -BLUR_RADIUS; i <= BLUR_RADIUS; i++) {
                    int color = colors[y * width + Math.max(0, Math.min(width - 1, x + i))];
                    red += Color.red(color);
                    green += Color.green(color);
                    blue += Color.blue(color);
                }
                int count = BLUR_RADIUS * 2 + 1;
                result[x * height + y] = Color.rgb(red / count, green / count, blue / count);
            }
        }
        return result;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof WholePicture && ((WholePicture) other).mIsBlurOnly == mIsBlurOnly;
    }

    @Override
    public int hashCode() {
        return ID.hashCode() + (mIsBlurOnly ? 1 : 0);
    }

    @Override
    public void updateDiskCacheKey(@NonNull MessageDigest digest) {
        digest.update((ID + mIsBlurOnly).getBytes(CHARSET));
    }
}
