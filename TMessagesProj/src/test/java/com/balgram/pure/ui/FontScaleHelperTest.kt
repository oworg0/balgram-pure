package com.balgram.pure.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM unit tests for [FontScaleHelper] min chat font bounds and UI font scale clamping.
 */
class FontScaleHelperTest {

    @Test
    fun resolveMinChatFontSizeRespectsOverrideFlag() {
        assertEquals(12, FontScaleHelper.resolveMinChatFontSize(false))
        assertEquals(8, FontScaleHelper.resolveMinChatFontSize(true))
    }

    @Test
    fun clampChatFontSizeClampsStockAndOverrideRanges() {
        assertEquals(12, FontScaleHelper.clampChatFontSize(8, false))
        assertEquals(12, FontScaleHelper.clampChatFontSize(11, false))
        assertEquals(16, FontScaleHelper.clampChatFontSize(16, false))
        assertEquals(30, FontScaleHelper.clampChatFontSize(42, false))

        assertEquals(8, FontScaleHelper.clampChatFontSize(4, true))
        assertEquals(9, FontScaleHelper.clampChatFontSize(9, true))
        assertEquals(10, FontScaleHelper.clampChatFontSize(10, true))
        assertEquals(30, FontScaleHelper.clampChatFontSize(35, true))
    }

    @Test
    fun clampAppUiFontScaleClampsAndSanitizesNonFiniteValues() {
        assertEquals(0.75f, FontScaleHelper.clampAppUiFontScale(0.2f), 0.0001f)
        assertEquals(0.85f, FontScaleHelper.clampAppUiFontScale(0.85f), 0.0001f)
        assertEquals(1.0f, FontScaleHelper.clampAppUiFontScale(1.0f), 0.0001f)
        assertEquals(1.35f, FontScaleHelper.clampAppUiFontScale(2.5f), 0.0001f)
        assertEquals(1.0f, FontScaleHelper.clampAppUiFontScale(Float.NaN), 0.0001f)
        assertEquals(1.0f, FontScaleHelper.clampAppUiFontScale(Float.POSITIVE_INFINITY), 0.0001f)
        assertEquals(1.0f, FontScaleHelper.clampAppUiFontScale(Float.NEGATIVE_INFINITY), 0.0001f)
    }

    @Test
    fun shouldApplyAndResolveTargetFontScaleHandleDefaultAndOverrides() {
        assertFalse(FontScaleHelper.shouldApplyFontScaleOverride(1.0f))
        assertFalse(FontScaleHelper.shouldApplyFontScaleOverride(1.0004f))
        assertTrue(FontScaleHelper.shouldApplyFontScaleOverride(0.9f))
        assertTrue(FontScaleHelper.shouldApplyFontScaleOverride(1.25f))

        assertEquals(1.15f, FontScaleHelper.resolveTargetFontScale(1.15f, 1.0f), 0.0001f)
        assertEquals(1.0f, FontScaleHelper.resolveTargetFontScale(0f, 1.0f), 0.0001f)
        assertEquals(1.0f, FontScaleHelper.resolveTargetFontScale(Float.NaN, 1.0f), 0.0001f)
        assertEquals(0.75f, FontScaleHelper.resolveTargetFontScale(1.2f, 0.5f), 0.0001f)
        assertEquals(1.35f, FontScaleHelper.resolveTargetFontScale(0.9f, 2.0f), 0.0001f)
    }
}
