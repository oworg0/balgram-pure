package com.balgram.pure.speech

import android.content.Context
import android.net.Uri
import java.io.File

/**
 * `lite`-tier no-op stub matching the public surface of `src/full` [BalgramSttManager].
 */
object BalgramSttManager {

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

    private object CancelledHandle : RequestHandle {
        override fun cancel() = Unit
        override fun isCancelled(): Boolean = true
    }

    @JvmStatic
    fun resolveEffectiveGroqKey(): String = ""

    @JvmStatic
    fun isReusingAiKey(): Boolean = false

    @JvmStatic
    fun isLocalModelLoaded(): Boolean = false

    @JvmStatic
    fun getLocalModelSizeBytes(): Long = 0L

    @JvmStatic
    fun isSystemSpeechRecognizerAvailable(context: Context): Boolean = false

    @JvmStatic
    fun importLocalModel(
        context: Context,
        uri: Uri,
        callback: (Result<Pair<String, Long>>) -> Unit
    ) {
        callback(Result.failure(SttException("STT is unavailable in Lite builds.")))
    }

    @JvmStatic
    fun deleteLocalModel(context: Context) = Unit

    @JvmStatic
    fun transcribeFile(
        context: Context,
        audioFile: File,
        callback: (Result<SttResult>) -> Unit
    ): RequestHandle {
        callback(Result.failure(SttException("STT is unavailable in Lite builds.")))
        return CancelledHandle
    }

    @JvmStatic
    fun formatSizeMb(bytes: Long): String = "0 MB"
}
