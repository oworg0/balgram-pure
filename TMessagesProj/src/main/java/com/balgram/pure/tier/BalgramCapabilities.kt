package com.balgram.pure.tier

/**
 * Tier capability flags abstracting `full` vs `lite` build differences.
 *
 * Wave 1-3 features must read capabilities from [BalgramCapabilitiesProvider.current]
 * instead of checking `BuildConfig.IS_LITE` directly. Stage 6 will provide flavor-specific
 * `src/full/` and `src/lite/` overrides without changing feature call sites.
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
 * Default `full`-tier capability implementation used until Stage 6 wires `src/full/` and `src/lite/`.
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
 * Reference `lite`-tier capability preset ready for Stage 6 flavor wiring.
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
 * Safe to call from both Kotlin and Java (no dependency on `BuildConfig.IS_LITE`).
 */
object BalgramCapabilitiesProvider {
    @Volatile
    private var active: BalgramCapabilities = FullBalgramCapabilities

    @JvmStatic
    fun get(): BalgramCapabilities = active

    @JvmStatic
    fun set(capabilities: BalgramCapabilities) {
        active = capabilities
    }

    @JvmStatic
    fun resetToDefault() {
        active = FullBalgramCapabilities
    }
}
