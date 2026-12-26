package com.balgram.pure.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.text.TextUtils
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.FileProvider
import com.balgram.pure.analytics.BalgramAnalyticsManager
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.crash.BalgramCrashHandler
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.ui.common.BalgramSettingsUi
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.Components.LayoutHelper
import java.io.File

/**
 * "System & Diagnostics" settings screen (bilingual RU/EN).
 * Contains anonymized telemetry controls, real JSON payload inspector,
 * test report button with clear status, and local crashlog viewer/export.
 */
class DiagnosticsSettingsActivity : BaseFragment() {

    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null
    private var testStatusText: String? = null
    private var testingReport = false

    override fun onResume() {
        super.onResume()
        parentActivity?.let { rebuildUi(it) }
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle(BalgramLocale.tr("Диагностика и статистика", "Diagnostics & stats"))
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                if (id == -1) finishFragment()
            }
        })

        val (scroll, content) = BalgramSettingsUi.createScrollRoot(context, actionBar, bottomExtraDp = 32)
        rootScroll = scroll
        contentLayout = content
        fragmentView = scroll

        rebuildUi(context)
        return scroll
    }

    private fun rebuildUi(context: Context) {
        val container = contentLayout ?: return
        container.removeAllViews()
        BalgramSettingsUi.refreshScaffold(rootScroll, actionBar)
        actionBar.setTitle(BalgramLocale.tr("Диагностика и статистика", "Diagnostics & stats"))

        val accent = BalgramSettingsUi.accentColor()
        val textSecondary = BalgramSettingsUi.textSecondary()

        // 1. Anonymized analytics
        container.addView(
            BalgramSettingsUi.createSectionHeader(
                context,
                BalgramLocale.tr("Анонимная статистика", "Anonymous statistics"),
                topDp = 10f
            )
        )
        val analyticsCard = BalgramSettingsUi.createCard(context)
        val analyticsOn = BalgramConfig.isAnalyticsEnabled()
        val dependentAnalyticsViews = ArrayList<View>()

        analyticsCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Анонимная статистика", "Anonymous statistics"),
                subtitle = BalgramLocale.tr(
                    "Обезличенные параметры устройства и режимов не чаще 1 раза в сутки",
                    "Anonymized device & mode metrics at most once per day"
                ),
                checked = analyticsOn,
                showDivider = true
            ) { on ->
                BalgramConfig.setAnalyticsEnabled(on)
                if (on) {
                    BalgramAnalyticsManager.trackAppStartIfAllowed(context)
                }
                dependentAnalyticsViews.forEach { BalgramSettingsUi.setSectionEnabled(it, on) }
            }
        )

        analyticsCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Отправлять крашлоги", "Upload crash logs"),
                subtitle = BalgramLocale.tr(
                    "Тихая фоновая отправка последнего отчёта о сбое при следующем запуске",
                    "Silent background upload of the latest crash report on next launch"
                ),
                checked = BalgramConfig.isCrashUploadEnabled(),
                showDivider = true
            ) { on ->
                BalgramConfig.setCrashUploadEnabled(on)
            }
        )

        analyticsCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Посмотреть отправляемые данные", "Inspect outbound payload"),
                subtitle = BalgramLocale.tr(
                    "Реальный JSON без номеров, ников, userId и чатов",
                    "Real JSON with no phones, usernames, userIds, or chats"
                ),
                showDivider = true
            ) { showPayloadDialog(context) }
        )

        analyticsCard.addView(
            BalgramSettingsUi.createActionRow(
                context = context,
                title = if (testingReport) {
                    BalgramLocale.tr("Отправка тестового отчёта…", "Sending test report…")
                } else {
                    BalgramLocale.tr("Отправить тестовый отчёт", "Send test report")
                },
                subtitle = testStatusText ?: BalgramLocale.tr(
                    "Проверить URL, ключ авторизации и ответ HTTP 2xx",
                    "Verify endpoint URL, auth header, and HTTP 2xx response"
                ),
                titleColor = accent,
                showDivider = true
            ) {
                if (testingReport) return@createActionRow
                testingReport = true
                testStatusText = BalgramLocale.tr("Выполняется запрос…", "Sending request…")
                rebuildUi(context)
                BalgramAnalyticsManager.sendTestReportAsync(context) { res ->
                    testingReport = false
                    testStatusText = if (res.success) {
                        BalgramLocale.tr(
                            "Успешно: HTTP ${res.httpCode} · ${res.latencyMs}мс (попыток: ${res.attempts})",
                            "Success: HTTP ${res.httpCode} · ${res.latencyMs}ms (attempts: ${res.attempts})"
                        )
                    } else {
                        res.errorMessage
                    }
                    Toast.makeText(context, testStatusText, Toast.LENGTH_LONG).show()
                    rebuildUi(context)
                }
            }
        )

        val installIdRow = BalgramSettingsUi.createNavRow(
            context = context,
            title = BalgramLocale.tr("Сбросить install_id", "Reset install_id"),
            subtitle = BalgramLocale.tr(
                "Случайный локальный UUID установки",
                "Random local installation UUID"
            ),
            value = BalgramAnalyticsManager.getShortInstallId(),
            valueColor = accent,
            showDivider = false
        ) { confirmResetInstallId(context) }
        analyticsCard.addView(installIdRow)
        BalgramSettingsUi.addCardWithEdges(container, analyticsCard)

        val statusHint = if (BalgramAnalyticsManager.ANALYTICS_ENDPOINT_URL.isBlank()) {
            BalgramLocale.tr(
                "Сервер отправки пока не настроен — укажите ANALYTICS_ENDPOINT_URL (и ANALYTICS_API_KEY) в BalgramAnalyticsManager.kt. Последняя отправка: ${BalgramAnalyticsManager.getLastSentFormatted()}.",
                "Endpoint not configured yet — set ANALYTICS_ENDPOINT_URL (and ANALYTICS_API_KEY) in BalgramAnalyticsManager.kt. Last sent: ${BalgramAnalyticsManager.getLastSentFormatted()}."
            )
        } else {
            BalgramLocale.tr(
                "Статус: ${BalgramAnalyticsManager.getStatusSummary()} · Последняя отправка: ${BalgramAnalyticsManager.getLastSentFormatted()}.",
                "Status: ${BalgramAnalyticsManager.getStatusSummary()} · Last sent: ${BalgramAnalyticsManager.getLastSentFormatted()}."
            )
        }
        val hintView = BalgramSettingsUi.createHintText(context, statusHint, topDp = 6f, bottomDp = 2f)
        container.addView(hintView)
        dependentAnalyticsViews.add(hintView)
        BalgramSettingsUi.setSectionEnabled(hintView, analyticsOn)

        // 2. Crash logs
        val logs = BalgramCrashHandler.listLogs(context)
        container.addView(
            BalgramSettingsUi.createSectionHeader(
                context,
                "${BalgramLocale.tr("Журнал сбоев (Крашлоги)", "Crash logs")} · ${logs.size}/${BalgramCrashHandler.MAX_CRASH_LOGS}"
            )
        )

        if (logs.isEmpty()) {
            val emptyCard = BalgramSettingsUi.createCard(context).apply {
                setPadding(
                    AndroidUtilities.dp(16f),
                    AndroidUtilities.dp(16f),
                    AndroidUtilities.dp(16f),
                    AndroidUtilities.dp(16f)
                )
            }
            emptyCard.addView(TextView(context).apply {
                text = BalgramLocale.tr("Сбоев не зафиксировано", "No crashes recorded")
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15.5f)
                typeface = AndroidUtilities.bold()
                setTextColor(BalgramSettingsUi.textPrimary())
            })
            emptyCard.addView(
                BalgramSettingsUi.createBodyText(
                    context,
                    BalgramLocale.tr(
                        "При критической ошибке полный отчёт сохранится в filesDir/balgram_crashes.",
                        "On a fatal error, the full report is saved to filesDir/balgram_crashes."
                    ),
                    sizeSp = 13f,
                    color = textSecondary
                ),
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = AndroidUtilities.dp(3f) }
            )
            BalgramSettingsUi.addCardWithEdges(container, emptyCard)
        } else {
            val logsCard = BalgramSettingsUi.createCard(context)
            logs.forEachIndexed { idx, entry ->
                val dateLabel = BalgramCrashHandler.formatDateTime(entry.timestampMillis)
                val sizeLabel = BalgramCrashHandler.formatSize(entry.sizeBytes)
                logsCard.addView(
                    BalgramSettingsUi.createNavRow(
                        context = context,
                        title = dateLabel,
                        subtitle = entry.reason,
                        value = sizeLabel,
                        valueColor = textSecondary,
                        showDivider = idx < logs.lastIndex
                    ) { showCrashLogViewer(context, entry) }
                )
            }
            BalgramSettingsUi.addCardWithEdges(container, logsCard)
        }

        val actionsCard = BalgramSettingsUi.createCard(context)
        actionsCard.addView(
            BalgramSettingsUi.createActionRow(
                context = context,
                title = BalgramLocale.tr("Экспортировать все", "Export all"),
                subtitle = BalgramLocale.tr(
                    "Объединить все сохранённые отчёты в один файл",
                    "Combine all saved reports into one file"
                ),
                titleColor = accent,
                showDivider = true
            ) {
                val exportFile = BalgramCrashHandler.buildExportFile(context)
                if (exportFile != null) {
                    shareFile(context, exportFile, BalgramLocale.tr("Крашлоги balGram Pure", "balGram Pure Crash Logs"))
                } else {
                    Toast.makeText(
                        context,
                        BalgramLocale.tr("Нет файлов для экспорта", "No files to export"),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
        actionsCard.addView(
            BalgramSettingsUi.createActionRow(
                context = context,
                title = BalgramLocale.tr("Очистить журнал", "Clear logs"),
                subtitle = BalgramLocale.tr(
                    "Удалить все сохранённые отчёты с устройства",
                    "Delete all saved reports from this device"
                ),
                titleColor = BalgramSettingsUi.dangerColor(),
                showDivider = false
            ) { confirmClearLogs(context, logs.size) }
        )
        BalgramSettingsUi.setSectionEnabled(actionsCard, logs.isNotEmpty())
        BalgramSettingsUi.addCardWithEdges(container, actionsCard, topDp = 10f)
    }

    private fun showPayloadDialog(context: Context) {
        val jsonText = BalgramAnalyticsManager.getPrettyPayloadPreview(context)
        val scrollV = ScrollView(context)
        val scrollH = HorizontalScrollView(context)
        val tv = TextView(context).apply {
            text = jsonText
            typeface = Typeface.MONOSPACE
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f)
            setTextColor(BalgramSettingsUi.textPrimary())
            setTextIsSelectable(true)
            setPadding(
                AndroidUtilities.dp(18f),
                AndroidUtilities.dp(12f),
                AndroidUtilities.dp(18f),
                AndroidUtilities.dp(12f)
            )
        }
        scrollH.addView(tv)
        scrollV.addView(scrollH)

        AlertDialog.Builder(context)
            .setTitle(BalgramLocale.tr("Отправляемые данные (JSON)", "Outbound payload (JSON)"))
            .setView(scrollV)
            .setNeutralButton(BalgramLocale.tr("Копировать", "Copy")) { _, _ ->
                copyToClipboard(context, "balGram Pure Analytics JSON", jsonText)
            }
            .setPositiveButton(BalgramLocale.tr("Закрыть", "Close"), null)
            .show()
    }

    private fun confirmResetInstallId(context: Context) {
        AlertDialog.Builder(context)
            .setTitle(BalgramLocale.tr("Сбросить install_id?", "Reset install_id?"))
            .setMessage(
                BalgramLocale.tr(
                    "Будет создан новый случайный идентификатор установки. Старый UUID удалится.",
                    "A new random installation ID will be generated and the old UUID removed."
                )
            )
            .setPositiveButton(BalgramLocale.tr("Сбросить", "Reset")) { _, _ ->
                BalgramAnalyticsManager.resetInstallId()
                Toast.makeText(
                    context,
                    BalgramLocale.tr("Новый install_id создан", "New install_id generated"),
                    Toast.LENGTH_SHORT
                ).show()
                rebuildUi(context)
            }
            .setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
            .show()
    }

    private fun showCrashLogViewer(context: Context, entry: BalgramCrashHandler.CrashLogEntry) {
        val fullText = BalgramCrashHandler.readLog(entry)
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        header.addView(TextView(context).apply {
            text = "${entry.fileName} · ${BalgramCrashHandler.formatSize(entry.sizeBytes)}"
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f)
            setTextColor(BalgramSettingsUi.textSecondary())
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            setPadding(
                AndroidUtilities.dp(18f),
                AndroidUtilities.dp(4f),
                AndroidUtilities.dp(18f),
                AndroidUtilities.dp(6f)
            )
        })

        val scrollV = ScrollView(context)
        val scrollH = HorizontalScrollView(context)
        val tv = TextView(context).apply {
            text = fullText
            typeface = Typeface.MONOSPACE
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11f)
            setTextColor(BalgramSettingsUi.textPrimary())
            setTextIsSelectable(true)
            setPadding(
                AndroidUtilities.dp(18f),
                AndroidUtilities.dp(6f),
                AndroidUtilities.dp(18f),
                AndroidUtilities.dp(14f)
            )
        }
        scrollH.addView(tv)
        scrollV.addView(scrollH)
        header.addView(scrollV, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        AlertDialog.Builder(context)
            .setTitle(BalgramCrashHandler.formatDateTime(entry.timestampMillis))
            .setView(header)
            .setNeutralButton(BalgramLocale.tr("Копировать", "Copy")) { _, _ ->
                copyToClipboard(context, entry.fileName, fullText)
            }
            .setNegativeButton(BalgramLocale.tr("Поделиться", "Share")) { _, _ ->
                shareFile(context, entry.file, entry.fileName)
            }
            .setPositiveButton(BalgramLocale.tr("Закрыть", "Close"), null)
            .show()
    }

    private fun confirmClearLogs(context: Context, count: Int) {
        AlertDialog.Builder(context)
            .setTitle(BalgramLocale.tr("Очистить журнал сбоев?", "Clear crash logs?"))
            .setMessage(
                BalgramLocale.tr(
                    "Будут удалены все сохранённые крашлоги ($count).",
                    "All saved crash logs ($count) will be deleted."
                )
            )
            .setPositiveButton(BalgramLocale.tr("Очистить", "Clear")) { _, _ ->
                val deleted = BalgramCrashHandler.clearAllLogs(context)
                Toast.makeText(
                    context,
                    BalgramLocale.tr("Удалено файлов: $deleted", "Deleted files: $deleted"),
                    Toast.LENGTH_SHORT
                ).show()
                rebuildUi(context)
            }
            .setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
            .show()
    }

    private fun copyToClipboard(context: Context, label: String, text: String) {
        try {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText(label, text))
            Toast.makeText(
                context,
                BalgramLocale.tr("Скопировано в буфер обмена", "Copied to clipboard"),
                Toast.LENGTH_SHORT
            ).show()
        } catch (_: Throwable) {
            Toast.makeText(
                context,
                BalgramLocale.tr("Не удалось скопировать", "Failed to copy"),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun shareFile(context: Context, file: File, subject: String) {
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                Intent.createChooser(intent, BalgramLocale.tr("Поделиться логом", "Share log"))
            )
        } catch (_: Throwable) {
            Toast.makeText(
                context,
                BalgramLocale.tr("Не удалось поделиться файлом", "Failed to share file"),
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}
