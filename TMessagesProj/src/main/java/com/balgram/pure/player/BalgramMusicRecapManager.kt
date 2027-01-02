package com.balgram.pure.player

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.text.TextPaint
import android.text.TextUtils
import android.widget.Toast
import androidx.core.content.FileProvider
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.ui.theme.PureThemeManager
import com.balgram.pure.ui.theme.PureThemePalette
import org.json.JSONArray
import org.json.JSONObject
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.MessageObject
import org.telegram.messenger.Utilities
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar
import java.util.Locale
import java.util.UUID

/**
 * Silent local listening history & Music Recap analytics manager.
 * Stores entries exclusively in filesDir/balgram_music_recap.json.
 * A play counts once listened >= 30 seconds or >= 50% of the track duration.
 */
object BalgramMusicRecapManager {

    private const val FILE_NAME = "balgram_music_recap.json"
    private const val MAX_ENTRIES = 5_000
    private const val MIN_QUALIFY_MS = 30_000L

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

    private data class ActiveSession(
        val id: String,
        val trackKey: String,
        val title: String,
        val artist: String,
        val documentId: Long,
        var durationSec: Int,
        var accumulatedMs: Long,
        var lastTickWallMs: Long,
        var lastPosMs: Long,
        val startedAtMs: Long,
        val timeBucket: TimeBucket,
        var qualified: Boolean,
        var entryRef: ListenEntry?
    )

    private val lock = Any()
    private val entries = ArrayList<ListenEntry>()

    @Volatile
    private var loaded = false

    private var activeSession: ActiveSession? = null

    private fun recapFile(): File = File(ApplicationLoader.applicationContext.filesDir, FILE_NAME)

    private fun ensureLoadedLocked() {
        if (loaded) return
        loaded = true
        try {
            val file = recapFile()
            if (!file.exists()) return
            val text = file.readText(Charsets.UTF_8)
            if (text.isBlank()) return
            val arr = JSONArray(text)
            entries.clear()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                entries.add(
                    ListenEntry(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        trackKey = obj.optString("trackKey", ""),
                        title = obj.optString("title", "Unknown"),
                        artist = obj.optString("artist", "Unknown Artist"),
                        documentId = obj.optLong("docId", 0L),
                        durationSec = obj.optInt("durationSec", 0),
                        listenedMs = obj.optLong("listenedMs", 0L),
                        timestampMs = obj.optLong("ts", 0L),
                        timeBucket = TimeBucket.fromKey(obj.optString("bucket"))
                    )
                )
            }
        } catch (_: Throwable) {
        }
    }

    private fun saveAsync() {
        val snapshotJson: String
        synchronized(lock) {
            val arr = JSONArray()
            val start = (entries.size - MAX_ENTRIES).coerceAtLeast(0)
            for (i in start until entries.size) {
                val e = entries[i]
                arr.put(JSONObject().apply {
                    put("id", e.id)
                    put("trackKey", e.trackKey)
                    put("title", e.title)
                    put("artist", e.artist)
                    put("docId", e.documentId)
                    put("durationSec", e.durationSec)
                    put("listenedMs", e.listenedMs)
                    put("ts", e.timestampMs)
                    put("bucket", e.timeBucket.key)
                })
            }
            snapshotJson = arr.toString()
        }
        Utilities.globalQueue.postRunnable {
            try {
                val file = recapFile()
                val tmp = File(file.parentFile, "$FILE_NAME.tmp")
                tmp.writeText(snapshotJson, Charsets.UTF_8)
                if (!tmp.renameTo(file)) {
                    file.writeText(snapshotJson, Charsets.UTF_8)
                    tmp.delete()
                }
            } catch (_: Throwable) {
            }
        }
    }

    @JvmStatic
    fun onTrackStarted(msg: MessageObject?) {
        if (!BalgramConfig.isInitialized() || !BalgramConfig.isPlayerRecapTracking()) return
        if (msg == null || !msg.isMusic) return
        val key = buildTrackKey(msg)
        val now = System.currentTimeMillis()
        var shouldSave = false
        synchronized(lock) {
            ensureLoadedLocked()
            val prev = activeSession
            if (prev != null && prev.trackKey == key && (now - prev.lastTickWallMs) < 10_000L) {
                prev.lastTickWallMs = now
                return
            }
            if (prev != null) {
                shouldSave = finalizeSessionLocked(prev)
            }
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            val title = msg.musicTitle?.trim().takeUnless { it.isNullOrEmpty() }
                ?: BalgramLocale.tr("Без названия", "Untitled")
            val artist = msg.musicAuthor?.trim().takeUnless { it.isNullOrEmpty() }
                ?: BalgramLocale.tr("Неизвестный исполнитель", "Unknown Artist")
            activeSession = ActiveSession(
                id = UUID.randomUUID().toString(),
                trackKey = key,
                title = title,
                artist = artist,
                documentId = msg.document?.id ?: 0L,
                durationSec = msg.duration.toInt().coerceAtLeast(0),
                accumulatedMs = 0L,
                lastTickWallMs = now,
                lastPosMs = msg.audioPositionMs.coerceAtLeast(0L),
                startedAtMs = now,
                timeBucket = TimeBucket.fromHour(hour),
                qualified = false,
                entryRef = null
            )
        }
        if (shouldSave) saveAsync()
    }

    @JvmStatic
    fun onPlaybackProgress(msg: MessageObject?, positionMs: Long, durationMs: Long, isPlaying: Boolean) {
        if (!BalgramConfig.isInitialized() || !BalgramConfig.isPlayerRecapTracking()) return
        if (!isPlaying || msg == null || !msg.isMusic) return
        val key = buildTrackKey(msg)
        val now = System.currentTimeMillis()
        var shouldSave = false
        synchronized(lock) {
            ensureLoadedLocked()
            var session = activeSession
            if (session == null || session.trackKey != key) {
                if (session != null) {
                    shouldSave = finalizeSessionLocked(session)
                }
                val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                val title = msg.musicTitle?.trim().takeUnless { it.isNullOrEmpty() }
                    ?: BalgramLocale.tr("Без названия", "Untitled")
                val artist = msg.musicAuthor?.trim().takeUnless { it.isNullOrEmpty() }
                    ?: BalgramLocale.tr("Неизвестный исполнитель", "Unknown Artist")
                session = ActiveSession(
                    id = UUID.randomUUID().toString(),
                    trackKey = key,
                    title = title,
                    artist = artist,
                    documentId = msg.document?.id ?: 0L,
                    durationSec = (durationMs / 1000L).toInt().coerceAtLeast(msg.duration.toInt().coerceAtLeast(0)),
                    accumulatedMs = 0L,
                    lastTickWallMs = now,
                    lastPosMs = positionMs.coerceAtLeast(0L),
                    startedAtMs = now,
                    timeBucket = TimeBucket.fromHour(hour),
                    qualified = false,
                    entryRef = null
                )
                activeSession = session
                return
            }

            if ((now - session.lastTickWallMs) < 250L) {
                return
            }

            if (durationMs > 0L) {
                session.durationSec = (durationMs / 1000L).toInt()
            }
            val wallDelta = (now - session.lastTickWallMs).coerceIn(0L, 2_500L)
            val posDelta = (positionMs - session.lastPosMs)
            // Credit realistic continuous listening time (ignores huge seek jumps).
            if (posDelta in 1..4_000L) {
                session.accumulatedMs += wallDelta.coerceAtMost(posDelta + 500L)
            } else if (wallDelta in 1..1_500L) {
                session.accumulatedMs += wallDelta
            }
            session.lastTickWallMs = now
            session.lastPosMs = positionMs.coerceAtLeast(0L)

            val durMs = if (durationMs > 0L) durationMs else session.durationSec * 1000L
            val qualifiesNow = session.accumulatedMs >= MIN_QUALIFY_MS ||
                (durMs > 0L && session.accumulatedMs >= (durMs * 0.5).toLong() && session.accumulatedMs >= 5_000L)

            if (qualifiesNow && !session.qualified) {
                session.qualified = true
                val entry = ListenEntry(
                    id = session.id,
                    trackKey = session.trackKey,
                    title = session.title,
                    artist = session.artist,
                    documentId = session.documentId,
                    durationSec = session.durationSec,
                    listenedMs = session.accumulatedMs,
                    timestampMs = session.startedAtMs,
                    timeBucket = session.timeBucket
                )
                entries.add(entry)
                if (entries.size > MAX_ENTRIES) {
                    entries.removeAt(0)
                }
                session.entryRef = entry
                shouldSave = true
            } else if (session.qualified) {
                session.entryRef?.listenedMs = session.accumulatedMs
            }
        }
        if (shouldSave) saveAsync()
    }

    @JvmStatic
    fun recordTrackPlay(trackId: String, artist: String, title: String, durationMs: Long) {
        if (!BalgramConfig.isInitialized() || !BalgramConfig.isPlayerRecapTracking()) return
        val cleanTrackId = trackId.trim()
        val safeDurationMs = durationMs.coerceAtLeast(0L)
        if (cleanTrackId.isEmpty() || safeDurationMs <= 0L) return
        val now = System.currentTimeMillis()
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val entry = ListenEntry(
            id = UUID.randomUUID().toString(),
            trackKey = cleanTrackId,
            title = title.trim().ifEmpty { BalgramLocale.tr("Без названия", "Untitled") },
            artist = artist.trim().ifEmpty { BalgramLocale.tr("Неизвестный исполнитель", "Unknown Artist") },
            documentId = 0L,
            durationSec = (safeDurationMs / 1000L).toInt().coerceAtLeast(0),
            listenedMs = safeDurationMs,
            timestampMs = now,
            timeBucket = TimeBucket.fromHour(hour)
        )
        synchronized(lock) {
            ensureLoadedLocked()
            entries.add(entry)
            if (entries.size > MAX_ENTRIES) {
                entries.removeAt(0)
            }
        }
        saveAsync()
    }

    @JvmStatic
    fun onTrackPausedOrStopped() {
        var shouldSave = false
        synchronized(lock) {
            val session = activeSession
            if (session != null) {
                shouldSave = finalizeSessionLocked(session)
                activeSession = null
            }
        }
        if (shouldSave) saveAsync()
    }

    private fun finalizeSessionLocked(session: ActiveSession): Boolean {
        val entry = session.entryRef ?: return false
        entry.listenedMs = maxOf(entry.listenedMs, session.accumulatedMs)
        return true
    }

    private fun buildTrackKey(msg: MessageObject): String {
        val docId = msg.document?.id ?: 0L
        if (docId != 0L) return "doc:$docId"
        val title = msg.musicTitle?.trim()?.lowercase(Locale.ROOT).orEmpty()
        val artist = msg.musicAuthor?.trim()?.lowercase(Locale.ROOT).orEmpty()
        return "meta:$artist|$title"
    }

    fun computeRecap(period: Period): RecapSummary {
        val now = System.currentTimeMillis()
        val cutoff = when (period) {
            Period.WEEK -> now - 7L * 24L * 60L * 60L * 1000L
            Period.MONTH -> now - 30L * 24L * 60L * 60L * 1000L
            Period.ALL -> 0L
        }
        val filtered: List<ListenEntry>
        synchronized(lock) {
            ensureLoadedLocked()
            filtered = entries.filter { it.timestampMs >= cutoff }
        }

        var totalMs = 0L
        val uniqueSet = HashSet<String>()
        val trackMap = LinkedHashMap<String, Triple<ListenEntry, Int, Long>>()
        val artistMap = LinkedHashMap<String, Pair<Int, Long>>()
        val bucketCounts = LinkedHashMap<TimeBucket, Int>()

        for (e in filtered) {
            totalMs += e.listenedMs
            uniqueSet.add(e.trackKey)
            val prevT = trackMap[e.trackKey]
            trackMap[e.trackKey] = if (prevT == null) {
                Triple(e, 1, e.listenedMs)
            } else {
                Triple(prevT.first, prevT.second + 1, prevT.third + e.listenedMs)
            }
            val artistKey = e.artist.trim().ifEmpty { BalgramLocale.tr("Неизвестный исполнитель", "Unknown Artist") }
            val prevA = artistMap[artistKey]
            artistMap[artistKey] = if (prevA == null) {
                1 to e.listenedMs
            } else {
                (prevA.first + 1) to (prevA.second + e.listenedMs)
            }
            bucketCounts[e.timeBucket] = (bucketCounts[e.timeBucket] ?: 0) + 1
        }

        val sortedTracks = trackMap.values.sortedWith(
            compareByDescending<Triple<ListenEntry, Int, Long>> { it.second }.thenByDescending { it.third }
        ).take(5)
        val maxTrackScore = sortedTracks.firstOrNull()?.second?.coerceAtLeast(1) ?: 1
        val topTracks = sortedTracks.map { (entry, count, ms) ->
            RankedItem(
                title = entry.title,
                subtitle = entry.artist,
                playCount = count,
                totalListenMs = ms,
                progress = count.toFloat() / maxTrackScore.toFloat()
            )
        }

        val sortedArtists = artistMap.entries.sortedWith(
            compareByDescending<Map.Entry<String, Pair<Int, Long>>> { it.value.first }
                .thenByDescending { it.value.second }
        ).take(5)
        val maxArtistScore = sortedArtists.firstOrNull()?.value?.first?.coerceAtLeast(1) ?: 1
        val topArtists = sortedArtists.map { (name, pair) ->
            RankedItem(
                title = name,
                subtitle = formatDuration(pair.second),
                playCount = pair.first,
                totalListenMs = pair.second,
                progress = pair.first.toFloat() / maxArtistScore.toFloat()
            )
        }

        val favBucket = bucketCounts.maxByOrNull { it.value }?.key

        return RecapSummary(
            period = period,
            totalListenMs = totalMs,
            playCount = filtered.size,
            uniqueTracks = uniqueSet.size,
            topTracks = topTracks,
            topArtists = topArtists,
            favoriteBucket = favBucket,
            bucketCounts = bucketCounts
        )
    }

    /**
     * Lightweight snapshot of listening history entries for local artist grouping.
     */
    fun getAllListenEntries(): List<ListenEntry> {
        synchronized(lock) {
            ensureLoadedLocked()
            return ArrayList(entries)
        }
    }

    fun resetStats() {
        synchronized(lock) {
            ensureLoadedLocked()
            entries.clear()
            activeSession = null
        }
        Utilities.globalQueue.postRunnable {
            try {
                val file = recapFile()
                if (file.exists()) file.delete()
            } catch (_: Throwable) {
            }
        }
    }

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

    fun shareRecapCard(context: Context, recap: RecapSummary) {
        try {
            val bitmap = renderRecapCardBitmap(recap)
            val cacheFile = File(context.cacheDir, "balgram_music_recap.png")
            FileOutputStream(cacheFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            bitmap.recycle()
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.provider",
                cacheFile
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(
                    Intent.EXTRA_TEXT,
                    BalgramLocale.trFmt(
                        "Мой музыкальный рекап (%s) в balGram Pure · %s",
                        "My Music Recap (%s) on balGram Pure · %s",
                        recap.period.label(),
                        formatDuration(recap.totalListenMs)
                    )
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                Intent.createChooser(
                    intent,
                    BalgramLocale.tr("Поделиться карточкой Рекапа", "Share Recap Card")
                )
            )
        } catch (_: Throwable) {
            Toast.makeText(
                context,
                BalgramLocale.tr("Не удалось создать карточку Рекапа", "Failed to generate Recap card"),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun renderRecapCardBitmap(recap: RecapSummary): Bitmap {
        val w = 1080
        val h = 1350
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val palette = PureThemeManager.getActivePalette()
        val accent = palette?.accent ?: PureThemeManager.getEffectiveAccentColor()
        val bgTop = if (palette != null && !palette.isDark) 0xFF0E1318.toInt() else (palette?.background ?: org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_windowBackgroundGray))
        val bgBottom = PureThemePalette.mix(bgTop, accent, 0.24f)
        val surface = PureThemePalette.withAlpha(0xFFFFFFFF.toInt(), 0x14)
        val textWhite = 0xFFFFFFFF.toInt()
        val textMuted = 0xB8E2E8F0.toInt()

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), bgTop, bgBottom, Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        paint.shader = null

        // Decorative subtle glow
        paint.color = PureThemePalette.withAlpha(accent, 0x26)
        c.drawCircle(w * 0.88f, h * 0.10f, 280f, paint)
        c.drawCircle(w * 0.12f, h * 0.90f, 240f, paint)

        val padX = 72f
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 34f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        c.drawText("BALGRAM PURE · ${recap.period.label().uppercase(Locale.ROOT)}", padX, 118f, titlePaint)

        val heroPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textWhite
            textSize = 68f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        c.drawText(BalgramLocale.tr("Музыкальный Рекап", "Music Recap"), padX, 198f, heroPaint)

        // KPI grid
        val kpiTop = 250f
        val kpiGap = 24f
        val kpiW = (w - padX * 2f - kpiGap * 2f) / 3f
        val kpiH = 152f
        val kpis = listOf(
            formatDuration(recap.totalListenMs) to BalgramLocale.tr("Время", "Listen time"),
            recap.playCount.toString() to BalgramLocale.tr("Прослушиваний", "Plays"),
            recap.uniqueTracks.toString() to BalgramLocale.tr("Уникальных", "Unique tracks")
        )
        val kpiValPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textWhite
            textSize = 42f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val kpiLblPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textMuted
            textSize = 24f
        }
        kpis.forEachIndexed { idx, (valStr, lbl) ->
            val left = padX + idx * (kpiW + kpiGap)
            val rect = RectF(left, kpiTop, left + kpiW, kpiTop + kpiH)
            paint.color = surface
            c.drawRoundRect(rect, 28f, 28f, paint)
            val ellVal = TextUtils.ellipsize(valStr, kpiValPaint, kpiW - 36f, TextUtils.TruncateAt.END).toString()
            c.drawText(ellVal, left + 24f, kpiTop + 76f, kpiValPaint)
            c.drawText(lbl, left + 24f, kpiTop + 118f, kpiLblPaint)
        }

        // Top 5 tracks
        var curY = 472f
        val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rowTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textWhite
            textSize = 30f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val rowSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textMuted
            textSize = 23f
        }
        val countPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textWhite
            textSize = 26f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        c.drawText(BalgramLocale.tr("Топ-5 треков", "Top 5 Tracks"), padX, curY, sectionPaint)
        curY += 34f
        val tracksToDraw = recap.topTracks.ifEmpty {
            listOf(RankedItem(BalgramLocale.tr("Пока нет данных", "No plays yet"), "—", 0, 0L, 0f))
        }
        val cardW = w - padX * 2f
        tracksToDraw.forEachIndexed { idx, item ->
            val top = curY
            val rowH = 92f
            paint.color = surface
            c.drawRoundRect(RectF(padX, top, w - padX, top + rowH), 22f, 22f, paint)
            val maxTextW = cardW - 150f
            val title = TextUtils.ellipsize("${idx + 1}. ${item.title}", rowTitlePaint, maxTextW, TextUtils.TruncateAt.END).toString()
            c.drawText(title, padX + 26f, top + 38f, rowTitlePaint)
            val sub = TextUtils.ellipsize(item.subtitle, rowSubPaint, maxTextW, TextUtils.TruncateAt.END).toString()
            c.drawText(sub, padX + 26f, top + 66f, rowSubPaint)
            if (item.playCount > 0) {
                c.drawText("${item.playCount}×", w - padX - 26f, top + 46f, countPaint)
            }
            val barTop = top + 78f
            val barW = cardW - 52f
            paint.color = PureThemePalette.withAlpha(0xFFFFFFFF.toInt(), 0x1E)
            c.drawRoundRect(RectF(padX + 26f, barTop, padX + 26f + barW, barTop + 6f), 3f, 3f, paint)
            paint.color = accent
            c.drawRoundRect(RectF(padX + 26f, barTop, padX + 26f + barW * item.progress.coerceIn(0f, 1f), barTop + 6f), 3f, 3f, paint)
            curY += rowH + 14f
        }

        // Favorite time of day + Top artists line
        curY += 28f
        c.drawText(BalgramLocale.tr("Топ исполнители", "Top Artists"), padX, curY, sectionPaint)
        curY += 30f
        val artistsLine = if (recap.topArtists.isEmpty()) {
            "—"
        } else {
            recap.topArtists.take(3).joinToString("  ·  ") { it.title }
        }
        val ellArtists = TextUtils.ellipsize(artistsLine, rowTitlePaint, cardW, TextUtils.TruncateAt.END).toString()
        c.drawText(ellArtists, padX, curY + 26f, rowTitlePaint)

        curY += 90f
        val favBucket = recap.favoriteBucket
        if (favBucket != null) {
            paint.color = PureThemePalette.withAlpha(accent, 0x26)
            c.drawRoundRect(RectF(padX, curY, w - padX, curY + 76f), 22f, 22f, paint)
            val favLabel = BalgramLocale.trFmt(
                "Любимое время суток: %s %s",
                "Favorite listening time: %s %s",
                favBucket.iconGlyph(),
                favBucket.label()
            )
            c.drawText(favLabel, padX + 28f, curY + 48f, rowTitlePaint)
        }

        // Watermark
        val wmPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = PureThemePalette.withAlpha(0xFFFFFFFF.toInt(), 0x72)
            textSize = 24f
            textAlign = Paint.Align.CENTER
        }
        c.drawText("balGram Pure · Local Music Recap", w / 2f, h - 54f, wmPaint)

        return bmp
    }
}
