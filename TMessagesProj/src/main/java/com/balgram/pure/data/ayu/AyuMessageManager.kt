package com.balgram.pure.data.ayu

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.DynamicDrawableSpan
import android.text.style.ForegroundColorSpan
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.i18n.BalgramLocale
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.ChatObject
import org.telegram.messenger.DialogObject
import org.telegram.messenger.FileLog
import org.telegram.messenger.LocaleController
import org.telegram.messenger.MessageObject
import org.telegram.messenger.MessagesController
import org.telegram.messenger.UserConfig
import org.telegram.tgnet.ConnectionsManager
import org.telegram.tgnet.NativeByteBuffer
import org.telegram.tgnet.TLRPC
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

/**
 * Central coordinator for AyuGram data interception, formatting, activity tracking,
 * noforwards bypass, phone masking, and bot account switching.
 */
object AyuMessageManager {

    private val ioExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "BalgramAyuIO").apply { isDaemon = true }
    }

    @Volatile
    private var appContext: Context? = null

    // Lock-free cache: key = "account:dialogId:msgId"
    private val deletedKeysCache = ConcurrentHashMap<String, Boolean>()
    private val preloadedDialogs = ConcurrentHashMap<String, Boolean>()

    // Last-seen in-memory cache: key = "account:userId" -> unix seconds
    private val lastSeenCache = ConcurrentHashMap<String, Int>()

    // Track last saved read-outbox maxId per dialog to avoid redundant writes
    private val lastOutboxReadMax = ConcurrentHashMap<String, Int>()

    @JvmStatic
    fun init(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        AyuMediaManager.init(ctx)
        // Warm up DB helper asynchronously
        ioExecutor.execute {
            try {
                AyuDatabaseHelper.getInstance(ctx).readableDatabase
            } catch (t: Throwable) {
                FileLog.e("AyuMessageManager DB warmup failed", t)
            }
        }
    }

    private fun db(): AyuDatabaseHelper? = appContext?.let { AyuDatabaseHelper.getInstance(it) }

    private fun msgKey(account: Int, dialogId: Long, msgId: Int): String = "$account:$dialogId:$msgId"
    private fun dialogKey(account: Int, dialogId: Long): String = "$account:$dialogId"
    private fun userKey(account: Int, userId: Long): String = "$account:$userId"

    // --- Preload / lookup deleted status ---

    @JvmStatic
    fun preloadDialogDeleted(account: Int, dialogId: Long) {
        val dk = dialogKey(account, dialogId)
        if (preloadedDialogs.putIfAbsent(dk, true) != null) return
        val database = db() ?: return
        ioExecutor.execute {
            val ids = database.getDeletedMessageIdsForDialog(account, dialogId)
            ids.forEach { mid ->
                deletedKeysCache[msgKey(account, dialogId, mid)] = true
            }
        }
    }

    @JvmStatic
    fun isMessageDeleted(msgObj: MessageObject?): Boolean {
        if (msgObj == null || msgObj.messageOwner == null) return false
        if (msgObj.deleted) return true
        return isMessageDeleted(msgObj.currentAccount, msgObj.dialogId, msgObj.id)
    }

    @JvmStatic
    fun isMessageDeleted(account: Int, dialogId: Long, msgId: Int): Boolean {
        if (msgId <= 0) return false
        return deletedKeysCache[msgKey(account, dialogId, msgId)] == true
    }

    @JvmStatic
    fun markDeletedInMemory(account: Int, dialogId: Long, msgId: Int) {
        if (msgId > 0) {
            deletedKeysCache[msgKey(account, dialogId, msgId)] = true
        }
    }

    // --- Exception & filter logic ---

    private fun matchesExceptionRule(dialogId: Long, mode: Int, exceptions: Set<Long>): Boolean {
        val inList = exceptions.contains(dialogId)
        return if (mode == BalgramConfig.AYU_MODE_INCLUDE) {
            inList
        } else {
            !inList
        }
    }

    private fun isArchivedDialog(account: Int, dialogId: Long): Boolean {
        return try {
            val dialog = MessagesController.getInstance(account).getDialog(dialogId)
            dialog != null && dialog.folder_id == 1
        } catch (_: Throwable) {
            false
        }
    }

    @JvmStatic
    fun shouldSaveDeleted(account: Int, dialogId: Long, message: TLRPC.Message?): Boolean {
        if (!BalgramConfig.isInitialized() || !BalgramConfig.isAyuSaveDeleted()) return false
        if (dialogId == 0L || message == null || message.id <= 0) return false
        if (!BalgramConfig.isAyuSaveInArchived() && isArchivedDialog(account, dialogId)) return false
        if (!matchesExceptionRule(dialogId, BalgramConfig.getAyuDeletedExcludeMode(), BalgramConfig.getAyuDeletedExceptions())) {
            return false
        }

        val controller = MessagesController.getInstance(account)
        val fromId = DialogObject.getPeerDialogId(message.from_id)

        // Check if message sender is a bot
        val senderIsBot = if (fromId > 0) {
            controller.getUser(fromId)?.bot == true
        } else {
            false
        }

        if (DialogObject.isUserDialog(dialogId)) {
            val peerUser = controller.getUser(dialogId)
            if (peerUser?.bot == true) {
                return BalgramConfig.isAyuSaveDeletedBotChats()
            }
            if (senderIsBot && !BalgramConfig.isAyuSaveDeletedBotMessages()) {
                return false
            }
            return BalgramConfig.isAyuSaveDeletedPrivate()
        }

        if (DialogObject.isChatDialog(dialogId)) {
            val chat = controller.getChat(-dialogId)
            if (senderIsBot && !BalgramConfig.isAyuSaveDeletedBotMessages()) {
                return false
            }
            val isChannel = chat != null && ChatObject.isChannelAndNotMegaGroup(chat)
            return if (isChannel) {
                BalgramConfig.isAyuSaveDeletedChannels()
            } else {
                BalgramConfig.isAyuSaveDeletedGroups()
            }
        }

        // Secret chats
        return BalgramConfig.isAyuSaveDeletedPrivate()
    }

    @JvmStatic
    fun shouldSaveEdited(account: Int, dialogId: Long): Boolean {
        return shouldSaveEdited(account, dialogId, null)
    }

    @JvmStatic
    fun shouldSaveEdited(account: Int, dialogId: Long, message: TLRPC.Message?): Boolean {
        if (!BalgramConfig.isInitialized() || !BalgramConfig.isAyuSaveEdited()) return false
        if (dialogId == 0L) return false
        if (!BalgramConfig.isAyuSaveInArchived() && isArchivedDialog(account, dialogId)) return false
        if (!matchesExceptionRule(dialogId, BalgramConfig.getAyuEditedExcludeMode(), BalgramConfig.getAyuEditedExceptions())) {
            return false
        }

        val controller = MessagesController.getInstance(account)
        val fromId = message?.let { DialogObject.getPeerDialogId(it.from_id) } ?: 0L
        val senderIsBot = if (fromId > 0) {
            controller.getUser(fromId)?.bot == true
        } else {
            false
        }

        if (DialogObject.isUserDialog(dialogId)) {
            val peerUser = controller.getUser(dialogId)
            if (peerUser?.bot == true) {
                return BalgramConfig.isAyuSaveEditedBotChats()
            }
            if (senderIsBot && !BalgramConfig.isAyuSaveEditedBotMessages()) {
                return false
            }
            return BalgramConfig.isAyuSaveEditedPrivate()
        }

        if (DialogObject.isChatDialog(dialogId)) {
            val chat = controller.getChat(-dialogId)
            if (senderIsBot && !BalgramConfig.isAyuSaveEditedBotMessages()) {
                return false
            }
            val isChannel = chat != null && ChatObject.isChannelAndNotMegaGroup(chat)
            return if (isChannel) {
                BalgramConfig.isAyuSaveEditedChannels()
            } else {
                BalgramConfig.isAyuSaveEditedGroups()
            }
        }

        return BalgramConfig.isAyuSaveEditedPrivate()
    }

    @JvmStatic
    fun shouldSaveMedia(account: Int, dialogId: Long): Boolean {
        if (!BalgramConfig.isInitialized()) return false
        if (DialogObject.isUserDialog(dialogId) || DialogObject.isEncryptedDialog(dialogId)) {
            return BalgramConfig.isAyuSaveMediaPrivate()
        }
        if (DialogObject.isChatDialog(dialogId)) {
            val chat = MessagesController.getInstance(account).getChat(-dialogId) ?: return false
            val isPublic = ChatObject.isPublic(chat)
            val isChannel = ChatObject.isChannelAndNotMegaGroup(chat)
            return if (isChannel) {
                if (isPublic) BalgramConfig.isAyuSaveMediaPublicChannels() else BalgramConfig.isAyuSaveMediaPrivateChannels()
            } else {
                if (isPublic) BalgramConfig.isAyuSaveMediaPublicGroups() else BalgramConfig.isAyuSaveMediaPrivateGroups()
            }
        }
        return false
    }

    // --- Interception hooks ---

    @JvmStatic
    fun onMessagesDeleting(account: Int, dialogId: Long, messages: List<TLRPC.Message>?) {
        if (messages.isNullOrEmpty() || !BalgramConfig.isInitialized() || !BalgramConfig.isAyuSaveDeleted()) {
            return
        }
        val database = db() ?: return
        val copy = ArrayList<TLRPC.Message>(messages.size)
        for (m in messages) {
            if (m.id > 0) {
                val effectiveDialogId = if (dialogId != 0L) dialogId else MessageObject.getDialogId(m)
                if (shouldSaveDeleted(account, effectiveDialogId, m)) {
                    markDeletedInMemory(account, effectiveDialogId, m.id)
                    copy.add(m)
                }
            }
        }
        if (copy.isEmpty()) return

        ioExecutor.execute {
            val nowSec = System.currentTimeMillis() / 1000L
            for (m in copy) {
                try {
                    val effectiveDialogId = if (dialogId != 0L) dialogId else MessageObject.getDialogId(m)
                    val fromId = DialogObject.getPeerDialogId(m.from_id)
                    val text = m.message ?: ""
                    var mediaPath = ""
                    var mediaMime = ""
                    var mediaSize = 0L
                    if (m.media != null && shouldSaveMedia(account, effectiveDialogId)) {
                        val cached = AyuMediaManager.cacheMessageMedia(account, effectiveDialogId, m)
                        if (cached != null) {
                            mediaPath = cached.path
                            mediaMime = cached.mime
                            mediaSize = cached.size
                        }
                    }
                    var rawBytes: ByteArray? = null
                    try {
                        val size = m.getObjectSize()
                        if (size in 1..(512 * 1024)) {
                            val buf = NativeByteBuffer(size)
                            m.serializeToStream(buf)
                            buf.position(0)
                            rawBytes = ByteArray(buf.limit())
                            buf.readBytes(rawBytes, false)
                            buf.reuse()
                        }
                    } catch (_: Throwable) {
                    }
                    database.saveDeletedMessage(
                        account = account,
                        dialogId = effectiveDialogId,
                        msgId = m.id,
                        fromId = fromId,
                        text = text,
                        caption = "",
                        mediaPath = mediaPath,
                        mediaMime = mediaMime,
                        mediaSize = mediaSize,
                        originalDate = m.date,
                        deletedAt = nowSec,
                        rawTl = rawBytes
                    )
                } catch (t: Throwable) {
                    FileLog.e("AyuMessageManager saveDeleted error", t)
                }
            }
        }
    }

    @JvmStatic
    fun shouldKeepDeletedMessageInChat(account: Int, dialogId: Long, msgId: Int): Boolean {
        if (!BalgramConfig.isInitialized() || !BalgramConfig.isAyuSaveDeleted()) return false
        return isMessageDeleted(account, dialogId, msgId)
    }

    /**
     * Merges saved deleted messages from balgram_ayu.db back into loaded dialog history.
     * Safe to call from both local cache and network load paths in MessagesController.processLoadedMessages.
     */
    @JvmStatic
    fun mergeDeletedMessages(
        account: Int,
        dialogId: Long,
        messages: ArrayList<TLRPC.Message>?,
        isInitialLoading: Boolean
    ) {
        if (messages == null || dialogId == 0L || !BalgramConfig.isInitialized() || !BalgramConfig.isAyuSaveDeleted()) {
            return
        }
        val database = db() ?: return
        val savedList = try {
            database.getDeletedMessagesForDialog(account, dialogId)
        } catch (t: Throwable) {
            FileLog.e("AyuMessageManager mergeDeletedMessages query error", t)
            return
        }
        if (savedList.isEmpty()) return

        val existingIds = HashSet<Int>(messages.size * 2)
        var minLoadedId = Int.MAX_VALUE
        var maxLoadedId = Int.MIN_VALUE
        for (m in messages) {
            if (m.id > 0) {
                existingIds.add(m.id)
                if (m.id < minLoadedId) minLoadedId = m.id
                if (m.id > maxLoadedId) maxLoadedId = m.id
            }
        }

        val addedAny = BooleanArray(1)
        val selfId = try {
            UserConfig.getInstance(account).clientUserId
        } catch (_: Throwable) {
            0L
        }

        for (rec in savedList) {
            if (rec.msgId <= 0) continue
            markDeletedInMemory(account, dialogId, rec.msgId)
            if (existingIds.contains(rec.msgId)) continue

            val inWindow = if (existingIds.isEmpty()) {
                isInitialLoading
            } else if (isInitialLoading) {
                rec.msgId >= minLoadedId
            } else {
                rec.msgId in minLoadedId..maxLoadedId
            }
            if (!inWindow) continue

            val restored = deserializeDeletedMessage(rec, dialogId, selfId) ?: continue
            messages.add(restored)
            existingIds.add(rec.msgId)
            addedAny[0] = true
        }

        if (addedAny[0]) {
            messages.sortWith { a, b ->
                val cmp = b.id.compareTo(a.id)
                if (cmp != 0) cmp else b.date.compareTo(a.date)
            }
        }
    }

    private fun deserializeDeletedMessage(
        rec: AyuDatabaseHelper.DeletedMessageRecord,
        dialogId: Long,
        selfId: Long
    ): TLRPC.Message? {
        var msg: TLRPC.Message? = null
        val raw = rec.rawTl
        if (raw != null && raw.isNotEmpty()) {
            var buf: NativeByteBuffer? = null
            try {
                buf = NativeByteBuffer(raw.size)
                buf.writeBytes(raw)
                buf.position(0)
                val constructor = buf.readInt32(false)
                msg = TLRPC.Message.TLdeserialize(buf, constructor, false)
            } catch (t: Throwable) {
                FileLog.e("AyuMessageManager deserialize raw_tl failed mid=${rec.msgId}", t)
                msg = null
            } finally {
                try {
                    buf?.reuse()
                } catch (_: Throwable) {
                }
            }
        }

        if (msg == null) {
            val fallback = TLRPC.TL_message()
            fallback.id = rec.msgId
            fallback.date = if (rec.originalDate > 0) rec.originalDate else (rec.deletedAt.toInt())
            fallback.message = rec.text.ifEmpty { rec.caption }
            fallback.dialog_id = dialogId
            fallback.peer_id = if (DialogObject.isUserDialog(dialogId)) {
                TLRPC.TL_peerUser().apply { user_id = dialogId }
            } else {
                TLRPC.TL_peerChannel().apply { channel_id = -dialogId }
            }
            if (rec.fromId > 0) {
                fallback.from_id = TLRPC.TL_peerUser().apply { user_id = rec.fromId }
                fallback.flags = fallback.flags or 256
                if (selfId > 0 && rec.fromId == selfId) {
                    fallback.out = true
                }
            }
            msg = fallback
        }

        msg.id = rec.msgId
        msg.dialog_id = dialogId
        if (rec.mediaPath.isNotEmpty()) {
            try {
                if (File(rec.mediaPath).exists()) {
                    msg.attachPath = rec.mediaPath
                }
            } catch (_: Throwable) {
            }
        }
        return msg
    }

    @JvmStatic
    fun onMessageEdited(account: Int, oldMsg: MessageObject?, newMsg: MessageObject?) {
        if (newMsg?.messageOwner == null) return
        val dialogId = newMsg.dialogId
        if (!shouldSaveEdited(account, dialogId, newMsg.messageOwner)) return
        val database = db() ?: return

        val msgId = newMsg.id
        val fromId = DialogObject.getPeerDialogId(newMsg.messageOwner.from_id)
        val oldText = oldMsg?.messageOwner?.message ?: ""
        val oldDate = oldMsg?.messageOwner?.let { if (it.edit_date != 0) it.edit_date else it.date } ?: 0
        val newText = newMsg.messageOwner.message ?: ""
        val newDate = if (newMsg.messageOwner.edit_date != 0) newMsg.messageOwner.edit_date else newMsg.messageOwner.date

        if (oldText == newText) return

        ioExecutor.execute {
            val nowSec = System.currentTimeMillis() / 1000L
            if (oldMsg != null && oldText.isNotEmpty() && database.getEditHistoryCount(account, dialogId, msgId) == 0) {
                database.saveEditRevision(account, dialogId, msgId, fromId, oldText, oldDate, nowSec)
            }
            if (newText.isNotEmpty() || oldMsg != null) {
                database.saveEditRevision(account, dialogId, msgId, fromId, newText, newDate, nowSec)
            }
        }
    }

    // --- Activity: Last Seen ---

    @JvmStatic
    fun onUserStatusUpdate(account: Int, userId: Long, status: TLRPC.UserStatus?) {
        if (!BalgramConfig.isInitialized() || !BalgramConfig.isAyuSaveLastSeen()) return
        if (userId <= 0 || status == null) return
        val realTime: Int = when (status) {
            is TLRPC.TL_userStatusOffline -> status.expires
            is TLRPC.TL_userStatusOnline -> ConnectionsManager.getInstance(account).currentTime
            else -> 0
        }
        if (realTime <= 0) return
        val uk = userKey(account, userId)
        val prev = lastSeenCache[uk] ?: 0
        if (realTime <= prev) return
        lastSeenCache[uk] = realTime
        val database = db() ?: return
        ioExecutor.execute {
            database.saveLastSeen(account, userId, realTime)
        }
    }

    @JvmStatic
    fun getSavedLastSeen(account: Int, userId: Long): Int {
        if (userId <= 0) return 0
        val uk = userKey(account, userId)
        val cached = lastSeenCache[uk]
        if (cached != null && cached > 0) return cached
        val database = db() ?: return 0
        val fromDb = database.getLastSeen(account, userId)
        if (fromDb > 0) {
            lastSeenCache[uk] = fromDb
        }
        return fromDb
    }

    @JvmStatic
    fun formatHiddenUserStatus(account: Int, user: TLRPC.User?): String? {
        if (!BalgramConfig.isInitialized() || !BalgramConfig.isAyuSaveLastSeen()) return null
        if (user == null || user.bot || user.id <= 0) return null
        val saved = getSavedLastSeen(account, user.id)
        if (saved <= 0) return null
        return try {
            val formatted = LocaleController.formatDateOnline(saved.toLong(), null)
            if (formatted.isNullOrEmpty()) null else BalgramLocale.trFmt("%s (сохр.)", "%s (saved)", formatted)
        } catch (_: Throwable) {
            null
        }
    }

    // --- Activity: Read Dates ---

    @JvmStatic
    fun onReadHistoryOutbox(account: Int, dialogId: Long, maxId: Int, readDate: Int) {
        if (!BalgramConfig.isInitialized() || !BalgramConfig.isAyuSaveReadDate()) return
        if (dialogId == 0L || maxId <= 0) return
        val timestamp = if (readDate > 0) readDate else ConnectionsManager.getInstance(account).currentTime
        val dk = dialogKey(account, dialogId)
        val prevMax = lastOutboxReadMax[dk] ?: 0
        if (maxId <= prevMax) return
        lastOutboxReadMax[dk] = maxId
        val database = db() ?: return
        ioExecutor.execute {
            // Save exact read timestamp for maxId (and if small gap, backfill recent IDs)
            val start = if (prevMax > 0 && maxId - prevMax in 1..20) prevMax + 1 else maxId
            for (mid in start..maxId) {
                database.saveReadDate(account, dialogId, mid, timestamp)
            }
        }
    }

    @JvmStatic
    fun getReadDate(account: Int, dialogId: Long, msgId: Int): Int {
        return db()?.getReadDate(account, dialogId, msgId) ?: 0
    }

    // --- Protected chats ---

    @JvmStatic
    fun isNoForwardsBypassed(): Boolean {
        return BalgramConfig.isInitialized() && BalgramConfig.isAyuBypassNoForwards()
    }

    // --- Security: Hide Phone & Bot Account ---

    @JvmStatic
    fun isPhoneHidden(): Boolean {
        return BalgramConfig.isInitialized() && BalgramConfig.isAyuHidePhoneNumber()
    }

    @JvmStatic
    fun maskPhoneNumber(formattedPhone: String?): String {
        if (formattedPhone.isNullOrEmpty()) return formattedPhone ?: ""
        if (!isPhoneHidden()) {
            return formattedPhone
        }
        return BalgramLocale.tr("Номер скрыт", "Number hidden")
    }

    @JvmStatic
    fun notifyPhoneVisibilityChanged() {
        AndroidUtilities.runOnUIThread {
            for (a in 0 until UserConfig.MAX_ACCOUNT_COUNT) {
                try {
                    if (UserConfig.getInstance(a).isClientActivated) {
                        org.telegram.messenger.NotificationCenter.getInstance(a).postNotificationName(
                            org.telegram.messenger.NotificationCenter.updateInterfaces,
                            org.telegram.messenger.MessagesController.UPDATE_MASK_ALL
                        )
                    }
                } catch (_: Throwable) {
                }
            }
            try {
                com.balgram.pure.ui.theme.ClassicDrawerHelper.refresh()
            } catch (_: Throwable) {
            }
        }
    }

    @JvmStatic
    fun resolveBotAccount(fallbackAccount: Int): Int {
        if (!BalgramConfig.isInitialized()) return fallbackAccount
        val selected = BalgramConfig.getAyuBotAccount()
        if (selected < 0 || selected >= UserConfig.MAX_ACCOUNT_COUNT) {
            return fallbackAccount
        }
        return try {
            if (UserConfig.getInstance(selected).isClientActivated) selected else fallbackAccount
        } catch (_: Throwable) {
            fallbackAccount
        }
    }

    // --- Appearance of deleted messages ---

    @JvmStatic
    fun getDeletedAlphaMultiplier(msgObj: MessageObject?): Float {
        if (!BalgramConfig.isInitialized() || msgObj == null) return 1f
        if (!isMessageDeleted(msgObj)) return 1f
        return BalgramConfig.getAyuDeletedAlpha()
    }

    @JvmStatic
    fun applyDeletedLabel(baseTimeString: CharSequence?, msgObj: MessageObject?): CharSequence {
        val base = baseTimeString ?: ""
        if (!BalgramConfig.isInitialized() || msgObj == null || !isMessageDeleted(msgObj)) {
            return base
        }
        val style = BalgramConfig.getAyuDeletedMarkStyle()
        if (style == BalgramConfig.DeletedMarkStyle.NONE) {
            return base
        }
        val color = BalgramConfig.getAyuDeletedMarkColor()
        val ssb = SpannableStringBuilder()
        if (style == BalgramConfig.DeletedMarkStyle.TEXT) {
            val label = BalgramLocale.tr("удалено", "deleted")
            ssb.append(label)
            ssb.setSpan(ForegroundColorSpan(color), 0, label.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            ssb.append(" ")
        } else {
            val iconSize = AndroidUtilities.dp(11.5f)
            val icon = DeletedMarkDrawable(style, iconSize, color).apply {
                setBounds(0, 0, iconSize, iconSize)
            }
            ssb.append("\uFFFC")
            ssb.setSpan(CenteredMarkSpan(icon, iconSize, AndroidUtilities.dp(2f)), 0, 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            ssb.append(" ")
        }
        ssb.append(base)
        return ssb
    }

    @JvmStatic
    fun getDeletedIconExtraWidthPx(msgObj: MessageObject?): Int {
        if (!BalgramConfig.isInitialized() || msgObj == null || !isMessageDeleted(msgObj)) {
            return 0
        }
        return when (BalgramConfig.getAyuDeletedMarkStyle()) {
            BalgramConfig.DeletedMarkStyle.TEXT, BalgramConfig.DeletedMarkStyle.NONE -> 0
            else -> AndroidUtilities.dp(13.5f)
        }
    }

    /**
     * API-safe DynamicDrawableSpan that explicitly centers the deleted mark icon vertically
     * relative to the time text font metrics and respects paint alpha without clipping.
     */
    private class CenteredMarkSpan(
        private val iconDrawable: DeletedMarkDrawable,
        private val iconSize: Int,
        private val rightPadding: Int
    ) : DynamicDrawableSpan(ALIGN_BOTTOM) {

        override fun getDrawable(): Drawable = iconDrawable

        override fun getSize(
            paint: Paint,
            text: CharSequence?,
            start: Int,
            end: Int,
            fm: Paint.FontMetricsInt?
        ): Int {
            iconDrawable.setBounds(0, 0, iconSize, iconSize)
            return iconSize + rightPadding
        }

        override fun draw(
            canvas: Canvas,
            text: CharSequence?,
            start: Int,
            end: Int,
            x: Float,
            top: Int,
            y: Int,
            bottom: Int,
            paint: Paint
        ) {
            canvas.save()
            val fm = paint.fontMetricsInt
            val lineCenterY = y + (fm.ascent + fm.descent) / 2f
            val transY = lineCenterY - iconSize / 2f
            canvas.translate(x, transY)
            iconDrawable.setBounds(0, 0, iconSize, iconSize)
            val prevAlpha = iconDrawable.getCurrentAlpha()
            iconDrawable.alpha = paint.alpha
            iconDrawable.draw(canvas)
            iconDrawable.alpha = prevAlpha
            canvas.restore()
        }
    }

    @JvmStatic
    fun getDeletedQuoteText(account: Int, dialogId: Long, msgObj: MessageObject?): String? {
        if (!BalgramConfig.isInitialized() || !BalgramConfig.isAyuReplyDeletedAsQuote()) return null
        if (msgObj == null || !isMessageDeleted(msgObj)) return null
        val liveText = msgObj.messageOwner?.message
        if (!liveText.isNullOrBlank()) return liveText.trim()
        val saved = db()?.getDeletedMessage(account, dialogId, msgObj.id)
        val savedText = saved?.text?.ifBlank { saved.caption }
        return if (!savedText.isNullOrBlank()) savedText.trim() else BalgramLocale.tr("[удалённое сообщение]", "[deleted message]")
    }

    @JvmStatic
    fun formatQuotedReplyDraft(quoteText: String): String {
        val trimmed = quoteText.trim()
        val snippet = if (trimmed.length > 240) trimmed.substring(0, 240) + "…" else trimmed
        return snippet.lines().joinToString("\n") { "> $it" } + "\n\n"
    }

    // --- Queries for UI dialogs ---

    @JvmStatic
    fun getEditHistory(account: Int, dialogId: Long, msgId: Int): List<AyuDatabaseHelper.EditRevisionRecord> {
        return db()?.getEditHistory(account, dialogId, msgId) ?: emptyList()
    }

    @JvmStatic
    fun hasEditHistory(account: Int, dialogId: Long, msgId: Int): Boolean {
        return (db()?.getEditHistoryCount(account, dialogId, msgId) ?: 0) > 0
    }

    @JvmStatic
    fun getDeletedRecord(account: Int, dialogId: Long, msgId: Int): AyuDatabaseHelper.DeletedMessageRecord? {
        return db()?.getDeletedMessage(account, dialogId, msgId)
    }

    @JvmStatic
    fun getStats(): AyuDatabaseHelper.DbStats {
        return db()?.getStats() ?: AyuDatabaseHelper.DbStats(0, 0, 0, 0)
    }

    @JvmStatic
    fun clearDatabase() {
        db()?.clearAll()
        deletedKeysCache.clear()
        lastSeenCache.clear()
        lastOutboxReadMax.clear()
        preloadedDialogs.clear()
    }

    /**
     * Compact crisp vector mark drawable drawn directly onto Canvas for deleted messages.
     * Supports: TRASH, CROSS, GHOST, EYE.
     */
    class DeletedMarkDrawable(
        private val style: BalgramConfig.DeletedMarkStyle,
        private val sizePx: Int,
        color: Int
    ) : Drawable() {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = maxOf(1.25f, sizePx * 0.115f)
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.FILL
        }
        private val path = Path()

        init {
            setBounds(0, 0, sizePx, sizePx)
        }

        override fun getIntrinsicWidth(): Int = sizePx
        override fun getIntrinsicHeight(): Int = sizePx

        override fun draw(canvas: Canvas) {
            val b: Rect = bounds
            val w = b.width().toFloat()
            val h = b.height().toFloat()
            val ox = b.left.toFloat()
            val oy = b.top.toFloat()
            val cx = ox + w * 0.5f
            val cy = oy + h * 0.5f

            when (style) {
                BalgramConfig.DeletedMarkStyle.CROSS -> {
                    val m = w * 0.22f
                    canvas.drawLine(ox + m, oy + m, ox + w - m, oy + h - m, paint)
                    canvas.drawLine(ox + w - m, oy + m, ox + m, oy + h - m, paint)
                }
                BalgramConfig.DeletedMarkStyle.GHOST -> {
                    path.reset()
                    path.moveTo(ox + w * 0.22f, oy + h * 0.86f)
                    path.lineTo(ox + w * 0.22f, oy + h * 0.44f)
                    path.cubicTo(
                        ox + w * 0.22f, oy + h * 0.12f,
                        ox + w * 0.78f, oy + h * 0.12f,
                        ox + w * 0.78f, oy + h * 0.44f
                    )
                    path.lineTo(ox + w * 0.78f, oy + h * 0.86f)
                    path.lineTo(ox + w * 0.64f, oy + h * 0.74f)
                    path.lineTo(ox + w * 0.50f, oy + h * 0.86f)
                    path.lineTo(ox + w * 0.36f, oy + h * 0.74f)
                    path.close()
                    canvas.drawPath(path, paint)
                    val eyeR = maxOf(0.9f, sizePx * 0.065f)
                    canvas.drawCircle(ox + w * 0.40f, oy + h * 0.46f, eyeR, fillPaint)
                    canvas.drawCircle(ox + w * 0.60f, oy + h * 0.46f, eyeR, fillPaint)
                }
                BalgramConfig.DeletedMarkStyle.EYE -> {
                    path.reset()
                    path.moveTo(ox + w * 0.10f, cy)
                    path.quadTo(cx, oy + h * 0.10f, ox + w * 0.90f, cy)
                    path.quadTo(cx, oy + h * 0.90f, ox + w * 0.10f, cy)
                    path.close()
                    canvas.drawPath(path, paint)
                    canvas.drawCircle(cx, cy, w * 0.14f, paint)
                }
                else -> {
                    // Trash bin
                    canvas.drawLine(ox + w * 0.16f, oy + h * 0.24f, ox + w * 0.84f, oy + h * 0.24f, paint)
                    path.reset()
                    path.moveTo(ox + w * 0.37f, oy + h * 0.24f)
                    path.lineTo(ox + w * 0.37f, oy + h * 0.12f)
                    path.lineTo(ox + w * 0.63f, oy + h * 0.12f)
                    path.lineTo(ox + w * 0.63f, oy + h * 0.24f)
                    canvas.drawPath(path, paint)
                    path.reset()
                    path.moveTo(ox + w * 0.25f, oy + h * 0.26f)
                    path.lineTo(ox + w * 0.30f, oy + h * 0.88f)
                    path.lineTo(ox + w * 0.70f, oy + h * 0.88f)
                    path.lineTo(ox + w * 0.75f, oy + h * 0.26f)
                    canvas.drawPath(path, paint)
                    canvas.drawLine(ox + w * 0.43f, oy + h * 0.42f, ox + w * 0.44f, oy + h * 0.74f, paint)
                    canvas.drawLine(ox + w * 0.57f, oy + h * 0.42f, ox + w * 0.56f, oy + h * 0.74f, paint)
                }
            }
        }

        override fun setAlpha(alpha: Int) {
            paint.alpha = alpha
            fillPaint.alpha = alpha
        }

        fun getCurrentAlpha(): Int = paint.alpha

        override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) {
            paint.colorFilter = colorFilter
            fillPaint.colorFilter = colorFilter
        }

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    /**
     * Legacy alias kept for compatibility with existing callers.
     */
    class DeletedTrashDrawable(
        sizePx: Int,
        color: Int
    ) : Drawable() {
        private val delegate = DeletedMarkDrawable(BalgramConfig.DeletedMarkStyle.TRASH, sizePx, color)
        override fun getIntrinsicWidth(): Int = delegate.intrinsicWidth
        override fun getIntrinsicHeight(): Int = delegate.intrinsicHeight
        override fun draw(canvas: Canvas) {
            delegate.bounds = bounds
            delegate.draw(canvas)
        }
        override fun setAlpha(alpha: Int) { delegate.alpha = alpha }
        override fun setColorFilter(colorFilter: android.graphics.ColorFilter?) { delegate.colorFilter = colorFilter }
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }
}
