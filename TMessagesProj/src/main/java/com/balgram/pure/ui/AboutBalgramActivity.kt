package com.balgram.pure.ui

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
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
import com.balgram.pure.badges.BalgramBadgeManager
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.relay.BetaAccessHelper
import com.balgram.pure.relay.CloudBackupManager
import com.balgram.pure.relay.DonorAuthManager
import com.balgram.pure.seasonal.SeasonalOverlayView
import com.balgram.pure.tier.BalgramFeatureRegistry
import com.balgram.pure.ui.about.BalgramSupportEmblemView
import com.balgram.pure.ui.about.HallOfFameDrumSheet
import com.balgram.pure.ui.common.BalgramSettingsUi
import com.balgram.pure.ui.community.BalgramCommunityHelper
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
 * Clean, zero-clutter "О balGram Pure" screen:
 * 1. Top accent hero support banner with original "bG" crystal emblem
 * 2. Payment buttons (СБП QR / Криптовалюта) + Hall of Fame row (drum sheet)
 * 3. Updates (Auto-check, Check now, Private betas for supporter+)
 * 4. Community (stacked-avatar "balGram" card, Source code, Voting for supporter+)
 * 5. Data & management (Import/Export, Cloud backup for supporter+, Admin panel for developer, Reset)
 */
class AboutBalgramActivity : BaseFragment(),
    BalgramUpdateChecker.Listener,
    BalgramBadgeManager.Listener,
    DonorAuthManager.Listener {

    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null
    private var seasonalOverlayView: SeasonalOverlayView? = null
    private var cloudMetaText: String = ""
    private val ioExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "balgram-about-io").apply { isDaemon = true }
    }

    override fun onFragmentCreate(): Boolean {
        BalgramUpdateChecker.addListener(this)
        BalgramBadgeManager.addListener(this)
        DonorAuthManager.addListener(this)
        return super.onFragmentCreate()
    }

    override fun onFragmentDestroy() {
        BalgramUpdateChecker.removeListener(this)
        BalgramBadgeManager.removeListener(this)
        DonorAuthManager.removeListener(this)
        seasonalOverlayView?.destroy()
        seasonalOverlayView = null
        ioExecutor.shutdownNow()
        super.onFragmentDestroy()
    }

    override fun onPause() {
        seasonalOverlayView?.onHostPause()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        seasonalOverlayView?.onHostResume()
        parentActivity?.let {
            refreshCloudMeta(it)
            rebuildUi(it)
        }
    }

    override fun onRegistryUpdated() {
        val ctx = parentActivity ?: return
        refreshCloudMeta(ctx)
        rebuildUi(ctx)
    }

    override fun onDonorAuthChanged() {
        val ctx = parentActivity ?: return
        refreshCloudMeta(ctx)
        rebuildUi(ctx)
    }

    override fun onUpdateStateChanged() {
        val ctx = parentActivity ?: return
        AndroidUtilities.runOnUIThread {
            if (parentActivity != null) rebuildUi(ctx)
        }
    }

    private fun refreshCloudMeta(context: Context) {
        if (!DonorAuthManager.isLinked(context) || !CloudBackupManager.isEligible()) return
        CloudBackupManager.fetchMeta(context) { meta ->
            cloudMetaText = if (meta.exists) meta.updatedAtText else ""
            parentActivity?.let { rebuildUi(it) }
        }
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle(BalgramLocale.tr("О balGram Pure", "About balGram Pure"))
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                if (id == -1) finishFragment()
            }
        })

        val (scroll, content) = BalgramSettingsUi.createScrollRoot(context, actionBar, bottomExtraDp = 24)
        rootScroll = scroll
        contentLayout = content

        val rootFrame = FrameLayout(context).apply {
            addView(scroll, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT.toFloat()))
        }
        if (BalgramFeatureRegistry.seasonalParticles().isAvailable) {
            val overlay = SeasonalOverlayView(context).apply {
                // fragmentView already starts strictly below ActionBar; do not apply statusBar inset twice.
                setTopInsetPx(0)
            }
            seasonalOverlayView = overlay
            rootFrame.addView(overlay, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 240, Gravity.TOP))
        }
        fragmentView = rootFrame

        rebuildUi(context)
        return rootFrame
    }

    private fun rebuildUi(context: Context) {
        val container = contentLayout ?: return
        container.removeAllViews()
        actionBar.setTitle(BalgramLocale.tr("О balGram Pure", "About balGram Pure"))
        BalgramSettingsUi.refreshScaffold(rootScroll, actionBar)

        val accent = BalgramSettingsUi.accentColor()
        val onAccent = BalgramSettingsUi.onAccentColor(accent)
        val textPrimary = BalgramSettingsUi.textPrimary()
        val textSecondary = BalgramSettingsUi.textSecondary()
        val isDark = BalgramSettingsUi.isDark()
        val m = BalgramSettingsUi.sideMarginPx()
        val isSupporter = BalgramBadgeManager.isCurrentUserSupporterOrHigher()
        val isDeveloper = BalgramBadgeManager.isCurrentUserDeveloper()

        // 1. Hero Support Banner (accent gradient + original bG crystal emblem)
        val gradStart = PureThemePalette.mix(accent, Color.BLACK, if (isDark) 0.42f else 0.14f)
        val gradEnd = PureThemePalette.mix(accent, if (isDark) Color.BLACK else accent, if (isDark) 0.18f else 0.0f)
        val bannerFg = PureThemePalette.contrastOnColor(PureThemePalette.mix(gradStart, gradEnd, 0.5f))
        val bannerSubFg = PureThemePalette.withAlpha(bannerFg, 0xCC)

        val heroBanner = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(gradStart, gradEnd)
            ).apply {
                cornerRadius = AndroidUtilities.dpf2(if (BalgramSettingsUi.isOldClassic()) 0f else 18f)
            }
            setPadding(
                AndroidUtilities.dp(16f),
                AndroidUtilities.dp(14f),
                AndroidUtilities.dp(10f),
                AndroidUtilities.dp(14f)
            )
            isClickable = true
            isFocusable = true
            setOnClickListener { showSupportSheet(context) }
        }

        val heroLeft = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        heroLeft.addView(TextView(context).apply {
            text = BalgramLocale.tr("Поддержите balGram Pure", "Support balGram Pure")
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17f)
            typeface = AndroidUtilities.bold()
            setTextColor(bannerFg)
        })
        heroLeft.addView(TextView(context).apply {
            text = BalgramLocale.tr(
                "Значок, частицы, скины и ранний доступ",
                "Badge, particles, skins & early access"
            )
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
            setTextColor(bannerSubFg)
            maxLines = 2
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = AndroidUtilities.dp(3f)
        })

        val supportPill = TextView(context).apply {
            text = BalgramLocale.tr("Поддержать", "Support")
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
            typeface = AndroidUtilities.bold()
            setTextColor(PureThemePalette.contrastOnColor(bannerFg))
            background = PureDrawableFactory.createRoundedRipple(
                bannerFg,
                PureThemePalette.withAlpha(PureThemePalette.contrastOnColor(bannerFg), 0x22),
                18f
            )
            setPadding(AndroidUtilities.dp(14f), AndroidUtilities.dp(7f), AndroidUtilities.dp(14f), AndroidUtilities.dp(7f))
            setOnClickListener { showSupportSheet(context) }
        }
        heroLeft.addView(supportPill, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = AndroidUtilities.dp(10f)
        })
        heroBanner.addView(heroLeft, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val emblem = BalgramSupportEmblemView(context, bannerFg)
        heroBanner.addView(emblem, LinearLayout.LayoutParams(AndroidUtilities.dp(86f), AndroidUtilities.dp(86f)))

        container.addView(heroBanner, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            leftMargin = m
            rightMargin = m
            topMargin = AndroidUtilities.dp(4f)
            bottomMargin = AndroidUtilities.dp(8f)
        })

        // 2. Payment row (СБП QR + Криптовалюта) + Hall of Fame row immediately below
        val payRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        val makePayBtn: (String, Int, () -> Unit) -> LinearLayout = { label, iconRes, onClick ->
            LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                background = PureDrawableFactory.createRoundedRipple(
                    BalgramSettingsUi.cardBackgroundColor(),
                    BalgramSettingsUi.selectorColor(),
                    BalgramSettingsUi.cardRadiusDp()
                )
                setPadding(AndroidUtilities.dp(12f), AndroidUtilities.dp(11f), AndroidUtilities.dp(12f), AndroidUtilities.dp(11f))
                isClickable = true
                isFocusable = true
                setOnClickListener { onClick() }

                val badge = BalgramSettingsUi.createIconBadge(context, iconRes, accent, sizeDp = 26f, radiusDp = 7.5f)
                (badge.layoutParams as LinearLayout.LayoutParams).rightMargin = AndroidUtilities.dp(8f)
                addView(badge)

                addView(TextView(context).apply {
                    text = label
                    setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f)
                    typeface = AndroidUtilities.bold()
                    setTextColor(textPrimary)
                    maxLines = 1
                })
            }
        }
        payRow.addView(
            makePayBtn(BalgramLocale.tr("СБП QR", "SBP QR"), R.drawable.settings_wallet) {
                openExternalUrl(context, BalgramSupportConfig.OZON_SBP_TIPS_URL)
            },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                rightMargin = AndroidUtilities.dp(4f)
            }
        )
        payRow.addView(
            makePayBtn(BalgramLocale.tr("Криптовалюта", "Crypto"), R.drawable.msg_emoji_gem) {
                showCryptoSheet(context)
            },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                leftMargin = AndroidUtilities.dp(4f)
            }
        )
        container.addView(payRow, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            leftMargin = m
            rightMargin = m
            bottomMargin = AndroidUtilities.dp(8f)
        })

        // Hall of Fame compact row right under payments
        val hofCount = BalgramBadgeManager.getHallOfFameEntries().size
        val hofCard = BalgramSettingsUi.createCard(context)
        hofCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Список славы", "Hall of Fame"),
                value = HallOfFameDrumSheet.formatPeopleCount(hofCount),
                valueColor = accent,
                iconRes = R.drawable.ic_rating_star_filled,
                iconTint = accent,
                showChevron = true,
                showDivider = false
            ) {
                HallOfFameDrumSheet.show(this) { showSupportSheet(context) }
            }
        )
        BalgramSettingsUi.addCardWithEdges(container, hofCard, bottomDp = 2f)

        // Optional available update banner
        val available = BalgramUpdateChecker.getAvailableUpdate(includeDismissed = true)
        if (available != null) {
            val updBanner = BalgramSettingsUi.createSurfaceCard(context, 14f, 10f)
            updBanner.addView(
                BalgramSettingsUi.createPrimaryButton(
                    context = context,
                    label = BalgramLocale.trFmt("Скачать %s", "Download %s", available.tag),
                    bgColor = accent,
                    fgColor = onAccent
                ) { openExternalUrl(context, available.apkDownloadUrl) },
                LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT)
            )
            BalgramSettingsUi.addCardWithEdges(container, updBanner, topDp = 8f, bottomDp = 2f)
        }

        // 3. Обновления
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Обновления", "Updates"), topDp = 10f))
        val updateCard = BalgramSettingsUi.createCard(context)
        updateCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Автопроверка обновлений", "Auto-check updates"),
                checked = BalgramUpdateChecker.isAutoCheckEnabled(),
                iconRes = R.drawable.msg_retry,
                showDivider = true
            ) { on ->
                BalgramUpdateChecker.setAutoCheckEnabled(on)
                if (on) BalgramUpdateChecker.checkOnLaunchIfNeeded(context)
            }
        )
        val checking = BalgramUpdateChecker.isChecking()
        updateCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = if (checking) BalgramLocale.tr("Проверка…", "Checking…") else BalgramLocale.tr("Проверить сейчас", "Check now"),
                value = "v${BalgramSupportConfig.BALGRAM_VERSION_NAME}",
                valueColor = accent,
                iconRes = R.drawable.msg_download,
                iconTint = accent,
                showChevron = false,
                showDivider = isSupporter
            ) {
                if (BalgramUpdateChecker.isChecking()) return@createNavRow
                BalgramUpdateChecker.checkNow(force = true) { info, status ->
                    val ctx = parentActivity ?: return@checkNow
                    Toast.makeText(ctx, status, Toast.LENGTH_SHORT).show()
                    if (info != null && info.isNewer) {
                        showDialog(
                            AlertDialog.Builder(ctx)
                                .setTitle(BalgramLocale.trFmt("Обновление %s", "Update %s", info.tag))
                                .setMessage(info.releaseNotes.ifBlank { "" })
                                .setPositiveButton(BalgramLocale.tr("Скачать", "Download")) { _, _ ->
                                    openExternalUrl(ctx, info.apkDownloadUrl)
                                }
                                .setNegativeButton(BalgramLocale.tr("Позже", "Later"), null)
                                .create()
                        )
                    }
                    rebuildUi(ctx)
                }
            }
        )
        if (isSupporter) {
            updateCard.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = BalgramLocale.tr("Приватные беты", "Private betas"),
                    iconRes = R.drawable.msg_speed,
                    iconTint = accent,
                    showChevron = true,
                    showDivider = false
                ) { BetaAccessHelper.requestPrivateBetaAccess(this) }
            )
        }
        BalgramSettingsUi.addCardWithEdges(container, updateCard)

        // 4. Сообщество (stacked-avatar "balGram" card + GitHub + Voting for supporter+)
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Сообщество", "Community"), topDp = 10f))
        val communityCard = BalgramSettingsUi.createCard(context)

        val communityRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = BalgramSettingsUi.createRowRipple()
            isClickable = true
            isFocusable = true
            setPadding(AndroidUtilities.dp(14f), AndroidUtilities.dp(9f), AndroidUtilities.dp(10f), AndroidUtilities.dp(9f))
            setOnClickListener { BalgramCommunityHelper.openCommunity(this@AboutBalgramActivity, currentAccount) }
        }
        BalgramSettingsUi.markSegmentRow(communityRow)
        // Stacked rounded balGram icons/avatars
        val stack = FrameLayout(context).apply {
            val backIcon = FrameLayout(context).apply {
                clipToOutline = true
                background = PureDrawableFactory.createRoundedRect(PureThemePalette.withAlpha(accent, 0x3A), 10f)
                addView(
                    ImageView(context).apply {
                        setImageResource(R.drawable.balgram_logo_mark)
                        scaleType = ImageView.ScaleType.CENTER_INSIDE
                        setColorFilter(accent)
                    },
                    FrameLayout.LayoutParams(AndroidUtilities.dp(16f), AndroidUtilities.dp(16f), Gravity.CENTER)
                )
            }
            addView(backIcon, FrameLayout.LayoutParams(AndroidUtilities.dp(28f), AndroidUtilities.dp(28f), Gravity.END or Gravity.BOTTOM))

            val frontIcon = FrameLayout(context).apply {
                clipToOutline = true
                background = PureDrawableFactory.createRoundedRect(accent, 10f)
                addView(
                    ImageView(context).apply {
                        setImageResource(R.drawable.ic_launcher_balgram_pure)
                        scaleType = ImageView.ScaleType.CENTER_CROP
                    },
                    LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT.toFloat())
                )
            }
            addView(frontIcon, FrameLayout.LayoutParams(AndroidUtilities.dp(30f), AndroidUtilities.dp(30f), Gravity.START or Gravity.TOP))
        }
        communityRow.addView(stack, LinearLayout.LayoutParams(AndroidUtilities.dp(40f), AndroidUtilities.dp(38f)).apply {
            rightMargin = AndroidUtilities.dp(10f)
        })
        val cText = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        cText.addView(TextView(context).apply {
            text = "balGram"
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, BalgramSettingsUi.ROW_TITLE_SP)
            typeface = AndroidUtilities.bold()
            setTextColor(textPrimary)
        })
        cText.addView(TextView(context).apply {
            text = BalgramLocale.tr("Канал, релизы, форум и боты", "Channel, releases, forum & bots")
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, BalgramSettingsUi.ROW_SUBTITLE_SP)
            setTextColor(textSecondary)
            maxLines = 1
        })
        communityRow.addView(cText, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        communityRow.addView(ImageView(context).apply {
            setImageResource(R.drawable.msg_arrowright)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setColorFilter(BalgramSettingsUi.textHint())
            alpha = 0.65f
        }, LinearLayout.LayoutParams(AndroidUtilities.dp(16f), AndroidUtilities.dp(16f)))
        communityCard.addView(communityRow)
        communityCard.addView(BalgramSettingsUi.createDivider(context, 64f))

        communityCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Исходный код", "Source code"),
                value = "GitHub",
                valueColor = accent,
                iconRes = R.drawable.msg_link,
                iconTint = accent,
                showChevron = true,
                showDivider = isSupporter
            ) { openExternalUrl(context, BalgramSupportConfig.GITHUB_REPO_URL) }
        )

        if (isSupporter) {
            communityCard.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = BalgramLocale.tr("Голосование", "Voting"),
                    iconRes = R.drawable.msg_stats,
                    iconTint = accent,
                    showChevron = true,
                    showDivider = false
                ) { presentFragment(FeatureVotingActivity()) }
            )
        }
        BalgramSettingsUi.addCardWithEdges(container, communityCard)

        // 5. Данные и управление
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Данные и управление", "Data & management"), topDp = 10f))
        val dataCard = BalgramSettingsUi.createCard(context)
        dataCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Импорт и экспорт", "Import & export"),
                iconRes = R.drawable.msg_filled_data_files,
                iconTint = accent,
                showDivider = true
            ) { showBackupDialog(context) }
        )
        if (CloudBackupManager.isEligible()) {
            dataCard.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = BalgramLocale.tr("Облачный бэкап", "Cloud backup"),
                    value = cloudMetaText.ifBlank { null },
                    valueColor = textSecondary,
                    iconRes = R.drawable.settings_data,
                    iconTint = accent,
                    showDivider = true
                ) { showCloudBackupSheet(context) }
            )
        }
        if (isDeveloper) {
            dataCard.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = BalgramLocale.tr("Панель управления", "Admin panel"),
                    iconRes = R.drawable.outline_shield_check,
                    iconTint = accent,
                    showDivider = true
                ) { DevAdminUiHelper.openAdminPanel(this) }
            )
        }
        dataCard.addView(
            BalgramSettingsUi.createActionRow(
                context = context,
                title = BalgramLocale.tr("Сбросить настройки", "Reset settings"),
                titleColor = BalgramSettingsUi.dangerColor(),
                iconRes = R.drawable.msg_delete,
                showDivider = false
            ) { confirmResetSettings(context) }
        )
        BalgramSettingsUi.addCardWithEdges(container, dataCard)
    }

    private fun showSupportSheet(context: Context) {
        val accent = BalgramSettingsUi.accentColor()
        val onAccent = BalgramSettingsUi.onAccentColor(accent)
        val textPrimary = BalgramSettingsUi.textPrimary()
        val textSecondary = BalgramSettingsUi.textSecondary()

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(BalgramSettingsUi.screenBackgroundColor())
            setPadding(
                AndroidUtilities.dp(16f),
                AndroidUtilities.dp(16f),
                AndroidUtilities.dp(16f),
                AndroidUtilities.dp(18f)
            )
        }
        root.addView(TextView(context).apply {
            text = BalgramLocale.tr("Поддержка balGram Pure", "Support balGram Pure")
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18f)
            typeface = AndroidUtilities.bold()
            setTextColor(textPrimary)
        })

        val perksCard = BalgramSettingsUi.createCard(context)
        val perks = listOf(
            R.drawable.ic_rating_star_filled to BalgramLocale.tr("Уникальный значок возле ника", "Unique badge next to your name"),
            R.drawable.msg_customize to BalgramLocale.tr("Стили частиц и анимаций значка", "Badge particle & animation styles"),
            R.drawable.settings_wallet to BalgramLocale.tr("Эксклюзивные скины карт кошелька", "Exclusive wallet card skins"),
            R.drawable.msg_stats to BalgramLocale.tr("Голосование за новые функции", "Voting on upcoming features"),
            R.drawable.settings_data to BalgramLocale.tr("Облачный бэкап настроек", "Cloud settings backup"),
            R.drawable.msg_speed to BalgramLocale.tr("Ранний доступ к приватным бетам", "Early access to private betas")
        )
        perks.forEachIndexed { idx, (iconRes, label) ->
            perksCard.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = label,
                    iconRes = iconRes,
                    iconTint = accent,
                    showChevron = false,
                    showDivider = idx < perks.lastIndex
                )
            )
        }
        root.addView(perksCard, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = AndroidUtilities.dp(10f)
        })

        root.addView(TextView(context).apply {
            text = BalgramLocale.tr(
                "Отправьте скриншот чека и ваш ID/@username боту @${BalgramSupportConfig.BADGE_BOT_USERNAME}.",
                "Send a receipt screenshot and your ID/@username to @${BalgramSupportConfig.BADGE_BOT_USERNAME}."
            )
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
            setTextColor(textSecondary)
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = AndroidUtilities.dp(10f)
            bottomMargin = AndroidUtilities.dp(12f)
        })

        val sheetRef = arrayOfNulls<BottomSheet>(1)
        val openBotBtn = BalgramSettingsUi.createPrimaryButton(
            context = context,
            label = BalgramLocale.tr("Написать @${BalgramSupportConfig.BADGE_BOT_USERNAME}", "Message @${BalgramSupportConfig.BADGE_BOT_USERNAME}"),
            bgColor = accent,
            fgColor = onAccent
        ) {
            sheetRef[0]?.dismiss()
            openTelegramUsername(BalgramSupportConfig.BADGE_BOT_USERNAME)
        }
        root.addView(openBotBtn, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48))

        val sheet = BottomSheet.Builder(context).setCustomView(root).create()
        sheetRef[0] = sheet
        showDialog(sheet)
    }

    private fun showCloudBackupSheet(context: Context) {
        val accent = BalgramSettingsUi.accentColor()
        val items = arrayOf(
            BalgramLocale.tr("Сохранить в облако", "Save to cloud"),
            BalgramLocale.tr("Восстановить из облака", "Restore from cloud")
        )
        showDialog(
            AlertDialog.Builder(context)
                .setTitle(BalgramLocale.tr("Облачный бэкап", "Cloud backup"))
                .setItems(items) { _, which ->
                    if (!DonorAuthManager.isLinked(context)) {
                        DonorAuthManager.startLinking(context)
                        return@setItems
                    }
                    when (which) {
                        0 -> CloudBackupManager.uploadBackup(context) { ok, msg ->
                            parentActivity?.let { act ->
                                Toast.makeText(act, msg, Toast.LENGTH_SHORT).show()
                                if (ok) refreshCloudMeta(act)
                                rebuildUi(act)
                            }
                        }
                        1 -> showDialog(
                            AlertDialog.Builder(context)
                                .setTitle(BalgramLocale.tr("Восстановить настройки?", "Restore settings?"))
                                .setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
                                .setPositiveButton(BalgramLocale.tr("Восстановить", "Restore")) { _, _ ->
                                    CloudBackupManager.downloadAndRestore(context) { _, msg ->
                                        parentActivity?.let { act ->
                                            Toast.makeText(act, msg, Toast.LENGTH_LONG).show()
                                            rebuildUi(act)
                                        }
                                    }
                                }
                                .create()
                        )
                    }
                }
                .setNegativeButton(BalgramLocale.tr("Закрыть", "Close"), null)
                .create()
        )
        @Suppress("UNUSED_VARIABLE")
        val unused = accent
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
        val textPrimary = BalgramSettingsUi.textPrimary()
        val textSecondary = BalgramSettingsUi.textSecondary()
        val accent = BalgramSettingsUi.accentColor()

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(BalgramSettingsUi.screenBackgroundColor())
            setPadding(
                AndroidUtilities.dp(16f),
                AndroidUtilities.dp(16f),
                AndroidUtilities.dp(16f),
                AndroidUtilities.dp(16f)
            )
        }

        root.addView(TextView(context).apply {
            text = BalgramLocale.tr("Криптовалюта", "Cryptocurrency")
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18f)
            typeface = AndroidUtilities.bold()
            setTextColor(textPrimary)
        })

        for (wallet in BalgramSupportConfig.CRYPTO_WALLETS) {
            val box = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = PureDrawableFactory.createRoundedRect(BalgramSettingsUi.cardBackgroundColor(), 13f)
                setPadding(AndroidUtilities.dp(12f), AndroidUtilities.dp(10f), AndroidUtilities.dp(10f), AndroidUtilities.dp(10f))
            }
            val infoCol = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
            infoCol.addView(TextView(context).apply {
                text = wallet.networkLabel
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f)
                typeface = AndroidUtilities.bold()
                setTextColor(textPrimary)
            })
            infoCol.addView(TextView(context).apply {
                text = wallet.address
                typeface = Typeface.MONOSPACE
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11f)
                setTextColor(textSecondary)
                setTextIsSelectable(true)
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = AndroidUtilities.dp(2f)
            })
            box.addView(infoCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                rightMargin = AndroidUtilities.dp(8f)
            })
            box.addView(
                BalgramSettingsUi.createSecondaryButton(context, BalgramLocale.tr("Копировать", "Copy"), accent) {
                    AndroidUtilities.addToClipboard(wallet.address)
                    Toast.makeText(
                        context,
                        BalgramLocale.trFmt("Адрес %s скопирован", "%s address copied", wallet.symbol),
                        Toast.LENGTH_SHORT
                    ).show()
                },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            )
            root.addView(box, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = AndroidUtilities.dp(8f)
            })
        }

        val closeBtn = BalgramSettingsUi.createPrimaryButton(
            context = context,
            label = BalgramLocale.tr("Закрыть", "Close"),
            bgColor = accent,
            fgColor = BalgramSettingsUi.onAccentColor(accent)
        ) {}
        root.addView(closeBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = AndroidUtilities.dp(12f)
        })

        val sheet = BottomSheet.Builder(context).setCustomView(root).create()
        closeBtn.setOnClickListener { sheet.dismiss() }
        showDialog(sheet)
    }

    private fun showBackupDialog(context: Context) {
        val items = arrayOf(
            BalgramLocale.tr("Экспорт (.json)", "Export (.json)"),
            BalgramLocale.tr("Копировать JSON", "Copy JSON"),
            BalgramLocale.tr("Импорт из текста", "Import from text")
        )
        showDialog(
            AlertDialog.Builder(context)
                .setTitle(BalgramLocale.tr("Импорт и экспорт", "Import & export"))
                .setItems(items) { _, which ->
                    when (which) {
                        0 -> {
                            ioExecutor.execute {
                                val file = BalgramBackupManager.exportSettingsJsonFile(context)
                                AndroidUtilities.runOnUIThread {
                                    val ctx = parentActivity ?: return@runOnUIThread
                                    if (file != null) {
                                        BalgramBackupManager.shareFile(
                                            ctx,
                                            file,
                                            "application/json",
                                            BalgramLocale.tr("Экспорт настроек balGram Pure", "Export balGram Pure settings")
                                        )
                                    } else {
                                        Toast.makeText(
                                            ctx,
                                            BalgramLocale.tr("Ошибка создания файла", "Failed to create file"),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            }
                        }
                        1 -> {
                            val json = BalgramBackupManager.buildConfigJson(context).toString(2)
                            AndroidUtilities.addToClipboard(json)
                            Toast.makeText(
                                context,
                                BalgramLocale.tr("JSON скопирован", "JSON copied"),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        2 -> showImportJsonDialog(context)
                    }
                }
                .setNegativeButton(BalgramLocale.tr("Закрыть", "Close"), null)
                .create()
        )
    }

    private fun showImportJsonDialog(context: Context) {
        val input = EditText(context).apply {
            hint = BalgramLocale.tr("Вставьте JSON настроек", "Paste settings JSON")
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
                .setTitle(BalgramLocale.tr("Импорт настроек", "Import settings"))
                .setView(input)
                .setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
                .setPositiveButton(BalgramLocale.tr("Импортировать", "Import")) { _, _ ->
                    val raw = input.text?.toString().orEmpty()
                    val count = BalgramBackupManager.importSettingsJson(context, raw)
                    if (count >= 0) {
                        Toast.makeText(
                            context,
                            BalgramLocale.trFmt("Импортировано: %d", "Imported: %d", count),
                            Toast.LENGTH_SHORT
                        ).show()
                        PureThemeManager.applyChanges(context, rebuildAll = false)
                        rebuildUi(context)
                    } else {
                        Toast.makeText(
                            context,
                            BalgramLocale.tr("Некорректный JSON", "Invalid JSON"),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
                .create()
        )
    }

    private fun confirmResetSettings(context: Context) {
        showDialog(
            AlertDialog.Builder(context)
                .setTitle(BalgramLocale.tr("Сбросить настройки?", "Reset settings?"))
                .setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
                .setPositiveButton(BalgramLocale.tr("Сбросить", "Reset")) { _, _ ->
                    BalgramBackupManager.resetAllSettings(context)
                    PureThemeManager.applyChanges(context, rebuildAll = true)
                    Toast.makeText(
                        context,
                        BalgramLocale.tr("Настройки сброшены", "Settings reset"),
                        Toast.LENGTH_SHORT
                    ).show()
                    rebuildUi(context)
                }
                .create()
        )
    }
}
