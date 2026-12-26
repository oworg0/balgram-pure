package com.balgram.pure.pillstack

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.ui.common.BalgramSettingsUi
import com.balgram.pure.ui.theme.PureDrawableFactory
import com.balgram.pure.ui.theme.PureThemePalette
import com.balgram.pure.ui.theme.PureUiStyleHelper
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.R
import org.telegram.messenger.browser.Browser
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.FragmentSearchField
import org.telegram.ui.Components.ItemOptions
import kotlin.math.abs

/**
 * Interactive pill widget rendered inside the right end of DialogsActivity's search bar.
 * - Horizontal swipe switches active widgets (supports infinite loop).
 * - Tap triggers the widget's configured action (refresh / open URL / copy / edit).
 * - Long press opens quick context menu: Refresh, Copy, Edit.
 */
@SuppressLint("ViewConstructor")
class PillStackBadgeView(
    context: Context,
    private val hostFragment: BaseFragment?,
    private val searchField: FragmentSearchField?,
    private val isPreview: Boolean = false
) : FrameLayout(context), PillStackManager.Listener {

    private val pillContainer = LinearLayout(context)
    private val iconView = ImageView(context)
    private val labelView = TextView(context)
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val longPressTimeout = ViewConfiguration.getLongPressTimeout().toLong()

    private var previewWidget: PillWidget? = null
    private var previewState: PillRuntimeState? = null
    private var searchOpenHidden = false

    private var downX = 0f
    private var downY = 0f
    private var dragging = false
    private var longPressTriggered = false
    private val longPressRunnable = Runnable {
        if (!isPreview && !dragging && isAttachedToWindow) {
            longPressTriggered = true
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            showQuickMenu()
        }
    }

    init {
        pillContainer.orientation = LinearLayout.HORIZONTAL
        pillContainer.gravity = Gravity.CENTER_VERTICAL
        pillContainer.setPadding(
            AndroidUtilities.dp(10f),
            AndroidUtilities.dp(5f),
            AndroidUtilities.dp(11f),
            AndroidUtilities.dp(5f)
        )

        iconView.scaleType = ImageView.ScaleType.FIT_CENTER
        pillContainer.addView(
            iconView,
            LinearLayout.LayoutParams(AndroidUtilities.dp(15f), AndroidUtilities.dp(15f)).apply {
                rightMargin = AndroidUtilities.dp(5f)
            }
        )

        labelView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
        labelView.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        labelView.fontFeatureSettings = "tnum"
        labelView.maxLines = 1
        labelView.ellipsize = TextUtils.TruncateAt.END
        pillContainer.addView(
            labelView,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )

        addView(
            pillContainer,
            LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, AndroidUtilities.dp(30f), Gravity.CENTER_VERTICAL)
        )
        minimumHeight = AndroidUtilities.dp(36f)
        if (!isPreview) {
            isClickable = true
            isFocusable = true
        }
        renderCurrent()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (!isPreview) {
            PillStackManager.addListener(this)
            PillStackManager.refreshActiveIfStale()
            renderCurrent()
        }
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(longPressRunnable)
        if (!isPreview) {
            PillStackManager.removeListener(this)
        }
        super.onDetachedFromWindow()
    }

    override fun onPillStackChanged() {
        renderCurrent()
    }

    fun setSearchModeActive(searching: Boolean) {
        if (searchOpenHidden == searching) return
        searchOpenHidden = searching
        renderCurrent()
    }

    fun updatePreview(widget: PillWidget, state: PillRuntimeState) {
        previewWidget = widget
        previewState = state
        renderCurrent()
    }

    fun refreshState() {
        renderCurrent()
    }

    private fun currentWidget(): PillWidget? {
        if (isPreview) return previewWidget
        val actives = PillStackManager.getActiveWidgets()
        if (actives.isEmpty()) return null
        val idx = PillStackManager.getSelectedIndex().coerceIn(0, actives.lastIndex)
        return actives[idx]
    }

    fun renderCurrent() {
        if (!isPreview) {
            val shouldShow = PillStackManager.isEnabled() &&
                !PureUiStyleHelper.shouldHideFloatingSearchField() &&
                !searchOpenHidden &&
                PillStackManager.getActiveWidgets().isNotEmpty()
            if (!shouldShow) {
                visibility = View.GONE
                searchField?.updateEndOverlayPadding()
                return
            }
            visibility = View.VISIBLE
        } else {
            visibility = View.VISIBLE
        }

        val widget = currentWidget() ?: run {
            visibility = View.GONE
            searchField?.updateEndOverlayPadding()
            return
        }
        val state = if (isPreview) {
            previewState ?: PillRuntimeState(text = "—", colorArgb = widget.colorArgb, iconKey = widget.iconKey)
        } else {
            PillStackManager.getState(widget)
        }

        val isDark = BalgramSettingsUi.isDark()
        val baseText = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText)
        val effColor = if (state.colorArgb != 0) state.colorArgb else widget.colorArgb
        val pillBg: Int
        val fgColor: Int
        if (effColor != 0) {
            pillBg = PureThemePalette.withAlpha(effColor, if (isDark) 0x30 else 0x1F)
            fgColor = if (isDark) PureThemePalette.mix(effColor, Color.WHITE, 0.25f) else PureThemePalette.mix(effColor, Color.BLACK, 0.15f)
        } else {
            pillBg = PureThemePalette.withAlpha(baseText, if (isDark) 0x1A else 0x0E)
            fgColor = baseText
        }

        pillContainer.background = PureDrawableFactory.createPill(pillBg, 15f)
        val iconKey = state.iconKey.ifBlank { widget.iconKey }
        iconView.setImageDrawable(PillStackIcons.createGlyph(context, iconKey, fgColor))
        val txt = when {
            state.isLoading && state.updatedAtMs == 0L -> "…"
            state.text.isNotBlank() -> state.text
            else -> "—"
        }
        labelView.text = txt
        labelView.setTextColor(fgColor)
        alpha = if (state.isLoading) 0.72f else 1f
        contentDescription = "${widget.displayName(BalgramLocale.isRussian())}: $txt"
        searchField?.updateEndOverlayPadding()
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (isPreview || visibility != View.VISIBLE) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                dragging = false
                longPressTriggered = false
                parent?.requestDisallowInterceptTouchEvent(true)
                postDelayed(longPressRunnable, longPressTimeout)
                animate().scaleX(0.95f).scaleY(0.95f).setDuration(90L).start()
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.x - downX
                val dy = event.y - downY
                if (!dragging && abs(dx) > touchSlop && abs(dx) > abs(dy)) {
                    dragging = true
                    removeCallbacks(longPressRunnable)
                }
                if (dragging) {
                    pillContainer.translationX = (dx * 0.45f).coerceIn(-AndroidUtilities.dpf2(26f), AndroidUtilities.dpf2(26f))
                    pillContainer.alpha = (1f - abs(dx) / AndroidUtilities.dpf2(110f)).coerceIn(0.45f, 1f)
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                removeCallbacks(longPressRunnable)
                animate().scaleX(1f).scaleY(1f).setDuration(110L).start()
                val dx = event.x - downX
                if (dragging) {
                    val threshold = AndroidUtilities.dpf2(22f)
                    if (abs(dx) >= threshold) {
                        switchWidget(if (dx < 0) 1 else -1)
                    } else {
                        pillContainer.animate().translationX(0f).alpha(1f).setDuration(140L).start()
                    }
                    dragging = false
                } else if (!longPressTriggered) {
                    performClick()
                    handleTap()
                }
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                removeCallbacks(longPressRunnable)
                dragging = false
                animate().scaleX(1f).scaleY(1f).setDuration(110L).start()
                pillContainer.animate().translationX(0f).alpha(1f).setDuration(140L).start()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun switchWidget(delta: Int) {
        val actives = PillStackManager.getActiveWidgets()
        if (actives.size <= 1) {
            pillContainer.animate().translationX(0f).alpha(1f).setDuration(140L).start()
            return
        }
        val cur = PillStackManager.getSelectedIndex().coerceIn(0, actives.lastIndex)
        var next = cur + delta
        if (PillStackManager.isInfiniteLoop()) {
            if (next < 0) next = actives.lastIndex
            if (next >= actives.size) next = 0
        } else {
            next = next.coerceIn(0, actives.lastIndex)
            if (next == cur) {
                pillContainer.animate().translationX(0f).alpha(1f).setDuration(140L).start()
                return
            }
        }
        val slideOut = if (delta > 0) -AndroidUtilities.dpf2(14f) else AndroidUtilities.dpf2(14f)
        pillContainer.animate()
            .translationX(slideOut)
            .alpha(0f)
            .setDuration(90L)
            .withEndAction {
                PillStackManager.setSelectedIndex(next)
                pillContainer.translationX = -slideOut
                renderCurrent()
                pillContainer.animate().translationX(0f).alpha(1f).setDuration(130L).start()
            }
            .start()
    }

    private fun handleTap() {
        val widget = currentWidget() ?: return
        val state = PillStackManager.getState(widget)
        when (widget.tapAction) {
            PillTapAction.REFRESH -> {
                PillStackManager.refreshWidget(widget, force = true)
                Toast.makeText(
                    context,
                    BalgramLocale.tr("Обновление…", "Refreshing…"),
                    Toast.LENGTH_SHORT
                ).show()
            }
            PillTapAction.COPY -> copyValue(widget, state)
            PillTapAction.OPEN_URL -> {
                val target = widget.actionUrl.trim().ifEmpty { widget.url.trim() }
                if (target.isNotEmpty()) {
                    try {
                        Browser.openUrl(context, target)
                    } catch (_: Throwable) {
                    }
                } else {
                    copyValue(widget, state)
                }
            }
            PillTapAction.EDIT -> openEditor(widget)
        }
    }

    private fun copyValue(widget: PillWidget, state: PillRuntimeState) {
        try {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(
                ClipData.newPlainText(
                    widget.displayName(BalgramLocale.isRussian()),
                    state.text
                )
            )
            Toast.makeText(
                context,
                BalgramLocale.tr("Скопировано: ${state.text}", "Copied: ${state.text}"),
                Toast.LENGTH_SHORT
            ).show()
        } catch (_: Throwable) {
        }
    }

    private fun openEditor(widget: PillWidget) {
        hostFragment?.presentFragment(PillWidgetEditorActivity(widget.id))
    }

    private fun showQuickMenu() {
        val widget = currentWidget() ?: return
        val state = PillStackManager.getState(widget)
        val frag = hostFragment ?: return
        try {
            val io = ItemOptions.makeOptions(frag, pillContainer)
            io.add(R.drawable.msg_retry, BalgramLocale.tr("Обновить", "Refresh")) {
                PillStackManager.refreshWidget(widget, force = true)
            }
            io.add(R.drawable.msg_copy, BalgramLocale.tr("Копировать", "Copy")) {
                copyValue(widget, state)
            }
            io.add(R.drawable.msg_edit, BalgramLocale.tr("Изменить", "Edit")) {
                openEditor(widget)
            }
            io.show()
        } catch (_: Throwable) {
            openEditor(widget)
        }
    }
}
