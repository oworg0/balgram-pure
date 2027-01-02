package com.balgram.pure.speech

import android.content.Context

/**
 * `lite`-tier no-op stub matching the public surface of `src/full` [BalgramTtsManager].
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

    @JvmStatic
    fun addListener(listener: StateListener) = Unit

    @JvmStatic
    fun removeListener(listener: StateListener) = Unit

    @JvmStatic
    fun isSpeaking(): Boolean = false

    @JvmStatic
    fun getCurrentMessageKey(): String? = null

    @JvmStatic
    fun isSpeakingMessage(messageKey: String?): Boolean = false

    @JvmStatic
    fun loadAvailableVoices(context: Context, callback: (List<VoiceOption>) -> Unit) {
        callback(emptyList())
    }

    @JvmStatic
    @JvmOverloads
    fun speakMessage(
        context: Context,
        messageKey: String,
        text: String,
        onError: ((String) -> Unit)? = null
    ) = Unit

    @JvmStatic
    @JvmOverloads
    fun speakSample(context: Context, onError: ((String) -> Unit)? = null) = Unit

    @JvmStatic
    fun stop() = Unit
}
