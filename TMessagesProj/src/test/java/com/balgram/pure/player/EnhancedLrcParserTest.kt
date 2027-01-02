package com.balgram.pure.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM unit tests for [EnhancedLrcParser].
 */
class EnhancedLrcParserTest {

    @Test
    fun parsesWordByWordEnhancedLrcAndFindsActiveWord() {
        val raw = """
            [ar:Test Artist]
            [ti:Test Track]
            [00:10.00]<00:10.00>Hello <00:10.50>world <00:11.20>again
            [00:13.00]<00:13.00>Second <00:13.40>line
        """.trimIndent()

        val lines = EnhancedLrcParser.parse(raw, wordByWordEnabled = true)
        assertEquals(2, lines.size)
        assertTrue(lines[0].hasWordTimings)
        assertEquals("Hello world again", lines[0].text)
        assertEquals(3, lines[0].words.size)
        assertEquals(10_000L, lines[0].words[0].timeMs)
        assertEquals(10_500L, lines[0].words[0].endTimeMs)
        assertEquals("again", lines[0].words[2].text)
        assertEquals(13_000L, lines[0].words[2].endTimeMs)

        assertNull(EnhancedLrcParser.findActivePosition(lines, 9_500L))
        assertEquals(EnhancedLrcParser.ActiveLyricPosition(0, 0), EnhancedLrcParser.findActivePosition(lines, 10_100L))
        assertEquals(EnhancedLrcParser.ActiveLyricPosition(0, 1), EnhancedLrcParser.findActivePosition(lines, 10_800L))
        assertEquals(EnhancedLrcParser.ActiveLyricPosition(0, 2), EnhancedLrcParser.findActivePosition(lines, 11_500L))
        assertEquals(EnhancedLrcParser.ActiveLyricPosition(1, 0), EnhancedLrcParser.findActivePosition(lines, 13_050L))
        assertEquals(EnhancedLrcParser.ActiveLyricPosition(1, 1), EnhancedLrcParser.findActivePosition(lines, 15_000L))
    }

    @Test
    fun fallsBackToLineLevelWhenDisabledOrNoWordTags() {
        val enhanced = "[00:05.00]<00:05.00>One <00:05.50>two"
        val lineMode = EnhancedLrcParser.parse(enhanced, wordByWordEnabled = false)
        assertEquals(1, lineMode.size)
        assertFalse(lineMode[0].hasWordTimings)
        assertEquals("One two", lineMode[0].text)
        val pos = EnhancedLrcParser.findActivePosition(lineMode, 5_600L)
        assertNotNull(pos)
        assertEquals(0, pos?.lineIndex)
        assertEquals(-1, pos?.wordIndex)

        val standard = "[00:02.00]Standard line\n[00:04.50]Next line"
        val stdLines = EnhancedLrcParser.parse(standard, wordByWordEnabled = true)
        assertEquals(2, stdLines.size)
        assertFalse(stdLines[0].hasWordTimings)
        assertEquals(1, EnhancedLrcParser.findActiveLineIndex(stdLines, 4_500L))
        assertEquals(-1, EnhancedLrcParser.findActiveWordIndex(stdLines[1], 4_500L))
    }

    @Test
    fun handlesOffsetAndMalformedTagsGracefully() {
        val raw = """
            [offset:500]
            [99:99.00]invalid seconds skipped
            [not-a-tag]ignored line
            [00:02.00]Valid <bad>word <00:02.50>here
            [00:06.00][00:01.00]Chorus
        """.trimIndent()

        val lines = EnhancedLrcParser.parse(raw, wordByWordEnabled = true)
        assertEquals(3, lines.size)
        // [00:01.00] - 500ms = 500ms
        assertEquals(500L, lines[0].timeMs)
        assertEquals("Chorus", lines[0].text)
        // [00:02.00] - 500ms = 1500ms
        assertEquals(1_500L, lines[1].timeMs)
        assertTrue(lines[1].hasWordTimings)
        assertEquals("Valid <bad>word", lines[1].words[0].text)
        assertEquals("here", lines[1].words[1].text)
        // [00:06.00] - 500ms = 5500ms
        assertEquals(5_500L, lines[2].timeMs)
    }

    @Test
    fun returnsEmptyListForNullOrBlankInput() {
        assertTrue(EnhancedLrcParser.parse(null).isEmpty())
        assertTrue(EnhancedLrcParser.parse("   \n\t  ").isEmpty())
    }
}
