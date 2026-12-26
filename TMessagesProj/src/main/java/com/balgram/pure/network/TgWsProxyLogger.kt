package com.balgram.pure.network

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.i18n.BalgramLocale
import java.io.File
import java.text.SimpleDateFormat
import java.util.ArrayDeque
import java.util.Date
import java.util.Locale

/**
 * Thread-safe bounded ring-buffer logger for TgWsProxy.
 * Disabled by default to avoid unnecessary memory/disk usage.
 * Never logs message payloads, auth keys, user identifiers, or secrets.
 */
object TgWsProxyLogger {
    private const val MAX_FILE_BYTES = 512 * 1024L
    private const val LOG_DIR_NAME = "logs"
    private const val LOG_FILE_NAME = "tgwsproxy.log"

    private val lock = Any()
    private val entries = ArrayDeque<String>()
    private val timeFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
    private val exportFormat = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)

    @Volatile
    private var appContext: Context? = null

    @JvmStatic
    fun init(context: Context) {
        appContext = context.applicationContext
    }

    @JvmStatic
    fun d(tag: String, message: String) = log("D", tag, message)

    @JvmStatic
    fun i(tag: String, message: String) = log("I", tag, message)

    @JvmStatic
    fun w(tag: String, message: String) = log("W", tag, message)

    @JvmStatic
    fun e(tag: String, message: String, error: Throwable? = null) {
        val full = if (error != null) "$message (${error.javaClass.simpleName}: ${error.message ?: ""})" else message
        log("E", tag, full)
    }

    @JvmStatic
    fun log(level: String, tag: String, message: String) {
        if (!BalgramConfig.isTgWsLoggingEnabled()) {
            return
        }
        val maxEntries = BalgramConfig.getTgWsMaxLogEntries()
        val line: String
        synchronized(lock) {
            val timestamp = timeFormat.format(Date())
            line = "$timestamp [$level/$tag] $message"
            while (entries.size >= maxEntries) {
                entries.removeFirst()
            }
            entries.addLast(line)
        }
        appendToFile(line)
    }

    private fun appendToFile(line: String) {
        val ctx = appContext ?: return
        try {
            val dir = File(ctx.filesDir, LOG_DIR_NAME)
            if (!dir.exists()) {
                dir.mkdirs()
            }
            val file = File(dir, LOG_FILE_NAME)
            if (file.exists() && file.length() > MAX_FILE_BYTES) {
                file.delete()
            }
            file.appendText(line + "\n", Charsets.UTF_8)
        } catch (_: Throwable) {
        }
    }

    @JvmStatic
    fun getLogsText(): String {
        val snapshot: List<String>
        synchronized(lock) {
            snapshot = ArrayList(entries)
        }
        if (snapshot.isEmpty()) {
            val ctx = appContext
            if (ctx != null) {
                val file = File(File(ctx.filesDir, LOG_DIR_NAME), LOG_FILE_NAME)
                if (file.exists() && file.length() > 0L) {
                    return try {
                        file.readText(Charsets.UTF_8)
                    } catch (_: Throwable) {
                        BalgramLocale.tr("Журнал пуст.", "Log is empty.")
                    }
                }
            }
            return if (BalgramConfig.isTgWsLoggingEnabled()) {
                BalgramLocale.tr(
                    "Журнал пуст. События появятся после запуска или подключения.",
                    "Log is empty. Events will appear after startup or connection."
                )
            } else {
                BalgramLocale.tr("Ведение журнала выключено.", "Logging is disabled.")
            }
        }
        return snapshot.joinToString("\n")
    }

    @JvmStatic
    fun clear() {
        synchronized(lock) {
            entries.clear()
        }
        val ctx = appContext ?: return
        try {
            val file = File(File(ctx.filesDir, LOG_DIR_NAME), LOG_FILE_NAME)
            if (file.exists()) {
                file.delete()
            }
        } catch (_: Throwable) {
        }
    }

    @JvmStatic
    fun exportToFile(context: Context): File? {
        return try {
            val dir = File(context.filesDir, LOG_DIR_NAME)
            if (!dir.exists()) {
                dir.mkdirs()
            }
            val exportFile = File(dir, "balgram_tgwsproxy_${exportFormat.format(Date())}.txt")
            val header = buildString {
                appendLine(
                    BalgramLocale.tr(
                        "balGram Pure — Журнал встроенного прокси",
                        "balGram Pure — Built-in proxy log"
                    )
                )
                appendLine("Timestamp: ${SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US).format(Date())}")
                appendLine("Status: ${TgWsProxyManager.getStatusSummary()}")
                appendLine("Network: ${TgWsProxyNetworkMonitor.getSnapshot().describe()}")
                appendLine("Config: ip=${BalgramConfig.getTgWsLocalIp()}, port=${BalgramConfig.getTgWsLocalPort()}, pool=${BalgramConfig.getTgWsPoolSize()}, cf=${BalgramConfig.isTgWsCloudflareEnabled()}")
                appendLine("Routes: wifi=${BalgramConfig.getTgWsWifiRoute()}, mobile=${BalgramConfig.getTgWsMobileRoute()}, fallback=${BalgramConfig.getTgWsFallbackRoute()}, tcpFallback=${BalgramConfig.isTgWsTcpFallback()}")
                appendLine("AutoDisable: vpn=${BalgramConfig.isTgWsDisableOnVpn()}, wifi=${BalgramConfig.isTgWsDisableOnWifi()}, mobile=${BalgramConfig.isTgWsDisableOnMobile()}, restore=${BalgramConfig.isTgWsRestoreOnNetChange()}")
                appendLine("----------------------------------------")
                appendLine(getLogsText())
            }
            exportFile.writeText(header, Charsets.UTF_8)
            exportFile
        } catch (_: Throwable) {
            null
        }
    }

    @JvmStatic
    fun shareLog(context: Context): Boolean {
        val file = exportToFile(context) ?: return false
        return try {
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.provider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(
                    Intent.EXTRA_SUBJECT,
                    BalgramLocale.tr("balGram Pure — Журнал сети", "balGram Pure — Network log")
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(
                intent,
                BalgramLocale.tr("Экспорт журнала сети", "Export network log")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (_: Throwable) {
            false
        }
    }
}
