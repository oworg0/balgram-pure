package com.balgram.pure.ui.fonts

import android.content.Context
import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.TextPaint
import android.text.style.ForegroundColorSpan
import android.text.style.MetricAffectingSpan
import android.text.style.UnderlineSpan
import android.util.TypedValue
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.ui.theme.PureDrawableFactory
import com.balgram.pure.ui.theme.PureThemeManager
import com.balgram.pure.ui.theme.PureUiStyleHelper
import org.telegram.messenger.AndroidUtilities
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.LayoutHelper

/**
 * Live chat preview block showing incoming & outgoing bubbles with bold, italic,
 * link, Cyrillic pangram, and digits. Updates immediately when font/theme changes.
 */
class FontPreviewCardView(
    context: Context,
    private val compact: Boolean = false,
    private val neutralMessages: Boolean = false
) : FrameLayout(context) {

    private val cardContainer: LinearLayout
    private val datePill: TextView
    private val inBubble: LinearLayout
    private val inTextView: TextView
    private val inTimeView: TextView
    private val outBubble: LinearLayout
    private val outTextView: TextView
    private val outTimeView: TextView

    private class CustomTypefaceSpan(private val typeface: Typeface) : MetricAffectingSpan() {
        override fun updateDrawState(ds: TextPaint) {
            ds.typeface = typeface
        }

        override fun updateMeasureState(paint: TextPaint) {
            paint.typeface = typeface
        }
    }

    init {
        val hPad = if (compact) 12 else 16
        val vPad = if (compact) 10 else 14
        setPadding(
            AndroidUtilities.dp(hPad.toFloat()),
            AndroidUtilities.dp(vPad.toFloat()),
            AndroidUtilities.dp(hPad.toFloat()),
            AndroidUtilities.dp(vPad.toFloat())
        )

        cardContainer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                AndroidUtilities.dp(12f),
                AndroidUtilities.dp(if (compact) 10f else 14f),
                AndroidUtilities.dp(12f),
                AndroidUtilities.dp(if (compact) 10f else 14f)
            )
        }
        addView(cardContainer, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT.toFloat()))

        datePill = TextView(context).apply {
            text = BalgramLocale.tr("Сегодня", "Today")
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f)
            gravity = Gravity.CENTER
            setPadding(
                AndroidUtilities.dp(10f),
                AndroidUtilities.dp(3f),
                AndroidUtilities.dp(10f),
                AndroidUtilities.dp(3f)
            )
        }
        val dateLp = LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL)
        dateLp.bottomMargin = AndroidUtilities.dp(if (compact) 8f else 10f)
        cardContainer.addView(datePill, dateLp)

        // Incoming bubble
        inBubble = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                AndroidUtilities.dp(12f),
                AndroidUtilities.dp(8f),
                AndroidUtilities.dp(12f),
                AndroidUtilities.dp(6f)
            )
        }
        inTextView = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, if (compact) 13.5f else 14.5f)
            setLineSpacing(AndroidUtilities.dpf2(2f), 1.0f)
        }
        inTimeView = TextView(context).apply {
            text = "12:34"
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 10.5f)
            gravity = Gravity.END
        }
        inBubble.addView(inTextView, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT))
        val inTimeLp = LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.END)
        inTimeLp.topMargin = AndroidUtilities.dp(2f)
        inBubble.addView(inTimeView, inTimeLp)

        val inLp = LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.START)
        inLp.rightMargin = AndroidUtilities.dp(42f)
        inLp.bottomMargin = AndroidUtilities.dp(if (compact) 7f else 9f)
        cardContainer.addView(inBubble, inLp)

        // Outgoing bubble
        outBubble = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                AndroidUtilities.dp(12f),
                AndroidUtilities.dp(8f),
                AndroidUtilities.dp(12f),
                AndroidUtilities.dp(6f)
            )
        }
        outTextView = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, if (compact) 13.5f else 14.5f)
            setLineSpacing(AndroidUtilities.dpf2(2f), 1.0f)
        }
        outTimeView = TextView(context).apply {
            text = "12:35 ✓✓"
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 10.5f)
            gravity = Gravity.END
        }
        outBubble.addView(outTextView, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT))
        val outTimeLp = LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.END)
        outTimeLp.topMargin = AndroidUtilities.dp(2f)
        outBubble.addView(outTimeView, outTimeLp)

        val outLp = LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.END)
        outLp.leftMargin = AndroidUtilities.dp(42f)
        cardContainer.addView(outBubble, outLp)

        updateColorsAndFont(BalgramConfig.getFontMode(), BalgramConfig.getCustomFontFamily())
    }

    fun updateColorsAndFont(fontMode: String, familyId: String) {
        val palette = PureThemeManager.getActivePalette()
        val style = PureUiStyleHelper.getDesignStyle()
        val cardRadius = when (style) {
            BalgramConfig.DesignStyle.OLD_CLASSIC -> 4f
            BalgramConfig.DesignStyle.MINIMAL_PILL -> 20f
            BalgramConfig.DesignStyle.CLASSIC -> 14f
        }
        val bubbleRadius = when (style) {
            BalgramConfig.DesignStyle.OLD_CLASSIC -> 8f
            BalgramConfig.DesignStyle.MINIMAL_PILL -> 18f
            BalgramConfig.DesignStyle.CLASSIC -> 15f
        }
        val tailRadius = when (style) {
            BalgramConfig.DesignStyle.OLD_CLASSIC -> 2f
            BalgramConfig.DesignStyle.MINIMAL_PILL -> 6f
            BalgramConfig.DesignStyle.CLASSIC -> 4f
        }

        val chatBg = palette?.background ?: Theme.getColor(Theme.key_chat_wallpaper)
        val effectiveChatBg = if (chatBg == 0) {
            if (Theme.isCurrentThemeDark()) 0xFF0E1621.toInt() else 0xFFD8E4D3.toInt()
        } else chatBg

        val inBg = palette?.inBubble ?: Theme.getColor(Theme.key_chat_inBubble)
        val outBg = palette?.outBubble ?: Theme.getColor(Theme.key_chat_outBubble)
        val inText = palette?.inBubbleText ?: Theme.getColor(Theme.key_chat_messageTextIn)
        val outText = palette?.outBubbleText ?: Theme.getColor(Theme.key_chat_messageTextOut)
        val inSec = palette?.inBubbleSecondary ?: Theme.getColor(Theme.key_chat_inTimeText)
        val outSec = palette?.outBubbleSecondary ?: Theme.getColor(Theme.key_chat_outTimeText)
        val linkColor = palette?.accent ?: Theme.getColor(Theme.key_chat_messageLinkIn)
        val serviceBg = palette?.servicePill ?: if (Theme.isCurrentThemeDark()) 0x5518222D else 0x55436350
        val serviceText = palette?.servicePillText ?: 0xFFFFFFFF.toInt()

        cardContainer.background = PureDrawableFactory.createRoundedRect(effectiveChatBg, cardRadius)
        datePill.background = PureDrawableFactory.createPill(serviceBg, 14f)
        datePill.setTextColor(serviceText)

        inBubble.background = PureDrawableFactory.createRoundedRect(inBg, bubbleRadius, bubbleRadius, bubbleRadius, tailRadius)
        outBubble.background = PureDrawableFactory.createRoundedRect(outBg, bubbleRadius, bubbleRadius, tailRadius, bubbleRadius)

        val regularTf = PureFontManager.resolveTypefaceForPreview(fontMode, familyId, FontWeight.REGULAR)
        val boldTf = PureFontManager.resolveTypefaceForPreview(fontMode, familyId, FontWeight.BOLD)
        val italicTf = PureFontManager.resolveTypefaceForPreview(fontMode, familyId, FontWeight.ITALIC)

        datePill.text = BalgramLocale.tr("Сегодня", "Today")
        datePill.typeface = PureFontManager.resolveTypefaceForPreview(fontMode, familyId, FontWeight.MEDIUM)
        inTimeView.typeface = regularTf
        outTimeView.typeface = regularTf
        inTimeView.setTextColor(inSec)
        outTimeView.setTextColor(outSec)

        // Build incoming rich text
        val inSource = if (neutralMessages) {
            BalgramLocale.tr(
                "Добрый день! Как смотрится эта палитра? Ссылка: t.me/balgram",
                "Good afternoon! How does this palette look? Link: t.me/balgram"
            )
        } else {
            BalgramLocale.tr(
                "Как тебе новый шрифт? Вот жирный, вот курсив, а вот ссылка: t.me/balgram",
                "How do you like the new font? Here is bold, here is italic, and a link: t.me/balgram"
            )
        }
        val inSpannable = SpannableStringBuilder(inSource)
        inSpannable.setSpan(CustomTypefaceSpan(regularTf), 0, inSource.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        if (!neutralMessages) {
            val boldWord = BalgramLocale.tr("жирный", "bold")
            val boldStart = inSource.indexOf(boldWord)
            if (boldStart >= 0) {
                inSpannable.setSpan(CustomTypefaceSpan(boldTf), boldStart, boldStart + boldWord.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            val italicWord = BalgramLocale.tr("курсив", "italic")
            val italicStart = inSource.indexOf(italicWord)
            if (italicStart >= 0) {
                inSpannable.setSpan(CustomTypefaceSpan(italicTf), italicStart, italicStart + italicWord.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
        val linkStart = inSource.indexOf("t.me/balgram")
        if (linkStart >= 0) {
            inSpannable.setSpan(ForegroundColorSpan(linkColor), linkStart, linkStart + "t.me/balgram".length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            inSpannable.setSpan(UnderlineSpan(), linkStart, linkStart + "t.me/balgram".length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        inTextView.text = inSpannable
        inTextView.setTextColor(inText)

        // Outgoing text
        outTextView.typeface = regularTf
        outTextView.text = if (neutralMessages) {
            BalgramLocale.tr(
                "Очень чисто и контрастно, читается отлично.",
                "Very clean and crisp — super easy to read."
            )
        } else {
            BalgramLocale.tr(
                "Съешь ещё этих мягких французских булок, да выпей чаю. 0123456789",
                "The quick brown fox jumps over the lazy dog. 0123456789"
            )
        }
        outTextView.setTextColor(outText)
    }
}
