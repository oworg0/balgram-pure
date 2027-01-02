package com.balgram.pure.speech

import android.widget.FrameLayout
import org.telegram.messenger.MessageObject
import org.telegram.ui.ActionBar.BaseFragment

/**
 * `lite`-tier no-op stub matching the public surface of `src/full` [BalgramTtsSheetHelper].
 */
object BalgramTtsSheetHelper : BalgramTtsManager.StateListener {

    @JvmStatic
    fun buildMessageKey(msg: MessageObject?): String = ""

    @JvmStatic
    fun toggleSpeakMessage(
        fragment: BaseFragment?,
        hostContainer: FrameLayout?,
        messageObject: MessageObject?,
        groupedMessages: MessageObject.GroupedMessages?
    ) = Unit

    @JvmStatic
    fun stopAndHide() = Unit

    override fun onTtsStateChanged(isSpeaking: Boolean, messageKey: String?) = Unit
}
