package com.balgram.pure.network

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.i18n.BalgramLocale
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.NotificationCenter
import org.telegram.messenger.UserConfig
import org.telegram.tgnet.ConnectionsManager
import org.telegram.utils.proxy.ProxySettings
import java.util.concurrent.CopyOnWriteArraySet
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

/**
 * High-level lifecycle manager for the built-in proxy bypass ("Обход блокировок").
 * Runs all socket bind/teardown off the main thread, keeps a lightweight foreground service
 * alive on Android 14–16, handles Wi-Fi/LTE switches cleanly, and notifies Telegram immediately.
 */
object TgWsProxyManager {
    enum class PauseReason {
        NONE,
        VPN,
        WIFI,
        MOBILE,
        USER_DISABLED
    }

    fun interface StatusListener {
        fun onStatusChanged()
    }

    private const val TAG = "ProxyManager"
    private val mainHandler = Handler(Looper.getMainLooper())
    private val managerExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "balgram-proxy-mgr").apply { isDaemon = true }
    }
    private val statusListeners = CopyOnWriteArraySet<StatusListener>()
    private val reconcileSeq = AtomicInteger(0)

    @Volatile
    private var initialized = false

    @Volatile
    private var pauseReason: PauseReason = PauseReason.USER_DISABLED

    @Volatile
    private var engineActiveForTelegram = false

    private val networkListener = TgWsProxyNetworkMonitor.Listener { snapshot ->
        handleNetworkChange(snapshot)
    }

    @JvmStatic
    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            initialized = true
            TgWsProxyLogger.init(context)
            TgWsProxyNetworkMonitor.init(context)
            TgWsProxyNetworkMonitor.addListener(networkListener)
        }
    }

    @JvmStatic
    fun onAppStart() {
        val ctx = ApplicationLoader.applicationContext ?: return
        init(ctx)
        if (!BalgramConfig.isInitialized()) {
            BalgramConfig.init(ctx)
        }
        if (BalgramConfig.isTgWsEnabled() && BalgramConfig.isTgWsAutoStart()) {
            scheduleReconcile(forceApplyToTelegram = true, forceRestart = false)
        } else {
            pauseReason = if (BalgramConfig.isTgWsEnabled()) PauseReason.NONE else PauseReason.USER_DISABLED
            notifyStatusChanged()
        }
    }

    @JvmStatic
    fun toggle(): Boolean {
        val next = !BalgramConfig.isTgWsEnabled()
        BalgramConfig.setTgWsEnabled(next)
        onSettingsChanged(restartEngine = true)
        return next
    }

    @JvmStatic
    fun onSettingsChanged(restartEngine: Boolean = true) {
        if (!initialized) {
            ApplicationLoader.applicationContext?.let { init(it) }
        }
        scheduleReconcile(forceApplyToTelegram = true, forceRestart = restartEngine)
    }

    @JvmStatic
    fun onTelegramProxyChanged() {
        if (!BalgramConfig.isTgWsEnabled()) return
        notifyStatusChanged()
    }

    /**
     * Called from ConnectionsManager.init() for each account.
     * Returns true if the built-in proxy is actively routing traffic for this account.
     */
    @JvmStatic
    fun applyProxyIfActive(currentAccount: Int): Boolean {
        if (!BalgramConfig.isTgWsEnabled() || !engineActiveForTelegram) {
            return false
        }
        val ip = TgWsProxyEngine.getBoundIp()
        val port = TgWsProxyEngine.getBoundPort()
        if (ip.isEmpty() || port <= 0) {
            return false
        }
        ConnectionsManager.native_setProxySettings(currentAccount, ip, port, "", "", "")
        return true
    }

    /**
     * Returns true if the built-in proxy currently overrides Telegram's stock proxy settings.
     */
    @JvmStatic
    fun isActivelyRouting(): Boolean =
        BalgramConfig.isTgWsEnabled() && engineActiveForTelegram && TgWsProxyEngine.isRunning()

    @JvmStatic
    fun getPauseReason(): PauseReason = pauseReason

    @JvmStatic
    fun addStatusListener(listener: StatusListener) {
        statusListeners.add(listener)
    }

    @JvmStatic
    fun removeStatusListener(listener: StatusListener) {
        statusListeners.remove(listener)
    }

    @JvmStatic
    fun getStatusSummary(): String {
        if (!BalgramConfig.isTgWsEnabled()) {
            return BalgramLocale.tr("Выключен", "Disabled")
        }
        return when (pauseReason) {
            PauseReason.VPN -> BalgramLocale.tr("Пауза (активен системный VPN)", "Paused (system VPN active)")
            PauseReason.WIFI -> BalgramLocale.tr("Пауза (подключён Wi-Fi)", "Paused (Wi-Fi connected)")
            PauseReason.MOBILE -> BalgramLocale.tr("Пауза (мобильная сеть)", "Paused (mobile network)")
            PauseReason.USER_DISABLED -> BalgramLocale.tr("Выключен", "Disabled")
            PauseReason.NONE -> {
                val snap = TgWsProxyEngine.getSnapshot()
                when (snap.state) {
                    TgWsProxyEngine.State.RUNNING -> {
                        val ms = BalgramLocale.tr("мс", "ms")
                        val ping = if (snap.lastLatencyMs > 0) " • ${snap.lastLatencyMs} $ms" else ""
                        if (snap.failedAttempts >= 2 && snap.lastError.isNotEmpty()) {
                            "${BalgramLocale.tr("Сбой", "Failure")}: ${snap.lastError}"
                        } else {
                            "${BalgramLocale.tr("Работает", "Running")} • ${snap.boundIp}:${snap.boundPort}$ping"
                        }
                    }
                    TgWsProxyEngine.State.STARTING -> BalgramLocale.tr("Подключение…", "Connecting…")
                    TgWsProxyEngine.State.ERROR -> {
                        val reason = snap.lastError.ifEmpty { BalgramLocale.tr("порт занят", "port in use") }
                        "${BalgramLocale.tr("Ошибка", "Error")}: $reason"
                    }
                    TgWsProxyEngine.State.STOPPED -> BalgramLocale.tr("Остановлен", "Stopped")
                }
            }
        }
    }

    private fun handleNetworkChange(snapshot: TgWsProxyNetworkMonitor.NetworkSnapshot) {
        if (!BalgramConfig.isTgWsEnabled()) return
        val shouldPause = computePauseReason(snapshot)
        if (shouldPause != PauseReason.NONE) {
            TgWsProxyLogger.i(TAG, "Auto-pause triggered: $shouldPause (${snapshot.describe()})")
            scheduleReconcile(forceApplyToTelegram = true, forceRestart = false)
        } else if (pauseReason != PauseReason.NONE && BalgramConfig.isTgWsRestoreOnNetChange()) {
            TgWsProxyLogger.i(TAG, "Network restored -> resuming proxy (${snapshot.describe()})")
            scheduleReconcile(forceApplyToTelegram = true, forceRestart = false)
        } else {
            val seq = reconcileSeq.incrementAndGet()
            managerExecutor.execute {
                if (seq != reconcileSeq.get()) return@execute
                TgWsProxyEngine.onNetworkChanged()
                if (TgWsProxyEngine.isRunning()) {
                    val ip = TgWsProxyEngine.getBoundIp()
                    val port = TgWsProxyEngine.getBoundPort()
                    if (ip.isNotEmpty() && port > 0) {
                        applyLocalProxyToAllAccounts(ip, port, nudgeReconnect = true)
                    }
                    updateServiceNotification()
                } else if (BalgramConfig.isTgWsEnabled()) {
                    reconcileInternal(forceApplyToTelegram = true, forceRestart = false, seq = seq)
                }
                notifyStatusChanged()
            }
        }
    }

    private fun computePauseReason(snapshot: TgWsProxyNetworkMonitor.NetworkSnapshot): PauseReason {
        if (BalgramConfig.isTgWsDisableOnVpn() && snapshot.isVpn) {
            return PauseReason.VPN
        }
        if (BalgramConfig.isTgWsDisableOnWifi() && snapshot.isWifi && !snapshot.isMobile) {
            return PauseReason.WIFI
        }
        if (BalgramConfig.isTgWsDisableOnMobile() && snapshot.isMobile && !snapshot.isWifi) {
            return PauseReason.MOBILE
        }
        return PauseReason.NONE
    }

    private fun scheduleReconcile(forceApplyToTelegram: Boolean, forceRestart: Boolean) {
        val seq = reconcileSeq.incrementAndGet()
        // Immediate optimistic status update on UI thread so toggle feels instant.
        if (!BalgramConfig.isTgWsEnabled()) {
            pauseReason = PauseReason.USER_DISABLED
        }
        notifyStatusChanged()
        managerExecutor.execute {
            reconcileInternal(forceApplyToTelegram, forceRestart, seq)
        }
    }

    private fun reconcileInternal(forceApplyToTelegram: Boolean, forceRestart: Boolean, seq: Int) {
        if (seq != reconcileSeq.get()) return
        val ctx = ApplicationLoader.applicationContext

        if (!BalgramConfig.isTgWsEnabled()) {
            val wasActive = engineActiveForTelegram || TgWsProxyEngine.isRunning()
            engineActiveForTelegram = false
            pauseReason = PauseReason.USER_DISABLED
            TgWsProxyEngine.stop()
            ctx?.let { BalgramProxyService.stop(it) }
            if (wasActive && forceApplyToTelegram) {
                restoreTelegramStockProxy()
            }
            notifyStatusChanged()
            return
        }

        val snapshot = TgWsProxyNetworkMonitor.getSnapshot()
        val reason = computePauseReason(snapshot)
        pauseReason = reason

        if (reason != PauseReason.NONE) {
            val wasActive = engineActiveForTelegram || TgWsProxyEngine.isRunning()
            engineActiveForTelegram = false
            TgWsProxyEngine.stop()
            ctx?.let { BalgramProxyService.stop(it) }
            if (wasActive && forceApplyToTelegram) {
                restoreTelegramStockProxy()
            }
            notifyStatusChanged()
            return
        }

        val ip = BalgramConfig.getTgWsLocalIp()
        val port = BalgramConfig.getTgWsLocalPort()
        if (forceRestart && TgWsProxyEngine.isRunning()) {
            TgWsProxyEngine.stop()
        }
        if (seq != reconcileSeq.get()) return
        val started = TgWsProxyEngine.start(ip, port)
        if (started) {
            engineActiveForTelegram = true
            val boundIp = TgWsProxyEngine.getBoundIp().ifEmpty { ip }
            val boundPort = TgWsProxyEngine.getBoundPort()
            if (forceApplyToTelegram && boundPort > 0) {
                applyLocalProxyToAllAccounts(boundIp, boundPort, nudgeReconnect = true)
            }
            ctx?.let { BalgramProxyService.startOrUpdate(it, getStatusSummary()) }
        } else {
            val wasActive = engineActiveForTelegram
            engineActiveForTelegram = false
            ctx?.let { BalgramProxyService.stop(it) }
            if (wasActive && forceApplyToTelegram) {
                restoreTelegramStockProxy()
            }
        }
        notifyStatusChanged()
    }

    private fun updateServiceNotification() {
        val ctx = ApplicationLoader.applicationContext ?: return
        if (BalgramConfig.isTgWsEnabled() && engineActiveForTelegram && TgWsProxyEngine.isRunning()) {
            BalgramProxyService.startOrUpdate(ctx, getStatusSummary())
        } else {
            BalgramProxyService.stop(ctx)
        }
    }

    private fun applyLocalProxyToAllAccounts(ip: String, port: Int, nudgeReconnect: Boolean) {
        for (a in 0 until UserConfig.MAX_ACCOUNT_COUNT) {
            try {
                ConnectionsManager.native_setProxySettings(a, ip, port, "", "", "")
                if (nudgeReconnect && UserConfig.getInstance(a).isClientActivated) {
                    ConnectionsManager.native_resumeNetwork(a, false)
                    ConnectionsManager.getInstance(a).checkConnection()
                }
            } catch (_: Throwable) {
            }
        }
        AndroidUtilities.runOnUIThread {
            try {
                NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.proxySettingsChanged)
            } catch (_: Throwable) {
            }
        }
    }

    private fun restoreTelegramStockProxy() {
        try {
            val ctx = ApplicationLoader.applicationContext ?: return
            val prefs = ctx.getSharedPreferences("mainconfig", Context.MODE_PRIVATE)
            val stockEnabled = prefs.getBoolean("proxy_enabled", false)
            val stockSettings = if (stockEnabled) ProxySettings.fromSharedPreferences(prefs) else null
            ConnectionsManager.setProxySettings(stockEnabled, stockSettings)
            for (a in 0 until UserConfig.MAX_ACCOUNT_COUNT) {
                try {
                    if (UserConfig.getInstance(a).isClientActivated) {
                        ConnectionsManager.native_resumeNetwork(a, false)
                        ConnectionsManager.getInstance(a).checkConnection()
                    }
                } catch (_: Throwable) {
                }
            }
            AndroidUtilities.runOnUIThread {
                try {
                    NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.proxySettingsChanged)
                } catch (_: Throwable) {
                }
            }
            TgWsProxyLogger.i(TAG, "Restored stock Telegram proxy state (enabled=$stockEnabled)")
        } catch (t: Throwable) {
            TgWsProxyLogger.e(TAG, "Failed to restore stock Telegram proxy", t)
        }
    }

    private fun notifyStatusChanged() {
        mainHandler.post {
            for (listener in statusListeners) {
                listener.onStatusChanged()
            }
        }
    }
}
