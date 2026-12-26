package com.balgram.pure.pillstack

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.ui.common.BalgramSettingsUi
import com.balgram.pure.ui.theme.PureDrawableFactory
import com.balgram.pure.ui.theme.PureThemePalette
import com.balgram.pure.ui.theme.PureUiStyleHelper
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.BottomSheet
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.LayoutHelper
import org.telegram.ui.Components.Switch
import java.util.Collections

/**
 * Pill Stack management screen matching the reference design:
 * - Enable Pill Stack & Infinite Loop toggles
 * - Active widgets & Hidden widgets with ItemTouchHelper drag-and-drop (even across sections!)
 * - "+ Create widget" button opening the 2-column template picker sheet
 */
class PillStackSettingsActivity : BaseFragment(), PillStackManager.Listener {

    private sealed class ListItem {
        data class SectionHeader(val title: String, val topDp: Float = 14f) : ListItem()
        data class ToggleRow(
            val id: String,
            val title: String,
            val checked: Boolean,
            val isFirst: Boolean,
            val isLast: Boolean
        ) : ListItem()
        object AddButton : ListItem()
        data class Hint(val text: String) : ListItem()
        data class WidgetRow(
            val widget: PillWidget,
            val isActive: Boolean,
            val isFirst: Boolean,
            val isLast: Boolean
        ) : ListItem()
    }

    private var recyclerView: RecyclerView? = null
    private var touchHelper: ItemTouchHelper? = null
    private val items = ArrayList<ListItem>()
    private val activeList = ArrayList<PillWidget>()
    private val hiddenList = ArrayList<PillWidget>()
    private var adapter: StackAdapter? = null

    override fun onFragmentCreate(): Boolean {
        PillStackManager.addListener(this)
        return super.onFragmentCreate()
    }

    override fun onFragmentDestroy() {
        PillStackManager.removeListener(this)
        super.onFragmentDestroy()
    }

    override fun onResume() {
        super.onResume()
        reloadFromStore()
    }

    override fun onPillStackChanged() {
        if (draggingActive) return
        reloadFromStore()
    }

    private var draggingActive = false

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle("Pill Stack")
        actionBar.setOccupyStatusBar(true)
        PureUiStyleHelper.applyActionBarStyle(actionBar)
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                if (id == -1) finishFragment()
            }
        })

        val root = FrameLayout(context).apply {
            setBackgroundColor(BalgramSettingsUi.screenBackgroundColor())
        }

        val rv = RecyclerView(context).apply {
            layoutManager = LinearLayoutManager(context)
            clipToPadding = false
            setPadding(0, AndroidUtilities.dp(6f), 0, AndroidUtilities.dp(32f))
            itemAnimator = null
        }
        recyclerView = rv
        val stackAdapter = StackAdapter(context)
        adapter = stackAdapter
        rv.adapter = stackAdapter

        val callback = object : ItemTouchHelper.SimpleCallback(
            ItemTouchHelper.UP or ItemTouchHelper.DOWN,
            0
        ) {
            override fun isLongPressDragEnabled(): Boolean = false

            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean {
                val from = viewHolder.adapterPosition
                val to = target.adapterPosition
                if (from == RecyclerView.NO_POSITION || to == RecyclerView.NO_POSITION) return false
                val fromItem = items.getOrNull(from) as? ListItem.WidgetRow ?: return false
                val toItem = items.getOrNull(to)
                if (toItem !is ListItem.WidgetRow && toItem !is ListItem.AddButton) return false

                // Prevent moving above settings or below hidden header onto non-widget rows carelessly.
                val moving = fromItem.widget
                val moved = if (toItem is ListItem.WidgetRow) {
                    moveWidgetInLists(moving.id, toItem.widget.id, toItem.isActive)
                } else {
                    moveWidgetToActiveTop(moving.id)
                }
                if (moved) {
                    Collections.swap(items, from, to)
                    stackAdapter.notifyItemMoved(from, to)
                }
                return moved
            }

            override fun onSelectedChanged(viewHolder: RecyclerView.ViewHolder?, actionState: Int) {
                super.onSelectedChanged(viewHolder, actionState)
                if (actionState == ItemTouchHelper.ACTION_STATE_DRAG) {
                    draggingActive = true
                    viewHolder?.itemView?.animate()?.scaleX(1.02f)?.scaleY(1.02f)?.alpha(0.92f)?.setDuration(100L)?.start()
                }
            }

            override fun clearView(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder) {
                super.clearView(recyclerView, viewHolder)
                viewHolder.itemView.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(100L).start()
                if (draggingActive) {
                    draggingActive = false
                    PillStackManager.replaceAllOrdered(activeList, hiddenList)
                    rebuildItems()
                }
            }

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {}
        }
        val helper = ItemTouchHelper(callback)
        touchHelper = helper
        helper.attachToRecyclerView(rv)

        ViewCompat.setOnApplyWindowInsetsListener(rv) { _, insets ->
            val bottom = insets.getInsets(WindowInsetsCompat.Type.navigationBars() or WindowInsetsCompat.Type.ime()).bottom
            rv.setPadding(0, AndroidUtilities.dp(6f), 0, AndroidUtilities.dp(32f) + bottom)
            insets
        }

        root.addView(rv, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT.toFloat()))
        fragmentView = root

        reloadFromStore()
        return root
    }

    private fun reloadFromStore() {
        activeList.clear()
        activeList.addAll(PillStackManager.getActiveWidgets())
        hiddenList.clear()
        hiddenList.addAll(PillStackManager.getHiddenWidgets())
        fragmentView?.setBackgroundColor(BalgramSettingsUi.screenBackgroundColor())
        PureUiStyleHelper.applyActionBarStyle(actionBar)
        rebuildItems()
    }

    private fun moveWidgetInLists(fromId: String, toId: String, targetActive: Boolean): Boolean {
        if (fromId == toId) return false
        val fromActiveIdx = activeList.indexOfFirst { it.id == fromId }
        val fromHiddenIdx = hiddenList.indexOfFirst { it.id == fromId }
        val widget = when {
            fromActiveIdx >= 0 -> activeList.removeAt(fromActiveIdx)
            fromHiddenIdx >= 0 -> hiddenList.removeAt(fromHiddenIdx)
            else -> return false
        }
        if (targetActive) {
            val idx = activeList.indexOfFirst { it.id == toId }.coerceAtLeast(0)
            activeList.add(idx.coerceAtMost(activeList.size), widget.copy(active = true))
        } else {
            val idx = hiddenList.indexOfFirst { it.id == toId }.coerceAtLeast(0)
            hiddenList.add(idx.coerceAtMost(hiddenList.size), widget.copy(active = false))
        }
        return true
    }

    private fun moveWidgetToActiveTop(fromId: String): Boolean {
        val fromHiddenIdx = hiddenList.indexOfFirst { it.id == fromId }
        if (fromHiddenIdx < 0) return false
        val widget = hiddenList.removeAt(fromHiddenIdx)
        activeList.add(widget.copy(active = true))
        return true
    }

    @SuppressLint("NotifyDataSetChanged")
    private fun rebuildItems() {
        items.clear()
        items.add(ListItem.SectionHeader(BalgramLocale.tr("Настройки", "Settings"), topDp = 10f))
        items.add(
            ListItem.ToggleRow(
                id = "enabled",
                title = BalgramLocale.tr("Включить Pill Stack", "Enable Pill Stack"),
                checked = PillStackManager.isEnabled(),
                isFirst = true,
                isLast = false
            )
        )
        items.add(
            ListItem.ToggleRow(
                id = "loop",
                title = BalgramLocale.tr("Бесконечная прокрутка", "Infinite loop"),
                checked = PillStackManager.isInfiniteLoop(),
                isFirst = false,
                isLast = true
            )
        )

        items.add(ListItem.SectionHeader(BalgramLocale.tr("Активные виджеты", "Active widgets"), topDp = 18f))
        activeList.forEachIndexed { idx, w ->
            items.add(
                ListItem.WidgetRow(
                    widget = w,
                    isActive = true,
                    isFirst = idx == 0,
                    isLast = false
                )
            )
        }
        items.add(ListItem.AddButton)
        items.add(
            ListItem.Hint(
                BalgramLocale.tr(
                    "Настройте видимые виджеты. Нажмите на виджет, чтобы открыть меню, перетаскивайте за маркер для изменения порядка.",
                    "Configure visible widgets. Tap a widget for options, or drag the handle to reorder."
                )
            )
        )

        items.add(ListItem.SectionHeader(BalgramLocale.tr("Скрытые виджеты", "Hidden widgets"), topDp = 18f))
        if (hiddenList.isEmpty()) {
            items.add(
                ListItem.Hint(
                    BalgramLocale.tr(
                        "Скрытых виджетов нет.",
                        "No hidden widgets."
                    )
                )
            )
        } else {
            hiddenList.forEachIndexed { idx, w ->
                items.add(
                    ListItem.WidgetRow(
                        widget = w,
                        isActive = false,
                        isFirst = idx == 0,
                        isLast = idx == hiddenList.lastIndex
                    )
                )
            }
        }
        adapter?.notifyDataSetChanged()
    }

    private fun showTemplatePickerSheet(context: Context) {
        val sheet = BottomSheet(context, false)
        val sheetBg = BalgramSettingsUi.screenBackgroundColor()
        val cardBg = BalgramSettingsUi.cardBackgroundColor()
        val textPrimary = BalgramSettingsUi.textPrimary()
        val textSecondary = BalgramSettingsUi.textSecondary()

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(sheetBg)
            setPadding(0, AndroidUtilities.dp(6f), 0, AndroidUtilities.dp(18f))
        }

        // Top bar with title + close button
        val topBar = FrameLayout(context).apply {
            setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(8f), AndroidUtilities.dp(12f), AndroidUtilities.dp(10f))
        }
        topBar.addView(
            TextView(context).apply {
                text = BalgramLocale.tr("Новый виджет", "New widget")
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 20f)
                typeface = AndroidUtilities.bold()
                setTextColor(textPrimary)
            },
            LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.START or Gravity.CENTER_VERTICAL)
        )
        val closeBtn = ImageView(context).apply {
            setImageResource(R.drawable.msg_close)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setColorFilter(textSecondary)
            background = BalgramSettingsUi.createRowRipple()
            setPadding(AndroidUtilities.dp(6f), AndroidUtilities.dp(6f), AndroidUtilities.dp(6f), AndroidUtilities.dp(6f))
            setOnClickListener { sheet.dismiss() }
        }
        topBar.addView(
            closeBtn,
            LayoutHelper.createFrame(34, 34, Gravity.END or Gravity.CENTER_VERTICAL)
        )
        root.addView(topBar, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        val scroll = ScrollView(context).apply {
            isVerticalScrollBarEnabled = false
        }
        val gridWrap = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(AndroidUtilities.dp(12f), AndroidUtilities.dp(4f), AndroidUtilities.dp(12f), AndroidUtilities.dp(8f))
        }
        val templates = PillStackPresets.TEMPLATES
        var i = 0
        while (i < templates.size) {
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
            }
            for (c in 0 until 2) {
                val lp = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    if (c == 0) rightMargin = AndroidUtilities.dp(5f) else leftMargin = AndroidUtilities.dp(5f)
                    bottomMargin = AndroidUtilities.dp(10f)
                }
                if (i < templates.size) {
                    val tpl = templates[i]
                    val card = LinearLayout(context).apply {
                        orientation = LinearLayout.VERTICAL
                        background = PureDrawableFactory.createCard(cardBg, 18f)
                        setPadding(
                            AndroidUtilities.dp(14f),
                            AndroidUtilities.dp(14f),
                            AndroidUtilities.dp(14f),
                            AndroidUtilities.dp(14f)
                        )
                        isClickable = true
                        isFocusable = true
                        setOnClickListener {
                            sheet.dismiss()
                            val created = tpl.builder()
                            presentFragment(PillWidgetEditorActivity(existingWidgetId = null, initialDraft = created))
                        }
                    }
                    val badge = PillStackIcons.createBadgeView(
                        context = context,
                        iconKey = tpl.iconKey,
                        colorArgb = tpl.colorArgb,
                        sizeDp = 36f,
                        radiusDp = 11f
                    )
                    card.addView(badge)
                    card.addView(
                        TextView(context).apply {
                            text = tpl.title()
                            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15.5f)
                            typeface = AndroidUtilities.bold()
                            setTextColor(textPrimary)
                            maxLines = 1
                            ellipsize = TextUtils.TruncateAt.END
                        },
                        LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        ).apply { topMargin = AndroidUtilities.dp(12f) }
                    )
                    card.addView(
                        TextView(context).apply {
                            text = tpl.subtitle()
                            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
                            setTextColor(textSecondary)
                            maxLines = 1
                            ellipsize = TextUtils.TruncateAt.END
                        },
                        LinearLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        ).apply { topMargin = AndroidUtilities.dp(2f) }
                    )
                    row.addView(card, lp)
                } else {
                    row.addView(View(context), lp)
                }
                i++
            }
            gridWrap.addView(row)
        }
        gridWrap.addView(
            TextView(context).apply {
                text = BalgramLocale.tr(
                    "Шаблон — обычный виджет: после создания в нём можно изменить что угодно.",
                    "Templates are regular widgets: you can edit anything after creation."
                )
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
                setTextColor(textSecondary)
                setPadding(AndroidUtilities.dp(6f), AndroidUtilities.dp(4f), AndroidUtilities.dp(6f), AndroidUtilities.dp(8f))
            }
        )
        scroll.addView(gridWrap)
        root.addView(scroll, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        sheet.setCustomView(root)
        sheet.setBackgroundColor(sheetBg)
        sheet.setApplyBottomPadding(true)
        sheet.fixNavigationBar(sheetBg)
        sheet.show()
    }

    private fun showWidgetActions(context: Context, widget: PillWidget) {
        val toggleLabel = if (widget.active) {
            BalgramLocale.tr("Скрыть из поиска", "Hide from search")
        } else {
            BalgramLocale.tr("Показать в поиске", "Show in search")
        }
        val options = arrayOf(
            toggleLabel,
            BalgramLocale.tr("Изменить", "Edit"),
            BalgramLocale.tr("Обновить", "Refresh"),
            BalgramLocale.tr("Дублировать", "Duplicate"),
            BalgramLocale.tr("Удалить", "Delete")
        )
        AlertDialog.Builder(context)
            .setTitle(widget.displayName(BalgramLocale.isRussian()))
            .setItems(options) { _, which ->
                when (which) {
                    0 -> {
                        PillStackManager.setWidgetActive(widget.id, !widget.active)
                        if (!widget.active && !PillStackManager.isEnabled()) {
                            PillStackManager.setEnabled(true)
                        }
                        reloadFromStore()
                    }
                    1 -> presentFragment(PillWidgetEditorActivity(existingWidgetId = widget.id))
                    2 -> {
                        PillStackManager.refreshWidget(widget, force = true)
                        Toast.makeText(
                            context,
                            BalgramLocale.tr("Обновление…", "Refreshing…"),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    3 -> {
                        val copy = widget.copy(
                            id = "dup_${System.nanoTime()}",
                            name = "${widget.name} (2)",
                            nameEn = "${widget.displayName(false)} (2)"
                        )
                        PillStackManager.upsertWidget(copy)
                        reloadFromStore()
                    }
                    4 -> {
                        PillStackManager.deleteWidget(widget.id)
                        reloadFromStore()
                    }
                }
            }
            .show()
    }

    private fun makeCardCornerBg(isFirst: Boolean, isLast: Boolean): GradientDrawable {
        val r = if (BalgramSettingsUi.isOldClassic()) 0f else AndroidUtilities.dpf2(16f)
        val top = if (isFirst) r else 0f
        val bot = if (isLast) r else 0f
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(BalgramSettingsUi.cardBackgroundColor())
            cornerRadii = floatArrayOf(top, top, top, top, bot, bot, bot, bot)
        }
    }

    private inner class StackAdapter(private val ctx: Context) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

        private val TYPE_HEADER = 0
        private val TYPE_TOGGLE = 1
        private val TYPE_ADD = 2
        private val TYPE_HINT = 3
        private val TYPE_WIDGET = 4

        override fun getItemCount(): Int = items.size

        override fun getItemViewType(position: Int): Int = when (items[position]) {
            is ListItem.SectionHeader -> TYPE_HEADER
            is ListItem.ToggleRow -> TYPE_TOGGLE
            is ListItem.AddButton -> TYPE_ADD
            is ListItem.Hint -> TYPE_HINT
            is ListItem.WidgetRow -> TYPE_WIDGET
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val view: View = when (viewType) {
                TYPE_HEADER -> TextView(ctx).apply {
                    setTextSize(TypedValue.COMPLEX_UNIT_DIP, BalgramSettingsUi.SECTION_HEADER_SP)
                    typeface = AndroidUtilities.bold()
                    layoutParams = RecyclerView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                }
                TYPE_HINT -> TextView(ctx).apply {
                    setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.8f)
                    setLineSpacing(AndroidUtilities.dpf2(1.5f), 1f)
                    layoutParams = RecyclerView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                }
                else -> LinearLayout(ctx).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = RecyclerView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                }
            }
            return object : RecyclerView.ViewHolder(view) {}
        }

        @SuppressLint("ClickableViewAccessibility")
        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            val margin = BalgramSettingsUi.sideMarginPx()
            val accent = BalgramSettingsUi.accentColor()
            val textPrimary = BalgramSettingsUi.textPrimary()
            val textSecondary = BalgramSettingsUi.textSecondary()

            when (val item = items[position]) {
                is ListItem.SectionHeader -> {
                    val tv = holder.itemView as TextView
                    tv.text = item.title
                    tv.setTextColor(accent)
                    tv.setPadding(
                        margin + AndroidUtilities.dp(16f),
                        AndroidUtilities.dp(item.topDp),
                        margin + AndroidUtilities.dp(16f),
                        AndroidUtilities.dp(7f)
                    )
                }
                is ListItem.Hint -> {
                    val tv = holder.itemView as TextView
                    tv.text = item.text
                    tv.setTextColor(textSecondary)
                    tv.setPadding(
                        margin + AndroidUtilities.dp(16f),
                        AndroidUtilities.dp(7f),
                        margin + AndroidUtilities.dp(16f),
                        AndroidUtilities.dp(4f)
                    )
                }
                is ListItem.ToggleRow -> {
                    val wrap = holder.itemView as LinearLayout
                    wrap.removeAllViews()
                    (wrap.layoutParams as RecyclerView.LayoutParams).setMargins(margin, 0, margin, 0)
                    wrap.background = makeCardCornerBg(item.isFirst, item.isLast)
                    wrap.clipToOutline = !BalgramSettingsUi.isOldClassic()
                    var currentChecked = item.checked

                    val row = LinearLayout(ctx).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                        background = BalgramSettingsUi.createRowRipple()
                        minimumHeight = AndroidUtilities.dp(54f)
                        setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(11f), AndroidUtilities.dp(16f), AndroidUtilities.dp(11f))
                    }
                    row.addView(TextView(ctx).apply {
                        text = item.title
                        setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f)
                        setTextColor(textPrimary)
                        maxLines = 1
                        ellipsize = TextUtils.TruncateAt.END
                    }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

                    val sw = Switch(ctx).apply {
                        setColors(
                            Theme.key_switchTrack,
                            Theme.key_switchTrackChecked,
                            Theme.key_windowBackgroundWhite,
                            Theme.key_windowBackgroundWhite
                        )
                        setChecked(currentChecked, false)
                        isClickable = false
                        isFocusable = false
                    }
                    row.addView(sw, LinearLayout.LayoutParams(AndroidUtilities.dp(40f), AndroidUtilities.dp(24f)).apply {
                        leftMargin = AndroidUtilities.dp(12f)
                    })
                    row.setOnClickListener {
                        currentChecked = !currentChecked
                        sw.setChecked(currentChecked, true)
                        if (item.id == "enabled") {
                            PillStackManager.setEnabled(currentChecked)
                        } else {
                            PillStackManager.setInfiniteLoop(currentChecked)
                        }
                    }
                    wrap.addView(row)
                    if (!item.isLast) wrap.addView(BalgramSettingsUi.createDivider(ctx, 16f))
                }
                is ListItem.AddButton -> {
                    val wrap = holder.itemView as LinearLayout
                    wrap.removeAllViews()
                    (wrap.layoutParams as RecyclerView.LayoutParams).setMargins(margin, 0, margin, 0)
                    val isFirst = activeList.isEmpty()
                    wrap.background = makeCardCornerBg(isFirst = isFirst, isLast = true)
                    wrap.clipToOutline = !BalgramSettingsUi.isOldClassic()

                    val row = LinearLayout(ctx).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                        background = BalgramSettingsUi.createRowRipple()
                        minimumHeight = AndroidUtilities.dp(54f)
                        setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(12f), AndroidUtilities.dp(16f), AndroidUtilities.dp(12f))
                        setOnClickListener { showTemplatePickerSheet(ctx) }
                    }
                    val plusCircle = FrameLayout(ctx).apply {
                        background = PureDrawableFactory.createCircle(accent)
                        addView(
                            ImageView(ctx).apply {
                                setImageResource(R.drawable.msg_add)
                                scaleType = ImageView.ScaleType.CENTER_INSIDE
                                setColorFilter(BalgramSettingsUi.onAccentColor(accent))
                            },
                            LayoutHelper.createFrame(16, 16, Gravity.CENTER)
                        )
                    }
                    row.addView(plusCircle, LinearLayout.LayoutParams(AndroidUtilities.dp(24f), AndroidUtilities.dp(24f)).apply {
                        rightMargin = AndroidUtilities.dp(14f)
                    })
                    row.addView(TextView(ctx).apply {
                        text = BalgramLocale.tr("Создать виджет", "Create widget")
                        setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f)
                        typeface = AndroidUtilities.bold()
                        setTextColor(accent)
                    })
                    wrap.addView(row)
                }
                is ListItem.WidgetRow -> {
                    val wrap = holder.itemView as LinearLayout
                    wrap.removeAllViews()
                    (wrap.layoutParams as RecyclerView.LayoutParams).setMargins(margin, 0, margin, 0)
                    wrap.background = makeCardCornerBg(item.isFirst, item.isLast)
                    wrap.clipToOutline = !BalgramSettingsUi.isOldClassic()

                    val widget = item.widget
                    val state = PillStackManager.getState(widget)
                    val row = LinearLayout(ctx).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                        background = BalgramSettingsUi.createRowRipple()
                        minimumHeight = AndroidUtilities.dp(58f)
                        setPadding(AndroidUtilities.dp(14f), AndroidUtilities.dp(10f), AndroidUtilities.dp(10f), AndroidUtilities.dp(10f))
                        setOnClickListener { showWidgetActions(ctx, widget) }
                    }

                    val badge = PillStackIcons.createBadgeView(
                        context = ctx,
                        iconKey = widget.iconKey,
                        colorArgb = widget.colorArgb,
                        sizeDp = 34f,
                        radiusDp = 10f
                    )
                    row.addView(badge, LinearLayout.LayoutParams(AndroidUtilities.dp(34f), AndroidUtilities.dp(34f)).apply {
                        rightMargin = AndroidUtilities.dp(14f)
                    })

                    val textCol = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
                    textCol.addView(TextView(ctx).apply {
                        text = widget.displayName(BalgramLocale.isRussian())
                        setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f)
                        setTextColor(textPrimary)
                        maxLines = 1
                        ellipsize = TextUtils.TruncateAt.END
                    })
                    if (state.text.isNotBlank() && state.text != "—") {
                        textCol.addView(TextView(ctx).apply {
                            text = state.text
                            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
                            setTextColor(textSecondary)
                            maxLines = 1
                            ellipsize = TextUtils.TruncateAt.END
                        })
                    }
                    row.addView(textCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

                    // Two-bar drag handle ("=") matching reference screenshot 5
                    val handle = LinearLayout(ctx).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER
                        val barColor = PureThemePalette.withAlpha(textSecondary, 0x99)
                        addView(View(ctx).apply { background = PureDrawableFactory.createPill(barColor, 1f) },
                            LinearLayout.LayoutParams(AndroidUtilities.dp(16f), AndroidUtilities.dp(2f)))
                        addView(View(ctx).apply { background = PureDrawableFactory.createPill(barColor, 1f) },
                            LinearLayout.LayoutParams(AndroidUtilities.dp(16f), AndroidUtilities.dp(2f)).apply {
                                topMargin = AndroidUtilities.dp(4f)
                            })
                        setPadding(AndroidUtilities.dp(10f), AndroidUtilities.dp(10f), AndroidUtilities.dp(10f), AndroidUtilities.dp(10f))
                        setOnTouchListener { _, ev ->
                            if (ev.actionMasked == MotionEvent.ACTION_DOWN) {
                                touchHelper?.startDrag(holder)
                            }
                            false
                        }
                    }
                    row.addView(handle, LinearLayout.LayoutParams(AndroidUtilities.dp(40f), AndroidUtilities.dp(40f)))

                    wrap.addView(row)
                    if (!item.isLast) wrap.addView(BalgramSettingsUi.createDivider(ctx, 62f))
                }
            }
        }
    }
}
