package com.balgram.pure.ui

import android.content.Context
import android.text.InputType
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.i18n.BalgramLocale
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.DialogObject
import org.telegram.messenger.MessagesController
import org.telegram.messenger.R
import org.telegram.messenger.UserObject
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.ActionBarMenuItem
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Cells.CheckBoxCell
import org.telegram.ui.Components.LayoutHelper
import org.telegram.ui.Components.RecyclerListView
import java.util.Locale

/**
 * Dialog/chat selector for AyuGram exception lists (deleted messages / edit history).
 */
class AyuChatExceptionsActivity(private val isForEdited: Boolean) : BaseFragment() {

    private data class ChatRow(
        val dialogId: Long,
        val title: String,
        val subtitle: String
    )

    private var listView: RecyclerListView? = null
    private var adapter: ListAdapter? = null
    private var searchItem: ActionBarMenuItem? = null

    private fun screenTitle(): String = if (isForEdited) {
        BalgramLocale.tr("Исключения: правки", "Exceptions: edits")
    } else {
        BalgramLocale.tr("Исключения: удалённые", "Exceptions: deleted")
    }

    override fun onResume() {
        super.onResume()
        actionBar?.setTitle(screenTitle())
        searchItem?.setSearchFieldHint(BalgramLocale.tr("Поиск чата или ID...", "Search chat or ID..."))
        loadDialogs()
    }

    private val allRows = ArrayList<ChatRow>()
    private val filteredRows = ArrayList<ChatRow>()
    private val selectedIds = HashSet<Long>()
    private var searchQuery: String = ""

    override fun onFragmentCreate(): Boolean {
        selectedIds.clear()
        selectedIds.addAll(
            if (isForEdited) BalgramConfig.getAyuEditedExceptions()
            else BalgramConfig.getAyuDeletedExceptions()
        )
        loadDialogs()
        return super.onFragmentCreate()
    }

    private fun loadDialogs() {
        allRows.clear()
        val mc = MessagesController.getInstance(currentAccount)
        val seen = HashSet<Long>()

        val dialogs = try {
            mc.allDialogs
        } catch (_: Throwable) {
            null
        }
        if (dialogs != null) {
            for (d in dialogs) {
                val did = d.id
                if (did == 0L || !seen.add(did)) continue
                allRows.add(buildRow(mc, did))
            }
        }
        // Ensure previously saved IDs remain visible even if not currently loaded
        for (did in selectedIds) {
            if (seen.add(did)) {
                allRows.add(0, buildRow(mc, did))
            }
        }
        applyFilter()
    }

    private fun buildRow(mc: MessagesController, dialogId: Long): ChatRow {
        val title: String
        val type: String
        if (DialogObject.isUserDialog(dialogId)) {
            val u = mc.getUser(dialogId)
            title = if (u != null) UserObject.getUserName(u) else BalgramLocale.trFmt("Пользователь %d", "User %d", dialogId)
            type = if (u?.bot == true) BalgramLocale.tr("Бот", "Bot") else BalgramLocale.tr("Личный чат", "Private chat")
        } else if (DialogObject.isChatDialog(dialogId)) {
            val c = mc.getChat(-dialogId)
            title = c?.title ?: BalgramLocale.trFmt("Чат %d", "Chat %d", dialogId)
            type = if (c != null && c.broadcast) BalgramLocale.tr("Канал", "Channel") else BalgramLocale.tr("Группа", "Group")
        } else {
            title = BalgramLocale.trFmt("Секретный чат %d", "Secret chat %d", dialogId)
            type = BalgramLocale.tr("Секретный", "Secret")
        }
        return ChatRow(dialogId, title, "$type • $dialogId")
    }

    private fun applyFilter() {
        filteredRows.clear()
        val q = searchQuery.trim().lowercase(Locale.getDefault())
        if (q.isEmpty()) {
            filteredRows.addAll(allRows)
        } else {
            for (row in allRows) {
                if (row.title.lowercase(Locale.getDefault()).contains(q) ||
                    row.dialogId.toString().contains(q)
                ) {
                    filteredRows.add(row)
                }
            }
        }
        adapter?.notifyDataSetChanged()
    }

    private fun saveSelection() {
        if (isForEdited) {
            BalgramConfig.setAyuEditedExceptions(selectedIds)
        } else {
            BalgramConfig.setAyuDeletedExceptions(selectedIds)
        }
    }

    private fun showManualAddDialog(context: Context) {
        val input = EditText(context).apply {
            hint = BalgramLocale.tr("Например: -1001234567890", "Example: -1001234567890")
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_SIGNED
            setSingleLine(true)
            setTextColor(Theme.getColor(Theme.key_dialogTextBlack))
            setHintTextColor(Theme.getColor(Theme.key_dialogTextHint))
        }
        val wrap = FrameLayout(context).apply {
            val p = AndroidUtilities.dp(20f)
            setPadding(p, AndroidUtilities.dp(8f), p, 0)
            addView(input, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT.toFloat()))
        }
        AlertDialog.Builder(context)
            .setTitle(BalgramLocale.tr("Добавить dialog_id", "Add dialog ID"))
            .setView(wrap)
            .setPositiveButton(BalgramLocale.tr("Добавить", "Add")) { _, _ ->
                val id = input.text.toString().trim().toLongOrNull()
                if (id == null || id == 0L) {
                    Toast.makeText(
                        context,
                        BalgramLocale.tr("Введите корректный числовой ID", "Enter a valid numeric ID"),
                        Toast.LENGTH_SHORT
                    ).show()
                    return@setPositiveButton
                }
                selectedIds.add(id)
                saveSelection()
                loadDialogs()
            }
            .setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
            .show()
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle(screenTitle())
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                when (id) {
                    -1 -> finishFragment()
                    1 -> showManualAddDialog(context)
                }
            }
        })

        val menu = actionBar.createMenu()
        val item = menu.addItem(0, R.drawable.outline_header_search).setIsSearchField(true)
        searchItem = item
        item.setActionBarMenuItemSearchListener(object : ActionBarMenuItem.ActionBarMenuItemSearchListener() {
            override fun onSearchExpand() {}
            override fun onSearchCollapse() {
                searchQuery = ""
                applyFilter()
            }

            override fun onTextChanged(editText: EditText) {
                searchQuery = editText.text?.toString() ?: ""
                applyFilter()
            }
        })
        item.setSearchFieldHint(BalgramLocale.tr("Поиск чата или ID...", "Search chat or ID..."))
        menu.addItem(1, R.drawable.msg_add)

        val frame = FrameLayout(context).apply {
            setBackgroundColor(com.balgram.pure.ui.theme.PureUiStyleHelper.getScreenBackgroundColor())
        }
        com.balgram.pure.ui.theme.PureUiStyleHelper.applyActionBarStyle(actionBar)
        fragmentView = frame

        adapter = ListAdapter(context)
        listView = RecyclerListView(context).apply {
            layoutManager = LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false)
            isVerticalScrollBarEnabled = false
            clipToPadding = false
            adapter = this@AyuChatExceptionsActivity.adapter
            setOnItemClickListener { view, position ->
                if (position !in filteredRows.indices) return@setOnItemClickListener
                val row = filteredRows[position]
                val nowChecked = if (selectedIds.contains(row.dialogId)) {
                    selectedIds.remove(row.dialogId)
                    false
                } else {
                    selectedIds.add(row.dialogId)
                    true
                }
                (view as? CheckBoxCell)?.setChecked(nowChecked, true)
                saveSelection()
            }
        }
        frame.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT.toFloat()))
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(frame) { _, insets ->
            val bottom = insets.getInsets(
                androidx.core.view.WindowInsetsCompat.Type.navigationBars() or androidx.core.view.WindowInsetsCompat.Type.ime()
            ).bottom
            listView?.setPadding(0, 0, 0, bottom + AndroidUtilities.dp(12f))
            insets
        }
        return fragmentView
    }

    private inner class ListAdapter(private val context: Context) : RecyclerListView.SelectionAdapter() {
        override fun getItemCount(): Int = filteredRows.size
        override fun isEnabled(holder: RecyclerView.ViewHolder): Boolean = true

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val cell = CheckBoxCell(context, 1).apply {
                setBackgroundColor(com.balgram.pure.ui.theme.PureUiStyleHelper.getCardBackgroundColor())
            }
            cell.layoutParams = RecyclerView.LayoutParams(
                RecyclerView.LayoutParams.MATCH_PARENT,
                RecyclerView.LayoutParams.WRAP_CONTENT
            )
            return RecyclerListView.Holder(cell)
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            val row = filteredRows[position]
            val cell = holder.itemView as CheckBoxCell
            cell.setText(row.title, row.subtitle, selectedIds.contains(row.dialogId), position != filteredRows.lastIndex)
        }
    }
}
