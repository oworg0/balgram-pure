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
}
