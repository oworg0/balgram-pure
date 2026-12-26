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
        val searchItem = menu.addItem(1, R.drawable.outline_header_search)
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
        searchItem.setSearchFieldHint("Поиск по настройкам…")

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
                    if (results.isEmpty()) "Ничего не найдено" else "Результаты (${results.size})",
                    topDp = 8f
                )
            )
            if (results.isEmpty()) {
                container.addView(
                    BalgramSettingsUi.createHintText(
                        context,
                        "По запросу «${searchQuery.trim()}» настроек не найдено. Попробуйте: «тема», «иконки», «прокси», «призрак», «шрифты».",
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
                text = "Доступно обновление ${pendingUpdate.tag}"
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
                    label = "Обновить / Скачать",
                    bgColor = accent,
                    fgColor = onAccent
                ) { Browser.openUrl(context, pendingUpdate.apkDownloadUrl) },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    rightMargin = AndroidUtilities.dp(8f)
                }
            )
            btnRow.addView(
                BalgramSettingsUi.createSecondaryButton(context, "Скрыть", textSecondary) {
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
                label = "Прокси",
                active = proxyOn,
                dotColor = proxyColor,
                activeAccent = proxyColor
            ) {
                val next = TgWsProxyManager.toggle()
                Toast.makeText(
                    context,
                    if (next) "Обход блокировок включён" else "Обход блокировок выключен",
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
                label = "Призрак",
                active = ghostOn,
                dotColor = if (ghostOn) BalgramSettingsUi.successColor() else BalgramSettingsUi.neutralDotColor(),
                activeAccent = if (ghostOn) BalgramSettingsUi.successColor() else accent
            ) {
                val next = !BalgramConfig.isAyuGhostEnabled()
                BalgramConfig.setAyuGhostEnabled(next)
                Toast.makeText(
                    context,
                    if (next) "Режим призрака включён" else "Режим призрака выключен",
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
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Внешний вид"))
        val appearanceCard = BalgramSettingsUi.createCard(context)
        appearanceCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Оформление и шрифты",
                subtitle = "Стиль, тема, акцент, шрифты, настройки TG",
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
                title = "Список чатов и папки",
                subtitle = "Шапка, строки, разделители, папки, аватарки",
                iconRes = R.drawable.msg_discussion,
                iconTint = 0xFF0EA5E9.toInt(),
                showDivider = true
            ) { presentFragment(InterfaceTweaksActivity()) }
        )
        appearanceCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Элементы интерфейса",
                subtitle = "Док-панель, меню, скрытие элементов, AI и Premium",
                iconRes = R.drawable.msg_customize,
                iconTint = 0xFF14B8A6.toInt(),
                showDivider = true
            ) { presentFragment(InterfaceElementsSettingsActivity()) }
        )
        appearanceCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Анимации и производительность",
                subtitle = "Переходы, скорость, скругления, класс устройства",
                value = PureGraphicsHelper.perfClassShortCode(SharedConfig.getDevicePerformanceClass()),
                valueColor = accent,
                iconRes = R.drawable.msg_speed,
                iconTint = 0xFFF59E0B.toInt(),
                showDivider = false
            ) { presentFragment(AnimationsPerformanceActivity()) }
        )
        BalgramSettingsUi.addCardWithEdges(container, appearanceCard)

        // 2. Чаты и медиа
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Чаты и медиа"))
        val chatsCard = BalgramSettingsUi.createCard(context)
        chatsCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Сообщения и ввод",
                subtitle = "Фон ввода, меню, жесты, выделение >100, стикеры",
                iconRes = R.drawable.msg_message,
                iconTint = 0xFF0EA5E9.toInt(),
                showDivider = true
            ) { presentFragment(ChatsSettingsActivity()) }
        )
        chatsCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Медиа и камера",
                subtitle = "Фото HD, видео, кружки",
                iconRes = R.drawable.msg_camera,
                iconTint = 0xFFEC4899.toInt(),
                showDivider = true
            ) { presentFragment(MediaCameraSettingsActivity()) }
        )
        chatsCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = com.balgram.pure.i18n.BalgramLocale.tr("Плеер и музыка", "Player & Music"),
                subtitle = com.balgram.pure.i18n.BalgramLocale.tr(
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
                title = "Управление чатами",
                subtitle = "Локальные закрепы, фильтры, архив",
                iconRes = R.drawable.msg_folders,
                iconTint = 0xFF14B8A6.toInt(),
                showDivider = false
            ) { presentFragment(ChatManagementSettingsActivity()) }
        )
        BalgramSettingsUi.addCardWithEdges(container, chatsCard)

        // 3. Приватность и защита
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Приватность и защита"))
        val privacyCard = BalgramSettingsUi.createCard(context)

        val privacyStatus = when {
            BalgramConfig.isAyuGhostEnabled() -> "Призрак"
            BalgramConfig.isAyuSaveDeleted() || BalgramConfig.isAyuSaveEdited() -> "История"
            else -> "Выкл."
        }
        privacyCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Призрак и история",
                subtitle = "Невидимка, удалённые, правки, номер",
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
                title = "Защита от скама",
                subtitle = if (gidCount > 0) {
                    "Обновлено: ${GidScamBaseManager.formatLastUpdated()}"
                } else {
                    "База @GID_ScamBase"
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
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Основные и возможности"))
        val generalCard = BalgramSettingsUi.createCard(context)
        generalCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Общие",
                subtitle = "Перевод, формат, загрузка, профиль, подтверждения",
                iconRes = R.drawable.msg_settings,
                iconTint = accent,
                showDivider = true
            ) { presentFragment(GeneralSettingsActivity()) }
        )
        val badgeCount = BalgramBadgeManager.getTotalBadgeCount()
        generalCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Значки balGram Pure",
                subtitle = "Галерея и статус реестра",
                value = if (badgeCount > 0) "$badgeCount зап." else "6 типов",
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
                title = "AI-ассистент",
                subtitle = if (aiEnabled) {
                    "${BalgramConfig.getAiPreset().title} · ${BalgramConfig.getAiModel()}"
                } else {
                    "Ответы и пересказ по API"
                },
                value = if (aiEnabled) "Вкл." else "Выкл.",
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
            else -> "Выкл."
        }
        generalCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Локальный Premium",
                subtitle = "Без рекламы, иконки, статусы и UI без ограничений",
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
                title = "Речь (STT и TTS)",
                subtitle = "Расшифровка голосовых/кружков и озвучка текста",
                value = speechStatus,
                valueColor = if (sttOn || ttsOn) accent else textSecondary,
                iconRes = R.drawable.msg_voice_speaker,
                iconTint = 0xFF0EA5E9.toInt(),
                showDivider = false
            ) { presentFragment(SpeechSettingsActivity()) }
        )
        BalgramSettingsUi.addCardWithEdges(container, generalCard)

        // 5. Сеть и система
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Сеть и система"))
        val networkCard = BalgramSettingsUi.createCard(context)
        networkCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Обход блокировок",
                subtitle = "Встроенный прокси и маршруты",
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
                title = "Диагностика и статистика",
                subtitle = "Анонимная телеметрия и журнал сбоев",
                value = if (crashCount > 0) "Логи: $crashCount" else com.balgram.pure.analytics.BalgramAnalyticsManager.getStatusSummary(),
                valueColor = if (crashCount > 0) BalgramSettingsUi.warningColor() else textSecondary,
                iconRes = R.drawable.msg_stats,
                iconTint = 0xFF64748B.toInt(),
                showDivider = true
            ) { presentFragment(DiagnosticsSettingsActivity()) }
        )
        networkCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "О balGram Pure",
                subtitle = "Версия, обновления, поддержка, данные",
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
                "Все модули работают локально. Classic повторяет стоковый Telegram.",
                topDp = 12f,
                bottomDp = 8f
            )
        )
    }
}
