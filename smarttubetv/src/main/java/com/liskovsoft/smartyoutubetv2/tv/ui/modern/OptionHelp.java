package com.liskovsoft.smartyoutubetv2.tv.ui.modern;

import android.content.Context;

import androidx.annotation.DrawableRes;
import androidx.annotation.StringRes;

import com.liskovsoft.smartyoutubetv2.tv.R;

/**
 * SmartTube's options have only a title: what they do and how they look, found by that title.<br/>
 * Options that SmartTube adds later simply have no explanation and a general icon.
 */
class OptionHelp {
    private static final int[][] TEXTS = {
            {R.string.category_background_playback, R.string.help_category_background_playback},
            {R.string.action_repeat_mode, R.string.help_action_repeat_mode},
            {R.string.title_video_presets, R.string.help_title_video_presets},
            {R.string.video_buffer, R.string.help_video_buffer},
            {R.string.video_zoom, R.string.help_video_zoom},
            {R.string.audio_language, R.string.help_audio_language},
            {R.string.audio_shift, R.string.help_audio_shift},
            {R.string.player_volume, R.string.help_player_volume},
            {R.string.screen_dimming, R.string.help_screen_dimming},
            {R.string.subtitle_position, R.string.help_subtitle_position},
            {R.string.auto_frame_rate_modes, R.string.help_auto_frame_rate_modes},
            {R.string.sponsor_color_markers, R.string.help_sponsor_color_markers},
            {R.string.content_block_action_type, R.string.help_content_block_action_type},
            {R.string.app_exit_shortcut, R.string.help_app_exit_shortcut},
            {R.string.boot_to_section, R.string.help_boot_to_section},
            {R.string.context_menu, R.string.help_context_menu},
            {R.string.context_menu_sorting, R.string.help_context_menu_sorting},
            {R.string.hide_unwanted_content, R.string.help_hide_unwanted_content},
            {R.string.hide_by_words, R.string.help_hide_by_words},
            {R.string.key_remapping, R.string.help_key_remapping},
            {R.string.network_settings, R.string.help_network_settings},
            {R.string.preferred_dns, R.string.help_preferred_dns},
            {R.string.player_other, R.string.help_player_other},
            {R.string.screen_dimming_timeout, R.string.help_screen_dimming_timeout},
            {R.string.screen_dimming_amount, R.string.help_screen_dimming_amount},
            {R.string.header_history, R.string.help_header_history},
            {R.string.side_panel_sections, R.string.help_side_panel_sections},
            {R.string.time_format, R.string.help_time_format},
            {R.string.card_preview, R.string.help_card_preview},
            {R.string.card_text_scroll_factor, R.string.help_card_text_scroll_factor},
            {R.string.card_title_lines_num, R.string.help_card_title_lines_num},
            {R.string.cards_style, R.string.help_cards_style},
            {R.string.blur_videos, R.string.help_blur_videos},
            {R.string.blur_thumbnails, R.string.help_blur_thumbnails},
            {R.string.channels_section_sorting, R.string.help_channels_section_sorting},
            {R.string.playlists_style, R.string.help_playlists_style},
            {R.string.scale_ui, R.string.help_scale_ui},
            {R.string.various_buttons, R.string.help_various_buttons},
            {R.string.video_grid_scale, R.string.help_video_grid_scale},
            {R.string.card_content, R.string.help_card_content},
            {R.string.player_buttons, R.string.help_player_buttons},
            {R.string.player_exit_shortcut, R.string.help_player_exit_shortcut},
            {R.string.player_ok_button_behavior, R.string.help_player_ok_button_behavior},
            {R.string.player_pixel_ratio, R.string.help_player_pixel_ratio},
            {R.string.player_seek_preview, R.string.help_player_seek_preview},
            {R.string.player_seek_type, R.string.help_player_seek_type},
            {R.string.player_show_ending_time, R.string.help_player_show_ending_time},
            {R.string.player_tweaks, R.string.help_player_tweaks},
            {R.string.player_ui_hide_behavior, R.string.help_player_ui_hide_behavior},
            {R.string.video_speed, R.string.help_video_speed},
            {R.string.speech_engine, R.string.help_speech_engine},
            {R.string.card_unlocalized_titles, R.string.help_card_unlocalized_titles},
            {R.string.crowdsoursed_titles, R.string.help_crowdsoursed_titles},
            {R.string.crowdsourced_thumbnails, R.string.help_crowdsourced_thumbnails},
            {R.string.dearrow_not_submitted_thumbs, R.string.help_dearrow_not_submitted_thumbs},
            {R.string.dialog_add_device, R.string.help_dialog_add_device},
            {R.string.dialog_remove_all_devices, R.string.help_dialog_remove_all_devices},
            {R.string.remote_control_dial, R.string.help_remote_control_dial},
            {R.string.accounts_choose, R.string.help_accounts_choose},
            {R.string.multi_profiles, R.string.help_multi_profiles},
            {R.string.protect_account_with_password, R.string.help_protect_account_with_password},
            {R.string.select_account_on_boot, R.string.help_select_account_on_boot},
            {R.string.dialog_add_account, R.string.help_dialog_add_account},
            {R.string.dialog_remove_account, R.string.help_dialog_remove_account},
            {R.string.app_backup, R.string.help_app_backup},
            {R.string.app_restore, R.string.help_app_restore},
            {R.string.auto_backup_category, R.string.help_auto_backup_category},
            {R.string.device_specific_backup, R.string.help_device_specific_backup},
            {R.string.check_updates_auto, R.string.help_check_updates_auto},
            {R.string.dialog_select_language, R.string.help_dialog_select_language},
            {R.string.dialog_select_country, R.string.help_dialog_select_country}
    };
    private static final int[][] ICONS = {
            {R.string.play_video, R.drawable.modern_ic_play},
            {R.string.play_from_start, R.drawable.modern_ic_prev},
            {R.string.play_next, R.drawable.modern_ic_next},
            {R.string.play_video_incognito, R.drawable.modern_ic_eye_off},
            {R.string.return_to_background_video, R.drawable.modern_ic_pip},
            {R.string.add_to_playback_queue, R.drawable.modern_ic_list},
            {R.string.remove_from_playback_queue, R.drawable.modern_ic_bin},
            {R.string.action_playback_queue, R.drawable.modern_ic_list},
            {R.string.dialog_add_to_playlist, R.drawable.modern_ic_add},
            {R.string.add_video_to_new_playlist, R.drawable.modern_ic_plus},
            {R.string.pin_playlist, R.drawable.modern_ic_pin},
            {R.string.pin_channel, R.drawable.modern_ic_pin},
            {R.string.pin_unpin_playlist, R.drawable.modern_ic_pin},
            {R.string.pin_unpin_channel, R.drawable.modern_ic_pin},
            {R.string.pin_unpin_from_sidebar, R.drawable.modern_ic_pin},
            {R.string.save_playlist, R.drawable.modern_ic_plus},
            {R.string.save_remove_playlist, R.drawable.modern_ic_plus},
            {R.string.move_tab, R.drawable.modern_ic_move},
            {R.string.unpin_from_sidebar, R.drawable.modern_ic_pin},
            {R.string.remove_playlist, R.drawable.modern_ic_bin},
            {R.string.add_video_to_watch_later, R.drawable.modern_ic_add},
            {R.string.open_channel, R.drawable.modern_ic_chan},
            {R.string.open_channel_uploads, R.drawable.modern_ic_chan},
            {R.string.open_playlist, R.drawable.modern_ic_list},
            {R.string.subscribe_to_channel, R.drawable.modern_ic_bell},
            {R.string.subscribe_unsubscribe_from_channel, R.drawable.modern_ic_bell},
            {R.string.unsubscribe_from_channel, R.drawable.modern_ic_bell},
            {R.string.set_stream_reminder, R.drawable.modern_ic_bell},
            {R.string.unset_stream_reminder, R.drawable.modern_ic_bell},
            {R.string.not_interested, R.drawable.modern_ic_dis},
            {R.string.not_recommend_channel, R.drawable.modern_ic_eye_off},
            {R.string.dialog_block_channel, R.drawable.modern_ic_eye_off},
            {R.string.hide_by_word_of_title, R.drawable.modern_ic_filter},
            {R.string.add_hidden_word, R.drawable.modern_ic_plus},
            {R.string.dialog_unblock_channel, R.drawable.modern_ic_eye},
            {R.string.mark_as_watched, R.drawable.modern_ic_ok},
            {R.string.remove_from_history, R.drawable.modern_ic_bin},
            {R.string.remove_from_continue_watching, R.drawable.modern_ic_bin},
            {R.string.remove_from_subscriptions, R.drawable.modern_ic_bin},
            {R.string.open_comments, R.drawable.modern_ic_chat},
            {R.string.action_video_info, R.drawable.modern_ic_info},
            {R.string.share_link, R.drawable.modern_ic_share},
            {R.string.share_embed_link, R.drawable.modern_ic_share},
            {R.string.share_qr_link, R.drawable.modern_ic_share},
            {R.string.playlist_order, R.drawable.modern_ic_filter},
            {R.string.player_sleep_timer, R.drawable.modern_ic_dim}
    };

    /** @return 0 if there is none */
    @StringRes
    static int getText(Context context, CharSequence title) {
        return find(TEXTS, context, title, 0);
    }

    @DrawableRes
    static int getIcon(Context context, CharSequence title) {
        return find(ICONS, context, title, R.drawable.modern_ic_more);
    }

    private static int find(int[][] pairs, Context context, CharSequence title, int other) {
        if (title != null) {
            for (int[] pair : pairs) {
                if (context.getString(pair[0]).contentEquals(title)) {
                    return pair[1];
                }
            }
        }

        return other;
    }
}
