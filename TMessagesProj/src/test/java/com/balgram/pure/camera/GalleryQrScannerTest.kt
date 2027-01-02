package com.balgram.pure.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM unit tests for [GalleryQrScanner] sanitization and downsampling helpers.
 */
class GalleryQrScannerTest {

    @Test
    fun allowsOnlyLocalGalleryUriSchemes() {
        assertTrue(GalleryQrScanner.isAllowedUriScheme("content"))
        assertTrue(GalleryQrScanner.isAllowedUriScheme("FILE"))
        assertFalse(GalleryQrScanner.isAllowedUriScheme("https"))
        assertFalse(GalleryQrScanner.isAllowedUriScheme("javascript"))
        assertFalse(GalleryQrScanner.isAllowedUriScheme(null))
    }

    @Test
    fun calculatesPowerOfTwoSampleSize() {
        assertEquals(1, GalleryQrScanner.calculateInSampleSize(800, 600, maxDim = 1280))
        assertEquals(2, GalleryQrScanner.calculateInSampleSize(2560, 1440, maxDim = 1280))
        assertEquals(4, GalleryQrScanner.calculateInSampleSize(4032, 3024, maxDim = 1280))
        assertEquals(1, GalleryQrScanner.calculateInSampleSize(0, 0, maxDim = 1280))
    }

    @Test
    fun sanitizesQrPayloadAndUriLogs() {
        assertNull(GalleryQrScanner.sanitizeQrResult(null))
        assertNull(GalleryQrScanner.sanitizeQrResult(" \u0000\u0007 "))
        assertEquals("tg://login?token=abc", GalleryQrScanner.sanitizeQrResult("  tg://login?token=abc\u0000  "))
        assertEquals("abcd", GalleryQrScanner.sanitizeQrResult("abcdef", maxLength = 4))

        val sanitizedUri = GalleryQrScanner.sanitizeUriForLog("content://media/external/images/42?token=secret123")
        assertFalse(sanitizedUri.contains("secret123"))
        assertFalse(sanitizedUri.contains("external/images"))
    }
}
