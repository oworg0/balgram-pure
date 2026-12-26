package com.balgram.pure.utils

import android.content.Context
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.i18n.BalgramLocale
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.MessagesController
import org.telegram.messenger.support.LongSparseIntArray
import org.telegram.tgnet.ConnectionsManager
import org.telegram.tgnet.TLRPC
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ChatActivity

/**
 * Core Stage 4 utility helpers for balGram Pure.
 * Handles >100 message selection/batching, action confirmations,
 * blocked bots filtering, ID & DC formatting, number rounding,
 * time with seconds, and Zalgo filtering.
 */
object BalgramChatUtils {

    const val STOCK_MAX_SELECTED_MESSAGES = 100
    const val EXTENDED_MAX_SELECTED_MESSAGES = 1000
    private const val MAX_COMBINING_PER_CHAR = 2

    // --- Item 17: Selection >100 messages ---

    @JvmStatic
    fun getMaxSelectedMessages(): Int {
        return if (BalgramConfig.isUnlimitedSelectionEnabled()) {
            EXTENDED_MAX_SELECTED_MESSAGES
        } else {
            STOCK_MAX_SELECTED_MESSAGES
        }
    }

    /**
     * Safely splits large deleteMessages requests (>100 IDs) into batches of 100
     * so Telegram API accepts them cleanly.
     * Returns true if the request was split and dispatched as batches.
     */
    @JvmStatic
    fun maybeSplitDeleteMessages(
        controller: MessagesController,
        messages: ArrayList<Int>?,
        randoms: ArrayList<Long>?,
        encryptedChat: TLRPC.EncryptedChat?,
        dialogId: Long,
        forAll: Boolean,
        mode: Int,
        cacheOnly: Boolean,
        taskId: Long,
        topicId: Int
    ): Boolean {
        if (messages == null || taskId != 0L || cacheOnly || messages.size <= STOCK_MAX_SELECTED_MESSAGES) {
            return false
        }
        var offset = 0
        while (offset < messages.size) {
            val end = (offset + STOCK_MAX_SELECTED_MESSAGES).coerceAtMost(messages.size)
            val batch = ArrayList<Int>(messages.subList(offset, end))
            val batchRandoms = if (randoms != null && randoms.size == messages.size) {
                ArrayList<Long>(randoms.subList(offset, end))
            } else {
                null
            }
            controller.deleteMessages(batch, batchRandoms, encryptedChat, dialogId, forAll, mode, false, 0L, null, topicId)
            offset = end
        }
        return true
    }

    // --- Item 18: Action confirmations ---

    @JvmStatic
    fun confirmCallIfNeeded(context: Context?, targetName: String?, isVideo: Boolean, onConfirm: Runnable) {
        if (context == null || !BalgramConfig.isConfirmCalls()) {
            onConfirm.run()
            return
        }
        val kind = if (isVideo) BalgramLocale.tr("видеозвонок", "video call") else BalgramLocale.tr("аудиозвонок", "voice call")
        val msg = if (!targetName.isNullOrBlank()) {
            BalgramLocale.trFmt("Начать %s с «%s»?", "Start a %s with “%s”?", kind, targetName)
        } else {
            BalgramLocale.trFmt("Начать %s?", "Start a %s?", kind)
        }
        showConfirmDialog(
            context = context,
            title = BalgramLocale.tr("Подтверждение звонка", "Confirm Call"),
            message = msg,
            positive = BalgramLocale.tr("Позвонить", "Call"),
            onConfirm = onConfirm
        )
    }

    @JvmStatic
    fun confirmStickerIfNeeded(context: Context?, onConfirm: Runnable) {
        if (context == null || !BalgramConfig.isConfirmSendStickers()) {
            onConfirm.run()
            return
        }
        showConfirmDialog(
            context = context,
            title = BalgramLocale.tr("Отправить стикер?", "Send sticker?"),
            message = BalgramLocale.tr("Подтвердите отправку выбранного стикера в этот чат.", "Confirm sending the selected sticker to this chat."),
            positive = BalgramLocale.tr("Отправить", "Send"),
            onConfirm = onConfirm
        )
    }

    @JvmStatic
    fun confirmGifIfNeeded(context: Context?, onConfirm: Runnable) {
        if (context == null || !BalgramConfig.isConfirmSendGifs()) {
            onConfirm.run()
            return
        }
        showConfirmDialog(
            context = context,
            title = BalgramLocale.tr("Отправить GIF?", "Send GIF?"),
            message = BalgramLocale.tr("Подтвердите отправку выбранной анимации в этот чат.", "Confirm sending the selected animation to this chat."),
            positive = BalgramLocale.tr("Отправить", "Send"),
            onConfirm = onConfirm
        )
    }

    @JvmStatic
    fun confirmVoiceVideoIfNeeded(context: Context?, isVideoNote: Boolean, onConfirm: Runnable) {
        if (context == null || !BalgramConfig.isConfirmSendVoiceVideo()) {
            onConfirm.run()
            return
        }
        val title = if (isVideoNote) {
            BalgramLocale.tr("Отправить видеосообщение?", "Send video message?")
        } else {
            BalgramLocale.tr("Отправить голосовое сообщение?", "Send voice message?")
        }
        showConfirmDialog(
            context = context,
            title = title,
            message = BalgramLocale.tr("Подтвердите отправку записи в этот чат.", "Confirm sending this recording to this chat."),
            positive = BalgramLocale.tr("Отправить", "Send"),
            onConfirm = onConfirm
        )
    }

    @JvmStatic
    fun confirmOpenLinkIfNeeded(context: Context?, url: String?, onConfirm: Runnable) {
        if (context == null || !BalgramConfig.isConfirmOpenLinks()) {
            onConfirm.run()
            return
        }
        val target = url?.take(120).orEmpty()
        showConfirmDialog(
            context = context,
            title = BalgramLocale.tr("Перейти по ссылке?", "Open link?"),
            message = if (target.isNotEmpty()) target else BalgramLocale.tr("Открыть внешнюю ссылку?", "Open external link?"),
            positive = BalgramLocale.tr("Открыть", "Open"),
            onConfirm = onConfirm
        )
    }

    private fun showConfirmDialog(
        context: Context,
        title: String,
        message: String,
        positive: String,
        onConfirm: Runnable
    ) {
        try {
            AlertDialog.Builder(context)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton(positive) { _, _ -> onConfirm.run() }
                .setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
                .show()
        } catch (_: Throwable) {
            onConfirm.run()
        }
    }

    // --- Item 19: Hide bots in blocked list ---

    @JvmStatic
    fun getVisibleBlockedPeerIds(
        controller: MessagesController,
        blockedPeers: LongSparseIntArray?
    ): ArrayList<Long> {
        val result = ArrayList<Long>()
        if (blockedPeers == null) return result
        val hideBots = BalgramConfig.isHideBotsInBlocked()
        for (i in 0 until blockedPeers.size()) {
            val peerId = blockedPeers.keyAt(i)
            if (hideBots && peerId > 0L) {
                val user = controller.getUser(peerId)
                if (user != null && user.bot) {
                    continue
                }
            }
            result.add(peerId)
        }
        return result
    }

    // --- Quick tweaks: ID & DC ---

    @JvmStatic
    fun getIdDcFormatted(
        userId: Long,
        chatId: Long,
        user: TLRPC.User?,
        chat: TLRPC.Chat?
    ): String? {
        val mode = BalgramConfig.getShowIdAndDcMode()
        if (mode == BalgramConfig.ID_DC_OFF) return null

        val isBotApi = mode == BalgramConfig.ID_DC_BOT_API
        val displayId: Long
        val dcId: Int

        if (userId != 0L) {
            displayId = userId
            dcId = user?.photo?.dc_id ?: 0
        } else if (chatId != 0L) {
            displayId = if (isBotApi) {
                if (chat != null && (chat.broadcast || chat.megagroup)) {
                    -1000000000000L - chatId
                } else {
                    -chatId
                }
            } else {
                chatId
            }
            dcId = chat?.photo?.dc_id ?: 0
        } else {
            return null
        }

        return if (dcId > 0) {
            "$displayId  •  DC $dcId"
        } else {
            displayId.toString()
        }
    }

    @JvmStatic
    fun getIdDcLabel(): String {
        return when (BalgramConfig.getShowIdAndDcMode()) {
            BalgramConfig.ID_DC_BOT_API -> BalgramLocale.tr("ID и DC (Bot API)", "ID & DC (Bot API)")
            else -> BalgramLocale.tr("ID и DC", "ID & DC")
        }
    }

    // --- Quick tweaks: Disable number rounding ---

    @JvmStatic
    fun formatWholeNumberIfDisabled(value: Int): String? {
        if (!BalgramConfig.isDisableNumberRounding()) return null
        return AndroidUtilities.formatCount(value)
    }

    // --- Quick tweaks: Format time with seconds ---

    @JvmStatic
    fun shouldFormatTimeWithSeconds(): Boolean = BalgramConfig.isFormatTimeWithSeconds()

    // --- Quick tweaks: Zalgo filter ---

    @JvmStatic
    fun filterZalgo(text: String?): String? {
        if (text == null || !BalgramConfig.isZalgoFilterEnabled()) return text
        if (text.length < 3) return text

        var combiningCount = 0
        var sb: StringBuilder? = null
        val len = text.length
        for (i in 0 until len) {
            val c = text[i]
            val type = Character.getType(c)
            val isCombining = type == Character.NON_SPACING_MARK.toInt() ||
                type == Character.ENCLOSING_MARK.toInt() ||
                type == Character.COMBINING_SPACING_MARK.toInt()

            if (isCombining) {
                combiningCount++
                if (combiningCount > MAX_COMBINING_PER_CHAR) {
                    if (sb == null) {
                        sb = StringBuilder(len)
                        sb.append(text, 0, i)
                    }
                    continue
                }
            } else {
                combiningCount = 0
            }
            sb?.append(c)
        }
        return sb?.toString() ?: text
    }

    @JvmStatic
    fun filterZalgoCharSequence(cs: CharSequence?): CharSequence? {
        if (cs == null || !BalgramConfig.isZalgoFilterEnabled()) return cs
        return if (cs is String) filterZalgo(cs) else filterZalgo(cs.toString())
    }

    /**
     * Scrolls ChatActivity to the earliest existing message in the dialog (or topic root).
     */
    @JvmStatic
    fun scrollToFirstMessage(
        activity: ChatActivity,
        currentAccount: Int,
        dialogId: Long,
        threadMessageId: Long
    ) {
        if (threadMessageId > 0L) {
            activity.scrollToMessageId(threadMessageId.toInt(), 0, true, 0, true, 0)
            return
        }
        val req = TLRPC.TL_messages_getHistory().apply {
            peer = MessagesController.getInstance(currentAccount).getInputPeer(dialogId)
            offset_id = 1
            offset_date = 0
            add_offset = -2
            limit = 2
            max_id = 0
            min_id = 0
            hash = 0
        }
        ConnectionsManager.getInstance(currentAccount).sendRequest(req) { response, _ ->
            val msgs = (response as? TLRPC.messages_Messages)?.messages
            val firstId = msgs?.minByOrNull { it.id }?.id ?: 1
            AndroidUtilities.runOnUIThread {
                if (activity.parentActivity != null) {
                    activity.scrollToMessageId(firstId, 0, true, 0, true, 0)
                }
            }
        }
    }
}
