package com.balgram.pure.wallet

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Editable
import android.text.TextPaint
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.ui.common.BalgramSettingsUi
import com.balgram.pure.ui.theme.PureDrawableFactory
import com.balgram.pure.ui.theme.PureThemePalette
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.NotificationCenter
import org.telegram.messenger.R
import org.telegram.messenger.UserConfig
import org.telegram.messenger.UserObject
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.LayoutHelper
import org.telegram.ui.Wallet.GramWallet
import java.util.Locale
import java.util.UUID
import kotlin.math.hypot

/**
 * Interactive visual customizer for the TON/GRAM wallet card in profile ("Оформление карты кошелька").
 * - 10 gradient presets + custom 2-color HEX picker
 * - Soft glass/metallic sheen toggle
 * - Sticker & minimal decal palette with direct finger dragging, size & rotation sliders, delete, and reset all
 */
class WalletCardCustomizerActivity : BaseFragment() {

    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null
    private var previewView: EditableWalletCardPreview? = null

    private var draftPresetId: String = "ton_blue"
    private var draftStartColor: Int = 0xFF006EDB.toInt()
    private var draftEndColor: Int = 0xFF008AF5.toInt()
    private var draftSheen: Boolean = true
    private val draftStickers = ArrayList<BalgramWalletCardConfig.CardSticker>()
    private var selectedStickerId: String? = null

    private var stickerControlsCard: LinearLayout? = null

    override fun onFragmentCreate(): Boolean {
        val cur = BalgramWalletCardConfig.getStyle()
        draftPresetId = cur.presetId
        draftStartColor = cur.startColor
        draftEndColor = cur.endColor
        draftSheen = cur.sheenEnabled
        draftStickers.clear()
        cur.stickers.forEach { draftStickers.add(it.copy()) }
        return super.onFragmentCreate()
    }

    override fun onResume() {
        super.onResume()
        parentActivity?.let { rebuildUi(it) }
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle(BalgramLocale.tr("Оформление карты кошелька", "Wallet Card Design"))
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                if (id == -1) finishFragment()
            }
        })

        val (scroll, content) = BalgramSettingsUi.createScrollRoot(context, actionBar, bottomExtraDp = 32)
        rootScroll = scroll
        contentLayout = content
        fragmentView = scroll

        rebuildUi(context)
        return scroll
    }

    private fun currentDraftStyle(enabled: Boolean = true) = BalgramWalletCardConfig.WalletCardStyle(
        enabled = enabled,
        presetId = draftPresetId,
        startColor = draftStartColor,
        endColor = draftEndColor,
        sheenEnabled = draftSheen,
        stickers = draftStickers.map { it.copy() }
    )

    private fun refreshPreview() {
        previewView?.setStyle(currentDraftStyle(true), selectedStickerId)
    }

    private fun rebuildUi(context: Context) {
        val container = contentLayout ?: return
        container.removeAllViews()
        actionBar?.setTitle(BalgramLocale.tr("Оформление карты кошелька", "Wallet Card Design"))
        BalgramSettingsUi.refreshScaffold(rootScroll, actionBar)

        val accent = BalgramSettingsUi.accentColor()
        val onAccent = BalgramSettingsUi.onAccentColor(accent)
        val textPrimary = BalgramSettingsUi.textPrimary()
        val textSecondary = BalgramSettingsUi.textSecondary()
        val m = BalgramSettingsUi.sideMarginPx()

        // 1. Live Interactive Preview Card
        val user = UserConfig.getInstance(currentAccount).currentUser
        val holderName = (if (user != null) UserObject.getUserName(user) else "OWNER").uppercase(Locale.ROOT)
        val wallet = try { GramWallet.getInstance(currentAccount) } catch (_: Throwable) { null }
        val balanceText = if (wallet != null && wallet.isReady) {
            GramWallet.formatGramsBalance(wallet.balance, false) + " GRAM"
        } else {
            "0.099 GRAM"
        }
        val usdText = if (wallet != null && wallet.isReady) {
            wallet.formatCurrency(wallet.balance)?.toString().takeUnless { it.isNullOrBlank() } ?: "$0.07"
        } else {
            "$0.07"
        }
        val addressText = if (wallet != null && !wallet.address.isNullOrBlank()) {
            wallet.address.uppercase(Locale.ROOT)
        } else {
            "UQB79ZWO0P5LHCXSW887IU3Q4FZ0YKMMENFAJSPM4AZZEQE"
        }

        val previewWrap = FrameLayout(context).apply {
            setPadding(m + AndroidUtilities.dp(4f), AndroidUtilities.dp(12f), m + AndroidUtilities.dp(4f), AndroidUtilities.dp(6f))
        }
        val preview = EditableWalletCardPreview(
            context = context,
            holderName = holderName,
            balanceText = balanceText,
            usdText = usdText,
            addressText = addressText,
            onRequestDisallowScroll = { disallow ->
                rootScroll?.requestDisallowInterceptTouchEvent(disallow)
            },
            onStickerSelected = { id ->
                if (selectedStickerId != id) {
                    selectedStickerId = id
                    rebuildStickerControls(context)
                }
                refreshPreview()
            },
            onStickerMoved = { id, xNorm, yNorm ->
                draftStickers.firstOrNull { it.id == id }?.let {
                    it.xNorm = xNorm
                    it.yNorm = yNorm
                }
            }
        )
        previewView = preview
        preview.setStyle(currentDraftStyle(true), selectedStickerId)
        previewWrap.addView(preview, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.CENTER
        ))
        container.addView(previewWrap)

        container.addView(
            BalgramSettingsUi.createHintText(
                context,
                BalgramLocale.tr(
                    "Перетаскивайте стикеры прямо по карте пальцем. Нажмите на стикер, чтобы изменить размер, поворот или удалить.",
                    "Drag stickers directly on the card. Tap a sticker to resize, rotate, or delete it."
                ),
                topDp = 2f,
                bottomDp = 4f
            )
        )

        // Selected Sticker Controls Card (appears dynamically when a sticker is tapped)
        val scCard = BalgramSettingsUi.createCard(context)
        stickerControlsCard = scCard
        container.addView(scCard, BalgramSettingsUi.createCardLp(topDp = 4f, bottomDp = 2f))
        rebuildStickerControls(context)

        // 2. Gradient Presets (10 named presets)
        container.addView(
            BalgramSettingsUi.createSectionHeader(
                context,
                BalgramLocale.tr("Градиенты карты", "Card Gradients"),
                topDp = 12f
            )
        )
        val presetsCard = BalgramSettingsUi.createCard(context)
        val hScroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            setPadding(AndroidUtilities.dp(12f), AndroidUtilities.dp(12f), AndroidUtilities.dp(12f), AndroidUtilities.dp(12f))
            clipToPadding = false
        }
        val presetsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        BalgramWalletCardConfig.PRESETS.forEach { preset ->
            val selected = preset.id == draftPresetId
            val item = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(AndroidUtilities.dp(5f), AndroidUtilities.dp(2f), AndroidUtilities.dp(5f), AndroidUtilities.dp(2f))
                setOnClickListener {
                    draftPresetId = preset.id
                    draftStartColor = preset.startColor
                    draftEndColor = preset.endColor
                    draftSheen = preset.defaultSheen
                    rebuildUi(context)
                }
            }
            val swatch = FrameLayout(context).apply {
                background = android.graphics.drawable.GradientDrawable(
                    android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                    intArrayOf(preset.startColor, preset.endColor)
                ).apply {
                    cornerRadius = AndroidUtilities.dp(10f).toFloat()
                    if (selected) {
                        setStroke(AndroidUtilities.dp(2.5f), accent)
                    } else if (preset.id == "minimal_white") {
                        setStroke(AndroidUtilities.dp(1f), 0x44000000)
                    }
                }
                if (selected) {
                    addView(TextView(context).apply {
                        text = "✓"
                        setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f)
                        typeface = AndroidUtilities.bold()
                        setTextColor(if (preset.id == "minimal_white") 0xFF0F172A.toInt() else Color.WHITE)
                        gravity = Gravity.CENTER
                    }, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT.toFloat()))
                }
            }
            item.addView(swatch, LinearLayout.LayoutParams(AndroidUtilities.dp(62f), AndroidUtilities.dp(40f)))
            item.addView(TextView(context).apply {
                text = preset.title
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11f)
                typeface = if (selected) AndroidUtilities.bold() else Typeface.DEFAULT
                setTextColor(if (selected) accent else textSecondary)
                maxLines = 1
                gravity = Gravity.CENTER
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = AndroidUtilities.dp(5f)
            })
            presetsRow.addView(item, LinearLayout.LayoutParams(AndroidUtilities.dp(76f), ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        hScroll.addView(presetsRow)
        presetsCard.addView(hScroll)
        presetsCard.addView(BalgramSettingsUi.createDivider(context))

        // Custom 2 HEX Colors
        presetsCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Цвет 1 (HEX)", "Color 1 (HEX)"),
                value = PureThemePalette.formatHexColor(draftStartColor),
                valueColor = accent,
                showDivider = true
            ) {
                showHexPickerDialog(context, BalgramLocale.tr("Первый цвет градиента", "First gradient color"), draftStartColor) { picked ->
                    draftPresetId = "custom"
                    draftStartColor = picked
                    rebuildUi(context)
                }
            }
        )
        presetsCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Цвет 2 (HEX)", "Color 2 (HEX)"),
                value = PureThemePalette.formatHexColor(draftEndColor),
                valueColor = accent,
                showDivider = true
            ) {
                showHexPickerDialog(context, BalgramLocale.tr("Второй цвет градиента", "Second gradient color"), draftEndColor) { picked ->
                    draftPresetId = "custom"
                    draftEndColor = picked
                    rebuildUi(context)
                }
            }
        )
        presetsCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Стеклянный / металлический блик", "Glass / metallic sheen"),
                subtitle = BalgramLocale.tr(
                    "Мягкий радиальный свет, перелив и искорки",
                    "Soft radial glow, specular sweep, and subtle sparkles"
                ),
                checked = draftSheen,
                showDivider = false
            ) { on ->
                draftSheen = on
                refreshPreview()
            }
        )
        BalgramSettingsUi.addCardWithEdges(container, presetsCard)

        // 3. Stickers & Decals Palette
        container.addView(
            BalgramSettingsUi.createSectionHeader(
                context,
                BalgramLocale.tr("Стикеры и декали", "Stickers & Decals")
            )
        )
        val stickersCard = BalgramSettingsUi.createCard(context).apply {
            setPadding(AndroidUtilities.dp(10f), AndroidUtilities.dp(12f), AndroidUtilities.dp(10f), AndroidUtilities.dp(12f))
        }
        val palette = BalgramWalletCardConfig.STICKER_PALETTE
        val cols = 6
        var idx = 0
        while (idx < palette.size) {
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
            }
            for (c in 0 until cols) {
                if (idx < palette.size) {
                    val glyph = palette[idx]
                    val tile = TextView(context).apply {
                        text = glyph
                        setTextSize(TypedValue.COMPLEX_UNIT_DIP, 22f)
                        gravity = Gravity.CENTER
                        background = PureDrawableFactory.createRoundedRipple(
                            PureThemePalette.withAlpha(textPrimary, if (BalgramSettingsUi.isDark()) 0x12 else 0x07),
                            BalgramSettingsUi.selectorColor(),
                            12f
                        )
                        setPadding(0, AndroidUtilities.dp(8f), 0, AndroidUtilities.dp(8f))
                        setOnClickListener {
                            if (draftStickers.size >= 16) {
                                Toast.makeText(
                                    context,
                                    BalgramLocale.tr("Максимум 16 стикеров на карте", "Maximum 16 stickers on a card"),
                                    Toast.LENGTH_SHORT
                                ).show()
                                return@setOnClickListener
                            }
                            val jitter = (draftStickers.size % 5 - 2) * 0.055f
                            val newSticker = BalgramWalletCardConfig.CardSticker(
                                id = UUID.randomUUID().toString(),
                                glyph = glyph,
                                xNorm = (0.5f + jitter).coerceIn(0.15f, 0.85f),
                                yNorm = (0.48f - jitter * 0.6f).coerceIn(0.18f, 0.82f),
                                scale = 1.0f,
                                rotation = 0f
                            )
                            draftStickers.add(newSticker)
                            selectedStickerId = newSticker.id
                            rebuildStickerControls(context)
                            refreshPreview()
                        }
                    }
                    row.addView(tile, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                        setMargins(AndroidUtilities.dp(3f), AndroidUtilities.dp(3f), AndroidUtilities.dp(3f), AndroidUtilities.dp(3f))
                    })
                } else {
                    row.addView(View(context), LinearLayout.LayoutParams(0, 1, 1f))
                }
                idx++
            }
            stickersCard.addView(row)
        }
        BalgramSettingsUi.addCardWithEdges(container, stickersCard)

        // 4. Save & Reset Buttons
        container.addView(
            BalgramSettingsUi.createPrimaryButton(
                context = context,
                label = BalgramLocale.tr("Сохранить и применить", "Save & Apply"),
                bgColor = accent,
                fgColor = onAccent
            ) {
                BalgramWalletCardConfig.save(currentDraftStyle(enabled = true))
                NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.reloadInterface)
                Toast.makeText(
                    context,
                    BalgramLocale.tr("Оформление карты сохранено", "Wallet card design saved"),
                    Toast.LENGTH_SHORT
                ).show()
                finishFragment()
            },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                setMargins(m, AndroidUtilities.dp(18f), m, AndroidUtilities.dp(8f))
            }
        )

        val resetCard = BalgramSettingsUi.createCard(context)
        resetCard.addView(
            BalgramSettingsUi.createActionRow(
                context = context,
                title = BalgramLocale.tr("Сбросить всё", "Reset all"),
                subtitle = BalgramLocale.tr(
                    "Вернуть стандартную синюю карту и убрать все стикеры",
                    "Restore default blue card and remove all stickers"
                ),
                titleColor = BalgramSettingsUi.dangerColor(),
                showDivider = false
            ) {
                AlertDialog.Builder(context)
                    .setTitle(BalgramLocale.tr("Сбросить оформление карты?", "Reset wallet card design?"))
                    .setMessage(
                        BalgramLocale.tr(
                            "Карта вернётся к стандартному виду, а все наклеенные стикеры будут удалены.",
                            "The card will return to stock appearance and all stickers will be removed."
                        )
                    )
                    .setPositiveButton(BalgramLocale.tr("Сбросить", "Reset")) { _, _ ->
                        BalgramWalletCardConfig.reset()
                        draftPresetId = "ton_blue"
                        draftStartColor = 0xFF006EDB.toInt()
                        draftEndColor = 0xFF008AF5.toInt()
                        draftSheen = true
                        draftStickers.clear()
                        selectedStickerId = null
                        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.reloadInterface)
                        Toast.makeText(
                            context,
                            BalgramLocale.tr("Карта сброшена к стандарту", "Card reset to default"),
                            Toast.LENGTH_SHORT
                        ).show()
                        rebuildUi(context)
                    }
                    .setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
                    .show()
            }
        )
        BalgramSettingsUi.addCardWithEdges(container, resetCard, topDp = 4f, bottomDp = 8f)
    }

    private fun rebuildStickerControls(context: Context) {
        val card = stickerControlsCard ?: return
        card.removeAllViews()
        val selected = draftStickers.firstOrNull { it.id == selectedStickerId }
        if (selected == null) {
            card.visibility = View.GONE
            return
        }
        card.visibility = View.VISIBLE

        val accent = BalgramSettingsUi.accentColor()
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(10f), AndroidUtilities.dp(12f), AndroidUtilities.dp(2f))
        }
        header.addView(TextView(context).apply {
            text = BalgramLocale.trFmt("Стикер %s", "Sticker %s", selected.glyph)
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15.5f)
            typeface = AndroidUtilities.bold()
            setTextColor(BalgramSettingsUi.textPrimary())
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        header.addView(
            BalgramSettingsUi.createSecondaryButton(
                context,
                BalgramLocale.tr("Удалить стикер", "Remove"),
                BalgramSettingsUi.dangerColor()
            ) {
                draftStickers.removeAll { it.id == selected.id }
                selectedStickerId = null
                rebuildStickerControls(context)
                refreshPreview()
            }
        )
        card.addView(header)

        var sizeRef: TextView? = null
        val (sizeRow, sizeTv) = BalgramSettingsUi.createSliderRow(
            context = context,
            title = BalgramLocale.tr("Размер", "Size"),
            valueText = String.format(Locale.US, "%.1fx", selected.scale),
            min = 40,
            max = 260,
            current = (selected.scale * 100f).toInt(),
            accent = accent
        ) { pct ->
            selected.scale = pct / 100f
            sizeRef?.text = String.format(Locale.US, "%.1fx", selected.scale)
            refreshPreview()
        }
        sizeRef = sizeTv
        card.addView(sizeRow)

        var rotRef: TextView? = null
        val (rotRow, rotTv) = BalgramSettingsUi.createSliderRow(
            context = context,
            title = BalgramLocale.tr("Поворот", "Rotation"),
            valueText = "${selected.rotation.toInt()}°",
            min = -180,
            max = 180,
            current = selected.rotation.toInt(),
            accent = accent
        ) { deg ->
            selected.rotation = deg.toFloat()
            rotRef?.text = "${deg}°"
            refreshPreview()
        }
        rotRef = rotTv
        card.addView(rotRow)
    }

    private fun showHexPickerDialog(context: Context, title: String, initial: Int, onPicked: (Int) -> Unit) {
        val wrap = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(AndroidUtilities.dp(20f), AndroidUtilities.dp(10f), AndroidUtilities.dp(20f), AndroidUtilities.dp(4f))
        }
        val preview = View(context).apply {
            background = PureDrawableFactory.createCircleWithStroke(initial, 0x33000000, 1f)
        }
        val input = EditText(context).apply {
            setText(PureThemePalette.formatHexColor(initial))
            setSelection(text.length)
            hint = "#10B981"
            setSingleLine(true)
            setTextColor(Theme.getColor(Theme.key_dialogTextBlack))
            setHintTextColor(Theme.getColor(Theme.key_dialogTextHint))
        }
        input.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val c = PureThemePalette.parseHexColor(s?.toString() ?: "")
                if (c != null) {
                    preview.background = PureDrawableFactory.createCircleWithStroke(c, 0x33000000, 1f)
                }
            }
        })
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(preview, LinearLayout.LayoutParams(AndroidUtilities.dp(34f), AndroidUtilities.dp(34f)).apply {
                rightMargin = AndroidUtilities.dp(12f)
            })
            addView(input, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }
        wrap.addView(row)

        AlertDialog.Builder(context)
            .setTitle(title)
            .setView(wrap)
            .setPositiveButton(BalgramLocale.tr("Применить", "Apply")) { _, _ ->
                val c = PureThemePalette.parseHexColor(input.text?.toString().orEmpty())
                if (c != null) {
                    onPicked(c)
                } else {
                    Toast.makeText(
                        context,
                        BalgramLocale.tr("Неверный HEX-код (пример: #10B981)", "Invalid HEX color (example: #10B981)"),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            .setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
            .show()
    }

    /**
     * Interactive 1.64:1 wallet card preview supporting free finger dragging of stickers.
     */
    private class EditableWalletCardPreview(
        context: Context,
        private val holderName: String,
        private val balanceText: String,
        private val usdText: String,
        private val addressText: String,
        private val onRequestDisallowScroll: (Boolean) -> Unit,
        private val onStickerSelected: (String?) -> Unit,
        private val onStickerMoved: (String, Float, Float) -> Unit
    ) : View(context) {

        private var style = BalgramWalletCardConfig.WalletCardStyle(enabled = true)
        private var selectedId: String? = null
        private var draggingId: String? = null
        private var dragOffsetX = 0f
        private var dragOffsetY = 0f

        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val rect = RectF()
        private val qrRect = RectF()
        private val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG)
        private val stickerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
        }
        private val selectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = AndroidUtilities.dpf2(1.8f)
        }

        fun setStyle(next: BalgramWalletCardConfig.WalletCardStyle, selected: String?) {
            style = next
            selectedId = selected
            invalidate()
        }

        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val w = MeasureSpec.getSize(widthMeasureSpec)
            val h = (w / 1.64f).toInt().coerceAtLeast(AndroidUtilities.dp(150f))
            setMeasuredDimension(w, h)
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            if (width <= 0 || height <= 0) return false
            val x = event.x
            val y = event.y
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    val hit = hitTestSticker(x, y)
                    if (hit != null) {
                        draggingId = hit.id
                        dragOffsetX = x - hit.xNorm * width
                        dragOffsetY = y - hit.yNorm * height
                        selectedId = hit.id
                        onRequestDisallowScroll(true)
                        onStickerSelected(hit.id)
                        invalidate()
                        return true
                    } else if (selectedId != null) {
                        selectedId = null
                        onStickerSelected(null)
                        invalidate()
                    }
                    return false
                }
                MotionEvent.ACTION_MOVE -> {
                    val id = draggingId ?: return false
                    val s = style.stickers.firstOrNull { it.id == id } ?: return false
                    val nx = ((x - dragOffsetX) / width.toFloat()).coerceIn(0.06f, 0.94f)
                    val ny = ((y - dragOffsetY) / height.toFloat()).coerceIn(0.08f, 0.92f)
                    s.xNorm = nx
                    s.yNorm = ny
                    onStickerMoved(id, nx, ny)
                    invalidate()
                    return true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    if (draggingId != null) {
                        draggingId = null
                        onRequestDisallowScroll(false)
                        return true
                    }
                }
            }
            return super.onTouchEvent(event)
        }

        private fun hitTestSticker(x: Float, y: Float): BalgramWalletCardConfig.CardSticker? {
            val baseSize = height * 0.17f
            for (i in style.stickers.indices.reversed()) {
                val s = style.stickers[i]
                val cx = s.xNorm * width
                val cy = s.yNorm * height
                val radius = (baseSize * s.scale * 0.68f).coerceAtLeast(AndroidUtilities.dp(22f).toFloat())
                if (hypot(x - cx, y - cy) <= radius) return s
            }
            return null
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            if (w <= 0f || h <= 0f) return
            val radius = w * (25.2f / 336f)
            val isLight = BalgramWalletCardConfig.isLightSurface(style)
            val primaryInk = if (isLight) 0xFF0F172A.toInt() else Color.WHITE
            val secondaryInk = if (isLight) 0xFF475569.toInt() else PureThemePalette.withAlpha(Color.WHITE, 0xCC)

            // Card clip & custom surface
            val save = canvas.save()
            val clipPath = android.graphics.Path().apply {
                rect.set(0f, 0f, w, h)
                addRoundRect(rect, radius, radius, android.graphics.Path.Direction.CW)
            }
            canvas.clipPath(clipPath)
            drawPreviewSurface(canvas, w, h, isLight)

            // Stickers layer (drawn below crisp balance/holder ink, just like the real card!)
            val baseSize = h * 0.17f
            for (s in style.stickers) {
                val cx = s.xNorm * w
                val cy = s.yNorm * h
                canvas.save()
                canvas.translate(cx, cy)
                canvas.rotate(s.rotation)
                stickerPaint.textSize = baseSize * s.scale
                val fm = stickerPaint.fontMetrics
                val baseline = -(fm.ascent + fm.descent) * 0.5f
                canvas.drawText(s.glyph, 0f, baseline, stickerPaint)
                if (s.id == selectedId) {
                    val boxR = baseSize * s.scale * 0.66f
                    selectionPaint.color = if (isLight) 0xCC0F172A.toInt() else 0xE6FFFFFF.toInt()
                    canvas.drawRoundRect(-boxR, -boxR, boxR, boxR, AndroidUtilities.dpf2(8f), AndroidUtilities.dpf2(8f), selectionPaint)
                }
                canvas.restore()
            }

            // Card text elements mimicking the real Telegram wallet card reference
            val scale = w / 336f
            textPaint.color = primaryInk
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textPaint.textSize = 22f * scale
            canvas.drawText("◆ $balanceText", 24f * scale, 92f * scale, textPaint)

            textPaint.color = secondaryInk
            textPaint.typeface = Typeface.DEFAULT
            textPaint.textSize = 13.5f * scale
            canvas.drawText(usdText, 24f * scale, 114f * scale, textPaint)

            textPaint.color = primaryInk
            textPaint.typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textPaint.textSize = 12.5f * scale
            canvas.drawText(holderName, 24f * scale, h - 20f * scale, textPaint)

            // Silver QR chip
            qrRect.set(w - 94f * scale, 74f * scale, w - 46f * scale, 110f * scale)
            paint.shader = LinearGradient(
                qrRect.left, qrRect.top, qrRect.right, qrRect.bottom,
                intArrayOf(0xFFE5E7EB.toInt(), 0xFF9CA3AF.toInt(), 0xFFF3F4F6.toInt()),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawRoundRect(qrRect, 8f * scale, 8f * scale, paint)
            paint.shader = null
            paint.color = 0xFF1F2937.toInt()
            val qm = 10f * scale
            val qb = 5.5f * scale
            canvas.drawRect(qrRect.centerX() - qm, qrRect.centerY() - qm + 1f * scale, qrRect.centerX() - qm + qb, qrRect.centerY() - qm + qb + 1f * scale, paint)
            canvas.drawRect(qrRect.centerX() + qm - qb, qrRect.centerY() - qm + 1f * scale, qrRect.centerX() + qm, qrRect.centerY() - qm + qb + 1f * scale, paint)
            canvas.drawRect(qrRect.centerX() - qm, qrRect.centerY() + qm - qb - 1f * scale, qrRect.centerX() - qm + qb, qrRect.centerY() + qm - 1f * scale, paint)
            canvas.drawRect(qrRect.centerX() + qm - qb, qrRect.centerY() + qm - qb - 1f * scale, qrRect.centerX() + qm, qrRect.centerY() + qm - 1f * scale, paint)

            // Subtle vertical engraved address
            val shortAddr = if (addressText.length >= 24) addressText.substring(0, 24) else addressText
            val line1 = shortAddr.chunked(4).take(3).joinToString(" ")
            val line2 = shortAddr.chunked(4).drop(3).take(3).joinToString(" ")
            canvas.save()
            canvas.translate(w - 22f * scale, h * 0.5f)
            canvas.rotate(90f)
            textPaint.color = if (isLight) 0x550F172A else 0x55FFFFFF
            textPaint.typeface = Typeface.MONOSPACE
            textPaint.textSize = 8.5f * scale
            textPaint.textAlign = Paint.Align.CENTER
            canvas.drawText(line1, 0f, -5f * scale, textPaint)
            canvas.drawText(line2, 0f, 7f * scale, textPaint)
            textPaint.textAlign = Paint.Align.LEFT
            canvas.restore()

            // Crisp hairline bevel rim
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = AndroidUtilities.dpf2(1.2f)
            paint.color = if (isLight) 0x24000000 else 0x33FFFFFF
            rect.set(0.5f, 0.5f, w - 0.5f, h - 0.5f)
            canvas.drawRoundRect(rect, radius, radius, paint)
            paint.style = Paint.Style.FILL
            canvas.restoreToCount(save)
        }

        private fun drawPreviewSurface(canvas: Canvas, w: Float, h: Float, isLight: Boolean) {
            paint.shader = LinearGradient(
                0f, 0f, w, h,
                intArrayOf(style.startColor, style.endColor),
                null,
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(0f, 0f, w, h, paint)
            paint.shader = null
            if (style.sheenEnabled) {
                val cx = w * 0.56f
                val cy = h * 0.56f
                paint.shader = android.graphics.RadialGradient(
                    cx, cy, w * 0.55f,
                    intArrayOf(
                        PureThemePalette.withAlpha(Color.WHITE, if (isLight) 0x55 else 0x42),
                        Color.TRANSPARENT
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
                canvas.drawRect(0f, 0f, w, h, paint)
                paint.shader = null
            }
        }
    }
}
