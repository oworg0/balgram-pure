package com.balgram.pure.about

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.balgram.pure.analytics.BalgramAnalyticsManager
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.crash.BalgramCrashHandler
import com.balgram.pure.data.ayu.AyuDatabaseHelper
import com.balgram.pure.data.filters.MessageFiltersManager
import com.balgram.pure.data.pins.LocalPinsManager
import com.balgram.pure.i18n.BalgramLocale
import org.json.JSONArray
import org.json.JSONObject
import org.telegram.messenger.BuildVars
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Handles export/import/reset of balGram Pure configuration as well as GDPR-style
 * full local data export ("Запрос всех данных о себе") as readable JSON / ZIP.
 */
object BalgramBackupManager {

    private const val EXPORT_DIR_NAME = "balgram_exports"
    private const val BACKUP_SCHEMA_VERSION = 1

    private fun ensureExportDir(context: Context): File {
        val dir = File(context.filesDir, EXPORT_DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun timestamp(): String =
        SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())

    @JvmStatic
    fun buildConfigJson(context: Context): JSONObject {
        val prefs = context.getSharedPreferences(BalgramConfig.PREFS_NAME, Context.MODE_PRIVATE)
        val settingsObj = JSONObject()
        for ((k, v) in prefs.all.toSortedMap()) {
            when (v) {
                is Boolean, is Int, is Long, is Float, is Double, is String -> settingsObj.put(k, v)
                is Set<*> -> {
                    val arr = JSONArray()
                    v.forEach { if (it != null) arr.put(it.toString()) }
                    settingsObj.put(k, arr)
                }
            }
        }
        val typedObj = JSONObject()
        for ((k, v) in prefs.all.toSortedMap()) {
            val typeTag = when (v) {
                is Boolean -> "bool"
                is Int -> "int"
                is Long -> "long"
                is Float -> "float"
                is String -> "string"
                is Set<*> -> "string_set"
                else -> continue
            }
            typedObj.put(k, typeTag)
        }
        val (verName, verCode) = BalgramAnalyticsManager.getAppVersionInfo(context)
        return JSONObject().apply {
            put("app", "balGram Pure")
            put("schema_version", BACKUP_SCHEMA_VERSION)
            put("balgram_version", BalgramSupportConfig.BALGRAM_VERSION_NAME)
            put("base_version", verName)
            put("version_code", verCode)
            put("exported_at", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.US).format(Date()))
            put("types", typedObj)
            put("settings", settingsObj)
        }
    }

    @JvmStatic
    fun exportSettingsJsonFile(context: Context): File? {
        return try {
            val dir = ensureExportDir(context)
            val file = File(dir, "balgram_settings_${timestamp()}.json")
            file.writeText(buildConfigJson(context).toString(2), Charsets.UTF_8)
            file
        } catch (_: Throwable) {
            null
        }
    }

    @JvmStatic
    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String): Boolean {
        return try {
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.provider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, file.name)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (t: Throwable) {
            Toast.makeText(
                context,
                BalgramLocale.trFmt("Ошибка отправки файла: %s", "Failed to share file: %s", t.javaClass.simpleName),
                Toast.LENGTH_SHORT
            ).show()
            false
        }
    }

    /**
     * Imports a previously exported settings JSON string back into SharedPreferences.
     * Returns count of restored keys, or -1 on invalid JSON.
     */
    @JvmStatic
    fun importSettingsJson(context: Context, rawJson: String): Int {
        return try {
            val root = JSONObject(rawJson.removePrefix("\uFEFF").trim())
            val settingsObj = root.optJSONObject("settings") ?: return -1
            val typesObj = root.optJSONObject("types")
            val prefs = context.getSharedPreferences(BalgramConfig.PREFS_NAME, Context.MODE_PRIVATE)
            val editor = prefs.edit()
            var count = 0
            val keys = settingsObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val value = settingsObj.get(key)
                val hint = typesObj?.optString(key, "").orEmpty()
                when {
                    hint == "bool" || value is Boolean -> {
                        editor.putBoolean(key, value as? Boolean ?: settingsObj.optBoolean(key))
                        count++
                    }
                    hint == "long" -> {
                        editor.putLong(key, settingsObj.optLong(key))
                        count++
                    }
                    hint == "float" -> {
                        editor.putFloat(key, settingsObj.optDouble(key).toFloat())
                        count++
                    }
                    hint == "int" || value is Int -> {
                        editor.putInt(key, settingsObj.optInt(key))
                        count++
                    }
                    hint == "string_set" || value is JSONArray -> {
                        val arr = settingsObj.optJSONArray(key)
                        val set = HashSet<String>()
                        if (arr != null) {
                            for (i in 0 until arr.length()) {
                                set.add(arr.optString(i))
                            }
                        }
                        editor.putStringSet(key, set)
                        count++
                    }
                    value is Long -> {
                        editor.putLong(key, value)
                        count++
                    }
                    value is Double -> {
                        editor.putFloat(key, value.toFloat())
                        count++
                    }
                    value is String -> {
                        editor.putString(key, value)
                        count++
                    }
                }
            }
            editor.apply()
            count
        } catch (_: Throwable) {
            -1
        }
    }

    @JvmStatic
    fun resetAllSettings(context: Context) {
        val prefs = context.getSharedPreferences(BalgramConfig.PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
        BalgramConfig.init(context)
    }

    /**
     * Collects ALL locally stored balGram Pure data into a ZIP archive:
     * - settings.json (all config preferences)
     * - local_pins.json (locally pinned dialog IDs)
     * - message_filters.json (filter rules)
     * - analytics_summary.json (install_id + device telemetry snapshot)
     * - saved_history_summary.json (counts + sample info from local deleted/edited DB)
     * - crashlogs/ (all stored local crash reports)
     */
    @JvmStatic
    fun exportAllUserDataZip(context: Context): File? {
        return try {
            val dir = ensureExportDir(context)
            val zipFile = File(dir, "balgram_my_data_${timestamp()}.zip")
            ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
                fun putJson(entryName: String, json: String) {
                    zos.putNextEntry(ZipEntry(entryName))
                    zos.write(json.toByteArray(Charsets.UTF_8))
                    zos.closeEntry()
                }

                // 1. Settings
                putJson("settings.json", buildConfigJson(context).toString(2))

                // 2. Local pins
                val pinsJson = JSONObject().apply {
                    val arr = JSONArray()
                    try {
                        for (id in LocalPinsManager.getPinnedIds(0)) arr.put(id)
                    } catch (_: Throwable) {
                    }
                    put("pinned_dialog_ids", arr)
                }
                putJson("local_pins.json", pinsJson.toString(2))

                // 3. Message filters
                val filtersJson = JSONObject().apply {
                    put("enabled", BalgramConfig.isFiltersEnabled())
                    put("rules_raw", BalgramConfig.getFiltersRulesJson())
                    try {
                        put("rules_count", MessageFiltersManager.getRules().size)
                    } catch (_: Throwable) {
                    }
                }
                putJson("message_filters.json", filtersJson.toString(2))

                // 4. Analytics & install_id
                putJson("analytics_summary.json", BalgramAnalyticsManager.getPrettyPayloadPreview(context))

                // 5. Local saved deleted/edited messages summary (read directly via SQLite)
                val historyObj = collectHistorySummary(context)
                putJson("saved_history_summary.json", historyObj.toString(2))

                // 6. Crashlogs
                val logs = BalgramCrashHandler.listLogs(context)
                for (entry in logs) {
                    zos.putNextEntry(ZipEntry("crashlogs/${entry.fileName}"))
                    zos.write(BalgramCrashHandler.readLog(entry).toByteArray(Charsets.UTF_8))
                    zos.closeEntry()
                }

                // 7. Readme
                val readme = buildString {
                    appendLine(
                        BalgramLocale.tr(
                            "balGram Pure — Экспорт всех локальных данных",
                            "balGram Pure — Full Local Data Export"
                        )
                    )
                    appendLine(
                        BalgramLocale.trFmt(
                            "Версия приложения: %s (база %s)",
                            "App version: %s (base %s)",
                            BalgramSupportConfig.BALGRAM_VERSION_NAME,
                            BuildVars.BUILD_VERSION_STRING
                        )
                    )
                    appendLine(
                        BalgramLocale.tr(
                            "Все данные хранятся исключительно на вашем устройстве.",
                            "All data is stored exclusively on your device."
                        )
                    )
                    appendLine()
                    appendLine(BalgramLocale.tr("Содержимое архива:", "Archive contents:"))
                    appendLine(
                        BalgramLocale.tr(
                            "- settings.json — все настройки balGram Pure",
                            "- settings.json — all balGram Pure settings"
                        )
                    )
                    appendLine(
                        BalgramLocale.tr(
                            "- local_pins.json — локальные закреплённые чаты",
                            "- local_pins.json — locally pinned chats"
                        )
                    )
                    appendLine(
                        BalgramLocale.tr(
                            "- message_filters.json — правила фильтров сообщений",
                            "- message_filters.json — message filter rules"
                        )
                    )
                    appendLine(
                        BalgramLocale.tr(
                            "- analytics_summary.json — локальный install_id и обезличенные параметры",
                            "- analytics_summary.json — local install_id and anonymized parameters"
                        )
                    )
                    appendLine(
                        BalgramLocale.tr(
                            "- saved_history_summary.json — статистика сохранённых удалённых/изменённых сообщений",
                            "- saved_history_summary.json — stats for saved deleted/edited messages"
                        )
                    )
                    appendLine(
                        BalgramLocale.trFmt(
                            "- crashlogs/ — локальные отчёты о сбоях (%d)",
                            "- crashlogs/ — local crash reports (%d)",
                            logs.size
                        )
                    )
                }
                putJson("README.txt", readme)
            }
            zipFile
        } catch (_: Throwable) {
            null
        }
    }

    private fun collectHistorySummary(context: Context): JSONObject {
        val obj = JSONObject()
        try {
            val stats = AyuDatabaseHelper.getInstance(context).getStats()
            obj.put("deleted_messages_count", stats.deletedCount)
            obj.put("edited_messages_count", stats.editedCount)
            obj.put("activity_records_count", stats.activityCount)
            obj.put("read_dates_count", stats.readDatesCount)
        } catch (t: Throwable) {
            obj.put(
                "note",
                BalgramLocale.trFmt(
                    "База истории пуста или недоступна: %s",
                    "History database is empty or unavailable: %s",
                    t.javaClass.simpleName
                )
            )
        }
        return obj
    }
}
