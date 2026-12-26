package com.balgram.pure.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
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
import com.balgram.pure.ui.common.BalgramSettingsUi
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.Components.LayoutHelper
import java.io.File

/**
 * "Диагностика и статистика" settings screen.
 * Contains anonymized telemetry controls, real JSON payload inspector, and local crashlog viewer/export.
 */
class DiagnosticsSettingsActivity : BaseFragment() {

    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null

    override fun onResume() {
        super.onResume()
        parentActivity?.let { rebuildUi(it) }
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle("Диагностика и статистика")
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

        val accent = BalgramSettingsUi.accentColor()
        val textSecondary = BalgramSettingsUi.textSecondary()

        // 1. Анонимная статистика
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Анонимная статистика", topDp = 10f))
        val analyticsCard = BalgramSettingsUi.createCard(context)
        val analyticsOn = BalgramConfig.isAnalyticsEnabled()
        val dependentAnalyticsViews = ArrayList<View>()

        analyticsCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Анонимная статистика",
                subtitle = "Обезличенные параметры устройства и режимов не чаще 1 раза в сутки",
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
                title = "Отправлять крашлоги",
                subtitle = "Тихая фоновая отправка последнего отчёта о сбое при следующем запуске",
                checked = BalgramConfig.isCrashUploadEnabled(),
                showDivider = true
            ) { on ->
                BalgramConfig.setCrashUploadEnabled(on)
            }
        )

        analyticsCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Посмотреть отправляемые данные",
                subtitle = "Реальный JSON без номеров, ников, userId и чатов",
                showDivider = true
            ) { showPayloadDialog(context) }
        )

        val installIdRow = BalgramSettingsUi.createNavRow(
            context = context,
            title = "Сбросить install_id",
            subtitle = "Случайный локальный UUID установки",
            value = BalgramAnalyticsManager.getShortInstallId(),
            valueColor = accent,
            showDivider = false
        ) { confirmResetInstallId(context) }
        analyticsCard.addView(installIdRow)
        BalgramSettingsUi.addCardWithEdges(container, analyticsCard)

        val statusHint = if (BalgramAnalyticsManager.ANALYTICS_ENDPOINT_URL.isBlank()) {
            "Сервер отправки пока не настроен — статистика и крашлоги сохраняются только локально. Последняя отправка: ${BalgramAnalyticsManager.getLastSentFormatted()}."
        } else {
            "Статус: ${BalgramAnalyticsManager.getStatusSummary()} · Последняя отправка: ${BalgramAnalyticsManager.getLastSentFormatted()}."
        }
        val hintView = BalgramSettingsUi.createHintText(context, statusHint, topDp = 6f, bottomDp = 2f)
        container.addView(hintView)
        dependentAnalyticsViews.add(hintView)
        BalgramSettingsUi.setSectionEnabled(hintView, analyticsOn)

        // 2. Журнал сбоев (Крашлоги)
        val logs = BalgramCrashHandler.listLogs(context)
        container.addView(
            BalgramSettingsUi.createSectionHeader(
                context,
                "Журнал сбоев (Крашлоги) · ${logs.size}/${BalgramCrashHandler.MAX_CRASH_LOGS}"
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
                text = "Сбоев не зафиксировано"
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15.5f)
                typeface = AndroidUtilities.bold()
                setTextColor(BalgramSettingsUi.textPrimary())
            })
            emptyCard.addView(
                BalgramSettingsUi.createBodyText(
                    context,
                    "При критической ошибке полный отчёт сохранится в filesDir/balgram_crashes.",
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

        // Actions card for crash logs (locked when journal is empty)
        val actionsCard = BalgramSettingsUi.createCard(context)
        actionsCard.addView(
            BalgramSettingsUi.createActionRow(
                context = context,
                title = "Экспортировать все",
                subtitle = "Объединить все сохранённые отчёты в один файл",
                titleColor = accent,
                showDivider = true
            ) {
                val exportFile = BalgramCrashHandler.buildExportFile(context)
                if (exportFile != null) {
                    shareFile(context, exportFile, "Крашлоги balGram Pure")
                } else {
                    Toast.makeText(context, "Нет файлов для экспорта", Toast.LENGTH_SHORT).show()
                }
            }
        )
        actionsCard.addView(
            BalgramSettingsUi.createActionRow(
                context = context,
                title = "Очистить журнал",
                subtitle = "Удалить все сохранённые отчёты с устройства",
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
            .setTitle("Отправляемые данные (JSON)")
            .setView(scrollV)
            .setNeutralButton("Копировать") { _, _ ->
                copyToClipboard(context, "balGram Pure Analytics JSON", jsonText)
            }
            .setPositiveButton("Закрыть", null)
            .show()
    }

    private fun confirmResetInstallId(context: Context) {
        AlertDialog.Builder(context)
            .setTitle("Сбросить install_id?")
            .setMessage("Будет создан новый случайный идентификатор установки. Старый UUID удалится.")
            .setPositiveButton("Сбросить") { _, _ ->
                BalgramAnalyticsManager.resetInstallId()
                Toast.makeText(context, "Новый install_id создан", Toast.LENGTH_SHORT).show()
                rebuildUi(context)
            }
            .setNegativeButton("Отмена", null)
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
            .setNeutralButton("Копировать") { _, _ ->
                copyToClipboard(context, entry.fileName, fullText)
            }
            .setNegativeButton("Поделиться") { _, _ ->
                shareFile(context, entry.file, entry.fileName)
            }
            .setPositiveButton("Закрыть", null)
            .show()
    }

    private fun confirmClearLogs(context: Context, count: Int) {
        AlertDialog.Builder(context)
            .setTitle("Очистить журнал сбоев?")
            .setMessage("Будут удалены все сохранённые крашлоги ($count).")
            .setPositiveButton("Очистить") { _, _ ->
                val deleted = BalgramCrashHandler.clearAllLogs(context)
                Toast.makeText(context, "Удалено файлов: $deleted", Toast.LENGTH_SHORT).show()
                rebuildUi(context)
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun copyToClipboard(context: Context, label: String, text: String) {
        try {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText(label, text))
            Toast.makeText(context, "Скопировано в буфер обмена", Toast.LENGTH_SHORT).show()
        } catch (_: Throwable) {
            Toast.makeText(context, "Не удалось скопировать", Toast.LENGTH_SHORT).show()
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
            context.startActivity(Intent.createChooser(intent, "Поделиться логом"))
        } catch (_: Throwable) {
            Toast.makeText(context, "Не удалось поделиться файлом", Toast.LENGTH_SHORT).show()
        }
    }
}
