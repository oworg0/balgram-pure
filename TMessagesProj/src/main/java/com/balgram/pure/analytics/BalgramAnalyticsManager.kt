package com.balgram.pure.analytics

import android.content.Context
import android.os.Build
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.ui.theme.PureGraphicsHelper
import org.json.JSONObject
import org.telegram.messenger.BuildVars
import org.telegram.messenger.SharedConfig
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.Executors

/**
 * Strictly anonymized telemetry manager for balGram Pure.
 * Never collects phone numbers, usernames, userId, chats, messages, or API keys.
 */
object BalgramAnalyticsManager {

    /**
     * Configure analytics and crashlog endpoints here in one place.
     * Leave empty to disable outbound network transmission while keeping local JSON preview and logs active.
     */
    const val ANALYTICS_ENDPOINT_URL = ""
    const val CRASH_ENDPOINT_URL = ""

    private const val CONNECT_TIMEOUT_MS = 5000
    private const val READ_TIMEOUT_MS = 5000
    private const val APP_START_COOLDOWN_MS = 24L * 60L * 60L * 1000L

    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "BalgramAnalytics").apply { isDaemon = true }
    }

    @Volatile
    private var appStartCheckedThisProcess = false

    @JvmStatic
    fun getOrCreateInstallId(): String {
        if (!BalgramConfig.isInitialized()) return ""
        val existing = BalgramConfig.getAnalyticsInstallId()
        if (existing.isNotBlank()) return existing
        val fresh = UUID.randomUUID().toString()
        BalgramConfig.setAnalyticsInstallId(fresh)
        return fresh
    }

    @JvmStatic
    fun getShortInstallId(): String {
        val id = getOrCreateInstallId()
        return if (id.length > 13) "${id.take(8)}…${id.takeLast(4)}" else id.ifEmpty { "—" }
    }

    @JvmStatic
    fun resetInstallId(): String {
        val fresh = UUID.randomUUID().toString()
        if (BalgramConfig.isInitialized()) {
            BalgramConfig.setAnalyticsInstallId(fresh)
            BalgramConfig.setAnalyticsLastAppStart(0L)
            BalgramConfig.setAnalyticsLastStatus("ID сброшен")
        }
        appStartCheckedThisProcess = false
        return fresh
    }

    @JvmStatic
    fun getAppVersionInfo(context: Context): Pair<String, Long> {
        return try {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            val versionName = info.versionName?.takeIf { it.isNotBlank() } ?: BuildVars.BUILD_VERSION_STRING
            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                info.versionCode.toLong()
            }
            versionName to versionCode
        } catch (_: Throwable) {
            BuildVars.BUILD_VERSION_STRING to 0L
        }
    }

    @JvmStatic
    fun getPrimaryAbi(): String {
        return try {
            val supported = Build.SUPPORTED_ABIS
            if (supported != null && supported.isNotEmpty() && !supported[0].isNullOrBlank()) {
                supported[0]
            } else {
                @Suppress("DEPRECATION")
                Build.CPU_ABI ?: "unknown"
            }
        } catch (_: Throwable) {
            "unknown"
        }
    }

    @JvmStatic
    fun getAndroidVersionLabel(): String =
        "${Build.VERSION.RELEASE ?: "unknown"} (SDK ${Build.VERSION.SDK_INT})"

    @JvmStatic
    fun getDeviceModelLabel(): String {
        val manufacturer = Build.MANUFACTURER?.trim().orEmpty()
        val model = Build.MODEL?.trim().orEmpty()
        return when {
            manufacturer.isEmpty() -> model.ifEmpty { "unknown" }
            model.startsWith(manufacturer, ignoreCase = true) -> model
            else -> "$manufacturer $model".trim()
        }
    }

    @JvmStatic
    fun getLanguageCode(): String {
        return try {
            Locale.getDefault().language.ifBlank { "en" }
        } catch (_: Throwable) {
            "en"
        }
    }

    /**
     * Builds the exact anonymized JSON payload that is sent on app_start and previewed in UI.
     */
    @JvmStatic
    fun buildPayloadJson(context: Context, event: String = "app_start"): JSONObject {
        val (appVersion, versionCode) = getAppVersionInfo(context)
        val perfClassCode = try {
            PureGraphicsHelper.perfClassShortCode(SharedConfig.getDevicePerformanceClass())
        } catch (_: Throwable) {
            "UNKNOWN"
        }

        val config = JSONObject().apply {
            put("design_style", BalgramConfig.getDesignStyle().title)
            put("theme_mode", BalgramConfig.getPureThemeMode().key)
            put("proxy_enabled", BalgramConfig.isTgWsEnabled())
            put("ai_enabled", BalgramConfig.isAiEnabled())
            put("stt_enabled", BalgramConfig.isSttEnabled())
            put("tts_enabled", BalgramConfig.isTtsEnabled())
            put("performance_class", perfClassCode)
        }

        return JSONObject().apply {
            put("event", event)
            put("timestamp_ms", System.currentTimeMillis())
            put("install_id", getOrCreateInstallId())
            put("app_version", appVersion)
            put("version_code", versionCode)
            put("android_version", getAndroidVersionLabel())
            put("device_model", getDeviceModelLabel())
            put("abi", getPrimaryAbi())
            put("language", getLanguageCode())
            put("config", config)
        }
    }

    @JvmStatic
    fun getPrettyPayloadPreview(context: Context): String {
        return try {
            buildPayloadJson(context).toString(2)
        } catch (t: Throwable) {
            "{ \"error\": \"${t.message ?: "failed"}\" }"
        }
    }

    @JvmStatic
    fun getStatusSummary(): String {
        if (!BalgramConfig.isInitialized() || !BalgramConfig.isAnalyticsEnabled()) {
            return "Выкл."
        }
        val saved = BalgramConfig.getAnalyticsLastStatus()
        if (saved.isNotBlank()) return saved
        return if (ANALYTICS_ENDPOINT_URL.isBlank()) "URL не задан" else "Вкл."
    }

    @JvmStatic
    fun getLastSentFormatted(): String {
        val ts = if (BalgramConfig.isInitialized()) BalgramConfig.getAnalyticsLastAppStart() else 0L
        if (ts <= 0L) return "Не отправлялось"
        return try {
            SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(ts))
        } catch (_: Throwable) {
            "—"
        }
    }

    /**
     * Sends an anonymized app_start event once per 24h in a background thread.
     * Fails silently if offline, unreachable, or endpoint URL is blank.
     */
    @JvmStatic
    fun trackAppStartIfAllowed(context: Context) {
        if (appStartCheckedThisProcess) return
        appStartCheckedThisProcess = true
        if (!BalgramConfig.isInitialized() || !BalgramConfig.isAnalyticsEnabled()) return

        val endpoint = ANALYTICS_ENDPOINT_URL.trim()
        if (endpoint.isEmpty()) {
            BalgramConfig.setAnalyticsLastStatus("URL не задан")
            return
        }

        val now = System.currentTimeMillis()
        val lastSent = BalgramConfig.getAnalyticsLastAppStart()
        if (lastSent > 0L && now - lastSent < APP_START_COOLDOWN_MS) {
            return
        }

        val appCtx = context.applicationContext
        val payloadStr = try {
            buildPayloadJson(appCtx, "app_start").toString()
        } catch (_: Throwable) {
            return
        }

        executor.execute {
            val ok = postJsonSilently(endpoint, payloadStr)
            if (ok) {
                BalgramConfig.setAnalyticsLastAppStart(System.currentTimeMillis())
                BalgramConfig.setAnalyticsLastStatus("Отправлено")
            } else {
                BalgramConfig.setAnalyticsLastStatus("Ошибка сети")
            }
        }
    }

    /**
     * Shared HTTP POST helper with 5s connect/read timeouts and silent failure.
     */
    @JvmStatic
    fun postJsonSilently(endpointUrl: String, jsonBody: String): Boolean {
        val urlStr = endpointUrl.trim()
        if (urlStr.isEmpty()) return false
        var conn: HttpURLConnection? = null
        return try {
            val url = URL(urlStr)
            conn = (url.openConnection() as? HttpURLConnection) ?: return false
            conn.requestMethod = "POST"
            conn.connectTimeout = CONNECT_TIMEOUT_MS
            conn.readTimeout = READ_TIMEOUT_MS
            conn.doOutput = true
            conn.useCaches = false
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            conn.setRequestProperty("Accept", "application/json")
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(jsonBody)
                writer.flush()
            }
            val code = conn.responseCode
            code in 200..299
        } catch (_: Throwable) {
            false
        } finally {
            try {
                conn?.disconnect()
            } catch (_: Throwable) {
            }
        }
    }
}
