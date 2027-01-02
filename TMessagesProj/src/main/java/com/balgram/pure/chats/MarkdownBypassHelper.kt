package com.balgram.pure.chats

import android.text.Editable
import android.text.Spannable
import android.text.Spanned
import android.view.Menu
import android.view.MenuItem
import com.balgram.pure.i18n.BalgramLocale

/**
 * Marks selected text ranges in `EditTextCaption` with [DisableMarkdownSpan] so that
 * `MediaDataController` skips Markdown parsing (`**bold**`, `__italic__`, `||spoiler||`,
 * `~~strike~~`, `` `code` ``, ```` ```pre``` ````) for those ranges.
 */
object MarkdownBypassHelper {

    const val MENU_ID_DISABLE_MARKDOWN: Int = 0x5B470001

    /** Marker span attached to ranges excluded from Markdown parsing. */
    class DisableMarkdownSpan

    @JvmStatic
    fun addActionModeItem(menu: Menu?) {
        if (menu == null || menu.findItem(MENU_ID_DISABLE_MARKDOWN) != null) return
        menu.add(
            Menu.NONE,
            MENU_ID_DISABLE_MARKDOWN,
            Menu.NONE,
            BalgramLocale.tr("Без Markdown", "Disable Markdown")
        )
    }

    @JvmStatic
    fun handleActionModeItem(
        item: MenuItem?,
        editable: Editable?,
        selectionStart: Int,
        selectionEnd: Int
    ): Boolean {
        if (item == null || item.itemId != MENU_ID_DISABLE_MARKDOWN) return false
        toggleBypassOnSelection(editable, selectionStart, selectionEnd)
        return true
    }

    @JvmStatic
    fun toggleBypassOnSelection(editable: Editable?, selectionStart: Int, selectionEnd: Int): Boolean {
        if (editable == null) return false
        val selection = MarkdownBypassRanges.normalizeSelection(selectionStart, selectionEnd, editable.length)
            ?: return false

        val existingSpans = editable.getSpans(0, editable.length, DisableMarkdownSpan::class.java)
            ?: emptyArray()
        val existingRanges = existingSpans.mapNotNull { span ->
            val s = editable.getSpanStart(span)
            val e = editable.getSpanEnd(span)
            if (s >= 0 && e > s) MarkdownBypassRanges.BypassRange(s, e) else null
        }

        val updatedRanges = MarkdownBypassRanges.toggleRange(selection, existingRanges)
        for (span in existingSpans) {
            editable.removeSpan(span)
        }
        for (r in updatedRanges) {
            editable.setSpan(DisableMarkdownSpan(), r.start, r.end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        return true
    }

    /**
     * Returns true if any [DisableMarkdownSpan] overlaps `[start, end)` in [text].
     */
    @JvmStatic
    fun isBypassed(text: CharSequence?, start: Int, end: Int): Boolean {
        if (text !is Spanned || text.isEmpty()) return false
        val clampedStart = start.coerceIn(0, text.length)
        val clampedEnd = end.coerceIn(0, text.length)
        if (clampedStart >= clampedEnd) return false
        val spans = text.getSpans(clampedStart, clampedEnd, DisableMarkdownSpan::class.java)
            ?: return false
        if (spans.isEmpty()) return false
        val ranges = spans.mapNotNull { span ->
            val s = text.getSpanStart(span)
            val e = text.getSpanEnd(span)
            if (s >= 0 && e > s) MarkdownBypassRanges.BypassRange(s, e) else null
        }
        return MarkdownBypassRanges.isRangeBypassed(clampedStart, clampedEnd, ranges)
    }
}
