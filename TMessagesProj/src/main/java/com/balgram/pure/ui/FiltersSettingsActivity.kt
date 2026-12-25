package com.balgram.pure.ui

import android.content.Context
import android.text.InputType
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.data.filters.MessageFilterRule
import com.balgram.pure.data.filters.MessageFiltersManager
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.R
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
 * Management screen for post/message filters (keywords, regex, quick toggles, scope, action mode).
 */
class FiltersSettingsActivity : BaseFragment() {
    private var listView: RecyclerListView? = null
    private var listAdapter: ListAdapter? = null
    private var rules: List<MessageFilterRule> = emptyList()

    private var rowCount = 0
    private var generalHeaderRow = -1
    private var enabledRow = -1
    private var actionModeRow = -1
    private var scopeRow = -1
    private var generalShadowRow = -1

    private var quickHeaderRow = -1
    private var hideLinksRow = -1
    private var hideForwardsRow = -1
    private var quickShadowRow = -1

    private var addHeaderRow = -1
    private var addKeywordRow = -1
    private var addRegexRow = -1
    private var addShadowRow = -1

    private var rulesHeaderRow = -1
    private var rulesStartRow = -1
    private var rulesEndRow = -1
    private var emptyRulesInfoRow = -1
    private var clearRulesRow = -1
    private var footerInfoRow = -1

    override fun onFragmentCreate(): Boolean {
        reloadRows()
        return super.onFragmentCreate()
    }

    override fun onResume() {
        super.onResume()
        reloadRows()
        listAdapter?.notifyDataSetChanged()
    }

    private fun reloadRows() {
        rules = MessageFiltersManager.getRules()
        rowCount = 0

        generalHeaderRow = rowCount++
        enabledRow = rowCount++
        actionModeRow = rowCount++
        scopeRow = rowCount++
        generalShadowRow = rowCount++

        quickHeaderRow = rowCount++
        hideLinksRow = rowCount++
        hideForwardsRow = rowCount++
        quickShadowRow = rowCount++

        addHeaderRow = rowCount++
        addKeywordRow = rowCount++
        addRegexRow = rowCount++
        addShadowRow = rowCount++

        rulesHeaderRow = rowCount++
        if (rules.isEmpty()) {
            rulesStartRow = -1
            rulesEndRow = -1
            emptyRulesInfoRow = rowCount++
            clearRulesRow = -1
        } else {
            rulesStartRow = rowCount
            rowCount += rules.size
            rulesEndRow = rowCount
            emptyRulesInfoRow = -1
            clearRulesRow = rowCount++
        }
        footerInfoRow = rowCount++
    }

    private fun showActionModeDialog() {
        val options = arrayOf(
            MessageFiltersManager.getActionLabel(BalgramConfig.FILTERS_ACTION_HIDE),
            MessageFiltersManager.getActionLabel(BalgramConfig.FILTERS_ACTION_COLLAPSE)
        )
        val values = intArrayOf(
            BalgramConfig.FILTERS_ACTION_HIDE,
            BalgramConfig.FILTERS_ACTION_COLLAPSE
        )
        AlertDialog.Builder(parentActivity)
            .setTitle("Действие при совпадении")
            .setItems(options) { _, which ->
                MessageFiltersManager.setAction(values[which])
                listAdapter?.notifyItemChanged(actionModeRow)
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun showScopeDialog() {
        val options = arrayOf(
            MessageFiltersManager.getScopeLabel(BalgramConfig.FILTERS_SCOPE_CHANNELS),
            MessageFiltersManager.getScopeLabel(BalgramConfig.FILTERS_SCOPE_GROUPS),
            MessageFiltersManager.getScopeLabel(BalgramConfig.FILTERS_SCOPE_ALL)
        )
        val values = intArrayOf(
            BalgramConfig.FILTERS_SCOPE_CHANNELS,
            BalgramConfig.FILTERS_SCOPE_GROUPS,
            BalgramConfig.FILTERS_SCOPE_ALL
        )
        AlertDialog.Builder(parentActivity)
            .setTitle("Область применения")
            .setItems(options) { _, which ->
                MessageFiltersManager.setScope(values[which])
                listAdapter?.notifyItemChanged(scopeRow)
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun showAddOrEditRuleDialog(type: MessageFilterRule.RuleType, existing: MessageFilterRule? = null) {
        val context = parentActivity ?: return
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(AndroidUtilities.dp(24f), AndroidUtilities.dp(12f), AndroidUtilities.dp(24f), AndroidUtilities.dp(4f))
        }

        val input = EditText(context).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            hint = if (type == MessageFilterRule.RuleType.REGEX) "Например: (акция|скидка)\\s+\\d+%" else "Например: реклама"
            setText(existing?.pattern ?: "")
            setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText))
            setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText))
        }
        container.addView(input, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        val errorView = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f)
            setTextColor(Theme.getColor(Theme.key_text_RedRegular))
            visibility = View.GONE
            setPadding(0, AndroidUtilities.dp(6f), 0, 0)
        }
        container.addView(errorView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        val title = when {
            existing != null && type == MessageFilterRule.RuleType.REGEX -> "Редактировать Regex"
            existing != null -> "Редактировать слово"
            type == MessageFilterRule.RuleType.REGEX -> "Добавить Regex"
            else -> "Добавить ключевое слово"
        }

        val dialog = AlertDialog.Builder(context)
            .setTitle(title)
            .setView(container)
            .setPositiveButton("Сохранить", null)
            .setNegativeButton("Отмена", null)
            .create()

        dialog.setOnShowListener {
            val saveButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            saveButton.setOnClickListener {
                val pattern = input.text.toString().trim()
                if (pattern.isEmpty()) {
                    errorView.text = "Поле не может быть пустым"
                    errorView.visibility = View.VISIBLE
                    return@setOnClickListener
                }
                if (type == MessageFilterRule.RuleType.REGEX) {
                    val error = MessageFiltersManager.validateRegex(pattern)
                    if (error != null) {
                        errorView.text = error
                        errorView.visibility = View.VISIBLE
                        return@setOnClickListener
                    }
                }
                if (existing != null) {
                    MessageFiltersManager.updateRule(existing.copy(pattern = pattern))
                } else {
                    MessageFiltersManager.addRule(MessageFilterRule(type = type, pattern = pattern, enabled = true))
                }
                reloadRows()
                listAdapter?.notifyDataSetChanged()
                dialog.dismiss()
            }
        }
        showDialog(dialog)
    }

    private fun showRuleActionsDialog(rule: MessageFilterRule) {
        val toggleLabel = if (rule.enabled) "Отключить правило" else "Включить правило"
        val items = arrayOf(toggleLabel, "Редактировать", "Удалить")
        AlertDialog.Builder(parentActivity)
            .setTitle(if (rule.type == MessageFilterRule.RuleType.REGEX) "Regex" else "Ключевое слово")
            .setMessage(rule.pattern)
            .setItems(items) { _, which ->
                when (which) {
                    0 -> {
                        MessageFiltersManager.toggleRule(rule.id)
                        reloadRows()
                        listAdapter?.notifyDataSetChanged()
                    }
                    1 -> showAddOrEditRuleDialog(rule.type, rule)
                    2 -> {
                        MessageFiltersManager.removeRule(rule.id)
                        reloadRows()
                        listAdapter?.notifyDataSetChanged()
                        BulletinFactory.of(this).createSimpleBulletin(R.raw.info, "Правило удалено").show()
                    }
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun confirmClearRules() {
        AlertDialog.Builder(parentActivity)
            .setTitle("Удалить все правила?")
            .setMessage("Будут удалены все ключевые слова и Regex (${rules.size}). Быстрые тумблеры останутся без изменений.")
            .setPositiveButton("Удалить") { _, _ ->
                MessageFiltersManager.clearRules()
                reloadRows()
                listAdapter?.notifyDataSetChanged()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle("Фильтры сообщений")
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
                        MessageFiltersManager.setEnabled(!MessageFiltersManager.isEnabled())
                        listAdapter?.notifyItemChanged(enabledRow)
                    }
                    position == actionModeRow -> showActionModeDialog()
                    position == scopeRow -> showScopeDialog()
                    position == hideLinksRow -> {
                        MessageFiltersManager.setHideLinks(!MessageFiltersManager.isHideLinks())
                        listAdapter?.notifyItemChanged(hideLinksRow)
                    }
                    position == hideForwardsRow -> {
                        MessageFiltersManager.setHideForwards(!MessageFiltersManager.isHideForwards())
                        listAdapter?.notifyItemChanged(hideForwardsRow)
                    }
                    position == addKeywordRow -> showAddOrEditRuleDialog(MessageFilterRule.RuleType.KEYWORD)
                    position == addRegexRow -> showAddOrEditRuleDialog(MessageFilterRule.RuleType.REGEX)
                    position == clearRulesRow -> confirmClearRules()
                    rulesStartRow != -1 && position in rulesStartRow until rulesEndRow -> {
                        showRuleActionsDialog(rules[position - rulesStartRow])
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
                pos == actionModeRow ||
                pos == scopeRow ||
                pos == hideLinksRow ||
                pos == hideForwardsRow ||
                pos == addKeywordRow ||
                pos == addRegexRow ||
                pos == clearRulesRow ||
                (rulesStartRow != -1 && pos in rulesStartRow until rulesEndRow)
        }

        override fun getItemViewType(position: Int): Int = when {
            position == generalHeaderRow || position == quickHeaderRow || position == addHeaderRow || position == rulesHeaderRow -> TYPE_HEADER
            position == enabledRow || position == hideLinksRow || position == hideForwardsRow -> TYPE_CHECK
            position == generalShadowRow || position == quickShadowRow || position == addShadowRow -> TYPE_SHADOW
            position == emptyRulesInfoRow || position == footerInfoRow -> TYPE_INFO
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
                position == generalHeaderRow -> (holder.itemView as HeaderCell).setText("Основные")
                position == enabledRow -> (holder.itemView as TextCheckCell).setTextAndCheck(
                    "Фильтры постов и сообщений",
                    MessageFiltersManager.isEnabled(),
                    true
                )
                position == actionModeRow -> {
                    val cell = holder.itemView as TextSettingsCell
                    cell.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText))
                    cell.setTextAndValue("Действие", MessageFiltersManager.getActionLabel(MessageFiltersManager.getAction()), true)
                }
                position == scopeRow -> {
                    val cell = holder.itemView as TextSettingsCell
                    cell.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText))
                    cell.setTextAndValue("Область", MessageFiltersManager.getScopeLabel(MessageFiltersManager.getScope()), false)
                }

                position == quickHeaderRow -> (holder.itemView as HeaderCell).setText("Быстрые фильтры")
                position == hideLinksRow -> (holder.itemView as TextCheckCell).setTextAndCheck(
                    "Скрывать посты со ссылками",
                    MessageFiltersManager.isHideLinks(),
                    true
                )
                position == hideForwardsRow -> (holder.itemView as TextCheckCell).setTextAndCheck(
                    "Скрывать репосты",
                    MessageFiltersManager.isHideForwards(),
                    false
                )

                position == addHeaderRow -> (holder.itemView as HeaderCell).setText("Добавить правило")
                position == addKeywordRow -> {
                    val cell = holder.itemView as TextSettingsCell
                    cell.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText4))
                    cell.setText("Добавить ключевое слово", true)
                }
                position == addRegexRow -> {
                    val cell = holder.itemView as TextSettingsCell
                    cell.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText4))
                    cell.setText("Добавить регулярное выражение (Regex)", false)
                }

                position == rulesHeaderRow -> (holder.itemView as HeaderCell).setText("Список правил (${rules.size})")
                position == emptyRulesInfoRow -> (holder.itemView as TextInfoPrivacyCell).setText(
                    "Правил пока нет. Добавьте ключевое слово (без учёта регистра) или Regex."
                )
                position == clearRulesRow -> {
                    val cell = holder.itemView as TextSettingsCell
                    cell.setTextColor(Theme.getColor(Theme.key_text_RedRegular))
                    cell.setText("Очистить все правила", false)
                }
                position == footerInfoRow -> (holder.itemView as TextInfoPrivacyCell).setText(
                    "Фильтры применяются только при отображении в ChatActivity и никогда не удаляют сообщения из локальной базы данных."
                )
                rulesStartRow != -1 && position in rulesStartRow until rulesEndRow -> {
                    val idx = position - rulesStartRow
                    val rule = rules[idx]
                    val cell = holder.itemView as TextSettingsCell
                    val prefix = if (rule.type == MessageFilterRule.RuleType.REGEX) "[Regex] " else ""
                    val value = if (rule.enabled) "Вкл." else "Выкл."
                    val textColor = if (rule.enabled) {
                        Theme.getColor(Theme.key_windowBackgroundWhiteBlackText)
                    } else {
                        Theme.getColor(Theme.key_windowBackgroundWhiteGrayText)
                    }
                    cell.setTextColor(textColor)
                    cell.setTextAndValue("$prefix${rule.pattern}", value, idx < rules.lastIndex)
                }
            }
        }
    }
}
