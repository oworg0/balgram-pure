package com.balgram.pure.ui

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.data.ayu.AyuMediaManager
import com.balgram.pure.data.ayu.AyuMessageManager
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.R
import org.telegram.messenger.UserConfig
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
import org.telegram.ui.Components.LayoutHelper
import org.telegram.ui.Components.RecyclerListView

/**
 * Full AyuGram settings screen for balGram Pure.
 * Organized into 6 sections matching Stage 2.1 requirements:
 * 1. Ghost Mode
 * 2. Message History (balgram_ayu.db & ayu_media/)
 * 3. Deleted Appearance
 * 4. Activity (Last Seen / Read Dates)
 * 5. Protected Chats (noforwards bypass)
 * 6. Security (Hide phone number / Bot account)
 */
class AyuGramSettingsActivity : BaseFragment() {

    private var listView: RecyclerListView? = null
    private var listAdapter: ListAdapter? = null

    private var rowCount = 0

    // 1. Ghost Mode
    private var ghostHeaderRow = -1
    private var ghostEnabledRow = -1
    private var ghostDontReadMsgsRow = -1
    private var ghostDontTypingRow = -1
    private var ghostDontOnlineRow = -1
    private var ghostDontReadStoriesRow = -1
    private var ghostAskBeforeStoryRow = -1
    private var ghostMarkReadOnInteractRow = -1
    private var ghostSendSilentRow = -1
    private var ghostSendScheduledRow = -1
    private var ghostShadowRow = -1

    // 2. Message History
    private var historyHeaderRow = -1
    private var saveDeletedRow = -1
    private var saveDelPrivateRow = -1
    private var saveDelGroupsRow = -1
    private var saveDelChannelsRow = -1
    private var saveDelBotMsgsRow = -1
    private var saveDelBotChatsRow = -1
    private var delModeRow = -1
    private var delExceptionsRow = -1
    private var saveEditedRow = -1
    private var editModeRow = -1
    private var editExceptionsRow = -1
    private var saveInArchivedRow = -1
    private var historyMediaHeaderRow = -1
    private var saveMediaPrivateRow = -1
    private var saveMediaPubChannelsRow = -1
    private var saveMediaPrivChannelsRow = -1
    private var saveMediaPubGroupsRow = -1
    private var saveMediaPrivGroupsRow = -1
    private var historyShadowRow = -1

    // 3. Deleted Appearance
    private var appearHeaderRow = -1
    private var replyAsQuoteRow = -1
    private var deletedAlphaRow = -1
    private var deletedIconRow = -1
    private var deletedColorRow = -1
    private var appearShadowRow = -1

    // 4. Activity
    private var activityHeaderRow = -1
    private var saveLastSeenRow = -1
    private var saveReadDateRow = -1
    private var activityShadowRow = -1

    // 5. Protected chats
    private var protectedHeaderRow = -1
    private var bypassNoForwardsRow = -1
    private var protectedShadowRow = -1

    // 6. Security
    private var securityHeaderRow = -1
    private var hidePhoneRow = -1
    private var botAccountRow = -1
    private var securityShadowRow = -1

    // Storage / Stats
    private var storageHeaderRow = -1
    private var statsInfoRow = -1
    private var clearDbRow = -1
    private var clearMediaRow = -1

    override fun onFragmentCreate(): Boolean {
        updateRows()
        return super.onFragmentCreate()
    }

    override fun onResume() {
        super.onResume()
        listAdapter?.notifyDataSetChanged()
    }

    private fun updateRows() {
        rowCount = 0

        ghostHeaderRow = rowCount++
        ghostEnabledRow = rowCount++
        ghostDontReadMsgsRow = rowCount++
        ghostDontTypingRow = rowCount++
        ghostDontOnlineRow = rowCount++
        ghostDontReadStoriesRow = rowCount++
        ghostAskBeforeStoryRow = rowCount++
        ghostMarkReadOnInteractRow = rowCount++
        ghostSendSilentRow = rowCount++
        ghostSendScheduledRow = rowCount++
        ghostShadowRow = rowCount++

        historyHeaderRow = rowCount++
        saveDeletedRow = rowCount++
        saveDelPrivateRow = rowCount++
        saveDelGroupsRow = rowCount++
        saveDelChannelsRow = rowCount++
        saveDelBotMsgsRow = rowCount++
        saveDelBotChatsRow = rowCount++
        delModeRow = rowCount++
        delExceptionsRow = rowCount++
        saveEditedRow = rowCount++
        editModeRow = rowCount++
        editExceptionsRow = rowCount++
        saveInArchivedRow = rowCount++

        historyMediaHeaderRow = rowCount++
        saveMediaPrivateRow = rowCount++
        saveMediaPubChannelsRow = rowCount++
        saveMediaPrivChannelsRow = rowCount++
        saveMediaPubGroupsRow = rowCount++
        saveMediaPrivGroupsRow = rowCount++
        historyShadowRow = rowCount++

        appearHeaderRow = rowCount++
        replyAsQuoteRow = rowCount++
        deletedAlphaRow = rowCount++
        deletedIconRow = rowCount++
        deletedColorRow = rowCount++
        appearShadowRow = rowCount++

        activityHeaderRow = rowCount++
        saveLastSeenRow = rowCount++
        saveReadDateRow = rowCount++
        activityShadowRow = rowCount++

        protectedHeaderRow = rowCount++
        bypassNoForwardsRow = rowCount++
        protectedShadowRow = rowCount++

        securityHeaderRow = rowCount++
        hidePhoneRow = rowCount++
        botAccountRow = rowCount++
        securityShadowRow = rowCount++

        storageHeaderRow = rowCount++
        clearDbRow = rowCount++
        clearMediaRow = rowCount++
        statsInfoRow = rowCount++
    }

    private fun modeText(mode: Int): String =
        if (mode == BalgramConfig.AYU_MODE_INCLUDE) "Только выбранные" else "Все, кроме выбранных"

    private fun botAccountLabel(): String {
        val acc = BalgramConfig.getAyuBotAccount()
        if (acc < 0) return "Текущий"
        val uc = UserConfig.getInstance(acc)
        return if (uc.isClientActivated && uc.currentUser != null) {
            "${acc + 1}. ${UserObject.getUserName(uc.currentUser)}"
        } else {
            "Аккаунт #${acc + 1}"
        }
    }

    private fun buildStatsText(): String {
        val stats = AyuMessageManager.getStats()
        val mediaSize = AndroidUtilities.formatFileSize(AyuMediaManager.getCacheSizeBytes())
        val mediaCount = AyuMediaManager.getCacheFileCount()
        return "База balgram_ayu.db:\n" +
            "• Удалённых: ${stats.deletedCount}\n" +
            "• Ревизий правок: ${stats.editedCount}\n" +
            "• Записей last seen: ${stats.activityCount}\n" +
            "• Дат прочтения: ${stats.readDatesCount}\n" +
            "• Кэш медиа: $mediaCount файлов ($mediaSize)"
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle("AyuGram")
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                if (id == -1) finishFragment()
            }
        })

        val frame = FrameLayout(context).apply {
            setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray))
        }
        fragmentView = frame

        listAdapter = ListAdapter(context)
        listView = RecyclerListView(context).apply {
            layoutManager = LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false)
            isVerticalScrollBarEnabled = false
            adapter = listAdapter
            setOnItemClickListener { view, position -> handleItemClick(context, view, position) }
        }
        frame.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT.toFloat()))
        return fragmentView
    }

    private fun handleItemClick(context: Context, view: View, position: Int) {
        when (position) {
            // 1. Ghost Mode
            ghostEnabledRow -> {
                val next = !BalgramConfig.isAyuGhostEnabled()
                BalgramConfig.setAyuGhostEnabled(next)
                (view as TextCheckCell).isChecked = next
            }
            ghostDontReadMsgsRow -> {
                val next = !BalgramConfig.isAyuGhostDontReadMessages()
                BalgramConfig.setAyuGhostDontReadMessages(next)
                (view as TextCheckCell).isChecked = next
            }
            ghostDontTypingRow -> {
                val next = !BalgramConfig.isAyuGhostDontSendTyping()
                BalgramConfig.setAyuGhostDontSendTyping(next)
                (view as TextCheckCell).isChecked = next
            }
            ghostDontOnlineRow -> {
                val next = !BalgramConfig.isAyuGhostDontSendOnline()
                BalgramConfig.setAyuGhostDontSendOnline(next)
                (view as TextCheckCell).isChecked = next
            }
            ghostDontReadStoriesRow -> {
                val next = !BalgramConfig.isAyuGhostDontReadStories()
                BalgramConfig.setAyuGhostDontReadStories(next)
                (view as TextCheckCell).isChecked = next
            }
            ghostAskBeforeStoryRow -> {
                val next = !BalgramConfig.isAyuGhostAskBeforeStory()
                BalgramConfig.setAyuGhostAskBeforeStory(next)
                (view as TextCheckCell).isChecked = next
            }
            ghostMarkReadOnInteractRow -> {
                val next = !BalgramConfig.isAyuGhostMarkReadOnInteract()
                BalgramConfig.setAyuGhostMarkReadOnInteract(next)
                (view as TextCheckCell).isChecked = next
            }
            ghostSendSilentRow -> {
                val next = !BalgramConfig.isAyuGhostSendSilent()
                BalgramConfig.setAyuGhostSendSilent(next)
                (view as TextCheckCell).isChecked = next
            }
            ghostSendScheduledRow -> {
                val next = !BalgramConfig.isAyuGhostSendScheduled()
                BalgramConfig.setAyuGhostSendScheduled(next)
                (view as TextCheckCell).isChecked = next
            }

            // 2. Message History
            saveDeletedRow -> {
                val next = !BalgramConfig.isAyuSaveDeleted()
                BalgramConfig.setAyuSaveDeleted(next)
                (view as TextCheckCell).isChecked = next
            }
            saveDelPrivateRow -> {
                val next = !BalgramConfig.isAyuSaveDeletedPrivate()
                BalgramConfig.setAyuSaveDeletedPrivate(next)
                (view as TextCheckCell).isChecked = next
            }
            saveDelGroupsRow -> {
                val next = !BalgramConfig.isAyuSaveDeletedGroups()
                BalgramConfig.setAyuSaveDeletedGroups(next)
                (view as TextCheckCell).isChecked = next
            }
            saveDelChannelsRow -> {
                val next = !BalgramConfig.isAyuSaveDeletedChannels()
                BalgramConfig.setAyuSaveDeletedChannels(next)
                (view as TextCheckCell).isChecked = next
            }
            saveDelBotMsgsRow -> {
                val next = !BalgramConfig.isAyuSaveDeletedBotMessages()
                BalgramConfig.setAyuSaveDeletedBotMessages(next)
                (view as TextCheckCell).isChecked = next
            }
            saveDelBotChatsRow -> {
                val next = !BalgramConfig.isAyuSaveDeletedBotChats()
                BalgramConfig.setAyuSaveDeletedBotChats(next)
                (view as TextCheckCell).isChecked = next
            }
            delModeRow -> {
                val next = if (BalgramConfig.getAyuDeletedExcludeMode() == BalgramConfig.AYU_MODE_EXCLUDE) {
                    BalgramConfig.AYU_MODE_INCLUDE
                } else {
                    BalgramConfig.AYU_MODE_EXCLUDE
                }
                BalgramConfig.setAyuDeletedExcludeMode(next)
                listAdapter?.notifyItemChanged(delModeRow)
            }
            delExceptionsRow -> presentFragment(AyuChatExceptionsActivity(isForEdited = false))
            saveEditedRow -> {
                val next = !BalgramConfig.isAyuSaveEdited()
                BalgramConfig.setAyuSaveEdited(next)
                (view as TextCheckCell).isChecked = next
            }
            editModeRow -> {
                val next = if (BalgramConfig.getAyuEditedExcludeMode() == BalgramConfig.AYU_MODE_EXCLUDE) {
                    BalgramConfig.AYU_MODE_INCLUDE
                } else {
                    BalgramConfig.AYU_MODE_EXCLUDE
                }
                BalgramConfig.setAyuEditedExcludeMode(next)
                listAdapter?.notifyItemChanged(editModeRow)
            }
            editExceptionsRow -> presentFragment(AyuChatExceptionsActivity(isForEdited = true))
            saveInArchivedRow -> {
                val next = !BalgramConfig.isAyuSaveInArchived()
                BalgramConfig.setAyuSaveInArchived(next)
                (view as TextCheckCell).isChecked = next
            }

            // Media
            saveMediaPrivateRow -> {
                val next = !BalgramConfig.isAyuSaveMediaPrivate()
                BalgramConfig.setAyuSaveMediaPrivate(next)
                (view as TextCheckCell).isChecked = next
            }
            saveMediaPubChannelsRow -> {
                val next = !BalgramConfig.isAyuSaveMediaPublicChannels()
                BalgramConfig.setAyuSaveMediaPublicChannels(next)
                (view as TextCheckCell).isChecked = next
            }
            saveMediaPrivChannelsRow -> {
                val next = !BalgramConfig.isAyuSaveMediaPrivateChannels()
                BalgramConfig.setAyuSaveMediaPrivateChannels(next)
                (view as TextCheckCell).isChecked = next
            }
            saveMediaPubGroupsRow -> {
                val next = !BalgramConfig.isAyuSaveMediaPublicGroups()
                BalgramConfig.setAyuSaveMediaPublicGroups(next)
                (view as TextCheckCell).isChecked = next
            }
            saveMediaPrivGroupsRow -> {
                val next = !BalgramConfig.isAyuSaveMediaPrivateGroups()
                BalgramConfig.setAyuSaveMediaPrivateGroups(next)
                (view as TextCheckCell).isChecked = next
            }

            // 3. Appearance
            replyAsQuoteRow -> {
                val next = !BalgramConfig.isAyuReplyDeletedAsQuote()
                BalgramConfig.setAyuReplyDeletedAsQuote(next)
                (view as TextCheckCell).isChecked = next
            }
            deletedAlphaRow -> {
                AyuDialogs.showDeletedAlphaDialog(context, BalgramConfig.getAyuDeletedAlphaPercent()) { percent ->
                    BalgramConfig.setAyuDeletedAlphaPercent(percent)
                    listAdapter?.notifyItemChanged(deletedAlphaRow)
                }
            }
            deletedIconRow -> {
                val next = !BalgramConfig.isAyuDeletedIconInsteadOfText()
                BalgramConfig.setAyuDeletedIconInsteadOfText(next)
                (view as TextCheckCell).isChecked = next
            }
            deletedColorRow -> {
                AyuDialogs.showColorPickerDialog(context, BalgramConfig.getAyuDeletedMarkColor()) { color ->
                    BalgramConfig.setAyuDeletedMarkColor(color)
                    listAdapter?.notifyItemChanged(deletedColorRow)
                }
            }

            // 4. Activity
            saveLastSeenRow -> {
                val next = !BalgramConfig.isAyuSaveLastSeen()
                BalgramConfig.setAyuSaveLastSeen(next)
                (view as TextCheckCell).isChecked = next
            }
            saveReadDateRow -> {
                val next = !BalgramConfig.isAyuSaveReadDate()
                BalgramConfig.setAyuSaveReadDate(next)
                (view as TextCheckCell).isChecked = next
            }

            // 5. Protected chats
            bypassNoForwardsRow -> {
                val next = !BalgramConfig.isAyuBypassNoForwards()
                BalgramConfig.setAyuBypassNoForwards(next)
                (view as TextCheckCell).isChecked = next
            }

            // 6. Security
            hidePhoneRow -> {
                val next = !BalgramConfig.isAyuHidePhoneNumber()
                BalgramConfig.setAyuHidePhoneNumber(next)
                (view as TextCheckCell).isChecked = next
            }
            botAccountRow -> {
                AyuDialogs.showBotAccountPickerDialog(context, BalgramConfig.getAyuBotAccount()) { acc ->
                    BalgramConfig.setAyuBotAccount(acc)
                    listAdapter?.notifyItemChanged(botAccountRow)
                }
            }

            // Storage
            clearDbRow -> {
                AlertDialog.Builder(context)
                    .setTitle("Очистить базу AyuGram?")
                    .setMessage("Удалить все сохранённые удалённые сообщения, историю правок, даты прочтения и last seen?")
                    .setPositiveButton("Очистить") { _, _ ->
                        AyuMessageManager.clearDatabase()
                        listAdapter?.notifyItemChanged(statsInfoRow)
                        Toast.makeText(context, "База balgram_ayu.db очищена", Toast.LENGTH_SHORT).show()
                    }
                    .setNegativeButton("Отмена", null)
                    .show()
            }
            clearMediaRow -> {
                AyuMediaManager.clearCache()
                listAdapter?.notifyItemChanged(statsInfoRow)
                Toast.makeText(context, "Кэш медиа ayu_media очищен", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private inner class ListAdapter(private val context: Context) : RecyclerListView.SelectionAdapter() {
        private val TYPE_HEADER = 0
        private val TYPE_CHECK = 1
        private val TYPE_SETTINGS = 2
        private val TYPE_SHADOW = 3
        private val TYPE_INFO = 4

        override fun getItemCount(): Int = rowCount

        override fun isEnabled(holder: RecyclerView.ViewHolder): Boolean {
            val type = getItemViewType(holder.adapterPosition)
            return type == TYPE_CHECK || type == TYPE_SETTINGS
        }

        override fun getItemViewType(position: Int): Int {
            return when (position) {
                ghostHeaderRow, historyHeaderRow, historyMediaHeaderRow,
                appearHeaderRow, activityHeaderRow, protectedHeaderRow,
                securityHeaderRow, storageHeaderRow -> TYPE_HEADER

                ghostShadowRow, historyShadowRow, appearShadowRow,
                activityShadowRow, protectedShadowRow, securityShadowRow -> TYPE_SHADOW

                delModeRow, delExceptionsRow, editModeRow, editExceptionsRow,
                deletedAlphaRow, deletedColorRow, botAccountRow,
                clearDbRow, clearMediaRow -> TYPE_SETTINGS

                statsInfoRow -> TYPE_INFO
                else -> TYPE_CHECK
            }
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
                    setPadding(
                        AndroidUtilities.dp(21f),
                        AndroidUtilities.dp(12f),
                        AndroidUtilities.dp(21f),
                        AndroidUtilities.dp(18f)
                    )
                }
            }
            view.layoutParams = RecyclerView.LayoutParams(
                RecyclerView.LayoutParams.MATCH_PARENT,
                RecyclerView.LayoutParams.WRAP_CONTENT
            )
            return RecyclerListView.Holder(view)
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            when (position) {
                // Headers
                ghostHeaderRow -> (holder.itemView as HeaderCell).setText("1. Режим призрака (Ghost Mode)")
                historyHeaderRow -> (holder.itemView as HeaderCell).setText("2. История сообщений (balgram_ayu.db)")
                historyMediaHeaderRow -> (holder.itemView as HeaderCell).setText("Сохранять медиа (ayu_media)")
                appearHeaderRow -> (holder.itemView as HeaderCell).setText("3. Оформление удалённых")
                activityHeaderRow -> (holder.itemView as HeaderCell).setText("4. Активность")
                protectedHeaderRow -> (holder.itemView as HeaderCell).setText("5. Пересылка из защищённых чатов")
                securityHeaderRow -> (holder.itemView as HeaderCell).setText("6. Защита")
                storageHeaderRow -> (holder.itemView as HeaderCell).setText("Хранилище AyuGram")

                // Ghost Mode checks
                ghostEnabledRow -> (holder.itemView as TextCheckCell).setTextAndCheck("Включить режим призрака", BalgramConfig.isAyuGhostEnabled(), true)
                ghostDontReadMsgsRow -> (holder.itemView as TextCheckCell).setTextAndCheck("Не отправлять «прочитано»", BalgramConfig.isAyuGhostDontReadMessages(), true)
                ghostDontTypingRow -> (holder.itemView as TextCheckCell).setTextAndCheck("Не отправлять «печатает» / запись", BalgramConfig.isAyuGhostDontSendTyping(), true)
                ghostDontOnlineRow -> (holder.itemView as TextCheckCell).setTextAndCheck("Не отправлять статус «в сети»", BalgramConfig.isAyuGhostDontSendOnline(), true)
                ghostDontReadStoriesRow -> (holder.itemView as TextCheckCell).setTextAndCheck("Не отправлять просмотр историй", BalgramConfig.isAyuGhostDontReadStories(), true)
                ghostAskBeforeStoryRow -> (holder.itemView as TextCheckCell).setTextAndCheck("Спрашивать перед открытием истории", BalgramConfig.isAyuGhostAskBeforeStory(), true)
                ghostMarkReadOnInteractRow -> (holder.itemView as TextCheckCell).setTextAndCheck("Отмечать прочитанным после взаимодействия", BalgramConfig.isAyuGhostMarkReadOnInteract(), true)
                ghostSendSilentRow -> (holder.itemView as TextCheckCell).setTextAndCheck("Отправлять без звука", BalgramConfig.isAyuGhostSendSilent(), true)
                ghostSendScheduledRow -> (holder.itemView as TextCheckCell).setTextAndCheck("Отправлять отложкой (+10 сек)", BalgramConfig.isAyuGhostSendScheduled(), false)

                // History checks
                saveDeletedRow -> (holder.itemView as TextCheckCell).setTextAndCheck("Сохранять удалённые сообщения", BalgramConfig.isAyuSaveDeleted(), true)
                saveDelPrivateRow -> (holder.itemView as TextCheckCell).setTextAndCheck("Личные чаты", BalgramConfig.isAyuSaveDeletedPrivate(), true)
                saveDelGroupsRow -> (holder.itemView as TextCheckCell).setTextAndCheck("Группы", BalgramConfig.isAyuSaveDeletedGroups(), true)
                saveDelChannelsRow -> (holder.itemView as TextCheckCell).setTextAndCheck("Каналы", BalgramConfig.isAyuSaveDeletedChannels(), true)
                saveDelBotMsgsRow -> (holder.itemView as TextCheckCell).setTextAndCheck("Сообщения ботов", BalgramConfig.isAyuSaveDeletedBotMessages(), true)
                saveDelBotChatsRow -> (holder.itemView as TextCheckCell).setTextAndCheck("Чаты с ботами", BalgramConfig.isAyuSaveDeletedBotChats(), true)
                delModeRow -> (holder.itemView as TextSettingsCell).setTextAndValue("Режим исключений (удалённые)", modeText(BalgramConfig.getAyuDeletedExcludeMode()), true)
                delExceptionsRow -> (holder.itemView as TextSettingsCell).setTextAndValue("Исключения для удалённых", "${BalgramConfig.getAyuDeletedExceptions().size} чатов", true)
                saveEditedRow -> (holder.itemView as TextCheckCell).setTextAndCheck("Сохранять историю изменений", BalgramConfig.isAyuSaveEdited(), true)
                editModeRow -> (holder.itemView as TextSettingsCell).setTextAndValue("Режим исключений (правки)", modeText(BalgramConfig.getAyuEditedExcludeMode()), true)
                editExceptionsRow -> (holder.itemView as TextSettingsCell).setTextAndValue("Исключения для истории изменений", "${BalgramConfig.getAyuEditedExceptions().size} чатов", true)
                saveInArchivedRow -> (holder.itemView as TextCheckCell).setTextAndCheck("Сохранять в архивных чатах", BalgramConfig.isAyuSaveInArchived(), false)

                // Media checks
                saveMediaPrivateRow -> (holder.itemView as TextCheckCell).setTextAndCheck("В личных чатах", BalgramConfig.isAyuSaveMediaPrivate(), true)
                saveMediaPubChannelsRow -> (holder.itemView as TextCheckCell).setTextAndCheck("В публичных каналах", BalgramConfig.isAyuSaveMediaPublicChannels(), true)
                saveMediaPrivChannelsRow -> (holder.itemView as TextCheckCell).setTextAndCheck("В частных каналах", BalgramConfig.isAyuSaveMediaPrivateChannels(), true)
                saveMediaPubGroupsRow -> (holder.itemView as TextCheckCell).setTextAndCheck("В публичных группах", BalgramConfig.isAyuSaveMediaPublicGroups(), true)
                saveMediaPrivGroupsRow -> (holder.itemView as TextCheckCell).setTextAndCheck("В частных группах", BalgramConfig.isAyuSaveMediaPrivateGroups(), false)

                // Appearance
                replyAsQuoteRow -> (holder.itemView as TextCheckCell).setTextAndCheck("Ответ на удалённое цитатой", BalgramConfig.isAyuReplyDeletedAsQuote(), true)
                deletedAlphaRow -> (holder.itemView as TextSettingsCell).setTextAndValue("Полупрозрачность удалённых", "${BalgramConfig.getAyuDeletedAlphaPercent()}%", true)
                deletedIconRow -> (holder.itemView as TextCheckCell).setTextAndCheck("Значок корзины вместо «удалено»", BalgramConfig.isAyuDeletedIconInsteadOfText(), true)
                deletedColorRow -> (holder.itemView as TextSettingsCell).setTextAndValue("Цвет метки удалённых", AyuDialogs.formatHexColor(BalgramConfig.getAyuDeletedMarkColor()), false)

                // Activity
                saveLastSeenRow -> (holder.itemView as TextCheckCell).setTextAndCheck("Сохранять дату последнего посещения", BalgramConfig.isAyuSaveLastSeen(), true)
                saveReadDateRow -> (holder.itemView as TextCheckCell).setTextAndCheck("Сохранять дату прочтения", BalgramConfig.isAyuSaveReadDate(), false)

                // Protected
                bypassNoForwardsRow -> (holder.itemView as TextCheckCell).setTextAndCheck("Обходить запрет пересылки (noforwards)", BalgramConfig.isAyuBypassNoForwards(), false)

                // Security
                hidePhoneRow -> (holder.itemView as TextCheckCell).setTextAndCheck("Скрыть номер телефона", BalgramConfig.isAyuHidePhoneNumber(), true)
                botAccountRow -> (holder.itemView as TextSettingsCell).setTextAndValue("Аккаунт для ботов", botAccountLabel(), false)

                // Storage
                clearDbRow -> (holder.itemView as TextSettingsCell).setText("Очистить базу balgram_ayu.db", true)
                clearMediaRow -> (holder.itemView as TextSettingsCell).setText("Очистить кэш медиа", false)
                statsInfoRow -> (holder.itemView as TextInfoPrivacyCell).setText(buildStatsText())
            }
        }
    }
}
