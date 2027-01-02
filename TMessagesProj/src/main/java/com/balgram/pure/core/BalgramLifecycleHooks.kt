package com.balgram.pure.core

import android.content.Context
import android.os.StrictMode
import com.balgram.pure.about.BalgramUpdateChecker
import com.balgram.pure.analytics.BalgramAnalyticsManager
import com.balgram.pure.badges.BalgramBadgeManager
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.crash.BalgramCrashHandler
import com.balgram.pure.data.ayu.AyuGhostManager
import com.balgram.pure.data.ayu.AyuMessageManager
import com.balgram.pure.data.gid.GidScamBaseManager
import com.balgram.pure.data.pins.LocalPinsManager
import com.balgram.pure.icons.BalgramIconPackManager
import com.balgram.pure.network.TgWsProxyManager
import com.balgram.pure.relay.BalgramBanManager
import com.balgram.pure.seasonal.SeasonalThemeManager
import com.balgram.pure.tier.BalgramTierBootstrap
import com.balgram.pure.ui.BalgramBanOverlayController
import com.balgram.pure.ui.fonts.PureFontManager
import com.balgram.pure.ui.theme.PureThemeManager
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.BuildConfig
import org.telegram.messenger.Utilities
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Centralized single-line lifecycle hook targets invoked from upstream `org.telegram.*` classes.
 */
object BalgramLifecycleHooks {

    private val deferredInitStarted = AtomicBoolean(false)
    private val strictModeInstalled = AtomicBoolean(false)
    private const val DEFERRED_INIT_DELAY_MS = 1500L

    /**
     * Enables StrictMode strictly in DEBUG builds without impacting release builds.
     * Uses log-only penalties so OEM quirks never crash debug sessions.
     */
    @JvmStatic
    fun maybeEnableStrictMode() {
        if (!BuildConfig.DEBUG) return
        if (!strictModeInstalled.compareAndSet(false, true)) return
        StrictMode.setThreadPolicy(
            StrictMode.ThreadPolicy.Builder()
                .detectDiskReads()
                .detectDiskWrites()
                .detectNetwork()
                .penaltyLog()
                .build()
        )
        StrictMode.setVmPolicy(
            StrictMode.VmPolicy.Builder()
                .detectLeakedSqlLiteObjects()
                .detectLeakedClosableObjects()
                .detectActivityLeaks()
                .penaltyLog()
                .build()
        )
    }

    /**
     * Early initialization called from `ApplicationLoader.onCreate()` before native libs load.
     */
    @JvmStatic
    fun initEarly(context: Context) {
        val appCtx = context.applicationContext ?: context
        maybeEnableStrictMode()
        BalgramConfig.init(appCtx)
        BalgramTierBootstrap.registerModules()
        BalgramCrashHandler.install(appCtx)
        TgWsProxyManager.init(appCtx)
        Utilities.globalQueue.postRunnable {
            BalgramCrashHandler.sendPendingCrashLogAsync(appCtx)
            BalgramAnalyticsManager.scheduleAndCheckDailyStats(
                appCtx,
                BalgramAnalyticsManager.SOURCE_LAUNCH
            )
        }
    }

    /**
     * Post-native initialization called from `ApplicationLoader.postInitApplication()`.
     * STRICTLY call AFTER `NativeLoader.initNativeLibs()` so `PureThemeManager.init()`
     * never triggers JNI/native calls prematurely (preserves commit 10f2a97).
     *
     * Heavy non-critical managers (seasonal, icon packs, GiD scam base, badges) are
     * deferred lazily off the critical startup path.
     */
    @JvmStatic
    fun initPostNative(context: Context) {
        val appCtx = context.applicationContext ?: context
        AyuMessageManager.init(appCtx)
        LocalPinsManager.init(appCtx)
        PureThemeManager.init()
        PureFontManager.init(appCtx)
        AndroidUtilities.runOnUIThread(
            { ensureDeferredManagersInitialized(appCtx) },
            DEFERRED_INIT_DELAY_MS
        )
    }

    /**
     * Idempotent lazy initializer for heavy non-critical managers.
     * Safe to trigger early from feature entry points or on first resume.
     */
    @JvmStatic
    fun ensureDeferredManagersInitialized(context: Context) {
        if (!deferredInitStarted.compareAndSet(false, true)) return
        val appCtx = context.applicationContext ?: context
        Utilities.globalQueue.postRunnable {
            SeasonalThemeManager.init(appCtx)
            BalgramIconPackManager.init(appCtx)
            GidScamBaseManager.init(appCtx)
            BalgramBadgeManager.init(appCtx)
        }
    }

    @JvmStatic
    fun onActivityResumed(context: Context, currentAccount: Int) {
        ensureDeferredManagersInitialized(context)
        GidScamBaseManager.scheduleAutoUpdateOnLaunch()
        BalgramBadgeManager.scheduleAutoRefreshOnLaunch()
        BalgramAnalyticsManager.scheduleAndCheckDailyStats(context, BalgramAnalyticsManager.SOURCE_RESUME)
        BalgramUpdateChecker.checkOnLaunchIfNeeded(context)
        SeasonalThemeManager.onAppResumed()
        BalgramBanManager.checkCurrentAccountAsync(context, false)
        BalgramBanOverlayController.refresh()
        AyuGhostManager.onResume(currentAccount)
    }
}
