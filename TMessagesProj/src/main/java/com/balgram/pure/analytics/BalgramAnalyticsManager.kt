package com.balgram.pure.analytics

import android.content.Context
import android.os.Build
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.ui.theme.PureGraphicsHelper
import org.json.JSONObject
import org.telegram.messenger.AndroidUtilities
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
     * Leave URL empty to disable outbound network transmission while keeping local JSON preview and logs active.
     *
     * Optional API key header (convenient for Supabase / Vercel / Cloudflare Workers):
     * - Sends `Authorization: Bearer <API_KEY>` on every outbound POST.
     * - For Supabase endpoints (`*.supabase.co`), also sends `apikey: <API_KEY>`.
     */
    const val ANALYTICS_ENDPOINT_URL = ""
    const val CRASH_ENDPOINT_URL = ""
    const val ANALYTICS_API_KEY = ""
    const val CRASH_API_KEY = ""

    private const val CONNECT_TIMEOUT_MS = 5000
    private const val READ_TIMEOUT_MS = 5000
    private const val MAX_RETRIES = 2
    private const val APP_START_COOLDOWN_MS = 24L * 60L * 60L * 1000L

    data class SendResult(
        val success: Boolean,
        val httpCode: Int = 0,
        val attempts: Int = 0,
        val latencyMs: Long = 0L,
        val errorMessage: String = ""
    )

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
            BalgramConfig.setAnalyticsLastStatus("reset")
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
    fun getLanguageCode(): String = BalgramLocale.getLanguageCode()

    @JvmStatic
    fun buildPayloadJson(context: Context, event: String = "app_start"): JSONObject {
        val (appVersion, versionCode) = getAppVersionInfo(context)
        val perfClassCode = try {
            PureGraphicsHelper.perfClassShortCode(SharedConfig.getDevicePerformanceClass())
        } catch (_: Throwable) {
            "UNKNOWN"
        }

        val config = JSONObject().apply {
            put("design_style", BalgramConfig.getDesignStyle().key)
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
            return BalgramLocale.tr("Выкл.", "Off")
        }
        return when (val saved = BalgramConfig.getAnalyticsLastStatus()) {
            "sent", "Отправлено" -> BalgramLocale.tr("Отправлено", "Sent")
            "net_error", "Ошибка сети" -> BalgramLocale.tr("Ошибка сети", "Network error")
            "no_url", "URL не задан" -> BalgramLocale.tr("URL не задан", "URL not set")
            "reset", "ID сброшен" -> BalgramLocale.tr("ID сброшен", "ID reset")
            "" -> if (ANALYTICS_ENDPOINT_URL.isBlank()) {
                BalgramLocale.tr("URL не задан", "URL not set")
            } else {
                BalgramLocale.tr("Вкл.", "On")
            }
            else -> saved
        }
    }

    @JvmStatic
    fun getLastSentFormatted(): String {
        val ts = if (BalgramConfig.isInitialized()) BalgramConfig.getAnalyticsLastAppStart() else 0L
        if (ts <= 0L) return BalgramLocale.tr("Не отправлялось", "Never sent")
        return try {
            SimpleDateFormat("dd.MM.yyyy HH:mm", BalgramLocale.activeLocale()).format(Date(ts))
        } catch (_: Throwable) {
            "—"
        }
    }

    /**
     * Sends an anonymized app_start event once per 24h in a background thread.
     */
    @JvmStatic
    fun trackAppStartIfAllowed(context: Context) {
        if (appStartCheckedThisProcess) return
        appStartCheckedThisProcess = true
        if (!BalgramConfig.isInitialized() || !BalgramConfig.isAnalyticsEnabled()) return

        val endpoint = ANALYTICS_ENDPOINT_URL.trim()
        if (endpoint.isEmpty()) {
            BalgramConfig.setAnalyticsLastStatus("no_url")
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
            val res = postJsonWithRetry(endpoint, payloadStr, ANALYTICS_API_KEY)
            if (res.success) {
                BalgramConfig.setAnalyticsLastAppStart(System.currentTimeMillis())
                BalgramConfig.setAnalyticsLastStatus("sent")
            } else {
                BalgramConfig.setAnalyticsLastStatus(
                    if (res.httpCode > 0) "HTTP ${res.httpCode}" else "net_error"
                )
            }
        }
    }

    /**
     * Manual test upload used by "Send test report" in System & Diagnostics.
     */
    @JvmStatic
    fun sendTestReportAsync(context: Context, callback: (SendResult) -> Unit) {
        val endpoint = ANALYTICS_ENDPOINT_URL.trim()
        if (endpoint.isEmpty()) {
            AndroidUtilities.runOnUIThread {
                callback(
                    SendResult(
                        success = false,
                        errorMessage = BalgramLocale.tr(
                            "URL не задан. Укажите ANALYTICS_ENDPOINT_URL (и опционально ANALYTICS_API_KEY) в BalgramAnalyticsManager.kt.",
                            "URL not configured. Set ANALYTICS_ENDPOINT_URL (and optionally ANALYTICS_API_KEY) in BalgramAnalyticsManager.kt."
                        )
                    )
                )
            }
            return
        }
        val appCtx = context.applicationContext
        val payloadStr = try {
            buildPayloadJson(appCtx, "test_report").toString()
        } catch (t: Throwable) {
            AndroidUtilities.runOnUIThread {
                callback(SendResult(success = false, errorMessage = t.message ?: "JSON error"))
            }
            return
        }
        executor.execute {
            val res = postJsonWithRetry(endpoint, payloadStr, ANALYTICS_API_KEY)
            if (res.success && BalgramConfig.isInitialized()) {
                BalgramConfig.setAnalyticsLastAppStart(System.currentTimeMillis())
                BalgramConfig.setAnalyticsLastStatus("sent")
            } else if (BalgramConfig.isInitialized()) {
                BalgramConfig.setAnalyticsLastStatus(if (res.httpCode > 0) "HTTP ${res.httpCode}" else "net_error")
            }
            AndroidUtilities.runOnUIThread { callback(res) }
        }
    }

    @JvmStatic
    fun postJsonSilently(endpointUrl: String, jsonBody: String, apiKey: String = ""): Boolean {
        return postJsonWithRetry(endpointUrl, jsonBody, apiKey).success
    }

    /**
     * Shared HTTP POST helper with optional Bearer/apikey auth header, safe retries on transient errors,
     * 5s connect/read timeouts, and strict HTTP 2xx validation.
     */
    @JvmStatic
    fun postJsonWithRetry(endpointUrl: String, jsonBody: String, apiKey: String = ""): SendResult {
        val urlStr = endpointUrl.trim()
        if (urlStr.isEmpty()) {
            return SendResult(success = false, errorMessage = "Empty URL")
        }
        val cleanKey = apiKey.trim()
        val isSupabase = urlStr.contains("supabase.co", ignoreCase = true)
        val totalStart = System.currentTimeMillis()
        var lastCode = 0
        var lastErr = ""

        for (attempt in 1..(MAX_RETRIES + 1)) {
            var conn: HttpURLConnection? = null
            try {
                val url = URL(urlStr)
                conn = (url.openConnection() as? HttpURLConnection)
                    ?: return SendResult(false, 0, attempt, System.currentTimeMillis() - totalStart, "Not HTTP(S)")
                conn.requestMethod = "POST"
                conn.connectTimeout = CONNECT_TIMEOUT_MS
                conn.readTimeout = READ_TIMEOUT_MS
                conn.doOutput = true
                conn.useCaches = false
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                conn.setRequestProperty("Accept", "application/json")
                conn.setRequestProperty("User-Agent", "balGram-Pure/1.0")
                if (cleanKey.isNotEmpty()) {
                    conn.setRequestProperty("Authorization", "Bearer $cleanKey")
                    if (isSupabase) {
                        conn.setRequestProperty("apikey", cleanKey)
                    }
                }
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(jsonBody)
                    writer.flush()
                }
                val code = conn.responseCode
                lastCode = code
                if (code in 200..299) {
                    return SendResult(
                        success = true,
                        httpCode = code,
                        attempts = attempt,
                        latencyMs = (System.currentTimeMillis() - totalStart).coerceAtLeast(1L)
                    )
                }
                lastErr = "HTTP $code"
                // Do not retry client errors except 429 rate-limit.
                if (code in 400..499 && code != 429) {
                    return SendResult(false, code, attempt, System.currentTimeMillis() - totalStart, lastErr)
                }
            } catch (t: Throwable) {
                lastCode = 0
                lastErr = t.message?.take(120) ?: t.javaClass.simpleName
            } finally {
                try {
                    conn?.disconnect()
                } catch (_: Throwable) {
                }
            }
            if (attempt <= MAX_RETRIES) {
                try {
                    Thread.sleep(400L * attempt)
                } catch (_: InterruptedException) {
                    break
                }
            }
        }
        return SendResult(
            success = false,
            httpCode = lastCode,
            attempts = MAX_RETRIES + 1,
            latencyMs = (System.currentTimeMillis() - totalStart).coerceAtLeast(1L),
            errorMessage = lastErr.ifBlank { "Network error" }
        )
    }
}
