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
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.pillstack.PillStackManager
import com.balgram.pure.pillstack.PillStackSettingsActivity
import com.balgram.pure.ui.common.BalgramSettingsUi
import com.balgram.pure.ui.theme.PureDrawableFactory
import com.balgram.pure.ui.theme.PureGraphicsHelper
import com.balgram.pure.ui.theme.PureNicknameBadgeDrawable
import com.balgram.pure.ui.theme.PureThemePalette
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.BaseFragment

/**
 * "Список чатов и папки" settings screen.
 * Strictly follows the unified open-section card layout from BalgramSettingsUi
 * and contains only settings tied directly to the top live chat list preview:
 * 1. Верхняя панель и заголовок
 * 2. Список чатов (+ Линия после закреплённых + Разделители чатов)
 * 3. Вкладки папок
 * 4. Аватарки
 */
class InterfaceTweaksActivity : BaseFragment() {

    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null

    private var previewAvatar1: TextView? = null
    private var previewAvatar2: TextView? = null
    private var previewAvatarValueText: TextView? = null
    private var previewHeaderContainer: FrameLayout? = null
    private var previewHeaderTitle: TextView? = null
    private var previewHeaderDivider: View? = null

    override fun onResume() {
        super.onResume()
        parentActivity?.let { rebuildUi(it) }
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle(BalgramLocale.tr("Список чатов и папки", "Chat list & folders"))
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
        actionBar.setTitle(BalgramLocale.tr("Список чатов и папки", "Chat list & folders"))

        val accent = BalgramSettingsUi.accentColor()

        // Live chat list preview
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Предпросмотр списка", "List preview"), topDp = 10f))
        BalgramSettingsUi.addCardWithEdges(container, buildChatRowPreview(context), bottomDp = 2f)

        // Pill Stack entry row
        val pillCard = BalgramSettingsUi.createCard(context)
        val pillCount = PillStackManager.getActiveWidgets().size
        val pillVal = if (PillStackManager.isEnabled()) {
            BalgramLocale.tr("Вкл. · $pillCount", "On · $pillCount")
        } else {
            BalgramLocale.tr("Выкл.", "Off")
        }
        pillCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Pill Stack",
                subtitle = BalgramLocale.tr(
                    "Интерактивные виджеты в строке поиска",
                    "Interactive widgets inside the search bar"
                ),
                value = pillVal,
                valueColor = accent,
                showDivider = false
            ) { presentFragment(PillStackSettingsActivity()) }
        )
        BalgramSettingsUi.addCardWithEdges(container, pillCard, topDp = 10f)

        // 1. Top bar & header
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Верхняя панель и заголовок", "Top bar & title")))
        val headerCard = BalgramSettingsUi.createCard(context)
        val currentHeader = BalgramConfig.getDialogsHeaderTitle()
        DialogsHeaderTitle.values().forEachIndexed { idx, option ->
            headerCard.addView(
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
        headerCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Заголовок по центру", "Center title"),
                checked = BalgramConfig.isCenterTitle(),
                showDivider = true
            ) {
                BalgramConfig.setCenterTitle(it)
                refreshHeaderPreviewOnly()
                PureGraphicsHelper.notifyUiReload(false)
            }
        )
        headerCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Размытие шапки и блик", "Header blur & sheen"),
                checked = BalgramConfig.isGlassStrokeHeaderBlur(),
                showDivider = false
            ) {
                BalgramConfig.setGlassStrokeHeaderBlur(it)
                refreshHeaderPreviewOnly()
                PureGraphicsHelper.notifyUiReload(false)
            }
        )
        BalgramSettingsUi.addCardWithEdges(container, headerCard)

        // 2. Chat list
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Список чатов", "Chat list")))
        val listCard = BalgramSettingsUi.createCard(context)
        listCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Компактный список", "Compact list"),
                checked = BalgramConfig.isCompactChatList(),
                showDivider = true
            ) {
                BalgramConfig.setCompactChatList(it)
                notifyAndRebuild(context)
            }
        )
        listCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Мини-аватарки в группах", "Mini sender avatars in groups"),
                checked = BalgramConfig.isMiniSenderAvatars(),
                showDivider = true
            ) {
                BalgramConfig.setMiniSenderAvatars(it)
                PureGraphicsHelper.notifyUiReload(false)
            }
        )
        listCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Минималистичные бейджи возле ника", "Minimal nickname badges"),
                subtitle = "Verified, Bot, Scam, Fake, GiD",
                checked = BalgramConfig.isMinimalBadgesEnabled(),
                showDivider = false
            ) {
                BalgramConfig.setMinimalBadgesEnabled(it)
                notifyAndRebuild(context)
            }
        )
        BalgramSettingsUi.addCardWithEdges(container, listCard)

        // Standalone row for pinned separator
        val pinnedCard = BalgramSettingsUi.createCard(context)
        pinnedCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Линия после закреплённых", "Pinned chats separator"),
                subtitle = BalgramLocale.tr("Отделяет закреплённые чаты от остальных", "Separates pinned chats from the rest"),
                checked = BalgramConfig.isPinnedChatsSeparatorEnabled(),
                showDivider = false
            ) {
                BalgramConfig.setPinnedChatsSeparatorEnabled(it)
                notifyAndRebuild(context)
            }
        )
        BalgramSettingsUi.addCardWithEdges(container, pinnedCard, topDp = 10f)

        // Dividers radio group
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Разделители чатов", "Chat dividers"), topDp = 14f))
        val dividerCard = BalgramSettingsUi.createCard(context)
        val currentDivider = BalgramConfig.getDialogDividerStyle()
        DialogDividerStyle.values().forEachIndexed { idx, style ->
            dividerCard.addView(
                BalgramSettingsUi.createRadioRow(
                    context = context,
                    title = style.title,
                    subtitle = if (style == DialogDividerStyle.SPACING) BalgramLocale.tr("Карточки с отступом", "Cards with spacing") else null,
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
        BalgramSettingsUi.addCardWithEdges(container, dividerCard)

        // 3. Folder tabs
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Вкладки папок", "Folder tabs")))
        val foldersCard = BalgramSettingsUi.createCard(context)
        foldersCard.addView(buildFoldersPreview(context))
        foldersCard.addView(BalgramSettingsUi.createDivider(context, 0f))

        val curFolderStyle = BalgramConfig.getFolderTitlesStyle()
        val folderStyleRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(12f), AndroidUtilities.dp(16f), AndroidUtilities.dp(12f))
        }
        listOf(
            BalgramConfig.FOLDER_TITLES_ICON_AND_TEXT to BalgramLocale.tr("Иконки и текст", "Icons & text"),
            BalgramConfig.FOLDER_TITLES_TEXT_ONLY to BalgramLocale.tr("Текст", "Text"),
            BalgramConfig.FOLDER_TITLES_ICON_ONLY to BalgramLocale.tr("Иконки", "Icons")
        ).forEachIndexed { idx, (styleId, label) ->
            folderStyleRow.addView(
                BalgramSettingsUi.createQuickChip(
                    context = context,
                    label = label,
                    active = curFolderStyle == styleId,
                    activeAccent = accent
                ) {
                    BalgramConfig.setFolderTitlesStyle(styleId)
                    notifyAndRebuild(context)
                },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    if (idx > 0) leftMargin = AndroidUtilities.dp(8f)
                }
            )
        }
        foldersCard.addView(folderStyleRow)
        foldersCard.addView(BalgramSettingsUi.createDivider(context, 16f))
        foldersCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Счётчик уведомлений", "Unread counters"),
                checked = BalgramConfig.isShowFolderCounters(),
                showDivider = false
            ) {
                BalgramConfig.setShowFolderCounters(it)
                notifyAndRebuild(context)
            }
        )
        BalgramSettingsUi.addCardWithEdges(container, foldersCard)

        // 4. Avatars
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Аватарки", "Avatars")))
        val avatarCard = BalgramSettingsUi.createCard(context)
        val avatarPct = BalgramConfig.getAvatarRadiusPercent()
        val (avatarRow, avatarValueView) = BalgramSettingsUi.createSliderRow(
            context = context,
            title = BalgramLocale.tr("Скругление аватарок", "Avatar corner radius"),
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
        avatarCard.addView(avatarRow)
        BalgramSettingsUi.addCardWithEdges(container, avatarCard)

        // Apply button
        val m = BalgramSettingsUi.sideMarginPx()
        val applyBtn = BalgramSettingsUi.createPrimaryButton(
            context = context,
            label = BalgramLocale.tr("Применить к списку чатов", "Apply to chat list")
        ) {
            PureGraphicsHelper.notifyUiReload(rebuildAll = true)
            Toast.makeText(
                context,
                BalgramLocale.tr("Настройки списка применены", "Chat list settings applied"),
                Toast.LENGTH_SHORT
            ).show()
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

        val miniHeader = buildMiniHeaderPreview(context, divStyle == DialogDividerStyle.SPACING)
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
            text = BalgramLocale.tr("К", "U")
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
            text = BalgramLocale.tr("Канал обновлений", "Updates channel")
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
            text = BalgramLocale.tr("Обновлённый вид списка чатов", "Refreshed chat list look")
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
            text = BalgramLocale.tr("Б", "W")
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
            text = BalgramLocale.tr("Рабочий чат", "Work chat")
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
            text = BalgramLocale.tr("вчера", "yesterday")
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
            setTextColor(textSecondary)
        })
        col2.addView(top2)
        val bot2 = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        bot2.addView(TextView(context).apply {
            text = BalgramLocale.tr("Уведомления отключены", "Notifications muted")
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
            Triple(R.drawable.msg_discussion, BalgramLocale.tr("Все", "All"), "12"),
            Triple(R.drawable.msg_contacts, BalgramLocale.tr("Личные", "Personal"), "3"),
            Triple(R.drawable.msg_channel, BalgramLocale.tr("Каналы", "Channels"), "")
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
                    ellipsize = TextUtils.TruncateAt.END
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
        spacingMode: Boolean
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

        titleTv.text = PureGraphicsHelper.resolveDialogsHeaderTitle(currentAccount) ?: "Telegram"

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
        percent <= 5 -> BalgramLocale.tr("Квадрат", "Square")
        percent >= 95 -> BalgramLocale.tr("Круг", "Circle")
        else -> "$percent%"
    }
}
