package com.balgram.pure.ui

import android.content.Context
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.data.filters.MessageFilterRule
import com.balgram.pure.data.filters.MessageFiltersManager
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.ui.common.BalgramSettingsUi
import com.balgram.pure.ui.theme.PureDrawableFactory
import com.balgram.pure.ui.theme.PureThemePalette
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.BulletinFactory
import org.telegram.ui.Components.LayoutHelper
import org.telegram.ui.Components.Switch

/**
 * "Фильтры сообщений" settings screen.
 * Clean native Telegram alignment: zero icons inside switches/nav rows, uniform 16dp padding.
 */
class FiltersSettingsActivity : BaseFragment() {

    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null
    private var testSampleText: String = ""

    override fun onResume() {
        super.onResume()
        parentActivity?.let { rebuildUi(it) }
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle(BalgramLocale.tr("Фильтры сообщений", "Message filters"))
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                if (id == -1) finishFragment()
            }
        })

        val (scroll, content) = BalgramSettingsUi.createScrollRoot(context, actionBar, bottomExtraDp = 32)
        rootScroll = scroll
        contentLayout = content
        fragmentView = scroll

        rebuildUi(context)
        return scroll
    }

    private fun evaluateSample(sample: String, rules: List<MessageFilterRule>): Pair<Boolean, String> {
        val text = sample.trim()
        if (text.isEmpty()) return false to BalgramLocale.tr("Введите пример текста для проверки", "Enter sample text to test")
        if (!MessageFiltersManager.isEnabled()) return false to BalgramLocale.tr("Фильтры сейчас выключены", "Filters are currently off")

        if (MessageFiltersManager.isHideLinks()) {
            val linkRegex = Regex("(?i)(https?://\\S+|www\\.\\S+|t\\.me/\\S+|tg://\\S+)")
            if (linkRegex.containsMatchIn(text)) {
                return true to BalgramLocale.tr("Сработало правило: ссылка", "Matched rule: link")
            }
        }
        val lower = text.lowercase()
        for (rule in rules) {
            if (!rule.enabled || rule.pattern.isBlank()) continue
            when (rule.type) {
                MessageFilterRule.RuleType.KEYWORD -> {
                    if (lower.contains(rule.pattern.lowercase())) {
                        return true to BalgramLocale.trFmt("Совпадение по слову: «%s»", "Matched keyword: “%s”", rule.pattern)
                    }
                }
                MessageFilterRule.RuleType.REGEX -> {
                    val compiled = rule.getCompiledPattern() ?: continue
                    val ok = try {
                        compiled.matcher(text).find()
                    } catch (_: Throwable) {
                        false
                    }
                    if (ok) {
                        return true to BalgramLocale.trFmt("Совпадение по Regex: %s", "Matched regex: %s", rule.pattern)
                    }
                }
            }
        }
        return false to BalgramLocale.tr("Совпадений нет — сообщение покажется обычно", "No match — message will display normally")
    }

    private fun rebuildUi(context: Context) {
        val container = contentLayout ?: return
        container.removeAllViews()
        actionBar?.setTitle(BalgramLocale.tr("Фильтры сообщений", "Message filters"))
        BalgramSettingsUi.refreshScaffold(rootScroll, actionBar)

        val accent = BalgramSettingsUi.accentColor()
        val textPrimary = BalgramSettingsUi.textPrimary()
        val textSecondary = BalgramSettingsUi.textSecondary()
        val rules = MessageFiltersManager.getRules()
        val filtersEnabled = MessageFiltersManager.isEnabled()
        val dependentViews = ArrayList<View>()

        // 1. Основные
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Основные", "General"), topDp = 10f))
        val mainCard = BalgramSettingsUi.createCard(context)
        mainCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Фильтры сообщений", "Message filters"),
                checked = filtersEnabled,
                showDivider = true
            ) {
                MessageFiltersManager.setEnabled(it)
                rebuildUi(context)
            }
        )
        val mainDeps = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        mainDeps.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Действие при совпадении", "Action on match"),
                value = MessageFiltersManager.getActionLabel(MessageFiltersManager.getAction()),
                valueColor = accent,
                showDivider = true
            ) { showActionModeDialog() }
        )
        mainDeps.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Область применения", "Scope"),
                value = MessageFiltersManager.getScopeLabel(MessageFiltersManager.getScope()),
                valueColor = accent,
                showDivider = false
            ) { showScopeDialog() }
        )
        mainCard.addView(mainDeps)
        dependentViews.add(mainDeps)
        BalgramSettingsUi.addCardWithEdges(container, mainCard)

        // 2. Быстрые фильтры
        val quickHeader = BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Быстрые фильтры", "Quick filters"))
        container.addView(quickHeader)
        dependentViews.add(quickHeader)
        val quickCard = BalgramSettingsUi.createCard(context)
        quickCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Скрывать со ссылками", "Hide messages with links"),
                checked = MessageFiltersManager.isHideLinks(),
                showDivider = true
            ) {
                MessageFiltersManager.setHideLinks(it)
                rebuildUi(context)
            }
        )
        quickCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Скрывать репосты", "Hide forwards"),
                checked = MessageFiltersManager.isHideForwards(),
                showDivider = false
            ) {
                MessageFiltersManager.setHideForwards(it)
            }
        )
        BalgramSettingsUi.addCardWithEdges(container, quickCard)
        dependentViews.add(quickCard)

        // Primary "+ Добавить правило" button
        val m = BalgramSettingsUi.sideMarginPx()
        val addBtn = BalgramSettingsUi.createPrimaryButton(
            context = context,
            label = BalgramLocale.tr("Добавить правило", "Add rule"),
            bgColor = accent,
            fgColor = BalgramSettingsUi.onAccentColor(accent)
        ) { showAddTypePicker() }
        container.addView(addBtn, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            setMargins(m, AndroidUtilities.dp(16f), m, AndroidUtilities.dp(2f))
        })
        dependentViews.add(addBtn)

        // 3. Правила
        val rulesHeader = BalgramSettingsUi.createSectionHeader(context, BalgramLocale.trFmt("Правила (%d)", "Rules (%d)", rules.size))
        container.addView(rulesHeader)
        dependentViews.add(rulesHeader)
        if (rules.isEmpty()) {
            val emptyCard = BalgramSettingsUi.createCard(context).apply {
                setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(16f), AndroidUtilities.dp(16f), AndroidUtilities.dp(16f))
            }
            emptyCard.addView(TextView(context).apply {
                text = BalgramLocale.tr("Правил пока нет", "No rules yet")
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15.5f)
                typeface = AndroidUtilities.bold()
                setTextColor(textPrimary)
            })
            emptyCard.addView(
                BalgramSettingsUi.createBodyText(
                    context,
                    BalgramLocale.tr("Добавьте слово или Regex.", "Add a keyword or regex rule."),
                    sizeSp = 13f
                ),
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = AndroidUtilities.dp(3f)
                }
            )
            BalgramSettingsUi.addCardWithEdges(container, emptyCard)
            dependentViews.add(emptyCard)
        } else {
            val rulesCard = BalgramSettingsUi.createCard(context)
            rules.forEachIndexed { idx, rule ->
                rulesCard.addView(createRuleRow(context, rule, showDivider = idx < rules.lastIndex))
            }
            rulesCard.addView(BalgramSettingsUi.createDivider(context, 16f))
            rulesCard.addView(
                BalgramSettingsUi.createActionRow(
                    context = context,
                    title = BalgramLocale.tr("Очистить все правила", "Clear all rules"),
                    titleColor = BalgramSettingsUi.dangerColor()
                ) { confirmClearRules() }
            )
            BalgramSettingsUi.addCardWithEdges(container, rulesCard)
            dependentViews.add(rulesCard)
        }

        // 4. Проверка срабатывания
        val testHeader = BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Проверка", "Test"))
        container.addView(testHeader)
        dependentViews.add(testHeader)
        val testCard = BalgramSettingsUi.createCard(context).apply {
            setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(14f), AndroidUtilities.dp(16f), AndroidUtilities.dp(14f))
        }
        val resultText = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
        }
        fun refreshTestResult(sample: String) {
            val (matched, message) = evaluateSample(sample, rules)
            resultText.text = message
            resultText.setTextColor(
                when {
                    sample.trim().isEmpty() -> textSecondary
                    matched -> BalgramSettingsUi.warningColor()
                    else -> BalgramSettingsUi.successColor()
                }
            )
        }
        val testInput = EditText(context).apply {
            hint = BalgramLocale.tr("Текст для проверки…", "Sample text to test…")
            setText(testSampleText)
            setSelection(text.length)
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f)
            setTextColor(textPrimary)
            setHintTextColor(BalgramSettingsUi.textHint())
            background = PureDrawableFactory.createRoundedRect(
                PureThemePalette.withAlpha(textPrimary, if (BalgramSettingsUi.isDark()) 0x0E else 0x06),
                if (BalgramSettingsUi.isOldClassic()) 6f else 12f
            )
            setPadding(AndroidUtilities.dp(12f), AndroidUtilities.dp(10f), AndroidUtilities.dp(12f), AndroidUtilities.dp(10f))
            isSingleLine = true
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    val v = s?.toString() ?: ""
                    testSampleText = v
                    refreshTestResult(v)
                }
            })
        }
        testCard.addView(testInput, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        testCard.addView(resultText, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = AndroidUtilities.dp(8f) })
        refreshTestResult(testSampleText)
        BalgramSettingsUi.addCardWithEdges(container, testCard)
        dependentViews.add(testCard)

        dependentViews.forEach { BalgramSettingsUi.setSectionEnabled(it, filtersEnabled) }

        container.addView(
            BalgramSettingsUi.createHintText(
                context,
                BalgramLocale.tr(
                    "Фильтрует только отображение, база сообщений не меняется.",
                    "Filters display only; the message database is untouched."
                )
            )
        )
    }

    private fun createRuleRow(context: Context, rule: MessageFilterRule, showDivider: Boolean): LinearLayout {
        val accent = BalgramSettingsUi.accentColor()
        val isRegex = rule.type == MessageFilterRule.RuleType.REGEX
        val tagBg = PureThemePalette.withAlpha(if (isRegex) 0xFF8B5CF6.toInt() else accent, if (BalgramSettingsUi.isDark()) 0x2E else 0x18)
        val tagFg = if (isRegex) 0xFF8B5CF6.toInt() else accent

        val wrapper = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = BalgramSettingsUi.createRowRipple()
            isClickable = true
            isFocusable = true
            setOnClickListener { showAddOrEditRuleDialog(rule.type, rule) }
        }
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(11f), AndroidUtilities.dp(12f), AndroidUtilities.dp(11f))
        }

        val infoCol = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        infoCol.addView(
            BalgramSettingsUi.createTag(context, if (isRegex) "REGEX" else BalgramLocale.tr("СЛОВО", "WORD"), tagBg, tagFg),
            LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT)
        )
        infoCol.addView(TextView(context).apply {
            text = rule.pattern
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15.5f)
            setTextColor(if (rule.enabled) BalgramSettingsUi.textPrimary() else BalgramSettingsUi.textSecondary())
            maxLines = 2
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = AndroidUtilities.dp(4f)
        })
        row.addView(infoCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val sw = Switch(context).apply {
            setColors(
                Theme.key_switchTrack,
                Theme.key_switchTrackChecked,
                Theme.key_windowBackgroundWhite,
                Theme.key_windowBackgroundWhite
            )
            setChecked(rule.enabled, false)
            setOnClickListener {
                MessageFiltersManager.toggleRule(rule.id)
                rebuildUi(context)
            }
        }
        row.addView(sw, LinearLayout.LayoutParams(AndroidUtilities.dp(40f), AndroidUtilities.dp(24f)).apply {
            leftMargin = AndroidUtilities.dp(10f)
            rightMargin = AndroidUtilities.dp(6f)
        })

        val deleteBtn = ImageView(context).apply {
            setImageResource(R.drawable.msg_delete)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setColorFilter(BalgramSettingsUi.dangerColor())
            background = BalgramSettingsUi.createRowRipple()
            setPadding(AndroidUtilities.dp(6f), AndroidUtilities.dp(6f), AndroidUtilities.dp(6f), AndroidUtilities.dp(6f))
            setOnClickListener {
                MessageFiltersManager.removeRule(rule.id)
                rebuildUi(context)
                BulletinFactory.of(this@FiltersSettingsActivity)
                    .createSimpleBulletin(R.raw.info, BalgramLocale.tr("Правило удалено", "Rule deleted"))
                    .show()
            }
        }
        row.addView(deleteBtn, LinearLayout.LayoutParams(AndroidUtilities.dp(34f), AndroidUtilities.dp(34f)))

        wrapper.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        if (showDivider) wrapper.addView(BalgramSettingsUi.createDivider(context, 16f))
        return wrapper
    }

    private fun showAddTypePicker() {
        val options = arrayOf(
            BalgramLocale.tr("Ключевое слово (без учёта регистра)", "Keyword (case-insensitive)"),
            BalgramLocale.tr("Регулярное выражение (Regex)", "Regular expression (Regex)")
        )
        AlertDialog.Builder(parentActivity)
            .setTitle(BalgramLocale.tr("Добавить правило", "Add rule"))
            .setItems(options) { _, which ->
                val type = if (which == 0) MessageFilterRule.RuleType.KEYWORD else MessageFilterRule.RuleType.REGEX
                showAddOrEditRuleDialog(type, null)
            }
            .setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
            .show()
    }

    private fun showActionModeDialog() {
        val options = arrayOf(
            MessageFiltersManager.getActionLabel(BalgramConfig.FILTERS_ACTION_HIDE),
            MessageFiltersManager.getActionLabel(BalgramConfig.FILTERS_ACTION_COLLAPSE)
        )
        val values = intArrayOf(BalgramConfig.FILTERS_ACTION_HIDE, BalgramConfig.FILTERS_ACTION_COLLAPSE)
        val current = values.indexOf(MessageFiltersManager.getAction()).coerceAtLeast(0)
        parentActivity?.let { ctx ->
            BalgramSettingsUi.showSingleChoiceDialog(
                ctx,
                BalgramLocale.tr("Действие при совпадении", "Action on match"),
                options,
                current
            ) { which ->
                MessageFiltersManager.setAction(values[which])
                rebuildUi(ctx)
            }
        }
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
        val current = values.indexOf(MessageFiltersManager.getScope()).coerceAtLeast(0)
        parentActivity?.let { ctx ->
            BalgramSettingsUi.showSingleChoiceDialog(
                ctx,
                BalgramLocale.tr("Область применения", "Scope"),
                options,
                current
            ) { which ->
                MessageFiltersManager.setScope(values[which])
                rebuildUi(ctx)
            }
        }
    }

    private fun showAddOrEditRuleDialog(type: MessageFilterRule.RuleType, existing: MessageFilterRule?) {
        val context = parentActivity ?: return
        val wrap = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(AndroidUtilities.dp(24f), AndroidUtilities.dp(12f), AndroidUtilities.dp(24f), AndroidUtilities.dp(4f))
        }
        val input = EditText(context).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            hint = if (type == MessageFilterRule.RuleType.REGEX) {
                BalgramLocale.tr("Например: (акция|скидка)\\s+\\d+%", "Example: (promo|discount)\\s+\\d+%")
            } else {
                BalgramLocale.tr("Например: реклама", "Example: sponsored")
            }
            setText(existing?.pattern ?: "")
            setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText))
            setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText))
        }
        wrap.addView(input, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        val errorView = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
            setTextColor(Theme.getColor(Theme.key_text_RedRegular))
            visibility = View.GONE
            setPadding(0, AndroidUtilities.dp(6f), 0, 0)
        }
        wrap.addView(errorView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        val title = when {
            existing != null && type == MessageFilterRule.RuleType.REGEX -> BalgramLocale.tr("Редактировать Regex", "Edit regex")
            existing != null -> BalgramLocale.tr("Редактировать слово", "Edit keyword")
            type == MessageFilterRule.RuleType.REGEX -> BalgramLocale.tr("Добавить Regex", "Add regex")
            else -> BalgramLocale.tr("Добавить слово", "Add keyword")
        }

        val dialog = AlertDialog.Builder(context)
            .setTitle(title)
            .setView(wrap)
            .setPositiveButton(BalgramLocale.tr("Сохранить", "Save"), null)
            .setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val pattern = input.text.toString().trim()
                if (pattern.isEmpty()) {
                    errorView.text = BalgramLocale.tr("Поле не может быть пустым", "Field cannot be empty")
                    errorView.visibility = View.VISIBLE
                    return@setOnClickListener
                }
                if (type == MessageFilterRule.RuleType.REGEX) {
                    val err = MessageFiltersManager.validateRegex(pattern)
                    if (err != null) {
                        errorView.text = err
                        errorView.visibility = View.VISIBLE
                        return@setOnClickListener
                    }
                }
                if (existing != null) {
                    MessageFiltersManager.updateRule(existing.copy(pattern = pattern))
                } else {
                    MessageFiltersManager.addRule(MessageFilterRule(type = type, pattern = pattern, enabled = true))
                }
                rebuildUi(context)
                dialog.dismiss()
            }
        }
        showDialog(dialog)
    }

    private fun confirmClearRules() {
        val ctx = parentActivity ?: return
        val count = MessageFiltersManager.getRules().size
        AlertDialog.Builder(ctx)
            .setTitle(BalgramLocale.tr("Удалить все правила?", "Delete all rules?"))
            .setMessage(
                BalgramLocale.trFmt(
                    "Будут удалены все ключевые слова и Regex (%d).",
                    "All keywords and regex rules (%d) will be deleted.",
                    count
                )
            )
            .setPositiveButton(BalgramLocale.tr("Удалить", "Delete")) { _, _ ->
                MessageFiltersManager.clearRules()
                rebuildUi(ctx)
            }
            .setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
            .show()
    }
}
