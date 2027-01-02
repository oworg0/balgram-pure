package com.balgram.pure.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM unit tests for [GifScrubbingHelper] math and debouncing helpers.
 */
class GifScrubbingHelperTest {

    @Test
    fun shouldEnableScrubbingChecksFlagAndMinDuration() {
        assertFalse(GifScrubbingHelper.shouldEnableScrubbing(999L, isEnabled = true))
        assertTrue(GifScrubbingHelper.shouldEnableScrubbing(1000L, isEnabled = true))
        assertTrue(GifScrubbingHelper.shouldEnableScrubbing(5000L, isEnabled = true))
        assertFalse(GifScrubbingHelper.shouldEnableScrubbing(5000L, isEnabled = false))
        assertFalse(GifScrubbingHelper.shouldEnableScrubbing(0L, isEnabled = true))
        assertFalse(GifScrubbingHelper.shouldEnableScrubbing(-50L, isEnabled = true))
    }

    @Test
    fun progressAndTimeConversionsClampProperly() {
        assertEquals(0f, GifScrubbingHelper.clampProgress(Float.NaN), 0.0001f)
        assertEquals(0f, GifScrubbingHelper.clampProgress(-0.5f), 0.0001f)
        assertEquals(1f, GifScrubbingHelper.clampProgress(2.5f), 0.0001f)
        assertEquals(0.42f, GifScrubbingHelper.clampProgress(0.42f), 0.0001f)

        assertEquals(0L, GifScrubbingHelper.progressToMs(0.5f, 0L))
        assertEquals(0L, GifScrubbingHelper.progressToMs(-0.2f, 4000L))
        assertEquals(2000L, GifScrubbingHelper.progressToMs(0.5f, 4000L))
        assertEquals(4000L, GifScrubbingHelper.progressToMs(1.8f, 4000L))

        assertEquals(0f, GifScrubbingHelper.msToProgress(500L, 0L), 0.0001f)
        assertEquals(0f, GifScrubbingHelper.msToProgress(-100L, 4000L), 0.0001f)
        assertEquals(0.25f, GifScrubbingHelper.msToProgress(1000L, 4000L), 0.0001f)
        assertEquals(1f, GifScrubbingHelper.msToProgress(9000L, 4000L), 0.0001f)
    }

    @Test
    fun debouncerSuppressesFloodAndFlushesFinalSeek() {
        val debouncer = GifScrubbingHelper.SeekDebouncer(debounceMs = 32L, minDeltaMs = 50L)

        // First event always dispatches
        val first = debouncer.evaluate(progress = 0.25f, durationMs = 4000L, nowMs = 100L)
        assertTrue(first.shouldSeek)
        assertEquals(1000L, first.targetMs)

        // Within debounce window -> suppressed
        val tooSoon = debouncer.evaluate(progress = 0.50f, durationMs = 4000L, nowMs = 120L)
        assertFalse(tooSoon.shouldSeek)

        // After debounce window, delta too small -> suppressed
        val tinyDelta = debouncer.evaluate(progress = 0.255f, durationMs = 4000L, nowMs = 200L)
        assertFalse(tinyDelta.shouldSeek)

        // After debounce window, meaningful delta -> dispatched
        val valid = debouncer.evaluate(progress = 0.50f, durationMs = 4000L, nowMs = 200L)
        assertTrue(valid.shouldSeek)
        assertEquals(2000L, valid.targetMs)

        // Final event bypasses debounce window and delta threshold
        val finalSeek = debouncer.evaluate(
            progress = 0.505f,
            durationMs = 4000L,
            nowMs = 205L,
            isFinalScrubEvent = true
        )
        assertTrue(finalSeek.shouldSeek)
        assertEquals(2020L, finalSeek.targetMs)

        // Same target as last final seek -> suppressed
        val duplicateFinal = debouncer.evaluate(
            progress = 0.505f,
            durationMs = 4000L,
            nowMs = 210L,
            isFinalScrubEvent = true
        )
        assertFalse(duplicateFinal.shouldSeek)

        // Reset allows immediate dispatch again
        debouncer.reset()
        val afterReset = debouncer.evaluate(progress = 0.505f, durationMs = 4000L, nowMs = 211L)
        assertTrue(afterReset.shouldSeek)
    }
}
