package com.balgram.pure.ui

import com.balgram.pure.tier.BalgramCapabilitiesProvider
import com.balgram.pure.tier.FullBalgramCapabilities
import com.balgram.pure.tier.LiteBalgramCapabilities
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM unit tests for [EmojiPanelPinchZoomHelper] hysteresis state machine
 * and Full vs Lite capability clamping.
 */
class EmojiPanelPinchZoomHelperTest {

    @After
    fun tearDown() {
        BalgramCapabilitiesProvider.resetToDefault()
    }

    @Test
    fun columnBoundsRespectFullVsLiteCapabilities() {
        assertEquals(9, EmojiPanelPinchZoomHelper.maxColumns(EmojiPanelPinchZoomHelper.GridKind.STICKERS, FullBalgramCapabilities))
        assertEquals(5, EmojiPanelPinchZoomHelper.maxColumns(EmojiPanelPinchZoomHelper.GridKind.STICKERS, LiteBalgramCapabilities))

        assertEquals(10, EmojiPanelPinchZoomHelper.maxColumns(EmojiPanelPinchZoomHelper.GridKind.EMOJI, FullBalgramCapabilities))
        assertEquals(10, EmojiPanelPinchZoomHelper.maxColumns(EmojiPanelPinchZoomHelper.GridKind.EMOJI, LiteBalgramCapabilities))

        assertEquals(7, EmojiPanelPinchZoomHelper.maxColumns(EmojiPanelPinchZoomHelper.GridKind.GIFS, FullBalgramCapabilities))
        assertEquals(5, EmojiPanelPinchZoomHelper.maxColumns(EmojiPanelPinchZoomHelper.GridKind.GIFS, LiteBalgramCapabilities))

        assertEquals(1, EmojiPanelPinchZoomHelper.clampColumns(EmojiPanelPinchZoomHelper.GridKind.STICKERS, 0, LiteBalgramCapabilities))
        assertEquals(5, EmojiPanelPinchZoomHelper.clampColumns(EmojiPanelPinchZoomHelper.GridKind.STICKERS, 8, LiteBalgramCapabilities))
        assertEquals(8, EmojiPanelPinchZoomHelper.clampColumns(EmojiPanelPinchZoomHelper.GridKind.STICKERS, 8, FullBalgramCapabilities))
        assertEquals(2, EmojiPanelPinchZoomHelper.clampColumns(EmojiPanelPinchZoomHelper.GridKind.GIFS, 1, LiteBalgramCapabilities))
        assertEquals(5, EmojiPanelPinchZoomHelper.clampColumns(EmojiPanelPinchZoomHelper.GridKind.GIFS, 7, LiteBalgramCapabilities))
        assertEquals(3, EmojiPanelPinchZoomHelper.clampColumns(EmojiPanelPinchZoomHelper.GridKind.EMOJI, 1, FullBalgramCapabilities))
        assertEquals(10, EmojiPanelPinchZoomHelper.clampColumns(EmojiPanelPinchZoomHelper.GridKind.EMOJI, 15, FullBalgramCapabilities))
    }

    @Test
    fun resolveSpanCountFallsBackToAutoAndClamps() {
        assertEquals(
            5,
            EmojiPanelPinchZoomHelper.resolveSpanCount(
                kind = EmojiPanelPinchZoomHelper.GridKind.STICKERS,
                savedCols = EmojiPanelPinchZoomHelper.AUTO_COLUMNS,
                autoSpanCount = 8,
                capabilities = LiteBalgramCapabilities
            )
        )
        assertEquals(
            8,
            EmojiPanelPinchZoomHelper.resolveSpanCount(
                kind = EmojiPanelPinchZoomHelper.GridKind.STICKERS,
                savedCols = EmojiPanelPinchZoomHelper.AUTO_COLUMNS,
                autoSpanCount = 8,
                capabilities = FullBalgramCapabilities
            )
        )
        assertEquals(
            4,
            EmojiPanelPinchZoomHelper.resolveSpanCount(
                kind = EmojiPanelPinchZoomHelper.GridKind.GIFS,
                savedCols = 4,
                autoSpanCount = 2,
                capabilities = LiteBalgramCapabilities
            )
        )
    }

    @Test
    fun stateMachineEnforcesHysteresisAndLiteCap() {
        val smFull = EmojiPanelPinchZoomHelper.PinchZoomStateMachine(
            kind = EmojiPanelPinchZoomHelper.GridKind.STICKERS,
            capabilitiesProvider = { FullBalgramCapabilities }
        )
        smFull.onScaleBegin()
        assertTrue(smFull.isPinching)

        // Small jitter stays inside hysteresis dead-zone
        assertNull(smFull.onScale(1.05f, currentCols = 5))
        assertNull(smFull.onScale(0.98f, currentCols = 5))
        assertNull(smFull.onScale(Float.NaN, currentCols = 5))

        // Spreading past threshold decreases columns (larger items)
        assertEquals(4, smFull.onScale(1.20f, currentCols = 5))

        // Pinching in past threshold increases columns (smaller items)
        assertEquals(6, smFull.onScale(0.80f, currentCols = 5))
        assertEquals(9, smFull.onScale(0.80f, currentCols = 8))
        assertNull(smFull.onScale(0.80f, currentCols = 9))
        smFull.onScaleEnd()

        // Same machine under Lite caps stickers at 5
        val smLite = EmojiPanelPinchZoomHelper.PinchZoomStateMachine(
            kind = EmojiPanelPinchZoomHelper.GridKind.STICKERS,
            capabilitiesProvider = { LiteBalgramCapabilities }
        )
        smLite.onScaleBegin()
        assertEquals(5, smLite.onScale(0.80f, currentCols = 4))
        assertNull(smLite.onScale(0.80f, currentCols = 5))
        assertNull(smLite.onScale(0.80f, currentCols = 9))
        smLite.onScaleEnd()
    }
}
