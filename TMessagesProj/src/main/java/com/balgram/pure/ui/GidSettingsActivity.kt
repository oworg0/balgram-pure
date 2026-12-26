package com.balgram.pure.ui

import android.content.Context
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
import com.balgram.pure.i18n.BalgramLocale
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
 * "Защита от скама" settings screen (official built-in GiD database only).
 * Auto-updates silently on app launch with a 30-minute cooldown (or immediately when empty).
 */
class GidSettingsActivity : BaseFragment(), GidScamBaseManager.Listener {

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
        actionBar.setTitle(BalgramLocale.tr("Защита от скама", "Scam protection"))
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
        actionBar?.setTitle(BalgramLocale.tr("Защита от скама", "Scam protection"))
        BalgramSettingsUi.refreshScaffold(rootScroll, actionBar)

        val accent = BalgramSettingsUi.accentColor()
        val danger = BalgramSettingsUi.dangerColor()
        val textPrimary = BalgramSettingsUi.textPrimary()
        val textSecondary = BalgramSettingsUi.textSecondary()
        val enabled = BalgramConfig.isGidEnabled()
        val count = GidScamBaseManager.getCachedCount()
        val statusText = GidScamBaseManager.getStatusText()
        val lastUpdated = GidScamBaseManager.formatLastUpdated()

        // Hero card with clean profile badge preview & live count
        val heroCard = BalgramSettingsUi.createCard(context).apply {
            setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(16f), AndroidUtilities.dp(16f), AndroidUtilities.dp(16f))
        }

        val previewBox = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(AndroidUtilities.dp(12f), AndroidUtilities.dp(11f), AndroidUtilities.dp(12f), AndroidUtilities.dp(11f))
            background = PureDrawableFactory.createRoundedRect(
                PureThemePalette.withAlpha(if (enabled) danger else textPrimary, if (BalgramSettingsUi.isDark()) 0x18 else 0x0A),
                if (BalgramSettingsUi.isOldClassic()) 6f else 12f
            )
            alpha = if (enabled) 1f else 0.55f
        }
        val avatar = FrameLayout(context).apply {
            background = PureDrawableFactory.createCircle(PureThemePalette.withAlpha(if (enabled) danger else textSecondary, 0x30))
            addView(TextView(context).apply {
                text = BalgramLocale.tr("Д", "D")
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f)
                typeface = AndroidUtilities.bold()
                setTextColor(if (enabled) danger else textSecondary)
                gravity = Gravity.CENTER
            }, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT.toFloat()))
        }
        previewBox.addView(avatar, LinearLayout.LayoutParams(AndroidUtilities.dp(40f), AndroidUtilities.dp(40f)).apply {
            rightMargin = AndroidUtilities.dp(12f)
        })
        val previewCol = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        val nameLine = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        nameLine.addView(TextView(context).apply {
            text = BalgramLocale.tr("Демо-аккаунт", "Demo account")
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15.5f)
            typeface = AndroidUtilities.bold()
            setTextColor(textPrimary)
        })
        if (enabled) {
            nameLine.addView(
                BalgramSettingsUi.createTag(context, "SCAM · GiD", GidScamBaseManager.BADGE_COLOR_DEFAULT, 0xFFFFFFFF.toInt()),
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    leftMargin = AndroidUtilities.dp(8f)
                }
            )
        }
        previewCol.addView(nameLine)
        previewCol.addView(TextView(context).apply {
            text = if (enabled) {
                BalgramLocale.tr("Метка отображается в профиле и чате", "Badge shown in profile and chat")
            } else {
                BalgramLocale.tr("Проверка отключена", "Protection disabled")
            }
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
            setTextColor(textSecondary)
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = AndroidUtilities.dp(2f)
        })
        previewBox.addView(previewCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        heroCard.addView(previewBox)

        val statsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val countCol = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        countCol.addView(TextView(context).apply {
            text = count.toString()
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 25f)
            typeface = AndroidUtilities.bold()
            setTextColor(textPrimary)
        })
        countCol.addView(TextView(context).apply {
            text = BalgramLocale.tr("записей в кэше", "cached entries")
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
            setTextColor(textSecondary)
        })
        statsRow.addView(countCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val statusCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.END
        }
        val badgeColor = when {
            operationInProgress -> BalgramSettingsUi.warningColor()
            count > 0 && GidScamBaseManager.isLastStatusError() -> danger
            count > 0 -> BalgramSettingsUi.successColor()
            else -> textSecondary
        }
        statusCol.addView(
            BalgramSettingsUi.createTag(
                context,
                statusText,
                PureThemePalette.withAlpha(badgeColor, if (BalgramSettingsUi.isDark()) 0x2C else 0x18),
                badgeColor
            )
        )
        statusCol.addView(TextView(context).apply {
            text = BalgramLocale.trFmt("Обновлено: %s", "Updated: %s", lastUpdated)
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

        val updateBtn = BalgramSettingsUi.createPrimaryButton(
            context = context,
            label = if (operationInProgress) {
                BalgramLocale.tr("Обновление базы…", "Updating database…")
            } else {
                BalgramLocale.tr("Обновить базу", "Update database")
            },
            bgColor = accent,
            fgColor = BalgramSettingsUi.onAccentColor(accent),
            loading = operationInProgress,
            enabled = !operationInProgress && enabled
        ) { startDownload() }
        if (!enabled) {
            BalgramSettingsUi.setSectionEnabled(updateBtn, false)
        }
        heroCard.addView(updateBtn, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = AndroidUtilities.dp(14f) })

        BalgramSettingsUi.addCardWithEdges(container, heroCard, topDp = 8f, bottomDp = 2f)

        // 2. Проверка
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Проверка", "Protection")))
        val mainCard = BalgramSettingsUi.createCard(context)
        mainCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Проверка по базе GiD", "GiD database check"),
                subtitle = BalgramLocale.tr("Официальная база @GID_ScamBase", "Official @GID_ScamBase list"),
                checked = enabled,
                showDivider = true
            ) {
                BalgramConfig.setGidEnabled(it)
                rebuildUi(context)
            }
        )
        val gidDeps = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        gidDeps.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Автообновление при запуске", "Auto-update on launch"),
                subtitle = BalgramLocale.tr("Тихая проверка раз в 30 мин.", "Silent check every 30 min"),
                checked = BalgramConfig.isGidAutoUpdateEnabled(),
                showDivider = true
            ) { BalgramConfig.setGidAutoUpdateEnabled(it) }
        )
        gidDeps.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Проверить ID вручную", "Check ID manually"),
                showDivider = false
            ) { showCheckIdDialog() }
        )
        BalgramSettingsUi.setSectionEnabled(gidDeps, enabled)
        mainCard.addView(gidDeps)
        BalgramSettingsUi.addCardWithEdges(container, mainCard)

        // 3. Дополнительно (без пользовательских источников)
        val advCard = BalgramSettingsUi.createCollapsibleCard(
            context = context,
            title = BalgramLocale.tr("Дополнительно", "Advanced"),
            expandedInitial = advancedExpanded,
            onToggle = { advancedExpanded = it }
        ) { body ->
            val clearRow = BalgramSettingsUi.createActionRow(
                context = context,
                title = BalgramLocale.tr("Очистить кэш базы", "Clear database cache"),
                titleColor = danger,
                showDivider = true
            ) { if (!operationInProgress && count > 0) confirmClearCache() }
            BalgramSettingsUi.setSectionEnabled(clearRow, count > 0 && !operationInProgress)
            body.addView(clearRow)

            body.addView(
                BalgramSettingsUi.createBodyText(
                    context,
                    BalgramLocale.trFmt("Путь: %s", "Path: %s", GidScamBaseManager.getCacheDirectoryPath()),
                    sizeSp = 12f
                ).apply {
                    setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(10f), AndroidUtilities.dp(16f), AndroidUtilities.dp(12f))
                }
            )
        }
        BalgramSettingsUi.addCardWithEdges(container, advCard, topDp = 12f, bottomDp = 6f)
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
                    BalgramLocale.trFmt("База актуальна (%d ID)", "Database is up to date (%d IDs)", importedCount)
                } else {
                    BalgramLocale.trFmt("Обновлено: %d ID", "Updated: %d IDs", importedCount)
                }
                BulletinFactory.of(this@GidSettingsActivity).createSimpleBulletin(R.raw.info, message).show()
            }

            override fun onError(message: String) {
                operationInProgress = false
                parentActivity?.let { rebuildUi(it) }
                showErrorDialog(BalgramLocale.tr("Ошибка обновления", "Update failed"), message)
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
            hint = "Telegram user_id"
            setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText))
            setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText))
        }
        wrap.addView(input, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        AlertDialog.Builder(context)
            .setTitle(BalgramLocale.tr("Проверить ID", "Check ID"))
            .setView(wrap)
            .setPositiveButton(BalgramLocale.tr("Проверить", "Check")) { _, _ ->
                val id = input.text.toString().trim().toLongOrNull()
                if (id == null || id <= 0L) {
                    showErrorDialog(
                        BalgramLocale.tr("Некорректный ID", "Invalid ID"),
                        BalgramLocale.tr("Введите положительное число.", "Enter a positive number.")
                    )
                    return@setPositiveButton
                }
                if (GidScamBaseManager.isScammer(id)) {
                    GidScamBaseManager.showDetailsDialog(this@GidSettingsActivity, id, null)
                } else {
                    AlertDialog.Builder(context)
                        .setTitle(BalgramLocale.tr("Результат проверки", "Check result"))
                        .setMessage(
                            BalgramLocale.trFmt(
                                "ID %d не найден в локальной базе GiD.",
                                "ID %d was not found in the local GiD database.",
                                id
                            )
                        )
                        .setPositiveButton(BalgramLocale.tr("ОК", "OK"), null)
                        .show()
                }
            }
            .setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
            .show()
    }

    private fun confirmClearCache() {
        val ctx = parentActivity ?: return
        AlertDialog.Builder(ctx)
            .setTitle(BalgramLocale.tr("Очистить кэш GiD?", "Clear GiD cache?"))
            .setMessage(
                BalgramLocale.tr(
                    "Локальный файл базы на устройстве будет удалён.",
                    "The local database file on this device will be deleted."
                )
            )
            .setPositiveButton(BalgramLocale.tr("Очистить", "Clear")) { _, _ ->
                GidScamBaseManager.clearCache()
                rebuildUi(ctx)
                BulletinFactory.of(this).createSimpleBulletin(R.raw.info, BalgramLocale.tr("Кэш GiD очищен", "GiD cache cleared")).show()
            }
            .setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
            .show()
    }

    private fun showErrorDialog(title: String, message: String) {
        val ctx = parentActivity ?: return
        AlertDialog.Builder(ctx)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton(BalgramLocale.tr("ОК", "OK"), null)
            .show()
    }
}
