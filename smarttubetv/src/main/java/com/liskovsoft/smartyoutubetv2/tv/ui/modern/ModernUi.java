package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import java.text.SimpleDateFormat;
import java.text.ParseException;
import androidx.core.text.BidiFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import android.app.Activity;
import android.animation.Animator;
import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.StateListAnimator;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ClipDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build.VERSION;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.FontRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.res.ResourcesCompat;
import androidx.core.graphics.drawable.DrawableCompat;

import androidx.leanback.widget.VerticalGridView;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.RequestBuilder;
import com.bumptech.glide.load.DecodeFormat;
import com.bumptech.glide.load.resource.bitmap.BitmapTransformation;
import com.bumptech.glide.load.resource.bitmap.CenterCrop;
import com.bumptech.glide.load.resource.bitmap.FitCenter;
import com.bumptech.glide.request.target.SimpleTarget;
import com.bumptech.glide.request.transition.Transition;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.prefs.MainUIData;
import com.liskovsoft.smartyoutubetv2.common.utils.ClickbaitRemover;
import com.liskovsoft.smartyoutubetv2.common.utils.Utils;
import com.liskovsoft.smartyoutubetv2.tv.R;

import java.lang.ref.WeakReference;

/**
 * Shared pieces of the New look
 */
public class ModernUi {
    public static final int TEXT = Color.WHITE;
    public static final int TEXT_SOFT = 0xE0FFFFFF;
    public static final int TEXT_ON_FOCUS = 0xFF0C0D10;

    private static WeakReference<Video> sLastVideo = new WeakReference<>(null);

    public interface OnTone {
        void onTone(Tone tone);
    }

    public static boolean isEnabled(Context context) {
        return MainUIData.instance(context).isModernLook();
    }

    public static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    /**
     * Set in code because android:fontFamily="@font/..." needs Android 8. Missing letters come from the system font.
     */
    public static void setFont(TextView view, @FontRes int fontResId) {
        Typeface font = null;

        try {
            font = ResourcesCompat.getFont(view.getContext(), fontResId);
        } catch (RuntimeException e) { // broken firmware
            e.printStackTrace();
        }

        if (font != null) {
            view.setTypeface(font, Typeface.NORMAL);
        }
    }

    public static void setTitleFont(TextView view) {
        setFont(view, R.font.archivo_title);
        if (VERSION.SDK_INT >= 21) {
            view.setLetterSpacing(-.025f);
        }
    }

    public static TextView createText(Context context, @FontRes int fontResId, float sizeSp, int maxLines) {
        TextView view = new TextView(context);
        if (fontResId == R.font.archivo_title) {
            setTitleFont(view);
        } else {
            setFont(view, fontResId);
        }
        view.setTextSize(sizeSp);
        view.setTextColor(TEXT);
        view.setMaxLines(maxLines);
        view.setEllipsize(TextUtils.TruncateAt.END);
        view.setIncludeFontPadding(false);
        view.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        return view;
    }

    /**
     * Uses the first size that shows the whole text
     * @param sizesSp from large to small
     */
    public static void fitText(TextView view, int width, int height, float... sizesSp) {
        view.setMaxLines(Integer.MAX_VALUE);
        for (float size : sizesSp) {
            view.setTextSize(size);
            view.measure(View.MeasureSpec.makeMeasureSpec(Math.max(0, width), View.MeasureSpec.EXACTLY), 0);
            if (view.getMeasuredHeight() <= height) {
                return;
            }
        }
        view.setMaxLines(Math.max(1, height / view.getLineHeight()));
    }

    public static GradientDrawable createShape(Context context, int color, float radiusDp) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(context, radiusDp));
        return shape;
    }

    /**
     * List rows: a lighter fill and a white ring
     */
    public static Drawable createRowBackground(Context context, Tone tone, float radiusDp) {
        GradientDrawable focused = createShape(context, tone.focus, radiusDp);
        focused.setStroke(dp(context, 2.5f), Color.WHITE);
        StateListDrawable result = new StateListDrawable();
        result.addState(new int[] {android.R.attr.state_focused}, focused);
        result.addState(new int[0], createShape(context, Color.TRANSPARENT, radiusDp));
        return result;
    }

    /**
     * Buttons: solid white when focused
     */
    public static Drawable createButtonBackground(Context context, int color, float radiusDp) {
        StateListDrawable result = new StateListDrawable();
        result.addState(new int[] {android.R.attr.state_focused}, createShape(context, Color.WHITE, radiusDp));
        result.addState(new int[0], createShape(context, color, radiusDp));
        return result;
    }

    /**
     * The channel stays marked while its videos have the focus
     */
    public static Drawable createChannelBackground(Context context) {
        StateListDrawable result = new StateListDrawable();
        result.addState(new int[] {android.R.attr.state_activated}, createShape(context, 0x2EFFFFFF, 12));
        result.addState(new int[0], createShape(context, Color.TRANSPARENT, 12));
        return result;
    }

    public static void showNewVideos(TextView channel, boolean isNew) {
        GradientDrawable dot = isNew ? createShape(channel.getContext(), 0xFFF43B5E, 4) : null;
        if (isNew) {
            dot.setSize(dp(channel.getContext(), 8), dp(channel.getContext(), 8));
        }
        channel.setCompoundDrawablesRelativeWithIntrinsicBounds(null, null, dot, null);
        channel.setContentDescription(isNew ? channel.getContext().getString(R.string.channels_new_videos, channel.getText()) : null);
    }

    /**
     * Buttons that stay lit while they are on
     */
    public static Drawable createToggleBackground(Context context, Tone tone, float radiusDp) {
        GradientDrawable focusedOn = createShape(context, Color.WHITE, radiusDp);
        focusedOn.setStroke(dp(context, 4), tone.accent);
        StateListDrawable result = new StateListDrawable();
        result.addState(new int[] {android.R.attr.state_focused, android.R.attr.state_selected}, focusedOn);
        result.addState(new int[] {android.R.attr.state_focused}, createShape(context, Color.WHITE, radiusDp));
        result.addState(new int[] {android.R.attr.state_selected}, createShape(context, tone.accent, radiusDp));
        result.addState(new int[0], createShape(context, tone.focus, radiusDp));
        return result;
    }

    public static void styleButton(TextView button) {
        Context context = button.getContext();
        setFont(button, R.font.archivo_medium);
        button.setTextSize(16);
        button.setTextColor(createButtonText());
        button.setBackground(createButtonBackground(context, 0x33FFFFFF, 21));
        button.setGravity(Gravity.CENTER);
        button.setMinimumHeight(dp(context, 42));
        button.setPadding(dp(context, 24), 0, dp(context, 24), 0);
        button.setFocusable(true);
        zoom(button, 1.06f);
    }

    public static void styleButton(TextView button, @DrawableRes int iconResId) {
        styleButton(button);
        setButtonIcon(button, iconResId);
        button.setCompoundDrawablePadding(dp(button.getContext(), 8));
        button.setPaddingRelative(dp(button.getContext(), 18), 0, dp(button.getContext(), 24), 0);
    }

    public static void setButtonIcon(TextView button, @DrawableRes int iconResId) {
        button.setCompoundDrawablesRelative(createIcon(button.getContext(), iconResId, 20, createButtonText()), null, null, null);
    }

    /** Whatever is selected is larger than the rest. The parents need space for it, or clipChildren="false". */
    public static void zoom(View view, float scale) {
        StateListAnimator animator = new StateListAnimator();
        animator.addState(new int[] {android.R.attr.state_focused}, scaleTo(view, scale));
        animator.addState(new int[0], scaleTo(view, 1));
        view.setStateListAnimator(animator);
    }

    private static Animator scaleTo(View view, float scale) {
        Animator animator = ObjectAnimator.ofPropertyValuesHolder(view,
                PropertyValuesHolder.ofFloat(View.SCALE_X, scale), PropertyValuesHolder.ofFloat(View.SCALE_Y, scale)).setDuration(150);
        animator.setInterpolator(new DecelerateInterpolator());
        return animator;
    }

    public static ColorStateList createButtonText() {
        return createButtonText(TEXT);
    }

    public static ColorStateList createButtonText(int color) {
        return new ColorStateList(new int[][] {{android.R.attr.state_focused}, {}}, new int[] {TEXT_ON_FOCUS, color});
    }

    public static Drawable createIcon(Context context, @DrawableRes int resId, float sizeDp, ColorStateList color) {
        Drawable icon = DrawableCompat.wrap(ContextCompat.getDrawable(context, resId).mutate());
        DrawableCompat.setTintList(icon, color);
        icon.setBounds(0, 0, dp(context, sizeDp), dp(context, sizeDp));
        return icon;
    }

    /**
     * Rounded corners for pictures. Square before Android 5.
     */
    public static void clip(View view, float radiusDp) {
        if (VERSION.SDK_INT < 21) {
            return;
        }

        int radius = dp(view.getContext(), radiusDp);
        view.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), radius);
            }
        });
        view.setClipToOutline(true);
    }

    public static Drawable createProgress(Context context, int color, int trackColor, float radiusDp) {
        LayerDrawable result = new LayerDrawable(new Drawable[] {
                createShape(context, trackColor, radiusDp),
                new ClipDrawable(createShape(context, color, radiusDp), Gravity.START, ClipDrawable.HORIZONTAL)
        });
        result.setId(0, android.R.id.background);
        result.setId(1, android.R.id.progress);
        return result;
    }

    /**
     * Darker towards the bottom, behind the player's controls
     */
    public static Drawable createShade(Context context) {
        return new BitmapDrawable(context.getResources(), paintGradient(0, 0,
                new int[] {0x00040508, 0x8F040508, 0xBD040508, 0xE6040508}, new float[] {.26f, .5f, .66f, 1}));
    }

    public static Drawable createSheet(Context context, Tone tone) {
        return new BitmapDrawable(context.getResources(), paintGradient(0, 0, new int[] {tone.ground, tone.dark}, null));
    }

    /**
     * From the top to the bottom, x is a part of the width. Painted once into a small picture that gets stretched:
     * a real gradient is calculated again for every frame, which halves the frame rate of TV sticks.
     */
    static Bitmap paintGradient(float startX, float endX, int[] colors, @Nullable float[] stops) {
        Bitmap result = Bitmap.createBitmap(480, 270, Bitmap.Config.ARGB_8888);
        Paint paint = new Paint(Paint.DITHER_FLAG);
        paint.setShader(new LinearGradient(result.getWidth() * startX, 0, result.getWidth() * endX, result.getHeight(),
                colors, stops, Shader.TileMode.CLAMP));
        new Canvas(result).drawPaint(paint);
        result.setHasAlpha(Color.alpha(colors[0]) < 255); // without it nothing has to be blended
        return result;
    }

    private static final String BIDI_MARKS = "[\u200E\u200F\u202A-\u202E\u2066-\u2069]";

    public static String join(String... parts) {
        StringBuilder result = new StringBuilder();
        for (String part : parts) {
            if (part != null && !part.isEmpty()) {
                // Arabic and English in one line stay readable
                result.append(result.length() > 0 ? ", " : "").append(BidiFormatter.getInstance().unicodeWrap(part));
            }
        }
        return result.toString();
    }

    public static String getChannel(Video video) {
        String author = video.getAuthor();
        return author != null ? author.trim() : "";
    }

    /**
     * Views and date without the channel
     */
    public static String getDetails(Video video) {
        return getDetails(video, video.getSecondTitle());
    }

    public static String getDetails(Video video, CharSequence second) {
        if (second == null) {
            return "";
        }

        List<String> result = new ArrayList<>();
        String channel = getChannel(video).replaceAll(BIDI_MARKS, "");
        for (String part : second.toString().replaceAll(BIDI_MARKS, "").split("•|[\\s\u00A0]{2,}")) {
            part = part.replace('\u00A0', ' ').trim().replaceFirst("^Published on ", "");
            if (part.matches("[\\d.,]+([KMBkm]|bn)") && Locale.getDefault().getLanguage().equals("en")) {
                part += " views"; // some of the lists of YouTube leave it out
            }
            if (!part.isEmpty() && !part.equals(channel) && !part.startsWith("@")) {
                result.add(shorten(part));
            }
        }

        return join(result.toArray(new String[0]));
    }

    /**
     * YouTube uses both "1 year ago" and "1y ago", "12,289,905 views" and "12M views"
     */
    static String shorten(String details) {
        String result = details.replaceAll("(\\d+) (mo|[ywdhm])(ear|nth|eek|ay|our|inute)s? ago", "$1$2 ago");

        if (result.matches("\\d{1,3}(,\\d{3})+ views")) {
            String[] parts = result.substring(0, result.length() - 6).split(",");
            String decimal = parts[0].length() == 1 && parts[1].charAt(0) != '0' ? "." + parts[1].charAt(0) : "";
            result = parts[0] + decimal + " KMB".charAt(Math.min(parts.length - 1, 3)) + " views";
        }

        return result.matches("([A-Z][a-z]{2} )?[A-Z][a-z]{2} \\d{1,2},? \\d{4}") ? getAge(result) : result;
    }

    /** Fri Dec 25 2026 (feeds of the channels), Dec 25, 2026 (Shorts) */
    private static String getAge(String date) {
        try {
            String day = date.replace(",", "").replaceFirst("^[A-Z][a-z]{2} (?=[A-Z])", "");
            long days = (System.currentTimeMillis() - new SimpleDateFormat("MMM d yyyy", Locale.ENGLISH).parse(day).getTime()) / 86_400_000L;
            return days < 0 ? date : days == 0 ? "today" : days < 7 ? days + "d ago" : days < 30 ? days / 7 + "w ago" :
                    days < 365 ? days / 30 + "mo ago" : days / 365 + "y ago";
        } catch (ParseException e) {
            return date;
        }
    }

    /**
     * Narrow cards: smaller text instead of a break inside a word
     */
    public static void fitWords(TextView view, int textSp, int width) {
        if (view == null) {
            return;
        }

        view.setTextSize(textSp);
        float longest = 0;
        for (String word : view.getText().toString().split("[\\s\\-]+")) {
            longest = Math.max(longest, view.getPaint().measureText(word) * 1.08f); // bold when selected
        }

        float fitting = textSp * (width - view.getPaddingLeft() - view.getPaddingRight()) / longest;
        if (fitting < textSp && fitting >= 11) {
            view.setTextSize(fitting);
        }
    }

    /**
     * Big picture. The thumbnail of the card is shown until it's loaded.
     */
    public static void loadPicture(ImageView view, Video video) {
        loadPicture(view, video, hasBlur(view.getContext(), MainUIData.UI_TWEAK_NO_THUMB_BLUR));
    }

    static void loadPicture(ImageView view, Video video, boolean hasBlur) {
        if (!isUsable(view.getContext())) {
            return;
        }

        String small = getThumbnail(view.getContext(), video);
        boolean isOriginal = video.videoId != null && !video.isShorts && video.altCardImageUrl == null
                && MainUIData.instance(view.getContext()).getThumbQuality() == ClickbaitRemover.THUMB_QUALITY_DEFAULT;
        boolean isUpright = view.getHeight() > view.getWidth();
        boolean isWhole = video.isShorts && !isUpright && !hasBlur;
        BitmapTransformation frame = hasBlur ? new WholePicture() : isWhole ? new FitCenter() : new CenterCrop();
        RequestBuilder<Bitmap> card = Glide.with(view).asBitmap().load(small).transform(frame);
        view.setScaleType(isWhole ? ImageView.ScaleType.FIT_CENTER : ImageView.ScaleType.CENTER_CROP); // the whole portrait

        Glide.with(view)
                .asBitmap()
                .load(isOriginal ? "https://i.ytimg.com/vi/" + video.videoId + "/hq720.jpg" : small)
                .format(DecodeFormat.PREFER_RGB_565)
                .override(isUpright ? 720 : 1280, isUpright ? 1280 : 720)
                .transform(frame)
                .thumbnail(card)
                .error(Glide.with(view).asBitmap().load(video.getCardImageUrl()).transform(frame))
                .into(view);
    }

    static boolean hasBlur(Context context, long offTweak) {
        return !MainUIData.instance(context).isUiTweakEnabled(offTweak);
    }

    public static BitmapTransformation createThumbnailFrame(Context context) {
        return hasBlur(context, MainUIData.UI_TWEAK_NO_THUMB_BLUR) ? new WholePicture() : new CenterCrop();
    }

    /** The colours around the picture of {@link #loadPicture} */
    static void loadBlur(ImageView view, @Nullable Video video) {
        if (!isUsable(view.getContext())) {
            return;
        }

        if (video == null) {
            Glide.with(view).clear(view);
        } else {
            Glide.with(view).asBitmap().load(getThumbnail(view.getContext(), video)).override(320, 180).transform(new WholePicture(true)).into(view);
        }
    }

    public static String getThumbnail(Context context, Video video) {
        return ClickbaitRemover.updateThumbnail(video, MainUIData.instance(context).getThumbQuality());
    }

    /**
     * The video that gave its colours to the app
     */
    public static Video getLastVideo() {
        return sLastVideo.get();
    }

    public static VerticalGridView createList(Context context, float start, float top, float end) {
        VerticalGridView list = new VerticalGridView(context) { // fades out at the top instead of cutting a line in half
            @Override
            protected float getTopFadingEdgeStrength() {
                View first = getChildCount() > 0 ? getChildAt(0) : null;
                return first != null && (getChildAdapterPosition(first) > 0 || first.getTop() < 0) ? 1 : 0;
            }

            @Override
            protected float getBottomFadingEdgeStrength() {
                return 0;
            }

            @Override
            protected boolean isPaddingOffsetRequired() {
                return true;
            }

            @Override
            protected int getTopPaddingOffset() {
                return -getPaddingTop();
            }
        };
        list.setWillNotDraw(false); // otherwise the edge isn't drawn
        list.setVerticalFadingEdgeEnabled(true);
        list.setFadingEdgeLength(dp(context, 28));
        list.setPaddingRelative(dp(context, start), dp(context, top), dp(context, end), dp(context, 27));
        list.setClipToPadding(false);
        list.setItemAnimator(null);
        list.setWindowAlignmentOffsetPercent(40);
        list.setWindowAlignment(VerticalGridView.WINDOW_ALIGN_BOTH_EDGE);
        return list;
    }

    /**
     * On/off switch
     */
    public static Drawable createToggle(Context context, Tone tone, boolean isOn) {
        LayerDrawable result = new LayerDrawable(new Drawable[] {
                createShape(context, isOn ? tone.accent : 0x40FFFFFF, 9), createShape(context, isOn ? TEXT_ON_FOCUS : Color.WHITE, 6)
        });
        int gap = dp(context, 3);
        int free = dp(context, 14);
        result.setLayerInset(1, isOn ? gap + free : gap, gap, isOn ? gap : gap + free, gap);
        result.setBounds(0, 0, dp(context, 32), dp(context, 18));
        return result;
    }

    /**
     * Comments and chat inside a panel that has its own background
     */
    public static void styleMessages(View view) {
        if (!isEnabled(view.getContext())) {
            return;
        }

        view.setBackgroundColor(Color.TRANSPARENT);
        View titleBox = view.findViewById(R.id.decor_title_container);
        titleBox.setBackgroundColor(Color.TRANSPARENT);
        if (VERSION.SDK_INT >= 21) {
            view.setElevation(0);
            titleBox.setElevation(0);
        }
        setTitleFont(view.findViewById(R.id.decor_title));
        RecyclerView list = view.findViewById(R.id.messagesList);
        ((ViewGroup.MarginLayoutParams) list.getLayoutParams()).setMarginEnd(dp(view.getContext(), 20)); // TVs may cut off the edge
        list.addOnChildAttachStateChangeListener(new RecyclerView.OnChildAttachStateChangeListener() {
            @Override
            public void onChildViewAttachedToWindow(@NonNull View child) {
                TextView text = child.findViewById(R.id.messageText);
                if (text != null) {
                    setFont(text, R.font.archivo_regular);
                    text.setLineSpacing(0, 1.1f);
                }
            }

            @Override
            public void onChildViewDetachedFromWindow(@NonNull View child) {
                // NOP
            }
        });
    }

    public static boolean isUsable(Context context) {
        return !(context instanceof Activity) || Utils.checkActivity((Activity) context);
    }

    /**
     * Take the colours from the thumbnail and remember them for the screens opened next
     */
    public static void loadTone(Context context, Video video, OnTone callback) {
        if (video == null || !isUsable(context) || video.getCardImageUrl() == null) {
            return;
        }

        Glide.with(context)
                .asBitmap()
                .load(getThumbnail(context, video))
                .format(DecodeFormat.PREFER_RGB_565)
                .transform(new WholePicture()) // without bars
                .into(new SimpleTarget<Bitmap>(Tone.COLS * 4, Tone.ROWS * 4) {
                    @Override
                    public void onResourceReady(@NonNull Bitmap bitmap, @Nullable Transition<? super Bitmap> transition) {
                        Tone.setCurrent(Tone.from(bitmap));
                        sLastVideo = new WeakReference<>(video);
                        callback.onTone(Tone.current());
                    }
                });
    }
}
