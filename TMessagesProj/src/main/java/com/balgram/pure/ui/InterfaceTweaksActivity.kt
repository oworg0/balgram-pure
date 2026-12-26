package com.balgram.pure.ui

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.config.BalgramConfig.DialogDividerStyle
import com.balgram.pure.config.BalgramConfig.DialogsHeaderTitle
import com.balgram.pure.ui.common.BalgramSettingsUi
import com.balgram.pure.ui.theme.PureDrawableFactory
import com.balgram.pure.ui.theme.PureGraphicsHelper
import com.balgram.pure.ui.theme.PureNicknameBadgeDrawable
import com.balgram.pure.ui.theme.PureThemePalette
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.Components.LayoutHelper

/**
 * "Интерфейс и элементы" settings screen:
 * First 2 sections expanded by default:
 * - Элементы интерфейса (Скрытие элементов / Добавление элементов)
 * - Список чатов и компактность
 * Followed by:
 * - Верхняя панель и заголовок
 * - Вкладки папок
 * - Аватарки и оформление (Скругление секций lives exclusively in Анимации и производительность)
 */
class InterfaceTweaksActivity : BaseFragment() {

    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null

    private var previewAvatar1: TextView? = null
    private var previewAvatar2: TextView? = null
    private var previewAvatarValueText: TextView? = null
    private var previewOuterCard: LinearLayout? = null
    private var previewHeaderContainer: FrameLayout? = null
    private var previewHeaderTitle: TextView? = null
    private var previewHeaderDivider: View? = null

    private var elementsExpanded = true
    private var chatListExpanded = true
    private var headerExpanded = false
    private var foldersExpanded = false
    private var avatarExpanded = false

    private fun countHideActive(): Int {
        var c = 0
        if (BalgramConfig.isHideStoriesPanel()) c++
        if (BalgramConfig.isHideSearchBar()) c++
        if (BalgramConfig.isHideFabButton()) c++
        if (BalgramConfig.isHideMainCameraButton()) c++
        if (BalgramConfig.isHideAllChatsTab()) c++
        if (BalgramConfig.isHideSettingsPromoHelp()) c++
        if (BalgramConfig.isHideGiftButton()) c++
        if (BalgramConfig.isHideChatCallButton()) c++
        return c
    }

    private fun countAddActive(): Int {
        var c = 0
        if (BalgramConfig.isAddQuickBalgramButton()) c++
        if (BalgramConfig.isAddScrollToFirstButton()) c++
        if (BalgramConfig.getShowIdAndDcMode() != BalgramConfig.ID_DC_OFF) c++
        if (BalgramConfig.isAddThemeToggleButton()) c++
        return c
    }

    private fun idDcLabel(mode: Int): String = when (mode) {
        BalgramConfig.ID_DC_TELEGRAM_API -> "Telegram API"
        BalgramConfig.ID_DC_BOT_API -> "Bot API"
        else -> "Выкл."
    }

    override fun onResume() {
        super.onResume()
        parentActivity?.let { rebuildUi(it) }
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle("Интерфейс и элементы")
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

    private fun notifyAndRebuild(context: Context, fullRebuild: Boolean = true) {
        PureGraphicsHelper.notifyUiReload(false)
        if (fullRebuild) {
            rebuildUi(context)
        } else {
            refreshAvatarPreviewOnly(BalgramConfig.getAvatarRadiusPercent())
        }
    }

    private fun rebuildUi(context: Context) {
        val container = contentLayout ?: return
        container.removeAllViews()
        BalgramSettingsUi.refreshScaffold(rootScroll, actionBar)

        val accent = BalgramSettingsUi.accentColor()

        // Live chat row preview
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Предпросмотр списка", topDp = 10f))
        BalgramSettingsUi.addCardWithEdges(container, buildChatRowPreview(context), bottomDp = 2f)

        // Accordion 1 (expanded): Элементы интерфейса (Скрытие / Добавление)
        val elementsCard = BalgramSettingsUi.createCollapsibleCard(
            context = context,
            title = "Элементы интерфейса",
            subtitle = "Скрыто: ${countHideActive()}/8 · Добавлено: ${countAddActive()}/4",
            expandedInitial = elementsExpanded,
            onToggle = { elementsExpanded = it }
        ) { body ->
            body.addView(TextView(context).apply {
                text = "Скрытие элементов"
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
                typeface = AndroidUtilities.bold()
                setTextColor(accent)
                setPadding(
                    AndroidUtilities.dp(16f),
                    AndroidUtilities.dp(11f),
                    AndroidUtilities.dp(16f),
                    AndroidUtilities.dp(4f)
                )
            })
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Скрыть панель историй (Stories)",
                    subtitle = "В списке чатов",
                    checked = BalgramConfig.isHideStoriesPanel(),
                    showDivider = true
                ) {
                    BalgramConfig.setHideStoriesPanel(it)
                    PureGraphicsHelper.notifyUiReload(false)
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Скрыть строку поиска",
                    subtitle = "Оставляет поиск по иконке лупы",
                    checked = BalgramConfig.isHideSearchBar(),
                    showDivider = true
                ) {
                    BalgramConfig.setHideSearchBar(it)
                    PureGraphicsHelper.notifyUiReload(false)
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Скрыть плавающую кнопку (FAB)",
                    checked = BalgramConfig.isHideFabButton(),
                    showDivider = true
                ) {
                    BalgramConfig.setHideFabButton(it)
                    PureGraphicsHelper.notifyUiReload(false)
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Скрыть кнопку камеры",
                    subtitle = "На главном экране",
                    checked = BalgramConfig.isHideMainCameraButton(),
                    showDivider = true
                ) {
                    BalgramConfig.setHideMainCameraButton(it)
                    PureGraphicsHelper.notifyUiReload(false)
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Скрыть вкладку «Все чаты»",
                    subtitle = "При наличии папок",
                    checked = BalgramConfig.isHideAllChatsTab(),
                    showDivider = true
                ) {
                    BalgramConfig.setHideAllChatsTab(it)
                    PureGraphicsHelper.notifyUiReload(false)
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Скрыть помощь и промо в настройках",
                    subtitle = "Premium, Бизнес, Подарок, Помощь, FAQ, Возможности",
                    checked = BalgramConfig.isHideSettingsPromoHelp(),
                    showDivider = true
                ) {
                    BalgramConfig.setHideSettingsPromoHelp(it)
                    PureGraphicsHelper.notifyUiReload(false)
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Скрыть кнопку «Подарок»",
                    subtitle = "В поле ввода чата и в профилях",
                    checked = BalgramConfig.isHideGiftButton(),
                    showDivider = true
                ) {
                    BalgramConfig.setHideGiftButton(it)
                    PureGraphicsHelper.notifyUiReload(false)
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Скрыть кнопку звонка в шапке чата",
                    subtitle = "Защита от случайных нажатий",
                    checked = BalgramConfig.isHideChatCallButton(),
                    showDivider = false
                ) {
                    BalgramConfig.setHideChatCallButton(it)
                    PureGraphicsHelper.notifyUiReload(false)
                }
            )

            body.addView(BalgramSettingsUi.createDivider(context, 0f))
            body.addView(View(context).apply {
                setBackgroundColor(PureThemePalette.withAlpha(BalgramSettingsUi.screenBackgroundColor(), 0xB8))
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, AndroidUtilities.dp(8f)))
            body.addView(BalgramSettingsUi.createDivider(context, 0f))

            body.addView(TextView(context).apply {
                text = "Добавление элементов"
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
                typeface = AndroidUtilities.bold()
                setTextColor(accent)
                setPadding(
                    AndroidUtilities.dp(16f),
                    AndroidUtilities.dp(11f),
                    AndroidUtilities.dp(16f),
                    AndroidUtilities.dp(4f)
                )
            })
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Быстрый переход в balGram Pure",
                    subtitle = "Иконка в шапке списка чатов",
                    checked = BalgramConfig.isAddQuickBalgramButton(),
                    showDivider = true
                ) {
                    BalgramConfig.setAddQuickBalgramButton(it)
                    PureGraphicsHelper.notifyUiReload(false)
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Кнопка «К первому сообщению»",
                    subtitle = "В меню шапки чата",
                    checked = BalgramConfig.isAddScrollToFirstButton(),
                    showDivider = true
                ) {
                    BalgramConfig.setAddScrollToFirstButton(it)
                    PureGraphicsHelper.notifyUiReload(false)
                }
            )
            val idDcMode = BalgramConfig.getShowIdAndDcMode()
            val idDcOn = idDcMode != BalgramConfig.ID_DC_OFF
            lateinit var idDcExtras: LinearLayout
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Показ ID и DC в профиле",
                    checked = idDcOn,
                    showDivider = true
                ) { on ->
                    BalgramConfig.setShowIdAndDcMode(
                        if (on) BalgramConfig.ID_DC_TELEGRAM_API else BalgramConfig.ID_DC_OFF
                    )
                    BalgramSettingsUi.setSectionEnabled(idDcExtras, on)
                    PureGraphicsHelper.notifyUiReload(false)
                }
            )
            idDcExtras = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
            idDcExtras.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = "Формат ID и DC",
                    value = idDcLabel(idDcMode),
                    valueColor = accent,
                    showDivider = true
                ) {
                    val labels = arrayOf("Telegram API", "Bot API")
                    val cur = if (BalgramConfig.getShowIdAndDcMode() == BalgramConfig.ID_DC_BOT_API) 1 else 0
                    BalgramSettingsUi.showSingleChoiceDialog(context, "Формат ID и DC", labels, cur) { which ->
                        BalgramConfig.setShowIdAndDcMode(
                            if (which == 1) BalgramConfig.ID_DC_BOT_API else BalgramConfig.ID_DC_TELEGRAM_API
                        )
                        rebuildUi(context)
                    }
                }
            )
            idDcExtras.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Быстрое копирование ID",
                    subtitle = "Копировать только ID нажатием по строке в профиле",
                    checked = BalgramConfig.isFastCopyIdInProfile(),
                    showDivider = true
                ) {
                    BalgramConfig.setFastCopyIdInProfile(it)
                }
            )
            BalgramSettingsUi.setSectionEnabled(idDcExtras, idDcOn)
            body.addView(idDcExtras)

            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Кнопка переключения темы",
                    subtitle = "В шапке списка чатов (и в боковом меню)",
                    checked = BalgramConfig.isAddThemeToggleButton(),
                    showDivider = false
                ) {
                    BalgramConfig.setAddThemeToggleButton(it)
                    PureGraphicsHelper.notifyUiReload(false)
                }
            )
        }
        BalgramSettingsUi.addCardWithEdges(container, elementsCard, topDp = 12f)

        // Accordion 2 (expanded): Список чатов и компактность
        val chatListSummary = buildString {
            append(if (BalgramConfig.isCompactChatList()) "Компактный" else "Обычный")
            append(" · ")
            append(BalgramConfig.getDialogDividerStyle().title)
        }
        val listCard = BalgramSettingsUi.createCollapsibleCard(
            context = context,
            title = "Список чатов и компактность",
            subtitle = chatListSummary,
            expandedInitial = chatListExpanded,
            onToggle = { chatListExpanded = it }
        ) { body ->
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Компактный список чатов",
                    checked = BalgramConfig.isCompactChatList(),
                    showDivider = true
                ) {
                    BalgramConfig.setCompactChatList(it)
                    notifyAndRebuild(context)
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Мини-аватарки в группах",
                    checked = BalgramConfig.isMiniSenderAvatars(),
                    showDivider = true
                ) { BalgramConfig.setMiniSenderAvatars(it) }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Минималистичные бейджи",
                    subtitle = "Verified, Bot, Scam, Fake, GiD",
                    checked = BalgramConfig.isMinimalBadgesEnabled(),
                    showDivider = false
                ) {
                    BalgramConfig.setMinimalBadgesEnabled(it)
                    notifyAndRebuild(context)
                }
            )

            // Distinct visual separation for standalone "Линия после закреплённых" switch
            body.addView(BalgramSettingsUi.createDivider(context, 0f))
            body.addView(View(context).apply {
                setBackgroundColor(PureThemePalette.withAlpha(BalgramSettingsUi.screenBackgroundColor(), 0xB8))
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, AndroidUtilities.dp(8f)))
            body.addView(BalgramSettingsUi.createDivider(context, 0f))

            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Линия после закреплённых",
                    subtitle = "Отделяет закреплённые чаты от остальных",
                    checked = BalgramConfig.isPinnedChatsSeparatorEnabled(),
                    showDivider = false
                ) {
                    BalgramConfig.setPinnedChatsSeparatorEnabled(it)
                    notifyAndRebuild(context)
                }
            )

            // Dedicated subsection header separating radio group from the toggle above
            body.addView(BalgramSettingsUi.createDivider(context, 0f))
            body.addView(View(context).apply {
                setBackgroundColor(PureThemePalette.withAlpha(BalgramSettingsUi.screenBackgroundColor(), 0xB8))
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, AndroidUtilities.dp(8f)))
            body.addView(BalgramSettingsUi.createDivider(context, 0f))

            body.addView(TextView(context).apply {
                text = "Разделители чатов"
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
                typeface = AndroidUtilities.bold()
                setTextColor(accent)
                setPadding(
                    AndroidUtilities.dp(16f),
                    AndroidUtilities.dp(11f),
                    AndroidUtilities.dp(16f),
                    AndroidUtilities.dp(4f)
                )
            })
            val currentDivider = BalgramConfig.getDialogDividerStyle()
            DialogDividerStyle.values().forEachIndexed { idx, style ->
                body.addView(
                    BalgramSettingsUi.createRadioRow(
                        context = context,
                        title = style.title,
                        subtitle = if (style == DialogDividerStyle.SPACING) "Карточки с отступом" else null,
                        selected = style == currentDivider,
                        accent = accent,
                        showDivider = idx < DialogDividerStyle.values().lastIndex
                    ) {
                        if (BalgramConfig.getDialogDividerStyle() != style) {
                            BalgramConfig.setDialogDividerStyle(style)
                            notifyAndRebuild(context)
                        }
                    }
                )
            }
        }
        BalgramSettingsUi.addCardWithEdges(container, listCard, topDp = 10f)

        // Accordion 3: Верхняя панель и заголовок
        val headerCard = BalgramSettingsUi.createCollapsibleCard(
            context = context,
            title = "Верхняя панель и заголовок",
            subtitle = BalgramConfig.getDialogsHeaderTitle().title,
            expandedInitial = headerExpanded,
            onToggle = { headerExpanded = it }
        ) { body ->
            val currentHeader = BalgramConfig.getDialogsHeaderTitle()
            DialogsHeaderTitle.values().forEachIndexed { idx, option ->
                body.addView(
                    BalgramSettingsUi.createRadioRow(
                        context = context,
                        title = option.title,
                        selected = option == currentHeader,
                        accent = accent,
                        showDivider = true
                    ) {
                        if (BalgramConfig.getDialogsHeaderTitle() != option) {
                            BalgramConfig.setDialogsHeaderTitle(option)
                            notifyAndRebuild(context)
                        }
                    }
                )
            }
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Заголовок по центру",
                    checked = BalgramConfig.isCenterTitle(),
                    showDivider = true
                ) {
                    BalgramConfig.setCenterTitle(it)
                    refreshHeaderPreviewOnly()
                    PureGraphicsHelper.notifyUiReload(false)
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Размытие шапки и блик",
                    checked = BalgramConfig.isGlassStrokeHeaderBlur(),
                    showDivider = false
                ) {
                    BalgramConfig.setGlassStrokeHeaderBlur(it)
                    refreshHeaderPreviewOnly()
                    PureGraphicsHelper.notifyUiReload(false)
                }
            )
        }
        BalgramSettingsUi.addCardWithEdges(container, headerCard, topDp = 10f)

        // Accordion 4: Вкладки папок
        val curFolderStyle = BalgramConfig.getFolderTitlesStyle()
        val folderSummary = when (curFolderStyle) {
            BalgramConfig.FOLDER_TITLES_TEXT_ONLY -> "Только текст"
            BalgramConfig.FOLDER_TITLES_ICON_ONLY -> "Только иконки"
            else -> "Иконки и текст"
        }
        val foldersCard = BalgramSettingsUi.createCollapsibleCard(
            context = context,
            title = "Вкладки папок",
            subtitle = folderSummary,
            expandedInitial = foldersExpanded,
            onToggle = { foldersExpanded = it }
        ) { body ->
            body.addView(buildFoldersPreview(context))
            body.addView(BalgramSettingsUi.createDivider(context, 0f))

            val folderStyleRow = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(12f), AndroidUtilities.dp(16f), AndroidUtilities.dp(12f))
            }
            listOf(
                BalgramConfig.FOLDER_TITLES_ICON_AND_TEXT to "Всё",
                BalgramConfig.FOLDER_TITLES_TEXT_ONLY to "Текст",
                BalgramConfig.FOLDER_TITLES_ICON_ONLY to "Иконки"
            ).forEachIndexed { idx, (styleId, label) ->
                folderStyleRow.addView(
                    BalgramSettingsUi.createQuickChip(
                        context = context,
                        label = label,
                        active = curFolderStyle == styleId,
                        activeAccent = accent
                    ) {
                        BalgramConfig.setFolderTitlesStyle(styleId)
                        rebuildUi(context)
                    },
                    LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                        if (idx > 0) leftMargin = AndroidUtilities.dp(8f)
                    }
                )
            }
            body.addView(folderStyleRow)
            body.addView(BalgramSettingsUi.createDivider(context, 16f))
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Скрыть вкладку «Все чаты»",
                    subtitle = "При наличии папок",
                    checked = BalgramConfig.isHideAllChatsTab(),
                    showDivider = true
                ) {
                    BalgramConfig.setHideAllChatsTab(it)
                    notifyAndRebuild(context, fullRebuild = false)
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Счётчики непрочитанных",
                    checked = BalgramConfig.isShowFolderCounters(),
                    showDivider = false
                ) {
                    BalgramConfig.setShowFolderCounters(it)
                    rebuildUi(context)
                }
            )
        }
        BalgramSettingsUi.addCardWithEdges(container, foldersCard, topDp = 10f)

        // Accordion 5: Аватарки и чаты (скругление секций перенесено в «Анимации и производительность»)
        val avatarPct = BalgramConfig.getAvatarRadiusPercent()
        val avatarCard = BalgramSettingsUi.createCollapsibleCard(
            context = context,
            title = "Аватарки и оформление",
            subtitle = "Аватарки: ${formatAvatarRadiusLabel(avatarPct)}",
            expandedInitial = avatarExpanded,
            onToggle = { avatarExpanded = it }
        ) { body ->
            val (avatarRow, avatarValueView) = BalgramSettingsUi.createSliderRow(
                context = context,
                title = "Скругление аватарок",
                valueText = formatAvatarRadiusLabel(avatarPct),
                min = 0,
                max = 100,
                current = avatarPct,
                accent = accent,
                onStopTracking = { PureGraphicsHelper.notifyUiReload(false) }
            ) { v ->
                previewAvatarValueText?.text = formatAvatarRadiusLabel(v)
                BalgramConfig.setAvatarRadiusPercent(v)
                refreshAvatarPreviewOnly(v)
            }
            previewAvatarValueText = avatarValueView
            body.addView(avatarRow)
            body.addView(BalgramSettingsUi.createDivider(context, 16f))

            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Системные эмодзи",
                    checked = BalgramConfig.isSystemEmoji(),
                    showDivider = true
                ) { BalgramConfig.setSystemEmoji(it) }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Разные темы в чатах",
                    checked = BalgramConfig.isPerChatThemes(),
                    showDivider = false
                ) { BalgramConfig.setPerChatThemes(it) }
            )
        }
        BalgramSettingsUi.addCardWithEdges(container, avatarCard, topDp = 10f)

        // Apply button
        val m = BalgramSettingsUi.sideMarginPx()
        val applyBtn = BalgramSettingsUi.createPrimaryButton(
            context = context,
            label = "Применить к списку чатов"
        ) {
            PureGraphicsHelper.notifyUiReload(rebuildAll = true)
            Toast.makeText(context, "Настройки списка применены", Toast.LENGTH_SHORT).show()
        }
        container.addView(applyBtn, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            setMargins(m, AndroidUtilities.dp(18f), m, AndroidUtilities.dp(6f))
        })
    }

    private fun buildChatRowPreview(context: Context): LinearLayout {
        val isDark = BalgramSettingsUi.isDark()
        val accent = BalgramSettingsUi.accentColor()
        val onAccent = BalgramSettingsUi.onAccentColor(accent)
        val textPrimary = BalgramSettingsUi.textPrimary()
        val textSecondary = BalgramSettingsUi.textSecondary()
        val minimalBadges = BalgramConfig.isMinimalBadgesEnabled()
        val compact = BalgramConfig.isCompactChatList()
        val divStyle = BalgramConfig.getDialogDividerStyle()
        val pinnedSep = BalgramConfig.isPinnedChatsSeparatorEnabled()
        val avatarPct = BalgramConfig.getAvatarRadiusPercent()
        val secRadius = if (BalgramSettingsUi.isOldClassic()) 0f else BalgramConfig.getSectionCornerRadiusDp().toFloat()

        val outer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val bg = if (divStyle == DialogDividerStyle.SPACING) {
                BalgramSettingsUi.screenBackgroundColor()
            } else {
                BalgramSettingsUi.cardBackgroundColor()
            }
            background = if (BalgramSettingsUi.isOldClassic()) {
                PureDrawableFactory.createRoundedRect(bg, 0f)
            } else {
                PureDrawableFactory.createCard(bg, secRadius)
            }
            if (divStyle == DialogDividerStyle.SPACING) {
                setPadding(AndroidUtilities.dp(6f), AndroidUtilities.dp(6f), AndroidUtilities.dp(6f), AndroidUtilities.dp(6f))
            }
            if (!BalgramSettingsUi.isOldClassic()) {
                clipToOutline = true
            }
        }
        previewOuterCard = outer

        // Compact live mini-header (ActionBar) reflecting "Верхняя панель и заголовок"
        val miniHeader = buildMiniHeaderPreview(context, divStyle == DialogDividerStyle.SPACING, secRadius)
        outer.addView(miniHeader)
        val headerDivider = BalgramSettingsUi.createDivider(context, 0f)
        previewHeaderDivider = headerDivider
        outer.addView(headerDivider)
        if (divStyle == DialogDividerStyle.SPACING) {
            outer.addView(View(context), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, AndroidUtilities.dp(6f)))
        }
        refreshHeaderPreviewOnly()

        val avatarSizeDp = if (compact) 42f else 48f
        val avatarRadiusDp = PureGraphicsHelper.resolveAvatarRadiusDp(avatarSizeDp, avatarPct)
        val rowPadV = if (compact) 7f else 11f

        val row1 = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(rowPadV), AndroidUtilities.dp(16f), AndroidUtilities.dp(rowPadV))
            if (divStyle == DialogDividerStyle.SPACING) {
                background = PureDrawableFactory.createRoundedRect(BalgramSettingsUi.cardBackgroundColor(), secRadius.coerceAtMost(18f))
            }
        }
        val av1 = TextView(context).apply {
            text = "К"
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f)
            typeface = AndroidUtilities.bold()
            setTextColor(onAccent)
            gravity = Gravity.CENTER
            background = PureDrawableFactory.createRoundedRect(accent, avatarRadiusDp)
        }
        previewAvatar1 = av1
        row1.addView(av1, LinearLayout.LayoutParams(AndroidUtilities.dp(avatarSizeDp), AndroidUtilities.dp(avatarSizeDp)).apply {
            rightMargin = AndroidUtilities.dp(12f)
        })
        val col1 = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        val top1 = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val name1Row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        name1Row.addView(TextView(context).apply {
            text = "Канал обновлений"
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, if (compact) 15f else 16f)
            typeface = AndroidUtilities.bold()
            setTextColor(textPrimary)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        })
        if (minimalBadges) {
            name1Row.addView(createMinimalBadgePreviewIcon(context, PureNicknameBadgeDrawable.Type.VERIFIED))
        } else {
            name1Row.addView(
                BalgramSettingsUi.createTag(context, "✓", accent, onAccent).apply {
                    setTextSize(TypedValue.COMPLEX_UNIT_DIP, 10f)
                    setPadding(AndroidUtilities.dp(5f), AndroidUtilities.dp(1f), AndroidUtilities.dp(5f), AndroidUtilities.dp(1f))
                },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    leftMargin = AndroidUtilities.dp(6f)
                }
            )
        }
        top1.addView(name1Row, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        top1.addView(TextView(context).apply {
            text = "12:48"
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
            setTextColor(textSecondary)
        })
        col1.addView(top1)
        val bot1 = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        bot1.addView(TextView(context).apply {
            text = "Обновлённый вид списка чатов"
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, if (compact) 13f else 14f)
            setTextColor(textSecondary)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        bot1.addView(createPreviewBadge(context, "@", accent, onAccent))
        bot1.addView(createPreviewBadge(context, "14", accent, onAccent))
        col1.addView(bot1, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = AndroidUtilities.dp(2f)
        })
        row1.addView(col1, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        outer.addView(row1)

        when {
            pinnedSep -> {
                val sep = View(context).apply {
                    background = PureDrawableFactory.createPill(PureThemePalette.withAlpha(accent, if (isDark) 0x58 else 0x40), 2f)
                }
                outer.addView(sep, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, AndroidUtilities.dp(2f)).apply {
                    leftMargin = AndroidUtilities.dp(if (divStyle == DialogDividerStyle.SPACING) 10f else 16f)
                    rightMargin = AndroidUtilities.dp(if (divStyle == DialogDividerStyle.SPACING) 10f else 16f)
                    topMargin = AndroidUtilities.dp(if (divStyle == DialogDividerStyle.SPACING) 4f else 0f)
                    bottomMargin = AndroidUtilities.dp(if (divStyle == DialogDividerStyle.SPACING) 4f else 0f)
                })
            }
            divStyle == DialogDividerStyle.SPACING -> {
                outer.addView(View(context), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, AndroidUtilities.dp(6f)))
            }
            divStyle == DialogDividerStyle.THIN_LINE || (divStyle == DialogDividerStyle.DEFAULT && !BalgramSettingsUi.isPill()) -> {
                outer.addView(BalgramSettingsUi.createDivider(context, if (compact) 70f else 76f))
            }
        }

        val row2 = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(rowPadV), AndroidUtilities.dp(16f), AndroidUtilities.dp(rowPadV))
            if (divStyle == DialogDividerStyle.SPACING) {
                background = PureDrawableFactory.createRoundedRect(BalgramSettingsUi.cardBackgroundColor(), secRadius.coerceAtMost(18f))
            }
        }
        val av2Color = if (isDark) 0xFF334155.toInt() else 0xFF64748B.toInt()
        val av2 = TextView(context).apply {
            text = "Б"
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f)
            typeface = AndroidUtilities.bold()
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = PureDrawableFactory.createRoundedRect(av2Color, avatarRadiusDp)
        }
        previewAvatar2 = av2
        row2.addView(av2, LinearLayout.LayoutParams(AndroidUtilities.dp(avatarSizeDp), AndroidUtilities.dp(avatarSizeDp)).apply {
            rightMargin = AndroidUtilities.dp(12f)
        })
        val col2 = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        val top2 = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val nameRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        nameRow.addView(TextView(context).apply {
            text = "Рабочий чат"
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, if (compact) 15f else 16f)
            typeface = AndroidUtilities.bold()
            setTextColor(textPrimary)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        })
        if (minimalBadges) {
            nameRow.addView(createMinimalBadgePreviewIcon(context, PureNicknameBadgeDrawable.Type.BOT))
            nameRow.addView(createMinimalBadgePreviewIcon(context, PureNicknameBadgeDrawable.Type.SCAM))
            nameRow.addView(createMinimalBadgePreviewIcon(context, PureNicknameBadgeDrawable.Type.FAKE))
            nameRow.addView(createMinimalBadgePreviewIcon(context, PureNicknameBadgeDrawable.Type.GID))
        } else {
            nameRow.addView(
                BalgramSettingsUi.createTag(
                    context,
                    "SCAM",
                    PureThemePalette.withAlpha(BalgramSettingsUi.dangerColor(), if (isDark) 0x2E else 0x1A),
                    BalgramSettingsUi.dangerColor()
                ).apply {
                    setTextSize(TypedValue.COMPLEX_UNIT_DIP, 9.5f)
                    setPadding(AndroidUtilities.dp(5f), AndroidUtilities.dp(1.5f), AndroidUtilities.dp(5f), AndroidUtilities.dp(1.5f))
                },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    leftMargin = AndroidUtilities.dp(6f)
                }
            )
            nameRow.addView(
                BalgramSettingsUi.createTag(
                    context,
                    "GID",
                    PureThemePalette.withAlpha(BalgramSettingsUi.dangerColor(), if (isDark) 0x2E else 0x1A),
                    BalgramSettingsUi.dangerColor()
                ).apply {
                    setTextSize(TypedValue.COMPLEX_UNIT_DIP, 9.5f)
                    setPadding(AndroidUtilities.dp(5f), AndroidUtilities.dp(1.5f), AndroidUtilities.dp(5f), AndroidUtilities.dp(1.5f))
                },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    leftMargin = AndroidUtilities.dp(4f)
                }
            )
        }
        top2.addView(nameRow, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        top2.addView(TextView(context).apply {
            text = "вчера"
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
            setTextColor(textSecondary)
        })
        col2.addView(top2)
        val bot2 = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        bot2.addView(TextView(context).apply {
            text = "Уведомления отключены"
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, if (compact) 13f else 14f)
            setTextColor(textSecondary)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val mutedBg = if (isDark) 0xFF3F3F46.toInt() else 0xFFD1D5DB.toInt()
        bot2.addView(createPreviewBadge(context, "3", mutedBg, Color.WHITE))
        col2.addView(bot2, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = AndroidUtilities.dp(2f)
        })
        row2.addView(col2, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        outer.addView(row2)
        return outer
    }

    private fun createMinimalBadgePreviewIcon(
        context: Context,
        type: PureNicknameBadgeDrawable.Type
    ): ImageView {
        val size = AndroidUtilities.dp(15f)
        return ImageView(context).apply {
            setImageDrawable(PureNicknameBadgeDrawable.create(type, sizeDp = 15f))
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            layoutParams = LinearLayout.LayoutParams(size, size).apply {
                leftMargin = AndroidUtilities.dp(5f)
            }
        }
    }

    private fun createPreviewBadge(
        context: Context,
        label: String,
        bgColor: Int,
        fgColor: Int
    ): TextView {
        return TextView(context).apply {
            text = label
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f)
            typeface = AndroidUtilities.bold()
            setTextColor(fgColor)
            gravity = Gravity.CENTER
            background = PureDrawableFactory.createRoundedRect(bgColor, 11f)
            setPadding(AndroidUtilities.dp(7f), AndroidUtilities.dp(2.5f), AndroidUtilities.dp(7f), AndroidUtilities.dp(2.5f))
            minWidth = AndroidUtilities.dp(22f)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                leftMargin = AndroidUtilities.dp(4f)
            }
        }
    }

    private fun buildFoldersPreview(context: Context): LinearLayout {
        val accent = BalgramSettingsUi.accentColor()
        val onAccent = BalgramSettingsUi.onAccentColor(accent)
        val style = BalgramConfig.getFolderTitlesStyle()
        val showCounters = BalgramConfig.isShowFolderCounters()

        val outer = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(AndroidUtilities.dp(12f), AndroidUtilities.dp(12f), AndroidUtilities.dp(12f), AndroidUtilities.dp(12f))
        }

        val tabs = listOf(
            Triple(R.drawable.msg_discussion, "Все", "12"),
            Triple(R.drawable.msg_contacts, "Личные", "3"),
            Triple(R.drawable.msg_channel, "Каналы", "")
        )
        tabs.forEachIndexed { idx, (iconRes, label, count) ->
            val selected = idx == 0
            val tab = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                val bg = if (selected) {
                    PureThemePalette.withAlpha(accent, if (BalgramSettingsUi.isDark()) 0x2E else 0x1A)
                } else {
                    Color.TRANSPARENT
                }
                background = PureDrawableFactory.createPill(bg, 14f)
                setPadding(AndroidUtilities.dp(8f), AndroidUtilities.dp(7f), AndroidUtilities.dp(8f), AndroidUtilities.dp(7f))
            }
            val fg = if (selected) accent else BalgramSettingsUi.textSecondary()
            if (style == BalgramConfig.FOLDER_TITLES_ICON_AND_TEXT || style == BalgramConfig.FOLDER_TITLES_ICON_ONLY) {
                tab.addView(ImageView(context).apply {
                    setImageResource(iconRes)
                    scaleType = ImageView.ScaleType.CENTER_INSIDE
                    setColorFilter(fg)
                }, LinearLayout.LayoutParams(AndroidUtilities.dp(16f), AndroidUtilities.dp(16f)))
            }
            if (style == BalgramConfig.FOLDER_TITLES_ICON_AND_TEXT || style == BalgramConfig.FOLDER_TITLES_TEXT_ONLY) {
                tab.addView(TextView(context).apply {
                    text = label
                    setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
                    typeface = AndroidUtilities.bold()
                    setTextColor(fg)
                    maxLines = 1
                }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    if (style == BalgramConfig.FOLDER_TITLES_ICON_AND_TEXT) leftMargin = AndroidUtilities.dp(5f)
                })
            }
            if (showCounters && count.isNotEmpty()) {
                tab.addView(
                    BalgramSettingsUi.createTag(
                        context,
                        count,
                        if (selected) accent else BalgramSettingsUi.neutralDotColor(),
                        if (selected) onAccent else Color.WHITE
                    ).apply {
                        setTextSize(TypedValue.COMPLEX_UNIT_DIP, 10f)
                        setPadding(AndroidUtilities.dp(5f), AndroidUtilities.dp(1.5f), AndroidUtilities.dp(5f), AndroidUtilities.dp(1.5f))
                    },
                    LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                        leftMargin = AndroidUtilities.dp(5f)
                    }
                )
            }
            outer.addView(tab, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                if (idx > 0) leftMargin = AndroidUtilities.dp(4f)
            })
        }
        return outer
    }

    private fun buildMiniHeaderPreview(
        context: Context,
        spacingMode: Boolean,
        secRadius: Float
    ): FrameLayout {
        val textPrimary = BalgramSettingsUi.textPrimary()
        val textSecondary = BalgramSettingsUi.textSecondary()

        val header = FrameLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                AndroidUtilities.dp(46f)
            )
            if (spacingMode) {
                clipToOutline = true
            }
        }
        previewHeaderContainer = header

        // Clean 3-line menu icon
        val menuIcon = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            for (i in 0 until 3) {
                addView(View(context).apply {
                    background = PureDrawableFactory.createPill(textPrimary, 1f)
                }, LinearLayout.LayoutParams(AndroidUtilities.dp(16f), AndroidUtilities.dpf2(1.8f).toInt().coerceAtLeast(2)).apply {
                    if (i > 0) topMargin = AndroidUtilities.dp(3.5f)
                })
            }
        }
        header.addView(menuIcon, FrameLayout.LayoutParams(
            AndroidUtilities.dp(32f),
            AndroidUtilities.dp(32f),
            Gravity.START or Gravity.CENTER_VERTICAL
        ).apply { leftMargin = AndroidUtilities.dp(10f) })

        val titleTv = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16.5f)
            typeface = AndroidUtilities.bold()
            setTextColor(textPrimary)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        previewHeaderTitle = titleTv
        header.addView(titleTv, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ))

        val searchIcon = ImageView(context).apply {
            setImageResource(R.drawable.msg_search)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setColorFilter(textSecondary)
        }
        header.addView(searchIcon, FrameLayout.LayoutParams(
            AndroidUtilities.dp(20f),
            AndroidUtilities.dp(20f),
            Gravity.END or Gravity.CENTER_VERTICAL
        ).apply { rightMargin = AndroidUtilities.dp(14f) })

        return header
    }

    private fun refreshHeaderPreviewOnly() {
        val header = previewHeaderContainer ?: return
        val titleTv = previewHeaderTitle ?: return
        val divider = previewHeaderDivider

        val titleText = PureGraphicsHelper.resolveDialogsHeaderTitle(currentAccount) ?: "Telegram"
        titleTv.text = titleText

        val centered = BalgramConfig.isCenterTitle()
        val lp = titleTv.layoutParams as? FrameLayout.LayoutParams
        if (lp != null) {
            if (centered) {
                lp.gravity = Gravity.CENTER
                lp.leftMargin = AndroidUtilities.dp(48f)
                lp.rightMargin = AndroidUtilities.dp(48f)
            } else {
                lp.gravity = Gravity.START or Gravity.CENTER_VERTICAL
                lp.leftMargin = AndroidUtilities.dp(50f)
                lp.rightMargin = AndroidUtilities.dp(44f)
            }
            titleTv.layoutParams = lp
        }

        val isDark = BalgramSettingsUi.isDark()
        val glassBlur = BalgramConfig.isGlassStrokeHeaderBlur()
        val spacingMode = BalgramConfig.getDialogDividerStyle() == DialogDividerStyle.SPACING
        val cornerR = if (spacingMode && !BalgramSettingsUi.isOldClassic()) {
            AndroidUtilities.dpf2(BalgramConfig.getSectionCornerRadiusDp().toFloat().coerceAtMost(18f))
        } else 0f

        val baseSurface = BalgramSettingsUi.cardBackgroundColor()
        if (glassBlur) {
            val tintedBg = PureThemePalette.mix(
                baseSurface,
                if (isDark) Color.WHITE else BalgramSettingsUi.accentColor(),
                if (isDark) 0.12f else 0.08f
            )
            val fill = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(
                    PureThemePalette.withAlpha(tintedBg, if (isDark) 0xD8 else 0xEC),
                    PureThemePalette.withAlpha(baseSurface, if (isDark) 0xB8 else 0xDC)
                )
            ).apply { cornerRadius = cornerR }

            val sheen = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(
                    PureThemePalette.withAlpha(Color.WHITE, if (isDark) 0x26 else 0x70),
                    Color.TRANSPARENT
                )
            ).apply {
                cornerRadius = cornerR
                setStroke(
                    AndroidUtilities.dp(1f),
                    PureThemePalette.withAlpha(if (isDark) Color.WHITE else Color.BLACK, if (isDark) 0x28 else 0x16)
                )
            }
            header.background = LayerDrawable(arrayOf(fill, sheen))
            divider?.visibility = View.GONE
        } else {
            header.background = PureDrawableFactory.createRoundedRect(
                baseSurface,
                if (spacingMode && !BalgramSettingsUi.isOldClassic()) BalgramConfig.getSectionCornerRadiusDp().toFloat().coerceAtMost(18f) else 0f
            )
            divider?.visibility = if (spacingMode) View.GONE else View.VISIBLE
        }
    }

    private fun refreshAvatarPreviewOnly(percent: Int) {
        val compact = BalgramConfig.isCompactChatList()
        val avatarSizeDp = if (compact) 42f else 48f
        val rDp = PureGraphicsHelper.resolveAvatarRadiusDp(avatarSizeDp, percent)
        val accent = BalgramSettingsUi.accentColor()
        val isDark = BalgramSettingsUi.isDark()
        previewAvatar1?.background = PureDrawableFactory.createRoundedRect(accent, rDp)
        previewAvatar2?.background = PureDrawableFactory.createRoundedRect(
            if (isDark) 0xFF334155.toInt() else 0xFF64748B.toInt(),
            rDp
        )
    }

    private fun formatAvatarRadiusLabel(percent: Int): String = when {
        percent <= 5 -> "Квадрат"
        percent >= 95 -> "Круг"
        else -> "$percent%"
    }
}
