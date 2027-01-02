package com.balgram.pure.seasonal

import android.content.Context
import android.view.MotionEvent
import android.view.View

/**
 * `lite`-tier zero-overhead no-op stub matching the public surface of `src/full` [SeasonalOverlayView].
 */
class SeasonalOverlayView(context: Context) : View(context) {

    init {
        visibility = GONE
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    override fun dispatchTouchEvent(ev: MotionEvent?): Boolean = false

    override fun onTouchEvent(event: MotionEvent?): Boolean = false

    fun setTopInsetPx(insetPx: Int) = Unit

    fun refreshAppearance() = Unit

    fun onHostResume() = Unit

    fun onHostPause() = Unit

    fun destroy() = Unit
}
