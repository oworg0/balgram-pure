package com.balgram.pure.crash

import android.content.Context
import android.os.Build
import com.balgram.pure.analytics.BalgramAnalyticsManager
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.ui.theme.PureGraphicsHelper
import org.json.JSONObject
import org.telegram.messenger.SharedConfig
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Uncaught exception interceptor for balGram Pure.
 * Stores detailed local crash logs in filesDir/balgram_crashes/crash_<timestamp>.log with rotation (max 20)
 * and optionally uploads the latest unsent log in background on next launch.
 */
object BalgramCrashHandler {

    const val CRASH_DIR_NAME = "balgram_crashes"
    const val MAX_CRASH_LOGS = 20
    private const val CRASH_PREFIX = "crash_"
    private const val CRASH_SUFFIX = ".log"
    private const val EXPORT_FILE_NAME = "balgram_crashlogs_export.txt"
    private const val MAX_READ_BYTES = 512 * 1024

    data class CrashLogEntry(
        val file: File,
        val fileName: String,
        val timestampMillis: Long,
        val reason: String,
        val sizeBytes: Long
    )

    @Volatile
    private var installed = false

    @Volatile
    private var handlingCrash = false

    @Volatile
    private var previousHandler: Thread.UncaughtExceptionHandler? = null

    @Volatile
    private var appContext: Context? = null

    private val uploadExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "BalgramCrashUpload").apply { isDaemon = true }
    }

    @JvmStatic
    fun install(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        ensureCrashDir(ctx)
        if (installed) return
        synchronized(this) {
            if (installed) return
            previousHandler = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                handleUncaughtException(thread, throwable)
            }
            installed = true
        }
    }

    private fun handleUncaughtException(thread: Thread, throwable: Throwable) {
        if (!handlingCrash) {
            handlingCrash = true
            try {
                val ctx = appContext
                if (ctx != null) {
                    writeCrashReport(ctx, thread, throwable)
                    rotateLogs(ctx)
                }
            } catch (_: Throwable) {
                // Never mask the original exception if saving the report fails.
            }
        }
        try {
            previousHandler?.uncaughtException(thread, throwable)
        } catch (_: Throwable) {
        }
    }

    private fun ensureCrashDir(context: Context): File {
        val dir = File(context.filesDir, CRASH_DIR_NAME)
        if (!dir.exists()) {
            dir.mkdirs()
        }
        return dir
    }

    private fun writeCrashReport(context: Context, thread: Thread, throwable: Throwable): File {
        val dir = ensureCrashDir(context)
        val now = System.currentTimeMillis()
        val file = File(dir, "$CRASH_PREFIX$now$CRASH_SUFFIX")
        val dateStr = try {
            SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS Z", Locale.US).format(Date(now))
        } catch (_: Throwable) {
            now.toString()
        }
        val (appVersion, versionCode) = BalgramAnalyticsManager.getAppVersionInfo(context)
        val stackTrace = try {
            StringWriter().also { sw ->
                PrintWriter(sw).use { pw -> throwable.printStackTrace(pw) }
            }.toString()
        } catch (_: Throwable) {
            throwable.toString()
        }

        val exceptionLine = buildString {
            append(throwable.javaClass.name)
            val msg = throwable.message?.replace('\n', ' ')?.replace('\r', ' ')?.trim()
            if (!msg.isNullOrEmpty()) {
                append(": ")
                append(msg.take(240))
            }
        }

        val perfClass = try {
            PureGraphicsHelper.perfClassShortCode(SharedConfig.getDevicePerformanceClass())
        } catch (_: Throwable) {
            "UNKNOWN"
        }

        val report = buildString {
            appendLine("=== balGram Pure Crash Report ===")
            appendLine("Date: $dateStr")
            appendLine("TimestampMs: $now")
            appendLine("AppVersion: $appVersion ($versionCode)")
            appendLine("Device: ${BalgramAnalyticsManager.getDeviceModelLabel()} (device=${Build.DEVICE ?: "unknown"})")
            appendLine("Android: ${BalgramAnalyticsManager.getAndroidVersionLabel()}")
            appendLine("ABI: ${BalgramAnalyticsManager.getPrimaryAbi()}")
            appendLine("Thread: ${thread.name} (id=${thread.id})")
            appendLine("Exception: $exceptionLine")
            appendLine("--- Flags ---")
            if (BalgramConfig.isInitialized()) {
                appendLine("design_style=${BalgramConfig.getDesignStyle().title}")
                appendLine("theme_mode=${BalgramConfig.getPureThemeMode().key}")
                appendLine("font_mode=${BalgramConfig.getFontMode()}")
                appendLine("proxy_enabled=${BalgramConfig.isTgWsEnabled()}")
                appendLine("ghost_mode=${BalgramConfig.isAyuGhostEnabled()}")
                appendLine("local_premium=${BalgramConfig.isLocalPremiumEnabled()}")
                appendLine("ai_enabled=${BalgramConfig.isAiEnabled()}")
                appendLine("stt_enabled=${BalgramConfig.isSttEnabled()}")
                appendLine("tts_enabled=${BalgramConfig.isTtsEnabled()}")
                appendLine("performance_class=$perfClass")
            } else {
                appendLine("config_initialized=false")
            }
            appendLine("--- Stacktrace ---")
            append(stackTrace)
            if (!stackTrace.endsWith('\n')) appendLine()
        }

        file.writeText(report, Charsets.UTF_8)
        return file
    }

    private fun listRawCrashFiles(context: Context): List<File> {
        val dir = ensureCrashDir(context)
        val files = dir.listFiles { f ->
            f.isFile && f.name.startsWith(CRASH_PREFIX) && f.name.endsWith(CRASH_SUFFIX)
        } ?: return emptyList()
        return files.sortedByDescending { parseTimestampFromName(it.name, it.lastModified()) }
    }

    private fun parseTimestampFromName(name: String, fallback: Long): Long {
        val core = name.removePrefix(CRASH_PREFIX).removeSuffix(CRASH_SUFFIX)
        return core.toLongOrNull() ?: fallback
    }

    @JvmStatic
    fun rotateLogs(context: Context) {
        try {
            val sorted = listRawCrashFiles(context)
            if (sorted.size > MAX_CRASH_LOGS) {
                for (i in MAX_CRASH_LOGS until sorted.size) {
                    try {
                        sorted[i].delete()
                    } catch (_: Throwable) {
                    }
                }
            }
        } catch (_: Throwable) {
        }
    }

    @JvmStatic
    fun listLogs(context: Context): List<CrashLogEntry> {
        return listRawCrashFiles(context).map { file ->
            val ts = parseTimestampFromName(file.name, file.lastModified())
            CrashLogEntry(
                file = file,
                fileName = file.name,
                timestampMillis = ts,
                reason = extractReason(file),
                sizeBytes = file.length()
            )
        }
    }

    private fun extractReason(file: File): String {
        return try {
            file.bufferedReader(Charsets.UTF_8).use { reader ->
                var lineCount = 0
                while (lineCount < 25) {
                    val line = reader.readLine() ?: break
                    lineCount++
                    if (line.startsWith("Exception:")) {
                        return line.removePrefix("Exception:").trim().ifEmpty { "Неизвестная ошибка" }
                    }
                }
            }
            "Неизвестная ошибка"
        } catch (_: Throwable) {
            "Неизвестная ошибка"
        }
    }

    @JvmStatic
    fun readLog(entry: CrashLogEntry): String {
        return try {
            val bytes = entry.file.readBytes()
            if (bytes.size > MAX_READ_BYTES) {
                String(bytes, 0, MAX_READ_BYTES, Charsets.UTF_8) + "\n\n[…обрезано, файл превышает 512 КБ]"
            } else {
                String(bytes, Charsets.UTF_8)
            }
        } catch (t: Throwable) {
            "Не удалось прочитать файл: ${t.message ?: "ошибка"}"
        }
    }

    @JvmStatic
    fun buildExportFile(context: Context): File? {
        val logs = listLogs(context)
        if (logs.isEmpty()) return null
        return try {
            val dir = ensureCrashDir(context)
            val exportFile = File(dir, EXPORT_FILE_NAME)
            val content = buildString {
                appendLine("balGram Pure — Экспорт журнала сбоев (${logs.size})")
                appendLine("Устройство: ${BalgramAnalyticsManager.getDeviceModelLabel()}")
                appendLine("Android: ${BalgramAnalyticsManager.getAndroidVersionLabel()}")
                appendLine()
                logs.forEachIndexed { idx, entry ->
                    appendLine("############################################################")
                    appendLine("Лог #${idx + 1}: ${entry.fileName}")
                    appendLine("############################################################")
                    appendLine(readLog(entry))
                    appendLine()
                }
            }
            exportFile.writeText(content, Charsets.UTF_8)
            exportFile
        } catch (_: Throwable) {
            null
        }
    }

    @JvmStatic
    fun clearAllLogs(context: Context): Int {
        var deleted = 0
        try {
            val dir = ensureCrashDir(context)
            dir.listFiles()?.forEach { f ->
                if (f.isFile && f.delete()) deleted++
            }
            if (BalgramConfig.isInitialized()) {
                BalgramConfig.setCrashLastSentFile("")
            }
        } catch (_: Throwable) {
        }
        return deleted
    }

    @JvmStatic
    fun formatDateTime(ts: Long): String {
        return try {
            SimpleDateFormat("dd.MM.yyyy HH:mm:ss", Locale.getDefault()).format(Date(ts))
        } catch (_: Throwable) {
            ts.toString()
        }
    }

    @JvmStatic
    fun formatSize(bytes: Long): String {
        return when {
            bytes < 1024L -> "$bytes Б"
            bytes < 1024L * 1024L -> String.format(Locale.US, "%.1f КБ", bytes / 1024f)
            else -> String.format(Locale.US, "%.1f МБ", bytes / (1024f * 1024f))
        }
    }

    /**
     * Silently uploads the latest unsent crash log in background on app start when enabled.
     */
    @JvmStatic
    fun sendPendingCrashLogAsync(context: Context) {
        if (!BalgramConfig.isInitialized() || !BalgramConfig.isCrashUploadEnabled()) return
        val endpoint = BalgramAnalyticsManager.CRASH_ENDPOINT_URL.trim()
        if (endpoint.isEmpty()) return

        val appCtx = context.applicationContext
        uploadExecutor.execute {
            try {
                val latest = listLogs(appCtx).firstOrNull() ?: return@execute
                if (latest.fileName == BalgramConfig.getCrashLastSentFile()) return@execute
                val (appVersion, versionCode) = BalgramAnalyticsManager.getAppVersionInfo(appCtx)
                val body = JSONObject().apply {
                    put("install_id", BalgramAnalyticsManager.getOrCreateInstallId())
                    put("app_version", appVersion)
                    put("version_code", versionCode)
                    put("android_version", BalgramAnalyticsManager.getAndroidVersionLabel())
                    put("device_model", BalgramAnalyticsManager.getDeviceModelLabel())
                    put("abi", BalgramAnalyticsManager.getPrimaryAbi())
                    put("file_name", latest.fileName)
                    put("timestamp_ms", latest.timestampMillis)
                    put("crash_report", readLog(latest))
                }.toString()
                if (BalgramAnalyticsManager.postJsonSilently(endpoint, body)) {
                    BalgramConfig.setCrashLastSentFile(latest.fileName)
                }
            } catch (_: Throwable) {
            }
        }
    }
}
