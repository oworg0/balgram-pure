package com.balgram.pure.tier

import org.telegram.messenger.BuildConfig

/**
 * Tier capability flags abstracting `full` vs `lite` build differences.
 *
 * Wave 1-3 features must read capabilities from [BalgramCapabilitiesProvider.get]
 * instead of checking `BuildConfig.IS_LITE` directly. `BuildConfig.IS_LITE` is strictly
 * isolated inside `com.balgram.pure.tier.*`. Stage 6B will provide flavor-specific
 * `src/full/` and `src/lite/` feature module overrides without changing feature call sites.
 */
interface BalgramCapabilities {
    /** Whether real-time blur effects (headers, glass bars, sheets, backdrops) are allowed. */
    val isBlurAllowed: Boolean

    /** Whether Telegram's device performance class should be forced to LOW. */
    val forceLowPerformanceClass: Boolean

    /** Scale multiplier applied to bitmap/cover/avatar caches (1.0f on full, reduced on lite). */
    val bitmapCacheScale: Float

    /** Whether compact camera UI mode is selected by default. */
    val compactCameraDefault: Boolean

    /** Whether high-FPS round video recording is permitted. */
    val allowHighFpsRoundVideo: Boolean

    /** Whether high-resolution music/album covers should be downsampled to save RAM. */
    val hqCoversDownsample: Boolean

    /** Maximum sticker/GIF grid columns allowed to cap concurrent animated decoding. */
    val maxStickerGifColumns: Int
}

/**
 * `full`-tier capability implementation.
 */
object FullBalgramCapabilities : BalgramCapabilities {
    override val isBlurAllowed: Boolean = true
    override val forceLowPerformanceClass: Boolean = false
    override val bitmapCacheScale: Float = 1.0f
    override val compactCameraDefault: Boolean = false
    override val allowHighFpsRoundVideo: Boolean = true
    override val hqCoversDownsample: Boolean = false
    override val maxStickerGifColumns: Int = 9
}

/**
 * `lite`-tier capability preset.
 */
object LiteBalgramCapabilities : BalgramCapabilities {
    override val isBlurAllowed: Boolean = false
    override val forceLowPerformanceClass: Boolean = true
    override val bitmapCacheScale: Float = 0.5f
    override val compactCameraDefault: Boolean = true
    override val allowHighFpsRoundVideo: Boolean = false
    override val hqCoversDownsample: Boolean = true
    override val maxStickerGifColumns: Int = 5
}

/**
 * Process-wide provider for [BalgramCapabilities].
 *
 * This is the single place allowed to bridge `org.telegram.messenger.BuildConfig.IS_LITE`
 * to runtime tier capabilities. Pure JVM unit tests may override the active implementation
 * via [setForTest] / [set] and restore the build default via [reset] / [resetToDefault].
 */
object BalgramCapabilitiesProvider {
    @Volatile
    private var active: BalgramCapabilities = resolveDefaultFromBuildConfig()

    @JvmStatic
    fun resolveForIsLite(isLite: Boolean): BalgramCapabilities =
        if (isLite) LiteBalgramCapabilities else FullBalgramCapabilities

    @JvmStatic
    fun defaultCapabilities(): BalgramCapabilities = resolveDefaultFromBuildConfig()

    internal fun resolveDefaultFromBuildConfig(): BalgramCapabilities =
        resolveForIsLite(BuildConfig.IS_LITE)

    @JvmStatic
    fun get(): BalgramCapabilities = active

    @JvmStatic
    fun set(capabilities: BalgramCapabilities) {
        active = capabilities
    }

    @JvmStatic
    fun setForTest(capabilities: BalgramCapabilities) {
        active = capabilities
    }

    @JvmStatic
    fun resetToDefault() {
        active = resolveDefaultFromBuildConfig()
    }

    @JvmStatic
    fun reset() {
        resetToDefault()
    }
}
