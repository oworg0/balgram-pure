package com.balgram.pure.player

import android.content.Context
import com.balgram.pure.i18n.BalgramLocale
import org.telegram.messenger.MessageObject

/**
 * `lite`-tier no-op stub matching the public surface of `src/full` [BalgramMusicRecapManager].
 * Preserves [formatDuration] so playlists continue displaying durations in Lite builds.
 */
object BalgramMusicRecapManager {

    enum class Period {
        WEEK, MONTH, ALL;

        fun label(): String = when (this) {
            WEEK -> BalgramLocale.tr("Неделя", "Week")
            MONTH -> BalgramLocale.tr("Месяц", "Month")
            ALL -> BalgramLocale.tr("Всё время", "All time")
        }
    }

    enum class TimeBucket(val key: String) {
        MORNING("morning"),
        DAY("day"),
        EVENING("evening"),
        NIGHT("night");

        fun label(): String = when (this) {
            MORNING -> BalgramLocale.tr("Утро", "Morning")
            DAY -> BalgramLocale.tr("День", "Day")
            EVENING -> BalgramLocale.tr("Вечер", "Evening")
            NIGHT -> BalgramLocale.tr("Ночь", "Night")
        }

        fun iconGlyph(): String = when (this) {
            MORNING -> "🌅"
            DAY -> "☀️"
            EVENING -> "🌆"
            NIGHT -> "🌙"
        }

        companion object {
            fun fromHour(hour: Int): TimeBucket = when (hour) {
                in 5..11 -> MORNING
                in 12..16 -> DAY
                in 17..21 -> EVENING
                else -> NIGHT
            }

            fun fromKey(key: String?): TimeBucket =
                values().firstOrNull { it.key == key } ?: EVENING
        }
    }

    data class ListenEntry(
        val id: String,
        val trackKey: String,
        val title: String,
        val artist: String,
        val documentId: Long,
        val durationSec: Int,
        var listenedMs: Long,
        val timestampMs: Long,
        val timeBucket: TimeBucket
    )

    data class RankedItem(
        val title: String,
        val subtitle: String,
        val playCount: Int,
        val totalListenMs: Long,
        val progress: Float
    )

    data class RecapSummary(
        val period: Period,
        val totalListenMs: Long,
        val playCount: Int,
        val uniqueTracks: Int,
        val topTracks: List<RankedItem>,
        val topArtists: List<RankedItem>,
        val favoriteBucket: TimeBucket?,
        val bucketCounts: Map<TimeBucket, Int>
    )

    @JvmStatic
    fun onTrackStarted(msg: MessageObject?) = Unit

    @JvmStatic
    fun onPlaybackProgress(msg: MessageObject?, positionMs: Long, durationMs: Long, isPlaying: Boolean) = Unit

    @JvmStatic
    fun recordTrackPlay(trackId: String, artist: String, title: String, durationMs: Long) = Unit

    @JvmStatic
    fun onTrackPausedOrStopped() = Unit

    fun computeRecap(period: Period): RecapSummary = RecapSummary(
        period = period,
        totalListenMs = 0L,
        playCount = 0,
        uniqueTracks = 0,
        topTracks = emptyList(),
        topArtists = emptyList(),
        favoriteBucket = null,
        bucketCounts = emptyMap()
    )

    fun getAllListenEntries(): List<ListenEntry> = emptyList()

    fun resetStats() = Unit

    fun formatDuration(ms: Long): String {
        val totalMinutes = (ms / 60_000L).coerceAtLeast(0L)
        val hours = totalMinutes / 60L
        val mins = totalMinutes % 60L
        return if (hours > 0) {
            BalgramLocale.trFmt("%d ч %d мин", "%dh %dm", hours, mins)
        } else if (mins > 0) {
            BalgramLocale.trFmt("%d мин", "%d min", mins)
        } else {
            BalgramLocale.trFmt("%d сек", "%ds", (ms / 1000L).coerceAtLeast(0L))
        }
    }

    fun shareRecapCard(context: Context, recap: RecapSummary) = Unit
}
