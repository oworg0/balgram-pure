package com.balgram.pure.ui

import android.content.Context
import android.content.res.Configuration
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.config.BalgramThemeConfig
import org.telegram.messenger.ApplicationLoader
import kotlin.math.abs

/**
 * Extended text size reduction and safe application-wide UI font scale helper.
 *
 * Pure clamping/math functions are free of Android framework calls so they can be
 * verified directly on the JVM. Context wrapping is guarded to avoid disrupting
 * early startup or `BalgramIconPackResources` wrapping.
 *
 * TODO(13.5.0, needs-device-verify): Verify Configuration.fontScale wrapping coexists
 * cleanly with BalgramIconPackResources and density/tablet changes on device.
 */
object FontScaleHelper {

    const val STOCK_MIN_CHAT_FONT_SIZE = 12
    const val OVERRIDE_MIN_CHAT_FONT_SIZE = 8
    const val MAX_CHAT_FONT_SIZE = 30

    const val DEFAULT_APP_UI_FONT_SCALE = BalgramThemeConfig.DEFAULT_APP_UI_FONT_SCALE
    const val MIN_APP_UI_FONT_SCALE = BalgramThemeConfig.MIN_APP_UI_FONT_SCALE
    const val MAX_APP_UI_FONT_SCALE = BalgramThemeConfig.MAX_APP_UI_FONT_SCALE

    private const val SCALE_EPSILON = 0.001f

    @JvmStatic
    fun resolveMinChatFontSize(overrideEnabled: Boolean): Int =
        if (overrideEnabled) OVERRIDE_MIN_CHAT_FONT_SIZE else STOCK_MIN_CHAT_FONT_SIZE

    @JvmStatic
    fun clampChatFontSize(size: Int, overrideEnabled: Boolean): Int =
        size.coerceIn(resolveMinChatFontSize(overrideEnabled), MAX_CHAT_FONT_SIZE)

    @JvmStatic
    fun clampAppUiFontScale(scale: Float): Float =
        if (!scale.isFinite()) DEFAULT_APP_UI_FONT_SCALE
        else scale.coerceIn(MIN_APP_UI_FONT_SCALE, MAX_APP_UI_FONT_SCALE)

    @JvmStatic
    fun shouldApplyFontScaleOverride(appScaleOverride: Float): Boolean =
        abs(clampAppUiFontScale(appScaleOverride) - DEFAULT_APP_UI_FONT_SCALE) > SCALE_EPSILON

    @JvmStatic
    fun resolveTargetFontScale(systemFontScale: Float, appScaleOverride: Float): Float {
        val clampedOverride = clampAppUiFontScale(appScaleOverride)
        if (shouldApplyFontScaleOverride(clampedOverride)) {
            return clampedOverride
        }
        return if (systemFontScale.isFinite() && systemFontScale > 0f) {
            systemFontScale
        } else {
            DEFAULT_APP_UI_FONT_SCALE
        }
    }

    @JvmStatic
    fun isMinFontSizeOverrideActive(): Boolean {
        return try {
            if (BalgramConfig.isInitialized()) {
                BalgramConfig.isMinFontSizeOverride()
            } else {
                val ctx = ApplicationLoader.applicationContext ?: return false
                ctx.getSharedPreferences(BalgramConfig.PREFS_NAME, Context.MODE_PRIVATE)
                    .getBoolean(BalgramConfig.KEY_MIN_FONT_SIZE_OVERRIDE, false)
            }
        } catch (_: Throwable) {
            false
        }
    }

    @JvmStatic
    fun getMinChatFontSize(): Int = resolveMinChatFontSize(isMinFontSizeOverrideActive())

    @JvmStatic
    fun clampChatFontSize(size: Int): Int = clampChatFontSize(size, isMinFontSizeOverrideActive())

    private fun readAppUiFontScaleSafe(context: Context?): Float {
        return try {
            if (BalgramConfig.isInitialized()) {
                BalgramConfig.getAppUiFontScale()
            } else if (context != null) {
                val raw = context.getSharedPreferences(BalgramConfig.PREFS_NAME, Context.MODE_PRIVATE)
                    .getFloat(BalgramConfig.KEY_APP_UI_FONT_SCALE, DEFAULT_APP_UI_FONT_SCALE)
                clampAppUiFontScale(raw)
            } else {
                DEFAULT_APP_UI_FONT_SCALE
            }
        } catch (_: Throwable) {
            DEFAULT_APP_UI_FONT_SCALE
        }
    }

    /**
     * Safely wraps [base] with a cloned [Configuration] applying `app_ui_font_scale`
     * when an override is active (`!= 1.0f`). Returns [base] unchanged on default
     * scale or any platform error so `BalgramIconPackResources` stays unaffected.
     *
     * TODO(13.5.0, needs-device-verify): Confirm attachBaseContext + createConfigurationContext
     * preserves SharedPreferences and BalgramIconPackResources across Android 8-15.
     */
    @JvmStatic
    fun wrapContext(base: Context?): Context? {
        if (base == null) return null
        val scale = readAppUiFontScaleSafe(base)
        if (!shouldApplyFontScaleOverride(scale)) return base
        return try {
            val res = base.resources ?: return base
            val config = Configuration(res.configuration)
            val target = resolveTargetFontScale(config.fontScale, scale)
            if (abs(config.fontScale - target) <= SCALE_EPSILON) return base
            config.fontScale = target
            base.createConfigurationContext(config) ?: base
        } catch (_: Throwable) {
            // Fall back silently to base context without leaking exception details.
            base
        }
    }

    /**
     * Updates [config.fontScale] in place during `onConfigurationChanged` when an
     * application UI font scale override is active.
     */
    @JvmStatic
    fun applyToConfiguration(config: Configuration?) {
        if (config == null) return
        val scale = readAppUiFontScaleSafe(ApplicationLoader.applicationContext)
        if (!shouldApplyFontScaleOverride(scale)) return
        try {
            config.fontScale = resolveTargetFontScale(config.fontScale, scale)
        } catch (_: Throwable) {
            // Keep existing configuration unchanged if platform rejects mutation.
        }
    }
}
