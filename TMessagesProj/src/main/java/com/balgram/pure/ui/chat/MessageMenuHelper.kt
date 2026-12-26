package com.balgram.pure.ui.chat

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.FileProvider
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.config.BalgramConfig.MessageMenuStyle
import com.balgram.pure.data.ayu.AyuMessageManager
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.ui.AyuDialogs
import com.balgram.pure.ui.common.BalgramSettingsUi
import com.balgram.pure.ui.theme.PureDrawableFactory
import com.balgram.pure.ui.theme.PureThemePalette
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.FileLoader
import org.telegram.messenger.MessageObject
import org.telegram.messenger.MessagesController
import org.telegram.messenger.R
import org.telegram.messenger.SendMessagesHelper
import org.telegram.ui.ActionBar.ActionBarPopupWindow
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.ChatActivity
import java.io.File

/**
 * Isolated helper for ChatActivity message context menu:
 * - filters menu items by BalgramConfig toggles
 * - appends custom items: Copy photo, Repeat (+1), Clear, Details
 * - applies Glass / Classic / Compact visual styles
 * - lifts or flattens the message above the blurred scrim
 * - groups Reply / Delete / Copy / Forward into a bottom pill bar
 */
object MessageMenuHelper {

    data class GroupedAction(
        val option: Int,
        val iconRes: Int,
        val label: String,
        val isDanger: Boolean
    )

    @JvmStatic
    fun shouldLiftMessage(): Boolean =
        if (BalgramConfig.isInitialized()) BalgramConfig.isMsgMenuLiftMessage() else true

    @JvmStatic
    fun shouldBlurBehind(): Boolean {
        if (!BalgramConfig.isInitialized()) return true
        if (!BalgramConfig.isAnimUiBlur()) return false
        return getMenuStyle() == MessageMenuStyle.GLASS || shouldLiftMessage()
    }

    /**
     * Adjusts popup Y so the lifted message bubble stays clearly visible above (or below)
     * the context menu instead of having the menu cover the selected text.
     */
    @JvmStatic
    fun computeLiftedPopupY(
        listY: Float,
        cellTop: Int,
        cellHeight: Int,
        popupTotalHeight: Int,
        minY: Int,
        maxY: Int,
        fallbackY: Int
    ): Int {
        if (!shouldLiftMessage()) return fallbackY
        val gap = AndroidUtilities.dp(10f)
        val cellScreenTop = (listY + cellTop).toInt()
        val cellScreenBottom = cellScreenTop + cellHeight
        // Prefer placing menu cleanly below the lifted message bubble
        val belowY = cellScreenBottom + gap
        if (belowY <= maxY) {
            return belowY.coerceAtLeast(minY)
        }
        // Otherwise place menu cleanly above the lifted message bubble
        val aboveY = cellScreenTop - popupTotalHeight - gap
        if (aboveY >= minY) {
            return aboveY.coerceAtMost(maxY)
        }
        return fallbackY
    }

    @JvmStatic
    fun getMenuStyle(): MessageMenuStyle =
        if (BalgramConfig.isInitialized()) BalgramConfig.getMessageMenuStyle() else MessageMenuStyle.GLASS

    @JvmStatic
    fun shouldGroupActions(): Boolean =
        if (BalgramConfig.isInitialized()) BalgramConfig.isMsgMenuGroupActions() else false

    @JvmStatic
    fun filterAndAppendMenuItems(
        chatActivity: ChatActivity,
        selectedObject: MessageObject?,
        selectedGroup: MessageObject.GroupedMessages?,
        allowChatActions: Boolean,
        noforwardsOrPaidMedia: Boolean,
        icons: ArrayList<Int>,
        items: ArrayList<CharSequence>,
        options: ArrayList<Int>
    ) {
        if (!BalgramConfig.isInitialized() || selectedObject == null) return

        val showSave = BalgramConfig.isMsgMenuSave()
        val showReport = BalgramConfig.isMsgMenuReport()
        val showTranslate = BalgramConfig.isMsgMenuTranslate()
        val showPin = BalgramConfig.isMsgMenuPin()
        val showCopyLink = BalgramConfig.isMsgMenuCopyLink()

        var i = options.size - 1
        while (i >= 0) {
            val opt = options[i]
            val remove = (!showSave && (
                opt == ChatActivity.OPTION_SAVE_TO_GALLERY ||
                    opt == ChatActivity.OPTION_SAVE_TO_GALLERY2 ||
                    opt == ChatActivity.OPTION_SAVE_TO_DOWNLOADS_OR_MUSIC
                )) || (!showReport && (
                opt == ChatActivity.OPTION_REPORT_CHAT ||
                    opt == ChatActivity.OPTION_REPORT_AD
                )) || (!showTranslate && opt == ChatActivity.OPTION_TRANSLATE) ||
                (!showPin && opt == ChatActivity.OPTION_PIN) ||
                (!showCopyLink && opt == ChatActivity.OPTION_COPY_LINK)
            if (remove) {
                options.removeAt(i)
                items.removeAt(i)
                icons.removeAt(i)
            }
            i--
        }

        // Remove stock history/info/AI/speech items if turned off in Message Menu settings
        if (!BalgramConfig.isMsgMenuHistory()) {
            removeOption(ChatActivity.OPTION_AYU_EDIT_HISTORY, icons, items, options)
        }
        if (!BalgramConfig.isMsgMenuDetails()) {
            removeOption(ChatActivity.OPTION_AYU_INFO, icons, items, options)
        }
        if (!BalgramConfig.isMsgMenuTts()) {
            removeOption(ChatActivity.OPTION_BALGRAM_TTS, icons, items, options)
        }
        if (!BalgramConfig.isMsgMenuStt()) {
            removeOption(ChatActivity.OPTION_BALGRAM_STT, icons, items, options)
        }
        if (!BalgramConfig.isMsgMenuAi()) {
            removeOption(ChatActivity.OPTION_BALGRAM_AI, icons, items, options)
        }

        val isPhoto = selectedObject.messageOwner?.media?.photo != null &&
            !selectedObject.isSecretMedia &&
            !selectedObject.needDrawBluredPreview()
        if (isPhoto && BalgramConfig.isMsgMenuCopyPhoto() && !noforwardsOrPaidMedia) {
            items.add(BalgramLocale.tr("Копировать фото", "Copy photo"))
            options.add(ChatActivity.OPTION_BALGRAM_COPY_PHOTO)
            icons.add(R.drawable.msg_photos)
        }

        if (allowChatActions && BalgramConfig.isMsgMenuRepeat() && selectedObject.id > 0 && !selectedObject.isSponsored) {
            items.add(BalgramLocale.tr("Повторить (+1)", "Repeat (+1)"))
            options.add(ChatActivity.OPTION_BALGRAM_REPEAT)
            icons.add(R.drawable.msg_retry)
        }

        if (BalgramConfig.isMsgMenuClear() && selectedObject.id > 0 && !selectedObject.isSponsored) {
            items.add(BalgramLocale.tr("Очистить", "Clear"))
            options.add(ChatActivity.OPTION_BALGRAM_CLEAR)
            icons.add(R.drawable.msg_clear)
        }

        if (BalgramConfig.isMsgMenuDetails() && !options.contains(ChatActivity.OPTION_AYU_INFO) && selectedObject.id > 0) {
            items.add(BalgramLocale.tr("Детали", "Details"))
            options.add(ChatActivity.OPTION_AYU_INFO)
            icons.add(R.drawable.msg_info)
        }

        if (selectedObject.isMusic && !selectedObject.isVoiceOnce && !selectedObject.isRoundOnce) {
            items.add(BalgramLocale.tr("Воспроизвести следующим", "Play next"))
            options.add(ChatActivity.OPTION_BALGRAM_PLAY_NEXT)
            icons.add(R.drawable.msg_round_play_m)

            items.add(BalgramLocale.tr("Добавить в очередь", "Add to queue"))
            options.add(ChatActivity.OPTION_BALGRAM_ADD_QUEUE)
            icons.add(R.drawable.msg_list)

            items.add(BalgramLocale.tr("Добавить в плейлист", "Add to playlist"))
            options.add(ChatActivity.OPTION_BALGRAM_ADD_PLAYLIST)
            icons.add(R.drawable.msg_filled_data_music)
        }
    }

    private fun removeOption(
        target: Int,
        icons: ArrayList<Int>,
        items: ArrayList<CharSequence>,
        options: ArrayList<Int>
    ) {
        val idx = options.indexOf(target)
        if (idx >= 0) {
            options.removeAt(idx)
            items.removeAt(idx)
            icons.removeAt(idx)
        }
    }

    /**
     * When "Группировать меню сообщения" is enabled, extracts Reply / Delete / Copy / Forward
     * from the vertical list and returns them ordered for the bottom quick-actions pill.
     */
    @JvmStatic
    fun extractGroupedActions(
        icons: ArrayList<Int>,
        items: ArrayList<CharSequence>,
        options: ArrayList<Int>
    ): ArrayList<GroupedAction>? {
        if (!shouldGroupActions()) return null
        val order = intArrayOf(
            ChatActivity.OPTION_REPLY,
            ChatActivity.OPTION_DELETE,
            ChatActivity.OPTION_COPY,
            ChatActivity.OPTION_FORWARD
        )
        val extracted = ArrayList<GroupedAction>(4)
        for (opt in order) {
            val idx = options.indexOf(opt)
            if (idx >= 0) {
                val shortLabel = when (opt) {
                    ChatActivity.OPTION_REPLY -> BalgramLocale.tr("Ответить", "Reply")
                    ChatActivity.OPTION_DELETE -> BalgramLocale.tr("Удалить", "Delete")
                    ChatActivity.OPTION_COPY -> BalgramLocale.tr("Копир.", "Copy")
                    ChatActivity.OPTION_FORWARD -> BalgramLocale.tr("Пересл.", "Fwd")
                    else -> items[idx].toString()
                }
                extracted.add(
                    GroupedAction(
                        option = opt,
                        iconRes = icons[idx],
                        label = shortLabel,
                        isDanger = opt == ChatActivity.OPTION_DELETE
                    )
                )
            }
        }
        if (extracted.size < 2) return null

        // Remove extracted actions from the vertical popup list
        for (g in extracted) {
            val idx = options.indexOf(g.option)
            if (idx >= 0) {
                options.removeAt(idx)
                items.removeAt(idx)
                icons.removeAt(idx)
            }
        }
        return extracted
    }

    @JvmStatic
    fun applyPopupStyle(popupLayout: ActionBarPopupWindow.ActionBarPopupWindowLayout) {
        if (!BalgramConfig.isInitialized()) return
        val style = getMenuStyle()
        val isDark = BalgramSettingsUi.isDark()
        when (style) {
            MessageMenuStyle.GLASS -> {
                val baseSurface = if (isDark) 0xFF1D2220.toInt() else 0xFFFFFFFF.toInt()
                val bgColor = PureThemePalette.withAlpha(baseSurface, if (isDark) 0xCC else 0xD8)
                val strokeColor = PureThemePalette.withAlpha(
                    if (isDark) Color.WHITE else Color.BLACK,
                    if (isDark) 0x26 else 0x12
                )
                popupLayout.background = PureDrawableFactory.createStrokeRoundedRect(bgColor, strokeColor, 0.9f, 18f)
                popupLayout.elevation = AndroidUtilities.dp(10f).toFloat()
            }
            MessageMenuStyle.CLASSIC -> {
                val bgColor = if (isDark) 0xFF1E1E22.toInt() else 0xFFFFFFFF.toInt()
                popupLayout.background = PureDrawableFactory.createRoundedRect(bgColor, 12f)
                popupLayout.elevation = AndroidUtilities.dp(8f).toFloat()
            }
            MessageMenuStyle.COMPACT -> {
                val bgColor = if (isDark) 0xFF19191D.toInt() else 0xFFFFFFFF.toInt()
                popupLayout.background = PureDrawableFactory.createRoundedRect(bgColor, 14f)
                popupLayout.elevation = AndroidUtilities.dp(8f).toFloat()
            }
        }
    }

    @JvmStatic
    fun adjustMenuItemHeightIfCompact(item: View) {
        if (!BalgramConfig.isInitialized() || getMenuStyle() != MessageMenuStyle.COMPACT) return
        if (item is org.telegram.ui.ActionBar.ActionBarMenuSubItem) {
            item.setItemHeight(40)
            item.textView?.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f)
        }
    }

    /**
     * Compact icon-only bottom capsule for Reply / Delete / Copy / Forward
     * (no truncated text labels like "Копир." / "Пересл.").
     */
    @JvmStatic
    fun buildGroupedActionsBar(
        context: Context,
        actions: List<GroupedAction>,
        isReactionsAvailable: Boolean,
        onClick: (Int) -> Unit
    ): LinearLayout {
        val style = getMenuStyle()
        val isDark = BalgramSettingsUi.isDark()
        val surface = when (style) {
            MessageMenuStyle.GLASS -> PureThemePalette.withAlpha(
                if (isDark) 0xFF1D2220.toInt() else 0xFFFFFFFF.toInt(),
                if (isDark) 0xCC else 0xD8
            )
            MessageMenuStyle.CLASSIC -> if (isDark) 0xFF1E1E22.toInt() else 0xFFFFFFFF.toInt()
            MessageMenuStyle.COMPACT -> if (isDark) 0xFF19191D.toInt() else 0xFFFFFFFF.toInt()
        }
        val stroke = if (style == MessageMenuStyle.GLASS) {
            PureThemePalette.withAlpha(if (isDark) Color.WHITE else Color.BLACK, if (isDark) 0x26 else 0x12)
        } else {
            0
        }
        val textColor = BalgramSettingsUi.textPrimary()
        val dangerColor = BalgramSettingsUi.dangerColor()
        val radiusDp = 24f

        val bar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = if (stroke != 0) {
                PureDrawableFactory.createStrokeRoundedRect(surface, stroke, 0.9f, radiusDp)
            } else {
                PureDrawableFactory.createPill(surface, radiusDp)
            }
            elevation = AndroidUtilities.dp(10f).toFloat()
            val padH = AndroidUtilities.dp(8f)
            val padV = AndroidUtilities.dp(if (style == MessageMenuStyle.COMPACT) 4f else 5f)
            setPadding(padH, padV, padH, padV)
        }
        val ripple = Theme.createSelectorDrawable(
            PureThemePalette.withAlpha(if (isDark) Color.WHITE else Color.BLACK, 0x1F),
            Theme.RIPPLE_MASK_CIRCLE_20DP
        )
        for (a in actions) {
            val iconTint = if (a.isDanger) dangerColor else textColor
            val btn = ImageView(context).apply {
                setImageResource(a.iconRes)
                scaleType = ImageView.ScaleType.CENTER_INSIDE
                setColorFilter(iconTint)
                contentDescription = when (a.option) {
                    ChatActivity.OPTION_REPLY -> BalgramLocale.tr("Ответить", "Reply")
                    ChatActivity.OPTION_DELETE -> BalgramLocale.tr("Удалить", "Delete")
                    ChatActivity.OPTION_COPY -> BalgramLocale.tr("Копировать", "Copy")
                    ChatActivity.OPTION_FORWARD -> BalgramLocale.tr("Переслать", "Forward")
                    else -> a.label
                }
                background = ripple.constantState?.newDrawable()?.mutate() ?: BalgramSettingsUi.createRowRipple()
                isClickable = true
                isFocusable = true
                setPadding(AndroidUtilities.dp(10f), AndroidUtilities.dp(10f), AndroidUtilities.dp(10f), AndroidUtilities.dp(10f))
                setOnClickListener { onClick(a.option) }
            }
            bar.addView(btn, LinearLayout.LayoutParams(0, AndroidUtilities.dp(42f), 1f))
        }
        return bar
    }

    @JvmStatic
    fun handleCustomOption(
        chatActivity: ChatActivity,
        option: Int,
        selectedObject: MessageObject?,
        selectedGroup: MessageObject.GroupedMessages?
    ): Boolean {
        val context = chatActivity.parentActivity ?: return false
        val account = chatActivity.currentAccount
        val dialogId = chatActivity.dialogId
        if (selectedObject == null) return false

        return when (option) {
            ChatActivity.OPTION_BALGRAM_REPEAT -> {
                val list = ArrayList<MessageObject>()
                if (selectedGroup != null && selectedGroup.messages.isNotEmpty()) {
                    list.addAll(selectedGroup.messages)
                } else {
                    list.add(selectedObject)
                }
                SendMessagesHelper.getInstance(account).sendMessage(
                    list,
                    dialogId,
                    true,
                    false,
                    true,
                    0,
                    0L
                )
                true
            }
            ChatActivity.OPTION_BALGRAM_COPY_PHOTO -> {
                copyPhotoToClipboard(context, account, selectedObject)
                true
            }
            ChatActivity.OPTION_BALGRAM_CLEAR -> {
                AlertDialog.Builder(context)
                    .setTitle(BalgramLocale.tr("Очистить историю чата?", "Clear chat history?"))
                    .setMessage(BalgramLocale.tr("Удалить все сообщения в этом чате для вас?", "Delete all messages in this chat for you?"))
                    .setPositiveButton(BalgramLocale.tr("Очистить", "Clear")) { _, _ ->
                        MessagesController.getInstance(account).deleteDialog(dialogId, 2)
                    }
                    .setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
                    .show()
                true
            }
            ChatActivity.OPTION_BALGRAM_PLAY_NEXT -> {
                com.balgram.pure.player.BalgramQueueManager.playNext(context, selectedObject)
                true
            }
            ChatActivity.OPTION_BALGRAM_ADD_QUEUE -> {
                com.balgram.pure.player.BalgramQueueManager.addToQueue(context, selectedObject)
                true
            }
            ChatActivity.OPTION_BALGRAM_ADD_PLAYLIST -> {
                com.balgram.pure.player.BalgramPlaylistManager.showAddToPlaylistDialog(context, selectedObject)
                true
            }
            else -> false
        }
    }

    private fun copyPhotoToClipboard(context: Context, account: Int, msg: MessageObject) {
        try {
            val file: File? = FileLoader.getInstance(account).getPathToMessage(msg.messageOwner)
            if (file == null || !file.exists()) {
                Toast.makeText(
                    context,
                    BalgramLocale.tr("Фото ещё не загружено", "Photo is not downloaded yet"),
                    Toast.LENGTH_SHORT
                ).show()
                return
            }
            val uri = FileProvider.getUriForFile(
                context,
                ApplicationLoader.getApplicationId() + ".provider",
                file
            )
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newUri(context.contentResolver, "Photo", uri))
            Toast.makeText(
                context,
                BalgramLocale.tr("Фото скопировано", "Photo copied"),
                Toast.LENGTH_SHORT
            ).show()
        } catch (_: Throwable) {
            Toast.makeText(
                context,
                BalgramLocale.tr("Не удалось скопировать фото", "Failed to copy photo"),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    @JvmStatic
    fun showDetailsOrEditHistoryFallback(
        context: Context,
        account: Int,
        dialogId: Long,
        msg: MessageObject
    ) {
        AyuDialogs.showMessageInfoDialog(context, account, dialogId, msg)
    }

    @JvmStatic
    fun isDeletedOrHasEdits(account: Int, dialogId: Long, msg: MessageObject): Boolean {
        return AyuMessageManager.isMessageDeleted(msg) ||
            AyuMessageManager.hasEditHistory(account, dialogId, msg.id)
    }
}
