package com.balgram.pure.chats

/**
 * Pure JVM range math backing [MarkdownBypassHelper].
 *
 * Kept free of `android.*` and `org.telegram.*` imports so it can be thoroughly unit-tested on JVM.
 */
object MarkdownBypassRanges {

    data class BypassRange(val start: Int, val end: Int)

    @JvmStatic
    fun normalizeSelection(selectionStart: Int, selectionEnd: Int, textLength: Int): BypassRange? {
        if (textLength <= 0) return null
        val rawStart = minOf(selectionStart, selectionEnd)
        val rawEnd = maxOf(selectionStart, selectionEnd)
        val start = rawStart.coerceIn(0, textLength)
        val end = rawEnd.coerceIn(0, textLength)
        return if (start < end) BypassRange(start, end) else null
    }

    @JvmStatic
    fun rangesIntersect(aStart: Int, aEnd: Int, bStart: Int, bEnd: Int): Boolean {
        if (aStart >= aEnd || bStart >= bEnd) return false
        return aStart < bEnd && bStart < aEnd
    }

    @JvmStatic
    fun isRangeBypassed(start: Int, end: Int, bypassedRanges: List<BypassRange>): Boolean {
        if (start >= end || bypassedRanges.isEmpty()) return false
        return bypassedRanges.any { rangesIntersect(start, end, it.start, it.end) }
    }

    @JvmStatic
    fun mergeRanges(ranges: List<BypassRange>): List<BypassRange> {
        val valid = ranges.filter { it.start < it.end }.sortedWith(compareBy({ it.start }, { it.end }))
        if (valid.isEmpty()) return emptyList()
        val merged = ArrayList<BypassRange>(valid.size)
        var current = valid[0]
        for (i in 1 until valid.size) {
            val next = valid[i]
            if (next.start <= current.end) {
                current = BypassRange(current.start, maxOf(current.end, next.end))
            } else {
                merged.add(current)
                current = next
            }
        }
        merged.add(current)
        return merged
    }

    /**
     * Toggles bypass coverage for [selection] against [existing]:
     * - If [selection] is already completely covered by an existing merged range, removes that sub-range.
     * - Otherwise adds [selection] and merges overlapping/adjacent ranges.
     */
    @JvmStatic
    fun toggleRange(selection: BypassRange, existing: List<BypassRange>): List<BypassRange> {
        if (selection.start >= selection.end) return mergeRanges(existing)
        val merged = mergeRanges(existing)
        val fullyCovered = merged.any { it.start <= selection.start && it.end >= selection.end }
        if (!fullyCovered) {
            return mergeRanges(merged + selection)
        }
        val out = ArrayList<BypassRange>(merged.size + 1)
        for (r in merged) {
            if (!rangesIntersect(r.start, r.end, selection.start, selection.end)) {
                out.add(r)
            } else {
                if (r.start < selection.start) {
                    out.add(BypassRange(r.start, selection.start))
                }
                if (r.end > selection.end) {
                    out.add(BypassRange(selection.end, r.end))
                }
            }
        }
        return out
    }
}
