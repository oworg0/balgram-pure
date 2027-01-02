package com.balgram.pure.camera

import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.tier.BalgramCapabilities
import com.balgram.pure.tier.BalgramCapabilitiesProvider

/**
 * State checks and safe live-camera bypass helpers for Compact Camera mode.
 *
 * When enabled (defaulting to [BalgramCapabilities.compactCameraDefault]: `false` on `full`,
 * `true` on `lite`), attachment sheets skip initializing the live camera sensor preview
 * while preserving tap-to-capture camera access.
 *
 * TODO(13.5.0, needs-device-verify): Verify attachment camera tile tap-through and sensor
 * release behavior on real devices in both full and lite tiers.
 */
object CompactCameraHelper {

    @JvmStatic
    fun isCompactCameraEnabled(): Boolean = BalgramConfig.isCompactCameraButton()

    @JvmStatic
    fun resolveDefault(capabilities: BalgramCapabilities = BalgramCapabilitiesProvider.get()): Boolean =
        capabilities.compactCameraDefault

    /**
     * Returns true when `ChatAttachAlertPhotoLayout.showCamera()` should bypass initializing
     * the live camera sensor preview to save RAM/battery or honor user preference.
     */
    @JvmStatic
    fun shouldSkipLiveCameraPreview(): Boolean = isCompactCameraEnabled()

    /**
     * Pure decision helper for tests and callers providing explicit flags.
     */
    @JvmStatic
    fun shouldBypassLivePreview(
        needCamera: Boolean,
        compactCameraEnabled: Boolean
    ): Boolean = needCamera && compactCameraEnabled
}
