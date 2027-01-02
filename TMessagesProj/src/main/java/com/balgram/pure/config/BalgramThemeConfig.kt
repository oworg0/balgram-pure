package com.balgram.pure.config

/**
 * Theme, Appearance, Fonts, Badges, Dividers, Input BG, Interface Elements, Ordering,
 * Animations/Performance, Wallet Card, Seasonal decorations, and Icon Packs settings.
 *
 * Part of the Stage 4 BalgramConfig decomposition; all call sites may continue using
 * [BalgramConfig] as the backward-compatible facade.
 */
object BalgramThemeConfig {
    // --- Stage 3: Appearance & Fonts keys ---
    const val KEY_DESIGN_STYLE = "design_style"

    const val KEY_PURE_THEME_MODE = "pure_theme_mode"

    const val KEY_ACCENT_COLOR = "pure_accent_color"

    const val KEY_FONT_MODE = "pure_font_mode"

    const val KEY_CUSTOM_FONT_FAMILY = "pure_custom_font_family"

    const val KEY_CUSTOM_FONT_SCALE_PERCENT = "pure_custom_font_scale_percent" // 0 = Auto, 80..115 = manual %

    const val KEY_FALLBACK_FONT = "pure_fallback_font"

    const val FALLBACK_FONT_SYSTEM = "system"

    const val FALLBACK_FONT_BUILTIN = "builtin"

    const val KEY_UNIFIED_TG_SETTINGS_STYLE = "pure_unified_tg_settings_style"

    const val KEY_SETTINGS_ICON_STYLE = "pure_settings_icon_style"

    const val FONT_MODE_BUILTIN = "builtin"

    const val FONT_MODE_SYSTEM = "system"

    const val FONT_MODE_CUSTOM = "custom"


    // --- Stage 3.2: Badges, Dividers, Input BG, Interface Tweaks, Animations & Performance ---
    const val KEY_MINIMAL_BADGES = "pure_minimal_badges"

    const val KEY_DIALOG_DIVIDER_STYLE = "pure_dialog_divider_style"

    const val KEY_PINNED_CHATS_SEPARATOR = "pure_pinned_chats_separator"

    const val KEY_INPUT_BG_STYLE = "pure_input_bg_style"

    const val KEY_INPUT_BG_ALPHA = "pure_input_bg_alpha"

    const val KEY_INPUT_BG_RADIUS = "pure_input_bg_radius"

    const val KEY_INPUT_BG_MEDIA_PATH = "pure_input_bg_media_path"

    const val KEY_INPUT_BG_MEDIA_IS_VIDEO = "pure_input_bg_media_is_video"

    const val KEY_INPUT_BG_DIM_PERCENT = "pure_input_bg_dim_percent"

    const val KEY_HIDE_STORIES_PANEL = "pure_hide_stories_panel"

    const val KEY_AVATAR_RADIUS_PERCENT = "pure_avatar_radius_percent"

    const val KEY_COMPACT_CHAT_LIST = "pure_compact_chat_list"

    const val KEY_HIDE_FAB_BUTTON = "pure_hide_fab_button"

    const val KEY_HIDE_MAIN_CAMERA_BUTTON = "pure_hide_main_camera_button"

    const val KEY_HIDE_ALL_CHATS_TAB = "pure_hide_all_chats_tab"

    const val KEY_HIDE_SETTINGS_PROMO_HELP = "pure_hide_settings_promo_help"

    const val KEY_HIDE_GIFT_BUTTON = "pure_hide_gift_button"

    const val KEY_HIDE_CHAT_CALL_BUTTON = "pure_hide_chat_call_button"

    const val KEY_ADD_QUICK_BALGRAM_BUTTON = "pure_add_quick_balgram_button"

    const val KEY_ADD_SCROLL_TO_FIRST_BUTTON = "pure_add_scroll_to_first_button"

    const val KEY_ADD_THEME_TOGGLE_BUTTON = "pure_add_theme_toggle_button"

    const val KEY_FAST_COPY_ID_IN_PROFILE = "pure_fast_copy_id_in_profile"

    const val KEY_DIALOGS_HEADER_TITLE = "pure_dialogs_header_title"


    // --- Interface Elements keys (Dock, Drawer, Dialogs Menu, AI, Premium, TG Settings) ---
    const val KEY_DOCK_SHOW_CONTACTS = "pure_dock_show_contacts"

    const val KEY_DOCK_SHOW_MUSIC = "pure_dock_show_music"

    const val KEY_DOCK_SHOW_SAVED = "pure_dock_show_saved"

    const val KEY_DOCK_SHOW_CALLS = "pure_dock_show_calls"

    const val KEY_DOCK_SHOW_SETTINGS = "pure_dock_show_settings"

    const val KEY_DOCK_SHOW_PURE = "pure_dock_show_pure"

    const val KEY_DOCK_SHOW_PROFILE = "pure_dock_show_profile"

    const val KEY_DOCK_ICON_ONLY = "pure_dock_icon_only"

    const val KEY_DOCK_COMPACT = "pure_dock_compact"

    const val KEY_MINIMAL_PILL_HIDE_DOCK_LABELS = "minimal_pill_hide_dock_labels"

    const val KEY_DOCK_KEEP_VISIBLE_ON_SCROLL = "pure_dock_keep_visible_on_scroll"

    const val KEY_DOCK_ORDER = "pure_dock_order"

    const val KEY_EMOJI_GRID_COLS = "pure_emoji_grid_cols"

    const val KEY_STICKERS_GRID_COLS = "pure_stickers_grid_cols"

    const val KEY_GIFS_GRID_COLS = "pure_gifs_grid_cols"

    const val KEY_DRAWER_ORDER = "pure_drawer_order"

    const val KEY_DIALOGS_MENU_ORDER = "pure_dialogs_menu_order"

    val DEFAULT_DOCK_ORDER: List<String> = listOf(
        "news", "chats", "contacts", "music", "saved", "calls", "settings", "pure", "profile"
    )

    val DEFAULT_DRAWER_ORDER: List<String> = listOf(
        "profile", "new_group", "contacts", "calls", "saved", "settings", "invite", "features", "balgram"
    )

    val DEFAULT_DIALOGS_MENU_ORDER: List<String> = listOf(
        "balgram", "theme", "proxy", "ghost", "saved", "read_all"
    )


    // --- Seasonal & Holiday decorations keys ---
    const val KEY_SEASONAL_DECORATIONS_ENABLED = "seasonal_decorations_enabled"

    const val KEY_SEASONAL_MODE = "seasonal_mode"

    const val KEY_SEASONAL_THEME = "seasonal_theme"

    const val KEY_SEASONAL_RESOLVED_THEME = "seasonal_resolved_theme"

    const val KEY_SEASONAL_LAST_SYNC_MS = "seasonal_last_sync_ms"


    // --- Global Icon Packs keys ---
    const val KEY_ICON_PACK_ID = "balgram_icon_pack_id"

    const val KEY_SEASONAL_ICONS_SYNC = "seasonal_icons_sync"

    const val DEFAULT_ICON_PACK_ID = "telegram"

    const val KEY_DRAWER_SHOW_PROFILE = "pure_drawer_show_profile"

    const val KEY_DRAWER_SHOW_NEW_GROUP = "pure_drawer_show_new_group"

    const val KEY_DRAWER_SHOW_CONTACTS = "pure_drawer_show_contacts"

    const val KEY_DRAWER_SHOW_CALLS = "pure_drawer_show_calls"

    const val KEY_DRAWER_SHOW_SAVED = "pure_drawer_show_saved"

    const val KEY_DRAWER_SHOW_SETTINGS = "pure_drawer_show_settings"

    const val KEY_DRAWER_SHOW_INVITE = "pure_drawer_show_invite"

    const val KEY_DRAWER_SHOW_FEATURES = "pure_drawer_show_features"

    const val KEY_DRAWER_SHOW_BALGRAM = "pure_drawer_show_balgram"

    const val KEY_DRAWER_SHOW_THEME_TOGGLE = "pure_drawer_show_theme_toggle"

    const val KEY_DRAWER_SHOW_ACCOUNT_SWITCH = "pure_drawer_show_account_switch"

    const val KEY_MENU_ADD_BALGRAM = "pure_menu_add_balgram"

    const val KEY_MENU_ADD_THEME_TOGGLE = "pure_menu_add_theme_toggle"

    const val KEY_MENU_ADD_PROXY_TOGGLE = "pure_menu_add_proxy_toggle"

    const val KEY_MENU_ADD_GHOST_TOGGLE = "pure_menu_add_ghost_toggle"

    const val KEY_MENU_ADD_SAVED = "pure_menu_add_saved"

    const val KEY_MENU_ADD_READ_ALL = "pure_menu_add_read_all"

    const val KEY_HIDE_EMPTY_GROUP_STICKERS = "pure_hide_empty_group_stickers"

    const val KEY_HIDE_SIMILAR_CHANNELS = "pure_hide_similar_channels"

    const val KEY_HIDE_SIMILAR_BOTS = "pure_hide_similar_bots"

    const val KEY_SHOW_GIFT_ID = "pure_show_gift_id"

    const val KEY_PILL_STACK_VERTICAL_SCROLL = "pure_pillstack_vertical_scroll"

    const val KEY_PILL_STACK_PLACEMENT = "pure_pillstack_placement"

    const val KEY_HIDE_AI_EDITOR = "pure_hide_ai_editor"

    const val KEY_HIDE_AI_SUMMARY = "pure_hide_ai_summary"

    const val KEY_HIDE_AI_IV_SUMMARY = "pure_hide_ai_iv_summary"

    const val KEY_HIDE_EMOJI_STATUS = "pure_hide_emoji_status"

    const val KEY_HIDE_ANIMATED_AVATARS = "pure_hide_animated_avatars"

    const val KEY_HIDE_STAR_REACTIONS = "pure_hide_star_reactions"

    const val KEY_HIDE_STICKER_EFFECTS = "pure_hide_sticker_effects"

    const val KEY_HIDE_BOOST_COUNTER = "pure_hide_boost_counter"

    const val KEY_HIDE_SETTINGS_PREMIUM = "pure_hide_settings_premium"

    const val KEY_HIDE_SETTINGS_STARS_WALLET = "pure_hide_settings_stars_wallet"

    const val KEY_HIDE_SETTINGS_BUSINESS = "pure_hide_settings_business"

    const val KEY_HIDE_SETTINGS_GIFT = "pure_hide_settings_gift"

    const val KEY_HIDE_SETTINGS_POWER = "pure_hide_settings_power"

    const val KEY_HIDE_SETTINGS_ASK_QUESTION = "pure_hide_settings_ask_question"

    const val KEY_HIDE_SETTINGS_FAQ = "pure_hide_settings_faq"

    const val KEY_HIDE_SETTINGS_PRIVACY_POLICY = "pure_hide_settings_privacy_policy"

    const val KEY_HIDE_SETTINGS_FEATURES = "pure_hide_settings_features"


    // --- Telegram Sub-Settings Hide keys ---
    const val KEY_HIDE_SUB_THEME_BANNERS = "pure_hide_sub_theme_banners"

    const val KEY_HIDE_SUB_THEME_DUPLICATES = "pure_hide_sub_theme_duplicates"

    const val KEY_HIDE_SUB_LANG_TRANSLATE = "pure_hide_sub_lang_translate"

    const val KEY_HIDE_SUB_PRIVACY_PROMO = "pure_hide_sub_privacy_promo"

    const val KEY_HIDE_SUB_DATA_PROXY = "pure_hide_sub_data_proxy"


    // --- Badges keys ---
    const val KEY_BADGES_REGISTRY_URL = "pure_badges_registry_url"

    const val KEY_BADGES_LAST_UPDATED = "pure_badges_last_updated"

    const val KEY_BADGES_LAST_CHECK = "pure_badges_last_check"

    const val KEY_BADGES_LAST_STATUS = "pure_badges_last_status"

    const val KEY_BADGES_PREVIEW_KEY = "pure_badges_preview_key"

    const val KEY_BADGE_PARTICLE_LOCAL_OVERRIDE = "pure_badge_particle_local_override"

    const val KEY_BETA_UPDATES_ENABLED = "pure_beta_updates_enabled"

    const val KEY_LAST_CLOUD_BACKUP_MS = "pure_last_cloud_backup_ms"

    const val KEY_LAST_CLOUD_BACKUP_SIZE = "pure_last_cloud_backup_size"

    const val KEY_ANIM_SCREEN_TRANSITIONS = "pure_anim_screen_transitions"

    const val KEY_ANIM_TRANSITION_TYPE = "pure_anim_transition_type"

    const val KEY_ANIM_MESSAGE_APPEAR = "pure_anim_message_appear"

    const val KEY_ANIM_AUTOPLAY_MEDIA = "pure_anim_autoplay_media"

    const val KEY_ANIM_UI_BLUR = "pure_anim_ui_blur"

    const val KEY_ANIM_SPRING_SCROLL = "pure_anim_spring_scroll"

    const val KEY_ANIM_SPRING_PHYSICS = "pure_anim_spring_physics"

    const val KEY_ANIM_SPEED_PERCENT = "pure_anim_speed_percent"

    const val KEY_EFFECT_DISABLE_MSG_REACTIONS = "pure_effect_disable_msg_reactions"

    const val KEY_EFFECT_DISABLE_PARTICLES = "pure_effect_disable_particles"

    const val KEY_EFFECT_DISABLE_ANIMATED_BG = "pure_effect_disable_animated_bg"

    const val KEY_EFFECT_DISABLE_PARALLAX = "pure_effect_disable_parallax"

    const val KEY_PERF_CLASS_OVERRIDE = "pure_perf_class_override"

    const val PERF_CLASS_AUTO = -1

    const val PERF_CLASS_LOW = 0

    const val PERF_CLASS_AVERAGE = 1

    const val PERF_CLASS_HIGH = 2

    const val DEFAULT_INPUT_BG_ALPHA = 82

    const val DEFAULT_INPUT_BG_RADIUS = 22

    const val DEFAULT_INPUT_BG_DIM_PERCENT = 35

    const val DEFAULT_AVATAR_RADIUS_PERCENT = 100

    const val DEFAULT_ANIM_SPEED_PERCENT = 100


    // --- Stage 4: Extra Appearance / Interface Tweaks keys ---
    const val KEY_UNIFIED_CORNER_RADIUS = "pure_unified_corner_radius"

    const val KEY_CENTER_TITLE = "pure_center_title"

    const val KEY_HIDE_SEARCH_BAR = "pure_hide_search_bar"

    const val KEY_MINI_SENDER_AVATARS = "pure_mini_sender_avatars"

    const val KEY_FOLDER_TITLES_STYLE = "pure_folder_titles_style"

    const val KEY_SHOW_FOLDER_COUNTERS = "pure_show_folder_counters"

    const val KEY_SECTION_CORNER_RADIUS_DP = "pure_section_corner_radius_dp"

    const val KEY_SYSTEM_EMOJI = "pure_system_emoji"

    const val KEY_PER_CHAT_THEMES = "pure_per_chat_themes"


    // --- Run B: Wallet Card Customization keys ---
    const val KEY_WALLET_CARD_CUSTOM_JSON = "pure_wallet_card_custom_json"


    // --- Stage 5.1: AI Services keys ---
    const val DEFAULT_SECTION_CORNER_RADIUS_DP = 16

    const val FOLDER_TITLES_ICON_AND_TEXT = 0

    const val FOLDER_TITLES_TEXT_ONLY = 1

    const val FOLDER_TITLES_ICON_ONLY = 2

    // --- Stage 5 Wave 2A: Extended text size reduction ---
    const val KEY_MIN_FONT_SIZE_OVERRIDE = "min_font_size_override"

    const val KEY_APP_UI_FONT_SCALE = "app_ui_font_scale"

    const val DEFAULT_APP_UI_FONT_SCALE = 1.0f

    const val MIN_APP_UI_FONT_SCALE = 0.75f

    const val MAX_APP_UI_FONT_SCALE = 1.35f

    // --- Stage 5 Wave 2A: Bubble stroke & size scale scaffolding (canvas draw deferred to PC) ---
    const val KEY_BUBBLE_STROKE_ENABLED = "bubble_stroke_enabled"

    const val KEY_BUBBLE_STROKE_WIDTH_DP = "bubble_stroke_width_dp"

    const val KEY_BUBBLE_SIZE_SCALE = "bubble_size_scale"

    const val DEFAULT_BUBBLE_STROKE_WIDTH_DP = 1.0f

    const val MIN_BUBBLE_STROKE_WIDTH_DP = 0.5f

    const val MAX_BUBBLE_STROKE_WIDTH_DP = 3.0f

    const val DEFAULT_BUBBLE_SIZE_SCALE = 1.0f

    const val MIN_BUBBLE_SIZE_SCALE = 0.85f

    const val MAX_BUBBLE_SIZE_SCALE = 1.15f


    // --- Typed Stage 3: Appearance & Fonts getters/setters ---
    @JvmStatic
    fun getDesignStyle(): BalgramConfig.DesignStyle {
        val raw = if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getString(KEY_DESIGN_STYLE, BalgramConfig.DesignStyle.CLASSIC.key) else BalgramConfig.DesignStyle.CLASSIC.key
        return BalgramConfig.DesignStyle.fromKey(raw)
    }

    @JvmStatic
    fun setDesignStyle(style: BalgramConfig.DesignStyle) = BalgramConfigStore.setString(KEY_DESIGN_STYLE, style.key)

    @JvmStatic
    fun getPureThemeMode(): BalgramConfig.PureThemeMode {
        val raw = if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getString(KEY_PURE_THEME_MODE, BalgramConfig.PureThemeMode.SYSTEM.key) else BalgramConfig.PureThemeMode.SYSTEM.key
        return BalgramConfig.PureThemeMode.fromKey(raw)
    }

    @JvmStatic
    fun setPureThemeMode(mode: BalgramConfig.PureThemeMode) = BalgramConfigStore.setString(KEY_PURE_THEME_MODE, mode.key)

    @JvmStatic
    fun getAccentColorOverride(): Int =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getInt(KEY_ACCENT_COLOR, 0) else 0

    @JvmStatic
    fun setAccentColorOverride(color: Int) {
        val normalized = if (color == 0) 0 else (color or 0xFF000000.toInt())
        BalgramConfigStore.setInt(KEY_ACCENT_COLOR, normalized)
    }

    @JvmStatic
    fun getFontMode(): String {
        val raw = if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getString(KEY_FONT_MODE, FONT_MODE_BUILTIN) else FONT_MODE_BUILTIN
        return when (raw) {
            FONT_MODE_SYSTEM, FONT_MODE_CUSTOM -> raw
            else -> FONT_MODE_BUILTIN
        }
    }

    @JvmStatic
    fun setFontMode(mode: String) {
        val sanitized = when (mode) {
            FONT_MODE_SYSTEM, FONT_MODE_CUSTOM -> mode
            else -> FONT_MODE_BUILTIN
        }
        BalgramConfigStore.setString(KEY_FONT_MODE, sanitized)
    }

    @JvmStatic
    fun getCustomFontFamily(): String =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getString(KEY_CUSTOM_FONT_FAMILY, "").trim() else ""

    @JvmStatic
    fun setCustomFontFamily(familyId: String) = BalgramConfigStore.setString(KEY_CUSTOM_FONT_FAMILY, familyId.trim())

    /** 0 = Auto normalization, 80..115 = manual percentage scale for custom fonts. */
    @JvmStatic
    fun getCustomFontScalePercent(): Int {
        if (!BalgramConfigStore.isInitialized()) return 0
        val raw = BalgramConfigStore.getInt(KEY_CUSTOM_FONT_SCALE_PERCENT, 0)
        return if (raw == 0) 0 else raw.coerceIn(80, 115)
    }

    @JvmStatic
    fun setCustomFontScalePercent(percent: Int) {
        val sanitized = if (percent <= 0) 0 else percent.coerceIn(80, 115)
        BalgramConfigStore.setInt(KEY_CUSTOM_FONT_SCALE_PERCENT, sanitized)
    }

    /** Fallback font for missing glyphs: "system", "builtin", or an installed custom font family ID. */
    @JvmStatic
    fun getFallbackFont(): String {
        if (!BalgramConfigStore.isInitialized()) return FALLBACK_FONT_SYSTEM
        return BalgramConfigStore.getString(KEY_FALLBACK_FONT, FALLBACK_FONT_SYSTEM).trim().ifEmpty { FALLBACK_FONT_SYSTEM }
    }

    @JvmStatic
    fun setFallbackFont(value: String) {
        val clean = value.trim().ifEmpty { FALLBACK_FONT_SYSTEM }
        BalgramConfigStore.setString(KEY_FALLBACK_FONT, clean)
    }

    @JvmStatic
    fun isUnifiedTelegramSettingsStyle(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_UNIFIED_TG_SETTINGS_STYLE, true) else true

    @JvmStatic
    fun setUnifiedTelegramSettingsStyle(value: Boolean) = BalgramConfigStore.setBoolean(KEY_UNIFIED_TG_SETTINGS_STYLE, value)

    @JvmStatic
    fun getSettingsIconStyle(): BalgramConfig.SettingsIconStyle {
        val raw = if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getString(KEY_SETTINGS_ICON_STYLE, BalgramConfig.SettingsIconStyle.MINIMAL_ACCENT.key) else BalgramConfig.SettingsIconStyle.MINIMAL_ACCENT.key
        return BalgramConfig.SettingsIconStyle.fromKey(raw)
    }

    @JvmStatic
    fun setSettingsIconStyle(style: BalgramConfig.SettingsIconStyle) = BalgramConfigStore.setString(KEY_SETTINGS_ICON_STYLE, style.key)


    // --- Typed Stage 3.2: Badges (item 10) ---
    @JvmStatic
    fun isMinimalBadgesEnabled(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_MINIMAL_BADGES, false) else false

    @JvmStatic
    fun setMinimalBadgesEnabled(value: Boolean) = BalgramConfigStore.setBoolean(KEY_MINIMAL_BADGES, value)


    // --- Typed Stage 3.2: Dialog Separators (item 11) ---
    @JvmStatic
    fun getDialogDividerStyle(): BalgramConfig.DialogDividerStyle {
        val raw = if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getString(KEY_DIALOG_DIVIDER_STYLE, BalgramConfig.DialogDividerStyle.DEFAULT.key) else BalgramConfig.DialogDividerStyle.DEFAULT.key
        return BalgramConfig.DialogDividerStyle.fromKey(raw)
    }

    @JvmStatic
    fun setDialogDividerStyle(style: BalgramConfig.DialogDividerStyle) = BalgramConfigStore.setString(KEY_DIALOG_DIVIDER_STYLE, style.key)

    @JvmStatic
    fun isPinnedChatsSeparatorEnabled(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_PINNED_CHATS_SEPARATOR, false) else false

    @JvmStatic
    fun setPinnedChatsSeparatorEnabled(value: Boolean) = BalgramConfigStore.setBoolean(KEY_PINNED_CHATS_SEPARATOR, value)


    // --- Typed Stage 3.2: Background Input (item 13) ---
    @JvmStatic
    fun getInputBgStyle(): BalgramConfig.InputBgStyle {
        val raw = if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getString(KEY_INPUT_BG_STYLE, BalgramConfig.InputBgStyle.STOCK.key) else BalgramConfig.InputBgStyle.STOCK.key
        return BalgramConfig.InputBgStyle.fromKey(raw)
    }

    @JvmStatic
    fun setInputBgStyle(style: BalgramConfig.InputBgStyle) = BalgramConfigStore.setString(KEY_INPUT_BG_STYLE, style.key)

    @JvmStatic
    fun getInputBgAlphaPercent(): Int {
        val raw = if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getInt(KEY_INPUT_BG_ALPHA, DEFAULT_INPUT_BG_ALPHA) else DEFAULT_INPUT_BG_ALPHA
        return raw.coerceIn(0, 100)
    }

    @JvmStatic
    fun setInputBgAlphaPercent(percent: Int) = BalgramConfigStore.setInt(KEY_INPUT_BG_ALPHA, percent.coerceIn(0, 100))

    @JvmStatic
    fun getInputBgRadiusDp(): Int {
        val raw = if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getInt(KEY_INPUT_BG_RADIUS, DEFAULT_INPUT_BG_RADIUS) else DEFAULT_INPUT_BG_RADIUS
        return raw.coerceIn(4, 28)
    }

    @JvmStatic
    fun setInputBgRadiusDp(radiusDp: Int) = BalgramConfigStore.setInt(KEY_INPUT_BG_RADIUS, radiusDp.coerceIn(4, 28))

    @JvmStatic
    fun getInputBgMediaPath(): String =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getString(KEY_INPUT_BG_MEDIA_PATH, "").trim() else ""

    @JvmStatic
    fun setInputBgMediaPath(path: String) = BalgramConfigStore.setString(KEY_INPUT_BG_MEDIA_PATH, path.trim())

    @JvmStatic
    fun isInputBgMediaVideo(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_INPUT_BG_MEDIA_IS_VIDEO, false) else false

    @JvmStatic
    fun setInputBgMediaVideo(isVideo: Boolean) = BalgramConfigStore.setBoolean(KEY_INPUT_BG_MEDIA_IS_VIDEO, isVideo)

    @JvmStatic
    fun getInputBgDimPercent(): Int {
        val raw = if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getInt(KEY_INPUT_BG_DIM_PERCENT, DEFAULT_INPUT_BG_DIM_PERCENT) else DEFAULT_INPUT_BG_DIM_PERCENT
        return raw.coerceIn(0, 90)
    }

    @JvmStatic
    fun setInputBgDimPercent(percent: Int) = BalgramConfigStore.setInt(KEY_INPUT_BG_DIM_PERCENT, percent.coerceIn(0, 90))


    // --- Typed Stage 3.2: Interface Tweaks (item 14) ---
    @JvmStatic
    fun isHideStoriesPanel(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_HIDE_STORIES_PANEL, false) else false

    @JvmStatic
    fun setHideStoriesPanel(value: Boolean) = BalgramConfigStore.setBoolean(KEY_HIDE_STORIES_PANEL, value)

    @JvmStatic
    fun getAvatarRadiusPercent(): Int {
        val raw = if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getInt(KEY_AVATAR_RADIUS_PERCENT, DEFAULT_AVATAR_RADIUS_PERCENT) else DEFAULT_AVATAR_RADIUS_PERCENT
        return raw.coerceIn(0, 100)
    }

    @JvmStatic
    fun setAvatarRadiusPercent(percent: Int) = BalgramConfigStore.setInt(KEY_AVATAR_RADIUS_PERCENT, percent.coerceIn(0, 100))

    @JvmStatic
    fun isCompactChatList(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_COMPACT_CHAT_LIST, false) else false

    @JvmStatic
    fun setCompactChatList(value: Boolean) = BalgramConfigStore.setBoolean(KEY_COMPACT_CHAT_LIST, value)

    @JvmStatic
    fun isHideFabButton(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_HIDE_FAB_BUTTON, false) else false

    @JvmStatic
    fun setHideFabButton(value: Boolean) = BalgramConfigStore.setBoolean(KEY_HIDE_FAB_BUTTON, value)

    @JvmStatic
    fun isHideMainCameraButton(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_HIDE_MAIN_CAMERA_BUTTON, false) else false

    @JvmStatic
    fun setHideMainCameraButton(value: Boolean) = BalgramConfigStore.setBoolean(KEY_HIDE_MAIN_CAMERA_BUTTON, value)

    @JvmStatic
    fun isHideAllChatsTab(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_HIDE_ALL_CHATS_TAB, false) else false

    @JvmStatic
    fun setHideAllChatsTab(value: Boolean) = BalgramConfigStore.setBoolean(KEY_HIDE_ALL_CHATS_TAB, value)

    @JvmStatic
    fun isHideSettingsPromoHelp(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_HIDE_SETTINGS_PROMO_HELP, false) else false

    @JvmStatic
    fun setHideSettingsPromoHelp(value: Boolean) = BalgramConfigStore.setBoolean(KEY_HIDE_SETTINGS_PROMO_HELP, value)

    @JvmStatic
    fun isHideGiftButton(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_HIDE_GIFT_BUTTON, false) else false

    @JvmStatic
    fun setHideGiftButton(value: Boolean) = BalgramConfigStore.setBoolean(KEY_HIDE_GIFT_BUTTON, value)

    @JvmStatic
    fun isHideChatCallButton(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_HIDE_CHAT_CALL_BUTTON, false) else false

    @JvmStatic
    fun setHideChatCallButton(value: Boolean) = BalgramConfigStore.setBoolean(KEY_HIDE_CHAT_CALL_BUTTON, value)

    @JvmStatic
    fun isAddQuickBalgramButton(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_ADD_QUICK_BALGRAM_BUTTON, false) else false

    @JvmStatic
    fun setAddQuickBalgramButton(value: Boolean) = BalgramConfigStore.setBoolean(KEY_ADD_QUICK_BALGRAM_BUTTON, value)

    @JvmStatic
    fun isAddScrollToFirstButton(): Boolean = true

    @JvmStatic
    fun setAddScrollToFirstButton(@Suppress("UNUSED_PARAMETER") value: Boolean) {
        BalgramConfigStore.setBoolean(KEY_ADD_SCROLL_TO_FIRST_BUTTON, true)
    }

    @JvmStatic
    fun isAddThemeToggleButton(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_ADD_THEME_TOGGLE_BUTTON, false) else false

    @JvmStatic
    fun setAddThemeToggleButton(value: Boolean) = BalgramConfigStore.setBoolean(KEY_ADD_THEME_TOGGLE_BUTTON, value)

    @JvmStatic
    fun isFastCopyIdInProfile(): Boolean = true

    @JvmStatic
    fun setFastCopyIdInProfile(@Suppress("UNUSED_PARAMETER") value: Boolean) {
        BalgramConfigStore.setBoolean(KEY_FAST_COPY_ID_IN_PROFILE, true)
    }


    // --- Typed Interface Elements: Bottom Dock ---
    @JvmStatic
    fun isDockShowContacts(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_DOCK_SHOW_CONTACTS, true) else true

    @JvmStatic
    fun setDockShowContacts(value: Boolean) = BalgramConfigStore.setBoolean(KEY_DOCK_SHOW_CONTACTS, value)

    @JvmStatic
    fun isDockShowMusic(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_DOCK_SHOW_MUSIC, false) else false

    @JvmStatic
    fun setDockShowMusic(value: Boolean) = BalgramConfigStore.setBoolean(KEY_DOCK_SHOW_MUSIC, value)

    @JvmStatic
    fun isDockShowSaved(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_DOCK_SHOW_SAVED, false) else false

    @JvmStatic
    fun setDockShowSaved(value: Boolean) = BalgramConfigStore.setBoolean(KEY_DOCK_SHOW_SAVED, value)

    @JvmStatic
    fun isDockShowCalls(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_DOCK_SHOW_CALLS, false) else false

    @JvmStatic
    fun setDockShowCalls(value: Boolean) = BalgramConfigStore.setBoolean(KEY_DOCK_SHOW_CALLS, value)

    @JvmStatic
    fun isDockShowSettings(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_DOCK_SHOW_SETTINGS, true) else true

    @JvmStatic
    fun setDockShowSettings(value: Boolean) = BalgramConfigStore.setBoolean(KEY_DOCK_SHOW_SETTINGS, value)

    @JvmStatic
    fun isDockShowPure(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_DOCK_SHOW_PURE, false) else false

    @JvmStatic
    fun setDockShowPure(value: Boolean) = BalgramConfigStore.setBoolean(KEY_DOCK_SHOW_PURE, value)

    @JvmStatic
    fun isDockShowProfile(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_DOCK_SHOW_PROFILE, true) else true

    @JvmStatic
    fun setDockShowProfile(value: Boolean) = BalgramConfigStore.setBoolean(KEY_DOCK_SHOW_PROFILE, value)

    @JvmStatic
    fun isDockIconOnly(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_DOCK_ICON_ONLY, false) else false

    @JvmStatic
    fun setDockIconOnly(value: Boolean) = BalgramConfigStore.setBoolean(KEY_DOCK_ICON_ONLY, value)

    @JvmStatic
    fun isDockCompact(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_DOCK_COMPACT, false) else false

    @JvmStatic
    fun setDockCompact(value: Boolean) = BalgramConfigStore.setBoolean(KEY_DOCK_COMPACT, value)

    @JvmStatic
    fun isMinimalPillHideDockLabels(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_MINIMAL_PILL_HIDE_DOCK_LABELS, false) else false

    @JvmStatic
    fun setMinimalPillHideDockLabels(value: Boolean) = BalgramConfigStore.setBoolean(KEY_MINIMAL_PILL_HIDE_DOCK_LABELS, value)

    @JvmStatic
    fun isDockKeepVisibleOnScroll(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_DOCK_KEEP_VISIBLE_ON_SCROLL, false) else false

    @JvmStatic
    fun setDockKeepVisibleOnScroll(value: Boolean) = BalgramConfigStore.setBoolean(KEY_DOCK_KEEP_VISIBLE_ON_SCROLL, value)

    @JvmStatic
    fun getEmojiGridCols(): Int {
        if (!BalgramConfigStore.isInitialized()) return 0
        val raw = BalgramConfigStore.getInt(KEY_EMOJI_GRID_COLS, 0)
        return if (raw == 0) 0 else raw.coerceIn(4, 9)
    }

    @JvmStatic
    fun setEmojiGridCols(cols: Int) = BalgramConfigStore.setInt(KEY_EMOJI_GRID_COLS, if (cols <= 0) 0 else cols.coerceIn(4, 9))

    @JvmStatic
    fun getStickersGridCols(): Int {
        if (!BalgramConfigStore.isInitialized()) return 0
        val raw = BalgramConfigStore.getInt(KEY_STICKERS_GRID_COLS, 0)
        return if (raw == 0) 0 else raw.coerceIn(4, 9)
    }

    @JvmStatic
    fun setStickersGridCols(cols: Int) = BalgramConfigStore.setInt(KEY_STICKERS_GRID_COLS, if (cols <= 0) 0 else cols.coerceIn(4, 9))

    @JvmStatic
    fun getGifsGridCols(): Int {
        if (!BalgramConfigStore.isInitialized()) return 0
        val raw = BalgramConfigStore.getInt(KEY_GIFS_GRID_COLS, 0)
        return if (raw == 0) 0 else raw.coerceIn(2, 5)
    }

    @JvmStatic
    fun setGifsGridCols(cols: Int) = BalgramConfigStore.setInt(KEY_GIFS_GRID_COLS, if (cols <= 0) 0 else cols.coerceIn(2, 5))


    // --- Typed Interface Elements: Classic Side Drawer ---
    @JvmStatic
    fun isDrawerShowProfile(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_DRAWER_SHOW_PROFILE, true) else true

    @JvmStatic
    fun setDrawerShowProfile(value: Boolean) = BalgramConfigStore.setBoolean(KEY_DRAWER_SHOW_PROFILE, value)

    @JvmStatic
    fun isDrawerShowNewGroup(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_DRAWER_SHOW_NEW_GROUP, true) else true

    @JvmStatic
    fun setDrawerShowNewGroup(value: Boolean) = BalgramConfigStore.setBoolean(KEY_DRAWER_SHOW_NEW_GROUP, value)

    @JvmStatic
    fun isDrawerShowContacts(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_DRAWER_SHOW_CONTACTS, true) else true

    @JvmStatic
    fun setDrawerShowContacts(value: Boolean) = BalgramConfigStore.setBoolean(KEY_DRAWER_SHOW_CONTACTS, value)

    @JvmStatic
    fun isDrawerShowCalls(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_DRAWER_SHOW_CALLS, true) else true

    @JvmStatic
    fun setDrawerShowCalls(value: Boolean) = BalgramConfigStore.setBoolean(KEY_DRAWER_SHOW_CALLS, value)

    @JvmStatic
    fun isDrawerShowSaved(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_DRAWER_SHOW_SAVED, true) else true

    @JvmStatic
    fun setDrawerShowSaved(value: Boolean) = BalgramConfigStore.setBoolean(KEY_DRAWER_SHOW_SAVED, value)

    @JvmStatic
    fun isDrawerShowSettings(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_DRAWER_SHOW_SETTINGS, true) else true

    @JvmStatic
    fun setDrawerShowSettings(value: Boolean) = BalgramConfigStore.setBoolean(KEY_DRAWER_SHOW_SETTINGS, value)

    @JvmStatic
    fun isDrawerShowInvite(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_DRAWER_SHOW_INVITE, true) else true

    @JvmStatic
    fun setDrawerShowInvite(value: Boolean) = BalgramConfigStore.setBoolean(KEY_DRAWER_SHOW_INVITE, value)

    @JvmStatic
    fun isDrawerShowFeatures(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_DRAWER_SHOW_FEATURES, true) else true

    @JvmStatic
    fun setDrawerShowFeatures(value: Boolean) = BalgramConfigStore.setBoolean(KEY_DRAWER_SHOW_FEATURES, value)

    @JvmStatic
    fun isDrawerShowBalgram(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_DRAWER_SHOW_BALGRAM, true) else true

    @JvmStatic
    fun setDrawerShowBalgram(value: Boolean) = BalgramConfigStore.setBoolean(KEY_DRAWER_SHOW_BALGRAM, value)

    @JvmStatic
    fun isDrawerShowThemeToggle(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_DRAWER_SHOW_THEME_TOGGLE, true) else true

    @JvmStatic
    fun setDrawerShowThemeToggle(value: Boolean) = BalgramConfigStore.setBoolean(KEY_DRAWER_SHOW_THEME_TOGGLE, value)

    @JvmStatic
    fun isDrawerShowAccountSwitch(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_DRAWER_SHOW_ACCOUNT_SWITCH, true) else true

    @JvmStatic
    fun setDrawerShowAccountSwitch(value: Boolean) = BalgramConfigStore.setBoolean(KEY_DRAWER_SHOW_ACCOUNT_SWITCH, value)


    // --- Typed Interface Elements: Dialogs Three-Dots Menu ---
    @JvmStatic
    fun isMenuAddBalgram(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_MENU_ADD_BALGRAM, false) else false

    @JvmStatic
    fun setMenuAddBalgram(value: Boolean) = BalgramConfigStore.setBoolean(KEY_MENU_ADD_BALGRAM, value)

    @JvmStatic
    fun isMenuAddThemeToggle(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_MENU_ADD_THEME_TOGGLE, false) else false

    @JvmStatic
    fun setMenuAddThemeToggle(value: Boolean) = BalgramConfigStore.setBoolean(KEY_MENU_ADD_THEME_TOGGLE, value)

    @JvmStatic
    fun isMenuAddProxyToggle(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_MENU_ADD_PROXY_TOGGLE, false) else false

    @JvmStatic
    fun setMenuAddProxyToggle(value: Boolean) = BalgramConfigStore.setBoolean(KEY_MENU_ADD_PROXY_TOGGLE, value)

    @JvmStatic
    fun isMenuAddGhostToggle(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_MENU_ADD_GHOST_TOGGLE, false) else false

    @JvmStatic
    fun setMenuAddGhostToggle(value: Boolean) = BalgramConfigStore.setBoolean(KEY_MENU_ADD_GHOST_TOGGLE, value)

    @JvmStatic
    fun isMenuAddSaved(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_MENU_ADD_SAVED, false) else false

    @JvmStatic
    fun setMenuAddSaved(value: Boolean) = BalgramConfigStore.setBoolean(KEY_MENU_ADD_SAVED, value)

    @JvmStatic
    fun isMenuAddReadAll(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_MENU_ADD_READ_ALL, false) else false

    @JvmStatic
    fun setMenuAddReadAll(value: Boolean) = BalgramConfigStore.setBoolean(KEY_MENU_ADD_READ_ALL, value)


    // --- Typed Interface Elements: Chats & Profiles ---
    @JvmStatic
    fun isHideEmptyGroupStickers(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_HIDE_EMPTY_GROUP_STICKERS, false) else false

    @JvmStatic
    fun setHideEmptyGroupStickers(value: Boolean) = BalgramConfigStore.setBoolean(KEY_HIDE_EMPTY_GROUP_STICKERS, value)

    @JvmStatic
    fun isHideSimilarChannels(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_HIDE_SIMILAR_CHANNELS, false) else false

    @JvmStatic
    fun setHideSimilarChannels(value: Boolean) = BalgramConfigStore.setBoolean(KEY_HIDE_SIMILAR_CHANNELS, value)

    @JvmStatic
    fun isHideSimilarBots(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_HIDE_SIMILAR_BOTS, false) else false

    @JvmStatic
    fun setHideSimilarBots(value: Boolean) = BalgramConfigStore.setBoolean(KEY_HIDE_SIMILAR_BOTS, value)

    @JvmStatic
    fun isShowGiftId(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_SHOW_GIFT_ID, true) else true

    @JvmStatic
    fun setShowGiftId(value: Boolean) = BalgramConfigStore.setBoolean(KEY_SHOW_GIFT_ID, value)

    @JvmStatic
    fun isPillStackVerticalScroll(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_PILL_STACK_VERTICAL_SCROLL, true) else true

    @JvmStatic
    fun setPillStackVerticalScroll(value: Boolean) = BalgramConfigStore.setBoolean(KEY_PILL_STACK_VERTICAL_SCROLL, value)

    @JvmStatic
    fun getPillStackPlacement(): BalgramConfig.PillStackPlacement =
        if (BalgramConfigStore.isInitialized()) BalgramConfig.PillStackPlacement.fromKey(BalgramConfigStore.getString(KEY_PILL_STACK_PLACEMENT, BalgramConfig.PillStackPlacement.SEARCH_BAR.key)) else BalgramConfig.PillStackPlacement.SEARCH_BAR

    @JvmStatic
    fun setPillStackPlacement(value: BalgramConfig.PillStackPlacement) = BalgramConfigStore.setString(KEY_PILL_STACK_PLACEMENT, value.key)


    // --- Typed Interface Elements: Built-in Telegram AI ---
    @JvmStatic
    fun isHideAiEditor(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_HIDE_AI_EDITOR, false) else false

    @JvmStatic
    fun setHideAiEditor(value: Boolean) = BalgramConfigStore.setBoolean(KEY_HIDE_AI_EDITOR, value)

    @JvmStatic
    fun isHideAiSummary(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_HIDE_AI_SUMMARY, false) else false

    @JvmStatic
    fun setHideAiSummary(value: Boolean) = BalgramConfigStore.setBoolean(KEY_HIDE_AI_SUMMARY, value)

    @JvmStatic
    fun isHideAiIvSummary(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_HIDE_AI_IV_SUMMARY, false) else false

    @JvmStatic
    fun setHideAiIvSummary(value: Boolean) = BalgramConfigStore.setBoolean(KEY_HIDE_AI_IV_SUMMARY, value)


    // --- Typed Interface Elements: Telegram Premium Elements ---
    @JvmStatic
    fun isHideEmojiStatus(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_HIDE_EMOJI_STATUS, false) else false

    @JvmStatic
    fun setHideEmojiStatus(value: Boolean) = BalgramConfigStore.setBoolean(KEY_HIDE_EMOJI_STATUS, value)

    @JvmStatic
    fun isHideAnimatedAvatars(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_HIDE_ANIMATED_AVATARS, false) else false

    @JvmStatic
    fun setHideAnimatedAvatars(value: Boolean) = BalgramConfigStore.setBoolean(KEY_HIDE_ANIMATED_AVATARS, value)

    @JvmStatic
    fun isHideStarReactions(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_HIDE_STAR_REACTIONS, false) else false

    @JvmStatic
    fun setHideStarReactions(value: Boolean) = BalgramConfigStore.setBoolean(KEY_HIDE_STAR_REACTIONS, value)

    @JvmStatic
    fun isHideStickerEffects(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_HIDE_STICKER_EFFECTS, false) else false

    @JvmStatic
    fun setHideStickerEffects(value: Boolean) = BalgramConfigStore.setBoolean(KEY_HIDE_STICKER_EFFECTS, value)

    @JvmStatic
    fun isHideBoostCounter(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_HIDE_BOOST_COUNTER, false) else false

    @JvmStatic
    fun setHideBoostCounter(value: Boolean) = BalgramConfigStore.setBoolean(KEY_HIDE_BOOST_COUNTER, value)


    // --- Typed Interface Elements: Telegram Settings items (backward-compatible with legacy promo/help flag) ---
    private fun getSettingsHideWithLegacyPromo(key: String): Boolean {
        if (!BalgramConfigStore.isInitialized()) return false
        return if (BalgramConfigStore.contains(key)) BalgramConfigStore.getBoolean(key, false) else BalgramConfigStore.getBoolean(KEY_HIDE_SETTINGS_PROMO_HELP, false)
    }

    @JvmStatic
    fun isHideSettingsPremium(): Boolean = getSettingsHideWithLegacyPromo(KEY_HIDE_SETTINGS_PREMIUM)

    @JvmStatic
    fun setHideSettingsPremium(value: Boolean) = BalgramConfigStore.setBoolean(KEY_HIDE_SETTINGS_PREMIUM, value)

    @JvmStatic
    fun isHideSettingsStarsWallet(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_HIDE_SETTINGS_STARS_WALLET, false) else false

    @JvmStatic
    fun setHideSettingsStarsWallet(value: Boolean) = BalgramConfigStore.setBoolean(KEY_HIDE_SETTINGS_STARS_WALLET, value)

    @JvmStatic
    fun isHideSettingsBusiness(): Boolean = getSettingsHideWithLegacyPromo(KEY_HIDE_SETTINGS_BUSINESS)

    @JvmStatic
    fun setHideSettingsBusiness(value: Boolean) = BalgramConfigStore.setBoolean(KEY_HIDE_SETTINGS_BUSINESS, value)

    @JvmStatic
    fun isHideSettingsGift(): Boolean = getSettingsHideWithLegacyPromo(KEY_HIDE_SETTINGS_GIFT)

    @JvmStatic
    fun setHideSettingsGift(value: Boolean) = BalgramConfigStore.setBoolean(KEY_HIDE_SETTINGS_GIFT, value)

    @JvmStatic
    fun isHideSettingsPower(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_HIDE_SETTINGS_POWER, false) else false

    @JvmStatic
    fun setHideSettingsPower(value: Boolean) = BalgramConfigStore.setBoolean(KEY_HIDE_SETTINGS_POWER, value)

    @JvmStatic
    fun isHideSettingsAskQuestion(): Boolean = getSettingsHideWithLegacyPromo(KEY_HIDE_SETTINGS_ASK_QUESTION)

    @JvmStatic
    fun setHideSettingsAskQuestion(value: Boolean) = BalgramConfigStore.setBoolean(KEY_HIDE_SETTINGS_ASK_QUESTION, value)

    @JvmStatic
    fun isHideSettingsFaq(): Boolean = getSettingsHideWithLegacyPromo(KEY_HIDE_SETTINGS_FAQ)

    @JvmStatic
    fun setHideSettingsFaq(value: Boolean) = BalgramConfigStore.setBoolean(KEY_HIDE_SETTINGS_FAQ, value)

    @JvmStatic
    fun isHideSettingsPrivacyPolicy(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_HIDE_SETTINGS_PRIVACY_POLICY, false) else false

    @JvmStatic
    fun setHideSettingsPrivacyPolicy(value: Boolean) = BalgramConfigStore.setBoolean(KEY_HIDE_SETTINGS_PRIVACY_POLICY, value)

    @JvmStatic
    fun isHideSettingsFeatures(): Boolean = getSettingsHideWithLegacyPromo(KEY_HIDE_SETTINGS_FEATURES)

    @JvmStatic
    fun setHideSettingsFeatures(value: Boolean) = BalgramConfigStore.setBoolean(KEY_HIDE_SETTINGS_FEATURES, value)


    // --- Typed Telegram Sub-Settings Hide getters/setters ---
    @JvmStatic
    fun isHideSubThemeBanners(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_HIDE_SUB_THEME_BANNERS, false) else false

    @JvmStatic
    fun setHideSubThemeBanners(value: Boolean) = BalgramConfigStore.setBoolean(KEY_HIDE_SUB_THEME_BANNERS, value)

    @JvmStatic
    fun isHideSubThemeDuplicates(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_HIDE_SUB_THEME_DUPLICATES, false) else false

    @JvmStatic
    fun setHideSubThemeDuplicates(value: Boolean) = BalgramConfigStore.setBoolean(KEY_HIDE_SUB_THEME_DUPLICATES, value)

    @JvmStatic
    fun isHideSubLangTranslate(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_HIDE_SUB_LANG_TRANSLATE, false) else false

    @JvmStatic
    fun setHideSubLangTranslate(value: Boolean) = BalgramConfigStore.setBoolean(KEY_HIDE_SUB_LANG_TRANSLATE, value)

    @JvmStatic
    fun isHideSubPrivacyPromo(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_HIDE_SUB_PRIVACY_PROMO, false) else false

    @JvmStatic
    fun setHideSubPrivacyPromo(value: Boolean) = BalgramConfigStore.setBoolean(KEY_HIDE_SUB_PRIVACY_PROMO, value)

    @JvmStatic
    fun isHideSubDataProxy(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_HIDE_SUB_DATA_PROXY, false) else false

    @JvmStatic
    fun setHideSubDataProxy(value: Boolean) = BalgramConfigStore.setBoolean(KEY_HIDE_SUB_DATA_PROXY, value)


    // --- Typed Badges getters/setters ---
    @JvmStatic
    fun getBadgesRegistryUrl(): String =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getString(KEY_BADGES_REGISTRY_URL, "").trim() else ""

    @JvmStatic
    fun setBadgesRegistryUrl(url: String) = BalgramConfigStore.setString(KEY_BADGES_REGISTRY_URL, url.trim())

    @JvmStatic
    fun getBadgesLastUpdated(): Long =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getLong(KEY_BADGES_LAST_UPDATED, 0L) else 0L

    @JvmStatic
    fun setBadgesLastUpdated(millis: Long) = BalgramConfigStore.setLong(KEY_BADGES_LAST_UPDATED, millis)

    @JvmStatic
    fun getBadgesLastCheck(): Long =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getLong(KEY_BADGES_LAST_CHECK, 0L) else 0L

    @JvmStatic
    fun setBadgesLastCheck(millis: Long) = BalgramConfigStore.setLong(KEY_BADGES_LAST_CHECK, millis)

    @JvmStatic
    fun getBadgesLastStatus(): String =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getString(KEY_BADGES_LAST_STATUS, "").trim() else ""

    @JvmStatic
    fun setBadgesLastStatus(status: String) = BalgramConfigStore.setString(KEY_BADGES_LAST_STATUS, status.trim())

    @JvmStatic
    fun getBadgesPreviewKey(): String =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getString(KEY_BADGES_PREVIEW_KEY, "").trim() else ""

    @JvmStatic
    fun setBadgesPreviewKey(key: String) = BalgramConfigStore.setString(KEY_BADGES_PREVIEW_KEY, key.trim())

    @JvmStatic
    fun getBadgeParticleLocalOverride(): Int =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getInt(KEY_BADGE_PARTICLE_LOCAL_OVERRIDE, -1) else -1

    @JvmStatic
    fun setBadgeParticleLocalOverride(style: Int) = BalgramConfigStore.setInt(KEY_BADGE_PARTICLE_LOCAL_OVERRIDE, style)

    @JvmStatic
    fun isBetaUpdatesEnabled(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_BETA_UPDATES_ENABLED, false) else false

    @JvmStatic
    fun setBetaUpdatesEnabled(value: Boolean) = BalgramConfigStore.setBoolean(KEY_BETA_UPDATES_ENABLED, value)

    @JvmStatic
    fun getLastCloudBackupMs(): Long =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getLong(KEY_LAST_CLOUD_BACKUP_MS, 0L) else 0L

    @JvmStatic
    fun setLastCloudBackupMs(ms: Long) = BalgramConfigStore.setLong(KEY_LAST_CLOUD_BACKUP_MS, ms)

    @JvmStatic
    fun getLastCloudBackupSize(): Long =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getLong(KEY_LAST_CLOUD_BACKUP_SIZE, 0L) else 0L

    @JvmStatic
    fun setLastCloudBackupSize(bytes: Long) = BalgramConfigStore.setLong(KEY_LAST_CLOUD_BACKUP_SIZE, bytes)

    @JvmStatic
    fun getDialogsHeaderTitle(): BalgramConfig.DialogsHeaderTitle {
        val raw = if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getString(KEY_DIALOGS_HEADER_TITLE, BalgramConfig.DialogsHeaderTitle.TELEGRAM.key) else BalgramConfig.DialogsHeaderTitle.TELEGRAM.key
        return BalgramConfig.DialogsHeaderTitle.fromKey(raw)
    }

    @JvmStatic
    fun setDialogsHeaderTitle(title: BalgramConfig.DialogsHeaderTitle) = BalgramConfigStore.setString(KEY_DIALOGS_HEADER_TITLE, title.key)


    // --- Typed Stage 3.2: Animations & Graphics (item 15) ---
    @JvmStatic
    fun isAnimScreenTransitions(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_ANIM_SCREEN_TRANSITIONS, true) else true

    @JvmStatic
    fun setAnimScreenTransitions(value: Boolean) = BalgramConfigStore.setBoolean(KEY_ANIM_SCREEN_TRANSITIONS, value)

    @JvmStatic
    fun getAnimTransitionType(): BalgramConfig.ScreenTransitionType {
        val raw = if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getString(KEY_ANIM_TRANSITION_TYPE, BalgramConfig.ScreenTransitionType.STANDARD.key) else BalgramConfig.ScreenTransitionType.STANDARD.key
        return BalgramConfig.ScreenTransitionType.fromKey(raw)
    }

    @JvmStatic
    fun setAnimTransitionType(type: BalgramConfig.ScreenTransitionType) = BalgramConfigStore.setString(KEY_ANIM_TRANSITION_TYPE, type.key)

    @JvmStatic
    fun isAnimMessageAppear(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_ANIM_MESSAGE_APPEAR, true) else true

    @JvmStatic
    fun setAnimMessageAppear(value: Boolean) = BalgramConfigStore.setBoolean(KEY_ANIM_MESSAGE_APPEAR, value)

    @JvmStatic
    fun isAnimAutoplayMedia(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_ANIM_AUTOPLAY_MEDIA, true) else true

    @JvmStatic
    fun setAnimAutoplayMedia(value: Boolean) = BalgramConfigStore.setBoolean(KEY_ANIM_AUTOPLAY_MEDIA, value)

    @JvmStatic
    fun isAnimUiBlur(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_ANIM_UI_BLUR, true) else true

    @JvmStatic
    fun setAnimUiBlur(value: Boolean) = BalgramConfigStore.setBoolean(KEY_ANIM_UI_BLUR, value)

    @JvmStatic
    fun isAnimSpringScroll(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_ANIM_SPRING_SCROLL, true) else true

    @JvmStatic
    fun setAnimSpringScroll(value: Boolean) = BalgramConfigStore.setBoolean(KEY_ANIM_SPRING_SCROLL, value)

    @JvmStatic
    fun isAnimSpringPhysics(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_ANIM_SPRING_PHYSICS, false) else false

    @JvmStatic
    fun setAnimSpringPhysics(value: Boolean) = BalgramConfigStore.setBoolean(KEY_ANIM_SPRING_PHYSICS, value)

    @JvmStatic
    fun isEffectDisableMsgReactions(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_EFFECT_DISABLE_MSG_REACTIONS, false) else false

    @JvmStatic
    fun setEffectDisableMsgReactions(value: Boolean) = BalgramConfigStore.setBoolean(KEY_EFFECT_DISABLE_MSG_REACTIONS, value)

    @JvmStatic
    fun isEffectDisableParticles(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_EFFECT_DISABLE_PARTICLES, false) else false

    @JvmStatic
    fun setEffectDisableParticles(value: Boolean) = BalgramConfigStore.setBoolean(KEY_EFFECT_DISABLE_PARTICLES, value)

    @JvmStatic
    fun isEffectDisableAnimatedBg(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_EFFECT_DISABLE_ANIMATED_BG, false) else false

    @JvmStatic
    fun setEffectDisableAnimatedBg(value: Boolean) = BalgramConfigStore.setBoolean(KEY_EFFECT_DISABLE_ANIMATED_BG, value)

    @JvmStatic
    fun isEffectDisableParallax(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_EFFECT_DISABLE_PARALLAX, false) else false

    @JvmStatic
    fun setEffectDisableParallax(value: Boolean) = BalgramConfigStore.setBoolean(KEY_EFFECT_DISABLE_PARALLAX, value)

    @JvmStatic
    fun getAnimSpeedPercent(): Int {
        val raw = if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getInt(KEY_ANIM_SPEED_PERCENT, DEFAULT_ANIM_SPEED_PERCENT) else DEFAULT_ANIM_SPEED_PERCENT
        return when (raw) {
            0, 50, 100, 150 -> raw
            else -> DEFAULT_ANIM_SPEED_PERCENT
        }
    }

    @JvmStatic
    fun setAnimSpeedPercent(percent: Int) {
        val sanitized = when {
            percent <= 0 -> 0
            percent <= 75 -> 50
            percent <= 125 -> 100
            else -> 150
        }
        BalgramConfigStore.setInt(KEY_ANIM_SPEED_PERCENT, sanitized)
    }


    // --- Typed Stage 3.2: Performance Class Override (item 16) ---
    @JvmStatic
    fun getPerfClassOverride(): Int {
        val raw = if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getInt(KEY_PERF_CLASS_OVERRIDE, PERF_CLASS_AUTO) else PERF_CLASS_AUTO
        return when (raw) {
            PERF_CLASS_LOW, PERF_CLASS_AVERAGE, PERF_CLASS_HIGH -> raw
            else -> PERF_CLASS_AUTO
        }
    }

    @JvmStatic
    fun setPerfClassOverride(perfClass: Int) {
        val sanitized = when (perfClass) {
            PERF_CLASS_LOW, PERF_CLASS_AVERAGE, PERF_CLASS_HIGH -> perfClass
            else -> PERF_CLASS_AUTO
        }
        BalgramConfigStore.setInt(KEY_PERF_CLASS_OVERRIDE, sanitized)
    }


    // --- Typed Stage 4: Extra Appearance / Interface Tweaks ---
    @JvmStatic
    fun isUnifiedCornerRadius(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_UNIFIED_CORNER_RADIUS, false) else false

    @JvmStatic
    fun setUnifiedCornerRadius(value: Boolean) = BalgramConfigStore.setBoolean(KEY_UNIFIED_CORNER_RADIUS, value)

    @JvmStatic
    fun isCenterTitle(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_CENTER_TITLE, false) else false

    @JvmStatic
    fun setCenterTitle(value: Boolean) = BalgramConfigStore.setBoolean(KEY_CENTER_TITLE, value)

    @JvmStatic
    fun isHideSearchBar(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_HIDE_SEARCH_BAR, false) else false

    @JvmStatic
    fun setHideSearchBar(value: Boolean) = BalgramConfigStore.setBoolean(KEY_HIDE_SEARCH_BAR, value)

    @JvmStatic
    fun isMiniSenderAvatars(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_MINI_SENDER_AVATARS, false) else false

    @JvmStatic
    fun setMiniSenderAvatars(value: Boolean) = BalgramConfigStore.setBoolean(KEY_MINI_SENDER_AVATARS, value)

    @JvmStatic
    fun getFolderTitlesStyle(): Int =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getInt(KEY_FOLDER_TITLES_STYLE, FOLDER_TITLES_ICON_AND_TEXT).coerceIn(0, 2) else FOLDER_TITLES_ICON_AND_TEXT

    @JvmStatic
    fun setFolderTitlesStyle(style: Int) = BalgramConfigStore.setInt(KEY_FOLDER_TITLES_STYLE, style.coerceIn(0, 2))

    @JvmStatic
    fun isShowFolderCounters(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_SHOW_FOLDER_COUNTERS, true) else true

    @JvmStatic
    fun setShowFolderCounters(value: Boolean) = BalgramConfigStore.setBoolean(KEY_SHOW_FOLDER_COUNTERS, value)

    @JvmStatic
    fun getSectionCornerRadiusDp(): Int =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getInt(KEY_SECTION_CORNER_RADIUS_DP, DEFAULT_SECTION_CORNER_RADIUS_DP).coerceIn(0, 28) else DEFAULT_SECTION_CORNER_RADIUS_DP

    @JvmStatic
    fun setSectionCornerRadiusDp(radiusDp: Int) = BalgramConfigStore.setInt(KEY_SECTION_CORNER_RADIUS_DP, radiusDp.coerceIn(0, 28))

    @JvmStatic
    fun isSystemEmoji(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_SYSTEM_EMOJI, false) else false

    @JvmStatic
    fun setSystemEmoji(value: Boolean) = BalgramConfigStore.setBoolean(KEY_SYSTEM_EMOJI, value)

    @JvmStatic
    fun isPerChatThemes(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_PER_CHAT_THEMES, true) else true

    @JvmStatic
    fun setPerChatThemes(value: Boolean) = BalgramConfigStore.setBoolean(KEY_PER_CHAT_THEMES, value)


    // --- Typed Run B: Wallet Card Customization ---
    @JvmStatic
    fun getWalletCardCustomJson(): String =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getString(KEY_WALLET_CARD_CUSTOM_JSON, "") else ""

    @JvmStatic
    fun setWalletCardCustomJson(json: String) = BalgramConfigStore.setString(KEY_WALLET_CARD_CUSTOM_JSON, json)


    // --- Typed Element Ordering (Dock, Drawer, Dialogs Menu / Header) ---
    private fun normalizeOrder(raw: String, defaults: List<String>): List<String> {
        if (raw.isBlank()) return defaults
        val allowed = defaults.toHashSet()
        val result = ArrayList<String>(defaults.size)
        val seen = HashSet<String>(defaults.size)
        for (part in raw.split(',')) {
            val key = part.trim()
            if (key.isNotEmpty() && allowed.contains(key) && seen.add(key)) {
                result.add(key)
            }
        }
        for (def in defaults) {
            if (seen.add(def)) {
                result.add(def)
            }
        }
        return result
    }

    @JvmStatic
    fun getDockOrderCsv(): String =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getString(KEY_DOCK_ORDER, DEFAULT_DOCK_ORDER.joinToString(","))
        else DEFAULT_DOCK_ORDER.joinToString(",")

    @JvmStatic
    fun getDockOrder(): List<String> = normalizeOrder(getDockOrderCsv(), DEFAULT_DOCK_ORDER)

    @JvmStatic
    fun setDockOrder(keys: List<String>) {
        val norm = normalizeOrder(keys.joinToString(","), DEFAULT_DOCK_ORDER)
        BalgramConfigStore.setString(KEY_DOCK_ORDER, norm.joinToString(","))
    }

    @JvmStatic
    fun resetDockOrder() = BalgramConfigStore.setString(KEY_DOCK_ORDER, DEFAULT_DOCK_ORDER.joinToString(","))

    @JvmStatic
    fun getDrawerOrderCsv(): String =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getString(KEY_DRAWER_ORDER, DEFAULT_DRAWER_ORDER.joinToString(","))
        else DEFAULT_DRAWER_ORDER.joinToString(",")

    @JvmStatic
    fun getDrawerOrder(): List<String> = normalizeOrder(getDrawerOrderCsv(), DEFAULT_DRAWER_ORDER)

    @JvmStatic
    fun setDrawerOrder(keys: List<String>) {
        val norm = normalizeOrder(keys.joinToString(","), DEFAULT_DRAWER_ORDER)
        BalgramConfigStore.setString(KEY_DRAWER_ORDER, norm.joinToString(","))
    }

    @JvmStatic
    fun resetDrawerOrder() = BalgramConfigStore.setString(KEY_DRAWER_ORDER, DEFAULT_DRAWER_ORDER.joinToString(","))

    @JvmStatic
    fun getDialogsMenuOrderCsv(): String =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getString(KEY_DIALOGS_MENU_ORDER, DEFAULT_DIALOGS_MENU_ORDER.joinToString(","))
        else DEFAULT_DIALOGS_MENU_ORDER.joinToString(",")

    @JvmStatic
    fun getDialogsMenuOrder(): List<String> =
        normalizeOrder(getDialogsMenuOrderCsv(), DEFAULT_DIALOGS_MENU_ORDER)

    @JvmStatic
    fun setDialogsMenuOrder(keys: List<String>) {
        val norm = normalizeOrder(keys.joinToString(","), DEFAULT_DIALOGS_MENU_ORDER)
        BalgramConfigStore.setString(KEY_DIALOGS_MENU_ORDER, norm.joinToString(","))
    }

    @JvmStatic
    fun resetDialogsMenuOrder() =
        BalgramConfigStore.setString(KEY_DIALOGS_MENU_ORDER, DEFAULT_DIALOGS_MENU_ORDER.joinToString(","))


    // --- Typed Seasonal & Holiday decorations ---
    @JvmStatic
    fun isSeasonalDecorationsEnabled(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_SEASONAL_DECORATIONS_ENABLED, true) else true

    @JvmStatic
    fun setSeasonalDecorationsEnabled(enabled: Boolean) =
        BalgramConfigStore.setBooleanCommit(KEY_SEASONAL_DECORATIONS_ENABLED, enabled)

    @JvmStatic
    fun hasSeasonalCache(): Boolean =
        BalgramConfigStore.isInitialized() && BalgramConfigStore.contains(KEY_SEASONAL_MODE) && BalgramConfigStore.getString(KEY_SEASONAL_MODE, "").isNotBlank()

    @JvmStatic
    fun getSeasonalMode(): String =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getString(KEY_SEASONAL_MODE, "auto").ifBlank { "auto" } else "auto"

    @JvmStatic
    fun getSeasonalTheme(): String =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getString(KEY_SEASONAL_THEME, "none").ifBlank { "none" } else "none"

    @JvmStatic
    fun getSeasonalResolvedTheme(): String =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getString(KEY_SEASONAL_RESOLVED_THEME, "") else ""

    @JvmStatic
    fun getSeasonalLastSyncMs(): Long =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getLong(KEY_SEASONAL_LAST_SYNC_MS, 0L) else 0L

    @JvmStatic
    fun setSeasonalCache(mode: String, theme: String, resolvedTheme: String, syncTimeMs: Long) {
        if (!BalgramConfigStore.isInitialized()) return
        BalgramConfigStore.requirePrefs().edit()
            .putString(KEY_SEASONAL_MODE, mode.trim().lowercase())
            .putString(KEY_SEASONAL_THEME, theme.trim().lowercase())
            .putString(KEY_SEASONAL_RESOLVED_THEME, resolvedTheme.trim().lowercase())
            .putLong(KEY_SEASONAL_LAST_SYNC_MS, syncTimeMs)
            .commit()
        BalgramConfigStore.notifyChanged(KEY_SEASONAL_RESOLVED_THEME)
    }


    // --- Typed Global Icon Packs ---
    @JvmStatic
    fun getIconPackId(): String =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getString(KEY_ICON_PACK_ID, DEFAULT_ICON_PACK_ID).trim().ifEmpty { DEFAULT_ICON_PACK_ID } else DEFAULT_ICON_PACK_ID

    @JvmStatic
    fun setIconPackId(packId: String) =
        BalgramConfigStore.setStringCommit(KEY_ICON_PACK_ID, packId.trim().lowercase().ifEmpty { DEFAULT_ICON_PACK_ID })

    @JvmStatic
    fun isSeasonalIconsSyncEnabled(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_SEASONAL_ICONS_SYNC, true) else true

    @JvmStatic
    fun setSeasonalIconsSyncEnabled(enabled: Boolean) =
        BalgramConfigStore.setBooleanCommit(KEY_SEASONAL_ICONS_SYNC, enabled)


    // --- Typed Stage 5 Wave 2A: Extended text size reduction ---
    @JvmStatic
    fun isMinFontSizeOverride(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_MIN_FONT_SIZE_OVERRIDE, false) else false

    @JvmStatic
    fun setMinFontSizeOverride(value: Boolean) =
        BalgramConfigStore.setBoolean(KEY_MIN_FONT_SIZE_OVERRIDE, value)

    @JvmStatic
    fun getAppUiFontScale(): Float {
        if (!BalgramConfigStore.isInitialized()) return DEFAULT_APP_UI_FONT_SCALE
        val raw = BalgramConfigStore.getFloat(KEY_APP_UI_FONT_SCALE, DEFAULT_APP_UI_FONT_SCALE)
        return if (raw.isFinite()) raw.coerceIn(MIN_APP_UI_FONT_SCALE, MAX_APP_UI_FONT_SCALE) else DEFAULT_APP_UI_FONT_SCALE
    }

    @JvmStatic
    fun setAppUiFontScale(scale: Float) {
        val sanitized = if (scale.isFinite()) scale.coerceIn(MIN_APP_UI_FONT_SCALE, MAX_APP_UI_FONT_SCALE) else DEFAULT_APP_UI_FONT_SCALE
        BalgramConfigStore.setFloat(KEY_APP_UI_FONT_SCALE, sanitized)
    }


    // --- Typed Stage 5 Wave 2A: Bubble stroke & size scale scaffolding ---
    @JvmStatic
    fun isBubbleStrokeEnabled(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_BUBBLE_STROKE_ENABLED, false) else false

    @JvmStatic
    fun setBubbleStrokeEnabled(value: Boolean) =
        BalgramConfigStore.setBoolean(KEY_BUBBLE_STROKE_ENABLED, value)

    @JvmStatic
    fun getBubbleStrokeWidthDp(): Float {
        if (!BalgramConfigStore.isInitialized()) return DEFAULT_BUBBLE_STROKE_WIDTH_DP
        val raw = BalgramConfigStore.getFloat(KEY_BUBBLE_STROKE_WIDTH_DP, DEFAULT_BUBBLE_STROKE_WIDTH_DP)
        return if (raw.isFinite()) raw.coerceIn(MIN_BUBBLE_STROKE_WIDTH_DP, MAX_BUBBLE_STROKE_WIDTH_DP)
        else DEFAULT_BUBBLE_STROKE_WIDTH_DP
    }

    @JvmStatic
    fun setBubbleStrokeWidthDp(widthDp: Float) {
        val sanitized = if (widthDp.isFinite()) widthDp.coerceIn(MIN_BUBBLE_STROKE_WIDTH_DP, MAX_BUBBLE_STROKE_WIDTH_DP)
        else DEFAULT_BUBBLE_STROKE_WIDTH_DP
        BalgramConfigStore.setFloat(KEY_BUBBLE_STROKE_WIDTH_DP, sanitized)
    }

    @JvmStatic
    fun getBubbleSizeScale(): Float {
        if (!BalgramConfigStore.isInitialized()) return DEFAULT_BUBBLE_SIZE_SCALE
        val raw = BalgramConfigStore.getFloat(KEY_BUBBLE_SIZE_SCALE, DEFAULT_BUBBLE_SIZE_SCALE)
        return if (raw.isFinite()) raw.coerceIn(MIN_BUBBLE_SIZE_SCALE, MAX_BUBBLE_SIZE_SCALE)
        else DEFAULT_BUBBLE_SIZE_SCALE
    }

    @JvmStatic
    fun setBubbleSizeScale(scale: Float) {
        val sanitized = if (scale.isFinite()) scale.coerceIn(MIN_BUBBLE_SIZE_SCALE, MAX_BUBBLE_SIZE_SCALE)
        else DEFAULT_BUBBLE_SIZE_SCALE
        BalgramConfigStore.setFloat(KEY_BUBBLE_SIZE_SCALE, sanitized)
    }

}
