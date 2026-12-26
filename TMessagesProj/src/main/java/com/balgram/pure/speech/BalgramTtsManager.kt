package com.balgram.pure.speech

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.i18n.BalgramLocale
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.ApplicationLoader
import java.util.Locale
import java.util.concurrent.CopyOnWriteArraySet
import java.util.concurrent.atomic.AtomicInteger

/**
 * Fully local Android TextToSpeech manager for Stage 5.2 (п. 25).
 * Features:
 * - Voice / language selection from installed system voices
 * - Adjustable speech rate (0.5x–2.0x) and pitch (0.5x–1.5x)
 * - Automatic chunking for long messages
 * - Active message tracking & state listeners for compact "Стоп" UI
 */
object BalgramTtsManager {

    interface StateListener {
        fun onTtsStateChanged(isSpeaking: Boolean, messageKey: String?)
    }

    data class VoiceOption(
        val voiceName: String,
        val displayTitle: String,
        val localeTag: String,
        val isNetwork: Boolean
    )

    private const val UTTERANCE_PREFIX = "balgram_tts_"

    private val listeners = CopyOnWriteArraySet<StateListener>()
    private val pendingActions = ArrayList<() -> Unit>()
    private val idCounter = AtomicInteger(1)

    @Volatile
    private var tts: TextToSpeech? = null

    @Volatile
    private var initialized = false

    @Volatile
    private var initializing = false

    @Volatile
    private var initFailed = false

    @Volatile
    private var speaking = false

    @Volatile
    private var currentMessageKey: String? = null

    @Volatile
    private var activeRunId: Int = 0

    @Volatile
    private var remainingChunks: Int = 0

    @JvmStatic
    fun addListener(listener: StateListener) {
        listeners.add(listener)
    }

    @JvmStatic
    fun removeListener(listener: StateListener) {
        listeners.remove(listener)
    }

    @JvmStatic
    fun isSpeaking(): Boolean = speaking

    @JvmStatic
    fun getCurrentMessageKey(): String? = if (speaking) currentMessageKey else null

    @JvmStatic
    fun isSpeakingMessage(messageKey: String?): Boolean =
        speaking && messageKey != null && messageKey == currentMessageKey

    private fun ensureInitialized(context: Context?, onReady: (Boolean) -> Unit) {
        val ctx = context?.applicationContext ?: ApplicationLoader.applicationContext
        if (ctx == null) {
            onReady(false)
            return
        }
        synchronized(this) {
            if (initialized && tts != null) {
                onReady(true)
                return
            }
            if (initFailed) {
                // Retry once more if requested explicitly
                initFailed = false
            }
            pendingActions.add { onReady(initialized && tts != null) }
            if (initializing) return
            initializing = true
        }

        AndroidUtilities.runOnUIThread {
            try {
                tts = TextToSpeech(ctx) { status ->
                    AndroidUtilities.runOnUIThread {
                        val ok = status == TextToSpeech.SUCCESS && tts != null
                        if (ok) {
                            attachUtteranceListener(tts!!)
                        }
                        val toRun: List<() -> Unit>
                        synchronized(this) {
                            initializing = false
                            initialized = ok
                            initFailed = !ok
                            toRun = ArrayList(pendingActions)
                            pendingActions.clear()
                        }
                        toRun.forEach { it.invoke() }
                    }
                }
            } catch (_: Throwable) {
                val toRun: List<() -> Unit>
                synchronized(this) {
                    initializing = false
                    initialized = false
                    initFailed = true
                    toRun = ArrayList(pendingActions)
                    pendingActions.clear()
                }
                toRun.forEach { it.invoke() }
            }
        }
    }

    private fun attachUtteranceListener(engine: TextToSpeech) {
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                if (utteranceId == null || !utteranceId.startsWith("${UTTERANCE_PREFIX}${activeRunId}_")) return
                AndroidUtilities.runOnUIThread {
                    if (!speaking) {
                        speaking = true
                        notifyListeners()
                    }
                }
            }

            override fun onDone(utteranceId: String?) {
                if (utteranceId == null || !utteranceId.startsWith("${UTTERANCE_PREFIX}${activeRunId}_")) return
                AndroidUtilities.runOnUIThread {
                    remainingChunks = (remainingChunks - 1).coerceAtLeast(0)
                    if (remainingChunks == 0) {
                        speaking = false
                        currentMessageKey = null
                        notifyListeners()
                    }
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                handleError(utteranceId)
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                handleError(utteranceId)
            }

            override fun onStop(utteranceId: String?, interrupted: Boolean) {
                if (utteranceId == null || !utteranceId.startsWith("${UTTERANCE_PREFIX}${activeRunId}_")) return
                AndroidUtilities.runOnUIThread {
                    speaking = false
                    currentMessageKey = null
                    remainingChunks = 0
                    notifyListeners()
                }
            }

            private fun handleError(utteranceId: String?) {
                if (utteranceId == null || !utteranceId.startsWith("${UTTERANCE_PREFIX}${activeRunId}_")) return
                AndroidUtilities.runOnUIThread {
                    speaking = false
                    currentMessageKey = null
                    remainingChunks = 0
                    notifyListeners()
                }
            }
        })
    }

    @JvmStatic
    fun loadAvailableVoices(context: Context, callback: (List<VoiceOption>) -> Unit) {
        ensureInitialized(context) { ok ->
            if (!ok) {
                callback(emptyList())
                return@ensureInitialized
            }
            val engine = tts ?: run {
                callback(emptyList())
                return@ensureInitialized
            }
            val voices = try {
                engine.voices?.toList().orEmpty()
            } catch (_: Throwable) {
                emptyList()
            }
            val defaultLang = Locale.getDefault().language
            val options = voices
                .filter { it.locale != null && it.name != null }
                .sortedWith(
                    compareByDescending<Voice> { it.locale.language.equals(defaultLang, ignoreCase = true) }
                        .thenByDescending { it.locale.language.equals("ru", ignoreCase = true) }
                        .thenByDescending { it.locale.language.equals("en", ignoreCase = true) }
                        .thenBy { it.isNetworkConnectionRequired }
                        .thenBy { it.locale.displayName }
                        .thenBy { it.name }
                )
                .map { voice ->
                    val activeLoc = BalgramLocale.activeLocale()
                    val langDisplay = voice.locale.getDisplayName(activeLoc).replaceFirstChar {
                        if (it.isLowerCase()) it.titlecase(activeLoc) else it.toString()
                    }
                    val tag = if (voice.isNetworkConnectionRequired) {
                        BalgramLocale.tr("онлайн", "online")
                    } else {
                        BalgramLocale.tr("офлайн", "offline")
                    }
                    VoiceOption(
                        voiceName = voice.name,
                        displayTitle = "$langDisplay · ${voice.name.takeLast(14)} ($tag)",
                        localeTag = voice.locale.toLanguageTag(),
                        isNetwork = voice.isNetworkConnectionRequired
                    )
                }
            callback(options)
        }
    }

    @JvmStatic
    fun speakMessage(
        context: Context,
        messageKey: String,
        text: String,
        onError: ((String) -> Unit)? = null
    ) {
        val clean = text.trim()
        if (clean.isEmpty()) {
            onError?.invoke(
                BalgramLocale.tr(
                    "В сообщении нет текста для озвучки.",
                    "This message has no text to read aloud."
                )
            )
            return
        }
        if (isSpeakingMessage(messageKey)) {
            stop()
            return
        }
        ensureInitialized(context) { ok ->
            if (!ok) {
                onError?.invoke(
                    BalgramLocale.tr(
                        "Не удалось запустить системный синтез речи (TTS).",
                        "Failed to start system text-to-speech (TTS)."
                    )
                )
                return@ensureInitialized
            }
            val engine = tts ?: run {
                onError?.invoke(BalgramLocale.tr("Движок TTS недоступен.", "TTS engine is unavailable."))
                return@ensureInitialized
            }

            try {
                engine.stop()
                applyVoiceAndParams(engine)

                val maxLen = try {
                    TextToSpeech.getMaxSpeechInputLength().coerceIn(500, 3900)
                } catch (_: Throwable) {
                    3500
                }
                val chunks = splitIntoChunks(clean, maxLen)
                if (chunks.isEmpty()) {
                    onError?.invoke(BalgramLocale.tr("Текст для озвучки пуст.", "No text to read aloud."))
                    return@ensureInitialized
                }

                val runId = idCounter.incrementAndGet()
                activeRunId = runId
                remainingChunks = chunks.size
                currentMessageKey = messageKey
                speaking = true
                notifyListeners()

                chunks.forEachIndexed { idx, chunk ->
                    val mode = if (idx == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
                    val params = Bundle()
                    val uid = "${UTTERANCE_PREFIX}${runId}_$idx"
                    val res = engine.speak(chunk, mode, params, uid)
                    if (res == TextToSpeech.ERROR) {
                        speaking = false
                        currentMessageKey = null
                        remainingChunks = 0
                        notifyListeners()
                        onError?.invoke(BalgramLocale.tr("Ошибка воспроизведения TTS.", "TTS playback error."))
                        return@ensureInitialized
                    }
                }
            } catch (e: Throwable) {
                speaking = false
                currentMessageKey = null
                remainingChunks = 0
                notifyListeners()
                onError?.invoke(
                    e.message ?: BalgramLocale.tr("Ошибка озвучки сообщения.", "Failed to read message aloud.")
                )
            }
        }
    }

    @JvmStatic
    fun speakSample(context: Context, onError: ((String) -> Unit)? = null) {
        val voiceName = BalgramConfig.getTtsVoiceName().lowercase()
        val sample = when {
            voiceName.startsWith("en") -> "Hello! This is a local voice synthesis check."
            voiceName.startsWith("ru") -> "Привет! Это проверка локальной озвучки сообщений."
            else -> BalgramLocale.tr(
                "Привет! Это проверка локальной озвучки сообщений.",
                "Hello! This is a local voice synthesis check."
            )
        }
        speakMessage(context, "__tts_sample__", sample, onError)
    }

    @JvmStatic
    fun stop() {
        val wasSpeaking = speaking || currentMessageKey != null
        speaking = false
        currentMessageKey = null
        remainingChunks = 0
        activeRunId = idCounter.incrementAndGet()
        try {
            tts?.stop()
        } catch (_: Throwable) {
        }
        if (wasSpeaking) {
            notifyListeners()
        }
    }

    private fun applyVoiceAndParams(engine: TextToSpeech) {
        val rate = BalgramConfig.getTtsSpeechRate().coerceIn(0.5f, 2.0f)
        val pitch = BalgramConfig.getTtsPitch().coerceIn(0.5f, 1.5f)
        engine.setSpeechRate(rate)
        engine.setPitch(pitch)

        val preferredVoice = BalgramConfig.getTtsVoiceName()
        if (preferredVoice.isNotEmpty()) {
            val match = try {
                engine.voices?.firstOrNull { it.name == preferredVoice }
            } catch (_: Throwable) {
                null
            }
            if (match != null) {
                try {
                    engine.voice = match
                    return
                } catch (_: Throwable) {
                }
            }
        }

        try {
            val sysLocale = Locale.getDefault()
            val status = engine.isLanguageAvailable(sysLocale)
            if (status >= TextToSpeech.LANG_AVAILABLE) {
                engine.language = sysLocale
            } else {
                engine.language = Locale.forLanguageTag("ru-RU")
            }
        } catch (_: Throwable) {
        }
    }

    private fun splitIntoChunks(text: String, maxLen: Int): List<String> {
        if (text.length <= maxLen) return listOf(text)
        val out = ArrayList<String>()
        var start = 0
        while (start < text.length) {
            val end = (start + maxLen).coerceAtMost(text.length)
            if (end == text.length) {
                out.add(text.substring(start, end).trim())
                break
            }
            var split = text.lastIndexOf('.', end)
            if (split <= start + maxLen / 2) split = text.lastIndexOf(' ', end)
            if (split <= start) split = end
            val chunk = text.substring(start, split).trim()
            if (chunk.isNotEmpty()) out.add(chunk)
            start = (if (split == end) end else split + 1)
        }
        return out
    }

    private fun notifyListeners() {
        val sp = speaking
        val key = currentMessageKey
        AndroidUtilities.runOnUIThread {
            listeners.forEach { it.onTtsStateChanged(sp, key) }
        }
    }
}
