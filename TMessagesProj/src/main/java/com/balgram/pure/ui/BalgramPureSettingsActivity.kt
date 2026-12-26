package com.balgram.pure.ui

import android.content.Context
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import com.balgram.pure.about.BalgramSupportConfig
import com.balgram.pure.about.BalgramUpdateChecker
import com.balgram.pure.badges.BalgramBadgeManager
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.data.gid.GidScamBaseManager
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.network.TgWsProxyEngine
import com.balgram.pure.network.TgWsProxyManager
import com.balgram.pure.ui.common.BalgramSettingsUi
import com.balgram.pure.ui.fonts.PureFontManager
import com.balgram.pure.ui.search.BalgramSettingsSearchIndex
import com.balgram.pure.ui.theme.PureDrawableFactory
import com.balgram.pure.ui.theme.PureGraphicsHelper
import com.balgram.pure.ui.theme.PureThemePalette
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.R
import org.telegram.messenger.SharedConfig
import org.telegram.messenger.browser.Browser
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.ActionBarMenuItem
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.Components.LayoutHelper

/**
 * Clean native-Telegram navigator hub for balGram Pure.
 * Organized into 5 distinct categories:
 * 1. Внешний вид
 * 2. Чаты и медиа
 * 3. Приватность и защита
 * 4. Основные и возможности
 * 5. Сеть и система
 */
class BalgramPureSettingsActivity : BaseFragment(),
    TgWsProxyManager.StatusListener,
    GidScamBaseManager.Listener,
    BalgramUpdateChecker.Listener {

    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null
    private var searchItem: ActionBarMenuItem? = null
    private var searchQuery: String = ""

    override fun onFragmentCreate(): Boolean {
        TgWsProxyManager.addStatusListener(this)
        GidScamBaseManager.addListener(this)
        BalgramUpdateChecker.addListener(this)
        return super.onFragmentCreate()
    }

    override fun onFragmentDestroy() {
        TgWsProxyManager.removeStatusListener(this)
        GidScamBaseManager.removeListener(this)
        BalgramUpdateChecker.removeListener(this)
        super.onFragmentDestroy()
    }

    override fun onUpdateStateChanged() {
        val ctx = parentActivity ?: return
        AndroidUtilities.runOnUIThread {
            if (parentActivity != null) rebuildUi(ctx)
        }
    }

    override fun onResume() {
        super.onResume()
        actionBar?.setTitle("balGram Pure")
        searchItem?.setSearchFieldHint(BalgramLocale.tr("Поиск по настройкам…", "Search settings…"))
        parentActivity?.let { rebuildUi(it) }
    }

    override fun onStatusChanged() {
        val ctx = parentActivity ?: return
        AndroidUtilities.runOnUIThread {
            if (parentActivity != null) rebuildUi(ctx)
        }
    }

    override fun onCacheUpdated(count: Int, lastUpdatedMillis: Long) {
        val ctx = parentActivity ?: return
        AndroidUtilities.runOnUIThread {
            if (parentActivity != null) rebuildUi(ctx)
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

        val (scroll, content) = BalgramSettingsUi.createScrollRoot(context, actionBar, bottomExtraDp = 30)
        rootScroll = scroll
        contentLayout = content
        fragmentView = scroll

        rebuildUi(context)
        return scroll
    }

    private fun proxyDotColor(): Int {
        if (!BalgramConfig.isTgWsEnabled()) return BalgramSettingsUi.neutralDotColor()
        if (TgWsProxyManager.getPauseReason() != TgWsProxyManager.PauseReason.NONE) {
            return BalgramSettingsUi.warningColor()
        }
        return when (TgWsProxyEngine.getSnapshot().state) {
            TgWsProxyEngine.State.RUNNING -> BalgramSettingsUi.successColor()
            TgWsProxyEngine.State.STARTING -> BalgramSettingsUi.warningColor()
            TgWsProxyEngine.State.ERROR -> BalgramSettingsUi.dangerColor()
            TgWsProxyEngine.State.STOPPED -> BalgramSettingsUi.neutralDotColor()
        }
    }

    private fun formatCompactCount(count: Int): String {
        return when {
            count >= 1_000_000 -> String.format("%.1fM", count / 1_000_000f)
            count >= 10_000 -> "${count / 1_000}K"
            else -> count.toString()
        }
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

        // Search mode: render live filtered index across all balGram Pure sections
        if (searchQuery.isNotBlank()) {
            val results = BalgramSettingsSearchIndex.search(searchQuery)
            container.addView(
                BalgramSettingsUi.createSectionHeader(
                    context,
                    if (results.isEmpty()) {
                        BalgramLocale.tr("Ничего не найдено", "Nothing found")
                    } else {
                        BalgramLocale.tr("Результаты (${results.size})", "Results (${results.size})")
                    },
                    topDp = 8f
                )
            )
            if (results.isEmpty()) {
                container.addView(
                    BalgramSettingsUi.createHintText(
                        context,
                        BalgramLocale.tr(
                            "По запросу «${searchQuery.trim()}» настроек не найдено. Попробуйте: «тема», «иконки», «прокси», «призрак», «шрифты».",
                            "No settings found for “${searchQuery.trim()}”. Try: “theme”, “icons”, “proxy”, “ghost”, “fonts”."
                        ),
                        topDp = 8f,
                        bottomDp = 12f
                    )
                )
            } else {
                val searchCard = BalgramSettingsUi.createCard(context)
                results.forEachIndexed { idx, entry ->
                    searchCard.addView(
                        BalgramSettingsUi.createNavRow(
                            context = context,
                            title = entry.title,
                            subtitle = "${entry.section} · ${entry.subtitle}",
                            iconRes = entry.iconRes,
                            iconTint = accent,
                            showDivider = idx < results.lastIndex
                        ) {
                            BalgramSettingsSearchIndex.setPendingHighlight(entry.targetQuery)
                            presentFragment(entry.fragmentFactory())
                        }
                    )
                }
                BalgramSettingsUi.addCardWithEdges(container, searchCard)
            }
            return
        }

        // Optional update banner when GitHub release is newer
        val pendingUpdate = BalgramUpdateChecker.getAvailableUpdate(includeDismissed = false)
        if (pendingUpdate != null) {
            val updCard = BalgramSettingsUi.createCard(context).apply {
                setPadding(
                    AndroidUtilities.dp(14f),
                    AndroidUtilities.dp(12f),
                    AndroidUtilities.dp(14f),
                    AndroidUtilities.dp(12f)
                )
            }
            val topLine = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val dot = BalgramSettingsUi.createStatusDot(context, accent, 8f)
            (dot.layoutParams as LinearLayout.LayoutParams).rightMargin = AndroidUtilities.dp(8f)
            topLine.addView(dot)
            topLine.addView(TextView(context).apply {
                text = BalgramLocale.tr(
                    "Доступно обновление ${pendingUpdate.tag}",
                    "Update ${pendingUpdate.tag} available"
                )
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f)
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
                    label = BalgramLocale.tr("Обновить / Скачать", "Update / Download"),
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
                topMargin = AndroidUtilities.dp(10f)
            })
            BalgramSettingsUi.addCardWithEdges(container, updCard, topDp = 6f, bottomDp = 2f)
        }

        // Hero Card with crisp vector emblem and concise non-truncating status chips
        val heroCard = BalgramSettingsUi.createCard(context).apply {
            setPadding(
                AndroidUtilities.dp(16f),
                AndroidUtilities.dp(16f),
                AndroidUtilities.dp(16f),
                AndroidUtilities.dp(14f)
            )
        }

        val heroTop = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = BalgramSettingsUi.createRowRipple()
            isClickable = true
            isFocusable = true
            setOnClickListener { presentFragment(AboutBalgramActivity()) }
        }

        val logoBox = FrameLayout(context).apply {
            val radius = if (BalgramSettingsUi.isOldClassic()) 8f else 14f
            background = PureDrawableFactory.createRoundedRect(accent, radius)
            addView(ImageView(context).apply {
                setImageResource(R.drawable.balgram_logo_mark)
                scaleType = ImageView.ScaleType.CENTER_INSIDE
                setColorFilter(onAccent)
            }, FrameLayout.LayoutParams(AndroidUtilities.dp(26f), AndroidUtilities.dp(26f), Gravity.CENTER))
        }
        heroTop.addView(logoBox, LinearLayout.LayoutParams(AndroidUtilities.dp(48f), AndroidUtilities.dp(48f)).apply {
            rightMargin = AndroidUtilities.dp(14f)
        })

        val heroTextCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        val titleRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        titleRow.addView(TextView(context).apply {
            text = "balGram Pure"
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18.5f)
            typeface = AndroidUtilities.bold()
            setTextColor(textPrimary)
        })
        titleRow.addView(
            BalgramSettingsUi.createTag(
                context,
                "v${BalgramSettingsUi.getAppVersionString(context)}",
                PureThemePalette.withAlpha(accent, if (BalgramSettingsUi.isDark()) 0x2C else 0x18),
                accent
            ),
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                leftMargin = AndroidUtilities.dp(8f)
            }
        )
        heroTextCol.addView(titleRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        heroTextCol.addView(TextView(context).apply {
            text = "${BalgramConfig.getDesignStyle().title} · ${BalgramConfig.getPureThemeMode().title}"
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
            setTextColor(textSecondary)
            maxLines = 1
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = AndroidUtilities.dp(2f)
        })
        heroTop.addView(heroTextCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        heroCard.addView(heroTop, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        // Concise non-truncating quick chips with indicator dots
        val chipsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val proxyOn = BalgramConfig.isTgWsEnabled()
        val proxyColor = proxyDotColor()
        chipsRow.addView(
            BalgramSettingsUi.createQuickChip(
                context = context,
                label = BalgramLocale.tr("Прокси", "Proxy"),
                active = proxyOn,
                dotColor = proxyColor,
                activeAccent = proxyColor
            ) {
                val next = TgWsProxyManager.toggle()
                Toast.makeText(
                    context,
                    if (next) {
                        BalgramLocale.tr("Обход блокировок включён", "Proxy bypass enabled")
                    } else {
                        BalgramLocale.tr("Обход блокировок выключен", "Proxy bypass disabled")
                    },
                    Toast.LENGTH_SHORT
                ).show()
                rebuildUi(context)
            },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                rightMargin = AndroidUtilities.dp(6f)
            }
        )

        val ghostOn = BalgramConfig.isAyuGhostEnabled()
        chipsRow.addView(
            BalgramSettingsUi.createQuickChip(
                context = context,
                label = BalgramLocale.tr("Призрак", "Ghost"),
                active = ghostOn,
                dotColor = if (ghostOn) BalgramSettingsUi.successColor() else BalgramSettingsUi.neutralDotColor(),
                activeAccent = if (ghostOn) BalgramSettingsUi.successColor() else accent
            ) {
                val next = !BalgramConfig.isAyuGhostEnabled()
                BalgramConfig.setAyuGhostEnabled(next)
                Toast.makeText(
                    context,
                    if (next) {
                        BalgramLocale.tr("Режим призрака включён", "Ghost mode enabled")
                    } else {
                        BalgramLocale.tr("Режим призрака выключен", "Ghost mode disabled")
                    },
                    Toast.LENGTH_SHORT
                ).show()
                rebuildUi(context)
            },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                leftMargin = AndroidUtilities.dp(3f)
                rightMargin = AndroidUtilities.dp(3f)
            }
        )

        val gidCount = GidScamBaseManager.getCachedCount()
        val gidActive = BalgramConfig.isGidEnabled() && gidCount > 0
        chipsRow.addView(
            BalgramSettingsUi.createQuickChip(
                context = context,
                label = "GiD · ${formatCompactCount(gidCount)}",
                active = gidActive,
                dotColor = if (gidActive) BalgramSettingsUi.successColor() else BalgramSettingsUi.neutralDotColor(),
                activeAccent = if (gidActive) BalgramSettingsUi.successColor() else accent
            ) {
                presentFragment(GidSettingsActivity())
            },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                leftMargin = AndroidUtilities.dp(6f)
            }
        )

        heroCard.addView(chipsRow, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = AndroidUtilities.dp(14f) })

        BalgramSettingsUi.addCardWithEdges(container, heroCard, topDp = 6f, bottomDp = 2f)

        // 1. Внешний вид
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Внешний вид", "Appearance")))
        val appearanceCard = BalgramSettingsUi.createCard(context)
        appearanceCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Оформление и шрифты", "Appearance & Fonts"),
                subtitle = BalgramLocale.tr(
                    "Стиль, тема, акцент, шрифты, настройки TG",
                    "Style, theme, accent, fonts, TG settings"
                ),
                value = "${BalgramConfig.getDesignStyle().title} · ${PureFontManager.getActiveFontDisplayName(context)}",
                valueColor = accent,
                iconRes = R.drawable.msg_palette,
                iconTint = accent,
                showDivider = true
            ) { presentFragment(AppearanceSettingsActivity()) }
        )
        appearanceCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Список чатов и папки", "Chat list & folders"),
                subtitle = BalgramLocale.tr(
                    "Шапка, строки, разделители, папки, аватарки",
                    "Header, rows, dividers, folders, avatars"
                ),
                iconRes = R.drawable.msg_discussion,
                iconTint = 0xFF0EA5E9.toInt(),
                showDivider = true
            ) { presentFragment(InterfaceTweaksActivity()) }
        )
        appearanceCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Элементы интерфейса", "Interface elements"),
                subtitle = BalgramLocale.tr(
                    "Док-панель, меню, скрытие элементов, AI и Premium",
                    "Dock, menus, hidden items, AI & Premium"
                ),
                iconRes = R.drawable.msg_customize,
                iconTint = 0xFF14B8A6.toInt(),
                showDivider = true
            ) { presentFragment(InterfaceElementsSettingsActivity()) }
        )
        appearanceCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Анимации и производительность", "Animations & Performance"),
                subtitle = BalgramLocale.tr(
                    "Переходы, скорость, скругления, класс устройства",
                    "Transitions, speed, corners, device class"
                ),
                value = PureGraphicsHelper.perfClassShortCode(SharedConfig.getDevicePerformanceClass()),
                valueColor = accent,
                iconRes = R.drawable.msg_speed,
                iconTint = 0xFFF59E0B.toInt(),
                showDivider = false
            ) { presentFragment(AnimationsPerformanceActivity()) }
        )
        BalgramSettingsUi.addCardWithEdges(container, appearanceCard)

        // 2. Чаты и медиа
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Чаты и медиа", "Chats & Media")))
        val chatsCard = BalgramSettingsUi.createCard(context)
        chatsCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Сообщения и ввод", "Messages & Input"),
                subtitle = BalgramLocale.tr(
                    "Фон ввода, меню, жесты, выделение >100, стикеры",
                    "Input background, menu, gestures, >100 select, stickers"
                ),
                iconRes = R.drawable.msg_message,
                iconTint = 0xFF0EA5E9.toInt(),
                showDivider = true
            ) { presentFragment(ChatsSettingsActivity()) }
        )
        chatsCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Медиа и камера", "Media & Camera"),
                subtitle = BalgramLocale.tr("Фото HD, видео, кружки", "HD photos, video, video messages"),
                iconRes = R.drawable.msg_camera,
                iconTint = 0xFFEC4899.toInt(),
                showDivider = true
            ) { presentFragment(MediaCameraSettingsActivity()) }
        )
        chatsCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Плеер и музыка", "Player & Music"),
                subtitle = BalgramLocale.tr(
                    "Очередь, плейлисты, таймер сна, рекап",
                    "Queue, playlists, sleep timer, recap"
                ),
                iconRes = R.drawable.msg_filled_data_music,
                iconTint = 0xFF8B5CF6.toInt(),
                showDivider = true
            ) { presentFragment(com.balgram.pure.player.PlayerSettingsActivity()) }
        )
        chatsCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Управление чатами", "Chat management"),
                subtitle = BalgramLocale.tr(
                    "Локальные закрепы, фильтры, архив",
                    "Local pins, filters, archive"
                ),
                iconRes = R.drawable.msg_folders,
                iconTint = 0xFF14B8A6.toInt(),
                showDivider = false
            ) { presentFragment(ChatManagementSettingsActivity()) }
        )
        BalgramSettingsUi.addCardWithEdges(container, chatsCard)

        // 3. Приватность и защита
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Приватность и защита", "Privacy & Protection")))
        val privacyCard = BalgramSettingsUi.createCard(context)

        val privacyStatus = when {
            BalgramConfig.isAyuGhostEnabled() -> BalgramLocale.tr("Призрак", "Ghost")
            BalgramConfig.isAyuSaveDeleted() || BalgramConfig.isAyuSaveEdited() -> BalgramLocale.tr("История", "History")
            else -> BalgramLocale.tr("Выкл.", "Off")
        }
        privacyCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Призрак и история", "Ghost & History"),
                subtitle = BalgramLocale.tr(
                    "Невидимка, удалённые, правки, номер",
                    "Ghost mode, deleted, edits, phone number"
                ),
                value = privacyStatus,
                valueColor = if (BalgramConfig.isAyuGhostEnabled()) accent else textSecondary,
                iconRes = R.drawable.msg_stories_stealth2,
                iconTint = 0xFF6366F1.toInt(),
                showDivider = true
            ) { presentFragment(AyuGramSettingsActivity()) }
        )

        privacyCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Защита от скама", "Scam protection"),
                subtitle = if (gidCount > 0) {
                    BalgramLocale.tr(
                        "Обновлено: ${GidScamBaseManager.formatLastUpdated()}",
                        "Updated: ${GidScamBaseManager.formatLastUpdated()}"
                    )
                } else {
                    BalgramLocale.tr("База @GID_ScamBase", "@GID_ScamBase database")
                },
                value = GidScamBaseManager.getStatusSummary(),
                valueColor = if (gidActive) BalgramSettingsUi.dangerColor() else textSecondary,
                iconRes = R.drawable.msg_warning,
                iconTint = BalgramSettingsUi.dangerColor(),
                showDivider = false
            ) { presentFragment(GidSettingsActivity()) }
        )
        BalgramSettingsUi.addCardWithEdges(container, privacyCard)

        // 4. Основные и возможности
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Основные и возможности", "General & Features")))
        val generalCard = BalgramSettingsUi.createCard(context)
        generalCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Общие", "General"),
                subtitle = BalgramLocale.tr(
                    "Перевод, формат, загрузка, профиль, подтверждения",
                    "Translate, formatting, downloads, profile, confirmations"
                ),
                iconRes = R.drawable.msg_settings,
                iconTint = accent,
                showDivider = true
            ) { presentFragment(GeneralSettingsActivity()) }
        )
        val badgeCount = BalgramBadgeManager.getTotalBadgeCount()
        generalCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Значки balGram Pure", "balGram Pure Badges"),
                subtitle = BalgramLocale.tr("Галерея и статус реестра", "Gallery and registry status"),
                value = if (badgeCount > 0) {
                    BalgramLocale.trFmt("%d зап.", "%d entries", badgeCount)
                } else {
                    BalgramLocale.tr("6 типов", "6 types")
                },
                valueColor = accent,
                iconRes = R.drawable.ic_badge_gold,
                iconTint = 0xFFE5B84B.toInt(),
                showDivider = true
            ) { presentFragment(BadgesSettingsActivity()) }
        )
        val aiEnabled = BalgramConfig.isAiEnabled()
        generalCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("AI-ассистент", "AI Assistant"),
                subtitle = if (aiEnabled) {
                    "${BalgramConfig.getAiPreset().title} · ${BalgramConfig.getAiModel()}"
                } else {
                    BalgramLocale.tr("Ответы и пересказ по API", "API replies and summaries")
                },
                value = if (aiEnabled) BalgramLocale.tr("Вкл.", "On") else BalgramLocale.tr("Выкл.", "Off"),
                valueColor = if (aiEnabled) accent else textSecondary,
                iconRes = R.drawable.input_ai_star,
                iconTint = 0xFF8B5CF6.toInt(),
                showDivider = true
            ) { presentFragment(AiSettingsActivity()) }
        )
        val sttOn = BalgramConfig.isSttEnabled()
        val ttsOn = BalgramConfig.isTtsEnabled()
        val speechStatus = when {
            sttOn && ttsOn -> "STT · TTS"
            sttOn -> "STT"
            ttsOn -> "TTS"
            else -> BalgramLocale.tr("Выкл.", "Off")
        }
        generalCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Локальный Premium", "Local Premium"),
                subtitle = BalgramLocale.tr(
                    "Без рекламы, иконки, статусы и UI без ограничений",
                    "Ad-free, icons, statuses, and unlocked UI"
                ),
                value = com.balgram.pure.premium.BalgramLocalPremium.getStatusSummary(),
                valueColor = if (BalgramConfig.isLocalPremiumEnabled()) accent else textSecondary,
                iconRes = R.drawable.settings_premium,
                iconTint = 0xFFA855F7.toInt(),
                showDivider = true
            ) { presentFragment(LocalPremiumSettingsActivity()) }
        )
        generalCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Речь (STT и TTS)", "Speech (STT & TTS)"),
                subtitle = BalgramLocale.tr(
                    "Расшифровка голосовых/кружков и озвучка текста",
                    "Voice/video transcription and text-to-speech"
                ),
                value = speechStatus,
                valueColor = if (sttOn || ttsOn) accent else textSecondary,
                iconRes = R.drawable.msg_voice_speaker,
                iconTint = 0xFF0EA5E9.toInt(),
                showDivider = false
            ) { presentFragment(SpeechSettingsActivity()) }
        )
        BalgramSettingsUi.addCardWithEdges(container, generalCard)

        // 5. Сеть и система
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Сеть и система", "Network & System")))
        val networkCard = BalgramSettingsUi.createCard(context)
        networkCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Обход блокировок", "Connection bypass"),
                subtitle = BalgramLocale.tr("Встроенный прокси и маршруты", "Built-in proxy and routing"),
                value = TgWsProxyManager.getStatusSummary(),
                valueColor = if (BalgramConfig.isTgWsEnabled()) proxyColor else textSecondary,
                iconRes = R.drawable.settings_data,
                iconTint = 0xFF10B981.toInt(),
                showDivider = true
            ) { presentFragment(TgWsProxySettingsActivity()) }
        )
        val crashCount = parentActivity?.let { com.balgram.pure.crash.BalgramCrashHandler.listLogs(it).size } ?: 0
        networkCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Диагностика и статистика", "Diagnostics & Statistics"),
                subtitle = BalgramLocale.tr(
                    "Анонимная телеметрия и журнал сбоев",
                    "Anonymous telemetry and crash logs"
                ),
                value = if (crashCount > 0) {
                    BalgramLocale.tr("Логи: $crashCount", "Logs: $crashCount")
                } else {
                    com.balgram.pure.analytics.BalgramAnalyticsManager.getStatusSummary()
                },
                valueColor = if (crashCount > 0) BalgramSettingsUi.warningColor() else textSecondary,
                iconRes = R.drawable.msg_stats,
                iconTint = 0xFF64748B.toInt(),
                showDivider = true
            ) { presentFragment(DiagnosticsSettingsActivity()) }
        )
        networkCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("О balGram Pure", "About balGram Pure"),
                subtitle = BalgramLocale.tr(
                    "Версия, обновления, поддержка, данные",
                    "Version, updates, support, data"
                ),
                value = "v${BalgramSupportConfig.BALGRAM_VERSION_NAME}",
                valueColor = accent,
                iconRes = R.drawable.balgram_logo_mark,
                iconTint = accent,
                showDivider = false
            ) { presentFragment(AboutBalgramActivity()) }
        )
        BalgramSettingsUi.addCardWithEdges(container, networkCard)

        // Footer hint
        container.addView(
            BalgramSettingsUi.createHintText(
                context,
                BalgramLocale.tr(
                    "Все модули работают локально. Classic повторяет стоковый Telegram.",
                    "All modules run locally. Classic matches stock Telegram."
                ),
                topDp = 12f,
                bottomDp = 8f
            )
        )
    }
}
