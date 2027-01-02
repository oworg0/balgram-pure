package com.balgram.pure.player

import com.balgram.pure.config.BalgramConfig
import java.util.regex.Pattern

/**
 * Pure JVM Enhanced LRC parser supporting word-level `<mm:ss.xx>` timestamps with clean
 * fallback to standard line-level `[mm:ss.xx]` LRC and active-word position lookup.
 *
 * No Android imports so parsing and lookup logic are directly unit-testable on the JVM.
 *
 * TODO(13.5.0, needs-device-verify): Bind [EnhancedLrcParser] to `AudioPlayerAlert`
 * karaoke/lyrics view on PC during device verification.
 */
object EnhancedLrcParser {

    data class LrcWord(
        val timeMs: Long,
        val endTimeMs: Long,
        val text: String
    )

    data class EnhancedLrcLine(
        val timeMs: Long,
        val text: String,
        val words: List<LrcWord> = emptyList()
    ) {
        val hasWordTimings: Boolean get() = words.isNotEmpty()
    }

    data class ActiveLyricPosition(
        val lineIndex: Int,
        val wordIndex: Int
    )

    private val LINE_TAG_PATTERN = Pattern.compile("\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?]")
    private val WORD_TAG_PATTERN = Pattern.compile("<(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?>")
    private val OFFSET_TAG_PATTERN = Pattern.compile("\\[offset:([+-]?\\d+)]", Pattern.CASE_INSENSITIVE)
    private val METADATA_TAG_PATTERN = Pattern.compile("^\\[[a-zA-Z]{1,12}:.*]$")

    @JvmStatic
    @JvmOverloads
    fun parse(
        raw: String?,
        wordByWordEnabled: Boolean = BalgramConfig.isMusicWordByWordLyrics()
    ): List<EnhancedLrcLine> {
        if (raw.isNullOrBlank()) return emptyList()
        var offsetMs = 0L
        val offMatcher = OFFSET_TAG_PATTERN.matcher(raw)
        if (offMatcher.find()) {
            offsetMs = offMatcher.group(1)?.toLongOrNull() ?: 0L
        }

        val result = ArrayList<EnhancedLrcLine>()
        for (rawLine in raw.lineSequence()) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue
            val lineMatcher = LINE_TAG_PATTERN.matcher(line)
            val lineTimestamps = ArrayList<Long>(2)
            var lastEnd = 0
            while (lineMatcher.find()) {
                val ts = parseTimestamp(
                    minStr = lineMatcher.group(1),
                    secStr = lineMatcher.group(2),
                    fracStr = lineMatcher.group(3),
                    offsetMs = offsetMs
                ) ?: continue
                lineTimestamps.add(ts)
                lastEnd = lineMatcher.end()
            }
            if (lineTimestamps.isEmpty()) {
                // Ignore metadata tags like [ar:...], [ti:...], and malformed non-timed lines
                if (METADATA_TAG_PATTERN.matcher(line).matches()) continue
                continue
            }

            val body = line.substring(lastEnd).trim()
            for (lineTs in lineTimestamps) {
                val parsedWords = if (wordByWordEnabled) parseWordTags(body, lineTs, offsetMs) else emptyList()
                val plainText = if (parsedWords.isNotEmpty()) {
                    parsedWords.joinToString(separator = " ") { it.text }.trim()
                } else {
                    stripWordTags(body)
                }
                result.add(EnhancedLrcLine(timeMs = lineTs, text = plainText, words = parsedWords))
            }
        }

        if (result.isEmpty()) return emptyList()
        result.sortBy { it.timeMs }

        // Backfill missing final word endTimeMs using next line start when available
        val finalized = ArrayList<EnhancedLrcLine>(result.size)
        for (i in result.indices) {
            val cur = result[i]
            val nextLineTs = result.getOrNull(i + 1)?.timeMs
            val updated = if (cur.words.isNotEmpty() && nextLineTs != null && nextLineTs > cur.words.last().timeMs) {
                val last = cur.words.last()
                if (last.endTimeMs <= last.timeMs) {
                    val copy = cur.words.toMutableList()
                    copy[copy.lastIndex] = last.copy(endTimeMs = nextLineTs)
                    cur.copy(words = copy)
                } else {
                    cur
                }
            } else {
                cur
            }
            if (updated.text.isEmpty() && (finalized.isEmpty() || finalized.last().text.isEmpty())) continue
            finalized.add(updated)
        }
        return finalized
    }

    /**
     * Finds the active line index for [positionMs] using binary search, or `-1` if before the first line.
     */
    @JvmStatic
    fun findActiveLineIndex(lines: List<EnhancedLrcLine>, positionMs: Long): Int {
        if (lines.isEmpty()) return -1
        val pos = positionMs.coerceAtLeast(0L)
        if (pos < lines[0].timeMs) return -1
        var low = 0
        var high = lines.lastIndex
        var answer = 0
        while (low <= high) {
            val mid = (low + high) ushr 1
            if (lines[mid].timeMs <= pos) {
                answer = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        return answer
    }

    /**
     * Finds the active word index within [line] at [positionMs], or `-1` if the line has no
     * word-level timings or [positionMs] precedes the first word.
     */
    @JvmStatic
    fun findActiveWordIndex(line: EnhancedLrcLine?, positionMs: Long): Int {
        if (line == null || line.words.isEmpty()) return -1
        val pos = positionMs.coerceAtLeast(0L)
        val words = line.words
        if (pos < words[0].timeMs) return -1
        var low = 0
        var high = words.lastIndex
        var answer = 0
        while (low <= high) {
            val mid = (low + high) ushr 1
            if (words[mid].timeMs <= pos) {
                answer = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        return answer
    }

    /**
     * Convenience lookup returning both the active line index and active word index (or `-1` if line-level).
     */
    @JvmStatic
    fun findActivePosition(lines: List<EnhancedLrcLine>, positionMs: Long): ActiveLyricPosition? {
        val lineIdx = findActiveLineIndex(lines, positionMs)
        if (lineIdx < 0) return null
        val wordIdx = findActiveWordIndex(lines[lineIdx], positionMs)
        return ActiveLyricPosition(lineIndex = lineIdx, wordIndex = wordIdx)
    }

    private fun parseWordTags(body: String, lineTimeMs: Long, offsetMs: Long): List<LrcWord> {
        val matcher = WORD_TAG_PATTERN.matcher(body)
        val tagStarts = ArrayList<Int>()
        val tagEnds = ArrayList<Int>()
        val tagTimes = ArrayList<Long>()

        while (matcher.find()) {
            val ts = parseTimestamp(
                minStr = matcher.group(1),
                secStr = matcher.group(2),
                fracStr = matcher.group(3),
                offsetMs = offsetMs
            ) ?: continue
            tagStarts.add(matcher.start())
            tagEnds.add(matcher.end())
            tagTimes.add(ts)
        }
        if (tagTimes.isEmpty()) return emptyList()

        val words = ArrayList<LrcWord>(tagTimes.size)
        // Capture any untagged leading text before the first word tag using lineTimeMs
        val leading = body.substring(0, tagStarts[0]).trim()
        if (leading.isNotEmpty()) {
            words.add(
                LrcWord(
                    timeMs = lineTimeMs,
                    endTimeMs = tagTimes[0].coerceAtLeast(lineTimeMs),
                    text = leading
                )
            )
        }
        for (i in tagTimes.indices) {
            val textStart = tagEnds[i]
            val textEnd = if (i + 1 < tagStarts.size) tagStarts[i + 1] else body.length
            val chunk = body.substring(textStart, textEnd).trim()
            if (chunk.isEmpty()) continue
            val startMs = tagTimes[i]
            val endMs = if (i + 1 < tagTimes.size) tagTimes[i + 1].coerceAtLeast(startMs) else startMs
            words.add(LrcWord(timeMs = startMs, endTimeMs = endMs, text = chunk))
        }
        return words
    }

    private fun stripWordTags(body: String): String =
        WORD_TAG_PATTERN.matcher(body).replaceAll(" ").replace(Regex("\\s+"), " ").trim()

    private fun parseTimestamp(
        minStr: String?,
        secStr: String?,
        fracStr: String?,
        offsetMs: Long
    ): Long? {
        val min = minStr?.toLongOrNull() ?: return null
        val sec = secStr?.toLongOrNull() ?: return null
        if (sec >= 60L) return null
        val fracRaw = fracStr.orEmpty()
        val msPart = when (fracRaw.length) {
            0 -> 0L
            1 -> (fracRaw.toLongOrNull() ?: return null) * 100L
            2 -> (fracRaw.toLongOrNull() ?: return null) * 10L
            else -> fracRaw.substring(0, 3).toLongOrNull() ?: return null
        }
        return (min * 60_000L + sec * 1_000L + msPart - offsetMs).coerceAtLeast(0L)
    }
}
