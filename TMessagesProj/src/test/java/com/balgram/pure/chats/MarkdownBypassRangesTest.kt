package com.balgram.pure.chats

import com.balgram.pure.chats.MarkdownBypassRanges.BypassRange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM unit tests for [MarkdownBypassRanges] selection normalization, intersection,
 * merging, and toggle semantics.
 */
class MarkdownBypassRangesTest {

    @Test
    fun normalizeSelectionHandlesReversedBoundsAndEmptyText() {
        assertNull(MarkdownBypassRanges.normalizeSelection(0, 5, 0))
        assertNull(MarkdownBypassRanges.normalizeSelection(3, 3, 10))
        assertEquals(BypassRange(2, 7), MarkdownBypassRanges.normalizeSelection(7, 2, 10))
        assertEquals(BypassRange(0, 10), MarkdownBypassRanges.normalizeSelection(-4, 25, 10))
    }

    @Test
    fun rangesIntersectChecksHalfOpenOverlap() {
        assertFalse(MarkdownBypassRanges.rangesIntersect(0, 4, 4, 8))
        assertFalse(MarkdownBypassRanges.rangesIntersect(2, 2, 0, 5))
        assertTrue(MarkdownBypassRanges.rangesIntersect(0, 5, 4, 8))
        assertTrue(MarkdownBypassRanges.rangesIntersect(3, 6, 0, 10))
    }

    @Test
    fun isRangeBypassedMatchesAnyOverlappingRange() {
        val bypassed = listOf(BypassRange(5, 12), BypassRange(20, 28))
        assertFalse(MarkdownBypassRanges.isRangeBypassed(0, 5, bypassed))
        assertTrue(MarkdownBypassRanges.isRangeBypassed(4, 6, bypassed))
        assertTrue(MarkdownBypassRanges.isRangeBypassed(10, 15, bypassed))
        assertFalse(MarkdownBypassRanges.isRangeBypassed(12, 20, bypassed))
        assertTrue(MarkdownBypassRanges.isRangeBypassed(22, 24, bypassed))
    }

    @Test
    fun mergeRangesCombinesOverlappingAndAdjacentSpans() {
        val input = listOf(
            BypassRange(10, 15),
            BypassRange(2, 6),
            BypassRange(6, 9),
            BypassRange(12, 18),
            BypassRange(25, 25),
            BypassRange(30, 20)
        )
        assertEquals(
            listOf(BypassRange(2, 9), BypassRange(10, 18)),
            MarkdownBypassRanges.mergeRanges(input)
        )
    }

    @Test
    fun toggleRangeAddsWhenUncoveredAndSplitsWhenCovered() {
        val added = MarkdownBypassRanges.toggleRange(
            BypassRange(4, 10),
            listOf(BypassRange(0, 4))
        )
        assertEquals(listOf(BypassRange(0, 10)), added)

        val split = MarkdownBypassRanges.toggleRange(
            BypassRange(3, 6),
            listOf(BypassRange(0, 10))
        )
        assertEquals(listOf(BypassRange(0, 3), BypassRange(6, 10)), split)

        val removed = MarkdownBypassRanges.toggleRange(
            BypassRange(0, 10),
            listOf(BypassRange(0, 10))
        )
        assertTrue(removed.isEmpty())
    }
}
