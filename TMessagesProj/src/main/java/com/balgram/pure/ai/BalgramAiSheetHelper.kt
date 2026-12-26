package com.balgram.pure.ai

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextUtils
import android.text.style.BackgroundColorSpan
import android.text.style.StyleSpan
import android.text.style.TypefaceSpan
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
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.ui.common.BalgramSettingsUi
import com.balgram.pure.ui.theme.PureDrawableFactory
import com.balgram.pure.ui.theme.PureThemePalette
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.LocaleController
import org.telegram.messenger.MessageObject
import org.telegram.messenger.MessagesController
import org.telegram.messenger.R
import org.telegram.messenger.UserObject
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.BottomSheet
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.LayoutHelper
import java.util.Date

/**
 * UI sheets & chat helpers for Stage 5.1 AI Assistant.
 * Keeps ChatActivity / ChatActivityEnterView hooks minimal (1–10 lines).
 */
object BalgramAiSheetHelper {

    private const val INLINE_PREFIX = ".ai "
    private const val MAX_TRANSCRIPT_CHARS = 12_000

    /**
     * Safely extracts text/caption from a message object (including grouped albums).
     */
    @JvmStatic
    fun getMessageText(
        messageObject: MessageObject?,
        groupedMessages: MessageObject.GroupedMessages? = null
    ): String {
        if (messageObject == null) return ""
        val fromTranslate = try {
            messageObject.getMessageTextToTranslate(groupedMessages, null)?.toString()
        } catch (_: Throwable) {
            null
        }
        val candidate = when {
            !fromTranslate.isNullOrBlank() -> fromTranslate
            !messageObject.messageText.isNullOrBlank() -> messageObject.messageText.toString()
            !messageObject.caption.isNullOrBlank() -> messageObject.caption.toString()
            else -> ""
        }
        return candidate.trim()
    }

    /**
     * Shows a quick BottomSheet action picker for a selected message:
     * Explain, Summarize, Translate, Custom prompt.
     */
    @JvmStatic
    fun showMessageActionSheet(
        fragment: BaseFragment?,
        messageObject: MessageObject?,
        groupedMessages: MessageObject.GroupedMessages?,
        onInsertText: (String) -> Unit
    ) {
        val context = fragment?.parentActivity ?: return
        val text = getMessageText(messageObject, groupedMessages)
        if (text.isEmpty()) {
            Toast.makeText(context, "В сообщении нет текста для анализа", Toast.LENGTH_SHORT).show()
            return
        }

        val sheet = BottomSheet(context, false)
        sheet.setBackgroundColor(BalgramSettingsUi.elevatedSurfaceColor())

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, AndroidUtilities.dp(6f), 0, AndroidUtilities.dp(14f))
        }

        root.addView(buildSheetHeader(context, "Спросить AI", text.take(90).replace('\n', ' ')) {
            sheet.dismiss()
        })
        root.addView(BalgramSettingsUi.createDivider(context, 0f))

        val actions = listOf(
            Triple("Объяснить", "Простыми словами разобрать смысл сообщения", R.drawable.msg_info) to {
                sheet.dismiss()
                showAiResultSheet(
                    context = context,
                    title = "Объяснение",
                    subtitle = BalgramConfig.getAiModel(),
                    prompt = "Объясни следующее сообщение простыми словами и по делу:\n\n\"\"\"\n$text\n\"\"\"",
                    onInsertText = onInsertText
                )
            },
            Triple("Пересказать кратко", "Выделить главное в нескольких пунктах", R.drawable.msg_list) to {
                sheet.dismiss()
                showAiResultSheet(
                    context = context,
                    title = "Краткий пересказ",
                    subtitle = BalgramConfig.getAiModel(),
                    prompt = "Кратко перескажи основную суть сообщения в 2–4 пунктах:\n\n\"\"\"\n$text\n\"\"\"",
                    onInsertText = onInsertText
                )
            },
            Triple("Перевести", "Автоматический перевод (RU ↔ EN)", R.drawable.msg_translate) to {
                sheet.dismiss()
                showAiResultSheet(
                    context = context,
                    title = "Перевод",
                    subtitle = BalgramConfig.getAiModel(),
                    prompt = "Переведи следующее сообщение на русский язык (если оно уже на русском — переведи на английский). Верни только готовый перевод без лишних комментариев:\n\n\"\"\"\n$text\n\"\"\"",
                    onInsertText = onInsertText
                )
            },
            Triple("Свой запрос", "Задать произвольный вопрос по сообщению", R.drawable.msg_edit) to {
                sheet.dismiss()
                promptCustomQuestion(context, text, onInsertText)
            }
        )

        actions.forEachIndexed { idx, (meta, action) ->
            val (title, subtitle, iconRes) = meta
            root.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = title,
                    subtitle = subtitle,
                    iconRes = iconRes,
                    iconTint = BalgramSettingsUi.accentColor(),
                    showChevron = true,
                    showDivider = idx < actions.lastIndex,
                    onClick = action
                )
            )
        }

        sheet.setCustomView(root)
        sheet.show()
    }

    private fun promptCustomQuestion(
        context: Context,
        messageText: String,
        onInsertText: (String) -> Unit
    ) {
        val input = EditText(context).apply {
            hint = "Например: сформулируй вежливый ответ"
            setTextColor(BalgramSettingsUi.textPrimary())
            setHintTextColor(BalgramSettingsUi.textHint())
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f)
            minLines = 2
            maxLines = 5
            gravity = Gravity.TOP or Gravity.START
            setBackgroundColor(Color.TRANSPARENT)
            setPadding(AndroidUtilities.dp(20f), AndroidUtilities.dp(12f), AndroidUtilities.dp(20f), AndroidUtilities.dp(8f))
        }
        AlertDialog.Builder(context)
            .setTitle("Свой запрос к AI")
            .setView(input)
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Отправить") { _, _ ->
                val q = input.text?.toString()?.trim().orEmpty()
                if (q.isEmpty()) return@setPositiveButton
                showAiResultSheet(
                    context = context,
                    title = "Ответ AI",
                    subtitle = q.take(60),
                    prompt = "Сообщение:\n\"\"\"\n$messageText\n\"\"\"\n\nЗадача пользователя: $q",
                    onInsertText = onInsertText
                )
            }
            .show()
    }

    /**
     * Collects the last 20–30 text messages from the current chat and summarizes them.
     */
    @JvmStatic
    fun showChatSummarySheet(
        fragment: BaseFragment?,
        messages: List<MessageObject>?,
        currentAccount: Int,
        chatTitle: String?,
        onInsertText: (String) -> Unit
    ) {
        val context = fragment?.parentActivity ?: return
        val transcript = collectRecentMessagesTranscript(messages, currentAccount, limit = 30)
        if (transcript.isEmpty()) {
            Toast.makeText(context, "Не найдено текстовых сообщений для пересказа", Toast.LENGTH_SHORT).show()
            return
        }
        val title = if (!chatTitle.isNullOrBlank()) "Пересказ: $chatTitle" else "Пересказ чата"
        val prompt = """
            Сделай краткую структурированную выжимку последних сообщений из переписки.
            Укажи главные темы, принятые решения, договорённости и открытые вопросы (если есть).
            Пиши лаконично на языке переписки.

            Переписка:
            $transcript
        """.trimIndent()

        showAiResultSheet(
            context = context,
            title = title,
            subtitle = BalgramConfig.getAiModel(),
            prompt = prompt,
            onInsertText = onInsertText
        )
    }

    /**
     * ChatActivity.messages holds newest messages at index 0.
     * Collects up to [limit] non-empty text messages and reverses them into chronological order.
     */
    @JvmStatic
    fun collectRecentMessagesTranscript(
        messages: List<MessageObject>?,
        currentAccount: Int,
        limit: Int = 30
    ): String {
        if (messages.isNullOrEmpty()) return ""
        val mc = MessagesController.getInstance(currentAccount)
        val collected = ArrayList<String>(limit)
        var totalChars = 0

        for (i in messages.indices) {
            if (collected.size >= limit) break
            val msg = messages[i] ?: continue
            if (msg.isDateObject || msg.messageOwner == null) continue
            if (msg.messageOwner.action != null) continue
            val text = getMessageText(msg, null)
            if (text.isEmpty()) continue

            val sender = resolveSenderName(mc, msg)
            val time = try {
                LocaleController.getInstance().formatterDay.format(Date(msg.messageOwner.date.toLong() * 1000L))
            } catch (_: Throwable) {
                ""
            }
            val trimmed = if (text.length > 600) text.take(600) + "…" else text
            val line = if (time.isNotEmpty()) "[$time] $sender: $trimmed" else "$sender: $trimmed"
            if (totalChars + line.length > MAX_TRANSCRIPT_CHARS && collected.isNotEmpty()) break
            collected.add(line)
            totalChars += line.length + 1
        }
        collected.reverse()
        return collected.joinToString("\n")
    }

    private fun resolveSenderName(mc: MessagesController, msg: MessageObject): String {
        val fromId = msg.messageOwner?.from_id
        if (fromId != null) {
            if (fromId.user_id != 0L) {
                val u = mc.getUser(fromId.user_id)
                if (u != null) return UserObject.getUserName(u).ifBlank { "Пользователь" }
            }
            if (fromId.channel_id != 0L) {
                val c = mc.getChat(fromId.channel_id)
                if (c != null) return c.title?.takeIf { it.isNotBlank() } ?: "Канал"
            }
            if (fromId.chat_id != 0L) {
                val c = mc.getChat(fromId.chat_id)
                if (c != null) return c.title?.takeIf { it.isNotBlank() } ?: "Чат"
            }
        }
        return if (msg.isOutOwner) "Я" else "Собеседник"
    }

    /**
     * Reusable BottomSheet displaying AI loading indicator, formatted response,
     * error state, and Copy / Insert / Retry buttons.
     */
    @JvmStatic
    @JvmOverloads
    fun showAiResultSheet(
        context: Context,
        title: String,
        subtitle: String? = null,
        prompt: String,
        systemPromptOverride: String? = null,
        onInsertText: ((String) -> Unit)? = null
    ) {
        val sheet = BottomSheet(context, false)
        sheet.setBackgroundColor(BalgramSettingsUi.elevatedSurfaceColor())

        val accent = BalgramSettingsUi.accentColor()
        val textPrimary = BalgramSettingsUi.textPrimary()
        val textSecondary = BalgramSettingsUi.textSecondary()
        val danger = BalgramSettingsUi.dangerColor()

        var activeHandle: BalgramAiClient.RequestHandle? = null
        var latestRawText = ""

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, AndroidUtilities.dp(6f), 0, AndroidUtilities.dp(14f))
        }

        val subtitleView = TextView(context).apply {
            text = subtitle ?: BalgramConfig.getAiModel()
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
            setTextColor(textSecondary)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }

        root.addView(buildSheetHeader(context, title, subtitleView) {
            activeHandle?.cancel()
            sheet.dismiss()
        })
        root.addView(BalgramSettingsUi.createDivider(context, 0f))

        // Content container (loading / error / formatted response)
        val contentHost = FrameLayout(context).apply {
            minimumHeight = AndroidUtilities.dp(130f)
        }

        val loadingView = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(AndroidUtilities.dp(20f), AndroidUtilities.dp(32f), AndroidUtilities.dp(20f), AndroidUtilities.dp(32f))
            addView(ProgressBar(context).apply {
                indeterminateTintList = ColorStateList.valueOf(accent)
            }, LinearLayout.LayoutParams(AndroidUtilities.dp(24f), AndroidUtilities.dp(24f)).apply {
                rightMargin = AndroidUtilities.dp(12f)
            })
            addView(TextView(context).apply {
                text = "Думаю…"
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f)
                setTextColor(textSecondary)
            })
        }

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

        val maxScrollHeight = (AndroidUtilities.displaySize.y * 0.52f).toInt().coerceAtLeast(AndroidUtilities.dp(180f))
        contentHost.addView(loadingView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER))
        contentHost.addView(resultScroll, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            // Bounded smoothly below via onMeasure wrapper
        })

        val boundedContent = object : FrameLayout(context) {
            override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
                val cappedH = MeasureSpec.makeMeasureSpec(maxScrollHeight, MeasureSpec.AT_MOST)
                super.onMeasure(widthMeasureSpec, cappedH)
            }
        }
        boundedContent.addView(contentHost, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT.toFloat()))
        root.addView(boundedContent, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        root.addView(BalgramSettingsUi.createDivider(context, 0f))

        // Action buttons: Копировать | Вставить в поле ввода | Повторить
        val buttonsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(AndroidUtilities.dp(14f), AndroidUtilities.dp(10f), AndroidUtilities.dp(14f), AndroidUtilities.dp(2f))
        }

        val copyBtn = BalgramSettingsUi.createSecondaryButton(context, "Копировать") {
            if (latestRawText.isNotEmpty()) {
                AndroidUtilities.addToClipboard(latestRawText)
                Toast.makeText(context, "Скопировано в буфер обмена", Toast.LENGTH_SHORT).show()
            }
        }
        val insertBtn = BalgramSettingsUi.createSecondaryButton(context, "Вставить") {
            if (latestRawText.isNotEmpty() && onInsertText != null) {
                onInsertText(latestRawText)
                sheet.dismiss()
            }
        }
        val retryBtn = BalgramSettingsUi.createSecondaryButton(context, "Повторить", textSecondary) {
            // rebound below
        }

        buttonsRow.addView(copyBtn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
            rightMargin = AndroidUtilities.dp(6f)
        })
        if (onInsertText != null) {
            buttonsRow.addView(insertBtn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                leftMargin = AndroidUtilities.dp(3f)
                rightMargin = AndroidUtilities.dp(3f)
            })
        }
        buttonsRow.addView(retryBtn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
            leftMargin = AndroidUtilities.dp(6f)
        })
        root.addView(buttonsRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        fun setButtonsEnabled(hasResult: Boolean) {
            copyBtn.isEnabled = hasResult
            copyBtn.alpha = if (hasResult) 1f else 0.4f
            insertBtn.isEnabled = hasResult
            insertBtn.alpha = if (hasResult) 1f else 0.4f
        }

        fun runRequest() {
            activeHandle?.cancel()
            latestRawText = ""
            setButtonsEnabled(false)
            loadingView.visibility = View.VISIBLE
            resultScroll.visibility = View.GONE
            subtitleView.text = "Запрос к ${BalgramConfig.getAiModel()}…"

            activeHandle = BalgramAiClient.sendPrompt(
                userPrompt = prompt,
                systemPromptOverride = systemPromptOverride
            ) { result ->
                loadingView.visibility = View.GONE
                resultScroll.visibility = View.VISIBLE
                result.onSuccess { aiRes ->
                    latestRawText = aiRes.text
                    subtitleView.text = "${aiRes.model} · ${aiRes.latencyMs} мс"
                    resultTextView.setTextColor(textPrimary)
                    resultTextView.text = formatSimpleMarkdown(aiRes.text, accent)
                    setButtonsEnabled(true)
                }.onFailure { err ->
                    latestRawText = ""
                    subtitleView.text = "Ошибка запроса"
                    resultTextView.setTextColor(danger)
                    resultTextView.text = err.message ?: "Не удалось получить ответ от AI."
                    setButtonsEnabled(false)
                }
            }
        }

        retryBtn.setOnClickListener { runRequest() }
        sheet.setOnDismissListener(Runnable { activeHandle?.cancel() })
        sheet.setCustomView(root)
        sheet.show()
        runRequest()
    }

    /**
     * Quick inline assistant in ChatActivityEnterView:
     * Typing `.ai <query>` and pressing Send intercepts the message, queries the AI API,
     * and replaces the input field text with the generated answer.
     */
    @JvmStatic
    fun tryHandleInlineAiPrefix(
        context: Context?,
        currentText: CharSequence?,
        onReplaceText: (CharSequence) -> Unit
    ): Boolean {
        if (context == null || !BalgramConfig.isAiEnabled()) return false
        val raw = currentText?.toString() ?: return false
        val trimmed = raw.trimStart()
        if (!trimmed.startsWith(INLINE_PREFIX, ignoreCase = true)) return false
        val query = trimmed.substring(INLINE_PREFIX.length).trim()
        if (query.isEmpty()) return false

        var handleRef: BalgramAiClient.RequestHandle? = null
        val progressDialog = AlertDialog(context, AlertDialog.ALERT_TYPE_SPINNER)
        progressDialog.setTitle("AI-ассистент")
        progressDialog.setMessage("Обрабатываю запрос…")
        progressDialog.setCanCancel(true)
        progressDialog.setOnCancelListener {
            handleRef?.cancel()
        }
        try {
            progressDialog.show()
        } catch (_: Throwable) {
        }

        handleRef = BalgramAiClient.sendPrompt(userPrompt = query) { result ->
            try {
                if (progressDialog.isShowing) progressDialog.dismiss()
            } catch (_: Throwable) {
            }
            result.onSuccess { aiRes ->
                onReplaceText(aiRes.text)
            }.onFailure { err ->
                Toast.makeText(
                    context,
                    err.message ?: "Ошибка AI-ассистента",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
        return true
    }

    private fun buildSheetHeader(
        context: Context,
        title: String,
        subtitle: String,
        onClose: () -> Unit
    ): LinearLayout {
        val subtitleView = TextView(context).apply {
            text = subtitle
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
            setTextColor(BalgramSettingsUi.textSecondary())
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        return buildSheetHeader(context, title, subtitleView, onClose)
    }

    private fun buildSheetHeader(
        context: Context,
        title: String,
        subtitleView: TextView,
        onClose: () -> Unit
    ): LinearLayout {
        val accent = BalgramSettingsUi.accentColor()
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(10f), AndroidUtilities.dp(12f), AndroidUtilities.dp(12f))
        }
        val badge = BalgramSettingsUi.createIconBadge(context, R.drawable.input_ai_star, accent, 34f, 10f)
        row.addView(badge, LinearLayout.LayoutParams(AndroidUtilities.dp(34f), AndroidUtilities.dp(34f)).apply {
            rightMargin = AndroidUtilities.dp(12f)
        })
        val col = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        col.addView(TextView(context).apply {
            text = title
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16.5f)
            typeface = AndroidUtilities.bold()
            setTextColor(BalgramSettingsUi.textPrimary())
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        })
        col.addView(subtitleView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0f, 1f, 0f, 0f))
        row.addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val closeBtn = ImageView(context).apply {
            setImageResource(R.drawable.ic_close_white)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setColorFilter(BalgramSettingsUi.textSecondary())
            setPadding(AndroidUtilities.dp(6f), AndroidUtilities.dp(6f), AndroidUtilities.dp(6f), AndroidUtilities.dp(6f))
            background = Theme.createSelectorDrawable(BalgramSettingsUi.selectorColor(), Theme.RIPPLE_MASK_CIRCLE_20DP)
            setOnClickListener { onClose() }
        }
        row.addView(closeBtn, LinearLayout.LayoutParams(AndroidUtilities.dp(34f), AndroidUtilities.dp(34f)))
        return row
    }

    /**
     * Lightweight offline markdown formatter for AI answers:
     * headings (# ), bullet lists (- / * ), **bold**, *italic*, and `inline code`.
     */
    internal fun formatSimpleMarkdown(raw: String, accentColor: Int): CharSequence {
        val codeBg = PureThemePalette.withAlpha(accentColor, if (BalgramSettingsUi.isDark()) 0x26 else 0x16)
        val lines = raw.replace("\r\n", "\n").split('\n')
        val out = SpannableStringBuilder()

        lines.forEachIndexed { lineIdx, originalLine ->
            if (lineIdx > 0) out.append('\n')
            var line = originalLine
            var isHeading = false
            when {
                line.startsWith("### ") -> {
                    line = line.removePrefix("### ")
                    isHeading = true
                }
                line.startsWith("## ") -> {
                    line = line.removePrefix("## ")
                    isHeading = true
                }
                line.startsWith("# ") -> {
                    line = line.removePrefix("# ")
                    isHeading = true
                }
                line.startsWith("- ") -> line = "• " + line.removePrefix("- ")
                line.startsWith("* ") -> line = "• " + line.removePrefix("* ")
            }

            val lineStart = out.length
            appendInlineFormatted(out, line, codeBg)
            if (isHeading && out.length > lineStart) {
                out.setSpan(StyleSpan(Typeface.BOLD), lineStart, out.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
        return out
    }

    private fun appendInlineFormatted(target: SpannableStringBuilder, text: String, codeBg: Int) {
        var i = 0
        while (i < text.length) {
            when {
                text.startsWith("**", i) -> {
                    val end = text.indexOf("**", i + 2)
                    if (end > i + 2) {
                        val s = target.length
                        target.append(text, i + 2, end)
                        target.setSpan(StyleSpan(Typeface.BOLD), s, target.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        i = end + 2
                    } else {
                        target.append(text[i++])
                    }
                }
                text[i] == '`' -> {
                    val end = text.indexOf('`', i + 1)
                    if (end > i + 1) {
                        val s = target.length
                        target.append(text, i + 1, end)
                        target.setSpan(TypefaceSpan("monospace"), s, target.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        target.setSpan(BackgroundColorSpan(codeBg), s, target.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        i = end + 1
                    } else {
                        target.append(text[i++])
                    }
                }
                text[i] == '*' && i + 1 < text.length && text[i + 1] != ' ' -> {
                    val end = text.indexOf('*', i + 1)
                    if (end > i + 1) {
                        val s = target.length
                        target.append(text, i + 1, end)
                        target.setSpan(StyleSpan(Typeface.ITALIC), s, target.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                        i = end + 1
                    } else {
                        target.append(text[i++])
                    }
                }
                else -> target.append(text[i++])
            }
        }
    }
}
