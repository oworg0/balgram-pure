package com.balgram.pure.badges

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.PixelFormat
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.drawable.Drawable
import androidx.core.content.ContextCompat
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.ApplicationLoader

/**
 * Minimalist tinted vector drawable for balGram Pure profile/chat/dialog badges.
 * Zero heavy borders, zero bulky text, zero bitmap assets.
 */
class BalgramBadgeDrawable(
    val type: BalgramBadgeManager.BadgeType,
    private val sizeDp: Float = DEFAULT_SIZE_DP,
    context: Context? = ApplicationLoader.applicationContext
) : Drawable() {

    private val sizePx: Int = AndroidUtilities.dp(sizeDp)
    private val inner: Drawable? = context?.let {
        ContextCompat.getDrawable(it, type.drawableRes)?.mutate()?.apply {
            colorFilter = PorterDuffColorFilter(type.colorArgb, PorterDuff.Mode.SRC_IN)
        }
    }
    private var currentAlpha = 255

    override fun getIntrinsicWidth(): Int = sizePx
    override fun getIntrinsicHeight(): Int = sizePx

    override fun draw(canvas: Canvas) {
        val d = inner ?: return
        val b = bounds
        val cx = b.exactCenterX()
        val cy = b.exactCenterY()
        val drawSize = if (b.width() > 0 && b.height() > 0) {
            minOf(b.width(), b.height()).coerceAtMost(sizePx)
        } else {
            sizePx
        }
        val half = drawSize / 2
        d.setBounds(
            (cx - half).toInt(),
            (cy - half).toInt(),
            (cx + half).toInt(),
            (cy + half).toInt()
        )
        d.alpha = currentAlpha
        d.draw(canvas)
    }

    override fun setAlpha(alpha: Int) {
        if (currentAlpha != alpha) {
            currentAlpha = alpha
            inner?.alpha = alpha
            invalidateSelf()
        }
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        inner?.colorFilter = colorFilter ?: PorterDuffColorFilter(type.colorArgb, PorterDuff.Mode.SRC_IN)
        invalidateSelf()
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    companion object {
        const val DEFAULT_SIZE_DP = 15.5f
        const val DIALOG_SIZE_DP = 14.5f
        const val PROFILE_SIZE_DP = 17f

        @JvmStatic
        fun getDialogBadgeSizePx(): Int = AndroidUtilities.dp(DIALOG_SIZE_DP)

        @JvmStatic
        @JvmOverloads
        fun create(
            type: BalgramBadgeManager.BadgeType,
            sizeDp: Float = DEFAULT_SIZE_DP,
            context: Context? = ApplicationLoader.applicationContext
        ): Drawable = BalgramBadgeDrawable(type, sizeDp, context)

        @JvmStatic
        fun drawDialogBadge(
            canvas: Canvas,
            type: BalgramBadgeManager.BadgeType,
            x: Float,
            centerY: Float
        ): Float {
            val sizePx = getDialogBadgeSizePx()
            val d = BalgramBadgeManager.getCachedDialogDrawable(type)
            val top = (centerY - sizePx / 2f).toInt()
            val left = x.toInt()
            d.setBounds(left, top, left + sizePx, top + sizePx)
            d.draw(canvas)
            return sizePx.toFloat()
        }
    }
}
