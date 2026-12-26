package com.balgram.pure.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.config.BalgramConfig.InputBgStyle
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.ui.chat.InputBgMediaManager
import com.balgram.pure.ui.chat.InputBgMediaView
import com.balgram.pure.ui.common.BalgramSettingsUi
import com.balgram.pure.ui.theme.PureDrawableFactory
import com.balgram.pure.ui.theme.PureGraphicsHelper
import com.balgram.pure.ui.theme.PureThemeManager
import com.balgram.pure.ui.theme.PureThemePalette
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.LayoutHelper

/**
 * "Сообщения и ввод" settings screen:
 * - Фон поля ввода (Background input) with locked sliders when Stock
 * - Стикеры и реакции with live preview & collapsible toggles
 * - Жесты with miniature chat preview
 * - Сообщения with live bubble preview, >100 selection & collapsible groups
 */
class ChatsSettingsActivity : BaseFragment() {

    companion object {
        private const val REQUEST_PICK_INPUT_BG_MEDIA = 9301
    }

    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null
    private var stickersExpanded = false
    private var bubbleStyleExpanded = false
    private var chatBehaviorExpanded = false
    private var isSavingInputBg = false

    // Input bar preview refs
    private var previewInputPill: LinearLayout? = null
    private var previewInputMediaView: InputBgMediaView? = null
    private var previewAlphaValueText: TextView? = null
    private var previewRadiusValueText: TextView? = null
    private var previewDimValueText: TextView? = null

    // Sticker preview refs
    private var stickerFrameView: FrameLayout? = null
    private var stickerImageView: ImageView? = null
    private var stickerSizeValueView: TextView? = null
    private var stickerTimeBadge: TextView? = null
    private var stickerReactionChip: LinearLayout? = null

    // Gestures preview refs
    private var gestureLegendIn: TextView? = null
    private var gestureLegendOut: TextView? = null
    private var gestureLegendSwipe: TextView? = null

    // Message bubble preview refs
    private var msgBubbleBody: LinearLayout? = null
    private var msgShareSideBtn: FrameLayout? = null
    private var msgOnlineDot: View? = null
    private var msgForwardWrap: LinearLayout? = null
    private var msgEditedIcon: ImageView? = null
    private var msgEditedText: TextView? = null

    override fun onResume() {
        super.onResume()
        actionBar?.setTitle(BalgramLocale.tr("Сообщения и ввод", "Messages & Input"))
        previewInputMediaView?.setPaused(false)
        parentActivity?.let { rebuildUi(it) }
    }

    override fun onPause() {
        super.onPause()
        previewInputMediaView?.setPaused(true)
    }

    override fun onFragmentDestroy() {
        previewInputMediaView?.release()
        previewInputMediaView = null
        super.onFragmentDestroy()
    }

    override fun onActivityResultFragment(requestCode: Int, resultCode: Int, data: Intent?) {
        if (requestCode == REQUEST_PICK_INPUT_BG_MEDIA && resultCode == Activity.RESULT_OK) {
            val uri = data?.data ?: return
            val ctx = parentActivity ?: return
            isSavingInputBg = true
            rebuildUi(ctx)
            InputBgMediaManager.savePickedMedia(ctx, uri) { result ->
                isSavingInputBg = false
                result.onSuccess { info ->
                    val kind = if (info.isVideo) BalgramLocale.tr("Видео", "Video") else BalgramLocale.tr("Фото", "Photo")
                    Toast.makeText(
                        ctx,
                        BalgramLocale.tr(
                            "$kind сохранено (${InputBgMediaManager.formatFileSize(info.sizeBytes)})",
                            "$kind saved (${InputBgMediaManager.formatFileSize(info.sizeBytes)})"
                        ),
                        Toast.LENGTH_SHORT
                    ).show()
                }.onFailure { err ->
                    Toast.makeText(
                        ctx,
                        err.message ?: BalgramLocale.tr("Не удалось загрузить файл", "Failed to load file"),
                        Toast.LENGTH_LONG
                    ).show()
                }
                parentActivity?.let { rebuildUi(it) }
            }
        }
    }

    private fun launchInputBgMediaPicker() {
        try {
            val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
                putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("image/*", "video/*"))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivityForResult(intent, REQUEST_PICK_INPUT_BG_MEDIA)
        } catch (_: Throwable) {
            parentActivity?.let {
                Toast.makeText(
                    it,
                    BalgramLocale.tr("Не удалось открыть выбор фото или видео", "Failed to open photo/video picker"),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle(BalgramLocale.tr("Сообщения и ввод", "Messages & Input"))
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

    private fun countStickerOptions(): Int {
        var c = 0
        if (BalgramConfig.isStickerShowTime()) c++
        if (BalgramConfig.isUnlimitedRecentStickers()) c++
        if (BalgramConfig.isHideReactions()) c++
        return c
    }

    private fun countBubbleStyleOptions(): Int {
        var c = 0
        if (BalgramConfig.isRemoveMessageTail()) c++
        if (BalgramConfig.isEditedAsIcon()) c++
        if (BalgramConfig.isShowOnlineIndicator()) c++
        if (BalgramConfig.isShowForwardCount()) c++
        if (BalgramConfig.isHideShareButton()) c++
        if (BalgramConfig.isWideChannelPosts()) c++
        return c
    }

    private fun countChatBehaviorOptions(): Int {
        var c = 0
        if (BalgramConfig.isPollResultsBeforeVote()) c++
        if (BalgramConfig.isHideKeyboardOnScroll()) c++
        if (BalgramConfig.isQuickAdminActions()) c++
        if (BalgramConfig.isCommaAfterMention()) c++
        if (BalgramConfig.isHideSendAsButton()) c++
        return c
    }

    private fun inputBgShortSubtitle(style: InputBgStyle): String? = when (style) {
        InputBgStyle.STOCK -> null
        InputBgStyle.FROSTED -> BalgramLocale.tr("Матовая подложка", "Matte backdrop")
        InputBgStyle.CONTRAST -> BalgramLocale.tr("Плотная капсула", "Solid pill")
        InputBgStyle.TRANSPARENT -> BalgramLocale.tr("Минимальная заметность", "Minimal visibility")
        InputBgStyle.CUSTOM_MEDIA -> {
            if (InputBgMediaManager.hasValidCustomMedia()) {
                if (BalgramConfig.isInputBgMediaVideo()) {
                    BalgramLocale.tr("Выбрано зацикленное видео без звука", "Looping muted video selected")
                } else {
                    BalgramLocale.tr("Выбрано пользовательское фото", "Custom photo selected")
                }
            } else {
                BalgramLocale.tr("Фото или видео из галереи", "Photo or video from gallery")
            }
        }
    }

    private fun rebuildUi(context: Context) {
        val container = contentLayout ?: return
        container.removeAllViews()
        actionBar?.setTitle(BalgramLocale.tr("Сообщения и ввод", "Messages & Input"))
        BalgramSettingsUi.refreshScaffold(rootScroll, actionBar)

        val accent = BalgramSettingsUi.accentColor()

        // 1. Фон поля ввода
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Фон поля ввода", "Input background"), topDp = 10f))
        val inputCard = BalgramSettingsUi.createCard(context)
        inputCard.addView(buildInputBarPreview(context))
        inputCard.addView(BalgramSettingsUi.createDivider(context, 0f))

        val currentInputStyle = BalgramConfig.getInputBgStyle()
        InputBgStyle.values().forEachIndexed { idx, style ->
            inputCard.addView(
                BalgramSettingsUi.createRadioRow(
                    context = context,
                    title = style.title,
                    subtitle = inputBgShortSubtitle(style),
                    selected = style == currentInputStyle,
                    accent = accent,
                    showDivider = true
                ) {
                    if (BalgramConfig.getInputBgStyle() != style) {
                        BalgramConfig.setInputBgStyle(style)
                        PureGraphicsHelper.notifyUiReload(false)
                        rebuildUi(context)
                    }
                }
            )
        }

        val inputSlidersWrap = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }

        // Custom photo/video picker controls
        if (currentInputStyle == InputBgStyle.CUSTOM_MEDIA) {
            val hasMedia = InputBgMediaManager.hasValidCustomMedia()
            val mediaBtns = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(12f), AndroidUtilities.dp(16f), AndroidUtilities.dp(12f))
            }
            mediaBtns.addView(
                BalgramSettingsUi.createPrimaryButton(
                    context = context,
                    label = if (isSavingInputBg) {
                        BalgramLocale.tr("Сохранение…", "Saving…")
                    } else {
                        BalgramLocale.tr("Выбрать фото / видео", "Choose photo / video")
                    },
                    loading = isSavingInputBg,
                    enabled = !isSavingInputBg
                ) { launchInputBgMediaPicker() },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    rightMargin = AndroidUtilities.dp(8f)
                }
            )
            val resetBtn = BalgramSettingsUi.createSecondaryButton(
                context = context,
                label = BalgramLocale.tr("Сбросить", "Reset"),
                tintColor = if (hasMedia) BalgramSettingsUi.dangerColor() else BalgramSettingsUi.textSecondary()
            ) {
                if (hasMedia) {
                    InputBgMediaManager.clearMedia(context)
                    Toast.makeText(
                        context,
                        BalgramLocale.tr("Фон поля ввода сброшен", "Input background reset"),
                        Toast.LENGTH_SHORT
                    ).show()
                    rebuildUi(context)
                }
            }
            resetBtn.isEnabled = hasMedia
            resetBtn.alpha = if (hasMedia) 1f else 0.45f
            mediaBtns.addView(
                resetBtn,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            )
            inputSlidersWrap.addView(mediaBtns)
            inputSlidersWrap.addView(BalgramSettingsUi.createDivider(context, 16f))

            val dimPct = BalgramConfig.getInputBgDimPercent()
            val (dimRow, dimValueView) = BalgramSettingsUi.createSliderRow(
                context = context,
                title = BalgramLocale.tr("Затемнение фона", "Background dim"),
                valueText = "$dimPct%",
                min = 0,
                max = 90,
                current = dimPct,
                accent = accent,
                onStopTracking = { PureGraphicsHelper.notifyUiReload(false) }
            ) { v ->
                previewDimValueText?.text = "$v%"
                BalgramConfig.setInputBgDimPercent(v)
                refreshInputPreviewOnly()
            }
            previewDimValueText = dimValueView
            inputSlidersWrap.addView(dimRow)
            inputSlidersWrap.addView(BalgramSettingsUi.createDivider(context, 16f))
        }

        val alphaPct = BalgramConfig.getInputBgAlphaPercent()
        val (alphaRow, alphaValueView) = BalgramSettingsUi.createSliderRow(
            context = context,
            title = BalgramLocale.tr("Прозрачность подложки", "Backdrop opacity"),
            valueText = "$alphaPct%",
            min = 0,
            max = 100,
            current = alphaPct,
            accent = accent,
            onStopTracking = { PureGraphicsHelper.notifyUiReload(false) }
        ) { v ->
            previewAlphaValueText?.text = "$v%"
            BalgramConfig.setInputBgAlphaPercent(v)
            refreshInputPreviewOnly()
        }
        previewAlphaValueText = alphaValueView
        inputSlidersWrap.addView(alphaRow)
        inputSlidersWrap.addView(BalgramSettingsUi.createDivider(context, 16f))

        val radiusDp = BalgramConfig.getInputBgRadiusDp()
        val (radiusRow, radiusValueView) = BalgramSettingsUi.createSliderRow(
            context = context,
            title = BalgramLocale.tr("Скругление поля ввода", "Input corner radius"),
            valueText = "$radiusDp dp",
            min = 4,
            max = 28,
            current = radiusDp,
            accent = accent,
            onStopTracking = { PureGraphicsHelper.notifyUiReload(false) }
        ) { v ->
            previewRadiusValueText?.text = "$v dp"
            BalgramConfig.setInputBgRadiusDp(v)
            refreshInputPreviewOnly()
        }
        previewRadiusValueText = radiusValueView
        inputSlidersWrap.addView(radiusRow)
        BalgramSettingsUi.setSectionEnabled(inputSlidersWrap, currentInputStyle != InputBgStyle.STOCK)
        inputCard.addView(inputSlidersWrap)
        BalgramSettingsUi.addCardWithEdges(container, inputCard)

        // 2. Стикеры и реакции
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Стикеры и реакции", "Stickers & Reactions")))
        val stickersCard = BalgramSettingsUi.createCard(context)
        stickersCard.addView(buildStickerPreview(context))
        stickersCard.addView(BalgramSettingsUi.createDivider(context, 0f))

        val sizeDp = BalgramConfig.getStickerSizeDp()
        val (sizeRow, sizeVal) = BalgramSettingsUi.createSliderRow(
            context = context,
            title = BalgramLocale.tr("Размер стикеров", "Sticker size"),
            valueText = "$sizeDp dp",
            min = 100,
            max = 220,
            current = sizeDp,
            accent = accent
        ) { dp ->
            BalgramConfig.setStickerSizeDp(dp)
            stickerSizeValueView?.text = "$dp dp"
            refreshStickerPreview()
        }
        stickerSizeValueView = sizeVal
        stickersCard.addView(sizeRow)
        stickersCard.addView(BalgramSettingsUi.createDivider(context, 16f))

        val shapeWrap = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(11f), AndroidUtilities.dp(16f), AndroidUtilities.dp(12f))
        }
        shapeWrap.addView(
            BalgramSettingsUi.createBodyText(
                context,
                BalgramLocale.tr("Форма стикеров", "Sticker shape"),
                14f,
                BalgramSettingsUi.textSecondary()
            )
        )
        val shapeRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val currentShape = BalgramConfig.getStickerShape()
        listOf(
            BalgramConfig.STICKER_SHAPE_DEFAULT to BalgramLocale.tr("Обычная", "Default"),
            BalgramConfig.STICKER_SHAPE_ROUNDED to BalgramLocale.tr("Скругл.", "Rounded"),
            BalgramConfig.STICKER_SHAPE_MESSAGE to BalgramLocale.tr("Пузырь", "Bubble")
        ).forEachIndexed { idx, (shapeId, title) ->
            shapeRow.addView(
                BalgramSettingsUi.createQuickChip(
                    context = context,
                    label = title,
                    active = currentShape == shapeId,
                    activeAccent = accent
                ) {
                    BalgramConfig.setStickerShape(shapeId)
                    rebuildUi(context)
                },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    if (idx > 0) leftMargin = AndroidUtilities.dp(8f)
                }
            )
        }
        shapeWrap.addView(shapeRow, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = AndroidUtilities.dp(8f) })
        stickersCard.addView(shapeWrap)
        stickersCard.addView(BalgramSettingsUi.createDivider(context, 16f))

        var stickerCounterRef: TextView? = null
        val (stickerGroup, stickerCounterTv) = BalgramSettingsUi.createCollapsibleRow(
            context = context,
            title = BalgramLocale.tr("Параметры стикеров и реакций", "Sticker & reaction options"),
            counterText = "${countStickerOptions()}/3",
            expandedInitial = stickersExpanded,
            showDivider = false,
            onToggle = { stickersExpanded = it }
        ) { body ->
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Время на стикерах", "Show time on stickers"),
                    checked = BalgramConfig.isStickerShowTime(),
                    showDivider = true
                ) {
                    BalgramConfig.setStickerShowTime(it)
                    refreshStickerPreview()
                    stickerCounterRef?.text = "${countStickerOptions()}/3"
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Бесконечные недавние стикеры", "Unlimited recent stickers"),
                    checked = BalgramConfig.isUnlimitedRecentStickers(),
                    showDivider = true
                ) {
                    BalgramConfig.setUnlimitedRecentStickers(it)
                    stickerCounterRef?.text = "${countStickerOptions()}/3"
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Скрыть реакции", "Hide reactions"),
                    checked = BalgramConfig.isHideReactions(),
                    showDivider = false
                ) {
                    BalgramConfig.setHideReactions(it)
                    refreshStickerPreview()
                    stickerCounterRef?.text = "${countStickerOptions()}/3"
                }
            )
        }
        stickerCounterRef = stickerCounterTv
        stickersCard.addView(stickerGroup)
        BalgramSettingsUi.addCardWithEdges(container, stickersCard)

        // 3. Жесты
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Жесты", "Gestures")))
        val gesturesCard = BalgramSettingsUi.createCard(context)
        gesturesCard.addView(buildGesturesPreview(context))
        gesturesCard.addView(BalgramSettingsUi.createDivider(context, 0f))

        lateinit var inDoubleTapRow: LinearLayout
        inDoubleTapRow = BalgramSettingsUi.createNavRow(
            context = context,
            title = BalgramLocale.tr("Входящие сообщения", "Incoming messages"),
            value = BalgramConfig.getDoubleTapIncoming().title,
            valueColor = accent,
            showDivider = true
        ) {
            com.balgram.pure.ui.chat.ChatGesturesHelper.showDoubleTapDropdown(
                context = context,
                anchor = inDoubleTapRow,
                selected = BalgramConfig.getDoubleTapIncoming()
            ) { chosen ->
                BalgramConfig.setDoubleTapIncoming(chosen)
                rebuildUi(context)
            }
        }
        gesturesCard.addView(inDoubleTapRow)

        lateinit var outDoubleTapRow: LinearLayout
        outDoubleTapRow = BalgramSettingsUi.createNavRow(
            context = context,
            title = BalgramLocale.tr("Исходящие сообщения", "Outgoing messages"),
            value = BalgramConfig.getDoubleTapOutgoing().title,
            valueColor = accent,
            showDivider = true
        ) {
            com.balgram.pure.ui.chat.ChatGesturesHelper.showDoubleTapDropdown(
                context = context,
                anchor = outDoubleTapRow,
                selected = BalgramConfig.getDoubleTapOutgoing()
            ) { chosen ->
                BalgramConfig.setDoubleTapOutgoing(chosen)
                rebuildUi(context)
            }
        }
        gesturesCard.addView(outDoubleTapRow)

        gesturesCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Действия свайпом", "Swipe actions"),
                value = BalgramConfig.getPrimarySwipeAction()?.title ?: BalgramLocale.tr("Выкл.", "Off"),
                valueColor = accent,
                showDivider = false
            ) { presentFragment(SwipeActionsSettingsActivity()) }
        )
        BalgramSettingsUi.addCardWithEdges(container, gesturesCard)

        // 4. Сообщения
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Сообщения", "Messages")))
        val msgCard = BalgramSettingsUi.createCard(context)
        msgCard.addView(buildMessageBubblePreview(context))
        msgCard.addView(BalgramSettingsUi.createDivider(context, 0f))

        msgCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Меню сообщения", "Message menu"),
                value = BalgramConfig.getMessageMenuStyle().title,
                valueColor = accent,
                showDivider = true
            ) { presentFragment(MessageMenuSettingsActivity()) }
        )

        msgCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Выделение >100 сообщений", "Select >100 messages"),
                subtitle = BalgramLocale.tr("100 → 1000 за раз", "100 → 1000 at once"),
                checked = BalgramConfig.isUnlimitedSelectionEnabled(),
                showDivider = true
            ) { BalgramConfig.setUnlimitedSelectionEnabled(it) }
        )

        msgCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Разные темы в чатах", "Per-chat themes"),
                subtitle = BalgramLocale.tr(
                    "Индивидуальное оформление и обои в диалогах",
                    "Custom theme and wallpaper per chat"
                ),
                checked = BalgramConfig.isPerChatThemes(),
                showDivider = true
            ) { on ->
                BalgramConfig.setPerChatThemes(on)
                PureGraphicsHelper.notifyUiReload(false)
            }
        )

        var bubbleCounterRef: TextView? = null
        val (bubbleGroup, bubbleCounterTv) = BalgramSettingsUi.createCollapsibleRow(
            context = context,
            title = BalgramLocale.tr("Вид пузырей", "Bubble appearance"),
            counterText = "${countBubbleStyleOptions()}/6",
            expandedInitial = bubbleStyleExpanded,
            showDivider = true,
            onToggle = { bubbleStyleExpanded = it }
        ) { body ->
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Убрать хвост пузырей", "Hide bubble tails"),
                    checked = BalgramConfig.isRemoveMessageTail(),
                    showDivider = true
                ) {
                    BalgramConfig.setRemoveMessageTail(it)
                    refreshMessageBubblePreview()
                    bubbleCounterRef?.text = "${countBubbleStyleOptions()}/6"
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Иконка вместо «изменено»", "Icon instead of “edited”"),
                    checked = BalgramConfig.isEditedAsIcon(),
                    showDivider = true
                ) {
                    BalgramConfig.setEditedAsIcon(it)
                    refreshMessageBubblePreview()
                    bubbleCounterRef?.text = "${countBubbleStyleOptions()}/6"
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Индикатор онлайна", "Online indicator"),
                    checked = BalgramConfig.isShowOnlineIndicator(),
                    showDivider = true
                ) {
                    BalgramConfig.setShowOnlineIndicator(it)
                    refreshMessageBubblePreview()
                    bubbleCounterRef?.text = "${countBubbleStyleOptions()}/6"
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Число пересылок", "Forward count"),
                    checked = BalgramConfig.isShowForwardCount(),
                    showDivider = true
                ) {
                    BalgramConfig.setShowForwardCount(it)
                    refreshMessageBubblePreview()
                    bubbleCounterRef?.text = "${countBubbleStyleOptions()}/6"
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Скрыть кнопку «Поделиться»", "Hide “Share” button"),
                    checked = BalgramConfig.isHideShareButton(),
                    showDivider = true
                ) {
                    BalgramConfig.setHideShareButton(it)
                    refreshMessageBubblePreview()
                    bubbleCounterRef?.text = "${countBubbleStyleOptions()}/6"
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Широкие посты в каналах", "Wide channel posts"),
                    checked = BalgramConfig.isWideChannelPosts(),
                    showDivider = false
                ) {
                    BalgramConfig.setWideChannelPosts(it)
                    refreshMessageBubblePreview()
                    bubbleCounterRef?.text = "${countBubbleStyleOptions()}/6"
                }
            )
        }
        bubbleCounterRef = bubbleCounterTv
        msgCard.addView(bubbleGroup)

        var behaviorCounterRef: TextView? = null
        val (behaviorGroup, behaviorCounterTv) = BalgramSettingsUi.createCollapsibleRow(
            context = context,
            title = BalgramLocale.tr("Поведение в чате", "Chat behavior"),
            counterText = "${countChatBehaviorOptions()}/5",
            expandedInitial = chatBehaviorExpanded,
            showDivider = false,
            onToggle = { chatBehaviorExpanded = it }
        ) { body ->
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Итоги опросов до голоса", "Poll results before voting"),
                    checked = BalgramConfig.isPollResultsBeforeVote(),
                    showDivider = true
                ) {
                    BalgramConfig.setPollResultsBeforeVote(it)
                    behaviorCounterRef?.text = "${countChatBehaviorOptions()}/5"
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Скрывать клавиатуру при прокрутке", "Hide keyboard on scroll"),
                    checked = BalgramConfig.isHideKeyboardOnScroll(),
                    showDivider = true
                ) {
                    BalgramConfig.setHideKeyboardOnScroll(it)
                    behaviorCounterRef?.text = "${countChatBehaviorOptions()}/5"
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Быстрые админ-действия", "Quick admin actions"),
                    checked = BalgramConfig.isQuickAdminActions(),
                    showDivider = true
                ) {
                    BalgramConfig.setQuickAdminActions(it)
                    behaviorCounterRef?.text = "${countChatBehaviorOptions()}/5"
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Запятая после упоминания", "Comma after mention"),
                    checked = BalgramConfig.isCommaAfterMention(),
                    showDivider = true
                ) {
                    BalgramConfig.setCommaAfterMention(it)
                    behaviorCounterRef?.text = "${countChatBehaviorOptions()}/5"
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Скрыть «Отправить как…»", "Hide “Send as…”"),
                    checked = BalgramConfig.isHideSendAsButton(),
                    showDivider = false
                ) {
                    BalgramConfig.setHideSendAsButton(it)
                    behaviorCounterRef?.text = "${countChatBehaviorOptions()}/5"
                }
            )
        }
        behaviorCounterRef = behaviorCounterTv
        msgCard.addView(behaviorGroup)
        BalgramSettingsUi.addCardWithEdges(container, msgCard)
    }

    // --- Native Input Bar Preview ---
    private fun buildInputBarPreview(context: Context): FrameLayout {
        val isDark = BalgramSettingsUi.isDark()
        val accent = BalgramSettingsUi.accentColor()
        val onAccent = BalgramSettingsUi.onAccentColor(accent)
        val wallpaperTint = PureThemePalette.mix(
            PureThemeManager.getActivePalette()?.background ?: BalgramSettingsUi.screenBackgroundColor(),
            accent,
            if (isDark) 0.14f else 0.08f
        )

        val frame = FrameLayout(context).apply {
            setBackgroundColor(wallpaperTint)
            setPadding(AndroidUtilities.dp(14f), AndroidUtilities.dp(16f), AndroidUtilities.dp(14f), AndroidUtilities.dp(16f))
        }

        val barRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val inputPillHost = FrameLayout(context)

        val inputMedia = InputBgMediaView(context)
        previewInputMediaView = inputMedia
        inputPillHost.addView(inputMedia, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        ))

        val inputPill = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(AndroidUtilities.dp(12f), AndroidUtilities.dp(0f), AndroidUtilities.dp(12f), AndroidUtilities.dp(0f))
            addView(ImageView(context).apply {
                setImageResource(R.drawable.msg_sticker)
                setColorFilter(BalgramSettingsUi.textSecondary())
                scaleType = ImageView.ScaleType.CENTER_INSIDE
            }, LinearLayout.LayoutParams(AndroidUtilities.dp(22f), AndroidUtilities.dp(22f)).apply {
                rightMargin = AndroidUtilities.dp(10f)
            })
            addView(TextView(context).apply {
                text = BalgramLocale.tr("Сообщение", "Message")
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15.5f)
                setTextColor(BalgramSettingsUi.textHint())
                maxLines = 1
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(ImageView(context).apply {
                setImageResource(R.drawable.msg_media)
                setColorFilter(BalgramSettingsUi.textSecondary())
                scaleType = ImageView.ScaleType.CENTER_INSIDE
            }, LinearLayout.LayoutParams(AndroidUtilities.dp(20f), AndroidUtilities.dp(20f)))
        }
        previewInputPill = inputPill
        inputPillHost.addView(inputPill, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        ))
        barRow.addView(inputPillHost, LinearLayout.LayoutParams(0, AndroidUtilities.dp(44f), 1f).apply {
            rightMargin = AndroidUtilities.dp(8f)
        })

        val sendBtn = FrameLayout(context).apply {
            background = PureDrawableFactory.createCircle(accent)
            addView(ImageView(context).apply {
                setImageResource(R.drawable.msg_go_up)
                setColorFilter(onAccent)
                scaleType = ImageView.ScaleType.CENTER_INSIDE
            }, FrameLayout.LayoutParams(AndroidUtilities.dp(20f), AndroidUtilities.dp(20f), Gravity.CENTER))
        }
        barRow.addView(sendBtn, LinearLayout.LayoutParams(AndroidUtilities.dp(44f), AndroidUtilities.dp(44f)))

        frame.addView(barRow, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT.toFloat()))
        refreshInputPreviewOnly()
        return frame
    }

    private fun refreshInputPreviewOnly() {
        val pill = previewInputPill ?: return
        val mediaView = previewInputMediaView
        val style = BalgramConfig.getInputBgStyle()
        val alphaPct = BalgramConfig.getInputBgAlphaPercent()
        val radiusDp = BalgramConfig.getInputBgRadiusDp()
        if (style == InputBgStyle.CUSTOM_MEDIA && InputBgMediaManager.hasValidCustomMedia()) {
            mediaView?.visibility = View.VISIBLE
            mediaView?.refreshFromConfig(forceReload = false)
            pill.background = PureDrawableFactory.createStrokeRoundedRect(
                Color.TRANSPARENT,
                PureThemePalette.withAlpha(if (BalgramSettingsUi.isDark()) Color.WHITE else Color.BLACK, if (BalgramSettingsUi.isDark()) 0x26 else 0x18),
                1f,
                radiusDp.toFloat()
            )
            return
        }
        mediaView?.visibility = View.GONE
        mediaView?.release()
        pill.background = if (style == InputBgStyle.STOCK) {
            PureDrawableFactory.createPill(
                PureThemeManager.getActivePalette()?.inputPill
                    ?: Theme.getColor(Theme.key_chat_messagePanelBackground),
                22f
            )
        } else {
            PureGraphicsHelper.createInputPreviewDrawable(style, alphaPct, radiusDp)
        }
    }

    // --- Crisp Sticker Preview (generated transparent WebP artwork) ---
    private fun buildStickerPreview(context: Context): FrameLayout {
        val accent = BalgramSettingsUi.accentColor()
        val isDark = BalgramSettingsUi.isDark()
        val surfaceBg = PureThemePalette.mix(
            PureThemeManager.getActivePalette()?.background ?: BalgramSettingsUi.screenBackgroundColor(),
            accent,
            if (isDark) 0.12f else 0.06f
        )

        val wrap = FrameLayout(context).apply {
            setBackgroundColor(surfaceBg)
            minimumHeight = AndroidUtilities.dp(156f)
            setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(14f), AndroidUtilities.dp(16f), AndroidUtilities.dp(14f))
        }

        val col = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }

        val frame = FrameLayout(context)
        val stickerImg = ImageView(context).apply {
            setImageResource(R.drawable.balgram_sticker_preview)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        stickerImageView = stickerImg
        frame.addView(stickerImg, FrameLayout.LayoutParams(
            LayoutHelper.MATCH_PARENT,
            LayoutHelper.MATCH_PARENT,
            Gravity.CENTER
        ).apply {
            val p = AndroidUtilities.dp(6f)
            setMargins(p, p, p, p)
        })

        val timeBadge = TextView(context).apply {
            text = "14:22"
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 10.5f)
            setTextColor(Color.WHITE)
            background = PureDrawableFactory.createPill(0x99000000.toInt(), 9f)
            setPadding(AndroidUtilities.dp(6f), AndroidUtilities.dp(2f), AndroidUtilities.dp(6f), AndroidUtilities.dp(2f))
        }
        stickerTimeBadge = timeBadge
        frame.addView(timeBadge, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM or Gravity.END
        ).apply {
            rightMargin = AndroidUtilities.dp(6f)
            bottomMargin = AndroidUtilities.dp(6f)
        })

        stickerFrameView = frame
        col.addView(frame, LinearLayout.LayoutParams(AndroidUtilities.dp(108f), AndroidUtilities.dp(108f)))

        val reactionChip = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = PureDrawableFactory.createPill(
                PureThemePalette.withAlpha(accent, if (isDark) 0x2E else 0x1A),
                11f
            )
            setPadding(AndroidUtilities.dp(8f), AndroidUtilities.dp(3.5f), AndroidUtilities.dp(8f), AndroidUtilities.dp(3.5f))
            addView(ImageView(context).apply {
                setImageResource(R.drawable.ic_balgram_heart)
                setColorFilter(0xFFEF4444.toInt())
                scaleType = ImageView.ScaleType.CENTER_INSIDE
            }, LinearLayout.LayoutParams(AndroidUtilities.dp(13f), AndroidUtilities.dp(13f)).apply {
                rightMargin = AndroidUtilities.dp(4f)
            })
            addView(TextView(context).apply {
                text = "3"
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f)
                typeface = AndroidUtilities.bold()
                setTextColor(accent)
            })
        }
        stickerReactionChip = reactionChip
        col.addView(reactionChip, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = AndroidUtilities.dp(8f) })

        wrap.addView(col, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            Gravity.CENTER
        ))
        refreshStickerPreview()
        return wrap
    }

    private fun refreshStickerPreview() {
        val box = stickerFrameView ?: return
        val accent = BalgramSettingsUi.accentColor()
        val isDark = BalgramSettingsUi.isDark()
        val dpVal = BalgramConfig.getStickerSizeDp()
        val scaledPx = AndroidUtilities.dp(74f + (dpVal - 100) * 0.45f)
        (box.layoutParams as? LinearLayout.LayoutParams)?.apply {
            width = scaledPx
            height = scaledPx
            box.layoutParams = this
        }
        box.background = when (BalgramConfig.getStickerShape()) {
            BalgramConfig.STICKER_SHAPE_ROUNDED -> PureDrawableFactory.createRoundedRect(
                PureThemePalette.withAlpha(accent, if (isDark) 0x24 else 0x14),
                18f
            )
            BalgramConfig.STICKER_SHAPE_MESSAGE -> PureDrawableFactory.createRoundedRect(
                PureThemeManager.getActivePalette()?.inBubble ?: BalgramSettingsUi.cardBackgroundColor(),
                18f, 18f, 18f, 5f
            )
            else -> null
        }
        stickerTimeBadge?.visibility = if (BalgramConfig.isStickerShowTime()) View.VISIBLE else View.GONE
        stickerReactionChip?.visibility = if (BalgramConfig.isHideReactions()) View.GONE else View.VISIBLE
    }

    // --- Calm Gestures Preview (rounded chat backdrop card matching theme) ---
    private fun buildGesturesPreview(context: Context): LinearLayout {
        val isDark = BalgramSettingsUi.isDark()
        val accent = BalgramSettingsUi.accentColor()
        val palette = PureThemeManager.getActivePalette()
        val baseBg = palette?.background ?: BalgramSettingsUi.screenBackgroundColor()
        val chatBackdrop = PureThemePalette.mix(
            baseBg,
            accent,
            if (isDark) 0.16f else 0.08f
        )
        val borderColor = PureThemePalette.withAlpha(
            BalgramSettingsUi.textPrimary(),
            if (isDark) 0x1A else 0x14
        )
        val inBg = palette?.inBubble ?: Theme.getColor(Theme.key_chat_inBubble)
        val outBg = palette?.outBubble ?: Theme.getColor(Theme.key_chat_outBubble)
        val inText = palette?.inBubbleText ?: Theme.getColor(Theme.key_chat_messageTextIn)
        val outText = palette?.outBubbleText ?: Theme.getColor(Theme.key_chat_messageTextOut)
        val inSec = palette?.inBubbleSecondary ?: Theme.getColor(Theme.key_chat_inTimeText)
        val outSec = palette?.outBubbleSecondary ?: Theme.getColor(Theme.key_chat_outTimeText)

        val outer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }

        val chatWrap = FrameLayout(context).apply {
            setPadding(AndroidUtilities.dp(12f), AndroidUtilities.dp(12f), AndroidUtilities.dp(12f), AndroidUtilities.dp(4f))
        }
        val chatArea = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = PureDrawableFactory.createStrokeRoundedRect(chatBackdrop, borderColor, 1f, 14f)
            setPadding(AndroidUtilities.dp(14f), AndroidUtilities.dp(12f), AndroidUtilities.dp(14f), AndroidUtilities.dp(12f))
        }

        val inBubble = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.BOTTOM
            background = PureDrawableFactory.createRoundedRect(inBg, 15f, 15f, 15f, 5f)
            setPadding(AndroidUtilities.dp(12f), AndroidUtilities.dp(8f), AndroidUtilities.dp(10f), AndroidUtilities.dp(8f))
            addView(TextView(context).apply {
                text = BalgramLocale.tr("Привет! Как дела?", "Hi! How are you?")
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f)
                setTextColor(inText)
            })
            addView(TextView(context).apply {
                text = "14:20"
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 10.5f)
                setTextColor(inSec)
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                leftMargin = AndroidUtilities.dp(8f)
            })
        }
        chatArea.addView(inBubble, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.START))

        val outBubble = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.BOTTOM
            background = PureDrawableFactory.createRoundedRect(outBg, 15f, 15f, 5f, 15f)
            setPadding(AndroidUtilities.dp(12f), AndroidUtilities.dp(8f), AndroidUtilities.dp(10f), AndroidUtilities.dp(8f))
            addView(TextView(context).apply {
                text = BalgramLocale.tr("Всё отлично, спасибо", "All good, thanks")
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f)
                setTextColor(outText)
            })
            addView(TextView(context).apply {
                text = "14:21"
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 10.5f)
                setTextColor(outSec)
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                leftMargin = AndroidUtilities.dp(8f)
            })
        }
        chatArea.addView(outBubble, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.END, 0, 7, 0, 0))
        chatWrap.addView(chatArea, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        outer.addView(chatWrap)

        val legend = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(8f), AndroidUtilities.dp(16f), AndroidUtilities.dp(9f))
        }
        val lIn = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f)
            setTextColor(BalgramSettingsUi.textSecondary())
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        val lOut = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f)
            setTextColor(BalgramSettingsUi.textSecondary())
            gravity = Gravity.CENTER
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        val lSwipe = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f)
            setTextColor(BalgramSettingsUi.textSecondary())
            gravity = Gravity.END
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }
        gestureLegendIn = lIn
        gestureLegendOut = lOut
        gestureLegendSwipe = lSwipe
        legend.addView(lIn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        legend.addView(lOut, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        legend.addView(lSwipe, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        outer.addView(legend)

        refreshGesturesPreview()
        return outer
    }

    private fun refreshGesturesPreview() {
        gestureLegendIn?.text = BalgramLocale.tr(
            "Вх.: ${BalgramConfig.getDoubleTapIncoming().title}",
            "In: ${BalgramConfig.getDoubleTapIncoming().title}"
        )
        gestureLegendOut?.text = BalgramLocale.tr(
            "Исх.: ${BalgramConfig.getDoubleTapOutgoing().title}",
            "Out: ${BalgramConfig.getDoubleTapOutgoing().title}"
        )
        gestureLegendSwipe?.text = BalgramLocale.tr(
            "Свайп: ${BalgramConfig.getPrimarySwipeAction()?.title ?: "Выкл."}",
            "Swipe: ${BalgramConfig.getPrimarySwipeAction()?.title ?: "Off"}"
        )
    }

    // --- Clean Message Bubble Preview (rounded chat backdrop card matching theme) ---
    private fun buildMessageBubblePreview(context: Context): FrameLayout {
        val isDark = BalgramSettingsUi.isDark()
        val palette = PureThemeManager.getActivePalette()
        val accent = BalgramSettingsUi.accentColor()
        val baseBg = palette?.background ?: BalgramSettingsUi.screenBackgroundColor()
        val chatBackdrop = PureThemePalette.mix(
            baseBg,
            accent,
            if (isDark) 0.16f else 0.08f
        )
        val borderColor = PureThemePalette.withAlpha(
            BalgramSettingsUi.textPrimary(),
            if (isDark) 0x1A else 0x14
        )
        val inText = palette?.inBubbleText ?: Theme.getColor(Theme.key_chat_messageTextIn)
        val inSec = palette?.inBubbleSecondary ?: Theme.getColor(Theme.key_chat_inTimeText)

        val outer = FrameLayout(context).apply {
            setPadding(AndroidUtilities.dp(12f), AndroidUtilities.dp(12f), AndroidUtilities.dp(12f), AndroidUtilities.dp(12f))
        }

        val chatBox = FrameLayout(context).apply {
            background = PureDrawableFactory.createStrokeRoundedRect(chatBackdrop, borderColor, 1f, 14f)
            setPadding(AndroidUtilities.dp(12f), AndroidUtilities.dp(12f), AndroidUtilities.dp(12f), AndroidUtilities.dp(12f))
        }

        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.BOTTOM
        }

        val avWrap = FrameLayout(context)
        val av = TextView(context).apply {
            text = BalgramLocale.tr("К", "C")
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
            typeface = AndroidUtilities.bold()
            setTextColor(BalgramSettingsUi.onAccentColor(accent))
            gravity = Gravity.CENTER
            background = PureDrawableFactory.createCircle(accent)
        }
        avWrap.addView(av, FrameLayout.LayoutParams(AndroidUtilities.dp(32f), AndroidUtilities.dp(32f)))
        val dot = View(context).apply {
            background = PureDrawableFactory.createCircleWithStroke(
                BalgramSettingsUi.successColor(),
                chatBackdrop,
                2f
            )
        }
        msgOnlineDot = dot
        avWrap.addView(dot, FrameLayout.LayoutParams(AndroidUtilities.dp(11f), AndroidUtilities.dp(11f), Gravity.BOTTOM or Gravity.END))
        row.addView(avWrap, LinearLayout.LayoutParams(AndroidUtilities.dp(32f), AndroidUtilities.dp(32f)).apply {
            rightMargin = AndroidUtilities.dp(8f)
        })

        val bubble = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(AndroidUtilities.dp(12f), AndroidUtilities.dp(8f), AndroidUtilities.dp(12f), AndroidUtilities.dp(7f))
            addView(TextView(context).apply {
                text = BalgramLocale.tr("Канал", "Channel")
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
                typeface = AndroidUtilities.bold()
                setTextColor(accent)
            })
            addView(TextView(context).apply {
                text = BalgramLocale.tr(
                    "Пример отображения сообщения с выбранными параметрами.",
                    "Sample message with your selected options."
                )
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f)
                setTextColor(inText)
                setLineSpacing(AndroidUtilities.dpf2(1.5f), 1.0f)
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = AndroidUtilities.dp(2f)
            })
        }

        val meta = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
        }
        val fwdWrap = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(ImageView(context).apply {
                setImageResource(R.drawable.msg_forward)
                setColorFilter(inSec)
                scaleType = ImageView.ScaleType.CENTER_INSIDE
            }, LinearLayout.LayoutParams(AndroidUtilities.dp(12f), AndroidUtilities.dp(12f)).apply {
                rightMargin = AndroidUtilities.dp(2f)
            })
            addView(TextView(context).apply {
                text = "42"
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11f)
                setTextColor(inSec)
            })
        }
        msgForwardWrap = fwdWrap
        meta.addView(fwdWrap, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            rightMargin = AndroidUtilities.dp(8f)
        })

        val edIcon = ImageView(context).apply {
            setImageResource(R.drawable.msg_edit)
            setColorFilter(inSec)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
        }
        msgEditedIcon = edIcon
        meta.addView(edIcon, LinearLayout.LayoutParams(AndroidUtilities.dp(12f), AndroidUtilities.dp(12f)).apply {
            rightMargin = AndroidUtilities.dp(6f)
        })
        val edText = TextView(context).apply {
            text = BalgramLocale.tr("изменено", "edited")
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11f)
            setTextColor(inSec)
        }
        msgEditedText = edText
        meta.addView(edText, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            rightMargin = AndroidUtilities.dp(6f)
        })
        meta.addView(TextView(context).apply {
            text = "14:22"
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11f)
            setTextColor(inSec)
        })
        bubble.addView(meta, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            gravity = Gravity.END
            topMargin = AndroidUtilities.dp(5f)
        })

        msgBubbleBody = bubble
        row.addView(bubble, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val shareBtn = FrameLayout(context).apply {
            background = PureDrawableFactory.createCircle(if (BalgramSettingsUi.isDark()) 0x38FFFFFF else 0x22000000)
            addView(ImageView(context).apply {
                setImageResource(R.drawable.msg_forward)
                setColorFilter(if (BalgramSettingsUi.isDark()) Color.WHITE else BalgramSettingsUi.textSecondary())
                scaleType = ImageView.ScaleType.CENTER_INSIDE
            }, FrameLayout.LayoutParams(AndroidUtilities.dp(15f), AndroidUtilities.dp(15f), Gravity.CENTER))
        }
        msgShareSideBtn = shareBtn
        row.addView(shareBtn, LinearLayout.LayoutParams(AndroidUtilities.dp(28f), AndroidUtilities.dp(28f)).apply {
            leftMargin = AndroidUtilities.dp(8f)
        })

        chatBox.addView(row, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        outer.addView(chatBox, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        refreshMessageBubblePreview()
        return outer
    }

    private fun refreshMessageBubblePreview() {
        val bubble = msgBubbleBody ?: return
        val palette = PureThemeManager.getActivePalette()
        val inBg = palette?.inBubble ?: Theme.getColor(Theme.key_chat_inBubble)
        val noTail = BalgramConfig.isRemoveMessageTail()
        bubble.background = PureDrawableFactory.createRoundedRect(
            inBg,
            16f,
            16f,
            16f,
            if (noTail) 16f else 4f
        )
        msgOnlineDot?.visibility = if (BalgramConfig.isShowOnlineIndicator()) View.VISIBLE else View.GONE
        msgForwardWrap?.visibility = if (BalgramConfig.isShowForwardCount()) View.VISIBLE else View.GONE
        val iconOnly = BalgramConfig.isEditedAsIcon()
        msgEditedIcon?.visibility = if (iconOnly) View.VISIBLE else View.GONE
        msgEditedText?.visibility = if (iconOnly) View.GONE else View.VISIBLE
        msgShareSideBtn?.visibility = if (BalgramConfig.isHideShareButton()) View.GONE else View.VISIBLE

        val lp = bubble.layoutParams as? LinearLayout.LayoutParams
        if (lp != null) {
            lp.rightMargin = if (BalgramConfig.isWideChannelPosts()) 0 else AndroidUtilities.dp(24f)
            bubble.layoutParams = lp
        }
    }
}
