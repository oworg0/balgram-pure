package com.balgram.pure.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.config.BalgramConfig.SwipeAction
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.ui.chat.ChatGesturesHelper
import com.balgram.pure.ui.common.BalgramSettingsUi
import com.balgram.pure.ui.theme.PureDrawableFactory
import com.balgram.pure.ui.theme.PureThemeManager
import com.balgram.pure.ui.theme.PureThemePalette
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.LayoutHelper
import java.util.Collections

/**
 * "Действия свайпом" settings screen:
 * - Interactive left-swipe bubble preview (real horizontal touch drag + haptic feedback).
 * - Section "Поведение": Зацикливание, Обратная прокрутка.
 * - Sections "Действия" (active) and "Отключённые" with ItemTouchHelper drag-and-drop reorder
 *   and tap to enable/disable. Top active action fires on normal message swipe.
 */
class SwipeActionsSettingsActivity : BaseFragment() {

    private sealed class ListItem {
        object Preview : ListItem()
        data class Header(val title: String) : ListItem()
        object BehaviorCard : ListItem()
        data class ActionItem(val action: SwipeAction, val enabled: Boolean) : ListItem()
        object Hint : ListItem()
    }

    private val enabledActions = ArrayList<SwipeAction>()
    private val disabledActions = ArrayList<SwipeAction>()
    private val items = ArrayList<ListItem>()

    private var recyclerView: RecyclerView? = null
    private var adapter: SwipeAdapter? = null
    private var touchHelper: ItemTouchHelper? = null

    private var previewIconView: ImageView? = null
    private var previewLabelView: TextView? = null
    private var previewIconCircle: FrameLayout? = null
    private var lastIsRussian = BalgramLocale.isRussian()

    override fun onFragmentCreate(): Boolean {
        reloadFromConfig()
        return super.onFragmentCreate()
    }

    override fun onResume() {
        super.onResume()
        actionBar?.setTitle(BalgramLocale.tr("Действия свайпом", "Swipe actions"))
        val nowRu = BalgramLocale.isRussian()
        if (nowRu != lastIsRussian) {
            lastIsRussian = nowRu
            rebuildItemsList()
            val ctx = parentActivity
            if (ctx != null && recyclerView != null) {
                val newAdapter = SwipeAdapter(ctx)
                adapter = newAdapter
                recyclerView?.adapter = newAdapter
            } else {
                adapter?.notifyDataSetChanged()
            }
        } else {
            rebuildItemsList()
            adapter?.notifyDataSetChanged()
        }
        updatePreviewBadge()
    }

    private fun reloadFromConfig() {
        enabledActions.clear()
        enabledActions.addAll(BalgramConfig.getSwipeEnabledActions())
        disabledActions.clear()
        disabledActions.addAll(BalgramConfig.getSwipeDisabledActions())
        rebuildItemsList()
    }

    private fun rebuildItemsList() {
        items.clear()
        items.add(ListItem.Preview)
        items.add(ListItem.Header(BalgramLocale.tr("Поведение", "Behavior")))
        items.add(ListItem.BehaviorCard)
        items.add(ListItem.Header(BalgramLocale.tr("Действия", "Actions")))
        for (a in enabledActions) items.add(ListItem.ActionItem(a, enabled = true))
        items.add(ListItem.Header(BalgramLocale.tr("Отключённые", "Disabled")))
        for (a in disabledActions) items.add(ListItem.ActionItem(a, enabled = false))
        items.add(ListItem.Hint)
    }

    private fun persistLists() {
        BalgramConfig.setSwipeActionsLists(enabledActions, disabledActions)
        updatePreviewBadge()
    }

    private fun updatePreviewBadge() {
        val top = enabledActions.firstOrNull()
        if (top != null) {
            previewIconView?.setImageResource(ChatGesturesHelper.getSwipeIconRes(top))
            previewLabelView?.text = BalgramLocale.tr("Свайп влево: ${top.title}", "Swipe left: ${top.title}")
            previewIconCircle?.alpha = 1f
        } else {
            previewIconView?.setImageResource(R.drawable.msg_cancel)
            previewLabelView?.text = BalgramLocale.tr("Свайп отключён", "Swipe disabled")
            previewIconCircle?.alpha = 0.45f
        }
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle(BalgramLocale.tr("Действия свайпом", "Swipe actions"))
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                if (id == -1) finishFragment()
            }
        })
        BalgramSettingsUi.refreshScaffold(null, actionBar)

        val root = FrameLayout(context).apply {
            setBackgroundColor(BalgramSettingsUi.screenBackgroundColor())
        }

        val rv = RecyclerView(context).apply {
            layoutManager = LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false)
            isVerticalScrollBarEnabled = false
            clipToPadding = false
            setPadding(0, AndroidUtilities.dp(6f), 0, AndroidUtilities.dp(32f))
        }
        val listAdapter = SwipeAdapter(context)
        adapter = listAdapter
        rv.adapter = listAdapter
        recyclerView = rv

        val callback = object : ItemTouchHelper.SimpleCallback(
            ItemTouchHelper.UP or ItemTouchHelper.DOWN,
            0
        ) {
            override fun isLongPressDragEnabled(): Boolean = true

            override fun getMovementFlags(rv: RecyclerView, vh: RecyclerView.ViewHolder): Int {
                val pos = vh.adapterPosition
                if (pos !in items.indices) return 0
                val item = items[pos]
                if (item !is ListItem.ActionItem) return 0
                return makeMovementFlags(ItemTouchHelper.UP or ItemTouchHelper.DOWN, 0)
            }

            override fun onMove(
                rv: RecyclerView,
                source: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean {
                val from = source.adapterPosition
                val to = target.adapterPosition
                if (from !in items.indices || to !in items.indices) return false
                val srcItem = items[from] as? ListItem.ActionItem ?: return false
                val dstItem = items[to]
                // Only reorder within the same section (enabled or disabled)
                if (dstItem !is ListItem.ActionItem || dstItem.enabled != srcItem.enabled) {
                    return false
                }
                val list = if (srcItem.enabled) enabledActions else disabledActions
                val fromLocal = list.indexOf(srcItem.action)
                val toLocal = list.indexOf(dstItem.action)
                if (fromLocal < 0 || toLocal < 0 || fromLocal == toLocal) return false
                Collections.swap(list, fromLocal, toLocal)
                Collections.swap(items, from, to)
                adapter?.notifyItemMoved(from, to)
                persistLists()
                return true
            }

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {}

            override fun onSelectedChanged(vh: RecyclerView.ViewHolder?, actionState: Int) {
                super.onSelectedChanged(vh, actionState)
                if (actionState == ItemTouchHelper.ACTION_STATE_DRAG) {
                    vh?.itemView?.elevation = AndroidUtilities.dp(6f).toFloat()
                    vh?.itemView?.alpha = 0.94f
                }
            }

            override fun clearView(rv: RecyclerView, vh: RecyclerView.ViewHolder) {
                super.clearView(rv, vh)
                vh.itemView.elevation = 0f
                vh.itemView.alpha = 1f
                adapter?.notifyDataSetChanged()
            }
        }
        val helper = ItemTouchHelper(callback)
        helper.attachToRecyclerView(rv)
        touchHelper = helper

        root.addView(rv, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT.toFloat()))
        fragmentView = root
        return root
    }

    private fun toggleAction(action: SwipeAction, currentlyEnabled: Boolean) {
        if (currentlyEnabled) {
            enabledActions.remove(action)
            if (action !in disabledActions) disabledActions.add(0, action)
        } else {
            disabledActions.remove(action)
            if (action !in enabledActions) enabledActions.add(action)
        }
        rebuildItemsList()
        persistLists()
        adapter?.notifyDataSetChanged()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun createInteractivePreviewView(context: Context): LinearLayout {
        val m = BalgramSettingsUi.sideMarginPx()
        val palette = PureThemeManager.getActivePalette()
        val chatBg = palette?.background ?: BalgramSettingsUi.screenBackgroundColor()
        val inBg = palette?.inBubble ?: Theme.getColor(Theme.key_chat_inBubble)
        val inText = palette?.inBubbleText ?: Theme.getColor(Theme.key_chat_messageTextIn)
        val inSec = palette?.inBubbleSecondary ?: Theme.getColor(Theme.key_chat_inTimeText)
        val accent = BalgramSettingsUi.accentColor()
        val onAccent = BalgramSettingsUi.onAccentColor(accent)

        val card = BalgramSettingsUi.createCard(context)
        val area = FrameLayout(context).apply {
            setBackgroundColor(PureThemePalette.mix(chatBg, accent, if (BalgramSettingsUi.isDark()) 0.08f else 0.04f))
            setPadding(AndroidUtilities.dp(14f), AndroidUtilities.dp(18f), AndroidUtilities.dp(14f), AndroidUtilities.dp(18f))
            clipChildren = false
        }

        val actionCircle = FrameLayout(context).apply {
            background = PureDrawableFactory.createCircle(accent)
            scaleX = 0.72f
            scaleY = 0.72f
            alpha = 0f
            val iv = ImageView(context).apply {
                setColorFilter(onAccent)
                scaleType = ImageView.ScaleType.CENTER_INSIDE
            }
            previewIconView = iv
            addView(iv, FrameLayout.LayoutParams(AndroidUtilities.dp(18f), AndroidUtilities.dp(18f), Gravity.CENTER))
        }
        previewIconCircle = actionCircle
        area.addView(actionCircle, FrameLayout.LayoutParams(
            AndroidUtilities.dp(34f),
            AndroidUtilities.dp(34f),
            Gravity.END or Gravity.CENTER_VERTICAL
        ).apply { rightMargin = AndroidUtilities.dp(4f) })

        val bubble = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.BOTTOM
            background = PureDrawableFactory.createRoundedRect(inBg, 16f, 16f, 16f, 5f)
            setPadding(AndroidUtilities.dp(13f), AndroidUtilities.dp(9f), AndroidUtilities.dp(11f), AndroidUtilities.dp(9f))
            addView(TextView(context).apply {
                text = BalgramLocale.tr("Потяните это сообщение влево", "Swipe this message left")
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f)
                setTextColor(inText)
            })
            addView(TextView(context).apply {
                text = "14:22"
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 10.5f)
                setTextColor(inSec)
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                leftMargin = AndroidUtilities.dp(8f)
            })
        }
        area.addView(bubble, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.START or Gravity.CENTER_VERTICAL
        ))

        val thresholdPx = AndroidUtilities.dp(56f).toFloat()
        val maxDragPx = AndroidUtilities.dp(84f).toFloat()
        var startX = 0f
        var hapticFired = false

        area.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = event.rawX
                    hapticFired = false
                    v.parent?.requestDisallowInterceptTouchEvent(true)
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val rawDx = event.rawX - startX
                    val dx = rawDx.coerceIn(-maxDragPx, 0f)
                    bubble.translationX = dx
                    val progress = (-dx / thresholdPx).coerceIn(0f, 1f)
                    actionCircle.alpha = progress
                    val sc = 0.65f + 0.35f * progress
                    actionCircle.scaleX = sc
                    actionCircle.scaleY = sc
                    if (progress >= 1f && !hapticFired) {
                        hapticFired = true
                        v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    } else if (progress < 0.85f) {
                        hapticFired = false
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.parent?.requestDisallowInterceptTouchEvent(false)
                    val triggered = event.actionMasked == MotionEvent.ACTION_UP && -bubble.translationX >= thresholdPx
                    if (triggered) {
                        val top = enabledActions.firstOrNull()
                        val msg = if (top != null) {
                            BalgramLocale.tr("Сработает: ${top.title}", "Triggers: ${top.title}")
                        } else {
                            BalgramLocale.tr("Все действия отключены", "All actions disabled")
                        }
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                    bubble.animate().translationX(0f).setDuration(190L).start()
                    actionCircle.animate().alpha(0f).scaleX(0.65f).scaleY(0.65f).setDuration(170L).start()
                    true
                }
                else -> false
            }
        }

        card.addView(area, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        val caption = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
            setTextColor(BalgramSettingsUi.textSecondary())
            setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(9f), AndroidUtilities.dp(16f), AndroidUtilities.dp(10f))
        }
        previewLabelView = caption
        card.addView(caption, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        updatePreviewBadge()

        val wrapper = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(m, AndroidUtilities.dp(6f), m, AndroidUtilities.dp(2f))
            addView(card, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        }
        return wrapper
    }

    private inner class SwipeAdapter(private val context: Context) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        private val TYPE_PREVIEW = 0
        private val TYPE_HEADER = 1
        private val TYPE_BEHAVIOR = 2
        private val TYPE_ACTION = 3
        private val TYPE_HINT = 4

        override fun getItemCount(): Int = items.size

        override fun getItemViewType(position: Int): Int = when (items[position]) {
            is ListItem.Preview -> TYPE_PREVIEW
            is ListItem.Header -> TYPE_HEADER
            is ListItem.BehaviorCard -> TYPE_BEHAVIOR
            is ListItem.ActionItem -> TYPE_ACTION
            is ListItem.Hint -> TYPE_HINT
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val view: View = when (viewType) {
                TYPE_PREVIEW -> createInteractivePreviewView(context)
                TYPE_HEADER -> BalgramSettingsUi.createSectionHeader(context, "", topDp = 16f)
                TYPE_BEHAVIOR -> {
                    val m = BalgramSettingsUi.sideMarginPx()
                    val card = BalgramSettingsUi.createCard(context)
                    card.addView(
                        BalgramSettingsUi.createSwitchRow(
                            context = context,
                            title = BalgramLocale.tr("Зацикливание", "Looping"),
                            checked = BalgramConfig.isSwipeLoop(),
                            showDivider = true
                        ) { BalgramConfig.setSwipeLoop(it) }
                    )
                    card.addView(
                        BalgramSettingsUi.createSwitchRow(
                            context = context,
                            title = BalgramLocale.tr("Обратная прокрутка", "Reverse scrolling"),
                            checked = BalgramConfig.isSwipeReverseScroll(),
                            showDivider = false
                        ) { BalgramConfig.setSwipeReverseScroll(it) }
                    )
                    LinearLayout(context).apply {
                        orientation = LinearLayout.VERTICAL
                        setPadding(m, 0, m, 0)
                        addView(card, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
                    }
                }
                TYPE_ACTION -> createActionRowView(context)
                else -> BalgramSettingsUi.createHintText(
                    context,
                    BalgramLocale.tr(
                        "Перетаскивайте за значок справа, чтобы изменить порядок. Верхнее действие срабатывает при обычном свайпе. Нажмите на пункт, чтобы включить или отключить.",
                        "Drag the handle on the right to reorder. The top action triggers on a normal swipe. Tap an item to enable or disable it."
                    ),
                    topDp = 10f,
                    bottomDp = 12f
                )
            }
            view.layoutParams = RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            return object : RecyclerView.ViewHolder(view) {}
        }

        @SuppressLint("ClickableViewAccessibility")
        private fun createActionRowView(ctx: Context): LinearLayout {
            val m = BalgramSettingsUi.sideMarginPx()
            val outer = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(m, 0, m, 0)
            }
            val row = LinearLayout(ctx).apply {
                tag = "row"
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(11f), AndroidUtilities.dp(12f), AndroidUtilities.dp(11f))
                minimumHeight = AndroidUtilities.dp(52f)
                background = BalgramSettingsUi.createRowRipple()
            }
            val icon = ImageView(ctx).apply {
                tag = "icon"
                scaleType = ImageView.ScaleType.CENTER_INSIDE
            }
            row.addView(icon, LinearLayout.LayoutParams(AndroidUtilities.dp(22f), AndroidUtilities.dp(22f)).apply {
                rightMargin = AndroidUtilities.dp(14f)
            })
            val title = TextView(ctx).apply {
                tag = "title"
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, BalgramSettingsUi.ROW_TITLE_SP)
                setTextColor(BalgramSettingsUi.textPrimary())
            }
            row.addView(title, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            val badge = BalgramSettingsUi.createTag(
                ctx,
                BalgramLocale.tr("Основное", "Primary"),
                PureThemePalette.withAlpha(BalgramSettingsUi.accentColor(), if (BalgramSettingsUi.isDark()) 0x2C else 0x16),
                BalgramSettingsUi.accentColor()
            ).apply {
                tag = "badge"
                visibility = View.GONE
            }
            row.addView(badge, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                rightMargin = AndroidUtilities.dp(8f)
            })
            val handle = ImageView(ctx).apply {
                tag = "handle"
                setImageResource(R.drawable.msg_reorder)
                scaleType = ImageView.ScaleType.CENTER_INSIDE
                setColorFilter(BalgramSettingsUi.textHint())
                setPadding(AndroidUtilities.dp(6f), AndroidUtilities.dp(6f), AndroidUtilities.dp(6f), AndroidUtilities.dp(6f))
            }
            row.addView(handle, LinearLayout.LayoutParams(AndroidUtilities.dp(34f), AndroidUtilities.dp(34f)))

            val divider = BalgramSettingsUi.createDivider(ctx, 52f).apply { tag = "divider" }
            val innerCard = LinearLayout(ctx).apply {
                tag = "card"
                orientation = LinearLayout.VERTICAL
                addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
                addView(divider)
            }
            outer.addView(innerCard, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
            return outer
        }

        @SuppressLint("ClickableViewAccessibility")
        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            when (val item = items[position]) {
                is ListItem.Header -> {
                    (holder.itemView as? TextView)?.text = item.title
                }
                is ListItem.ActionItem -> {
                    val outer = holder.itemView as LinearLayout
                    val card = outer.findViewWithTag<LinearLayout>("card")
                    val row = outer.findViewWithTag<LinearLayout>("row")
                    val icon = outer.findViewWithTag<ImageView>("icon")
                    val title = outer.findViewWithTag<TextView>("title")
                    val badge = outer.findViewWithTag<TextView>("badge")
                    val handle = outer.findViewWithTag<ImageView>("handle")
                    val divider = outer.findViewWithTag<View>("divider")

                    val accent = BalgramSettingsUi.accentColor()
                    val isFirstEnabled = item.enabled && enabledActions.firstOrNull() == item.action
                    val isDanger = item.action == SwipeAction.DELETE
                    val fgColor = when {
                        isDanger && item.enabled -> BalgramSettingsUi.dangerColor()
                        item.enabled -> BalgramSettingsUi.textPrimary()
                        else -> BalgramSettingsUi.textSecondary()
                    }
                    title.text = item.action.title
                    title.setTextColor(fgColor)
                    icon.setImageResource(ChatGesturesHelper.getSwipeIconRes(item.action))
                    icon.setColorFilter(
                        when {
                            isDanger && item.enabled -> BalgramSettingsUi.dangerColor()
                            item.enabled -> accent
                            else -> BalgramSettingsUi.textHint()
                        }
                    )
                    badge.visibility = if (isFirstEnabled) View.VISIBLE else View.GONE

                    val prevSame = (position - 1 in items.indices) && (items[position - 1] as? ListItem.ActionItem)?.enabled == item.enabled
                    val nextSame = (position + 1 in items.indices) && (items[position + 1] as? ListItem.ActionItem)?.enabled == item.enabled
                    val r = BalgramSettingsUi.cardRadiusDp()
                    val topR = if (prevSame) 0f else r
                    val botR = if (nextSame) 0f else r
                    card.background = PureDrawableFactory.createRoundedRect(
                        BalgramSettingsUi.cardBackgroundColor(),
                        topR, topR, botR, botR
                    )
                    divider.visibility = if (nextSame) View.VISIBLE else View.GONE

                    row.setOnClickListener {
                        toggleAction(item.action, item.enabled)
                    }
                    handle.setOnTouchListener { _, event ->
                        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                            touchHelper?.startDrag(holder)
                        }
                        false
                    }
                }
                else -> {}
            }
        }
    }
}
