package com.balgram.pure.ui

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import com.balgram.pure.i18n.BalgramLocale
import org.telegram.messenger.AndroidUtilities
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.LayoutHelper

/**
 * Compact collapsible banner rendered in ChatActivity instead of a filtered message
 * when filter action mode is set to "Collapse".
 */
class FilteredMessageBannerView(context: Context) : FrameLayout(context) {
    private val container: LinearLayout
    private val reasonTextView: TextView
    private val actionTextView: TextView
    private val bgDrawable = GradientDrawable()

    init {
        setPadding(
            AndroidUtilities.dp(14f),
            AndroidUtilities.dp(4f),
            AndroidUtilities.dp(14f),
            AndroidUtilities.dp(4f)
        )

        container = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(
                AndroidUtilities.dp(12f),
                AndroidUtilities.dp(8f),
                AndroidUtilities.dp(12f),
                AndroidUtilities.dp(8f)
            )
            background = bgDrawable
        }

        reasonTextView = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        container.addView(
            reasonTextView,
            LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, Gravity.CENTER_VERTICAL, 0, 0, 10, 0)
        )

        actionTextView = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
            typeface = AndroidUtilities.bold()
            text = BalgramLocale.tr("Показать", "Show")
        }
        container.addView(
            actionTextView,
            LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_VERTICAL)
        )

        addView(container, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT.toFloat()))
        updateColors()
    }

    private fun updateColors() {
        val bgColor = Theme.getColor(Theme.key_windowBackgroundWhite)
        val mutedText = Theme.getColor(Theme.key_windowBackgroundWhiteGrayText)
        val accentText = Theme.getColor(Theme.key_windowBackgroundWhiteBlueText)
        bgDrawable.shape = GradientDrawable.RECTANGLE
        bgDrawable.cornerRadius = AndroidUtilities.dp(12f).toFloat()
        bgDrawable.setColor(Theme.multAlpha(bgColor, 0.88f))
        reasonTextView.setTextColor(mutedText)
        actionTextView.setTextColor(accentText)
    }

    fun bind(reason: String, onExpand: () -> Unit) {
        updateColors()
        actionTextView.text = BalgramLocale.tr("Показать", "Show")
        reasonTextView.text = BalgramLocale.trFmt("Скрыто фильтром: %s", "Filtered: %s", reason)
        container.setOnClickListener { onExpand() }
    }
}
