package com.balgram.pure.network

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.balgram.pure.config.BalgramConfig
import org.telegram.messenger.R
import org.telegram.ui.LaunchActivity

/**
 * Lightweight foreground service keeping the built-in proxy bypass alive on Android 14–16
 * with explicit dataSync type, low-priority persistent notification, and safe API 35 timeout handling.
 */
class BalgramProxyService : Service() {

    companion object {
        const val CHANNEL_ID = "balgram_proxy_status"
        const val NOTIFICATION_ID = 49108
        const val ACTION_START_OR_UPDATE = "com.balgram.pure.proxy.ACTION_START_OR_UPDATE"
        const val ACTION_STOP = "com.balgram.pure.proxy.ACTION_STOP"
        const val EXTRA_STATUS_TEXT = "status_text"

        @JvmStatic
        fun startOrUpdate(context: Context, statusText: String) {
            if (!BalgramConfig.isTgWsEnabled()) {
                stop(context)
                return
            }
            val intent = Intent(context, BalgramProxyService::class.java).apply {
                action = ACTION_START_OR_UPDATE
                putExtra(EXTRA_STATUS_TEXT, statusText)
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    ContextCompat.startForegroundService(context, intent)
                } else {
                    context.startService(intent)
                }
            } catch (t: Throwable) {
                // On Android 12–16, background FGS start may be denied; keep listener alive in-process.
                TgWsProxyLogger.w("ProxyService", "Foreground start skipped: ${t.javaClass.simpleName}")
            }
        }

        @JvmStatic
        fun stop(context: Context) {
            try {
                context.stopService(Intent(context, BalgramProxyService::class.java))
            } catch (_: Throwable) {
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        if (action == ACTION_STOP) {
            TgWsProxyLogger.i("ProxyService", "Stop requested from notification")
            BalgramConfig.setTgWsEnabled(false)
            TgWsProxyManager.onSettingsChanged(restartEngine = true)
            stopForegroundCompat()
            stopSelf()
            return START_NOT_STICKY
        }

        val statusText = intent?.getStringExtra(EXTRA_STATUS_TEXT)?.takeIf { it.isNotBlank() }
            ?: TgWsProxyManager.getStatusSummary()

        if (!promoteToForeground(statusText)) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        // Android 15+ (API 35) enforces dataSync foreground service timeouts.
        TgWsProxyLogger.w("ProxyService", "FGS timeout received (type=$fgsType), stopping foreground cleanly")
        stopForegroundCompat()
        stopSelf(startId)
    }

    override fun onDestroy() {
        stopForegroundCompat()
        super.onDestroy()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (nm.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            com.balgram.pure.i18n.BalgramLocale.tr("Обход блокировок", "Proxy bypass"),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = com.balgram.pure.i18n.BalgramLocale.tr(
                "Поддержание работы встроенного прокси в фоне",
                "Keeps the built-in proxy running in the background"
            )
            setShowBadge(false)
            enableLights(false)
            enableVibration(false)
            setSound(null, null)
        }
        nm.createNotificationChannel(channel)
    }

    private fun promoteToForeground(statusText: String): Boolean {
        val notification = buildNotification(statusText)
        return try {
            val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            } else {
                0
            }
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, type)
            true
        } catch (t: Throwable) {
            TgWsProxyLogger.w("ProxyService", "startForeground failed: ${t.javaClass.simpleName}: ${t.message ?: ""}")
            false
        }
    }

    private fun stopForegroundCompat() {
        try {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        } catch (_: Throwable) {
        }
    }

    private fun buildNotification(statusText: String): Notification {
        val piFlags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0

        val openIntent = Intent(this, LaunchActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(this, 10, openIntent, piFlags)

        val stopIntent = Intent(this, BalgramProxyService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(this, 11, stopIntent, piFlags)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.notification)
            .setContentTitle(
                com.balgram.pure.i18n.BalgramLocale.tr(
                    "balGram Pure • Обход блокировок",
                    "balGram Pure • Proxy bypass"
                )
            )
            .setContentText(statusText)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(openPendingIntent)
            .addAction(0, com.balgram.pure.i18n.BalgramLocale.tr("Отключить", "Disable"), stopPendingIntent)
            .build()
    }
}
