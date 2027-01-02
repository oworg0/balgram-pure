package com.balgram.pure.config

import android.content.Context

/**
 * Backward-compatible configuration facade for balGram Pure.
 * Backed by SharedPreferences "balgram_pure_config", completely isolated from stock Telegram settings.
 *
 * Stage 4 decomposition delegates storage, migration, keys, and typed accessors to domain modules:
 * - [BalgramConfigStore] — SharedPreferences, listeners, DeviceSecureStorage migration & secret helpers
 * - [BalgramProxyConfig] — TgWsProxy & autonomous WebSocket proxy
 * - [BalgramGhostConfig] — Ghost mode, Ayu history saving, DB encryption & retention TTL
 * - [BalgramChatsConfig] — Local pins, message filters, GiD ScamBase, No Referral & message menu
 * - [BalgramThemeConfig] — Theme, appearance, fonts, UI tweaks, dock/drawer, icons & seasonal
 * - [BalgramPlayerConfig] — Advanced music player
 * - [BalgramAiSecurityConfig] — AI services, Speech (STT/TTS), analytics & crashlogs
 * - [BalgramMediaConfig] — Camera, media, downloads, stickers, noise suppression & round flash
 * - [BalgramGeneralConfig] — General settings, smart input/calc, ad hiding & legacy no-ops
 *
 * See `docs/balgram-config-keys.md` for the full key -> module -> default mapping.
 */
object BalgramConfig {
    // --- CORE ---
    const val PREFS_NAME = BalgramConfigStore.PREFS_NAME

    // --- TgWsProxy keys ---
    const val KEY_TGWS_ENABLED = BalgramProxyConfig.KEY_TGWS_ENABLED
    const val KEY_TGWS_AUTO_START = BalgramProxyConfig.KEY_TGWS_AUTO_START
    const val KEY_TGWS_LOCAL_IP = BalgramProxyConfig.KEY_TGWS_LOCAL_IP
    const val KEY_TGWS_LOCAL_PORT = BalgramProxyConfig.KEY_TGWS_LOCAL_PORT
    const val KEY_TGWS_POOL_SIZE = BalgramProxyConfig.KEY_TGWS_POOL_SIZE
    const val KEY_TGWS_WIFI_ROUTE = BalgramProxyConfig.KEY_TGWS_WIFI_ROUTE
    const val KEY_TGWS_MOBILE_ROUTE = BalgramProxyConfig.KEY_TGWS_MOBILE_ROUTE
    const val KEY_TGWS_FALLBACK_ROUTE = BalgramProxyConfig.KEY_TGWS_FALLBACK_ROUTE
    const val KEY_TGWS_TCP_FALLBACK = BalgramProxyConfig.KEY_TGWS_TCP_FALLBACK
    const val KEY_TGWS_CLOUDFLARE_ENABLED = BalgramProxyConfig.KEY_TGWS_CLOUDFLARE_ENABLED
    const val KEY_TGWS_CLOUDFLARE_DOMAINS = BalgramProxyConfig.KEY_TGWS_CLOUDFLARE_DOMAINS
    const val KEY_TGWS_CF_WORKER_URL = BalgramProxyConfig.KEY_TGWS_CF_WORKER_URL
    const val KEY_TGWS_CF_WORKER_PATH = BalgramProxyConfig.KEY_TGWS_CF_WORKER_PATH
    const val KEY_TGWS_CF_WORKER_SECRET = BalgramProxyConfig.KEY_TGWS_CF_WORKER_SECRET
    const val KEY_TGWS_DISABLE_ON_VPN = BalgramProxyConfig.KEY_TGWS_DISABLE_ON_VPN
    const val KEY_TGWS_DISABLE_ON_WIFI = BalgramProxyConfig.KEY_TGWS_DISABLE_ON_WIFI
    const val KEY_TGWS_DISABLE_ON_MOBILE = BalgramProxyConfig.KEY_TGWS_DISABLE_ON_MOBILE
    const val KEY_TGWS_RESTORE_ON_NET_CHANGE = BalgramProxyConfig.KEY_TGWS_RESTORE_ON_NET_CHANGE
    const val KEY_TGWS_LOGGING_ENABLED = BalgramProxyConfig.KEY_TGWS_LOGGING_ENABLED
    const val KEY_TGWS_MAX_LOG_ENTRIES = BalgramProxyConfig.KEY_TGWS_MAX_LOG_ENTRIES

    // --- Autonomous WebSocket proxy keys ---
    const val KEY_WSPROXY_ENABLED = BalgramProxyConfig.KEY_WSPROXY_ENABLED
    const val KEY_WSPROXY_MODE = BalgramProxyConfig.KEY_WSPROXY_MODE
    const val KEY_WSPROXY_CUSTOM_URL = BalgramProxyConfig.KEY_WSPROXY_CUSTOM_URL
    const val WSPROXY_MODE_AUTO = BalgramProxyConfig.WSPROXY_MODE_AUTO
    const val WSPROXY_MODE_CUSTOM = BalgramProxyConfig.WSPROXY_MODE_CUSTOM

    // --- Defaults ---
    const val DEFAULT_LOCAL_IP = BalgramProxyConfig.DEFAULT_LOCAL_IP
    const val DEFAULT_LOCAL_PORT = BalgramProxyConfig.DEFAULT_LOCAL_PORT
    const val DEFAULT_POOL_SIZE = BalgramProxyConfig.DEFAULT_POOL_SIZE
    const val DEFAULT_ROUTE_WIFI = BalgramProxyConfig.DEFAULT_ROUTE_WIFI
    const val DEFAULT_ROUTE_MOBILE = BalgramProxyConfig.DEFAULT_ROUTE_MOBILE
    const val DEFAULT_ROUTE_FALLBACK = BalgramProxyConfig.DEFAULT_ROUTE_FALLBACK
    const val DEFAULT_MAX_LOG_ENTRIES = BalgramProxyConfig.DEFAULT_MAX_LOG_ENTRIES

    // --- Auto-disable bitmask flags (compatible with regram-ref ProxyDisableCondition) ---
    const val DISABLE_FLAG_VPN = BalgramProxyConfig.DISABLE_FLAG_VPN
    const val DISABLE_FLAG_MOBILE = BalgramProxyConfig.DISABLE_FLAG_MOBILE
    const val DISABLE_FLAG_WIFI = BalgramProxyConfig.DISABLE_FLAG_WIFI

    // --- Privacy & History master switch ---
    const val KEY_PRIVACY_ENGINE_ENABLED = BalgramGhostConfig.KEY_PRIVACY_ENGINE_ENABLED
    const val KEY_PRIVACY_SUBSYSTEM_DISABLED = BalgramGhostConfig.KEY_PRIVACY_SUBSYSTEM_DISABLED

    // --- Ghost & History keys ---
    const val KEY_AYU_GHOST_ENABLED = BalgramGhostConfig.KEY_AYU_GHOST_ENABLED
    const val KEY_AYU_GHOST_DONT_READ_MESSAGES = BalgramGhostConfig.KEY_AYU_GHOST_DONT_READ_MESSAGES
    const val KEY_AYU_GHOST_DONT_SEND_TYPING = BalgramGhostConfig.KEY_AYU_GHOST_DONT_SEND_TYPING
    const val KEY_AYU_GHOST_DONT_SEND_ONLINE = BalgramGhostConfig.KEY_AYU_GHOST_DONT_SEND_ONLINE
    const val KEY_AYU_GHOST_DONT_READ_STORIES = BalgramGhostConfig.KEY_AYU_GHOST_DONT_READ_STORIES
    const val KEY_AYU_GHOST_ASK_BEFORE_STORY = BalgramGhostConfig.KEY_AYU_GHOST_ASK_BEFORE_STORY
    const val KEY_AYU_GHOST_MARK_READ_ON_INTERACT = BalgramGhostConfig.KEY_AYU_GHOST_MARK_READ_ON_INTERACT
    const val KEY_AYU_GHOST_SEND_SILENT = BalgramGhostConfig.KEY_AYU_GHOST_SEND_SILENT
    const val KEY_AYU_GHOST_SEND_SILENT_MODE = BalgramGhostConfig.KEY_AYU_GHOST_SEND_SILENT_MODE
    const val KEY_AYU_GHOST_SEND_SCHEDULED = BalgramGhostConfig.KEY_AYU_GHOST_SEND_SCHEDULED
    const val KEY_AYU_GHOST_AUTO_OFFLINE = BalgramGhostConfig.KEY_AYU_GHOST_AUTO_OFFLINE
    const val KEY_AYU_GHOST_LOCKED_MASK = BalgramGhostConfig.KEY_AYU_GHOST_LOCKED_MASK
    const val KEY_AYU_MEDIA_CACHE_LIMIT_MB = BalgramGhostConfig.KEY_AYU_MEDIA_CACHE_LIMIT_MB
    const val SILENT_MODE_NEVER = BalgramGhostConfig.SILENT_MODE_NEVER
    const val SILENT_MODE_GHOST = BalgramGhostConfig.SILENT_MODE_GHOST
    const val SILENT_MODE_ALWAYS = BalgramGhostConfig.SILENT_MODE_ALWAYS
    const val KEY_AYU_SAVE_DELETED = BalgramGhostConfig.KEY_AYU_SAVE_DELETED
    const val KEY_AYU_SAVE_DELETED_PRIVATE = BalgramGhostConfig.KEY_AYU_SAVE_DELETED_PRIVATE
    const val KEY_AYU_SAVE_DELETED_GROUPS = BalgramGhostConfig.KEY_AYU_SAVE_DELETED_GROUPS
    const val KEY_AYU_SAVE_DELETED_CHANNELS = BalgramGhostConfig.KEY_AYU_SAVE_DELETED_CHANNELS
    const val KEY_AYU_SAVE_DELETED_BOT_MESSAGES = BalgramGhostConfig.KEY_AYU_SAVE_DELETED_BOT_MESSAGES
    const val KEY_AYU_SAVE_DELETED_BOT_CHATS = BalgramGhostConfig.KEY_AYU_SAVE_DELETED_BOT_CHATS
    const val KEY_AYU_DELETED_EXCLUDE_MODE = BalgramGhostConfig.KEY_AYU_DELETED_EXCLUDE_MODE
    const val KEY_AYU_DELETED_EXCEPTIONS = BalgramGhostConfig.KEY_AYU_DELETED_EXCEPTIONS
    const val KEY_AYU_SAVE_EDITED = BalgramGhostConfig.KEY_AYU_SAVE_EDITED
    const val KEY_AYU_SAVE_EDITED_PRIVATE = BalgramGhostConfig.KEY_AYU_SAVE_EDITED_PRIVATE
    const val KEY_AYU_SAVE_EDITED_GROUPS = BalgramGhostConfig.KEY_AYU_SAVE_EDITED_GROUPS
    const val KEY_AYU_SAVE_EDITED_CHANNELS = BalgramGhostConfig.KEY_AYU_SAVE_EDITED_CHANNELS
    const val KEY_AYU_SAVE_EDITED_BOT_MESSAGES = BalgramGhostConfig.KEY_AYU_SAVE_EDITED_BOT_MESSAGES
    const val KEY_AYU_SAVE_EDITED_BOT_CHATS = BalgramGhostConfig.KEY_AYU_SAVE_EDITED_BOT_CHATS
    const val KEY_AYU_EDITED_EXCLUDE_MODE = BalgramGhostConfig.KEY_AYU_EDITED_EXCLUDE_MODE
    const val KEY_AYU_EDITED_EXCEPTIONS = BalgramGhostConfig.KEY_AYU_EDITED_EXCEPTIONS
    const val KEY_AYU_SAVE_IN_ARCHIVED = BalgramGhostConfig.KEY_AYU_SAVE_IN_ARCHIVED
    const val KEY_AYU_SAVE_MEDIA_PRIVATE = BalgramGhostConfig.KEY_AYU_SAVE_MEDIA_PRIVATE
    const val KEY_AYU_SAVE_MEDIA_PUBLIC_CHANNELS = BalgramGhostConfig.KEY_AYU_SAVE_MEDIA_PUBLIC_CHANNELS
    const val KEY_AYU_SAVE_MEDIA_PRIVATE_CHANNELS = BalgramGhostConfig.KEY_AYU_SAVE_MEDIA_PRIVATE_CHANNELS
    const val KEY_AYU_SAVE_MEDIA_PUBLIC_GROUPS = BalgramGhostConfig.KEY_AYU_SAVE_MEDIA_PUBLIC_GROUPS
    const val KEY_AYU_SAVE_MEDIA_PRIVATE_GROUPS = BalgramGhostConfig.KEY_AYU_SAVE_MEDIA_PRIVATE_GROUPS
    const val KEY_AYU_REPLY_DELETED_AS_QUOTE = BalgramGhostConfig.KEY_AYU_REPLY_DELETED_AS_QUOTE
    const val KEY_AYU_DELETED_ALPHA = BalgramGhostConfig.KEY_AYU_DELETED_ALPHA
    const val KEY_AYU_DELETED_ICON_INSTEAD_OF_TEXT = BalgramGhostConfig.KEY_AYU_DELETED_ICON_INSTEAD_OF_TEXT
    const val KEY_AYU_DELETED_MARK_STYLE = BalgramGhostConfig.KEY_AYU_DELETED_MARK_STYLE
    const val KEY_AYU_DELETED_MARK_COLOR = BalgramGhostConfig.KEY_AYU_DELETED_MARK_COLOR
    const val KEY_AYU_SAVE_LAST_SEEN = BalgramGhostConfig.KEY_AYU_SAVE_LAST_SEEN
    const val KEY_AYU_SAVE_READ_DATE = BalgramGhostConfig.KEY_AYU_SAVE_READ_DATE
    const val KEY_AYU_BYPASS_NO_FORWARDS = BalgramGhostConfig.KEY_AYU_BYPASS_NO_FORWARDS
    const val KEY_AYU_HIDE_PHONE_NUMBER = BalgramGhostConfig.KEY_AYU_HIDE_PHONE_NUMBER
    const val KEY_AYU_BOT_ACCOUNT = BalgramGhostConfig.KEY_AYU_BOT_ACCOUNT
    const val KEY_AYU_DB_ENCRYPTION_ENABLED = BalgramGhostConfig.KEY_AYU_DB_ENCRYPTION_ENABLED
    const val KEY_AYU_RETENTION_DAYS = BalgramGhostConfig.KEY_AYU_RETENTION_DAYS
    const val KEY_AYU_LAST_PRUNE_MS = BalgramGhostConfig.KEY_AYU_LAST_PRUNE_MS
    const val AYU_MODE_EXCLUDE = BalgramGhostConfig.AYU_MODE_EXCLUDE
    const val AYU_MODE_INCLUDE = BalgramGhostConfig.AYU_MODE_INCLUDE
    const val DEFAULT_AYU_DELETED_ALPHA = BalgramGhostConfig.DEFAULT_AYU_DELETED_ALPHA
    const val DEFAULT_AYU_DELETED_MARK_COLOR = BalgramGhostConfig.DEFAULT_AYU_DELETED_MARK_COLOR
    const val DEFAULT_AYU_BOT_ACCOUNT = BalgramGhostConfig.DEFAULT_AYU_BOT_ACCOUNT
    const val DEFAULT_AYU_RETENTION_DAYS = BalgramGhostConfig.DEFAULT_AYU_RETENTION_DAYS

    // --- Local Pins keys ---
    const val KEY_LOCAL_PINS_ENABLED = BalgramChatsConfig.KEY_LOCAL_PINS_ENABLED
    const val KEY_LOCAL_PINS_BEFORE_SERVER = BalgramChatsConfig.KEY_LOCAL_PINS_BEFORE_SERVER
    const val KEY_LOCAL_PINS_SHOW_ICON = BalgramChatsConfig.KEY_LOCAL_PINS_SHOW_ICON

    // --- Post/Message Filters keys ---
    const val KEY_FILTERS_ENABLED = BalgramChatsConfig.KEY_FILTERS_ENABLED
    const val KEY_FILTERS_ACTION = BalgramChatsConfig.KEY_FILTERS_ACTION
    const val KEY_FILTERS_SCOPE = BalgramChatsConfig.KEY_FILTERS_SCOPE
    const val KEY_FILTERS_HIDE_LINKS = BalgramChatsConfig.KEY_FILTERS_HIDE_LINKS
    const val KEY_FILTERS_HIDE_FORWARDS = BalgramChatsConfig.KEY_FILTERS_HIDE_FORWARDS
    const val KEY_FILTERS_RULES_JSON = BalgramChatsConfig.KEY_FILTERS_RULES_JSON
    const val FILTERS_ACTION_HIDE = BalgramChatsConfig.FILTERS_ACTION_HIDE
    const val FILTERS_ACTION_COLLAPSE = BalgramChatsConfig.FILTERS_ACTION_COLLAPSE
    const val FILTERS_SCOPE_CHANNELS = BalgramChatsConfig.FILTERS_SCOPE_CHANNELS
    const val FILTERS_SCOPE_GROUPS = BalgramChatsConfig.FILTERS_SCOPE_GROUPS
    const val FILTERS_SCOPE_ALL = BalgramChatsConfig.FILTERS_SCOPE_ALL

    // --- GiD ScamBase keys ---
    const val KEY_GID_ENABLED = BalgramChatsConfig.KEY_GID_ENABLED
    const val KEY_GID_CACHE_COUNT = BalgramChatsConfig.KEY_GID_CACHE_COUNT
    const val KEY_GID_LAST_UPDATED = BalgramChatsConfig.KEY_GID_LAST_UPDATED
    const val KEY_GID_SOURCE_URL = BalgramChatsConfig.KEY_GID_SOURCE_URL
    const val KEY_GID_AUTO_UPDATE = BalgramChatsConfig.KEY_GID_AUTO_UPDATE
    const val KEY_GID_LAST_CHECK = BalgramChatsConfig.KEY_GID_LAST_CHECK
    const val KEY_GID_ETAG = BalgramChatsConfig.KEY_GID_ETAG
    const val KEY_GID_LAST_STATUS = BalgramChatsConfig.KEY_GID_LAST_STATUS

    // --- Stage 3: Appearance & Fonts keys ---
    const val KEY_DESIGN_STYLE = BalgramThemeConfig.KEY_DESIGN_STYLE
    const val KEY_PURE_THEME_MODE = BalgramThemeConfig.KEY_PURE_THEME_MODE
    const val KEY_ACCENT_COLOR = BalgramThemeConfig.KEY_ACCENT_COLOR
    const val KEY_FONT_MODE = BalgramThemeConfig.KEY_FONT_MODE
    const val KEY_CUSTOM_FONT_FAMILY = BalgramThemeConfig.KEY_CUSTOM_FONT_FAMILY
    const val KEY_CUSTOM_FONT_SCALE_PERCENT = BalgramThemeConfig.KEY_CUSTOM_FONT_SCALE_PERCENT
    const val KEY_FALLBACK_FONT = BalgramThemeConfig.KEY_FALLBACK_FONT
    const val FALLBACK_FONT_SYSTEM = BalgramThemeConfig.FALLBACK_FONT_SYSTEM
    const val FALLBACK_FONT_BUILTIN = BalgramThemeConfig.FALLBACK_FONT_BUILTIN
    const val KEY_UNIFIED_TG_SETTINGS_STYLE = BalgramThemeConfig.KEY_UNIFIED_TG_SETTINGS_STYLE
    const val KEY_SETTINGS_ICON_STYLE = BalgramThemeConfig.KEY_SETTINGS_ICON_STYLE
    enum class SettingsIconStyle(val key: String, private val titleRu: String, private val titleEn: String) {
        STOCK("stock", "Стоковые цветные", "Stock colored"),
        MINIMAL_ACCENT("minimal_accent", "Минималистичные акцентные", "Minimal accent");

        val title: String get() = com.balgram.pure.i18n.BalgramLocale.tr(titleRu, titleEn)

        companion object {
            @JvmStatic
            fun fromKey(key: String?): SettingsIconStyle =
                values().firstOrNull { it.key == key } ?: MINIMAL_ACCENT
        }
    }
    const val FONT_MODE_BUILTIN = BalgramThemeConfig.FONT_MODE_BUILTIN
    const val FONT_MODE_SYSTEM = BalgramThemeConfig.FONT_MODE_SYSTEM
    const val FONT_MODE_CUSTOM = BalgramThemeConfig.FONT_MODE_CUSTOM

    // --- Stage 3.2: Badges, Dividers, Input BG, Interface Tweaks, Animations & Performance ---
    const val KEY_MINIMAL_BADGES = BalgramThemeConfig.KEY_MINIMAL_BADGES
    const val KEY_DIALOG_DIVIDER_STYLE = BalgramThemeConfig.KEY_DIALOG_DIVIDER_STYLE
    const val KEY_PINNED_CHATS_SEPARATOR = BalgramThemeConfig.KEY_PINNED_CHATS_SEPARATOR
    const val KEY_INPUT_BG_STYLE = BalgramThemeConfig.KEY_INPUT_BG_STYLE
    const val KEY_INPUT_BG_ALPHA = BalgramThemeConfig.KEY_INPUT_BG_ALPHA
    const val KEY_INPUT_BG_RADIUS = BalgramThemeConfig.KEY_INPUT_BG_RADIUS
    const val KEY_INPUT_BG_MEDIA_PATH = BalgramThemeConfig.KEY_INPUT_BG_MEDIA_PATH
    const val KEY_INPUT_BG_MEDIA_IS_VIDEO = BalgramThemeConfig.KEY_INPUT_BG_MEDIA_IS_VIDEO
    const val KEY_INPUT_BG_DIM_PERCENT = BalgramThemeConfig.KEY_INPUT_BG_DIM_PERCENT
    const val KEY_HIDE_STORIES_PANEL = BalgramThemeConfig.KEY_HIDE_STORIES_PANEL
    const val KEY_AVATAR_RADIUS_PERCENT = BalgramThemeConfig.KEY_AVATAR_RADIUS_PERCENT
    const val KEY_COMPACT_CHAT_LIST = BalgramThemeConfig.KEY_COMPACT_CHAT_LIST
    const val KEY_HIDE_FAB_BUTTON = BalgramThemeConfig.KEY_HIDE_FAB_BUTTON
    const val KEY_HIDE_MAIN_CAMERA_BUTTON = BalgramThemeConfig.KEY_HIDE_MAIN_CAMERA_BUTTON
    const val KEY_HIDE_ALL_CHATS_TAB = BalgramThemeConfig.KEY_HIDE_ALL_CHATS_TAB
    const val KEY_HIDE_SETTINGS_PROMO_HELP = BalgramThemeConfig.KEY_HIDE_SETTINGS_PROMO_HELP
    const val KEY_HIDE_GIFT_BUTTON = BalgramThemeConfig.KEY_HIDE_GIFT_BUTTON
    const val KEY_HIDE_CHAT_CALL_BUTTON = BalgramThemeConfig.KEY_HIDE_CHAT_CALL_BUTTON
    const val KEY_ADD_QUICK_BALGRAM_BUTTON = BalgramThemeConfig.KEY_ADD_QUICK_BALGRAM_BUTTON
    const val KEY_ADD_SCROLL_TO_FIRST_BUTTON = BalgramThemeConfig.KEY_ADD_SCROLL_TO_FIRST_BUTTON
    const val KEY_ADD_THEME_TOGGLE_BUTTON = BalgramThemeConfig.KEY_ADD_THEME_TOGGLE_BUTTON
    const val KEY_FAST_COPY_ID_IN_PROFILE = BalgramThemeConfig.KEY_FAST_COPY_ID_IN_PROFILE
    const val KEY_DIALOGS_HEADER_TITLE = BalgramThemeConfig.KEY_DIALOGS_HEADER_TITLE

    // --- Interface Elements keys (Dock, Drawer, Dialogs Menu, AI, Premium, TG Settings) ---
    const val KEY_DOCK_SHOW_CONTACTS = BalgramThemeConfig.KEY_DOCK_SHOW_CONTACTS
    const val KEY_DOCK_SHOW_MUSIC = BalgramThemeConfig.KEY_DOCK_SHOW_MUSIC
    const val KEY_DOCK_SHOW_SAVED = BalgramThemeConfig.KEY_DOCK_SHOW_SAVED
    const val KEY_DOCK_SHOW_CALLS = BalgramThemeConfig.KEY_DOCK_SHOW_CALLS
    const val KEY_DOCK_SHOW_SETTINGS = BalgramThemeConfig.KEY_DOCK_SHOW_SETTINGS
    const val KEY_DOCK_SHOW_PURE = BalgramThemeConfig.KEY_DOCK_SHOW_PURE
    const val KEY_DOCK_SHOW_PROFILE = BalgramThemeConfig.KEY_DOCK_SHOW_PROFILE
    const val KEY_DOCK_ICON_ONLY = BalgramThemeConfig.KEY_DOCK_ICON_ONLY
    const val KEY_DOCK_COMPACT = BalgramThemeConfig.KEY_DOCK_COMPACT
    const val KEY_MINIMAL_PILL_HIDE_DOCK_LABELS = BalgramThemeConfig.KEY_MINIMAL_PILL_HIDE_DOCK_LABELS
    const val KEY_DOCK_KEEP_VISIBLE_ON_SCROLL = BalgramThemeConfig.KEY_DOCK_KEEP_VISIBLE_ON_SCROLL
    const val KEY_DOCK_ORDER = BalgramThemeConfig.KEY_DOCK_ORDER
    const val KEY_EMOJI_GRID_COLS = BalgramThemeConfig.KEY_EMOJI_GRID_COLS
    const val KEY_STICKERS_GRID_COLS = BalgramThemeConfig.KEY_STICKERS_GRID_COLS
    const val KEY_GIFS_GRID_COLS = BalgramThemeConfig.KEY_GIFS_GRID_COLS
    const val KEY_DRAWER_ORDER = BalgramThemeConfig.KEY_DRAWER_ORDER
    const val KEY_DIALOGS_MENU_ORDER = BalgramThemeConfig.KEY_DIALOGS_MENU_ORDER
    val DEFAULT_DOCK_ORDER get() = BalgramThemeConfig.DEFAULT_DOCK_ORDER
    val DEFAULT_DRAWER_ORDER get() = BalgramThemeConfig.DEFAULT_DRAWER_ORDER
    val DEFAULT_DIALOGS_MENU_ORDER get() = BalgramThemeConfig.DEFAULT_DIALOGS_MENU_ORDER

    // --- No Referral keys ---
    const val KEY_NOREF_HIGHLIGHT_ENABLED = BalgramChatsConfig.KEY_NOREF_HIGHLIGHT_ENABLED
    const val KEY_NOREF_HIGHLIGHT_COLOR = BalgramChatsConfig.KEY_NOREF_HIGHLIGHT_COLOR
    const val KEY_NOREF_ASK_ON_OPEN = BalgramChatsConfig.KEY_NOREF_ASK_ON_OPEN
    const val KEY_NOREF_OPEN_BOT_WITHOUT_REF = BalgramChatsConfig.KEY_NOREF_OPEN_BOT_WITHOUT_REF
    const val KEY_NOREF_ONLY_SELECTED_CHATS = BalgramChatsConfig.KEY_NOREF_ONLY_SELECTED_CHATS
    const val KEY_NOREF_CHAT_IDS = BalgramChatsConfig.KEY_NOREF_CHAT_IDS
    const val DEFAULT_NOREF_HIGHLIGHT_COLOR = BalgramChatsConfig.DEFAULT_NOREF_HIGHLIGHT_COLOR

    // --- Seasonal & Holiday decorations keys ---
    const val KEY_SEASONAL_DECORATIONS_ENABLED = BalgramThemeConfig.KEY_SEASONAL_DECORATIONS_ENABLED
    const val KEY_SEASONAL_MODE = BalgramThemeConfig.KEY_SEASONAL_MODE
    const val KEY_SEASONAL_THEME = BalgramThemeConfig.KEY_SEASONAL_THEME
    const val KEY_SEASONAL_RESOLVED_THEME = BalgramThemeConfig.KEY_SEASONAL_RESOLVED_THEME
    const val KEY_SEASONAL_LAST_SYNC_MS = BalgramThemeConfig.KEY_SEASONAL_LAST_SYNC_MS

    // --- Global Icon Packs keys ---
    const val KEY_ICON_PACK_ID = BalgramThemeConfig.KEY_ICON_PACK_ID
    const val KEY_SEASONAL_ICONS_SYNC = BalgramThemeConfig.KEY_SEASONAL_ICONS_SYNC
    const val DEFAULT_ICON_PACK_ID = BalgramThemeConfig.DEFAULT_ICON_PACK_ID
    const val KEY_DRAWER_SHOW_PROFILE = BalgramThemeConfig.KEY_DRAWER_SHOW_PROFILE
    const val KEY_DRAWER_SHOW_NEW_GROUP = BalgramThemeConfig.KEY_DRAWER_SHOW_NEW_GROUP
    const val KEY_DRAWER_SHOW_CONTACTS = BalgramThemeConfig.KEY_DRAWER_SHOW_CONTACTS
    const val KEY_DRAWER_SHOW_CALLS = BalgramThemeConfig.KEY_DRAWER_SHOW_CALLS
    const val KEY_DRAWER_SHOW_SAVED = BalgramThemeConfig.KEY_DRAWER_SHOW_SAVED
    const val KEY_DRAWER_SHOW_SETTINGS = BalgramThemeConfig.KEY_DRAWER_SHOW_SETTINGS
    const val KEY_DRAWER_SHOW_INVITE = BalgramThemeConfig.KEY_DRAWER_SHOW_INVITE
    const val KEY_DRAWER_SHOW_FEATURES = BalgramThemeConfig.KEY_DRAWER_SHOW_FEATURES
    const val KEY_DRAWER_SHOW_BALGRAM = BalgramThemeConfig.KEY_DRAWER_SHOW_BALGRAM
    const val KEY_DRAWER_SHOW_THEME_TOGGLE = BalgramThemeConfig.KEY_DRAWER_SHOW_THEME_TOGGLE
    const val KEY_DRAWER_SHOW_ACCOUNT_SWITCH = BalgramThemeConfig.KEY_DRAWER_SHOW_ACCOUNT_SWITCH
    const val KEY_MENU_ADD_BALGRAM = BalgramThemeConfig.KEY_MENU_ADD_BALGRAM
    const val KEY_MENU_ADD_THEME_TOGGLE = BalgramThemeConfig.KEY_MENU_ADD_THEME_TOGGLE
    const val KEY_MENU_ADD_PROXY_TOGGLE = BalgramThemeConfig.KEY_MENU_ADD_PROXY_TOGGLE
    const val KEY_MENU_ADD_GHOST_TOGGLE = BalgramThemeConfig.KEY_MENU_ADD_GHOST_TOGGLE
    const val KEY_MENU_ADD_SAVED = BalgramThemeConfig.KEY_MENU_ADD_SAVED
    const val KEY_MENU_ADD_READ_ALL = BalgramThemeConfig.KEY_MENU_ADD_READ_ALL
    const val KEY_HIDE_EMPTY_GROUP_STICKERS = BalgramThemeConfig.KEY_HIDE_EMPTY_GROUP_STICKERS
    const val KEY_HIDE_SIMILAR_CHANNELS = BalgramThemeConfig.KEY_HIDE_SIMILAR_CHANNELS
    const val KEY_HIDE_SIMILAR_BOTS = BalgramThemeConfig.KEY_HIDE_SIMILAR_BOTS
    const val KEY_SHOW_GIFT_ID = BalgramThemeConfig.KEY_SHOW_GIFT_ID
    const val KEY_PILL_STACK_VERTICAL_SCROLL = BalgramThemeConfig.KEY_PILL_STACK_VERTICAL_SCROLL
    const val KEY_PILL_STACK_PLACEMENT = BalgramThemeConfig.KEY_PILL_STACK_PLACEMENT
    const val KEY_HIDE_AI_EDITOR = BalgramThemeConfig.KEY_HIDE_AI_EDITOR
    const val KEY_HIDE_AI_SUMMARY = BalgramThemeConfig.KEY_HIDE_AI_SUMMARY
    const val KEY_HIDE_AI_IV_SUMMARY = BalgramThemeConfig.KEY_HIDE_AI_IV_SUMMARY
    const val KEY_HIDE_EMOJI_STATUS = BalgramThemeConfig.KEY_HIDE_EMOJI_STATUS
    const val KEY_HIDE_ANIMATED_AVATARS = BalgramThemeConfig.KEY_HIDE_ANIMATED_AVATARS
    const val KEY_HIDE_STAR_REACTIONS = BalgramThemeConfig.KEY_HIDE_STAR_REACTIONS
    const val KEY_HIDE_STICKER_EFFECTS = BalgramThemeConfig.KEY_HIDE_STICKER_EFFECTS
    const val KEY_HIDE_BOOST_COUNTER = BalgramThemeConfig.KEY_HIDE_BOOST_COUNTER
    const val KEY_HIDE_SETTINGS_PREMIUM = BalgramThemeConfig.KEY_HIDE_SETTINGS_PREMIUM
    const val KEY_HIDE_SETTINGS_STARS_WALLET = BalgramThemeConfig.KEY_HIDE_SETTINGS_STARS_WALLET
    const val KEY_HIDE_SETTINGS_BUSINESS = BalgramThemeConfig.KEY_HIDE_SETTINGS_BUSINESS
    const val KEY_HIDE_SETTINGS_GIFT = BalgramThemeConfig.KEY_HIDE_SETTINGS_GIFT
    const val KEY_HIDE_SETTINGS_POWER = BalgramThemeConfig.KEY_HIDE_SETTINGS_POWER
    const val KEY_HIDE_SETTINGS_ASK_QUESTION = BalgramThemeConfig.KEY_HIDE_SETTINGS_ASK_QUESTION
    const val KEY_HIDE_SETTINGS_FAQ = BalgramThemeConfig.KEY_HIDE_SETTINGS_FAQ
    const val KEY_HIDE_SETTINGS_PRIVACY_POLICY = BalgramThemeConfig.KEY_HIDE_SETTINGS_PRIVACY_POLICY
    const val KEY_HIDE_SETTINGS_FEATURES = BalgramThemeConfig.KEY_HIDE_SETTINGS_FEATURES

    // --- Telegram Sub-Settings Hide keys ---
    const val KEY_HIDE_SUB_THEME_BANNERS = BalgramThemeConfig.KEY_HIDE_SUB_THEME_BANNERS
    const val KEY_HIDE_SUB_THEME_DUPLICATES = BalgramThemeConfig.KEY_HIDE_SUB_THEME_DUPLICATES
    const val KEY_HIDE_SUB_LANG_TRANSLATE = BalgramThemeConfig.KEY_HIDE_SUB_LANG_TRANSLATE
    const val KEY_HIDE_SUB_PRIVACY_PROMO = BalgramThemeConfig.KEY_HIDE_SUB_PRIVACY_PROMO
    const val KEY_HIDE_SUB_DATA_PROXY = BalgramThemeConfig.KEY_HIDE_SUB_DATA_PROXY

    // --- Badges keys ---
    const val KEY_BADGES_REGISTRY_URL = BalgramThemeConfig.KEY_BADGES_REGISTRY_URL
    const val KEY_BADGES_LAST_UPDATED = BalgramThemeConfig.KEY_BADGES_LAST_UPDATED
    const val KEY_BADGES_LAST_CHECK = BalgramThemeConfig.KEY_BADGES_LAST_CHECK
    const val KEY_BADGES_LAST_STATUS = BalgramThemeConfig.KEY_BADGES_LAST_STATUS
    const val KEY_BADGES_PREVIEW_KEY = BalgramThemeConfig.KEY_BADGES_PREVIEW_KEY
    const val KEY_BADGE_PARTICLE_LOCAL_OVERRIDE = BalgramThemeConfig.KEY_BADGE_PARTICLE_LOCAL_OVERRIDE
    const val KEY_BETA_UPDATES_ENABLED = BalgramThemeConfig.KEY_BETA_UPDATES_ENABLED
    const val KEY_LAST_CLOUD_BACKUP_MS = BalgramThemeConfig.KEY_LAST_CLOUD_BACKUP_MS
    const val KEY_LAST_CLOUD_BACKUP_SIZE = BalgramThemeConfig.KEY_LAST_CLOUD_BACKUP_SIZE
    const val KEY_ANIM_SCREEN_TRANSITIONS = BalgramThemeConfig.KEY_ANIM_SCREEN_TRANSITIONS
    const val KEY_ANIM_TRANSITION_TYPE = BalgramThemeConfig.KEY_ANIM_TRANSITION_TYPE
    const val KEY_ANIM_MESSAGE_APPEAR = BalgramThemeConfig.KEY_ANIM_MESSAGE_APPEAR
    const val KEY_ANIM_AUTOPLAY_MEDIA = BalgramThemeConfig.KEY_ANIM_AUTOPLAY_MEDIA
    const val KEY_ANIM_UI_BLUR = BalgramThemeConfig.KEY_ANIM_UI_BLUR
    const val KEY_ANIM_SPRING_SCROLL = BalgramThemeConfig.KEY_ANIM_SPRING_SCROLL
    const val KEY_ANIM_SPRING_PHYSICS = BalgramThemeConfig.KEY_ANIM_SPRING_PHYSICS
    const val KEY_ANIM_SPEED_PERCENT = BalgramThemeConfig.KEY_ANIM_SPEED_PERCENT
    const val KEY_EFFECT_DISABLE_MSG_REACTIONS = BalgramThemeConfig.KEY_EFFECT_DISABLE_MSG_REACTIONS
    const val KEY_EFFECT_DISABLE_PARTICLES = BalgramThemeConfig.KEY_EFFECT_DISABLE_PARTICLES
    const val KEY_EFFECT_DISABLE_ANIMATED_BG = BalgramThemeConfig.KEY_EFFECT_DISABLE_ANIMATED_BG
    const val KEY_EFFECT_DISABLE_PARALLAX = BalgramThemeConfig.KEY_EFFECT_DISABLE_PARALLAX
    const val KEY_PERF_CLASS_OVERRIDE = BalgramThemeConfig.KEY_PERF_CLASS_OVERRIDE
    const val PERF_CLASS_AUTO = BalgramThemeConfig.PERF_CLASS_AUTO
    const val PERF_CLASS_LOW = BalgramThemeConfig.PERF_CLASS_LOW
    const val PERF_CLASS_AVERAGE = BalgramThemeConfig.PERF_CLASS_AVERAGE
    const val PERF_CLASS_HIGH = BalgramThemeConfig.PERF_CLASS_HIGH
    const val DEFAULT_INPUT_BG_ALPHA = BalgramThemeConfig.DEFAULT_INPUT_BG_ALPHA
    const val DEFAULT_INPUT_BG_RADIUS = BalgramThemeConfig.DEFAULT_INPUT_BG_RADIUS
    const val DEFAULT_INPUT_BG_DIM_PERCENT = BalgramThemeConfig.DEFAULT_INPUT_BG_DIM_PERCENT
    const val DEFAULT_AVATAR_RADIUS_PERCENT = BalgramThemeConfig.DEFAULT_AVATAR_RADIUS_PERCENT
    const val DEFAULT_ANIM_SPEED_PERCENT = BalgramThemeConfig.DEFAULT_ANIM_SPEED_PERCENT

    // --- Stage 4: General Settings keys ---
    const val KEY_SHOW_TRANSLATE_BUTTON = BalgramGeneralConfig.KEY_SHOW_TRANSLATE_BUTTON
    const val KEY_TRANSLATE_ENTIRE_CHATS = BalgramGeneralConfig.KEY_TRANSLATE_ENTIRE_CHATS
    const val KEY_TRANSLATE_PROVIDER = BalgramGeneralConfig.KEY_TRANSLATE_PROVIDER
    const val KEY_TRANSLATE_TARGET_LANG = BalgramGeneralConfig.KEY_TRANSLATE_TARGET_LANG
    const val KEY_TRANSLATE_DO_NOT_TRANSLATE = BalgramGeneralConfig.KEY_TRANSLATE_DO_NOT_TRANSLATE
    const val KEY_TRANSLATE_KEEP_FORMATTING = BalgramGeneralConfig.KEY_TRANSLATE_KEEP_FORMATTING

    // --- Smart input & message highlights ---
    const val KEY_SMART_INPUT_ENABLED = BalgramGeneralConfig.KEY_SMART_INPUT_ENABLED
    const val KEY_SMART_HIGHLIGHT_ENABLED = BalgramGeneralConfig.KEY_SMART_HIGHLIGHT_ENABLED
    const val KEY_CALC_MATH_ENABLED = BalgramGeneralConfig.KEY_CALC_MATH_ENABLED
    const val KEY_CALC_CURRENCY_ENABLED = BalgramGeneralConfig.KEY_CALC_CURRENCY_ENABLED
    const val KEY_CALC_UNITS_ENABLED = BalgramGeneralConfig.KEY_CALC_UNITS_ENABLED
    const val KEY_CALC_TIMEZONE_ENABLED = BalgramGeneralConfig.KEY_CALC_TIMEZONE_ENABLED
    const val KEY_CALC_GROUP_THOUSANDS = BalgramGeneralConfig.KEY_CALC_GROUP_THOUSANDS
    const val KEY_CALC_DECIMAL_FORMAT = BalgramGeneralConfig.KEY_CALC_DECIMAL_FORMAT
    const val KEY_CALC_ANGLE_UNIT = BalgramGeneralConfig.KEY_CALC_ANGLE_UNIT
    const val KEY_CALC_DEFAULT_CURRENCY = BalgramGeneralConfig.KEY_CALC_DEFAULT_CURRENCY
    const val KEY_CALC_UNIT_SYSTEM = BalgramGeneralConfig.KEY_CALC_UNIT_SYSTEM
    const val CALC_DECIMAL_AUTO = BalgramGeneralConfig.CALC_DECIMAL_AUTO
    const val CALC_DECIMAL_DOT = BalgramGeneralConfig.CALC_DECIMAL_DOT
    const val CALC_DECIMAL_COMMA = BalgramGeneralConfig.CALC_DECIMAL_COMMA
    const val CALC_ANGLE_DEGREES = BalgramGeneralConfig.CALC_ANGLE_DEGREES
    const val CALC_ANGLE_RADIANS = BalgramGeneralConfig.CALC_ANGLE_RADIANS
    const val CALC_UNITS_AUTO = BalgramGeneralConfig.CALC_UNITS_AUTO
    const val CALC_UNITS_METRIC = BalgramGeneralConfig.CALC_UNITS_METRIC
    const val CALC_UNITS_IMPERIAL = BalgramGeneralConfig.CALC_UNITS_IMPERIAL
    const val KEY_DISABLE_NUMBER_ROUNDING = BalgramGeneralConfig.KEY_DISABLE_NUMBER_ROUNDING
    const val KEY_FORMAT_TIME_WITH_SECONDS = BalgramGeneralConfig.KEY_FORMAT_TIME_WITH_SECONDS
    const val KEY_IN_APP_VIBRATION = BalgramGeneralConfig.KEY_IN_APP_VIBRATION
    const val KEY_DISABLE_NOTIFICATION_DELAY = BalgramGeneralConfig.KEY_DISABLE_NOTIFICATION_DELAY
    const val KEY_ZALGO_FILTER = BalgramGeneralConfig.KEY_ZALGO_FILTER
    const val KEY_DOWNLOAD_SPEED_BOOST = BalgramGeneralConfig.KEY_DOWNLOAD_SPEED_BOOST
    const val KEY_UPLOAD_SPEED_BOOST = BalgramGeneralConfig.KEY_UPLOAD_SPEED_BOOST
    const val KEY_SAVE_FOLDER_NAME = BalgramGeneralConfig.KEY_SAVE_FOLDER_NAME
    const val KEY_RELATIVE_ONLINE_TIME = BalgramGeneralConfig.KEY_RELATIVE_ONLINE_TIME
    const val KEY_DEFAULT_PROFILE_TAB = BalgramGeneralConfig.KEY_DEFAULT_PROFILE_TAB
    const val KEY_SHOW_ID_AND_DC = BalgramGeneralConfig.KEY_SHOW_ID_AND_DC
    const val KEY_HIDE_ARCHIVE = BalgramGeneralConfig.KEY_HIDE_ARCHIVE
    const val KEY_OPEN_ARCHIVE_ON_PULL = BalgramGeneralConfig.KEY_OPEN_ARCHIVE_ON_PULL
    const val KEY_DISABLE_UNARCHIVE_SWIPE = BalgramGeneralConfig.KEY_DISABLE_UNARCHIVE_SWIPE
    const val KEY_CONFIRM_CALLS = BalgramGeneralConfig.KEY_CONFIRM_CALLS
    const val KEY_CONFIRM_SEND_STICKERS = BalgramGeneralConfig.KEY_CONFIRM_SEND_STICKERS
    const val KEY_CONFIRM_SEND_GIFS = BalgramGeneralConfig.KEY_CONFIRM_SEND_GIFS
    const val KEY_CONFIRM_SEND_VOICE_VIDEO = BalgramGeneralConfig.KEY_CONFIRM_SEND_VOICE_VIDEO
    const val KEY_CONFIRM_OPEN_LINKS = BalgramGeneralConfig.KEY_CONFIRM_OPEN_LINKS

    // --- Stage 4: Chats & Media Settings keys ---
    const val KEY_STICKER_SIZE_DP = BalgramMediaConfig.KEY_STICKER_SIZE_DP
    const val KEY_STICKER_SHAPE = BalgramMediaConfig.KEY_STICKER_SHAPE
    const val KEY_STICKER_SHOW_TIME = BalgramMediaConfig.KEY_STICKER_SHOW_TIME
    const val KEY_UNLIMITED_RECENT_STICKERS = BalgramMediaConfig.KEY_UNLIMITED_RECENT_STICKERS
    const val KEY_EMOJI_PANEL_PINCH_ZOOM = BalgramMediaConfig.KEY_EMOJI_PANEL_PINCH_ZOOM
    const val KEY_STICKERS_GRID_COLUMNS = BalgramMediaConfig.KEY_STICKERS_GRID_COLUMNS
    const val KEY_EMOJI_GRID_COLUMNS = BalgramMediaConfig.KEY_EMOJI_GRID_COLUMNS
    const val KEY_GIFS_GRID_COLUMNS = BalgramMediaConfig.KEY_GIFS_GRID_COLUMNS
    const val AUTO_GRID_COLUMNS = BalgramMediaConfig.AUTO_GRID_COLUMNS
    const val MIN_EMOJI_GRID_COLUMNS = BalgramMediaConfig.MIN_EMOJI_GRID_COLUMNS
    const val MAX_EMOJI_GRID_COLUMNS = BalgramMediaConfig.MAX_EMOJI_GRID_COLUMNS
    const val MIN_GIFS_GRID_COLUMNS = BalgramMediaConfig.MIN_GIFS_GRID_COLUMNS
    const val MAX_GIFS_GRID_COLUMNS_FULL = BalgramMediaConfig.MAX_GIFS_GRID_COLUMNS_FULL
    const val KEY_HIDE_REACTIONS = BalgramChatsConfig.KEY_HIDE_REACTIONS
    const val KEY_DOUBLE_TAP_INCOMING = BalgramChatsConfig.KEY_DOUBLE_TAP_INCOMING
    const val KEY_DOUBLE_TAP_OUTGOING = BalgramChatsConfig.KEY_DOUBLE_TAP_OUTGOING
    const val KEY_SWIPE_ACTION = BalgramChatsConfig.KEY_SWIPE_ACTION
    const val KEY_SWIPE_LOOP = BalgramChatsConfig.KEY_SWIPE_LOOP
    const val KEY_SWIPE_REVERSE_SCROLL = BalgramChatsConfig.KEY_SWIPE_REVERSE_SCROLL
    const val KEY_SWIPE_ENABLED_ACTIONS = BalgramChatsConfig.KEY_SWIPE_ENABLED_ACTIONS
    const val KEY_SWIPE_DISABLED_ACTIONS = BalgramChatsConfig.KEY_SWIPE_DISABLED_ACTIONS
    const val KEY_MSG_MENU_STYLE = BalgramChatsConfig.KEY_MSG_MENU_STYLE
    const val KEY_MSG_MENU_LIFT_MESSAGE = BalgramChatsConfig.KEY_MSG_MENU_LIFT_MESSAGE
    const val KEY_MSG_MENU_GROUP_ACTIONS = BalgramChatsConfig.KEY_MSG_MENU_GROUP_ACTIONS
    const val KEY_MSG_MENU_TTS = BalgramChatsConfig.KEY_MSG_MENU_TTS
    const val KEY_MSG_MENU_STT = BalgramChatsConfig.KEY_MSG_MENU_STT
    const val KEY_MSG_MENU_AI = BalgramChatsConfig.KEY_MSG_MENU_AI
    const val KEY_MSG_MENU_TRANSLATE = BalgramChatsConfig.KEY_MSG_MENU_TRANSLATE
    const val KEY_MSG_MENU_PIN = BalgramChatsConfig.KEY_MSG_MENU_PIN
    const val KEY_MSG_MENU_COPY_LINK = BalgramChatsConfig.KEY_MSG_MENU_COPY_LINK
    const val KEY_MSG_MENU_COPY_PHOTO = BalgramMediaConfig.KEY_MSG_MENU_COPY_PHOTO
    const val KEY_MSG_MENU_SAVE = BalgramChatsConfig.KEY_MSG_MENU_SAVE
    const val KEY_MSG_MENU_REPEAT = BalgramChatsConfig.KEY_MSG_MENU_REPEAT
    const val KEY_MSG_MENU_CLEAR = BalgramChatsConfig.KEY_MSG_MENU_CLEAR
    const val KEY_MSG_MENU_HISTORY = BalgramChatsConfig.KEY_MSG_MENU_HISTORY
    const val KEY_MSG_MENU_REPORT = BalgramChatsConfig.KEY_MSG_MENU_REPORT
    const val KEY_MSG_MENU_DETAILS = BalgramChatsConfig.KEY_MSG_MENU_DETAILS
    const val KEY_UNLIMITED_SELECTION = BalgramMediaConfig.KEY_UNLIMITED_SELECTION
    const val KEY_REMOVE_MESSAGE_TAIL = BalgramMediaConfig.KEY_REMOVE_MESSAGE_TAIL
    const val KEY_EDITED_AS_ICON = BalgramMediaConfig.KEY_EDITED_AS_ICON
    const val KEY_SHOW_ONLINE_INDICATOR = BalgramMediaConfig.KEY_SHOW_ONLINE_INDICATOR
    const val KEY_SHOW_FORWARD_COUNT = BalgramChatsConfig.KEY_SHOW_FORWARD_COUNT
    const val KEY_HIDE_SHARE_BUTTON = BalgramMediaConfig.KEY_HIDE_SHARE_BUTTON
    const val KEY_POLL_RESULTS_BEFORE_VOTE = BalgramMediaConfig.KEY_POLL_RESULTS_BEFORE_VOTE
    const val KEY_WIDE_CHANNEL_POSTS = BalgramChatsConfig.KEY_WIDE_CHANNEL_POSTS
    const val KEY_HIDE_KEYBOARD_ON_SCROLL = BalgramMediaConfig.KEY_HIDE_KEYBOARD_ON_SCROLL
    const val KEY_INTERACTIVE_KEYBOARD_SCROLL = BalgramMediaConfig.KEY_INTERACTIVE_KEYBOARD_SCROLL
    const val KEY_QUICK_ADMIN_ACTIONS = BalgramMediaConfig.KEY_QUICK_ADMIN_ACTIONS
    const val KEY_HIDE_GREETING_STICKER = BalgramMediaConfig.KEY_HIDE_GREETING_STICKER
    const val KEY_COMMA_AFTER_MENTION = BalgramMediaConfig.KEY_COMMA_AFTER_MENTION
    const val KEY_HIDE_SEND_AS_BUTTON = BalgramMediaConfig.KEY_HIDE_SEND_AS_BUTTON
    const val KEY_USE_CAMERAX = BalgramMediaConfig.KEY_USE_CAMERAX
    const val KEY_VIDEO_MSG_CAMERA = BalgramMediaConfig.KEY_VIDEO_MSG_CAMERA
    const val KEY_REMEMBER_LAST_CAMERA = BalgramMediaConfig.KEY_REMEMBER_LAST_CAMERA
    const val KEY_SHOW_ZOOM_SLIDER = BalgramMediaConfig.KEY_SHOW_ZOOM_SLIDER
    const val KEY_STATIC_ZOOM = BalgramMediaConfig.KEY_STATIC_ZOOM
    const val KEY_ALWAYS_SEND_HD = BalgramMediaConfig.KEY_ALWAYS_SEND_HD
    const val KEY_HIDE_CAMERA_TILE = BalgramMediaConfig.KEY_HIDE_CAMERA_TILE
    const val KEY_COMPACT_CAMERA_BUTTON = BalgramMediaConfig.KEY_COMPACT_CAMERA_BUTTON
    const val KEY_GIF_SEEKBAR_ENABLED = BalgramMediaConfig.KEY_GIF_SEEKBAR_ENABLED
    const val KEY_DOUBLE_TAP_SEEK_SECONDS = BalgramMediaConfig.KEY_DOUBLE_TAP_SEEK_SECONDS
    const val KEY_PREFER_ORIGINAL_QUALITY = BalgramMediaConfig.KEY_PREFER_ORIGINAL_QUALITY
    const val KEY_PIP_ON_SWIPE = BalgramChatsConfig.KEY_PIP_ON_SWIPE
    const val KEY_DEFAULT_FOLDER_ID = BalgramChatsConfig.KEY_DEFAULT_FOLDER_ID
    const val DEFAULT_FOLDER_ID_ALL = BalgramChatsConfig.DEFAULT_FOLDER_ID_ALL
    const val KEY_MESSAGE_MENU_STYLE = BalgramChatsConfig.KEY_MESSAGE_MENU_STYLE
    const val KEY_MESSAGE_MENU_FOCUS = BalgramChatsConfig.KEY_MESSAGE_MENU_FOCUS
    const val KEY_MESSAGE_MENU_BLUR = BalgramChatsConfig.KEY_MESSAGE_MENU_BLUR
    const val KEY_MESSAGE_MENU_TOP_LAYOUT = BalgramChatsConfig.KEY_MESSAGE_MENU_TOP_LAYOUT
    const val MESSAGE_MENU_STYLE_LIST = BalgramChatsConfig.MESSAGE_MENU_STYLE_LIST
    const val MESSAGE_MENU_STYLE_TILES = BalgramChatsConfig.MESSAGE_MENU_STYLE_TILES
    const val MESSAGE_MENU_STYLE_CAPSULE = BalgramChatsConfig.MESSAGE_MENU_STYLE_CAPSULE
    const val MESSAGE_MENU_TOP_LAYOUT_DEFAULT = BalgramChatsConfig.MESSAGE_MENU_TOP_LAYOUT_DEFAULT
    const val MESSAGE_MENU_TOP_LAYOUT_COMPACT = BalgramChatsConfig.MESSAGE_MENU_TOP_LAYOUT_COMPACT
    const val MESSAGE_MENU_TOP_LAYOUT_EXPANDED = BalgramChatsConfig.MESSAGE_MENU_TOP_LAYOUT_EXPANDED
    const val KEY_CHAT_UNLIMITED_SELECTION = BalgramChatsConfig.KEY_CHAT_UNLIMITED_SELECTION
    const val KEY_SWIPE_MESSAGE_SELECTION = BalgramChatsConfig.KEY_SWIPE_MESSAGE_SELECTION
    const val KEY_EDGE_SCROLL_MAX_MULTIPLIER = BalgramChatsConfig.KEY_EDGE_SCROLL_MAX_MULTIPLIER
    const val DEFAULT_EDGE_SCROLL_MAX_MULTIPLIER = BalgramChatsConfig.DEFAULT_EDGE_SCROLL_MAX_MULTIPLIER
    const val MIN_EDGE_SCROLL_MAX_MULTIPLIER = BalgramChatsConfig.MIN_EDGE_SCROLL_MAX_MULTIPLIER
    const val MAX_EDGE_SCROLL_MAX_MULTIPLIER = BalgramChatsConfig.MAX_EDGE_SCROLL_MAX_MULTIPLIER
    const val KEY_UNMUTE_WITH_VOLUME = BalgramMediaConfig.KEY_UNMUTE_WITH_VOLUME
    const val KEY_VIDEO_AUTO_PAUSE = BalgramMediaConfig.KEY_VIDEO_AUTO_PAUSE
    const val KEY_VIDEO_AUTO_PAUSE_CHAT = BalgramMediaConfig.KEY_VIDEO_AUTO_PAUSE_CHAT
    const val KEY_VIDEO_AUTO_PAUSE_BACKGROUND = BalgramMediaConfig.KEY_VIDEO_AUTO_PAUSE_BACKGROUND
    const val KEY_VIDEO_AUTO_PAUSE_PIP = BalgramMediaConfig.KEY_VIDEO_AUTO_PAUSE_PIP

    // --- Stage 4: Extra Appearance / Interface Tweaks keys ---
    const val KEY_UNIFIED_CORNER_RADIUS = BalgramThemeConfig.KEY_UNIFIED_CORNER_RADIUS
    const val KEY_CENTER_TITLE = BalgramThemeConfig.KEY_CENTER_TITLE
    const val KEY_HIDE_SEARCH_BAR = BalgramThemeConfig.KEY_HIDE_SEARCH_BAR
    const val KEY_MINI_SENDER_AVATARS = BalgramThemeConfig.KEY_MINI_SENDER_AVATARS
    const val KEY_FOLDER_TITLES_STYLE = BalgramThemeConfig.KEY_FOLDER_TITLES_STYLE
    const val KEY_SHOW_FOLDER_COUNTERS = BalgramThemeConfig.KEY_SHOW_FOLDER_COUNTERS
    const val KEY_SECTION_CORNER_RADIUS_DP = BalgramThemeConfig.KEY_SECTION_CORNER_RADIUS_DP
    const val KEY_SYSTEM_EMOJI = BalgramThemeConfig.KEY_SYSTEM_EMOJI
    const val KEY_PER_CHAT_THEMES = BalgramThemeConfig.KEY_PER_CHAT_THEMES

    // --- Stage 5 Wave 2A: Extended text size reduction ---
    const val KEY_MIN_FONT_SIZE_OVERRIDE = BalgramThemeConfig.KEY_MIN_FONT_SIZE_OVERRIDE
    const val KEY_APP_UI_FONT_SCALE = BalgramThemeConfig.KEY_APP_UI_FONT_SCALE
    const val DEFAULT_APP_UI_FONT_SCALE = BalgramThemeConfig.DEFAULT_APP_UI_FONT_SCALE
    const val MIN_APP_UI_FONT_SCALE = BalgramThemeConfig.MIN_APP_UI_FONT_SCALE
    const val MAX_APP_UI_FONT_SCALE = BalgramThemeConfig.MAX_APP_UI_FONT_SCALE

    // --- Stage 5 Wave 2A: Bubble stroke & size scale scaffolding ---
    const val KEY_BUBBLE_STROKE_ENABLED = BalgramThemeConfig.KEY_BUBBLE_STROKE_ENABLED
    const val KEY_BUBBLE_STROKE_WIDTH_DP = BalgramThemeConfig.KEY_BUBBLE_STROKE_WIDTH_DP
    const val KEY_BUBBLE_SIZE_SCALE = BalgramThemeConfig.KEY_BUBBLE_SIZE_SCALE
    const val DEFAULT_BUBBLE_STROKE_WIDTH_DP = BalgramThemeConfig.DEFAULT_BUBBLE_STROKE_WIDTH_DP
    const val MIN_BUBBLE_STROKE_WIDTH_DP = BalgramThemeConfig.MIN_BUBBLE_STROKE_WIDTH_DP
    const val MAX_BUBBLE_STROKE_WIDTH_DP = BalgramThemeConfig.MAX_BUBBLE_STROKE_WIDTH_DP
    const val DEFAULT_BUBBLE_SIZE_SCALE = BalgramThemeConfig.DEFAULT_BUBBLE_SIZE_SCALE
    const val MIN_BUBBLE_SIZE_SCALE = BalgramThemeConfig.MIN_BUBBLE_SIZE_SCALE
    const val MAX_BUBBLE_SIZE_SCALE = BalgramThemeConfig.MAX_BUBBLE_SIZE_SCALE

    // --- Stage 4: Extra Privacy key ---
    const val KEY_HIDE_BOTS_IN_BLOCKED = BalgramAiSecurityConfig.KEY_HIDE_BOTS_IN_BLOCKED

    // --- Independent Ad Hiding key ---
    const val KEY_HIDE_ADS = BalgramGeneralConfig.KEY_HIDE_ADS

    // --- Legacy Local Premium keys (kept strictly for safe backup import no-op) ---
    const val KEY_LOCAL_PREMIUM_ENABLED = BalgramGeneralConfig.KEY_LOCAL_PREMIUM_ENABLED
    const val KEY_LOCAL_PREMIUM_HIDE_ADS = BalgramGeneralConfig.KEY_LOCAL_PREMIUM_HIDE_ADS
    const val KEY_LOCAL_PREMIUM_UNLOCK_ICONS = BalgramGeneralConfig.KEY_LOCAL_PREMIUM_UNLOCK_ICONS
    const val KEY_LOCAL_PREMIUM_EMOJI_STATUS = BalgramGeneralConfig.KEY_LOCAL_PREMIUM_EMOJI_STATUS
    const val KEY_LOCAL_PREMIUM_EMOJI = BalgramGeneralConfig.KEY_LOCAL_PREMIUM_EMOJI
    const val KEY_LOCAL_PREMIUM_HIDE_PROMO = BalgramGeneralConfig.KEY_LOCAL_PREMIUM_HIDE_PROMO
    const val KEY_LOCAL_PREMIUM_REMOVE_UI_LIMITS = BalgramGeneralConfig.KEY_LOCAL_PREMIUM_REMOVE_UI_LIMITS
    const val KEY_LOCAL_PREMIUM_BADGE = BalgramGeneralConfig.KEY_LOCAL_PREMIUM_BADGE
    const val KEY_LOCAL_PREMIUM_STATUS_DOC_ID = BalgramGeneralConfig.KEY_LOCAL_PREMIUM_STATUS_DOC_ID
    const val KEY_LOCAL_PREMIUM_NAME_COLOR_ID = BalgramGeneralConfig.KEY_LOCAL_PREMIUM_NAME_COLOR_ID
    const val KEY_LOCAL_PREMIUM_NAME_EMOJI_ID = BalgramGeneralConfig.KEY_LOCAL_PREMIUM_NAME_EMOJI_ID
    const val KEY_LOCAL_PREMIUM_PROFILE_COLOR_ID = BalgramGeneralConfig.KEY_LOCAL_PREMIUM_PROFILE_COLOR_ID
    const val KEY_LOCAL_PREMIUM_PROFILE_EMOJI_ID = BalgramGeneralConfig.KEY_LOCAL_PREMIUM_PROFILE_EMOJI_ID

    // --- Stage 6: Analytics & Crashlogs keys ---
    const val KEY_ANALYTICS_ENABLED = BalgramAiSecurityConfig.KEY_ANALYTICS_ENABLED
    const val KEY_ANALYTICS_INSTALL_ID = BalgramAiSecurityConfig.KEY_ANALYTICS_INSTALL_ID
    const val KEY_ANALYTICS_LAST_APP_START = BalgramAiSecurityConfig.KEY_ANALYTICS_LAST_APP_START
    const val KEY_ANALYTICS_LAST_SENT_DATE = BalgramAiSecurityConfig.KEY_ANALYTICS_LAST_SENT_DATE
    const val KEY_ANALYTICS_LAST_ATTEMPT_MS = BalgramAiSecurityConfig.KEY_ANALYTICS_LAST_ATTEMPT_MS
    const val KEY_ANALYTICS_LAST_ERROR = BalgramAiSecurityConfig.KEY_ANALYTICS_LAST_ERROR
    const val KEY_ANALYTICS_LAST_SOURCE = BalgramAiSecurityConfig.KEY_ANALYTICS_LAST_SOURCE
    const val KEY_ANALYTICS_LAST_STATUS = BalgramAiSecurityConfig.KEY_ANALYTICS_LAST_STATUS
    const val KEY_CRASH_UPLOAD_ENABLED = BalgramAiSecurityConfig.KEY_CRASH_UPLOAD_ENABLED
    const val KEY_CRASH_LAST_SENT_FILE = BalgramAiSecurityConfig.KEY_CRASH_LAST_SENT_FILE
    const val KEY_TELEMETRY_CONSENT_SHOWN = BalgramAiSecurityConfig.KEY_TELEMETRY_CONSENT_SHOWN

    // --- Microphone Noise Suppression & Round Video Screen Flash ---
    const val KEY_NOISE_SUPPRESSION_ENABLED = BalgramMediaConfig.KEY_NOISE_SUPPRESSION_ENABLED
    const val KEY_NOISE_SUPPRESSION_LEVEL = BalgramMediaConfig.KEY_NOISE_SUPPRESSION_LEVEL
    const val KEY_ROUND_VIDEO_FLASH_ENABLED = BalgramMediaConfig.KEY_ROUND_VIDEO_FLASH_ENABLED
    const val KEY_ROUND_VIDEO_FLASH_COLOR = BalgramMediaConfig.KEY_ROUND_VIDEO_FLASH_COLOR
    const val KEY_ROUND_VIDEO_FLASH_USE_CUSTOM = BalgramMediaConfig.KEY_ROUND_VIDEO_FLASH_USE_CUSTOM
    const val KEY_ROUND_VIDEO_FLASH_CUSTOM_COLOR = BalgramMediaConfig.KEY_ROUND_VIDEO_FLASH_CUSTOM_COLOR
    const val KEY_ROUND_VIDEO_REAR_DEFAULT = BalgramMediaConfig.KEY_ROUND_VIDEO_REAR_DEFAULT
    const val KEY_DISMISSED_NOTICE_IDS = BalgramMediaConfig.KEY_DISMISSED_NOTICE_IDS
    enum class NoiseSuppressionLevel(
        val key: String,
        val strengthPercent: Int,
        private val titleRu: String,
        private val titleEn: String,
        private val subRu: String,
        private val subEn: String
    ) {
        LOW(
            "low", 25,
            "Слабое", "Low",
            "Мягкая фильтрация низкого гула, естественный голос", "Gentle rumble filter, natural voice"
        ),
        MEDIUM(
            "medium", 50,
            "Среднее", "Medium",
            "Сбалансированное подавление фонового шума", "Balanced background noise reduction"
        ),
        STRONG(
            "strong", 75,
            "Сильное", "Strong",
            "Заметно тише паузы и шум улицы/вентилятора", "Quieter pauses, reduces street/fan noise"
        ),
        MAX(
            "max", 100,
            "Максимальное", "Max",
            "Агрессивное подавление шума в шумной обстановке", "Aggressive suppression in loud environments"
        );

        val title: String get() = com.balgram.pure.i18n.BalgramLocale.tr(titleRu, titleEn)
        val subtitle: String get() = com.balgram.pure.i18n.BalgramLocale.tr(subRu, subEn)

        companion object {
            @JvmStatic
            fun fromKey(key: String?): NoiseSuppressionLevel =
                values().firstOrNull { it.key == key } ?: MEDIUM
        }
    }
    enum class RoundVideoFlashColor(
        val key: String,
        private val titleRu: String,
        private val titleEn: String,
        val colorArgb: Int
    ) {
        WHITE("white", "Белый", "White", 0xFFFFFFFF.toInt()),
        WARM("warm", "Тёплый", "Warm", 0xFFFFB74D.toInt()),
        PINK("pink", "Розовый", "Pink", 0xFFFF4D9E.toInt()),
        BLUE("blue", "Голубой", "Blue", 0xFF29B6FF.toInt()),
        VIOLET("violet", "Фиолетовый", "Violet", 0xFFA259FF.toInt()),
        EMERALD("emerald", "Изумрудный", "Emerald", 0xFF1CE89B.toInt());

        val title: String get() = com.balgram.pure.i18n.BalgramLocale.tr(titleRu, titleEn)

        companion object {
            @JvmStatic
            fun fromKey(key: String?): RoundVideoFlashColor =
                values().firstOrNull { it.key == key } ?: WHITE
        }
    }

    // --- Run B: Advanced Music Player keys ---
    const val KEY_PLAYER_ADAPTIVE_BG = BalgramPlayerConfig.KEY_PLAYER_ADAPTIVE_BG
    const val KEY_PLAYER_QUICK_BAR = BalgramPlayerConfig.KEY_PLAYER_QUICK_BAR
    const val KEY_PLAYER_SAVE_LONG_POS = BalgramPlayerConfig.KEY_PLAYER_SAVE_LONG_POS
    const val KEY_PLAYER_LONG_POS_THRESHOLD_MIN = BalgramPlayerConfig.KEY_PLAYER_LONG_POS_THRESHOLD_MIN
    const val KEY_PLAYER_RECAP_TRACKING = BalgramPlayerConfig.KEY_PLAYER_RECAP_TRACKING
    const val KEY_DYNAMIC_MUSIC_PLAYER = BalgramPlayerConfig.KEY_DYNAMIC_MUSIC_PLAYER
    const val KEY_MUSIC_FULLSCREEN_MODE = BalgramPlayerConfig.KEY_MUSIC_FULLSCREEN_MODE
    const val KEY_MUSIC_HIDE_STATUS_BAR = BalgramPlayerConfig.KEY_MUSIC_HIDE_STATUS_BAR
    const val KEY_MUSIC_WORD_BY_WORD_LYRICS = BalgramPlayerConfig.KEY_MUSIC_WORD_BY_WORD_LYRICS
    const val KEY_MUSIC_HQ_COVERS = BalgramPlayerConfig.KEY_MUSIC_HQ_COVERS

    // --- Run B: Wallet Card Customization keys ---
    const val KEY_WALLET_CARD_CUSTOM_JSON = BalgramThemeConfig.KEY_WALLET_CARD_CUSTOM_JSON

    // --- Local Telegram Business keys ---
    const val KEY_LOCAL_BUSINESS_ENABLED = BalgramGeneralConfig.KEY_LOCAL_BUSINESS_ENABLED
    const val KEY_LOCAL_BUSINESS_DATA_JSON = BalgramGeneralConfig.KEY_LOCAL_BUSINESS_DATA_JSON
    const val KEY_LOCAL_BUSINESS_STATE_JSON = BalgramGeneralConfig.KEY_LOCAL_BUSINESS_STATE_JSON

    // --- Stage 5.2: Speech (STT & TTS) keys ---
    const val KEY_STT_ENABLED = BalgramAiSecurityConfig.KEY_STT_ENABLED
    const val KEY_STT_ENGINE = BalgramAiSecurityConfig.KEY_STT_ENGINE
    const val KEY_STT_GROQ_API_KEY = BalgramAiSecurityConfig.KEY_STT_GROQ_API_KEY
    const val KEY_STT_GROQ_MODEL = BalgramAiSecurityConfig.KEY_STT_GROQ_MODEL
    const val KEY_STT_LANGUAGE = BalgramAiSecurityConfig.KEY_STT_LANGUAGE
    const val KEY_STT_LOCAL_MODEL_PATH = BalgramAiSecurityConfig.KEY_STT_LOCAL_MODEL_PATH
    const val KEY_STT_LOCAL_MODEL_NAME = BalgramAiSecurityConfig.KEY_STT_LOCAL_MODEL_NAME
    const val KEY_TTS_ENABLED = BalgramAiSecurityConfig.KEY_TTS_ENABLED
    const val KEY_TTS_VOICE_NAME = BalgramAiSecurityConfig.KEY_TTS_VOICE_NAME
    const val KEY_TTS_SPEECH_RATE_PERCENT = BalgramAiSecurityConfig.KEY_TTS_SPEECH_RATE_PERCENT
    const val KEY_TTS_PITCH_PERCENT = BalgramAiSecurityConfig.KEY_TTS_PITCH_PERCENT
    const val DEFAULT_TTS_RATE_PERCENT = BalgramAiSecurityConfig.DEFAULT_TTS_RATE_PERCENT
    const val DEFAULT_TTS_PITCH_PERCENT = BalgramAiSecurityConfig.DEFAULT_TTS_PITCH_PERCENT
    enum class SttEngine(val key: String, private val titleRu: String, private val titleEn: String, private val subRu: String, private val subEn: String) {
        GROQ("groq", "Groq Whisper API", "Groq Whisper API", "Быстрая облачная расшифровка через Whisper", "Fast cloud transcription via Whisper"),
        LOCAL("local", "Локальный движок", "Local engine", "Системный распознаватель / локальная модель .bin", "System recognizer / local .bin model");

        val title: String get() = com.balgram.pure.i18n.BalgramLocale.tr(titleRu, titleEn)
        val subtitle: String get() = com.balgram.pure.i18n.BalgramLocale.tr(subRu, subEn)

        companion object {
            @JvmStatic
            fun fromKey(key: String?): SttEngine =
                values().firstOrNull { it.key == key } ?: GROQ
        }
    }
    enum class SttGroqModel(val id: String, val title: String) {
        TURBO("whisper-large-v3-turbo", "whisper-large-v3-turbo"),
        V3("whisper-large-v3", "whisper-large-v3");

        companion object {
            @JvmStatic
            fun fromId(id: String?): SttGroqModel =
                values().firstOrNull { it.id == id } ?: TURBO
        }
    }
    enum class SttLanguage(val code: String, private val titleRu: String, private val titleEn: String) {
        AUTO("auto", "Авто", "Auto"),
        RU("ru", "Русский", "Russian"),
        EN("en", "Английский", "English");

        val title: String get() = com.balgram.pure.i18n.BalgramLocale.tr(titleRu, titleEn)

        companion object {
            @JvmStatic
            fun fromCode(code: String?): SttLanguage =
                values().firstOrNull { it.code == code } ?: AUTO
        }
    }
    enum class ScreenTransitionType(val key: String, private val titleRu: String, private val titleEn: String, private val subRu: String, private val subEn: String) {
        STANDARD("standard", "Стандартный", "Standard", "Классический переход Telegram", "Classic Telegram transition"),
        IOS("ios", "iOS", "iOS", "Плавный сдвиг с параллаксом", "Smooth slide with parallax"),
        FADE("fade", "Растворение", "Fade", "Мягкое появление и затухание", "Soft fade in and out"),
        SCALE("scale", "Масштабирование", "Scale", "Плавное увеличение и растворение", "Smooth zoom and fade"),
        SLIDE_UP("slide_up", "Выезд снизу", "Slide up", "Подъём экрана снизу вверх", "Rises smoothly from the bottom"),
        NONE("none", "Без анимации", "None", "Мгновенная смена экранов", "Instant screen switch");

        val title: String get() = com.balgram.pure.i18n.BalgramLocale.tr(titleRu, titleEn)
        val subtitle: String get() = com.balgram.pure.i18n.BalgramLocale.tr(subRu, subEn)

        companion object {
            @JvmStatic
            fun fromKey(key: String?): ScreenTransitionType =
                values().firstOrNull { it.key == key } ?: STANDARD
        }
    }

    // --- Stage 5.1: AI Services keys ---
    const val KEY_AI_ENABLED = BalgramAiSecurityConfig.KEY_AI_ENABLED
    const val KEY_AI_PROVIDER = BalgramAiSecurityConfig.KEY_AI_PROVIDER
    const val KEY_AI_PRESET = BalgramAiSecurityConfig.KEY_AI_PRESET
    const val KEY_AI_BASE_URL = BalgramAiSecurityConfig.KEY_AI_BASE_URL
    const val KEY_AI_API_KEY = BalgramAiSecurityConfig.KEY_AI_API_KEY
    const val KEY_AI_MODEL = BalgramAiSecurityConfig.KEY_AI_MODEL
    const val KEY_AI_SYSTEM_PROMPT = BalgramAiSecurityConfig.KEY_AI_SYSTEM_PROMPT
    const val KEY_AI_TEMPERATURE_PERCENT = BalgramAiSecurityConfig.KEY_AI_TEMPERATURE_PERCENT
    const val KEY_AI_SERVICES_JSON = BalgramAiSecurityConfig.KEY_AI_SERVICES_JSON
    const val KEY_AI_ACTIVE_SERVICE_ID = BalgramAiSecurityConfig.KEY_AI_ACTIVE_SERVICE_ID
    const val KEY_AI_AUTO_RETRY_PARAMS = BalgramAiSecurityConfig.KEY_AI_AUTO_RETRY_PARAMS
    const val KEY_AI_ROLES_JSON = BalgramAiSecurityConfig.KEY_AI_ROLES_JSON
    const val KEY_AI_ACTIVE_ROLE_ID = BalgramAiSecurityConfig.KEY_AI_ACTIVE_ROLE_ID
    const val KEY_AI_HISTORY_LIMIT = BalgramAiSecurityConfig.KEY_AI_HISTORY_LIMIT
    const val KEY_AI_TG_EDITOR_ENABLED = BalgramAiSecurityConfig.KEY_AI_TG_EDITOR_ENABLED
    const val KEY_AI_TG_SUMMARY_ENABLED = BalgramAiSecurityConfig.KEY_AI_TG_SUMMARY_ENABLED
    const val KEY_AI_STREAMING = BalgramAiSecurityConfig.KEY_AI_STREAMING
    const val KEY_AI_RESPONSE_ONLY = BalgramAiSecurityConfig.KEY_AI_RESPONSE_ONLY
    const val KEY_AI_REPLY_AS_QUOTE = BalgramAiSecurityConfig.KEY_AI_REPLY_AS_QUOTE
    const val DEFAULT_AI_SYSTEM_PROMPT = BalgramAiSecurityConfig.DEFAULT_AI_SYSTEM_PROMPT
    const val DEFAULT_AI_TEMPERATURE_PERCENT = BalgramAiSecurityConfig.DEFAULT_AI_TEMPERATURE_PERCENT
    enum class AiProvider(val key: String, private val titleRu: String, private val titleEn: String) {
        OPENAI_COMPAT("openai_compat", "OpenAI-совместимый API", "OpenAI-compatible API"),
        GEMINI("gemini", "Google Gemini API", "Google Gemini API");

        val title: String get() = com.balgram.pure.i18n.BalgramLocale.tr(titleRu, titleEn)

        companion object {
            @JvmStatic
            fun fromKey(key: String?): AiProvider =
                values().firstOrNull { it.key == key } ?: OPENAI_COMPAT
        }
    }
    enum class AiPreset(
        val key: String,
        private val titleRu: String,
        private val titleEn: String,
        val provider: AiProvider,
        val defaultBaseUrl: String,
        val defaultModel: String,
        val suggestedModels: List<String>
    ) {
        OPENAI(
            "openai", "OpenAI", "OpenAI", AiProvider.OPENAI_COMPAT,
            "https://api.openai.com/v1", "gpt-4o-mini",
            listOf("gpt-4o-mini", "gpt-4o", "gpt-4.1-mini", "gpt-4.1")
        ),
        GROQ(
            "groq", "Groq", "Groq", AiProvider.OPENAI_COMPAT,
            "https://api.groq.com/openai/v1", "llama-3.3-70b-versatile",
            listOf("llama-3.3-70b-versatile", "llama-3.1-8b-instant", "qwen/qwen3-32b")
        ),
        OPENROUTER(
            "openrouter", "OpenRouter", "OpenRouter", AiProvider.OPENAI_COMPAT,
            "https://openrouter.ai/api/v1", "openai/gpt-4o-mini",
            listOf("openai/gpt-4o-mini", "google/gemini-2.5-flash", "deepseek/deepseek-chat-v3-0324:free")
        ),
        DEEPSEEK(
            "deepseek", "DeepSeek", "DeepSeek", AiProvider.OPENAI_COMPAT,
            "https://api.deepseek.com/v1", "deepseek-chat",
            listOf("deepseek-chat", "deepseek-reasoner")
        ),
        OLLAMA(
            "ollama", "Ollama (локально)", "Ollama (local)", AiProvider.OPENAI_COMPAT,
            "http://127.0.0.1:11434/v1", "llama3.2",
            listOf("llama3.2", "qwen2.5:7b", "gemma3:4b")
        ),
        CUSTOM(
            "custom", "Свой URL", "Custom URL", AiProvider.OPENAI_COMPAT,
            "", "gpt-4o-mini",
            listOf("gpt-4o-mini", "gpt-4o")
        ),
        GEMINI(
            "gemini", "Google Gemini", "Google Gemini", AiProvider.GEMINI,
            "https://generativelanguage.googleapis.com/v1beta", "gemini-2.5-flash",
            listOf("gemini-2.5-flash", "gemini-2.5-pro", "gemini-2.0-flash")
        );

        val title: String get() = com.balgram.pure.i18n.BalgramLocale.tr(titleRu, titleEn)

        companion object {
            @JvmStatic
            fun fromKey(key: String?): AiPreset =
                values().firstOrNull { it.key == key } ?: OPENAI
        }
    }
    const val DEFAULT_SAVE_FOLDER_NAME = BalgramMediaConfig.DEFAULT_SAVE_FOLDER_NAME
    const val DEFAULT_STICKER_SIZE_DP = BalgramMediaConfig.DEFAULT_STICKER_SIZE_DP
    const val DEFAULT_DOUBLE_TAP_SEEK_SECONDS = BalgramMediaConfig.DEFAULT_DOUBLE_TAP_SEEK_SECONDS
    const val DEFAULT_SECTION_CORNER_RADIUS_DP = BalgramThemeConfig.DEFAULT_SECTION_CORNER_RADIUS_DP
    const val SPEED_BOOST_OFF = BalgramMediaConfig.SPEED_BOOST_OFF
    const val SPEED_BOOST_FAST = BalgramMediaConfig.SPEED_BOOST_FAST
    const val SPEED_BOOST_ULTRA = BalgramMediaConfig.SPEED_BOOST_ULTRA
    const val ID_DC_OFF = BalgramGeneralConfig.ID_DC_OFF
    const val ID_DC_TELEGRAM_API = BalgramGeneralConfig.ID_DC_TELEGRAM_API
    const val ID_DC_BOT_API = BalgramGeneralConfig.ID_DC_BOT_API
    const val STICKER_SHAPE_DEFAULT = BalgramMediaConfig.STICKER_SHAPE_DEFAULT
    const val STICKER_SHAPE_ROUNDED = BalgramMediaConfig.STICKER_SHAPE_ROUNDED
    const val STICKER_SHAPE_MESSAGE = BalgramMediaConfig.STICKER_SHAPE_MESSAGE
    const val FOLDER_TITLES_ICON_AND_TEXT = BalgramThemeConfig.FOLDER_TITLES_ICON_AND_TEXT
    const val FOLDER_TITLES_TEXT_ONLY = BalgramThemeConfig.FOLDER_TITLES_TEXT_ONLY
    const val FOLDER_TITLES_ICON_ONLY = BalgramThemeConfig.FOLDER_TITLES_ICON_ONLY
    enum class TranslateProvider(val key: String, private val titleRu: String, private val titleEn: String) {
        TELEGRAM("telegram", "Telegram", "Telegram"),
        GOOGLE("google", "Google", "Google"),
        YANDEX("yandex", "Яндекс", "Yandex"),
        DEEPL("deepl", "DeepL", "DeepL");

        val title: String get() = com.balgram.pure.i18n.BalgramLocale.tr(titleRu, titleEn)

        companion object {
            @JvmStatic
            fun fromKey(key: String?): TranslateProvider =
                values().firstOrNull { it.key == key } ?: TELEGRAM
        }
    }
    enum class ProfileTab(val index: Int, private val titleRu: String, private val titleEn: String) {
        MEDIA(0, "Медиа", "Media"),
        FILES(1, "Файлы", "Files"),
        VOICE(2, "Голосовые", "Voice"),
        LINKS(3, "Ссылки", "Links"),
        MUSIC(4, "Музыка", "Music"),
        GIFS(5, "GIF", "GIFs"),
        GIFTS(6, "Подарки", "Gifts");

        val title: String get() = com.balgram.pure.i18n.BalgramLocale.tr(titleRu, titleEn)

        companion object {
            @JvmStatic
            fun fromIndex(index: Int): ProfileTab =
                values().firstOrNull { it.index == index } ?: MEDIA
        }
    }
    enum class DeletedMarkStyle(val key: String, private val titleRu: String, private val titleEn: String) {
        TRASH("trash", "Корзина", "Trash"),
        CROSS("cross", "Крестик", "Cross"),
        GHOST("ghost", "Призрак", "Ghost"),
        EYE("eye", "Глаз", "Eye"),
        TEXT("text", "Текст «удалено»", "Text “deleted”"),
        NONE("none", "Без иконки", "No icon");

        val title: String get() = com.balgram.pure.i18n.BalgramLocale.tr(titleRu, titleEn)

        companion object {
            @JvmStatic
            fun fromKey(key: String?): DeletedMarkStyle =
                values().firstOrNull { it.key == key } ?: TEXT
        }
    }
    enum class MessageMenuStyle(val key: String, private val titleRu: String, private val titleEn: String) {
        GLASS("glass", "Стекло", "Glass"),
        CLASSIC("classic", "Обычный", "Default"),
        COMPACT("compact", "Компактный", "Compact");

        val title: String get() = com.balgram.pure.i18n.BalgramLocale.tr(titleRu, titleEn)

        companion object {
            @JvmStatic
            fun fromKey(key: String?): MessageMenuStyle =
                values().firstOrNull { it.key == key } ?: GLASS
        }
    }
    enum class DoubleTapAction(val key: String, private val titleRu: String, private val titleEn: String) {
        NONE("none", "Отключить", "Disabled"),
        REACTION("reaction", "Реакции", "Reaction"),
        REPLY("reply", "Ответить", "Reply"),
        COPY("copy", "Копировать", "Copy"),
        FORWARD("forward", "Переслать", "Forward"),
        SAVE("save", "Сохранить", "Save"),
        REPEAT("repeat", "Повторить", "Repeat"),
        DELETE("delete", "Удалить", "Delete"),
        TRANSLATE("translate", "Перевести", "Translate");

        val title: String get() = com.balgram.pure.i18n.BalgramLocale.tr(titleRu, titleEn)

        companion object {
            @JvmStatic
            fun fromKey(key: String?): DoubleTapAction =
                when (key) {
                    "edit" -> REPLY
                    else -> values().firstOrNull { it.key == key } ?: REACTION
                }
        }
    }
    enum class SwipeAction(val key: String, private val titleRu: String, private val titleEn: String) {
        REPLY("reply", "Ответить", "Reply"),
        REACTION("reaction", "Быстрая реакция", "Quick reaction"),
        COPY("copy", "Копировать", "Copy"),
        FORWARD("forward", "Переслать", "Forward"),
        EDIT("edit", "Изменить", "Edit"),
        SAVE("save", "Сохранить", "Save"),
        REPEAT("repeat", "Повторить", "Repeat"),
        DELETE("delete", "Удалить", "Delete"),
        TRANSLATE("translate", "Перевести", "Translate");

        val title: String get() = com.balgram.pure.i18n.BalgramLocale.tr(titleRu, titleEn)

        companion object {
            @JvmStatic
            fun fromKey(key: String?): SwipeAction =
                values().firstOrNull { it.key == key } ?: REPLY
        }
    }
    const val DEFAULT_SWIPE_ENABLED = BalgramGeneralConfig.DEFAULT_SWIPE_ENABLED
    const val DEFAULT_SWIPE_DISABLED = BalgramGeneralConfig.DEFAULT_SWIPE_DISABLED
    enum class VideoMsgCamera(val key: String, private val titleRu: String, private val titleEn: String) {
        FRONT("front", "Фронтальная", "Front"),
        BACK("back", "Основная", "Back"),
        REMEMBER("remember", "Последняя", "Remember last");

        val title: String get() = com.balgram.pure.i18n.BalgramLocale.tr(titleRu, titleEn)

        companion object {
            @JvmStatic
            fun fromKey(key: String?): VideoMsgCamera =
                values().firstOrNull { it.key == key } ?: FRONT
        }
    }
    enum class DialogDividerStyle(val key: String, private val titleRu: String, private val titleEn: String, private val subRu: String, private val subEn: String) {
        DEFAULT("default", "По умолчанию", "Default", "Как в выбранном режиме дизайна", "Follows active design style"),
        NONE("none", "Без разделителей", "None", "Чистый список без линий и зазоров", "Clean list without lines or gaps"),
        THIN_LINE("thin_line", "Тонкая линия", "Thin line", "Аккуратная линия между чатами", "Subtle hairline between chats"),
        SPACING("spacing", "Отступ между чатами", "Card spacing", "Карточки с мягким вертикальным отступом", "Cards with soft vertical gaps");

        val title: String get() = com.balgram.pure.i18n.BalgramLocale.tr(titleRu, titleEn)
        val subtitle: String get() = com.balgram.pure.i18n.BalgramLocale.tr(subRu, subEn)

        companion object {
            @JvmStatic
            fun fromKey(key: String?): DialogDividerStyle =
                values().firstOrNull { it.key == key } ?: DEFAULT
        }
    }
    enum class InputBgStyle(val key: String, private val titleRu: String, private val titleEn: String, private val subRu: String, private val subEn: String) {
        STOCK("stock", "Стоковый", "Stock", "Стандартный фон выбранного режима", "Default surface for active style"),
        FROSTED("frosted", "Полупрозрачный / матовый", "Frosted matte", "Мягкая матовая подложка под тему", "Soft matte backdrop matching theme"),
        CONTRAST("contrast", "Контрастный", "High contrast", "Плотная выделенная капсула ввода", "Solid accented input capsule"),
        TRANSPARENT("transparent", "Прозрачный", "Transparent", "Минимальная заметность поля ввода", "Minimal visible input backdrop"),
        CUSTOM_MEDIA("custom_media", "Своё фото или видео", "Custom photo or video", "Фото или зацикленное видео без звука", "Photo or muted looping video");

        val title: String get() = com.balgram.pure.i18n.BalgramLocale.tr(titleRu, titleEn)
        val subtitle: String get() = com.balgram.pure.i18n.BalgramLocale.tr(subRu, subEn)

        companion object {
            @JvmStatic
            fun fromKey(key: String?): InputBgStyle =
                values().firstOrNull { it.key == key } ?: STOCK
        }
    }
    enum class DialogsHeaderTitle(val key: String, private val titleRu: String, private val titleEn: String) {
        TELEGRAM("telegram", "Telegram", "Telegram"),
        ACCOUNT_NAME("account_name", "Имя аккаунта", "Account name"),
        BALGRAM_PURE("balgram_pure", "balGram Pure", "balGram Pure");

        val title: String get() = com.balgram.pure.i18n.BalgramLocale.tr(titleRu, titleEn)

        companion object {
            @JvmStatic
            fun fromKey(key: String?): DialogsHeaderTitle =
                values().firstOrNull { it.key == key } ?: TELEGRAM
        }
    }
    enum class DesignStyle(val key: String, val title: String, private val subRu: String, private val subEn: String) {
        CLASSIC("classic", "Classic", "Стоковый внешний вид Telegram", "Stock Telegram appearance"),
        OLD_CLASSIC("old_classic", "Old Classic", "Классическая геометрия, плотные строки и разделители", "Classic geometry, dense rows, and dividers"),
        MINIMAL_PILL("minimal_pill", "Minimal Pill", "Пилюли, матовые поверхности и мягкие отступы", "Pills, matte surfaces, and soft spacing");

        val subtitle: String get() = com.balgram.pure.i18n.BalgramLocale.tr(subRu, subEn)

        companion object {
            @JvmStatic
            fun fromKey(key: String?): DesignStyle =
                values().firstOrNull { it.key == key } ?: CLASSIC
        }
    }
    enum class PureThemeMode(val key: String, private val titleRu: String, private val titleEn: String, private val subRu: String, private val subEn: String) {
        SYSTEM("system", "Системная", "System", "Текущая тема Telegram без подмены палитры", "Current Telegram theme without palette override"),
        BLACK("black", "Тёмная", "Black", "Глубокий чёрный фон и матовые тёмные поверхности", "Deep black background and matte dark surfaces"),
        WHITE("white", "Светлая", "White", "Светлый минималистичный интерфейс и чистый контраст", "Minimal light interface with crisp contrast"),
        EMERALD("emerald", "Изумрудная", "Emerald", "Изумрудная палитра (День и Ночь)", "Emerald palette (Day & Night)");

        val title: String get() = com.balgram.pure.i18n.BalgramLocale.tr(titleRu, titleEn)
        val subtitle: String get() = com.balgram.pure.i18n.BalgramLocale.tr(subRu, subEn)

        companion object {
            @JvmStatic
            fun fromKey(key: String?): PureThemeMode =
                values().firstOrNull { it.key == key } ?: SYSTEM
        }
    }
    enum class PillStackPlacement(val key: String, private val titleRu: String, private val titleEn: String) {
        SEARCH_BAR("search_bar", "В строке поиска", "In search bar"),
        HEADER("header", "В заголовке (справа)", "In header (right)");

        val title: String get() = com.balgram.pure.i18n.BalgramLocale.tr(titleRu, titleEn)

        companion object {
            @JvmStatic
            fun fromKey(key: String?): PillStackPlacement =
                entries.firstOrNull { it.key == key } ?: SEARCH_BAR
        }
    }
    const val DEFAULT_GID_URL = BalgramChatsConfig.DEFAULT_GID_URL
    fun interface Listener {
        fun onConfigChanged(key: String)
    }
    @JvmStatic
    fun init(context: Context) = BalgramConfigStore.init(context)
    @JvmStatic
    fun ensureInitialized() = BalgramConfigStore.ensureInitialized()
    @JvmStatic
    fun isInitialized(): Boolean = BalgramConfigStore.isInitialized()
    @JvmStatic
    fun addListener(listener: Listener) = BalgramConfigStore.addListener(listener)
    @JvmStatic
    fun removeListener(listener: Listener) = BalgramConfigStore.removeListener(listener)

    // --- Generic helpers ---
    @JvmStatic
    fun getBoolean(key: String, defaultValue: Boolean = false): Boolean = BalgramConfigStore.getBoolean(key, defaultValue)
    @JvmStatic
    fun setBoolean(key: String, value: Boolean) = BalgramConfigStore.setBoolean(key, value)
    @JvmStatic
    fun setBooleanCommit(key: String, value: Boolean) = BalgramConfigStore.setBooleanCommit(key, value)
    @JvmStatic
    fun getInt(key: String, defaultValue: Int = 0): Int = BalgramConfigStore.getInt(key, defaultValue)
    @JvmStatic
    fun setInt(key: String, value: Int) = BalgramConfigStore.setInt(key, value)
    @JvmStatic
    fun getLong(key: String, defaultValue: Long = 0L): Long = BalgramConfigStore.getLong(key, defaultValue)
    @JvmStatic
    fun setLong(key: String, value: Long) = BalgramConfigStore.setLong(key, value)
    @JvmStatic
    fun getString(key: String, defaultValue: String = ""): String = BalgramConfigStore.getString(key, defaultValue)
    @JvmStatic
    fun setString(key: String, value: String?) = BalgramConfigStore.setString(key, value)
    @JvmStatic
    fun setStringCommit(key: String, value: String?) = BalgramConfigStore.setStringCommit(key, value)
    @JvmStatic
    fun remove(key: String) = BalgramConfigStore.remove(key)
    @JvmStatic
    fun contains(key: String): Boolean = BalgramConfigStore.contains(key)

    // --- Typed TgWsProxy getters/setters ---
    @JvmStatic
    fun isTgWsEnabled(): Boolean = BalgramProxyConfig.isTgWsEnabled()
    @JvmStatic
    fun setTgWsEnabled(value: Boolean) = BalgramProxyConfig.setTgWsEnabled(value)
    @JvmStatic
    fun isTgWsAutoStart(): Boolean = BalgramProxyConfig.isTgWsAutoStart()
    @JvmStatic
    fun setTgWsAutoStart(value: Boolean) = BalgramProxyConfig.setTgWsAutoStart(value)
    @JvmStatic
    fun getTgWsLocalIp(): String = BalgramProxyConfig.getTgWsLocalIp()
    @JvmStatic
    fun setTgWsLocalIp(value: String) = BalgramProxyConfig.setTgWsLocalIp(value)
    @JvmStatic
    fun getTgWsLocalPort(): Int = BalgramProxyConfig.getTgWsLocalPort()
    @JvmStatic
    fun setTgWsLocalPort(value: Int) = BalgramProxyConfig.setTgWsLocalPort(value)
    @JvmStatic
    fun getTgWsPoolSize(): Int = BalgramProxyConfig.getTgWsPoolSize()
    @JvmStatic
    fun setTgWsPoolSize(value: Int) = BalgramProxyConfig.setTgWsPoolSize(value)
    @JvmStatic
    fun getTgWsWifiRoute(): String = BalgramProxyConfig.getTgWsWifiRoute()
    @JvmStatic
    fun setTgWsWifiRoute(value: String) = BalgramProxyConfig.setTgWsWifiRoute(value)
    @JvmStatic
    fun getTgWsMobileRoute(): String = BalgramProxyConfig.getTgWsMobileRoute()
    @JvmStatic
    fun setTgWsMobileRoute(value: String) = BalgramProxyConfig.setTgWsMobileRoute(value)
    @JvmStatic
    fun getTgWsFallbackRoute(): String = BalgramProxyConfig.getTgWsFallbackRoute()
    @JvmStatic
    fun setTgWsFallbackRoute(value: String) = BalgramProxyConfig.setTgWsFallbackRoute(value)
    @JvmStatic
    fun isTgWsTcpFallback(): Boolean = BalgramProxyConfig.isTgWsTcpFallback()
    @JvmStatic
    fun setTgWsTcpFallback(value: Boolean) = BalgramProxyConfig.setTgWsTcpFallback(value)
    @JvmStatic
    fun isTgWsCloudflareEnabled(): Boolean = BalgramProxyConfig.isTgWsCloudflareEnabled()
    @JvmStatic
    fun setTgWsCloudflareEnabled(value: Boolean) = BalgramProxyConfig.setTgWsCloudflareEnabled(value)
    @JvmStatic
    fun getTgWsCloudflareDomains(): String = BalgramProxyConfig.getTgWsCloudflareDomains()
    @JvmStatic
    fun setTgWsCloudflareDomains(value: String) = BalgramProxyConfig.setTgWsCloudflareDomains(value)
    @JvmStatic
    fun getTgWsCfWorkerUrl(): String = BalgramProxyConfig.getTgWsCfWorkerUrl()
    @JvmStatic
    fun setTgWsCfWorkerUrl(value: String) = BalgramProxyConfig.setTgWsCfWorkerUrl(value)
    @JvmStatic
    fun getTgWsCfWorkerPath(): String = BalgramProxyConfig.getTgWsCfWorkerPath()
    @JvmStatic
    fun setTgWsCfWorkerPath(value: String) = BalgramProxyConfig.setTgWsCfWorkerPath(value)
    @JvmStatic
    fun getTgWsCfWorkerSecret(): String = BalgramProxyConfig.getTgWsCfWorkerSecret()
    @JvmStatic
    fun setTgWsCfWorkerSecret(value: String) = BalgramProxyConfig.setTgWsCfWorkerSecret(value)
    @JvmStatic
    fun isTgWsDisableOnVpn(): Boolean = BalgramProxyConfig.isTgWsDisableOnVpn()
    @JvmStatic
    fun setTgWsDisableOnVpn(value: Boolean) = BalgramProxyConfig.setTgWsDisableOnVpn(value)
    @JvmStatic
    fun isTgWsDisableOnWifi(): Boolean = BalgramProxyConfig.isTgWsDisableOnWifi()
    @JvmStatic
    fun setTgWsDisableOnWifi(value: Boolean) = BalgramProxyConfig.setTgWsDisableOnWifi(value)
    @JvmStatic
    fun isTgWsDisableOnMobile(): Boolean = BalgramProxyConfig.isTgWsDisableOnMobile()
    @JvmStatic
    fun setTgWsDisableOnMobile(value: Boolean) = BalgramProxyConfig.setTgWsDisableOnMobile(value)
    @JvmStatic
    fun isTgWsRestoreOnNetChange(): Boolean = BalgramProxyConfig.isTgWsRestoreOnNetChange()
    @JvmStatic
    fun setTgWsRestoreOnNetChange(value: Boolean) = BalgramProxyConfig.setTgWsRestoreOnNetChange(value)
    @JvmStatic
    fun getAutoDisableMask(): Int = BalgramProxyConfig.getAutoDisableMask()
    @JvmStatic
    fun isTgWsLoggingEnabled(): Boolean = BalgramProxyConfig.isTgWsLoggingEnabled()
    @JvmStatic
    fun setTgWsLoggingEnabled(value: Boolean) = BalgramProxyConfig.setTgWsLoggingEnabled(value)
    @JvmStatic
    fun getTgWsMaxLogEntries(): Int = BalgramProxyConfig.getTgWsMaxLogEntries()
    @JvmStatic
    fun setTgWsMaxLogEntries(value: Int) = BalgramProxyConfig.setTgWsMaxLogEntries(value)

    // --- Typed Autonomous WebSocket proxy getters/setters ---
    @JvmStatic
    fun isWsProxyEnabled(): Boolean = BalgramProxyConfig.isWsProxyEnabled()
    @JvmStatic
    fun setWsProxyEnabled(value: Boolean) = BalgramProxyConfig.setWsProxyEnabled(value)
    @JvmStatic
    fun getWsProxyMode(): String = BalgramProxyConfig.getWsProxyMode()
    @JvmStatic
    fun setWsProxyMode(value: String) = BalgramProxyConfig.setWsProxyMode(value)
    @JvmStatic
    fun getWsProxyCustomUrl(): String = BalgramProxyConfig.getWsProxyCustomUrl()
    @JvmStatic
    fun setWsProxyCustomUrl(value: String) = BalgramProxyConfig.setWsProxyCustomUrl(value)

    // --- Privacy & History master switch ---
    @JvmStatic
    fun isPrivacySubsystemDisabled(): Boolean = BalgramGhostConfig.isPrivacySubsystemDisabled()
    @JvmStatic
    fun setPrivacySubsystemDisabled(value: Boolean) = BalgramGhostConfig.setPrivacySubsystemDisabled(value)
    @JvmStatic
    fun isPrivacyEngineEnabled(): Boolean = BalgramGhostConfig.isPrivacyEngineEnabled()
    @JvmStatic
    fun setPrivacyEngineEnabled(value: Boolean) = BalgramGhostConfig.setPrivacyEngineEnabled(value)

    // --- Typed Ghost & History getters/setters ---
    @JvmStatic
    fun isAyuGhostEnabled(): Boolean = BalgramGhostConfig.isAyuGhostEnabled()
    @JvmStatic
    fun setAyuGhostEnabled(value: Boolean) = BalgramGhostConfig.setAyuGhostEnabled(value)
    @JvmStatic
    fun isAyuGhostDontReadMessages(): Boolean = BalgramGhostConfig.isAyuGhostDontReadMessages()
    @JvmStatic
    fun setAyuGhostDontReadMessages(value: Boolean) = BalgramGhostConfig.setAyuGhostDontReadMessages(value)
    @JvmStatic
    fun isAyuGhostDontSendTyping(): Boolean = BalgramGhostConfig.isAyuGhostDontSendTyping()
    @JvmStatic
    fun setAyuGhostDontSendTyping(value: Boolean) = BalgramGhostConfig.setAyuGhostDontSendTyping(value)
    @JvmStatic
    fun isAyuGhostDontSendOnline(): Boolean = BalgramGhostConfig.isAyuGhostDontSendOnline()
    @JvmStatic
    fun setAyuGhostDontSendOnline(value: Boolean) = BalgramGhostConfig.setAyuGhostDontSendOnline(value)
    @JvmStatic
    fun isAyuGhostDontReadStories(): Boolean = BalgramGhostConfig.isAyuGhostDontReadStories()
    @JvmStatic
    fun setAyuGhostDontReadStories(value: Boolean) = BalgramGhostConfig.setAyuGhostDontReadStories(value)
    @JvmStatic
    fun isAyuGhostAskBeforeStory(): Boolean = BalgramGhostConfig.isAyuGhostAskBeforeStory()
    @JvmStatic
    fun setAyuGhostAskBeforeStory(value: Boolean) = BalgramGhostConfig.setAyuGhostAskBeforeStory(value)
    @JvmStatic
    fun isAyuGhostMarkReadOnInteract(): Boolean = BalgramGhostConfig.isAyuGhostMarkReadOnInteract()
    @JvmStatic
    fun setAyuGhostMarkReadOnInteract(value: Boolean) = BalgramGhostConfig.setAyuGhostMarkReadOnInteract(value)
    @JvmStatic
    fun isAyuGhostSendSilent(): Boolean = BalgramGhostConfig.isAyuGhostSendSilent()
    @JvmStatic
    fun setAyuGhostSendSilent(value: Boolean) = BalgramGhostConfig.setAyuGhostSendSilent(value)
    @JvmStatic
    fun getAyuGhostSilentMode(): Int = BalgramGhostConfig.getAyuGhostSilentMode()
    @JvmStatic
    fun setAyuGhostSilentMode(mode: Int) = BalgramGhostConfig.setAyuGhostSilentMode(mode)
    @JvmStatic
    fun isAyuGhostSendScheduled(): Boolean = BalgramGhostConfig.isAyuGhostSendScheduled()
    @JvmStatic
    fun setAyuGhostSendScheduled(value: Boolean) = BalgramGhostConfig.setAyuGhostSendScheduled(value)
    @JvmStatic
    fun isAyuGhostAutoOffline(): Boolean = BalgramGhostConfig.isAyuGhostAutoOffline()
    @JvmStatic
    fun setAyuGhostAutoOffline(value: Boolean) = BalgramGhostConfig.setAyuGhostAutoOffline(value)
    @JvmStatic
    fun getAyuGhostLockedMask(): Int = BalgramGhostConfig.getAyuGhostLockedMask()
    @JvmStatic
    fun setAyuGhostLockedMask(mask: Int) = BalgramGhostConfig.setAyuGhostLockedMask(mask)
    @JvmStatic
    fun isAyuGhostOptionLocked(bit: Int): Boolean = BalgramGhostConfig.isAyuGhostOptionLocked(bit)
    @JvmStatic
    fun toggleAyuGhostOptionLocked(bit: Int): Boolean = BalgramGhostConfig.toggleAyuGhostOptionLocked(bit)
    @JvmStatic
    fun getAyuMediaCacheLimitMb(): Int = BalgramGhostConfig.getAyuMediaCacheLimitMb()
    @JvmStatic
    fun setAyuMediaCacheLimitMb(mb: Int) = BalgramGhostConfig.setAyuMediaCacheLimitMb(mb)
    // Message history
    @JvmStatic
    fun isAyuSaveDeleted(): Boolean = BalgramGhostConfig.isAyuSaveDeleted()
    @JvmStatic
    fun setAyuSaveDeleted(value: Boolean) = BalgramGhostConfig.setAyuSaveDeleted(value)
    @JvmStatic
    fun isAyuSaveDeletedPrivate(): Boolean = BalgramGhostConfig.isAyuSaveDeletedPrivate()
    @JvmStatic
    fun setAyuSaveDeletedPrivate(value: Boolean) = BalgramGhostConfig.setAyuSaveDeletedPrivate(value)
    @JvmStatic
    fun isAyuSaveDeletedGroups(): Boolean = BalgramGhostConfig.isAyuSaveDeletedGroups()
    @JvmStatic
    fun setAyuSaveDeletedGroups(value: Boolean) = BalgramGhostConfig.setAyuSaveDeletedGroups(value)
    @JvmStatic
    fun isAyuSaveDeletedChannels(): Boolean = BalgramGhostConfig.isAyuSaveDeletedChannels()
    @JvmStatic
    fun setAyuSaveDeletedChannels(value: Boolean) = BalgramGhostConfig.setAyuSaveDeletedChannels(value)
    @JvmStatic
    fun isAyuSaveDeletedBotMessages(): Boolean = BalgramGhostConfig.isAyuSaveDeletedBotMessages()
    @JvmStatic
    fun setAyuSaveDeletedBotMessages(value: Boolean) = BalgramGhostConfig.setAyuSaveDeletedBotMessages(value)
    @JvmStatic
    fun isAyuSaveDeletedBotChats(): Boolean = BalgramGhostConfig.isAyuSaveDeletedBotChats()
    @JvmStatic
    fun setAyuSaveDeletedBotChats(value: Boolean) = BalgramGhostConfig.setAyuSaveDeletedBotChats(value)
    @JvmStatic
    fun getAyuDeletedExcludeMode(): Int = BalgramGhostConfig.getAyuDeletedExcludeMode()
    @JvmStatic
    fun setAyuDeletedExcludeMode(mode: Int) = BalgramGhostConfig.setAyuDeletedExcludeMode(mode)
    @JvmStatic
    fun isAyuSaveEdited(): Boolean = BalgramGhostConfig.isAyuSaveEdited()
    @JvmStatic
    fun setAyuSaveEdited(value: Boolean) = BalgramGhostConfig.setAyuSaveEdited(value)
    @JvmStatic
    fun isAyuSaveEditedPrivate(): Boolean = BalgramGhostConfig.isAyuSaveEditedPrivate()
    @JvmStatic
    fun setAyuSaveEditedPrivate(value: Boolean) = BalgramGhostConfig.setAyuSaveEditedPrivate(value)
    @JvmStatic
    fun isAyuSaveEditedGroups(): Boolean = BalgramGhostConfig.isAyuSaveEditedGroups()
    @JvmStatic
    fun setAyuSaveEditedGroups(value: Boolean) = BalgramGhostConfig.setAyuSaveEditedGroups(value)
    @JvmStatic
    fun isAyuSaveEditedChannels(): Boolean = BalgramGhostConfig.isAyuSaveEditedChannels()
    @JvmStatic
    fun setAyuSaveEditedChannels(value: Boolean) = BalgramGhostConfig.setAyuSaveEditedChannels(value)
    @JvmStatic
    fun isAyuSaveEditedBotMessages(): Boolean = BalgramGhostConfig.isAyuSaveEditedBotMessages()
    @JvmStatic
    fun setAyuSaveEditedBotMessages(value: Boolean) = BalgramGhostConfig.setAyuSaveEditedBotMessages(value)
    @JvmStatic
    fun isAyuSaveEditedBotChats(): Boolean = BalgramGhostConfig.isAyuSaveEditedBotChats()
    @JvmStatic
    fun setAyuSaveEditedBotChats(value: Boolean) = BalgramGhostConfig.setAyuSaveEditedBotChats(value)
    @JvmStatic
    fun getAyuEditedExcludeMode(): Int = BalgramGhostConfig.getAyuEditedExcludeMode()
    @JvmStatic
    fun setAyuEditedExcludeMode(mode: Int) = BalgramGhostConfig.setAyuEditedExcludeMode(mode)
    @JvmStatic
    fun isAyuSaveInArchived(): Boolean = BalgramGhostConfig.isAyuSaveInArchived()
    @JvmStatic
    fun setAyuSaveInArchived(value: Boolean) = BalgramGhostConfig.setAyuSaveInArchived(value)
    // Media saving
    @JvmStatic
    fun isAyuSaveMediaPrivate(): Boolean = BalgramGhostConfig.isAyuSaveMediaPrivate()
    @JvmStatic
    fun setAyuSaveMediaPrivate(value: Boolean) = BalgramGhostConfig.setAyuSaveMediaPrivate(value)
    @JvmStatic
    fun isAyuSaveMediaPublicChannels(): Boolean = BalgramGhostConfig.isAyuSaveMediaPublicChannels()
    @JvmStatic
    fun setAyuSaveMediaPublicChannels(value: Boolean) = BalgramGhostConfig.setAyuSaveMediaPublicChannels(value)
    @JvmStatic
    fun isAyuSaveMediaPrivateChannels(): Boolean = BalgramGhostConfig.isAyuSaveMediaPrivateChannels()
    @JvmStatic
    fun setAyuSaveMediaPrivateChannels(value: Boolean) = BalgramGhostConfig.setAyuSaveMediaPrivateChannels(value)
    @JvmStatic
    fun isAyuSaveMediaPublicGroups(): Boolean = BalgramGhostConfig.isAyuSaveMediaPublicGroups()
    @JvmStatic
    fun setAyuSaveMediaPublicGroups(value: Boolean) = BalgramGhostConfig.setAyuSaveMediaPublicGroups(value)
    @JvmStatic
    fun isAyuSaveMediaPrivateGroups(): Boolean = BalgramGhostConfig.isAyuSaveMediaPrivateGroups()
    @JvmStatic
    fun setAyuSaveMediaPrivateGroups(value: Boolean) = BalgramGhostConfig.setAyuSaveMediaPrivateGroups(value)
    @JvmStatic
    fun getAyuDeletedExceptions(): Set<Long> = BalgramGhostConfig.getAyuDeletedExceptions()
    @JvmStatic
    fun setAyuDeletedExceptions(ids: Set<Long>) = BalgramGhostConfig.setAyuDeletedExceptions(ids)
    @JvmStatic
    fun getAyuEditedExceptions(): Set<Long> = BalgramGhostConfig.getAyuEditedExceptions()
    @JvmStatic
    fun setAyuEditedExceptions(ids: Set<Long>) = BalgramGhostConfig.setAyuEditedExceptions(ids)
    // Deleted appearance
    @JvmStatic
    fun isAyuReplyDeletedAsQuote(): Boolean = BalgramGhostConfig.isAyuReplyDeletedAsQuote()
    @JvmStatic
    fun setAyuReplyDeletedAsQuote(value: Boolean) = BalgramGhostConfig.setAyuReplyDeletedAsQuote(value)
    @JvmStatic
    fun getAyuDeletedAlphaPercent(): Int = BalgramGhostConfig.getAyuDeletedAlphaPercent()
    @JvmStatic
    fun setAyuDeletedAlphaPercent(percent: Int) = BalgramGhostConfig.setAyuDeletedAlphaPercent(percent)
    @JvmStatic
    fun getAyuDeletedAlpha(): Float = BalgramGhostConfig.getAyuDeletedAlpha()
    @JvmStatic
    fun isAyuDeletedIconInsteadOfText(): Boolean = BalgramGhostConfig.isAyuDeletedIconInsteadOfText()
    @JvmStatic
    fun setAyuDeletedIconInsteadOfText(value: Boolean) = BalgramGhostConfig.setAyuDeletedIconInsteadOfText(value)
    @JvmStatic
    fun getAyuDeletedMarkStyle(): DeletedMarkStyle = BalgramGhostConfig.getAyuDeletedMarkStyle()
    @JvmStatic
    fun setAyuDeletedMarkStyle(style: DeletedMarkStyle) = BalgramGhostConfig.setAyuDeletedMarkStyle(style)
    @JvmStatic
    fun getAyuDeletedMarkColor(): Int = BalgramGhostConfig.getAyuDeletedMarkColor()
    @JvmStatic
    fun setAyuDeletedMarkColor(color: Int) = BalgramGhostConfig.setAyuDeletedMarkColor(color)
    // Activity
    @JvmStatic
    fun isAyuSaveLastSeen(): Boolean = BalgramGhostConfig.isAyuSaveLastSeen()
    @JvmStatic
    fun setAyuSaveLastSeen(value: Boolean) = BalgramGhostConfig.setAyuSaveLastSeen(value)
    @JvmStatic
    fun isAyuSaveReadDate(): Boolean = BalgramGhostConfig.isAyuSaveReadDate()
    @JvmStatic
    fun setAyuSaveReadDate(value: Boolean) = BalgramGhostConfig.setAyuSaveReadDate(value)
    // Protected chats
    @JvmStatic
    fun isAyuBypassNoForwards(): Boolean = BalgramGhostConfig.isAyuBypassNoForwards()
    @JvmStatic
    fun setAyuBypassNoForwards(value: Boolean) = BalgramGhostConfig.setAyuBypassNoForwards(value)
    // Security
    @JvmStatic
    fun isAyuHidePhoneNumber(): Boolean = BalgramGhostConfig.isAyuHidePhoneNumber()
    @JvmStatic
    fun setAyuHidePhoneNumber(value: Boolean) = BalgramGhostConfig.setAyuHidePhoneNumber(value)
    @JvmStatic
    fun getAyuBotAccount(): Int = BalgramGhostConfig.getAyuBotAccount()
    @JvmStatic
    fun setAyuBotAccount(account: Int) = BalgramGhostConfig.setAyuBotAccount(account)

    // --- Typed Local Pins getters/setters ---
    @JvmStatic
    fun isLocalPinsEnabled(): Boolean = BalgramChatsConfig.isLocalPinsEnabled()
    @JvmStatic
    fun setLocalPinsEnabled(value: Boolean) = BalgramChatsConfig.setLocalPinsEnabled(value)
    @JvmStatic
    fun isLocalPinsBeforeServer(): Boolean = BalgramChatsConfig.isLocalPinsBeforeServer()
    @JvmStatic
    fun setLocalPinsBeforeServer(value: Boolean) = BalgramChatsConfig.setLocalPinsBeforeServer(value)
    @JvmStatic
    fun isLocalPinsShowIcon(): Boolean = BalgramChatsConfig.isLocalPinsShowIcon()
    @JvmStatic
    fun setLocalPinsShowIcon(value: Boolean) = BalgramChatsConfig.setLocalPinsShowIcon(value)

    // --- Typed Message Filters getters/setters ---
    @JvmStatic
    fun isFiltersEnabled(): Boolean = BalgramChatsConfig.isFiltersEnabled()
    @JvmStatic
    fun setFiltersEnabled(value: Boolean) = BalgramChatsConfig.setFiltersEnabled(value)
    @JvmStatic
    fun getFiltersAction(): Int = BalgramChatsConfig.getFiltersAction()
    @JvmStatic
    fun setFiltersAction(action: Int) = BalgramChatsConfig.setFiltersAction(action)
    @JvmStatic
    fun getFiltersScope(): Int = BalgramChatsConfig.getFiltersScope()
    @JvmStatic
    fun setFiltersScope(scope: Int) = BalgramChatsConfig.setFiltersScope(scope)
    @JvmStatic
    fun isFiltersHideLinks(): Boolean = BalgramChatsConfig.isFiltersHideLinks()
    @JvmStatic
    fun setFiltersHideLinks(value: Boolean) = BalgramChatsConfig.setFiltersHideLinks(value)
    @JvmStatic
    fun isFiltersHideForwards(): Boolean = BalgramChatsConfig.isFiltersHideForwards()
    @JvmStatic
    fun setFiltersHideForwards(value: Boolean) = BalgramChatsConfig.setFiltersHideForwards(value)
    @JvmStatic
    fun getFiltersRulesJson(): String = BalgramChatsConfig.getFiltersRulesJson()
    @JvmStatic
    fun setFiltersRulesJson(json: String) = BalgramChatsConfig.setFiltersRulesJson(json)

    // --- Typed GiD ScamBase getters/setters ---
    @JvmStatic
    fun isGidEnabled(): Boolean = BalgramChatsConfig.isGidEnabled()
    @JvmStatic
    fun setGidEnabled(value: Boolean) = BalgramChatsConfig.setGidEnabled(value)
    @JvmStatic
    fun getGidCacheCount(): Int = BalgramChatsConfig.getGidCacheCount()
    @JvmStatic
    fun setGidCacheCount(count: Int) = BalgramChatsConfig.setGidCacheCount(count)
    @JvmStatic
    fun getGidLastUpdated(): Long = BalgramChatsConfig.getGidLastUpdated()
    @JvmStatic
    fun setGidLastUpdated(timestampMillis: Long) = BalgramChatsConfig.setGidLastUpdated(timestampMillis)
    @JvmStatic
    fun getGidSourceUrl(): String = BalgramChatsConfig.getGidSourceUrl()
    @JvmStatic
    fun isGidUsingDefaultUrl(): Boolean = BalgramChatsConfig.isGidUsingDefaultUrl()
    @JvmStatic
    fun setGidSourceUrl(url: String) = BalgramChatsConfig.setGidSourceUrl(url)
    @JvmStatic
    fun isGidAutoUpdateEnabled(): Boolean = BalgramChatsConfig.isGidAutoUpdateEnabled()
    @JvmStatic
    fun setGidAutoUpdateEnabled(value: Boolean) = BalgramChatsConfig.setGidAutoUpdateEnabled(value)
    @JvmStatic
    fun getGidLastCheck(): Long = BalgramChatsConfig.getGidLastCheck()
    @JvmStatic
    fun setGidLastCheck(timestampMillis: Long) = BalgramChatsConfig.setGidLastCheck(timestampMillis)
    @JvmStatic
    fun getGidEtag(): String = BalgramChatsConfig.getGidEtag()
    @JvmStatic
    fun setGidEtag(etag: String?) = BalgramChatsConfig.setGidEtag(etag)
    @JvmStatic
    fun getGidLastStatus(): String = BalgramChatsConfig.getGidLastStatus()
    @JvmStatic
    fun setGidLastStatus(status: String) = BalgramChatsConfig.setGidLastStatus(status)

    // --- Typed Stage 3: Appearance & Fonts getters/setters ---
    @JvmStatic
    fun getDesignStyle(): DesignStyle = BalgramThemeConfig.getDesignStyle()
    @JvmStatic
    fun setDesignStyle(style: DesignStyle) = BalgramThemeConfig.setDesignStyle(style)
    @JvmStatic
    fun getPureThemeMode(): PureThemeMode = BalgramThemeConfig.getPureThemeMode()
    @JvmStatic
    fun setPureThemeMode(mode: PureThemeMode) = BalgramThemeConfig.setPureThemeMode(mode)
    @JvmStatic
    fun getAccentColorOverride(): Int = BalgramThemeConfig.getAccentColorOverride()
    @JvmStatic
    fun setAccentColorOverride(color: Int) = BalgramThemeConfig.setAccentColorOverride(color)
    @JvmStatic
    fun getFontMode(): String = BalgramThemeConfig.getFontMode()
    @JvmStatic
    fun setFontMode(mode: String) = BalgramThemeConfig.setFontMode(mode)
    @JvmStatic
    fun getCustomFontFamily(): String = BalgramThemeConfig.getCustomFontFamily()
    @JvmStatic
    fun setCustomFontFamily(familyId: String) = BalgramThemeConfig.setCustomFontFamily(familyId)
    /** 0 = Auto normalization, 80..115 = manual percentage scale for custom fonts. */
    @JvmStatic
    fun getCustomFontScalePercent(): Int = BalgramThemeConfig.getCustomFontScalePercent()
    @JvmStatic
    fun setCustomFontScalePercent(percent: Int) = BalgramThemeConfig.setCustomFontScalePercent(percent)
    /** Fallback font for missing glyphs: "system", "builtin", or an installed custom font family ID. */
    @JvmStatic
    fun getFallbackFont(): String = BalgramThemeConfig.getFallbackFont()
    @JvmStatic
    fun setFallbackFont(value: String) = BalgramThemeConfig.setFallbackFont(value)
    @JvmStatic
    fun isUnifiedTelegramSettingsStyle(): Boolean = BalgramThemeConfig.isUnifiedTelegramSettingsStyle()
    @JvmStatic
    fun setUnifiedTelegramSettingsStyle(value: Boolean) = BalgramThemeConfig.setUnifiedTelegramSettingsStyle(value)
    @JvmStatic
    fun getSettingsIconStyle(): SettingsIconStyle = BalgramThemeConfig.getSettingsIconStyle()
    @JvmStatic
    fun setSettingsIconStyle(style: SettingsIconStyle) = BalgramThemeConfig.setSettingsIconStyle(style)

    // --- Typed Stage 3.2: Badges (item 10) ---
    @JvmStatic
    fun isMinimalBadgesEnabled(): Boolean = BalgramThemeConfig.isMinimalBadgesEnabled()
    @JvmStatic
    fun setMinimalBadgesEnabled(value: Boolean) = BalgramThemeConfig.setMinimalBadgesEnabled(value)

    // --- Typed Stage 3.2: Dialog Separators (item 11) ---
    @JvmStatic
    fun getDialogDividerStyle(): DialogDividerStyle = BalgramThemeConfig.getDialogDividerStyle()
    @JvmStatic
    fun setDialogDividerStyle(style: DialogDividerStyle) = BalgramThemeConfig.setDialogDividerStyle(style)
    @JvmStatic
    fun isPinnedChatsSeparatorEnabled(): Boolean = BalgramThemeConfig.isPinnedChatsSeparatorEnabled()
    @JvmStatic
    fun setPinnedChatsSeparatorEnabled(value: Boolean) = BalgramThemeConfig.setPinnedChatsSeparatorEnabled(value)

    // --- Typed Stage 3.2: Background Input (item 13) ---
    @JvmStatic
    fun getInputBgStyle(): InputBgStyle = BalgramThemeConfig.getInputBgStyle()
    @JvmStatic
    fun setInputBgStyle(style: InputBgStyle) = BalgramThemeConfig.setInputBgStyle(style)
    @JvmStatic
    fun getInputBgAlphaPercent(): Int = BalgramThemeConfig.getInputBgAlphaPercent()
    @JvmStatic
    fun setInputBgAlphaPercent(percent: Int) = BalgramThemeConfig.setInputBgAlphaPercent(percent)
    @JvmStatic
    fun getInputBgRadiusDp(): Int = BalgramThemeConfig.getInputBgRadiusDp()
    @JvmStatic
    fun setInputBgRadiusDp(radiusDp: Int) = BalgramThemeConfig.setInputBgRadiusDp(radiusDp)
    @JvmStatic
    fun getInputBgMediaPath(): String = BalgramThemeConfig.getInputBgMediaPath()
    @JvmStatic
    fun setInputBgMediaPath(path: String) = BalgramThemeConfig.setInputBgMediaPath(path)
    @JvmStatic
    fun isInputBgMediaVideo(): Boolean = BalgramThemeConfig.isInputBgMediaVideo()
    @JvmStatic
    fun setInputBgMediaVideo(isVideo: Boolean) = BalgramThemeConfig.setInputBgMediaVideo(isVideo)
    @JvmStatic
    fun getInputBgDimPercent(): Int = BalgramThemeConfig.getInputBgDimPercent()
    @JvmStatic
    fun setInputBgDimPercent(percent: Int) = BalgramThemeConfig.setInputBgDimPercent(percent)

    // --- Typed Stage 3.2: Interface Tweaks (item 14) ---
    @JvmStatic
    fun isHideStoriesPanel(): Boolean = BalgramThemeConfig.isHideStoriesPanel()
    @JvmStatic
    fun setHideStoriesPanel(value: Boolean) = BalgramThemeConfig.setHideStoriesPanel(value)
    @JvmStatic
    fun getAvatarRadiusPercent(): Int = BalgramThemeConfig.getAvatarRadiusPercent()
    @JvmStatic
    fun setAvatarRadiusPercent(percent: Int) = BalgramThemeConfig.setAvatarRadiusPercent(percent)
    @JvmStatic
    fun isCompactChatList(): Boolean = BalgramThemeConfig.isCompactChatList()
    @JvmStatic
    fun setCompactChatList(value: Boolean) = BalgramThemeConfig.setCompactChatList(value)
    @JvmStatic
    fun isHideFabButton(): Boolean = BalgramThemeConfig.isHideFabButton()
    @JvmStatic
    fun setHideFabButton(value: Boolean) = BalgramThemeConfig.setHideFabButton(value)
    @JvmStatic
    fun isHideMainCameraButton(): Boolean = BalgramThemeConfig.isHideMainCameraButton()
    @JvmStatic
    fun setHideMainCameraButton(value: Boolean) = BalgramThemeConfig.setHideMainCameraButton(value)
    @JvmStatic
    fun isHideAllChatsTab(): Boolean = BalgramThemeConfig.isHideAllChatsTab()
    @JvmStatic
    fun setHideAllChatsTab(value: Boolean) = BalgramThemeConfig.setHideAllChatsTab(value)
    @JvmStatic
    fun isHideSettingsPromoHelp(): Boolean = BalgramThemeConfig.isHideSettingsPromoHelp()
    @JvmStatic
    fun setHideSettingsPromoHelp(value: Boolean) = BalgramThemeConfig.setHideSettingsPromoHelp(value)
    @JvmStatic
    fun isHideGiftButton(): Boolean = BalgramThemeConfig.isHideGiftButton()
    @JvmStatic
    fun setHideGiftButton(value: Boolean) = BalgramThemeConfig.setHideGiftButton(value)
    @JvmStatic
    fun isHideChatCallButton(): Boolean = BalgramThemeConfig.isHideChatCallButton()
    @JvmStatic
    fun setHideChatCallButton(value: Boolean) = BalgramThemeConfig.setHideChatCallButton(value)
    @JvmStatic
    fun isAddQuickBalgramButton(): Boolean = BalgramThemeConfig.isAddQuickBalgramButton()
    @JvmStatic
    fun setAddQuickBalgramButton(value: Boolean) = BalgramThemeConfig.setAddQuickBalgramButton(value)
    @JvmStatic
    fun isAddScrollToFirstButton(): Boolean = BalgramThemeConfig.isAddScrollToFirstButton()
    @JvmStatic
    fun setAddScrollToFirstButton(@Suppress("UNUSED_PARAMETER") value: Boolean) = BalgramThemeConfig.setAddScrollToFirstButton()
    @JvmStatic
    fun isAddThemeToggleButton(): Boolean = BalgramThemeConfig.isAddThemeToggleButton()
    @JvmStatic
    fun setAddThemeToggleButton(value: Boolean) = BalgramThemeConfig.setAddThemeToggleButton(value)
    @JvmStatic
    fun isFastCopyIdInProfile(): Boolean = BalgramThemeConfig.isFastCopyIdInProfile()
    @JvmStatic
    fun setFastCopyIdInProfile(@Suppress("UNUSED_PARAMETER") value: Boolean) = BalgramThemeConfig.setFastCopyIdInProfile()

    // --- Typed Interface Elements: Bottom Dock ---
    @JvmStatic
    fun isDockShowContacts(): Boolean = BalgramThemeConfig.isDockShowContacts()
    @JvmStatic
    fun setDockShowContacts(value: Boolean) = BalgramThemeConfig.setDockShowContacts(value)
    @JvmStatic
    fun isDockShowMusic(): Boolean = BalgramThemeConfig.isDockShowMusic()
    @JvmStatic
    fun setDockShowMusic(value: Boolean) = BalgramThemeConfig.setDockShowMusic(value)
    @JvmStatic
    fun isDockShowSaved(): Boolean = BalgramThemeConfig.isDockShowSaved()
    @JvmStatic
    fun setDockShowSaved(value: Boolean) = BalgramThemeConfig.setDockShowSaved(value)
    @JvmStatic
    fun isDockShowCalls(): Boolean = BalgramThemeConfig.isDockShowCalls()
    @JvmStatic
    fun setDockShowCalls(value: Boolean) = BalgramThemeConfig.setDockShowCalls(value)
    @JvmStatic
    fun isDockShowSettings(): Boolean = BalgramThemeConfig.isDockShowSettings()
    @JvmStatic
    fun setDockShowSettings(value: Boolean) = BalgramThemeConfig.setDockShowSettings(value)
    @JvmStatic
    fun isDockShowPure(): Boolean = BalgramThemeConfig.isDockShowPure()
    @JvmStatic
    fun setDockShowPure(value: Boolean) = BalgramThemeConfig.setDockShowPure(value)
    @JvmStatic
    fun isDockShowProfile(): Boolean = BalgramThemeConfig.isDockShowProfile()
    @JvmStatic
    fun setDockShowProfile(value: Boolean) = BalgramThemeConfig.setDockShowProfile(value)
    @JvmStatic
    fun isDockIconOnly(): Boolean = BalgramThemeConfig.isDockIconOnly()
    @JvmStatic
    fun setDockIconOnly(value: Boolean) = BalgramThemeConfig.setDockIconOnly(value)
    @JvmStatic
    fun isDockCompact(): Boolean = BalgramThemeConfig.isDockCompact()
    @JvmStatic
    fun setDockCompact(value: Boolean) = BalgramThemeConfig.setDockCompact(value)
    @JvmStatic
    fun isMinimalPillHideDockLabels(): Boolean = BalgramThemeConfig.isMinimalPillHideDockLabels()
    @JvmStatic
    fun setMinimalPillHideDockLabels(value: Boolean) = BalgramThemeConfig.setMinimalPillHideDockLabels(value)
    @JvmStatic
    fun isDockKeepVisibleOnScroll(): Boolean = BalgramThemeConfig.isDockKeepVisibleOnScroll()
    @JvmStatic
    fun setDockKeepVisibleOnScroll(value: Boolean) = BalgramThemeConfig.setDockKeepVisibleOnScroll(value)
    @JvmStatic
    fun getEmojiGridCols(): Int = BalgramThemeConfig.getEmojiGridCols()
    @JvmStatic
    fun setEmojiGridCols(cols: Int) = BalgramThemeConfig.setEmojiGridCols(cols)
    @JvmStatic
    fun getStickersGridCols(): Int = BalgramThemeConfig.getStickersGridCols()
    @JvmStatic
    fun setStickersGridCols(cols: Int) = BalgramThemeConfig.setStickersGridCols(cols)
    @JvmStatic
    fun getGifsGridCols(): Int = BalgramThemeConfig.getGifsGridCols()
    @JvmStatic
    fun setGifsGridCols(cols: Int) = BalgramThemeConfig.setGifsGridCols(cols)

    // --- Typed Interface Elements: Classic Side Drawer ---
    @JvmStatic
    fun isDrawerShowProfile(): Boolean = BalgramThemeConfig.isDrawerShowProfile()
    @JvmStatic
    fun setDrawerShowProfile(value: Boolean) = BalgramThemeConfig.setDrawerShowProfile(value)
    @JvmStatic
    fun isDrawerShowNewGroup(): Boolean = BalgramThemeConfig.isDrawerShowNewGroup()
    @JvmStatic
    fun setDrawerShowNewGroup(value: Boolean) = BalgramThemeConfig.setDrawerShowNewGroup(value)
    @JvmStatic
    fun isDrawerShowContacts(): Boolean = BalgramThemeConfig.isDrawerShowContacts()
    @JvmStatic
    fun setDrawerShowContacts(value: Boolean) = BalgramThemeConfig.setDrawerShowContacts(value)
    @JvmStatic
    fun isDrawerShowCalls(): Boolean = BalgramThemeConfig.isDrawerShowCalls()
    @JvmStatic
    fun setDrawerShowCalls(value: Boolean) = BalgramThemeConfig.setDrawerShowCalls(value)
    @JvmStatic
    fun isDrawerShowSaved(): Boolean = BalgramThemeConfig.isDrawerShowSaved()
    @JvmStatic
    fun setDrawerShowSaved(value: Boolean) = BalgramThemeConfig.setDrawerShowSaved(value)
    @JvmStatic
    fun isDrawerShowSettings(): Boolean = BalgramThemeConfig.isDrawerShowSettings()
    @JvmStatic
    fun setDrawerShowSettings(value: Boolean) = BalgramThemeConfig.setDrawerShowSettings(value)
    @JvmStatic
    fun isDrawerShowInvite(): Boolean = BalgramThemeConfig.isDrawerShowInvite()
    @JvmStatic
    fun setDrawerShowInvite(value: Boolean) = BalgramThemeConfig.setDrawerShowInvite(value)
    @JvmStatic
    fun isDrawerShowFeatures(): Boolean = BalgramThemeConfig.isDrawerShowFeatures()
    @JvmStatic
    fun setDrawerShowFeatures(value: Boolean) = BalgramThemeConfig.setDrawerShowFeatures(value)
    @JvmStatic
    fun isDrawerShowBalgram(): Boolean = BalgramThemeConfig.isDrawerShowBalgram()
    @JvmStatic
    fun setDrawerShowBalgram(value: Boolean) = BalgramThemeConfig.setDrawerShowBalgram(value)
    @JvmStatic
    fun isDrawerShowThemeToggle(): Boolean = BalgramThemeConfig.isDrawerShowThemeToggle()
    @JvmStatic
    fun setDrawerShowThemeToggle(value: Boolean) = BalgramThemeConfig.setDrawerShowThemeToggle(value)
    @JvmStatic
    fun isDrawerShowAccountSwitch(): Boolean = BalgramThemeConfig.isDrawerShowAccountSwitch()
    @JvmStatic
    fun setDrawerShowAccountSwitch(value: Boolean) = BalgramThemeConfig.setDrawerShowAccountSwitch(value)

    // --- Typed Interface Elements: Dialogs Three-Dots Menu ---
    @JvmStatic
    fun isMenuAddBalgram(): Boolean = BalgramThemeConfig.isMenuAddBalgram()
    @JvmStatic
    fun setMenuAddBalgram(value: Boolean) = BalgramThemeConfig.setMenuAddBalgram(value)
    @JvmStatic
    fun isMenuAddThemeToggle(): Boolean = BalgramThemeConfig.isMenuAddThemeToggle()
    @JvmStatic
    fun setMenuAddThemeToggle(value: Boolean) = BalgramThemeConfig.setMenuAddThemeToggle(value)
    @JvmStatic
    fun isMenuAddProxyToggle(): Boolean = BalgramThemeConfig.isMenuAddProxyToggle()
    @JvmStatic
    fun setMenuAddProxyToggle(value: Boolean) = BalgramThemeConfig.setMenuAddProxyToggle(value)
    @JvmStatic
    fun isMenuAddGhostToggle(): Boolean = BalgramThemeConfig.isMenuAddGhostToggle()
    @JvmStatic
    fun setMenuAddGhostToggle(value: Boolean) = BalgramThemeConfig.setMenuAddGhostToggle(value)
    @JvmStatic
    fun isMenuAddSaved(): Boolean = BalgramThemeConfig.isMenuAddSaved()
    @JvmStatic
    fun setMenuAddSaved(value: Boolean) = BalgramThemeConfig.setMenuAddSaved(value)
    @JvmStatic
    fun isMenuAddReadAll(): Boolean = BalgramThemeConfig.isMenuAddReadAll()
    @JvmStatic
    fun setMenuAddReadAll(value: Boolean) = BalgramThemeConfig.setMenuAddReadAll(value)

    // --- Typed Interface Elements: Chats & Profiles ---
    @JvmStatic
    fun isHideEmptyGroupStickers(): Boolean = BalgramThemeConfig.isHideEmptyGroupStickers()
    @JvmStatic
    fun setHideEmptyGroupStickers(value: Boolean) = BalgramThemeConfig.setHideEmptyGroupStickers(value)
    @JvmStatic
    fun isHideSimilarChannels(): Boolean = BalgramThemeConfig.isHideSimilarChannels()
    @JvmStatic
    fun setHideSimilarChannels(value: Boolean) = BalgramThemeConfig.setHideSimilarChannels(value)
    @JvmStatic
    fun isHideSimilarBots(): Boolean = BalgramThemeConfig.isHideSimilarBots()
    @JvmStatic
    fun setHideSimilarBots(value: Boolean) = BalgramThemeConfig.setHideSimilarBots(value)
    @JvmStatic
    fun isShowGiftId(): Boolean = BalgramThemeConfig.isShowGiftId()
    @JvmStatic
    fun setShowGiftId(value: Boolean) = BalgramThemeConfig.setShowGiftId(value)
    @JvmStatic
    fun isPillStackVerticalScroll(): Boolean = BalgramThemeConfig.isPillStackVerticalScroll()
    @JvmStatic
    fun setPillStackVerticalScroll(value: Boolean) = BalgramThemeConfig.setPillStackVerticalScroll(value)
    @JvmStatic
    fun getPillStackPlacement(): PillStackPlacement = BalgramThemeConfig.getPillStackPlacement()
    @JvmStatic
    fun setPillStackPlacement(value: PillStackPlacement) = BalgramThemeConfig.setPillStackPlacement(value)

    // --- Typed Interface Elements: Built-in Telegram AI ---
    @JvmStatic
    fun isHideAiEditor(): Boolean = BalgramThemeConfig.isHideAiEditor()
    @JvmStatic
    fun setHideAiEditor(value: Boolean) = BalgramThemeConfig.setHideAiEditor(value)
    @JvmStatic
    fun isHideAiSummary(): Boolean = BalgramThemeConfig.isHideAiSummary()
    @JvmStatic
    fun setHideAiSummary(value: Boolean) = BalgramThemeConfig.setHideAiSummary(value)
    @JvmStatic
    fun isHideAiIvSummary(): Boolean = BalgramThemeConfig.isHideAiIvSummary()
    @JvmStatic
    fun setHideAiIvSummary(value: Boolean) = BalgramThemeConfig.setHideAiIvSummary(value)

    // --- Typed Interface Elements: Telegram Premium Elements ---
    @JvmStatic
    fun isHideEmojiStatus(): Boolean = BalgramThemeConfig.isHideEmojiStatus()
    @JvmStatic
    fun setHideEmojiStatus(value: Boolean) = BalgramThemeConfig.setHideEmojiStatus(value)
    @JvmStatic
    fun isHideAnimatedAvatars(): Boolean = BalgramThemeConfig.isHideAnimatedAvatars()
    @JvmStatic
    fun setHideAnimatedAvatars(value: Boolean) = BalgramThemeConfig.setHideAnimatedAvatars(value)
    @JvmStatic
    fun isHideStarReactions(): Boolean = BalgramThemeConfig.isHideStarReactions()
    @JvmStatic
    fun setHideStarReactions(value: Boolean) = BalgramThemeConfig.setHideStarReactions(value)
    @JvmStatic
    fun isHideStickerEffects(): Boolean = BalgramThemeConfig.isHideStickerEffects()
    @JvmStatic
    fun setHideStickerEffects(value: Boolean) = BalgramThemeConfig.setHideStickerEffects(value)
    @JvmStatic
    fun isHideBoostCounter(): Boolean = BalgramThemeConfig.isHideBoostCounter()
    @JvmStatic
    fun setHideBoostCounter(value: Boolean) = BalgramThemeConfig.setHideBoostCounter(value)

    // --- Typed Interface Elements: Telegram Settings items (backward-compatible with legacy promo/help flag) ---
    @JvmStatic
    fun isHideSettingsPremium(): Boolean = BalgramThemeConfig.isHideSettingsPremium()
    @JvmStatic
    fun setHideSettingsPremium(value: Boolean) = BalgramThemeConfig.setHideSettingsPremium(value)
    @JvmStatic
    fun isHideSettingsStarsWallet(): Boolean = BalgramThemeConfig.isHideSettingsStarsWallet()
    @JvmStatic
    fun setHideSettingsStarsWallet(value: Boolean) = BalgramThemeConfig.setHideSettingsStarsWallet(value)
    @JvmStatic
    fun isHideSettingsBusiness(): Boolean = BalgramThemeConfig.isHideSettingsBusiness()
    @JvmStatic
    fun setHideSettingsBusiness(value: Boolean) = BalgramThemeConfig.setHideSettingsBusiness(value)
    @JvmStatic
    fun isHideSettingsGift(): Boolean = BalgramThemeConfig.isHideSettingsGift()
    @JvmStatic
    fun setHideSettingsGift(value: Boolean) = BalgramThemeConfig.setHideSettingsGift(value)
    @JvmStatic
    fun isHideSettingsPower(): Boolean = BalgramThemeConfig.isHideSettingsPower()
    @JvmStatic
    fun setHideSettingsPower(value: Boolean) = BalgramThemeConfig.setHideSettingsPower(value)
    @JvmStatic
    fun isHideSettingsAskQuestion(): Boolean = BalgramThemeConfig.isHideSettingsAskQuestion()
    @JvmStatic
    fun setHideSettingsAskQuestion(value: Boolean) = BalgramThemeConfig.setHideSettingsAskQuestion(value)
    @JvmStatic
    fun isHideSettingsFaq(): Boolean = BalgramThemeConfig.isHideSettingsFaq()
    @JvmStatic
    fun setHideSettingsFaq(value: Boolean) = BalgramThemeConfig.setHideSettingsFaq(value)
    @JvmStatic
    fun isHideSettingsPrivacyPolicy(): Boolean = BalgramThemeConfig.isHideSettingsPrivacyPolicy()
    @JvmStatic
    fun setHideSettingsPrivacyPolicy(value: Boolean) = BalgramThemeConfig.setHideSettingsPrivacyPolicy(value)
    @JvmStatic
    fun isHideSettingsFeatures(): Boolean = BalgramThemeConfig.isHideSettingsFeatures()
    @JvmStatic
    fun setHideSettingsFeatures(value: Boolean) = BalgramThemeConfig.setHideSettingsFeatures(value)

    // --- Typed Telegram Sub-Settings Hide getters/setters ---
    @JvmStatic
    fun isHideSubThemeBanners(): Boolean = BalgramThemeConfig.isHideSubThemeBanners()
    @JvmStatic
    fun setHideSubThemeBanners(value: Boolean) = BalgramThemeConfig.setHideSubThemeBanners(value)
    @JvmStatic
    fun isHideSubThemeDuplicates(): Boolean = BalgramThemeConfig.isHideSubThemeDuplicates()
    @JvmStatic
    fun setHideSubThemeDuplicates(value: Boolean) = BalgramThemeConfig.setHideSubThemeDuplicates(value)
    @JvmStatic
    fun isHideSubLangTranslate(): Boolean = BalgramThemeConfig.isHideSubLangTranslate()
    @JvmStatic
    fun setHideSubLangTranslate(value: Boolean) = BalgramThemeConfig.setHideSubLangTranslate(value)
    @JvmStatic
    fun isHideSubPrivacyPromo(): Boolean = BalgramThemeConfig.isHideSubPrivacyPromo()
    @JvmStatic
    fun setHideSubPrivacyPromo(value: Boolean) = BalgramThemeConfig.setHideSubPrivacyPromo(value)
    @JvmStatic
    fun isHideSubDataProxy(): Boolean = BalgramThemeConfig.isHideSubDataProxy()
    @JvmStatic
    fun setHideSubDataProxy(value: Boolean) = BalgramThemeConfig.setHideSubDataProxy(value)

    // --- Typed Badges getters/setters ---
    @JvmStatic
    fun getBadgesRegistryUrl(): String = BalgramThemeConfig.getBadgesRegistryUrl()
    @JvmStatic
    fun setBadgesRegistryUrl(url: String) = BalgramThemeConfig.setBadgesRegistryUrl(url)
    @JvmStatic
    fun getBadgesLastUpdated(): Long = BalgramThemeConfig.getBadgesLastUpdated()
    @JvmStatic
    fun setBadgesLastUpdated(millis: Long) = BalgramThemeConfig.setBadgesLastUpdated(millis)
    @JvmStatic
    fun getBadgesLastCheck(): Long = BalgramThemeConfig.getBadgesLastCheck()
    @JvmStatic
    fun setBadgesLastCheck(millis: Long) = BalgramThemeConfig.setBadgesLastCheck(millis)
    @JvmStatic
    fun getBadgesLastStatus(): String = BalgramThemeConfig.getBadgesLastStatus()
    @JvmStatic
    fun setBadgesLastStatus(status: String) = BalgramThemeConfig.setBadgesLastStatus(status)
    @JvmStatic
    fun getBadgesPreviewKey(): String = BalgramThemeConfig.getBadgesPreviewKey()
    @JvmStatic
    fun setBadgesPreviewKey(key: String) = BalgramThemeConfig.setBadgesPreviewKey(key)
    @JvmStatic
    fun getBadgeParticleLocalOverride(): Int = BalgramThemeConfig.getBadgeParticleLocalOverride()
    @JvmStatic
    fun setBadgeParticleLocalOverride(style: Int) = BalgramThemeConfig.setBadgeParticleLocalOverride(style)
    @JvmStatic
    fun isBetaUpdatesEnabled(): Boolean = BalgramThemeConfig.isBetaUpdatesEnabled()
    @JvmStatic
    fun setBetaUpdatesEnabled(value: Boolean) = BalgramThemeConfig.setBetaUpdatesEnabled(value)
    @JvmStatic
    fun getLastCloudBackupMs(): Long = BalgramThemeConfig.getLastCloudBackupMs()
    @JvmStatic
    fun setLastCloudBackupMs(ms: Long) = BalgramThemeConfig.setLastCloudBackupMs(ms)
    @JvmStatic
    fun getLastCloudBackupSize(): Long = BalgramThemeConfig.getLastCloudBackupSize()
    @JvmStatic
    fun setLastCloudBackupSize(bytes: Long) = BalgramThemeConfig.setLastCloudBackupSize(bytes)
    @JvmStatic
    fun getDialogsHeaderTitle(): DialogsHeaderTitle = BalgramThemeConfig.getDialogsHeaderTitle()
    @JvmStatic
    fun setDialogsHeaderTitle(title: DialogsHeaderTitle) = BalgramThemeConfig.setDialogsHeaderTitle(title)

    // --- Typed Stage 3.2: Animations & Graphics (item 15) ---
    @JvmStatic
    fun isAnimScreenTransitions(): Boolean = BalgramThemeConfig.isAnimScreenTransitions()
    @JvmStatic
    fun setAnimScreenTransitions(value: Boolean) = BalgramThemeConfig.setAnimScreenTransitions(value)
    @JvmStatic
    fun getAnimTransitionType(): ScreenTransitionType = BalgramThemeConfig.getAnimTransitionType()
    @JvmStatic
    fun setAnimTransitionType(type: ScreenTransitionType) = BalgramThemeConfig.setAnimTransitionType(type)
    @JvmStatic
    fun isAnimMessageAppear(): Boolean = BalgramThemeConfig.isAnimMessageAppear()
    @JvmStatic
    fun setAnimMessageAppear(value: Boolean) = BalgramThemeConfig.setAnimMessageAppear(value)
    @JvmStatic
    fun isAnimAutoplayMedia(): Boolean = BalgramThemeConfig.isAnimAutoplayMedia()
    @JvmStatic
    fun setAnimAutoplayMedia(value: Boolean) = BalgramThemeConfig.setAnimAutoplayMedia(value)
    @JvmStatic
    fun isAnimUiBlur(): Boolean = BalgramThemeConfig.isAnimUiBlur()
    @JvmStatic
    fun setAnimUiBlur(value: Boolean) = BalgramThemeConfig.setAnimUiBlur(value)
    @JvmStatic
    fun isAnimSpringScroll(): Boolean = BalgramThemeConfig.isAnimSpringScroll()
    @JvmStatic
    fun setAnimSpringScroll(value: Boolean) = BalgramThemeConfig.setAnimSpringScroll(value)
    @JvmStatic
    fun isAnimSpringPhysics(): Boolean = BalgramThemeConfig.isAnimSpringPhysics()
    @JvmStatic
    fun setAnimSpringPhysics(value: Boolean) = BalgramThemeConfig.setAnimSpringPhysics(value)
    @JvmStatic
    fun isEffectDisableMsgReactions(): Boolean = BalgramThemeConfig.isEffectDisableMsgReactions()
    @JvmStatic
    fun setEffectDisableMsgReactions(value: Boolean) = BalgramThemeConfig.setEffectDisableMsgReactions(value)
    @JvmStatic
    fun isEffectDisableParticles(): Boolean = BalgramThemeConfig.isEffectDisableParticles()
    @JvmStatic
    fun setEffectDisableParticles(value: Boolean) = BalgramThemeConfig.setEffectDisableParticles(value)
    @JvmStatic
    fun isEffectDisableAnimatedBg(): Boolean = BalgramThemeConfig.isEffectDisableAnimatedBg()
    @JvmStatic
    fun setEffectDisableAnimatedBg(value: Boolean) = BalgramThemeConfig.setEffectDisableAnimatedBg(value)
    @JvmStatic
    fun isEffectDisableParallax(): Boolean = BalgramThemeConfig.isEffectDisableParallax()
    @JvmStatic
    fun setEffectDisableParallax(value: Boolean) = BalgramThemeConfig.setEffectDisableParallax(value)
    @JvmStatic
    fun getAnimSpeedPercent(): Int = BalgramThemeConfig.getAnimSpeedPercent()
    @JvmStatic
    fun setAnimSpeedPercent(percent: Int) = BalgramThemeConfig.setAnimSpeedPercent(percent)

    // --- Typed Stage 3.2: Performance Class Override (item 16) ---
    @JvmStatic
    fun getPerfClassOverride(): Int = BalgramThemeConfig.getPerfClassOverride()
    @JvmStatic
    fun setPerfClassOverride(perfClass: Int) = BalgramThemeConfig.setPerfClassOverride(perfClass)

    // --- Typed Stage 4: General Settings getters/setters ---
    @JvmStatic
    fun isShowTranslateButton(): Boolean = BalgramGeneralConfig.isShowTranslateButton()
    @JvmStatic
    fun setShowTranslateButton(value: Boolean) = BalgramGeneralConfig.setShowTranslateButton(value)
    @JvmStatic
    fun isTranslateEntireChats(): Boolean = BalgramGeneralConfig.isTranslateEntireChats()
    @JvmStatic
    fun setTranslateEntireChats(value: Boolean) = BalgramGeneralConfig.setTranslateEntireChats(value)
    @JvmStatic
    fun getTranslateProvider(): TranslateProvider = BalgramGeneralConfig.getTranslateProvider()
    @JvmStatic
    fun setTranslateProvider(provider: TranslateProvider) = BalgramGeneralConfig.setTranslateProvider(provider)
    @JvmStatic
    fun getTranslateTargetLang(): String = BalgramGeneralConfig.getTranslateTargetLang()
    @JvmStatic
    fun setTranslateTargetLang(langCode: String) = BalgramGeneralConfig.setTranslateTargetLang(langCode)
    @JvmStatic
    fun getTranslateDoNotTranslate(): Set<String> = BalgramGeneralConfig.getTranslateDoNotTranslate()
    @JvmStatic
    fun setTranslateDoNotTranslate(langs: Set<String>) = BalgramGeneralConfig.setTranslateDoNotTranslate(langs)
    @JvmStatic
    fun isTranslateKeepFormatting(): Boolean = BalgramGeneralConfig.isTranslateKeepFormatting()
    @JvmStatic
    fun setTranslateKeepFormatting(value: Boolean) = BalgramGeneralConfig.setTranslateKeepFormatting(value)
    @JvmStatic
    fun isSmartInputEnabled(): Boolean = BalgramGeneralConfig.isSmartInputEnabled()
    @JvmStatic
    fun setSmartInputEnabled(value: Boolean) = BalgramGeneralConfig.setSmartInputEnabled(value)
    @JvmStatic
    fun isSmartHighlightEnabled(): Boolean = BalgramGeneralConfig.isSmartHighlightEnabled()
    @JvmStatic
    fun setSmartHighlightEnabled(value: Boolean) = BalgramGeneralConfig.setSmartHighlightEnabled(value)
    @JvmStatic
    fun isCalcMathEnabled(): Boolean = BalgramGeneralConfig.isCalcMathEnabled()
    @JvmStatic
    fun setCalcMathEnabled(value: Boolean) = BalgramGeneralConfig.setCalcMathEnabled(value)
    @JvmStatic
    fun isCalcCurrencyEnabled(): Boolean = BalgramGeneralConfig.isCalcCurrencyEnabled()
    @JvmStatic
    fun setCalcCurrencyEnabled(value: Boolean) = BalgramGeneralConfig.setCalcCurrencyEnabled(value)
    @JvmStatic
    fun isCalcUnitsEnabled(): Boolean = BalgramGeneralConfig.isCalcUnitsEnabled()
    @JvmStatic
    fun setCalcUnitsEnabled(value: Boolean) = BalgramGeneralConfig.setCalcUnitsEnabled(value)
    @JvmStatic
    fun isCalcTimezoneEnabled(): Boolean = BalgramGeneralConfig.isCalcTimezoneEnabled()
    @JvmStatic
    fun setCalcTimezoneEnabled(value: Boolean) = BalgramGeneralConfig.setCalcTimezoneEnabled(value)
    @JvmStatic
    fun isCalcGroupThousands(): Boolean = BalgramGeneralConfig.isCalcGroupThousands()
    @JvmStatic
    fun setCalcGroupThousands(value: Boolean) = BalgramGeneralConfig.setCalcGroupThousands(value)
    @JvmStatic
    fun getCalcDecimalFormat(): Int = BalgramGeneralConfig.getCalcDecimalFormat()
    @JvmStatic
    fun setCalcDecimalFormat(mode: Int) = BalgramGeneralConfig.setCalcDecimalFormat(mode)
    @JvmStatic
    fun getCalcAngleUnit(): Int = BalgramGeneralConfig.getCalcAngleUnit()
    @JvmStatic
    fun setCalcAngleUnit(mode: Int) = BalgramGeneralConfig.setCalcAngleUnit(mode)
    @JvmStatic
    fun getCalcDefaultCurrency(): String = BalgramGeneralConfig.getCalcDefaultCurrency()
    @JvmStatic
    fun setCalcDefaultCurrency(code: String) = BalgramGeneralConfig.setCalcDefaultCurrency(code)
    @JvmStatic
    fun getCalcUnitSystem(): Int = BalgramGeneralConfig.getCalcUnitSystem()
    @JvmStatic
    fun setCalcUnitSystem(mode: Int) = BalgramGeneralConfig.setCalcUnitSystem(mode)
    @JvmStatic
    fun isDisableNumberRounding(): Boolean = BalgramGeneralConfig.isDisableNumberRounding()
    @JvmStatic
    fun setDisableNumberRounding(value: Boolean) = BalgramGeneralConfig.setDisableNumberRounding(value)
    @JvmStatic
    fun isFormatTimeWithSeconds(): Boolean = BalgramGeneralConfig.isFormatTimeWithSeconds()
    @JvmStatic
    fun setFormatTimeWithSeconds(value: Boolean) = BalgramGeneralConfig.setFormatTimeWithSeconds(value)
    @JvmStatic
    fun isInAppVibrationEnabled(): Boolean = BalgramGeneralConfig.isInAppVibrationEnabled()
    @JvmStatic
    fun setInAppVibrationEnabled(value: Boolean) = BalgramGeneralConfig.setInAppVibrationEnabled(value)
    @JvmStatic
    fun isDisableNotificationDelay(): Boolean = BalgramGeneralConfig.isDisableNotificationDelay()
    @JvmStatic
    fun setDisableNotificationDelay(value: Boolean) = BalgramGeneralConfig.setDisableNotificationDelay(value)
    @JvmStatic
    fun isZalgoFilterEnabled(): Boolean = BalgramGeneralConfig.isZalgoFilterEnabled()
    @JvmStatic
    fun setZalgoFilterEnabled(value: Boolean) = BalgramGeneralConfig.setZalgoFilterEnabled(value)
    @JvmStatic
    fun getDownloadSpeedBoost(): Int = BalgramGeneralConfig.getDownloadSpeedBoost()
    @JvmStatic
    fun setDownloadSpeedBoost(level: Int) = BalgramGeneralConfig.setDownloadSpeedBoost(level)
    @JvmStatic
    fun isUploadSpeedBoost(): Boolean = BalgramGeneralConfig.isUploadSpeedBoost()
    @JvmStatic
    fun setUploadSpeedBoost(value: Boolean) = BalgramGeneralConfig.setUploadSpeedBoost(value)
    @JvmStatic
    fun getSaveFolderName(): String = BalgramGeneralConfig.getSaveFolderName()
    @JvmStatic
    fun setSaveFolderName(name: String) = BalgramGeneralConfig.setSaveFolderName(name)
    @JvmStatic
    fun isRelativeOnlineTime(): Boolean = BalgramGeneralConfig.isRelativeOnlineTime()
    @JvmStatic
    fun setRelativeOnlineTime(value: Boolean) = BalgramGeneralConfig.setRelativeOnlineTime(value)
    @JvmStatic
    fun getDefaultProfileTab(): ProfileTab = BalgramGeneralConfig.getDefaultProfileTab()
    @JvmStatic
    fun setDefaultProfileTab(tab: ProfileTab) = BalgramGeneralConfig.setDefaultProfileTab(tab)
    @JvmStatic
    fun getShowIdAndDcMode(): Int = BalgramGeneralConfig.getShowIdAndDcMode()
    @JvmStatic
    fun setShowIdAndDcMode(mode: Int) = BalgramGeneralConfig.setShowIdAndDcMode(mode)
    @JvmStatic
    fun isHideArchive(): Boolean = BalgramGeneralConfig.isHideArchive()
    @JvmStatic
    fun setHideArchive(value: Boolean) = BalgramGeneralConfig.setHideArchive(value)
    @JvmStatic
    fun isOpenArchiveOnPull(): Boolean = BalgramGeneralConfig.isOpenArchiveOnPull()
    @JvmStatic
    fun setOpenArchiveOnPull(value: Boolean) = BalgramGeneralConfig.setOpenArchiveOnPull(value)
    @JvmStatic
    fun isDisableUnarchiveSwipe(): Boolean = BalgramGeneralConfig.isDisableUnarchiveSwipe()
    @JvmStatic
    fun setDisableUnarchiveSwipe(value: Boolean) = BalgramGeneralConfig.setDisableUnarchiveSwipe(value)
    // Confirm actions
    @JvmStatic
    fun isConfirmCalls(): Boolean = BalgramGeneralConfig.isConfirmCalls()
    @JvmStatic
    fun setConfirmCalls(value: Boolean) = BalgramGeneralConfig.setConfirmCalls(value)
    @JvmStatic
    fun isConfirmSendStickers(): Boolean = BalgramGeneralConfig.isConfirmSendStickers()
    @JvmStatic
    fun setConfirmSendStickers(value: Boolean) = BalgramGeneralConfig.setConfirmSendStickers(value)
    @JvmStatic
    fun isConfirmSendGifs(): Boolean = BalgramGeneralConfig.isConfirmSendGifs()
    @JvmStatic
    fun setConfirmSendGifs(value: Boolean) = BalgramGeneralConfig.setConfirmSendGifs(value)
    @JvmStatic
    fun isConfirmSendVoiceVideo(): Boolean = BalgramGeneralConfig.isConfirmSendVoiceVideo()
    @JvmStatic
    fun setConfirmSendVoiceVideo(value: Boolean) = BalgramGeneralConfig.setConfirmSendVoiceVideo(value)
    @JvmStatic
    fun isConfirmOpenLinks(): Boolean = BalgramGeneralConfig.isConfirmOpenLinks()
    @JvmStatic
    fun setConfirmOpenLinks(value: Boolean) = BalgramGeneralConfig.setConfirmOpenLinks(value)

    // --- Typed Stage 4: Chats & Media getters/setters ---
    @JvmStatic
    fun getStickerSizeDp(): Int = BalgramMediaConfig.getStickerSizeDp()
    @JvmStatic
    fun setStickerSizeDp(sizeDp: Int) = BalgramMediaConfig.setStickerSizeDp(sizeDp)
    @JvmStatic
    fun getStickerShape(): Int = BalgramMediaConfig.getStickerShape()
    @JvmStatic
    fun setStickerShape(shape: Int) = BalgramMediaConfig.setStickerShape(shape)
    @JvmStatic
    fun isStickerShowTime(): Boolean = BalgramMediaConfig.isStickerShowTime()
    @JvmStatic
    fun setStickerShowTime(value: Boolean) = BalgramMediaConfig.setStickerShowTime(value)
    @JvmStatic
    fun isUnlimitedRecentStickers(): Boolean = BalgramMediaConfig.isUnlimitedRecentStickers()
    @JvmStatic
    fun setUnlimitedRecentStickers(value: Boolean) = BalgramMediaConfig.setUnlimitedRecentStickers(value)
    @JvmStatic
    fun isEmojiPanelPinchZoomEnabled(): Boolean = BalgramMediaConfig.isEmojiPanelPinchZoomEnabled()
    @JvmStatic
    fun setEmojiPanelPinchZoomEnabled(value: Boolean) = BalgramMediaConfig.setEmojiPanelPinchZoomEnabled(value)
    @JvmStatic
    fun getStickersGridColumns(): Int = BalgramMediaConfig.getStickersGridColumns()
    @JvmStatic
    fun setStickersGridColumns(columns: Int) = BalgramMediaConfig.setStickersGridColumns(columns)
    @JvmStatic
    fun getEmojiGridColumns(): Int = BalgramMediaConfig.getEmojiGridColumns()
    @JvmStatic
    fun setEmojiGridColumns(columns: Int) = BalgramMediaConfig.setEmojiGridColumns(columns)
    @JvmStatic
    fun getGifsGridColumns(): Int = BalgramMediaConfig.getGifsGridColumns()
    @JvmStatic
    fun setGifsGridColumns(columns: Int) = BalgramMediaConfig.setGifsGridColumns(columns)
    @JvmStatic
    fun isHideReactions(): Boolean = BalgramChatsConfig.isHideReactions()
    @JvmStatic
    fun setHideReactions(value: Boolean) = BalgramChatsConfig.setHideReactions(value)
    @JvmStatic
    fun getDoubleTapIncoming(): DoubleTapAction = BalgramChatsConfig.getDoubleTapIncoming()
    @JvmStatic
    fun setDoubleTapIncoming(action: DoubleTapAction) = BalgramChatsConfig.setDoubleTapIncoming(action)
    @JvmStatic
    fun getDoubleTapOutgoing(): DoubleTapAction = BalgramChatsConfig.getDoubleTapOutgoing()
    @JvmStatic
    fun setDoubleTapOutgoing(action: DoubleTapAction) = BalgramChatsConfig.setDoubleTapOutgoing(action)
    @JvmStatic
    fun getSwipeAction(): SwipeAction = BalgramChatsConfig.getSwipeAction()
    @JvmStatic
    fun setSwipeAction(action: SwipeAction) = BalgramChatsConfig.setSwipeAction(action)
    @JvmStatic
    fun isSwipeLoop(): Boolean = BalgramChatsConfig.isSwipeLoop()
    @JvmStatic
    fun setSwipeLoop(value: Boolean) = BalgramChatsConfig.setSwipeLoop(value)
    @JvmStatic
    fun isSwipeReverseScroll(): Boolean = BalgramChatsConfig.isSwipeReverseScroll()
    @JvmStatic
    fun setSwipeReverseScroll(value: Boolean) = BalgramChatsConfig.setSwipeReverseScroll(value)
    @JvmStatic
    fun getSwipeEnabledActions(): List<SwipeAction> = BalgramChatsConfig.getSwipeEnabledActions()
    @JvmStatic
    fun getSwipeDisabledActions(): List<SwipeAction> = BalgramChatsConfig.getSwipeDisabledActions()
    @JvmStatic
    fun setSwipeActionsLists(enabled: List<SwipeAction>, disabled: List<SwipeAction>) = BalgramChatsConfig.setSwipeActionsLists(enabled, disabled)
    @JvmStatic
    fun getPrimarySwipeAction(): SwipeAction? = BalgramChatsConfig.getPrimarySwipeAction()

    // --- Message menu settings ---
    @JvmStatic
    fun getMessageMenuStyle(): MessageMenuStyle = BalgramChatsConfig.getMessageMenuStyle()
    @JvmStatic
    fun setMessageMenuStyle(style: MessageMenuStyle) = BalgramChatsConfig.setMessageMenuStyle(style)
    @JvmStatic
    fun isMsgMenuLiftMessage(): Boolean = BalgramChatsConfig.isMsgMenuLiftMessage()
    @JvmStatic
    fun setMsgMenuLiftMessage(value: Boolean) = BalgramChatsConfig.setMsgMenuLiftMessage(value)
    @JvmStatic
    fun isMsgMenuGroupActions(): Boolean = BalgramChatsConfig.isMsgMenuGroupActions()
    @JvmStatic
    fun setMsgMenuGroupActions(value: Boolean) = BalgramChatsConfig.setMsgMenuGroupActions(value)
    @JvmStatic
    fun isMsgMenuTts(): Boolean = BalgramChatsConfig.isMsgMenuTts()
    @JvmStatic
    fun setMsgMenuTts(value: Boolean) = BalgramChatsConfig.setMsgMenuTts(value)
    @JvmStatic
    fun isMsgMenuStt(): Boolean = BalgramChatsConfig.isMsgMenuStt()
    @JvmStatic
    fun setMsgMenuStt(value: Boolean) = BalgramChatsConfig.setMsgMenuStt(value)
    @JvmStatic
    fun isMsgMenuAi(): Boolean = BalgramChatsConfig.isMsgMenuAi()
    @JvmStatic
    fun setMsgMenuAi(value: Boolean) = BalgramChatsConfig.setMsgMenuAi(value)
    @JvmStatic
    fun isMsgMenuTranslate(): Boolean = BalgramChatsConfig.isMsgMenuTranslate()
    @JvmStatic
    fun setMsgMenuTranslate(value: Boolean) = BalgramChatsConfig.setMsgMenuTranslate(value)
    @JvmStatic
    fun isMsgMenuPin(): Boolean = BalgramChatsConfig.isMsgMenuPin()
    @JvmStatic
    fun setMsgMenuPin(value: Boolean) = BalgramChatsConfig.setMsgMenuPin(value)
    @JvmStatic
    fun isMsgMenuCopyLink(): Boolean = BalgramChatsConfig.isMsgMenuCopyLink()
    @JvmStatic
    fun setMsgMenuCopyLink(value: Boolean) = BalgramChatsConfig.setMsgMenuCopyLink(value)
    @JvmStatic
    fun isMsgMenuCopyPhoto(): Boolean = BalgramMediaConfig.isMsgMenuCopyPhoto()
    @JvmStatic
    fun setMsgMenuCopyPhoto(value: Boolean) = BalgramMediaConfig.setMsgMenuCopyPhoto(value)
    @JvmStatic
    fun isMsgMenuSave(): Boolean = BalgramChatsConfig.isMsgMenuSave()
    @JvmStatic
    fun setMsgMenuSave(value: Boolean) = BalgramChatsConfig.setMsgMenuSave(value)
    @JvmStatic
    fun isMsgMenuRepeat(): Boolean = BalgramChatsConfig.isMsgMenuRepeat()
    @JvmStatic
    fun setMsgMenuRepeat(value: Boolean) = BalgramChatsConfig.setMsgMenuRepeat(value)
    @JvmStatic
    fun isMsgMenuClear(): Boolean = BalgramChatsConfig.isMsgMenuClear()
    @JvmStatic
    fun setMsgMenuClear(value: Boolean) = BalgramChatsConfig.setMsgMenuClear(value)
    @JvmStatic
    fun isMsgMenuHistory(): Boolean = BalgramChatsConfig.isMsgMenuHistory()
    @JvmStatic
    fun setMsgMenuHistory(value: Boolean) = BalgramChatsConfig.setMsgMenuHistory(value)
    @JvmStatic
    fun isMsgMenuReport(): Boolean = BalgramChatsConfig.isMsgMenuReport()
    @JvmStatic
    fun setMsgMenuReport(value: Boolean) = BalgramChatsConfig.setMsgMenuReport(value)
    @JvmStatic
    fun isMsgMenuDetails(): Boolean = BalgramChatsConfig.isMsgMenuDetails()
    @JvmStatic
    fun setMsgMenuDetails(value: Boolean) = BalgramChatsConfig.setMsgMenuDetails(value)
    @JvmStatic
    fun isUnlimitedSelectionEnabled(): Boolean = BalgramMediaConfig.isUnlimitedSelectionEnabled()
    @JvmStatic
    fun setUnlimitedSelectionEnabled(value: Boolean) = BalgramMediaConfig.setUnlimitedSelectionEnabled(value)
    @JvmStatic
    fun isRemoveMessageTail(): Boolean = BalgramMediaConfig.isRemoveMessageTail()
    @JvmStatic
    fun setRemoveMessageTail(value: Boolean) = BalgramMediaConfig.setRemoveMessageTail(value)
    @JvmStatic
    fun isEditedAsIcon(): Boolean = BalgramMediaConfig.isEditedAsIcon()
    @JvmStatic
    fun setEditedAsIcon(value: Boolean) = BalgramMediaConfig.setEditedAsIcon(value)
    @JvmStatic
    fun isShowOnlineIndicator(): Boolean = BalgramMediaConfig.isShowOnlineIndicator()
    @JvmStatic
    fun setShowOnlineIndicator(value: Boolean) = BalgramMediaConfig.setShowOnlineIndicator(value)
    @JvmStatic
    fun isShowForwardCount(): Boolean = BalgramChatsConfig.isShowForwardCount()
    @JvmStatic
    fun setShowForwardCount(value: Boolean) = BalgramChatsConfig.setShowForwardCount(value)
    @JvmStatic
    fun isHideShareButton(): Boolean = BalgramMediaConfig.isHideShareButton()
    @JvmStatic
    fun setHideShareButton(value: Boolean) = BalgramMediaConfig.setHideShareButton(value)
    @JvmStatic
    fun isPollResultsBeforeVote(): Boolean = BalgramMediaConfig.isPollResultsBeforeVote()
    @JvmStatic
    fun setPollResultsBeforeVote(value: Boolean) = BalgramMediaConfig.setPollResultsBeforeVote(value)
    @JvmStatic
    fun isWideChannelPosts(): Boolean = BalgramChatsConfig.isWideChannelPosts()
    @JvmStatic
    fun setWideChannelPosts(value: Boolean) = BalgramChatsConfig.setWideChannelPosts(value)
    @JvmStatic
    fun isHideKeyboardOnScroll(): Boolean = BalgramMediaConfig.isHideKeyboardOnScroll()
    @JvmStatic
    fun setHideKeyboardOnScroll(value: Boolean) = BalgramMediaConfig.setHideKeyboardOnScroll(value)
    @JvmStatic
    fun isInteractiveKeyboardScrollEnabled(): Boolean = BalgramMediaConfig.isInteractiveKeyboardScrollEnabled()
    @JvmStatic
    fun setInteractiveKeyboardScrollEnabled(value: Boolean) = BalgramMediaConfig.setInteractiveKeyboardScrollEnabled(value)
    @JvmStatic
    fun isQuickAdminActions(): Boolean = BalgramMediaConfig.isQuickAdminActions()
    @JvmStatic
    fun setQuickAdminActions(value: Boolean) = BalgramMediaConfig.setQuickAdminActions(value)
    @JvmStatic
    fun isHideGreetingSticker(): Boolean = BalgramMediaConfig.isHideGreetingSticker()
    @JvmStatic
    fun setHideGreetingSticker(value: Boolean) = BalgramMediaConfig.setHideGreetingSticker(value)
    @JvmStatic
    fun isCommaAfterMention(): Boolean = BalgramMediaConfig.isCommaAfterMention()
    @JvmStatic
    fun setCommaAfterMention(value: Boolean) = BalgramMediaConfig.setCommaAfterMention(value)
    @JvmStatic
    fun isHideSendAsButton(): Boolean = BalgramMediaConfig.isHideSendAsButton()
    @JvmStatic
    fun setHideSendAsButton(value: Boolean) = BalgramMediaConfig.setHideSendAsButton(value)
    // Camera, Photo & Video
    @JvmStatic
    fun isUseCameraX(): Boolean = BalgramMediaConfig.isUseCameraX()
    @JvmStatic
    fun setUseCameraX(value: Boolean) = BalgramMediaConfig.setUseCameraX(value)
    @JvmStatic
    fun getVideoMsgCamera(): VideoMsgCamera = BalgramMediaConfig.getVideoMsgCamera()
    @JvmStatic
    fun setVideoMsgCamera(camera: VideoMsgCamera) = BalgramMediaConfig.setVideoMsgCamera(camera)
    @JvmStatic
    fun isRoundVideoRearDefault(): Boolean = BalgramMediaConfig.isRoundVideoRearDefault()
    @JvmStatic
    fun setRoundVideoRearDefault(value: Boolean) = BalgramMediaConfig.setRoundVideoRearDefault(value)
    @JvmStatic
    fun isRememberLastCamera(): Boolean = BalgramMediaConfig.isRememberLastCamera()
    @JvmStatic
    fun setRememberLastCamera(value: Boolean) = BalgramMediaConfig.setRememberLastCamera(value)
    @JvmStatic
    fun isShowZoomSlider(): Boolean = BalgramMediaConfig.isShowZoomSlider()
    @JvmStatic
    fun setShowZoomSlider(value: Boolean) = BalgramMediaConfig.setShowZoomSlider(value)
    @JvmStatic
    fun isStaticZoom(): Boolean = BalgramMediaConfig.isStaticZoom()
    @JvmStatic
    fun setStaticZoom(value: Boolean) = BalgramMediaConfig.setStaticZoom(value)
    @JvmStatic
    fun isAlwaysSendHd(): Boolean = BalgramMediaConfig.isAlwaysSendHd()
    @JvmStatic
    fun setAlwaysSendHd(value: Boolean) = BalgramMediaConfig.setAlwaysSendHd(value)
    @JvmStatic
    fun isHideCameraTile(): Boolean = BalgramMediaConfig.isHideCameraTile()
    @JvmStatic
    fun setHideCameraTile(value: Boolean) = BalgramMediaConfig.setHideCameraTile(value)
    @JvmStatic
    fun isCompactCameraButton(): Boolean = BalgramMediaConfig.isCompactCameraButton()
    @JvmStatic
    fun setCompactCameraButton(value: Boolean) = BalgramMediaConfig.setCompactCameraButton(value)
    @JvmStatic
    fun isGifSeekbarEnabled(): Boolean = BalgramMediaConfig.isGifSeekbarEnabled()
    @JvmStatic
    fun setGifSeekbarEnabled(value: Boolean) = BalgramMediaConfig.setGifSeekbarEnabled(value)
    @JvmStatic
    fun getDoubleTapSeekSeconds(): Int = BalgramMediaConfig.getDoubleTapSeekSeconds()
    @JvmStatic
    fun setDoubleTapSeekSeconds(seconds: Int) = BalgramMediaConfig.setDoubleTapSeekSeconds(seconds)
    @JvmStatic
    fun isPreferOriginalQuality(): Boolean = BalgramMediaConfig.isPreferOriginalQuality()
    @JvmStatic
    fun setPreferOriginalQuality(value: Boolean) = BalgramMediaConfig.setPreferOriginalQuality(value)
    @JvmStatic
    fun isPipOnSwipe(): Boolean = BalgramChatsConfig.isPipOnSwipe()
    @JvmStatic
    fun setPipOnSwipe(value: Boolean) = BalgramChatsConfig.setPipOnSwipe(value)
    @JvmStatic
    fun getDefaultFolderId(): Int = BalgramChatsConfig.getDefaultFolderId()
    @JvmStatic
    fun setDefaultFolderId(folderId: Int) = BalgramChatsConfig.setDefaultFolderId(folderId)
    @JvmStatic
    fun getMessageMenuStyleMode(): Int = BalgramChatsConfig.getMessageMenuStyleMode()
    @JvmStatic
    fun setMessageMenuStyleMode(style: Int) = BalgramChatsConfig.setMessageMenuStyleMode(style)
    @JvmStatic
    fun isMessageMenuFocus(): Boolean = BalgramChatsConfig.isMessageMenuFocus()
    @JvmStatic
    fun setMessageMenuFocus(value: Boolean) = BalgramChatsConfig.setMessageMenuFocus(value)
    @JvmStatic
    fun isMessageMenuBlurRaw(): Boolean = BalgramChatsConfig.isMessageMenuBlurRaw()
    @JvmStatic
    fun isMessageMenuBlur(): Boolean = BalgramChatsConfig.isMessageMenuBlur()
    @JvmStatic
    fun setMessageMenuBlur(value: Boolean) = BalgramChatsConfig.setMessageMenuBlur(value)
    @JvmStatic
    fun getMessageMenuTopLayout(): Int = BalgramChatsConfig.getMessageMenuTopLayout()
    @JvmStatic
    fun setMessageMenuTopLayout(layout: Int) = BalgramChatsConfig.setMessageMenuTopLayout(layout)
    @JvmStatic
    fun isChatUnlimitedSelectionEnabled(): Boolean = BalgramChatsConfig.isChatUnlimitedSelectionEnabled()
    @JvmStatic
    fun setChatUnlimitedSelectionEnabled(value: Boolean) = BalgramChatsConfig.setChatUnlimitedSelectionEnabled(value)
    @JvmStatic
    fun isSwipeMessageSelectionEnabled(): Boolean = BalgramChatsConfig.isSwipeMessageSelectionEnabled()
    @JvmStatic
    fun setSwipeMessageSelectionEnabled(value: Boolean) = BalgramChatsConfig.setSwipeMessageSelectionEnabled(value)
    @JvmStatic
    fun getEdgeScrollMaxMultiplier(): Float = BalgramChatsConfig.getEdgeScrollMaxMultiplier()
    @JvmStatic
    fun setEdgeScrollMaxMultiplier(value: Float) = BalgramChatsConfig.setEdgeScrollMaxMultiplier(value)
    @JvmStatic
    fun isUnmuteWithVolume(): Boolean = BalgramMediaConfig.isUnmuteWithVolume()
    @JvmStatic
    fun setUnmuteWithVolume(value: Boolean) = BalgramMediaConfig.setUnmuteWithVolume(value)
    @JvmStatic
    fun isVideoAutoPause(): Boolean = BalgramMediaConfig.isVideoAutoPause()
    @JvmStatic
    fun setVideoAutoPause(value: Boolean) = BalgramMediaConfig.setVideoAutoPause(value)
    @JvmStatic
    fun isVideoAutoPauseChat(): Boolean = BalgramMediaConfig.isVideoAutoPauseChat()
    @JvmStatic
    fun setVideoAutoPauseChat(value: Boolean) = BalgramMediaConfig.setVideoAutoPauseChat(value)
    @JvmStatic
    fun isVideoAutoPauseBackground(): Boolean = BalgramMediaConfig.isVideoAutoPauseBackground()
    @JvmStatic
    fun setVideoAutoPauseBackground(value: Boolean) = BalgramMediaConfig.setVideoAutoPauseBackground(value)
    @JvmStatic
    fun isVideoAutoPausePip(): Boolean = BalgramMediaConfig.isVideoAutoPausePip()
    @JvmStatic
    fun setVideoAutoPausePip(value: Boolean) = BalgramMediaConfig.setVideoAutoPausePip(value)

    // --- Typed Stage 4: Extra Appearance / Interface Tweaks ---
    @JvmStatic
    fun isUnifiedCornerRadius(): Boolean = BalgramThemeConfig.isUnifiedCornerRadius()
    @JvmStatic
    fun setUnifiedCornerRadius(value: Boolean) = BalgramThemeConfig.setUnifiedCornerRadius(value)
    @JvmStatic
    fun isCenterTitle(): Boolean = BalgramThemeConfig.isCenterTitle()
    @JvmStatic
    fun setCenterTitle(value: Boolean) = BalgramThemeConfig.setCenterTitle(value)
    @JvmStatic
    fun isHideSearchBar(): Boolean = BalgramThemeConfig.isHideSearchBar()
    @JvmStatic
    fun setHideSearchBar(value: Boolean) = BalgramThemeConfig.setHideSearchBar(value)
    @JvmStatic
    fun isMiniSenderAvatars(): Boolean = BalgramThemeConfig.isMiniSenderAvatars()
    @JvmStatic
    fun setMiniSenderAvatars(value: Boolean) = BalgramThemeConfig.setMiniSenderAvatars(value)
    @JvmStatic
    fun getFolderTitlesStyle(): Int = BalgramThemeConfig.getFolderTitlesStyle()
    @JvmStatic
    fun setFolderTitlesStyle(style: Int) = BalgramThemeConfig.setFolderTitlesStyle(style)
    @JvmStatic
    fun isShowFolderCounters(): Boolean = BalgramThemeConfig.isShowFolderCounters()
    @JvmStatic
    fun setShowFolderCounters(value: Boolean) = BalgramThemeConfig.setShowFolderCounters(value)
    @JvmStatic
    fun getSectionCornerRadiusDp(): Int = BalgramThemeConfig.getSectionCornerRadiusDp()
    @JvmStatic
    fun setSectionCornerRadiusDp(radiusDp: Int) = BalgramThemeConfig.setSectionCornerRadiusDp(radiusDp)
    @JvmStatic
    fun isSystemEmoji(): Boolean = BalgramThemeConfig.isSystemEmoji()
    @JvmStatic
    fun setSystemEmoji(value: Boolean) = BalgramThemeConfig.setSystemEmoji(value)
    @JvmStatic
    fun isPerChatThemes(): Boolean = BalgramThemeConfig.isPerChatThemes()
    @JvmStatic
    fun setPerChatThemes(value: Boolean) = BalgramThemeConfig.setPerChatThemes(value)

    // --- Typed Stage 4: Privacy ---
    @JvmStatic
    fun isHideBotsInBlocked(): Boolean = BalgramAiSecurityConfig.isHideBotsInBlocked()
    @JvmStatic
    fun setHideBotsInBlocked(value: Boolean) = BalgramAiSecurityConfig.setHideBotsInBlocked(value)

    // --- Typed Stage 5.1: AI Assistant ---
    @JvmStatic
    fun isAiEnabled(): Boolean = BalgramAiSecurityConfig.isAiEnabled()
    @JvmStatic
    fun setAiEnabled(value: Boolean) = BalgramAiSecurityConfig.setAiEnabled(value)
    @JvmStatic
    fun getAiProvider(): AiProvider = BalgramAiSecurityConfig.getAiProvider()
    @JvmStatic
    fun setAiProvider(provider: AiProvider) = BalgramAiSecurityConfig.setAiProvider(provider)
    @JvmStatic
    fun getAiPreset(): AiPreset = BalgramAiSecurityConfig.getAiPreset()
    @JvmStatic
    fun setAiPreset(preset: AiPreset) = BalgramAiSecurityConfig.setAiPreset(preset)
    @JvmStatic
    fun getAiBaseUrl(): String = BalgramAiSecurityConfig.getAiBaseUrl()
    @JvmStatic
    fun setAiBaseUrl(value: String) = BalgramAiSecurityConfig.setAiBaseUrl(value)
    @JvmStatic
    fun getAiApiKey(): String = BalgramAiSecurityConfig.getAiApiKey()
    @JvmStatic
    fun setAiApiKey(value: String) = BalgramAiSecurityConfig.setAiApiKey(value)
    @JvmStatic
    fun getAiModel(): String = BalgramAiSecurityConfig.getAiModel()
    @JvmStatic
    fun setAiModel(value: String) = BalgramAiSecurityConfig.setAiModel(value)
    @JvmStatic
    fun getAiSystemPrompt(): String = BalgramAiSecurityConfig.getAiSystemPrompt()
    @JvmStatic
    fun setAiSystemPrompt(value: String) = BalgramAiSecurityConfig.setAiSystemPrompt(value)
    @JvmStatic
    fun getAiTemperaturePercent(): Int = BalgramAiSecurityConfig.getAiTemperaturePercent()
    @JvmStatic
    fun setAiTemperaturePercent(value: Int) = BalgramAiSecurityConfig.setAiTemperaturePercent(value)
    @JvmStatic
    fun getAiTemperature(): Float = BalgramAiSecurityConfig.getAiTemperature()
    @JvmStatic
    fun getAiServicesJson(): String = BalgramAiSecurityConfig.getAiServicesJson()
    @JvmStatic
    fun setAiServicesJson(json: String) = BalgramAiSecurityConfig.setAiServicesJson(json)
    @JvmStatic
    fun getAiActiveServiceId(): String = BalgramAiSecurityConfig.getAiActiveServiceId()
    @JvmStatic
    fun setAiActiveServiceId(id: String) = BalgramAiSecurityConfig.setAiActiveServiceId(id)
    @JvmStatic
    fun isAiAutoRetryParams(): Boolean = BalgramAiSecurityConfig.isAiAutoRetryParams()
    @JvmStatic
    fun setAiAutoRetryParams(value: Boolean) = BalgramAiSecurityConfig.setAiAutoRetryParams(value)
    @JvmStatic
    fun getAiRolesJson(): String = BalgramAiSecurityConfig.getAiRolesJson()
    @JvmStatic
    fun setAiRolesJson(json: String) = BalgramAiSecurityConfig.setAiRolesJson(json)
    @JvmStatic
    fun getAiActiveRoleId(): String = BalgramAiSecurityConfig.getAiActiveRoleId()
    @JvmStatic
    fun setAiActiveRoleId(id: String) = BalgramAiSecurityConfig.setAiActiveRoleId(id)
    @JvmStatic
    fun getAiHistoryLimit(): Int = BalgramAiSecurityConfig.getAiHistoryLimit()
    @JvmStatic
    fun setAiHistoryLimit(limit: Int) = BalgramAiSecurityConfig.setAiHistoryLimit(limit)
    @JvmStatic
    fun isAiTgEditorEnabled(): Boolean = BalgramAiSecurityConfig.isAiTgEditorEnabled()
    @JvmStatic
    fun setAiTgEditorEnabled(value: Boolean) = BalgramAiSecurityConfig.setAiTgEditorEnabled(value)
    @JvmStatic
    fun isAiTgSummaryEnabled(): Boolean = BalgramAiSecurityConfig.isAiTgSummaryEnabled()
    @JvmStatic
    fun setAiTgSummaryEnabled(value: Boolean) = BalgramAiSecurityConfig.setAiTgSummaryEnabled(value)
    @JvmStatic
    fun isAiStreaming(): Boolean = BalgramAiSecurityConfig.isAiStreaming()
    @JvmStatic
    fun setAiStreaming(value: Boolean) = BalgramAiSecurityConfig.setAiStreaming(value)
    @JvmStatic
    fun isAiResponseOnly(): Boolean = BalgramAiSecurityConfig.isAiResponseOnly()
    @JvmStatic
    fun setAiResponseOnly(value: Boolean) = BalgramAiSecurityConfig.setAiResponseOnly(value)
    @JvmStatic
    fun isAiReplyAsQuote(): Boolean = BalgramAiSecurityConfig.isAiReplyAsQuote()
    @JvmStatic
    fun setAiReplyAsQuote(value: Boolean) = BalgramAiSecurityConfig.setAiReplyAsQuote(value)

    // --- Typed Stage 5.2: Speech (STT & TTS) ---
    @JvmStatic
    fun isSttEnabled(): Boolean = BalgramAiSecurityConfig.isSttEnabled()
    @JvmStatic
    fun setSttEnabled(value: Boolean) = BalgramAiSecurityConfig.setSttEnabled(value)
    @JvmStatic
    fun getSttEngine(): SttEngine = BalgramAiSecurityConfig.getSttEngine()
    @JvmStatic
    fun setSttEngine(engine: SttEngine) = BalgramAiSecurityConfig.setSttEngine(engine)
    @JvmStatic
    fun getSttGroqApiKey(): String = BalgramAiSecurityConfig.getSttGroqApiKey()
    @JvmStatic
    fun setSttGroqApiKey(key: String) = BalgramAiSecurityConfig.setSttGroqApiKey(key)
    @JvmStatic
    fun getSttGroqModel(): SttGroqModel = BalgramAiSecurityConfig.getSttGroqModel()
    @JvmStatic
    fun setSttGroqModel(model: SttGroqModel) = BalgramAiSecurityConfig.setSttGroqModel(model)
    @JvmStatic
    fun getSttLanguage(): SttLanguage = BalgramAiSecurityConfig.getSttLanguage()
    @JvmStatic
    fun setSttLanguage(language: SttLanguage) = BalgramAiSecurityConfig.setSttLanguage(language)
    @JvmStatic
    fun getSttLocalModelPath(): String = BalgramAiSecurityConfig.getSttLocalModelPath()
    @JvmStatic
    fun setSttLocalModelPath(path: String) = BalgramAiSecurityConfig.setSttLocalModelPath(path)
    @JvmStatic
    fun getSttLocalModelName(): String = BalgramAiSecurityConfig.getSttLocalModelName()
    @JvmStatic
    fun setSttLocalModelName(name: String) = BalgramAiSecurityConfig.setSttLocalModelName(name)
    @JvmStatic
    fun isTtsEnabled(): Boolean = BalgramAiSecurityConfig.isTtsEnabled()
    @JvmStatic
    fun setTtsEnabled(value: Boolean) = BalgramAiSecurityConfig.setTtsEnabled(value)
    @JvmStatic
    fun getTtsVoiceName(): String = BalgramAiSecurityConfig.getTtsVoiceName()
    @JvmStatic
    fun setTtsVoiceName(name: String) = BalgramAiSecurityConfig.setTtsVoiceName(name)
    @JvmStatic
    fun getTtsSpeechRatePercent(): Int = BalgramAiSecurityConfig.getTtsSpeechRatePercent()
    @JvmStatic
    fun setTtsSpeechRatePercent(percent: Int) = BalgramAiSecurityConfig.setTtsSpeechRatePercent(percent)
    @JvmStatic
    fun getTtsSpeechRate(): Float = BalgramAiSecurityConfig.getTtsSpeechRate()
    @JvmStatic
    fun getTtsPitchPercent(): Int = BalgramAiSecurityConfig.getTtsPitchPercent()
    @JvmStatic
    fun setTtsPitchPercent(percent: Int) = BalgramAiSecurityConfig.setTtsPitchPercent(percent)
    @JvmStatic
    fun getTtsPitch(): Float = BalgramAiSecurityConfig.getTtsPitch()

    // --- Independent Ad Hiding ---
    @JvmStatic
    fun isHideAdsEnabled(): Boolean = BalgramGeneralConfig.isHideAdsEnabled()
    @JvmStatic
    fun setHideAdsEnabled(value: Boolean) = BalgramGeneralConfig.setHideAdsEnabled(value)

    // --- Legacy Local Premium (removed — safe no-ops for backward compatibility) ---
    @JvmStatic
    fun isLocalPremiumEnabled(): Boolean = BalgramGeneralConfig.isLocalPremiumEnabled()
    @JvmStatic
    fun setLocalPremiumEnabled(value: Boolean) = BalgramGeneralConfig.setLocalPremiumEnabled(value)
    @JvmStatic
    fun isLocalPremiumHideAds(): Boolean = BalgramGeneralConfig.isLocalPremiumHideAds()
    @JvmStatic
    fun setLocalPremiumHideAds(value: Boolean) = BalgramGeneralConfig.setLocalPremiumHideAds(value)
    @JvmStatic
    fun isLocalPremiumUnlockIcons(): Boolean = BalgramGeneralConfig.isLocalPremiumUnlockIcons()
    @JvmStatic
    fun setLocalPremiumUnlockIcons(value: Boolean) = BalgramGeneralConfig.setLocalPremiumUnlockIcons(value)
    @JvmStatic
    fun isLocalPremiumEmojiStatus(): Boolean = BalgramGeneralConfig.isLocalPremiumEmojiStatus()
    @JvmStatic
    fun setLocalPremiumEmojiStatus(value: Boolean) = BalgramGeneralConfig.setLocalPremiumEmojiStatus(value)
    @JvmStatic
    fun isLocalPremiumEmoji(): Boolean = BalgramGeneralConfig.isLocalPremiumEmoji()
    @JvmStatic
    fun setLocalPremiumEmoji(value: Boolean) = BalgramGeneralConfig.setLocalPremiumEmoji(value)
    @JvmStatic
    fun isLocalPremiumHidePromo(): Boolean = BalgramGeneralConfig.isLocalPremiumHidePromo()
    @JvmStatic
    fun setLocalPremiumHidePromo(value: Boolean) = BalgramGeneralConfig.setLocalPremiumHidePromo(value)
    @JvmStatic
    fun isLocalPremiumRemoveUiLimits(): Boolean = BalgramGeneralConfig.isLocalPremiumRemoveUiLimits()
    @JvmStatic
    fun setLocalPremiumRemoveUiLimits(value: Boolean) = BalgramGeneralConfig.setLocalPremiumRemoveUiLimits(value)
    @JvmStatic
    fun isLocalPremiumBadge(): Boolean = BalgramGeneralConfig.isLocalPremiumBadge()
    @JvmStatic
    fun setLocalPremiumBadge(value: Boolean) = BalgramGeneralConfig.setLocalPremiumBadge(value)
    @JvmStatic
    fun getLocalPremiumStatusDocId(): Long = BalgramGeneralConfig.getLocalPremiumStatusDocId()
    @JvmStatic
    fun setLocalPremiumStatusDocId(docId: Long) = BalgramGeneralConfig.setLocalPremiumStatusDocId(docId)
    @JvmStatic
    fun getLocalPremiumNameColorId(): Int = BalgramGeneralConfig.getLocalPremiumNameColorId()
    @JvmStatic
    fun setLocalPremiumNameColorId(colorId: Int) = BalgramGeneralConfig.setLocalPremiumNameColorId(colorId)
    @JvmStatic
    fun getLocalPremiumNameEmojiId(): Long = BalgramGeneralConfig.getLocalPremiumNameEmojiId()
    @JvmStatic
    fun setLocalPremiumNameEmojiId(emojiId: Long) = BalgramGeneralConfig.setLocalPremiumNameEmojiId(emojiId)
    @JvmStatic
    fun getLocalPremiumProfileColorId(): Int = BalgramGeneralConfig.getLocalPremiumProfileColorId()
    @JvmStatic
    fun setLocalPremiumProfileColorId(colorId: Int) = BalgramGeneralConfig.setLocalPremiumProfileColorId(colorId)
    @JvmStatic
    fun getLocalPremiumProfileEmojiId(): Long = BalgramGeneralConfig.getLocalPremiumProfileEmojiId()
    @JvmStatic
    fun setLocalPremiumProfileEmojiId(emojiId: Long) = BalgramGeneralConfig.setLocalPremiumProfileEmojiId(emojiId)

    // --- Typed Stage 6: Analytics & Crashlogs ---
    @JvmStatic
    fun isAnalyticsEnabled(): Boolean = BalgramAiSecurityConfig.isAnalyticsEnabled()
    @JvmStatic
    fun setAnalyticsEnabled(value: Boolean) = BalgramAiSecurityConfig.setAnalyticsEnabled(value)
    @JvmStatic
    fun isTelemetryConsentShown(): Boolean = BalgramAiSecurityConfig.isTelemetryConsentShown()
    @JvmStatic
    fun setTelemetryConsentShown(value: Boolean) = BalgramAiSecurityConfig.setTelemetryConsentShown(value)

    // --- Typed Stage 2: Ayu DB encryption & retention TTL ---
    @JvmStatic
    fun isAyuDbEncryptionEnabled(): Boolean = BalgramGhostConfig.isAyuDbEncryptionEnabled()
    @JvmStatic
    fun setAyuDbEncryptionEnabled(value: Boolean) = BalgramGhostConfig.setAyuDbEncryptionEnabled(value)
    @JvmStatic
    fun getAyuRetentionDays(): Int = BalgramGhostConfig.getAyuRetentionDays()
    @JvmStatic
    fun setAyuRetentionDays(days: Int) = BalgramGhostConfig.setAyuRetentionDays(days)
    @JvmStatic
    fun getAyuLastPruneMs(): Long = BalgramGhostConfig.getAyuLastPruneMs()
    @JvmStatic
    fun setAyuLastPruneMs(timestampMs: Long) = BalgramGhostConfig.setAyuLastPruneMs(timestampMs)
    @JvmStatic
    fun getAnalyticsInstallId(): String = BalgramAiSecurityConfig.getAnalyticsInstallId()
    @JvmStatic
    fun setAnalyticsInstallId(value: String) = BalgramAiSecurityConfig.setAnalyticsInstallId(value)
    @JvmStatic
    fun getAnalyticsLastAppStart(): Long = BalgramAiSecurityConfig.getAnalyticsLastAppStart()
    @JvmStatic
    fun setAnalyticsLastAppStart(timestampMs: Long) = BalgramAiSecurityConfig.setAnalyticsLastAppStart(timestampMs)
    @JvmStatic
    fun getAnalyticsLastSentDate(): String = BalgramAiSecurityConfig.getAnalyticsLastSentDate()
    @JvmStatic
    fun setAnalyticsLastSentDate(utcDate: String) = BalgramAiSecurityConfig.setAnalyticsLastSentDate(utcDate)
    @JvmStatic
    fun getAnalyticsLastAttemptMs(): Long = BalgramAiSecurityConfig.getAnalyticsLastAttemptMs()
    @JvmStatic
    fun setAnalyticsLastAttemptMs(timestampMs: Long) = BalgramAiSecurityConfig.setAnalyticsLastAttemptMs(timestampMs)
    @JvmStatic
    fun getAnalyticsLastError(): String = BalgramAiSecurityConfig.getAnalyticsLastError()
    @JvmStatic
    fun setAnalyticsLastError(error: String) = BalgramAiSecurityConfig.setAnalyticsLastError(error)
    @JvmStatic
    fun getAnalyticsLastSource(): String = BalgramAiSecurityConfig.getAnalyticsLastSource()
    @JvmStatic
    fun setAnalyticsLastSource(source: String) = BalgramAiSecurityConfig.setAnalyticsLastSource(source)

    // --- Noise suppression ---
    @JvmStatic
    fun isNoiseSuppressionEnabled(): Boolean = BalgramMediaConfig.isNoiseSuppressionEnabled()
    @JvmStatic
    fun setNoiseSuppressionEnabled(enabled: Boolean) = BalgramMediaConfig.setNoiseSuppressionEnabled(enabled)
    @JvmStatic
    fun getNoiseSuppressionLevel(): NoiseSuppressionLevel = BalgramMediaConfig.getNoiseSuppressionLevel()
    @JvmStatic
    fun setNoiseSuppressionLevel(level: NoiseSuppressionLevel) = BalgramMediaConfig.setNoiseSuppressionLevel(level)
    @JvmStatic
    fun getNoiseSuppressionStrengthPercent(): Int = BalgramMediaConfig.getNoiseSuppressionStrengthPercent()

    // --- Round video front-camera screen flash ---
    @JvmStatic
    fun isRoundVideoFlashEnabled(): Boolean = BalgramMediaConfig.isRoundVideoFlashEnabled()
    @JvmStatic
    fun setRoundVideoFlashEnabled(enabled: Boolean) = BalgramMediaConfig.setRoundVideoFlashEnabled(enabled)
    @JvmStatic
    fun getRoundVideoFlashColor(): RoundVideoFlashColor = BalgramMediaConfig.getRoundVideoFlashColor()
    @JvmStatic
    fun setRoundVideoFlashColor(color: RoundVideoFlashColor) = BalgramMediaConfig.setRoundVideoFlashColor(color)
    @JvmStatic
    fun isRoundVideoFlashUseCustom(): Boolean = BalgramMediaConfig.isRoundVideoFlashUseCustom()
    @JvmStatic
    fun getRoundVideoFlashCustomColor(): Int = BalgramMediaConfig.getRoundVideoFlashCustomColor()
    @JvmStatic
    fun setRoundVideoFlashCustomColor(argb: Int) = BalgramMediaConfig.setRoundVideoFlashCustomColor(argb)
    @JvmStatic
    fun getRoundVideoFlashEffectiveColor(): Int = BalgramMediaConfig.getRoundVideoFlashEffectiveColor()
    @JvmStatic
    fun isNoticeDismissed(noticeId: String): Boolean = BalgramMediaConfig.isNoticeDismissed(noticeId)
    @JvmStatic
    fun dismissNoticeId(noticeId: String) = BalgramMediaConfig.dismissNoticeId(noticeId)
    @JvmStatic
    fun getAnalyticsLastStatus(): String = BalgramAiSecurityConfig.getAnalyticsLastStatus()
    @JvmStatic
    fun setAnalyticsLastStatus(status: String) = BalgramAiSecurityConfig.setAnalyticsLastStatus(status)
    @JvmStatic
    fun isCrashUploadEnabled(): Boolean = BalgramAiSecurityConfig.isCrashUploadEnabled()
    @JvmStatic
    fun setCrashUploadEnabled(value: Boolean) = BalgramAiSecurityConfig.setCrashUploadEnabled(value)
    @JvmStatic
    fun getCrashLastSentFile(): String = BalgramAiSecurityConfig.getCrashLastSentFile()
    @JvmStatic
    fun setCrashLastSentFile(fileName: String) = BalgramAiSecurityConfig.setCrashLastSentFile(fileName)

    // --- Typed Run B: Advanced Music Player ---
    @JvmStatic
    fun isPlayerAdaptiveBg(): Boolean = BalgramPlayerConfig.isPlayerAdaptiveBg()
    @JvmStatic
    fun setPlayerAdaptiveBg(value: Boolean) = BalgramPlayerConfig.setPlayerAdaptiveBg(value)
    @JvmStatic
    fun isPlayerQuickBar(): Boolean = BalgramPlayerConfig.isPlayerQuickBar()
    @JvmStatic
    fun setPlayerQuickBar(value: Boolean) = BalgramPlayerConfig.setPlayerQuickBar(value)
    @JvmStatic
    fun isPlayerSaveLongPos(): Boolean = BalgramPlayerConfig.isPlayerSaveLongPos()
    @JvmStatic
    fun setPlayerSaveLongPos(value: Boolean) = BalgramPlayerConfig.setPlayerSaveLongPos(value)
    @JvmStatic
    fun getPlayerLongPosThresholdMin(): Int = BalgramPlayerConfig.getPlayerLongPosThresholdMin()
    @JvmStatic
    fun setPlayerLongPosThresholdMin(minutes: Int) = BalgramPlayerConfig.setPlayerLongPosThresholdMin(minutes)
    @JvmStatic
    fun isPlayerRecapTracking(): Boolean = BalgramPlayerConfig.isPlayerRecapTracking()
    @JvmStatic
    fun setPlayerRecapTracking(value: Boolean) = BalgramPlayerConfig.setPlayerRecapTracking(value)
    @JvmStatic
    fun isDynamicMusicPlayerEnabled(): Boolean = BalgramPlayerConfig.isDynamicMusicPlayerEnabled()
    @JvmStatic
    fun setDynamicMusicPlayerEnabled(value: Boolean) = BalgramPlayerConfig.setDynamicMusicPlayerEnabled(value)
    @JvmStatic
    fun isMusicFullscreenMode(): Boolean = BalgramPlayerConfig.isMusicFullscreenMode()
    @JvmStatic
    fun setMusicFullscreenMode(value: Boolean) = BalgramPlayerConfig.setMusicFullscreenMode(value)
    @JvmStatic
    fun isMusicHideStatusBar(): Boolean = BalgramPlayerConfig.isMusicHideStatusBar()
    @JvmStatic
    fun setMusicHideStatusBar(value: Boolean) = BalgramPlayerConfig.setMusicHideStatusBar(value)
    @JvmStatic
    fun isMusicWordByWordLyrics(): Boolean = BalgramPlayerConfig.isMusicWordByWordLyrics()
    @JvmStatic
    fun setMusicWordByWordLyrics(value: Boolean) = BalgramPlayerConfig.setMusicWordByWordLyrics(value)
    @JvmStatic
    fun isMusicHqCovers(): Boolean = BalgramPlayerConfig.isMusicHqCovers()
    @JvmStatic
    fun setMusicHqCovers(value: Boolean) = BalgramPlayerConfig.setMusicHqCovers(value)

    // --- Typed Run B: Wallet Card Customization ---
    @JvmStatic
    fun getWalletCardCustomJson(): String = BalgramThemeConfig.getWalletCardCustomJson()
    @JvmStatic
    fun setWalletCardCustomJson(json: String) = BalgramThemeConfig.setWalletCardCustomJson(json)

    // --- Legacy Local Telegram Business (removed — safe no-ops) ---
    @JvmStatic
    fun isLocalBusinessEnabled(): Boolean = BalgramGeneralConfig.isLocalBusinessEnabled()
    @JvmStatic
    fun setLocalBusinessEnabled(value: Boolean) = BalgramGeneralConfig.setLocalBusinessEnabled(value)
    @JvmStatic
    fun getLocalBusinessDataJson(): String = BalgramGeneralConfig.getLocalBusinessDataJson()
    @JvmStatic
    fun setLocalBusinessDataJson(json: String) = BalgramGeneralConfig.setLocalBusinessDataJson(json)
    @JvmStatic
    fun getLocalBusinessStateJson(): String = BalgramGeneralConfig.getLocalBusinessStateJson()
    @JvmStatic
    fun setLocalBusinessStateJson(json: String) = BalgramGeneralConfig.setLocalBusinessStateJson(json)

    // --- Typed Element Ordering (Dock, Drawer, Dialogs Menu / Header) ---
    @JvmStatic
    fun getDockOrderCsv(): String = BalgramThemeConfig.getDockOrderCsv()
    @JvmStatic
    fun getDockOrder(): List<String> = BalgramThemeConfig.getDockOrder()
    @JvmStatic
    fun setDockOrder(keys: List<String>) = BalgramThemeConfig.setDockOrder(keys)
    @JvmStatic
    fun resetDockOrder() = BalgramThemeConfig.resetDockOrder()
    @JvmStatic
    fun getDrawerOrderCsv(): String = BalgramThemeConfig.getDrawerOrderCsv()
    @JvmStatic
    fun getDrawerOrder(): List<String> = BalgramThemeConfig.getDrawerOrder()
    @JvmStatic
    fun setDrawerOrder(keys: List<String>) = BalgramThemeConfig.setDrawerOrder(keys)
    @JvmStatic
    fun resetDrawerOrder() = BalgramThemeConfig.resetDrawerOrder()
    @JvmStatic
    fun getDialogsMenuOrderCsv(): String = BalgramThemeConfig.getDialogsMenuOrderCsv()
    @JvmStatic
    fun getDialogsMenuOrder(): List<String> = BalgramThemeConfig.getDialogsMenuOrder()
    @JvmStatic
    fun setDialogsMenuOrder(keys: List<String>) = BalgramThemeConfig.setDialogsMenuOrder(keys)
    @JvmStatic
    fun resetDialogsMenuOrder() = BalgramThemeConfig.resetDialogsMenuOrder()

    // --- Typed No Referral ---
    @JvmStatic
    fun isNoRefHighlightEnabled(): Boolean = BalgramChatsConfig.isNoRefHighlightEnabled()
    @JvmStatic
    fun setNoRefHighlightEnabled(value: Boolean) = BalgramChatsConfig.setNoRefHighlightEnabled(value)
    @JvmStatic
    fun getNoRefHighlightColor(): Int = BalgramChatsConfig.getNoRefHighlightColor()
    @JvmStatic
    fun setNoRefHighlightColor(color: Int) = BalgramChatsConfig.setNoRefHighlightColor(color)
    @JvmStatic
    fun isNoRefAskOnOpen(): Boolean = BalgramChatsConfig.isNoRefAskOnOpen()
    @JvmStatic
    fun setNoRefAskOnOpen(value: Boolean) = BalgramChatsConfig.setNoRefAskOnOpen(value)
    @JvmStatic
    fun isNoRefOpenBotWithoutRef(): Boolean = BalgramChatsConfig.isNoRefOpenBotWithoutRef()
    @JvmStatic
    fun setNoRefOpenBotWithoutRef(value: Boolean) = BalgramChatsConfig.setNoRefOpenBotWithoutRef(value)
    @JvmStatic
    fun isNoRefOnlySelectedChats(): Boolean = BalgramChatsConfig.isNoRefOnlySelectedChats()
    @JvmStatic
    fun setNoRefOnlySelectedChats(value: Boolean) = BalgramChatsConfig.setNoRefOnlySelectedChats(value)
    @JvmStatic
    fun getNoRefChatIds(): String = BalgramChatsConfig.getNoRefChatIds()
    @JvmStatic
    fun setNoRefChatIds(csv: String) = BalgramChatsConfig.setNoRefChatIds(csv)

    // --- Typed Seasonal & Holiday decorations ---
    @JvmStatic
    fun isSeasonalDecorationsEnabled(): Boolean = BalgramThemeConfig.isSeasonalDecorationsEnabled()
    @JvmStatic
    fun setSeasonalDecorationsEnabled(enabled: Boolean) = BalgramThemeConfig.setSeasonalDecorationsEnabled(enabled)
    @JvmStatic
    fun hasSeasonalCache(): Boolean = BalgramThemeConfig.hasSeasonalCache()
    @JvmStatic
    fun getSeasonalMode(): String = BalgramThemeConfig.getSeasonalMode()
    @JvmStatic
    fun getSeasonalTheme(): String = BalgramThemeConfig.getSeasonalTheme()
    @JvmStatic
    fun getSeasonalResolvedTheme(): String = BalgramThemeConfig.getSeasonalResolvedTheme()
    @JvmStatic
    fun getSeasonalLastSyncMs(): Long = BalgramThemeConfig.getSeasonalLastSyncMs()
    @JvmStatic
    fun setSeasonalCache(mode: String, theme: String, resolvedTheme: String, syncTimeMs: Long) = BalgramThemeConfig.setSeasonalCache(mode, theme, resolvedTheme, syncTimeMs)

    // --- Typed Global Icon Packs ---
    @JvmStatic
    fun getIconPackId(): String = BalgramThemeConfig.getIconPackId()
    @JvmStatic
    fun setIconPackId(packId: String) = BalgramThemeConfig.setIconPackId(packId)
    @JvmStatic
    fun isSeasonalIconsSyncEnabled(): Boolean = BalgramThemeConfig.isSeasonalIconsSyncEnabled()
    @JvmStatic
    fun setSeasonalIconsSyncEnabled(enabled: Boolean) = BalgramThemeConfig.setSeasonalIconsSyncEnabled(enabled)

    // --- Typed Stage 5 Wave 2A: Extended text size reduction ---
    @JvmStatic
    fun isMinFontSizeOverride(): Boolean = BalgramThemeConfig.isMinFontSizeOverride()
    @JvmStatic
    fun setMinFontSizeOverride(value: Boolean) = BalgramThemeConfig.setMinFontSizeOverride(value)
    @JvmStatic
    fun getAppUiFontScale(): Float = BalgramThemeConfig.getAppUiFontScale()
    @JvmStatic
    fun setAppUiFontScale(scale: Float) = BalgramThemeConfig.setAppUiFontScale(scale)

    // --- Typed Stage 5 Wave 2A: Bubble stroke & size scale scaffolding ---
    @JvmStatic
    fun isBubbleStrokeEnabled(): Boolean = BalgramThemeConfig.isBubbleStrokeEnabled()
    @JvmStatic
    fun setBubbleStrokeEnabled(value: Boolean) = BalgramThemeConfig.setBubbleStrokeEnabled(value)
    @JvmStatic
    fun getBubbleStrokeWidthDp(): Float = BalgramThemeConfig.getBubbleStrokeWidthDp()
    @JvmStatic
    fun setBubbleStrokeWidthDp(widthDp: Float) = BalgramThemeConfig.setBubbleStrokeWidthDp(widthDp)
    @JvmStatic
    fun getBubbleSizeScale(): Float = BalgramThemeConfig.getBubbleSizeScale()
    @JvmStatic
    fun setBubbleSizeScale(scale: Float) = BalgramThemeConfig.setBubbleSizeScale(scale)
}
