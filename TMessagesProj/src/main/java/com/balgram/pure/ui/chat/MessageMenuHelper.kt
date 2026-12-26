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
import org.telegram.ui.Components.LayoutHelper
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
                ))
            if (remove) {
                options.removeAt(i)
                items.removeAt(i)
                icons.removeAt(i)
            }
            i--
        }

        // Remove stock history/info items if turned off in Message Menu settings
        if (!BalgramConfig.isMsgMenuHistory()) {
            removeOption(ChatActivity.OPTION_AYU_EDIT_HISTORY, icons, items, options)
        }
        if (!BalgramConfig.isMsgMenuDetails()) {
            removeOption(ChatActivity.OPTION_AYU_INFO, icons, items, options)
        }

        val isPhoto = selectedObject.messageOwner?.media?.photo != null &&
            !selectedObject.isSecretMedia &&
            !selectedObject.needDrawBluredPreview()
        if (isPhoto && BalgramConfig.isMsgMenuCopyPhoto() && !noforwardsOrPaidMedia) {
            items.add("Копировать фото")
            options.add(ChatActivity.OPTION_BALGRAM_COPY_PHOTO)
            icons.add(R.drawable.msg_photos)
        }

        if (allowChatActions && BalgramConfig.isMsgMenuRepeat() && selectedObject.id > 0 && !selectedObject.isSponsored) {
            items.add("Повторить (+1)")
            options.add(ChatActivity.OPTION_BALGRAM_REPEAT)
            icons.add(R.drawable.msg_retry)
        }

        if (BalgramConfig.isMsgMenuClear() && selectedObject.id > 0 && !selectedObject.isSponsored) {
            items.add("Очистить")
            options.add(ChatActivity.OPTION_BALGRAM_CLEAR)
            icons.add(R.drawable.msg_clear)
        }

        if (BalgramConfig.isMsgMenuDetails() && !options.contains(ChatActivity.OPTION_AYU_INFO) && selectedObject.id > 0) {
            items.add("Детали")
            options.add(ChatActivity.OPTION_AYU_INFO)
            icons.add(R.drawable.msg_info)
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
                    ChatActivity.OPTION_REPLY -> "Ответить"
                    ChatActivity.OPTION_DELETE -> "Удалить"
                    ChatActivity.OPTION_COPY -> "Копир."
                    ChatActivity.OPTION_FORWARD -> "Пересл."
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
        if (style == MessageMenuStyle.GLASS) return // keep stock blurred glass

        val isDark = BalgramSettingsUi.isDark()
        val bgColor = when (style) {
            MessageMenuStyle.CLASSIC -> if (isDark) 0xFF1E1E22.toInt() else 0xFFFFFFFF.toInt()
            MessageMenuStyle.COMPACT -> if (isDark) 0xFF19191D.toInt() else 0xFFFFFFFF.toInt()
            MessageMenuStyle.GLASS -> return
        }
        val radius = if (style == MessageMenuStyle.COMPACT) 14f else 12f
        popupLayout.background = PureDrawableFactory.createRoundedRect(bgColor, radius)
        popupLayout.elevation = AndroidUtilities.dp(8f).toFloat()
    }

    @JvmStatic
    fun adjustMenuItemHeightIfCompact(item: View) {
        if (!BalgramConfig.isInitialized() || getMenuStyle() != MessageMenuStyle.COMPACT) return
        if (item is org.telegram.ui.ActionBar.ActionBarMenuSubItem) {
            item.setItemHeight(40)
            item.textView?.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f)
        }
    }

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
                if (isDark) 0xFF202024.toInt() else 0xFFFFFFFF.toInt(),
                if (isDark) 0xDC else 0xE2
            )
            MessageMenuStyle.CLASSIC -> if (isDark) 0xFF1E1E22.toInt() else 0xFFFFFFFF.toInt()
            MessageMenuStyle.COMPACT -> if (isDark) 0xFF19191D.toInt() else 0xFFFFFFFF.toInt()
        }
        val accent = BalgramSettingsUi.accentColor()
        val textColor = BalgramSettingsUi.textPrimary()
        val dangerColor = BalgramSettingsUi.dangerColor()

        val bar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = PureDrawableFactory.createRoundedRect(surface, 16f)
            elevation = AndroidUtilities.dp(8f).toFloat()
            val pad = AndroidUtilities.dp(if (style == MessageMenuStyle.COMPACT) 4f else 6f)
            setPadding(pad, pad, pad, pad)
        }
        for (a in actions) {
            val fg = if (a.isDanger) dangerColor else textColor
            val iconTint = if (a.isDanger) dangerColor else accent
            val btn = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                background = BalgramSettingsUi.createRowRipple()
                isClickable = true
                isFocusable = true
                setPadding(AndroidUtilities.dp(8f), AndroidUtilities.dp(6f), AndroidUtilities.dp(8f), AndroidUtilities.dp(6f))
                setOnClickListener { onClick(a.option) }

                addView(ImageView(context).apply {
                    setImageResource(a.iconRes)
                    scaleType = ImageView.ScaleType.CENTER_INSIDE
                    setColorFilter(iconTint)
                }, LinearLayout.LayoutParams(AndroidUtilities.dp(20f), AndroidUtilities.dp(20f)))

                addView(TextView(context).apply {
                    text = a.label
                    setTextSize(TypedValue.COMPLEX_UNIT_DIP, 10.5f)
                    setTextColor(fg)
                    maxLines = 1
                }, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = AndroidUtilities.dp(2f) })
            }
            bar.addView(btn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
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
                    .setTitle("Очистить историю чата?")
                    .setMessage("Удалить все сообщения в этом чате для вас?")
                    .setPositiveButton("Очистить") { _, _ ->
                        MessagesController.getInstance(account).deleteDialog(dialogId, 2)
                    }
                    .setNegativeButton("Отмена", null)
                    .show()
                true
            }
            else -> false
        }
    }

    private fun copyPhotoToClipboard(context: Context, account: Int, msg: MessageObject) {
        try {
            val file: File? = FileLoader.getInstance(account).getPathToMessage(msg.messageOwner)
            if (file == null || !file.exists()) {
                Toast.makeText(context, "Фото ещё не загружено", Toast.LENGTH_SHORT).show()
                return
            }
            val uri = FileProvider.getUriForFile(
                context,
                ApplicationLoader.getApplicationId() + ".provider",
                file
            )
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newUri(context.contentResolver, "Photo", uri))
            Toast.makeText(context, "Фото скопировано", Toast.LENGTH_SHORT).show()
        } catch (_: Throwable) {
            Toast.makeText(context, "Не удалось скопировать фото", Toast.LENGTH_SHORT).show()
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
