package com.balgram.pure.ui

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.data.pins.LocalPinsManager
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.ChatObject
import org.telegram.messenger.DialogObject
import org.telegram.messenger.MessagesController
import org.telegram.messenger.NotificationCenter
import org.telegram.messenger.R
import org.telegram.messenger.UserObject
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Cells.HeaderCell
import org.telegram.ui.Cells.ShadowSectionCell
import org.telegram.ui.Cells.TextCheckCell
import org.telegram.ui.Cells.TextInfoPrivacyCell
import org.telegram.ui.Cells.TextSettingsCell
import org.telegram.ui.Components.BulletinFactory
import org.telegram.ui.Components.LayoutHelper
import org.telegram.ui.Components.RecyclerListView

/**
 * Settings and ordering screen for unlimited local chat pins.
 */
class LocalPinsSettingsActivity : BaseFragment() {
    private var listView: RecyclerListView? = null
    private var listAdapter: ListAdapter? = null
    private var pinnedIds: List<Long> = emptyList()

    private var rowCount = 0
    private var optionsHeaderRow = -1
    private var enabledRow = -1
    private var beforeServerRow = -1
    private var showIconRow = -1
    private var optionsShadowRow = -1

    private var pinsHeaderRow = -1
    private var pinsStartRow = -1
    private var pinsEndRow = -1
    private var emptyPinsInfoRow = -1
    private var clearAllRow = -1
    private var footerInfoRow = -1

    override fun onFragmentCreate(): Boolean {
        reloadData()
        return super.onFragmentCreate()
    }

    override fun onResume() {
        super.onResume()
        reloadData()
        listAdapter?.notifyDataSetChanged()
    }

    private fun reloadData() {
        pinnedIds = LocalPinsManager.getPinnedIds(currentAccount)
        rowCount = 0
        optionsHeaderRow = rowCount++
        enabledRow = rowCount++
        beforeServerRow = rowCount++
        showIconRow = rowCount++
        optionsShadowRow = rowCount++

        pinsHeaderRow = rowCount++
        if (pinnedIds.isEmpty()) {
            pinsStartRow = -1
            pinsEndRow = -1
            emptyPinsInfoRow = rowCount++
            clearAllRow = -1
        } else {
            pinsStartRow = rowCount
            rowCount += pinnedIds.size
            pinsEndRow = rowCount
            emptyPinsInfoRow = -1
            clearAllRow = rowCount++
        }
        footerInfoRow = rowCount++
    }

    private fun notifyDialogsChanged() {
        MessagesController.getInstance(currentAccount).sortDialogs(null)
        NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.dialogsNeedReload)
    }

    private fun getDialogDisplayName(dialogId: Long): String {
        val mc = MessagesController.getInstance(currentAccount)
        return when {
            DialogObject.isUserDialog(dialogId) -> {
                val user = mc.getUser(dialogId)
                if (user != null) {
                    if (user.self) "Избранное" else UserObject.getUserName(user)
                } else {
                    "Пользователь $dialogId"
                }
            }
            DialogObject.isChatDialog(dialogId) -> {
                val chat = mc.getChat(-dialogId)
                if (chat != null) {
                    if (ChatObject.isChannelAndNotMegaGroup(chat)) "${chat.title} (канал)" else chat.title
                } else {
                    "Чат $dialogId"
                }
            }
            else -> "Диалог $dialogId"
        }
    }

    private fun showPinActionsDialog(dialogId: Long, index: Int) {
        val items = ArrayList<String>()
        val actions = ArrayList<Int>()
        if (index > 0) {
            items.add("Поднять выше")
            actions.add(1)
        }
        if (index < pinnedIds.lastIndex) {
            items.add("Опустить ниже")
            actions.add(2)
        }
        items.add("Открепить локально")
        actions.add(3)

        val builder = AlertDialog.Builder(parentActivity)
        builder.setTitle(getDialogDisplayName(dialogId))
        builder.setItems(items.toTypedArray()) { _, which ->
            when (actions[which]) {
                1 -> LocalPinsManager.moveUp(currentAccount, dialogId)
                2 -> LocalPinsManager.moveDown(currentAccount, dialogId)
                3 -> {
                    LocalPinsManager.unpin(currentAccount, dialogId)
                    BulletinFactory.of(this).createSimpleBulletin(R.raw.info, "Чат откреплён локально").show()
                }
            }
            reloadData()
            listAdapter?.notifyDataSetChanged()
        }
        builder.setNegativeButton("Отмена", null)
        showDialog(builder.create())
    }

    private fun confirmClearAll() {
        val builder = AlertDialog.Builder(parentActivity)
        builder.setTitle("Очистить локальные закрепы?")
        builder.setMessage("Будут откреплены все локально закреплённые чаты (${pinnedIds.size}). Серверные закрепы Telegram не затронутся.")
        builder.setPositiveButton("Очистить") { _, _ ->
            LocalPinsManager.clearAll(currentAccount)
            reloadData()
            listAdapter?.notifyDataSetChanged()
            BulletinFactory.of(this).createSimpleBulletin(R.raw.info, "Локальные закрепы очищены").show()
        }
        builder.setNegativeButton("Отмена", null)
        showDialog(builder.create())
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle("Локальные закрепы")
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                if (id == -1) finishFragment()
            }
        })

        val frameLayout = FrameLayout(context)
        frameLayout.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray))
        fragmentView = frameLayout

        listAdapter = ListAdapter(context)
        listView = RecyclerListView(context).apply {
            layoutManager = LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false)
            isVerticalScrollBarEnabled = false
            adapter = listAdapter
            setOnItemClickListener { _, position ->
                when {
                    position == enabledRow -> {
                        val next = !BalgramConfig.isLocalPinsEnabled()
                        BalgramConfig.setLocalPinsEnabled(next)
                        notifyDialogsChanged()
                        listAdapter?.notifyItemChanged(enabledRow)
                    }
                    position == beforeServerRow -> {
                        val next = !BalgramConfig.isLocalPinsBeforeServer()
                        BalgramConfig.setLocalPinsBeforeServer(next)
                        notifyDialogsChanged()
                        listAdapter?.notifyItemChanged(beforeServerRow)
                    }
                    position == showIconRow -> {
                        val next = !BalgramConfig.isLocalPinsShowIcon()
                        BalgramConfig.setLocalPinsShowIcon(next)
                        NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.dialogsNeedReload)
                        listAdapter?.notifyItemChanged(showIconRow)
                    }
                    position == clearAllRow -> confirmClearAll()
                    pinsStartRow != -1 && position in pinsStartRow until pinsEndRow -> {
                        val idx = position - pinsStartRow
                        showPinActionsDialog(pinnedIds[idx], idx)
                    }
                }
            }
        }
        frameLayout.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT.toFloat()))
        return fragmentView
    }

    private inner class ListAdapter(private val context: Context) : RecyclerListView.SelectionAdapter() {
        private val TYPE_HEADER = 0
        private val TYPE_CHECK = 1
        private val TYPE_SETTINGS = 2
        private val TYPE_SHADOW = 3
        private val TYPE_INFO = 4

        override fun getItemCount(): Int = rowCount

        override fun isEnabled(holder: RecyclerView.ViewHolder): Boolean {
            val pos = holder.adapterPosition
            return pos == enabledRow ||
                pos == beforeServerRow ||
                pos == showIconRow ||
                pos == clearAllRow ||
                (pinsStartRow != -1 && pos in pinsStartRow until pinsEndRow)
        }

        override fun getItemViewType(position: Int): Int = when {
            position == optionsHeaderRow || position == pinsHeaderRow -> TYPE_HEADER
            position == enabledRow || position == beforeServerRow || position == showIconRow -> TYPE_CHECK
            position == optionsShadowRow -> TYPE_SHADOW
            position == emptyPinsInfoRow || position == footerInfoRow -> TYPE_INFO
            else -> TYPE_SETTINGS
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val view: View = when (viewType) {
                TYPE_HEADER -> HeaderCell(context).apply {
                    setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite))
                }
                TYPE_CHECK -> TextCheckCell(context).apply {
                    setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite))
                }
                TYPE_SETTINGS -> TextSettingsCell(context).apply {
                    setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite))
                }
                TYPE_SHADOW -> ShadowSectionCell(context)
                else -> TextInfoPrivacyCell(context).apply {
                    setPadding(AndroidUtilities.dp(21f), AndroidUtilities.dp(12f), AndroidUtilities.dp(21f), AndroidUtilities.dp(12f))
                }
            }
            view.layoutParams = RecyclerView.LayoutParams(
                RecyclerView.LayoutParams.MATCH_PARENT,
                RecyclerView.LayoutParams.WRAP_CONTENT
            )
            return RecyclerListView.Holder(view)
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            when {
                position == optionsHeaderRow -> (holder.itemView as HeaderCell).setText("Параметры")
                position == enabledRow -> (holder.itemView as TextCheckCell).setTextAndCheck(
                    "Локальные закрепления",
                    BalgramConfig.isLocalPinsEnabled(),
                    true
                )
                position == beforeServerRow -> (holder.itemView as TextCheckCell).setTextAndCheck(
                    "Показывать выше серверных",
                    BalgramConfig.isLocalPinsBeforeServer(),
                    true
                )
                position == showIconRow -> (holder.itemView as TextCheckCell).setTextAndCheck(
                    "Показывать иконку в списке",
                    BalgramConfig.isLocalPinsShowIcon(),
                    false
                )
                position == pinsHeaderRow -> (holder.itemView as HeaderCell).setText("Закреплённые чаты (${pinnedIds.size})")
                position == emptyPinsInfoRow -> (holder.itemView as TextInfoPrivacyCell).setText(
                    "Пока нет локально закреплённых чатов. Удерживайте любой чат в списке и выберите «Закрепить локально»."
                )
                position == clearAllRow -> {
                    val cell = holder.itemView as TextSettingsCell
                    cell.setTextColor(Theme.getColor(Theme.key_text_RedRegular))
                    cell.setText("Очистить все локальные закрепы", false)
                }
                position == footerInfoRow -> (holder.itemView as TextInfoPrivacyCell).setText(
                    "Локальные закрепы хранятся только на этом устройстве без серверного лимита Telegram и без отправки pinDialog на сервер. " +
                        "Нажмите на чат выше, чтобы изменить порядок или открепить его."
                )
                pinsStartRow != -1 && position in pinsStartRow until pinsEndRow -> {
                    val idx = position - pinsStartRow
                    val dialogId = pinnedIds[idx]
                    val cell = holder.itemView as TextSettingsCell
                    cell.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText))
                    cell.setTextAndValue(
                        getDialogDisplayName(dialogId),
                        "#${idx + 1}",
                        idx < pinnedIds.lastIndex
                    )
                }
            }
        }
    }
}
