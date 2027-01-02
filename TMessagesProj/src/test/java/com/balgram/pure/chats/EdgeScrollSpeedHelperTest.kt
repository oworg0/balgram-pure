package com.balgram.pure.chats

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM unit tests for [EdgeScrollSpeedHelper] encrypted-chat selection caps
 * and 1.0x..8.0x edge auto-scroll speed curve math.
 */
class EdgeScrollSpeedHelperTest {

    @Test
    fun resolveMaxSelectedMessagesCapsEncryptedChatsAt100() {
        assertEquals(100, EdgeScrollSpeedHelper.resolveMaxSelectedMessages(isEncryptedChat = true, unlimitedSelection = false))
        assertEquals(100, EdgeScrollSpeedHelper.resolveMaxSelectedMessages(isEncryptedChat = true, unlimitedSelection = true))
        assertEquals(100, EdgeScrollSpeedHelper.resolveMaxSelectedMessages(isEncryptedChat = false, unlimitedSelection = false))
        assertEquals(Int.MAX_VALUE, EdgeScrollSpeedHelper.resolveMaxSelectedMessages(isEncryptedChat = false, unlimitedSelection = true))
    }

    @Test
    fun clampMultiplierEnforcesSafeRangeAndSanitizesNonFiniteValues() {
        assertEquals(1.0f, EdgeScrollSpeedHelper.clampMultiplier(0.2f), 0.0001f)
        assertEquals(1.0f, EdgeScrollSpeedHelper.clampMultiplier(1.0f), 0.0001f)
        assertEquals(4.5f, EdgeScrollSpeedHelper.clampMultiplier(4.5f), 0.0001f)
        assertEquals(8.0f, EdgeScrollSpeedHelper.clampMultiplier(12.0f), 0.0001f)
        assertEquals(1.0f, EdgeScrollSpeedHelper.clampMultiplier(Float.NaN), 0.0001f)
        assertEquals(1.0f, EdgeScrollSpeedHelper.clampMultiplier(Float.POSITIVE_INFINITY), 0.0001f)
    }

    @Test
    fun computeEdgeDepthReturnsNormalizedTopBottomAndZeroMiddle() {
        // topPadding = 100, bottomEdge = 1100, edgeZone = 100 -> top [100..200], bottom [1000..1100]
        assertEquals(0.0f, EdgeScrollSpeedHelper.computeEdgeDepth(500f, 100f, 1100f, 100f), 0.0001f)
        assertEquals(0.0f, EdgeScrollSpeedHelper.computeEdgeDepth(200f, 100f, 1100f, 100f), 0.0001f)
        assertEquals(0.5f, EdgeScrollSpeedHelper.computeEdgeDepth(150f, 100f, 1100f, 100f), 0.0001f)
        assertEquals(1.0f, EdgeScrollSpeedHelper.computeEdgeDepth(100f, 100f, 1100f, 100f), 0.0001f)
        assertEquals(1.0f, EdgeScrollSpeedHelper.computeEdgeDepth(40f, 100f, 1100f, 100f), 0.0001f)

        assertEquals(0.0f, EdgeScrollSpeedHelper.computeEdgeDepth(1000f, 100f, 1100f, 100f), 0.0001f)
        assertEquals(0.5f, EdgeScrollSpeedHelper.computeEdgeDepth(1050f, 100f, 1100f, 100f), 0.0001f)
        assertEquals(1.0f, EdgeScrollSpeedHelper.computeEdgeDepth(1100f, 100f, 1100f, 100f), 0.0001f)
        assertEquals(1.0f, EdgeScrollSpeedHelper.computeEdgeDepth(1250f, 100f, 1100f, 100f), 0.0001f)

        // Invalid dimensions return 0
        assertEquals(0.0f, EdgeScrollSpeedHelper.computeEdgeDepth(100f, 500f, 500f, 100f), 0.0001f)
        assertEquals(0.0f, EdgeScrollSpeedHelper.computeEdgeDepth(100f, 0f, 1000f, 0f), 0.0001f)
    }

    @Test
    fun computeSpeedMultiplierFollowsMonotonicQuadraticCurveUpTo8x() {
        val outside = EdgeScrollSpeedHelper.computeSpeedMultiplier(500f, 100f, 1100f, 100f, 8.0f)
        val mid = EdgeScrollSpeedHelper.computeSpeedMultiplier(1050f, 100f, 1100f, 100f, 8.0f)
        val edge = EdgeScrollSpeedHelper.computeSpeedMultiplier(1100f, 100f, 1100f, 100f, 8.0f)
        val clampedHigh = EdgeScrollSpeedHelper.computeSpeedMultiplier(1150f, 100f, 1100f, 100f, 20.0f)

        assertEquals(1.0f, outside, 0.0001f)
        assertEquals(2.75f, mid, 0.0001f) // 1 + (8 - 1) * 0.5^2 = 2.75
        assertEquals(8.0f, edge, 0.0001f)
        assertEquals(8.0f, clampedHigh, 0.0001f)
        assertTrue(mid > outside && edge > mid)
    }

    @Test
    fun scaleScrollDeltaPreservesDirectionAndClampsMultiplier() {
        assertEquals(0, EdgeScrollSpeedHelper.scaleScrollDelta(0, 5.0f))
        assertEquals(12, EdgeScrollSpeedHelper.scaleScrollDelta(12, 1.0f))
        assertEquals(-12, EdgeScrollSpeedHelper.scaleScrollDelta(-12, 1.0f))
        assertEquals(96, EdgeScrollSpeedHelper.scaleScrollDelta(12, 8.0f))
        assertEquals(-96, EdgeScrollSpeedHelper.scaleScrollDelta(-12, 15.0f))
    }
}
