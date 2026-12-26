package com.balgram.pure.config

import android.content.Context
import android.content.SharedPreferences
import java.util.concurrent.CopyOnWriteArraySet

/**
 * Modular configuration store for balGram Pure.
 * Backed by SharedPreferences "balgram_pure_config", completely isolated from stock Telegram settings.
 */
object BalgramConfig {
    const val PREFS_NAME = "balgram_pure_config"

    // --- TgWsProxy keys ---
    const val KEY_TGWS_ENABLED = "tgws_enabled"
    const val KEY_TGWS_AUTO_START = "tgws_auto_start"
    const val KEY_TGWS_LOCAL_IP = "tgws_local_ip"
    const val KEY_TGWS_LOCAL_PORT = "tgws_local_port"
    const val KEY_TGWS_POOL_SIZE = "tgws_pool_size"

    const val KEY_TGWS_WIFI_ROUTE = "tgws_wifi_route"
    const val KEY_TGWS_MOBILE_ROUTE = "tgws_mobile_route"
    const val KEY_TGWS_FALLBACK_ROUTE = "tgws_fallback_route"
    const val KEY_TGWS_TCP_FALLBACK = "tgws_tcp_fallback"

    const val KEY_TGWS_CLOUDFLARE_ENABLED = "tgws_cloudflare_enabled"
    const val KEY_TGWS_CLOUDFLARE_DOMAINS = "tgws_cloudflare_domains"
    const val KEY_TGWS_CF_WORKER_URL = "tgws_cf_worker_url"
    const val KEY_TGWS_CF_WORKER_PATH = "tgws_cf_worker_path"
    const val KEY_TGWS_CF_WORKER_SECRET = "tgws_cf_worker_secret"

    const val KEY_TGWS_DISABLE_ON_VPN = "tgws_disable_on_vpn"
    const val KEY_TGWS_DISABLE_ON_WIFI = "tgws_disable_on_wifi"
    const val KEY_TGWS_DISABLE_ON_MOBILE = "tgws_disable_on_mobile"
    const val KEY_TGWS_RESTORE_ON_NET_CHANGE = "tgws_restore_on_net_change"

    const val KEY_TGWS_LOGGING_ENABLED = "tgws_logging_enabled"
    const val KEY_TGWS_MAX_LOG_ENTRIES = "tgws_max_log_entries"

    // --- Defaults ---
    const val DEFAULT_LOCAL_IP = "127.0.0.1"
    const val DEFAULT_LOCAL_PORT = 10808
    const val DEFAULT_POOL_SIZE = 4
    const val DEFAULT_ROUTE_WIFI = "CLOUDFLARE"
    const val DEFAULT_ROUTE_MOBILE = "CLOUDFLARE"
    const val DEFAULT_ROUTE_FALLBACK = "DIRECT_WSS"
    const val DEFAULT_MAX_LOG_ENTRIES = 500

    // --- Auto-disable bitmask flags (compatible with regram-ref ProxyDisableCondition) ---
    const val DISABLE_FLAG_VPN = 1
    const val DISABLE_FLAG_MOBILE = 2
    const val DISABLE_FLAG_WIFI = 4

    // --- AyuGram keys ---
    // Ghost mode
    const val KEY_AYU_GHOST_ENABLED = "ayu_ghost_enabled"
    const val KEY_AYU_GHOST_DONT_READ_MESSAGES = "ayu_ghost_dont_read_messages"
    const val KEY_AYU_GHOST_DONT_SEND_TYPING = "ayu_ghost_dont_send_typing"
    const val KEY_AYU_GHOST_DONT_SEND_ONLINE = "ayu_ghost_dont_send_online"
    const val KEY_AYU_GHOST_DONT_READ_STORIES = "ayu_ghost_dont_read_stories"
    const val KEY_AYU_GHOST_ASK_BEFORE_STORY = "ayu_ghost_ask_before_story"
    const val KEY_AYU_GHOST_MARK_READ_ON_INTERACT = "ayu_ghost_mark_read_on_interact"
    const val KEY_AYU_GHOST_SEND_SILENT = "ayu_ghost_send_silent"
    const val KEY_AYU_GHOST_SEND_SCHEDULED = "ayu_ghost_send_scheduled"

    // Message history
    const val KEY_AYU_SAVE_DELETED = "ayu_save_deleted"
    const val KEY_AYU_SAVE_DELETED_PRIVATE = "ayu_save_deleted_private"
    const val KEY_AYU_SAVE_DELETED_GROUPS = "ayu_save_deleted_groups"
    const val KEY_AYU_SAVE_DELETED_CHANNELS = "ayu_save_deleted_channels"
    const val KEY_AYU_SAVE_DELETED_BOT_MESSAGES = "ayu_save_deleted_bot_messages"
    const val KEY_AYU_SAVE_DELETED_BOT_CHATS = "ayu_save_deleted_bot_chats"
    const val KEY_AYU_DELETED_EXCLUDE_MODE = "ayu_deleted_exclude_mode"
    const val KEY_AYU_DELETED_EXCEPTIONS = "ayu_deleted_exceptions"
    const val KEY_AYU_SAVE_EDITED = "ayu_save_edited"
    const val KEY_AYU_EDITED_EXCLUDE_MODE = "ayu_edited_exclude_mode"
    const val KEY_AYU_EDITED_EXCEPTIONS = "ayu_edited_exceptions"
    const val KEY_AYU_SAVE_IN_ARCHIVED = "ayu_save_in_archived"

    // Media saving
    const val KEY_AYU_SAVE_MEDIA_PRIVATE = "ayu_save_media_private"
    const val KEY_AYU_SAVE_MEDIA_PUBLIC_CHANNELS = "ayu_save_media_public_channels"
    const val KEY_AYU_SAVE_MEDIA_PRIVATE_CHANNELS = "ayu_save_media_private_channels"
    const val KEY_AYU_SAVE_MEDIA_PUBLIC_GROUPS = "ayu_save_media_public_groups"
    const val KEY_AYU_SAVE_MEDIA_PRIVATE_GROUPS = "ayu_save_media_private_groups"

    // Deleted appearance
    const val KEY_AYU_REPLY_DELETED_AS_QUOTE = "ayu_reply_deleted_as_quote"
    const val KEY_AYU_DELETED_ALPHA = "ayu_deleted_alpha"
    const val KEY_AYU_DELETED_ICON_INSTEAD_OF_TEXT = "ayu_deleted_icon_instead_of_text"
    const val KEY_AYU_DELETED_MARK_COLOR = "ayu_deleted_mark_color"

    // Activity
    const val KEY_AYU_SAVE_LAST_SEEN = "ayu_save_last_seen"
    const val KEY_AYU_SAVE_READ_DATE = "ayu_save_read_date"

    // Protected chats
    const val KEY_AYU_BYPASS_NO_FORWARDS = "ayu_bypass_no_forwards"

    // Security
    const val KEY_AYU_HIDE_PHONE_NUMBER = "ayu_hide_phone_number"
    const val KEY_AYU_BOT_ACCOUNT = "ayu_bot_account"

    // Exception modes
    const val AYU_MODE_EXCLUDE = 0 // All except selected
    const val AYU_MODE_INCLUDE = 1 // Only selected

    const val DEFAULT_AYU_DELETED_ALPHA = 70 // percent (30..100)
    const val DEFAULT_AYU_DELETED_MARK_COLOR = 0xFFFF5252.toInt()
    const val DEFAULT_AYU_BOT_ACCOUNT = -1 // current active account

    // --- Local Pins keys ---
    const val KEY_LOCAL_PINS_ENABLED = "local_pins_enabled"
    const val KEY_LOCAL_PINS_BEFORE_SERVER = "local_pins_before_server"
    const val KEY_LOCAL_PINS_SHOW_ICON = "local_pins_show_icon"

    // --- Post/Message Filters keys ---
    const val KEY_FILTERS_ENABLED = "filters_enabled"
    const val KEY_FILTERS_ACTION = "filters_action"
    const val KEY_FILTERS_SCOPE = "filters_scope"
    const val KEY_FILTERS_HIDE_LINKS = "filters_hide_links"
    const val KEY_FILTERS_HIDE_FORWARDS = "filters_hide_forwards"
    const val KEY_FILTERS_RULES_JSON = "filters_rules_json"

    const val FILTERS_ACTION_HIDE = 0
    const val FILTERS_ACTION_COLLAPSE = 1

    const val FILTERS_SCOPE_CHANNELS = 0
    const val FILTERS_SCOPE_GROUPS = 1
    const val FILTERS_SCOPE_ALL = 2

    // --- GiD ScamBase keys ---
    const val KEY_GID_ENABLED = "gid_enabled"
    const val KEY_GID_CACHE_COUNT = "gid_cache_count"
    const val KEY_GID_LAST_UPDATED = "gid_last_updated"
    const val KEY_GID_SOURCE_URL = "gid_source_url"
    const val KEY_GID_AUTO_UPDATE = "gid_auto_update"
    const val KEY_GID_LAST_CHECK = "gid_last_check"
    const val KEY_GID_ETAG = "gid_etag"
    const val KEY_GID_LAST_STATUS = "gid_last_status"

    // --- Stage 3: Appearance & Fonts keys ---
    const val KEY_DESIGN_STYLE = "design_style"
    const val KEY_PURE_THEME_MODE = "pure_theme_mode"
    const val KEY_ACCENT_COLOR = "pure_accent_color"
    const val KEY_FONT_MODE = "pure_font_mode"
    const val KEY_CUSTOM_FONT_FAMILY = "pure_custom_font_family"

    const val FONT_MODE_BUILTIN = "builtin"
    const val FONT_MODE_SYSTEM = "system"
    const val FONT_MODE_CUSTOM = "custom"

    enum class DesignStyle(val key: String, val title: String, val subtitle: String) {
        CLASSIC("classic", "Classic", "Стоковый внешний вид Telegram"),
        OLD_CLASSIC("old_classic", "Old Classic", "Классическая геометрия, плотные строки и разделители"),
        MINIMAL_PILL("minimal_pill", "Minimal Pill", "Пилюли, матовые поверхности и мягкие отступы");

        companion object {
            @JvmStatic
            fun fromKey(key: String?): DesignStyle =
                values().firstOrNull { it.key == key } ?: CLASSIC
        }
    }

    enum class PureThemeMode(val key: String, val title: String, val subtitle: String) {
        SYSTEM("system", "Системная / Стоковая", "Текущая тема Telegram без подмены палитры"),
        BLACK("black", "Black (AMOLED)", "Глубокий чёрный фон и матовые тёмные поверхности"),
        WHITE("white", "White", "Светлый минималистичный интерфейс и чистый контраст"),
        EMERALD("emerald", "Emerald", "Тёмно-изумрудная палитра с акцентом #10B981");

        companion object {
            @JvmStatic
            fun fromKey(key: String?): PureThemeMode =
                values().firstOrNull { it.key == key } ?: SYSTEM
        }
    }

    const val DEFAULT_GID_URL = "https://raw.githubusercontent.com/oworg0/balgram-pure/scambase/scambase.json"

    fun interface Listener {
        fun onConfigChanged(key: String)
    }

    @Volatile
    private var prefs: SharedPreferences? = null

    private val listeners = CopyOnWriteArraySet<Listener>()

    @JvmStatic
    fun init(context: Context) {
        if (prefs == null) {
            synchronized(this) {
                if (prefs == null) {
                    prefs = context.applicationContext.getSharedPreferences(
                        PREFS_NAME,
                        Context.MODE_PRIVATE
                    )
                }
            }
        }
    }

    @JvmStatic
    fun isInitialized(): Boolean = prefs != null

    private fun requirePrefs(): SharedPreferences =
        checkNotNull(prefs) { "com.balgram.pure.config.BalgramConfig.init(context) must be called before use" }

    @JvmStatic
    fun addListener(listener: Listener) {
        listeners.add(listener)
    }

    @JvmStatic
    fun removeListener(listener: Listener) {
        listeners.remove(listener)
    }

    private fun notifyChanged(key: String) {
        for (listener in listeners) {
            listener.onConfigChanged(key)
        }
    }

    // --- Generic helpers ---
    @JvmStatic
    fun getBoolean(key: String, defaultValue: Boolean = false): Boolean =
        requirePrefs().getBoolean(key, defaultValue)

    @JvmStatic
    fun setBoolean(key: String, value: Boolean) {
        requirePrefs().edit().putBoolean(key, value).apply()
        notifyChanged(key)
    }

    @JvmStatic
    fun getInt(key: String, defaultValue: Int = 0): Int =
        requirePrefs().getInt(key, defaultValue)

    @JvmStatic
    fun setInt(key: String, value: Int) {
        requirePrefs().edit().putInt(key, value).apply()
        notifyChanged(key)
    }

    @JvmStatic
    fun getLong(key: String, defaultValue: Long = 0L): Long =
        requirePrefs().getLong(key, defaultValue)

    @JvmStatic
    fun setLong(key: String, value: Long) {
        requirePrefs().edit().putLong(key, value).apply()
        notifyChanged(key)
    }

    @JvmStatic
    fun getString(key: String, defaultValue: String = ""): String =
        requirePrefs().getString(key, defaultValue) ?: defaultValue

    @JvmStatic
    fun setString(key: String, value: String?) {
        requirePrefs().edit().putString(key, value ?: "").apply()
        notifyChanged(key)
    }

    @JvmStatic
    fun remove(key: String) {
        requirePrefs().edit().remove(key).apply()
        notifyChanged(key)
    }

    @JvmStatic
    fun contains(key: String): Boolean = requirePrefs().contains(key)

    // --- Typed TgWsProxy getters/setters ---
    @JvmStatic
    fun isTgWsEnabled(): Boolean =
        if (isInitialized()) getBoolean(KEY_TGWS_ENABLED, false) else false

    @JvmStatic
    fun setTgWsEnabled(value: Boolean) = setBoolean(KEY_TGWS_ENABLED, value)

    @JvmStatic
    fun isTgWsAutoStart(): Boolean =
        if (isInitialized()) getBoolean(KEY_TGWS_AUTO_START, true) else true

    @JvmStatic
    fun setTgWsAutoStart(value: Boolean) = setBoolean(KEY_TGWS_AUTO_START, value)

    @JvmStatic
    fun getTgWsLocalIp(): String {
        val raw = if (isInitialized()) getString(KEY_TGWS_LOCAL_IP, DEFAULT_LOCAL_IP).trim() else DEFAULT_LOCAL_IP
        return if (raw.isEmpty()) DEFAULT_LOCAL_IP else raw
    }

    @JvmStatic
    fun setTgWsLocalIp(value: String) {
        val sanitized = value.trim().ifEmpty { DEFAULT_LOCAL_IP }
        setString(KEY_TGWS_LOCAL_IP, sanitized)
    }

    @JvmStatic
    fun getTgWsLocalPort(): Int {
        val port = if (isInitialized()) getInt(KEY_TGWS_LOCAL_PORT, DEFAULT_LOCAL_PORT) else DEFAULT_LOCAL_PORT
        return port.coerceIn(1024, 65535)
    }

    @JvmStatic
    fun setTgWsLocalPort(value: Int) {
        setInt(KEY_TGWS_LOCAL_PORT, value.coerceIn(1024, 65535))
    }

    @JvmStatic
    fun getTgWsPoolSize(): Int {
        val size = if (isInitialized()) getInt(KEY_TGWS_POOL_SIZE, DEFAULT_POOL_SIZE) else DEFAULT_POOL_SIZE
        return size.coerceIn(0, 8)
    }

    @JvmStatic
    fun setTgWsPoolSize(value: Int) {
        setInt(KEY_TGWS_POOL_SIZE, value.coerceIn(0, 8))
    }

    @JvmStatic
    fun getTgWsWifiRoute(): String =
        if (isInitialized()) getString(KEY_TGWS_WIFI_ROUTE, DEFAULT_ROUTE_WIFI) else DEFAULT_ROUTE_WIFI

    @JvmStatic
    fun setTgWsWifiRoute(value: String) = setString(KEY_TGWS_WIFI_ROUTE, value)

    @JvmStatic
    fun getTgWsMobileRoute(): String =
        if (isInitialized()) getString(KEY_TGWS_MOBILE_ROUTE, DEFAULT_ROUTE_MOBILE) else DEFAULT_ROUTE_MOBILE

    @JvmStatic
    fun setTgWsMobileRoute(value: String) = setString(KEY_TGWS_MOBILE_ROUTE, value)

    @JvmStatic
    fun getTgWsFallbackRoute(): String =
        if (isInitialized()) getString(KEY_TGWS_FALLBACK_ROUTE, DEFAULT_ROUTE_FALLBACK) else DEFAULT_ROUTE_FALLBACK

    @JvmStatic
    fun setTgWsFallbackRoute(value: String) = setString(KEY_TGWS_FALLBACK_ROUTE, value)

    @JvmStatic
    fun isTgWsTcpFallback(): Boolean =
        if (isInitialized()) getBoolean(KEY_TGWS_TCP_FALLBACK, false) else false

    @JvmStatic
    fun setTgWsTcpFallback(value: Boolean) = setBoolean(KEY_TGWS_TCP_FALLBACK, value)

    @JvmStatic
    fun isTgWsCloudflareEnabled(): Boolean =
        if (isInitialized()) getBoolean(KEY_TGWS_CLOUDFLARE_ENABLED, true) else true

    @JvmStatic
    fun setTgWsCloudflareEnabled(value: Boolean) = setBoolean(KEY_TGWS_CLOUDFLARE_ENABLED, value)

    @JvmStatic
    fun getTgWsCloudflareDomains(): String =
        if (isInitialized()) getString(KEY_TGWS_CLOUDFLARE_DOMAINS, "") else ""

    @JvmStatic
    fun setTgWsCloudflareDomains(value: String) = setString(KEY_TGWS_CLOUDFLARE_DOMAINS, value.trim())

    @JvmStatic
    fun getTgWsCfWorkerUrl(): String =
        if (isInitialized()) getString(KEY_TGWS_CF_WORKER_URL, "").trim() else ""

    @JvmStatic
    fun setTgWsCfWorkerUrl(value: String) = setString(KEY_TGWS_CF_WORKER_URL, value.trim())

    @JvmStatic
    fun getTgWsCfWorkerPath(): String =
        if (isInitialized()) getString(KEY_TGWS_CF_WORKER_PATH, "").trim() else ""

    @JvmStatic
    fun setTgWsCfWorkerPath(value: String) = setString(KEY_TGWS_CF_WORKER_PATH, value.trim())

    @JvmStatic
    fun getTgWsCfWorkerSecret(): String =
        if (isInitialized()) getString(KEY_TGWS_CF_WORKER_SECRET, "").trim() else ""

    @JvmStatic
    fun setTgWsCfWorkerSecret(value: String) = setString(KEY_TGWS_CF_WORKER_SECRET, value.trim())

    @JvmStatic
    fun isTgWsDisableOnVpn(): Boolean =
        if (isInitialized()) getBoolean(KEY_TGWS_DISABLE_ON_VPN, true) else true

    @JvmStatic
    fun setTgWsDisableOnVpn(value: Boolean) = setBoolean(KEY_TGWS_DISABLE_ON_VPN, value)

    @JvmStatic
    fun isTgWsDisableOnWifi(): Boolean =
        if (isInitialized()) getBoolean(KEY_TGWS_DISABLE_ON_WIFI, false) else false

    @JvmStatic
    fun setTgWsDisableOnWifi(value: Boolean) = setBoolean(KEY_TGWS_DISABLE_ON_WIFI, value)

    @JvmStatic
    fun isTgWsDisableOnMobile(): Boolean =
        if (isInitialized()) getBoolean(KEY_TGWS_DISABLE_ON_MOBILE, false) else false

    @JvmStatic
    fun setTgWsDisableOnMobile(value: Boolean) = setBoolean(KEY_TGWS_DISABLE_ON_MOBILE, value)

    @JvmStatic
    fun isTgWsRestoreOnNetChange(): Boolean =
        if (isInitialized()) getBoolean(KEY_TGWS_RESTORE_ON_NET_CHANGE, true) else true

    @JvmStatic
    fun setTgWsRestoreOnNetChange(value: Boolean) = setBoolean(KEY_TGWS_RESTORE_ON_NET_CHANGE, value)

    @JvmStatic
    fun getAutoDisableMask(): Int {
        var mask = 0
        if (isTgWsDisableOnVpn()) mask = mask or DISABLE_FLAG_VPN
        if (isTgWsDisableOnMobile()) mask = mask or DISABLE_FLAG_MOBILE
        if (isTgWsDisableOnWifi()) mask = mask or DISABLE_FLAG_WIFI
        return mask
    }

    @JvmStatic
    fun isTgWsLoggingEnabled(): Boolean =
        if (isInitialized()) getBoolean(KEY_TGWS_LOGGING_ENABLED, false) else false

    @JvmStatic
    fun setTgWsLoggingEnabled(value: Boolean) = setBoolean(KEY_TGWS_LOGGING_ENABLED, value)

    @JvmStatic
    fun getTgWsMaxLogEntries(): Int {
        val value = if (isInitialized()) getInt(KEY_TGWS_MAX_LOG_ENTRIES, DEFAULT_MAX_LOG_ENTRIES) else DEFAULT_MAX_LOG_ENTRIES
        return value.coerceIn(50, 5000)
    }

    @JvmStatic
    fun setTgWsMaxLogEntries(value: Int) {
        setInt(KEY_TGWS_MAX_LOG_ENTRIES, value.coerceIn(50, 5000))
    }

    // --- Typed AyuGram getters/setters ---
    @JvmStatic
    fun isAyuGhostEnabled(): Boolean =
        if (isInitialized()) getBoolean(KEY_AYU_GHOST_ENABLED, false) else false

    @JvmStatic
    fun setAyuGhostEnabled(value: Boolean) = setBoolean(KEY_AYU_GHOST_ENABLED, value)

    @JvmStatic
    fun isAyuGhostDontReadMessages(): Boolean =
        if (isInitialized()) getBoolean(KEY_AYU_GHOST_DONT_READ_MESSAGES, true) else true

    @JvmStatic
    fun setAyuGhostDontReadMessages(value: Boolean) = setBoolean(KEY_AYU_GHOST_DONT_READ_MESSAGES, value)

    @JvmStatic
    fun isAyuGhostDontSendTyping(): Boolean =
        if (isInitialized()) getBoolean(KEY_AYU_GHOST_DONT_SEND_TYPING, true) else true

    @JvmStatic
    fun setAyuGhostDontSendTyping(value: Boolean) = setBoolean(KEY_AYU_GHOST_DONT_SEND_TYPING, value)

    @JvmStatic
    fun isAyuGhostDontSendOnline(): Boolean =
        if (isInitialized()) getBoolean(KEY_AYU_GHOST_DONT_SEND_ONLINE, true) else true

    @JvmStatic
    fun setAyuGhostDontSendOnline(value: Boolean) = setBoolean(KEY_AYU_GHOST_DONT_SEND_ONLINE, value)

    @JvmStatic
    fun isAyuGhostDontReadStories(): Boolean =
        if (isInitialized()) getBoolean(KEY_AYU_GHOST_DONT_READ_STORIES, true) else true

    @JvmStatic
    fun setAyuGhostDontReadStories(value: Boolean) = setBoolean(KEY_AYU_GHOST_DONT_READ_STORIES, value)

    @JvmStatic
    fun isAyuGhostAskBeforeStory(): Boolean =
        if (isInitialized()) getBoolean(KEY_AYU_GHOST_ASK_BEFORE_STORY, true) else true

    @JvmStatic
    fun setAyuGhostAskBeforeStory(value: Boolean) = setBoolean(KEY_AYU_GHOST_ASK_BEFORE_STORY, value)

    @JvmStatic
    fun isAyuGhostMarkReadOnInteract(): Boolean =
        if (isInitialized()) getBoolean(KEY_AYU_GHOST_MARK_READ_ON_INTERACT, true) else true

    @JvmStatic
    fun setAyuGhostMarkReadOnInteract(value: Boolean) = setBoolean(KEY_AYU_GHOST_MARK_READ_ON_INTERACT, value)

    @JvmStatic
    fun isAyuGhostSendSilent(): Boolean =
        if (isInitialized()) getBoolean(KEY_AYU_GHOST_SEND_SILENT, false) else false

    @JvmStatic
    fun setAyuGhostSendSilent(value: Boolean) = setBoolean(KEY_AYU_GHOST_SEND_SILENT, value)

    @JvmStatic
    fun isAyuGhostSendScheduled(): Boolean =
        if (isInitialized()) getBoolean(KEY_AYU_GHOST_SEND_SCHEDULED, false) else false

    @JvmStatic
    fun setAyuGhostSendScheduled(value: Boolean) = setBoolean(KEY_AYU_GHOST_SEND_SCHEDULED, value)

    // Message history
    @JvmStatic
    fun isAyuSaveDeleted(): Boolean =
        if (isInitialized()) getBoolean(KEY_AYU_SAVE_DELETED, true) else true

    @JvmStatic
    fun setAyuSaveDeleted(value: Boolean) = setBoolean(KEY_AYU_SAVE_DELETED, value)

    @JvmStatic
    fun isAyuSaveDeletedPrivate(): Boolean =
        if (isInitialized()) getBoolean(KEY_AYU_SAVE_DELETED_PRIVATE, true) else true

    @JvmStatic
    fun setAyuSaveDeletedPrivate(value: Boolean) = setBoolean(KEY_AYU_SAVE_DELETED_PRIVATE, value)

    @JvmStatic
    fun isAyuSaveDeletedGroups(): Boolean =
        if (isInitialized()) getBoolean(KEY_AYU_SAVE_DELETED_GROUPS, true) else true

    @JvmStatic
    fun setAyuSaveDeletedGroups(value: Boolean) = setBoolean(KEY_AYU_SAVE_DELETED_GROUPS, value)

    @JvmStatic
    fun isAyuSaveDeletedChannels(): Boolean =
        if (isInitialized()) getBoolean(KEY_AYU_SAVE_DELETED_CHANNELS, true) else true

    @JvmStatic
    fun setAyuSaveDeletedChannels(value: Boolean) = setBoolean(KEY_AYU_SAVE_DELETED_CHANNELS, value)

    @JvmStatic
    fun isAyuSaveDeletedBotMessages(): Boolean =
        if (isInitialized()) getBoolean(KEY_AYU_SAVE_DELETED_BOT_MESSAGES, true) else true

    @JvmStatic
    fun setAyuSaveDeletedBotMessages(value: Boolean) = setBoolean(KEY_AYU_SAVE_DELETED_BOT_MESSAGES, value)

    @JvmStatic
    fun isAyuSaveDeletedBotChats(): Boolean =
        if (isInitialized()) getBoolean(KEY_AYU_SAVE_DELETED_BOT_CHATS, true) else true

    @JvmStatic
    fun setAyuSaveDeletedBotChats(value: Boolean) = setBoolean(KEY_AYU_SAVE_DELETED_BOT_CHATS, value)

    @JvmStatic
    fun getAyuDeletedExcludeMode(): Int =
        if (isInitialized()) getInt(KEY_AYU_DELETED_EXCLUDE_MODE, AYU_MODE_EXCLUDE) else AYU_MODE_EXCLUDE

    @JvmStatic
    fun setAyuDeletedExcludeMode(mode: Int) = setInt(KEY_AYU_DELETED_EXCLUDE_MODE, if (mode == AYU_MODE_INCLUDE) AYU_MODE_INCLUDE else AYU_MODE_EXCLUDE)

    @JvmStatic
    fun isAyuSaveEdited(): Boolean =
        if (isInitialized()) getBoolean(KEY_AYU_SAVE_EDITED, true) else true

    @JvmStatic
    fun setAyuSaveEdited(value: Boolean) = setBoolean(KEY_AYU_SAVE_EDITED, value)

    @JvmStatic
    fun getAyuEditedExcludeMode(): Int =
        if (isInitialized()) getInt(KEY_AYU_EDITED_EXCLUDE_MODE, AYU_MODE_EXCLUDE) else AYU_MODE_EXCLUDE

    @JvmStatic
    fun setAyuEditedExcludeMode(mode: Int) = setInt(KEY_AYU_EDITED_EXCLUDE_MODE, if (mode == AYU_MODE_INCLUDE) AYU_MODE_INCLUDE else AYU_MODE_EXCLUDE)

    @JvmStatic
    fun isAyuSaveInArchived(): Boolean =
        if (isInitialized()) getBoolean(KEY_AYU_SAVE_IN_ARCHIVED, true) else true

    @JvmStatic
    fun setAyuSaveInArchived(value: Boolean) = setBoolean(KEY_AYU_SAVE_IN_ARCHIVED, value)

    // Media saving
    @JvmStatic
    fun isAyuSaveMediaPrivate(): Boolean =
        if (isInitialized()) getBoolean(KEY_AYU_SAVE_MEDIA_PRIVATE, true) else true

    @JvmStatic
    fun setAyuSaveMediaPrivate(value: Boolean) = setBoolean(KEY_AYU_SAVE_MEDIA_PRIVATE, value)

    @JvmStatic
    fun isAyuSaveMediaPublicChannels(): Boolean =
        if (isInitialized()) getBoolean(KEY_AYU_SAVE_MEDIA_PUBLIC_CHANNELS, false) else false

    @JvmStatic
    fun setAyuSaveMediaPublicChannels(value: Boolean) = setBoolean(KEY_AYU_SAVE_MEDIA_PUBLIC_CHANNELS, value)

    @JvmStatic
    fun isAyuSaveMediaPrivateChannels(): Boolean =
        if (isInitialized()) getBoolean(KEY_AYU_SAVE_MEDIA_PRIVATE_CHANNELS, true) else true

    @JvmStatic
    fun setAyuSaveMediaPrivateChannels(value: Boolean) = setBoolean(KEY_AYU_SAVE_MEDIA_PRIVATE_CHANNELS, value)

    @JvmStatic
    fun isAyuSaveMediaPublicGroups(): Boolean =
        if (isInitialized()) getBoolean(KEY_AYU_SAVE_MEDIA_PUBLIC_GROUPS, false) else false

    @JvmStatic
    fun setAyuSaveMediaPublicGroups(value: Boolean) = setBoolean(KEY_AYU_SAVE_MEDIA_PUBLIC_GROUPS, value)

    @JvmStatic
    fun isAyuSaveMediaPrivateGroups(): Boolean =
        if (isInitialized()) getBoolean(KEY_AYU_SAVE_MEDIA_PRIVATE_GROUPS, true) else true

    @JvmStatic
    fun setAyuSaveMediaPrivateGroups(value: Boolean) = setBoolean(KEY_AYU_SAVE_MEDIA_PRIVATE_GROUPS, value)

    // Exception lists (cached in-memory for lock-free lookups)
    @Volatile
    private var deletedExceptionsCache: Set<Long>? = null

    @Volatile
    private var editedExceptionsCache: Set<Long>? = null

    private fun parseDialogIdSet(raw: String): Set<Long> {
        if (raw.isBlank()) return emptySet()
        val result = HashSet<Long>()
        raw.split(',').forEach { token ->
            token.trim().toLongOrNull()?.let { result.add(it) }
        }
        return result
    }

    private fun serializeDialogIdSet(ids: Set<Long>): String {
        return ids.joinToString(",")
    }

    @JvmStatic
    fun getAyuDeletedExceptions(): Set<Long> {
        if (!isInitialized()) return emptySet()
        deletedExceptionsCache?.let { return it }
        return parseDialogIdSet(getString(KEY_AYU_DELETED_EXCEPTIONS, "")).also {
            deletedExceptionsCache = it
        }
    }

    @JvmStatic
    fun setAyuDeletedExceptions(ids: Set<Long>) {
        deletedExceptionsCache = HashSet(ids)
        setString(KEY_AYU_DELETED_EXCEPTIONS, serializeDialogIdSet(ids))
    }

    @JvmStatic
    fun getAyuEditedExceptions(): Set<Long> {
        if (!isInitialized()) return emptySet()
        editedExceptionsCache?.let { return it }
        return parseDialogIdSet(getString(KEY_AYU_EDITED_EXCEPTIONS, "")).also {
            editedExceptionsCache = it
        }
    }

    @JvmStatic
    fun setAyuEditedExceptions(ids: Set<Long>) {
        editedExceptionsCache = HashSet(ids)
        setString(KEY_AYU_EDITED_EXCEPTIONS, serializeDialogIdSet(ids))
    }

    // Deleted appearance
    @JvmStatic
    fun isAyuReplyDeletedAsQuote(): Boolean =
        if (isInitialized()) getBoolean(KEY_AYU_REPLY_DELETED_AS_QUOTE, true) else true

    @JvmStatic
    fun setAyuReplyDeletedAsQuote(value: Boolean) = setBoolean(KEY_AYU_REPLY_DELETED_AS_QUOTE, value)

    @JvmStatic
    fun getAyuDeletedAlphaPercent(): Int {
        val raw = if (isInitialized()) getInt(KEY_AYU_DELETED_ALPHA, DEFAULT_AYU_DELETED_ALPHA) else DEFAULT_AYU_DELETED_ALPHA
        return raw.coerceIn(30, 100)
    }

    @JvmStatic
    fun setAyuDeletedAlphaPercent(percent: Int) = setInt(KEY_AYU_DELETED_ALPHA, percent.coerceIn(30, 100))

    @JvmStatic
    fun getAyuDeletedAlpha(): Float = getAyuDeletedAlphaPercent() / 100f

    @JvmStatic
    fun isAyuDeletedIconInsteadOfText(): Boolean =
        if (isInitialized()) getBoolean(KEY_AYU_DELETED_ICON_INSTEAD_OF_TEXT, false) else false

    @JvmStatic
    fun setAyuDeletedIconInsteadOfText(value: Boolean) = setBoolean(KEY_AYU_DELETED_ICON_INSTEAD_OF_TEXT, value)

    @JvmStatic
    fun getAyuDeletedMarkColor(): Int =
        if (isInitialized()) getInt(KEY_AYU_DELETED_MARK_COLOR, DEFAULT_AYU_DELETED_MARK_COLOR) else DEFAULT_AYU_DELETED_MARK_COLOR

    @JvmStatic
    fun setAyuDeletedMarkColor(color: Int) = setInt(KEY_AYU_DELETED_MARK_COLOR, color)

    // Activity
    @JvmStatic
    fun isAyuSaveLastSeen(): Boolean =
        if (isInitialized()) getBoolean(KEY_AYU_SAVE_LAST_SEEN, true) else true

    @JvmStatic
    fun setAyuSaveLastSeen(value: Boolean) = setBoolean(KEY_AYU_SAVE_LAST_SEEN, value)

    @JvmStatic
    fun isAyuSaveReadDate(): Boolean =
        if (isInitialized()) getBoolean(KEY_AYU_SAVE_READ_DATE, true) else true

    @JvmStatic
    fun setAyuSaveReadDate(value: Boolean) = setBoolean(KEY_AYU_SAVE_READ_DATE, value)

    // Protected chats
    @JvmStatic
    fun isAyuBypassNoForwards(): Boolean =
        if (isInitialized()) getBoolean(KEY_AYU_BYPASS_NO_FORWARDS, false) else false

    @JvmStatic
    fun setAyuBypassNoForwards(value: Boolean) = setBoolean(KEY_AYU_BYPASS_NO_FORWARDS, value)

    // Security
    @JvmStatic
    fun isAyuHidePhoneNumber(): Boolean =
        if (isInitialized()) getBoolean(KEY_AYU_HIDE_PHONE_NUMBER, false) else false

    @JvmStatic
    fun setAyuHidePhoneNumber(value: Boolean) = setBoolean(KEY_AYU_HIDE_PHONE_NUMBER, value)

    @JvmStatic
    fun getAyuBotAccount(): Int =
        if (isInitialized()) getInt(KEY_AYU_BOT_ACCOUNT, DEFAULT_AYU_BOT_ACCOUNT) else DEFAULT_AYU_BOT_ACCOUNT

    @JvmStatic
    fun setAyuBotAccount(account: Int) = setInt(KEY_AYU_BOT_ACCOUNT, account)

    // --- Typed Local Pins getters/setters ---
    @JvmStatic
    fun isLocalPinsEnabled(): Boolean =
        if (isInitialized()) getBoolean(KEY_LOCAL_PINS_ENABLED, true) else true

    @JvmStatic
    fun setLocalPinsEnabled(value: Boolean) = setBoolean(KEY_LOCAL_PINS_ENABLED, value)

    @JvmStatic
    fun isLocalPinsBeforeServer(): Boolean =
        if (isInitialized()) getBoolean(KEY_LOCAL_PINS_BEFORE_SERVER, false) else false

    @JvmStatic
    fun setLocalPinsBeforeServer(value: Boolean) = setBoolean(KEY_LOCAL_PINS_BEFORE_SERVER, value)

    @JvmStatic
    fun isLocalPinsShowIcon(): Boolean =
        if (isInitialized()) getBoolean(KEY_LOCAL_PINS_SHOW_ICON, true) else true

    @JvmStatic
    fun setLocalPinsShowIcon(value: Boolean) = setBoolean(KEY_LOCAL_PINS_SHOW_ICON, value)

    // --- Typed Message Filters getters/setters ---
    @JvmStatic
    fun isFiltersEnabled(): Boolean =
        if (isInitialized()) getBoolean(KEY_FILTERS_ENABLED, false) else false

    @JvmStatic
    fun setFiltersEnabled(value: Boolean) = setBoolean(KEY_FILTERS_ENABLED, value)

    @JvmStatic
    fun getFiltersAction(): Int =
        if (isInitialized()) getInt(KEY_FILTERS_ACTION, FILTERS_ACTION_COLLAPSE) else FILTERS_ACTION_COLLAPSE

    @JvmStatic
    fun setFiltersAction(action: Int) = setInt(KEY_FILTERS_ACTION, if (action == FILTERS_ACTION_HIDE) FILTERS_ACTION_HIDE else FILTERS_ACTION_COLLAPSE)

    @JvmStatic
    fun getFiltersScope(): Int {
        val raw = if (isInitialized()) getInt(KEY_FILTERS_SCOPE, FILTERS_SCOPE_CHANNELS) else FILTERS_SCOPE_CHANNELS
        return raw.coerceIn(FILTERS_SCOPE_CHANNELS, FILTERS_SCOPE_ALL)
    }

    @JvmStatic
    fun setFiltersScope(scope: Int) = setInt(KEY_FILTERS_SCOPE, scope.coerceIn(FILTERS_SCOPE_CHANNELS, FILTERS_SCOPE_ALL))

    @JvmStatic
    fun isFiltersHideLinks(): Boolean =
        if (isInitialized()) getBoolean(KEY_FILTERS_HIDE_LINKS, false) else false

    @JvmStatic
    fun setFiltersHideLinks(value: Boolean) = setBoolean(KEY_FILTERS_HIDE_LINKS, value)

    @JvmStatic
    fun isFiltersHideForwards(): Boolean =
        if (isInitialized()) getBoolean(KEY_FILTERS_HIDE_FORWARDS, false) else false

    @JvmStatic
    fun setFiltersHideForwards(value: Boolean) = setBoolean(KEY_FILTERS_HIDE_FORWARDS, value)

    @JvmStatic
    fun getFiltersRulesJson(): String =
        if (isInitialized()) getString(KEY_FILTERS_RULES_JSON, "[]") else "[]"

    @JvmStatic
    fun setFiltersRulesJson(json: String) = setString(KEY_FILTERS_RULES_JSON, json)

    // --- Typed GiD ScamBase getters/setters ---
    @JvmStatic
    fun isGidEnabled(): Boolean =
        if (isInitialized()) getBoolean(KEY_GID_ENABLED, true) else true

    @JvmStatic
    fun setGidEnabled(value: Boolean) = setBoolean(KEY_GID_ENABLED, value)

    @JvmStatic
    fun getGidCacheCount(): Int =
        if (isInitialized()) getInt(KEY_GID_CACHE_COUNT, 0) else 0

    @JvmStatic
    fun setGidCacheCount(count: Int) = setInt(KEY_GID_CACHE_COUNT, count.coerceAtLeast(0))

    @JvmStatic
    fun getGidLastUpdated(): Long =
        if (isInitialized()) getLong(KEY_GID_LAST_UPDATED, 0L) else 0L

    @JvmStatic
    fun setGidLastUpdated(timestampMillis: Long) = setLong(KEY_GID_LAST_UPDATED, timestampMillis)

    @JvmStatic
    fun getGidSourceUrl(): String {
        val raw = if (isInitialized()) getString(KEY_GID_SOURCE_URL, "").trim() else ""
        return raw.ifEmpty { DEFAULT_GID_URL }
    }

    @JvmStatic
    fun isGidUsingDefaultUrl(): Boolean {
        val raw = if (isInitialized()) getString(KEY_GID_SOURCE_URL, "").trim() else ""
        return raw.isEmpty() || raw == DEFAULT_GID_URL
    }

    @JvmStatic
    fun setGidSourceUrl(url: String) = setString(KEY_GID_SOURCE_URL, url.trim())

    @JvmStatic
    fun isGidAutoUpdateEnabled(): Boolean =
        if (isInitialized()) getBoolean(KEY_GID_AUTO_UPDATE, true) else true

    @JvmStatic
    fun setGidAutoUpdateEnabled(value: Boolean) = setBoolean(KEY_GID_AUTO_UPDATE, value)

    @JvmStatic
    fun getGidLastCheck(): Long =
        if (isInitialized()) getLong(KEY_GID_LAST_CHECK, 0L) else 0L

    @JvmStatic
    fun setGidLastCheck(timestampMillis: Long) = setLong(KEY_GID_LAST_CHECK, timestampMillis)

    @JvmStatic
    fun getGidEtag(): String =
        if (isInitialized()) getString(KEY_GID_ETAG, "").trim() else ""

    @JvmStatic
    fun setGidEtag(etag: String?) = setString(KEY_GID_ETAG, etag?.trim() ?: "")

    @JvmStatic
    fun getGidLastStatus(): String =
        if (isInitialized()) getString(KEY_GID_LAST_STATUS, "").trim() else ""

    @JvmStatic
    fun setGidLastStatus(status: String) = setString(KEY_GID_LAST_STATUS, status.trim())

    // --- Typed Stage 3: Appearance & Fonts getters/setters ---
    @JvmStatic
    fun getDesignStyle(): DesignStyle {
        val raw = if (isInitialized()) getString(KEY_DESIGN_STYLE, DesignStyle.CLASSIC.key) else DesignStyle.CLASSIC.key
        return DesignStyle.fromKey(raw)
    }

    @JvmStatic
    fun setDesignStyle(style: DesignStyle) = setString(KEY_DESIGN_STYLE, style.key)

    @JvmStatic
    fun getPureThemeMode(): PureThemeMode {
        val raw = if (isInitialized()) getString(KEY_PURE_THEME_MODE, PureThemeMode.SYSTEM.key) else PureThemeMode.SYSTEM.key
        return PureThemeMode.fromKey(raw)
    }

    @JvmStatic
    fun setPureThemeMode(mode: PureThemeMode) = setString(KEY_PURE_THEME_MODE, mode.key)

    @JvmStatic
    fun getAccentColorOverride(): Int =
        if (isInitialized()) getInt(KEY_ACCENT_COLOR, 0) else 0

    @JvmStatic
    fun setAccentColorOverride(color: Int) {
        val normalized = if (color == 0) 0 else (color or 0xFF000000.toInt())
        setInt(KEY_ACCENT_COLOR, normalized)
    }

    @JvmStatic
    fun getFontMode(): String {
        val raw = if (isInitialized()) getString(KEY_FONT_MODE, FONT_MODE_BUILTIN) else FONT_MODE_BUILTIN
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
        setString(KEY_FONT_MODE, sanitized)
    }

    @JvmStatic
    fun getCustomFontFamily(): String =
        if (isInitialized()) getString(KEY_CUSTOM_FONT_FAMILY, "").trim() else ""

    @JvmStatic
    fun setCustomFontFamily(familyId: String) = setString(KEY_CUSTOM_FONT_FAMILY, familyId.trim())
}
