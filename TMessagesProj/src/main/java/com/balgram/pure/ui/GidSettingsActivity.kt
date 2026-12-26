package com.balgram.pure.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.data.gid.GidScamBaseManager
import com.balgram.pure.ui.common.BalgramSettingsUi
import com.balgram.pure.ui.theme.PureDrawableFactory
import com.balgram.pure.ui.theme.PureThemePalette
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.BulletinFactory
import org.telegram.ui.Components.LayoutHelper

/**
 * Redesigned scam protection settings screen ("Защита от скама (База GiD)").
 * Features an interactive preview card with warning badge, live ID counter,
 * prominent update button with progress, and collapsible advanced options.
 */
class GidSettingsActivity : BaseFragment(), GidScamBaseManager.Listener {
    companion object {
        private const val REQUEST_CODE_IMPORT_FILE = 4901
    }

    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null
    private var operationInProgress = false
    private var advancedExpanded = false

    override fun onFragmentCreate(): Boolean {
        GidScamBaseManager.addListener(this)
        return super.onFragmentCreate()
    }

    override fun onFragmentDestroy() {
        GidScamBaseManager.removeListener(this)
        super.onFragmentDestroy()
    }

    override fun onResume() {
        super.onResume()
        operationInProgress = GidScamBaseManager.isBusy()
        parentActivity?.let { rebuildUi(it) }
    }

    override fun onCacheUpdated(count: Int, lastUpdatedMillis: Long) {
        operationInProgress = GidScamBaseManager.isBusy()
        val ctx = parentActivity ?: return
        AndroidUtilities.runOnUIThread {
            if (parentActivity != null) rebuildUi(ctx)
        }
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle("Защита от скама")
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                if (id == -1) finishFragment()
            }
        })

        val (scroll, content) = BalgramSettingsUi.createScrollRoot(context, actionBar, bottomExtraDp = 30)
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
        val danger = BalgramSettingsUi.dangerColor()
        val textPrimary = BalgramSettingsUi.textPrimary()
        val textSecondary = BalgramSettingsUi.textSecondary()
        val enabled = BalgramConfig.isGidEnabled()
        val count = GidScamBaseManager.getCachedCount()
        val statusText = GidScamBaseManager.getStatusText()
        val lastUpdated = GidScamBaseManager.formatLastUpdated()

        // 1. Interactive Preview Hero Card
        val heroCard = BalgramSettingsUi.createCard(context).apply {
            setPadding(
                AndroidUtilities.dp(16f),
                AndroidUtilities.dp(16f),
                AndroidUtilities.dp(16f),
                AndroidUtilities.dp(16f)
            )
        }

        // Mock profile/message preview showing the scam warning badge
        val previewBox = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            val pad = AndroidUtilities.dp(12f)
            setPadding(pad, pad, pad, pad)
            background = PureDrawableFactory.createRoundedRect(
                PureThemePalette.withAlpha(if (enabled) danger else textPrimary, if (BalgramSettingsUi.isDark()) 0x1A else 0x0C),
                if (BalgramSettingsUi.isOldClassic()) 6f else 14f
            )
            alpha = if (enabled) 1f else 0.55f
        }
        val avatar = FrameLayout(context).apply {
            background = PureDrawableFactory.createCircle(
                PureThemePalette.withAlpha(if (enabled) danger else textSecondary, 0x35)
            )
            addView(TextView(context).apply {
                text = "Д"
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17f)
                typeface = AndroidUtilities.bold()
                setTextColor(if (enabled) danger else textSecondary)
                gravity = Gravity.CENTER
            }, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT.toFloat()))
        }
        previewBox.addView(avatar, LinearLayout.LayoutParams(AndroidUtilities.dp(42f), AndroidUtilities.dp(42f)).apply {
            rightMargin = AndroidUtilities.dp(12f)
        })

        val previewCol = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        val nameLine = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        nameLine.addView(TextView(context).apply {
            text = "Демо-аккаунт"
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f)
            typeface = AndroidUtilities.bold()
            setTextColor(textPrimary)
        })
        if (enabled) {
            nameLine.addView(
                BalgramSettingsUi.createTag(
                    context,
                    "SCAM • GiD",
                    GidScamBaseManager.BADGE_COLOR_DEFAULT,
                    0xFFFFFFFF.toInt()
                ),
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    leftMargin = AndroidUtilities.dp(8f)
                }
            )
        }
        previewCol.addView(nameLine, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        previewCol.addView(TextView(context).apply {
            text = if (enabled) "Предупреждение отображается в профиле и чате" else "Проверка отключена — метки не показываются"
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f)
            setTextColor(textSecondary)
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = AndroidUtilities.dp(2f)
        })
        previewBox.addView(previewCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        heroCard.addView(previewBox, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        // Live stats row
        val statsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val countCol = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        countCol.addView(TextView(context).apply {
            text = count.toString()
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 26f)
            typeface = AndroidUtilities.bold()
            setTextColor(textPrimary)
        })
        countCol.addView(TextView(context).apply {
            text = "записей в локальной базе"
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f)
            setTextColor(textSecondary)
        })
        statsRow.addView(countCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val statusCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.END
        }
        val badgeColor = when {
            operationInProgress -> BalgramSettingsUi.warningColor()
            count > 0 && statusText.contains("Ошибка", ignoreCase = true) -> danger
            count > 0 -> BalgramSettingsUi.successColor()
            else -> textSecondary
        }
        statusCol.addView(
            BalgramSettingsUi.createTag(
                context,
                statusText,
                PureThemePalette.withAlpha(badgeColor, if (BalgramSettingsUi.isDark()) 0x30 else 0x1A),
                badgeColor
            )
        )
        statusCol.addView(TextView(context).apply {
            text = "Обновлено: $lastUpdated"
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f)
            setTextColor(textSecondary)
            gravity = Gravity.END
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = AndroidUtilities.dp(4f)
        })
        statsRow.addView(statusCol)
        heroCard.addView(statsRow, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = AndroidUtilities.dp(14f) })

        // Primary Update Button
        val updateBtn = BalgramSettingsUi.createPrimaryButton(
            context = context,
            label = if (operationInProgress) "Обновление базы…" else "Обновить базу",
            bgColor = accent,
            fgColor = BalgramSettingsUi.onAccentColor(accent),
            loading = operationInProgress,
            enabled = !operationInProgress
        ) { startDownload() }
        heroCard.addView(updateBtn, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = AndroidUtilities.dp(14f) })

        BalgramSettingsUi.addCardWithEdges(container, heroCard, topDp = 8f, bottomDp = 4f)

        // 2. Main settings card
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Проверка пользователей"))
        val mainCard = BalgramSettingsUi.createCard(context)
        mainCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Проверять по базе @GID_ScamBase",
                subtitle = "Показывать метки предупреждения для известных ID",
                checked = enabled,
                iconRes = R.drawable.msg_warning,
                iconTint = danger,
                showDivider = true
            ) {
                BalgramConfig.setGidEnabled(it)
                rebuildUi(context)
            }
        )
        mainCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Автообновление базы (раз в 24 ч)",
                subtitle = "Тихая фоновая синхронизация при запуске",
                checked = BalgramConfig.isGidAutoUpdateEnabled(),
                iconRes = R.drawable.msg_retry,
                iconTint = accent,
                showDivider = true
            ) {
                BalgramConfig.setGidAutoUpdateEnabled(it)
            }
        )
        mainCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Проверить ID вручную",
                subtitle = "Мгновенный поиск по локальному кэшу",
                iconRes = R.drawable.msg_search,
                iconTint = 0xFF0EA5E9.toInt(),
                showDivider = false
            ) { showCheckIdDialog() }
        )
        BalgramSettingsUi.addCardWithEdges(container, mainCard)

        // 3. Collapsible Advanced Options card
        val advCard = BalgramSettingsUi.createCollapsibleCard(
            context = context,
            title = "Дополнительно",
            subtitle = "Ручной URL источника, импорт файла и очистка кэша",
            iconRes = R.drawable.msg_settings,
            iconTint = textSecondary,
            expandedInitial = advancedExpanded,
            onToggle = { advancedExpanded = it }
        ) { body ->
            val urlValue = if (BalgramConfig.isGidUsingDefaultUrl()) {
                "По умолчанию"
            } else {
                val url = BalgramConfig.getGidSourceUrl()
                if (url.length > 24) url.take(21) + "…" else url
            }
            body.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = "URL источника",
                    value = urlValue,
                    valueColor = accent,
                    iconRes = R.drawable.msg_link,
                    iconTint = accent,
                    showDivider = true
                ) { showEditUrlDialog() }
            )
            body.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = "Импортировать файл (.txt / .json)",
                    subtitle = if (operationInProgress) "Обработка файла…" else "Загрузить базу вручную с устройства",
                    iconRes = R.drawable.msg_download,
                    iconTint = 0xFF10B981.toInt(),
                    showDivider = true
                ) { if (!operationInProgress) launchFilePicker() }
            )
            body.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = "Очистить кэш базы",
                    titleColor = danger,
                    iconRes = R.drawable.msg_delete,
                    iconTint = danger,
                    showChevron = false,
                    showDivider = true
                ) { if (!operationInProgress) confirmClearCache() }
            )
            val info = BalgramSettingsUi.createBodyText(
                context,
                "Локальный путь:\n${GidScamBaseManager.getCacheDirectoryPath()}\n\n" +
                    "Форматы: .txt (по одному user_id на строку) или .json (массив ID, объектов {id, reason} или словарь).",
                sizeSp = 12f
            ).apply {
                setPadding(
                    AndroidUtilities.dp(15f),
                    AndroidUtilities.dp(10f),
                    AndroidUtilities.dp(15f),
                    AndroidUtilities.dp(12f)
                )
            }
            body.addView(info, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        }
        BalgramSettingsUi.addCardWithEdges(container, advCard, topDp = 12f, bottomDp = 6f)
    }

    private fun showEditUrlDialog() {
        val context = parentActivity ?: return
        val wrap = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(AndroidUtilities.dp(24f), AndroidUtilities.dp(12f), AndroidUtilities.dp(24f), AndroidUtilities.dp(4f))
        }
        val input = EditText(context).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            hint = "https://example.com/gid_scambase.json"
            setText(BalgramConfig.getGidSourceUrl())
            setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText))
            setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText))
        }
        wrap.addView(input, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        AlertDialog.Builder(context)
            .setTitle("URL базы GiD")
            .setView(wrap)
            .setPositiveButton("Сохранить") { _, _ ->
                BalgramConfig.setGidSourceUrl(input.text.toString().trim())
                BalgramConfig.setGidEtag("")
                rebuildUi(context)
            }
            .setNeutralButton("По умолчанию") { _, _ ->
                BalgramConfig.setGidSourceUrl("")
                BalgramConfig.setGidEtag("")
                rebuildUi(context)
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun startDownload() {
        val ctx = parentActivity ?: return
        operationInProgress = true
        rebuildUi(ctx)
        GidScamBaseManager.updateNow(object : GidScamBaseManager.OperationCallback {
            override fun onSuccess(importedCount: Int, notModified: Boolean) {
                operationInProgress = false
                parentActivity?.let { rebuildUi(it) }
                val message = if (notModified) {
                    "База актуальна ($importedCount ID)"
                } else {
                    "База обновлена: $importedCount ID"
                }
                BulletinFactory.of(this@GidSettingsActivity)
                    .createSimpleBulletin(R.raw.info, message)
                    .show()
            }

            override fun onError(message: String) {
                operationInProgress = false
                parentActivity?.let { rebuildUi(it) }
                showErrorDialog("Ошибка обновления", message)
            }
        })
    }

    private fun launchFilePicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("text/plain", "application/json", "application/octet-stream", "*/*"))
        }
        try {
            startActivityForResult(intent, REQUEST_CODE_IMPORT_FILE)
        } catch (e: Exception) {
            showErrorDialog("Ошибка", "Не удалось открыть выбор файла: ${e.message}")
        }
    }

    override fun onActivityResultFragment(requestCode: Int, resultCode: Int, data: Intent?) {
        if (requestCode != REQUEST_CODE_IMPORT_FILE || resultCode != Activity.RESULT_OK) return
        val uri = data?.data ?: return
        val ctx = parentActivity ?: return
        operationInProgress = true
        rebuildUi(ctx)
        GidScamBaseManager.importFromUri(ctx, uri, object : GidScamBaseManager.OperationCallback {
            override fun onSuccess(importedCount: Int, notModified: Boolean) {
                operationInProgress = false
                parentActivity?.let { rebuildUi(it) }
                BulletinFactory.of(this@GidSettingsActivity)
                    .createSimpleBulletin(R.raw.info, "Импортировано записей: $importedCount")
                    .show()
            }

            override fun onError(message: String) {
                operationInProgress = false
                parentActivity?.let { rebuildUi(it) }
                showErrorDialog("Ошибка импорта", message)
            }
        })
    }

    private fun showCheckIdDialog() {
        val context = parentActivity ?: return
        val wrap = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(AndroidUtilities.dp(24f), AndroidUtilities.dp(12f), AndroidUtilities.dp(24f), AndroidUtilities.dp(4f))
        }
        val input = EditText(context).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            hint = "Введите Telegram user_id"
            setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText))
            setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText))
        }
        wrap.addView(input, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        AlertDialog.Builder(context)
            .setTitle("Проверить ID")
            .setView(wrap)
            .setPositiveButton("Проверить") { _, _ ->
                val id = input.text.toString().trim().toLongOrNull()
                if (id == null || id <= 0L) {
                    showErrorDialog("Некорректный ID", "Введите положительное число.")
                    return@setPositiveButton
                }
                if (GidScamBaseManager.isScammer(id)) {
                    GidScamBaseManager.showDetailsDialog(this@GidSettingsActivity, id, null)
                } else {
                    AlertDialog.Builder(context)
                        .setTitle("Результат проверки")
                        .setMessage("ID $id не найден в локальной базе GiD ScamBase.")
                        .setPositiveButton("ОК", null)
                        .show()
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun confirmClearCache() {
        val ctx = parentActivity ?: return
        AlertDialog.Builder(ctx)
            .setTitle("Очистить кэш GiD?")
            .setMessage("Локальный файл базы на устройстве будет удалён.")
            .setPositiveButton("Очистить") { _, _ ->
                GidScamBaseManager.clearCache()
                rebuildUi(ctx)
                BulletinFactory.of(this).createSimpleBulletin(R.raw.info, "Кэш GiD очищен").show()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun showErrorDialog(title: String, message: String) {
        val ctx = parentActivity ?: return
        AlertDialog.Builder(ctx)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("ОК", null)
            .show()
    }
}
