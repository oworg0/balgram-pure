package com.balgram.pure.network

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.i18n.BalgramLocale
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.io.InputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Proxy
import java.net.Socket
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference

/**
 * Connectivity diagnostics for the built-in proxy bypass ("Обход блокировок").
 * Tests local SOCKS5 listener handshake, direct Telegram DC TCP reachability,
 * direct WSS, Cloudflare WSS (up to 2 domains), and Worker URL with clear root-cause diagnosis.
 */
object TgWsProxyDiagnostics {
    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "balgram-ws-diag").apply { isDaemon = true }
    }
    private val mainHandler = Handler(Looper.getMainLooper())

    private val client = OkHttpClient.Builder()
        .proxy(Proxy.NO_PROXY)
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .writeTimeout(6, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .retryOnConnectionFailure(false)
        .build()

    fun interface Callback {
        fun onReportReady(report: String)
    }

    fun interface PingCallback {
        fun onResult(ok: Boolean, latencyMs: Long, detail: String)
    }

    private data class ProbeResult(val ok: Boolean, val latencyMs: Long, val detail: String)

    @JvmStatic
    fun runCheck(callback: Callback) {
        executor.execute {
            val report = buildReport()
            TgWsProxyLogger.i("Diagnostics", "Check completed:\n$report")
            mainHandler.post { callback.onReportReady(report) }
        }
    }

    /**
     * Quick real WebSocket ping for the active route (used directly in the status card).
     */
    @JvmStatic
    fun measureActiveRoutePing(callback: PingCallback) {
        executor.execute {
            val net = TgWsProxyNetworkMonitor.getSnapshot()
            if (!net.isOnline) {
                mainHandler.post {
                    callback.onResult(
                        false,
                        -1L,
                        BalgramLocale.tr("Нет подключения к сети", "No network connection")
                    )
                }
                return@execute
            }
            val primary = TgWsProxyRoutes.activeRouteForNetwork(net)
            val url = when (primary) {
                TgWsProxyRoutes.RouteMode.CLOUDFLARE_WORKER -> {
                    TgWsProxyRoutes.buildWorkerWsUrl(
                        BalgramConfig.getTgWsCfWorkerUrl(),
                        BalgramConfig.getTgWsCfWorkerPath(),
                        BalgramConfig.getTgWsCfWorkerSecret(),
                        dc = 2, media = false, test = false
                    )
                }
                TgWsProxyRoutes.RouteMode.CLOUDFLARE -> {
                    val d = TgWsProxyRoutes.cloudflareDomains(BalgramConfig.getTgWsCloudflareDomains()).firstOrNull()
                    d?.let { "https://kws2.$it/apiws" }
                }
                else -> "https://kws2.web.telegram.org/apiws"
            } ?: "https://kws2.web.telegram.org/apiws"
            val r = probeWebSocket(url)
            mainHandler.post { callback.onResult(r.ok, r.latencyMs, r.detail) }
        }
    }

    private fun buildReport(): String {
        val sb = StringBuilder()
        val net = TgWsProxyNetworkMonitor.getSnapshot()
        val snap = TgWsProxyEngine.getSnapshot()
        sb.appendLine(
            "${BalgramLocale.tr("Статус", "Status")}: ${TgWsProxyManager.getStatusSummary()}"
        )
        sb.appendLine(
            "${BalgramLocale.tr("Сеть", "Network")}: ${net.describe()}"
        )
        sb.appendLine(
            "${BalgramLocale.tr("Активный маршрут", "Active route")}: ${TgWsProxyRoutes.activeRouteForNetwork(net).title}"
        )
        sb.appendLine(
            "${BalgramLocale.tr("Резервный маршрут", "Fallback route")}: ${TgWsProxyRoutes.RouteMode.fromKey(BalgramConfig.getTgWsFallbackRoute()).title}"
        )
        sb.appendLine()

        // 1. Local SOCKS5 handshake check
        val localIp = snap.boundIp.ifEmpty { BalgramConfig.getTgWsLocalIp() }
        val localPort = if (snap.boundPort > 0) snap.boundPort else BalgramConfig.getTgWsLocalPort()
        val localRes = testLocalSocks5(localIp, localPort, 1500)
        sb.appendLine(
            BalgramLocale.tr(
                "1) Локальный SOCKS5 ($localIp:$localPort):",
                "1) Local SOCKS5 ($localIp:$localPort):"
            )
        )
        sb.appendLine("   " + formatProbe(localRes))

        // 2. Direct Telegram DC TCP checks
        val dc2Tcp = testTcp("149.154.167.50", 443, 3000)
        val dc4Tcp = testTcp("149.154.175.50", 443, 3000)
        sb.appendLine(
            BalgramLocale.tr(
                "2) Telegram DC2 напрямую (TCP 149.154.167.50:443):",
                "2) Direct Telegram DC2 (TCP 149.154.167.50:443):"
            )
        )
        sb.appendLine("   " + formatProbe(dc2Tcp))
        sb.appendLine(
            BalgramLocale.tr(
                "3) Telegram DC4 напрямую (TCP 149.154.175.50:443):",
                "3) Direct Telegram DC4 (TCP 149.154.175.50:443):"
            )
        )
        sb.appendLine("   " + formatProbe(dc4Tcp))

        // 3. Direct Telegram WSS check
        val directWss = probeWebSocket("https://kws2.web.telegram.org/apiws")
        sb.appendLine(
            BalgramLocale.tr(
                "4) Telegram WSS напрямую (kws2.web.telegram.org):",
                "4) Direct Telegram WSS (kws2.web.telegram.org):"
            )
        )
        sb.appendLine("   " + formatProbe(directWss))

        // 4. Cloudflare WSS check (up to 2 distinct domains)
        var cfOk = false
        if (BalgramConfig.isTgWsCloudflareEnabled()) {
            val domains = TgWsProxyRoutes.cloudflareDomains(BalgramConfig.getTgWsCloudflareDomains()).take(2)
            if (domains.isNotEmpty()) {
                val resList = domains.map { domain ->
                    domain to probeWebSocket("https://kws2.$domain/apiws")
                }
                cfOk = resList.any { it.second.ok }
                sb.appendLine("5) Cloudflare WSS:")
                for ((domain, res) in resList) {
                    sb.appendLine("   • $domain: ${formatProbe(res)}")
                }
            } else {
                sb.appendLine(
                    BalgramLocale.tr(
                        "5) Cloudflare WSS: пул доменов пуст",
                        "5) Cloudflare WSS: domain pool is empty"
                    )
                )
            }
        } else {
            sb.appendLine(
                BalgramLocale.tr(
                    "5) Cloudflare WSS: выключен в настройках",
                    "5) Cloudflare WSS: disabled in settings"
                )
            )
        }

        // 5. Cloudflare Worker check
        var workerOk = false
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
                val wRes = probeWebSocket(built)
                workerOk = wRes.ok
                sb.appendLine("   " + formatProbe(wRes))
            } else {
                sb.appendLine(
                    BalgramLocale.tr(
                        "   ❌ Некорректный URL Worker",
                        "   ❌ Invalid Worker URL"
                    )
                )
            }
        } else {
            sb.appendLine(
                BalgramLocale.tr(
                    "6) Cloudflare Worker: не задан",
                    "6) Cloudflare Worker: not configured"
                )
            )
        }

        // 6. Pool & sessions snapshot
        sb.appendLine()
        sb.appendLine(
            "${BalgramLocale.tr("Активные сессии", "Active sessions")}: ${snap.activeSessions}"
        )
        sb.appendLine(
            "${BalgramLocale.tr("WS-пул (цель / idle / pending)", "WS pool (target / idle / pending)")}: ${BalgramConfig.getTgWsPoolSize()} / ${snap.poolIdle} / ${snap.poolPending}"
        )
        if (snap.lastConnectedHost.isNotEmpty()) {
            val ms = BalgramLocale.tr("мс", "ms")
            sb.appendLine(
                "${BalgramLocale.tr("Последний успешный узел", "Last successful host")}: ${snap.lastConnectedHost} (${snap.lastLatencyMs} $ms)"
            )
        }
        if (snap.lastError.isNotEmpty()) {
            sb.appendLine(
                "${BalgramLocale.tr("Последняя ошибка", "Last error")}: ${snap.lastError}"
            )
        }

        // 7. Diagnosis hint
        sb.appendLine()
        sb.appendLine(BalgramLocale.tr("Диагноз:", "Diagnosis:"))
        val msUnit = BalgramLocale.tr("мс", "ms")
        val diagnosis = when {
            !net.isOnline ->
                BalgramLocale.tr(
                    "Нет подключения к интернету. Проверьте Wi-Fi или мобильные данные.",
                    "No internet connection. Check Wi-Fi or mobile data."
                )
            !localRes.ok && BalgramConfig.isTgWsEnabled() ->
                BalgramLocale.tr(
                    "Локальный прокси-порт не отвечает. Выключите и снова включите «Обход блокировок».",
                    "Local proxy port is not responding. Turn \"Proxy bypass\" off and back on."
                )
            !dc2Tcp.ok && !dc4Tcp.ok && cfOk ->
                BalgramLocale.tr(
                    "Прямой TCP к Telegram недоступен, но Cloudflare WSS работает — используйте маршрут «Cloudflare».",
                    "Direct TCP to Telegram is unreachable, but Cloudflare WSS works — use the \"Cloudflare\" route."
                )
            !dc2Tcp.ok && !dc4Tcp.ok && workerOk ->
                BalgramLocale.tr(
                    "Прямой TCP недоступен, но отвечает ваш Worker — выберите маршрут «CF Worker».",
                    "Direct TCP is unreachable, but your Worker responds — choose the \"CF Worker\" route."
                )
            !directWss.ok && !cfOk && !workerOk ->
                BalgramLocale.tr(
                    "Ни один WebSocket-маршрут не ответил. Возможен сбой DNS, DPI/сброс TLS провайдером или блокировка доменов. Попробуйте сменить сеть, включить VPN или настроить свой Cloudflare Worker.",
                    "No WebSocket route responded. This may be a DNS failure, ISP DPI/TLS reset, or blocked domains. Try switching networks, enabling a VPN, or configuring your own Cloudflare Worker."
                )
            dc2Tcp.ok || directWss.ok ->
                BalgramLocale.tr(
                    "Прямое соединение с Telegram доступно (${if (directWss.ok) "${directWss.latencyMs} $msUnit WSS" else "${dc2Tcp.latencyMs} $msUnit TCP"}).",
                    "Direct connection to Telegram is available (${if (directWss.ok) "${directWss.latencyMs} $msUnit WSS" else "${dc2Tcp.latencyMs} $msUnit TCP"})."
                )
            else ->
                BalgramLocale.tr(
                    "Соединение работает частично. Проверьте журнал при обрывах.",
                    "Connection is partially working. Check the log if drops occur."
                )
        }
        sb.appendLine("   $diagnosis")
        return sb.toString().trim()
    }

    private fun formatProbe(result: ProbeResult): String {
        val ms = BalgramLocale.tr("мс", "ms")
        return if (result.ok) {
            "✅ OK (${result.latencyMs} $ms${if (result.detail.isNotEmpty()) ", ${result.detail}" else ""})"
        } else {
            "❌ ${result.detail} (${result.latencyMs} $ms)"
        }
    }

    private fun testLocalSocks5(host: String, port: Int, timeoutMs: Int): ProbeResult {
        if (port <= 0) {
            return ProbeResult(false, 0L, BalgramLocale.tr("Слушатель не запущен", "Listener not running"))
        }
        val start = SystemClock.elapsedRealtime()
        return try {
            Socket(Proxy.NO_PROXY).use { socket ->
                socket.soTimeout = timeoutMs
                socket.connect(InetSocketAddress(host, port), timeoutMs)
                val out: OutputStream = socket.getOutputStream()
                val inp: InputStream = socket.getInputStream()
                // Greeting: SOCKS5, 1 auth method (no auth)
                out.write(byteArrayOf(0x05, 0x01, 0x00))
                out.flush()
                val b0 = inp.read()
                val b1 = inp.read()
                val elapsed = SystemClock.elapsedRealtime() - start
                if (b0 == 0x05 && b1 == 0x00) {
                    ProbeResult(true, elapsed, "SOCKS5 handshake OK")
                } else {
                    ProbeResult(
                        false,
                        elapsed,
                        BalgramLocale.tr(
                            "Неверный ответ SOCKS5 ($b0, $b1)",
                            "Invalid SOCKS5 reply ($b0, $b1)"
                        )
                    )
                }
            }
        } catch (t: Throwable) {
            val elapsed = SystemClock.elapsedRealtime() - start
            ProbeResult(false, elapsed, TgWsProxyRoutes.classifyFailure(t, null))
        }
    }

    private fun testTcp(host: String, port: Int, timeoutMs: Int): ProbeResult {
        val start = SystemClock.elapsedRealtime()
        return try {
            Socket(Proxy.NO_PROXY).use { socket ->
                socket.connect(InetSocketAddress(host, port), timeoutMs)
            }
            ProbeResult(true, SystemClock.elapsedRealtime() - start, "")
        } catch (t: Throwable) {
            ProbeResult(false, SystemClock.elapsedRealtime() - start, TgWsProxyRoutes.classifyFailure(t, null))
        }
    }

    private fun probeWebSocket(url: String): ProbeResult {
        val start = SystemClock.elapsedRealtime()
        val latch = CountDownLatch(1)
        val ok = AtomicBoolean(false)
        val latency = AtomicLong(0L)
        val detail = AtomicReference(BalgramLocale.tr("Тайм-аут соединения", "Connection timed out"))
        val request = Request.Builder()
            .url(url)
            .header("Sec-WebSocket-Protocol", "binary")
            .build()
        val ws = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                latency.set(SystemClock.elapsedRealtime() - start)
                ok.set(true)
                detail.set("HTTP ${response.code}")
                webSocket.close(1000, "diag")
                latch.countDown()
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                latency.set(SystemClock.elapsedRealtime() - start)
                val classified = TgWsProxyRoutes.classifyFailure(t, response?.code)
                val extra = buildList {
                    response?.header("CF-RAY")?.takeIf { it.isNotEmpty() }?.let { add("cf-ray=$it") }
                    response?.header("Server")?.takeIf { it.isNotEmpty() }?.let { add("server=$it") }
                }.joinToString(", ")
                detail.set(if (extra.isNotEmpty()) "$classified ($extra)" else classified)
                latch.countDown()
            }
        })
        try {
            latch.await(6500, TimeUnit.MILLISECONDS)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        } finally {
            ws.cancel()
        }
        val elapsed = latency.get().takeIf { it > 0L } ?: (SystemClock.elapsedRealtime() - start)
        return ProbeResult(ok.get(), elapsed, detail.get())
    }
}
