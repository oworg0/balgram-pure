package com.balgram.pure.ui

import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.balgram.pure.about.BalgramBackupManager
import com.balgram.pure.about.BalgramSupportConfig
import com.balgram.pure.about.BalgramUpdateChecker
import com.balgram.pure.analytics.BalgramAnalyticsManager
import com.balgram.pure.badges.BalgramBadgeManager
import com.balgram.pure.ui.common.BalgramSettingsUi
import com.balgram.pure.ui.theme.PureDrawableFactory
import com.balgram.pure.ui.theme.PureThemeManager
import com.balgram.pure.ui.theme.PureThemePalette
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.MessagesController
import org.telegram.messenger.R
import org.telegram.messenger.browser.Browser
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.BottomSheet
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.LayoutHelper
import java.util.concurrent.Executors

/**
 * Clean, minimalist "О balGram Pure" screen styled with BalgramSettingsUi.
 * Contains hero card, GitHub updater, community links, donation/support options,
 * settings backup/import, full local data export ("Запрос всех данных о себе"), and reset.
 */
class AboutBalgramActivity : BaseFragment(), BalgramUpdateChecker.Listener {

    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null
    private val ioExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "balgram-about-io").apply { isDaemon = true }
    }

    override fun onFragmentCreate(): Boolean {
        BalgramUpdateChecker.addListener(this)
        return super.onFragmentCreate()
    }

    override fun onFragmentDestroy() {
        BalgramUpdateChecker.removeListener(this)
        ioExecutor.shutdownNow()
        super.onFragmentDestroy()
    }

    override fun onResume() {
        super.onResume()
        parentActivity?.let { rebuildUi(it) }
    }

    override fun onUpdateStateChanged() {
        val ctx = parentActivity ?: return
        AndroidUtilities.runOnUIThread {
            if (parentActivity != null) rebuildUi(ctx)
        }
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle("О balGram Pure")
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
        val textPrimary = BalgramSettingsUi.textPrimary()
        val textSecondary = BalgramSettingsUi.textSecondary()
        val (_, versionCode) = BalgramAnalyticsManager.getAppVersionInfo(context)

        // 1. Original Hero Card
        val heroCard = BalgramSettingsUi.createCard(context).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(
                AndroidUtilities.dp(20f),
                AndroidUtilities.dp(22f),
                AndroidUtilities.dp(20f),
                AndroidUtilities.dp(20f)
            )
        }

        val iconFrame = FrameLayout(context).apply {
            clipToOutline = true
            background = PureDrawableFactory.createRoundedRect(0xFF0E7C5B.toInt(), 20f)
            addView(
                ImageView(context).apply {
                    setImageResource(R.drawable.ic_launcher_balgram_pure)
                    scaleType = ImageView.ScaleType.CENTER_CROP
                },
                LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT.toFloat())
            )
        }
        heroCard.addView(
            iconFrame,
            LinearLayout.LayoutParams(AndroidUtilities.dp(76f), AndroidUtilities.dp(76f)).apply {
                gravity = Gravity.CENTER_HORIZONTAL
            }
        )

        heroCard.addView(
            TextView(context).apply {
                text = BalgramSupportConfig.APP_DISPLAY_NAME
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 22f)
                typeface = AndroidUtilities.bold()
                setTextColor(textPrimary)
                gravity = Gravity.CENTER
            },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = AndroidUtilities.dp(14f)
            }
        )

        heroCard.addView(
            TextView(context).apply {
                text = BalgramSupportConfig.APP_TAGLINE
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f)
                setTextColor(textSecondary)
                gravity = Gravity.CENTER
                setLineSpacing(AndroidUtilities.dpf2(2f), 1.0f)
            },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = AndroidUtilities.dp(4f)
            }
        )

        val chipBg = PureThemePalette.withAlpha(accent, if (BalgramSettingsUi.isDark()) 0x26 else 0x14)
        val mutedChipBg = PureThemePalette.withAlpha(textPrimary, if (BalgramSettingsUi.isDark()) 0x18 else 0x0A)
        val chipsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            addView(
                BalgramSettingsUi.createTag(
                    context,
                    "v${BalgramSupportConfig.BALGRAM_VERSION_NAME} ($versionCode)",
                    chipBg,
                    accent
                )
            )
            addView(
                BalgramSettingsUi.createTag(
                    context,
                    BalgramSupportConfig.BASE_CLIENT_LABEL,
                    mutedChipBg,
                    textSecondary
                ),
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    leftMargin = AndroidUtilities.dp(8f)
                }
            )
        }
        heroCard.addView(
            chipsRow,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = AndroidUtilities.dp(14f)
            }
        )

        BalgramSettingsUi.addCardWithEdges(container, heroCard, topDp = 8f, bottomDp = 2f)

        // Available update banner inside About screen
        val available = BalgramUpdateChecker.getAvailableUpdate(includeDismissed = true)
        if (available != null) {
            val updCard = BalgramSettingsUi.createCard(context).apply {
                setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(14f), AndroidUtilities.dp(16f), AndroidUtilities.dp(14f))
            }
            updCard.addView(TextView(context).apply {
                text = "Доступна новая версия ${available.tag}"
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15.5f)
                typeface = AndroidUtilities.bold()
                setTextColor(accent)
            })
            if (available.releaseNotes.isNotBlank()) {
                updCard.addView(TextView(context).apply {
                    text = available.releaseNotes.trim()
                    setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
                    setTextColor(textSecondary)
                    maxLines = 4
                    ellipsize = TextUtils.TruncateAt.END
                }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = AndroidUtilities.dp(4f)
                })
            }
            updCard.addView(
                BalgramSettingsUi.createPrimaryButton(
                    context = context,
                    label = "Скачать ${available.tag}",
                    bgColor = accent,
                    fgColor = BalgramSettingsUi.onAccentColor(accent)
                ) {
                    openExternalUrl(context, available.apkDownloadUrl)
                },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = AndroidUtilities.dp(12f)
                }
            )
            BalgramSettingsUi.addCardWithEdges(container, updCard, topDp = 10f, bottomDp = 2f)
        }

        // 2. Обновления с GitHub
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Обновления"))
        val updateCard = BalgramSettingsUi.createCard(context)
        updateCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Автопроверка обновлений",
                subtitle = "Фоновая проверка GitHub Releases раз в 12 часов",
                checked = BalgramUpdateChecker.isAutoCheckEnabled(),
                showDivider = true
            ) { on ->
                BalgramUpdateChecker.setAutoCheckEnabled(on)
                if (on) {
                    BalgramUpdateChecker.checkOnLaunchIfNeeded(context)
                }
            }
        )
        val checking = BalgramUpdateChecker.isChecking()
        updateCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = if (checking) "Проверка обновлений…" else "Проверить сейчас",
                subtitle = "${BalgramUpdateChecker.getLastStatus()} · ${BalgramUpdateChecker.getLastCheckFormatted()}",
                showDivider = true
            ) {
                if (BalgramUpdateChecker.isChecking()) return@createNavRow
                BalgramUpdateChecker.checkNow(force = true) { info, status ->
                    val ctx = parentActivity ?: return@checkNow
                    Toast.makeText(ctx, status, Toast.LENGTH_SHORT).show()
                    if (info != null && info.isNewer) {
                        showDialog(
                            AlertDialog.Builder(ctx)
                                .setTitle("Доступно обновление ${info.tag}")
                                .setMessage(info.releaseNotes.ifBlank { "Вышла новая сборка balGram Pure на GitHub." })
                                .setPositiveButton("Скачать") { _, _ -> openExternalUrl(ctx, info.apkDownloadUrl) }
                                .setNegativeButton("Позже", null)
                                .create()
                        )
                    }
                    rebuildUi(ctx)
                }
            }
        )
        updateCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Релизы на GitHub",
                subtitle = "История версий и APK-файлы",
                showDivider = false
            ) {
                openExternalUrl(context, BalgramSupportConfig.GITHUB_RELEASES_URL)
            }
        )
        BalgramSettingsUi.addCardWithEdges(container, updateCard)

        // 3. Сообщество
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Сообщество"))
        val communityCard = BalgramSettingsUi.createCard(context)
        communityCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Официальный канал",
                value = "@${BalgramSupportConfig.OFFICIAL_CHANNEL_USERNAME}",
                valueColor = accent,
                showDivider = true
            ) { openTelegramUsername(BalgramSupportConfig.OFFICIAL_CHANNEL_USERNAME) }
        )
        communityCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Исходный код на GitHub",
                subtitle = "github.com/oworg0/balgram-pure",
                showDivider = true
            ) { openExternalUrl(context, BalgramSupportConfig.GITHUB_REPO_URL) }
        )
        communityCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Обновить значки",
                subtitle = BalgramBadgeManager.getLastStatus(),
                value = "${BalgramBadgeManager.getTotalBadgeCount()} зап.",
                valueColor = accent,
                showDivider = false
            ) {
                Toast.makeText(context, "Обновление реестра значков…", Toast.LENGTH_SHORT).show()
                BalgramBadgeManager.refreshRemoteRegistryAsync { total ->
                    val ctx = parentActivity ?: return@refreshRemoteRegistryAsync
                    Toast.makeText(ctx, "Реестр обновлён: $total зап.", Toast.LENGTH_SHORT).show()
                    rebuildUi(ctx)
                }
            }
        )
        BalgramSettingsUi.addCardWithEdges(container, communityCard)

        // 4. Поддержка проекта
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Поддержка проекта"))
        val supportCard = BalgramSettingsUi.createCard(context)
        supportCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Криптовалюта",
                subtitle = "GRAM (TON), BTC, TRON, SOL",
                showDivider = true
            ) { showCryptoSheet(context) }
        )
        supportCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "СБП (Ozon Чаевые)",
                subtitle = "Открыть перевод во внешнем браузере или приложении",
                showDivider = true
            ) { openExternalUrl(context, BalgramSupportConfig.OZON_SBP_TIPS_URL) }
        )
        supportCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Получить значок",
                value = "@${BalgramSupportConfig.BADGE_BOT_USERNAME}",
                valueColor = accent,
                subtitle = "Золото, Алмаз или Изумруд от \$5",
                showDivider = false
            ) { openTelegramUsername(BalgramSupportConfig.BADGE_BOT_USERNAME) }
        )
        BalgramSettingsUi.addCardWithEdges(container, supportCard)
        container.addView(BalgramSettingsUi.createHintText(context, BalgramSupportConfig.BADGE_BOT_HINT))

        // 5. Данные и управление
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Данные и управление"))
        val dataCard = BalgramSettingsUi.createCard(context)
        dataCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Импорт и экспорт настроек",
                subtitle = "Сохранить или восстановить конфигурацию в JSON",
                showDivider = true
            ) { showBackupDialog(context) }
        )
        dataCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Запрос всех данных о себе",
                subtitle = "Экспорт настроек, закрепов, фильтров, истории и крашлогов (.zip)",
                showDivider = true
            ) { exportAllMyData(context) }
        )
        dataCard.addView(
            BalgramSettingsUi.createActionRow(
                context = context,
                title = "Сбросить настройки balGram Pure",
                titleColor = BalgramSettingsUi.dangerColor(),
                showDivider = false
            ) { confirmResetSettings(context) }
        )
        BalgramSettingsUi.addCardWithEdges(container, dataCard)

        container.addView(
            BalgramSettingsUi.createHintText(
                context,
                "balGram Pure построен на чистой открытой базе Telegram FOSS. Все локальные данные хранятся только на вашем устройстве.",
                topDp = 12f,
                bottomDp = 8f
            )
        )
    }

    private fun openExternalUrl(context: Context, url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Throwable) {
            Browser.openUrl(context, url)
        }
    }

    private fun openTelegramUsername(username: String) {
        try {
            MessagesController.getInstance(currentAccount).openByUserName(username, this, 1)
        } catch (_: Throwable) {
            parentActivity?.let { Browser.openUrl(it, "https://t.me/$username") }
        }
    }

    private fun showCryptoSheet(context: Context) {
        val cardBg = BalgramSettingsUi.cardBackgroundColor()
        val textPrimary = BalgramSettingsUi.textPrimary()
        val textSecondary = BalgramSettingsUi.textSecondary()
        val accent = BalgramSettingsUi.accentColor()

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(cardBg)
            setPadding(
                AndroidUtilities.dp(18f),
                AndroidUtilities.dp(18f),
                AndroidUtilities.dp(18f),
                AndroidUtilities.dp(18f)
            )
        }

        root.addView(TextView(context).apply {
            text = "Поддержка криптовалютой"
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18.5f)
            typeface = AndroidUtilities.bold()
            setTextColor(textPrimary)
        })
        root.addView(TextView(context).apply {
            text = "Нажмите «Копировать» напротив нужной сети."
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
            setTextColor(textSecondary)
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = AndroidUtilities.dp(4f)
            bottomMargin = AndroidUtilities.dp(12f)
        })

        for (wallet in BalgramSupportConfig.CRYPTO_WALLETS) {
            val box = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = PureDrawableFactory.createRoundedRect(
                    PureThemePalette.withAlpha(textPrimary, if (BalgramSettingsUi.isDark()) 0x10 else 0x06),
                    14f
                )
                setPadding(
                    AndroidUtilities.dp(14f),
                    AndroidUtilities.dp(12f),
                    AndroidUtilities.dp(10f),
                    AndroidUtilities.dp(12f)
                )
            }
            val infoCol = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
            infoCol.addView(TextView(context).apply {
                text = wallet.networkLabel
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f)
                typeface = AndroidUtilities.bold()
                setTextColor(textPrimary)
            })
            infoCol.addView(TextView(context).apply {
                text = wallet.address
                typeface = Typeface.MONOSPACE
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f)
                setTextColor(textSecondary)
                setTextIsSelectable(true)
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = AndroidUtilities.dp(3f)
            })
            box.addView(infoCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                rightMargin = AndroidUtilities.dp(10f)
            })
            box.addView(
                BalgramSettingsUi.createSecondaryButton(context, "Копировать", accent) {
                    AndroidUtilities.addToClipboard(wallet.address)
                    Toast.makeText(context, "Адрес ${wallet.symbol} скопирован", Toast.LENGTH_SHORT).show()
                },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            )
            root.addView(box, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = AndroidUtilities.dp(8f)
            })
        }

        val closeBtn = BalgramSettingsUi.createPrimaryButton(
            context = context,
            label = "Закрыть",
            bgColor = accent,
            fgColor = BalgramSettingsUi.onAccentColor(accent)
        ) {}
        root.addView(closeBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = AndroidUtilities.dp(8f)
        })

        val sheet = BottomSheet.Builder(context).setCustomView(root).create()
        closeBtn.setOnClickListener { sheet.dismiss() }
        showDialog(sheet)
    }

    private fun showBackupDialog(context: Context) {
        val items = arrayOf("Экспортировать настройки (.json)", "Копировать JSON в буфер", "Импортировать JSON из текста")
        showDialog(
            AlertDialog.Builder(context)
                .setTitle("Импорт и экспорт настроек")
                .setItems(items) { _, which ->
                    when (which) {
                        0 -> {
                            ioExecutor.execute {
                                val file = BalgramBackupManager.exportSettingsJsonFile(context)
                                AndroidUtilities.runOnUIThread {
                                    val ctx = parentActivity ?: return@runOnUIThread
                                    if (file != null) {
                                        BalgramBackupManager.shareFile(ctx, file, "application/json", "Экспорт настроек balGram Pure")
                                    } else {
                                        Toast.makeText(ctx, "Не удалось создать файл настроек", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        }
                        1 -> {
                            val json = BalgramBackupManager.buildConfigJson(context).toString(2)
                            AndroidUtilities.addToClipboard(json)
                            Toast.makeText(context, "JSON настроек скопирован", Toast.LENGTH_SHORT).show()
                        }
                        2 -> showImportJsonDialog(context)
                    }
                }
                .setNegativeButton("Закрыть", null)
                .create()
        )
    }

    private fun showImportJsonDialog(context: Context) {
        val input = EditText(context).apply {
            hint = "Вставьте JSON настроек balGram Pure"
            minLines = 5
            maxLines = 10
            textSize = 12f
            typeface = Typeface.MONOSPACE
            setTextColor(Theme.getColor(Theme.key_dialogTextBlack))
            setHintTextColor(Theme.getColor(Theme.key_dialogTextHint))
            setPadding(AndroidUtilities.dp(20f), AndroidUtilities.dp(12f), AndroidUtilities.dp(20f), AndroidUtilities.dp(12f))
        }
        showDialog(
            AlertDialog.Builder(context)
                .setTitle("Импорт настроек (JSON)")
                .setView(input)
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Импортировать") { _, _ ->
                    val raw = input.text?.toString().orEmpty()
                    val count = BalgramBackupManager.importSettingsJson(context, raw)
                    if (count >= 0) {
                        Toast.makeText(context, "Импортировано параметров: $count", Toast.LENGTH_SHORT).show()
                        PureThemeManager.applyChanges(context, rebuildAll = false)
                        rebuildUi(context)
                    } else {
                        Toast.makeText(context, "Некорректный JSON настроек", Toast.LENGTH_SHORT).show()
                    }
                }
                .create()
        )
    }

    private fun exportAllMyData(context: Context) {
        val progress = AlertDialog(context, AlertDialog.ALERT_TYPE_SPINNER)
        progress.setCanCancel(false)
        progress.show()
        ioExecutor.execute {
            val zip = BalgramBackupManager.exportAllUserDataZip(context)
            AndroidUtilities.runOnUIThread {
                try {
                    progress.dismiss()
                } catch (_: Throwable) {
                }
                val ctx = parentActivity ?: return@runOnUIThread
                if (zip != null) {
                    BalgramBackupManager.shareFile(ctx, zip, "application/zip", "Экспорт всех данных balGram Pure")
                } else {
                    Toast.makeText(ctx, "Не удалось сформировать архив данных", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun confirmResetSettings(context: Context) {
        showDialog(
            AlertDialog.Builder(context)
                .setTitle("Сбросить настройки?")
                .setMessage("Все параметры balGram Pure (стиль, тема, прокси, фильтры, AI и приватность) вернутся к значениям по умолчанию. Переписки и аккаунт Telegram не затронутся.")
                .setNegativeButton("Отмена", null)
                .setPositiveButton("Сбросить") { _, _ ->
                    BalgramBackupManager.resetAllSettings(context)
                    PureThemeManager.applyChanges(context, rebuildAll = false)
                    Toast.makeText(context, "Настройки balGram Pure сброшены", Toast.LENGTH_SHORT).show()
                    rebuildUi(context)
                }
                .create()
        )
    }
}
