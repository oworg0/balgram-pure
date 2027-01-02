package com.balgram.pure.config

import com.balgram.pure.tier.BalgramCapabilitiesProvider

/**
 * Camera, Media, Downloads, Stickers/Emoji, Noise Suppression, and Round Video Flash settings.
 *
 * Part of the Stage 4 BalgramConfig decomposition; all call sites may continue using
 * [BalgramConfig] as the backward-compatible facade.
 */
object BalgramMediaConfig {
    // --- Stage 4: Chats & Media Settings keys ---
    // Stickers
    const val KEY_STICKER_SIZE_DP = "pure_sticker_size_dp"

    const val KEY_STICKER_SHAPE = "pure_sticker_shape"

    const val KEY_STICKER_SHOW_TIME = "pure_sticker_show_time"

    const val KEY_UNLIMITED_RECENT_STICKERS = "pure_unlimited_recent_stickers"

    const val KEY_EMOJI_PANEL_PINCH_ZOOM = "emoji_panel_pinch_zoom"

    const val KEY_STICKERS_GRID_COLUMNS = "stickers_grid_columns"

    const val KEY_EMOJI_GRID_COLUMNS = "emoji_grid_columns"

    const val KEY_GIFS_GRID_COLUMNS = "gifs_grid_columns"

    const val KEY_MSG_MENU_COPY_PHOTO = "pure_msg_menu_copy_photo"

    // Messages
    const val KEY_UNLIMITED_SELECTION = "pure_unlimited_selection"

    const val KEY_REMOVE_MESSAGE_TAIL = "pure_remove_message_tail"

    const val KEY_EDITED_AS_ICON = "pure_edited_as_icon"

    const val KEY_SHOW_ONLINE_INDICATOR = "pure_show_online_indicator"

    const val KEY_HIDE_SHARE_BUTTON = "pure_hide_share_button"

    const val KEY_POLL_RESULTS_BEFORE_VOTE = "pure_poll_results_before_vote"

    const val KEY_HIDE_KEYBOARD_ON_SCROLL = "pure_hide_keyboard_on_scroll"

    const val KEY_INTERACTIVE_KEYBOARD_SCROLL = "pure_interactive_keyboard_scroll"

    const val KEY_QUICK_ADMIN_ACTIONS = "pure_quick_admin_actions"

    const val KEY_HIDE_GREETING_STICKER = "pure_hide_greeting_sticker"

    const val KEY_COMMA_AFTER_MENTION = "pure_comma_after_mention"

    const val KEY_HIDE_SEND_AS_BUTTON = "pure_hide_send_as_button"

    // Camera, Photo & Video
    const val KEY_USE_CAMERAX = "pure_use_camerax"

    const val KEY_VIDEO_MSG_CAMERA = "pure_video_msg_camera"

    const val KEY_REMEMBER_LAST_CAMERA = "pure_remember_last_camera"

    const val KEY_SHOW_ZOOM_SLIDER = "pure_show_zoom_slider"

    const val KEY_STATIC_ZOOM = "pure_static_zoom"

    const val KEY_ALWAYS_SEND_HD = "pure_always_send_hd"

    const val KEY_HIDE_CAMERA_TILE = "pure_hide_camera_tile"

    const val KEY_COMPACT_CAMERA_BUTTON = "compact_camera_button"

    const val KEY_GIF_SEEKBAR_ENABLED = "gif_seekbar_enabled"

    const val KEY_DOUBLE_TAP_SEEK_SECONDS = "pure_double_tap_seek_seconds"

    const val KEY_PREFER_ORIGINAL_QUALITY = "pure_prefer_original_quality"

    const val KEY_UNMUTE_WITH_VOLUME = "pure_unmute_with_volume"

    const val KEY_VIDEO_AUTO_PAUSE = "pure_video_auto_pause"

    const val KEY_VIDEO_AUTO_PAUSE_CHAT = "pure_video_auto_pause_chat"

    const val KEY_VIDEO_AUTO_PAUSE_BACKGROUND = "pure_video_auto_pause_background"

    const val KEY_VIDEO_AUTO_PAUSE_PIP = "pure_video_auto_pause_pip"


    // --- Microphone Noise Suppression & Round Video Screen Flash ---
    const val KEY_NOISE_SUPPRESSION_ENABLED = "pure_noise_suppression_enabled"

    const val KEY_NOISE_SUPPRESSION_LEVEL = "pure_noise_suppression_level"

    const val KEY_ROUND_VIDEO_FLASH_ENABLED = "pure_round_video_flash_enabled"

    const val KEY_ROUND_VIDEO_FLASH_COLOR = "pure_round_video_flash_color"

    const val KEY_ROUND_VIDEO_FLASH_USE_CUSTOM = "pure_round_video_flash_use_custom"

    const val KEY_ROUND_VIDEO_FLASH_CUSTOM_COLOR = "pure_round_video_flash_custom_color"

    const val KEY_ROUND_VIDEO_REAR_DEFAULT = "round_video_rear_default"

    const val KEY_DISMISSED_NOTICE_IDS = "pure_dismissed_notice_ids"


    // --- Stage 5.1: AI Services keys ---
    // Stage 4 Constants & Defaults
    const val DEFAULT_SAVE_FOLDER_NAME = "balGram Pure"

    const val DEFAULT_STICKER_SIZE_DP = 160

    const val AUTO_GRID_COLUMNS = -1

    const val MIN_EMOJI_GRID_COLUMNS = 3

    const val MAX_EMOJI_GRID_COLUMNS = 10

    const val MIN_GIFS_GRID_COLUMNS = 2

    const val MAX_GIFS_GRID_COLUMNS_FULL = 7

    const val DEFAULT_DOUBLE_TAP_SEEK_SECONDS = 10

    const val SPEED_BOOST_OFF = 0

    const val SPEED_BOOST_FAST = 1

    const val SPEED_BOOST_ULTRA = 2

    const val STICKER_SHAPE_DEFAULT = 0

    const val STICKER_SHAPE_ROUNDED = 1

    const val STICKER_SHAPE_MESSAGE = 2


    // --- Typed Stage 4: Chats & Media getters/setters ---
    @JvmStatic
    fun getStickerSizeDp(): Int =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getInt(KEY_STICKER_SIZE_DP, DEFAULT_STICKER_SIZE_DP).coerceIn(100, 220) else DEFAULT_STICKER_SIZE_DP

    @JvmStatic
    fun setStickerSizeDp(sizeDp: Int) = BalgramConfigStore.setInt(KEY_STICKER_SIZE_DP, sizeDp.coerceIn(100, 220))

    @JvmStatic
    fun getStickerShape(): Int =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getInt(KEY_STICKER_SHAPE, STICKER_SHAPE_DEFAULT).coerceIn(0, 2) else STICKER_SHAPE_DEFAULT

    @JvmStatic
    fun setStickerShape(shape: Int) = BalgramConfigStore.setInt(KEY_STICKER_SHAPE, shape.coerceIn(0, 2))

    @JvmStatic
    fun isStickerShowTime(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_STICKER_SHOW_TIME, true) else true

    @JvmStatic
    fun setStickerShowTime(value: Boolean) = BalgramConfigStore.setBoolean(KEY_STICKER_SHOW_TIME, value)

    @JvmStatic
    fun isUnlimitedRecentStickers(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_UNLIMITED_RECENT_STICKERS, false) else false

    @JvmStatic
    fun setUnlimitedRecentStickers(value: Boolean) = BalgramConfigStore.setBoolean(KEY_UNLIMITED_RECENT_STICKERS, value)

    @JvmStatic
    fun isEmojiPanelPinchZoomEnabled(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_EMOJI_PANEL_PINCH_ZOOM, false) else false

    @JvmStatic
    fun setEmojiPanelPinchZoomEnabled(value: Boolean) = BalgramConfigStore.setBoolean(KEY_EMOJI_PANEL_PINCH_ZOOM, value)

    @JvmStatic
    fun getStickersGridColumns(): Int {
        if (!BalgramConfigStore.isInitialized()) return AUTO_GRID_COLUMNS
        val raw = BalgramConfigStore.getInt(KEY_STICKERS_GRID_COLUMNS, AUTO_GRID_COLUMNS)
        val maxCols = BalgramCapabilitiesProvider.get().maxStickerGifColumns.coerceAtLeast(1)
        return if (raw <= 0) AUTO_GRID_COLUMNS else raw.coerceIn(1, maxCols)
    }

    @JvmStatic
    fun setStickersGridColumns(columns: Int) {
        val maxCols = BalgramCapabilitiesProvider.get().maxStickerGifColumns.coerceAtLeast(1)
        val value = if (columns <= 0) AUTO_GRID_COLUMNS else columns.coerceIn(1, maxCols)
        BalgramConfigStore.setInt(KEY_STICKERS_GRID_COLUMNS, value)
    }

    @JvmStatic
    fun getEmojiGridColumns(): Int {
        if (!BalgramConfigStore.isInitialized()) return AUTO_GRID_COLUMNS
        val raw = BalgramConfigStore.getInt(KEY_EMOJI_GRID_COLUMNS, AUTO_GRID_COLUMNS)
        return if (raw <= 0) AUTO_GRID_COLUMNS else raw.coerceIn(MIN_EMOJI_GRID_COLUMNS, MAX_EMOJI_GRID_COLUMNS)
    }

    @JvmStatic
    fun setEmojiGridColumns(columns: Int) {
        val value = if (columns <= 0) AUTO_GRID_COLUMNS else columns.coerceIn(MIN_EMOJI_GRID_COLUMNS, MAX_EMOJI_GRID_COLUMNS)
        BalgramConfigStore.setInt(KEY_EMOJI_GRID_COLUMNS, value)
    }

    @JvmStatic
    fun getGifsGridColumns(): Int {
        if (!BalgramConfigStore.isInitialized()) return AUTO_GRID_COLUMNS
        val raw = BalgramConfigStore.getInt(KEY_GIFS_GRID_COLUMNS, AUTO_GRID_COLUMNS)
        val maxCols = minOf(MAX_GIFS_GRID_COLUMNS_FULL, BalgramCapabilitiesProvider.get().maxStickerGifColumns).coerceAtLeast(MIN_GIFS_GRID_COLUMNS)
        return if (raw <= 0) AUTO_GRID_COLUMNS else raw.coerceIn(MIN_GIFS_GRID_COLUMNS, maxCols)
    }

    @JvmStatic
    fun setGifsGridColumns(columns: Int) {
        val maxCols = minOf(MAX_GIFS_GRID_COLUMNS_FULL, BalgramCapabilitiesProvider.get().maxStickerGifColumns).coerceAtLeast(MIN_GIFS_GRID_COLUMNS)
        val value = if (columns <= 0) AUTO_GRID_COLUMNS else columns.coerceIn(MIN_GIFS_GRID_COLUMNS, maxCols)
        BalgramConfigStore.setInt(KEY_GIFS_GRID_COLUMNS, value)
    }


    // --- Message menu settings ---
    @JvmStatic
    fun isMsgMenuCopyPhoto(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_MSG_MENU_COPY_PHOTO, true) else true

    @JvmStatic
    fun setMsgMenuCopyPhoto(value: Boolean) = BalgramConfigStore.setBoolean(KEY_MSG_MENU_COPY_PHOTO, value)

    @JvmStatic
    fun isUnlimitedSelectionEnabled(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_UNLIMITED_SELECTION, true) else true

    @JvmStatic
    fun setUnlimitedSelectionEnabled(value: Boolean) = BalgramConfigStore.setBoolean(KEY_UNLIMITED_SELECTION, value)

    @JvmStatic
    fun isRemoveMessageTail(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_REMOVE_MESSAGE_TAIL, false) else false

    @JvmStatic
    fun setRemoveMessageTail(value: Boolean) = BalgramConfigStore.setBoolean(KEY_REMOVE_MESSAGE_TAIL, value)

    @JvmStatic
    fun isEditedAsIcon(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_EDITED_AS_ICON, false) else false

    @JvmStatic
    fun setEditedAsIcon(value: Boolean) = BalgramConfigStore.setBoolean(KEY_EDITED_AS_ICON, value)

    @JvmStatic
    fun isShowOnlineIndicator(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_SHOW_ONLINE_INDICATOR, false) else false

    @JvmStatic
    fun setShowOnlineIndicator(value: Boolean) = BalgramConfigStore.setBoolean(KEY_SHOW_ONLINE_INDICATOR, value)

    @JvmStatic
    fun isHideShareButton(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_HIDE_SHARE_BUTTON, false) else false

    @JvmStatic
    fun setHideShareButton(value: Boolean) = BalgramConfigStore.setBoolean(KEY_HIDE_SHARE_BUTTON, value)

    @JvmStatic
    fun isPollResultsBeforeVote(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_POLL_RESULTS_BEFORE_VOTE, false) else false

    @JvmStatic
    fun setPollResultsBeforeVote(value: Boolean) = BalgramConfigStore.setBoolean(KEY_POLL_RESULTS_BEFORE_VOTE, value)

    @JvmStatic
    fun isHideKeyboardOnScroll(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_HIDE_KEYBOARD_ON_SCROLL, false) else false

    @JvmStatic
    fun setHideKeyboardOnScroll(value: Boolean) = BalgramConfigStore.setBoolean(KEY_HIDE_KEYBOARD_ON_SCROLL, value)

    @JvmStatic
    fun isInteractiveKeyboardScrollEnabled(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_INTERACTIVE_KEYBOARD_SCROLL, true) else true

    @JvmStatic
    fun setInteractiveKeyboardScrollEnabled(value: Boolean) = BalgramConfigStore.setBoolean(KEY_INTERACTIVE_KEYBOARD_SCROLL, value)

    @JvmStatic
    fun isQuickAdminActions(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_QUICK_ADMIN_ACTIONS, false) else false

    @JvmStatic
    fun setQuickAdminActions(value: Boolean) = BalgramConfigStore.setBoolean(KEY_QUICK_ADMIN_ACTIONS, value)

    @JvmStatic
    fun isHideGreetingSticker(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_HIDE_GREETING_STICKER, false) else false

    @JvmStatic
    fun setHideGreetingSticker(value: Boolean) = BalgramConfigStore.setBoolean(KEY_HIDE_GREETING_STICKER, value)

    @JvmStatic
    fun isCommaAfterMention(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_COMMA_AFTER_MENTION, true) else true

    @JvmStatic
    fun setCommaAfterMention(value: Boolean) = BalgramConfigStore.setBoolean(KEY_COMMA_AFTER_MENTION, value)

    @JvmStatic
    fun isHideSendAsButton(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_HIDE_SEND_AS_BUTTON, false) else false

    @JvmStatic
    fun setHideSendAsButton(value: Boolean) = BalgramConfigStore.setBoolean(KEY_HIDE_SEND_AS_BUTTON, value)

    // Camera, Photo & Video
    @JvmStatic
    fun isUseCameraX(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_USE_CAMERAX, false) else false

    @JvmStatic
    fun setUseCameraX(value: Boolean) = BalgramConfigStore.setBoolean(KEY_USE_CAMERAX, value)

    @JvmStatic
    fun getVideoMsgCamera(): BalgramConfig.VideoMsgCamera {
        val raw = if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getString(KEY_VIDEO_MSG_CAMERA, BalgramConfig.VideoMsgCamera.FRONT.key) else BalgramConfig.VideoMsgCamera.FRONT.key
        return BalgramConfig.VideoMsgCamera.fromKey(raw)
    }

    @JvmStatic
    fun setVideoMsgCamera(camera: BalgramConfig.VideoMsgCamera) = BalgramConfigStore.setString(KEY_VIDEO_MSG_CAMERA, camera.key)

    @JvmStatic
    fun isRoundVideoRearDefault(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_ROUND_VIDEO_REAR_DEFAULT, false) else false

    @JvmStatic
    fun setRoundVideoRearDefault(value: Boolean) = BalgramConfigStore.setBoolean(KEY_ROUND_VIDEO_REAR_DEFAULT, value)

    @JvmStatic
    fun isRememberLastCamera(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_REMEMBER_LAST_CAMERA, false) else false

    @JvmStatic
    fun setRememberLastCamera(value: Boolean) = BalgramConfigStore.setBoolean(KEY_REMEMBER_LAST_CAMERA, value)

    @JvmStatic
    fun isShowZoomSlider(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_SHOW_ZOOM_SLIDER, true) else true

    @JvmStatic
    fun setShowZoomSlider(value: Boolean) = BalgramConfigStore.setBoolean(KEY_SHOW_ZOOM_SLIDER, value)

    @JvmStatic
    fun isStaticZoom(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_STATIC_ZOOM, false) else false

    @JvmStatic
    fun setStaticZoom(value: Boolean) = BalgramConfigStore.setBoolean(KEY_STATIC_ZOOM, value)

    @JvmStatic
    fun isAlwaysSendHd(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_ALWAYS_SEND_HD, false) else false

    @JvmStatic
    fun setAlwaysSendHd(value: Boolean) = BalgramConfigStore.setBoolean(KEY_ALWAYS_SEND_HD, value)

    @JvmStatic
    fun isHideCameraTile(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_HIDE_CAMERA_TILE, false) else false

    @JvmStatic
    fun setHideCameraTile(value: Boolean) = BalgramConfigStore.setBoolean(KEY_HIDE_CAMERA_TILE, value)

    @JvmStatic
    fun isCompactCameraButton(): Boolean {
        val defaultVal = BalgramCapabilitiesProvider.get().compactCameraDefault
        return if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_COMPACT_CAMERA_BUTTON, defaultVal) else defaultVal
    }

    @JvmStatic
    fun setCompactCameraButton(value: Boolean) = BalgramConfigStore.setBoolean(KEY_COMPACT_CAMERA_BUTTON, value)

    @JvmStatic
    fun isGifSeekbarEnabled(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_GIF_SEEKBAR_ENABLED, true) else true

    @JvmStatic
    fun setGifSeekbarEnabled(value: Boolean) = BalgramConfigStore.setBoolean(KEY_GIF_SEEKBAR_ENABLED, value)

    @JvmStatic
    fun getDoubleTapSeekSeconds(): Int {
        val raw = if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getInt(KEY_DOUBLE_TAP_SEEK_SECONDS, DEFAULT_DOUBLE_TAP_SEEK_SECONDS) else DEFAULT_DOUBLE_TAP_SEEK_SECONDS
        return when (raw) {
            5, 10, 15 -> raw
            else -> DEFAULT_DOUBLE_TAP_SEEK_SECONDS
        }
    }

    @JvmStatic
    fun setDoubleTapSeekSeconds(seconds: Int) {
        val s = when {
            seconds <= 7 -> 5
            seconds <= 12 -> 10
            else -> 15
        }
        BalgramConfigStore.setInt(KEY_DOUBLE_TAP_SEEK_SECONDS, s)
    }

    @JvmStatic
    fun isPreferOriginalQuality(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_PREFER_ORIGINAL_QUALITY, false) else false

    @JvmStatic
    fun setPreferOriginalQuality(value: Boolean) = BalgramConfigStore.setBoolean(KEY_PREFER_ORIGINAL_QUALITY, value)

    @JvmStatic
    fun isUnmuteWithVolume(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_UNMUTE_WITH_VOLUME, true) else true

    @JvmStatic
    fun setUnmuteWithVolume(value: Boolean) = BalgramConfigStore.setBoolean(KEY_UNMUTE_WITH_VOLUME, value)

    @JvmStatic
    fun isVideoAutoPause(): Boolean =
        isVideoAutoPauseChat() || isVideoAutoPauseBackground() || isVideoAutoPausePip()

    @JvmStatic
    fun setVideoAutoPause(value: Boolean) {
        BalgramConfigStore.setBoolean(KEY_VIDEO_AUTO_PAUSE, value)
        BalgramConfigStore.setBoolean(KEY_VIDEO_AUTO_PAUSE_CHAT, value)
    }

    @JvmStatic
    fun isVideoAutoPauseChat(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_VIDEO_AUTO_PAUSE_CHAT, BalgramConfigStore.getBoolean(KEY_VIDEO_AUTO_PAUSE, true)) else true

    @JvmStatic
    fun setVideoAutoPauseChat(value: Boolean) {
        BalgramConfigStore.setBoolean(KEY_VIDEO_AUTO_PAUSE_CHAT, value)
        BalgramConfigStore.setBoolean(KEY_VIDEO_AUTO_PAUSE, value)
    }

    @JvmStatic
    fun isVideoAutoPauseBackground(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_VIDEO_AUTO_PAUSE_BACKGROUND, false) else false

    @JvmStatic
    fun setVideoAutoPauseBackground(value: Boolean) = BalgramConfigStore.setBoolean(KEY_VIDEO_AUTO_PAUSE_BACKGROUND, value)

    @JvmStatic
    fun isVideoAutoPausePip(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_VIDEO_AUTO_PAUSE_PIP, false) else false

    @JvmStatic
    fun setVideoAutoPausePip(value: Boolean) = BalgramConfigStore.setBoolean(KEY_VIDEO_AUTO_PAUSE_PIP, value)


    // --- Noise suppression ---
    @JvmStatic
    fun isNoiseSuppressionEnabled(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_NOISE_SUPPRESSION_ENABLED, false) else false

    @JvmStatic
    fun setNoiseSuppressionEnabled(enabled: Boolean) = BalgramConfigStore.setBoolean(KEY_NOISE_SUPPRESSION_ENABLED, enabled)

    @JvmStatic
    fun getNoiseSuppressionLevel(): BalgramConfig.NoiseSuppressionLevel =
        if (BalgramConfigStore.isInitialized()) {
            BalgramConfig.NoiseSuppressionLevel.fromKey(BalgramConfigStore.getString(KEY_NOISE_SUPPRESSION_LEVEL, BalgramConfig.NoiseSuppressionLevel.MEDIUM.key))
        } else {
            BalgramConfig.NoiseSuppressionLevel.MEDIUM
        }

    @JvmStatic
    fun setNoiseSuppressionLevel(level: BalgramConfig.NoiseSuppressionLevel) =
        BalgramConfigStore.setString(KEY_NOISE_SUPPRESSION_LEVEL, level.key)

    @JvmStatic
    fun getNoiseSuppressionStrengthPercent(): Int = getNoiseSuppressionLevel().strengthPercent


    // --- Round video front-camera screen flash ---
    @JvmStatic
    fun isRoundVideoFlashEnabled(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_ROUND_VIDEO_FLASH_ENABLED, false) else false

    @JvmStatic
    fun setRoundVideoFlashEnabled(enabled: Boolean) = BalgramConfigStore.setBoolean(KEY_ROUND_VIDEO_FLASH_ENABLED, enabled)

    @JvmStatic
    fun getRoundVideoFlashColor(): BalgramConfig.RoundVideoFlashColor =
        if (BalgramConfigStore.isInitialized()) {
            BalgramConfig.RoundVideoFlashColor.fromKey(BalgramConfigStore.getString(KEY_ROUND_VIDEO_FLASH_COLOR, BalgramConfig.RoundVideoFlashColor.WHITE.key))
        } else {
            BalgramConfig.RoundVideoFlashColor.WHITE
        }

    @JvmStatic
    fun setRoundVideoFlashColor(color: BalgramConfig.RoundVideoFlashColor) {
        BalgramConfigStore.setString(KEY_ROUND_VIDEO_FLASH_COLOR, color.key)
        BalgramConfigStore.setBoolean(KEY_ROUND_VIDEO_FLASH_USE_CUSTOM, false)
    }

    @JvmStatic
    fun isRoundVideoFlashUseCustom(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_ROUND_VIDEO_FLASH_USE_CUSTOM, false) else false

    @JvmStatic
    fun getRoundVideoFlashCustomColor(): Int =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getInt(KEY_ROUND_VIDEO_FLASH_CUSTOM_COLOR, 0xFFFF4D9E.toInt()) else 0xFFFF4D9E.toInt()

    @JvmStatic
    fun setRoundVideoFlashCustomColor(argb: Int) {
        BalgramConfigStore.setInt(KEY_ROUND_VIDEO_FLASH_CUSTOM_COLOR, argb or 0xFF000000.toInt())
        BalgramConfigStore.setBoolean(KEY_ROUND_VIDEO_FLASH_USE_CUSTOM, true)
    }

    @JvmStatic
    fun getRoundVideoFlashEffectiveColor(): Int =
        if (isRoundVideoFlashUseCustom()) {
            getRoundVideoFlashCustomColor() or 0xFF000000.toInt()
        } else {
            getRoundVideoFlashColor().colorArgb or 0xFF000000.toInt()
        }

    @JvmStatic
    fun isNoticeDismissed(noticeId: String): Boolean {
        if (!BalgramConfigStore.isInitialized() || noticeId.isBlank()) return false
        val raw = BalgramConfigStore.getString(KEY_DISMISSED_NOTICE_IDS, "")
        if (raw.isBlank()) return false
        return raw.split('\n').contains(noticeId.trim())
    }

    @JvmStatic
    fun dismissNoticeId(noticeId: String) {
        if (!BalgramConfigStore.isInitialized() || noticeId.isBlank()) return
        val cur = BalgramConfigStore.getString(KEY_DISMISSED_NOTICE_IDS, "")
            .split('\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toMutableSet()
        cur.add(noticeId.trim())
        // Keep last 50 dismissed IDs
        val trimmed = if (cur.size > 50) cur.toList().takeLast(50) else cur.toList()
        BalgramConfigStore.setString(KEY_DISMISSED_NOTICE_IDS, trimmed.joinToString("\n"))
    }

}
