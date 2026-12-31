package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Rect;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.Space;
import android.widget.TextView;

import com.liskovsoft.sharedutils.helpers.KeyHelpers;
import com.liskovsoft.smartyoutubetv2.tv.R;

import java.util.ArrayList;
import java.util.List;

/**
 * The New player's row of buttons. Scrolls if the texts are too long to fit.
 */
public class PlayerButtons extends HorizontalScrollView {
    private static final int FILL = 0xFF33363D;
    private static final int HEIGHT = 42;
    private final LinearLayout mRow;
    private PlayerControls mControls;
    private int mFocusedId = R.id.lb_control_play_pause;
    private boolean mIsArranging;
    /** Follows Left and Right until it's put down */
    private TextView mMoving;

    public PlayerButtons(Context context, AttributeSet attrs) {
        super(context, attrs);

        setFillViewport(true);
        setHorizontalScrollBarEnabled(false);
        setFocusable(false);
        mRow = new LinearLayout(context);
        mRow.setGravity(Gravity.CENTER_VERTICAL);
        mRow.setPadding(dp(5), dp(4), dp(5), dp(4)); // the selected button is larger
        mRow.setClipToPadding(false);
        addView(mRow, new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
    }

    public void setControls(PlayerControls controls) {
        if (mControls != controls) {
            mControls = controls;
            mRow.removeAllViews();

            for (int id : ButtonOrder.getRow(getContext())) {
                if (controls.isInRow(id)) {
                    addButton(id, isRound(id));
                }
                if (id == R.id.lb_control_skip_next) {
                    mRow.addView(new Space(getContext()), new LinearLayout.LayoutParams(0, 1, 1));
                }
            }
            addButton(R.id.controls_all, false);
        }

        update();
    }

    static boolean isRound(int id) {
        return id == R.id.lb_control_skip_previous || id == R.id.lb_control_play_pause || id == R.id.lb_control_skip_next;
    }

    private void addButton(int id, boolean isRound) {
        TextView view = ModernUi.createText(getContext(), R.font.archivo_medium, 16, 1);
        view.setId(id);
        view.setTag(isRound);
        view.setGravity(Gravity.CENTER);
        view.setFocusable(true);
        view.setPadding(dp(isRound ? 11 : 14), 0, dp(isRound ? 11 : 14), 0);
        view.setBackground(ModernUi.createButtonBackground(getContext(), FILL, HEIGHT / 2f));
        ModernUi.zoom(view, 1.08f);
        view.setOnFocusChangeListener((v, hasFocus) -> mFocusedId = hasFocus ? id : mFocusedId);
        if (id == R.id.controls_all) {
            view.setOnClickListener(v -> mControls.openAllControls());
        } else {
            view.setOnClickListener(v -> mControls.click(id));
            view.setOnLongClickListener(v -> mControls.longClick(id));
        }

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(HEIGHT));
        params.setMarginStart(mRow.getChildCount() > 0 ? dp(7) : 0);
        mRow.addView(view, params);
    }

    public void update() {
        update(false);
        mRow.measure(MeasureSpec.UNSPECIFIED, MeasureSpec.UNSPECIFIED);
        if (getWidth() > 0 && mRow.getMeasuredWidth() > getWidth()) {
            update(true);
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (w != oldw && mControls != null) {
            post(this::update);
        }
    }

    /**
     * @param isShort only icons, except for values and All controls
     */
    private void update(boolean isShort) {
        for (int i = 0; i < mRow.getChildCount(); i++) {
            if (!(mRow.getChildAt(i) instanceof TextView)) {
                continue;
            }

            TextView view = (TextView) mRow.getChildAt(i);
            int id = view.getId();
            boolean isAll = id == R.id.controls_all;
            CharSequence label = isAll ? getContext().getString(R.string.controls_all) : mControls.getLabel(id);
            String value = isAll ? null : mControls.getValue(id);
            ColorStateList color = ModernUi.createButtonText(!isAll && mControls.isOn(id) ? Tone.current().accent : ModernUi.TEXT);

            boolean isIcon = (boolean) view.getTag() || isShort && !isAll && value == null;
            view.setText(isIcon ? "" : value != null ? value : label);
            view.setCompoundDrawablePadding(isIcon ? 0 : dp(7));
            view.setContentDescription(value != null ? label + ", " + value : label);
            view.setTextColor(color);
            view.setAlpha(!isAll && mControls.isDisabled(id) ? .45f : 1);
            view.setCompoundDrawablesRelative(
                    ModernUi.createIcon(getContext(), view == mMoving ? R.drawable.modern_ic_move : isAll ? R.drawable.modern_ic_more : mControls.getIcon(id), 20, color), null, null, null);
        }
    }

    @Override
    protected boolean onRequestFocusInDescendants(int direction, Rect previouslyFocusedRect) {
        View target = mRow.findViewById(mFocusedId);
        return target != null && target.requestFocus() || super.onRequestFocusInDescendants(direction, previouslyFocusedRect);
    }

    // Arranging

    public void startArranging() {
        int first = getFirstMovable();
        if (first < mRow.getChildCount() - 1) {
            mIsArranging = true;
            mRow.getChildAt(first).requestFocus();
            setHint(R.string.arrange_buttons_hint, R.drawable.modern_ic_move);
        }
    }

    public boolean isArranging() {
        return mIsArranging;
    }

    public void stopArranging() {
        if (mIsArranging) {
            mIsArranging = false;
            mMoving = null;
            update();
            setHint(R.string.browse_while_playing, R.drawable.modern_ic_down);
        }
    }

    /**
     * @return true if the key belongs to the arranging
     */
    public boolean onArrangeKey(KeyEvent event) {
        int keyCode = event.getKeyCode();
        View focused = mRow.findFocus();
        boolean isConfirm = KeyHelpers.isConfirmKey(keyCode);
        if (!mIsArranging || focused == null || !isConfirm && !KeyHelpers.isNavigationKey(keyCode) && !KeyHelpers.isBackKey(keyCode)) {
            return false; // e.g. the volume
        }

        boolean isDown = event.getAction() == KeyEvent.ACTION_DOWN;
        if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT || keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
            if (isDown) {
                step(focused, keyCode == KeyEvent.KEYCODE_DPAD_RIGHT);
            }
        } else if (isConfirm) {
            if (isDown && event.getRepeatCount() == 0) {
                mMoving = mMoving == null ? (TextView) focused : null;
                update();
            }
        } else if (!isDown) { // the whole key belongs to the arranging
            stopArranging();
        }
        return true;
    }

    private void step(View focused, boolean toRight) {
        int first = getFirstMovable();
        int last = mRow.getChildCount() - 2; // All controls stays at the end
        if (mMoving == null) {
            int next = mRow.indexOfChild(focused) + (toRight != (getLayoutDirection() == LAYOUT_DIRECTION_RTL) ? 1 : -1);
            if (next >= first && next <= last) {
                mRow.getChildAt(next).requestFocus();
            }
        } else if (ButtonOrder.move(mRow, mMoving, toRight, first, last) != null) {
            List<Integer> ids = new ArrayList<>();
            for (int i = first; i <= last; i++) {
                ids.add(mRow.getChildAt(i).getId());
            }
            ButtonOrder.save(getContext(), ids);
        }
    }

    /** After the free space */
    private int getFirstMovable() {
        int index = 0;
        while (!(mRow.getChildAt(index) instanceof Space)) {
            index++;
        }
        return index + 1;
    }

    private void setHint(int textResId, int iconResId) {
        TextView hint = getRootView().findViewById(R.id.player_hint);
        if (hint != null) {
            hint.setText(textResId);
            hint.setCompoundDrawablesRelative(ModernUi.createIcon(getContext(), iconResId, 18, ModernUi.createButtonText()), null, null, null);
        }
    }

    public void focusButton(int id) {
        mFocusedId = id;
        requestFocus();
    }

    /**
     * Start with Pause the next time
     */
    public void resetFocus() {
        mFocusedId = R.id.lb_control_play_pause;
        stopArranging();
    }

    private int dp(float value) {
        return ModernUi.dp(getContext(), value);
    }
}
