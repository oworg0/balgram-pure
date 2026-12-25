package com.balgram.pure.network

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.balgram.pure.config.BalgramConfig
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.SharedConfig
import org.telegram.messenger.UserConfig
import org.telegram.tgnet.ConnectionsManager
import org.telegram.utils.proxy.ProxySettings
import java.util.concurrent.CopyOnWriteArraySet

/**
 * High-level lifecycle manager for TgWsProxy.
 * Coordinates engine start/stop, network monitoring, VPN/Wi-Fi/Mobile auto-disable rules,
 * and minimal non-invasive routing hooks into Telegram's ConnectionsManager.
 *
 * When BalgramConfig.isTgWsEnabled() is false, Telegram's networking stack runs 100% stock.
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

    private const val TAG = "TgWsManager"
    private val mainHandler = Handler(Looper.getMainLooper())
    private val statusListeners = CopyOnWriteArraySet<StatusListener>()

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
            reconcile(forceApplyToTelegram = true)
        } else {
            pauseReason = if (BalgramConfig.isTgWsEnabled()) PauseReason.NONE else PauseReason.USER_DISABLED
            notifyStatusChanged()
        }
    }

    @JvmStatic
    fun onSettingsChanged(restartEngine: Boolean = true) {
        if (!initialized) {
            ApplicationLoader.applicationContext?.let { init(it) }
        }
        if (restartEngine) {
            TgWsProxyEngine.stopPool()
        }
        reconcile(forceApplyToTelegram = true, forceRestart = restartEngine)
    }

    @JvmStatic
    fun onTelegramProxyChanged() {
        // If user manually deleted or changed stock Telegram proxy while TgWsProxy is off, do nothing.
        if (!BalgramConfig.isTgWsEnabled()) return
        notifyStatusChanged()
    }

    /**
     * Called from ConnectionsManager.init() for each account.
     * Returns true if TgWsProxy is actively routing traffic for this account.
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
     * Returns true if TgWsProxy currently overrides Telegram's stock proxy settings.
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
            return "Выключен"
        }
        return when (pauseReason) {
            PauseReason.VPN -> "Пауза (активен системный VPN)"
            PauseReason.WIFI -> "Пауза (подключён Wi-Fi)"
            PauseReason.MOBILE -> "Пауза (мобильная сеть)"
            PauseReason.USER_DISABLED -> "Выключен"
            PauseReason.NONE -> {
                val snap = TgWsProxyEngine.getSnapshot()
                when (snap.state) {
                    TgWsProxyEngine.State.RUNNING -> "Работает • ${snap.boundIp}:${snap.boundPort}"
                    TgWsProxyEngine.State.STARTING -> "Запуск..."
                    TgWsProxyEngine.State.ERROR -> "Ошибка: ${snap.lastError.ifEmpty { "порт занят" }}"
                    TgWsProxyEngine.State.STOPPED -> "Остановлен"
                }
            }
        }
    }

    private fun handleNetworkChange(snapshot: TgWsProxyNetworkMonitor.NetworkSnapshot) {
        if (!BalgramConfig.isTgWsEnabled()) return
        val shouldPause = computePauseReason(snapshot)
        if (shouldPause != PauseReason.NONE) {
            TgWsProxyLogger.i(TAG, "Auto-pause triggered: $shouldPause (${snapshot.describe()})")
            reconcile(forceApplyToTelegram = true)
        } else if (pauseReason != PauseReason.NONE && BalgramConfig.isTgWsRestoreOnNetChange()) {
            TgWsProxyLogger.i(TAG, "Network restored -> resuming TgWsProxy (${snapshot.describe()})")
            reconcile(forceApplyToTelegram = true)
        } else if (TgWsProxyEngine.isRunning()) {
            // Network switched (e.g. Wi-Fi <-> Mobile): drop warm pool so new route applies immediately.
            TgWsProxyEngine.stopPool()
            notifyStatusChanged()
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

    private fun reconcile(forceApplyToTelegram: Boolean, forceRestart: Boolean = false) {
        if (!BalgramConfig.isTgWsEnabled()) {
            val wasActive = engineActiveForTelegram || TgWsProxyEngine.isRunning()
            engineActiveForTelegram = false
            pauseReason = PauseReason.USER_DISABLED
            TgWsProxyEngine.stop()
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
        val started = TgWsProxyEngine.start(ip, port)
        if (started) {
            engineActiveForTelegram = true
            if (forceApplyToTelegram) {
                applyLocalProxyToAllAccounts(ip, TgWsProxyEngine.getBoundPort())
            }
        } else {
            val wasActive = engineActiveForTelegram
            engineActiveForTelegram = false
            if (wasActive && forceApplyToTelegram) {
                restoreTelegramStockProxy()
            }
        }
        notifyStatusChanged()
    }

    private fun applyLocalProxyToAllAccounts(ip: String, port: Int) {
        for (a in 0 until UserConfig.MAX_ACCOUNT_COUNT) {
            try {
                ConnectionsManager.native_setProxySettings(a, ip, port, "", "", "")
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
