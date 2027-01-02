package com.balgram.pure.player

import com.balgram.pure.tier.FullBalgramCapabilities
import com.balgram.pure.tier.LiteBalgramCapabilities
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM unit tests for [MusicCoverResolutionResolver].
 */
class MusicCoverResolutionResolverTest {

    @Test
    fun honorsHqCoversDownsampleCapability() {
        assertFalse(MusicCoverResolutionResolver.shouldDownsample(FullBalgramCapabilities))
        assertTrue(MusicCoverResolutionResolver.isEffectiveHqEnabled(hqCoversPreference = true, capabilities = FullBalgramCapabilities))
        assertEquals(1280, MusicCoverResolutionResolver.resolveTargetSizePx(hqCoversPreference = true, capabilities = FullBalgramCapabilities))
        assertEquals(512, MusicCoverResolutionResolver.resolveTargetSizePx(hqCoversPreference = false, capabilities = FullBalgramCapabilities))

        assertTrue(MusicCoverResolutionResolver.shouldDownsample(LiteBalgramCapabilities))
        assertFalse(MusicCoverResolutionResolver.isEffectiveHqEnabled(hqCoversPreference = true, capabilities = LiteBalgramCapabilities))
        assertEquals(640, MusicCoverResolutionResolver.resolveTargetSizePx(hqCoversPreference = true, capabilities = LiteBalgramCapabilities))
        assertEquals(384, MusicCoverResolutionResolver.resolveTargetSizePx(hqCoversPreference = false, capabilities = LiteBalgramCapabilities))
    }

    @Test
    fun computesPowerOfTwoSampleSize() {
        assertEquals(1, MusicCoverResolutionResolver.calculateSampleSize(1024, 1024, hqCoversPreference = true, capabilities = FullBalgramCapabilities))
        assertEquals(2, MusicCoverResolutionResolver.calculateSampleSize(1024, 1024, hqCoversPreference = true, capabilities = LiteBalgramCapabilities))
        assertEquals(4, MusicCoverResolutionResolver.calculateSampleSize(2400, 2400, hqCoversPreference = true, capabilities = LiteBalgramCapabilities))
        assertEquals(1, MusicCoverResolutionResolver.calculateSampleSize(0, 0, hqCoversPreference = true, capabilities = LiteBalgramCapabilities))
    }
}
