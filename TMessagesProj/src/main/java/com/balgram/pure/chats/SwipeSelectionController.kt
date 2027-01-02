package com.balgram.pure.chats

import android.view.MotionEvent
import android.view.ViewConfiguration
import androidx.recyclerview.widget.RecyclerView
import com.balgram.pure.config.BalgramConfig
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Pure JVM range selection state machine for swipe message selection.
 *
 * Tracks the anchor position, drag direction, baseline selection snapshot, and
 * optional selection cap so shrinking a drag restores touched positions back
 * to their pre-drag state without altering already-selected items outside the range.
 */
class SwipeSelectionRangeState {

    data class RangeUpdate(
        val toSelect: List<Int>,
        val toUnselect: List<Int>,
        val limitReached: Boolean
    )

    var isActive: Boolean = false
        private set

    var anchorPosition: Int = NO_POSITION
        private set

    var lastPosition: Int = NO_POSITION
        private set

    var targetSelect: Boolean = true
        private set

    private var maxSelection: Int = Int.MAX_VALUE
    private val baselineSelected = HashSet<Int>()
    private val appliedRangePositions = LinkedHashSet<Int>()

    fun start(
        anchorPosition: Int,
        targetSelect: Boolean,
        initiallySelected: Set<Int> = emptySet(),
        maxSelection: Int = Int.MAX_VALUE
    ): RangeUpdate {
        reset()
        if (anchorPosition < 0) {
            return RangeUpdate(emptyList(), emptyList(), false)
        }
        this.isActive = true
        this.anchorPosition = anchorPosition
        this.lastPosition = anchorPosition
        this.targetSelect = targetSelect
        this.maxSelection = if (maxSelection < 0) 0 else maxSelection
        this.baselineSelected.addAll(initiallySelected)
        return updateTo(anchorPosition)
    }

    fun updateTo(
        currentPosition: Int,
        canSelect: (Int) -> Boolean = { true }
    ): RangeUpdate {
        if (!isActive || anchorPosition < 0 || currentPosition < 0) {
            return RangeUpdate(emptyList(), emptyList(), false)
        }
        val rangeStart = min(anchorPosition, currentPosition)
        val rangeEnd = max(anchorPosition, currentPosition)
        val desiredRange = LinkedHashSet<Int>(rangeEnd - rangeStart + 1)
        for (pos in rangeStart..rangeEnd) {
            desiredRange.add(pos)
        }

        val toSelect = ArrayList<Int>()
        val toUnselect = ArrayList<Int>()
        var limitReached = false

        // 1. Revert items that left the active drag range back to their baseline state.
        val previouslyApplied = appliedRangePositions.toList()
        for (pos in previouslyApplied) {
            if (pos !in desiredRange) {
                appliedRangePositions.remove(pos)
                if (pos in baselineSelected) {
                    if (!targetSelect) toSelect.add(pos)
                } else {
                    if (targetSelect) toUnselect.add(pos)
                }
            }
        }

        // Compute current selected count excluding items that are about to be reverted/removed.
        val effectiveSelected = HashSet<Int>(baselineSelected)
        for (pos in appliedRangePositions) {
            if (targetSelect) effectiveSelected.add(pos) else effectiveSelected.remove(pos)
        }

        // 2. Apply target state across the active range in drag direction.
        val orderedPositions = if (currentPosition >= anchorPosition) {
            rangeStart..rangeEnd
        } else {
            rangeEnd downTo rangeStart
        }

        for (pos in orderedPositions) {
            if (!canSelect(pos)) continue
            if (pos in appliedRangePositions) continue

            if (targetSelect) {
                if (pos in effectiveSelected) {
                    appliedRangePositions.add(pos)
                    continue
                }
                if (effectiveSelected.size >= maxSelection) {
                    limitReached = true
                    continue
                }
                effectiveSelected.add(pos)
                appliedRangePositions.add(pos)
                toSelect.add(pos)
            } else {
                if (pos !in effectiveSelected) {
                    appliedRangePositions.add(pos)
                    continue
                }
                effectiveSelected.remove(pos)
                appliedRangePositions.add(pos)
                toUnselect.add(pos)
            }
        }

        lastPosition = currentPosition
        return RangeUpdate(toSelect, toUnselect, limitReached)
    }

    fun finish() {
        reset()
    }

    fun reset() {
        isActive = false
        anchorPosition = NO_POSITION
        lastPosition = NO_POSITION
        targetSelect = true
        maxSelection = Int.MAX_VALUE
        baselineSelected.clear()
        appliedRangePositions.clear()
    }

    companion object {
        const val NO_POSITION = -1
    }
}

/**
 * RecyclerView touch helper coordinating swipe-based range message selection
 * and edge auto-scroll speed scaling via [EdgeScrollSpeedHelper].
 *
 * TODO(13.5.0, needs-device-verify): Wire touch delegation in ChatActivity after
 * verifying gesture conflicts with swipe-to-reply and fast scrolling on device.
 */
class SwipeSelectionController(
    private val delegate: Delegate
) : RecyclerView.SimpleOnItemTouchListener() {

    interface Delegate {
        fun canStartSwipeSelection(): Boolean
        fun isPositionSelectable(position: Int): Boolean
        fun getSelectedPositions(): Set<Int>
        fun getMaxSelectedCount(): Int
        fun onSelectionChanged(position: Int, selected: Boolean)
        fun onLimitReached()
    }

    private val rangeState = SwipeSelectionRangeState()
    private var downX = 0f
    private var downY = 0f
    private var touchSlop = -1
    private var pendingScrollDy = 0

    override fun onInterceptTouchEvent(rv: RecyclerView, ev: MotionEvent): Boolean {
        if (!isEnabled() || !delegate.canStartSwipeSelection()) {
            cancel()
            return false
        }
        ensureTouchSlop(rv)

        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = ev.x
                downY = ev.y
                pendingScrollDy = 0
                return false
            }
            MotionEvent.ACTION_MOVE -> {
                if (rangeState.isActive) return true
                val dx = abs(ev.x - downX)
                val dy = abs(ev.y - downY)
                if (dy > touchSlop && dy > dx) {
                    val child = rv.findChildViewUnder(ev.x, ev.y) ?: return false
                    val pos = rv.getChildAdapterPosition(child)
                    if (pos == RecyclerView.NO_POSITION || !delegate.isPositionSelectable(pos)) {
                        return false
                    }
                    val selectedNow = delegate.getSelectedPositions()
                    val targetSelect = pos !in selectedNow
                    val update = rangeState.start(
                        anchorPosition = pos,
                        targetSelect = targetSelect,
                        initiallySelected = selectedNow,
                        maxSelection = delegate.getMaxSelectedCount()
                    )
                    applyUpdate(update)
                    return true
                }
                return false
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                cancel()
                return false
            }
        }
        return false
    }

    override fun onTouchEvent(rv: RecyclerView, ev: MotionEvent) {
        if (!rangeState.isActive) return
        when (ev.actionMasked) {
            MotionEvent.ACTION_MOVE -> {
                val child = rv.findChildViewUnder(ev.x, ev.y)
                if (child != null) {
                    val pos = rv.getChildAdapterPosition(child)
                    if (pos != RecyclerView.NO_POSITION) {
                        val update = rangeState.updateTo(pos) { delegate.isPositionSelectable(it) }
                        applyUpdate(update)
                    }
                }
                maybeEdgeScroll(rv, ev.y)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> cancel()
        }
    }

    fun cancel() {
        pendingScrollDy = 0
        rangeState.finish()
    }

    private fun applyUpdate(update: SwipeSelectionRangeState.RangeUpdate) {
        for (pos in update.toUnselect) {
            delegate.onSelectionChanged(pos, false)
        }
        for (pos in update.toSelect) {
            delegate.onSelectionChanged(pos, true)
        }
        if (update.limitReached) {
            delegate.onLimitReached()
        }
    }

    private fun maybeEdgeScroll(rv: RecyclerView, pointerY: Float) {
        val height = rv.height.toFloat()
        if (height <= 0f) return
        val edgeZonePx = (rv.resources.displayMetrics.density * EDGE_ZONE_DP).coerceAtLeast(1f)
        val topPad = rv.paddingTop.toFloat()
        val bottomEdge = height - rv.paddingBottom.toFloat()
        val depth = EdgeScrollSpeedHelper.computeEdgeDepth(pointerY, topPad, bottomEdge, edgeZonePx)
        if (depth <= 0f) {
            pendingScrollDy = 0
            return
        }
        val baseStepPx = (rv.resources.displayMetrics.density * BASE_SCROLL_DP).toInt().coerceAtLeast(1)
        val dir = if (pointerY < topPad + edgeZonePx) -1 else 1
        val multiplier = EdgeScrollSpeedHelper.computeSpeedMultiplierForDepth(
            depth = depth,
            maxMultiplier = BalgramConfig.getEdgeScrollMaxMultiplier()
        )
        pendingScrollDy = EdgeScrollSpeedHelper.scaleScrollDelta(dir * baseStepPx, multiplier)
        if (pendingScrollDy != 0) {
            rv.scrollBy(0, pendingScrollDy)
        }
    }

    private fun ensureTouchSlop(rv: RecyclerView) {
        if (touchSlop < 0) {
            touchSlop = ViewConfiguration.get(rv.context).scaledTouchSlop
        }
    }

    companion object {
        private const val EDGE_ZONE_DP = 56f
        private const val BASE_SCROLL_DP = 10f

        @JvmStatic
        fun isEnabled(): Boolean = BalgramConfig.isSwipeMessageSelectionEnabled()
    }
}
