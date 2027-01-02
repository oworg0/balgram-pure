package com.balgram.pure.chats

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM unit tests for [SwipeSelectionRangeState] range drag selection semantics.
 */
class SwipeSelectionControllerTest {

    @Test
    fun startAndExpandForwardSelectsContiguousRange() {
        val state = SwipeSelectionRangeState()
        val initial = state.start(anchorPosition = 5, targetSelect = true)
        assertTrue(state.isActive)
        assertEquals(listOf(5), initial.toSelect)
        assertTrue(initial.toUnselect.isEmpty())
        assertFalse(initial.limitReached)

        val expanded = state.updateTo(8)
        assertEquals(listOf(6, 7, 8), expanded.toSelect)
        assertTrue(expanded.toUnselect.isEmpty())
        assertEquals(8, state.lastPosition)
    }

    @Test
    fun shrinkAndReverseRestoresItemsToBaselineWithoutTouchingPreSelected() {
        val state = SwipeSelectionRangeState()
        val baseline = setOf(2, 6)
        val start = state.start(anchorPosition = 5, targetSelect = true, initiallySelected = baseline)
        assertEquals(listOf(5), start.toSelect)

        val expanded = state.updateTo(8)
        // 6 was already in baseline so only 7 and 8 should be newly selected
        assertEquals(listOf(7, 8), expanded.toSelect)

        // Shrink back to 5: 7 and 8 should revert (unselect), 6 stays selected from baseline
        val shrunk = state.updateTo(5)
        assertTrue(shrunk.toSelect.isEmpty())
        assertEquals(listOf(7, 8), shrunk.toUnselect)

        // Drag backward to 3: 4 and 3 selected in drag direction; 2 stays untouched
        val reversed = state.updateTo(3)
        assertEquals(listOf(4, 3), reversed.toSelect)
        assertTrue(reversed.toUnselect.isEmpty())
    }

    @Test
    fun unselectModeUnselectsAndRevertsWhenShrunk() {
        val state = SwipeSelectionRangeState()
        val baseline = setOf(1, 2, 3, 4)
        val start = state.start(anchorPosition = 3, targetSelect = false, initiallySelected = baseline)
        assertTrue(start.toSelect.isEmpty())
        assertEquals(listOf(3), start.toUnselect)

        val expanded = state.updateTo(1)
        assertEquals(listOf(2, 1), expanded.toUnselect)

        val shrunk = state.updateTo(2)
        assertEquals(listOf(1), shrunk.toSelect)
        assertTrue(shrunk.toUnselect.isEmpty())
    }

    @Test
    fun respectsMaxSelectionLimitAndSkipsNonSelectableItems() {
        val state = SwipeSelectionRangeState()
        val start = state.start(anchorPosition = 10, targetSelect = true, initiallySelected = setOf(1, 2), maxSelection = 4)
        assertEquals(listOf(10), start.toSelect)
        assertFalse(start.limitReached)

        // Position 11 is non-selectable, 12 fills slot 4/4, 13 hits limit
        val update = state.updateTo(13) { pos -> pos != 11 }
        assertEquals(listOf(12), update.toSelect)
        assertTrue(update.limitReached)
    }

    @Test
    fun resetClearsActiveState() {
        val state = SwipeSelectionRangeState()
        state.start(anchorPosition = 4, targetSelect = true)
        assertTrue(state.isActive)
        state.reset()
        assertFalse(state.isActive)
        assertEquals(SwipeSelectionRangeState.NO_POSITION, state.anchorPosition)
        val ignored = state.updateTo(6)
        assertTrue(ignored.toSelect.isEmpty())
        assertTrue(ignored.toUnselect.isEmpty())
    }
}
