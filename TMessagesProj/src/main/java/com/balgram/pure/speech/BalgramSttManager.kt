package com.balgram.pure.speech

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.speech.SpeechRecognizer
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.config.BalgramConfig.SttEngine
import com.balgram.pure.config.BalgramConfig.SttLanguage
import org.json.JSONObject
import org.telegram.messenger.AndroidUtilities
import java.io.BufferedReader
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException
import java.util.UUID
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

/**
 * Stage 5.2 Speech-to-Text manager.
 * Supports:
 * - Groq Whisper API (https://api.groq.com/openai/v1/audio/transcriptions)
 * - Local engine layer (Whisper .bin model storage + Android SpeechRecognizer availability + JNI bridge hook)
 */
object BalgramSttManager {

    private const val GROQ_TRANSCRIPTION_URL = "https://api.groq.com/openai/v1/audio/transcriptions"
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 90_000
    private const val MAX_AUDIO_BYTES = 25L * 1024L * 1024L // Groq Whisper API limit
    private const val MAX_LOCAL_MODEL_BYTES = 2L * 1024L * 1024L * 1024L // 2 GB cap
    private const val MODEL_DIR_NAME = "speech_models"

    private val executor = Executors.newCachedThreadPool { runnable ->
        Thread(runnable, "balgram-stt").apply { isDaemon = true }
    }

    /**
     * Extension hook for plugging in a native Whisper (.bin) JNI runtime without bundling weights in APK.
     */
    interface LocalWhisperEngine {
        fun transcribe(modelFile: File, audioFile: File, languageCode: String): String
    }

    @Volatile
    var customLocalWhisperEngine: LocalWhisperEngine? = null

    interface RequestHandle {
        fun cancel()
        fun isCancelled(): Boolean
    }

    data class SttResult(
        val text: String,
        val latencyMs: Long,
        val engineLabel: String,
        val modelLabel: String
    )

    class SttException(message: String, val httpCode: Int = 0, cause: Throwable? = null) :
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
    fun resolveEffectiveGroqKey(): String {
        val dedicated = BalgramConfig.getSttGroqApiKey().trim()
        if (dedicated.isNotEmpty()) return dedicated
        return BalgramConfig.getAiApiKey().trim()
    }

    @JvmStatic
    fun isReusingAiKey(): Boolean =
        BalgramConfig.getSttGroqApiKey().trim().isEmpty() &&
            BalgramConfig.getAiApiKey().trim().isNotEmpty()

    @JvmStatic
    fun isLocalModelLoaded(): Boolean {
        val path = BalgramConfig.getSttLocalModelPath()
        if (path.isEmpty()) return false
        val f = File(path)
        return f.exists() && f.isFile && f.length() > 0L
    }

    @JvmStatic
    fun getLocalModelSizeBytes(): Long {
        val path = BalgramConfig.getSttLocalModelPath()
        if (path.isEmpty()) return 0L
        val f = File(path)
        return if (f.exists() && f.isFile) f.length() else 0L
    }

    @JvmStatic
    fun isSystemSpeechRecognizerAvailable(context: Context): Boolean {
        return try {
            SpeechRecognizer.isRecognitionAvailable(context)
        } catch (_: Throwable) {
            false
        }
    }

    @JvmStatic
    fun importLocalModel(
        context: Context,
        uri: Uri,
        callback: (Result<Pair<String, Long>>) -> Unit
    ) {
        val appCtx = context.applicationContext
        executor.execute {
            try {
                val cr = appCtx.contentResolver
                val rawName = resolveDisplayName(appCtx, uri) ?: "whisper-model.bin"
                val sanitizedName = rawName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                    .let { if (it.endsWith(".bin", ignoreCase = true)) it else "$it.bin" }

                val dir = File(appCtx.filesDir, MODEL_DIR_NAME)
                if (!dir.exists() && !dir.mkdirs()) {
                    throw SttException("Не удалось создать папку для локальной модели.")
                }

                val target = File(dir, sanitizedName)
                var total = 0L
                val input = cr.openInputStream(uri)
                    ?: throw SttException("Не удалось открыть выбранный файл модели.")

                input.use { src ->
                    FileOutputStream(target).use { dst ->
                        val buf = ByteArray(32 * 1024)
                        while (true) {
                            val read = src.read(buf)
                            if (read <= 0) break
                            total += read
                            if (total > MAX_LOCAL_MODEL_BYTES) {
                                target.delete()
                                throw SttException("Файл модели слишком большой (>2 ГБ).")
                            }
                            dst.write(buf, 0, read)
                        }
                        dst.flush()
                    }
                }
                if (total <= 0L) {
                    target.delete()
                    throw SttException("Выбранный файл пуст.")
                }

                dir.listFiles()?.forEach { f ->
                    if (f.absolutePath != target.absolutePath) {
                        try {
                            f.delete()
                        } catch (_: Throwable) {
                        }
                    }
                }

                AndroidUtilities.runOnUIThread {
                    BalgramConfig.setSttLocalModelPath(target.absolutePath)
                    BalgramConfig.setSttLocalModelName(rawName)
                    callback(Result.success(rawName to total))
                }
            } catch (e: Throwable) {
                AndroidUtilities.runOnUIThread {
                    callback(Result.failure(if (e is SttException) e else SttException(e.message ?: "Ошибка импорта модели", cause = e)))
                }
            }
        }
    }

    @JvmStatic
    fun deleteLocalModel(context: Context) {
        val path = BalgramConfig.getSttLocalModelPath()
        BalgramConfig.setSttLocalModelPath("")
        BalgramConfig.setSttLocalModelName("")
        val appCtx = context.applicationContext
        executor.execute {
            try {
                if (path.isNotEmpty()) File(path).delete()
                val dir = File(appCtx.filesDir, MODEL_DIR_NAME)
                if (dir.exists()) {
                    dir.listFiles()?.forEach { it.delete() }
                }
            } catch (_: Throwable) {
            }
        }
    }

    @JvmStatic
    fun transcribeFile(
        context: Context,
        audioFile: File,
        callback: (Result<SttResult>) -> Unit
    ): RequestHandle {
        val handle = InternalHandle()
        val engine = BalgramConfig.getSttEngine()
        val lang = BalgramConfig.getSttLanguage()

        executor.execute {
            val startedAt = System.currentTimeMillis()
            try {
                if (!audioFile.exists() || !audioFile.isFile || audioFile.length() <= 0L) {
                    throw SttException("Аудиофайл сообщения не найден или ещё не загружен.")
                }

                val result = when (engine) {
                    SttEngine.GROQ -> transcribeViaGroq(audioFile, lang, startedAt, handle)
                    SttEngine.LOCAL -> transcribeViaLocalLayer(context.applicationContext, audioFile, lang, startedAt)
                }

                if (handle.isCancelled()) return@execute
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

    private fun transcribeViaGroq(
        audioFile: File,
        lang: SttLanguage,
        startedAt: Long,
        handle: InternalHandle
    ): SttResult {
        val apiKey = resolveEffectiveGroqKey()
        if (apiKey.isEmpty()) {
            throw SttException("Укажите API-ключ Groq в настройках «Речь (STT и TTS)» или в AI-ассистенте.")
        }
        if (audioFile.length() > MAX_AUDIO_BYTES) {
            throw SttException("Файл превышает лимит Groq Whisper (25 МБ).")
        }

        val modelId = BalgramConfig.getSttGroqModel().id
        val boundary = "----BalgramStt${UUID.randomUUID().toString().replace("-", "")}"
        val mime = guessAudioMime(audioFile.name)
        val safeFileName = ensureSupportedExtension(audioFile.name)

        if (handle.isCancelled()) throw SttException("Распознавание отменено.")

        val conn = (URL(GROQ_TRANSCRIPTION_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            doInput = true
            useCaches = false
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Authorization", "Bearer $apiKey")
            setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "balGramPure/STT")
            setChunkedStreamingMode(16 * 1024)
        }
        handle.connectionRef.set(conn)

        DataOutputStream(conn.outputStream).use { out ->
            fun writeField(name: String, value: String) {
                out.writeBytes("--$boundary\r\n")
                out.writeBytes("Content-Disposition: form-data; name=\"$name\"\r\n\r\n")
                out.write(value.toByteArray(Charsets.UTF_8))
                out.writeBytes("\r\n")
            }

            writeField("model", modelId)
            writeField("response_format", "json")
            if (lang != SttLanguage.AUTO) {
                writeField("language", lang.code)
            }

            out.writeBytes("--$boundary\r\n")
            out.writeBytes("Content-Disposition: form-data; name=\"file\"; filename=\"$safeFileName\"\r\n")
            out.writeBytes("Content-Type: $mime\r\n\r\n")

            FileInputStream(audioFile).use { fis ->
                val buf = ByteArray(16 * 1024)
                while (true) {
                    if (handle.isCancelled()) throw SttException("Распознавание отменено.")
                    val read = fis.read(buf)
                    if (read <= 0) break
                    out.write(buf, 0, read)
                }
            }
            out.writeBytes("\r\n--$boundary--\r\n")
            out.flush()
        }

        val code = conn.responseCode
        val raw = readResponseBody(conn, code)
        if (code !in 200..299) {
            throw buildHttpError(code, raw)
        }
        if (raw.isBlank()) {
            throw SttException("Сервер вернул пустой ответ.")
        }
        val text = try {
            JSONObject(raw).optString("text", "").trim()
        } catch (_: Throwable) {
            raw.trim()
        }
        if (text.isEmpty()) {
            throw SttException("Речь не распознана (пустой результат).")
        }
        val latency = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
        return SttResult(
            text = text,
            latencyMs = latency,
            engineLabel = "Groq Whisper",
            modelLabel = modelId
        )
    }

    private fun transcribeViaLocalLayer(
        context: Context,
        audioFile: File,
        lang: SttLanguage,
        startedAt: Long
    ): SttResult {
        val modelLoaded = isLocalModelLoaded()
        val nativeBridge = customLocalWhisperEngine
        if (modelLoaded && nativeBridge != null) {
            val modelFile = File(BalgramConfig.getSttLocalModelPath())
            val text = nativeBridge.transcribe(modelFile, audioFile, if (lang == SttLanguage.AUTO) "" else lang.code).trim()
            if (text.isEmpty()) {
                throw SttException("Локальная модель не распознала речь в этом сообщении.")
            }
            val latency = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)
            return SttResult(
                text = text,
                latencyMs = latency,
                engineLabel = "Локальный Whisper",
                modelLabel = BalgramConfig.getSttLocalModelName().ifBlank { modelFile.name }
            )
        }

        val hasSysRecognizer = isSystemSpeechRecognizerAvailable(context)
        if (!modelLoaded) {
            throw SttException(
                buildString {
                    append("Локальная модель Whisper (.bin) не загружена.")
                    append("\nИмпортируйте файл модели в разделе «Речь (STT и TTS)»")
                    if (hasSysRecognizer) {
                        append(" (системный распознаватель доступен для живой диктовки)")
                    }
                    append(" или выберите движок «Groq Whisper API» для мгновенной расшифровки файлов.")
                }
            )
        }
        val modelName = BalgramConfig.getSttLocalModelName().ifBlank { "model.bin" }
        throw SttException(
            "Модель «$modelName» сохранена и готова во внутреннем хранилище, однако нативный модуль декодирования Whisper не встроен в этот APK. Переключитесь на «Groq Whisper API» для расшифровки аудиофайлов."
        )
    }

    private fun guessAudioMime(name: String): String {
        val lower = name.lowercase()
        return when {
            lower.endsWith(".ogg") || lower.endsWith(".oga") || lower.endsWith(".opus") -> "audio/ogg"
            lower.endsWith(".mp4") || lower.endsWith(".m4v") -> "video/mp4"
            lower.endsWith(".m4a") -> "audio/m4a"
            lower.endsWith(".mp3") -> "audio/mpeg"
            lower.endsWith(".wav") -> "audio/wav"
            lower.endsWith(".webm") -> "audio/webm"
            lower.endsWith(".flac") -> "audio/flac"
            else -> "audio/ogg"
        }
    }

    private fun ensureSupportedExtension(name: String): String {
        val lower = name.lowercase()
        val ok = listOf(".flac", ".mp3", ".mp4", ".mpeg", ".mpga", ".m4a", ".ogg", ".opus", ".wav", ".webm")
            .any { lower.endsWith(it) }
        return if (ok) name else "${name.substringBeforeLast('.')}.ogg"
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        } catch (_: Throwable) {
            null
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
            while (true) {
                val read = reader.read(buf)
                if (read <= 0) break
                sb.append(buf, 0, read)
            }
        }
        return sb.toString()
    }

    private fun buildHttpError(code: Int, rawBody: String): SttException {
        val detail = try {
            val root = JSONObject(rawBody)
            val err = root.opt("error")
            when (err) {
                is JSONObject -> err.optString("message", "").takeIf { it.isNotBlank() }
                is String -> err.takeIf { it.isNotBlank() }
                else -> root.optString("message", "").takeIf { it.isNotBlank() }
            }
        } catch (_: Throwable) {
            null
        }
        val base = when (code) {
            401 -> "Ошибка авторизации Groq (HTTP 401): проверьте API-ключ"
            403 -> "Доступ запрещён (HTTP 403): проверьте API-ключ или регион"
            413 -> "Аудиофайл слишком большой (HTTP 413)"
            429 -> "Превышен лимит запросов Groq (HTTP 429)"
            in 500..599 -> "Ошибка сервера Groq (HTTP $code)"
            else -> "Ошибка распознавания (HTTP $code)"
        }
        return SttException(if (!detail.isNullOrBlank()) "$base.\n$detail" else "$base.", httpCode = code)
    }

    private fun toFriendlyException(e: Throwable): SttException = when (e) {
        is SttException -> e
        is SocketTimeoutException -> SttException("Превышено время ожидания ответа от Groq Whisper.", cause = e)
        is UnknownHostException -> SttException("Нет доступа к серверу Groq. Проверьте интернет.", cause = e)
        is ConnectException -> SttException("Не удалось подключиться к серверу распознавания.", cause = e)
        else -> SttException(e.message?.takeIf { it.isNotBlank() } ?: "Неизвестная ошибка распознавания.", cause = e)
    }

    @JvmStatic
    fun formatSizeMb(bytes: Long): String {
        if (bytes <= 0L) return "0 МБ"
        return if (bytes >= 1024L * 1024L) {
            String.format("%.1f МБ", bytes / (1024.0 * 1024.0))
        } else {
            "${(bytes / 1024L).coerceAtLeast(1L)} КБ"
        }
    }
}
