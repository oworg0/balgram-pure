package com.balgram.pure.ui

import android.content.Context
import android.graphics.Color
import android.text.Editable
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.config.BalgramConfig.DesignStyle
import com.balgram.pure.config.BalgramConfig.PureThemeMode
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
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.LayoutHelper
import org.telegram.ui.Components.RadioButton

/**
 * Unified appearance settings screen for Stage 3:
 * - Compact live preview card
 * - Design mode selector (Classic / Old Classic / Minimal Pill)
 * - Custom theme palette selector (System / Black AMOLED / White / Emerald)
 * - Accent color presets + manual HEX input
 * - Entry point to Font Manager ("Шрифты")
 * - Full UI rebuild helper
 */
class AppearanceSettingsActivity : BaseFragment() {

    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null

    override fun onResume() {
        super.onResume()
        parentActivity?.let { rebuildUi(it) }
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle("Оформление и темы")
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                if (id == -1) finishFragment()
            }
        })
        PureUiStyleHelper.applyActionBarStyle(actionBar)

        val scroll = ScrollView(context).apply {
            isVerticalScrollBarEnabled = false
        }
        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, AndroidUtilities.dp(4f), 0, AndroidUtilities.dp(28f))
        }
        scroll.addView(content, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT.toFloat()))

        rootScroll = scroll
        contentLayout = content
        fragmentView = scroll

        rebuildUi(context)
        return scroll
    }

    private fun applyAndRefresh(context: Context) {
        PureThemeManager.applyChanges(parentActivity ?: context, rebuildAll = false)
        PureUiStyleHelper.applyActionBarStyle(actionBar)
        rebuildUi(context)
    }

    private fun rebuildUi(context: Context) {
        val container = contentLayout ?: return
        container.removeAllViews()

        val bgColor = PureUiStyleHelper.getScreenBackgroundColor()
        val cardColor = PureUiStyleHelper.getCardBackgroundColor()
        val textPrimary = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText)
        val textSecondary = Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2)
        val dividerColor = Theme.getColor(Theme.key_divider)
        val accent = PureThemeManager.getEffectiveAccentColor()
        val onAccent = PureThemeManager.getOnAccentColor(accent)
        val currentStyle = BalgramConfig.getDesignStyle()
        val currentTheme = BalgramConfig.getPureThemeMode()
        val currentAccent = BalgramConfig.getAccentColorOverride()
        val isPill = currentStyle == DesignStyle.MINIMAL_PILL
        val cardRadius = PureUiStyleHelper.getCornerRadiusDp(16f)
        val sideMargin = if (isPill) AndroidUtilities.dp(12f) else 0

        rootScroll?.setBackgroundColor(bgColor)
        PureUiStyleHelper.applyActionBarStyle(actionBar)

        // 1. Compact live preview
        val preview = FontPreviewCardView(context, compact = true)
        container.addView(preview, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        // 2. Design Style section
        container.addView(createSectionHeader(context, "Режим дизайна", accent, sideMargin))
        val styleCard = createCardLinear(context, cardColor, cardRadius, sideMargin)
        DesignStyle.values().forEachIndexed { idx, style ->
            val row = createRadioRow(
                context = context,
                title = style.title,
                subtitle = style.subtitle,
                selected = style == currentStyle,
                textPrimary = textPrimary,
                textSecondary = textSecondary,
                accent = accent,
                needDivider = idx < DesignStyle.values().lastIndex,
                dividerColor = dividerColor
            ) {
                if (BalgramConfig.getDesignStyle() != style) {
                    BalgramConfig.setDesignStyle(style)
                    applyAndRefresh(context)
                    parentActivity?.let {
                        Toast.makeText(it, "Режим «${style.title}» применён", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            styleCard.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        }
        container.addView(styleCard, createCardLp(sideMargin))

        // 3. Theme Mode section
        container.addView(createSectionHeader(context, "Цветовая тема", accent, sideMargin))
        val themeCard = createCardLinear(context, cardColor, cardRadius, sideMargin)
        PureThemeMode.values().forEachIndexed { idx, mode ->
            val swatch = when (mode) {
                PureThemeMode.SYSTEM -> Theme.getColor(Theme.key_windowBackgroundWhiteBlueText4)
                PureThemeMode.BLACK -> 0xFF0B0B0C.toInt()
                PureThemeMode.WHITE -> 0xFFF7F8FA.toInt()
                PureThemeMode.EMERALD -> 0xFF10B981.toInt()
            }
            val row = createThemeRow(
                context = context,
                mode = mode,
                swatchColor = swatch,
                selected = mode == currentTheme,
                textPrimary = textPrimary,
                textSecondary = textSecondary,
                accent = accent,
                needDivider = idx < PureThemeMode.values().lastIndex,
                dividerColor = dividerColor
            ) {
                if (BalgramConfig.getPureThemeMode() != mode) {
                    BalgramConfig.setPureThemeMode(mode)
                    applyAndRefresh(context)
                    parentActivity?.let {
                        Toast.makeText(it, "Тема «${mode.title}» применена", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            themeCard.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        }
        container.addView(themeCard, createCardLp(sideMargin))

        // 4. Accent Color section
        container.addView(createSectionHeader(context, "Акцентный цвет", accent, sideMargin))
        val accentCard = createCardLinear(context, cardColor, cardRadius, sideMargin)
        val swatchesScroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            setPadding(AndroidUtilities.dp(14f), AndroidUtilities.dp(14f), AndroidUtilities.dp(14f), AndroidUtilities.dp(10f))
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
                    setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f)
                    typeface = AndroidUtilities.bold()
                    setTextColor(PureThemePalette.contrastOnColor(dotBg))
                    gravity = Gravity.CENTER
                }
                circle.addView(mark, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT.toFloat()))
            }
            val circleLp = LinearLayout.LayoutParams(AndroidUtilities.dp(36f), AndroidUtilities.dp(36f))
            itemWrap.addView(circle, circleLp)

            val label = TextView(context).apply {
                text = if (preset.color == 0) "Авто" else preset.name
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 10.5f)
                setTextColor(if (selected) accent else textSecondary)
                maxLines = 1
            }
            val labelLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = AndroidUtilities.dp(4f)
            }
            itemWrap.addView(label, labelLp)
            swatchesRow.addView(itemWrap, LinearLayout.LayoutParams(AndroidUtilities.dp(56f), ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        swatchesScroll.addView(swatchesRow)
        accentCard.addView(swatchesScroll, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        accentCard.addView(createDivider(context, dividerColor, 16f))

        val hexLabel = if (currentAccent == 0) "По умолчанию" else PureThemePalette.formatHexColor(currentAccent)
        val hexRow = createSimpleActionRow(
            context = context,
            title = "Свой HEX-код",
            value = hexLabel,
            textPrimary = textPrimary,
            valueColor = accent
        ) {
            showHexColorDialog(context)
        }
        accentCard.addView(hexRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        container.addView(accentCard, createCardLp(sideMargin))

        // 5. Fonts section entry
        container.addView(createSectionHeader(context, "Шрифты", accent, sideMargin))
        val fontsCard = createCardLinear(context, cardColor, cardRadius, sideMargin)
        val fontRow = createSimpleActionRow(
            context = context,
            title = "Менеджер шрифтов",
            value = PureFontManager.getActiveFontDisplayName(context),
            textPrimary = textPrimary,
            valueColor = accent
        ) {
            presentFragment(FontsSettingsActivity())
        }
        fontsCard.addView(fontRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        container.addView(fontsCard, createCardLp(sideMargin))

        // 6. Rebuild button
        val rebuildBtn = TextView(context).apply {
            text = "Применить ко всем экранам"
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f)
            typeface = AndroidUtilities.bold()
            setTextColor(onAccent)
            gravity = Gravity.CENTER
            background = PureDrawableFactory.createPill(accent, if (currentStyle == DesignStyle.OLD_CLASSIC) 6f else 22f)
            setPadding(AndroidUtilities.dp(20f), AndroidUtilities.dp(12f), AndroidUtilities.dp(20f), AndroidUtilities.dp(12f))
            setOnClickListener {
                PureThemeManager.applyChanges(parentActivity ?: context, rebuildAll = true)
                Toast.makeText(context, "Интерфейс обновлён", Toast.LENGTH_SHORT).show()
            }
        }
        val btnLp = LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 16f, 18f, 16f, 8f)
        container.addView(rebuildBtn, btnLp)

        val hint = TextView(context).apply {
            text = "В режиме Classic со стандартной темой и встроенным шрифтом интерфейс полностью совпадает со стоковым Telegram. Для полной пересборки нижней панели и всех открытых чатов нажмите «Применить ко всем экранам» или перезапустите приложение."
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
            setTextColor(textSecondary)
            setPadding(AndroidUtilities.dp(20f), AndroidUtilities.dp(6f), AndroidUtilities.dp(20f), AndroidUtilities.dp(8f))
            setLineSpacing(AndroidUtilities.dpf2(2f), 1.0f)
        }
        container.addView(hint, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
    }

    private fun showHexColorDialog(context: Context) {
        val initial = BalgramConfig.getAccentColorOverride().takeIf { it != 0 } ?: PureThemeManager.getEffectiveAccentColor()
        val parsedColor = intArrayOf(initial)

        val wrap = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(AndroidUtilities.dp(20f), AndroidUtilities.dp(10f), AndroidUtilities.dp(20f), AndroidUtilities.dp(4f))
        }
        val preview = View(context).apply {
            background = PureDrawableFactory.createCircle(initial)
        }
        val input = EditText(context).apply {
            setText(PureThemePalette.formatHexColor(initial))
            setSelection(text.length)
            hint = "#10B981"
            setTextColor(Theme.getColor(Theme.key_dialogTextBlack))
            setHintTextColor(Theme.getColor(Theme.key_dialogTextHint))
        }
        input.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val c = PureThemePalette.parseHexColor(s?.toString() ?: "")
                if (c != null) {
                    parsedColor[0] = c
                    preview.background = PureDrawableFactory.createCircle(c)
                }
            }
        })

        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(preview, LinearLayout.LayoutParams(AndroidUtilities.dp(36f), AndroidUtilities.dp(36f)).apply {
                rightMargin = AndroidUtilities.dp(12f)
            })
            addView(input, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
        wrap.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        AlertDialog.Builder(context).apply {
            setTitle("Свой акцентный цвет (HEX)")
            setView(wrap)
            setPositiveButton("Применить") { _, _ ->
                val c = PureThemePalette.parseHexColor(input.text.toString())
                if (c != null) {
                    BalgramConfig.setAccentColorOverride(c)
                    applyAndRefresh(context)
                } else {
                    Toast.makeText(context, "Неверный HEX-код (пример: #10B981)", Toast.LENGTH_SHORT).show()
                }
            }
            setNeutralButton("Сбросить") { _, _ ->
                BalgramConfig.setAccentColorOverride(0)
                applyAndRefresh(context)
            }
            setNegativeButton("Отмена", null)
        }.show()
    }

    private fun createSectionHeader(context: Context, text: String, accent: Int, sideMargin: Int): TextView {
        return TextView(context).apply {
            this.text = text
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f)
            typeface = AndroidUtilities.bold()
            setTextColor(accent)
            setPadding(
                sideMargin + AndroidUtilities.dp(16f),
                AndroidUtilities.dp(14f),
                sideMargin + AndroidUtilities.dp(16f),
                AndroidUtilities.dp(6f)
            )
        }
    }

    private fun createCardLinear(context: Context, color: Int, radiusDp: Float, sideMargin: Int): LinearLayout {
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = if (sideMargin > 0) PureDrawableFactory.createCard(color, radiusDp) else PureDrawableFactory.createRoundedRect(color, 0f)
        }
    }

    private fun createCardLp(sideMargin: Int): LinearLayout.LayoutParams {
        return LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            leftMargin = sideMargin
            rightMargin = sideMargin
        }
    }

    private fun createDivider(context: Context, color: Int, startInsetDp: Float): View {
        val v = View(context).apply { setBackgroundColor(color) }
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1).apply {
            leftMargin = AndroidUtilities.dp(startInsetDp)
        }
        v.layoutParams = lp
        return v
    }

    private fun createRadioRow(
        context: Context,
        title: String,
        subtitle: String,
        selected: Boolean,
        textPrimary: Int,
        textSecondary: Int,
        accent: Int,
        needDivider: Boolean,
        dividerColor: Int,
        onClick: () -> Unit
    ): LinearLayout {
        val wrapper = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setOnClickListener { onClick() }
            background = Theme.getSelectorDrawable(false)
        }
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(11f), AndroidUtilities.dp(16f), AndroidUtilities.dp(11f))
        }
        val textCol = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        textCol.addView(TextView(context).apply {
            text = title
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15.5f)
            typeface = if (selected) AndroidUtilities.bold() else android.graphics.Typeface.DEFAULT
            setTextColor(textPrimary)
        })
        textCol.addView(TextView(context).apply {
            text = subtitle
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
            setTextColor(textSecondary)
        })
        row.addView(textCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val radio = RadioButton(context).apply {
            setSize(AndroidUtilities.dp(20f))
            setColor(Theme.getColor(Theme.key_radioBackground), accent)
            setChecked(selected, false)
        }
        row.addView(radio, LinearLayout.LayoutParams(AndroidUtilities.dp(24f), AndroidUtilities.dp(24f)).apply {
            leftMargin = AndroidUtilities.dp(12f)
        })
        wrapper.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        if (needDivider) wrapper.addView(createDivider(context, dividerColor, 16f))
        return wrapper
    }

    private fun createThemeRow(
        context: Context,
        mode: PureThemeMode,
        swatchColor: Int,
        selected: Boolean,
        textPrimary: Int,
        textSecondary: Int,
        accent: Int,
        needDivider: Boolean,
        dividerColor: Int,
        onClick: () -> Unit
    ): LinearLayout {
        val wrapper = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setOnClickListener { onClick() }
            background = Theme.getSelectorDrawable(false)
        }
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(10f), AndroidUtilities.dp(16f), AndroidUtilities.dp(10f))
        }
        val swatch = View(context).apply {
            background = PureDrawableFactory.createCircleWithStroke(
                swatchColor,
                if (mode == PureThemeMode.WHITE) 0x33000000 else 0x33FFFFFF,
                1f
            )
        }
        row.addView(swatch, LinearLayout.LayoutParams(AndroidUtilities.dp(28f), AndroidUtilities.dp(28f)).apply {
            rightMargin = AndroidUtilities.dp(14f)
        })

        val textCol = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        textCol.addView(TextView(context).apply {
            text = mode.title
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15.5f)
            typeface = if (selected) AndroidUtilities.bold() else android.graphics.Typeface.DEFAULT
            setTextColor(textPrimary)
        })
        textCol.addView(TextView(context).apply {
            text = mode.subtitle
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f)
            setTextColor(textSecondary)
        })
        row.addView(textCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val radio = RadioButton(context).apply {
            setSize(AndroidUtilities.dp(20f))
            setColor(Theme.getColor(Theme.key_radioBackground), accent)
            setChecked(selected, false)
        }
        row.addView(radio, LinearLayout.LayoutParams(AndroidUtilities.dp(24f), AndroidUtilities.dp(24f)).apply {
            leftMargin = AndroidUtilities.dp(10f)
        })
        wrapper.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        if (needDivider) wrapper.addView(createDivider(context, dividerColor, 58f))
        return wrapper
    }

    private fun createSimpleActionRow(
        context: Context,
        title: String,
        value: String,
        textPrimary: Int,
        valueColor: Int,
        onClick: () -> Unit
    ): LinearLayout {
        return LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(13f), AndroidUtilities.dp(16f), AndroidUtilities.dp(13f))
            setOnClickListener { onClick() }
            background = Theme.getSelectorDrawable(false)
            addView(TextView(context).apply {
                text = title
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15.5f)
                setTextColor(textPrimary)
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(TextView(context).apply {
                text = value
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f)
                typeface = AndroidUtilities.bold()
                setTextColor(valueColor)
            })
        }
    }
}
