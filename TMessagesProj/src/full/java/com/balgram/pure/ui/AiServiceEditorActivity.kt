package com.balgram.pure.ui

import android.content.Context
import android.graphics.Color
import android.text.InputType
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.balgram.pure.ai.AiServiceManager
import com.balgram.pure.ai.AiServicePreset
import com.balgram.pure.ai.AiServiceProfile
import com.balgram.pure.ai.BalgramAiClient
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.ui.common.BalgramSettingsUi
import com.balgram.pure.ui.theme.PureDrawableFactory
import com.balgram.pure.ui.theme.PureThemePalette
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.Components.LayoutHelper
import java.util.Locale
import java.util.UUID

/**
 * Clean create / edit screen for an [AiServiceProfile].
 * Features:
 * - Quick preset chips (Gemini, OpenAI, OpenRouter, Groq, Ollama / Custom)
 * - Clean fields: Model, Base URL, API key (with show/hide toggle)
 * - Optional collapsible block: System prompt & Temperature
 * - Two bottom buttons: "Проверить подключение" and "Сохранить"
 */
class AiServiceEditorActivity(
    private val editingServiceId: String? = null
) : BaseFragment() {

    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null
    private var activeTestHandle: BalgramAiClient.RequestHandle? = null

    private var profileId: String = UUID.randomUUID().toString()
    private var selectedPreset: AiServicePreset? = null
    private var providerType: String = AiServiceProfile.PROVIDER_GEMINI
    private var modelValue: String = ""
    private var baseUrlValue: String = ""
    private var apiKeyValue: String = ""
    private var systemPromptValue: String = ""
    private var tempPercentValue: Int = -1
    private var reasoningEnabledValue: Boolean = false
    private var lastStatus: String = AiServiceProfile.STATUS_UNKNOWN
    private var lastLatencyMs: Long = 0L
    private var lastError: String = ""

    private var keyVisible = false
    private var advancedExpanded = false
    private var isTesting = false
    private var testFeedbackText = ""
    private var testFeedbackOk: Boolean? = null

    private var modelInput: EditText? = null
    private var baseUrlInput: EditText? = null
    private var apiKeyInput: EditText? = null
    private var sysPromptInput: EditText? = null

    private val isEditMode: Boolean
        get() = !editingServiceId.isNullOrBlank()

    override fun onFragmentCreate(): Boolean {
        val existing = if (isEditMode) AiServiceManager.getServiceById(editingServiceId) else null
        if (existing != null) {
            profileId = existing.id
            providerType = existing.providerType
            modelValue = existing.model
            baseUrlValue = existing.baseUrl
            apiKeyValue = existing.apiKey
            systemPromptValue = existing.systemPrompt
            tempPercentValue = existing.temperaturePercent
            reasoningEnabledValue = existing.reasoningEnabled
            lastStatus = existing.lastStatus
            lastLatencyMs = existing.lastLatencyMs
            lastError = existing.lastError
            selectedPreset = AiServicePreset.matchByBaseUrl(existing.baseUrl)
            advancedExpanded = systemPromptValue.isNotBlank() || tempPercentValue in 0..150
            if (lastStatus == AiServiceProfile.STATUS_ERROR && lastError.isNotBlank()) {
                testFeedbackOk = false
                testFeedbackText = lastError
            } else if (lastStatus == AiServiceProfile.STATUS_READY) {
                testFeedbackOk = true
                testFeedbackText = if (lastLatencyMs > 0L) {
                    BalgramLocale.trFmt("Готово · %d мс", "Ready · %d ms", lastLatencyMs)
                } else {
                    BalgramLocale.tr("Готово", "Ready")
                }
            }
        } else {
            val defaultPreset = AiServicePreset.GEMINI
            selectedPreset = defaultPreset
            providerType = defaultPreset.providerType
            baseUrlValue = defaultPreset.baseUrl
            modelValue = defaultPreset.defaultModel
        }
        return super.onFragmentCreate()
    }

    override fun onFragmentDestroy() {
        activeTestHandle?.cancel()
        activeTestHandle = null
        super.onFragmentDestroy()
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle(
            if (isEditMode) BalgramLocale.tr("Изменить сервис", "Edit service")
            else BalgramLocale.tr("Новый сервис", "New service")
        )
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                if (id == -1) finishFragment()
            }
        })

        val (scroll, content) = BalgramSettingsUi.createScrollRoot(context, actionBar, bottomExtraDp = 28)
        rootScroll = scroll
        contentLayout = content
        fragmentView = scroll

        rebuildUi(context)
        return scroll
    }

    private fun syncInputsToState() {
        modelInput?.text?.toString()?.let { modelValue = it.trim() }
        baseUrlInput?.text?.toString()?.let { baseUrlValue = it.trim() }
        apiKeyInput?.text?.toString()?.let { apiKeyValue = it.trim() }
        sysPromptInput?.text?.toString()?.let { systemPromptValue = it.trim() }
    }

    private fun rebuildUi(context: Context) {
        val container = contentLayout ?: return
        container.removeAllViews()
        BalgramSettingsUi.refreshScaffold(rootScroll, actionBar)

        val accent = BalgramSettingsUi.accentColor()
        val m = BalgramSettingsUi.sideMarginPx()

        // 1. Provider radio list (Gemini / OpenAI / OpenRouter / Perplexity / Свой)
        container.addView(
            BalgramSettingsUi.createSectionHeader(
                context,
                BalgramLocale.tr("Провайдер", "Provider"),
                topDp = 10f
            )
        )
        val presetsCard = BalgramSettingsUi.createCard(context)
        val presets = AiServicePreset.values().toList()
        presets.forEachIndexed { idx, preset ->
            presetsCard.addView(
                BalgramSettingsUi.createRadioRow(
                    context = context,
                    title = preset.title,
                    selected = selectedPreset == preset,
                    accent = accent,
                    showDivider = idx < presets.lastIndex
                ) {
                    applyPreset(context, preset)
                }
            )
        }
        BalgramSettingsUi.addCardWithEdges(container, presetsCard)

        // 2. Main connection fields
        container.addView(
            BalgramSettingsUi.createSectionHeader(
                context,
                BalgramLocale.tr("Подключение", "Connection")
            )
        )
        val formCard = BalgramSettingsUi.createCard(context)

        // Model field (+ quick model picker chip)
        val modelField = buildFieldBlock(
            context = context,
            label = BalgramLocale.tr("Модель", "Model"),
            value = modelValue,
            hint = selectedPreset?.defaultModel ?: "gemini-2.5-flash",
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS,
            showDivider = true,
            trailingAction = selectedPreset?.let { preset ->
                buildInlineChip(context, BalgramLocale.tr("Выбрать", "Pick"), accent) {
                    syncInputsToState()
                    val items = preset.suggestedModels.toTypedArray()
                    val idx = items.indexOf(modelValue)
                    BalgramSettingsUi.showSingleChoiceDialog(
                        context,
                        BalgramLocale.tr("Модель", "Model"),
                        items,
                        idx
                    ) { which ->
                        modelValue = items[which]
                        lastStatus = AiServiceProfile.STATUS_UNKNOWN
                        testFeedbackText = ""
                        testFeedbackOk = null
                        rebuildUi(context)
                    }
                }
            }
        )
        modelInput = modelField.second
        BalgramSettingsUi.markSegmentRow(modelField.first)
        formCard.addView(modelField.first)

        // Base URL field
        val urlField = buildFieldBlock(
            context = context,
            label = "Base URL",
            value = baseUrlValue,
            hint = "https://generativelanguage.googleapis.com/v1beta",
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI,
            showDivider = true
        )
        baseUrlInput = urlField.second
        BalgramSettingsUi.markSegmentRow(urlField.first)
        formCard.addView(urlField.first)

        // API key field with show/hide toggle
        val keyToggle = buildKeyVisibilityToggle(context, keyVisible, accent) {
            val edit = apiKeyInput ?: return@buildKeyVisibilityToggle
            keyVisible = !keyVisible
            val sel = edit.selectionEnd
            edit.inputType = if (keyVisible) {
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            } else {
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            }
            if (sel in 0..edit.text.length) edit.setSelection(sel)
            (it as? TextView)?.text = if (keyVisible) {
                BalgramLocale.tr("Скрыть", "Hide")
            } else {
                BalgramLocale.tr("Показать", "Show")
            }
        }
        val keyField = buildFieldBlock(
            context = context,
            label = BalgramLocale.tr("API-ключ", "API key"),
            value = apiKeyValue,
            hint = if (selectedPreset == AiServicePreset.OLLAMA_CUSTOM) {
                BalgramLocale.tr("Необязательно для Ollama", "Optional for Ollama")
            } else {
                "sk-…"
            },
            inputType = if (keyVisible) {
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            } else {
                InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            },
            showDivider = false,
            trailingAction = keyToggle
        )
        apiKeyInput = keyField.second
        BalgramSettingsUi.markSegmentRow(keyField.first)
        formCard.addView(keyField.first)
        formCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Рассуждения", "Reasoning"),
                subtitle = BalgramLocale.tr(
                    "Включить расширенное мышление модели",
                    "Enable extended reasoning mode when supported"
                ),
                checked = reasoningEnabledValue,
                showDivider = false
            ) { on ->
                reasoningEnabledValue = on
            }
        )

        BalgramSettingsUi.addCardWithEdges(container, formCard)

        // 3. Optional advanced parameters (System prompt & Temperature)
        container.addView(View(context), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 12))
        val advCard = BalgramSettingsUi.createCollapsibleCard(
            context = context,
            title = BalgramLocale.tr("Дополнительные параметры", "Advanced options"),
            subtitle = BalgramLocale.tr(
                "Системный промпт и температура",
                "System prompt & temperature"
            ),
            expandedInitial = advancedExpanded,
            onToggle = { advancedExpanded = it }
        ) { body ->
            val promptWrap = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(
                    AndroidUtilities.dp(16f),
                    AndroidUtilities.dp(10f),
                    AndroidUtilities.dp(16f),
                    AndroidUtilities.dp(10f)
                )
            }
            promptWrap.addView(
                TextView(context).apply {
                    text = BalgramLocale.tr("Системный промпт (необязательно)", "System prompt (optional)")
                    setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
                    setTextColor(BalgramSettingsUi.textSecondary())
                }
            )
            val promptEdit = EditText(context).apply {
                setText(systemPromptValue)
                hint = BalgramLocale.tr(
                    "Оставьте пустым для общего промпта",
                    "Leave empty to use the default prompt"
                )
                setTextColor(BalgramSettingsUi.textPrimary())
                setHintTextColor(BalgramSettingsUi.textHint())
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f)
                background = null
                minLines = 2
                maxLines = 5
                gravity = Gravity.TOP or Gravity.START
                setPadding(0, AndroidUtilities.dp(6f), 0, AndroidUtilities.dp(4f))
            }
            sysPromptInput = promptEdit
            promptWrap.addView(
                promptEdit,
                LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT)
            )
            body.addView(promptWrap)
            body.addView(BalgramSettingsUi.createDivider(context))

            val displayTemp = if (tempPercentValue in 0..200) {
                tempPercentValue
            } else {
                BalgramConfig.getAiTemperaturePercent()
            }
            var tempValView: TextView? = null
            val (tempRow, createdVal) = BalgramSettingsUi.createSliderRow(
                context = context,
                title = BalgramLocale.tr("Температура", "Temperature"),
                valueText = formatTemp(displayTemp),
                min = 0,
                max = 200,
                current = displayTemp,
                accent = accent
            ) { pct ->
                val snapped = ((pct + 2) / 5) * 5
                tempPercentValue = snapped
                tempValView?.text = formatTemp(snapped)
            }
            tempValView = createdVal
            body.addView(tempRow)
        }
        BalgramSettingsUi.addCardWithEdges(container, advCard)

        // 4. Test result feedback
        if (testFeedbackText.isNotEmpty() || isTesting) {
            val statusColor = when (testFeedbackOk) {
                true -> BalgramSettingsUi.successColor()
                false -> BalgramSettingsUi.dangerColor()
                null -> BalgramSettingsUi.textSecondary()
            }
            val feedbackRow = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = PureDrawableFactory.createRoundedRect(
                    PureThemePalette.withAlpha(statusColor, if (BalgramSettingsUi.isDark()) 0x22 else 0x14),
                    14f
                )
                setPadding(
                    AndroidUtilities.dp(14f),
                    AndroidUtilities.dp(10f),
                    AndroidUtilities.dp(14f),
                    AndroidUtilities.dp(10f)
                )
            }
            if (isTesting) {
                feedbackRow.addView(
                    ProgressBar(context).apply {
                        indeterminateTintList = android.content.res.ColorStateList.valueOf(accent)
                    },
                    LinearLayout.LayoutParams(AndroidUtilities.dp(18f), AndroidUtilities.dp(18f)).apply {
                        rightMargin = AndroidUtilities.dp(10f)
                    }
                )
            }
            feedbackRow.addView(
                TextView(context).apply {
                    text = if (isTesting) {
                        BalgramLocale.tr("Проверка подключения…", "Testing connection…")
                    } else {
                        testFeedbackText
                    }
                    setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
                    setTextColor(if (isTesting) BalgramSettingsUi.textSecondary() else statusColor)
                },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            )
            container.addView(
                feedbackRow,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(m, AndroidUtilities.dp(14f), m, 0)
                }
            )
        }

        // 5. Two clear action buttons
        val buttonsCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        val testBtn = BalgramSettingsUi.createSecondaryButton(
            context = context,
            label = if (isTesting) {
                BalgramLocale.tr("Проверка…", "Testing…")
            } else {
                BalgramLocale.tr("Проверить подключение", "Test connection")
            },
            tintColor = accent
        ) {
            if (!isTesting) runConnectionTest(context)
        }.apply {
            minimumHeight = AndroidUtilities.dp(48f)
        }
        buttonsCol.addView(
            testBtn,
            LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT)
        )

        val saveBtn = BalgramSettingsUi.createPrimaryButton(
            context = context,
            label = BalgramLocale.tr("Сохранить", "Save"),
            enabled = !isTesting
        ) {
            saveAndClose(context)
        }
        buttonsCol.addView(
            saveBtn,
            LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0f, 10f, 0f, 0f)
        )

        container.addView(
            buttonsCol,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(m, AndroidUtilities.dp(18f), m, AndroidUtilities.dp(8f))
            }
        )
    }

    private fun applyPreset(context: Context, preset: AiServicePreset) {
        syncInputsToState()
        selectedPreset = preset
        providerType = preset.providerType
        baseUrlValue = preset.baseUrl
        modelValue = preset.defaultModel
        lastStatus = AiServiceProfile.STATUS_UNKNOWN
        testFeedbackText = ""
        testFeedbackOk = null
        rebuildUi(context)
    }

    private fun buildCurrentDraft(): AiServiceProfile {
        syncInputsToState()
        val effectiveProviderType = when {
            baseUrlValue.contains("generativelanguage.googleapis.com", ignoreCase = true) ->
                AiServiceProfile.PROVIDER_GEMINI
            selectedPreset == AiServicePreset.GEMINI -> AiServiceProfile.PROVIDER_GEMINI
            selectedPreset == AiServicePreset.OLLAMA_CUSTOM -> AiServiceProfile.PROVIDER_CUSTOM
            else -> providerType.ifBlank { AiServiceProfile.PROVIDER_OPENAI }
        }
        return AiServiceProfile(
            id = profileId,
            name = modelValue,
            model = modelValue,
            baseUrl = baseUrlValue,
            apiKey = apiKeyValue,
            providerType = effectiveProviderType,
            systemPrompt = systemPromptValue,
            temperaturePercent = tempPercentValue,
            reasoningEnabled = reasoningEnabledValue,
            lastStatus = lastStatus,
            lastLatencyMs = lastLatencyMs,
            lastError = lastError
        )
    }

    private fun runConnectionTest(context: Context) {
        val draft = buildCurrentDraft()
        activeTestHandle?.cancel()
        isTesting = true
        testFeedbackText = ""
        testFeedbackOk = null
        rebuildUi(context)

        val snapshot = BalgramAiClient.AiConfigSnapshot.fromProfile(draft)
        activeTestHandle = BalgramAiClient.testConnection(snapshot) { result ->
            isTesting = false
            result.onSuccess { res ->
                lastStatus = AiServiceProfile.STATUS_READY
                lastLatencyMs = res.latencyMs
                lastError = ""
                testFeedbackOk = true
                testFeedbackText = BalgramLocale.trFmt(
                    "ГОТОВО · %d мс · %s",
                    "READY · %d ms · %s",
                    res.latencyMs,
                    res.model
                )
                if (isEditMode) {
                    AiServiceManager.updateStatus(profileId, lastStatus, lastLatencyMs, "")
                }
            }.onFailure { err ->
                val reason = err.message?.trim().orEmpty()
                    .ifEmpty { BalgramLocale.tr("Ошибка подключения", "Connection failed") }
                lastStatus = AiServiceProfile.STATUS_ERROR
                lastLatencyMs = 0L
                lastError = reason
                testFeedbackOk = false
                testFeedbackText = reason
                if (isEditMode) {
                    AiServiceManager.updateStatus(profileId, lastStatus, 0L, reason)
                }
            }
            parentActivity?.let { rebuildUi(it) }
        }
    }

    private fun saveAndClose(context: Context) {
        val draft = buildCurrentDraft()
        if (draft.baseUrl.isBlank() ||
            (!draft.baseUrl.startsWith("http://") && !draft.baseUrl.startsWith("https://"))
        ) {
            Toast.makeText(
                context,
                BalgramLocale.tr(
                    "Укажите корректный Base URL (http:// или https://)",
                    "Enter a valid Base URL (http:// or https://)"
                ),
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        if (draft.model.isBlank()) {
            Toast.makeText(
                context,
                BalgramLocale.tr("Укажите название модели", "Enter a model name"),
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        AiServiceManager.upsertService(draft, makeActive = !isEditMode)
        if (!isEditMode) {
            BalgramConfig.setAiEnabled(true)
        }
        finishFragment()
    }

    private fun buildFieldBlock(
        context: Context,
        label: String,
        value: String,
        hint: String,
        inputType: Int,
        showDivider: Boolean,
        trailingAction: View? = null
    ): Pair<View, EditText> {
        val wrap = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        val inner = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                AndroidUtilities.dp(16f),
                AndroidUtilities.dp(10f),
                AndroidUtilities.dp(12f),
                AndroidUtilities.dp(10f)
            )
        }
        inner.addView(
            TextView(context).apply {
                text = label
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
                setTextColor(BalgramSettingsUi.textSecondary())
            }
        )
        val inputRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val edit = EditText(context).apply {
            setText(value)
            this.hint = hint
            this.inputType = inputType
            setTextColor(BalgramSettingsUi.textPrimary())
            setHintTextColor(BalgramSettingsUi.textHint())
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f)
            setSingleLine(true)
            background = null
            setPadding(0, AndroidUtilities.dp(4f), AndroidUtilities.dp(6f), AndroidUtilities.dp(2f))
            setSelection(text.length)
        }
        inputRow.addView(edit, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        if (trailingAction != null) {
            inputRow.addView(
                trailingAction,
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    leftMargin = AndroidUtilities.dp(6f)
                }
            )
        }
        inner.addView(inputRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        wrap.addView(inner)
        if (showDivider) {
            wrap.addView(BalgramSettingsUi.createDivider(context))
        }
        return wrap to edit
    }

    private fun buildInlineChip(
        context: Context,
        label: String,
        accent: Int,
        onClick: () -> Unit
    ): TextView {
        val bg = PureThemePalette.withAlpha(accent, if (BalgramSettingsUi.isDark()) 0x24 else 0x16)
        return TextView(context).apply {
            text = label
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
            typeface = AndroidUtilities.bold()
            setTextColor(accent)
            background = PureDrawableFactory.createRoundedRipple(bg, BalgramSettingsUi.selectorColor(), 12f)
            setPadding(
                AndroidUtilities.dp(10f),
                AndroidUtilities.dp(5f),
                AndroidUtilities.dp(10f),
                AndroidUtilities.dp(5f)
            )
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }
        }
    }

    private fun buildKeyVisibilityToggle(
        context: Context,
        visible: Boolean,
        accent: Int,
        onClick: (View) -> Unit
    ): TextView {
        val bg = PureThemePalette.withAlpha(
            BalgramSettingsUi.textPrimary(),
            if (BalgramSettingsUi.isDark()) 0x14 else 0x0A
        )
        return TextView(context).apply {
            text = if (visible) BalgramLocale.tr("Скрыть", "Hide") else BalgramLocale.tr("Показать", "Show")
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
            typeface = AndroidUtilities.bold()
            setTextColor(accent)
            background = PureDrawableFactory.createRoundedRipple(bg, BalgramSettingsUi.selectorColor(), 12f)
            setPadding(
                AndroidUtilities.dp(10f),
                AndroidUtilities.dp(5f),
                AndroidUtilities.dp(10f),
                AndroidUtilities.dp(5f)
            )
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick(this) }
        }
    }

    private fun formatTemp(percent: Int): String =
        String.format(Locale.US, "%.2f", percent / 100f)
}
