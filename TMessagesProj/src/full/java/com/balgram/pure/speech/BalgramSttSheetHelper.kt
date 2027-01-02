package com.balgram.pure.speech

import android.content.Context
import android.content.res.ColorStateList
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.balgram.pure.ai.BalgramAiSheetHelper
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.ui.common.BalgramSettingsUi
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.FileLoader
import org.telegram.messenger.MessageObject
import org.telegram.messenger.NotificationCenter
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.BottomSheet
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.LayoutHelper
import java.io.File

/**
 * BottomSheet UI helper for Stage 5.2 Speech-to-Text transcription of voice & round video messages.
 */
object BalgramSttSheetHelper {

    @JvmStatic
    fun isTranscribableMessage(msg: MessageObject?): Boolean {
        if (msg == null || msg.id <= 0 || msg.messageOwner == null) return false
        return (msg.isVoice || msg.isRoundVideo) && msg.document != null
    }

    /**
     * Handles voice/round-video transcribe button taps via balGram Pure's built-in STT
     * when STT is enabled — completely independent of Telegram Premium.
     */
    @JvmStatic
    fun tryHandleLocalTranscribe(messageObject: MessageObject?): Boolean {
        if (!BalgramConfig.isInitialized() || !BalgramConfig.isSttEnabled()) return false
        val msg = messageObject ?: return false
        if (!isTranscribableMessage(msg)) return false
        val fragment = org.telegram.ui.LaunchActivity.getLastFragment() ?: return false
        showTranscribeSheet(fragment, msg, null)
        return true
    }

    @JvmStatic
    fun showTranscribeSheet(
        fragment: BaseFragment?,
        messageObject: MessageObject?,
        onInsertText: ((String) -> Unit)? = null
    ) {
        val context = fragment?.parentActivity ?: return
        val msg = messageObject ?: return
        if (!isTranscribableMessage(msg)) {
            Toast.makeText(
                context,
                BalgramLocale.tr(
                    "Поддерживаются голосовые и видеосообщения",
                    "Only voice and video messages are supported"
                ),
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val account = msg.currentAccount
        val accent = BalgramSettingsUi.accentColor()
        val textPrimary = BalgramSettingsUi.textPrimary()
        val textSecondary = BalgramSettingsUi.textSecondary()
        val danger = BalgramSettingsUi.dangerColor()

        val sheet = BottomSheet(context, false)
        sheet.setBackgroundColor(BalgramSettingsUi.elevatedSurfaceColor())

        var activeHandle: BalgramSttManager.RequestHandle? = null
        var fileObserver: NotificationCenter.NotificationCenterDelegate? = null
        var transcribedText = ""
        var dismissed = false

        fun detachFileObserver() {
            val obs = fileObserver ?: return
            fileObserver = null
            try {
                val nc = NotificationCenter.getInstance(account)
                nc.removeObserver(obs, NotificationCenter.fileLoaded)
                nc.removeObserver(obs, NotificationCenter.fileLoadFailed)
            } catch (_: Throwable) {
            }
        }

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, AndroidUtilities.dp(6f), 0, AndroidUtilities.dp(14f))
        }

        val subtitleView = TextView(context).apply {
            text = if (BalgramConfig.getSttEngine() == BalgramConfig.SttEngine.GROQ) {
                "Groq · ${BalgramConfig.getSttGroqModel().id}"
            } else {
                BalgramLocale.tr("Локальный движок", "Local engine")
            }
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
            setTextColor(textSecondary)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }

        val headerRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(10f), AndroidUtilities.dp(12f), AndroidUtilities.dp(12f))
        }
        val iconRes = if (msg.isRoundVideo) R.drawable.msg_video else R.drawable.msg_voice_speaker
        headerRow.addView(
            BalgramSettingsUi.createIconBadge(context, iconRes, accent, 34f, 10f),
            LinearLayout.LayoutParams(AndroidUtilities.dp(34f), AndroidUtilities.dp(34f)).apply {
                rightMargin = AndroidUtilities.dp(12f)
            }
        )
        val titleCol = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        titleCol.addView(TextView(context).apply {
            text = BalgramLocale.tr("Расшифровка речи", "Speech transcription")
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16.5f)
            typeface = AndroidUtilities.bold()
            setTextColor(textPrimary)
            maxLines = 1
        })
        titleCol.addView(subtitleView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0f, 1f, 0f, 0f))
        headerRow.addView(titleCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val closeBtn = ImageView(context).apply {
            setImageResource(R.drawable.ic_close_white)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setColorFilter(textSecondary)
            setPadding(AndroidUtilities.dp(6f), AndroidUtilities.dp(6f), AndroidUtilities.dp(6f), AndroidUtilities.dp(6f))
            background = Theme.createSelectorDrawable(BalgramSettingsUi.selectorColor(), Theme.RIPPLE_MASK_CIRCLE_20DP)
            setOnClickListener { sheet.dismiss() }
        }
        headerRow.addView(closeBtn, LinearLayout.LayoutParams(AndroidUtilities.dp(34f), AndroidUtilities.dp(34f)))
        root.addView(headerRow)
        root.addView(BalgramSettingsUi.createDivider(context, 0f))

        val contentHost = FrameLayout(context).apply { minimumHeight = AndroidUtilities.dp(124f) }

        val loadingView = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(AndroidUtilities.dp(20f), AndroidUtilities.dp(30f), AndroidUtilities.dp(20f), AndroidUtilities.dp(30f))
            addView(ProgressBar(context).apply {
                indeterminateTintList = ColorStateList.valueOf(accent)
            }, LinearLayout.LayoutParams(AndroidUtilities.dp(24f), AndroidUtilities.dp(24f)).apply {
                rightMargin = AndroidUtilities.dp(12f)
            })
        }
        val loadingLabel = TextView(context).apply {
            text = BalgramLocale.tr("Распознаю речь…", "Transcribing…")
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f)
            setTextColor(textSecondary)
        }
        loadingView.addView(loadingLabel)

        val resultScroll = ScrollView(context).apply {
            isVerticalScrollBarEnabled = true
            visibility = View.GONE
        }
        val resultTextView = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f)
            setTextColor(textPrimary)
            setLineSpacing(AndroidUtilities.dpf2(2.5f), 1.0f)
            setTextIsSelectable(true)
            setPadding(AndroidUtilities.dp(18f), AndroidUtilities.dp(14f), AndroidUtilities.dp(18f), AndroidUtilities.dp(14f))
        }
        resultScroll.addView(resultTextView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT.toFloat()))

        contentHost.addView(loadingView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER))
        contentHost.addView(resultScroll, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT.toFloat()))

        val boundedContent = BalgramSettingsUi.createBoundedHeightContainer(context, contentHost, fraction = 0.48f)
        boundedContent.addView(contentHost, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT.toFloat()))
        root.addView(boundedContent, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        root.addView(BalgramSettingsUi.createDivider(context, 0f))

        // Action buttons: Копировать | Спросить AI
        val buttonsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(AndroidUtilities.dp(14f), AndroidUtilities.dp(10f), AndroidUtilities.dp(14f), AndroidUtilities.dp(2f))
        }
        val copyBtn = BalgramSettingsUi.createSecondaryButton(context, BalgramLocale.tr("Копировать", "Copy")) {
            if (transcribedText.isNotEmpty()) {
                AndroidUtilities.addToClipboard(transcribedText)
                Toast.makeText(
                    context,
                    BalgramLocale.tr("Расшифровка скопирована", "Transcript copied"),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
        val askAiBtn = BalgramSettingsUi.createSecondaryButton(context, BalgramLocale.tr("Спросить AI", "Ask AI"), accent) {
            if (transcribedText.isNotEmpty()) {
                val textCopy = transcribedText
                sheet.dismiss()
                if (!BalgramConfig.isAiEnabled()) {
                    Toast.makeText(
                        context,
                        BalgramLocale.tr(
                            "Включите AI-ассистент в настройках «AI и речь»",
                            "Enable AI Assistant in \"AI & Speech\" settings"
                        ),
                        Toast.LENGTH_SHORT
                    ).show()
                    return@createSecondaryButton
                }
                BalgramAiSheetHelper.showAiResultSheet(
                    context = context,
                    title = BalgramLocale.tr("Ответ AI по голосовому", "AI reply for voice message"),
                    subtitle = BalgramConfig.getAiModel(),
                    prompt = BalgramLocale.tr(
                        "Расшифровка голосового сообщения:\n\"\"\"\n$textCopy\n\"\"\"\n\nКратко перескажи суть и выдели ключевые пункты.",
                        "Voice message transcript:\n\"\"\"\n$textCopy\n\"\"\"\n\nBriefly summarize the main point and list key takeaways."
                    ),
                    onInsertText = onInsertText
                )
            }
        }
        buttonsRow.addView(copyBtn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
            rightMargin = AndroidUtilities.dp(6f)
        })
        buttonsRow.addView(askAiBtn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
            leftMargin = AndroidUtilities.dp(6f)
        })
        root.addView(buttonsRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        fun setButtonsEnabled(enabled: Boolean) {
            copyBtn.isEnabled = enabled
            copyBtn.alpha = if (enabled) 1f else 0.4f
            askAiBtn.isEnabled = enabled
            askAiBtn.alpha = if (enabled) 1f else 0.4f
        }

        fun showError(message: String) {
            if (dismissed) return
            loadingView.visibility = View.GONE
            resultScroll.visibility = View.VISIBLE
            subtitleView.text = BalgramLocale.tr("Ошибка расшифровки", "Transcription error")
            resultTextView.setTextColor(danger)
            resultTextView.text = message
            setButtonsEnabled(false)
        }

        fun runStt(file: File) {
            if (dismissed) return
            loadingView.visibility = View.VISIBLE
            resultScroll.visibility = View.GONE
            loadingLabel.text = BalgramLocale.tr("Распознаю речь…", "Transcribing…")
            activeHandle?.cancel()
            activeHandle = BalgramSttManager.transcribeFile(context, file) { result ->
                if (dismissed) return@transcribeFile
                loadingView.visibility = View.GONE
                resultScroll.visibility = View.VISIBLE
                result.onSuccess { res ->
                    transcribedText = res.text
                    subtitleView.text = "${res.engineLabel} · ${res.modelLabel} · ${res.latencyMs} ${BalgramLocale.tr("мс", "ms")}"
                    resultTextView.setTextColor(textPrimary)
                    resultTextView.text = res.text
                    setButtonsEnabled(true)
                }.onFailure { err ->
                    showError(err.message ?: BalgramLocale.tr("Не удалось распознать речь.", "Failed to transcribe speech."))
                }
            }
        }

        fun startPipeline() {
            setButtonsEnabled(false)
            val existing = FileLoader.getInstance(account).getPathToMessage(msg.messageOwner)
            if (existing != null && existing.exists() && existing.length() > 0L) {
                runStt(existing)
                return
            }
            val doc = msg.document
            if (doc == null) {
                showError(BalgramLocale.tr("Файл сообщения недоступен.", "Message file is unavailable."))
                return
            }
            loadingLabel.text = BalgramLocale.tr("Загружаю сообщение…", "Downloading message…")
            val expectedName = FileLoader.getAttachFileName(doc)
            val nc = NotificationCenter.getInstance(account)
            val observer = NotificationCenter.NotificationCenterDelegate { id, _, args ->
                if (dismissed || args.isEmpty() || expectedName != args[0]) return@NotificationCenterDelegate
                detachFileObserver()
                if (id == NotificationCenter.fileLoaded && args.size > 1 && args[1] is File) {
                    runStt(args[1] as File)
                } else {
                    showError(BalgramLocale.tr("Не удалось загрузить файл сообщения.", "Failed to download message file."))
                }
            }
            fileObserver = observer
            nc.addWeakObserver(observer, NotificationCenter.fileLoaded)
            nc.addWeakObserver(observer, NotificationCenter.fileLoadFailed)
            FileLoader.getInstance(account).loadFile(doc, msg, FileLoader.PRIORITY_HIGH, 0)
        }

        sheet.setOnDismissListener(Runnable {
            dismissed = true
            detachFileObserver()
            activeHandle?.cancel()
            activeHandle = null
        })
        sheet.setCustomView(root)
        sheet.show()
        startPipeline()
    }
}
