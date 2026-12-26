package com.balgram.pure.ui.theme

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.config.BalgramConfig.DesignStyle
import org.telegram.messenger.AndroidUtilities
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Stories.recorder.ButtonWithCounterView

/**
 * UI geometry helper for Classic / Old Classic / Minimal Pill modes.
 * Every helper restores stock appearance in CLASSIC mode so stock Telegram remains 100% untouched.
 */
object PureUiStyleHelper {

    @JvmStatic
    fun getDesignStyle(): DesignStyle = BalgramConfig.getDesignStyle()

    @JvmStatic
    fun isClassic(): Boolean = getDesignStyle() == DesignStyle.CLASSIC

    @JvmStatic
    fun isOldClassic(): Boolean = getDesignStyle() == DesignStyle.OLD_CLASSIC

    @JvmStatic
    fun isMinimalPill(): Boolean = getDesignStyle() == DesignStyle.MINIMAL_PILL

    @JvmStatic
    fun adjustSettingsRowHeightDp(defaultDp: Int): Int {
        return when (getDesignStyle()) {
            DesignStyle.CLASSIC -> defaultDp
            DesignStyle.OLD_CLASSIC -> (defaultDp - 6).coerceAtLeast(42)
            DesignStyle.MINIMAL_PILL -> (defaultDp + 4).coerceAtMost(60)
        }
    }

    @JvmStatic
    fun adjustShadowHeightDp(defaultDp: Int): Int {
        return when (getDesignStyle()) {
            DesignStyle.CLASSIC -> defaultDp
            DesignStyle.OLD_CLASSIC -> defaultDp.coerceAtMost(6)
            DesignStyle.MINIMAL_PILL -> defaultDp.coerceAtLeast(10)
        }
    }

    @JvmStatic
    fun getBottomTabsHeightDp(stockHeightDp: Int): Int {
        return when (getDesignStyle()) {
            DesignStyle.OLD_CLASSIC -> 0
            DesignStyle.MINIMAL_PILL -> 78
            DesignStyle.CLASSIC -> stockHeightDp
        }
    }

    @JvmStatic
    fun getFloatingButtonOffsetDp(stockOffsetDp: Int): Int {
        return when (getDesignStyle()) {
            DesignStyle.OLD_CLASSIC -> 0
            DesignStyle.MINIMAL_PILL -> 84
            DesignStyle.CLASSIC -> stockOffsetDp
        }
    }

    /**
     * Styles standard ActionBars (and keeps glass ActionBars transparent so no
     * square background leaks behind rounded glass/pill menu icons).
     */
    @JvmStatic
    fun applyActionBarStyle(actionBar: ActionBar?) {
        if (actionBar == null) return
        val style = getDesignStyle()
        if (style == DesignStyle.CLASSIC && !PureThemeManager.isOverrideActive()) return

        val bgColor = Theme.getColor(Theme.key_actionBarDefault)
        actionBar.setTitleColor(Theme.getColor(Theme.key_actionBarDefaultTitle))
        actionBar.setSubtitleColor(Theme.getColor(Theme.key_actionBarDefaultSubtitle))
        actionBar.setItemsColor(Theme.getColor(Theme.key_actionBarDefaultIcon), false)
        actionBar.setItemsBackgroundColor(Theme.getColor(Theme.key_actionBarDefaultSelector), false)
        actionBar.backButtonImageView?.setColorFilter(Theme.getColor(Theme.key_actionBarDefaultIcon))

        if (actionBar.isGlassMode && style != DesignStyle.OLD_CLASSIC) {
            actionBar.setBackgroundColor(Color.TRANSPARENT)
            actionBar.background = null
            actionBar.setCastShadows(false)
            actionBar.updateColors()
            return
        }

        if (style == DesignStyle.OLD_CLASSIC) {
            val lineH = AndroidUtilities.dp(1f).coerceAtLeast(1)
            actionBar.setBackgroundColor(bgColor)
            actionBar.background = FlatHeaderBackgroundDrawable(
                bgColor,
                Theme.getColor(Theme.key_divider),
                lineH
            )
            actionBar.setCastShadows(false)
            actionBar.elevation = 0f
        } else if (style == DesignStyle.MINIMAL_PILL) {
            actionBar.setBackgroundColor(bgColor)
            actionBar.setCastShadows(false)
        } else {
            actionBar.setBackgroundColor(bgColor)
        }
    }

    /**
     * Flat full-width header background with a crisp bottom divider (no muddy gradient shadow
     * and no LayerDrawable negative-inset quirks).
     */
    private class FlatHeaderBackgroundDrawable(
        private val bgColor: Int,
        private val dividerColor: Int,
        private val dividerHeightPx: Int
    ) : Drawable() {
        private val bgPaint = Paint().apply { color = bgColor }
        private val linePaint = Paint().apply { color = dividerColor }

        override fun draw(canvas: Canvas) {
            val b = bounds
            canvas.drawRect(b, bgPaint)
            if (dividerHeightPx > 0) {
                canvas.drawRect(
                    b.left.toFloat(),
                    (b.bottom - dividerHeightPx).toFloat(),
                    b.right.toFloat(),
                    b.bottom.toFloat(),
                    linePaint
                )
            }
        }

        override fun setAlpha(alpha: Int) {
            bgPaint.alpha = alpha
            linePaint.alpha = alpha
        }

        override fun setColorFilter(colorFilter: ColorFilter?) {
            bgPaint.colorFilter = colorFilter
            linePaint.colorFilter = colorFilter
        }

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.OPAQUE
    }

    @JvmStatic
    fun adjustSectionPadding(defaultPadding: Int): Int = if (isOldClassic()) 0 else defaultPadding

    @JvmStatic
    fun adjustSectionRadius(defaultRadius: Float): Float = if (isOldClassic()) 0f else defaultRadius

    @JvmStatic
    fun shouldDisableSimpleActionBarGlass(): Boolean = isOldClassic()

    @JvmStatic
    fun shouldHideFloatingSearchField(): Boolean = isOldClassic()

    @JvmStatic
    fun shouldDisableSettingCellIconBackground(): Boolean = isOldClassic()

    /**
     * Styles ProfileActivity's "Add Story / Save" bottom button as a flat wide rectangular
     * button in Old Classic mode (zero glass pill padding).
     */
    @JvmStatic
    fun styleProfileBottomButton(buttonWrapper: View?, innerButton: View?) {
        if (!isOldClassic() || buttonWrapper == null) return
        val accent = PureThemeManager.getEffectiveAccentColor()
        val palette = PureThemeManager.getActivePalette()
        val btnBg = palette?.buttonBg ?: accent
        val btnText = palette?.buttonText ?: PureThemeManager.getOnAccentColor(btnBg)
        val pressed = PureThemePalette.mix(
            btnBg,
            if (PureThemeManager.isDarkThemeOverride() == true) 0xFFFFFFFF.toInt() else 0xFF000000.toInt(),
            0.14f
        )
        buttonWrapper.background = PureDrawableFactory.createRoundedRipple(btnBg, pressed, 4f)
        buttonWrapper.setPadding(0, 0, 0, 0)
        buttonWrapper.elevation = 0f
        (buttonWrapper.layoutParams as? FrameLayout.LayoutParams)?.let { lp ->
            lp.width = ViewGroup.LayoutParams.MATCH_PARENT
            lp.height = AndroidUtilities.dp(44f)
            val m = AndroidUtilities.dp(12f)
            lp.leftMargin = m
            lp.rightMargin = m
            lp.bottomMargin = AndroidUtilities.dp(8f)
            lp.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            buttonWrapper.layoutParams = lp
        }
        if (innerButton is ButtonWithCounterView) {
            innerButton.setRoundRadius(4)
            innerButton.setBackgroundColor(Color.TRANSPARENT)
            innerButton.setTextColor(btnText)
            innerButton.setPadding(AndroidUtilities.dp(16f), 0, AndroidUtilities.dp(16f), 0)
        }
    }

    /**
     * Styles the circular camera FAB on SettingsActivity's avatar in Old Classic mode.
     */
    @JvmStatic
    fun applySettingsCameraButtonStyle(
        cameraButton: View?,
        cameraBackground: View?,
        cameraImageView: ImageView?
    ) {
        if (!isOldClassic()) return
        val ringColor = Theme.getColor(Theme.key_windowBackgroundWhite)
        val palette = PureThemeManager.getActivePalette()
        val accent = palette?.buttonBg ?: PureThemeManager.getEffectiveAccentColor()
        val onAccent = palette?.buttonText ?: PureThemeManager.getOnAccentColor(accent)
        cameraButton?.background = PureDrawableFactory.createCircle(ringColor)
        cameraBackground?.background = PureDrawableFactory.createCircle(accent)
        cameraImageView?.setColorFilter(onAccent)
    }

    /**
     * Used inside ChatActivity when calling actionBar.setupGlass(...).
     * In OLD_CLASSIC, disables floating glass pills completely and uses a flat full-width toolbar.
     */
    @JvmStatic
    fun shouldDisableActionBarGlass(): Boolean = isOldClassic()

    /**
     * Styles the bottom MainTabsLayout according to the active design mode and theme.
     * ALWAYS recreates the background drawable so no previous theme color ever sticks!
     */
    @JvmStatic
    @JvmOverloads
    fun applyMainTabsStyle(
        tabsView: View?,
        stockGlassDrawable: Drawable? = null,
        fadeView: View? = null,
        tabsViewWrapper: View? = null
    ) {
        if (tabsView == null) return
        val lp = tabsView.layoutParams as? ViewGroup.MarginLayoutParams
        when (getDesignStyle()) {
            DesignStyle.CLASSIC -> {
                tabsViewWrapper?.visibility = View.VISIBLE
                tabsView.visibility = View.VISIBLE
                if (stockGlassDrawable != null) {
                    tabsView.background = stockGlassDrawable
                }
                tabsView.setPadding(
                    AndroidUtilities.dp(8f),
                    AndroidUtilities.dp(8f),
                    AndroidUtilities.dp(8f),
                    AndroidUtilities.dp(8f)
                )
                if (lp != null) {
                    lp.leftMargin = 0
                    lp.rightMargin = 0
                    lp.bottomMargin = 0
                    lp.height = AndroidUtilities.dp(72f)
                    tabsView.layoutParams = lp
                }
                fadeView?.visibility = View.VISIBLE
            }
            DesignStyle.OLD_CLASSIC -> {
                // Hide bottom dock bar completely in Old Classic — navigation moves to side DrawerLayout!
                tabsView.visibility = View.GONE
                tabsViewWrapper?.visibility = View.GONE
                fadeView?.visibility = View.GONE
            }
            DesignStyle.MINIMAL_PILL -> {
                tabsViewWrapper?.visibility = View.VISIBLE
                tabsView.visibility = View.VISIBLE
                val palette = PureThemeManager.getActivePalette()
                val surface = palette?.surface ?: Theme.getColor(Theme.key_windowBackgroundWhite)
                tabsView.background = PureDrawableFactory.createPill(surface, 30f)
                tabsView.elevation = 0f
                tabsView.setPadding(
                    AndroidUtilities.dp(8f),
                    AndroidUtilities.dp(6f),
                    AndroidUtilities.dp(8f),
                    AndroidUtilities.dp(6f)
                )
                if (lp != null) {
                    val hMargin = AndroidUtilities.dp(14f)
                    lp.leftMargin = hMargin
                    lp.rightMargin = hMargin
                    lp.bottomMargin = AndroidUtilities.dp(10f)
                    lp.width = ViewGroup.LayoutParams.MATCH_PARENT
                    lp.height = AndroidUtilities.dp(62f)
                    tabsView.layoutParams = lp
                }
                fadeView?.visibility = View.GONE
            }
        }
        ClassicDrawerHelper.syncLockState()
        tabsView.invalidate()
    }

    @JvmStatic
    fun getChatInputBackgroundColor(): Int {
        val palette = PureThemeManager.getActivePalette()
        if (palette != null) {
            return if (isMinimalPill()) palette.inputPill else palette.surface
        }
        return Theme.getColor(Theme.key_chat_messagePanelBackground)
    }

    @JvmStatic
    fun getChatPillColor(): Int {
        val palette = PureThemeManager.getActivePalette()
        if (palette != null) return palette.surface
        return Theme.getColor(Theme.key_actionBarDefault)
    }

    @JvmStatic
    fun getScreenBackgroundColor(): Int {
        val palette = PureThemeManager.getActivePalette()
        if (palette != null) {
            return if (isMinimalPill()) palette.background else palette.surfaceMuted
        }
        return Theme.getColor(Theme.key_windowBackgroundGray)
    }

    @JvmStatic
    fun getCardBackgroundColor(): Int {
        val palette = PureThemeManager.getActivePalette()
        if (palette != null) return palette.surface
        return Theme.getColor(Theme.key_windowBackgroundWhite)
    }

    @JvmStatic
    fun getElevatedSurfaceColor(): Int {
        val palette = PureThemeManager.getActivePalette()
        if (palette != null) return palette.surfaceElevated
        return Theme.getColor(Theme.key_dialogBackground)
    }

    @JvmStatic
    fun createSectionCardBackground(
        radiusDp: Float = 18f,
        isTop: Boolean = true,
        isBottom: Boolean = true
    ): Drawable {
        val cardBg = getCardBackgroundColor()
        val selector = Theme.getColor(Theme.key_listSelector)
        return when (getDesignStyle()) {
            DesignStyle.CLASSIC -> PureDrawableFactory.createRoundedRipple(cardBg, selector, 0f)
            DesignStyle.OLD_CLASSIC -> PureDrawableFactory.createRoundedRipple(cardBg, selector, 0f)
            DesignStyle.MINIMAL_PILL -> {
                val top = if (isTop) radiusDp else 0f
                val bottom = if (isBottom) radiusDp else 0f
                PureDrawableFactory.createRoundedRipple(cardBg, selector, top, top, bottom, bottom)
            }
        }
    }

    @JvmStatic
    fun applyCardItemMargins(view: View, horizontalDp: Int = 12) {
        val lp = view.layoutParams as? ViewGroup.MarginLayoutParams ?: return
        val margin = if (isMinimalPill()) AndroidUtilities.dp(horizontalDp.toFloat()) else 0
        if (lp.leftMargin != margin || lp.rightMargin != margin) {
            lp.leftMargin = margin
            lp.rightMargin = margin
            view.layoutParams = lp
        }
    }

    @JvmStatic
    fun getCornerRadiusDp(defaultMinimalDp: Float = 18f): Float {
        return when (getDesignStyle()) {
            DesignStyle.CLASSIC -> 12f
            DesignStyle.OLD_CLASSIC -> 2f
            DesignStyle.MINIMAL_PILL -> defaultMinimalDp
        }
    }

    @JvmStatic
    fun createSearchFieldBackground(context: Context): Drawable {
        val palette = PureThemeManager.getActivePalette()
        val bg = palette?.surface ?: Theme.getColor(Theme.key_windowBackgroundWhite)
        return when (getDesignStyle()) {
            DesignStyle.OLD_CLASSIC -> PureDrawableFactory.createStrokeRoundedRect(
                bg,
                Theme.getColor(Theme.key_divider),
                1f,
                4f
            )
            DesignStyle.MINIMAL_PILL -> PureDrawableFactory.createPill(bg, 22f)
            DesignStyle.CLASSIC -> PureDrawableFactory.createRoundedRect(bg, 18f)
        }
    }

    private val dialogCardPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    private val dialogCardRect = android.graphics.RectF()

    @JvmStatic
    fun drawDialogCardBackground(canvas: android.graphics.Canvas, width: Int, height: Int) {
        if (!isMinimalPill()) return
        val palette = PureThemeManager.getActivePalette()
        val bg = palette?.background ?: Theme.getColor(Theme.key_windowBackgroundGray)
        val card = palette?.surface ?: Theme.getColor(Theme.key_windowBackgroundWhite)
        // Clear full row with screen background, then draw distinct matte rounded card
        dialogCardPaint.color = bg
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), dialogCardPaint)
        dialogCardPaint.color = card
        val hMargin = AndroidUtilities.dpf2(8f)
        val vMargin = AndroidUtilities.dpf2(2.5f)
        val radius = AndroidUtilities.dpf2(16f)
        dialogCardRect.set(hMargin, vMargin, width - hMargin, height - vMargin)
        canvas.drawRoundRect(dialogCardRect, radius, radius, dialogCardPaint)
    }

    @JvmStatic
    fun shouldSkipDialogDivider(): Boolean = isMinimalPill()

    /**
     * Visual styling for TextSettingsCell / DialogCell in Minimal Pill vs Old Classic.
     * In CLASSIC mode it is strictly a no-op.
     */
    @JvmStatic
    fun createCellBackgroundIfNeeded(): Drawable? {
        return when (getDesignStyle()) {
            DesignStyle.CLASSIC -> null
            DesignStyle.OLD_CLASSIC -> null
            DesignStyle.MINIMAL_PILL -> {
                val bg = getCardBackgroundColor()
                GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    setColor(bg)
                    cornerRadius = AndroidUtilities.dpf2(16f)
                }
            }
        }
    }
}
