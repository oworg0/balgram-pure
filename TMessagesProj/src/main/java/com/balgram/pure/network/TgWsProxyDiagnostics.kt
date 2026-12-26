package com.balgram.pure.network

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.balgram.pure.config.BalgramConfig
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.Socket
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

/**
 * Connectivity diagnostics for TgWsProxy.
 * Tests local listener, direct Telegram DC TCP reachability, direct WSS,
 * Cloudflare WSS, and Cloudflare Worker URL (if configured).
 */
object TgWsProxyDiagnostics {
    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "balgram-ws-diag").apply { isDaemon = true }
    }
    private val mainHandler = Handler(Looper.getMainLooper())

    private val client = OkHttpClient.Builder()
        .proxy(Proxy.NO_PROXY)
        .connectTimeout(4, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS)
        .writeTimeout(4, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .retryOnConnectionFailure(false)
        .build()

    fun interface Callback {
        fun onReportReady(report: String)
    }

    @JvmStatic
    fun runCheck(callback: Callback) {
        executor.execute {
            val report = buildReport()
            TgWsProxyLogger.i("Diagnostics", "Check completed:\n$report")
            mainHandler.post { callback.onReportReady(report) }
        }
    }

    private fun buildReport(): String {
        val sb = StringBuilder()
        val net = TgWsProxyNetworkMonitor.getSnapshot()
        sb.appendLine("Статус встроенного прокси: ${TgWsProxyManager.getStatusSummary()}")
        sb.appendLine("Сеть: ${net.describe()}")
        sb.appendLine("Активный маршрут: ${TgWsProxyRoutes.activeRouteForNetwork(net).title}")
        sb.appendLine("Резервный маршрут: ${TgWsProxyRoutes.RouteMode.fromKey(BalgramConfig.getTgWsFallbackRoute()).title}")
        sb.appendLine()

        // 1. Local listener check
        val localIp = BalgramConfig.getTgWsLocalIp()
        val localPort = BalgramConfig.getTgWsLocalPort()
        sb.appendLine("1) Локальный порт $localIp:$localPort:")
        sb.appendLine("   " + testTcp(localIp, localPort, 1500))

        // 2. Direct Telegram DC TCP check
        sb.appendLine("2) Telegram DC2 напрямую (TCP 149.154.167.50:443):")
        sb.appendLine("   " + testTcp("149.154.167.50", 443, 3000))
        sb.appendLine("3) Telegram DC4 напрямую (TCP 149.154.175.50:443):")
        sb.appendLine("   " + testTcp("149.154.175.50", 443, 3000))

        // 3. Direct Telegram WSS check
        sb.appendLine("4) Telegram WSS напрямую (kws2.web.telegram.org):")
        sb.appendLine("   " + testWebSocket("https://kws2.web.telegram.org/apiws"))

        // 4. Cloudflare WSS check
        if (BalgramConfig.isTgWsCloudflareEnabled()) {
            val domain = TgWsProxyRoutes.cloudflareDomains(BalgramConfig.getTgWsCloudflareDomains()).firstOrNull()
            if (domain != null) {
                val url = "https://kws2.$domain/apiws"
                sb.appendLine("5) Cloudflare WSS ($domain):")
                sb.appendLine("   " + testWebSocket(url))
            }
        } else {
            sb.appendLine("5) Cloudflare WSS: выключен в настройках")
        }

        // 5. Cloudflare Worker check
        val workerUrl = BalgramConfig.getTgWsCfWorkerUrl()
        if (workerUrl.isNotEmpty()) {
            val built = TgWsProxyRoutes.buildWorkerWsUrl(
                workerUrl,
                BalgramConfig.getTgWsCfWorkerPath(),
                BalgramConfig.getTgWsCfWorkerSecret(),
                dc = 2,
                media = false,
                test = false
            )
            sb.appendLine("6) Cloudflare Worker:")
            if (built != null) {
                sb.appendLine("   " + testWebSocket(built))
            } else {
                sb.appendLine("   ❌ Некорректный URL Worker")
            }
        } else {
            sb.appendLine("6) Cloudflare Worker: не задан")
        }

        // 6. Pool & sessions snapshot
        val snap = TgWsProxyEngine.getSnapshot()
        sb.appendLine()
        sb.appendLine("Активные сессии: ${snap.activeSessions}")
        sb.appendLine("WS-пул (цель / idle / pending): ${BalgramConfig.getTgWsPoolSize()} / ${snap.poolIdle} / ${snap.poolPending}")
        if (snap.lastError.isNotEmpty()) {
            sb.appendLine("Последняя ошибка: ${snap.lastError}")
        }
        return sb.toString().trim()
    }

    private fun testTcp(host: String, port: Int, timeoutMs: Int): String {
        val start = SystemClock.elapsedRealtime()
        return try {
            Socket(Proxy.NO_PROXY).use { socket ->
                socket.connect(InetSocketAddress(host, port), timeoutMs)
            }
            val elapsed = SystemClock.elapsedRealtime() - start
            "✅ OK ($elapsed мс)"
        } catch (t: Throwable) {
            "❌ Ошибка: ${t.javaClass.simpleName}"
        }
    }

    private fun testWebSocket(url: String): String {
        val start = SystemClock.elapsedRealtime()
        val latch = CountDownLatch(1)
        val ok = AtomicBoolean(false)
        val detail = AtomicReference("Тайм-аут")
        val request = Request.Builder()
            .url(url)
            .header("Sec-WebSocket-Protocol", "binary")
            .build()
        val ws = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                ok.set(true)
                detail.set("HTTP ${response.code}")
                webSocket.close(1000, "diag")
                latch.countDown()
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                val parts = ArrayList<String>()
                if (response != null) {
                    val codeMsg = "HTTP ${response.code}${if (response.message.isNotEmpty()) " ${response.message}" else ""}"
                    parts.add(codeMsg)
                    response.header("Server")?.takeIf { it.isNotEmpty() }?.let { parts.add("server=$it") }
                    response.header("CF-RAY")?.takeIf { it.isNotEmpty() }?.let { parts.add("cf-ray=$it") }
                }
                val errMsg = t.message?.takeIf { it.isNotEmpty() }?.let { "${t.javaClass.simpleName}: $it" }
                    ?: t.javaClass.simpleName
                parts.add(errMsg)
                detail.set(parts.joinToString(" | "))
                latch.countDown()
            }
        })
        try {
            latch.await(4500, TimeUnit.MILLISECONDS)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        } finally {
            ws.cancel()
        }
        val elapsed = SystemClock.elapsedRealtime() - start
        return if (ok.get()) {
            "✅ OK ($elapsed мс, ${detail.get()})"
        } else {
            "❌ Недоступен ($elapsed мс, ${detail.get()})"
        }
    }
}
