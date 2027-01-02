package com.balgram.pure.chats

import android.widget.Toast
import androidx.collection.LongSparseArray
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.security.BalgramRedactor
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.FileLog
import org.telegram.messenger.MediaDataController
import org.telegram.messenger.NotificationCenter
import org.telegram.messenger.R
import org.telegram.tgnet.ConnectionsManager
import org.telegram.tgnet.TLRPC // TODO(13.5.0, needs-device-verify)
import org.telegram.ui.ActionBar.ActionBarMenuItem
import org.telegram.ui.Components.StickersAlert

/**
 * Syncs refreshed sticker/emoji/mask packs into Telegram's installed caches and UI.
 *
 * Uses one-line delegation hooks from `StickersAlert` and `MediaDataController`.
 */
object StickerSetSyncHelper {

    const val SUB_ITEM_REFRESH: Int = 100

    private val PATH_REGEX = Regex("""(?:/[^\s:;,)'"]+)+""")

    private fun logError(label: String, detail: String?) {
        val safeMsg = BalgramRedactor.redactExceptionText(detail).replace(PATH_REGEX, "[PATH]")
        FileLog.e("StickerSetSyncHelper [$label]: $safeMsg")
    }

    /**
     * Resolves Telegram's [MediaDataController] sticker set type constant for a pack.
     */
    @JvmStatic
    fun resolveSetType(isMasks: Boolean, isEmojis: Boolean): Int = when {
        isMasks -> MediaDataController.TYPE_MASK
        isEmojis -> MediaDataController.TYPE_EMOJIPACKS
        else -> MediaDataController.TYPE_IMAGE
    }

    /**
     * Adds the "Refresh" action to `StickersAlert`'s overflow menu.
     */
    @JvmStatic
    fun addRefreshOption(optionsButton: ActionBarMenuItem?, itemId: Int) {
        optionsButton?.addSubItem(
            itemId,
            R.drawable.msg_retry,
            BalgramLocale.tr("Обновить", "Refresh")
        )
    }

    /**
     * Fetches the latest sticker set from Telegram and updates both the alert UI and
     * installed sticker pack caches when the pack is installed.
     */
    @JvmStatic
    fun refreshStickerSet(
        alert: StickersAlert?,
        currentAccount: Int,
        inputStickerSet: TLRPC.InputStickerSet?, // TODO(13.5.0, needs-device-verify)
        currentStickerSet: TLRPC.TL_messages_stickerSet? // TODO(13.5.0, needs-device-verify)
    ) {
        if (alert == null) return
        val context = alert.context
        val resolvedInput: TLRPC.InputStickerSet? = inputStickerSet // TODO(13.5.0, needs-device-verify)
            ?: currentStickerSet?.set?.let { MediaDataController.getInputStickerSet(it) }
        if (resolvedInput == null) return

        val req = TLRPC.TL_messages_getStickerSet() // TODO(13.5.0, needs-device-verify)
        req.stickerset = resolvedInput
        ConnectionsManager.getInstance(currentAccount).sendRequest(req) { response, error ->
            AndroidUtilities.runOnUIThread {
                if (error != null) {
                    logError("refresh", "code=${error.code} text=${error.text}")
                    if (context != null) {
                        Toast.makeText(
                            context,
                            BalgramLocale.tr("Не удалось обновить набор", "Failed to refresh pack"),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    return@runOnUIThread
                }
                val updated = response as? TLRPC.TL_messages_stickerSet // TODO(13.5.0, needs-device-verify)
                if (updated == null || updated.set == null) {
                    return@runOnUIThread
                }
                try {
                    val controller = MediaDataController.getInstance(currentAccount)
                    val synced = controller.syncInstalledStickerSet(updated)
                    if (!synced) {
                        controller.putStickerSet(updated, false)
                    }
                    alert.updateStickerSet(updated)
                    if (context != null) {
                        Toast.makeText(
                            context,
                            BalgramLocale.tr("Набор обновлён", "Pack refreshed"),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                } catch (t: Throwable) {
                    logError("apply", "${t.javaClass.simpleName}: ${t.message}")
                }
            }
        }
    }

    /**
     * Syncs an updated [TLRPC.TL_messages_stickerSet] into installed sticker pack collections
     * when [MediaDataController.isStickerPackInstalled] is true, persists via `MediaDataController`'s
     * cache writers (`putStickersToCache` / `saveStickerSetIntoCache` / `putSetToCache`), and posts
     * [NotificationCenter.stickersDidLoad] and (for group packs) [NotificationCenter.groupStickersDidLoad].
     *
     * Note: Stock Telegram 13.4.6 stores sticker packs in `stickers_v2` / `stickersets2` through
     * `MediaDataController` rather than `MessagesStorage.putStickerSets`.
     *
     * @return true if the pack was installed and synced, false otherwise.
     */
    @JvmStatic
    fun syncInstalledPack(
        controller: MediaDataController?,
        currentAccount: Int,
        updated: TLRPC.TL_messages_stickerSet?, // TODO(13.5.0, needs-device-verify)
        stickerSets: Array<ArrayList<TLRPC.TL_messages_stickerSet>?>?, // TODO(13.5.0, needs-device-verify)
        stickerSetsById: LongSparseArray<TLRPC.TL_messages_stickerSet>?, // TODO(13.5.0, needs-device-verify)
        installedStickerSetsById: LongSparseArray<TLRPC.TL_messages_stickerSet>?, // TODO(13.5.0, needs-device-verify)
        stickerSetsByName: MutableMap<String, TLRPC.TL_messages_stickerSet>?, // TODO(13.5.0, needs-device-verify)
        groupStickerSets: LongSparseArray<TLRPC.TL_messages_stickerSet>?, // TODO(13.5.0, needs-device-verify)
        persistCallback: Runnable?
    ): Boolean {
        val setMeta = updated?.set ?: return false
        if (controller == null) return false
        val setId = setMeta.id
        if (!controller.isStickerPackInstalled(setId)) {
            return false
        }

        val type = resolveSetType(setMeta.masks, setMeta.emojis)
        stickerSetsById?.put(setId, updated)
        installedStickerSetsById?.put(setId, updated)
        if (!setMeta.short_name.isNullOrEmpty()) {
            stickerSetsByName?.put(setMeta.short_name.lowercase(), updated)
        }

        if (stickerSets != null && type in stickerSets.indices) {
            val list = stickerSets[type]
            if (list != null) {
                var replaced = false
                for (i in 0 until list.size) {
                    val existing = list[i]
                    if (existing?.set != null && existing.set.id == setId) {
                        list[i] = updated
                        replaced = true
                    }
                }
                if (!replaced) {
                    for (t in stickerSets.indices) {
                        if (t == type) continue
                        val otherList = stickerSets[t] ?: continue
                        for (i in 0 until otherList.size) {
                            val existing = otherList[i]
                            if (existing?.set != null && existing.set.id == setId) {
                                otherList[i] = updated
                            }
                        }
                    }
                }
            }
        }

        val isGroupSet = groupStickerSets != null && groupStickerSets.containsKey(setId)
        if (isGroupSet) {
            groupStickerSets?.put(setId, updated)
        }

        try {
            persistCallback?.run()
        } catch (t: Throwable) {
            logError("persist", "${t.javaClass.simpleName}: ${t.message}")
        }

        val nc = NotificationCenter.getInstance(currentAccount)
        nc.postNotificationName(NotificationCenter.stickersDidLoad, type, true)
        if (isGroupSet) {
            nc.postNotificationName(NotificationCenter.groupStickersDidLoad, setId, updated)
        }
        return true
    }
}
