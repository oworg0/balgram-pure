package com.balgram.pure.data.ayu

import android.content.Context
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.i18n.BalgramLocale
import org.telegram.messenger.DialogObject
import org.telegram.messenger.MessagesController
import org.telegram.tgnet.ConnectionsManager
import org.telegram.tgnet.TLObject
import org.telegram.tgnet.TLRPC
import org.telegram.tgnet.tl.TL_account
import org.telegram.tgnet.tl.TL_stories
import org.telegram.ui.ActionBar.AlertDialog

import java.util.Collections
import java.util.IdentityHashMap

/**
 * Ghost Mode interceptors for AyuGram.
 * Blocks outgoing read/typing/online/story-view requests cleanly in ConnectionsManager,
 * provides story-open confirmation dialog, mark-read-on-interact bypass,
 * and silent / auto-scheduled sending helpers.
 */
object AyuGhostManager {

    private val whitelistedRequests: MutableSet<TLObject> =
        Collections.newSetFromMap(IdentityHashMap())
    private val bypassStoryConfirm = ThreadLocal<Boolean>()

    private fun consumeWhitelisted(req: TLObject): Boolean {
        synchronized(whitelistedRequests) {
            return whitelistedRequests.remove(req)
        }
    }

    @JvmStatic
    fun isGhostActive(): Boolean = BalgramConfig.isInitialized() && BalgramConfig.isAyuGhostEnabled()

    @JvmStatic
    fun shouldBlockRequest(req: TLObject?): Boolean {
        if (req == null || !isGhostActive()) return false

        // Don't send read receipts
        if (BalgramConfig.isAyuGhostDontReadMessages()) {
            if (req is TLRPC.TL_messages_readHistory ||
                req is TLRPC.TL_channels_readHistory ||
                req is TLRPC.TL_messages_readDiscussion ||
                req is TLRPC.TL_messages_readMessageContents ||
                req is TLRPC.TL_channels_readMessageContents ||
                req is TLRPC.TL_messages_readEncryptedHistory
            ) {
                if (consumeWhitelisted(req)) {
                    return false
                }
                return true
            }
        }

        // Don't send typing / recording status
        if (BalgramConfig.isAyuGhostDontSendTyping()) {
            if (req is TLRPC.TL_messages_setTyping ||
                req is TLRPC.TL_messages_setEncryptedTyping
            ) {
                return true
            }
        }

        // Don't send online status
        if (BalgramConfig.isAyuGhostDontSendOnline()) {
            if (req is TL_account.updateStatus) {
                // Block going online (offline == false), allow sending offline
                if (!req.offline) {
                    return true
                }
            }
        }

        // Don't send story views
        if (BalgramConfig.isAyuGhostDontReadStories()) {
            if (req is TL_stories.TL_stories_readStories) {
                return true
            }
        }

        return false
    }

    @JvmStatic
    fun shouldForceSilent(): Boolean {
        return BalgramConfig.isInitialized() &&
            BalgramConfig.isAyuGhostEnabled() &&
            BalgramConfig.isAyuGhostSendSilent()
    }

    @JvmStatic
    fun adjustScheduleDate(dialogId: Long, currentScheduleDate: Int, currentTime: Int): Int {
        if (currentScheduleDate != 0) return currentScheduleDate
        if (!BalgramConfig.isInitialized() || !BalgramConfig.isAyuGhostEnabled() || !BalgramConfig.isAyuGhostSendScheduled()) {
            return 0
        }
        // Telegram does not support scheduled messages in secret chats
        if (DialogObject.isEncryptedDialog(dialogId)) {
            return 0
        }
        return currentTime + 10
    }

    @JvmStatic
    fun markReadOnInteract(account: Int, dialogId: Long, maxId: Int) {
        if (!isGhostActive() || !BalgramConfig.isAyuGhostMarkReadOnInteract()) {
            return
        }
        if (dialogId == 0L || DialogObject.isEncryptedDialog(dialogId)) {
            return
        }
        try {
            val controller = MessagesController.getInstance(account)
            val peer = controller.getInputPeer(dialogId) ?: return
            val targetMaxId = if (maxId > 0) maxId else Int.MAX_VALUE
            val req: TLObject = if (DialogObject.isChatDialog(dialogId)) {
                val chat = controller.getChat(-dialogId)
                if (chat != null && (chat.megagroup || chat.broadcast)) {
                    TLRPC.TL_channels_readHistory().apply {
                        channel = controller.getInputChannel(-dialogId)
                        max_id = targetMaxId
                    }
                } else {
                    TLRPC.TL_messages_readHistory().apply {
                        this.peer = peer
                        max_id = targetMaxId
                    }
                }
            } else {
                TLRPC.TL_messages_readHistory().apply {
                    this.peer = peer
                    max_id = targetMaxId
                }
            }
            synchronized(whitelistedRequests) {
                whitelistedRequests.add(req)
            }
            ConnectionsManager.getInstance(account).sendRequest(req) { _, _ ->
                consumeWhitelisted(req)
            }
        } catch (_: Throwable) {
        }
    }

    @JvmStatic
    fun shouldAskBeforeStory(): Boolean {
        return isGhostActive() &&
            BalgramConfig.isAyuGhostAskBeforeStory() &&
            bypassStoryConfirm.get() != true
    }

    @JvmStatic
    fun showStoryConfirmDialog(context: Context, onConfirm: Runnable) {
        try {
            val builder = AlertDialog.Builder(context)
            builder.setTitle(BalgramLocale.tr("Режим призрака", "Ghost mode"))
            builder.setMessage(
                BalgramLocale.tr(
                    "Открыть историю? В режиме призрака просмотр не будет отправлен, если включено скрытие просмотров.",
                    "Open this story? In ghost mode, no view receipt is sent if hiding story views is enabled."
                )
            )
            builder.setPositiveButton(BalgramLocale.tr("Открыть", "Open")) { _, _ ->
                bypassStoryConfirm.set(true)
                try {
                    onConfirm.run()
                } finally {
                    bypassStoryConfirm.set(false)
                }
            }
            builder.setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
            builder.show()
        } catch (_: Throwable) {
            onConfirm.run()
        }
    }
}
