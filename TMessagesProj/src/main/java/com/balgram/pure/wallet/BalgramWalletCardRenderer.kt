package com.balgram.pure.wallet

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.SweepGradient
import android.text.TextPaint
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import org.telegram.ui.Components.AnimatedTextView
import org.telegram.ui.Components.LayoutHelper

/**
 * Renders the user-customized wallet card gradient, glass/metallic sheen, rim tints,
 * smart ink contrast, and sticker decals directly onto Telegram's native WalletCard2DMaterial
 * and WalletCardComponent (both ProfileWalletCardDialog and WalletActivity).
 */
object BalgramWalletCardRenderer {

    private const val OVERLAY_TAG = "balgram_wallet_stickers_overlay"

    private val surfacePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val sweepMatrix = Matrix()

    @JvmStatic
    fun isCustomEnabled(): Boolean = BalgramWalletCardConfig.getStyle().enabled

    @JvmStatic
    fun shouldDrawStars(): Boolean {
        val style = BalgramWalletCardConfig.getStyle()
        return !style.enabled || style.sheenEnabled
    }

    @JvmStatic
    fun getRimDarkColor(fallback: Int): Int {
        val style = BalgramWalletCardConfig.getStyle()
        if (!style.enabled) return fallback
        return ColorUtils.blendARGB(style.startColor, Color.BLACK, 0.16f)
    }

    @JvmStatic
    fun getRimLightColor(fallback: Int): Int {
        val style = BalgramWalletCardConfig.getStyle()
        if (!style.enabled) return fallback
        return if (BalgramWalletCardConfig.isLightSurface(style)) {
            0xFFFFFFFF.toInt()
        } else {
            ColorUtils.blendARGB(style.endColor, Color.WHITE, 0.25f)
        }
    }

    @JvmStatic
    fun getSheetGradientColors(fallbackStart: Int, fallbackEnd: Int): IntArray {
        val style = BalgramWalletCardConfig.getStyle()
        if (!style.enabled) return intArrayOf(fallbackStart, fallbackEnd)
        return if (BalgramWalletCardConfig.isLightSurface(style)) {
            intArrayOf(0xFF1E293B.toInt(), 0xFF334155.toInt())
        } else {
            intArrayOf(
                ColorUtils.blendARGB(style.startColor, Color.BLACK, 0.18f),
                style.endColor
            )
        }
    }

    @JvmStatic
    fun getCardNumberColor(fallback: Int): Int {
        val style = BalgramWalletCardConfig.getStyle()
        if (!style.enabled) return fallback
        return if (BalgramWalletCardConfig.isLightSurface(style)) {
            0x660F172A
        } else {
            0x55FFFFFF
        }
    }

    @JvmStatic
    fun getUnitTextColor(fallback: Int): Int {
        val style = BalgramWalletCardConfig.getStyle()
        if (!style.enabled) return fallback
        return if (BalgramWalletCardConfig.isLightSurface(style)) {
            0xFF0284C7.toInt()
        } else {
            ColorUtils.blendARGB(style.endColor, Color.WHITE, 0.58f)
        }
    }

    /**
     * Draws custom gradient + optional soft radial/sweep metallic sheen onto WalletCard2DMaterial's 336×205 canvas.
     */
    @JvmStatic
    fun drawCustomSurface(canvas: Canvas, width: Float, height: Float, shineRad: Float, lz: Float) {
        val style = BalgramWalletCardConfig.getStyle()
        if (!style.enabled) return

        val isLight = BalgramWalletCardConfig.isLightSurface(style)

        surfacePaint.shader = LinearGradient(
            0f, 0f, width, height,
            intArrayOf(style.startColor, ColorUtils.blendARGB(style.startColor, style.endColor, 0.52f), style.endColor),
            floatArrayOf(0f, 0.48f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width, height, surfacePaint)
        surfacePaint.shader = null

        if (style.sheenEnabled) {
            // Soft metallic brushed radial highlight centered slightly right of middle (like the reference card)
            val cx = width * 0.56f
            val cy = height * 0.56f
            val glowAlpha = if (isLight) 0x55 else Math.round((0.18f + 0.14f * lz.coerceIn(0f, 1f)) * 255f)
            sheenPaint.shader = RadialGradient(
                cx, cy, width * 0.56f,
                intArrayOf(
                    ColorUtils.setAlphaComponent(Color.WHITE, glowAlpha),
                    ColorUtils.setAlphaComponent(Color.WHITE, glowAlpha / 4),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, width, height, sheenPaint)

            // Subtle rotating metallic sheen band driven by device tilt/shine angle
            val bandAlpha = if (isLight) 0x26 else 0x22
            val sweep = SweepGradient(
                cx, cy,
                intArrayOf(
                    Color.TRANSPARENT,
                    ColorUtils.setAlphaComponent(Color.WHITE, bandAlpha),
                    Color.TRANSPARENT,
                    ColorUtils.setAlphaComponent(Color.WHITE, bandAlpha),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.22f, 0.5f, 0.72f, 1f)
            )
            sweepMatrix.setRotate(Math.toDegrees(shineRad.toDouble()).toFloat() + 18f, cx, cy)
            sweep.setLocalMatrix(sweepMatrix)
            sheenPaint.shader = sweep
            canvas.drawRect(0f, 0f, width, height, sheenPaint)
            sheenPaint.shader = null

            // Soft diagonal top glass glint
            sheenPaint.shader = LinearGradient(
                0f, 0f, width * 0.65f, height * 0.72f,
                intArrayOf(
                    ColorUtils.setAlphaComponent(Color.WHITE, if (isLight) 0x35 else 0x20),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, width, height, sheenPaint)
            sheenPaint.shader = null
        }
    }

    /**
     * Attaches or refreshes the custom sticker overlay layer and adjusts text colors on WalletCardComponent.
     */
    @JvmStatic
    fun syncComponent(
        frontFace: FrameLayout?,
        holderView: TextView?,
        balanceView: AnimatedTextView?,
        usdView: AnimatedTextView?,
        insertIndex: Int
    ) {
        if (frontFace == null) return
        val style = BalgramWalletCardConfig.getStyle()
        val existing = frontFace.findViewWithTag<View>(OVERLAY_TAG)

        if (!style.enabled) {
            if (existing != null) {
                frontFace.removeView(existing)
            }
            holderView?.setTextColor(Color.WHITE)
            balanceView?.setTextColor(Color.WHITE)
            usdView?.setTextColor(0xFF87EFFF.toInt())
            return
        }

        val isLight = BalgramWalletCardConfig.isLightSurface(style)
        holderView?.setTextColor(if (isLight) 0xFF0F172A.toInt() else Color.WHITE)
        balanceView?.setTextColor(if (isLight) 0xFF0F172A.toInt() else Color.WHITE)
        usdView?.setTextColor(if (isLight) 0xFF475569.toInt() else ColorUtils.blendARGB(style.endColor, Color.WHITE, 0.70f))

        val overlay = if (existing is WalletStickersOverlayView) {
            existing
        } else {
            if (existing != null) frontFace.removeView(existing)
            val created = WalletStickersOverlayView(frontFace.context).apply {
                tag = OVERLAY_TAG
                isClickable = false
                isFocusable = false
            }
            val safeIdx = insertIndex.coerceIn(0, frontFace.childCount)
            frontFace.addView(
                created,
                safeIdx,
                LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT, Gravity.FILL)
            )
            created
        }
        overlay.updateStickers(style.stickers)
    }

    private class WalletStickersOverlayView(context: Context) : View(context) {
        private var stickers: List<BalgramWalletCardConfig.CardSticker> = emptyList()
        private val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
        }

        fun updateStickers(next: List<BalgramWalletCardConfig.CardSticker>) {
            stickers = next
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            if (stickers.isEmpty() || width <= 0 || height <= 0) return
            val baseSize = height * 0.17f
            for (s in stickers) {
                val cx = s.xNorm * width
                val cy = s.yNorm * height
                canvas.save()
                canvas.translate(cx, cy)
                canvas.rotate(s.rotation)
                textPaint.textSize = baseSize * s.scale
                val fm = textPaint.fontMetrics
                val baseline = -(fm.ascent + fm.descent) * 0.5f
                canvas.drawText(s.glyph, 0f, baseline, textPaint)
                canvas.restore()
            }
        }
    }
}
