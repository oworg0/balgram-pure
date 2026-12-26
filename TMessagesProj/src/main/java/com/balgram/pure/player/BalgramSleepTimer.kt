package com.balgram.pure.player

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.ui.common.BalgramSettingsUi
import com.balgram.pure.ui.theme.PureDrawableFactory
import com.balgram.pure.ui.theme.PureThemePalette
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.MediaController
import org.telegram.messenger.MessageObject
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.LayoutHelper
import java.util.Locale
import java.util.concurrent.CopyOnWriteArraySet
import kotlin.math.ceil

/**
 * Local sleep timer for the balGram Pure music player.
 * Supports minute presets, custom duration, "end of track", +5 min extension,
 * and smooth 10-second fade-out before pausing playback.
 */
object BalgramSleepTimer {

    private const val FADE_WINDOW_MS = 10_000L
    private const val TICK_INTERVAL_MS = 250L

    fun interface Listener {
        fun onSleepTimerChanged(active: Boolean, endOfTrack: Boolean, remainingMs: Long)
    }

    private val listeners = CopyOnWriteArraySet<Listener>()
    private val handler = Handler(Looper.getMainLooper())

    @Volatile
    private var active: Boolean = false

    @Volatile
    private var endOfTrackMode: Boolean = false

    @Volatile
    private var deadlineMs: Long = 0L

    @Volatile
    private var currentFade: Float = 1f

    private var trackedTrackKey: String = ""

    private val tickRunnable = object : Runnable {
        override fun run() {
            if (!active) return
            val mc = MediaController.getInstance()
            val playing = mc.playingMessageObject
            val paused = mc.isMessagePaused

            if (endOfTrackMode) {
                if (playing == null) {
                    cancel()
                    return
                }
                val durMs = (playing.duration * 1000.0).toLong()
                val posMs = playing.audioPositionMs.takeIf { it > 0 } ?: (playing.audioProgressSec * 1000L)
                val remMs = if (durMs > 0) (durMs - posMs).coerceAtLeast(0L) else -1L

                if (!paused && remMs in 1..FADE_WINDOW_MS) {
                    applyFade(remMs / FADE_WINDOW_MS.toFloat())
                } else {
                    applyFade(1f)
                }
                notifyListeners(remMs.coerceAtLeast(0L))
                handler.postDelayed(this, TICK_INTERVAL_MS)
                return
            }

            val remaining = (deadlineMs - System.currentTimeMillis()).coerceAtLeast(0L)
            if (remaining <= 0L) {
                pauseAndFinish()
                return
            }
            if (!paused && remaining <= FADE_WINDOW_MS) {
                applyFade(remaining / FADE_WINDOW_MS.toFloat())
            } else if (currentFade != 1f) {
                applyFade(1f)
            }
            notifyListeners(remaining)
            handler.postDelayed(this, TICK_INTERVAL_MS)
        }
    }

    @JvmStatic
    fun addListener(listener: Listener) {
        listeners.add(listener)
    }

    @JvmStatic
    fun removeListener(listener: Listener) {
        listeners.remove(listener)
    }

    @JvmStatic
    fun isActive(): Boolean = active

    @JvmStatic
    fun isEndOfTrackMode(): Boolean = active && endOfTrackMode

    @JvmStatic
    fun getRemainingMs(): Long {
        if (!active) return 0L
        if (endOfTrackMode) {
            val playing = MediaController.getInstance().playingMessageObject ?: return 0L
            val durMs = (playing.duration * 1000.0).toLong()
            val posMs = playing.audioPositionMs.takeIf { it > 0 } ?: (playing.audioProgressSec * 1000L)
            return if (durMs > 0) (durMs - posMs).coerceAtLeast(0L) else 0L
        }
        return (deadlineMs - System.currentTimeMillis()).coerceAtLeast(0L)
    }

    @JvmStatic
    fun getCurrentFade(): Float = currentFade

    @JvmStatic
    fun startMinutes(minutes: Int) {
        val safeMinutes = minutes.coerceIn(1, 600)
        endOfTrackMode = false
        deadlineMs = System.currentTimeMillis() + safeMinutes * 60_000L
        active = true
        applyFade(1f)
        handler.removeCallbacks(tickRunnable)
        handler.post(tickRunnable)
        notifyListeners(safeMinutes * 60_000L)
    }

    @JvmStatic
    fun startEndOfTrack() {
        val playing = MediaController.getInstance().playingMessageObject
        trackedTrackKey = buildTrackKey(playing)
        endOfTrackMode = true
        deadlineMs = 0L
        active = true
        applyFade(1f)
        handler.removeCallbacks(tickRunnable)
        handler.post(tickRunnable)
        notifyListeners(getRemainingMs())
    }

    @JvmStatic
    fun addMinutes(deltaMinutes: Int) {
        if (!active) {
            startMinutes(deltaMinutes.coerceAtLeast(1))
            return
        }
        if (endOfTrackMode) {
            val rem = getRemainingMs()
            endOfTrackMode = false
            deadlineMs = System.currentTimeMillis() + rem.coerceAtLeast(0L) + deltaMinutes * 60_000L
        } else {
            deadlineMs = maxOf(System.currentTimeMillis(), deadlineMs) + deltaMinutes * 60_000L
        }
        applyFade(1f)
        handler.removeCallbacks(tickRunnable)
        handler.post(tickRunnable)
        notifyListeners(getRemainingMs())
    }

    @JvmStatic
    fun cancel() {
        active = false
        endOfTrackMode = false
        deadlineMs = 0L
        trackedTrackKey = ""
        handler.removeCallbacks(tickRunnable)
        applyFade(1f)
        notifyListeners(0L)
    }

    /**
     * Hooked from MediaController when current audio naturally completes.
     * Returns true if playback should stop because "End of track" sleep timer fired.
     */
    @JvmStatic
    fun onTrackEnded(finished: MessageObject?): Boolean {
        if (!active || !endOfTrackMode) return false
        val key = buildTrackKey(finished)
        if (trackedTrackKey.isEmpty() || key == trackedTrackKey || finished == null) {
            active = false
            endOfTrackMode = false
            deadlineMs = 0L
            trackedTrackKey = ""
            handler.removeCallbacks(tickRunnable)
            applyFade(1f)
            notifyListeners(0L)
            return true
        }
        return false
    }

    private fun pauseAndFinish() {
        active = false
        endOfTrackMode = false
        deadlineMs = 0L
        trackedTrackKey = ""
        handler.removeCallbacks(tickRunnable)
        try {
            val mc = MediaController.getInstance()
            val msg = mc.playingMessageObject
            if (msg != null && !mc.isMessagePaused) {
                mc.pauseMessage(msg, false)
            }
        } catch (_: Throwable) {
        }
        // Restore full volume right after pausing so subsequent playback isn't muted.
        handler.postDelayed({ applyFade(1f) }, 120L)
        notifyListeners(0L)
    }

    private fun applyFade(multiplier: Float) {
        val clamped = multiplier.coerceIn(0f, 1f)
        if (kotlin.math.abs(clamped - currentFade) < 0.005f) return
        currentFade = clamped
        try {
            MediaController.getInstance().setBalgramSleepFade(clamped)
        } catch (_: Throwable) {
        }
    }

    private fun notifyListeners(remainingMs: Long) {
        val isOn = active
        val eot = endOfTrackMode
        for (l in listeners) {
            try {
                l.onSleepTimerChanged(isOn, eot, remainingMs)
            } catch (_: Throwable) {
            }
        }
    }

    private fun buildTrackKey(msg: MessageObject?): String {
        if (msg == null) return ""
        val docId = msg.document?.id ?: 0L
        return "${msg.dialogId}:${msg.id}:$docId"
    }

    @JvmStatic
    fun formatRemaining(remainingMs: Long, endOfTrack: Boolean): String {
        if (endOfTrack) {
            if (remainingMs > 0L) {
                val secs = ceil(remainingMs / 1000.0).toLong().coerceAtLeast(1L)
                return String.format(Locale.US, "%d:%02d", secs / 60L, secs % 60L)
            }
            return BalgramLocale.tr("До конца", "Track end")
        }
        val totalSec = ceil(remainingMs / 1000.0).toLong().coerceAtLeast(0L)
        val hours = totalSec / 3600L
        val mins = (totalSec % 3600L) / 60L
        val secs = totalSec % 60L
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, mins, secs)
        } else {
            String.format(Locale.US, "%d:%02d", mins, secs)
        }
    }

    @JvmStatic
    fun showSleepTimerDialog(context: Context, onChanged: (() -> Unit)? = null) {
        val accent = BalgramSettingsUi.accentColor()
        val onAccent = BalgramSettingsUi.onAccentColor(accent)
        val textPrimary = BalgramSettingsUi.textPrimary()
        val textSecondary = BalgramSettingsUi.textSecondary()

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(AndroidUtilities.dp(18f), AndroidUtilities.dp(8f), AndroidUtilities.dp(18f), AndroidUtilities.dp(6f))
        }

        var dialogRef: AlertDialog? = null

        if (active) {
            val statusBox = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                background = PureDrawableFactory.createRoundedRect(
                    PureThemePalette.withAlpha(accent, if (BalgramSettingsUi.isDark()) 0x28 else 0x16),
                    14f
                )
                setPadding(AndroidUtilities.dp(14f), AndroidUtilities.dp(12f), AndroidUtilities.dp(14f), AndroidUtilities.dp(12f))
            }
            statusBox.addView(TextView(context).apply {
                text = if (endOfTrackMode) {
                    BalgramLocale.tr(
                        "Таймер активен: до конца трека",
                        "Timer active: end of track"
                    )
                } else {
                    BalgramLocale.trFmt(
                        "Осталось: %s",
                        "Remaining: %s",
                        formatRemaining(getRemainingMs(), false)
                    )
                }
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f)
                typeface = AndroidUtilities.bold()
                setTextColor(accent)
            })
            val actions = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            actions.addView(
                BalgramSettingsUi.createPrimaryButton(
                    context = context,
                    label = BalgramLocale.tr("+5 мин", "+5 min"),
                    bgColor = accent,
                    fgColor = onAccent
                ) {
                    addMinutes(5)
                    Toast.makeText(
                        context,
                        BalgramLocale.tr("Добавлено 5 минут", "Added 5 minutes"),
                        Toast.LENGTH_SHORT
                    ).show()
                    onChanged?.invoke()
                    dialogRef?.dismiss()
                },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    rightMargin = AndroidUtilities.dp(8f)
                }
            )
            actions.addView(
                BalgramSettingsUi.createSecondaryButton(
                    context = context,
                    label = BalgramLocale.tr("Отменить", "Cancel timer"),
                    tintColor = BalgramSettingsUi.dangerColor()
                ) {
                    cancel()
                    Toast.makeText(
                        context,
                        BalgramLocale.tr("Таймер сна отменён", "Sleep timer cancelled"),
                        Toast.LENGTH_SHORT
                    ).show()
                    onChanged?.invoke()
                    dialogRef?.dismiss()
                },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            )
            statusBox.addView(
                actions,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = AndroidUtilities.dp(10f)
                }
            )
            root.addView(
                statusBox,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = AndroidUtilities.dp(10f)
                }
            )
        }

        val presets = intArrayOf(10, 15, 30, 45, 60)
        presets.forEachIndexed { idx, minutes ->
            val row = BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.trFmt("%d мин", "%d min", minutes),
                showChevron = false,
                showDivider = true
            ) {
                startMinutes(minutes)
                Toast.makeText(
                    context,
                    BalgramLocale.trFmt("Таймер сна: %d мин", "Sleep timer: %d min", minutes),
                    Toast.LENGTH_SHORT
                ).show()
                onChanged?.invoke()
                dialogRef?.dismiss()
            }
            root.addView(row)
        }

        root.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("До конца трека", "End of current track"),
                subtitle = BalgramLocale.tr("Плавное затухание за 10 сек", "Smooth 10s fade-out"),
                showChevron = false,
                showDivider = true
            ) {
                if (MediaController.getInstance().playingMessageObject == null) {
                    Toast.makeText(
                        context,
                        BalgramLocale.tr("Сейчас ничего не играет", "Nothing is playing right now"),
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    startEndOfTrack()
                    Toast.makeText(
                        context,
                        BalgramLocale.tr("Остановится в конце трека", "Will stop at end of track"),
                        Toast.LENGTH_SHORT
                    ).show()
                    onChanged?.invoke()
                }
                dialogRef?.dismiss()
            }
        )

        root.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Своё время", "Custom duration"),
                titleColor = accent,
                showChevron = false,
                showDivider = false
            ) {
                dialogRef?.dismiss()
                showCustomMinutesDialog(context, onChanged)
            }
        )

        root.addView(TextView(context).apply {
            text = BalgramLocale.tr(
                "За последние 10 секунд громкость плавно затухает перед паузой.",
                "Volume smoothly fades out during the last 10 seconds before pausing."
            )
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
            setTextColor(textSecondary)
            setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(8f), AndroidUtilities.dp(16f), AndroidUtilities.dp(2f))
        })

        dialogRef = AlertDialog.Builder(context)
            .setTitle(BalgramLocale.tr("Таймер сна", "Sleep timer"))
            .setView(root)
            .setNegativeButton(BalgramLocale.tr("Закрыть", "Close"), null)
            .create()
        dialogRef.show()
    }

    private fun showCustomMinutesDialog(context: Context, onChanged: (() -> Unit)?) {
        val wrap = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(AndroidUtilities.dp(20f), AndroidUtilities.dp(10f), AndroidUtilities.dp(20f), AndroidUtilities.dp(4f))
        }
        val input = EditText(context).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            hint = BalgramLocale.tr("Минуты (1–600)", "Minutes (1–600)")
            setText("25")
            setSelection(text.length)
            setSingleLine(true)
            setTextColor(Theme.getColor(Theme.key_dialogTextBlack))
            setHintTextColor(Theme.getColor(Theme.key_dialogTextHint))
        }
        wrap.addView(input, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        AlertDialog.Builder(context)
            .setTitle(BalgramLocale.tr("Своё время таймера", "Custom sleep timer"))
            .setView(wrap)
            .setPositiveButton(BalgramLocale.tr("Запустить", "Start")) { _, _ ->
                val minutes = input.text?.toString()?.trim()?.toIntOrNull()
                if (minutes == null || minutes !in 1..600) {
                    Toast.makeText(
                        context,
                        BalgramLocale.tr("Введите число от 1 до 600", "Enter a number from 1 to 600"),
                        Toast.LENGTH_SHORT
                    ).show()
                    return@setPositiveButton
                }
                startMinutes(minutes)
                Toast.makeText(
                    context,
                    BalgramLocale.trFmt("Таймер сна: %d мин", "Sleep timer: %d min", minutes),
                    Toast.LENGTH_SHORT
                ).show()
                onChanged?.invoke()
            }
            .setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
            .show()
    }
}
