package com.balgram.pure.ai

import android.content.Context
import org.telegram.messenger.MessageObject
import org.telegram.ui.ActionBar.BaseFragment

/**
 * `lite`-tier no-op stub matching the public surface of `src/full` [BalgramAiSheetHelper].
 */
object BalgramAiSheetHelper {

    @JvmStatic
    @JvmOverloads
    fun getMessageText(
        messageObject: MessageObject?,
        groupedMessages: MessageObject.GroupedMessages? = null
    ): String = ""

    @JvmStatic
    fun showMessageActionSheet(
        fragment: BaseFragment?,
        messageObject: MessageObject?,
        groupedMessages: MessageObject.GroupedMessages?,
        onInsertText: (String) -> Unit
    ) = Unit

    @JvmStatic
    fun showChatSummarySheet(
        fragment: BaseFragment?,
        messages: List<MessageObject>?,
        currentAccount: Int,
        chatTitle: String?,
        onInsertText: (String) -> Unit
    ) = Unit

    @JvmStatic
    @JvmOverloads
    fun collectRecentMessagesTranscript(
        messages: List<MessageObject>?,
        currentAccount: Int,
        limit: Int = 30
    ): String = ""

    @JvmStatic
    @JvmOverloads
    fun showAiResultSheet(
        context: Context,
        title: String,
        subtitle: String? = null,
        prompt: String,
        systemPromptOverride: String? = null,
        onInsertText: ((String) -> Unit)? = null
    ) = Unit

    @JvmStatic
    fun tryHandleInlineAiPrefix(
        context: Context?,
        currentText: CharSequence?,
        onReplaceText: (CharSequence) -> Unit
    ): Boolean = false
}
