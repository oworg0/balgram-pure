package com.balgram.pure.data.filters

import android.content.Context
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.ui.FilteredMessageBannerView
import org.telegram.messenger.ChatObject
import org.telegram.messenger.MessageObject
import org.telegram.tgnet.TLRPC
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.regex.Pattern
import java.util.regex.PatternSyntaxException

/**
 * Evaluates post/message filter rules purely at display time in ChatActivity.
 * Never deletes or modifies messages in Telegram's local SQLite storage.
 */
object MessageFiltersManager {
    const val VIEW_TYPE_HIDDEN = 101
    const val VIEW_TYPE_COLLAPSED = 102

    data class FilterMatch(
        val reason: String,
        val action: Int
    )

    private val URL_FALLBACK_PATTERN = Pattern.compile(
        "(?i)(https?://\\S+|www\\.\\S+|t\\.me/\\S+|tg://\\S+)"
    )

    @Volatile
    private var rulesCache: List<MessageFilterRule>? = null

    private val expandedKeys = ConcurrentHashMap.newKeySet<String>()
    private val configVersion = AtomicInteger(1)
    private val chatVersions = ConcurrentHashMap<Int, Int>()

    @JvmStatic
    fun getConfigVersion(): Int = configVersion.get()

    private fun bumpVersion() {
        configVersion.incrementAndGet()
    }

    @JvmStatic
    fun isEnabled(): Boolean = BalgramConfig.isFiltersEnabled()

    @JvmStatic
    fun setEnabled(enabled: Boolean) {
        BalgramConfig.setFiltersEnabled(enabled)
        expandedKeys.clear()
        bumpVersion()
    }

    @JvmStatic
    fun getAction(): Int = BalgramConfig.getFiltersAction()

    @JvmStatic
    fun setAction(action: Int) {
        BalgramConfig.setFiltersAction(action)
        expandedKeys.clear()
        bumpVersion()
    }

    @JvmStatic
    fun getScope(): Int = BalgramConfig.getFiltersScope()

    @JvmStatic
    fun setScope(scope: Int) {
        BalgramConfig.setFiltersScope(scope)
        bumpVersion()
    }

    @JvmStatic
    fun isHideLinks(): Boolean = BalgramConfig.isFiltersHideLinks()

    @JvmStatic
    fun setHideLinks(value: Boolean) {
        BalgramConfig.setFiltersHideLinks(value)
        bumpVersion()
    }

    @JvmStatic
    fun isHideForwards(): Boolean = BalgramConfig.isFiltersHideForwards()

    @JvmStatic
    fun setHideForwards(value: Boolean) {
        BalgramConfig.setFiltersHideForwards(value)
        bumpVersion()
    }

    @JvmStatic
    fun getRules(): List<MessageFilterRule> {
        rulesCache?.let { return it }
        synchronized(this) {
            rulesCache?.let { return it }
            return MessageFilterRule.listFromJson(BalgramConfig.getFiltersRulesJson()).also {
                rulesCache = it
            }
        }
    }

    private fun saveRules(rules: List<MessageFilterRule>) {
        val snapshot = rules.toList()
        synchronized(this) {
            rulesCache = snapshot
            BalgramConfig.setFiltersRulesJson(MessageFilterRule.listToJson(snapshot))
        }
        bumpVersion()
    }

    @JvmStatic
    fun addRule(rule: MessageFilterRule) {
        val current = getRules().toMutableList()
        current.add(rule)
        saveRules(current)
    }

    @JvmStatic
    fun updateRule(updated: MessageFilterRule) {
        val current = getRules().toMutableList()
        val idx = current.indexOfFirst { it.id == updated.id }
        if (idx >= 0) {
            current[idx] = updated
            saveRules(current)
        }
    }

    @JvmStatic
    fun toggleRule(ruleId: String) {
        val current = getRules().toMutableList()
        val idx = current.indexOfFirst { it.id == ruleId }
        if (idx >= 0) {
            val existing = current[idx]
            current[idx] = existing.copy(enabled = !existing.enabled)
            saveRules(current)
        }
    }

    @JvmStatic
    fun removeRule(ruleId: String) {
        val current = getRules().toMutableList()
        if (current.removeAll { it.id == ruleId }) {
            saveRules(current)
        }
    }

    @JvmStatic
    fun clearRules() {
        saveRules(emptyList())
        expandedKeys.clear()
    }

    /**
     * Validates a regex string. Returns null if valid, otherwise a human-readable error message.
     */
    @JvmStatic
    fun validateRegex(pattern: String): String? {
        val trimmed = pattern.trim()
        if (trimmed.isEmpty()) return BalgramLocale.tr("Введите регулярное выражение", "Enter a regular expression")
        return try {
            Pattern.compile(trimmed, Pattern.CASE_INSENSITIVE or Pattern.UNICODE_CASE)
            null
        } catch (e: PatternSyntaxException) {
            BalgramLocale.trFmt("Некорректный Regex: %s", "Invalid regex: %s", e.description ?: "")
        } catch (e: Exception) {
            val fallback = BalgramLocale.tr("невалидный шаблон", "invalid pattern")
            BalgramLocale.trFmt("Ошибка Regex: %s", "Regex error: %s", e.message ?: fallback)
        }
    }

    private fun messageKey(account: Int, dialogId: Long, msgId: Int): String = "$account:$dialogId:$msgId"

    @JvmStatic
    fun isExpanded(account: Int, dialogId: Long, msgId: Int): Boolean =
        expandedKeys.contains(messageKey(account, dialogId, msgId))

    @JvmStatic
    fun setExpanded(account: Int, dialogId: Long, msgId: Int, expanded: Boolean) {
        val key = messageKey(account, dialogId, msgId)
        if (expanded) expandedKeys.add(key) else expandedKeys.remove(key)
    }

    @JvmStatic
    fun toggleExpanded(account: Int, dialogId: Long, msgId: Int): Boolean {
        val key = messageKey(account, dialogId, msgId)
        return if (expandedKeys.contains(key)) {
            expandedKeys.remove(key)
            false
        } else {
            expandedKeys.add(key)
            true
        }
    }

    @JvmStatic
    fun matchesScope(chat: TLRPC.Chat?): Boolean {
        return when (BalgramConfig.getFiltersScope()) {
            BalgramConfig.FILTERS_SCOPE_CHANNELS -> chat != null && ChatObject.isChannelAndNotMegaGroup(chat)
            BalgramConfig.FILTERS_SCOPE_GROUPS -> chat != null && !ChatObject.isChannelAndNotMegaGroup(chat)
            else -> true
        }
    }

    private fun extractMessageText(messageObject: MessageObject): String {
        val sb = StringBuilder()
        val msg = messageObject.messageOwner
        val ownerText = msg?.message
        if (!ownerText.isNullOrEmpty()) {
            sb.append(ownerText)
        } else if (!messageObject.messageText.isNullOrEmpty()) {
            sb.append(messageObject.messageText)
        }
        if (!messageObject.caption.isNullOrEmpty()) {
            if (sb.isNotEmpty()) sb.append('\n')
            sb.append(messageObject.caption)
        }
        return sb.toString()
    }

    private fun containsLink(messageObject: MessageObject, rawText: String): Boolean {
        val msg = messageObject.messageOwner
        if (msg?.media is TLRPC.TL_messageMediaWebPage) {
            return true
        }
        val entities = msg?.entities
        if (entities != null) {
            for (i in 0 until entities.size) {
                val e = entities[i]
                if (e is TLRPC.TL_messageEntityUrl || e is TLRPC.TL_messageEntityTextUrl) {
                    return true
                }
            }
        }
        if (rawText.isNotEmpty()) {
            return try {
                URL_FALLBACK_PATTERN.matcher(rawText).find()
            } catch (_: Exception) {
                false
            }
        }
        return false
    }

    @JvmStatic
    fun matchMessage(account: Int, dialogId: Long, chat: TLRPC.Chat?, messageObject: MessageObject?): FilterMatch? {
        if (!BalgramConfig.isFiltersEnabled() || messageObject == null) return null
        if (messageObject.isDateObject || messageObject.isSponsored) return null
        val owner = messageObject.messageOwner ?: return null
        // Never hide service/action messages
        if (owner is TLRPC.TL_messageService) return null
        if (!matchesScope(chat)) return null

        val action = BalgramConfig.getFiltersAction()

        // Quick toggle: forwards
        if (BalgramConfig.isFiltersHideForwards() && owner.fwd_from != null) {
            return FilterMatch(BalgramLocale.tr("репост", "forward"), action)
        }

        val rawText = extractMessageText(messageObject)

        // Quick toggle: links
        if (BalgramConfig.isFiltersHideLinks() && containsLink(messageObject, rawText)) {
            return FilterMatch(BalgramLocale.tr("ссылка", "link"), action)
        }

        if (rawText.isEmpty()) return null
        val rules = getRules()
        if (rules.isEmpty()) return null

        val lowerText = rawText.lowercase()
        for (i in rules.indices) {
            val rule = rules[i]
            if (!rule.enabled || rule.pattern.isBlank()) continue
            when (rule.type) {
                MessageFilterRule.RuleType.KEYWORD -> {
                    if (lowerText.contains(rule.pattern.lowercase())) {
                        return FilterMatch(BalgramLocale.trFmt("слово: %s", "keyword: %s", rule.pattern), action)
                    }
                }
                MessageFilterRule.RuleType.REGEX -> {
                    val compiled = rule.getCompiledPattern() ?: continue
                    val matched = try {
                        compiled.matcher(rawText).find()
                    } catch (_: Exception) {
                        false
                    }
                    if (matched) {
                        return FilterMatch("regex: ${rule.pattern}", action)
                    }
                }
            }
        }
        return null
    }

    /**
     * Hook for ChatActivityAdapter.getItemViewType().
     * Returns 0 if the message should be rendered normally, VIEW_TYPE_HIDDEN, or VIEW_TYPE_COLLAPSED.
     */
    @JvmStatic
    fun getAdapterViewType(account: Int, dialogId: Long, chat: TLRPC.Chat?, messageObject: MessageObject?): Int {
        if (!BalgramConfig.isFiltersEnabled() || messageObject == null) return 0
        val match = matchMessage(account, dialogId, chat, messageObject) ?: return 0
        if (match.action == BalgramConfig.FILTERS_ACTION_HIDE) {
            return VIEW_TYPE_HIDDEN
        }
        if (isExpanded(account, dialogId, messageObject.id)) {
            return 0
        }
        return VIEW_TYPE_COLLAPSED
    }

    /**
     * Hook for ChatActivityAdapter.onCreateViewHolder().
     */
    @JvmStatic
    fun createFilterView(context: Context, viewType: Int): View {
        return if (viewType == VIEW_TYPE_HIDDEN) {
            View(context).apply {
                visibility = View.GONE
                layoutParams = RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0)
            }
        } else {
            FilteredMessageBannerView(context).apply {
                layoutParams = RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            }
        }
    }

    /**
     * Hook for ChatActivityAdapter.onBindViewHolder().
     * Returns true if the view was handled as a filtered/collapsed item.
     */
    @JvmStatic
    fun bindFilterView(
        view: View,
        account: Int,
        dialogId: Long,
        chat: TLRPC.Chat?,
        messageObject: MessageObject?,
        adapter: RecyclerView.Adapter<*>,
        position: Int
    ): Boolean {
        if (view is FilteredMessageBannerView) {
            val match = matchMessage(account, dialogId, chat, messageObject)
            val reason = match?.reason ?: BalgramLocale.tr("фильтр", "filter")
            view.bind(reason) {
                if (messageObject != null) {
                    setExpanded(account, dialogId, messageObject.id, true)
                    adapter.notifyItemChanged(position)
                }
            }
            return true
        }
        // Hidden 0px placeholder view
        val lp = view.layoutParams
        if (lp != null && lp.height == 0 && view.visibility == View.GONE && !(view is ViewGroup)) {
            return true
        }
        return false
    }

    /**
     * Called from ChatActivity.onResume() to refresh adapter only when filter settings changed.
     */
    @JvmStatic
    fun refreshChatIfNeeded(instanceHash: Int, adapter: RecyclerView.Adapter<*>?) {
        val current = configVersion.get()
        val prev = chatVersions.put(instanceHash, current)
        if (prev != null && prev != current) {
            adapter?.notifyDataSetChanged()
        }
    }

    @JvmStatic
    fun onChatDestroyed(instanceHash: Int) {
        chatVersions.remove(instanceHash)
    }

    @JvmStatic
    fun getScopeLabel(scope: Int): String = when (scope) {
        BalgramConfig.FILTERS_SCOPE_CHANNELS -> BalgramLocale.tr("Только каналы", "Channels only")
        BalgramConfig.FILTERS_SCOPE_GROUPS -> BalgramLocale.tr("Группы", "Groups")
        else -> BalgramLocale.tr("Все чаты", "All chats")
    }

    @JvmStatic
    fun getActionLabel(action: Int): String = when (action) {
        BalgramConfig.FILTERS_ACTION_HIDE -> BalgramLocale.tr("Скрывать полностью", "Hide completely")
        else -> BalgramLocale.tr("Сворачивать (плашка)", "Collapse (banner)")
    }

    @JvmStatic
    fun getStatusSummary(): String {
        if (!isEnabled()) return BalgramLocale.tr("Выкл.", "Off")
        val count = getRules().count { it.enabled } +
            (if (isHideLinks()) 1 else 0) +
            (if (isHideForwards()) 1 else 0)
        return BalgramLocale.trFmt("Вкл. (%d)", "On (%d)", count)
    }
}
