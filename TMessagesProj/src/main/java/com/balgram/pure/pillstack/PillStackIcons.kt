package com.balgram.pure.pillstack

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.ImageView
import com.balgram.pure.ui.theme.PureDrawableFactory
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.R
import kotlin.math.min

/**
 * Compact crisp icon registry and custom vector glyph drawables for Pill Stack widgets.
 * Zero APK image bloat — uses Canvas vector shapes and existing Telegram drawables.
 */
object PillStackIcons {

    data class IconOption(val key: String, val labelRu: String, val labelEn: String)

    val ALL_ICONS: List<IconOption> = listOf(
        IconOption("chart", "График", "Chart"),
        IconOption("cloud", "Погода", "Weather"),
        IconOption("diamond", "TON / GRAM", "TON / GRAM"),
        IconOption("btc", "Биткоин", "Bitcoin"),
        IconOption("dollar", "Валюта", "Currency"),
        IconOption("memory", "Память", "Memory"),
        IconOption("shield", "Прокси", "Proxy"),
        IconOption("timer", "Таймер", "Timer"),
        IconOption("star", "Звезда", "Star"),
        IconOption("wallet", "Кошелёк", "Wallet"),
        IconOption("server", "Сервер", "Server"),
        IconOption("globe", "Сеть", "Web")
    )

    val SWATCH_COLORS: IntArray = intArrayOf(
        0, // Monochrome / default
        0xFFE94D5C.toInt(),
        0xFFF1752B.toInt(),
        0xFFF29C1E.toInt(),
        0xFFF4C521.toInt(),
        0xFF39C449.toInt(),
        0xFF1B9E68.toInt(),
        0xFF19B394.toInt(),
        0xFF1EB4DB.toInt(),
        0xFF2196F3.toInt(),
        0xFF4B7BEC.toInt(),
        0xFF6C63FF.toInt(),
        0xFF9C5CF5.toInt(),
        0xFFEC5AA2.toInt(),
        0xFFA07455.toInt(),
        0xFF8C9BAE.toInt(),
        0xFF5D6878.toInt()
    )

    @JvmStatic
    fun createGlyph(context: Context, iconKey: String, tintColor: Int): Drawable {
        return when (iconKey) {
            "chart" -> BarsGlyphDrawable(tintColor)
            "cloud" -> CloudGlyphDrawable(tintColor)
            "btc" -> SymbolGlyphDrawable("₿", tintColor)
            "dollar" -> SymbolGlyphDrawable("$", tintColor)
            "memory" -> RingGlyphDrawable(tintColor)
            "timer" -> TimerGlyphDrawable(tintColor)
            "diamond" -> safeResDrawable(context, R.drawable.diamond, tintColor)
            "shield" -> safeResDrawable(context, R.drawable.outline_shield_check, tintColor)
            "star" -> safeResDrawable(context, R.drawable.ic_rating_star_filled, tintColor)
            "wallet" -> safeResDrawable(context, R.drawable.settings_wallet, tintColor)
            "server" -> BarsGlyphDrawable(tintColor)
            "globe" -> safeResDrawable(context, R.drawable.msg_info, tintColor)
            else -> BarsGlyphDrawable(tintColor)
        }
    }

    private fun safeResDrawable(context: Context, resId: Int, tintColor: Int): Drawable {
        val d = context.resources.getDrawable(resId, context.theme)?.mutate()
        if (d != null) {
            d.setTint(tintColor)
            return d
        }
        return BarsGlyphDrawable(tintColor)
    }

    /**
     * Rounded square icon badge used in PillStackSettingsActivity and PillWidgetEditorActivity.
     */
    @JvmStatic
    fun createBadgeView(
        context: Context,
        iconKey: String,
        colorArgb: Int,
        sizeDp: Float = 34f,
        radiusDp: Float = 10f,
        defaultBgColor: Int = 0xFF8C9BAE.toInt()
    ): FrameLayout {
        val bg = if (colorArgb != 0) colorArgb else defaultBgColor
        val iconColor = Color.WHITE
        val sizePx = AndroidUtilities.dp(sizeDp)
        val iconPx = AndroidUtilities.dp((sizeDp * 0.58f).coerceAtLeast(16f))
        return FrameLayout(context).apply {
            background = PureDrawableFactory.createRoundedRect(bg, radiusDp)
            addView(
                ImageView(context).apply {
                    setImageDrawable(createGlyph(context, iconKey, iconColor))
                    scaleType = ImageView.ScaleType.FIT_CENTER
                },
                FrameLayout.LayoutParams(iconPx, iconPx, Gravity.CENTER)
            )
            layoutParams = FrameLayout.LayoutParams(sizePx, sizePx)
        }
    }

    /** 3-bar mini chart icon matching the reference search bar pill. */
    private class BarsGlyphDrawable(private var color: Int) : Drawable() {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = this@BarsGlyphDrawable.color
        }
        private val rect = RectF()

        override fun draw(canvas: Canvas) {
            val b = bounds
            val w = b.width().toFloat()
            val h = b.height().toFloat()
            if (w <= 0f || h <= 0f) return
            val barW = w * 0.19f
            val r = barW * 0.5f
            val cx = b.left + w * 0.5f
            val bottom = b.top + h * 0.84f

            // Left bar (medium)
            rect.set(cx - barW * 1.75f, bottom - h * 0.42f, cx - barW * 0.75f, bottom)
            canvas.drawRoundRect(rect, r, r, paint)
            // Center bar (tall)
            rect.set(cx - barW * 0.5f, bottom - h * 0.68f, cx + barW * 0.5f, bottom)
            canvas.drawRoundRect(rect, r, r, paint)
            // Right bar (short)
            rect.set(cx + barW * 0.75f, bottom - h * 0.30f, cx + barW * 1.75f, bottom)
            canvas.drawRoundRect(rect, r, r, paint)
        }

        override fun setAlpha(alpha: Int) { paint.alpha = alpha }
        override fun setColorFilter(colorFilter: ColorFilter?) { paint.colorFilter = colorFilter }
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    private class CloudGlyphDrawable(color: Int) : Drawable() {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            this.color = color
        }
        private val rect = RectF()

        override fun draw(canvas: Canvas) {
            val b = bounds
            val w = b.width().toFloat()
            val h = b.height().toFloat()
            if (w <= 0f || h <= 0f) return
            val ox = b.left.toFloat()
            val oy = b.top.toFloat()
            canvas.drawCircle(ox + w * 0.33f, oy + h * 0.56f, min(w, h) * 0.21f, paint)
            canvas.drawCircle(ox + w * 0.52f, oy + h * 0.41f, min(w, h) * 0.24f, paint)
            canvas.drawCircle(ox + w * 0.70f, oy + h * 0.57f, min(w, h) * 0.19f, paint)
            rect.set(ox + w * 0.16f, oy + h * 0.53f, ox + w * 0.85f, oy + h * 0.77f)
            canvas.drawRoundRect(rect, h * 0.12f, h * 0.12f, paint)
        }

        override fun setAlpha(alpha: Int) { paint.alpha = alpha }
        override fun setColorFilter(colorFilter: ColorFilter?) { paint.colorFilter = colorFilter }
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    private class RingGlyphDrawable(color: Int) : Drawable() {
        private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            this.color = Color.argb(95, Color.red(color), Color.green(color), Color.blue(color))
            strokeCap = Paint.Cap.ROUND
        }
        private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            this.color = color
            strokeCap = Paint.Cap.ROUND
        }
        private val rect = RectF()

        override fun draw(canvas: Canvas) {
            val b = bounds
            val s = min(b.width(), b.height()).toFloat()
            if (s <= 0f) return
            val stroke = s * 0.15f
            bgPaint.strokeWidth = stroke
            arcPaint.strokeWidth = stroke
            val pad = stroke * 0.9f
            rect.set(
                b.exactCenterX() - s * 0.5f + pad,
                b.exactCenterY() - s * 0.5f + pad,
                b.exactCenterX() + s * 0.5f - pad,
                b.exactCenterY() + s * 0.5f - pad
            )
            canvas.drawOval(rect, bgPaint)
            canvas.drawArc(rect, -90f, 235f, false, arcPaint)
        }

        override fun setAlpha(alpha: Int) {
            arcPaint.alpha = alpha
            bgPaint.alpha = (alpha * 0.38f).toInt()
        }
        override fun setColorFilter(colorFilter: ColorFilter?) {
            arcPaint.colorFilter = colorFilter
            bgPaint.colorFilter = colorFilter
        }
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    private class TimerGlyphDrawable(color: Int) : Drawable() {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            this.color = color
        }
        private val holePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            this.color = color
            strokeCap = Paint.Cap.ROUND
        }
        private val path = Path()

        override fun draw(canvas: Canvas) {
            val b = bounds
            val s = min(b.width(), b.height()).toFloat()
            if (s <= 0f) return
            val cx = b.exactCenterX()
            val cy = b.exactCenterY() + s * 0.05f
            val r = s * 0.31f
            holePaint.strokeWidth = s * 0.11f
            // Top cap
            canvas.drawLine(cx - s * 0.12f, cy - r - s * 0.13f, cx + s * 0.12f, cy - r - s * 0.13f, holePaint)
            canvas.drawCircle(cx, cy, r, holePaint)
            // Hand
            path.reset()
            path.moveTo(cx, cy)
            path.lineTo(cx, cy - r * 0.55f)
            canvas.drawLine(cx, cy, cx + r * 0.25f, cy - r * 0.38f, holePaint)
            canvas.drawCircle(cx, cy, s * 0.06f, paint)
        }

        override fun setAlpha(alpha: Int) { paint.alpha = alpha; holePaint.alpha = alpha }
        override fun setColorFilter(colorFilter: ColorFilter?) { paint.colorFilter = colorFilter; holePaint.colorFilter = colorFilter }
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    private class SymbolGlyphDrawable(private val symbol: String, color: Int) : Drawable() {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        override fun draw(canvas: Canvas) {
            val b = bounds
            val s = min(b.width(), b.height()).toFloat()
            if (s <= 0f) return
            paint.textSize = s * 0.90f
            val fm = paint.fontMetrics
            val y = b.exactCenterY() - (fm.ascent + fm.descent) * 0.5f
            canvas.drawText(symbol, b.exactCenterX(), y, paint)
        }

        override fun setAlpha(alpha: Int) { paint.alpha = alpha }
        override fun setColorFilter(colorFilter: ColorFilter?) { paint.colorFilter = colorFilter }
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }
}
