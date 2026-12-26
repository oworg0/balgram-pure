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
 * Redesigned message/post filters screen ("Фильтры сообщений").
 * Uses grouped cards, interactive rule rows with inline toggle & delete,
 * a prominent "+ Добавить правило" button, and a live test input.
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
        actionBar.setTitle("Фильтры сообщений")
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                if (id == -1) finishFragment()
            }
        })

        val (scroll, content) = BalgramSettingsUi.createScrollRoot(context, actionBar, bottomExtraDp = 30)
        rootScroll = scroll
        contentLayout = content
        fragmentView = scroll

        rebuildUi(context)
        return scroll
    }

    private fun evaluateSample(sample: String, rules: List<MessageFilterRule>): Pair<Boolean, String> {
        val text = sample.trim()
        if (text.isEmpty()) return false to "Введите пример текста выше, чтобы проверить срабатывание правил"
        if (!MessageFiltersManager.isEnabled()) return false to "Фильтры сейчас выключены"

        if (MessageFiltersManager.isHideLinks()) {
            val linkRegex = Regex("(?i)(https?://\\S+|www\\.\\S+|t\\.me/\\S+|tg://\\S+)")
            if (linkRegex.containsMatchIn(text)) {
                return true to "Сработало быстрое правило: ссылка"
            }
        }
        val lower = text.lowercase()
        for (rule in rules) {
            if (!rule.enabled || rule.pattern.isBlank()) continue
            when (rule.type) {
                MessageFilterRule.RuleType.KEYWORD -> {
                    if (lower.contains(rule.pattern.lowercase())) {
                        return true to "Совпадение по слову: «${rule.pattern}»"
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
                        return true to "Совпадение по Regex: ${rule.pattern}"
                    }
                }
            }
        }
        return false to "Совпадений нет — сообщение покажется обычно"
    }

    private fun rebuildUi(context: Context) {
        val container = contentLayout ?: return
        container.removeAllViews()
        BalgramSettingsUi.refreshScaffold(rootScroll, actionBar)

        val accent = BalgramSettingsUi.accentColor()
        val textPrimary = BalgramSettingsUi.textPrimary()
        val textSecondary = BalgramSettingsUi.textSecondary()
        val rules = MessageFiltersManager.getRules()

        // 1. General card
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Основные", topDp = 8f))
        val mainCard = BalgramSettingsUi.createCard(context)
        mainCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Фильтры постов и сообщений",
                subtitle = "Скрывают или сворачивают совпадения при показе",
                checked = MessageFiltersManager.isEnabled(),
                iconRes = R.drawable.msg_policy,
                iconTint = 0xFFF59E0B.toInt(),
                showDivider = true
            ) {
                MessageFiltersManager.setEnabled(it)
                rebuildUi(context)
            }
        )
        mainCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Действие при совпадении",
                value = MessageFiltersManager.getActionLabel(MessageFiltersManager.getAction()),
                valueColor = accent,
                showDivider = true
            ) { showActionModeDialog() }
        )
        mainCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Область применения",
                value = MessageFiltersManager.getScopeLabel(MessageFiltersManager.getScope()),
                valueColor = accent,
                showDivider = false
            ) { showScopeDialog() }
        )
        BalgramSettingsUi.addCardWithEdges(container, mainCard)

        // 2. Quick toggles card
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Быстрые фильтры"))
        val quickCard = BalgramSettingsUi.createCard(context)
        quickCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Скрывать посты со ссылками",
                checked = MessageFiltersManager.isHideLinks(),
                iconRes = R.drawable.msg_link,
                iconTint = 0xFF0EA5E9.toInt(),
                showDivider = true
            ) {
                MessageFiltersManager.setHideLinks(it)
                rebuildUi(context)
            }
        )
        quickCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Скрывать репосты",
                checked = MessageFiltersManager.isHideForwards(),
                iconRes = R.drawable.msg_forward,
                iconTint = 0xFF10B981.toInt(),
                showDivider = false
            ) {
                MessageFiltersManager.setHideForwards(it)
            }
        )
        BalgramSettingsUi.addCardWithEdges(container, quickCard)

        // 3. Prominent "+ Добавить правило" button
        val addBtn = BalgramSettingsUi.createPrimaryButton(
            context = context,
            label = "+ Добавить правило",
            bgColor = accent,
            fgColor = BalgramSettingsUi.onAccentColor(accent)
        ) { showAddTypePicker() }
        val m = BalgramSettingsUi.sideMarginPx()
        container.addView(addBtn, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            setMargins(m, AndroidUtilities.dp(16f), m, AndroidUtilities.dp(4f))
        })

        // 4. Rules list card(s)
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Правила (${rules.size})"))
        if (rules.isEmpty()) {
            val emptyCard = BalgramSettingsUi.createCard(context).apply {
                setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(16f), AndroidUtilities.dp(16f), AndroidUtilities.dp(16f))
            }
            emptyCard.addView(TextView(context).apply {
                text = "Правил пока нет"
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f)
                typeface = AndroidUtilities.bold()
                setTextColor(textPrimary)
            })
            emptyCard.addView(BalgramSettingsUi.createBodyText(
                context,
                "Нажмите «+ Добавить правило», чтобы скрывать сообщения по ключевому слову или регулярному выражению (Regex).",
                sizeSp = 12.5f
            ), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = AndroidUtilities.dp(3f)
            })
            BalgramSettingsUi.addCardWithEdges(container, emptyCard)
        } else {
            val rulesCard = BalgramSettingsUi.createCard(context)
            rules.forEachIndexed { idx, rule ->
                rulesCard.addView(createRuleRow(context, rule, showDivider = idx < rules.lastIndex))
            }
            BalgramSettingsUi.addCardWithEdges(container, rulesCard)

            val clearWrap = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.END
                setPadding(m + AndroidUtilities.dp(16f), AndroidUtilities.dp(8f), m + AndroidUtilities.dp(16f), AndroidUtilities.dp(2f))
            }
            clearWrap.addView(
                BalgramSettingsUi.createSecondaryButton(context, "Очистить все", BalgramSettingsUi.dangerColor()) {
                    confirmClearRules()
                }
            )
            container.addView(clearWrap, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        }

        // 5. Compact live rule tester card
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Проверка срабатывания"))
        val testCard = BalgramSettingsUi.createCard(context).apply {
            setPadding(AndroidUtilities.dp(14f), AndroidUtilities.dp(12f), AndroidUtilities.dp(14f), AndroidUtilities.dp(12f))
        }
        val resultText = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
            typeface = AndroidUtilities.bold()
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
            hint = "Вставьте текст для проверки…"
            setText(testSampleText)
            setSelection(text.length)
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f)
            setTextColor(textPrimary)
            setHintTextColor(BalgramSettingsUi.textHint())
            background = PureDrawableFactory.createRoundedRect(
                PureThemePalette.withAlpha(textPrimary, if (BalgramSettingsUi.isDark()) 0x10 else 0x07),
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

        container.addView(
            BalgramSettingsUi.createHintText(
                context,
                "Фильтры работают только при отображении в чате и никогда не удаляют сообщения из базы данных."
            )
        )
    }

    private fun createRuleRow(context: Context, rule: MessageFilterRule, showDivider: Boolean): LinearLayout {
        val accent = BalgramSettingsUi.accentColor()
        val isRegex = rule.type == MessageFilterRule.RuleType.REGEX
        val tagBg = PureThemePalette.withAlpha(if (isRegex) 0xFF8B5CF6.toInt() else accent, if (BalgramSettingsUi.isDark()) 0x32 else 0x1C)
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
            setPadding(AndroidUtilities.dp(14f), AndroidUtilities.dp(11f), AndroidUtilities.dp(10f), AndroidUtilities.dp(11f))
        }

        val infoCol = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        val tagRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        tagRow.addView(BalgramSettingsUi.createTag(context, if (isRegex) "REGEX" else "СЛОВО", tagBg, tagFg))
        infoCol.addView(tagRow, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT))
        infoCol.addView(TextView(context).apply {
            text = rule.pattern
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f)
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
                BulletinFactory.of(this@FiltersSettingsActivity).createSimpleBulletin(R.raw.info, "Правило удалено").show()
            }
        }
        row.addView(deleteBtn, LinearLayout.LayoutParams(AndroidUtilities.dp(34f), AndroidUtilities.dp(34f)))

        wrapper.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        if (showDivider) wrapper.addView(BalgramSettingsUi.createDivider(context, 14f))
        return wrapper
    }

    private fun showAddTypePicker() {
        val options = arrayOf("Ключевое слово (без учёта регистра)", "Регулярное выражение (Regex)")
        AlertDialog.Builder(parentActivity)
            .setTitle("Добавить правило")
            .setItems(options) { _, which ->
                val type = if (which == 0) MessageFilterRule.RuleType.KEYWORD else MessageFilterRule.RuleType.REGEX
                showAddOrEditRuleDialog(type, null)
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun showActionModeDialog() {
        val options = arrayOf(
            MessageFiltersManager.getActionLabel(BalgramConfig.FILTERS_ACTION_HIDE),
            MessageFiltersManager.getActionLabel(BalgramConfig.FILTERS_ACTION_COLLAPSE)
        )
        val values = intArrayOf(BalgramConfig.FILTERS_ACTION_HIDE, BalgramConfig.FILTERS_ACTION_COLLAPSE)
        AlertDialog.Builder(parentActivity)
            .setTitle("Действие при совпадении")
            .setItems(options) { _, which ->
                MessageFiltersManager.setAction(values[which])
                parentActivity?.let { rebuildUi(it) }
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
                parentActivity?.let { rebuildUi(it) }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun showAddOrEditRuleDialog(type: MessageFilterRule.RuleType, existing: MessageFilterRule?) {
        val context = parentActivity ?: return
        val wrap = LinearLayout(context).apply {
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
        wrap.addView(input, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        val errorView = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f)
            setTextColor(Theme.getColor(Theme.key_text_RedRegular))
            visibility = View.GONE
            setPadding(0, AndroidUtilities.dp(6f), 0, 0)
        }
        wrap.addView(errorView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        val title = when {
            existing != null && type == MessageFilterRule.RuleType.REGEX -> "Редактировать Regex"
            existing != null -> "Редактировать слово"
            type == MessageFilterRule.RuleType.REGEX -> "Добавить Regex"
            else -> "Добавить ключевое слово"
        }

        val dialog = AlertDialog.Builder(context)
            .setTitle(title)
            .setView(wrap)
            .setPositiveButton("Сохранить", null)
            .setNegativeButton("Отмена", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val pattern = input.text.toString().trim()
                if (pattern.isEmpty()) {
                    errorView.text = "Поле не может быть пустым"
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
            .setTitle("Удалить все правила?")
            .setMessage("Будут удалены все ключевые слова и Regex ($count). Быстрые фильтры останутся без изменений.")
            .setPositiveButton("Удалить") { _, _ ->
                MessageFiltersManager.clearRules()
                rebuildUi(ctx)
            }
            .setNegativeButton("Отмена", null)
            .show()
    }
}
