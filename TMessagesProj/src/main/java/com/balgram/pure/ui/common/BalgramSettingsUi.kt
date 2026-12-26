package com.balgram.pure.ui.common

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.text.TextUtils
import android.transition.AutoTransition
import android.transition.TransitionManager
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.util.WeakHashMap
import com.balgram.pure.config.BalgramConfig.DesignStyle
import com.balgram.pure.ui.theme.PureDrawableFactory
import com.balgram.pure.ui.theme.PureThemeManager
import com.balgram.pure.ui.theme.PureThemePalette
import com.balgram.pure.ui.theme.PureUiStyleHelper
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.BuildVars
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.LayoutHelper
import org.telegram.ui.Components.RadioButton
import org.telegram.ui.Components.Switch

/**
 * Unified native-Telegram UI kit for all balGram Pure settings screens.
 * Strict visual rules:
 * - Icons are placed ONLY on navigator screens (hub & sub-screen entry rows).
 * - Inside sub-screens, toggles, sliders, radios, and actions align cleanly at 16dp with NO icons.
 * - Telegram typography: 16sp row title, 13sp subtitle (max 2 lines), 14sp bold section header.
 * - Uniform 16dp padding, crisp 1px hairline dividers, safe top/bottom window insets.
 */
object BalgramSettingsUi {

    const val ROW_TITLE_SP = 16f
    const val ROW_SUBTITLE_SP = 13f
    const val ROW_VALUE_SP = 14.5f
    const val SECTION_HEADER_SP = 14f
    const val HORIZONTAL_PAD_DP = 16f
    const val DISABLED_SECTION_ALPHA = 0.42f

    private data class SavedInteractiveState(
        val enabled: Boolean,
        val clickable: Boolean,
        val focusable: Boolean,
        val longClickable: Boolean
    )

    private val savedInteractiveStates = WeakHashMap<View, SavedInteractiveState>()
    private val disabledSectionRoots = WeakHashMap<View, Float>()

    /**
     * Recursively enables or hard-locks a card/section/row.
     * Supports nested disabled sections safely without clobbering original child clickability.
     */
    fun setSectionEnabled(view: View, enabled: Boolean, disabledAlpha: Float = DISABLED_SECTION_ALPHA) {
        if (!enabled) {
            if (!disabledSectionRoots.containsKey(view)) {
                disabledSectionRoots[view] = view.alpha
            }
            view.alpha = disabledAlpha
            disableSubtree(view)
        } else {
            val origAlpha = disabledSectionRoots.remove(view)
            if (origAlpha != null) {
                view.alpha = origAlpha
            } else if (view.alpha == disabledAlpha) {
                view.alpha = 1f
            }
            restoreSubtree(view, isRoot = true)
        }
    }

    private fun disableSubtree(view: View) {
        if (!savedInteractiveStates.containsKey(view)) {
            savedInteractiveStates[view] = SavedInteractiveState(
                enabled = view.isEnabled,
                clickable = view.isClickable,
                focusable = view.isFocusable,
                longClickable = view.isLongClickable
            )
        }
        view.isEnabled = false
        view.isClickable = false
        view.isFocusable = false
        view.isLongClickable = false
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                disableSubtree(view.getChildAt(i))
            }
        }
    }

    private fun restoreSubtree(view: View, isRoot: Boolean) {
        if (!isRoot && disabledSectionRoots.containsKey(view)) {
            return
        }
        val saved = savedInteractiveStates.remove(view)
        if (saved != null) {
            view.isEnabled = saved.enabled
            view.isClickable = saved.clickable
            view.isFocusable = saved.focusable
            view.isLongClickable = saved.longClickable
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                restoreSubtree(view.getChildAt(i), isRoot = false)
            }
        }
    }

    private fun beginExpandTransition(anchor: View) {
        var target: ViewGroup? = anchor.parent as? ViewGroup
        var cur: View? = anchor
        while (cur?.parent is ViewGroup) {
            val p = cur.parent as ViewGroup
            if (p is ScrollView) {
                target = p.getChildAt(0) as? ViewGroup ?: p
                break
            }
            target = p
            cur = p
        }
        if (target != null && target.isAttachedToWindow) {
            try {
                TransitionManager.beginDelayedTransition(target, AutoTransition().setDuration(170L))
            } catch (_: Throwable) {
            }
        }
    }

    class ExpandableSwitchRow internal constructor(
        val root: LinearLayout,
        val headerRow: LinearLayout,
        val body: LinearLayout,
        private val switchView: Switch,
        private val counterView: TextView,
        private val chevronView: ImageView,
        private val bodyDivider: View,
        private var checked: Boolean,
        private var expanded: Boolean,
        private val onCheckedChanged: (Boolean) -> Unit,
        private val onExpandedChanged: ((Boolean) -> Unit)?
    ) {
        fun isChecked(): Boolean = checked
        fun isExpanded(): Boolean = expanded

        fun updateCounter(text: String?) {
            if (text.isNullOrBlank()) {
                counterView.visibility = View.GONE
            } else {
                counterView.text = text
                counterView.visibility = View.VISIBLE
                applyCounterTint()
            }
        }

        private fun applyCounterTint() {
            val accent = accentColor()
            val bg = if (checked) {
                PureThemePalette.withAlpha(accent, if (isDark()) 0x2C else 0x16)
            } else {
                PureThemePalette.withAlpha(textPrimary(), if (isDark()) 0x12 else 0x0A)
            }
            val fg = if (checked) accent else textSecondary()
            counterView.background = PureDrawableFactory.createPill(bg, 10f)
            counterView.setTextColor(fg)
        }

        fun setChecked(newChecked: Boolean, animate: Boolean = true, notify: Boolean = false) {
            if (checked == newChecked && !notify) return
            checked = newChecked
            switchView.setChecked(newChecked, animate)
            applyCounterTint()
            setSectionEnabled(body, newChecked)
            if (!newChecked && expanded) {
                setExpanded(false, animate = animate, notify = true)
            }
            if (notify) {
                onCheckedChanged(newChecked)
            }
        }

        fun setExpanded(newExpanded: Boolean, animate: Boolean = true, notify: Boolean = false) {
            if (expanded == newExpanded) return
            expanded = newExpanded
            if (animate) {
                beginExpandTransition(root)
                chevronView.animate().rotation(if (expanded) 180f else 0f).setDuration(170L).start()
            } else {
                chevronView.rotation = if (expanded) 180f else 0f
            }
            bodyDivider.visibility = if (expanded) View.VISIBLE else View.GONE
            body.visibility = if (expanded) View.VISIBLE else View.GONE
            if (notify) {
                onExpandedChanged?.invoke(expanded)
            }
        }
    }

    private class TitleWithCounterRow(
        context: Context,
        private val titleView: TextView,
        private val counterView: TextView,
        private val chevronView: ImageView
    ) : ViewGroup(context) {
        private val titleToCounterGap = AndroidUtilities.dp(8f)
        private val counterToChevronGap = AndroidUtilities.dp(2f)

        init {
            addView(titleView)
            addView(counterView)
            addView(chevronView)
        }

        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val availWidth = MeasureSpec.getSize(widthMeasureSpec)
            val widthMode = MeasureSpec.getMode(widthMeasureSpec)
            val wrapSpec = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)

            chevronView.measure(
                MeasureSpec.makeMeasureSpec(AndroidUtilities.dp(20f), MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(AndroidUtilities.dp(20f), MeasureSpec.EXACTLY)
            )
            var trailingW = chevronView.measuredWidth
            var maxChildH = chevronView.measuredHeight

            if (counterView.visibility != View.GONE) {
                counterView.measure(wrapSpec, wrapSpec)
                trailingW += counterToChevronGap + counterView.measuredWidth
                maxChildH = maxOf(maxChildH, counterView.measuredHeight)
            }

            val titleMaxW = (availWidth - trailingW - titleToCounterGap).coerceAtLeast(0)
            val titleWidthSpec = if (widthMode == MeasureSpec.UNSPECIFIED) {
                wrapSpec
            } else {
                MeasureSpec.makeMeasureSpec(titleMaxW, MeasureSpec.AT_MOST)
            }
            titleView.measure(titleWidthSpec, wrapSpec)
            maxChildH = maxOf(maxChildH, titleView.measuredHeight)

            val totalW = if (widthMode == MeasureSpec.EXACTLY) {
                availWidth
            } else {
                (titleView.measuredWidth + titleToCounterGap + trailingW).coerceAtMost(
                    if (widthMode == MeasureSpec.AT_MOST) availWidth else Int.MAX_VALUE
                )
            }
            setMeasuredDimension(totalW, maxChildH)
        }

        override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
            val h = b - t
            var x = 0
            val titleTop = (h - titleView.measuredHeight) / 2
            titleView.layout(x, titleTop, x + titleView.measuredWidth, titleTop + titleView.measuredHeight)
            x += titleView.measuredWidth + titleToCounterGap

            if (counterView.visibility != View.GONE) {
                val cTop = (h - counterView.measuredHeight) / 2
                counterView.layout(x, cTop, x + counterView.measuredWidth, cTop + counterView.measuredHeight)
                x += counterView.measuredWidth + counterToChevronGap
            }

            val chTop = (h - chevronView.measuredHeight) / 2
            chevronView.layout(x, chTop, x + chevronView.measuredWidth, chTop + chevronView.measuredHeight)
        }
    }

    /**
     * Native Telegram two-target expandable switch row:
     * - Left area (title + counter + dropdown arrow): expands/collapses nested options.
     * - Right switch: enables/disables the whole group (auto-collapses & locks body when OFF).
     */
    fun createExpandableSwitchRow(
        context: Context,
        title: String,
        counterText: String? = null,
        subtitle: String? = null,
        checked: Boolean,
        expandedInitial: Boolean = false,
        showDivider: Boolean = false,
        onExpandedChanged: ((Boolean) -> Unit)? = null,
        onCheckedChanged: (Boolean) -> Unit,
        buildBody: (LinearLayout) -> Unit
    ): ExpandableSwitchRow {
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }

        val headerRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = AndroidUtilities.dp(if (!subtitle.isNullOrBlank()) 60f else 52f)
        }

        val leftTap = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            background = createRowRipple()
            isClickable = true
            isFocusable = true
            setPadding(
                AndroidUtilities.dp(HORIZONTAL_PAD_DP),
                AndroidUtilities.dp(11f),
                AndroidUtilities.dp(10f),
                AndroidUtilities.dp(11f)
            )
            minimumHeight = AndroidUtilities.dp(if (!subtitle.isNullOrBlank()) 60f else 52f)
        }

        val titleView = TextView(context).apply {
            text = title
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, ROW_TITLE_SP)
            setTextColor(textPrimary())
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        val counterView = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f)
            typeface = AndroidUtilities.bold()
            setPadding(AndroidUtilities.dp(7f), AndroidUtilities.dp(2f), AndroidUtilities.dp(7f), AndroidUtilities.dp(2f))
            maxLines = 1
            visibility = if (counterText.isNullOrBlank()) View.GONE else View.VISIBLE
            text = counterText ?: ""
        }
        val chevron = ImageView(context).apply {
            setImageResource(R.drawable.ic_arrow_drop_down)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setColorFilter(textSecondary())
            rotation = if (expandedInitial) 180f else 0f
            isClickable = false
            isFocusable = false
        }
        val titleLine = TitleWithCounterRow(context, titleView, counterView, chevron)
        leftTap.addView(titleLine, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        if (!subtitle.isNullOrBlank()) {
            leftTap.addView(
                TextView(context).apply {
                    text = subtitle
                    setTextSize(TypedValue.COMPLEX_UNIT_DIP, ROW_SUBTITLE_SP)
                    setTextColor(textSecondary())
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                },
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = AndroidUtilities.dp(2f) }
            )
        }

        val verticalSep = View(context).apply {
            setBackgroundColor(dividerColor())
        }

        val switchTap = FrameLayout(context).apply {
            background = createRowRipple()
            isClickable = true
            isFocusable = true
            setPadding(
                AndroidUtilities.dp(12f),
                AndroidUtilities.dp(10f),
                AndroidUtilities.dp(HORIZONTAL_PAD_DP),
                AndroidUtilities.dp(10f)
            )
            minimumHeight = AndroidUtilities.dp(if (!subtitle.isNullOrBlank()) 60f else 52f)
        }
        val switchView = Switch(context).apply {
            setColors(
                Theme.key_switchTrack,
                Theme.key_switchTrackChecked,
                Theme.key_windowBackgroundWhite,
                Theme.key_windowBackgroundWhite
            )
            setChecked(checked, false)
            isClickable = false
            isFocusable = false
        }
        switchTap.addView(switchView, FrameLayout.LayoutParams(
            AndroidUtilities.dp(40f),
            AndroidUtilities.dp(24f),
            Gravity.CENTER
        ))

        headerRow.addView(leftTap, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        headerRow.addView(verticalSep, LinearLayout.LayoutParams(1, AndroidUtilities.dp(26f)))
        headerRow.addView(switchTap, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT))

        val bodyDivider = createDivider(context, HORIZONTAL_PAD_DP).apply {
            visibility = if (expandedInitial) View.VISIBLE else View.GONE
        }
        val bodyContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(PureThemePalette.withAlpha(textPrimary(), if (isDark()) 0x06 else 0x03))
            visibility = if (expandedInitial) View.VISIBLE else View.GONE
        }
        buildBody(bodyContainer)
        setSectionEnabled(bodyContainer, checked)

        val handle = ExpandableSwitchRow(
            root = root,
            headerRow = headerRow,
            body = bodyContainer,
            switchView = switchView,
            counterView = counterView,
            chevronView = chevron,
            bodyDivider = bodyDivider,
            checked = checked,
            expanded = expandedInitial,
            onCheckedChanged = onCheckedChanged,
            onExpandedChanged = onExpandedChanged
        )
        handle.updateCounter(counterText)

        leftTap.setOnClickListener {
            handle.setExpanded(!handle.isExpanded(), animate = true, notify = true)
        }
        switchTap.setOnClickListener {
            handle.setChecked(!handle.isChecked(), animate = true, notify = true)
        }

        root.addView(headerRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        root.addView(bodyDivider)
        root.addView(bodyContainer, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        if (showDivider) {
            root.addView(createDivider(context, HORIZONTAL_PAD_DP))
        }
        return handle
    }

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
        DesignStyle.MINIMAL_PILL -> 16f
        DesignStyle.CLASSIC -> 14f
    }

    fun buttonRadiusDp(): Float = when (style()) {
        DesignStyle.OLD_CLASSIC -> 6f
        DesignStyle.MINIMAL_PILL -> 22f
        DesignStyle.CLASSIC -> 12f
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
            setPadding(0, AndroidUtilities.dp(6f), 0, baseBottomPx)
        }
        val scroll = ScrollView(context).apply {
            isVerticalScrollBarEnabled = false
            clipToPadding = false
            setBackgroundColor(screenBackgroundColor())
            addView(content, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT.toFloat()))
        }
        ViewCompat.setOnApplyWindowInsetsListener(scroll) { _, insets ->
            val bottomInset = insets.getInsets(WindowInsetsCompat.Type.navigationBars() or WindowInsetsCompat.Type.ime()).bottom
            content.setPadding(0, AndroidUtilities.dp(6f), 0, baseBottomPx + bottomInset)
            insets
        }
        // Automatically scroll to and gently flash a searched setting row if opened from global search.
        val pendingQuery = com.balgram.pure.ui.search.BalgramSettingsSearchIndex.consumePendingHighlight()
        if (!pendingQuery.isNullOrBlank()) {
            scroll.postDelayed({
                highlightAndScrollToQuery(scroll, content, pendingQuery)
            }, 220L)
        }
        return scroll to content
    }

    fun refreshScaffold(scroll: ScrollView?, actionBar: ActionBar?) {
        scroll?.setBackgroundColor(screenBackgroundColor())
        actionBar?.let { PureUiStyleHelper.applyActionBarStyle(it) }
    }

    fun createSectionHeader(context: Context, title: String, topDp: Float = 16f): TextView {
        val margin = sideMarginPx()
        return TextView(context).apply {
            text = title
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, SECTION_HEADER_SP)
            typeface = AndroidUtilities.bold()
            setTextColor(accentColor())
            setPadding(
                margin + AndroidUtilities.dp(HORIZONTAL_PAD_DP),
                AndroidUtilities.dp(topDp),
                margin + AndroidUtilities.dp(HORIZONTAL_PAD_DP),
                AndroidUtilities.dp(7f)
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

    fun createDivider(context: Context, startInsetDp: Float = HORIZONTAL_PAD_DP): View {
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
        sizeDp: Float = 32f,
        radiusDp: Float = 9f,
        bgAlpha: Int = 0x20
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
        val iconPx = AndroidUtilities.dp((sizeDp * 0.60f).coerceAtLeast(18f))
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
     * Navigation / value row. Supply iconRes ONLY on navigator hub screens.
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
                AndroidUtilities.dp(HORIZONTAL_PAD_DP),
                AndroidUtilities.dp(11f),
                AndroidUtilities.dp(if (showChevron) 12f else HORIZONTAL_PAD_DP),
                AndroidUtilities.dp(11f)
            )
            minimumHeight = AndroidUtilities.dp(if (subtitle != null) 60f else 50f)
        }

        if (iconRes != 0) {
            val badge = createIconBadge(context, iconRes, iconTint)
            (badge.layoutParams as LinearLayout.LayoutParams).rightMargin = AndroidUtilities.dp(14f)
            row.addView(badge)
        }

        val textCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        textCol.addView(TextView(context).apply {
            text = title
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, ROW_TITLE_SP)
            setTextColor(titleColor)
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            setLineSpacing(AndroidUtilities.dpf2(1f), 1.0f)
        })
        if (!subtitle.isNullOrBlank()) {
            textCol.addView(TextView(context).apply {
                text = subtitle
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, ROW_SUBTITLE_SP)
                setTextColor(textSecondary())
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                setLineSpacing(AndroidUtilities.dpf2(1.5f), 1.0f)
            }, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = AndroidUtilities.dp(2f) })
        }
        row.addView(textCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        if (!value.isNullOrBlank()) {
            row.addView(TextView(context).apply {
                text = value
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, ROW_VALUE_SP)
                setTextColor(valueColor ?: accentColor())
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                gravity = Gravity.END
                maxWidth = AndroidUtilities.dp(144f)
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
                alpha = 0.7f
            }
            row.addView(arrow, LinearLayout.LayoutParams(
                AndroidUtilities.dp(18f),
                AndroidUtilities.dp(18f)
            ).apply { leftMargin = AndroidUtilities.dp(4f) })
        }

        wrapper.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        if (showDivider) {
            wrapper.addView(createDivider(context, if (iconRes != 0) 62f else HORIZONTAL_PAD_DP))
        }
        return wrapper
    }

    /**
     * Plain left-aligned action row (no icon, no chevron) for actions like Clear Cache / Reset.
     */
    fun createActionRow(
        context: Context,
        title: String,
        subtitle: String? = null,
        titleColor: Int = accentColor(),
        showDivider: Boolean = false,
        onClick: () -> Unit
    ): LinearLayout = createNavRow(
        context = context,
        title = title,
        subtitle = subtitle,
        titleColor = titleColor,
        showChevron = false,
        showDivider = showDivider,
        onClick = onClick
    )

    /**
     * Native Telegram toggle switch row. Always iconless inside sub-screens for uniform 16dp alignment.
     */
    fun createSwitchRow(
        context: Context,
        title: String,
        subtitle: String? = null,
        checked: Boolean,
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
                AndroidUtilities.dp(HORIZONTAL_PAD_DP),
                AndroidUtilities.dp(11f),
                AndroidUtilities.dp(HORIZONTAL_PAD_DP),
                AndroidUtilities.dp(11f)
            )
            minimumHeight = AndroidUtilities.dp(if (subtitle != null) 60f else 50f)
        }

        val textCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        textCol.addView(TextView(context).apply {
            text = title
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, ROW_TITLE_SP)
            setTextColor(textPrimary())
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            setLineSpacing(AndroidUtilities.dpf2(1f), 1.0f)
        })
        if (!subtitle.isNullOrBlank()) {
            textCol.addView(TextView(context).apply {
                text = subtitle
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, ROW_SUBTITLE_SP)
                setTextColor(textSecondary())
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                setLineSpacing(AndroidUtilities.dpf2(1.5f), 1.0f)
            }, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = AndroidUtilities.dp(2f) })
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
        ).apply { leftMargin = AndroidUtilities.dp(14f) })

        wrapper.setOnClickListener {
            currentChecked = !currentChecked
            switchView.setChecked(currentChecked, true)
            onToggle(currentChecked)
        }

        wrapper.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        if (showDivider) {
            wrapper.addView(createDivider(context, HORIZONTAL_PAD_DP))
        }
        return wrapper
    }

    /**
     * Toggle switch row with a clean native outline icon (for dedicated screens like Message Menu items).
     */
    fun createIconSwitchRow(
        context: Context,
        iconRes: Int,
        title: String,
        subtitle: String? = null,
        checked: Boolean,
        iconTint: Int = textSecondary(),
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
                AndroidUtilities.dp(HORIZONTAL_PAD_DP),
                AndroidUtilities.dp(10f),
                AndroidUtilities.dp(HORIZONTAL_PAD_DP),
                AndroidUtilities.dp(10f)
            )
            minimumHeight = AndroidUtilities.dp(if (subtitle != null) 58f else 50f)
        }
        val iconView = ImageView(context).apply {
            setImageResource(iconRes)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setColorFilter(iconTint)
            isClickable = false
            isFocusable = false
        }
        row.addView(iconView, LinearLayout.LayoutParams(
            AndroidUtilities.dp(24f),
            AndroidUtilities.dp(24f)
        ).apply { rightMargin = AndroidUtilities.dp(16f) })

        val textCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        textCol.addView(TextView(context).apply {
            text = title
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, ROW_TITLE_SP)
            setTextColor(textPrimary())
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
        })
        if (!subtitle.isNullOrBlank()) {
            textCol.addView(TextView(context).apply {
                text = subtitle
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, ROW_SUBTITLE_SP)
                setTextColor(textSecondary())
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
            }, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = AndroidUtilities.dp(2f) })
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
        ).apply { leftMargin = AndroidUtilities.dp(14f) })

        wrapper.setOnClickListener {
            currentChecked = !currentChecked
            switchView.setChecked(currentChecked, true)
            onToggle(currentChecked)
        }

        wrapper.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        if (showDivider) {
            wrapper.addView(createDivider(context, 56f))
        }
        return wrapper
    }

    /**
     * Native Telegram radio row (left-aligned 16dp, no icon).
     */
    fun createRadioRow(
        context: Context,
        title: String,
        subtitle: String? = null,
        selected: Boolean,
        accent: Int = accentColor(),
        showDivider: Boolean = false,
        onClick: () -> Unit
    ): LinearLayout {
        val wrapper = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = createRowRipple()
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(
                AndroidUtilities.dp(HORIZONTAL_PAD_DP),
                AndroidUtilities.dp(11f),
                AndroidUtilities.dp(HORIZONTAL_PAD_DP),
                AndroidUtilities.dp(11f)
            )
            minimumHeight = AndroidUtilities.dp(if (subtitle != null) 58f else 50f)
        }
        val col = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        col.addView(TextView(context).apply {
            text = title
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, ROW_TITLE_SP)
            setTextColor(textPrimary())
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
        })
        if (!subtitle.isNullOrBlank()) {
            col.addView(TextView(context).apply {
                text = subtitle
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, ROW_SUBTITLE_SP)
                setTextColor(textSecondary())
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
                setLineSpacing(AndroidUtilities.dpf2(1.5f), 1.0f)
            }, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = AndroidUtilities.dp(2f) })
        }
        row.addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val radio = RadioButton(context).apply {
            setSize(AndroidUtilities.dp(20f))
            setColor(Theme.getColor(Theme.key_radioBackground), accent)
            setChecked(selected, false)
            isClickable = false
            isFocusable = false
        }
        row.addView(radio, LinearLayout.LayoutParams(
            AndroidUtilities.dp(24f),
            AndroidUtilities.dp(24f)
        ).apply { leftMargin = AndroidUtilities.dp(14f) })

        wrapper.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        if (showDivider) {
            wrapper.addView(createDivider(context, HORIZONTAL_PAD_DP))
        }
        return wrapper
    }

    /**
     * Unified slider row aligned at 16dp with title + value readout + accent SeekBar.
     */
    fun createSliderRow(
        context: Context,
        title: String,
        valueText: String,
        min: Int,
        max: Int,
        current: Int,
        accent: Int = accentColor(),
        onStopTracking: ((Int) -> Unit)? = null,
        onProgressChanged: (Int) -> Unit
    ): Pair<LinearLayout, TextView> {
        val wrap = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                AndroidUtilities.dp(HORIZONTAL_PAD_DP),
                AndroidUtilities.dp(12f),
                AndroidUtilities.dp(HORIZONTAL_PAD_DP),
                AndroidUtilities.dp(10f)
            )
        }
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(TextView(context).apply {
            text = title
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, ROW_TITLE_SP)
            setTextColor(textPrimary())
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val valueView = TextView(context).apply {
            text = valueText
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, ROW_VALUE_SP)
            setTextColor(accent)
        }
        header.addView(valueView, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { leftMargin = AndroidUtilities.dp(10f) })
        wrap.addView(header, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        val seek = SeekBar(context).apply {
            this.max = (max - min).coerceAtLeast(1)
            progress = (current - min).coerceIn(0, this.max)
            progressTintList = ColorStateList.valueOf(accent)
            thumbTintList = ColorStateList.valueOf(accent)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser) onProgressChanged(min + progress)
                }

                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {
                    onStopTracking?.invoke(min + (seekBar?.progress ?: 0))
                }
            })
        }
        wrap.addView(seek, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = AndroidUtilities.dp(4f) })

        return wrap to valueView
    }

    /**
     * Compact status/selector pill chip with optional indicator dot.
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
            PureThemePalette.withAlpha(activeAccent, if (isDark()) 0x2E else 0x1A)
        } else {
            PureThemePalette.withAlpha(textPrimary(), if (isDark()) 0x10 else 0x08)
        }
        val fg = if (active) activeAccent else textPrimary()
        val radius = if (isOldClassic()) 6f else 18f
        return LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = PureDrawableFactory.createRoundedRipple(bg, selectorColor(), radius)
            setPadding(
                AndroidUtilities.dp(10f),
                AndroidUtilities.dp(8f),
                AndroidUtilities.dp(10f),
                AndroidUtilities.dp(8f)
            )
            minimumHeight = AndroidUtilities.dp(34f)
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }

            if (dotColor != 0) {
                val dot = createStatusDot(context, dotColor, 7f)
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
     * Primary full-width action button.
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
            setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(10f), AndroidUtilities.dp(16f), AndroidUtilities.dp(10f))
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
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f)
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
     * Secondary tonal button.
     */
    fun createSecondaryButton(
        context: Context,
        label: String,
        tintColor: Int = accentColor(),
        onClick: () -> Unit
    ): TextView {
        val bg = PureThemePalette.withAlpha(tintColor, if (isDark()) 0x24 else 0x14)
        val radius = buttonRadiusDp()
        return TextView(context).apply {
            text = label
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f)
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
     * Collapsible section row (iconless) with optional counter badge, embeddable inside any card.
     */
    fun createCollapsibleRow(
        context: Context,
        title: String,
        counterText: String? = null,
        subtitle: String? = null,
        expandedInitial: Boolean = false,
        showDivider: Boolean = false,
        onToggle: ((Boolean) -> Unit)? = null,
        buildBody: (LinearLayout) -> Unit
    ): Pair<LinearLayout, TextView> {
        var expanded = expandedInitial
        val root = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }

        val headerRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = createRowRipple()
            setPadding(
                AndroidUtilities.dp(HORIZONTAL_PAD_DP),
                AndroidUtilities.dp(11f),
                AndroidUtilities.dp(14f),
                AndroidUtilities.dp(11f)
            )
            minimumHeight = AndroidUtilities.dp(if (!subtitle.isNullOrBlank()) 58f else 52f)
            isClickable = true
            isFocusable = true
        }
        val titleCol = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        val titleView = TextView(context).apply {
            text = title
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, ROW_TITLE_SP)
            setTextColor(textPrimary())
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        val counterView = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f)
            typeface = AndroidUtilities.bold()
            setTextColor(textSecondary())
            background = PureDrawableFactory.createPill(
                PureThemePalette.withAlpha(textPrimary(), if (isDark()) 0x12 else 0x0A),
                10f
            )
            setPadding(AndroidUtilities.dp(7f), AndroidUtilities.dp(2f), AndroidUtilities.dp(7f), AndroidUtilities.dp(2f))
            maxLines = 1
            text = counterText ?: ""
            visibility = if (counterText.isNullOrBlank()) View.GONE else View.VISIBLE
        }
        val chevron = ImageView(context).apply {
            setImageResource(R.drawable.ic_arrow_drop_down)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setColorFilter(textSecondary())
            rotation = if (expanded) 180f else 0f
            isClickable = false
            isFocusable = false
        }
        titleCol.addView(
            TitleWithCounterRow(context, titleView, counterView, chevron),
            LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT)
        )
        if (!subtitle.isNullOrBlank()) {
            titleCol.addView(TextView(context).apply {
                text = subtitle
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, ROW_SUBTITLE_SP)
                setTextColor(textSecondary())
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = AndroidUtilities.dp(2f) })
        }
        headerRow.addView(titleCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val bodyDivider = createDivider(context, HORIZONTAL_PAD_DP).apply {
            visibility = if (expanded) View.VISIBLE else View.GONE
        }
        val bodyContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(PureThemePalette.withAlpha(textPrimary(), if (isDark()) 0x06 else 0x03))
            visibility = if (expanded) View.VISIBLE else View.GONE
        }
        buildBody(bodyContainer)

        headerRow.setOnClickListener {
            expanded = !expanded
            beginExpandTransition(root)
            chevron.animate().rotation(if (expanded) 180f else 0f).setDuration(170L).start()
            bodyDivider.visibility = if (expanded) View.VISIBLE else View.GONE
            bodyContainer.visibility = if (expanded) View.VISIBLE else View.GONE
            onToggle?.invoke(expanded)
        }

        root.addView(headerRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        root.addView(bodyDivider)
        root.addView(bodyContainer, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        if (showDivider) {
            root.addView(createDivider(context, HORIZONTAL_PAD_DP))
        }
        return root to counterView
    }

    /**
     * Collapsible section card (iconless inside sub-screens).
     */
    fun createCollapsibleCard(
        context: Context,
        title: String,
        subtitle: String? = null,
        expandedInitial: Boolean = false,
        onToggle: ((Boolean) -> Unit)? = null,
        buildBody: (LinearLayout) -> Unit
    ): LinearLayout {
        val card = createCard(context)
        val (row, _) = createCollapsibleRow(
            context = context,
            title = title,
            subtitle = subtitle,
            expandedInitial = expandedInitial,
            showDivider = false,
            onToggle = onToggle,
            buildBody = buildBody
        )
        card.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        return card
    }

    /**
     * Compact pill badge/tag (e.g. "REGEX", "СЛОВО", version).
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
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, ROW_SUBTITLE_SP)
            setTextColor(textSecondary())
            setLineSpacing(AndroidUtilities.dpf2(2f), 1.0f)
            setPadding(
                m + AndroidUtilities.dp(HORIZONTAL_PAD_DP),
                AndroidUtilities.dp(topDp),
                m + AndroidUtilities.dp(HORIZONTAL_PAD_DP),
                AndroidUtilities.dp(bottomDp)
            )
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

    /**
     * Theme-aware single choice dialog using Telegram's native RadioButton.
     */
    fun showSingleChoiceDialog(
        context: Context,
        title: String,
        items: Array<String>,
        selectedIndex: Int,
        onSelected: (Int) -> Unit
    ) {
        val accent = accentColor()
        val list = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, AndroidUtilities.dp(6f), 0, AndroidUtilities.dp(4f))
        }
        var dialogRef: AlertDialog? = null
        items.forEachIndexed { idx, label ->
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = createRowRipple()
                isClickable = true
                isFocusable = true
                setPadding(
                    AndroidUtilities.dp(20f),
                    AndroidUtilities.dp(12f),
                    AndroidUtilities.dp(20f),
                    AndroidUtilities.dp(12f)
                )
                setOnClickListener {
                    dialogRef?.dismiss()
                    onSelected(idx)
                }
            }
            val radio = RadioButton(context).apply {
                setSize(AndroidUtilities.dp(20f))
                setColor(Theme.getColor(Theme.key_radioBackground), accent)
                setChecked(idx == selectedIndex, false)
                isClickable = false
                isFocusable = false
            }
            row.addView(radio, LinearLayout.LayoutParams(
                AndroidUtilities.dp(24f),
                AndroidUtilities.dp(24f)
            ).apply { rightMargin = AndroidUtilities.dp(14f) })
            row.addView(TextView(context).apply {
                text = label
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, ROW_TITLE_SP)
                setTextColor(textPrimary())
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            list.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        }
        val scroll = ScrollView(context).apply { addView(list) }
        dialogRef = AlertDialog.Builder(context)
            .setTitle(title)
            .setView(scroll)
            .setNegativeButton(com.balgram.pure.i18n.BalgramLocale.tr("Отмена", "Cancel"), null)
            .create()
        dialogRef.show()
    }

    private fun highlightAndScrollToQuery(scroll: ScrollView, root: ViewGroup, query: String) {
        val needle = query.trim().lowercase()
        if (needle.isEmpty()) return
        val match = findFirstMatchingTextView(root, needle) ?: return
        val targetRow = (match.parent as? View)?.let { p ->
            if (p.parent is ViewGroup && p.height < AndroidUtilities.dp(120f)) p.parent as View else p
        } ?: match
        try {
            val rect = android.graphics.Rect()
            targetRow.getDrawingRect(rect)
            root.offsetDescendantRectToMyCoords(targetRow, rect)
            val scrollY = (rect.top - AndroidUtilities.dp(88f)).coerceAtLeast(0)
            scroll.smoothScrollTo(0, scrollY)

            val flashColor = PureThemePalette.withAlpha(accentColor(), if (isDark()) 0x38 else 0x22)
            val origBg = targetRow.background
            val anim = android.animation.ValueAnimator.ofFloat(1f, 0f).apply {
                duration = 950L
                startDelay = 120L
                addUpdateListener { va ->
                    val f = va.animatedValue as Float
                    if (f <= 0.01f) {
                        targetRow.background = origBg
                    } else {
                        val a = ((Color.alpha(flashColor) * f).toInt()).coerceIn(0, 255)
                        targetRow.setBackgroundColor(Color.argb(a, Color.red(flashColor), Color.green(flashColor), Color.blue(flashColor)))
                    }
                }
            }
            anim.start()
        } catch (_: Throwable) {
        }
    }

    private fun findFirstMatchingTextView(view: View, needle: String): TextView? {
        if (view is TextView) {
            val txt = view.text?.toString()?.lowercase().orEmpty()
            if (txt.isNotEmpty() && txt.contains(needle)) {
                return view
            }
        }
        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                val found = findFirstMatchingTextView(view.getChildAt(i), needle)
                if (found != null) return found
            }
        }
        return null
    }
}
