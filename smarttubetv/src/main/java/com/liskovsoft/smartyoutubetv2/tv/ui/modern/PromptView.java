package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import android.annotation.SuppressLint;
import android.content.Context;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.liskovsoft.sharedutils.helpers.KeyHelpers;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.manager.PlayerEngine;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.PlayerPrompt;
import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * Skip, Undo and Up next: over the video while the controls are hidden.<br/>
 * Never takes the focus, so that the arrows still seek. The only button always looks focused.
 */
@SuppressLint("ViewConstructor")
public class PromptView extends FrameLayout {
    private static final int TICK_MS = 250;
    /** A key pressed this early was meant for the player */
    private static final int SURPRISE_MS = 400;
    private final PlayerEngine mPlayer;
    private final Condition mCanShow;
    private final Runnable mUpdate = this::update;
    @Nullable
    private PlayerPrompt mPrompt;
    /** Up next, while Undo or Skip is shown */
    @Nullable
    private PlayerPrompt mWaitingCard;
    private TextView mCountdown;
    private Tone mTone = Tone.current();
    private long mShownMs;
    private int mHeldKey;

    public interface Condition {
        boolean isMet();
    }

    public PromptView(Context context, PlayerEngine player, Condition canShow) {
        super(context);
        mPlayer = player;
        mCanShow = canShow;
        setVisibility(GONE);
    }

    public void setTone(Tone tone) {
        mTone = tone;
    }

    /** @param prompt null removes everything */
    public void show(@Nullable PlayerPrompt prompt) {
        if (prompt == null) {
            mWaitingCard = null;
        } else if (prompt.video != null && mPrompt != null && mPrompt.video == null) {
            mWaitingCard = prompt;
            return;
        } else if (prompt.video == null && mPrompt != null && mPrompt.video != null) {
            mWaitingCard = mPrompt;
        }

        replace(prompt);
    }

    private void showNext() {
        PlayerPrompt next = mWaitingCard;
        mWaitingCard = null;
        replace(next);
    }

    private void replace(@Nullable PlayerPrompt prompt) {
        mPrompt = prompt;
        mCountdown = null;
        setVisibility(GONE);
        removeAllViews();

        if (prompt != null) {
            LayoutParams params = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.END);
            params.setMarginEnd(dp(48));
            params.bottomMargin = dp(104); // above the subtitles
            addView(prompt.video != null ? createCard(prompt) : createChip(prompt), params);
        }

        update();
    }

    public void update() {
        removeCallbacks(mUpdate);

        if (mPrompt == null) {
            return;
        }

        long positionMs = mPlayer.getPositionMs();

        if (!mPrompt.isAt(positionMs)) {
            showNext();
            return;
        }

        boolean isShown = mCanShow.isMet() && mPlayer.getPlayWhenReady();

        boolean isNew = isShown && getVisibility() != VISIBLE;

        if (isNew) {
            mShownMs = SystemClock.uptimeMillis();
            setAlpha(0);
            animate().alpha(1).setDuration(200);
        }

        if (mCountdown != null) {
            mCountdown.setText(getContext().getString(R.string.up_next_in, getSeconds(mPrompt.endMs - positionMs, mPlayer.getSpeed())));
        }

        setVisibility(isShown ? VISIBLE : GONE);

        if (isNew) { // once, a live region would read every second of the countdown
            announceForAccessibility((mPrompt.video != null ? mCountdown.getText() + ". " + mPrompt.video.getTitle() : mPrompt.message) + ". " + mPrompt.action);
        }

        postDelayed(mUpdate, TICK_MS);
    }

    static int getSeconds(long remainingMs, float speed) {
        return Math.max(1, (int) Math.ceil(remainingMs / 1_000f / (speed > 0 ? speed : 1)));
    }

    /**
     * @return true if the key was an answer
     */
    public boolean onKey(KeyEvent event) {
        int keyCode = event.getKeyCode();

        if (event.getAction() != KeyEvent.ACTION_DOWN || event.getRepeatCount() > 0) { // the rest of the answer
            boolean isHeld = keyCode == mHeldKey;
            if (event.getAction() == KeyEvent.ACTION_UP && isHeld) {
                mHeldKey = 0;
            }
            return isHeld;
        }

        mHeldKey = 0;
        boolean isConfirmed = KeyHelpers.isConfirmKey(keyCode);

        if (getVisibility() != VISIBLE || !isConfirmed && !KeyHelpers.isBackKey(keyCode) || event.getEventTime() - mShownMs < SURPRISE_MS) {
            return false;
        }

        mHeldKey = keyCode;
        answer(isConfirmed);
        return true;
    }

    private void answer(boolean isConfirmed) {
        PlayerPrompt prompt = mPrompt;
        showNext();

        if (isConfirmed) {
            prompt.onConfirm.run();
        } else if (prompt.onDismiss != null) {
            prompt.onDismiss.run();
        }
    }

    private View createChip(PlayerPrompt prompt) {
        LinearLayout chip = new LinearLayout(getContext());
        chip.setGravity(Gravity.CENTER_VERTICAL);
        chip.setBackground(ModernUi.createShape(getContext(), 0xDB050609, 26));
        chip.setPadding(dp(5), dp(5), dp(5), dp(5));
        TextView message = ModernUi.createText(getContext(), R.font.archivo_medium, 16, 1);
        message.setText(prompt.message);
        message.setMaxWidth(dp(360));
        message.setPadding(dp(16), 0, dp(14), 0);
        chip.addView(message);
        chip.addView(createButton(prompt));
        return chip;
    }

    private View createCard(PlayerPrompt prompt) {
        LinearLayout card = new LinearLayout(getContext());
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setBackground(ModernUi.createShape(getContext(), mTone.dark, 18));
        card.setPadding(dp(14), dp(14), dp(18), dp(14));

        ImageView picture = new ImageView(getContext());
        picture.setScaleType(ImageView.ScaleType.CENTER_CROP);
        ModernUi.clip(picture, 10);
        card.addView(picture, dp(192), dp(108));
        ModernUi.loadPicture(picture, prompt.video);

        LinearLayout texts = new LinearLayout(getContext());
        texts.setOrientation(LinearLayout.VERTICAL);
        mCountdown = ModernUi.createText(getContext(), R.font.archivo_medium, 16, 1);
        mCountdown.setTextColor(mTone.accent);
        texts.addView(mCountdown);
        TextView title = ModernUi.createText(getContext(), R.font.archivo_bold, 18, 2);
        title.setText(prompt.video.getTitle());
        title.setPadding(0, dp(5), 0, dp(10));
        texts.addView(title);

        LinearLayout buttons = new LinearLayout(getContext());
        buttons.setGravity(Gravity.CENTER_VERTICAL);
        buttons.addView(createButton(prompt));
        TextView cancel = ModernUi.createText(getContext(), R.font.archivo_medium, 16, 1);
        cancel.setText(R.string.back_to_cancel);
        cancel.setPadding(dp(14), dp(8), 0, dp(8));
        cancel.setOnClickListener(v -> answer(false));
        cancel.setFocusable(false);
        buttons.addView(cancel);
        texts.addView(buttons);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(250), ViewGroup.LayoutParams.WRAP_CONTENT);
        params.setMarginStart(dp(16));
        card.addView(texts, params);
        return card;
    }

    private View createButton(PlayerPrompt prompt) {
        TextView button = ModernUi.createText(getContext(), R.font.archivo_bold, 16, 1);
        button.setText(prompt.action);
        button.setTextColor(ModernUi.TEXT_ON_FOCUS);
        button.setGravity(Gravity.CENTER);
        button.setBackground(ModernUi.createShape(getContext(), 0xFFFFFFFF, 21));
        button.setMinHeight(dp(40));
        button.setPadding(dp(20), 0, dp(20), 0);
        button.setOnClickListener(v -> answer(true));
        button.setFocusable(false);
        return button;
    }

    private int dp(float value) {
        return ModernUi.dp(getContext(), value);
    }
}
