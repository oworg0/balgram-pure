package com.balgram.pure.seasonal

import android.content.Context
import com.balgram.pure.i18n.BalgramLocale
import java.util.Calendar
import java.util.Locale

/**
 * `lite`-tier no-op stub matching the public surface of `src/full` [SeasonalThemeManager].
 * Disables seasonal decorations, network sync, and particle rendering in Lite builds.
 */
object SeasonalThemeManager {

    const val SYNC_INTERVAL_MS = 30L * 60L * 1000L

    enum class SeasonalMode(
        val id: String,
        private val titleRu: String,
        private val titleEn: String
    ) {
        AUTO("auto", "Авто по датам", "Auto by date"),
        MANUAL("manual", "Вручную", "Manual"),
        OFF("off", "Выключено глобально", "Globally off");

        val title: String get() = BalgramLocale.tr(titleRu, titleEn)

        companion object {
            @JvmStatic
            fun fromId(raw: String?): SeasonalMode {
                val clean = raw?.trim()?.lowercase(Locale.ROOT).orEmpty()
                return entries.firstOrNull { it.id == clean } ?: AUTO
            }
        }
    }

    enum class SeasonalTheme(
        val id: String,
        private val titleRu: String,
        private val titleEn: String,
        val emoji: String
    ) {
        NONE("none", "Без украшений", "No decorations", ""),
        WINTER("winter", "Зима", "Winter", "❄️"),
        SPRING("spring", "Весна", "Spring", "🌸"),
        SUMMER("summer", "Лето", "Summer", "☀️"),
        AUTUMN("autumn", "Осень", "Autumn", "🍂"),
        NEW_YEAR("new_year", "Новый год", "New Year", "🎄"),
        TELEGRAM_BDAY("telegram_bday", "День рождения Telegram", "Telegram Birthday", "✈️"),
        BALGRAM_BDAY("balgram_bday", "День рождения balGram Pure", "balGram Pure Birthday", "🎂"),
        HALLOWEEN("halloween", "Хэллоуин", "Halloween", "🎃");

        val title: String get() = BalgramLocale.tr(titleRu, titleEn)

        val displayTitle: String
            get() = if (emoji.isNotEmpty()) "$emoji $title" else title

        companion object {
            @JvmStatic
            val SELECTABLE_THEMES: List<SeasonalTheme> = listOf(
                WINTER,
                SPRING,
                SUMMER,
                AUTUMN,
                NEW_YEAR,
                BALGRAM_BDAY,
                TELEGRAM_BDAY,
                HALLOWEEN
            )

            @JvmStatic
            fun fromId(raw: String?): SeasonalTheme {
                val clean = raw?.trim()?.lowercase(Locale.ROOT).orEmpty()
                return entries.firstOrNull { it.id == clean } ?: NONE
            }
        }
    }

    data class SeasonalState(
        val mode: SeasonalMode,
        val theme: SeasonalTheme,
        val resolvedTheme: SeasonalTheme,
        val updatedBy: String = "",
        val fromServer: Boolean = false
    ) {
        val modeDisplayText: String
            get() = when (mode) {
                SeasonalMode.AUTO -> BalgramLocale.tr("Авто по датам", "Auto by date")
                SeasonalMode.OFF -> BalgramLocale.tr("Выключено глобально", "Globally off")
                SeasonalMode.MANUAL -> BalgramLocale.trFmt(
                    "Вручную: %s",
                    "Manual: %s",
                    theme.displayTitle
                )
            }
    }

    fun interface Listener {
        fun onSeasonalStateChanged()
    }

    private val disabledState = SeasonalState(
        mode = SeasonalMode.OFF,
        theme = SeasonalTheme.NONE,
        resolvedTheme = SeasonalTheme.NONE,
        fromServer = false
    )

    @JvmStatic
    @JvmOverloads
    fun init(context: Context? = null) = Unit

    @JvmStatic
    fun addListener(listener: Listener) = Unit

    @JvmStatic
    fun removeListener(listener: Listener) = Unit

    @JvmStatic
    fun notifyUiStateChanged() = Unit

    @JvmStatic
    fun onAppResumed() = Unit

    @JvmStatic
    fun onAppPaused() = Unit

    @JvmStatic
    fun isAppResumed(): Boolean = false

    @JvmStatic
    @JvmOverloads
    fun resolveLocalThemeByDate(now: Calendar = Calendar.getInstance()): SeasonalTheme = SeasonalTheme.NONE

    @JvmStatic
    fun getCachedState(): SeasonalState = disabledState

    @JvmStatic
    fun isSystemAnimationsDisabled(): Boolean = true

    @JvmStatic
    @JvmOverloads
    fun isLowPerformanceMode(context: Context? = null): Boolean = true

    @JvmStatic
    fun shouldRenderDecorations(): Boolean = false

    @JvmStatic
    fun getRenderTheme(): SeasonalTheme = SeasonalTheme.NONE

    @JvmStatic
    fun shouldSuppressTelegramHoliday(): Boolean = false

    @JvmStatic
    @JvmOverloads
    fun syncIfNeeded(context: Context? = null, force: Boolean = false) = Unit

    @JvmStatic
    fun fetchAdminSeasonalState(
        context: Context,
        onComplete: (ok: Boolean, state: SeasonalState, httpCode: Int, error: String) -> Unit
    ) {
        onComplete(false, disabledState, 501, "Seasonal decorations are unavailable in Lite builds")
    }

    @JvmStatic
    fun updateAdminSeasonalConfig(
        context: Context,
        mode: SeasonalMode,
        theme: SeasonalTheme,
        onComplete: (ok: Boolean, state: SeasonalState, httpCode: Int, error: String) -> Unit
    ) {
        onComplete(false, disabledState, 501, "Seasonal decorations are unavailable in Lite builds")
    }
}
