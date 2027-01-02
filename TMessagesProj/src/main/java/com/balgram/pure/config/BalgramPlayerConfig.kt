package com.balgram.pure.config

/**
 * Advanced music player configuration keys and accessors.
 *
 * Part of the Stage 4 BalgramConfig decomposition; all call sites may continue using
 * [BalgramConfig] as the backward-compatible facade.
 */
object BalgramPlayerConfig {
    // --- Run B: Advanced Music Player keys ---
    const val KEY_PLAYER_ADAPTIVE_BG = "pure_player_adaptive_bg"

    const val KEY_PLAYER_QUICK_BAR = "pure_player_quick_bar"

    const val KEY_PLAYER_SAVE_LONG_POS = "pure_player_save_long_pos"

    const val KEY_PLAYER_LONG_POS_THRESHOLD_MIN = "pure_player_long_pos_threshold_min"

    const val KEY_PLAYER_RECAP_TRACKING = "pure_player_recap_tracking"

    const val KEY_DYNAMIC_MUSIC_PLAYER = "pure_dynamic_music_player"

    // --- Stage 5 Wave 2B: Music Player keys ---
    const val KEY_MUSIC_FULLSCREEN_MODE = "music_fullscreen_mode"

    const val KEY_MUSIC_HIDE_STATUS_BAR = "music_hide_status_bar"

    const val KEY_MUSIC_WORD_BY_WORD_LYRICS = "music_word_by_word_lyrics"

    const val KEY_MUSIC_HQ_COVERS = "music_hq_covers"


    // --- Typed Run B: Advanced Music Player ---
    @JvmStatic
    fun isPlayerAdaptiveBg(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_PLAYER_ADAPTIVE_BG, true) else true

    @JvmStatic
    fun setPlayerAdaptiveBg(value: Boolean) = BalgramConfigStore.setBoolean(KEY_PLAYER_ADAPTIVE_BG, value)

    @JvmStatic
    fun isPlayerQuickBar(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_PLAYER_QUICK_BAR, true) else true

    @JvmStatic
    fun setPlayerQuickBar(value: Boolean) = BalgramConfigStore.setBoolean(KEY_PLAYER_QUICK_BAR, value)

    @JvmStatic
    fun isPlayerSaveLongPos(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_PLAYER_SAVE_LONG_POS, true) else true

    @JvmStatic
    fun setPlayerSaveLongPos(value: Boolean) = BalgramConfigStore.setBoolean(KEY_PLAYER_SAVE_LONG_POS, value)

    @JvmStatic
    fun getPlayerLongPosThresholdMin(): Int =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getInt(KEY_PLAYER_LONG_POS_THRESHOLD_MIN, 10).coerceIn(1, 30) else 10

    @JvmStatic
    fun setPlayerLongPosThresholdMin(minutes: Int) =
        BalgramConfigStore.setInt(KEY_PLAYER_LONG_POS_THRESHOLD_MIN, minutes.coerceIn(1, 30))

    @JvmStatic
    fun isPlayerRecapTracking(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_PLAYER_RECAP_TRACKING, true) else true

    @JvmStatic
    fun setPlayerRecapTracking(value: Boolean) = BalgramConfigStore.setBoolean(KEY_PLAYER_RECAP_TRACKING, value)

    @JvmStatic
    fun isDynamicMusicPlayerEnabled(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_DYNAMIC_MUSIC_PLAYER, true) else true

    @JvmStatic
    fun setDynamicMusicPlayerEnabled(value: Boolean) = BalgramConfigStore.setBoolean(KEY_DYNAMIC_MUSIC_PLAYER, value)

    // --- Typed Stage 5 Wave 2B: Music Player ---
    @JvmStatic
    fun isMusicFullscreenMode(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_MUSIC_FULLSCREEN_MODE, false) else false

    @JvmStatic
    fun setMusicFullscreenMode(value: Boolean) = BalgramConfigStore.setBoolean(KEY_MUSIC_FULLSCREEN_MODE, value)

    @JvmStatic
    fun isMusicHideStatusBar(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_MUSIC_HIDE_STATUS_BAR, false) else false

    @JvmStatic
    fun setMusicHideStatusBar(value: Boolean) = BalgramConfigStore.setBoolean(KEY_MUSIC_HIDE_STATUS_BAR, value)

    @JvmStatic
    fun isMusicWordByWordLyrics(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_MUSIC_WORD_BY_WORD_LYRICS, true) else true

    @JvmStatic
    fun setMusicWordByWordLyrics(value: Boolean) = BalgramConfigStore.setBoolean(KEY_MUSIC_WORD_BY_WORD_LYRICS, value)

    @JvmStatic
    fun isMusicHqCovers(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_MUSIC_HQ_COVERS, true) else true

    @JvmStatic
    fun setMusicHqCovers(value: Boolean) = BalgramConfigStore.setBoolean(KEY_MUSIC_HQ_COVERS, value)

}
