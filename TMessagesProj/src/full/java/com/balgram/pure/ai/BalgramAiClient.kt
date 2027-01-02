package com.balgram.pure.ai

import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.config.BalgramConfig.AiProvider
import com.balgram.pure.i18n.BalgramLocale
import org.json.JSONArray
import org.json.JSONObject
import org.telegram.messenger.AndroidUtilities
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.URLEncoder
import java.net.UnknownHostException
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

/**
 * Lightweight asynchronous API client supporting:
 * - OpenAI-compatible `/chat/completions` (OpenAI, Groq, OpenRouter, DeepSeek, Ollama, custom URL)
 * - Google Gemini `generateContent`
 *
 * Uses standard HttpURLConnection on background daemon threads with zero heavy SDK dependencies.
 */
object BalgramAiClient {

    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 60_000
    private const val TEST_READ_TIMEOUT_MS = 25_000
    private const val MAX_RESPONSE_BYTES = 4 * 1024 * 1024 // 4 MB safety cap

    private val executor = Executors.newCachedThreadPool { runnable ->
        Thread(runnable, "balgram-ai-client").apply { isDaemon = true }
    }

    interface RequestHandle {
        fun cancel()
        fun isCancelled(): Boolean
    }

    data class AiConfigSnapshot(
        val provider: AiProvider,
        val baseUrl: String,
        val apiKey: String,
        val model: String,
        val systemPrompt: String,
        val temperature: Float
    ) {
        companion object {
            @JvmStatic
            fun fromConfig(): AiConfigSnapshot {
                val active = AiServiceManager.getActiveService()
                return if (active != null && !active.isOnDevice) {
                    fromProfile(active)
                } else {
                    AiConfigSnapshot(
                        provider = BalgramConfig.getAiProvider(),
                        baseUrl = BalgramConfig.getAiBaseUrl().trim(),
                        apiKey = BalgramConfig.getAiApiKey().trim(),
                        model = BalgramConfig.getAiModel().trim(),
                        systemPrompt = BalgramConfig.getAiSystemPrompt().trim(),
                        temperature = BalgramConfig.getAiTemperature()
                    )
                }
            }

            @JvmStatic
            fun fromProfile(profile: AiServiceProfile): AiConfigSnapshot = AiConfigSnapshot(
                provider = profile.toAiProvider(),
                baseUrl = profile.baseUrl.trim(),
                apiKey = profile.apiKey.trim(),
                model = profile.model.trim(),
                systemPrompt = profile.effectiveSystemPrompt(),
                temperature = profile.effectiveTemperature()
            )
        }
    }

    data class AiResult(
        val text: String,
        val latencyMs: Long,
        val model: String
    )

    class AiException(message: String, val httpCode: Int = 0, cause: Throwable? = null) :
        Exception(message, cause)

    private class InternalHandle : RequestHandle {
        val cancelled = AtomicBoolean(false)
        val connectionRef = AtomicReference<HttpURLConnection?>(null)

        override fun cancel() {
            if (cancelled.compareAndSet(false, true)) {
                val conn = connectionRef.getAndSet(null)
                if (conn != null) {
                    executor.execute {
                        try {
                            conn.disconnect()
                        } catch (_: Throwable) {
                        }
                    }
                }
            }
        }

        override fun isCancelled(): Boolean = cancelled.get()
    }

    @JvmStatic
    fun sendPrompt(
        userPrompt: String,
        systemPromptOverride: String? = null,
        config: AiConfigSnapshot = AiConfigSnapshot.fromConfig(),
        readTimeoutMs: Int = READ_TIMEOUT_MS,
        callback: (Result<AiResult>) -> Unit
    ): RequestHandle {
        val handle = InternalHandle()
        val effectiveConfig = if (systemPromptOverride != null) {
            config.copy(systemPrompt = systemPromptOverride.trim())
        } else {
            config
        }

        val validationError = validateConfig(effectiveConfig)
        if (validationError != null) {
            AndroidUtilities.runOnUIThread {
                if (!handle.isCancelled()) {
                    callback(Result.failure(AiException(validationError)))
                }
            }
            return handle
        }

        executor.execute {
            val startedAt = System.currentTimeMillis()
            try {
                val replyText = when (effectiveConfig.provider) {
                    AiProvider.OPENAI_COMPAT -> executeOpenAiCompat(effectiveConfig, userPrompt, readTimeoutMs, handle)
                    AiProvider.GEMINI -> executeGemini(effectiveConfig, userPrompt, readTimeoutMs, handle)
                }
                if (handle.isCancelled()) return@execute
                val latency = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
                val result = AiResult(
                    text = replyText.trim(),
                    latencyMs = latency,
                    model = effectiveConfig.model
                )
                AndroidUtilities.runOnUIThread {
                    if (!handle.isCancelled()) {
                        callback(Result.success(result))
                    }
                }
            } catch (e: Throwable) {
                if (handle.isCancelled()) return@execute
                val friendly = toFriendlyException(e)
                AndroidUtilities.runOnUIThread {
                    if (!handle.isCancelled()) {
                        callback(Result.failure(friendly))
                    }
                }
            } finally {
                handle.connectionRef.getAndSet(null)?.let {
                    try {
                        it.disconnect()
                    } catch (_: Throwable) {
                    }
                }
            }
        }
        return handle
    }

    @JvmStatic
    fun testConnection(
        config: AiConfigSnapshot = AiConfigSnapshot.fromConfig(),
        callback: (Result<AiResult>) -> Unit
    ): RequestHandle {
        return sendPrompt(
            userPrompt = BalgramLocale.tr("Ответь одним словом: OK", "Reply with one word: OK"),
            systemPromptOverride = "You are a connectivity check endpoint. Reply briefly with OK.",
            config = config.copy(temperature = 0f),
            readTimeoutMs = TEST_READ_TIMEOUT_MS,
            callback = callback
        )
    }

    private fun validateConfig(cfg: AiConfigSnapshot): String? {
        if (cfg.baseUrl.isEmpty() || (!cfg.baseUrl.startsWith("http://") && !cfg.baseUrl.startsWith("https://"))) {
            return BalgramLocale.tr(
                "Укажите корректный Base URL (http:// или https://).",
                "Enter a valid Base URL (http:// or https://)."
            )
        }
        if (cfg.model.isEmpty()) {
            return BalgramLocale.tr("Укажите название модели.", "Enter a model name.")
        }
        val isLocal = cfg.baseUrl.contains("127.0.0.1") || cfg.baseUrl.contains("localhost") ||
            cfg.baseUrl.contains("10.0.2.2") || cfg.baseUrl.contains("192.168.")
        if (cfg.provider == AiProvider.GEMINI && cfg.apiKey.isEmpty()) {
            return BalgramLocale.tr("Введите API-ключ для Google Gemini.", "Enter your Google Gemini API key.")
        }
        if (cfg.provider == AiProvider.OPENAI_COMPAT && cfg.apiKey.isEmpty() && !isLocal) {
            return BalgramLocale.tr(
                "Введите API-ключ (или укажите локальный адрес Ollama).",
                "Enter an API key (or use a local Ollama URL)."
            )
        }
        return null
    }

    private fun executeOpenAiCompat(
        cfg: AiConfigSnapshot,
        userPrompt: String,
        readTimeoutMs: Int,
        handle: InternalHandle
    ): String {
        val cleanBase = cfg.baseUrl.trimEnd('/')
        val endpoint = when {
            cleanBase.endsWith("/chat/completions") -> cleanBase
            else -> "$cleanBase/chat/completions"
        }

        val messages = JSONArray()
        if (cfg.systemPrompt.isNotEmpty()) {
            messages.put(JSONObject().apply {
                put("role", "system")
                put("content", cfg.systemPrompt)
            })
        }
        messages.put(JSONObject().apply {
            put("role", "user")
            put("content", userPrompt)
        })

        val body = JSONObject().apply {
            put("model", cfg.model)
            put("messages", messages)
            put("temperature", cfg.temperature.coerceIn(0f, 1.5f).toDouble())
        }

        val (code, raw) = postOpenAiCompat(endpoint, cfg.apiKey, body, readTimeoutMs, handle)
        if ((code == 400 || code == 422) && (!BalgramConfig.isInitialized() || BalgramConfig.isAiAutoRetryParams())) {
            val stripped = stripUnsupportedOpenAiParams(body, raw)
            if (stripped) {
                val (retryCode, retryRaw) = postOpenAiCompat(endpoint, cfg.apiKey, body, readTimeoutMs, handle)
                if (retryCode !in 200..299) {
                    throw buildHttpError(retryCode, retryRaw)
                }
                return parseOpenAiResponse(retryRaw)
            }
        }
        if (code !in 200..299) {
            throw buildHttpError(code, raw)
        }
        return parseOpenAiResponse(raw)
    }

    private fun postOpenAiCompat(
        endpoint: String,
        apiKey: String,
        body: JSONObject,
        readTimeoutMs: Int,
        handle: InternalHandle
    ): Pair<Int, String> {
        val conn = openPostConnection(endpoint, readTimeoutMs, handle)
        try {
            if (apiKey.isNotEmpty()) {
                conn.setRequestProperty("Authorization", "Bearer $apiKey")
            }
            if (endpoint.contains("openrouter.ai")) {
                conn.setRequestProperty("X-Title", "balGram Pure")
            }
            writeJsonBody(conn, body.toString())
            val code = conn.responseCode
            val raw = readResponseBody(conn, code)
            return code to raw
        } finally {
            handle.connectionRef.compareAndSet(conn, null)
            try {
                conn.disconnect()
            } catch (_: Throwable) {
            }
        }
    }

    private fun stripUnsupportedOpenAiParams(body: JSONObject, rawError: String): Boolean {
        val lower = rawError.lowercase()
        val looksUnsupported = lower.contains("unsupported") ||
            lower.contains("unknown") ||
            lower.contains("unrecognized") ||
            lower.contains("not allowed") ||
            lower.contains("invalid parameter") ||
            lower.contains("extra_forbidden") ||
            lower.contains("does not support") ||
            lower.contains("only the default") ||
            lower.contains("use max_completion_tokens") ||
            lower.contains("use max_tokens") ||
            lower.contains("additional properties")
        if (!looksUnsupported) return false

        val candidates = listOf(
            "reasoning_effort",
            "reasoning",
            "max_completion_tokens",
            "max_tokens",
            "temperature"
        )
        var removed = false
        for (key in candidates) {
            if (body.has(key) && lower.contains(key)) {
                body.remove(key)
                removed = true
            }
        }
        // Fallback when provider reports generic unsupported reasoning/temperature wording
        if (!removed && body.has("reasoning_effort") && lower.contains("reasoning")) {
            body.remove("reasoning_effort")
            removed = true
        }
        if (!removed && body.has("max_tokens") && lower.contains("completion_tokens")) {
            body.remove("max_tokens")
            removed = true
        }
        if (!removed && body.has("max_completion_tokens") && lower.contains("max_tokens")) {
            body.remove("max_completion_tokens")
            removed = true
        }
        return removed
    }

    private fun executeGemini(
        cfg: AiConfigSnapshot,
        userPrompt: String,
        readTimeoutMs: Int,
        handle: InternalHandle
    ): String {
        val cleanBase = cfg.baseUrl.trimEnd('/')
        val versionedBase = when {
            cleanBase.endsWith("/v1beta") || cleanBase.endsWith("/v1") -> cleanBase
            else -> "$cleanBase/v1beta"
        }
        val cleanModel = cfg.model.removePrefix("models/")
        val encodedModel = URLEncoder.encode(cleanModel, "UTF-8").replace("+", "%20")
        val endpoint = "$versionedBase/models/$encodedModel:generateContent"

        val body = JSONObject().apply {
            if (cfg.systemPrompt.isNotEmpty()) {
                put("systemInstruction", JSONObject().apply {
                    put("parts", JSONArray().put(JSONObject().put("text", cfg.systemPrompt)))
                })
            }
            put("contents", JSONArray().put(JSONObject().apply {
                put("role", "user")
                put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))
            }))
            put("generationConfig", JSONObject().apply {
                put("temperature", cfg.temperature.coerceIn(0f, 1.5f).toDouble())
            })
        }

        val (code, raw) = postGemini(endpoint, cfg.apiKey, body, readTimeoutMs, handle)
        if ((code == 400 || code == 422) && (!BalgramConfig.isInitialized() || BalgramConfig.isAiAutoRetryParams())) {
            if (stripUnsupportedGeminiParams(body, raw)) {
                val (retryCode, retryRaw) = postGemini(endpoint, cfg.apiKey, body, readTimeoutMs, handle)
                if (retryCode !in 200..299) {
                    throw buildHttpError(retryCode, retryRaw)
                }
                return parseGeminiResponse(retryRaw)
            }
        }
        if (code !in 200..299) {
            throw buildHttpError(code, raw)
        }
        return parseGeminiResponse(raw)
    }

    private fun postGemini(
        endpoint: String,
        apiKey: String,
        body: JSONObject,
        readTimeoutMs: Int,
        handle: InternalHandle
    ): Pair<Int, String> {
        val conn = openPostConnection(endpoint, readTimeoutMs, handle)
        try {
            if (apiKey.isNotEmpty()) {
                conn.setRequestProperty("x-goog-api-key", apiKey)
            }
            writeJsonBody(conn, body.toString())
            val code = conn.responseCode
            val raw = readResponseBody(conn, code)
            return code to raw
        } finally {
            handle.connectionRef.compareAndSet(conn, null)
            try {
                conn.disconnect()
            } catch (_: Throwable) {
            }
        }
    }

    private fun stripUnsupportedGeminiParams(body: JSONObject, rawError: String): Boolean {
        val genCfg = body.optJSONObject("generationConfig") ?: return false
        val lower = rawError.lowercase()
        val looksUnsupported = lower.contains("unknown") ||
            lower.contains("unsupported") ||
            lower.contains("invalid") ||
            lower.contains("not allowed") ||
            lower.contains("cannot find field")
        if (!looksUnsupported) return false

        var removed = false
        for (key in listOf("thinkingConfig", "maxOutputTokens", "temperature")) {
            if (genCfg.has(key) && lower.contains(key.lowercase())) {
                genCfg.remove(key)
                removed = true
            }
        }
        if (!removed && genCfg.has("thinkingConfig") && lower.contains("reasoning")) {
            genCfg.remove("thinkingConfig")
            removed = true
        }
        if (removed && genCfg.length() == 0) {
            body.remove("generationConfig")
        }
        return removed
    }

    private fun openPostConnection(
        endpoint: String,
        readTimeoutMs: Int,
        handle: InternalHandle
    ): HttpURLConnection {
        if (handle.isCancelled()) throw AiException(BalgramLocale.tr("Запрос отменён.", "Request cancelled."))
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            doInput = true
            instanceFollowRedirects = true
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = readTimeoutMs
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "balGramPure/AI")
        }
        handle.connectionRef.set(conn)
        if (handle.isCancelled()) {
            conn.disconnect()
            throw AiException(BalgramLocale.tr("Запрос отменён.", "Request cancelled."))
        }
        return conn
    }

    private fun writeJsonBody(conn: HttpURLConnection, json: String) {
        OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
            writer.write(json)
            writer.flush()
        }
    }

    private fun readResponseBody(conn: HttpURLConnection, httpCode: Int): String {
        val stream: InputStream = if (httpCode in 200..299) {
            conn.inputStream
        } else {
            conn.errorStream ?: conn.inputStream
        } ?: return ""

        val sb = StringBuilder()
        BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
            val buf = CharArray(4096)
            var total = 0
            while (true) {
                val read = reader.read(buf)
                if (read <= 0) break
                total += read
                if (total > MAX_RESPONSE_BYTES) {
                    throw AiException(
                        BalgramLocale.tr(
                            "Ответ API слишком большой (>4 МБ).",
                            "API response is too large (>4 MB)."
                        )
                    )
                }
                sb.append(buf, 0, read)
            }
        }
        return sb.toString()
    }

    private fun parseOpenAiResponse(raw: String): String {
        if (raw.isBlank()) {
            throw AiException(BalgramLocale.tr("API вернул пустой ответ.", "API returned an empty response."))
        }
        val root = JSONObject(raw)
        val choices = root.optJSONArray("choices")
        if (choices == null || choices.length() == 0) {
            val apiErr = extractErrorMessage(raw)
            throw AiException(
                apiErr ?: BalgramLocale.tr("Ответ не содержит поля choices.", "Response is missing the choices field.")
            )
        }
        val first = choices.optJSONObject(0) ?: throw AiException(
            BalgramLocale.tr("Некорректный формат ответа API.", "Invalid API response format.")
        )
        val message = first.optJSONObject("message")
        val content = when {
            message != null -> {
                val rawContent = message.opt("content")
                when (rawContent) {
                    is String -> rawContent
                    is JSONArray -> buildString {
                        for (i in 0 until rawContent.length()) {
                            val part = rawContent.optJSONObject(i)
                            val t = part?.optString("text", "") ?: ""
                            if (t.isNotEmpty()) {
                                if (isNotEmpty()) append('\n')
                                append(t)
                            }
                        }
                    }
                    else -> message.optString("reasoning_content", "")
                }
            }
            else -> first.optString("text", "")
        }
        if (content.isNullOrBlank()) {
            throw AiException(BalgramLocale.tr("Модель вернула пустой текст.", "The model returned empty text."))
        }
        return content
    }

    private fun parseGeminiResponse(raw: String): String {
        if (raw.isBlank()) {
            throw AiException(
                BalgramLocale.tr("Gemini API вернул пустой ответ.", "Gemini API returned an empty response.")
            )
        }
        val root = JSONObject(raw)
        val candidates = root.optJSONArray("candidates")
        if (candidates == null || candidates.length() == 0) {
            val feedback = root.optJSONObject("promptFeedback")?.optString("blockReason", "")
            if (!feedback.isNullOrBlank()) {
                throw AiException(
                    BalgramLocale.trFmt(
                        "Запрос отклонён фильтром безопасности Gemini (%s).",
                        "Request blocked by Gemini safety filter (%s).",
                        feedback
                    )
                )
            }
            val apiErr = extractErrorMessage(raw)
            throw AiException(
                apiErr ?: BalgramLocale.tr("Gemini не вернул ни одного ответа.", "Gemini returned no candidates.")
            )
        }
        val content = candidates.optJSONObject(0)?.optJSONObject("content")
        val parts = content?.optJSONArray("parts")
            ?: throw AiException(
                BalgramLocale.tr("Ответ Gemini не содержит текста.", "Gemini response contains no text.")
            )
        val sb = StringBuilder()
        for (i in 0 until parts.length()) {
            val part = parts.optJSONObject(i) ?: continue
            val text = part.optString("text", "")
            if (text.isNotEmpty()) {
                if (sb.isNotEmpty()) sb.append('\n')
                sb.append(text)
            }
        }
        if (sb.isEmpty()) {
            throw AiException(BalgramLocale.tr("Gemini вернул пустой текст.", "Gemini returned empty text."))
        }
        return sb.toString()
    }

    private fun buildHttpError(code: Int, rawBody: String): AiException {
        val detail = extractErrorMessage(rawBody)
        val base = when (code) {
            400 -> BalgramLocale.tr("Некорректный запрос (HTTP 400)", "Bad request (HTTP 400)")
            401 -> BalgramLocale.tr(
                "Ошибка авторизации (HTTP 401): проверьте API-ключ",
                "Unauthorized (HTTP 401): check your API key"
            )
            403 -> BalgramLocale.tr(
                "Доступ запрещён (HTTP 403): проверьте ключ или регион",
                "Access denied (HTTP 403): check your key or region"
            )
            404 -> BalgramLocale.tr(
                "Не найден эндпоинт или модель (HTTP 404): проверьте Base URL и модель",
                "Endpoint or model not found (HTTP 404): check Base URL and model"
            )
            429 -> BalgramLocale.tr(
                "Превышен лимит запросов (HTTP 429): попробуйте чуть позже",
                "Rate limit exceeded (HTTP 429): try again later"
            )
            in 500..599 -> BalgramLocale.trFmt(
                "Ошибка сервера провайдера (HTTP %d)",
                "Provider server error (HTTP %d)",
                code
            )
            else -> BalgramLocale.trFmt("Ошибка API (HTTP %d)", "API error (HTTP %d)", code)
        }
        val full = if (!detail.isNullOrBlank() && detail.length <= 240) {
            "$base.\n$detail"
        } else {
            "$base."
        }
        return AiException(full, httpCode = code)
    }

    private fun extractErrorMessage(rawBody: String): String? {
        if (rawBody.isBlank()) return null
        return try {
            val root = JSONObject(rawBody)
            when (val err = root.opt("error")) {
                is JSONObject -> err.optString("message", "").takeIf { it.isNotBlank() }
                is String -> err.takeIf { it.isNotBlank() }
                else -> root.optString("message", "").takeIf { it.isNotBlank() }
            }
        } catch (_: Throwable) {
            rawBody.trim().take(180).takeIf { it.isNotEmpty() && !it.startsWith("<") }
        }
    }

    private fun toFriendlyException(e: Throwable): AiException {
        return when (e) {
            is AiException -> e
            is SocketTimeoutException -> AiException(
                BalgramLocale.tr("Превышено время ожидания ответа от API.", "API request timed out."),
                cause = e
            )
            is UnknownHostException -> AiException(
                BalgramLocale.tr(
                    "Не удалось найти хост. Проверьте интернет или Base URL.",
                    "Host not found. Check your connection or Base URL."
                ),
                cause = e
            )
            is ConnectException -> AiException(
                BalgramLocale.tr("Не удалось подключиться к серверу API.", "Could not connect to the API server."),
                cause = e
            )
            else -> AiException(
                e.message?.takeIf { it.isNotBlank() }
                    ?: BalgramLocale.tr("Неизвестная ошибка сети.", "Unknown network error."),
                cause = e
            )
        }
    }
}
