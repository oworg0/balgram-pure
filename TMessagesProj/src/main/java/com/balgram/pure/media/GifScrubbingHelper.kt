package com.balgram.pure.media

import com.balgram.pure.config.BalgramConfig
import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * Pure math and debouncing helper for interactive GIF scrubbing.
 *
 * Designed to stay Android-free so seek target calculations and hysteresis/debounce
 * rules are fully unit-testable on the JVM.
 *
 * TODO(13.5.0, needs-device-verify): Bind [SeekDebouncer] / [progressToMs] / [msToProgress]
 * to `AnimatedFileDrawable.seekTo(...)` inside `PhotoViewer` on PC during device verification.
 */
object GifScrubbingHelper {

    /** Minimum animation duration (ms) for which scrubbing is useful. */
    const val MIN_SCRUBBABLE_DURATION_MS = 1_000L

    /** Default minimum interval between consecutive seek calls while dragging. */
    const val DEFAULT_DEBOUNCE_MS = 32L

    /** Default minimum delta (ms) before dispatching another seek call. */
    const val SEEK_EPSILON_MS = 40L

    data class SeekDecision(
        val shouldSeek: Boolean,
        val targetMs: Long,
        val normalizedProgress: Float
    )

    @JvmStatic
    @JvmOverloads
    fun shouldEnableScrubbing(
        durationMs: Long,
        isEnabled: Boolean = BalgramConfig.isGifSeekbarEnabled()
    ): Boolean = isEnabled && durationMs >= MIN_SCRUBBABLE_DURATION_MS

    @JvmStatic
    fun clampProgress(progress: Float): Float {
        if (progress.isNaN()) return 0f
        if (progress <= 0f) return 0f
        if (progress >= 1f) return 1f
        return progress
    }

    @JvmStatic
    fun clampTimeMs(positionMs: Long, durationMs: Long): Long {
        if (durationMs <= 0L) return 0L
        return positionMs.coerceIn(0L, durationMs)
    }

    @JvmStatic
    fun progressToMs(progress: Float, durationMs: Long): Long {
        if (durationMs <= 0L) return 0L
        val clamped = clampProgress(progress)
        return (clamped.toDouble() * durationMs.toDouble()).roundToLong().coerceIn(0L, durationMs)
    }

    @JvmStatic
    fun msToProgress(positionMs: Long, durationMs: Long): Float {
        if (durationMs <= 0L) return 0f
        val clamped = clampTimeMs(positionMs, durationMs)
        return (clamped.toDouble() / durationMs.toDouble()).toFloat().coerceIn(0f, 1f)
    }

    @JvmStatic
    @JvmOverloads
    fun shouldDispatchSeek(
        lastSeekAtMs: Long,
        nowMs: Long,
        lastTargetMs: Long,
        newTargetMs: Long,
        isFinalScrubEvent: Boolean = false,
        debounceMs: Long = DEFAULT_DEBOUNCE_MS,
        minDeltaMs: Long = SEEK_EPSILON_MS
    ): Boolean {
        if (lastSeekAtMs < 0L || lastTargetMs < 0L) return true
        if (isFinalScrubEvent) return newTargetMs != lastTargetMs
        val elapsed = nowMs - lastSeekAtMs
        if (elapsed < debounceMs) return false
        return abs(newTargetMs - lastTargetMs) >= minDeltaMs
    }

    /**
     * Stateful debounce helper tracking the last dispatched seek timestamp and target
     * so `AnimatedFileDrawable.seekTo(...)` is never flooded during continuous drags.
     */
    class SeekDebouncer(
        private val debounceMs: Long = DEFAULT_DEBOUNCE_MS,
        private val minDeltaMs: Long = SEEK_EPSILON_MS
    ) {
        private var lastSeekAtMs: Long = -1L
        private var lastTargetMs: Long = -1L

        fun evaluate(
            progress: Float,
            durationMs: Long,
            nowMs: Long,
            isFinalScrubEvent: Boolean = false
        ): SeekDecision {
            val normalized = clampProgress(progress)
            if (durationMs <= 0L) {
                return SeekDecision(shouldSeek = false, targetMs = 0L, normalizedProgress = 0f)
            }
            val targetMs = progressToMs(normalized, durationMs)
            val dispatch = shouldDispatchSeek(
                lastSeekAtMs = lastSeekAtMs,
                nowMs = nowMs,
                lastTargetMs = lastTargetMs,
                newTargetMs = targetMs,
                isFinalScrubEvent = isFinalScrubEvent,
                debounceMs = debounceMs,
                minDeltaMs = minDeltaMs
            )
            if (dispatch) {
                lastSeekAtMs = nowMs
                lastTargetMs = targetMs
            }
            return SeekDecision(shouldSeek = dispatch, targetMs = targetMs, normalizedProgress = normalized)
        }

        fun reset() {
            lastSeekAtMs = -1L
            lastTargetMs = -1L
        }
    }
}
