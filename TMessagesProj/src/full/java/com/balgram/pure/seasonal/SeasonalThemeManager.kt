package com.balgram.pure.seasonal

import android.animation.ValueAnimator
import android.content.Context
import android.os.Build
import android.os.PowerManager
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.config.BalgramConfig.DesignStyle
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.relay.BalgramRelayConfig
import com.balgram.pure.relay.DevAdminAuth
import org.json.JSONObject
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.LiteMode
import org.telegram.messenger.SharedConfig
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.CopyOnWriteArraySet
import java.util.concurrent.Executors

/**
 * Syncs, caches, and resolves seasonal/holiday decoration themes for balGram Pure.
 * Contract matches `F:\balgram-relay\lib\seasonal.js`, `api\seasonal.js`, and `api\admin.js`.
 */
object SeasonalThemeManager {

    const val SYNC_INTERVAL_MS = 30L * 60L * 1000L
    private const val OFFLINE_RETRY_BACKOFF_MS = 2L * 60L * 1000L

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

    private val listeners = CopyOnWriteArraySet<Listener>()
    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "balgram-seasonal").apply { isDaemon = true }
    }

    @Volatile
    private var initialized = false

    @Volatile
    private var appResumed = true

    @Volatile
    private var syncInFlight = false

    @Volatile
    private var lastAttemptMs = 0L

    private val configListener = BalgramConfig.Listener { key ->
        if (key == BalgramConfig.KEY_SEASONAL_DECORATIONS_ENABLED ||
            key == BalgramConfig.KEY_SEASONAL_RESOLVED_THEME ||
            key == BalgramConfig.KEY_DESIGN_STYLE ||
            key == BalgramConfig.KEY_PURE_THEME_MODE ||
            key == BalgramConfig.KEY_ANIM_SPEED_PERCENT
        ) {
            notifyListeners()
        }
    }

    @JvmStatic
    fun init(context: Context? = null) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            if (context != null) {
                BalgramConfig.init(context.applicationContext)
            } else {
                BalgramConfig.ensureInitialized()
            }
            if (!BalgramConfig.isInitialized()) return
            BalgramConfig.addListener(configListener)
            initialized = true
        }
    }

    @JvmStatic
    fun addListener(listener: Listener) {
        init()
        listeners.add(listener)
    }

    @JvmStatic
    fun removeListener(listener: Listener) {
        listeners.remove(listener)
    }

    @JvmStatic
    fun notifyUiStateChanged() {
        notifyListeners()
    }

    private fun notifyListeners() {
        AndroidUtilities.runOnUIThread {
            for (listener in listeners) {
                listener.onSeasonalStateChanged()
            }
        }
    }

    @JvmStatic
    fun onAppResumed() {
        init()
        val changed = !appResumed
        appResumed = true
        syncIfNeeded(force = false)
        if (changed) {
            notifyListeners()
        }
    }

    @JvmStatic
    fun onAppPaused() {
        if (!appResumed) return
        appResumed = false
        notifyListeners()
    }

    @JvmStatic
    fun isAppResumed(): Boolean = appResumed

    /**
     * Local date-based fallback matching `F:\balgram-relay\lib\seasonal.js`:
     * - Dec 20–21 -> balgram_bday
     * - Dec 25 – Jan 10 -> new_year
     * - Aug 14 -> telegram_bday
     * - Oct 30 – Nov 1 -> halloween
     * - Otherwise regular meteorological season
     */
    @JvmStatic
    fun resolveLocalThemeByDate(now: Calendar = Calendar.getInstance()): SeasonalTheme {
        val month = now.get(Calendar.MONTH) + 1 // 1..12
        val day = now.get(Calendar.DAY_OF_MONTH) // 1..31

        if (month == 12 && (day == 20 || day == 21)) {
            return SeasonalTheme.BALGRAM_BDAY
        }
        if ((month == 12 && day >= 25) || (month == 1 && day <= 10)) {
            return SeasonalTheme.NEW_YEAR
        }
        if (month == 8 && day == 14) {
            return SeasonalTheme.TELEGRAM_BDAY
        }
        if ((month == 10 && day >= 30) || (month == 11 && day == 1)) {
            return SeasonalTheme.HALLOWEEN
        }
        return when (month) {
            12, 1, 2 -> SeasonalTheme.WINTER
            3, 4, 5 -> SeasonalTheme.SPRING
            6, 7, 8 -> SeasonalTheme.SUMMER
            else -> SeasonalTheme.AUTUMN
        }
    }

    @JvmStatic
    fun getCachedState(): SeasonalState {
        init()
        if (!BalgramConfig.isInitialized() || !BalgramConfig.hasSeasonalCache()) {
            val local = resolveLocalThemeByDate()
            return SeasonalState(SeasonalMode.AUTO, SeasonalTheme.NONE, local, fromServer = false)
        }
        val mode = SeasonalMode.fromId(BalgramConfig.getSeasonalMode())
        val theme = SeasonalTheme.fromId(BalgramConfig.getSeasonalTheme())
        val cachedResolvedRaw = BalgramConfig.getSeasonalResolvedTheme()
        val lastSyncMs = BalgramConfig.getSeasonalLastSyncMs()
        val cacheFresh = lastSyncMs > 0L && (System.currentTimeMillis() - lastSyncMs) < SYNC_INTERVAL_MS

        val resolved = when (mode) {
            SeasonalMode.OFF -> SeasonalTheme.NONE
            SeasonalMode.MANUAL -> theme
            SeasonalMode.AUTO -> {
                if (cacheFresh && cachedResolvedRaw.isNotBlank()) {
                    SeasonalTheme.fromId(cachedResolvedRaw)
                } else {
                    resolveLocalThemeByDate()
                }
            }
        }
        return SeasonalState(mode, theme, resolved, fromServer = lastSyncMs > 0L)
    }

    @JvmStatic
    fun isSystemAnimationsDisabled(): Boolean {
        if (!SharedConfig.animationsEnabled()) return true
        if (BalgramConfig.isInitialized() && BalgramConfig.getAnimSpeedPercent() == 0) return true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                if (!ValueAnimator.areAnimatorsEnabled()) return true
            } catch (_: Throwable) {
            }
        }
        return false
    }

    @JvmStatic
    fun isLowPerformanceMode(context: Context? = null): Boolean {
        try {
            val perf = SharedConfig.getDevicePerformanceClass()
            if (perf == SharedConfig.PERFORMANCE_CLASS_LOW || perf == SharedConfig.PERFORMANCE_CLASS_AVERAGE) {
                return true
            }
        } catch (_: Throwable) {
        }
        try {
            if (LiteMode.isPowerSaverApplied()) {
                return true
            }
        } catch (_: Throwable) {
        }
        try {
            val ctx = context ?: ApplicationLoader.applicationContext
            val pm = ctx?.getSystemService(Context.POWER_SERVICE) as? PowerManager
            if (pm != null && pm.isPowerSaveMode) {
                return true
            }
        } catch (_: Throwable) {
        }
        return false
    }

    /**
     * Global rendering gate:
     * - OFF if user turned off `seasonal_decorations_enabled`
     * - OFF if Classic Design is active (keeps stock Telegram 100% untouched, incl. Classic + SYSTEM)
     * - OFF if interface animations are disabled in Telegram / system / balGram Pure
     */
    @JvmStatic
    fun shouldRenderDecorations(): Boolean {
        init()
        if (BalgramConfig.isInitialized()) {
            if (!BalgramConfig.isSeasonalDecorationsEnabled()) return false
            if (BalgramConfig.getDesignStyle() == DesignStyle.CLASSIC) return false
        } else {
            return false
        }
        if (isSystemAnimationsDisabled()) return false
        return true
    }

    @JvmStatic
    fun getRenderTheme(): SeasonalTheme {
        if (!shouldRenderDecorations()) return SeasonalTheme.NONE
        return getCachedState().resolvedTheme
    }

    /**
     * Suppresses stock Telegram's built-in holiday events (Santa hat, event snow)
     * whenever balGram Pure (non-Classic) has seasonal decorations disabled OR
     * resolves to a theme other than `new_year`.
     */
    @JvmStatic
    fun shouldSuppressTelegramHoliday(): Boolean {
        if (!BalgramConfig.isInitialized()) return false
        if (BalgramConfig.getDesignStyle() == DesignStyle.CLASSIC) return false
        if (!BalgramConfig.isSeasonalDecorationsEnabled()) return true
        return getCachedState().resolvedTheme != SeasonalTheme.NEW_YEAR
    }

    @JvmStatic
    @JvmOverloads
    fun syncIfNeeded(context: Context? = null, force: Boolean = false) {
        init(context)
        if (!BalgramConfig.isInitialized()) return
        val now = System.currentTimeMillis()
        val lastSync = BalgramConfig.getSeasonalLastSyncMs()
        if (!force) {
            if (lastSync > 0L && now - lastSync < SYNC_INTERVAL_MS) return
            if (lastAttemptMs > 0L && now - lastAttemptMs < OFFLINE_RETRY_BACKOFF_MS) return
        }
        if (syncInFlight) return
        syncInFlight = true
        lastAttemptMs = now

        executor.execute {
            try {
                val resp = BalgramRelayConfig.get("/api/seasonal", timeoutMs = 10_000)
                if (resp.ok && resp.json != null) {
                    applyServerPayload(resp.json)
                } else {
                    // Offline fallback: if cached mode is auto or cache is absent, resolve locally by date.
                    notifyListeners()
                }
            } catch (_: Throwable) {
                notifyListeners()
            } finally {
                syncInFlight = false
            }
        }
    }

    private fun applyServerPayload(json: JSONObject): SeasonalState {
        val mode = SeasonalMode.fromId(json.optString("mode", "auto"))
        val theme = SeasonalTheme.fromId(json.optString("theme", "none"))
        val resolvedRaw = json.optString("resolved_theme", "")
        val resolved = when {
            resolvedRaw.isNotBlank() -> SeasonalTheme.fromId(resolvedRaw)
            mode == SeasonalMode.OFF -> SeasonalTheme.NONE
            mode == SeasonalMode.MANUAL -> theme
            else -> resolveLocalThemeByDate()
        }
        val updatedBy = if (json.has("updated_by") && !json.isNull("updated_by")) {
            json.optString("updated_by", "").trim()
        } else {
            ""
        }
        val now = System.currentTimeMillis()
        BalgramConfig.setSeasonalCache(mode.id, theme.id, resolved.id, now)
        val state = SeasonalState(mode, theme, resolved, updatedBy = updatedBy, fromServer = true)
        notifyListeners()
        return state
    }

    @JvmStatic
    fun fetchAdminSeasonalState(
        context: Context,
        onComplete: (ok: Boolean, state: SeasonalState, httpCode: Int, error: String) -> Unit
    ) {
        init(context)
        val appCtx = context.applicationContext
        val token = DevAdminAuth.getToken(appCtx)
        val headers = DevAdminAuth.adminHeaders(appCtx)
        if (token.isEmpty()) {
            val cached = getCachedState()
            AndroidUtilities.runOnUIThread {
                onComplete(false, cached, 401, "Not authorized")
            }
            return
        }
        executor.execute {
            val resp = BalgramRelayConfig.get(
                "/api/admin/seasonal",
                bearerToken = token,
                extraHeaders = headers,
                timeoutMs = 12_000
            )
            if (resp.ok && resp.json != null) {
                val state = applyServerPayload(resp.json)
                AndroidUtilities.runOnUIThread {
                    onComplete(true, state, resp.httpCode, "")
                }
            } else {
                val cached = getCachedState()
                AndroidUtilities.runOnUIThread {
                    onComplete(false, cached, resp.httpCode, resp.error.ifBlank { "HTTP ${resp.httpCode}" })
                }
            }
        }
    }

    @JvmStatic
    fun updateAdminSeasonalConfig(
        context: Context,
        mode: SeasonalMode,
        theme: SeasonalTheme,
        onComplete: (ok: Boolean, state: SeasonalState, httpCode: Int, error: String) -> Unit
    ) {
        init(context)
        val appCtx = context.applicationContext
        val token = DevAdminAuth.getToken(appCtx)
        val deviceId = DevAdminAuth.getDeviceId(appCtx)
        val headers = DevAdminAuth.adminHeaders(appCtx)
        if (token.isEmpty()) {
            val cached = getCachedState()
            AndroidUtilities.runOnUIThread {
                onComplete(false, cached, 401, "Not authorized")
            }
            return
        }
        executor.execute {
            val payload = JSONObject().apply {
                put("mode", mode.id)
                put("device_id", deviceId)
                when (mode) {
                    SeasonalMode.MANUAL -> put("theme", theme.id)
                    SeasonalMode.OFF -> put("theme", SeasonalTheme.NONE.id)
                    SeasonalMode.AUTO -> put("theme", SeasonalTheme.NONE.id)
                }
            }
            val resp = BalgramRelayConfig.post(
                "/api/admin/seasonal",
                payload,
                bearerToken = token,
                extraHeaders = headers,
                timeoutMs = 12_000
            )
            if (resp.ok && resp.json != null) {
                val state = applyServerPayload(resp.json)
                AndroidUtilities.runOnUIThread {
                    onComplete(true, state, resp.httpCode, "")
                }
            } else {
                val cached = getCachedState()
                AndroidUtilities.runOnUIThread {
                    onComplete(false, cached, resp.httpCode, resp.error.ifBlank { "HTTP ${resp.httpCode}" })
                }
            }
        }
    }
}
