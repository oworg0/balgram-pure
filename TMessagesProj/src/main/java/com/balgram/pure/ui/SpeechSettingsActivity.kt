package com.balgram.pure.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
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
import android.widget.Toast
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.config.BalgramConfig.SttEngine
import com.balgram.pure.config.BalgramConfig.SttGroqModel
import com.balgram.pure.config.BalgramConfig.SttLanguage
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.speech.BalgramSttManager
import com.balgram.pure.speech.BalgramTtsManager
import com.balgram.pure.ui.common.BalgramSettingsUi
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.Components.LayoutHelper

/**
 * Stage 5.2 settings screen: "Речь (STT и TTS)".
 * Strictly follows BalgramSettingsUi rules: clean cards, uniform 16dp alignment,
 * zero icons inside sub-controls, dependent sections locked with setSectionEnabled.
 */
class SpeechSettingsActivity : BaseFragment(), BalgramTtsManager.StateListener {

    companion object {
        private const val REQUEST_PICK_WHISPER_MODEL = 9412
    }

    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null
    private var cachedVoices: List<BalgramTtsManager.VoiceOption> = emptyList()
    private var isImportingModel = false
    private var isSpeakingSample = false

    override fun onFragmentCreate(): Boolean {
        BalgramTtsManager.addListener(this)
        return super.onFragmentCreate()
    }

    override fun onFragmentDestroy() {
        BalgramTtsManager.removeListener(this)
        if (BalgramTtsManager.isSpeakingMessage("__tts_sample__")) {
            BalgramTtsManager.stop()
        }
        super.onFragmentDestroy()
    }

    override fun onPause() {
        super.onPause()
        if (BalgramTtsManager.isSpeakingMessage("__tts_sample__")) {
            BalgramTtsManager.stop()
        }
    }

    override fun onResume() {
        super.onResume()
        parentActivity?.let { ctx ->
            loadVoicesIfNeeded(ctx)
            rebuildUi(ctx)
        }
    }

    override fun onTtsStateChanged(isSpeaking: Boolean, messageKey: String?) {
        val sampleNow = isSpeaking && messageKey == "__tts_sample__"
        if (sampleNow != isSpeakingSample) {
            isSpeakingSample = sampleNow
            parentActivity?.let { rebuildUi(it) }
        }
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle(BalgramLocale.tr("Речь (STT и TTS)", "Speech (STT & TTS)"))
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                if (id == -1) finishFragment()
            }
        })

        val (scroll, content) = BalgramSettingsUi.createScrollRoot(context, actionBar, bottomExtraDp = 32)
        rootScroll = scroll
        contentLayout = content
        fragmentView = scroll

        loadVoicesIfNeeded(context)
        rebuildUi(context)
        return scroll
    }

    private fun loadVoicesIfNeeded(context: Context) {
        if (cachedVoices.isNotEmpty()) return
        BalgramTtsManager.loadAvailableVoices(context) { voices ->
            cachedVoices = voices
            parentActivity?.let {
                if (contentLayout != null && BalgramConfig.getTtsVoiceName().isNotEmpty()) {
                    rebuildUi(it)
                }
            }
        }
    }

    override fun onActivityResultFragment(requestCode: Int, resultCode: Int, data: Intent?) {
        if (requestCode == REQUEST_PICK_WHISPER_MODEL && resultCode == Activity.RESULT_OK) {
            val uri = data?.data ?: return
            val ctx = parentActivity ?: return
            isImportingModel = true
            rebuildUi(ctx)
            BalgramSttManager.importLocalModel(ctx, uri) { result ->
                isImportingModel = false
                result.onSuccess { (name, sizeBytes) ->
                    Toast.makeText(
                        ctx,
                        BalgramLocale.tr(
                            "Модель загружена: $name (${BalgramSttManager.formatSizeMb(sizeBytes)})",
                            "Model loaded: $name (${BalgramSttManager.formatSizeMb(sizeBytes)})"
                        ),
                        Toast.LENGTH_LONG
                    ).show()
                }.onFailure { err ->
                    Toast.makeText(
                        ctx,
                        err.message ?: BalgramLocale.tr("Не удалось импортировать модель", "Failed to import model"),
                        Toast.LENGTH_LONG
                    ).show()
                }
                parentActivity?.let { rebuildUi(it) }
            }
        }
    }

    private fun rebuildUi(context: Context) {
        actionBar.setTitle(BalgramLocale.tr("Речь (STT и TTS)", "Speech (STT & TTS)"))
        val container = contentLayout ?: return
        container.removeAllViews()
        BalgramSettingsUi.refreshScaffold(rootScroll, actionBar)

        val accent = BalgramSettingsUi.accentColor()
        val textSecondary = BalgramSettingsUi.textSecondary()

        container.addView(
            BalgramSettingsUi.createHintText(
                context,
                BalgramLocale.tr(
                    "Расшифровка голосовых/кружков и озвучка текста (отдельно от системной диктовки Telegram).",
                    "Voice/video message transcription and text-to-speech (separate from Telegram's built-in dictation)."
                ),
                topDp = 8f,
                bottomDp = 0f
            )
        )

        // 1. Распознавание речи (STT)
        val sttEnabled = BalgramConfig.isSttEnabled()
        val sttEngine = BalgramConfig.getSttEngine()
        val sttDependent = ArrayList<View>()

        container.addView(
            BalgramSettingsUi.createSectionHeader(
                context,
                BalgramLocale.tr("Распознавание речи (STT)", "Speech-to-Text (STT)"),
                topDp = 10f
            )
        )
        val sttMainCard = BalgramSettingsUi.createCard(context)
        sttMainCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Распознавание речи (STT)", "Speech-to-Text (STT)"),
                subtitle = BalgramLocale.tr(
                    "Пункт «Расшифровать (STT)» для голосовых и кружков",
                    "\"Transcribe (STT)\" action for voice and video messages"
                ),
                checked = sttEnabled,
                showDivider = false
            ) { on ->
                BalgramConfig.setSttEnabled(on)
                sttDependent.forEach { BalgramSettingsUi.setSectionEnabled(it, on) }
            }
        )
        BalgramSettingsUi.addCardWithEdges(container, sttMainCard)

        val sttSettingsCard = BalgramSettingsUi.createCard(context)
        SttEngine.values().forEach { eng ->
            sttSettingsCard.addView(
                BalgramSettingsUi.createRadioRow(
                    context = context,
                    title = eng.title,
                    subtitle = eng.subtitle,
                    selected = eng == sttEngine,
                    accent = accent,
                    showDivider = true
                ) {
                    if (BalgramConfig.getSttEngine() != eng) {
                        BalgramConfig.setSttEngine(eng)
                        rebuildUi(context)
                    }
                }
            )
        }

        if (sttEngine == SttEngine.GROQ) {
            val ownKey = BalgramConfig.getSttGroqApiKey()
            val reusingAi = BalgramSttManager.isReusingAiKey()
            val keyValue = when {
                ownKey.isNotEmpty() -> maskApiKey(ownKey)
                reusingAi -> BalgramLocale.tr("Из AI-настроек", "From AI settings")
                else -> BalgramLocale.tr("Не задан", "Not set")
            }
            sttSettingsCard.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = BalgramLocale.tr("API-ключ Groq", "Groq API key"),
                    subtitle = if (reusingAi) {
                        BalgramLocale.tr(
                            "Переиспользуется ключ из раздела «AI-ассистент»",
                            "Reusing key from AI Assistant"
                        )
                    } else {
                        "api.groq.com/openai/v1/audio/transcriptions"
                    },
                    value = keyValue,
                    valueColor = if (ownKey.isNotEmpty() || reusingAi) accent else textSecondary,
                    showDivider = true
                ) { showGroqKeyDialog(context, ownKey) }
            )

            val curModel = BalgramConfig.getSttGroqModel()
            sttSettingsCard.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = BalgramLocale.tr("Модель Whisper", "Whisper model"),
                    value = curModel.title,
                    valueColor = accent,
                    showDivider = true
                ) {
                    val models = SttGroqModel.values()
                    val labels = models.map { it.title }.toTypedArray()
                    BalgramSettingsUi.showSingleChoiceDialog(
                        context,
                        BalgramLocale.tr("Модель Groq Whisper", "Groq Whisper model"),
                        labels,
                        models.indexOf(curModel)
                    ) { which ->
                        BalgramConfig.setSttGroqModel(models[which])
                        rebuildUi(context)
                    }
                }
            )

            val curLang = BalgramConfig.getSttLanguage()
            val langRow = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(11f), AndroidUtilities.dp(16f), AndroidUtilities.dp(13f))
            }
            langRow.addView(
                BalgramSettingsUi.createBodyText(
                    context,
                    BalgramLocale.tr("Язык распознавания", "Recognition language"),
                    14f,
                    textSecondary
                )
            )
            val chips = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            SttLanguage.values().forEachIndexed { idx, lang ->
                chips.addView(
                    BalgramSettingsUi.createQuickChip(
                        context = context,
                        label = lang.title,
                        active = curLang == lang,
                        activeAccent = accent
                    ) {
                        BalgramConfig.setSttLanguage(lang)
                        rebuildUi(context)
                    },
                    LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                        if (idx > 0) leftMargin = AndroidUtilities.dp(8f)
                    }
                )
            }
            langRow.addView(chips, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0f, 8f, 0f, 0f))
            sttSettingsCard.addView(langRow)
        } else {
            val loaded = BalgramSttManager.isLocalModelLoaded()
            val sysAvailable = BalgramSttManager.isSystemSpeechRecognizerAvailable(context)
            val modelName = BalgramConfig.getSttLocalModelName().ifBlank { "whisper-model.bin" }
            val modelSize = BalgramSttManager.formatSizeMb(BalgramSttManager.getLocalModelSizeBytes())

            sttSettingsCard.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = if (loaded) {
                        BalgramLocale.tr("Модель загружена", "Model loaded")
                    } else {
                        BalgramLocale.tr("Модель не загружена", "Model not loaded")
                    },
                    subtitle = if (loaded) {
                        "$modelName · $modelSize"
                    } else {
                        BalgramLocale.tr(
                            "Выберите локальный .bin файл модели Whisper",
                            "Select a local Whisper .bin model file"
                        )
                    },
                    value = if (loaded) {
                        BalgramLocale.tr("Готова", "Ready")
                    } else {
                        BalgramLocale.tr("Нет файла", "No file")
                    },
                    valueColor = if (loaded) BalgramSettingsUi.successColor() else BalgramSettingsUi.warningColor(),
                    showChevron = false,
                    showDivider = true
                )
            )
            sttSettingsCard.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = BalgramLocale.tr("Системный SpeechRecognizer", "System SpeechRecognizer"),
                    subtitle = BalgramLocale.tr(
                        "Встроенная служба распознавания речи Android",
                        "Built-in Android speech recognition service"
                    ),
                    value = if (sysAvailable) {
                        BalgramLocale.tr("Доступен", "Available")
                    } else {
                        BalgramLocale.tr("Нет", "No")
                    },
                    valueColor = if (sysAvailable) BalgramSettingsUi.successColor() else textSecondary,
                    showChevron = false,
                    showDivider = true
                )
            )

            val btnsWrap = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(AndroidUtilities.dp(14f), AndroidUtilities.dp(12f), AndroidUtilities.dp(14f), AndroidUtilities.dp(12f))
            }
            btnsWrap.addView(
                BalgramSettingsUi.createPrimaryButton(
                    context = context,
                    label = if (isImportingModel) {
                        BalgramLocale.tr("Импорт…", "Importing…")
                    } else {
                        BalgramLocale.tr("Импортировать .bin", "Import .bin")
                    },
                    loading = isImportingModel,
                    enabled = !isImportingModel
                ) { launchModelPicker() },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    if (loaded) rightMargin = AndroidUtilities.dp(8f)
                }
            )
            if (loaded) {
                btnsWrap.addView(
                    BalgramSettingsUi.createSecondaryButton(
                        context = context,
                        label = BalgramLocale.tr("Удалить", "Delete"),
                        tintColor = BalgramSettingsUi.dangerColor()
                    ) {
                        BalgramSttManager.deleteLocalModel(context)
                        Toast.makeText(
                            context,
                            BalgramLocale.tr("Локальная модель удалена", "Local model deleted"),
                            Toast.LENGTH_SHORT
                        ).show()
                        rebuildUi(context)
                    },
                    LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                )
            }
            sttSettingsCard.addView(btnsWrap)
        }

        BalgramSettingsUi.addCardWithEdges(container, sttSettingsCard, topDp = 10f)
        sttDependent.add(sttSettingsCard)
        sttDependent.forEach { BalgramSettingsUi.setSectionEnabled(it, sttEnabled) }

        container.addView(
            BalgramSettingsUi.createHintText(
                context,
                if (sttEngine == SttEngine.LOCAL) {
                    BalgramLocale.tr(
                        "Локальные веса не вшиваются в APK: файл .bin хранится во внутреннем хранилище приложения. Для мгновенной расшифровки файлов используйте Groq Whisper API.",
                        "Local weights are not bundled in the APK: the .bin file is stored in internal app storage. Use Groq Whisper API for instant file transcription."
                    )
                } else {
                    BalgramLocale.tr(
                        "Голосовые (.ogg/.opus) и кружки отправляются напрямую на Groq Whisper API при нажатии «Расшифровать (STT)».",
                        "Voice (.ogg/.opus) and video messages are sent directly to Groq Whisper API when you tap \"Transcribe (STT)\"."
                    )
                },
                topDp = 6f,
                bottomDp = 4f
            )
        )

        // 2. Локальная озвучка (TTS)
        val ttsEnabled = BalgramConfig.isTtsEnabled()
        val ttsDependent = ArrayList<View>()

        container.addView(
            BalgramSettingsUi.createSectionHeader(
                context,
                BalgramLocale.tr("Локальная озвучка (TTS)", "Local Text-to-Speech (TTS)"),
                topDp = 14f
            )
        )
        val ttsMainCard = BalgramSettingsUi.createCard(context)
        ttsMainCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Локальная озвучка (TTS)", "Local Text-to-Speech (TTS)"),
                subtitle = BalgramLocale.tr(
                    "Пункт «Озвучить» в меню текстовых сообщений",
                    "\"Speak\" action in text message menu"
                ),
                checked = ttsEnabled,
                showDivider = false
            ) { on ->
                BalgramConfig.setTtsEnabled(on)
                if (!on) BalgramTtsManager.stop()
                ttsDependent.forEach { BalgramSettingsUi.setSectionEnabled(it, on) }
            }
        )
        BalgramSettingsUi.addCardWithEdges(container, ttsMainCard)

        val ttsCard = BalgramSettingsUi.createCard(context)

        val selectedVoiceName = BalgramConfig.getTtsVoiceName()
        val voiceLabel = if (selectedVoiceName.isEmpty()) {
            BalgramLocale.tr("Системный по умолчанию", "System default")
        } else {
            cachedVoices.firstOrNull { it.voiceName == selectedVoiceName }?.displayTitle
                ?: selectedVoiceName.takeLast(20)
        }
        ttsCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Голос и язык", "Voice & language"),
                subtitle = voiceLabel,
                showDivider = true
            ) { showVoicePickerDialog(context) }
        )

        val ratePct = BalgramConfig.getTtsSpeechRatePercent()
        var rateValTv: TextView? = null
        val (rateRow, createdRateTv) = BalgramSettingsUi.createSliderRow(
            context = context,
            title = BalgramLocale.tr("Скорость речи", "Speech rate"),
            valueText = formatMultiplier(ratePct),
            min = 50,
            max = 200,
            current = ratePct,
            accent = accent
        ) { pct ->
            val snapped = ((pct + 2) / 5) * 5
            BalgramConfig.setTtsSpeechRatePercent(snapped)
            rateValTv?.text = formatMultiplier(snapped)
        }
        rateValTv = createdRateTv
        ttsCard.addView(rateRow)
        ttsCard.addView(BalgramSettingsUi.createDivider(context, 16f))

        val pitchPct = BalgramConfig.getTtsPitchPercent()
        var pitchValTv: TextView? = null
        val (pitchRow, createdPitchTv) = BalgramSettingsUi.createSliderRow(
            context = context,
            title = BalgramLocale.tr("Тон голоса", "Voice pitch"),
            valueText = formatMultiplier(pitchPct),
            min = 50,
            max = 150,
            current = pitchPct,
            accent = accent
        ) { pct ->
            val snapped = ((pct + 2) / 5) * 5
            BalgramConfig.setTtsPitchPercent(snapped)
            pitchValTv?.text = formatMultiplier(snapped)
        }
        pitchValTv = createdPitchTv
        ttsCard.addView(pitchRow)
        ttsCard.addView(BalgramSettingsUi.createDivider(context, 16f))

        val testBtnWrap = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(AndroidUtilities.dp(14f), AndroidUtilities.dp(12f), AndroidUtilities.dp(14f), AndroidUtilities.dp(12f))
        }
        val testVoiceBtn = BalgramSettingsUi.createPrimaryButton(
            context = context,
            label = if (isSpeakingSample) {
                BalgramLocale.tr("Остановить проверку", "Stop test")
            } else {
                BalgramLocale.tr("Проверить голос", "Test voice")
            },
            bgColor = if (isSpeakingSample) BalgramSettingsUi.dangerColor() else accent,
            fgColor = if (isSpeakingSample) 0xFFFFFFFF.toInt() else BalgramSettingsUi.onAccentColor(accent)
        ) {
            if (isSpeakingSample) {
                BalgramTtsManager.stop()
            } else {
                BalgramTtsManager.speakSample(context) { err ->
                    Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                }
            }
        }
        testBtnWrap.addView(testVoiceBtn, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        ttsCard.addView(testBtnWrap)

        BalgramSettingsUi.addCardWithEdges(container, ttsCard, topDp = 10f)
        ttsDependent.add(ttsCard)
        ttsDependent.forEach { BalgramSettingsUi.setSectionEnabled(it, ttsEnabled) }

        container.addView(
            BalgramSettingsUi.createHintText(
                context,
                BalgramLocale.tr(
                    "Озвучка работает полностью локально через встроенный Android TextToSpeech и останавливается при выходе из чата.",
                    "Speech synthesis runs completely locally via Android TextToSpeech and stops when you leave the chat."
                ),
                topDp = 8f,
                bottomDp = 8f
            )
        )
    }

    private fun showVoicePickerDialog(context: Context) {
        BalgramTtsManager.loadAvailableVoices(context) { voices ->
            cachedVoices = voices
            val currentName = BalgramConfig.getTtsVoiceName()
            val items = ArrayList<String>(voices.size + 1).apply {
                add(BalgramLocale.tr("Системный по умолчанию", "System default"))
                voices.forEach { add(it.displayTitle) }
            }
            val selectedIdx = if (currentName.isEmpty()) 0 else {
                val found = voices.indexOfFirst { it.voiceName == currentName }
                if (found >= 0) found + 1 else 0
            }
            BalgramSettingsUi.showSingleChoiceDialog(
                context,
                BalgramLocale.tr("Голос и язык TTS", "TTS voice & language"),
                items.toTypedArray(),
                selectedIdx
            ) { which ->
                if (which == 0) {
                    BalgramConfig.setTtsVoiceName("")
                } else {
                    BalgramConfig.setTtsVoiceName(voices[which - 1].voiceName)
                }
                rebuildUi(context)
            }
        }
    }

    private fun launchModelPicker() {
        try {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivityForResult(intent, REQUEST_PICK_WHISPER_MODEL)
        } catch (_: Throwable) {
            parentActivity?.let {
                Toast.makeText(
                    it,
                    BalgramLocale.tr("Не удалось открыть выбор файла", "Failed to open file picker"),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun showGroqKeyDialog(context: Context, currentKey: String) {
        val wrap = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(AndroidUtilities.dp(20f), AndroidUtilities.dp(10f), AndroidUtilities.dp(20f), AndroidUtilities.dp(4f))
        }
        val input = EditText(context).apply {
            setText(currentKey)
            hint = "gsk_…"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            setTextColor(BalgramSettingsUi.textPrimary())
            setHintTextColor(BalgramSettingsUi.textHint())
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f)
            setSingleLine(true)
            setSelection(text.length)
        }
        val showToggle = CheckBox(context).apply {
            text = BalgramLocale.tr("Показать ключ", "Show key")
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
            .setTitle(BalgramLocale.tr("API-ключ Groq", "Groq API key"))
            .setMessage(
                BalgramLocale.tr(
                    "Оставьте пустым, чтобы переиспользовать ключ из «AI-ассистент».",
                    "Leave blank to reuse the key from AI Assistant."
                )
            )
            .setView(wrap)
            .setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
            .setNeutralButton(BalgramLocale.tr("Очистить", "Clear")) { _, _ ->
                BalgramConfig.setSttGroqApiKey("")
                rebuildUi(context)
            }
            .setPositiveButton(BalgramLocale.tr("Сохранить", "Save")) { _, _ ->
                BalgramConfig.setSttGroqApiKey(input.text?.toString()?.trim().orEmpty())
                rebuildUi(context)
            }
            .show()
    }

    private fun maskApiKey(key: String): String {
        val t = key.trim()
        if (t.isEmpty()) return BalgramLocale.tr("Не задан", "Not set")
        if (t.length <= 8) return "••••••••"
        return "${t.take(4)}••••${t.takeLast(4)}"
    }

    private fun formatMultiplier(percent: Int): String =
        String.format("%.2f×", percent / 100f).replace(".00×", ".0×").replace(Regex("(\\d)0×$"), "$1×")
}
