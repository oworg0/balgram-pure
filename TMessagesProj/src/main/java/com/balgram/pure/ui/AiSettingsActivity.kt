package com.balgram.pure.ui

import android.content.Context
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.balgram.pure.ai.BalgramAiClient
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.config.BalgramConfig.AiPreset
import com.balgram.pure.config.BalgramConfig.AiProvider
import com.balgram.pure.ui.common.BalgramSettingsUi
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.Components.LayoutHelper
import java.util.Locale

/**
 * Settings screen for Stage 5.1 — Built-in API-based AI Assistant.
 * Supports OpenAI-compatible presets (OpenAI, Groq, OpenRouter, DeepSeek, Ollama, Custom)
 * and Google Gemini API. Uses BalgramSettingsUi kit cleanly with zero icons inside sub-controls.
 */
class AiSettingsActivity : BaseFragment() {

    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null
    private var activeTestHandle: BalgramAiClient.RequestHandle? = null

    private var isTesting = false
    private var testStatusText: String = ""
    private var testStatusOk: Boolean? = null

    override fun onFragmentDestroy() {
        activeTestHandle?.cancel()
        activeTestHandle = null
        super.onFragmentDestroy()
    }

    override fun onResume() {
        super.onResume()
        parentActivity?.let { rebuildUi(it) }
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle("AI-ассистент")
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

    private fun rebuildUi(context: Context) {
        val container = contentLayout ?: return
        container.removeAllViews()
        BalgramSettingsUi.refreshScaffold(rootScroll, actionBar)

        val accent = BalgramSettingsUi.accentColor()
        val provider = BalgramConfig.getAiProvider()
        val preset = BalgramConfig.getAiPreset()
        val aiEnabled = BalgramConfig.isAiEnabled()
        val dependentViews = ArrayList<View>()

        // 1. Основное
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Основное", topDp = 10f))
        val mainCard = BalgramSettingsUi.createCard(context)
        mainCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Включить AI-ассистент",
                subtitle = "Меню сообщений, пересказ и .ai",
                checked = aiEnabled,
                showDivider = false
            ) { enabled ->
                BalgramConfig.setAiEnabled(enabled)
                dependentViews.forEach { BalgramSettingsUi.setSectionEnabled(it, enabled) }
            }
        )
        BalgramSettingsUi.addCardWithEdges(container, mainCard)

        // 2. Провайдер
        val providerHeader = BalgramSettingsUi.createSectionHeader(context, "Провайдер")
        container.addView(providerHeader)
        dependentViews.add(providerHeader)
        val providerCard = BalgramSettingsUi.createCard(context)
        AiProvider.values().forEachIndexed { idx, item ->
            providerCard.addView(
                BalgramSettingsUi.createRadioRow(
                    context = context,
                    title = item.title,
                    subtitle = when (item) {
                        AiProvider.OPENAI_COMPAT -> "OpenAI, Groq, OpenRouter, DeepSeek, Ollama"
                        AiProvider.GEMINI -> "generativelanguage.googleapis.com"
                    },
                    selected = item == provider,
                    accent = accent,
                    showDivider = idx < AiProvider.values().lastIndex
                ) {
                    if (BalgramConfig.getAiProvider() != item) {
                        BalgramConfig.setAiProvider(item)
                        val defaultPreset = if (item == AiProvider.GEMINI) AiPreset.GEMINI else AiPreset.OPENAI
                        applyPreset(defaultPreset)
                        testStatusText = ""
                        testStatusOk = null
                        rebuildUi(context)
                    }
                }
            )
        }
        BalgramSettingsUi.addCardWithEdges(container, providerCard)
        dependentViews.add(providerCard)

        // Presets for OpenAI-compatible mode
        if (provider == AiProvider.OPENAI_COMPAT) {
            val presetHeader = BalgramSettingsUi.createSectionHeader(context, "Пресет")
            container.addView(presetHeader)
            dependentViews.add(presetHeader)
            val presetCard = BalgramSettingsUi.createCard(context).apply {
                setPadding(
                    AndroidUtilities.dp(12f),
                    AndroidUtilities.dp(12f),
                    AndroidUtilities.dp(12f),
                    AndroidUtilities.dp(12f)
                )
            }
            val openAiPresets = AiPreset.values().filter { it.provider == AiProvider.OPENAI_COMPAT }
            openAiPresets.chunked(2).forEachIndexed { rowIdx, pair ->
                val row = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }
                pair.forEachIndexed { colIdx, p ->
                    row.addView(
                        BalgramSettingsUi.createQuickChip(
                            context = context,
                            label = p.title,
                            active = preset == p,
                            activeAccent = accent
                        ) {
                            applyPreset(p)
                            testStatusText = ""
                            testStatusOk = null
                            rebuildUi(context)
                        },
                        LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                            if (colIdx > 0) leftMargin = AndroidUtilities.dp(8f)
                        }
                    )
                }
                if (pair.size == 1) {
                    row.addView(View(context), LinearLayout.LayoutParams(0, 1, 1f).apply {
                        leftMargin = AndroidUtilities.dp(8f)
                    })
                }
                presetCard.addView(row, LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    if (rowIdx > 0) topMargin = AndroidUtilities.dp(8f)
                })
            }
            BalgramSettingsUi.addCardWithEdges(container, presetCard)
            dependentViews.add(presetCard)
        }

        // 3. Параметры подключения
        val connHeader = BalgramSettingsUi.createSectionHeader(context, "Подключение")
        container.addView(connHeader)
        dependentViews.add(connHeader)
        val connCard = BalgramSettingsUi.createCard(context)

        val baseUrl = BalgramConfig.getAiBaseUrl()
        connCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Base URL",
                subtitle = baseUrl.ifBlank { "Не задан" },
                showDivider = true
            ) {
                showTextEditDialog(
                    context = context,
                    title = "Base URL",
                    initialValue = baseUrl,
                    hint = if (provider == AiProvider.GEMINI) "https://generativelanguage.googleapis.com/v1beta" else "https://api.openai.com/v1",
                    multiline = false
                ) { value ->
                    BalgramConfig.setAiBaseUrl(value.trim())
                    if (provider == AiProvider.OPENAI_COMPAT) {
                        val matched = AiPreset.values().firstOrNull {
                            it.provider == AiProvider.OPENAI_COMPAT && it.defaultBaseUrl.equals(value.trim(), ignoreCase = true)
                        }
                        if (matched == null) BalgramConfig.setAiPreset(AiPreset.CUSTOM)
                    }
                    testStatusText = ""
                    testStatusOk = null
                    rebuildUi(context)
                }
            }
        )

        val apiKey = BalgramConfig.getAiApiKey()
        connCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "API-ключ",
                subtitle = if (provider == AiProvider.OPENAI_COMPAT && preset == AiPreset.OLLAMA && apiKey.isEmpty()) {
                    "Не нужен для Ollama"
                } else null,
                value = maskApiKey(apiKey),
                valueColor = if (apiKey.isNotEmpty()) accent else BalgramSettingsUi.textSecondary(),
                showDivider = true
            ) { showApiKeyDialog(context, apiKey) }
        )

        val model = BalgramConfig.getAiModel()
        connCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Модель",
                value = model.ifBlank { "Не задана" },
                valueColor = accent,
                showDivider = false
            ) { showModelPickerDialog(context, preset, model) }
        )
        BalgramSettingsUi.addCardWithEdges(container, connCard)
        dependentViews.add(connCard)

        // 4. Поведение
        val behaviorHeader = BalgramSettingsUi.createSectionHeader(context, "Поведение")
        container.addView(behaviorHeader)
        dependentViews.add(behaviorHeader)
        val behaviorCard = BalgramSettingsUi.createCard(context)

        val sysPrompt = BalgramConfig.getAiSystemPrompt()
        behaviorCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Системный промпт",
                subtitle = sysPrompt.ifBlank { "По умолчанию" },
                showDivider = true
            ) { showSystemPromptDialog(context, sysPrompt) }
        )

        val tempPct = BalgramConfig.getAiTemperaturePercent()
        var tempValView: TextView? = null
        val (tempRow, createdTempValView) = BalgramSettingsUi.createSliderRow(
            context = context,
            title = "Temperature",
            valueText = formatTemp(tempPct),
            min = 0,
            max = 150,
            current = tempPct,
            accent = accent
        ) { pct ->
            val snapped = ((pct + 2) / 5) * 5
            BalgramConfig.setAiTemperaturePercent(snapped)
            tempValView?.text = formatTemp(snapped)
        }
        tempValView = createdTempValView
        behaviorCard.addView(tempRow)
        BalgramSettingsUi.addCardWithEdges(container, behaviorCard)
        dependentViews.add(behaviorCard)

        // 5. Проверка подключения
        val m = BalgramSettingsUi.sideMarginPx()
        val testBtn = BalgramSettingsUi.createPrimaryButton(
            context = context,
            label = if (isTesting) "Проверка…" else "Проверить подключение",
            loading = isTesting,
            enabled = !isTesting
        ) { runConnectionTest(context) }
        container.addView(testBtn, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            setMargins(m, AndroidUtilities.dp(18f), m, AndroidUtilities.dp(6f))
        })
        dependentViews.add(testBtn)

        dependentViews.forEach { BalgramSettingsUi.setSectionEnabled(it, aiEnabled) }

        if (testStatusText.isNotEmpty()) {
            val statusColor = when (testStatusOk) {
                true -> BalgramSettingsUi.successColor()
                false -> BalgramSettingsUi.dangerColor()
                null -> BalgramSettingsUi.textSecondary()
            }
            val statusTv = TextView(context).apply {
                text = testStatusText
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
                setTextColor(statusColor)
                setPadding(
                    m + AndroidUtilities.dp(16f),
                    AndroidUtilities.dp(2f),
                    m + AndroidUtilities.dp(16f),
                    AndroidUtilities.dp(4f)
                )
            }
            container.addView(statusTv)
            BalgramSettingsUi.setSectionEnabled(statusTv, aiEnabled)
        }

        container.addView(
            BalgramSettingsUi.createHintText(
                context,
                "Меню сообщения, ⋮ «Пересказать» или префикс .ai.",
                topDp = 12f,
                bottomDp = 8f
            )
        )
    }

    private fun applyPreset(preset: AiPreset) {
        BalgramConfig.setAiPreset(preset)
        BalgramConfig.setAiProvider(preset.provider)
        if (preset.defaultBaseUrl.isNotEmpty()) {
            BalgramConfig.setAiBaseUrl(preset.defaultBaseUrl)
        }
        if (preset.defaultModel.isNotEmpty()) {
            BalgramConfig.setAiModel(preset.defaultModel)
        }
    }

    private fun runConnectionTest(context: Context) {
        activeTestHandle?.cancel()
        isTesting = true
        testStatusText = "Отправляю тестовый запрос…"
        testStatusOk = null
        rebuildUi(context)

        activeTestHandle = BalgramAiClient.testConnection { result ->
            isTesting = false
            result.onSuccess { res ->
                testStatusOk = true
                testStatusText = "Подключено · ${res.latencyMs} мс · ${res.model}"
            }.onFailure { err ->
                testStatusOk = false
                testStatusText = err.message ?: "Ошибка подключения"
            }
            parentActivity?.let { rebuildUi(it) }
        }
    }

    private fun showApiKeyDialog(context: Context, currentKey: String) {
        val wrap = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(AndroidUtilities.dp(20f), AndroidUtilities.dp(10f), AndroidUtilities.dp(20f), AndroidUtilities.dp(4f))
        }
        val input = EditText(context).apply {
            setText(currentKey)
            hint = "sk-…"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setTextColor(BalgramSettingsUi.textPrimary())
            setHintTextColor(BalgramSettingsUi.textHint())
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f)
            setSingleLine(true)
            setSelection(text.length)
        }
        val showToggle = CheckBox(context).apply {
            text = "Показать ключ"
            setTextColor(BalgramSettingsUi.textSecondary())
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f)
            setOnCheckedChangeListener { _, isChecked ->
                val sel = input.selectionEnd
                input.inputType = if (isChecked) {
                    InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                } else {
                    InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                }
                if (sel >= 0 && sel <= input.text.length) input.setSelection(sel)
            }
        }
        wrap.addView(input, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        wrap.addView(showToggle, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0f, 6f, 0f, 0f))

        AlertDialog.Builder(context)
            .setTitle("API-ключ")
            .setView(wrap)
            .setNegativeButton("Отмена", null)
            .setNeutralButton("Очистить") { _, _ ->
                BalgramConfig.setAiApiKey("")
                testStatusText = ""
                testStatusOk = null
                rebuildUi(context)
            }
            .setPositiveButton("Сохранить") { _, _ ->
                BalgramConfig.setAiApiKey(input.text?.toString()?.trim().orEmpty())
                testStatusText = ""
                testStatusOk = null
                rebuildUi(context)
            }
            .show()
    }

    private fun showModelPickerDialog(context: Context, preset: AiPreset, currentModel: String) {
        val suggested = preset.suggestedModels
        val items = (suggested + "Ввести вручную…").toTypedArray()
        val selectedIdx = suggested.indexOf(currentModel)
        BalgramSettingsUi.showSingleChoiceDialog(context, "Модель", items, selectedIdx) { which ->
            if (which == suggested.size) {
                showTextEditDialog(
                    context = context,
                    title = "Имя модели",
                    initialValue = currentModel,
                    hint = "Например: gpt-4o-mini",
                    multiline = false
                ) { value ->
                    if (value.isNotBlank()) {
                        BalgramConfig.setAiModel(value.trim())
                        testStatusText = ""
                        testStatusOk = null
                        rebuildUi(context)
                    }
                }
            } else {
                BalgramConfig.setAiModel(suggested[which])
                testStatusText = ""
                testStatusOk = null
                rebuildUi(context)
            }
        }
    }

    private fun showSystemPromptDialog(context: Context, current: String) {
        val input = EditText(context).apply {
            setText(current)
            hint = "Инструкция для модели"
            setTextColor(BalgramSettingsUi.textPrimary())
            setHintTextColor(BalgramSettingsUi.textHint())
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f)
            minLines = 3
            maxLines = 7
            gravity = Gravity.TOP or Gravity.START
            setPadding(AndroidUtilities.dp(20f), AndroidUtilities.dp(12f), AndroidUtilities.dp(20f), AndroidUtilities.dp(8f))
            setSelection(text.length)
        }
        AlertDialog.Builder(context)
            .setTitle("Системный промпт")
            .setView(input)
            .setNegativeButton("Отмена", null)
            .setNeutralButton("Сбросить") { _, _ ->
                BalgramConfig.setAiSystemPrompt(BalgramConfig.DEFAULT_AI_SYSTEM_PROMPT)
                rebuildUi(context)
            }
            .setPositiveButton("Сохранить") { _, _ ->
                BalgramConfig.setAiSystemPrompt(input.text?.toString()?.trim().orEmpty())
                rebuildUi(context)
            }
            .show()
    }

    private fun showTextEditDialog(
        context: Context,
        title: String,
        initialValue: String,
        hint: String,
        multiline: Boolean,
        onSave: (String) -> Unit
    ) {
        val input = EditText(context).apply {
            setText(initialValue)
            this.hint = hint
            setTextColor(BalgramSettingsUi.textPrimary())
            setHintTextColor(BalgramSettingsUi.textHint())
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f)
            if (multiline) {
                minLines = 2
                maxLines = 6
            } else {
                setSingleLine(true)
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            }
            setPadding(AndroidUtilities.dp(20f), AndroidUtilities.dp(12f), AndroidUtilities.dp(20f), AndroidUtilities.dp(8f))
            setSelection(text.length)
        }
        AlertDialog.Builder(context)
            .setTitle(title)
            .setView(input)
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Сохранить") { _, _ ->
                onSave(input.text?.toString().orEmpty())
            }
            .show()
    }

    private fun maskApiKey(key: String): String {
        val trimmed = key.trim()
        if (trimmed.isEmpty()) return "Не задан"
        if (trimmed.length <= 8) return "••••••••"
        return "${trimmed.take(3)}••••${trimmed.takeLast(4)}"
    }

    private fun formatTemp(percent: Int): String =
        String.format(Locale.US, "%.2f", percent / 100f).trimEnd('0').let {
            if (it.endsWith(".")) "${it}0" else it
        }
}
