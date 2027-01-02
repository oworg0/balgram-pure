package com.balgram.pure.player

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.media.DynamicPlayerBackdropView
import com.balgram.pure.media.LyricsRepository
import com.balgram.pure.tier.BalgramFeatureRegistry
import com.balgram.pure.ui.common.BalgramSettingsUi
import com.balgram.pure.ui.theme.PureDrawableFactory
import com.balgram.pure.ui.theme.PureThemeManager
import com.balgram.pure.ui.theme.PureThemePalette
import com.balgram.pure.ui.theme.PureUiStyleHelper
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.MediaController
import org.telegram.messenger.MessageObject
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.ItemOptions
import org.telegram.ui.Components.LayoutHelper
import org.telegram.ui.LaunchActivity
import java.util.Locale

/**
 * UI enhancement helper attached cleanly to AudioPlayerAlert via minimal pinpoint hooks:
 * - Adaptive soft cover-color gradient background for playerLayout
 * - Quick action pill strip: Queue, Playlists, Sleep timer (with live countdown), Recap, Speed (0.5x–2.5x), Go to chat
 * - Extra menu entries: Play next, Add to queue, Add to playlist
 * - Configurable long-audio position memory threshold
 */
object BalgramAudioPlayerHelper {

    const val EXTRA_HEIGHT_DP = 44

    @JvmStatic
    fun isQuickBarEnabled(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isPlayerQuickBar()

    @JvmStatic
    fun isDynamicPlayerEnabled(): Boolean =
        !BalgramConfig.isInitialized() || BalgramConfig.isDynamicMusicPlayerEnabled()

    @JvmStatic
    fun getExtraHeightDp(): Int =
        if (isQuickBarEnabled() || isDynamicPlayerEnabled()) EXTRA_HEIGHT_DP else 0

    @JvmStatic
    fun shouldRememberPosition(durationSec: Double): Boolean {
        if (!BalgramConfig.isInitialized()) return durationSec >= 10 * 60
        if (!BalgramConfig.isPlayerSaveLongPos()) return false
        return durationSec >= BalgramConfig.getPlayerLongPosThresholdMin() * 60.0
    }

    /**
     * Fast dominant color extractor (no external Palette library).
     * Samples a 20×20 thumbnail and picks the richest non-muddy color bucket.
     */
    @JvmStatic
    fun extractDominantColor(bitmap: Bitmap?): Int? {
        if (bitmap == null || bitmap.isRecycled) return null
        return try {
            val scaled = Bitmap.createScaledBitmap(bitmap, 20, 20, true)
            val buckets = HashMap<Int, Pair<Int, Float>>() // bucketKey -> count, saturationSum
            val hsl = FloatArray(3)
            var rSum = 0L
            var gSum = 0L
            var bSum = 0L
            var countAll = 0
            for (y in 0 until scaled.height) {
                for (x in 0 until scaled.width) {
                    val px = scaled.getPixel(x, y)
                    if (Color.alpha(px) < 128) continue
                    val r = Color.red(px)
                    val g = Color.green(px)
                    val b = Color.blue(px)
                    rSum += r
                    gSum += g
                    bSum += b
                    countAll++
                    ColorUtils.colorToHSL(px, hsl)
                    if (hsl[2] < 0.08f || hsl[2] > 0.94f) continue
                    val key = ((r shr 5) shl 6) or ((g shr 5) shl 3) or (b shr 5)
                    val weight = 1f + hsl[1] * 2.2f
                    val prev = buckets[key]
                    buckets[key] = if (prev == null) 1 to weight else (prev.first + 1) to (prev.second + weight)
                }
            }
            if (scaled !== bitmap) scaled.recycle()
            val best = buckets.entries.maxByOrNull { it.value.second }?.key
            if (best != null) {
                val r = ((best shr 6) and 7) * 32 + 16
                val g = ((best shr 3) and 7) * 32 + 16
                val b = (best and 7) * 32 + 16
                Color.rgb(r, g, b)
            } else if (countAll > 0) {
                Color.rgb((rSum / countAll).toInt(), (gSum / countAll).toInt(), (bSum / countAll).toInt())
            } else {
                null
            }
        } catch (_: Throwable) {
            null
        }
    }

    @JvmStatic
    fun applyAdaptiveBackground(playerLayout: FrameLayout?, coverBitmap: Bitmap?, isDark: Boolean) {
        if (playerLayout == null) return
        val palette = PureThemeManager.getActivePalette()
        if (PureUiStyleHelper.isOldClassic() || !BalgramConfig.isInitialized() || !BalgramConfig.isPlayerAdaptiveBg()) {
            playerLayout.background = null
            playerLayout.setBackgroundColor(palette?.surface ?: Theme.getColor(Theme.key_player_background))
            return
        }
        val baseColor = palette?.surface ?: Theme.getColor(Theme.key_player_background)
        val rawDominant = if (palette?.mode == com.balgram.pure.config.BalgramConfig.PureThemeMode.EMERALD) {
            null
        } else {
            extractDominantColor(coverBitmap)
        }
        val tintSource = rawDominant ?: palette?.accent ?: PureThemeManager.getEffectiveAccentColor()
        val topRatio = if (palette?.mode == com.balgram.pure.config.BalgramConfig.PureThemeMode.EMERALD) {
            if (isDark) 0.12f else 0.08f
        } else {
            if (isDark) 0.24f else 0.12f
        }
        val bottomRatio = if (palette?.mode == com.balgram.pure.config.BalgramConfig.PureThemeMode.EMERALD) {
            0.0f
        } else {
            if (isDark) 0.08f else 0.04f
        }
        val blendTop = ColorUtils.blendARGB(baseColor, tintSource, topRatio)
        val blendBottom = ColorUtils.blendARGB(baseColor, tintSource, bottomRatio)
        playerLayout.background = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(blendTop, blendBottom)
        )
    }

    class PlayerControlsAttachment(
        private val context: Context,
        private val playerLayout: FrameLayout,
        private val onJumpToChat: Runnable,
        private val onDismissSheet: Runnable
    ) : BalgramSleepTimer.Listener {

        private val scrollView: HorizontalScrollView
        private val backdropView: DynamicPlayerBackdropView
        private val lyricsChip: LinearLayout
        private val quickBarChips = ArrayList<View>()
        private val sleepChipText: TextView
        private val sleepChip: LinearLayout
        private val speedChipText: TextView
        private val chatChip: LinearLayout
        private var lastCoverBitmap: Bitmap? = null

        init {
            val accent = BalgramSettingsUi.accentColor()
            val textPrimary = BalgramSettingsUi.textPrimary()
            val isDark = BalgramSettingsUi.isDark()
            val chipBg = PureThemePalette.withAlpha(if (isDark) Color.WHITE else Color.BLACK, if (isDark) 0x16 else 0x0C)

            backdropView = DynamicPlayerBackdropView(context).apply {
                setFeatureEnabled(isDynamicPlayerEnabled())
            }
            playerLayout.addView(
                backdropView,
                0,
                LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT.toFloat())
            )

            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(AndroidUtilities.dp(14f), 0, AndroidUtilities.dp(14f), 0)
            }

            val chipRadius = if (PureUiStyleHelper.isOldClassic()) 4f else 14f
            fun makeChip(iconRes: Int, label: String, trackAsQuickBar: Boolean = true, onClick: () -> Unit): Pair<LinearLayout, TextView> {
                val tv = TextView(context).apply {
                    text = label
                    setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f)
                    typeface = AndroidUtilities.bold()
                    setTextColor(textPrimary)
                    maxLines = 1
                }
                val chip = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    background = PureDrawableFactory.createRoundedRipple(chipBg, BalgramSettingsUi.selectorColor(), chipRadius)
                    setPadding(AndroidUtilities.dp(9f), AndroidUtilities.dp(5f), AndroidUtilities.dp(10f), AndroidUtilities.dp(5f))
                    isClickable = true
                    isFocusable = true
                    setOnClickListener { onClick() }
                    addView(ImageView(context).apply {
                        setImageResource(iconRes)
                        scaleType = ImageView.ScaleType.CENTER_INSIDE
                        setColorFilter(textPrimary)
                    }, LinearLayout.LayoutParams(AndroidUtilities.dp(15f), AndroidUtilities.dp(15f)).apply {
                        rightMargin = AndroidUtilities.dp(5f)
                    })
                    addView(tv)
                }
                row.addView(chip, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    AndroidUtilities.dp(30f)
                ).apply { rightMargin = AndroidUtilities.dp(7f) })
                if (trackAsQuickBar) {
                    quickBarChips.add(chip)
                }
                return chip to tv
            }

            val lyricsPair = makeChip(
                R.drawable.outline_caption_24,
                BalgramLocale.tr("Текст", "Lyrics"),
                trackAsQuickBar = false
            ) {
                val cover = lastCoverBitmap ?: MediaController.getInstance().audioInfo?.cover
                LyricsRepository.showLyricsSheet(context, cover)
            }
            lyricsChip = lyricsPair.first

            makeChip(R.drawable.msg_list, BalgramLocale.tr("Очередь", "Queue")) {
                BalgramQueueManager.showQueueSheet(context)
            }
            makeChip(R.drawable.msg_filled_data_music, BalgramLocale.tr("Плейлисты", "Playlists")) {
                onDismissSheet.run()
                (context as? LaunchActivity)?.presentFragment(PlaylistsActivity(), false, false)
            }
            val sleepPair = makeChip(R.drawable.msg_stories_timer, BalgramLocale.tr("Сон", "Sleep")) {
                BalgramSleepTimer.showSleepTimerDialog(context) { refreshSleepChip() }
            }
            sleepChip = sleepPair.first
            sleepChipText = sleepPair.second

            if (BalgramFeatureRegistry.musicRecap().isAvailable) {
                makeChip(R.drawable.msg_stats, BalgramLocale.tr("Рекап", "Recap")) {
                    onDismissSheet.run()
                    (context as? LaunchActivity)?.presentFragment(MusicRecapActivity(), false, false)
                }
            }
            val speedPair = makeChip(R.drawable.msg_speed, formatSpeed(MediaController.getInstance().getPlaybackSpeed(true))) {
                showFineSpeedDialog(context) { refreshSpeedChip() }
            }
            speedChipText = speedPair.second

            val chatPair = makeChip(R.drawable.msg_message, BalgramLocale.tr("Чат", "Chat")) {
                onJumpToChat.run()
            }
            chatChip = chatPair.first

            scrollView = HorizontalScrollView(context).apply {
                isHorizontalScrollBarEnabled = false
                overScrollMode = View.OVER_SCROLL_NEVER
                addView(row, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.MATCH_PARENT.toFloat()))
                visibility = if (isQuickBarEnabled() || isDynamicPlayerEnabled()) View.VISIBLE else View.GONE
            }

            // Placed cleanly at top-bottom offset inside playerLayout (above optional save-to-profile button)
            playerLayout.addView(
                scrollView,
                LayoutHelper.createFrame(
                    LayoutHelper.MATCH_PARENT,
                    EXTRA_HEIGHT_DP.toFloat(),
                    Gravity.LEFT or Gravity.TOP,
                    0f,
                    174f,
                    0f,
                    0f
                )
            )
            BalgramSleepTimer.addListener(this)
            refreshSleepChip()
            refreshSpeedChip()
            updateBackground(null)
            syncVisibility()
        }

        fun updateBackground(coverBitmap: Bitmap?) {
            if (coverBitmap != null) {
                lastCoverBitmap = coverBitmap
            }
            val isDark = BalgramSettingsUi.isDark()
            val dynamicOn = isDynamicPlayerEnabled()
            val effectiveCover = lastCoverBitmap ?: MediaController.getInstance().audioInfo?.cover
            backdropView.setFeatureEnabled(dynamicOn)
            if (dynamicOn) {
                val baseColor = PureThemeManager.getActivePalette()?.surface
                    ?: Theme.getColor(Theme.key_player_background)
                backdropView.updateTrack(effectiveCover, isDark, baseColor)
                playerLayout.setBackgroundColor(baseColor)
            } else {
                applyAdaptiveBackground(playerLayout, effectiveCover, isDark)
            }
        }

        fun updateChatButtonVisibility() {
            val msg = MediaController.getInstance().playingMessageObject
            chatChip.visibility = if (isQuickBarEnabled() && msg != null && msg.id > 0) View.VISIBLE else View.GONE
        }

        fun refreshSpeedChip() {
            val speed = MediaController.getInstance().getPlaybackSpeed(true)
            speedChipText.text = formatSpeed(speed)
            val accent = BalgramSettingsUi.accentColor()
            val textPrimary = BalgramSettingsUi.textPrimary()
            val changed = kotlin.math.abs(speed - 1.0f) > 0.02f
            speedChipText.setTextColor(if (changed) accent else textPrimary)
        }

        fun refreshSleepChip() {
            val active = BalgramSleepTimer.isActive()
            val accent = BalgramSettingsUi.accentColor()
            val isDark = BalgramSettingsUi.isDark()
            val textPrimary = BalgramSettingsUi.textPrimary()
            val chipRadius = if (PureUiStyleHelper.isOldClassic()) 4f else 14f
            if (active) {
                sleepChipText.text = BalgramSleepTimer.formatRemaining(
                    BalgramSleepTimer.getRemainingMs(),
                    BalgramSleepTimer.isEndOfTrackMode()
                )
                sleepChipText.setTextColor(accent)
                sleepChip.background = PureDrawableFactory.createRoundedRipple(
                    PureThemePalette.withAlpha(accent, if (isDark) 0x30 else 0x1A),
                    BalgramSettingsUi.selectorColor(),
                    chipRadius
                )
            } else {
                sleepChipText.text = BalgramLocale.tr("Сон", "Sleep")
                sleepChipText.setTextColor(textPrimary)
                sleepChip.background = PureDrawableFactory.createRoundedRipple(
                    PureThemePalette.withAlpha(if (isDark) Color.WHITE else Color.BLACK, if (isDark) 0x16 else 0x0C),
                    BalgramSettingsUi.selectorColor(),
                    chipRadius
                )
            }
        }

        fun syncVisibility() {
            val quickOn = isQuickBarEnabled()
            val dynamicOn = isDynamicPlayerEnabled()
            backdropView.setFeatureEnabled(dynamicOn)
            lyricsChip.visibility = if (dynamicOn) View.VISIBLE else View.GONE
            quickBarChips.forEach { it.visibility = if (quickOn) View.VISIBLE else View.GONE }
            scrollView.visibility = if (quickOn || dynamicOn) View.VISIBLE else View.GONE
            updateChatButtonVisibility()
            refreshSpeedChip()
            refreshSleepChip()
        }

        override fun onSleepTimerChanged(active: Boolean, endOfTrack: Boolean, remainingMs: Long) {
            AndroidUtilities.runOnUIThread { refreshSleepChip() }
        }

        fun detach() {
            BalgramSleepTimer.removeListener(this)
        }
    }

    @JvmStatic
    fun appendPlayerMenuOptions(context: Context, options: ItemOptions, message: MessageObject?) {
        if (message == null || !message.isMusic) return
        options.addGap()
        options.add(
            R.drawable.msg_round_play_m,
            BalgramLocale.tr("Воспроизвести следующим", "Play next")
        ) {
            options.dismiss()
            BalgramQueueManager.playNext(context, message)
        }
        options.add(
            R.drawable.msg_list,
            BalgramLocale.tr("Добавить в очередь", "Add to queue")
        ) {
            options.dismiss()
            BalgramQueueManager.addToQueue(context, message)
        }
        options.add(
            R.drawable.msg_filled_data_music,
            BalgramLocale.tr("Добавить в плейлист", "Add to playlist")
        ) {
            options.dismiss()
            BalgramPlaylistManager.showAddToPlaylistDialog(context, message)
        }
    }

    @JvmStatic
    fun formatSpeed(speed: Float): String {
        val rounded = Math.round(speed * 100f) / 100f
        return if (rounded % 1f == 0f) {
            String.format(Locale.US, "%.1fx", rounded)
        } else if ((rounded * 10f) % 1f == 0f) {
            String.format(Locale.US, "%.1fx", rounded)
        } else {
            String.format(Locale.US, "%.2fx", rounded)
        }
    }

    @JvmStatic
    fun showFineSpeedDialog(context: Context, onChanged: (() -> Unit)? = null) {
        val mc = MediaController.getInstance()
        val initial = mc.getPlaybackSpeed(true).coerceIn(0.5f, 2.5f)
        val accent = BalgramSettingsUi.accentColor()
        val wrap = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(AndroidUtilities.dp(12f), AndroidUtilities.dp(6f), AndroidUtilities.dp(12f), AndroidUtilities.dp(6f))
        }
        var valueTvRef: TextView? = null
        val (sliderRow, valueTv) = BalgramSettingsUi.createSliderRow(
            context = context,
            title = BalgramLocale.tr("Скорость воспроизведения", "Playback speed"),
            valueText = formatSpeed(initial),
            min = 50,
            max = 250,
            current = (initial * 100).toInt(),
            accent = accent
        ) { pct ->
            val stepped = (Math.round(pct / 5f) * 5) / 100f
            valueTvRef?.text = formatSpeed(stepped)
            mc.setPlaybackSpeed(true, stepped)
            onChanged?.invoke()
        }
        valueTvRef = valueTv
        wrap.addView(sliderRow)

        val presets = floatArrayOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f, 2.5f)
        val presetsScroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            setPadding(AndroidUtilities.dp(12f), AndroidUtilities.dp(6f), AndroidUtilities.dp(12f), AndroidUtilities.dp(6f))
        }
        val presetsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        var dialogRef: AlertDialog? = null
        presets.forEach { spd ->
            val active = kotlin.math.abs(spd - initial) < 0.03f
            presetsRow.addView(
                BalgramSettingsUi.createQuickChip(
                    context = context,
                    label = formatSpeed(spd),
                    active = active,
                    activeAccent = accent
                ) {
                    mc.setPlaybackSpeed(true, spd)
                    onChanged?.invoke()
                    dialogRef?.dismiss()
                },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    rightMargin = AndroidUtilities.dp(6f)
                }
            )
        }
        presetsScroll.addView(presetsRow)
        wrap.addView(presetsScroll)

        dialogRef = AlertDialog.Builder(context)
            .setTitle(BalgramLocale.tr("Тонкая скорость (0.5x – 2.5x)", "Fine speed (0.5x – 2.5x)"))
            .setView(wrap)
            .setNeutralButton(BalgramLocale.tr("Сбросить 1.0x", "Reset 1.0x")) { _, _ ->
                mc.setPlaybackSpeed(true, 1.0f)
                onChanged?.invoke()
            }
            .setPositiveButton(BalgramLocale.tr("Готово", "Done"), null)
            .create()
        dialogRef.show()
    }
}
