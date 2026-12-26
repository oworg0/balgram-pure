package com.balgram.pure.network

import android.net.Uri
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.i18n.BalgramLocale
import java.net.IDN
import java.util.Collections
import java.util.Locale

/**
 * Routing definitions, bundled Cloudflare domain pool (from regram-ref / Flowseal/tg-ws-proxy),
 * domain validation, Cloudflare Worker URL builder, and official Telegram DC IP mapping.
 */
object TgWsProxyRoutes {
    enum class RouteMode(val key: String) {
        CLOUDFLARE("CLOUDFLARE"),
        CLOUDFLARE_WORKER("CLOUDFLARE_WORKER"),
        DIRECT_WSS("DIRECT_WSS"),
        TCP_FALLBACK("TCP_FALLBACK");

        val title: String
            get() = when (this) {
                CLOUDFLARE -> "Cloudflare"
                CLOUDFLARE_WORKER -> "CF Worker"
                DIRECT_WSS -> BalgramLocale.tr("Прямой WSS", "Direct WSS")
                TCP_FALLBACK -> BalgramLocale.tr("Прямой TCP", "Direct TCP")
            }

        companion object {
            @JvmStatic
            fun fromKey(key: String?): RouteMode {
                return values().firstOrNull { it.key.equals(key, ignoreCase = true) } ?: CLOUDFLARE
            }
        }
    }

    // Encoded base-domain pool matching regram-ref (upstream config.rs); no background list downloads.
    private val ENCODED_CF_DOMAINS = arrayOf(
        "virkgj", "vmmzovy", "mkuosckvso", "zaewayzmplad", "twdmbzcm",
        "awzwsldi", "clngqrflngqin", "tjacxbqtj", "bxaxtxmrw", "dmohrsgmohcrwb",
        "vwbmtmoi", "khgrre", "ulihssf", "tmhqsdqmfpmk", "xwuwoqbm", "orgcnunpj",
        "zhkuldz", "zypoljnslxa", "efabnxaowuzs", "zaftuzsftqdq"
    )

    // Official Telegram DC IPv4 -> DC ID fallback table (when header probe doesn't supply DC).
    private val DC_IPV4_MAP = mapOf(
        "149.154.175.50" to 1,
        "149.154.175.51" to 1,
        "149.154.175.52" to 1,
        "149.154.175.53" to 1,
        "149.154.175.54" to 1,
        "149.154.175.55" to 1,
        "149.154.175.40" to 1,
        "149.154.167.50" to 2,
        "149.154.167.51" to 2,
        "149.154.167.40" to 2,
        "149.154.167.41" to 2,
        "149.154.175.100" to 3,
        "149.154.175.117" to 3,
        "149.154.167.91" to 4,
        "149.154.167.92" to 4,
        "149.154.167.151" to 4,
        "149.154.165.120" to 4,
        "91.108.4.1" to 4,
        "91.108.4.2" to 4,
        "91.108.4.3" to 4,
        "91.108.4.200" to 4,
        "91.108.56.100" to 5,
        "91.108.56.130" to 5,
        "91.108.56.131" to 5,
        "91.108.56.149" to 5,
        "91.108.56.151" to 5,
        "91.108.56.165" to 5,
        "91.108.56.180" to 5,
        "91.108.56.190" to 5,
        "149.154.171.5" to 5
    )

    @JvmStatic
    fun resolveDcFromAddress(address: String?): Int {
        if (address.isNullOrBlank()) return 0
        val clean = address.trim().lowercase(Locale.US)
        DC_IPV4_MAP[clean]?.let { return it }
        return when {
            clean.startsWith("149.154.175.") -> 1
            clean.startsWith("149.154.167.") -> 2
            clean.startsWith("149.154.164.") || clean.startsWith("149.154.165.") || clean.startsWith("91.108.4.") -> 4
            clean.startsWith("91.108.56.") || clean.startsWith("149.154.171.") -> 5
            clean.startsWith("2001:b28:f23d:f001") -> 1
            clean.startsWith("2001:67c:4e8:f002") -> 2
            clean.startsWith("2001:b28:f23d:f003") -> 3
            clean.startsWith("2001:67c:4e8:f004") -> 4
            clean.startsWith("2001:b28:f23f:f005") -> 5
            else -> 0
        }
    }

    /**
     * Validates and normalizes comma/whitespace/semicolon separated base domains.
     * Throws IllegalArgumentException on invalid domain or >20 domains.
     */
    @JvmStatic
    @Throws(IllegalArgumentException::class)
    fun normalizeDomains(input: String): String {
        val domains = ArrayList<String>()
        for (raw in input.trim().split(Regex("[\\s,;]+"))) {
            if (raw.isEmpty()) continue
            val stripped = raw
                .removePrefix("https://")
                .removePrefix("http://")
                .removePrefix("wss://")
                .removePrefix("ws://")
                .substringBefore('/')
                .substringBefore(':')
            val domain = IDN.toASCII(stripped, IDN.USE_STD3_ASCII_RULES).lowercase(Locale.US)
            if (domain.length > 253 || !domain.contains(".") || domain.endsWith(".")) {
                throw IllegalArgumentException(
                    BalgramLocale.tr("Некорректный домен: $raw", "Invalid domain: $raw")
                )
            }
            for (label in domain.split(".")) {
                if (label.isEmpty() || label.length > 63 || label.startsWith("-") || label.endsWith("-")) {
                    throw IllegalArgumentException(
                        BalgramLocale.tr("Некорректный домен: $raw", "Invalid domain: $raw")
                    )
                }
            }
            if (!domains.contains(domain)) {
                domains.add(domain)
            }
            if (domains.size > 20) {
                throw IllegalArgumentException(
                    BalgramLocale.tr(
                        "Слишком много доменов (максимум 20)",
                        "Too many domains (max 20)"
                    )
                )
            }
        }
        return domains.joinToString(", ")
    }

    @JvmStatic
    fun cloudflareDomains(custom: String): List<String> {
        val result = ArrayList<String>()
        val trimmed = custom.trim()
        if (trimmed.isNotEmpty()) {
            try {
                val normalized = normalizeDomains(trimmed)
                if (normalized.isNotEmpty()) {
                    result.addAll(normalized.split(", "))
                }
            } catch (_: IllegalArgumentException) {
            }
        }
        if (result.isEmpty()) {
            for (value in ENCODED_CF_DOMAINS) {
                val sb = StringBuilder()
                val shift = value.length % 26
                for (c in value) {
                    sb.append(('a'.code + (c.code - 'a'.code - shift + 26) % 26).toChar())
                }
                result.add("$sb.co.uk")
            }
        }
        Collections.shuffle(result)
        return result
    }

    @JvmStatic
    fun buildWorkerWsUrl(
        workerBaseUrl: String,
        workerPath: String,
        workerSecret: String,
        dc: Int,
        media: Boolean,
        test: Boolean
    ): String? {
        val raw = workerBaseUrl.trim()
        if (raw.isEmpty()) return null
        val withScheme = when {
            raw.startsWith("https://", ignoreCase = true) || raw.startsWith("http://", ignoreCase = true) -> raw
            raw.startsWith("wss://", ignoreCase = true) -> "https://" + raw.substring(6)
            raw.startsWith("ws://", ignoreCase = true) -> "http://" + raw.substring(5)
            else -> "https://$raw"
        }
        val parsed = try {
            Uri.parse(withScheme)
        } catch (_: Exception) {
            return null
        }
        val host = parsed.host ?: return null
        val basePath = workerPath.trim().ifEmpty { parsed.path ?: "" }
            .trim('/')
        val apiPath = if (test) "apiws_test" else "apiws"
        val finalPath = buildString {
            append('/')
            if (basePath.isNotEmpty()) {
                append(basePath)
                append('/')
            }
            append(apiPath)
        }
        val builder = parsed.buildUpon()
            .scheme(if (parsed.scheme.equals("http", ignoreCase = true) || parsed.scheme.equals("ws", ignoreCase = true)) "http" else "https")
            .encodedPath(finalPath)
            .clearQuery()
            .appendQueryParameter("dc", dc.toString())
        if (media) {
            builder.appendQueryParameter("media", "1")
        }
        if (test) {
            builder.appendQueryParameter("test", "1")
        }
        if (workerSecret.isNotBlank()) {
            builder.appendQueryParameter("secret", workerSecret.trim())
        }
        // Preserve any extra original query params if not overridden
        for (name in parsed.queryParameterNames) {
            if (name != "dc" && name != "media" && name != "test" && name != "secret") {
                parsed.getQueryParameter(name)?.let { builder.appendQueryParameter(name, it) }
            }
        }
        val built = builder.build().toString()
        return if (host.isNotEmpty()) built else null
    }

    @JvmStatic
    fun buildCandidateUrls(
        primary: RouteMode,
        fallback: RouteMode,
        dc: Int,
        media: Boolean,
        test: Boolean,
        cloudflareEnabled: Boolean,
        customDomains: String,
        workerUrl: String,
        workerPath: String,
        workerSecret: String,
        cooldownLookup: (String) -> Boolean
    ): List<String> {
        val urls = ArrayList<String>()
        val seen = HashSet<String>()

        fun addUrl(url: String?) {
            if (!url.isNullOrEmpty() && seen.add(url)) {
                urls.add(url)
            }
        }

        fun appendMode(mode: RouteMode) {
            val apiPath = if (test) "/apiws_test" else "/apiws"
            when (mode) {
                RouteMode.CLOUDFLARE -> {
                    if (cloudflareEnabled) {
                        val allDomains = cloudflareDomains(customDomains)
                        var added = 0
                        for (base in allDomains) {
                            val host = "kws$dc.$base"
                            if (!cooldownLookup(host)) {
                                addUrl("https://$host$apiPath")
                                added++
                                if (added >= 4) break
                            }
                        }
                        // If every domain is currently on cooldown, retry up to 2 shuffled domains
                        // so connectivity recovers immediately once network comes back.
                        if (added == 0) {
                            for (base in allDomains) {
                                addUrl("https://kws$dc.$base$apiPath")
                                added++
                                if (added >= 2) break
                            }
                        }
                    }
                }
                RouteMode.CLOUDFLARE_WORKER -> {
                    addUrl(buildWorkerWsUrl(workerUrl, workerPath, workerSecret, dc, media, test))
                }
                RouteMode.DIRECT_WSS -> {
                    addUrl("https://kws$dc${if (media) "-1" else ""}.web.telegram.org$apiPath")
                    addUrl("https://kws$dc${if (media) "" else "-1"}.web.telegram.org$apiPath")
                }
                RouteMode.TCP_FALLBACK -> {
                    // Handled by caller as direct TCP fallback
                }
            }
        }

        appendMode(primary)
        if (fallback != primary) {
            appendMode(fallback)
        }
        // Always include direct WSS as last WS attempt unless both primary and fallback are TCP_FALLBACK
        if (primary != RouteMode.TCP_FALLBACK && fallback != RouteMode.TCP_FALLBACK) {
            appendMode(RouteMode.DIRECT_WSS)
        }
        return urls
    }

    @JvmStatic
    fun activeRouteForNetwork(snapshot: TgWsProxyNetworkMonitor.NetworkSnapshot): RouteMode {
        val raw = when {
            snapshot.isWifi -> BalgramConfig.getTgWsWifiRoute()
            snapshot.isMobile -> BalgramConfig.getTgWsMobileRoute()
            else -> BalgramConfig.getTgWsFallbackRoute()
        }
        return RouteMode.fromKey(raw)
    }

    @JvmStatic
    fun classifyFailure(error: Throwable?, httpCode: Int? = null): String {
        if (httpCode != null) {
            return when (httpCode) {
                429 -> BalgramLocale.tr("Лимит запросов (HTTP 429)", "Rate limited (HTTP 429)")
                403 -> BalgramLocale.tr("Доступ отклонён (HTTP 403)", "Access denied (HTTP 403)")
                404 -> BalgramLocale.tr("Неверный путь /apiws (HTTP 404)", "Invalid /apiws path (HTTP 404)")
                502, 503, 504 -> BalgramLocale.tr("Сервер недоступен (HTTP $httpCode)", "Server unavailable (HTTP $httpCode)")
                520, 521, 522, 523, 524, 525, 526, 530 -> BalgramLocale.tr(
                    "Ошибка шлюза Cloudflare (HTTP $httpCode)",
                    "Cloudflare gateway error (HTTP $httpCode)"
                )
                else -> BalgramLocale.tr("Ошибка HTTP $httpCode", "HTTP error $httpCode")
            }
        }
        if (error == null) return BalgramLocale.tr("Нет ответа от сервера", "No response from server")
        val name = error.javaClass.simpleName
        val msg = error.message.orEmpty().lowercase(Locale.US)
        return when {
            name.contains("UnknownHost", true) || msg.contains("unable to resolve host") ->
                BalgramLocale.tr("DNS не разрешил домен", "DNS failed to resolve host")
            name.contains("SocketTimeout", true) || msg.contains("timed out") ->
                BalgramLocale.tr("Тайм-аут соединения", "Connection timed out")
            name.contains("SSL", true) || name.contains("Cert", true) || msg.contains("handshake") ->
                BalgramLocale.tr(
                    "Сброс TLS / возможное ограничение провайдера",
                    "TLS reset / possible ISP restriction"
                )
            name.contains("ConnectException", true) && msg.contains("refused") ->
                BalgramLocale.tr("Соединение отклонено", "Connection refused")
            msg.contains("connection reset") || msg.contains("broken pipe") ->
                BalgramLocale.tr(
                    "Соединение сброшено (DPI / обрыв сети)",
                    "Connection reset (DPI / network drop)"
                )
            msg.contains("network is unreachable") || msg.contains("enetunreach") ->
                BalgramLocale.tr("Нет подключения к сети", "No network connection")
            else -> "$name${error.message?.takeIf { it.isNotBlank() }?.let { ": ${it.take(80)}" } ?: ""}"
        }
    }
}
