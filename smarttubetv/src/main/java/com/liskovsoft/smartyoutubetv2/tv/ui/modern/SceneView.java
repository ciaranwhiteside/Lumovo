package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.text.format.DateFormat;
import android.util.SparseArray;
import android.view.animation.LinearInterpolator;

import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;
import androidx.appcompat.widget.AppCompatImageView;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;

import com.liskovsoft.smartyoutubetv2.tv.R;

import java.util.Date;

/**
 * Pictures that show what a setting does. Each one moves once, for less than five seconds, and then rests
 * on the frame that explains the most. With animations turned off on the TV, only that frame is shown.<br/>
 * Everything is drawn for a width of 320 (setup: 960).
 */
@SuppressLint("ViewConstructor")
public class SceneView extends AppCompatImageView {
    public static final String SETUP = "setup";
    private static final int DURATION_MS = 4_800;
    static final int AMBER = 0xFFFFC27A;
    static final int CORAL = 0xFFFF8250;
    static final int ROSE = 0xFFF43B5E;
    private static final int GREEN = 0xFF00D400; // as SponsorBlock marks sponsors
    static final int INK = 0xFF0C0D10;
    static final int[] FILMS = {
            R.drawable.modern_film_space, R.drawable.modern_film_dunes, R.drawable.modern_film_forest,
            R.drawable.modern_film_night, R.drawable.modern_film_day
    };
    private static final String[] GREETINGS = {"Merhaba", "こんにちは", "Hola", "Bonjour", "Hello", "Olá", "Привет"};

    final Paint mPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mText = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG | Paint.LINEAR_TEXT_FLAG);
    private final Paint mFilm = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    final RectF mRect = new RectF();
    private final Matrix mMatrix = new Matrix();
    private final SparseArray<BitmapShader> mShaders = new SparseArray<>();
    private final SparseArray<Bitmap> mBitmaps = new SparseArray<>();
    private final SparseArray<Drawable> mIcons = new SparseArray<>();
    final Typeface mTitleFont;
    final Typeface mBoldFont;
    private final Typeface mMediumFont;
    private ValueAnimator mAnimator;
    private String mScene = "";
    int mFallbackIcon;
    /** 0 to 1 */
    float mTime = 1;
    int mLoops;

    public SceneView(Context context) {
        super(context);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        setLayoutDirection(LAYOUT_DIRECTION_LTR);
        mTitleFont = ModernUi.createText(context, R.font.archivo_title, 16, 1).getTypeface();
        mBoldFont = ModernUi.createText(context, R.font.archivo_bold, 16, 1).getTypeface();
        mMediumFont = ModernUi.createText(context, R.font.archivo_medium, 16, 1).getTypeface();
    }

    /**
     * @param scene name of the icon of the setting
     * @param icon shown for the settings that SmartTube adds later
     */
    public void show(String scene, @DrawableRes int icon) {
        mFallbackIcon = icon;
        start(scene, DURATION_MS, 0);
    }

    void start(String scene, int durationMs, int repeatCount) {
        stop();
        mScene = scene;
        mTime = 0;
        mAnimator = ValueAnimator.ofFloat(0, 1).setDuration(durationMs);
        mAnimator.setRepeatCount(repeatCount);
        mAnimator.setInterpolator(new LinearInterpolator());
        mAnimator.addUpdateListener(animation -> {
            mTime = (float) animation.getAnimatedValue();
            onFrame();
        });
        mAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationRepeat(Animator animation) {
                mLoops++;
            }
        });
        mAnimator.start();
        invalidate();
    }

    void onFrame() {
        invalidate();
    }

    /** Stay on this frame */
    void pause() {
        if (mAnimator != null) {
            mAnimator.cancel();
        }
    }

    public void stop() {
        if (mAnimator != null) {
            mAnimator.end();
            mAnimator = null;
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        stop();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        boolean isSetup = SETUP.equals(mScene);
        float scale = getWidth() / (isSetup ? 960f : 320f);
        canvas.save();
        canvas.scale(scale, scale);
        drawScene(canvas, mScene, getHeight() / scale);
        canvas.restore();
    }

    void drawScene(Canvas canvas, String scene, float height) {
        switch (scene) {
            case SETUP: drawSetup(canvas, height); break;
            case "settings_account": drawAccounts(canvas); break;
            case "settings_cast": drawCast(canvas); break;
            case "settings_language": drawLanguage(canvas); break;
            case "settings_app": drawGeneral(canvas); break;
            case "settings_main_ui": drawInterface(canvas); break;
            case "settings_player": drawPlayer(canvas); break;
            case "settings_afr": drawFrameRate(canvas); break;
            case "settings_subtitles": film(canvas, R.drawable.modern_film_forest, 0, 0, 320, 180, 0, 1, 255); break;
            case "settings_search": drawSearch(canvas); break;
            case "settings_block": drawSponsor(canvas); break;
            case "settings_dearrow": drawDeArrow(canvas); break;
            case "settings_backup": drawBackup(canvas); break;
            case "settings_about": drawAbout(canvas); break;
            default: drawUnknown(canvas);
        }
    }

    // Scenes

    /** The light of the logo rises, then the video skips a sponsor */
    private void drawSetup(Canvas canvas, float height) {
        float rise = ease(0, .55f);
        float top = (height - 540) / 2; // screens that aren't 16:9
        image(canvas, R.drawable.modern_setup_sky, 0, top, 960, 540, 1);
        image(canvas, R.drawable.modern_setup_light, 686.4f - 256, top + 216 - 256 + 330 * (1 - rise), 512, 512, 1);
        image(canvas, R.drawable.modern_setup_land, 0, top, 960, 540, 1);
        image(canvas, R.drawable.modern_setup_reflection, 480, top + 396.5f, 412.5f, 143.5f, ease(.3f, .55f));
        box(canvas, 0, 0, 960, height, 0, alpha(0xFF05060C, .62f * (1 - rise)));

        timeline(canvas, 560, height - 66, 352, 4, ease(.5f, .6f), linear(.55f, 1));
    }

    /** Three of the four accounts are used, so the fourth one is hidden */
    private void drawAccounts(Canvas canvas) {
        float hide = ease(.55f, .75f);
        float move = ease(.2f, .38f);
        backdrop(canvas, 0xFF33204A, 0xFF140F24);
        float step = 74;
        float left = lerp(160 - step * 1.5f, 160 - step, hide);

        for (int i = 0; i < 4; i++) {
            float selected = i == 0 ? 1 - move : i == 1 ? move : 0;
            float radius = 25 + 6 * selected - (i == 3 ? 8 * hide : 0);
            int visible = i == 3 ? Math.round(255 * (1 - hide)) : 255;
            float x = left + step * i;
            film(canvas, FILMS[i], x - radius, 90 - radius, x + radius, 90 + radius, radius, 1.25f, visible);
            if (selected > 0) {
                ring(canvas, x, 90, radius + 4, 2.4f, alpha(Color.WHITE, selected));
            }
        }

        float check = ease(.42f, .5f);
        float x = left + step + 23;
        circle(canvas, x, 113, 9 * check, Color.WHITE);
        icon(canvas, R.drawable.modern_ic_ok, x, 113, 13 * check, INK);
    }

    /** From the phone to the TV */
    private void drawCast(Canvas canvas) {
        float fly = ease(.2f, .55f);
        backdrop(canvas, 0xFF1E3B4D, 0xFF0B1620);
        box(canvas, 116, 30, 300, 134, 7, 0xFF05070A); // the TV and its foot
        box(canvas, 178, 142, 238, 145, 1.5f, 0xFF05070A);
        box(canvas, 120, 34, 296, 130, 4, 0xFF10171E);
        box(canvas, 24, 38, 80, 146, 9, 0xFF05070A); // the phone
        box(canvas, 27, 41, 77, 143, 6, 0xFF1B2731);
        film(canvas, R.drawable.modern_film_space, 27, 50, 77, 78, 0, 1, 255);
        circle(canvas, 52, 112, 12, Color.WHITE);
        icon(canvas, fly > .5f ? R.drawable.modern_ic_pause : R.drawable.modern_ic_play, 52, 112, 14, INK);

        if (fly > 0) {
            float arc = (float) Math.sin(Math.PI * fly) * 14;
            film(canvas, R.drawable.modern_film_space, lerp(27, 120, fly), lerp(50, 34, fly) - arc,
                    lerp(77, 296, fly), lerp(78, 130, fly) - arc, 4 * fly, 1, 255);
        }

        float shown = ease(.55f, .65f);
        box(canvas, 130, 119, 286, 121.5f, 1.2f, alpha(0x66FFFFFF, shown));
        box(canvas, 130, 119, lerp(134, 210, linear(.55f, 1)), 121.5f, 1.2f, alpha(Color.WHITE, shown));
    }

    private void drawLanguage(Canvas canvas) {
        backdrop(canvas, 0xFF12475A, 0xFF081C2A);
        float turn = lerp(0, 2.2f, 1 - (float) Math.pow(1 - mTime, 2));
        globe(canvas, 252, 90, 74, turn);

        // A wheel of greetings that stops at Hello
        float position = 4 * (1 - (float) Math.pow(1 - linear(0, .85f), 3));
        for (int i = 0; i < GREETINGS.length; i++) {
            float distance = i - position;
            float strength = Math.max(0, 1 - Math.abs(distance) / 2.4f);
            float size = 15 + 15 * Math.max(0, 1 - Math.abs(distance));
            text(canvas, GREETINGS[i], 24, 90 + distance * 38 + size * .36f, size, mTitleFont, alpha(Color.WHITE, strength * strength));
        }
    }

    /** Nobody is watching: it gets dark, and the clock appears */
    private void drawGeneral(Canvas canvas) {
        float night = ease(.15f, .7f);
        film(canvas, R.drawable.modern_film_day, 0, 0, 320, 180, 0, 1.04f, 255);
        film(canvas, R.drawable.modern_film_night, 0, 0, 320, 180, 0, 1.04f, Math.round(255 * night));
        text(canvas, DateFormat.getTimeFormat(getContext()).format(new Date()), 24, 50, 27, mTitleFont, alpha(Color.WHITE, ease(.6f, .85f)));
    }

    /** The home screen in three sizes */
    private void drawInterface(Canvas canvas) {
        backdrop(canvas, 0xFF55283F, 0xFF27131F);
        float size = lerp(lerp(.75f, 1.15f, ease(.12f, .35f)), 1, ease(.6f, .8f));
        film(canvas, R.drawable.modern_film_eclipse, 304 - 150 * size, 24, 304, 24 + 84.4f * size, 6, 1, 255);
        text(canvas, getContext().getString(R.string.picture_title), 16, 28 + 22 * size, 17 * size, mTitleFont, Color.WHITE);
        text(canvas, getContext().getString(R.string.picture_details), 16, 28 + 36 * size, 8.5f * size, mMediumFont, 0xE0FFFFFF);
        icon(canvas, R.drawable.modern_ic_search, 19, 13, 8, Color.WHITE);
        circle(canvas, 299, 13, 5, AMBER);

        float top = 24 + 84.4f * size + 11;
        float width = 72 * size;
        for (int i = 0; i < 6; i++) {
            float left = 16 + i * (width + 7);
            film(canvas, FILMS[i % FILMS.length], left, top, left + width, top + width * 9 / 16, 4, 1, 255);
        }
        mRect.set(13.5f, top - 2.5f, 18.5f + width, top + width * 9 / 16 + 2.5f);
        outline(canvas, 6, 1.8f, Color.WHITE);
    }

    /** The buttons people use most, and the quality */
    private void drawPlayer(Canvas canvas) {
        film(canvas, R.drawable.modern_film_dunes, 0, 0, 320, 180, 0, 1 + .10f * mTime, 255);
        shade(canvas, 60);
        text(canvas, getContext().getString(R.string.picture_player), 18, 116, 14, mTitleFont, Color.WHITE);
        box(canvas, 18, 126, 302, 129, 1.5f, 0x66FFFFFF);
        float head = lerp(90, 170, mTime);
        box(canvas, 18, 126, head, 129, 1.5f, Color.WHITE);
        circle(canvas, head, 127.5f, 4, Color.WHITE);

        int[] icons = {R.drawable.modern_ic_prev, R.drawable.modern_ic_pause, R.drawable.modern_ic_next,
                R.drawable.modern_ic_speed, R.drawable.modern_ic_cc, R.drawable.modern_ic_hd};
        float focus = 1 + 2 * ease(.18f, .26f) + ease(.34f, .4f) + ease(.48f, .54f);
        for (int i = 0; i < icons.length; i++) {
            float x = i < 3 ? 30 + i * 32 : 226 + (i - 3) * 32;
            float focused = Math.max(0, 1 - Math.abs(focus - i));
            circle(canvas, x, 153, 13, focused > .5f ? Color.WHITE : 0x33FFFFFF);
            icon(canvas, icons[i], x, 153, 14, focused > .5f ? INK : Color.WHITE);
        }

        float menu = ease(.6f, .7f);
        if (menu > 0) {
            float y = 6 * (1 - menu);
            box(canvas, 232, 28 + y, 302, 100 + y, 8, alpha(0xF0171A20, menu));
            box(canvas, 236, 32 + y, 298, 52 + y, 5, alpha(Color.WHITE, menu));
            text(canvas, "2160p", 243, 46 + y, 11, mBoldFont, alpha(INK, menu));
            text(canvas, "1440p", 243, 68 + y, 11, mMediumFont, alpha(Color.WHITE, menu));
            text(canvas, "1080p", 243, 90 + y, 11, mMediumFont, alpha(Color.WHITE, menu));
        }
    }

    /** The same movement, uneven and even. The traces show it after it has stopped. */
    private void drawFrameRate(Canvas canvas) {
        backdrop(canvas, 0xFF1B2450, 0xFF0A0D20);
        float time = linear(.05f, .95f) * 10;

        for (int lane = 0; lane < 2; lane++) {
            float top = 14 + lane * 80;
            box(canvas, 14, top, 306, top + 72, 9, 0x59000000);
            text(canvas, getContext().getString(lane == 0 ? R.string.subtitles_off : R.string.picture_on), 26, top + 41, 13, mBoldFont,
                    lane == 0 ? 0xB3FFFFFF : Color.WHITE);

            for (int step = 0; step <= 10; step++) {
                // Too early, too late, too early...
                float position = lane == 0 && step > 0 && step < 10 ? step + (step % 2 == 0 ? .34f : -.34f) : step;
                float age = time - step;
                if (age >= 0) {
                    boolean isLast = age < 1 || step == 10;
                    float shown = lane == 1 && isLast && step < 10 ? step + Math.min(age, 1) : position;
                    ball(canvas, 82 + shown * 19.6f, top + 36, 15, isLast ? 1 : .10f + .025f * step);
                }
            }
        }
    }

    private void drawSearch(Canvas canvas) {
        film(canvas, R.drawable.modern_film_night, 0, 0, 320, 180, 0, 1.1f, 255);
        box(canvas, 0, 0, 320, 180, 0, 0x8C05070C);
        String query = getContext().getString(R.string.picture_search);
        int letters = Math.round(linear(.08f, .5f) * query.length());
        box(canvas, 22, 18, 298, 48, 15, Color.WHITE);
        icon(canvas, R.drawable.modern_ic_search, 39, 33, 14, INK);
        text(canvas, query.substring(0, letters), 52, 38, 14, mBoldFont, INK);
        if (mTime < 1) {
            float caret = 53.5f + mText.measureText(query, 0, letters);
            box(canvas, caret, 25, caret + 1.6f, 41, .8f, CORAL);
        }

        int[] titles = {R.string.picture_search_1, R.string.picture_search_2, R.string.picture_search_3};
        int[] films = {R.drawable.modern_film_forest, R.drawable.modern_film_night, R.drawable.modern_film_eclipse};
        for (int i = 0; i < titles.length; i++) {
            float shown = ease(.24f + i * .13f, .36f + i * .13f);
            float y = 58 + i * 37 + 8 * (1 - shown);
            film(canvas, films[i], 22, y, 76, y + 30.4f, 4, 1, Math.round(255 * shown));
            text(canvas, getContext().getString(titles[i]), 86, y + 19.5f, 12.5f, mMediumFont, alpha(Color.WHITE, shown));
        }
    }

    private void drawSponsor(Canvas canvas) {
        film(canvas, R.drawable.modern_film_forest, 0, 0, 320, 180, 0, 1 + .06f * mTime, 255);
        shade(canvas, 50);
        timeline(canvas, 22, 146, 276, 7, 1, linear(.05f, 1));
    }

    /** The loud version makes room for the calm one */
    private void drawDeArrow(Canvas canvas) {
        float swap = ease(.38f, .62f);
        backdrop(canvas, 0xFF24506A, 0xFF0D2130);

        canvas.save();
        canvas.translate(lerp(160, 84, swap), lerp(88, 66, swap));
        canvas.scale(lerp(1, .56f, swap), lerp(1, .56f, swap));
        canvas.rotate(-5 * swap);
        film(canvas, R.drawable.modern_film_day, -120, -67.5f, 120, 67.5f, 8, 1.35f, 255);
        mRect.set(38, -34, 92, 14);
        mPaint.setStyle(Paint.Style.STROKE);
        mPaint.setStrokeWidth(6);
        mPaint.setColor(0xFFFF1F1F);
        canvas.drawOval(mRect, mPaint);
        mPaint.setStyle(Paint.Style.FILL);
        shout(canvas, getContext().getString(R.string.picture_loud_1), -110, -36, 24, Color.WHITE);
        shout(canvas, getContext().getString(R.string.picture_loud_2), -110, 56, 26, 0xFFFFE600);
        box(canvas, -120, -67.5f, 120, 67.5f, 8, alpha(0xFF0D2130, .4f * swap));
        canvas.restore();

        if (swap > 0) {
            float y = 14 * (1 - swap);
            int visible = Math.round(255 * swap);
            film(canvas, R.drawable.modern_film_day, 124, 40 + y, 300, 139 + y, 8, 1, visible);
            text(canvas, getContext().getString(R.string.picture_calm), 125, 158 + y, 12, mBoldFont, alpha(Color.WHITE, swap));
        }
    }

    /** A copy of the account and the settings */
    private void drawBackup(Canvas canvas) {
        float move = ease(.15f, .5f);
        backdrop(canvas, 0xFF3B2B5E, 0xFF161026);
        settingsCard(canvas, 28, 1);
        settingsCard(canvas, lerp(28, 172, move), move > 0 ? 1 : 0);

        float dots = ease(.5f, .6f);
        for (int i = 0; i < 3; i++) {
            circle(canvas, 152.5f + i * 7.5f, 90, 1.8f * dots, alpha(Color.WHITE, .5f + .25f * i));
        }

        float check = ease(.6f, .72f);
        circle(canvas, 288, 34, 14 * check, GREEN);
        icon(canvas, R.drawable.modern_ic_ok, 288, 34, 19 * check, INK);
    }

    private void settingsCard(Canvas canvas, float x, float visible) {
        if (visible == 0) {
            return;
        }

        box(canvas, x, 30, x + 120, 150, 10, 0xFF6A56A0);
        film(canvas, R.drawable.modern_film_dunes, x + 12, 42, x + 40, 70, 14, 1.2f, 255);
        text(canvas, "Sam", x + 48, 61, 14, mBoldFont, Color.WHITE);
        int[] icons = {R.drawable.modern_ic_cc, R.drawable.modern_ic_speed};
        for (int i = 0; i < icons.length; i++) {
            float y = 94 + i * 32;
            icon(canvas, icons[i], x + 26, y, 18, Color.WHITE);
            box(canvas, x + 76, y - 8, x + 106, y + 8, 8, AMBER);
            circle(canvas, x + 98, y, 5.5f, INK);
        }
    }

    /** The light becomes the logo */
    private void drawAbout(Canvas canvas) {
        float zoom = 1 + .18f * ease(0, .6f);
        film(canvas, R.drawable.modern_film_eclipse, 0, 0, 320, 180, 0, zoom, 255);
        // Where the dark disc of the picture is
        float x = 160 + (208 - 160) * zoom;
        float y = 90 + (61.6f - 90) * zoom;
        float shown = ease(.5f, .68f);
        icon(canvas, R.drawable.modern_ic_play, x + 1, y, 34 * shown, Color.WHITE);
        text(canvas, getContext().getString(R.string.app_name), 22, 60, 30, mTitleFont, alpha(Color.WHITE, ease(.62f, .82f)));
    }

    private void drawUnknown(Canvas canvas) {
        film(canvas, R.drawable.modern_film_space, 0, 0, 320, 180, 0, 1.2f - .1f * ease(0, 1), 255);
        box(canvas, 0, 0, 320, 180, 0, 0x8005040F);
        if (mFallbackIcon > 0) {
            icon(canvas, mFallbackIcon, 160, 90, 60, Color.WHITE);
        }
    }

    // Pieces

    /**
     * The video reaches a sponsor and jumps behind it
     * @param time of its own, from 0 to 1
     */
    private void timeline(Canvas canvas, float x, float y, float width, float height, float visible, float time) {
        if (visible == 0) {
            return;
        }

        float start = x + width * .38f;
        float end = x + width * .66f;
        float jump = smooth((time - .42f) / .14f);
        float head = time < .42f ? lerp(x + width * .12f, start, time / .42f) : lerp(start, end, jump) + Math.max(0, time - .56f) * width * .22f;
        float middle = y + height / 2;
        box(canvas, x, y, x + width, y + height, height / 2, alpha(0x66FFFFFF, visible));
        box(canvas, x, y, Math.min(head, x + width), y + height, height / 2, alpha(Color.WHITE, visible));
        box(canvas, start, y, end, y + height, 0, alpha(GREEN, visible));

        float hop = (float) Math.sin(Math.PI * jump) * 22;
        circle(canvas, head, middle - hop, height * 1.15f + 1, alpha(Color.WHITE, visible));

        float chip = smooth((time - .5f) / .12f);
        if (chip > 0) {
            String label = getContext().getString(R.string.picture_skipped);
            float size = 13;
            mText.setTypeface(mBoldFont);
            mText.setTextSize(size);
            float half = mText.measureText(label) / 2 + 12;
            float center = (start + end) / 2;
            float bottom = y - 16 + 6 * (1 - chip);
            box(canvas, center - half, bottom - 26, center + half, bottom, 13, alpha(0xF00C0D10, chip));
            text(canvas, label, center - half + 12, bottom - 8.5f, size, mBoldFont, alpha(Color.WHITE, chip));
        }
    }

    void globe(Canvas canvas, float x, float y, float radius, float turn) {
        gradient(x - radius, y - radius, x + radius, y + radius, 0xFF7FE0CF, 0xFF1C6E9A);
        canvas.drawCircle(x, y, radius, mPaint);
        mPaint.setShader(null);

        mPaint.setStyle(Paint.Style.STROKE);
        mPaint.setStrokeWidth(1.2f);
        mPaint.setColor(0x80FFFFFF);
        for (int i = 0; i < 6; i++) {
            float half = (float) Math.abs(Math.cos(i * Math.PI / 6 + turn)) * radius;
            mRect.set(x - half, y - radius, x + half, y + radius);
            canvas.drawOval(mRect, mPaint);
        }
        for (int i = -2; i <= 2; i++) {
            float lineY = i * radius / 3;
            float half = (float) Math.sqrt(radius * radius - lineY * lineY);
            canvas.drawLine(x - half, y + lineY, x + half, y + lineY, mPaint);
        }
        mPaint.setStyle(Paint.Style.FILL);
    }

    void backdrop(Canvas canvas, int top, int bottom) {
        gradient(90, 0, 230, 180, top, bottom);
        canvas.drawRect(0, 0, 320, 180, mPaint);
        mPaint.setShader(null);
    }

    private void shade(Canvas canvas, float top) {
        gradient(0, top, 0, 180, 0x00040508, 0xD9040508);
        canvas.drawRect(0, top, 320, 180, mPaint);
        mPaint.setShader(null);
    }

    void gradient(float startX, float startY, float endX, float endY, int... colors) {
        mPaint.setAlpha(255); // the last color would make the gradient transparent
        mPaint.setShader(new LinearGradient(startX, startY, endX, endY, colors, null, Shader.TileMode.CLAMP));
    }

    void ball(Canvas canvas, float x, float y, float radius, float visible) {
        gradient(x - radius, y - radius, x + radius, y + radius, alpha(AMBER, visible), alpha(CORAL, visible), alpha(ROSE, visible));
        canvas.drawCircle(x, y, radius, mPaint);
        mPaint.setShader(null);
    }

    /** Fills the rectangle and keeps its proportions */
    void film(Canvas canvas, @DrawableRes int resId, float left, float top, float right, float bottom, float radius, float zoom, int visible) {
        if (visible <= 0) {
            return;
        }

        Bitmap bitmap = getBitmap(resId);
        BitmapShader shader = mShaders.get(resId);
        if (shader == null) {
            shader = new BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            mShaders.put(resId, shader);
        }

        float scale = Math.max((right - left) / bitmap.getWidth(), (bottom - top) / bitmap.getHeight()) * zoom;
        mMatrix.setScale(scale, scale);
        mMatrix.postTranslate((left + right - bitmap.getWidth() * scale) / 2, (top + bottom - bitmap.getHeight() * scale) / 2);
        shader.setLocalMatrix(mMatrix);
        mFilm.setShader(shader);
        mFilm.setAlpha(visible);
        mRect.set(left, top, right, bottom);
        canvas.drawRoundRect(mRect, radius, radius, mFilm);
        mFilm.setShader(null);
    }

    private void image(Canvas canvas, @DrawableRes int resId, float left, float top, float width, float height, float visible) {
        mFilm.setAlpha(Math.round(255 * visible));
        mRect.set(left, top, left + width, top + height);
        canvas.drawBitmap(getBitmap(resId), null, mRect, mFilm);
    }

    /** Decoded while drawing, each new picture would be a late frame */
    void preload(int... resIds) {
        new Thread(() -> {
            for (int resId : resIds) {
                Bitmap bitmap = BitmapFactory.decodeResource(getResources(), resId);
                post(() -> {
                    if (mBitmaps.get(resId) == null) {
                        mBitmaps.put(resId, bitmap);
                    }
                });
            }
        }).start();
    }

    private Bitmap getBitmap(@DrawableRes int resId) {
        Bitmap bitmap = mBitmaps.get(resId);
        if (bitmap == null) {
            bitmap = BitmapFactory.decodeResource(getResources(), resId);
            mBitmaps.put(resId, bitmap);
        }
        return bitmap;
    }

    void icon(Canvas canvas, @DrawableRes int resId, float x, float y, float size, int color) {
        Drawable icon = mIcons.get(resId);
        if (icon == null) {
            icon = DrawableCompat.wrap(ContextCompat.getDrawable(getContext(), resId).mutate());
            icon.setBounds(0, 0, 96, 96); // sharp on large screens too
            mIcons.put(resId, icon);
        }

        DrawableCompat.setTint(icon, color);
        canvas.save();
        canvas.translate(x - size / 2, y - size / 2);
        canvas.scale(size / 96, size / 96);
        icon.draw(canvas);
        canvas.restore();
    }

    void box(Canvas canvas, float left, float top, float right, float bottom, float radius, int color) {
        mPaint.setColor(color);
        mRect.set(left, top, right, bottom);
        canvas.drawRoundRect(mRect, radius, radius, mPaint);
    }

    void circle(Canvas canvas, float x, float y, float radius, int color) {
        mPaint.setColor(color);
        canvas.drawCircle(x, y, radius, mPaint);
    }

    void ring(Canvas canvas, float x, float y, float radius, float width, int color) {
        mRect.set(x - radius, y - radius, x + radius, y + radius);
        outline(canvas, radius, width, color);
    }

    void outline(Canvas canvas, float radius, float width, int color) {
        mPaint.setStyle(Paint.Style.STROKE);
        mPaint.setStrokeWidth(width);
        mPaint.setColor(color);
        canvas.drawRoundRect(mRect, radius, radius, mPaint);
        mPaint.setStyle(Paint.Style.FILL);
    }

    void text(Canvas canvas, String text, float x, float y, float size, Typeface font, int color) {
        mText.setTypeface(font);
        mText.setTextSize(size);
        mText.setColor(color);
        canvas.drawText(text, x, y, mText);
    }

    /** Thick, with a black border */
    private void shout(Canvas canvas, String text, float x, float y, float size, int color) {
        mText.setStyle(Paint.Style.STROKE);
        mText.setStrokeJoin(Paint.Join.ROUND);
        mText.setStrokeWidth(size * .22f);
        text(canvas, text, x, y, size, mTitleFont, Color.BLACK);
        mText.setStyle(Paint.Style.FILL);
        text(canvas, text, x, y, size, mTitleFont, color);
    }

    static int alpha(int color, float visible) {
        return Color.argb(Math.round(Color.alpha(color) * Math.max(0, Math.min(1, visible))), Color.red(color), Color.green(color), Color.blue(color));
    }

    static float lerp(float from, float to, float part) {
        return from + (to - from) * part;
    }

    static float smooth(float part) {
        part = Math.max(0, Math.min(1, part));
        return part * part * (3 - 2 * part);
    }

    float ease(float from, float to) {
        return smooth((mTime - from) / (to - from));
    }

    float linear(float from, float to) {
        return Math.max(0, Math.min(1, (mTime - from) / (to - from)));
    }
}
