package com.balgram.pure.ui

import android.content.Context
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
import com.balgram.pure.about.BalgramBuildInfo
import com.balgram.pure.about.BalgramSupportConfig
import com.balgram.pure.about.BalgramUpdateChecker
import com.balgram.pure.analytics.BalgramAnalyticsManager
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.icons.BalgramIconManager
import com.balgram.pure.tier.BalgramFeatureRegistry
import com.balgram.pure.ui.common.BalgramSettingsUi
import com.balgram.pure.ui.search.BalgramSettingsSearchIndex
import com.balgram.pure.ui.theme.PureDrawableFactory
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.R
import org.telegram.messenger.browser.Browser
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.ActionBarMenuItem
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.Components.LayoutHelper

/**
 * Minimalist main settings hub for balGram Pure.
 * Features a clean borderless centered header (active rounded app icon + bold title + muted version),
 * monochrome accent icons on every menu row, and compact spacing.
 */
class BalgramPureSettingsActivity : BaseFragment(),
    BalgramUpdateChecker.Listener,
    BalgramIconManager.Listener,
    BalgramNoticeBannerHelper.Listener {

    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null
    private var searchItem: ActionBarMenuItem? = null
    private var searchQuery: String = ""

    override fun onFragmentCreate(): Boolean {
        BalgramUpdateChecker.addListener(this)
        BalgramIconManager.addListener(this)
        BalgramNoticeBannerHelper.addListener(this)
        return super.onFragmentCreate()
    }

    override fun onFragmentDestroy() {
        BalgramUpdateChecker.removeListener(this)
        BalgramIconManager.removeListener(this)
        BalgramNoticeBannerHelper.removeListener(this)
        super.onFragmentDestroy()
    }

    override fun onNoticeChanged() {
        val ctx = parentActivity ?: return
        AndroidUtilities.runOnUIThread {
            if (parentActivity != null) rebuildUi(ctx)
        }
    }

    override fun onUpdateStateChanged() {
        val ctx = parentActivity ?: return
        AndroidUtilities.runOnUIThread {
            if (parentActivity != null) rebuildUi(ctx)
        }
    }

    override fun onActiveIconChanged(icon: BalgramIconManager.AppIcon) {
        val ctx = parentActivity ?: return
        AndroidUtilities.runOnUIThread {
            if (parentActivity != null) rebuildUi(ctx)
        }
    }

    override fun onResume() {
        super.onResume()
        actionBar?.setTitle("balGram Pure")
        searchItem?.setSearchFieldHint(BalgramLocale.tr("Поиск по настройкам…", "Search settings…"))
        parentActivity?.let {
            BalgramNoticeBannerHelper.refreshActivePollIfNeeded(it)
            rebuildUi(it)
        }
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle("balGram Pure")
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                if (id == -1) finishFragment()
            }
        })

        val menu = actionBar.createMenu()
        val item = menu.addItem(1, R.drawable.outline_header_search)
            .setIsSearchField(true)
            .setActionBarMenuItemSearchListener(object : ActionBarMenuItem.ActionBarMenuItemSearchListener() {
                override fun onSearchExpand() {
                    searchQuery = ""
                    parentActivity?.let { rebuildUi(it) }
                }

                override fun onSearchCollapse() {
                    searchQuery = ""
                    parentActivity?.let { rebuildUi(it) }
                }

                override fun onTextChanged(editText: EditText?) {
                    searchQuery = editText?.text?.toString().orEmpty()
                    parentActivity?.let { rebuildUi(it) }
                }
            })
        item.setSearchFieldHint(BalgramLocale.tr("Поиск по настройкам…", "Search settings…"))
        searchItem = item

        val (scroll, content) = BalgramSettingsUi.createScrollRoot(context, actionBar, bottomExtraDp = 28)
        rootScroll = scroll
        contentLayout = content
        fragmentView = scroll

        rebuildUi(context)
        return scroll
    }

    private fun rebuildUi(context: Context) {
        val container = contentLayout ?: return
        container.removeAllViews()
        actionBar?.setTitle("balGram Pure")
        searchItem?.setSearchFieldHint(BalgramLocale.tr("Поиск по настройкам…", "Search settings…"))
        BalgramSettingsUi.refreshScaffold(rootScroll, actionBar)

        val accent = BalgramSettingsUi.accentColor()
        val onAccent = BalgramSettingsUi.onAccentColor(accent)
        val textPrimary = BalgramSettingsUi.textPrimary()
        val textSecondary = BalgramSettingsUi.textSecondary()

        // Search mode
        if (searchQuery.isNotBlank()) {
            val results = BalgramSettingsSearchIndex.search(searchQuery)
            container.addView(
                BalgramSettingsUi.createSectionHeader(
                    context,
                    if (results.isEmpty()) {
                        BalgramLocale.tr("Ничего не найдено", "Nothing found")
                    } else {
                        BalgramLocale.trFmt("Результаты (%d)", "Results (%d)", results.size)
                    },
                    topDp = 6f
                )
            )
            if (results.isNotEmpty()) {
                val searchCard = BalgramSettingsUi.createCard(context)
                results.forEachIndexed { idx, entry ->
                    val row = BalgramSettingsUi.createNavRow(
                        context = context,
                        title = entry.title,
                        subtitle = entry.section,
                        iconRes = entry.iconRes,
                        iconTint = accent,
                        showDivider = idx < results.lastIndex
                    ) {
                        val customAction = entry.action
                        if (customAction != null) {
                            customAction(this)
                        } else {
                            BalgramSettingsSearchIndex.setPendingHighlight(entry.targetQuery)
                            presentFragment(entry.fragmentFactory())
                        }
                    }
                    row.setOnLongClickListener {
                        BalgramSettingsSearchIndex.copySettingLink(context, entry.id)
                        true
                    }
                    searchCard.addView(row)
                }
                BalgramSettingsUi.addCardWithEdges(container, searchCard)
            }
            return
        }

        // Minimalist borderless centered header
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(
                AndroidUtilities.dp(16f),
                AndroidUtilities.dp(14f),
                AndroidUtilities.dp(16f),
                AndroidUtilities.dp(14f)
            )
        }
        val activeIcon = BalgramIconManager.getActiveIcon(context)
        val iconHolder = FrameLayout(context).apply {
            clipToOutline = true
            background = PureDrawableFactory.createRoundedRect(BalgramSettingsUi.cardBackgroundColor(), 20f)
            elevation = AndroidUtilities.dpf2(2f)
            addView(
                ImageView(context).apply {
                    setImageResource(activeIcon.previewRes)
                    scaleType = ImageView.ScaleType.CENTER_CROP
                },
                LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT.toFloat())
            )
        }
        header.addView(iconHolder, LinearLayout.LayoutParams(AndroidUtilities.dp(72f), AndroidUtilities.dp(72f)))
        header.addView(
            TextView(context).apply {
                text = BalgramBuildInfo.APP_NAME
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 20f)
                typeface = AndroidUtilities.bold()
                setTextColor(textPrimary)
                gravity = Gravity.CENTER
            },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = AndroidUtilities.dp(10f)
            }
        )
        header.addView(
            TextView(context).apply {
                val buildCode = BalgramAnalyticsManager.getAppVersionInfo(context).second
                text = "v${BalgramBuildInfo.VERSION_NAME} ($buildCode)"
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
                setTextColor(textSecondary)
                gravity = Gravity.CENTER
            },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = AndroidUtilities.dp(2f)
            }
        )
        container.addView(header, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        // Compact update banner (only when newer release exists)
        val pendingUpdate = BalgramUpdateChecker.getAvailableUpdate(includeDismissed = false)
        if (pendingUpdate != null) {
            val updCard = BalgramSettingsUi.createSurfaceCard(context, 12f, 10f)
            val topLine = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val dot = BalgramSettingsUi.createStatusDot(context, accent, 7f)
            (dot.layoutParams as LinearLayout.LayoutParams).rightMargin = AndroidUtilities.dp(8f)
            topLine.addView(dot)
            topLine.addView(TextView(context).apply {
                text = BalgramLocale.trFmt("Обновление %s", "Update %s", pendingUpdate.tag)
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f)
                typeface = AndroidUtilities.bold()
                setTextColor(textPrimary)
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            updCard.addView(topLine)
            val btnRow = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            btnRow.addView(
                BalgramSettingsUi.createPrimaryButton(
                    context = context,
                    label = BalgramLocale.tr("Скачать", "Download"),
                    bgColor = accent,
                    fgColor = onAccent
                ) { Browser.openUrl(context, pendingUpdate.apkDownloadUrl) },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    rightMargin = AndroidUtilities.dp(8f)
                }
            )
            btnRow.addView(
                BalgramSettingsUi.createSecondaryButton(context, BalgramLocale.tr("Скрыть", "Dismiss"), textSecondary) {
                    BalgramUpdateChecker.dismissCurrentBanner()
                    rebuildUi(context)
                },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            )
            updCard.addView(btnRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = AndroidUtilities.dp(8f)
            })
            BalgramSettingsUi.addCardWithEdges(container, updCard, topDp = 0f, bottomDp = 8f)
        }

        val privacyDisabled = BalgramConfig.isPrivacySubsystemDisabled()
        val mainCard = BalgramSettingsUi.createCard(context)

        mainCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Внешний вид", "Appearance"),
                subtitle = BalgramLocale.tr(
                    "Стиль, темы, шрифты, иконки и эффекты",
                    "Style, themes, fonts, icons & effects"
                ),
                iconRes = R.drawable.msg_palette,
                iconTint = accent,
                showDivider = true
            ) { presentFragment(AppearanceSettingsActivity()) }.also {
                com.balgram.pure.deeplink.BalgramDeeplinkCopyHelper.attachCopyLinkOnLongClick(it, "appearance")
            }
        )
        mainCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Интерфейс", "Interface"),
                subtitle = BalgramLocale.tr(
                    "Навигация, Pill Stack, список и скрытие лишнего",
                    "Navigation, Pill Stack, list style & clutter"
                ),
                iconRes = R.drawable.msg_customize,
                iconTint = accent,
                showDivider = true
            ) { presentFragment(InterfaceHubSettingsActivity()) }.also {
                com.balgram.pure.deeplink.BalgramDeeplinkCopyHelper.attachCopyLinkOnLongClick(it, "interface")
            }
        )
        mainCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Чаты и медиа", "Chats & media"),
                subtitle = BalgramLocale.tr(
                    "Сообщения, перевод, речь, камера и плеер",
                    "Messages, translation, speech, camera & player"
                ),
                iconRes = R.drawable.msg_message,
                iconTint = accent,
                showDivider = true
            ) { presentFragment(ChatsMediaSettingsActivity()) }.also {
                com.balgram.pure.deeplink.BalgramDeeplinkCopyHelper.attachCopyLinkOnLongClick(it, "chats")
            }
        )
        if (!privacyDisabled) {
            mainCard.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = BalgramLocale.tr("Призрак и история", "Ghost & history"),
                    subtitle = BalgramLocale.tr(
                        "Режим призрака, удалённые и история правок",
                        "Ghost mode, deleted & edit history"
                    ),
                    iconRes = R.drawable.msg_stories_stealth2,
                    iconTint = accent,
                    showDivider = true
                ) { presentFragment(AyuGramSettingsActivity()) }.also {
                    com.balgram.pure.deeplink.BalgramDeeplinkCopyHelper.attachCopyLinkOnLongClick(it, "privacy")
                }
            )
        }
        if (BalgramFeatureRegistry.ai().isAvailable) {
            mainCard.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = "AI Chat",
                    subtitle = BalgramLocale.tr(
                        "Сервисы, роли, редактор и сводки",
                        "Services, roles, editor & summaries"
                    ),
                    iconRes = R.drawable.input_ai_star,
                    iconTint = accent,
                    showDivider = true
                ) { presentFragment(AiSettingsActivity()) }.also {
                    com.balgram.pure.deeplink.BalgramDeeplinkCopyHelper.attachCopyLinkOnLongClick(it, "ai")
                }
            )
        }
        mainCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Обход блокировок", "Connection bypass"),
                subtitle = BalgramLocale.tr(
                    "Встроенный прокси и WebSocket-ретранслятор",
                    "Built-in proxy & WebSocket relay"
                ),
                iconRes = R.drawable.settings_data,
                iconTint = accent,
                showDivider = true
            ) { presentFragment(TgWsProxySettingsActivity()) }.also {
                com.balgram.pure.deeplink.BalgramDeeplinkCopyHelper.attachCopyLinkOnLongClick(it, "proxy")
            }
        )
        mainCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Полезные функции", "Useful features"),
                subtitle = BalgramLocale.tr(
                    "Реклама, профиль, загрузки и инструменты",
                    "Ads, profile, downloads & tools"
                ),
                iconRes = R.drawable.msg_settings,
                iconTint = accent,
                showDivider = false
            ) { presentFragment(MoreFeaturesSettingsActivity()) }.also {
                com.balgram.pure.deeplink.BalgramDeeplinkCopyHelper.attachCopyLinkOnLongClick(it, "general")
            }
        )
        BalgramSettingsUi.addCardWithEdges(container, mainCard)

        val aboutCard = BalgramSettingsUi.createCard(context)
        aboutCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("О balGram Pure", "About balGram Pure"),
                value = "v${BalgramSupportConfig.BALGRAM_VERSION_NAME}",
                valueColor = accent,
                valueAsBadge = true,
                iconRes = R.drawable.balgram_logo_mark,
                iconTint = accent,
                showDivider = false
            ) { presentFragment(AboutBalgramActivity()) }.also {
                com.balgram.pure.deeplink.BalgramDeeplinkCopyHelper.attachCopyLinkOnLongClick(it, "about")
            }
        )
        BalgramSettingsUi.addCardWithEdges(container, aboutCard, topDp = 10f)

        // Compact bottom notification pill (update -> private beta -> new poll)
        val notice = BalgramNoticeBannerHelper.resolveCurrentNotice()
        if (notice != null) {
            BalgramNoticeBannerHelper.buildPillView(this, notice) {
                parentActivity?.let { rebuildUi(it) }
            }?.let { pill ->
                val m = BalgramSettingsUi.sideMarginPx()
                container.addView(
                    pill,
                    LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply {
                        setMargins(m, AndroidUtilities.dp(12f), m, AndroidUtilities.dp(4f))
                    }
                )
            }
        }
    }
}
