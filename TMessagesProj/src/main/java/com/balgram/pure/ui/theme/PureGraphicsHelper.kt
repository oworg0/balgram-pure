package com.balgram.pure.ui.theme

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import androidx.core.graphics.ColorUtils
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.config.BalgramConfig.DialogDividerStyle
import com.balgram.pure.config.BalgramConfig.DialogsHeaderTitle
import com.balgram.pure.config.BalgramConfig.InputBgStyle
import com.balgram.pure.data.pins.LocalPinsManager
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.LiteMode
import org.telegram.messenger.MessagesController
import org.telegram.messenger.NotificationCenter
import org.telegram.messenger.SharedConfig
import org.telegram.messenger.UserConfig
import org.telegram.messenger.UserObject
import org.telegram.tgnet.TLRPC
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Cells.DialogCell

/**
 * Isolated helper for Stage 3.2 features:
 * - Item 10: Minimalist badges in DialogCell
 * - Item 11: Chat separators & pinned/regular boundary divider
 * - Item 13: Customizable chat input background (style, alpha, corner radius)
 * - Item 14: Interface tweaks (stories, avatar radius, compact list, FAB, All Chats tab, header title)
 * - Item 15: Animation & graphics controls + speed multiplier
 * - Item 16: Device performance class override synced with SharedConfig & LiteMode
 *
 * All defaults preserve 100% stock Telegram behavior.
 */
object PureGraphicsHelper {

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = AndroidUtilities.bold()
    }
    private val tmpRectF = RectF()

    @Volatile
    private var cachedAutoPerfClass: Int = -1

    // --- Item 10: Minimalist Nickname Badges ---

    @JvmStatic
    fun isMinimalBadges(): Boolean = BalgramConfig.isMinimalBadgesEnabled()

    // --- Item 11: Chat Separators ---

    @JvmStatic
    fun isDialogPinnedEffective(
        dialog: TLRPC.Dialog?,
        currentAccount: Int,
        filter: MessagesController.DialogFilter?
    ): Boolean {
        if (dialog == null) return false
        val serverPinned = if (filter != null && !filter.isDefault()) {
            filter.pinnedDialogs.indexOfKey(dialog.id) >= 0
        } else {
            dialog.pinned
        }
        if (serverPinned) return true
        return BalgramConfig.isLocalPinsEnabled() &&
            LocalPinsManager.isPinnedActive(currentAccount, dialog.id)
    }

    @JvmStatic
    fun applyDialogDividerState(
        cell: DialogCell,
        dialog: TLRPC.Dialog?,
        nextDialog: TLRPC.Dialog?,
        currentAccount: Int,
        filter: MessagesController.DialogFilter?
    ): Boolean {
        val curPinned = isDialogPinnedEffective(dialog, currentAccount, filter)
        val nextPinned = isDialogPinnedEffective(nextDialog, currentAccount, filter)
        val pinnedBoundary = BalgramConfig.isPinnedChatsSeparatorEnabled() &&
            dialog != null && nextDialog != null && curPinned && !nextPinned

        when (BalgramConfig.getDialogDividerStyle()) {
            DialogDividerStyle.DEFAULT -> {
                cell.useSeparator = pinnedBoundary
                cell.fullSeparator = pinnedBoundary
            }
            DialogDividerStyle.NONE -> {
                cell.useSeparator = pinnedBoundary
                cell.fullSeparator = pinnedBoundary
            }
            DialogDividerStyle.THIN_LINE -> {
                cell.useSeparator = nextDialog != null
                cell.fullSeparator = pinnedBoundary
            }
            DialogDividerStyle.SPACING -> {
                cell.useSeparator = pinnedBoundary
                cell.fullSeparator = pinnedBoundary
            }
        }
        return pinnedBoundary
    }

    @JvmStatic
    fun shouldDrawCustomSpacingCards(): Boolean {
        return BalgramConfig.getDialogDividerStyle() == DialogDividerStyle.SPACING ||
            (BalgramConfig.getDialogDividerStyle() == DialogDividerStyle.DEFAULT && PureUiStyleHelper.isMinimalPill())
    }

    @JvmStatic
    fun shouldDrawDialogSeparatorLine(): Boolean {
        return when (BalgramConfig.getDialogDividerStyle()) {
            DialogDividerStyle.THIN_LINE -> true
            DialogDividerStyle.NONE, DialogDividerStyle.SPACING -> false
            DialogDividerStyle.DEFAULT -> !PureUiStyleHelper.isMinimalPill()
        }
    }

    @JvmStatic
    fun drawDialogCardOrSpacing(canvas: Canvas, width: Int, height: Int): Boolean {
        val divStyle = BalgramConfig.getDialogDividerStyle()
        val isPill = PureUiStyleHelper.isMinimalPill()

        // Explicit card spacing requested in any design mode, or Minimal Pill default
        if (divStyle == DialogDividerStyle.SPACING || (divStyle == DialogDividerStyle.DEFAULT && isPill)) {
            val palette = PureThemeManager.getActivePalette()
            val bg = palette?.background ?: Theme.getColor(Theme.key_windowBackgroundGray)
            val card = palette?.surface ?: Theme.getColor(Theme.key_windowBackgroundWhite)
            bgPaint.color = bg
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)
            bgPaint.color = card
            val hMargin = AndroidUtilities.dpf2(if (isPill) 8f else 6f)
            val vMargin = AndroidUtilities.dpf2(if (isPill) 2.5f else 3f)
            val radius = AndroidUtilities.dpf2(if (isPill) 16f else if (PureUiStyleHelper.isOldClassic()) 4f else 12f)
            tmpRectF.set(hMargin, vMargin, width - hMargin, height - vMargin)
            canvas.drawRoundRect(tmpRectF, radius, radius, bgPaint)
            return true
        }
        return false
    }

    @JvmStatic
    fun drawPinnedBoundaryDivider(canvas: Canvas, width: Int, height: Int) {
        if (!BalgramConfig.isPinnedChatsSeparatorEnabled()) return
        val isDark = PureThemeManager.isDarkThemeOverride() ?: Theme.isCurrentThemeDark()
        val accent = PureThemeManager.getEffectiveAccentColor()
        val dividerH = AndroidUtilities.dpf2(2.0f).coerceAtLeast(2f)
        val bandColor = if (PureUiStyleHelper.isMinimalPill() || BalgramConfig.getDialogDividerStyle() == DialogDividerStyle.SPACING) {
            PureThemePalette.withAlpha(accent, if (isDark) 0x55 else 0x44)
        } else {
            PureThemePalette.withAlpha(accent, if (isDark) 0x60 else 0x48)
        }
        val hInset = if (PureUiStyleHelper.isMinimalPill() || BalgramConfig.getDialogDividerStyle() == DialogDividerStyle.SPACING) {
            AndroidUtilities.dpf2(18f)
        } else {
            AndroidUtilities.dpf2(14f)
        }
        bgPaint.color = bandColor
        val yTop = height - dividerH - AndroidUtilities.dpf2(0.5f)
        tmpRectF.set(hInset, yTop, width - hInset, yTop + dividerH)
        canvas.drawRoundRect(tmpRectF, dividerH / 2f, dividerH / 2f, bgPaint)
    }

    // --- Item 13: Background Input ---

    @JvmStatic
    fun isCustomInputBgActive(): Boolean = BalgramConfig.getInputBgStyle() != InputBgStyle.STOCK

    @JvmStatic
    fun createInputBgColors(
        style: InputBgStyle = BalgramConfig.getInputBgStyle(),
        alphaPercent: Int = BalgramConfig.getInputBgAlphaPercent()
    ): Pair<Int, Int> {
        val isDark = PureThemeManager.isDarkThemeOverride() ?: Theme.isCurrentThemeDark()
        val palette = PureThemeManager.getActivePalette()
        val baseSurface = palette?.inputPill
            ?: palette?.surface
            ?: Theme.getColor(Theme.key_chat_messagePanelBackground)
        val accent = PureThemeManager.getEffectiveAccentColor()
        val alpha = (alphaPercent.coerceIn(0, 100) * 255 / 100)

        return when (style) {
            InputBgStyle.STOCK -> baseSurface to Color.TRANSPARENT
            InputBgStyle.FROSTED -> {
                val fillBase = if (isDark) {
                    PureThemePalette.mix(baseSurface, Color.WHITE, 0.08f)
                } else {
                    PureThemePalette.mix(baseSurface, Color.WHITE, 0.45f)
                }
                val stroke = if (isDark) {
                    ColorUtils.setAlphaComponent(Color.WHITE, (alpha * 0.14f).toInt())
                } else {
                    ColorUtils.setAlphaComponent(Color.BLACK, (alpha * 0.09f).toInt())
                }
                ColorUtils.setAlphaComponent(fillBase, alpha) to stroke
            }
            InputBgStyle.CONTRAST -> {
                val fillBase = if (isDark) {
                    PureThemePalette.mix(baseSurface, accent, 0.14f)
                } else {
                    PureThemePalette.mix(baseSurface, Color.BLACK, 0.07f)
                }
                val stroke = ColorUtils.setAlphaComponent(accent, (alpha * 0.40f).toInt())
                ColorUtils.setAlphaComponent(fillBase, alpha.coerceAtLeast(180.coerceAtMost(alpha + 60))) to stroke
            }
            InputBgStyle.TRANSPARENT -> {
                val subtleAlpha = (alpha * 0.30f).toInt()
                val fillBase = if (isDark) Color.WHITE else Color.BLACK
                val stroke = ColorUtils.setAlphaComponent(
                    if (isDark) Color.WHITE else Color.BLACK,
                    (alpha * 0.22f).toInt()
                )
                ColorUtils.setAlphaComponent(fillBase, subtleAlpha) to stroke
            }
            InputBgStyle.CUSTOM_MEDIA -> {
                val fillBase = if (isDark) 0xFF1A1A1D.toInt() else 0xFFEAECEF.toInt()
                val stroke = ColorUtils.setAlphaComponent(accent, (alpha * 0.25f).toInt())
                ColorUtils.setAlphaComponent(fillBase, alpha) to stroke
            }
        }
    }

    @JvmStatic
    fun drawInputBackground(canvas: Canvas, bounds: Rect, extraAlpha: Float = 1f): Boolean {
        val style = BalgramConfig.getInputBgStyle()
        if (style == InputBgStyle.STOCK) return false
        if (style == InputBgStyle.CUSTOM_MEDIA) {
            if (com.balgram.pure.ui.chat.InputBgMediaManager.isCustomMediaActive()) {
                // Media is rendered in InputBgMediaView beneath the input field; draw subtle rim only.
                val radius = AndroidUtilities.dpf2(BalgramConfig.getInputBgRadiusDp().toFloat())
                tmpRectF.set(bounds)
                val clampedRadius = radius.coerceAtMost(tmpRectF.height() / 2f)
                val isDark = PureThemeManager.isDarkThemeOverride() ?: Theme.isCurrentThemeDark()
                val rimAlpha = ((if (isDark) 0x28 else 0x1A) * extraAlpha).toInt().coerceIn(0, 255)
                if (rimAlpha > 0) {
                    val sw = AndroidUtilities.dpf2(0.8f)
                    strokePaint.strokeWidth = sw
                    strokePaint.color = ColorUtils.setAlphaComponent(if (isDark) Color.WHITE else Color.BLACK, rimAlpha)
                    tmpRectF.inset(sw / 2f, sw / 2f)
                    canvas.drawRoundRect(
                        tmpRectF,
                        (clampedRadius - sw / 2f).coerceAtLeast(0f),
                        (clampedRadius - sw / 2f).coerceAtLeast(0f),
                        strokePaint
                    )
                }
                return true
            }
            return false
        }

        val (fillColor, strokeColor) = createInputBgColors(style, BalgramConfig.getInputBgAlphaPercent())
        val radius = AndroidUtilities.dpf2(BalgramConfig.getInputBgRadiusDp().toFloat())
        tmpRectF.set(bounds)
        val clampedRadius = radius.coerceAtMost(tmpRectF.height() / 2f)

        val effFillAlpha = (Color.alpha(fillColor) * extraAlpha).toInt().coerceIn(0, 255)
        if (effFillAlpha > 0) {
            bgPaint.color = ColorUtils.setAlphaComponent(fillColor, effFillAlpha)
            canvas.drawRoundRect(tmpRectF, clampedRadius, clampedRadius, bgPaint)
        }
        val effStrokeAlpha = (Color.alpha(strokeColor) * extraAlpha).toInt().coerceIn(0, 255)
        if (effStrokeAlpha > 0) {
            val sw = AndroidUtilities.dpf2(1f)
            strokePaint.strokeWidth = sw
            strokePaint.color = ColorUtils.setAlphaComponent(strokeColor, effStrokeAlpha)
            tmpRectF.inset(sw / 2f, sw / 2f)
            canvas.drawRoundRect(tmpRectF, (clampedRadius - sw / 2f).coerceAtLeast(0f), (clampedRadius - sw / 2f).coerceAtLeast(0f), strokePaint)
        }
        return true
    }

    @JvmStatic
    fun createInputPreviewDrawable(style: InputBgStyle, alphaPercent: Int, radiusDp: Int): GradientDrawable {
        val (fill, stroke) = createInputBgColors(style, alphaPercent)
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(fill)
            cornerRadius = AndroidUtilities.dpf2(radiusDp.toFloat())
            if (Color.alpha(stroke) > 0) {
                setStroke(AndroidUtilities.dp(1f), stroke)
            }
        }
    }

    // --- Item 14: Interface Tweaks ---

    @JvmStatic
    fun resolveAvatarRadiusPx(stockRadiusPx: Int): Int {
        val percent = BalgramConfig.getAvatarRadiusPercent()
        if (percent >= 100) return stockRadiusPx
        val minPx = AndroidUtilities.dp(2f)
        if (percent <= 0) return minPx
        return (minPx + (stockRadiusPx - minPx) * (percent / 100f)).toInt().coerceAtLeast(minPx)
    }

    @JvmStatic
    fun resolveAvatarRadiusDp(avatarSizeDp: Float, percent: Int = BalgramConfig.getAvatarRadiusPercent()): Float {
        val maxDp = avatarSizeDp / 2f
        val minDp = 2f
        return minDp + (maxDp - minDp) * (percent.coerceIn(0, 100) / 100f)
    }

    @JvmStatic
    fun isCompactChatList(): Boolean = BalgramConfig.isCompactChatList()

    @JvmStatic
    fun adjustDialogHeightDp(stockHeightDp: Int, isThreeLines: Boolean): Int {
        if (!BalgramConfig.isCompactChatList()) return stockHeightDp
        return if (isThreeLines) (stockHeightDp - 10).coerceAtLeast(64)
        else (stockHeightDp - 12).coerceAtLeast(56)
    }

    @JvmStatic
    fun adjustDialogVerticalOffsetDp(stockDp: Float): Float {
        if (!BalgramConfig.isCompactChatList()) return stockDp
        return (stockDp - 4.5f).coerceAtLeast(4f)
    }

    @JvmStatic
    fun shouldHideStoriesPanel(): Boolean = BalgramConfig.isHideStoriesPanel()

    @JvmStatic
    fun shouldHideFabButton(): Boolean = BalgramConfig.isHideFabButton()

    @JvmStatic
    fun shouldHideAllChatsTab(): Boolean = BalgramConfig.isHideAllChatsTab()

    /**
     * Returns null when the stock Telegram logo title should be used.
     */
    @JvmStatic
    fun resolveDialogsHeaderTitle(currentAccount: Int): String? {
        return when (BalgramConfig.getDialogsHeaderTitle()) {
            DialogsHeaderTitle.TELEGRAM -> null
            DialogsHeaderTitle.BALGRAM_PURE -> "balGram Pure"
            DialogsHeaderTitle.ACCOUNT_NAME -> {
                val user = try {
                    UserConfig.getInstance(currentAccount).currentUser
                } catch (_: Throwable) {
                    null
                }
                val name = user?.let { UserObject.getUserName(it)?.trim() }
                if (!name.isNullOrEmpty()) name else "Telegram"
            }
        }
    }

    // --- Item 15: Animations & Graphics ---

    @JvmStatic
    fun areAnimationsDisabledGlobally(): Boolean = BalgramConfig.getAnimSpeedPercent() == 0

    @JvmStatic
    fun areScreenTransitionsEnabled(): Boolean {
        if (BalgramConfig.getAnimSpeedPercent() == 0) return false
        if (BalgramConfig.getAnimTransitionType() == BalgramConfig.ScreenTransitionType.NONE) return false
        return BalgramConfig.isAnimScreenTransitions()
    }

    @JvmStatic
    fun areMessageAppearAnimsEnabled(): Boolean {
        if (BalgramConfig.getAnimSpeedPercent() == 0) return false
        return BalgramConfig.isAnimMessageAppear()
    }

    @JvmStatic
    fun isSpringScrollEnabled(): Boolean =
        BalgramConfig.isAnimSpringScroll() || BalgramConfig.isAnimSpringPhysics()

    @JvmStatic
    fun isWallpaperParallaxAllowed(): Boolean =
        !BalgramConfig.isInitialized() || !BalgramConfig.isEffectDisableParallax()

    @JvmStatic
    fun getTransitionInterpolator(fallback: android.view.animation.Interpolator): android.view.animation.Interpolator =
        PureSpringHelper.getTransitionInterpolator(fallback)

    @JvmStatic
    fun getPanelInterpolator(fallback: android.view.animation.Interpolator): android.view.animation.Interpolator =
        PureSpringHelper.getPanelInterpolator(fallback)

    @JvmStatic
    fun getPopupInterpolator(fallback: android.view.animation.Interpolator): android.view.animation.Interpolator =
        PureSpringHelper.getPopupInterpolator(fallback)

    @JvmStatic
    fun getTransitionDurationFloat(open: Boolean, preview: Boolean, fallbackMs: Float): Float =
        scaleAnimationDurationFloat(PureSpringHelper.getTransitionDurationMs(open, preview, fallbackMs))

    @JvmStatic
    fun applyScreenTransitionFrame(
        open: Boolean,
        containerView: android.view.View,
        containerViewBack: android.view.View,
        interpolated: Float
    ): Boolean = PureSpringHelper.applyScreenTransitionFrame(open, containerView, containerViewBack, interpolated)

    @JvmStatic
    fun resetTransitionViews(containerView: android.view.View?, containerViewBack: android.view.View?) {
        PureSpringHelper.resetTransitionViews(containerView, containerViewBack)
    }

    @JvmStatic
    fun scaleAnimationDuration(baseMs: Long): Long {
        if (baseMs <= 0L) return 0L
        return when (BalgramConfig.getAnimSpeedPercent()) {
            0 -> 0L
            50 -> (baseMs * 2L).coerceAtMost(1200L) // 0.5x speed = 2x duration
            150 -> (baseMs * 2L / 3L).coerceAtLeast(16L) // 1.5x speed = faster
            else -> baseMs
        }
    }

    @JvmStatic
    fun scaleAnimationDurationFloat(baseMs: Float): Float {
        if (baseMs <= 0f) return 1f
        return when (BalgramConfig.getAnimSpeedPercent()) {
            0 -> 1f
            50 -> (baseMs * 2f).coerceAtMost(1200f)
            150 -> (baseMs * 2f / 3f).coerceAtLeast(16f)
            else -> baseMs
        }
    }

    @JvmStatic
    fun filterAllowedLiteModeFlags(flag: Int): Int {
        if (!BalgramConfig.isInitialized()) return flag
        var result = flag
        if (!BalgramConfig.isAnimUiBlur()) {
            result = result and LiteMode.FLAG_CHAT_BLUR.inv()
            result = result and LiteMode.FLAG_LIQUID_GLASS.inv()
        }
        if (!BalgramConfig.isAnimAutoplayMedia()) {
            result = result and (LiteMode.FLAGS_ANIMATED_STICKERS or LiteMode.FLAGS_ANIMATED_EMOJI).inv()
        }
        if (BalgramConfig.isEffectDisableMsgReactions()) {
            result = result and (LiteMode.FLAG_ANIMATED_EMOJI_REACTIONS or LiteMode.FLAG_ANIMATED_EMOJI_CHAT).inv()
        }
        if (BalgramConfig.isEffectDisableParticles()) {
            result = result and (LiteMode.FLAG_PARTICLES or LiteMode.FLAG_CHAT_SPOILER or LiteMode.FLAG_CHAT_THANOS).inv()
        }
        if (BalgramConfig.isEffectDisableAnimatedBg()) {
            result = result and LiteMode.FLAG_CHAT_BACKGROUND.inv()
        }
        return result
    }

    @JvmStatic
    fun isLiteModeFlagAllowed(flag: Int): Boolean {
        return filterAllowedLiteModeFlags(flag) != 0
    }

    // --- Item 16: Performance Class ---

    @JvmStatic
    fun getAutoDetectedPerfClass(): Int {
        val cached = cachedAutoPerfClass
        if (cached >= 0) return cached
        return try {
            SharedConfig.measureDevicePerformanceClass().also { cachedAutoPerfClass = it }
        } catch (_: Throwable) {
            SharedConfig.PERFORMANCE_CLASS_AVERAGE
        }
    }

    @JvmStatic
    fun getPerfClassOverrideOrMinusOne(): Int {
        if (!BalgramConfig.isInitialized()) return -1
        return BalgramConfig.getPerfClassOverride()
    }

    @JvmStatic
    fun perfClassTitle(perfClass: Int): String = when (perfClass) {
        BalgramConfig.PERF_CLASS_AUTO -> "Авто"
        SharedConfig.PERFORMANCE_CLASS_LOW -> "Низкий (LOW)"
        SharedConfig.PERFORMANCE_CLASS_AVERAGE -> "Средний (AVERAGE)"
        SharedConfig.PERFORMANCE_CLASS_HIGH -> "Высокий (HIGH)"
        else -> "Средний (AVERAGE)"
    }

    @JvmStatic
    fun perfClassShortCode(perfClass: Int): String = when (perfClass) {
        SharedConfig.PERFORMANCE_CLASS_LOW -> "LOW"
        SharedConfig.PERFORMANCE_CLASS_AVERAGE -> "AVERAGE"
        SharedConfig.PERFORMANCE_CLASS_HIGH -> "HIGH"
        else -> "AUTO"
    }

    @JvmStatic
    fun applyPerformanceAndGraphicsSettings(context: Context?, syncLiteMode: Boolean = false) {
        val override = BalgramConfig.getPerfClassOverride()
        try {
            if (syncLiteMode) {
                SharedConfig.overrideDevicePerformanceClass(override)
            } else {
                LiteMode.loadPreference()
            }
            SharedConfig.setAnimationsEnabled(BalgramConfig.getAnimSpeedPercent() > 0)
        } catch (_: Throwable) {
        }
        notifyUiReload(rebuildAll = false)
    }

    @JvmStatic
    fun notifyUiReload(rebuildAll: Boolean = false) {
        AndroidUtilities.runOnUIThread {
            try {
                NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.reloadInterface)
                for (a in 0 until UserConfig.MAX_ACCOUNT_COUNT) {
                    val nc = NotificationCenter.getInstance(a)
                    nc.postNotificationName(NotificationCenter.dialogsNeedReload)
                    nc.postNotificationName(NotificationCenter.updateInterfaces, 0)
                }
            } catch (_: Throwable) {
            }
        }
    }
}
