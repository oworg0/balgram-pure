package com.balgram.pure.ui.chat

import android.content.Context
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.config.BalgramConfig.DoubleTapAction
import com.balgram.pure.config.BalgramConfig.SwipeAction
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.ui.common.BalgramSettingsUi
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.MessageObject
import org.telegram.messenger.R
import org.telegram.messenger.SendMessagesHelper
import org.telegram.messenger.UserConfig
import org.telegram.ui.ActionBar.ActionBarPopupWindow
import org.telegram.ui.ChatActivity
import org.telegram.ui.Components.LayoutHelper

/**
 * Coordinates double-tap and swipe-action gestures in ChatActivity
 * and provides icon/popup builders for ChatsSettingsActivity & SwipeActionsSettingsActivity.
 */
object ChatGesturesHelper {

    @JvmStatic
    fun getDoubleTapIconRes(action: DoubleTapAction): Int = when (action) {
        DoubleTapAction.NONE -> R.drawable.msg_cancel
        DoubleTapAction.REACTION -> R.drawable.msg_reactions2
        DoubleTapAction.REPLY -> R.drawable.menu_reply
        DoubleTapAction.COPY -> R.drawable.msg_copy
        DoubleTapAction.FORWARD -> R.drawable.msg_forward
        DoubleTapAction.SAVE -> R.drawable.outline_saved_24
        DoubleTapAction.REPEAT -> R.drawable.msg_retry
        DoubleTapAction.DELETE -> R.drawable.msg_delete
        DoubleTapAction.TRANSLATE -> R.drawable.msg_translate
    }

    @JvmStatic
    fun getSwipeIconRes(action: SwipeAction): Int = when (action) {
        SwipeAction.REPLY -> R.drawable.menu_reply
        SwipeAction.REACTION -> R.drawable.msg_reactions2
        SwipeAction.COPY -> R.drawable.msg_copy
        SwipeAction.FORWARD -> R.drawable.msg_forward
        SwipeAction.EDIT -> R.drawable.msg_edit
        SwipeAction.SAVE -> R.drawable.outline_saved_24
        SwipeAction.REPEAT -> R.drawable.msg_retry
        SwipeAction.DELETE -> R.drawable.msg_delete
        SwipeAction.TRANSLATE -> R.drawable.msg_translate
    }

    @JvmStatic
    fun getDoubleTapActionForMessage(messageObject: MessageObject?): DoubleTapAction {
        if (messageObject == null) return DoubleTapAction.NONE
        return if (messageObject.isOutOwner) {
            BalgramConfig.getDoubleTapOutgoing()
        } else {
            BalgramConfig.getDoubleTapIncoming()
        }
    }

    /**
     * Returns:
     * - 1 if handled as a custom balGram double-tap action (caller should return true)
     * - 0 to fall through to stock Telegram double-tap reaction logic
     * - -1 to disable double-tap completely (caller should return false)
     */
    @JvmStatic
    fun checkHasDoubleTap(messageObject: MessageObject?): Int {
        if (!BalgramConfig.isInitialized() || messageObject == null) return 0
        if (messageObject.isDateObject || messageObject.isSending || messageObject.isEditing || messageObject.isSponsored) {
            return -1
        }
        return when (getDoubleTapActionForMessage(messageObject)) {
            DoubleTapAction.NONE -> -1
            DoubleTapAction.REACTION -> 0
            else -> 1
        }
    }

    /**
     * Executes configured double-tap action. Returns true if consumed (no stock reaction should run).
     */
    @JvmStatic
    fun handleDoubleTap(chatActivity: ChatActivity, messageObject: MessageObject?): Boolean {
        if (!BalgramConfig.isInitialized() || messageObject == null) return false
        val action = getDoubleTapActionForMessage(messageObject)
        return when (action) {
            DoubleTapAction.NONE -> true
            DoubleTapAction.REACTION -> false
            DoubleTapAction.REPLY -> {
                chatActivity.showFieldPanelForReply(messageObject)
                true
            }
            DoubleTapAction.COPY -> {
                chatActivity.performBalgramMenuOption(messageObject, null, ChatActivity.OPTION_COPY)
                true
            }
            DoubleTapAction.FORWARD -> {
                chatActivity.performBalgramMenuOption(messageObject, null, ChatActivity.OPTION_FORWARD)
                true
            }
            DoubleTapAction.SAVE -> {
                saveToSavedMessages(chatActivity, messageObject)
                true
            }
            DoubleTapAction.REPEAT -> {
                chatActivity.performBalgramMenuOption(messageObject, null, ChatActivity.OPTION_BALGRAM_REPEAT)
                true
            }
            DoubleTapAction.DELETE -> {
                chatActivity.performBalgramMenuOption(messageObject, null, ChatActivity.OPTION_DELETE)
                true
            }
            DoubleTapAction.TRANSLATE -> {
                chatActivity.performBalgramMenuOption(messageObject, null, ChatActivity.OPTION_TRANSLATE)
                true
            }
        }
    }

    /**
     * Executes the top active swipe action (from SwipeActionsSettingsActivity order).
     * Returns true if consumed, false to fall through to stock reply swipe.
     */
    @JvmStatic
    fun handleSwipeAction(
        chatActivity: ChatActivity,
        messageObject: MessageObject?,
        cellView: View?
    ): Boolean = handleSwipeAction(chatActivity, messageObject, cellView, 0f)

    @JvmStatic
    fun handleSwipeAction(
        chatActivity: ChatActivity,
        messageObject: MessageObject?,
        cellView: View?,
        offsetPx: Float
    ): Boolean {
        if (!BalgramConfig.isInitialized() || messageObject == null) return false
        val enabled = BalgramConfig.getSwipeEnabledActions()
        if (enabled.isEmpty()) return true // all disabled
        val primary = if (enabled.size == 1 || kotlin.math.abs(offsetPx) < AndroidUtilities.dpf2(96f)) {
            enabled[0]
        } else {
            val extraSteps = ((kotlin.math.abs(offsetPx) - AndroidUtilities.dpf2(72f)) / AndroidUtilities.dpf2(46f)).toInt()
            val dirStep = if (BalgramConfig.isSwipeReverseScroll()) -extraSteps else extraSteps
            val rawIdx = if (BalgramConfig.isSwipeLoop()) {
                ((dirStep % enabled.size) + enabled.size) % enabled.size
            } else {
                dirStep.coerceIn(0, enabled.size - 1)
            }
            enabled[rawIdx]
        }
        return when (primary) {
            SwipeAction.REPLY -> false // let stock Telegram reply-swipe run cleanly (supports channels/topics/quotes)
            SwipeAction.REACTION -> {
                if (cellView != null) {
                    chatActivity.triggerBalgramQuickReaction(cellView, messageObject)
                }
                true
            }
            SwipeAction.COPY -> {
                chatActivity.performBalgramMenuOption(messageObject, null, ChatActivity.OPTION_COPY)
                true
            }
            SwipeAction.FORWARD -> {
                chatActivity.performBalgramMenuOption(messageObject, null, ChatActivity.OPTION_FORWARD)
                true
            }
            SwipeAction.EDIT -> {
                chatActivity.performBalgramMenuOption(messageObject, null, ChatActivity.OPTION_EDIT)
                true
            }
            SwipeAction.SAVE -> {
                saveToSavedMessages(chatActivity, messageObject)
                true
            }
            SwipeAction.REPEAT -> {
                chatActivity.performBalgramMenuOption(messageObject, null, ChatActivity.OPTION_BALGRAM_REPEAT)
                true
            }
            SwipeAction.DELETE -> {
                chatActivity.performBalgramMenuOption(messageObject, null, ChatActivity.OPTION_DELETE)
                true
            }
            SwipeAction.TRANSLATE -> {
                chatActivity.performBalgramMenuOption(messageObject, null, ChatActivity.OPTION_TRANSLATE)
                true
            }
        }
    }

    @JvmStatic
    fun saveToSavedMessages(chatActivity: ChatActivity, messageObject: MessageObject) {
        val account = chatActivity.currentAccount
        val selfId = UserConfig.getInstance(account).clientUserId
        if (selfId == 0L) return
        val list = ArrayList<MessageObject>(1)
        list.add(messageObject)
        SendMessagesHelper.getInstance(account).sendMessage(
            list,
            selfId,
            false,
            false,
            false,
            0,
            0L
        )
        chatActivity.parentActivity?.let {
            Toast.makeText(
                it,
                BalgramLocale.tr("Сохранено в Избранное", "Saved to Saved Messages"),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    /**
     * Anchored dropdown popup menu with native outline icons and checkmark for Double Tap selection.
     */
    @JvmStatic
    fun showDoubleTapDropdown(
        context: Context,
        anchor: View,
        selected: DoubleTapAction,
        onSelected: (DoubleTapAction) -> Unit
    ) {
        val accent = BalgramSettingsUi.accentColor()
        val textPrimary = BalgramSettingsUi.textPrimary()
        val iconColor = BalgramSettingsUi.textSecondary()

        val popupLayout = ActionBarPopupWindow.ActionBarPopupWindowLayout(context)
        popupLayout.setBackgroundColor(BalgramSettingsUi.elevatedSurfaceColor())
        val popupWindow = ActionBarPopupWindow(
            popupLayout,
            AndroidUtilities.dp(220f),
            LayoutHelper.WRAP_CONTENT
        ).apply {
            setAnimationEnabled(true)
            setAnimationStyle(R.style.PopupContextAnimation2)
            setOutsideTouchable(true)
            setClippingEnabled(true)
            setInputMethodMode(ActionBarPopupWindow.INPUT_METHOD_NOT_NEEDED)
            isFocusable = true
        }

        DoubleTapAction.values().forEach { action ->
            val isSelected = action == selected
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = BalgramSettingsUi.createRowRipple()
                isClickable = true
                isFocusable = true
                setPadding(
                    AndroidUtilities.dp(14f),
                    AndroidUtilities.dp(10f),
                    AndroidUtilities.dp(14f),
                    AndroidUtilities.dp(10f)
                )
                minimumHeight = AndroidUtilities.dp(44f)
                setOnClickListener {
                    popupWindow.dismiss()
                    onSelected(action)
                }
            }
            row.addView(ImageView(context).apply {
                setImageResource(getDoubleTapIconRes(action))
                scaleType = ImageView.ScaleType.CENTER_INSIDE
                setColorFilter(if (isSelected) accent else iconColor)
            }, LinearLayout.LayoutParams(AndroidUtilities.dp(21f), AndroidUtilities.dp(21f)).apply {
                rightMargin = AndroidUtilities.dp(13f)
            })
            row.addView(TextView(context).apply {
                text = action.title
                textSize = 15f
                setTextColor(if (isSelected) accent else textPrimary)
                typeface = if (isSelected) AndroidUtilities.bold() else null
            }, LinearLayout.LayoutParams(0, LayoutHelper.WRAP_CONTENT, 1f))
            if (isSelected) {
                row.addView(ImageView(context).apply {
                    setImageResource(R.drawable.msg_text_check)
                    scaleType = ImageView.ScaleType.CENTER_INSIDE
                    setColorFilter(accent)
                }, LinearLayout.LayoutParams(AndroidUtilities.dp(18f), AndroidUtilities.dp(18f)).apply {
                    leftMargin = AndroidUtilities.dp(8f)
                })
            }
            popupLayout.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        }

        popupWindow.showAsDropDown(anchor, anchor.width - AndroidUtilities.dp(232f), -anchor.height / 2)
    }
}
