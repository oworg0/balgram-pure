package com.balgram.pure.ui

import android.content.Context
import android.os.Build
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.tier.BalgramCapabilities
import com.balgram.pure.tier.BalgramCapabilitiesProvider
import kotlin.math.min

/**
 * Pure JVM pinch-to-zoom state machine + Android [ScaleGestureDetector] wrapper
 * for Stickers, Emoji, and GIF grids in `EmojiView`.
 *
 * - Never reads `BuildConfig.IS_LITE` directly; sticker & GIF max columns are bounded by
 *   [BalgramCapabilities.maxStickerGifColumns] via [BalgramCapabilitiesProvider.get].
 * - Uses hysteresis thresholds ([SPREAD_STEP_FACTOR] / [PINCH_STEP_FACTOR]) so small gesture
 *   jitter never thrashes RecyclerView span counts.
 *
 * TODO(13.5.0, needs-device-verify): Verify pinch hysteresis feel, scroll handoff, and
 * Lite-tier column clamping inside `EmojiView` on physical devices.
 */
class EmojiPanelPinchZoomHelper(
    context: Context,
    private val targetView: View,
    private val kind: GridKind,
    private val currentColsProvider: () -> Int,
    private val onColsChanged: (Int) -> Unit,
    private val enabledProvider: () -> Boolean = { BalgramConfig.isEmojiPanelPinchZoomEnabled() }
) {

    enum class GridKind(val minCols: Int, val baseMaxCols: Int) {
        STICKERS(minCols = MIN_STICKERS_COLS, baseMaxCols = MAX_STICKERS_COLS_FULL),
        EMOJI(minCols = MIN_EMOJI_COLS, baseMaxCols = MAX_EMOJI_COLS),
        GIFS(minCols = MIN_GIFS_COLS, baseMaxCols = MAX_GIFS_COLS_FULL)
    }

    fun interface IntProvider {
        fun get(): Int
    }

    fun interface IntConsumer {
        fun accept(value: Int)
    }

    /**
     * Pure JVM state machine handling cumulative pinch factor, hysteresis dead-zone,
     * and capability-aware column clamping.
     */
    class PinchZoomStateMachine(
        val kind: GridKind,
        private val spreadStepFactor: Float = SPREAD_STEP_FACTOR,
        private val pinchStepFactor: Float = PINCH_STEP_FACTOR,
        private val capabilitiesProvider: () -> BalgramCapabilities = { BalgramCapabilitiesProvider.get() }
    ) {
        private var cumulativeScale: Float = 1f
        var isPinching: Boolean = false
            private set

        fun onScaleBegin() {
            cumulativeScale = 1f
            isPinching = true
        }

        /**
         * Processes a single scale delta and returns the new target column count when a
         * hysteresis threshold is crossed, or `null` if no column change should occur.
         */
        fun onScale(scaleFactor: Float, currentCols: Int): Int? {
            if (!isPinching || !scaleFactor.isFinite() || scaleFactor <= 0f) return null
            val caps = capabilitiesProvider()
            val clampedCurrent = clampColumns(kind, currentCols, caps)
            cumulativeScale *= scaleFactor
            if (!cumulativeScale.isFinite() || cumulativeScale <= 0f) {
                cumulativeScale = 1f
                return null
            }

            val next = when {
                cumulativeScale >= spreadStepFactor -> {
                    // Spreading fingers -> larger items -> fewer columns
                    cumulativeScale = 1f
                    clampColumns(kind, clampedCurrent - 1, caps)
                }
                cumulativeScale <= pinchStepFactor -> {
                    // Pinching in -> smaller items -> more columns
                    cumulativeScale = 1f
                    clampColumns(kind, clampedCurrent + 1, caps)
                }
                else -> clampedCurrent
            }
            return if (next != clampedCurrent) next else null
        }

        fun onScaleEnd() {
            cumulativeScale = 1f
            isPinching = false
        }

        fun getCumulativeScale(): Float = cumulativeScale
    }

    private val stateMachine = PinchZoomStateMachine(kind)

    private val detector = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScaleBegin(detector: ScaleGestureDetector): Boolean {
            if (!enabledProvider()) return false
            stateMachine.onScaleBegin()
            targetView.parent?.requestDisallowInterceptTouchEvent(true)
            return true
        }

        override fun onScale(detector: ScaleGestureDetector): Boolean {
            if (!enabledProvider()) return false
            val next = stateMachine.onScale(detector.scaleFactor, currentColsProvider())
            if (next != null) {
                onColsChanged(next)
            }
            return true
        }

        override fun onScaleEnd(detector: ScaleGestureDetector) {
            stateMachine.onScaleEnd()
            targetView.parent?.requestDisallowInterceptTouchEvent(false)
        }
    })

    init {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            detector.isQuickScaleEnabled = false
        }
    }

    fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        if (!enabledProvider()) return false
        if (ev.pointerCount >= 2 || stateMachine.isPinching) {
            targetView.parent?.requestDisallowInterceptTouchEvent(true)
            detector.onTouchEvent(ev)
            if (ev.actionMasked == MotionEvent.ACTION_UP || ev.actionMasked == MotionEvent.ACTION_CANCEL) {
                stateMachine.onScaleEnd()
                targetView.parent?.requestDisallowInterceptTouchEvent(false)
            }
            return stateMachine.isPinching || ev.pointerCount >= 2
        }
        return false
    }

    fun onTouchEvent(ev: MotionEvent): Boolean {
        if (!enabledProvider()) return false
        if (ev.pointerCount >= 2 || stateMachine.isPinching) {
            targetView.parent?.requestDisallowInterceptTouchEvent(true)
            detector.onTouchEvent(ev)
            if (ev.actionMasked == MotionEvent.ACTION_UP || ev.actionMasked == MotionEvent.ACTION_CANCEL) {
                stateMachine.onScaleEnd()
                targetView.parent?.requestDisallowInterceptTouchEvent(false)
            }
            return true
        }
        return false
    }

    fun isPinching(): Boolean = stateMachine.isPinching

    companion object {
        const val AUTO_COLUMNS = -1

        const val MIN_STICKERS_COLS = 1
        const val MAX_STICKERS_COLS_FULL = 9

        const val MIN_EMOJI_COLS = 3
        const val MAX_EMOJI_COLS = 10

        const val MIN_GIFS_COLS = 2
        const val MAX_GIFS_COLS_FULL = 7

        const val SPREAD_STEP_FACTOR = 1.18f
        const val PINCH_STEP_FACTOR = 0.84f

        @JvmStatic
        @JvmOverloads
        fun maxColumns(
            kind: GridKind,
            capabilities: BalgramCapabilities = BalgramCapabilitiesProvider.get()
        ): Int = when (kind) {
            GridKind.STICKERS -> capabilities.maxStickerGifColumns.coerceAtLeast(MIN_STICKERS_COLS)
            GridKind.EMOJI -> MAX_EMOJI_COLS
            GridKind.GIFS -> min(MAX_GIFS_COLS_FULL, capabilities.maxStickerGifColumns).coerceAtLeast(MIN_GIFS_COLS)
        }

        @JvmStatic
        @JvmOverloads
        fun clampColumns(
            kind: GridKind,
            cols: Int,
            capabilities: BalgramCapabilities = BalgramCapabilitiesProvider.get()
        ): Int = cols.coerceIn(kind.minCols, maxColumns(kind, capabilities))

        @JvmStatic
        @JvmOverloads
        fun clampSavedOrAuto(
            kind: GridKind,
            cols: Int,
            capabilities: BalgramCapabilities = BalgramCapabilitiesProvider.get()
        ): Int = if (cols <= 0) AUTO_COLUMNS else clampColumns(kind, cols, capabilities)

        @JvmStatic
        @JvmOverloads
        fun resolveSpanCount(
            kind: GridKind,
            savedCols: Int,
            autoSpanCount: Int,
            capabilities: BalgramCapabilities = BalgramCapabilitiesProvider.get()
        ): Int {
            val base = if (savedCols > 0) savedCols else autoSpanCount.coerceAtLeast(1)
            return clampColumns(kind, base, capabilities)
        }

        @JvmStatic
        fun createForEmoji(view: View, currentCols: IntProvider, onChanged: IntConsumer): EmojiPanelPinchZoomHelper =
            EmojiPanelPinchZoomHelper(view.context, view, GridKind.EMOJI, { currentCols.get() }, { onChanged.accept(it) })

        @JvmStatic
        fun createForStickers(view: View, currentCols: IntProvider, onChanged: IntConsumer): EmojiPanelPinchZoomHelper =
            EmojiPanelPinchZoomHelper(view.context, view, GridKind.STICKERS, { currentCols.get() }, { onChanged.accept(it) })

        @JvmStatic
        fun createForGifs(view: View, currentCols: IntProvider, onChanged: IntConsumer): EmojiPanelPinchZoomHelper =
            EmojiPanelPinchZoomHelper(view.context, view, GridKind.GIFS, { currentCols.get() }, { onChanged.accept(it) })

        @JvmStatic
        fun resolveEmojiSpanCount(fallbackSpanCount: Int): Int =
            resolveSpanCount(GridKind.EMOJI, BalgramConfig.getEmojiGridColumns(), fallbackSpanCount)

        @JvmStatic
        fun resolveStickersSpanCount(fallbackSpanCount: Int): Int =
            resolveSpanCount(GridKind.STICKERS, BalgramConfig.getStickersGridColumns(), fallbackSpanCount)

        @JvmStatic
        fun resolveGifPreferredRowSize(viewPortWidthPx: Float, defaultSizePx: Int): Int {
            val saved = BalgramConfig.getGifsGridColumns()
            if (saved == AUTO_COLUMNS || viewPortWidthPx <= 0f) {
                return defaultSizePx
            }
            val clamped = clampColumns(GridKind.GIFS, saved)
            val targetWidth = viewPortWidthPx / clamped.toFloat()
            val minPx = (viewPortWidthPx / maxColumns(GridKind.GIFS).toFloat() / 1.4f).toInt().coerceAtLeast(1)
            return (targetWidth / 1.25f).toInt().coerceAtLeast(minPx)
        }

        @JvmStatic
        fun shouldDelegateTouch(ev: MotionEvent?): Boolean =
            ev != null && BalgramConfig.isEmojiPanelPinchZoomEnabled() && ev.pointerCount >= 2
    }
}
