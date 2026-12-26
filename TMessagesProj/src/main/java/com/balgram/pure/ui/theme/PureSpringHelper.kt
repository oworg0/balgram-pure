package com.balgram.pure.ui.theme

import android.animation.TimeInterpolator
import android.view.View
import android.view.animation.Interpolator
import android.view.animation.OvershootInterpolator
import androidx.core.math.MathUtils
import androidx.dynamicanimation.animation.DynamicAnimation
import androidx.dynamicanimation.animation.SpringAnimation
import androidx.dynamicanimation.animation.SpringForce
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.config.BalgramConfig.ScreenTransitionType
import kotlin.math.cos
import kotlin.math.exp

/**
 * Spring physics interpolators & screen transition math for balGram Pure.
 * Keeps ActionBarLayout / BottomSheet / ActionBarPopupWindow hooks minimal (1–3 lines).
 */
object PureSpringHelper {

    /**
     * Smooth underdamped spring curve resembling SpringForce(damping=0.78, stiffness=320).
     * Reaches ~1.03 at peak before settling smoothly at 1.0.
     */
    private class DampedSpringInterpolator(
        private val damping: Float = 7.8f,
        private val frequency: Float = 11.5f
    ) : Interpolator {
        override fun getInterpolation(t: Float): Float {
            if (t <= 0f) return 0f
            if (t >= 1f) return 1f
            val raw = 1.0 - exp((-damping * t).toDouble()) * cos((frequency * t).toDouble())
            val endVal = 1.0 - exp((-damping).toDouble()) * cos(frequency.toDouble())
            return (raw / endVal).toFloat()
        }
    }

    private val transitionSpring: Interpolator = DampedSpringInterpolator(damping = 8.4f, frequency = 9.2f)
    private val panelOvershoot: Interpolator = OvershootInterpolator(0.92f)
    private val popupOvershoot: Interpolator = OvershootInterpolator(1.05f)

    @JvmStatic
    fun isSpringEnabled(): Boolean = BalgramConfig.isInitialized() && BalgramConfig.isAnimSpringPhysics()

    @JvmStatic
    fun getTransitionInterpolator(fallback: Interpolator): Interpolator =
        if (isSpringEnabled()) transitionSpring else fallback

    @JvmStatic
    fun getPanelInterpolator(fallback: Interpolator): Interpolator =
        if (isSpringEnabled()) panelOvershoot else fallback

    @JvmStatic
    fun getPopupInterpolator(fallback: Interpolator): Interpolator =
        if (isSpringEnabled()) popupOvershoot else fallback

    @JvmStatic
    fun getTransitionTimeInterpolator(fallback: TimeInterpolator): TimeInterpolator =
        if (isSpringEnabled()) transitionSpring else fallback

    @JvmStatic
    fun getTransitionDurationMs(open: Boolean, preview: Boolean, fallbackMs: Float): Float {
        if (preview) return fallbackMs
        return when (BalgramConfig.getAnimTransitionType()) {
            ScreenTransitionType.STANDARD -> fallbackMs
            ScreenTransitionType.IOS -> if (open) 280f else 250f
            ScreenTransitionType.FADE -> 190f
            ScreenTransitionType.SCALE -> 220f
            ScreenTransitionType.SLIDE_UP -> if (open) 260f else 220f
            ScreenTransitionType.NONE -> 1f
        }
    }

    /**
     * Runs a SpringForce animation on a view property when spring physics is enabled.
     */
    @JvmStatic
    fun animateSpringProperty(
        view: View,
        property: DynamicAnimation.ViewProperty,
        finalValue: Float,
        dampingRatio: Float = SpringForce.DAMPING_RATIO_LOW_BOUNCY,
        stiffness: Float = SpringForce.STIFFNESS_MEDIUM
    ): SpringAnimation {
        val anim = SpringAnimation(view, property, finalValue).apply {
            spring = SpringForce(finalValue).apply {
                this.dampingRatio = dampingRatio
                this.stiffness = stiffness
            }
        }
        anim.start()
        return anim
    }

    /**
     * Applies non-preview screen transition transforms to containerView / containerViewBack.
     * Returns true if a custom transition mode handled the frame, false for stock Telegram behavior.
     */
    @JvmStatic
    fun applyScreenTransitionFrame(
        open: Boolean,
        containerView: View,
        containerViewBack: View,
        interpolated: Float
    ): Boolean {
        val type = BalgramConfig.getAnimTransitionType()
        if (type == ScreenTransitionType.STANDARD) return false

        val clamped = MathUtils.clamp(interpolated, 0f, 1f)
        val w = containerView.measuredWidth.takeIf { it > 0 } ?: containerView.width.coerceAtLeast(1)
        val h = containerView.measuredHeight.takeIf { it > 0 } ?: containerView.height.coerceAtLeast(1)

        when (type) {
            ScreenTransitionType.NONE -> {
                resetTransitionViews(containerView, containerViewBack)
            }
            ScreenTransitionType.IOS -> {
                val parallaxOffset = w * 0.28f
                if (open) {
                    containerView.alpha = 1f
                    containerView.scaleX = 1f
                    containerView.scaleY = 1f
                    containerView.translationY = 0f
                    containerView.translationX = w * (1f - interpolated)

                    containerViewBack.alpha = 1f - 0.14f * clamped
                    containerViewBack.scaleX = 1f
                    containerViewBack.scaleY = 1f
                    containerViewBack.translationY = 0f
                    containerViewBack.translationX = -parallaxOffset * clamped
                } else {
                    containerViewBack.alpha = 1f
                    containerViewBack.scaleX = 1f
                    containerViewBack.scaleY = 1f
                    containerViewBack.translationY = 0f
                    containerViewBack.translationX = w * interpolated

                    containerView.alpha = 0.86f + 0.14f * clamped
                    containerView.scaleX = 1f
                    containerView.scaleY = 1f
                    containerView.translationY = 0f
                    containerView.translationX = -parallaxOffset * (1f - clamped)
                }
            }
            ScreenTransitionType.FADE -> {
                if (open) {
                    containerView.translationX = 0f
                    containerView.translationY = 0f
                    containerView.scaleX = 1f
                    containerView.scaleY = 1f
                    containerView.alpha = clamped

                    containerViewBack.translationX = 0f
                    containerViewBack.translationY = 0f
                    containerViewBack.scaleX = 1f
                    containerViewBack.scaleY = 1f
                    containerViewBack.alpha = 1f - 0.15f * clamped
                } else {
                    containerViewBack.translationX = 0f
                    containerViewBack.translationY = 0f
                    containerViewBack.scaleX = 1f
                    containerViewBack.scaleY = 1f
                    containerViewBack.alpha = 1f - clamped

                    containerView.translationX = 0f
                    containerView.translationY = 0f
                    containerView.scaleX = 1f
                    containerView.scaleY = 1f
                    containerView.alpha = 0.85f + 0.15f * clamped
                }
            }
            ScreenTransitionType.SCALE -> {
                if (open) {
                    val s = 0.90f + 0.10f * interpolated
                    containerView.translationX = 0f
                    containerView.translationY = 0f
                    containerView.scaleX = s
                    containerView.scaleY = s
                    containerView.alpha = clamped

                    containerViewBack.translationX = 0f
                    containerViewBack.translationY = 0f
                    val backS = 1f - 0.04f * clamped
                    containerViewBack.scaleX = backS
                    containerViewBack.scaleY = backS
                    containerViewBack.alpha = 1f - 0.20f * clamped
                } else {
                    val s = 1f - 0.10f * interpolated
                    containerViewBack.translationX = 0f
                    containerViewBack.translationY = 0f
                    containerViewBack.scaleX = s
                    containerViewBack.scaleY = s
                    containerViewBack.alpha = 1f - clamped

                    containerView.translationX = 0f
                    containerView.translationY = 0f
                    val frontS = 0.96f + 0.04f * clamped
                    containerView.scaleX = frontS
                    containerView.scaleY = frontS
                    containerView.alpha = 0.80f + 0.20f * clamped
                }
            }
            ScreenTransitionType.SLIDE_UP -> {
                val shift = h * 0.30f
                if (open) {
                    containerView.translationX = 0f
                    containerView.scaleX = 1f
                    containerView.scaleY = 1f
                    containerView.translationY = shift * (1f - interpolated)
                    containerView.alpha = clamped

                    containerViewBack.translationX = 0f
                    containerViewBack.translationY = 0f
                    containerViewBack.scaleX = 1f
                    containerViewBack.scaleY = 1f
                    containerViewBack.alpha = 1f - 0.12f * clamped
                } else {
                    containerViewBack.translationX = 0f
                    containerViewBack.scaleX = 1f
                    containerViewBack.scaleY = 1f
                    containerViewBack.translationY = shift * interpolated
                    containerViewBack.alpha = 1f - clamped

                    containerView.translationX = 0f
                    containerView.translationY = 0f
                    containerView.scaleX = 1f
                    containerView.scaleY = 1f
                    containerView.alpha = 0.88f + 0.12f * clamped
                }
            }
            ScreenTransitionType.STANDARD -> return false
        }
        return true
    }

    @JvmStatic
    fun resetTransitionViews(containerView: View?, containerViewBack: View?) {
        containerView?.apply {
            alpha = 1f
            scaleX = 1f
            scaleY = 1f
            translationX = 0f
            translationY = 0f
        }
        containerViewBack?.apply {
            alpha = 1f
            scaleX = 1f
            scaleY = 1f
            translationX = 0f
            translationY = 0f
        }
    }
}
