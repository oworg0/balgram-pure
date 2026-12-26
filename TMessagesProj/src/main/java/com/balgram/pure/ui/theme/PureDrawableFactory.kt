package com.balgram.pure.ui.theme

import android.content.res.ColorStateList
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import org.telegram.messenger.AndroidUtilities

/**
 * Factory for flat matte drawables used in balGram Pure (Minimal Pill / Old Classic / Settings cards).
 * Intentionally avoids blur and 1dp borders on primary surfaces.
 */
object PureDrawableFactory {

    @JvmStatic
    fun createRoundedRect(color: Int, radiusDp: Float): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(color)
            cornerRadius = AndroidUtilities.dpf2(radiusDp)
        }
    }

    @JvmStatic
    fun createRoundedRect(
        color: Int,
        topLeftDp: Float,
        topRightDp: Float,
        bottomRightDp: Float,
        bottomLeftDp: Float
    ): GradientDrawable {
        val tl = AndroidUtilities.dpf2(topLeftDp)
        val tr = AndroidUtilities.dpf2(topRightDp)
        val br = AndroidUtilities.dpf2(bottomRightDp)
        val bl = AndroidUtilities.dpf2(bottomLeftDp)
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(color)
            cornerRadii = floatArrayOf(tl, tl, tr, tr, br, br, bl, bl)
        }
    }

    @JvmStatic
    fun createPill(color: Int, radiusDp: Float = 24f): GradientDrawable =
        createRoundedRect(color, radiusDp)

    @JvmStatic
    fun createCard(color: Int, radiusDp: Float = 16f): GradientDrawable =
        createRoundedRect(color, radiusDp)

    @JvmStatic
    fun createCircle(color: Int): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(color)
        }
    }

    @JvmStatic
    fun createCircleWithStroke(color: Int, strokeColor: Int, strokeDp: Float): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(color)
            setStroke(AndroidUtilities.dp(strokeDp), strokeColor)
        }
    }

    @JvmStatic
    fun createStrokeRoundedRect(
        color: Int,
        strokeColor: Int,
        strokeDp: Float,
        radiusDp: Float
    ): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(color)
            setStroke(AndroidUtilities.dp(strokeDp), strokeColor)
            cornerRadius = AndroidUtilities.dpf2(radiusDp)
        }
    }

    @JvmStatic
    fun createRoundedRipple(
        backgroundColor: Int,
        rippleColor: Int,
        radiusDp: Float
    ): Drawable {
        val content = createRoundedRect(backgroundColor, radiusDp)
        val mask = createRoundedRect(0xFFFFFFFF.toInt(), radiusDp)
        return RippleDrawable(ColorStateList.valueOf(rippleColor), content, mask)
    }

    @JvmStatic
    fun createRoundedRipple(
        backgroundColor: Int,
        rippleColor: Int,
        topLeftDp: Float,
        topRightDp: Float,
        bottomRightDp: Float,
        bottomLeftDp: Float
    ): Drawable {
        val content = createRoundedRect(backgroundColor, topLeftDp, topRightDp, bottomRightDp, bottomLeftDp)
        val mask = createRoundedRect(0xFFFFFFFF.toInt(), topLeftDp, topRightDp, bottomRightDp, bottomLeftDp)
        return RippleDrawable(ColorStateList.valueOf(rippleColor), content, mask)
    }
}
