package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import android.app.Fragment;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.AccessibilityDelegateCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat;
import androidx.leanback.widget.VerticalGridView;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.liskovsoft.sharedutils.helpers.MessageHelpers;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionCategory;
import com.liskovsoft.smartyoutubetv2.common.app.models.playback.ui.OptionItem;
import com.liskovsoft.smartyoutubetv2.tv.R;

import java.util.ArrayList;
import java.util.List;

/**
 * One list of options: the categories of a dialog or the choices of a single category
 */
@SuppressWarnings("deprecation")
public class OptionsPage extends Fragment {
    private static final String REFRESH = "refresh";
    /** Null: a list of categories */
    private OptionCategory mCategory;
    private List<OptionCategory> mCategories = new ArrayList<>();
    private CharSequence mTitle;
    private Video mVideo;
    private VerticalGridView mList;
    private int mPosition = -1;

    static OptionsPage create(List<OptionCategory> categories, CharSequence title, Video video) {
        OptionsPage page = new OptionsPage();
        page.mTitle = title;
        page.mVideo = video;

        if (categories != null) {
            for (OptionCategory category : categories) {
                if (category.options != null && !category.options.isEmpty()) {
                    page.mCategories.add(category);
                }
            }
        }

        return page;
    }

    static OptionsPage create(OptionCategory category) {
        OptionsPage page = new OptionsPage();
        page.mCategory = category;
        page.mTitle = category.title;
        return page;
    }

    boolean isEmpty() {
        return mCategory == null && mCategories.isEmpty();
    }

    private OptionsFragment getOptions() {
        return (OptionsFragment) getParentFragment();
    }

    private boolean isText() {
        return mCategory != null && mCategory.type == OptionCategory.TYPE_LONG_TEXT;
    }

    @Nullable
    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        Context context = container.getContext();
        OptionsFragment options = getOptions();
        options.setFrame(isText() ? OptionsFragment.FRAME_PANEL : options.getDefaultFrame());
        boolean isFloating = options.isFloating();

        LinearLayout page = new LinearLayout(context);
        page.setOrientation(LinearLayout.VERTICAL);

        if (mVideo != null) {
            page.addView(createVideoHeader(context));
        } else if (!TextUtils.isEmpty(mTitle)) {
            TextView title = ModernUi.createText(context, R.font.archivo_title, 26, 6);
            title.setText(mTitle);
            title.setPaddingRelative(dp(options.getStart() + 12), dp(27), dp(24), dp(12));
            page.addView(title);
        }

        if (isText()) {
            page.addView(createText(context), ViewGroup.LayoutParams.MATCH_PARENT, 0);
            ((LinearLayout.LayoutParams) page.getChildAt(page.getChildCount() - 1).getLayoutParams()).weight = 1;
            return page;
        }

        mList = ModernUi.createList(context, options.getStart(), page.getChildCount() > 0 ? 5 : 18, 18);
        if (isFloating) {
            mList.setPaddingRelative(mList.getPaddingStart(), mList.getPaddingTop(), mList.getPaddingEnd(), dp(18));
        }
        Adapter adapter = new Adapter();
        mList.setAdapter(adapter);
        View header = page.getChildAt(0); // null without a title
        page.addView(mList, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, isFloating ? getListHeight(adapter, header) : 0, isFloating ? 0 : 1));
        mList.setSelectedPosition(mPosition != -1 ? mPosition : getSelectedPosition());
        return page;
    }

    @Override
    public void onStart() {
        super.onStart();
        requestFocus();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (mList != null) {
            mPosition = mList.getSelectedPosition();
            mList = null;
        }
    }

    void requestFocus() {
        if (getView() != null && getOptions().canPageFocus()) {
            getView().requestFocus();
        }
    }

    /**
     * Floating options are only as high as needed
     */
    private int getListHeight(Adapter adapter, View header) {
        int result = mList.getPaddingTop() + mList.getPaddingBottom();
        int max = getResources().getDisplayMetrics().heightPixels - dp(24 * 2);
        if (header != null) {
            header.measure(View.MeasureSpec.makeMeasureSpec(dp(OptionsFragment.FLOAT_WIDTH), View.MeasureSpec.EXACTLY), View.MeasureSpec.UNSPECIFIED);
            max -= header.getMeasuredHeight();
        }
        int width = dp(OptionsFragment.FLOAT_WIDTH) - mList.getPaddingLeft() - mList.getPaddingRight();

        for (int i = 0; i < adapter.getItemCount() && result < max; i++) {
            Holder holder = adapter.onCreateViewHolder(mList, 0);
            adapter.onBindViewHolder(holder, i);
            holder.itemView.setLayoutDirection(getResources().getConfiguration().getLayoutDirection()); // or the switches aren't measured
            holder.itemView.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY), View.MeasureSpec.UNSPECIFIED);
            result += holder.itemView.getMeasuredHeight();
        }

        return Math.min(result, max);
    }

    private View createVideoHeader(Context context) {
        LinearLayout header = new LinearLayout(context);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPaddingRelative(dp(getOptions().getStart() + 12), dp(25), dp(18), dp(8));
        ImageView image = new ImageView(context);
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        ModernUi.clip(image, 7);
        Glide.with(context).load(ModernUi.getThumbnail(context, mVideo)).transform(ModernUi.createThumbnailFrame(context)).into(image);
        header.addView(image, dp(120), dp(67.5f));

        LinearLayout texts = new LinearLayout(context);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView title = ModernUi.createText(context, R.font.archivo_medium, 16, 2);
        title.setText(mTitle);
        texts.addView(title);
        TextView channel = ModernUi.createText(context, R.font.archivo_regular, 16, 1);
        channel.setTextColor(ModernUi.TEXT_SOFT);
        channel.setText(ModernUi.getChannel(mVideo));
        channel.setPadding(0, dp(4), 0, 0);
        channel.setVisibility(channel.length() > 0 && !TextUtils.equals(channel.getText(), mTitle) ? View.VISIBLE : View.GONE);
        texts.addView(channel);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        params.setMarginStart(dp(12));
        header.addView(texts, params);
        return header;
    }

    private View createText(Context context) {
        TextView text = ModernUi.createText(context, R.font.archivo_regular, 16, Integer.MAX_VALUE);
        text.setEllipsize(null);
        text.setLineSpacing(0, 1.2f);
        text.setText(mCategory.options.get(0).getTitle());
        text.setPaddingRelative(dp(getOptions().getStart() + 12), dp(5), dp(28), dp(27));
        ScrollView scroll = new ScrollView(context); // scrolls with Up and Down
        scroll.setFocusable(true);
        scroll.setVerticalFadingEdgeEnabled(true);
        scroll.addView(text);
        return scroll;
    }

    private int getSelectedPosition() {
        if (mCategory != null && mCategory.type == OptionCategory.TYPE_RADIO_LIST) {
            return Math.max(0, mCategory.options.indexOf(getOptions().getSelected(mCategory)));
        }

        return 0;
    }

    private void onClick(int position) {
        getOptions().onOptionClicked();

        if (mCategory == null) {
            OptionCategory category = mCategories.get(position);
            OptionItem item = category.options.get(0);

            if (category.type == OptionCategory.TYPE_SINGLE_SWITCH) {
                item.onSelect(!item.isSelected());
            } else if (category.type == OptionCategory.TYPE_SINGLE_BUTTON) {
                item.onSelect(true);
            } else {
                getOptions().openCategory(category);
            }
        } else if (mCategory.type == OptionCategory.TYPE_RADIO_LIST) {
            getOptions().select(mCategory, mCategory.options.get(position));
        } else {
            toggle(mCategory.options.get(position));
        }

        if (mList != null && mList.getAdapter() != null) { // values may depend on each other
            mList.getAdapter().notifyItemRangeChanged(0, mList.getAdapter().getItemCount(), REFRESH);
        }
    }

    private void toggle(OptionItem item) {
        boolean isSelected = !item.isSelected();

        if (isSelected && item.getRequired() != null) {
            for (OptionItem required : item.getRequired()) {
                if (!required.isSelected()) {
                    MessageHelpers.showMessage(getActivity(), getString(R.string.require_checked, required.getTitle()));
                }
            }
        }

        if (isSelected && item.getRadio() != null) {
            for (OptionItem radio : item.getRadio()) {
                radio.onSelect(false);
            }
        }

        item.onSelect(isSelected);
    }

    private int dp(float value) {
        return ModernUi.dp(getOptions().getActivity(), value);
    }

    private static class Holder extends RecyclerView.ViewHolder {
        TextView title;
        TextView description;
        TextView value;
        /** Null: can't be checked */
        Boolean isChecked;

        Holder(View view) {
            super(view);
        }
    }

    private class Adapter extends RecyclerView.Adapter<Holder> {
        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            Context context = parent.getContext();
            LinearLayout row = new LinearLayout(context);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setMinimumHeight(dp(36));
            row.setPadding(dp(12), dp(7), dp(12), dp(7));
            row.setFocusable(true);
            row.setBackground(ModernUi.createRowBackground(context, Tone.current(), 10));
            ModernUi.zoom(row, 1.03f);
            row.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            Holder holder = new Holder(row);
            LinearLayout texts = new LinearLayout(context);
            texts.setOrientation(LinearLayout.VERTICAL);
            holder.title = ModernUi.createText(context, R.font.archivo_medium, 16, 3);
            texts.addView(holder.title);
            holder.description = ModernUi.createText(context, R.font.archivo_regular, 16, 4);
            holder.description.setTextColor(ModernUi.TEXT_SOFT);
            holder.description.setPadding(0, dp(3), 0, 0);
            texts.addView(holder.description);
            row.addView(texts, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

            holder.value = ModernUi.createText(context, R.font.archivo_regular, 16, 1);
            holder.value.setTextColor(ModernUi.TEXT_SOFT);
            holder.value.setMaxWidth(dp(150));
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            params.setMarginStart(dp(12));
            row.addView(holder.value, params);

            ViewCompat.setAccessibilityDelegate(row, new AccessibilityDelegateCompat() {
                @Override
                public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfoCompat info) {
                    super.onInitializeAccessibilityNodeInfo(host, info);
                    info.setCheckable(holder.isChecked != null);
                    info.setChecked(holder.isChecked != null && holder.isChecked);
                }
            });
            return holder;
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            OptionCategory category = mCategory != null ? mCategory : mCategories.get(position);
            boolean isItem = mCategory != null || category.type == OptionCategory.TYPE_SINGLE_SWITCH || category.type == OptionCategory.TYPE_SINGLE_BUTTON;
            OptionItem item = isItem ? category.options.get(mCategory != null ? position : 0) : null;
            CharSequence description = item != null ? item.getDescription() : null;
            Drawable icon = null;
            holder.isChecked = null;

            holder.title.setText(item != null ? item.getTitle() : category.title);
            if (mVideo != null) {
                int menuIcon = OptionHelp.getIcon(getActivity(), holder.title.getText());
                holder.title.setCompoundDrawablePadding(dp(12));
                holder.title.setCompoundDrawablesRelative(ModernUi.createIcon(getActivity(), menuIcon, 20, ModernUi.createButtonText()), null, null, null);
            }
            if (mCategory == null) {
                holder.itemView.setOnFocusChangeListener((v, hasFocus) -> {
                    if (hasFocus) {
                        getOptions().showHelp(holder.title.getText());
                    }
                });
            }
            holder.description.setText(description);
            holder.description.setVisibility(TextUtils.isEmpty(description) ? View.GONE : View.VISIBLE);
            holder.value.setText(item == null ? getValue(category) : "");

            if (category.type == OptionCategory.TYPE_SINGLE_SWITCH || mCategory != null && category.type == OptionCategory.TYPE_CHECKBOX_LIST) {
                holder.isChecked = item.isSelected();
                icon = ModernUi.createToggle(getActivity(), Tone.current(), item.isSelected());
            } else if (mCategory != null && category.type == OptionCategory.TYPE_RADIO_LIST) {
                holder.isChecked = item == getOptions().getSelected(category);
                if (holder.isChecked) {
                    icon = ModernUi.createIcon(getActivity(), R.drawable.modern_ic_ok, 20, ColorStateList.valueOf(Tone.current().accent));
                }
            }

            holder.value.setCompoundDrawablesRelative(null, null, icon, null);
            holder.value.setVisibility(icon != null || holder.value.length() > 0 ? View.VISIBLE : View.GONE);
            holder.itemView.setOnClickListener(v -> OptionsPage.this.onClick(position));
            holder.itemView.setOnLongClickListener(v -> {
                if (item == null) {
                    return false;
                }
                item.onLongPress();
                return true;
            });
        }

        private CharSequence getValue(OptionCategory category) {
            if (category.type == OptionCategory.TYPE_RADIO_LIST) {
                OptionItem selected = getOptions().getSelected(category);
                return selected != null ? selected.getTitle() : "";
            }

            if (category.type == OptionCategory.TYPE_CHECKBOX_LIST) {
                int count = 0;
                for (OptionItem item : category.options) {
                    count += item.isSelected() ? 1 : 0;
                }
                return count > 0 ? getString(R.string.options_on, count) : getString(R.string.options_none);
            }

            return "";
        }

        @Override
        public int getItemCount() {
            return mCategory != null ? mCategory.options.size() : mCategories.size();
        }
    }
}
