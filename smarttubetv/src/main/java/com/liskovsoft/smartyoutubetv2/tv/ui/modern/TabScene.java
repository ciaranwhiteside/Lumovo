package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;

import androidx.annotation.DrawableRes;

import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * A picture for each tab, repeated without a visible seam until the videos are there.
 * With animations turned off on the TV it stands still.
 */
@SuppressLint("ViewConstructor")
class TabScene extends SceneView {
    static final int LOOP_MS = 4_800;
    private static final int TEAL = 0xFF5FD3C4;
    private static final int VIOLET = 0xFF9B7BFF;
    private Bitmap mGround;
    private final Path mLens = new Path();

    TabScene(Context context) {
        super(context);
        preload(FILMS);
    }

    /**
     * @param name of the icon of the tab
     * @param icon for the tabs without an own picture
     */
    void loop(String name, @DrawableRes int icon) {
        int[] colors = getColors(name);
        mGround = colors != null ? ModernUi.paintGradient(.3f, .7f, colors, null) : null;
        mFallbackIcon = icon;
        mLoops = 0;
        start(name, LOOP_MS, ValueAnimator.INFINITE);
    }

    private static int[] getColors(String name) {
        switch (name) {
            case "shorts": return new int[] {0xFF6B1F4B, 0xFF240B22};
            case "trending": return new int[] {0xFF7A3118, 0xFF2A0F0C};
            case "sports": return new int[] {0xFF1F7A4A, 0xFF0C3A2A};
            case "gaming": return new int[] {0xFF38237A, 0xFF120B30};
            case "news": return new int[] {0xFF17406B, 0xFF081526};
            case "music": return new int[] {0xFF6E2436, 0xFF210A16};
            case "channels": return new int[] {0xFF125A5E, 0xFF07222B};
            case "blocked_channels": return new int[] {0xFF3A3F4B, 0xFF14161C};
            case "subscriptions": return new int[] {0xFF7B2430, 0xFF260B14};
            case "history": return new int[] {0xFF2B4570, 0xFF0D1628};
            case "playlist": return new int[] {0xFF44307A, 0xFF150F2C};
            case "notification": return new int[] {0xFF7A4B16, 0xFF2A160A};
            case "queue": return new int[] {0xFF1D4E63, 0xFF0A1C28};
            case "search": return new int[] {0xFF1B2540, 0xFF090D18};
            case "home":
            case "kids_home":
            case "live":
            case "my_videos": return null; // a landscape
            default: return new int[] {0xFF3D3170, 0xFF130E28};
        }
    }

    @Override
    void drawScene(Canvas canvas, String scene, float height) {
        if (mGround != null) {
            mRect.set(0, 0, 320, height);
            mPaint.setAlpha(255);
            canvas.drawBitmap(mGround, null, mRect, mPaint);
        }

        switch (scene) {
            case "home": drawHome(canvas); break;
            case "shorts": drawShorts(canvas, height); break;
            case "trending": drawTrending(canvas); break;
            case "kids_home": drawKids(canvas); break;
            case "sports": drawSports(canvas); break;
            case "live": drawLive(canvas); break;
            case "gaming": drawGaming(canvas); break;
            case "news": drawNews(canvas); break;
            case "music": drawMusic(canvas); break;
            case "channels": drawChannels(canvas, false); break;
            case "blocked_channels": drawChannels(canvas, true); break;
            case "subscriptions": drawSubscriptions(canvas); break;
            case "history": drawHistory(canvas); break;
            case "playlist": drawPlaylists(canvas); break;
            case "my_videos": drawCamera(canvas); break;
            case "notification": drawNotifications(canvas); break;
            case "queue": drawQueue(canvas); break;
            case "search": drawSearch(canvas); break;
            default: drawOther(canvas);
        }
    }

    // Scenes

    /** The light of the logo */
    private void drawHome(Canvas canvas) {
        float zoom = 1.08f + .03f * wave(0);
        film(canvas, R.drawable.modern_film_eclipse, 0, 0, 320, 180, 0, zoom, 255);
        float x = 160 + 48 * zoom; // where the dark disc of the picture is
        float y = 90 - 28.4f * zoom;
        icon(canvas, R.drawable.modern_ic_play, x + 1, y, 30, Color.WHITE);
        comet(canvas, x + 1.5f, y + 2, 41 * zoom, 2.2f, 2, Color.WHITE);
    }

    /** Swipe to the next one, and the next one. The only upright picture, as the videos of the tab. */
    private void drawShorts(Canvas canvas, float height) {
        float position = steps(3);
        int first = (int) Math.floor(position);
        for (int i = 0; i < 2; i++) {
            float top = (first + i - position) * (height + 24);
            film(canvas, getFilm(first + i), 0, top, 320, top + height, 0, 1.02f, 255);
        }

        int[] icons = {R.drawable.modern_ic_like, R.drawable.modern_ic_chat, R.drawable.modern_ic_share};
        for (int i = 0; i < icons.length; i++) {
            float y = height - 226 + i * 72;
            circle(canvas, 276, y, 27, 0x59000000);
            icon(canvas, icons[i], 276, y, 30, Color.WHITE);
        }
        circle(canvas, 42, height - 82, 18, 0xE6FFFFFF);
        box(canvas, 70, height - 88, 190, height - 76, 6, 0xE6FFFFFF);
        box(canvas, 24, height - 48, 216, height - 37, 5.5f, 0x99FFFFFF);
    }

    /** Everything goes up */
    private void drawTrending(Canvas canvas) {
        float lastX = 0;
        float lastY = 0;
        for (int i = 0; i < 5; i++) {
            float x = 40 + i * 60;
            float top = 122 - i * 17 - 11 * wave(-i / 5f);
            film(canvas, getFilm(i), x - 22, top, x + 22, 190, 8, 1, 255);
            float y = top - 16;
            if (i > 0) {
                line(canvas, lastX, lastY, x, y, 2.4f, 0xCCFFFFFF);
            }
            lastX = x;
            lastY = y;
        }
        circle(canvas, lastX, lastY, 8 + 4 * wave(0), 0x40FFFFFF);
        circle(canvas, lastX, lastY, 5, Color.WHITE);
    }

    /** Balloons over the lake */
    private void drawKids(Canvas canvas) {
        film(canvas, R.drawable.modern_film_day, 0, 0, 320, 180, 0, 1.04f, 255);
        int[] colors = {ROSE, AMBER, VIOLET, CORAL, TEAL, 0xFFFFEBCF};
        float time = (mLoops % 2 + mTime) / 2;
        for (int i = 0; i < colors.length; i++) {
            float rise = (time + i * .39f) % 1;
            float radius = 15 + i * 4 % 11;
            float x = 34 + i * 50 + 6 * swing(i * .21f);
            float y = 215 - rise * 290;
            line(canvas, x, y + radius, x - 3 * swing(i * .21f - .1f), y + radius + 30, .9f, 0x99FFFFFF);
            mPaint.setColor(colors[i]);
            mRect.set(x - radius * .88f, y - radius, x + radius * .88f, y + radius * 1.08f);
            canvas.drawOval(mRect, mPaint);
            circle(canvas, x - radius * .34f, y - radius * .4f, radius * .2f, 0x73FFFFFF);
        }
    }

    /** Pass, pass, pass */
    private void drawSports(Canvas canvas) {
        for (int i = 0; i < 4; i++) {
            box(canvas, i * 80, 0, i * 80 + 40, 180, 0, 0x0FFFFFFF);
        }
        int lines = 0x8CFFFFFF;
        line(canvas, 160, 0, 160, 180, 2, lines);
        ring(canvas, 160, 90, 36, 2, lines);
        circle(canvas, 160, 90, 3, lines);
        mRect.set(-20, 40, 46, 140);
        outline(canvas, 0, 2, lines);
        mRect.set(274, 40, 340, 140);
        outline(canvas, 0, 2, lines);

        float[] spots = {70, 128, 214, 44, 262, 126, 70, 128};
        float time = Math.min(mTime * 3, 2.999f);
        int pass = (int) time;
        float part = smooth(time - pass);
        float x = lerp(spots[pass * 2], spots[pass * 2 + 2], part);
        float y = lerp(spots[pass * 2 + 1], spots[pass * 2 + 3], part);
        float hop = (float) Math.sin(Math.PI * part) * 26;
        for (int i = 0; i < 3; i++) {
            ring(canvas, spots[i * 2], spots[i * 2 + 1], 13, 2.4f, i == pass || i == (pass + 1) % 3 ? AMBER : 0x59FFFFFF);
        }
        circle(canvas, x + hop * .3f, y + 5, 8, 0x4D000000);
        circle(canvas, x, y - hop, 9 + hop * .12f, Color.WHITE);
        canvas.save();
        canvas.translate(x, y - hop);
        canvas.scale(1 + hop * .013f, 1 + hop * .013f);
        canvas.rotate(mTime * 720);
        circle(canvas, 0, 0, 2.7f, INK);
        for (int i = 0; i < 5; i++) {
            canvas.rotate(72);
            circle(canvas, 0, -6.8f, 1.5f, INK);
        }
        canvas.restore();
    }

    /** On air */
    private void drawLive(Canvas canvas) {
        film(canvas, R.drawable.modern_film_night, 0, 0, 320, 180, 0, 1.06f, 255);
        box(canvas, 0, 0, 320, 180, 0, 0x59050814);
        for (int i = 0; i < 4; i++) {
            float grow = (mTime * 2 + i / 4f) % 1;
            ring(canvas, 160, 90, 20 + grow * 110, 3 - 2 * grow, alpha(Color.WHITE, .75f * (1 - grow) * smooth(grow * 5)));
        }
        circle(canvas, 160, 90, 21 + 3 * wave(0), 0x4DF43B5E);
        ball(canvas, 160, 90, 17, 1);
    }

    /** Hop from block to block and take the lights */
    private void drawGaming(Canvas canvas) {
        for (int i = 0; i < 14; i++) {
            box(canvas, i * 97 % 320, i * 53 % 110 + 6, i * 97 % 320 + 2.4f, i * 53 % 110 + 8.4f, 0, 0x59FFFFFF);
        }

        float[] heights = {42, 64, 86, 56};
        int[] colors = {TEAL, VIOLET, CORAL, ROSE};
        float step = 64;
        float position = mTime * 4;
        float playerX = 112;
        for (int i = -2; i < 9; i++) {
            float x = playerX + (i - position) * step;
            float top = 180 - heights[(i + 4) % 4];
            box(canvas, x - 24, top, x + 24, 190, 5, 0xFF2B1F69);
            box(canvas, x - 24, top, x + 24, top + 9, 4, colors[(i + 4) % 4]);
            if (i > position && i - position > .12f) {
                circle(canvas, x, top - 24 - 2 * wave(i / 4f), 5, AMBER);
            }
        }

        int from = (int) position % 4;
        float part = position - (int) position;
        float ground = lerp(heights[from], heights[(from + 1) % 4], smooth(part));
        float hop = 4 * part * (1 - part) * 34;
        ball(canvas, playerX, 180 - ground - 11 - hop, 11, 1);
    }

    /** The world and its headlines */
    private void drawNews(Canvas canvas) {
        globe(canvas, 246, 90, 58, (mLoops % 3 + mTime) * (float) Math.PI / 3);
        float gone = 1 - ease(.9f, 1);
        for (int i = 0; i < 3; i++) {
            float shown = i == 0 ? 1 : Math.min(ease(i * .2f - .1f, i * .2f + .1f), gone);
            float y = 26 + i * 46;
            film(canvas, getFilm(i + 1), 22, y, 78, y + 36, 5, 1, Math.round(255 * shown));
            box(canvas, 88, y + 7, 88 + lerp(10, 78 - i * 8, shown), y + 14, 3.5f, alpha(Color.WHITE, shown));
            box(canvas, 88, y + 21, 88 + lerp(10, 50 + i * 9, shown), y + 27, 3, alpha(Color.WHITE, .5f * shown));
        }
    }

    private void drawMusic(Canvas canvas) {
        float x = 132;
        float y = 92;
        circle(canvas, x + 3, y + 5, 78, 0x40000000);
        circle(canvas, x, y, 78, INK);
        for (int i = 0; i < 6; i++) {
            ring(canvas, x, y, 36 + i * 7, .8f, 0x24FFFFFF);
        }
        mPaint.setColor(0x14FFFFFF); // the shine doesn't turn
        mRect.set(x - 76, y - 76, x + 76, y + 76);
        for (int i = 0; i < 3; i++) {
            canvas.drawArc(mRect, -62 + i * 5, 34 - i * 10, true, mPaint);
            canvas.drawArc(mRect, 118 + i * 5, 34 - i * 10, true, mPaint);
        }
        canvas.save();
        canvas.rotate(mTime * 720, x, y);
        film(canvas, R.drawable.modern_film_dunes, x - 27, y - 27, x + 27, y + 27, 27, 1, 255);
        canvas.restore();
        circle(canvas, x, y, 3.5f, INK);

        canvas.save();
        canvas.rotate(1.2f * swing(0), 246, 34);
        line(canvas, 246, 34, 232, 112, 4, 0xFFE9E4E6);
        line(canvas, 232, 112, 194, 134, 4, 0xFFE9E4E6);
        line(canvas, 197, 132, 187, 138, 9, Color.WHITE);
        canvas.restore();
        circle(canvas, 246, 34, 11, 0xFFE9E4E6);
        circle(canvas, 246, 34, 4.5f, INK);

        for (int i = 0; i < 4; i++) {
            float half = 5 + 13 * Math.abs((float) Math.sin(2 * Math.PI * (mTime * (2 + i % 2) + i * .17f)));
            box(canvas, 262 + i * 11, 110 - half, 267 + i * 11, 110 + half, 2.5f, i % 2 == 0 ? AMBER : CORAL);
        }
    }

    /** One after the other */
    private void drawChannels(Canvas canvas, boolean areHidden) {
        for (int i = 0; i < 5; i++) {
            float focus = smooth(wave(-i / 5f) * 4 - 3);
            float x = 40 + i * 60;
            float radius = 22 + 7 * focus;
            film(canvas, getFilm(i), x - radius, 90 - radius, x + radius, 90 + radius, radius, 1.25f, areHidden ? 80 : 255);
            if (areHidden) {
                icon(canvas, R.drawable.modern_ic_eye_off, x, 90, 20 + 6 * focus, alpha(Color.WHITE, .55f + .45f * focus));
            } else if (focus > 0) {
                ring(canvas, x, 90, radius + 4, 2.4f, alpha(Color.WHITE, focus));
            }
        }
    }

    /** New videos land on top of the pile */
    private void drawSubscriptions(Canvas canvas) {
        float position = steps(3);
        int last = (int) Math.floor(position);
        float part = position - last;
        for (int i = 3; i >= -1; i--) { // from the back
            float depth = i + part;
            float size = depth < 0 ? 1 : 1 - .13f * depth;
            float x = depth < 0 ? 160 - 250 * depth : 160;
            float y = 100 - 19 * Math.max(0, depth);
            float half = 82 * size;
            film(canvas, getFilm(last - i), x - half, y - half * 9 / 16, x + half, y + half * 9 / 16, 8, 1, 255);
            box(canvas, x - half, y - half * 9 / 16, x + half, y + half * 9 / 16, 8, alpha(0xFF260B14, Math.max(0, depth) * .27f));
        }
        float isNew = Math.abs(2 * part - 1);
        circle(canvas, 242, 54, 10 * isNew, Color.WHITE);
        circle(canvas, 242, 54, 7 * isNew, ROSE);
    }

    /** Back in time */
    private void drawHistory(Canvas canvas) {
        float shift = steps(3);
        int first = (int) Math.floor(shift);
        for (int i = -1; i < 4; i++) {
            float x = 118 + (i + shift - first) * 92;
            film(canvas, getFilm(i - first + 4), x, 64, x + 84, 64 + 47.25f, 6, 1, 150);
        }
        circle(canvas, 96, 90, 66, 0xFF172641);
        ring(canvas, 96, 90, 58, 4, Color.WHITE);
        canvas.save();
        for (int i = 0; i < 12; i++) {
            line(canvas, 96, 40, 96, i % 3 == 0 ? 47 : 43, 2, 0xB3FFFFFF);
            canvas.rotate(30, 96, 90);
        }
        canvas.restore();
        hand(canvas, -(mLoops + mTime) * 30 - 60, 26, 5, Color.WHITE);
        hand(canvas, -mTime * 360, 40, 3.4f, AMBER);
        circle(canvas, 96, 90, 5, Color.WHITE);
    }

    private void hand(Canvas canvas, float angle, float length, float width, int color) {
        canvas.save();
        canvas.rotate(angle, 96, 90);
        line(canvas, 96, 90, 96, 90 - length, width, color);
        canvas.restore();
    }

    /** The first one moves to the end */
    private void drawPlaylists(Canvas canvas) {
        float position = steps(4);
        int first = (int) Math.floor(position);
        float part = position - first;
        for (int i = 3; i >= 0; i--) { // the moving one is above the others
            int item = (first + i) % 4;
            float y = 18 + (i == 0 ? 3 * part : i - part) * 37;
            float x = 62 + (i == 0 ? 26 * (float) Math.sin(Math.PI * part) : 0);
            box(canvas, x, y, x + 196, y + 33, 7, i == 0 && part > 0 ? 0xFF7A64B8 : 0xFF59458F);
            film(canvas, getFilm(item), x + 4, y + 4, x + 48, y + 29, 4, 1, 255);
            box(canvas, x + 58, y + 9, x + 118 + item * 13, y + 15, 3, Color.WHITE);
            box(canvas, x + 58, y + 20, x + 100 + item * 7, y + 24.5f, 2.2f, 0x80FFFFFF);
        }
    }

    /** Through the camera */
    private void drawCamera(Canvas canvas) {
        film(canvas, R.drawable.modern_film_forest, 0, 0, 320, 180, 0, 1.14f + .08f * wave(0), 255);
        for (int i = 0; i < 4; i++) {
            float x = i % 2 == 0 ? 22 : 298;
            float y = i < 2 ? 20 : 160;
            line(canvas, x, y, x + (i % 2 == 0 ? 24 : -24), y, 3, Color.WHITE);
            line(canvas, x, y, x, y + (i < 2 ? 24 : -24), 3, Color.WHITE);
        }
        float half = 26 - 5 * wave(.5f);
        mRect.set(116 - half, 68 - half, 116 + half, 68 + half); // the sun
        outline(canvas, 6, 1.8f, AMBER);
        circle(canvas, 42, 39, 5, alpha(ROSE, .35f + .65f * wave(0)));
        text(canvas, "REC", 52, 43.5f, 12.5f, mBoldFont, Color.WHITE);
    }

    private void drawNotifications(Canvas canvas) {
        float ringing = 1 - ease(.35f, .8f);
        float angle = 17 * ringing * (float) Math.sin(2 * Math.PI * mTime * 5);
        for (int i = 0; i < 2; i++) {
            float grow = (mTime * 3 + i / 2f) % 1;
            ring(canvas, 160, 90, 48 + 60 * grow, 2.4f, alpha(Color.WHITE, .4f * ringing * (1 - grow) * smooth(grow * 5)));
        }
        circle(canvas, 160, 90, 48, 0x26FFFFFF);
        canvas.save();
        canvas.rotate(angle, 160, 58);
        icon(canvas, R.drawable.modern_ic_bell, 160, 90, 58, Color.WHITE);
        canvas.restore();
        circle(canvas, 186, 62, 11, ROSE);
        circle(canvas, 186, 62, 4, Color.WHITE);
    }

    /** The first one plays, then the next one takes its place */
    private void drawQueue(Canvas canvas) {
        float play = (mTime * 2) % 1;
        float move = smooth((play - .72f) / .28f);
        int first = mLoops * 2 + (int) (mTime * 2 % 2);
        for (int i = 0; i < 4; i++) {
            float place = i - move;
            float width = lerp(82, 150, Math.max(0, Math.min(1, 1 - place)));
            float x = place < 0 ? 20 + place * 180 : 20 + Math.min(place, 1) * 162 + Math.max(0, place - 1) * 94;
            float height = width * 9 / 16;
            film(canvas, getFilm(first + i), x, 90 - height / 2, x + width, 90 + height / 2, 8, 1, 255);
            if (i == 0) {
                float bottom = 90 + height / 2 - 9;
                box(canvas, x + 9, bottom - 4, x + width - 9, bottom, 2, 0x66FFFFFF);
                box(canvas, x + 9, bottom - 4, x + 9 + (width - 18) * Math.min(1, .06f + play / .72f), bottom, 2, Color.WHITE);
            }
        }
    }

    /** A magnifier passes over dim pictures and lights up one after the other */
    private void drawSearch(Canvas canvas) {
        drawFilmWall(canvas, 70);
        float x = 160 + 74 * swing(0);
        float y = 88 + 22 * swing(.25f);
        mLens.reset();
        mLens.addCircle(x, y, 38, Path.Direction.CW);
        canvas.save();
        canvas.clipPath(mLens);
        canvas.scale(1.18f, 1.18f, x, y);
        drawFilmWall(canvas, 255);
        canvas.restore();
        ring(canvas, x, y, 38, 5, Color.WHITE);
        mPaint.setStrokeCap(Paint.Cap.ROUND);
        mPaint.setStrokeWidth(9);
        canvas.drawLine(x + 30, y + 30, x + 52, y + 52, mPaint);
    }

    private void drawFilmWall(Canvas canvas, int visible) {
        for (int i = 0; i < 6; i++) {
            float left = 16 + i % 3 * 98;
            float top = 28 + i / 3 * 66;
            film(canvas, getFilm(i), left, top, left + 92, top + 58, 7, 1.02f, visible);
        }
    }

    private void drawOther(Canvas canvas) {
        circle(canvas, 160, 90, 40, 0x1FFFFFFF);
        if (mFallbackIcon > 0) {
            icon(canvas, mFallbackIcon, 160, 90, 38, Color.WHITE);
        }
        comet(canvas, 160, 90, 48, 2.6f, 2, AMBER);
    }

    // Pieces

    static int getFilm(int index) {
        return FILMS[Math.floorMod(index, FILMS.length)];
    }

    /** From 0 to 1 and back, once per loop */
    private float wave(float shift) {
        return .5f - .5f * (float) Math.cos(2 * Math.PI * (mTime + shift));
    }

    private float swing(float shift) {
        return (float) Math.sin(2 * Math.PI * (mTime + shift));
    }

    /** Rests, then moves on by one. Keeps counting in the next loop. */
    private float steps(int count) {
        float time = mTime * count;
        int step = Math.min((int) time, count - 1);
        return mLoops * count + step + smooth((time - step - .4f) / .6f);
    }

    private void line(Canvas canvas, float fromX, float fromY, float toX, float toY, float width, int color) {
        mPaint.setStrokeCap(Paint.Cap.ROUND);
        mPaint.setStrokeWidth(width);
        mPaint.setColor(color);
        canvas.drawLine(fromX, fromY, toX, toY, mPaint);
        mPaint.setStrokeCap(Paint.Cap.BUTT);
    }

    /** A light with a tail runs around */
    private void comet(Canvas canvas, float x, float y, float radius, float width, int turns, int color) {
        ring(canvas, x, y, radius, width, alpha(color, .16f));
        mPaint.setStyle(Paint.Style.STROKE);
        mRect.set(x - radius, y - radius, x + radius, y + radius);
        float head = mTime * 360 * turns - 90;
        for (int i = 0; i < 18; i++) {
            mPaint.setColor(alpha(color, 1 - i / 18f));
            canvas.drawArc(mRect, head - i * 7 - 7, 7.3f, false, mPaint);
        }
        mPaint.setStyle(Paint.Style.FILL);
        double angle = Math.toRadians(head);
        circle(canvas, x + radius * (float) Math.cos(angle), y + radius * (float) Math.sin(angle), width * 1.3f, color);
    }
}
