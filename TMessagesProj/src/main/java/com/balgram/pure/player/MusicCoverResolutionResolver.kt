package com.balgram.pure.player

import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.tier.BalgramCapabilities
import com.balgram.pure.tier.BalgramCapabilitiesProvider

/**
 * Pure JVM target-resolution and downsampling helper for music album artwork.
 *
 * Always honors [BalgramCapabilities.hqCoversDownsample] from [BalgramCapabilitiesProvider.get]
 * (never reading `BuildConfig.IS_LITE` directly) so Lite builds stay RAM-bounded even when
 * [BalgramConfig.KEY_MUSIC_HQ_COVERS] is enabled.
 *
 * TODO(13.5.0, needs-device-verify): Wire into `AudioPlayerAlert` and cover loaders on PC.
 */
object MusicCoverResolutionResolver {

    const val HQ_COVER_TARGET_PX = 1280
    const val STANDARD_COVER_TARGET_PX = 512
    const val LITE_HQ_COVER_TARGET_PX = 640
    const val LITE_STANDARD_COVER_TARGET_PX = 384

    @JvmStatic
    @JvmOverloads
    fun shouldDownsample(
        capabilities: BalgramCapabilities = BalgramCapabilitiesProvider.get()
    ): Boolean = capabilities.hqCoversDownsample

    @JvmStatic
    @JvmOverloads
    fun isEffectiveHqEnabled(
        hqCoversPreference: Boolean = BalgramConfig.isMusicHqCovers(),
        capabilities: BalgramCapabilities = BalgramCapabilitiesProvider.get()
    ): Boolean = hqCoversPreference && !capabilities.hqCoversDownsample

    @JvmStatic
    @JvmOverloads
    fun resolveTargetSizePx(
        hqCoversPreference: Boolean = BalgramConfig.isMusicHqCovers(),
        capabilities: BalgramCapabilities = BalgramCapabilitiesProvider.get()
    ): Int {
        return if (capabilities.hqCoversDownsample) {
            if (hqCoversPreference) LITE_HQ_COVER_TARGET_PX else LITE_STANDARD_COVER_TARGET_PX
        } else {
            if (hqCoversPreference) HQ_COVER_TARGET_PX else STANDARD_COVER_TARGET_PX
        }
    }

    /**
     * Computes a power-of-two `inSampleSize` so decoded album art fits within the effective
     * target size for the active tier capability profile.
     */
    @JvmStatic
    @JvmOverloads
    fun calculateSampleSize(
        sourceWidth: Int,
        sourceHeight: Int,
        hqCoversPreference: Boolean = BalgramConfig.isMusicHqCovers(),
        capabilities: BalgramCapabilities = BalgramCapabilitiesProvider.get()
    ): Int {
        if (sourceWidth <= 0 || sourceHeight <= 0) return 1
        val target = resolveTargetSizePx(hqCoversPreference, capabilities)
        var sampleSize = 1
        val maxSide = maxOf(sourceWidth, sourceHeight)
        while ((maxSide / sampleSize) > target) {
            sampleSize *= 2
        }
        return sampleSize.coerceAtLeast(1)
    }
}
