package com.balgram.pure.ui.theme

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.data.gid.GidScamBaseManager
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.UserObject
import org.telegram.tgnet.TLRPC
import org.telegram.ui.ActionBar.SimpleTextView
import org.telegram.ui.ActionBar.Theme

/**
 * Minimalist vector outline badges drawn next to nicknames in:
 * - DialogCell (chat list)
 * - ChatAvatarContainer (ChatActivity header)
 * - ProfileActivity header
 *
 * Uses crisp anti-aliased thin-outline vector strokes with zero bitmap assets,
 * zero heavy borders, and zero bulky text labels.
 */
class PureNicknameBadgeDrawable(
    val type: Type,
    private var iconColor: Int = 0,
    sizeDp: Float = DEFAULT_SIZE_DP
) : Drawable() {

    enum class Type {
        VERIFIED,
        BOT,
        SCAM,
        FAKE,
        GID
    }

    private val sizePx: Int = AndroidUtilities.dp(sizeDp)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val path = Path()
    private val rect = RectF()
    private var currentAlpha = 255

    override fun getIntrinsicWidth(): Int = sizePx
    override fun getIntrinsicHeight(): Int = sizePx

    fun setColor(color: Int) {
        if (iconColor != color) {
            iconColor = color
            invalidateSelf()
        }
    }

    private fun effectiveColor(): Int {
        if (iconColor != 0) return iconColor
        val isDark = PureThemeManager.isDarkThemeOverride() ?: Theme.isCurrentThemeDark()
        return resolveColor(type, isDark)
    }

    override fun draw(canvas: Canvas) {
        val b = bounds
        val cx = b.exactCenterX()
        val cy = b.exactCenterY()
        val s = if (b.width() > 0 && b.height() > 0) {
            minOf(b.width(), b.height()).toFloat().coerceAtMost(sizePx.toFloat())
        } else {
            sizePx.toFloat()
        }
        drawIcon(canvas, type, cx, cy, s, effectiveColor(), currentAlpha, strokePaint, fillPaint, path, rect)
    }

    override fun setAlpha(alpha: Int) {
        if (currentAlpha != alpha) {
            currentAlpha = alpha
            invalidateSelf()
        }
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        strokePaint.colorFilter = colorFilter
        fillPaint.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    companion object {
        const val DEFAULT_SIZE_DP = 15f
        const val DIALOG_SIZE_DP = 14.5f

        private val sharedStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        private val sharedFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        private val sharedPath = Path()
        private val sharedRect = RectF()

        @JvmStatic
        fun getDialogBadgeSizePx(): Int = AndroidUtilities.dp(DIALOG_SIZE_DP)

        @JvmStatic
        @JvmOverloads
        fun create(
            type: Type,
            colorOverride: Int = 0,
            sizeDp: Float = DEFAULT_SIZE_DP
        ): Drawable = PureNicknameBadgeDrawable(type, colorOverride, sizeDp)

        @JvmStatic
        fun resolveColor(type: Type, isDark: Boolean): Int {
            return when (type) {
                Type.VERIFIED -> PureThemeManager.getEffectiveAccentColor()
                Type.BOT -> {
                    val primary = PureThemeManager.getActivePalette()?.textSecondary
                        ?: Theme.getColor(Theme.key_windowBackgroundWhiteGrayText)
                    if (primary == 0) {
                        if (isDark) 0xFFA1A1AA.toInt() else 0xFF6B7280.toInt()
                    } else {
                        primary
                    }
                }
                Type.SCAM, Type.GID -> if (isDark) 0xFFF87171.toInt() else 0xFFDC2626.toInt()
                Type.FAKE -> if (isDark) 0xFFFBBF24.toInt() else 0xFFD97706.toInt()
            }
        }

        /**
         * Resolves the single minimalist badge type for DialogCell.
         * Priority: GiD > Scam > Fake > Verified > Bot.
         */
        @JvmStatic
        fun resolveForDialog(
            user: TLRPC.User?,
            chat: TLRPC.Chat?,
            isEncrypted: Boolean,
            drawScam: Int,
            drawVerified: Boolean
        ): Type? {
            if (!BalgramConfig.isMinimalBadgesEnabled()) return null
            if (user != null && !UserObject.isUserSelf(user) && GidScamBaseManager.isScammer(user.id)) {
                return Type.GID
            }
            if (drawScam == 1 || (chat != null && chat.scam) || (user != null && user.scam)) {
                return Type.SCAM
            }
            if (drawScam == 2 || (chat != null && chat.fake) || (user != null && user.fake)) {
                return Type.FAKE
            }
            if (drawVerified) {
                return Type.VERIFIED
            }
            if (!isEncrypted && user != null && user.bot && !UserObject.isReplyUser(user)) {
                return Type.BOT
            }
            return null
        }

        @JvmStatic
        fun drawDialogBadge(canvas: Canvas, type: Type, x: Float, centerY: Float): Float {
            val isDark = PureThemeManager.isDarkThemeOverride() ?: Theme.isCurrentThemeDark()
            val sizePx = getDialogBadgeSizePx().toFloat()
            val cx = x + sizePx / 2f
            drawIcon(
                canvas = canvas,
                type = type,
                cx = cx,
                cy = centerY,
                size = sizePx,
                color = resolveColor(type, isDark),
                alpha = 255,
                strokePaint = sharedStrokePaint,
                fillPaint = sharedFillPaint,
                path = sharedPath,
                rect = sharedRect
            )
            return sizePx
        }

        @JvmStatic
        fun resolveBotVerificationColor(fallbackColor: Int): Int {
            if (!BalgramConfig.isMinimalBadgesEnabled()) return fallbackColor
            val isDark = PureThemeManager.isDarkThemeOverride() ?: Theme.isCurrentThemeDark()
            return resolveColor(Type.VERIFIED, isDark)
        }

        /**
         * Unified minimalist badge resolver for UserCell and ProfileSearchCell.
         * Priority: GiD > Scam > Fake > Verified > Bot.
         */
        @JvmStatic
        fun resolveForEntity(
            user: TLRPC.User?,
            chat: TLRPC.Chat?,
            verifiedOverride: Boolean = false
        ): Type? {
            if (!BalgramConfig.isMinimalBadgesEnabled()) return null
            if (user != null && !UserObject.isUserSelf(user) && GidScamBaseManager.isScammer(user.id)) {
                return Type.GID
            }
            if ((user != null && user.scam) || (chat != null && chat.scam)) return Type.SCAM
            if ((user != null && user.fake) || (chat != null && chat.fake)) return Type.FAKE
            if (verifiedOverride || (user != null && user.verified) || (chat != null && chat.verified)) return Type.VERIFIED
            if (user != null && user.bot && !UserObject.isReplyUser(user)) return Type.BOT
            return null
        }

        /**
         * Applies minimalist badge inside ProfileSearchCell's SwapAnimatedEmojiDrawable.
         * Returns true if handled (so caller skips stock blue verified drawable).
         */
        @JvmStatic
        fun applySearchCellBadge(
            statusDrawable: org.telegram.ui.Components.AnimatedEmojiDrawable.SwapAnimatedEmojiDrawable?,
            user: TLRPC.User?,
            chat: TLRPC.Chat?,
            verified: Boolean,
            animated: Boolean
        ): Boolean {
            if (statusDrawable == null || !BalgramConfig.isMinimalBadgesEnabled()) return false
            val type = resolveForEntity(user, chat, verified) ?: return false
            statusDrawable.set(create(type, sizeDp = 15.5f), animated)
            statusDrawable.setColor(null)
            return true
        }

        /**
         * Applies minimalist badge inside UserCell's nameTextView rightDrawable2.
         * Returns true if handled.
         */
        @JvmStatic
        fun applyUserCellBadge(
            nameTextView: SimpleTextView?,
            user: TLRPC.User?,
            chat: TLRPC.Chat?
        ): Boolean {
            if (nameTextView == null || !BalgramConfig.isMinimalBadgesEnabled()) return false
            val type = resolveForEntity(user, chat, false)
            if (type != null) {
                nameTextView.setRightDrawable2(create(type, sizeDp = 15f))
                return true
            }
            if (nameTextView.rightDrawable2 is PureNicknameBadgeDrawable) {
                nameTextView.setRightDrawable2(null)
            }
            return false
        }

        /**
         * Applies minimalist bot/verified/scam/fake/GiD badge inside ChatAvatarContainer.
         * Returns true if it handled rightDrawable2 in minimal mode.
         */
        @JvmStatic
        fun applyChatHeaderBadge(
            titleView: SimpleTextView?,
            user: TLRPC.User?,
            scam: Boolean,
            fake: Boolean,
            verified: Boolean
        ): Boolean {
            if (titleView == null || !BalgramConfig.isMinimalBadgesEnabled()) return false
            val type = when {
                user != null && !UserObject.isUserSelf(user) && GidScamBaseManager.isScammer(user.id) -> Type.GID
                scam -> Type.SCAM
                fake -> Type.FAKE
                verified -> Type.VERIFIED
                user != null && user.bot && !UserObject.isReplyUser(user) -> Type.BOT
                else -> null
            }
            if (type != null) {
                titleView.setRightDrawable2(create(type, sizeDp = 15.5f))
                return true
            }
            if (titleView.rightDrawable2 is PureNicknameBadgeDrawable) {
                titleView.setRightDrawable2(null)
            }
            return false
        }

        /**
         * Applies minimalist badge inside ProfileActivity header for users or chats.
         * Returns true if it handled rightDrawable2 in minimal mode.
         */
        @JvmStatic
        fun applyProfileHeaderBadge(
            nameTextView: SimpleTextView?,
            user: TLRPC.User?,
            chat: TLRPC.Chat?
        ): Boolean {
            if (nameTextView == null || !BalgramConfig.isMinimalBadgesEnabled()) return false
            val type = resolveForEntity(user, chat, false)
            if (type != null) {
                nameTextView.setRightDrawable2(create(type, sizeDp = 16.5f))
                return true
            }
            if (nameTextView.rightDrawable2 is PureNicknameBadgeDrawable) {
                nameTextView.setRightDrawable2(null)
            }
            return false
        }

        private fun drawIcon(
            canvas: Canvas,
            type: Type,
            cx: Float,
            cy: Float,
            size: Float,
            color: Int,
            alpha: Int,
            strokePaint: Paint,
            fillPaint: Paint,
            path: Path,
            rect: RectF
        ) {
            val effStroke = (size * 0.105f).coerceAtLeast(AndroidUtilities.dpf2(1.25f))
            strokePaint.color = color
            strokePaint.alpha = alpha
            strokePaint.strokeWidth = effStroke

            fillPaint.color = color
            fillPaint.alpha = alpha

            val r = size * 0.41f
            when (type) {
                Type.VERIFIED -> {
                    // Clean circular thin outline + crisp checkmark
                    canvas.drawCircle(cx, cy, r, strokePaint)
                    path.reset()
                    path.moveTo(cx - r * 0.42f, cy + r * 0.04f)
                    path.lineTo(cx - r * 0.10f, cy + r * 0.36f)
                    path.lineTo(cx + r * 0.46f, cy - r * 0.30f)
                    canvas.drawPath(path, strokePaint)
                }

                Type.BOT -> {
                    // Minimal rounded-square robot head outline + tiny antenna + two eyes
                    val halfW = r * 0.94f
                    val top = cy - r * 0.56f
                    val bot = cy + r * 0.86f
                    rect.set(cx - halfW, top, cx + halfW, bot)
                    canvas.drawRoundRect(rect, r * 0.34f, r * 0.34f, strokePaint)
                    // Antenna stem + dot
                    canvas.drawLine(cx, top, cx, top - r * 0.30f, strokePaint)
                    canvas.drawCircle(cx, top - r * 0.42f, effStroke * 0.62f, fillPaint)
                    // Eyes
                    val eyeR = (size * 0.068f).coerceAtLeast(AndroidUtilities.dpf2(0.85f))
                    val eyeY = cy + r * 0.15f
                    val eyeDx = r * 0.36f
                    canvas.drawCircle(cx - eyeDx, eyeY, eyeR, fillPaint)
                    canvas.drawCircle(cx + eyeDx, eyeY, eyeR, fillPaint)
                }

                Type.SCAM -> {
                    // Clean warning triangle outline + exclamation mark
                    path.reset()
                    path.moveTo(cx, cy - r * 0.96f)
                    path.lineTo(cx + r * 0.98f, cy + r * 0.78f)
                    path.lineTo(cx - r * 0.98f, cy + r * 0.78f)
                    path.close()
                    canvas.drawPath(path, strokePaint)
                    canvas.drawLine(cx, cy - r * 0.24f, cx, cy + r * 0.24f, strokePaint)
                    canvas.drawCircle(cx, cy + r * 0.52f, effStroke * 0.56f, fillPaint)
                }

                Type.FAKE -> {
                    // Clean diamond outline + compact exclamation/cross indicator
                    path.reset()
                    path.moveTo(cx, cy - r * 0.98f)
                    path.lineTo(cx + r * 0.98f, cy)
                    path.lineTo(cx, cy + r * 0.98f)
                    path.lineTo(cx - r * 0.98f, cy)
                    path.close()
                    canvas.drawPath(path, strokePaint)
                    val xOff = r * 0.28f
                    canvas.drawLine(cx - xOff, cy - xOff, cx + xOff, cy + xOff, strokePaint)
                    canvas.drawLine(cx + xOff, cy - xOff, cx - xOff, cy + xOff, strokePaint)
                }

                Type.GID -> {
                    // Minimal shield outline + exclamation mark (scam database warning)
                    path.reset()
                    path.moveTo(cx, cy - r * 0.96f)
                    path.lineTo(cx + r * 0.82f, cy - r * 0.60f)
                    path.lineTo(cx + r * 0.82f, cy + r * 0.04f)
                    path.quadTo(cx + r * 0.76f, cy + r * 0.68f, cx, cy + r * 1.00f)
                    path.quadTo(cx - r * 0.76f, cy + r * 0.68f, cx - r * 0.82f, cy + r * 0.04f)
                    path.lineTo(cx - r * 0.82f, cy - r * 0.60f)
                    path.close()
                    canvas.drawPath(path, strokePaint)
                    canvas.drawLine(cx, cy - r * 0.34f, cx, cy + r * 0.16f, strokePaint)
                    canvas.drawCircle(cx, cy + r * 0.48f, effStroke * 0.56f, fillPaint)
                }
            }
        }
    }
}
