package com.balgram.pure.speech

import org.telegram.messenger.MessageObject
import org.telegram.ui.ActionBar.BaseFragment

/**
 * `lite`-tier no-op stub matching the public surface of `src/full` [BalgramSttSheetHelper].
 */
object BalgramSttSheetHelper {

    @JvmStatic
    fun isTranscribableMessage(msg: MessageObject?): Boolean = false

    @JvmStatic
    fun tryHandleLocalTranscribe(messageObject: MessageObject?): Boolean = false

    @JvmStatic
    @JvmOverloads
    fun showTranscribeSheet(
        fragment: BaseFragment?,
        messageObject: MessageObject?,
        onInsertText: ((String) -> Unit)? = null
    ) = Unit
}
