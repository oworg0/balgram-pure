package com.balgram.pure.ui

import android.content.Context
import android.graphics.Color
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.config.BalgramConfig.DesignStyle
import com.balgram.pure.config.BalgramConfig.PureThemeMode
import com.balgram.pure.config.BalgramConfig.SettingsIconStyle
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.icons.BalgramIconManager
import com.balgram.pure.tier.BalgramFeatureRegistry
import com.balgram.pure.ui.common.BalgramSettingsUi
import com.balgram.pure.ui.fonts.FontPreviewCardView
import com.balgram.pure.ui.fonts.FontsSettingsActivity
import com.balgram.pure.ui.fonts.PureFontManager
import com.balgram.pure.ui.theme.PureDrawableFactory
import com.balgram.pure.ui.theme.PureThemeManager
import com.balgram.pure.ui.theme.PureThemePalette
import com.balgram.pure.ui.theme.PureUiStyleHelper
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.LayoutHelper
import org.telegram.ui.Components.RadioButton

/**
 * Clean Appearance settings screen ("Оформление"):
 * - Live chat preview reflecting theme, accent, and active font
 * - Design Style, Theme Palette, Accent Color (+ HEX; hidden on Emerald)
 * - Compact entry rows to dedicated Fonts and App Icons screens
 * - Unified Telegram settings styling & Wallet card design
 */
class AppearanceSettingsActivity : BaseFragment() {

    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null
    private var previewCard: FontPreviewCardView? = null
    private var sectionRadiusValueText: TextView? = null
    private var activeToast: Toast? = null

    private fun showToast(ctx: Context, message: String) {
        activeToast?.cancel()
        activeToast = Toast.makeText(ctx, message, Toast.LENGTH_SHORT).also { it.show() }
    }

    override fun onResume() {
        super.onResume()
        actionBar?.setTitle(BalgramLocale.tr("Внешний вид", "Appearance"))
        parentActivity?.let { rebuildUi(it) }
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle(BalgramLocale.tr("Внешний вид", "Appearance"))
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                if (id == -1) finishFragment()
            }
        })

        val (scroll, content) = BalgramSettingsUi.createScrollRoot(context, actionBar, bottomExtraDp = 24)
        rootScroll = scroll
        contentLayout = content
        fragmentView = scroll

        rebuildUi(context)
        return scroll
    }

    private fun applyAndRefresh(context: Context, rebuildAll: Boolean = false) {
        PureThemeManager.applyChanges(parentActivity ?: context, rebuildAll = rebuildAll)
        PureUiStyleHelper.applyActionBarStyle(actionBar)
        rebuildUi(context)
    }

    private fun rebuildUi(context: Context) {
        val container = contentLayout ?: return
        container.removeAllViews()
        actionBar?.setTitle(BalgramLocale.tr("Внешний вид", "Appearance"))
        BalgramSettingsUi.refreshScaffold(rootScroll, actionBar)

        val accent = BalgramSettingsUi.accentColor()
        val textPrimary = BalgramSettingsUi.textPrimary()
        val textSecondary = BalgramSettingsUi.textSecondary()
        val currentStyle = BalgramConfig.getDesignStyle()
        val currentTheme = BalgramConfig.getPureThemeMode()
        val currentAccent = BalgramConfig.getAccentColorOverride()

        // 1. Live chat preview
        val preview = FontPreviewCardView(context, compact = true, neutralMessages = false)
        previewCard = preview
        container.addView(preview, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        // 2. Design Style
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Стиль интерфейса", "Interface style"), topDp = 6f))
        val styleCard = BalgramSettingsUi.createCard(context)
        DesignStyle.values().forEachIndexed { idx, style ->
            styleCard.addView(
                BalgramSettingsUi.createRadioRow(
                    context = context,
                    title = style.title,
                    selected = style == currentStyle,
                    accent = accent,
                    showDivider = idx < DesignStyle.values().lastIndex
                ) {
                    if (BalgramConfig.getDesignStyle() != style) {
                        val selectedTitle = style.title
                        BalgramConfig.setDesignStyle(style)
                        applyAndRefresh(context, rebuildAll = true)
                        showToast(
                            parentActivity ?: context,
                            BalgramLocale.trFmt("Режим «%s» применён", "“%s” style applied", selectedTitle)
                        )
                    }
                }
            )
        }
        BalgramSettingsUi.addCardWithEdges(container, styleCard)

        // 3. Theme Mode
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Цветовая тема", "Color theme")))
        val themeCard = BalgramSettingsUi.createCard(context)
        PureThemeMode.values().forEachIndexed { idx, mode ->
            val swatch = when (mode) {
                PureThemeMode.SYSTEM -> Theme.getColor(Theme.key_windowBackgroundWhiteBlueText4)
                PureThemeMode.BLACK -> 0xFF0B0B0C.toInt()
                PureThemeMode.WHITE -> 0xFFF7F8FA.toInt()
                PureThemeMode.EMERALD -> 0xFF10B981.toInt()
            }
            themeCard.addView(
                createThemeRow(
                    context = context,
                    mode = mode,
                    swatchColor = swatch,
                    selected = mode == currentTheme,
                    accent = accent,
                    showDivider = idx < PureThemeMode.values().lastIndex
                ) {
                    if (BalgramConfig.getPureThemeMode() != mode) {
                        val selectedTitle = mode.title
                        BalgramConfig.setPureThemeMode(mode)
                        PureThemeManager.syncNativeThemeForMode(context, mode)
                        applyAndRefresh(context, rebuildAll = false)
                        showToast(
                            parentActivity ?: context,
                            BalgramLocale.trFmt("Тема «%s» применена", "“%s” theme applied", selectedTitle)
                        )
                    }
                }
            )
        }
        BalgramSettingsUi.addCardWithEdges(container, themeCard)

        // 4. Accent Color (Emerald uses its signature accent)
        if (currentTheme != PureThemeMode.EMERALD) {
            container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Акцентный цвет", "Accent color")))
            val accentCard = BalgramSettingsUi.createCard(context)
            val swatchesScroll = HorizontalScrollView(context).apply {
                isHorizontalScrollBarEnabled = false
                setPadding(AndroidUtilities.dp(10f), AndroidUtilities.dp(10f), AndroidUtilities.dp(10f), AndroidUtilities.dp(8f))
                clipToPadding = false
            }
            val swatchesRow = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            PureThemePalette.ACCENT_PRESETS.forEach { preset ->
                val selected = preset.color == currentAccent
                val itemWrap = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_HORIZONTAL
                    setPadding(AndroidUtilities.dp(4f), AndroidUtilities.dp(2f), AndroidUtilities.dp(4f), AndroidUtilities.dp(2f))
                    setOnClickListener {
                        BalgramConfig.setAccentColorOverride(preset.color)
                        applyAndRefresh(context)
                    }
                }
                val dotBg = if (preset.color == 0) {
                    Theme.getColor(Theme.key_windowBackgroundWhiteBlueText4)
                } else preset.color
                val circle = FrameLayout(context).apply {
                    background = if (selected) {
                        PureDrawableFactory.createCircleWithStroke(dotBg, textPrimary, 2.5f)
                    } else {
                        val stroke = if (dotBg == 0xFFFFFFFF.toInt()) 0x40000000 else Color.TRANSPARENT
                        PureDrawableFactory.createCircleWithStroke(dotBg, stroke, 1f)
                    }
                }
                if (selected) {
                    val mark = TextView(context).apply {
                        text = "✓"
                        setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f)
                        typeface = AndroidUtilities.bold()
                        setTextColor(PureThemePalette.contrastOnColor(dotBg))
                        gravity = Gravity.CENTER
                    }
                    circle.addView(mark, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT.toFloat()))
                }
                itemWrap.addView(circle, LinearLayout.LayoutParams(AndroidUtilities.dp(32f), AndroidUtilities.dp(32f)))

                val label = TextView(context).apply {
                    text = if (preset.color == 0) BalgramLocale.tr("Авто", "Auto") else preset.name
                    setTextSize(TypedValue.COMPLEX_UNIT_DIP, 10.5f)
                    setTextColor(if (selected) accent else textSecondary)
                    maxLines = 1
                }
                itemWrap.addView(label, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = AndroidUtilities.dp(4f) })
                swatchesRow.addView(itemWrap, LinearLayout.LayoutParams(AndroidUtilities.dp(54f), ViewGroup.LayoutParams.WRAP_CONTENT))
            }
            swatchesScroll.addView(swatchesRow)
            BalgramSettingsUi.markSegmentRow(swatchesScroll)
            accentCard.addView(swatchesScroll, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
            accentCard.addView(BalgramSettingsUi.createDivider(context, 14f))

            val hexLabel = if (currentAccent == 0) BalgramLocale.tr("Авто", "Auto") else PureThemePalette.formatHexColor(currentAccent)
            accentCard.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = BalgramLocale.tr("Свой цвет", "Custom color"),
                    value = hexLabel,
                    valueColor = accent,
                    iconRes = R.drawable.msg_palette,
                    iconTint = accent,
                    showDivider = false
                ) { showHexColorDialog(context) }
            )
            BalgramSettingsUi.addCardWithEdges(container, accentCard)
        }

        // 5. Dedicated navigation rows for Fonts & App Icons
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Шрифты и иконки", "Fonts & icons")))
        val fontsIconsCard = BalgramSettingsUi.createCard(context)
        fontsIconsCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Шрифты", "Fonts"),
                subtitle = BalgramLocale.tr(
                    "Встроенные, Google Fonts и файлы TTF/OTF",
                    "Built-in, Google Fonts & TTF/OTF files"
                ),
                value = PureFontManager.getActiveFontDisplayName(parentActivity ?: context),
                valueColor = accent,
                iconRes = R.drawable.msg_edit,
                iconTint = accent,
                showDivider = true
            ) { presentFragment(FontsSettingsActivity()) }
        )
        fontsIconsCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Иконки приложения", "App icons"),
                subtitle = BalgramLocale.tr(
                    "Выбор иконки для рабочего стола",
                    "Choose your launcher app icon"
                ),
                value = BalgramIconManager.getActiveIcon(context).title,
                valueColor = accent,
                iconRes = R.drawable.msg_customize,
                iconTint = accent,
                showDivider = true
            ) { presentFragment(AppIconsSettingsActivity()) }
        )
        val activePackId = com.balgram.pure.icons.BalgramIconPackManager.getActivePackId()
        val activePackTitle = com.balgram.pure.icons.BalgramIconPackManager.BuiltInPack.fromId(activePackId)?.title
            ?: com.balgram.pure.icons.BalgramIconPackManager.getCustomPacks().firstOrNull { it.id == activePackId }?.name
            ?: com.balgram.pure.icons.BalgramIconPackManager.BuiltInPack.TELEGRAM.title
        fontsIconsCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Наборы иконок", "Icon packs"),
                subtitle = BalgramLocale.tr(
                    "Глобальные иконки интерфейса, сезонные и свои .zip",
                    "Global UI icons, seasonal sync & custom .zip packs"
                ),
                value = activePackTitle,
                valueColor = accent,
                iconRes = R.drawable.msg_palette,
                iconTint = accent,
                showDivider = false
            ) { presentFragment(IconPacksSettingsActivity()) }
        )
        BalgramSettingsUi.addCardWithEdges(container, fontsIconsCard)

        // 6. Effects & Skins (Seasonal decorations moved here from Interface Elements!)
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Эффекты и скины", "Effects & skins")))
        val effectsCard = BalgramSettingsUi.createCard(context)
        if (BalgramFeatureRegistry.seasonalParticles().isAvailable) {
            effectsCard.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Сезонные украшения", "Seasonal decorations"),
                    subtitle = BalgramLocale.tr(
                        "Снег, лепестки, гирлянды и праздничные эффекты",
                        "Snow, petals, garlands & holiday effects"
                    ),
                    checked = BalgramConfig.isSeasonalDecorationsEnabled(),
                    showDivider = true
                ) { on ->
                    BalgramConfig.setSeasonalDecorationsEnabled(on)
                    com.balgram.pure.seasonal.SeasonalThemeManager.notifyUiStateChanged()
                }
            )
        }
        effectsCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Карта кошелька", "Wallet card"),
                subtitle = BalgramLocale.tr(
                    "Градиенты, стикеры и скины карты",
                    "Gradients, stickers & card skins"
                ),
                iconRes = R.drawable.settings_wallet,
                iconTint = accent,
                showDivider = true
            ) { presentFragment(com.balgram.pure.wallet.WalletCardCustomizerActivity()) }
        )
        effectsCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Значки balGram", "balGram badges"),
                subtitle = BalgramLocale.tr(
                    "Статус, частицы и галерея значков",
                    "Badge status, particles & gallery"
                ),
                iconRes = R.drawable.balgram_logo_mark,
                iconTint = accent,
                showDivider = true
            ) { presentFragment(BadgesSettingsActivity()) }
        )
        effectsCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Системные эмодзи", "System emoji"),
                subtitle = BalgramLocale.tr(
                    "Эмодзи Android вместо встроенных Telegram",
                    "Use Android emoji instead of Telegram emoji"
                ),
                checked = BalgramConfig.isSystemEmoji(),
                showDivider = true
            ) { on ->
                BalgramConfig.setSystemEmoji(on)
                org.telegram.messenger.NotificationCenter.getGlobalInstance()
                    .postNotificationName(org.telegram.messenger.NotificationCenter.emojiLoaded)
                com.balgram.pure.ui.theme.PureGraphicsHelper.notifyUiReload(false)
            }
        )
        effectsCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Оформление списка", "List appearance"),
                subtitle = BalgramLocale.tr(
                    "Шапка, разделители, бейджи, папки и закругление аватарок",
                    "Header, dividers, badges, folders & avatar radius"
                ),
                iconRes = R.drawable.msg_list,
                iconTint = accent,
                showDivider = false
            ) { presentFragment(InterfaceTweaksActivity()) }
        )
        BalgramSettingsUi.addCardWithEdges(container, effectsCard)

        // 6. Telegram Settings styling
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Настройки Telegram", "Telegram settings")))
        val tgSettingsCard = BalgramSettingsUi.createCard(context)
        val unifiedOn = BalgramConfig.isUnifiedTelegramSettingsStyle()
        val iconStyleRows = ArrayList<View>()

        tgSettingsCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Единый стиль настроек", "Unified settings style"),
                checked = unifiedOn,
                iconRes = R.drawable.msg_settings,
                showDivider = true
            ) { on ->
                BalgramConfig.setUnifiedTelegramSettingsStyle(on)
                iconStyleRows.forEach { BalgramSettingsUi.setSectionEnabled(it, on) }
                com.balgram.pure.ui.theme.PureGraphicsHelper.notifyUiReload(false)
            }
        )

        val curIconStyle = BalgramConfig.getSettingsIconStyle()
        SettingsIconStyle.values().forEachIndexed { idx, iconStyle ->
            val radioRow = BalgramSettingsUi.createRadioRow(
                context = context,
                title = iconStyle.title,
                selected = iconStyle == curIconStyle,
                accent = accent,
                showDivider = idx < SettingsIconStyle.values().lastIndex
            ) {
                if (BalgramConfig.getSettingsIconStyle() != iconStyle) {
                    BalgramConfig.setSettingsIconStyle(iconStyle)
                    com.balgram.pure.ui.theme.PureGraphicsHelper.notifyUiReload(false)
                    rebuildUi(context)
                }
            }
            BalgramSettingsUi.setSectionEnabled(radioRow, unifiedOn)
            iconStyleRows.add(radioRow)
            tgSettingsCard.addView(radioRow)
        }
        tgSettingsCard.addView(BalgramSettingsUi.createDivider(context, BalgramSettingsUi.HORIZONTAL_PAD_DP))
        val secRadiusDp = BalgramConfig.getSectionCornerRadiusDp()
        val (secRadiusRow, secRadiusVal) = BalgramSettingsUi.createSliderRow(
            context = context,
            title = BalgramLocale.tr("Скругление секций", "Section corner radius"),
            valueText = "$secRadiusDp dp",
            min = 0,
            max = 28,
            current = secRadiusDp,
            accent = accent,
            onStopTracking = {
                com.balgram.pure.ui.theme.PureGraphicsHelper.notifyUiReload(false)
                rebuildUi(context)
            }
        ) { v ->
            sectionRadiusValueText?.text = "$v dp"
            BalgramConfig.setSectionCornerRadiusDp(v)
        }
        sectionRadiusValueText = secRadiusVal
        tgSettingsCard.addView(secRadiusRow)
        BalgramSettingsUi.addCardWithEdges(container, tgSettingsCard)

        // 7. Rebuild button
        val m = BalgramSettingsUi.sideMarginPx()
        val rebuildBtn = BalgramSettingsUi.createPrimaryButton(
            context = context,
            label = BalgramLocale.tr("Применить ко всем экранам", "Apply to all screens"),
            bgColor = accent,
            fgColor = BalgramSettingsUi.onAccentColor(accent)
        ) {
            PureThemeManager.applyChanges(parentActivity ?: context, rebuildAll = true)
            Toast.makeText(
                context,
                BalgramLocale.tr("Интерфейс обновлён", "Interface updated"),
                Toast.LENGTH_SHORT
            ).show()
        }
        container.addView(rebuildBtn, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            setMargins(m, AndroidUtilities.dp(12f), m, AndroidUtilities.dp(6f))
        })
    }

    private fun createThemeRow(
        context: Context,
        mode: PureThemeMode,
        swatchColor: Int,
        selected: Boolean,
        accent: Int,
        showDivider: Boolean,
        onClick: () -> Unit
    ): LinearLayout {
        val wrapper = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = BalgramSettingsUi.createRowRipple()
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }
        BalgramSettingsUi.markSegmentRow(wrapper)
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(AndroidUtilities.dp(14f), AndroidUtilities.dp(8f), AndroidUtilities.dp(14f), AndroidUtilities.dp(8f))
            minimumHeight = AndroidUtilities.dp(44f)
        }
        val swatch = View(context).apply {
            background = PureDrawableFactory.createCircleWithStroke(
                swatchColor,
                if (mode == PureThemeMode.WHITE) 0x33000000 else 0x33FFFFFF,
                1f
            )
        }
        row.addView(swatch, LinearLayout.LayoutParams(AndroidUtilities.dp(24f), AndroidUtilities.dp(24f)).apply {
            rightMargin = AndroidUtilities.dp(12f)
        })

        row.addView(TextView(context).apply {
            text = mode.title
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, BalgramSettingsUi.ROW_TITLE_SP)
            setTextColor(BalgramSettingsUi.textPrimary())
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val radio = RadioButton(context).apply {
            setSize(AndroidUtilities.dp(19f))
            setColor(Theme.getColor(Theme.key_radioBackground), accent)
            setChecked(selected, false)
            isClickable = false
            isFocusable = false
        }
        row.addView(radio, LinearLayout.LayoutParams(AndroidUtilities.dp(22f), AndroidUtilities.dp(22f)).apply {
            leftMargin = AndroidUtilities.dp(12f)
        })
        wrapper.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        if (showDivider) wrapper.addView(BalgramSettingsUi.createDivider(context, 50f))
        return wrapper
    }

    private fun showHexColorDialog(context: Context) {
        val initial = BalgramConfig.getAccentColorOverride().takeIf { it != 0 } ?: PureThemeManager.getEffectiveAccentColor()
        PureColorPickerDialog.show(
            context = context,
            initialColor = initial,
            title = BalgramLocale.tr("Свой акцент", "Custom accent"),
            resetLabel = BalgramLocale.tr("Сбросить", "Reset"),
            onReset = {
                BalgramConfig.setAccentColorOverride(0)
                applyAndRefresh(context)
            }
        ) { chosen ->
            BalgramConfig.setAccentColorOverride(chosen)
            applyAndRefresh(context)
        }
    }
}
