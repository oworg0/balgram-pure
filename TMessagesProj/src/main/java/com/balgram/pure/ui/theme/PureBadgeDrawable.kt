package com.balgram.pure.ui.theme

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import org.telegram.messenger.AndroidUtilities

/**
 * Compact flat pill badge drawable (e.g. "Установлен", "Active", design style chips).
 */
class PureBadgeDrawable(
    private var text: String,
    private var bgColor: Int,
    private var textColor: Int,
    textSizeDp: Float = 11f,
    private val hPaddingDp: Float = 8f,
    private val vPaddingDp: Float = 3f
) : Drawable() {

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = bgColor
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textColor
        textSize = AndroidUtilities.dpf2(textSizeDp)
        typeface = AndroidUtilities.bold()
    }
    private val rect = RectF()

    fun setColors(newBg: Int, newText: Int) {
        bgColor = newBg
        textColor = newText
        bgPaint.color = newBg
        textPaint.color = newText
        invalidateSelf()
    }

    fun setText(newText: String) {
        text = newText
        invalidateSelf()
    }

    fun setTypeface(typeface: Typeface?) {
        textPaint.typeface = typeface ?: AndroidUtilities.bold()
        invalidateSelf()
    }

    override fun getIntrinsicWidth(): Int {
        val textW = textPaint.measureText(text)
        return (textW + AndroidUtilities.dpf2(hPaddingDp * 2f)).toInt()
    }

    override fun getIntrinsicHeight(): Int {
        val fm = textPaint.fontMetrics
        return ((fm.descent - fm.ascent) + AndroidUtilities.dpf2(vPaddingDp * 2f)).toInt()
    }

    override fun draw(canvas: Canvas) {
        rect.set(bounds)
        val radius = rect.height() / 2f
        canvas.drawRoundRect(rect, radius, radius, bgPaint)
        val fm = textPaint.fontMetrics
        val baseline = rect.centerY() - (fm.ascent + fm.descent) / 2f
        val x = rect.centerX() - textPaint.measureText(text) / 2f
        canvas.drawText(text, x, baseline, textPaint)
    }

    override fun setAlpha(alpha: Int) {
        bgPaint.alpha = alpha
        textPaint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        bgPaint.colorFilter = colorFilter
        textPaint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
