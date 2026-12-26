package com.balgram.pure.ui.common

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.balgram.pure.config.BalgramConfig.DesignStyle
import com.balgram.pure.ui.theme.PureDrawableFactory
import com.balgram.pure.ui.theme.PureThemeManager
import com.balgram.pure.ui.theme.PureThemePalette
import com.balgram.pure.ui.theme.PureUiStyleHelper
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.BuildVars
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.LayoutHelper
import org.telegram.ui.Components.Switch

/**
 * Unified UI kit for all balGram Pure settings screens.
 * Matches AppearanceSettingsActivity & FontsSettingsActivity visual language
 * and adapts seamlessly to Classic, Old Classic, and Minimal Pill modes across
 * System, Black AMOLED, White, and Emerald themes.
 */
object BalgramSettingsUi {

    fun style(): DesignStyle = PureUiStyleHelper.getDesignStyle()
    fun isPill(): Boolean = PureUiStyleHelper.isMinimalPill()
    fun isOldClassic(): Boolean = PureUiStyleHelper.isOldClassic()
    fun isDark(): Boolean = PureThemeManager.isDarkThemeOverride() ?: Theme.isCurrentThemeDark()

    fun screenBackgroundColor(): Int = PureUiStyleHelper.getScreenBackgroundColor()
    fun cardBackgroundColor(): Int = PureUiStyleHelper.getCardBackgroundColor()
    fun elevatedSurfaceColor(): Int = PureUiStyleHelper.getElevatedSurfaceColor()
    fun textPrimary(): Int = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText)
    fun textSecondary(): Int = Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2)
    fun textHint(): Int = Theme.getColor(Theme.key_windowBackgroundWhiteHintText)
    fun dividerColor(): Int = Theme.getColor(Theme.key_divider)
    fun selectorColor(): Int = Theme.getColor(Theme.key_listSelector)
    fun accentColor(): Int = PureThemeManager.getEffectiveAccentColor()
    fun onAccentColor(accent: Int = accentColor()): Int = PureThemeManager.getOnAccentColor(accent)

    fun successColor(): Int = if (isDark()) 0xFF10B981.toInt() else 0xFF059669.toInt()
    fun warningColor(): Int = if (isDark()) 0xFFF59E0B.toInt() else 0xFFD97706.toInt()
    fun dangerColor(): Int = if (isDark()) 0xFFEF4444.toInt() else 0xFFDC2626.toInt()
    fun neutralDotColor(): Int = if (isDark()) 0xFF71717A.toInt() else 0xFF9CA3AF.toInt()

    fun cardRadiusDp(): Float = when (style()) {
        DesignStyle.OLD_CLASSIC -> 0f
        DesignStyle.MINIMAL_PILL -> 18f
        DesignStyle.CLASSIC -> 14f
    }

    fun buttonRadiusDp(): Float = when (style()) {
        DesignStyle.OLD_CLASSIC -> 6f
        DesignStyle.MINIMAL_PILL -> 24f
        DesignStyle.CLASSIC -> 14f
    }

    fun sideMarginDp(): Int = if (isOldClassic()) 0 else 12
    fun sideMarginPx(): Int = AndroidUtilities.dp(sideMarginDp().toFloat())

    fun getAppVersionString(context: Context): String {
        return try {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            info.versionName?.takeIf { it.isNotBlank() } ?: BuildVars.BUILD_VERSION_STRING
        } catch (_: Throwable) {
            BuildVars.BUILD_VERSION_STRING
        }
    }

    /**
     * Standard ScrollView + LinearLayout scaffold with safe top/bottom system bar handling.
     */
    fun createScrollRoot(
        context: Context,
        actionBar: ActionBar?,
        bottomExtraDp: Int = 28
    ): Pair<ScrollView, LinearLayout> {
        actionBar?.let {
            it.setOccupyStatusBar(true)
            PureUiStyleHelper.applyActionBarStyle(it)
        }
        val baseBottomPx = AndroidUtilities.dp(bottomExtraDp.toFloat())
        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, AndroidUtilities.dp(4f), 0, baseBottomPx)
        }
        val scroll = ScrollView(context).apply {
            isVerticalScrollBarEnabled = false
            clipToPadding = false
            setBackgroundColor(screenBackgroundColor())
            addView(content, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT.toFloat()))
        }
        ViewCompat.setOnApplyWindowInsetsListener(scroll) { _, insets ->
            val bottomInset = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
            content.setPadding(0, AndroidUtilities.dp(4f), 0, baseBottomPx + bottomInset)
            insets
        }
        return scroll to content
    }

    fun refreshScaffold(scroll: ScrollView?, actionBar: ActionBar?) {
        scroll?.setBackgroundColor(screenBackgroundColor())
        actionBar?.let { PureUiStyleHelper.applyActionBarStyle(it) }
    }

    fun createSectionHeader(context: Context, title: String, topDp: Float = 14f): TextView {
        val margin = sideMarginPx()
        return TextView(context).apply {
            text = title
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f)
            typeface = AndroidUtilities.bold()
            setTextColor(accentColor())
            setPadding(
                margin + AndroidUtilities.dp(16f),
                AndroidUtilities.dp(topDp),
                margin + AndroidUtilities.dp(16f),
                AndroidUtilities.dp(6f)
            )
        }
    }

    fun createCard(context: Context): LinearLayout {
        val radius = cardRadiusDp()
        val bgColor = cardBackgroundColor()
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = if (isOldClassic()) {
                PureDrawableFactory.createRoundedRect(bgColor, 0f)
            } else {
                PureDrawableFactory.createCard(bgColor, radius)
            }
            if (!isOldClassic()) {
                clipToOutline = true
            }
        }
    }

    fun createCardLp(topDp: Float = 0f, bottomDp: Float = 0f): LinearLayout.LayoutParams {
        val m = sideMarginPx()
        return LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            leftMargin = m
            rightMargin = m
            topMargin = AndroidUtilities.dp(topDp)
            bottomMargin = AndroidUtilities.dp(bottomDp)
        }
    }

    fun addCardWithEdges(parent: LinearLayout, card: LinearLayout, topDp: Float = 0f, bottomDp: Float = 0f) {
        if (isOldClassic()) {
            val topLine = View(parent.context).apply { setBackgroundColor(dividerColor()) }
            parent.addView(topLine, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1).apply {
                topMargin = AndroidUtilities.dp(topDp)
            })
            parent.addView(card, createCardLp(0f, 0f))
            val bottomLine = View(parent.context).apply { setBackgroundColor(dividerColor()) }
            parent.addView(bottomLine, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1).apply {
                bottomMargin = AndroidUtilities.dp(bottomDp)
            })
        } else {
            parent.addView(card, createCardLp(topDp, bottomDp))
        }
    }

    fun createDivider(context: Context, startInsetDp: Float = 16f): View {
        return View(context).apply {
            setBackgroundColor(dividerColor())
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 1).apply {
                leftMargin = AndroidUtilities.dp(startInsetDp)
            }
        }
    }

    fun createStatusDot(context: Context, color: Int, sizeDp: Float = 8f): View {
        return View(context).apply {
            background = PureDrawableFactory.createCircle(color)
            val s = AndroidUtilities.dp(sizeDp)
            layoutParams = LinearLayout.LayoutParams(s, s)
        }
    }

    fun createIconBadge(
        context: Context,
        iconRes: Int,
        tintColor: Int = accentColor(),
        sizeDp: Float = 34f,
        radiusDp: Float = 10f,
        bgAlpha: Int = 0x22
    ): FrameLayout {
        val badge = FrameLayout(context).apply {
            val effRadius = if (isOldClassic()) 6f else radiusDp
            background = PureDrawableFactory.createRoundedRect(
                PureThemePalette.withAlpha(tintColor, bgAlpha),
                effRadius
            )
            isClickable = false
            isFocusable = false
        }
        val iv = ImageView(context).apply {
            setImageResource(iconRes)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setColorFilter(tintColor)
            isClickable = false
            isFocusable = false
        }
        val iconPx = AndroidUtilities.dp((sizeDp * 0.58f).coerceAtLeast(18f))
        badge.addView(iv, FrameLayout.LayoutParams(iconPx, iconPx, Gravity.CENTER))
        val sizePx = AndroidUtilities.dp(sizeDp)
        badge.layoutParams = LinearLayout.LayoutParams(sizePx, sizePx)
        return badge
    }

    fun createRowRipple(): RippleDrawable {
        val mask = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(Color.WHITE)
        }
        return RippleDrawable(ColorStateList.valueOf(selectorColor()), null, mask)
    }

    /**
     * Navigation / action row with optional tinted icon box, title, subtitle, value text, and chevron.
     */
    fun createNavRow(
        context: Context,
        title: String,
        subtitle: String? = null,
        value: String? = null,
        valueColor: Int? = null,
        iconRes: Int = 0,
        iconTint: Int = accentColor(),
        titleColor: Int = textPrimary(),
        showChevron: Boolean = true,
        showDivider: Boolean = false,
        onClick: (() -> Unit)? = null
    ): LinearLayout {
        val wrapper = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            if (onClick != null) {
                background = createRowRipple()
                isClickable = true
                isFocusable = true
                setOnClickListener { onClick() }
            }
        }
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(
                AndroidUtilities.dp(15f),
                AndroidUtilities.dp(11f),
                AndroidUtilities.dp(14f),
                AndroidUtilities.dp(11f)
            )
            minimumHeight = AndroidUtilities.dp(if (subtitle != null) 58f else 50f)
        }

        if (iconRes != 0) {
            val badge = createIconBadge(context, iconRes, iconTint)
            (badge.layoutParams as LinearLayout.LayoutParams).rightMargin = AndroidUtilities.dp(13f)
            row.addView(badge)
        }

        val textCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        textCol.addView(TextView(context).apply {
            text = title
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15.5f)
            setTextColor(titleColor)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        })
        if (!subtitle.isNullOrBlank()) {
            textCol.addView(TextView(context).apply {
                text = subtitle
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
                setTextColor(textSecondary())
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
            }, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = AndroidUtilities.dp(1.5f) })
        }
        row.addView(textCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        if (!value.isNullOrBlank()) {
            row.addView(TextView(context).apply {
                text = value
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f)
                typeface = AndroidUtilities.bold()
                setTextColor(valueColor ?: textSecondary())
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                gravity = Gravity.END
                maxWidth = AndroidUtilities.dp(150f)
            }, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                leftMargin = AndroidUtilities.dp(10f)
            })
        }

        if (showChevron) {
            val arrow = ImageView(context).apply {
                setImageResource(R.drawable.msg_arrowright)
                scaleType = ImageView.ScaleType.CENTER_INSIDE
                setColorFilter(textHint())
                alpha = 0.75f
            }
            row.addView(arrow, LinearLayout.LayoutParams(
                AndroidUtilities.dp(18f),
                AndroidUtilities.dp(18f)
            ).apply { leftMargin = AndroidUtilities.dp(4f) })
        }

        wrapper.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        if (showDivider) {
            wrapper.addView(createDivider(context, if (iconRes != 0) 62f else 15f))
        }
        return wrapper
    }

    /**
     * Toggle switch row backed by Telegram's native animated Switch.
     * Returns the row container; clicking anywhere toggles the switch smoothly.
     */
    fun createSwitchRow(
        context: Context,
        title: String,
        subtitle: String? = null,
        checked: Boolean,
        iconRes: Int = 0,
        iconTint: Int = accentColor(),
        showDivider: Boolean = false,
        onToggle: (Boolean) -> Unit
    ): LinearLayout {
        var currentChecked = checked
        val wrapper = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = createRowRipple()
            isClickable = true
            isFocusable = true
        }
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(
                AndroidUtilities.dp(15f),
                AndroidUtilities.dp(10f),
                AndroidUtilities.dp(14f),
                AndroidUtilities.dp(10f)
            )
            minimumHeight = AndroidUtilities.dp(if (subtitle != null) 58f else 50f)
        }

        if (iconRes != 0) {
            val badge = createIconBadge(context, iconRes, iconTint)
            (badge.layoutParams as LinearLayout.LayoutParams).rightMargin = AndroidUtilities.dp(13f)
            row.addView(badge)
        }

        val textCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        textCol.addView(TextView(context).apply {
            text = title
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15.5f)
            setTextColor(textPrimary())
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
        })
        if (!subtitle.isNullOrBlank()) {
            textCol.addView(TextView(context).apply {
                text = subtitle
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
                setTextColor(textSecondary())
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
            }, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = AndroidUtilities.dp(1.5f) })
        }
        row.addView(textCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val switchView = Switch(context).apply {
            setColors(
                Theme.key_switchTrack,
                Theme.key_switchTrackChecked,
                Theme.key_windowBackgroundWhite,
                Theme.key_windowBackgroundWhite
            )
            setChecked(currentChecked, false)
            isClickable = false
            isFocusable = false
        }
        row.addView(switchView, LinearLayout.LayoutParams(
            AndroidUtilities.dp(40f),
            AndroidUtilities.dp(24f)
        ).apply { leftMargin = AndroidUtilities.dp(12f) })

        wrapper.setOnClickListener {
            currentChecked = !currentChecked
            switchView.setChecked(currentChecked, true)
            onToggle(currentChecked)
        }

        wrapper.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        if (showDivider) {
            wrapper.addView(createDivider(context, if (iconRes != 0) 62f else 15f))
        }
        return wrapper
    }

    /**
     * Interactive quick-toggle pill chip with optional status dot.
     */
    fun createQuickChip(
        context: Context,
        label: String,
        active: Boolean,
        dotColor: Int = 0,
        activeAccent: Int = accentColor(),
        onClick: () -> Unit
    ): LinearLayout {
        val bg = if (active) {
            PureThemePalette.withAlpha(activeAccent, if (isDark()) 0x36 else 0x20)
        } else {
            PureThemePalette.withAlpha(textPrimary(), if (isDark()) 0x12 else 0x0A)
        }
        val fg = if (active) activeAccent else textPrimary()
        val radius = if (isOldClassic()) 6f else 20f
        return LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = PureDrawableFactory.createRoundedRipple(bg, selectorColor(), radius)
            setPadding(
                AndroidUtilities.dp(12f),
                AndroidUtilities.dp(8f),
                AndroidUtilities.dp(12f),
                AndroidUtilities.dp(8f)
            )
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }

            if (dotColor != 0) {
                val dot = createStatusDot(context, dotColor, 7.5f)
                (dot.layoutParams as LinearLayout.LayoutParams).rightMargin = AndroidUtilities.dp(6f)
                addView(dot)
            }
            addView(TextView(context).apply {
                text = label
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
                typeface = AndroidUtilities.bold()
                setTextColor(fg)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            })
        }
    }

    /**
     * Primary full-width pill action button (matches AppearanceSettingsActivity's rebuild button).
     */
    fun createPrimaryButton(
        context: Context,
        label: String,
        bgColor: Int = accentColor(),
        fgColor: Int = onAccentColor(bgColor),
        loading: Boolean = false,
        enabled: Boolean = true,
        onClick: () -> Unit
    ): FrameLayout {
        val effectiveBg = if (enabled) bgColor else PureThemePalette.withAlpha(bgColor, 0x70)
        val pressed = PureThemePalette.mix(
            effectiveBg,
            if (isDark()) Color.WHITE else Color.BLACK,
            0.14f
        )
        val radius = buttonRadiusDp()
        return FrameLayout(context).apply {
            background = PureDrawableFactory.createRoundedRipple(effectiveBg, pressed, radius)
            isClickable = enabled && !loading
            isFocusable = enabled && !loading
            minimumHeight = AndroidUtilities.dp(46f)
            setPadding(AndroidUtilities.dp(18f), AndroidUtilities.dp(10f), AndroidUtilities.dp(18f), AndroidUtilities.dp(10f))
            if (enabled && !loading) {
                setOnClickListener { onClick() }
            }
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }
            if (loading) {
                val pb = ProgressBar(context).apply {
                    indeterminateTintList = ColorStateList.valueOf(fgColor)
                }
                row.addView(pb, LinearLayout.LayoutParams(AndroidUtilities.dp(18f), AndroidUtilities.dp(18f)).apply {
                    rightMargin = AndroidUtilities.dp(10f)
                })
            }
            row.addView(TextView(context).apply {
                text = label
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f)
                typeface = AndroidUtilities.bold()
                setTextColor(fgColor)
                gravity = Gravity.CENTER
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            })
            addView(row, FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER
            ))
        }
    }

    /**
     * Secondary tonal pill button.
     */
    fun createSecondaryButton(
        context: Context,
        label: String,
        tintColor: Int = accentColor(),
        onClick: () -> Unit
    ): TextView {
        val bg = PureThemePalette.withAlpha(tintColor, if (isDark()) 0x26 else 0x16)
        val radius = buttonRadiusDp()
        return TextView(context).apply {
            text = label
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f)
            typeface = AndroidUtilities.bold()
            setTextColor(tintColor)
            gravity = Gravity.CENTER
            background = PureDrawableFactory.createRoundedRipple(bg, selectorColor(), radius)
            setPadding(AndroidUtilities.dp(14f), AndroidUtilities.dp(9f), AndroidUtilities.dp(14f), AndroidUtilities.dp(9f))
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }
    }

    /**
     * Collapsible section card with animated chevron rotation.
     */
    fun createCollapsibleCard(
        context: Context,
        title: String,
        subtitle: String? = null,
        iconRes: Int = 0,
        iconTint: Int = accentColor(),
        expandedInitial: Boolean = false,
        onToggle: ((Boolean) -> Unit)? = null,
        buildBody: (LinearLayout) -> Unit
    ): LinearLayout {
        var expanded = expandedInitial
        val card = createCard(context)

        val headerRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = createRowRipple()
            setPadding(
                AndroidUtilities.dp(15f),
                AndroidUtilities.dp(12f),
                AndroidUtilities.dp(14f),
                AndroidUtilities.dp(12f)
            )
            minimumHeight = AndroidUtilities.dp(54f)
            isClickable = true
            isFocusable = true
        }
        if (iconRes != 0) {
            val badge = createIconBadge(context, iconRes, iconTint)
            (badge.layoutParams as LinearLayout.LayoutParams).rightMargin = AndroidUtilities.dp(13f)
            headerRow.addView(badge)
        }
        val titleCol = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        titleCol.addView(TextView(context).apply {
            text = title
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15.5f)
            typeface = AndroidUtilities.bold()
            setTextColor(textPrimary())
        })
        if (!subtitle.isNullOrBlank()) {
            titleCol.addView(TextView(context).apply {
                text = subtitle
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f)
                setTextColor(textSecondary())
            }, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = AndroidUtilities.dp(1.5f) })
        }
        headerRow.addView(titleCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val chevron = ImageView(context).apply {
            setImageResource(R.drawable.ic_arrow_drop_down)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setColorFilter(textSecondary())
            rotation = if (expanded) 180f else 0f
        }
        headerRow.addView(chevron, LinearLayout.LayoutParams(AndroidUtilities.dp(24f), AndroidUtilities.dp(24f)))

        val bodyDivider = createDivider(context, 0f).apply {
            visibility = if (expanded) View.VISIBLE else View.GONE
        }
        val bodyContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            visibility = if (expanded) View.VISIBLE else View.GONE
        }
        buildBody(bodyContainer)

        headerRow.setOnClickListener {
            expanded = !expanded
            chevron.animate().rotation(if (expanded) 180f else 0f).setDuration(180).start()
            bodyDivider.visibility = if (expanded) View.VISIBLE else View.GONE
            bodyContainer.visibility = if (expanded) View.VISIBLE else View.GONE
            onToggle?.invoke(expanded)
        }

        card.addView(headerRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        card.addView(bodyDivider)
        card.addView(bodyContainer, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        return card
    }

    /**
     * Compact pill badge/tag (e.g. "REGEX", "СЛОВО", status label).
     */
    fun createTag(
        context: Context,
        text: String,
        bgColor: Int,
        textColor: Int
    ): TextView {
        return TextView(context).apply {
            this.text = text
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11f)
            typeface = AndroidUtilities.bold()
            setTextColor(textColor)
            background = PureDrawableFactory.createPill(bgColor, 10f)
            setPadding(AndroidUtilities.dp(8f), AndroidUtilities.dp(3f), AndroidUtilities.dp(8f), AndroidUtilities.dp(3f))
            maxLines = 1
        }
    }

    fun createHintText(context: Context, text: String, topDp: Float = 8f, bottomDp: Float = 6f): TextView {
        val m = sideMarginPx()
        return TextView(context).apply {
            this.text = text
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
            setTextColor(textSecondary())
            setLineSpacing(AndroidUtilities.dpf2(2f), 1.0f)
            setPadding(
                m + AndroidUtilities.dp(16f),
                AndroidUtilities.dp(topDp),
                m + AndroidUtilities.dp(16f),
                AndroidUtilities.dp(bottomDp)
            )
        }
    }

    /**
     * Safe fallback for bold text when needed with consistent size.
     */
    fun createTitleText(context: Context, text: String, sizeSp: Float = 18f, color: Int = textPrimary()): TextView {
        return TextView(context).apply {
            this.text = text
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, sizeSp)
            typeface = AndroidUtilities.bold()
            setTextColor(color)
        }
    }

    fun createBodyText(context: Context, text: String, sizeSp: Float = 13f, color: Int = textSecondary()): TextView {
        return TextView(context).apply {
            this.text = text
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, sizeSp)
            typeface = Typeface.DEFAULT
            setTextColor(color)
            setLineSpacing(AndroidUtilities.dpf2(1.5f), 1.0f)
        }
    }
}
