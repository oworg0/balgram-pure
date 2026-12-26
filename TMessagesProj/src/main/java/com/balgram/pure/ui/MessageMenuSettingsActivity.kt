package com.balgram.pure.ui

import android.content.Context
import android.graphics.Color
import android.transition.AutoTransition
import android.transition.TransitionManager
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.config.BalgramConfig.MessageMenuStyle
import com.balgram.pure.i18n.BalgramLocale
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

/**
 * "Меню сообщения" settings screen (opened from "Чаты → Сообщения и ввод"):
 * - Live interactive native preview: reactions bar, lifted bubble, context menu, bottom grouped actions pill.
 * - Section "Внешний вид": style selector (Glass / Classic / Compact), Lift message, Group message menu.
 * - Section "Пункты меню": toggles with crisp native outline icons.
 */
class MessageMenuSettingsActivity : BaseFragment() {

    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null
    private var previewRoot: FrameLayout? = null
    private var previewColumn: LinearLayout? = null

    override fun onResume() {
        super.onResume()
        actionBar?.setTitle(BalgramLocale.tr("Меню сообщения", "Message menu"))
        parentActivity?.let { rebuildUi(it) }
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle(BalgramLocale.tr("Меню сообщения", "Message menu"))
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

    private fun refreshPreview(context: Context, animate: Boolean = true) {
        val root = previewRoot ?: return
        val col = previewColumn ?: return
        if (animate && root.isAttachedToWindow) {
            try {
                TransitionManager.beginDelayedTransition(root, AutoTransition().setDuration(160L))
            } catch (_: Throwable) {
            }
        }
        col.removeAllViews()
        populatePreview(context, root, col)
    }

    private fun populatePreview(context: Context, backdrop: FrameLayout, col: LinearLayout) {
        val menuStyle = BalgramConfig.getMessageMenuStyle()
        val lift = BalgramConfig.isMsgMenuLiftMessage()
        val grouped = BalgramConfig.isMsgMenuGroupActions()
        val isDark = BalgramSettingsUi.isDark()
        val palette = PureThemeManager.getActivePalette()
        val baseChatBg = palette?.background ?: BalgramSettingsUi.screenBackgroundColor()
        val inBg = palette?.inBubble ?: Theme.getColor(Theme.key_chat_inBubble)
        val inText = palette?.inBubbleText ?: Theme.getColor(Theme.key_chat_messageTextIn)
        val inSec = palette?.inBubbleSecondary ?: Theme.getColor(Theme.key_chat_inTimeText)

        // Backdrop dims subtly when "Поднимать сообщение" is enabled
        val bgTint = if (lift) {
            PureThemePalette.mix(baseChatBg, Color.BLACK, if (isDark) 0.42f else 0.16f)
        } else {
            baseChatBg
        }
        backdrop.background = PureDrawableFactory.createRoundedRect(bgTint, BalgramSettingsUi.cardRadiusDp())

        val surfaceColor = when (menuStyle) {
            MessageMenuStyle.GLASS -> PureThemePalette.withAlpha(
                if (isDark) 0xFF1F1F23.toInt() else 0xFFFFFFFF.toInt(),
                if (isDark) 0xD8 else 0xDC
            )
            MessageMenuStyle.CLASSIC -> if (isDark) 0xFF1C1C1F.toInt() else 0xFFFFFFFF.toInt()
            MessageMenuStyle.COMPACT -> if (isDark) 0xFF19191C.toInt() else 0xFFFFFFFF.toInt()
        }
        val menuRadius = when (menuStyle) {
            MessageMenuStyle.GLASS -> 16f
            MessageMenuStyle.CLASSIC -> 12f
            MessageMenuStyle.COMPACT -> 14f
        }
        val menuStroke = if (menuStyle == MessageMenuStyle.GLASS) {
            PureThemePalette.withAlpha(if (isDark) Color.WHITE else Color.BLACK, if (isDark) 0x1E else 0x10)
        } else {
            0
        }
        val textColor = BalgramSettingsUi.textPrimary()
        val iconColor = BalgramSettingsUi.textSecondary()

        // 1. Reaction pill bar
        val reactionsPill = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = if (menuStroke != 0) {
                PureDrawableFactory.createStrokeRoundedRect(surfaceColor, menuStroke, 1f, 20f)
            } else {
                PureDrawableFactory.createPill(surfaceColor, 20f)
            }
            setPadding(AndroidUtilities.dp(10f), AndroidUtilities.dp(6f), AndroidUtilities.dp(10f), AndroidUtilities.dp(6f))
            elevation = AndroidUtilities.dp(if (lift) 6f else 2f).toFloat()
            listOf("👍", "❤️", "😂", "🔥", "😮", "😢").forEach { emoji ->
                addView(TextView(context).apply {
                    text = emoji
                    setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17f)
                    gravity = Gravity.CENTER
                    setPadding(AndroidUtilities.dp(5f), 0, AndroidUtilities.dp(5f), 0)
                })
            }
        }
        col.addView(reactionsPill, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.START, 0, 0, 0, 8))

        // 2. Message bubble (raised above backdrop when lift == true)
        val bubble = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.BOTTOM
            background = PureDrawableFactory.createRoundedRect(inBg, 15f, 15f, 15f, 5f)
            setPadding(AndroidUtilities.dp(12f), AndroidUtilities.dp(8f), AndroidUtilities.dp(10f), AndroidUtilities.dp(8f))
            elevation = AndroidUtilities.dp(if (lift) 10f else 0f).toFloat()
            scaleX = if (lift) 1.02f else 1f
            scaleY = if (lift) 1.02f else 1f
            alpha = if (lift) 1f else 0.78f
            addView(TextView(context).apply {
                text = BalgramLocale.tr(
                    "Привет! Посмотри, как выглядит меню.",
                    "Hi! Check out how the menu looks."
                )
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
        col.addView(bubble, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.START, 0, 0, 24, 8))

        // 3. Context menu card
        val compact = menuStyle == MessageMenuStyle.COMPACT
        val menuCard = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = if (menuStroke != 0) {
                PureDrawableFactory.createStrokeRoundedRect(surfaceColor, menuStroke, 1f, menuRadius)
            } else {
                PureDrawableFactory.createRoundedRect(surfaceColor, menuRadius)
            }
            elevation = AndroidUtilities.dp(8f).toFloat()
            setPadding(0, AndroidUtilities.dp(if (compact) 3f else 4f), 0, AndroidUtilities.dp(if (compact) 3f else 4f))
        }

        val entries = ArrayList<Triple<Int, String, Int>>()
        if (!grouped) {
            entries.add(Triple(R.drawable.menu_reply, BalgramLocale.tr("Ответить", "Reply"), textColor))
            entries.add(Triple(R.drawable.msg_copy, BalgramLocale.tr("Копировать", "Copy"), textColor))
            entries.add(Triple(R.drawable.msg_forward, BalgramLocale.tr("Переслать", "Forward"), textColor))
        }
        if (BalgramConfig.isMsgMenuPin()) {
            entries.add(Triple(R.drawable.msg_pin, BalgramLocale.tr("Закрепить", "Pin"), textColor))
        }
        if (BalgramConfig.isMsgMenuTranslate()) {
            entries.add(Triple(R.drawable.msg_translate, BalgramLocale.tr("Перевести", "Translate"), textColor))
        }
        if (BalgramConfig.isMsgMenuCopyLink()) {
            entries.add(Triple(R.drawable.msg_link, BalgramLocale.tr("Копировать ссылку", "Copy link"), textColor))
        }
        if (BalgramConfig.isMsgMenuAi()) {
            entries.add(Triple(R.drawable.input_ai_star, BalgramLocale.tr("Спросить AI", "Ask AI"), textColor))
        }
        if (BalgramConfig.isMsgMenuStt()) {
            entries.add(Triple(R.drawable.msg_filled_data_voice, BalgramLocale.tr("Расшифровать (STT)", "Transcribe (STT)"), textColor))
        }
        if (BalgramConfig.isMsgMenuTts()) {
            entries.add(Triple(R.drawable.msg_voice_speaker, BalgramLocale.tr("Озвучить (TTS)", "Read aloud (TTS)"), textColor))
        }
        if (BalgramConfig.isMsgMenuCopyPhoto()) {
            entries.add(Triple(R.drawable.msg_photos, BalgramLocale.tr("Копировать фото", "Copy photo"), textColor))
        }
        if (BalgramConfig.isMsgMenuSave()) {
            entries.add(Triple(R.drawable.msg_download, BalgramLocale.tr("Сохранить", "Save"), textColor))
        }
        if (BalgramConfig.isMsgMenuRepeat()) {
            entries.add(Triple(R.drawable.msg_retry, BalgramLocale.tr("Повторить (+1)", "Repeat (+1)"), textColor))
        }
        if (BalgramConfig.isMsgMenuClear()) {
            entries.add(Triple(R.drawable.msg_clear, BalgramLocale.tr("Очистить", "Clear"), textColor))
        }
        if (BalgramConfig.isMsgMenuHistory()) {
            entries.add(Triple(R.drawable.msg_edit, BalgramLocale.tr("История сообщений", "Message history"), textColor))
        }
        if (BalgramConfig.isMsgMenuReport()) {
            entries.add(Triple(R.drawable.msg_report, BalgramLocale.tr("Пожаловаться", "Report"), textColor))
        }
        if (BalgramConfig.isMsgMenuDetails()) {
            entries.add(Triple(R.drawable.msg_info, BalgramLocale.tr("Детали", "Details"), textColor))
        }
        if (!grouped) {
            entries.add(Triple(R.drawable.msg_delete, BalgramLocale.tr("Удалить", "Delete"), BalgramSettingsUi.dangerColor()))
        }

        if (entries.isEmpty()) {
            menuCard.addView(TextView(context).apply {
                text = BalgramLocale.tr("Нет активных пунктов", "No active items")
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
                setTextColor(iconColor)
                gravity = Gravity.CENTER
                setPadding(AndroidUtilities.dp(14f), AndroidUtilities.dp(10f), AndroidUtilities.dp(14f), AndroidUtilities.dp(10f))
            })
        } else {
            val rowPadV = if (compact) 5.5f else 7.5f
            val rowTextSp = if (compact) 12.5f else 13.5f
            val iconSizeDp = if (compact) 17f else 19f
            entries.forEach { (iconRes, label, labelColor) ->
                val isDanger = labelColor == BalgramSettingsUi.dangerColor()
                val itemRow = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(AndroidUtilities.dp(13f), AndroidUtilities.dp(rowPadV), AndroidUtilities.dp(13f), AndroidUtilities.dp(rowPadV))
                    addView(ImageView(context).apply {
                        setImageResource(iconRes)
                        scaleType = ImageView.ScaleType.CENTER_INSIDE
                        setColorFilter(if (isDanger) labelColor else iconColor)
                    }, LinearLayout.LayoutParams(AndroidUtilities.dp(iconSizeDp), AndroidUtilities.dp(iconSizeDp)).apply {
                        rightMargin = AndroidUtilities.dp(11f)
                    })
                    addView(TextView(context).apply {
                        text = label
                        setTextSize(TypedValue.COMPLEX_UNIT_DIP, rowTextSp)
                        setTextColor(labelColor)
                        maxLines = 1
                    })
                }
                menuCard.addView(itemRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
            }
        }
        col.addView(menuCard, LayoutHelper.createLinear(224, LayoutHelper.WRAP_CONTENT, Gravity.START))

        // 4. Bottom grouped quick-actions capsule (clean centered icons, no truncated text)
        if (grouped) {
            val pill = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                background = if (menuStroke != 0) {
                    PureDrawableFactory.createStrokeRoundedRect(surfaceColor, menuStroke, 1f, 22f)
                } else {
                    PureDrawableFactory.createPill(surfaceColor, 22f)
                }
                elevation = AndroidUtilities.dp(8f).toFloat()
                setPadding(AndroidUtilities.dp(8f), AndroidUtilities.dp(6f), AndroidUtilities.dp(8f), AndroidUtilities.dp(6f))
            }
            val quick = listOf(
                R.drawable.menu_reply to textColor,
                R.drawable.msg_delete to BalgramSettingsUi.dangerColor(),
                R.drawable.msg_copy to textColor,
                R.drawable.msg_forward to textColor
            )
            quick.forEach { (iconRes, tint) ->
                pill.addView(ImageView(context).apply {
                    setImageResource(iconRes)
                    scaleType = ImageView.ScaleType.CENTER_INSIDE
                    setColorFilter(tint)
                    setPadding(AndroidUtilities.dp(4f), AndroidUtilities.dp(4f), AndroidUtilities.dp(4f), AndroidUtilities.dp(4f))
                }, LinearLayout.LayoutParams(0, AndroidUtilities.dp(32f), 1f))
            }
            col.addView(pill, LayoutHelper.createLinear(224, LayoutHelper.WRAP_CONTENT, Gravity.START, 0, 7, 0, 0))
        }
    }

    private fun rebuildUi(context: Context) {
        val container = contentLayout ?: return
        container.removeAllViews()
        actionBar?.setTitle(BalgramLocale.tr("Меню сообщения", "Message menu"))
        BalgramSettingsUi.refreshScaffold(rootScroll, actionBar)

        val accent = BalgramSettingsUi.accentColor()

        // 1. Live interactive preview
        val m = BalgramSettingsUi.sideMarginPx()
        val pRoot = FrameLayout(context).apply {
            setPadding(AndroidUtilities.dp(14f), AndroidUtilities.dp(14f), AndroidUtilities.dp(14f), AndroidUtilities.dp(14f))
        }
        val pCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        pRoot.addView(pCol, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT.toFloat()))
        previewRoot = pRoot
        previewColumn = pCol
        populatePreview(context, pRoot, pCol)

        container.addView(pRoot, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            setMargins(m, AndroidUtilities.dp(8f), m, AndroidUtilities.dp(2f))
        })

        // 2. Внешний вид
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Внешний вид", "Appearance")))
        val appearanceCard = BalgramSettingsUi.createCard(context)

        val styleValueRef = arrayOfNulls<TextView>(1)
        val styleRow = BalgramSettingsUi.createNavRow(
            context = context,
            title = BalgramLocale.tr("Стиль меню сообщения", "Message menu style"),
            value = BalgramConfig.getMessageMenuStyle().title,
            valueColor = accent,
            showDivider = true
        ) {
            val styles = MessageMenuStyle.values()
            val labels = styles.map { it.title }.toTypedArray()
            val currentIdx = styles.indexOf(BalgramConfig.getMessageMenuStyle()).coerceAtLeast(0)
            BalgramSettingsUi.showSingleChoiceDialog(
                context,
                BalgramLocale.tr("Стиль меню сообщения", "Message menu style"),
                labels,
                currentIdx
            ) { which ->
                BalgramConfig.setMessageMenuStyle(styles[which])
                styleValueRef[0]?.text = styles[which].title
                refreshPreview(context)
            }
        }
        // Cache value text view cleanly
        findValueTextView(styleRow)?.let { styleValueRef[0] = it }
        appearanceCard.addView(styleRow)

        appearanceCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Поднимать сообщение", "Lift message"),
                subtitle = BalgramLocale.tr("Над меню на размытом фоне", "Above menu over blurred backdrop"),
                checked = BalgramConfig.isMsgMenuLiftMessage(),
                showDivider = true
            ) {
                BalgramConfig.setMsgMenuLiftMessage(it)
                refreshPreview(context)
            }
        )
        appearanceCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Группировать меню сообщения", "Group message menu"),
                subtitle = BalgramLocale.tr("Быстрые действия в нижней панели", "Quick actions in a bottom bar"),
                checked = BalgramConfig.isMsgMenuGroupActions(),
                showDivider = false
            ) {
                BalgramConfig.setMsgMenuGroupActions(it)
                refreshPreview(context)
            }
        )
        BalgramSettingsUi.addCardWithEdges(container, appearanceCard)

        // 3. Пункты меню (with native outline icons)
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Пункты меню", "Menu items")))
        val itemsCard = BalgramSettingsUi.createCard(context)

        itemsCard.addView(
            BalgramSettingsUi.createIconSwitchRow(
                context = context,
                iconRes = R.drawable.msg_voice_speaker,
                title = BalgramLocale.tr("Озвучить (TTS)", "Read aloud (TTS)"),
                checked = BalgramConfig.isMsgMenuTts(),
                showDivider = true
            ) {
                BalgramConfig.setMsgMenuTts(it)
                refreshPreview(context)
            }
        )
        itemsCard.addView(
            BalgramSettingsUi.createIconSwitchRow(
                context = context,
                iconRes = R.drawable.msg_filled_data_voice,
                title = BalgramLocale.tr("Расшифровать (STT)", "Transcribe (STT)"),
                checked = BalgramConfig.isMsgMenuStt(),
                showDivider = true
            ) {
                BalgramConfig.setMsgMenuStt(it)
                refreshPreview(context)
            }
        )
        itemsCard.addView(
            BalgramSettingsUi.createIconSwitchRow(
                context = context,
                iconRes = R.drawable.input_ai_star,
                title = BalgramLocale.tr("Спросить AI", "Ask AI"),
                checked = BalgramConfig.isMsgMenuAi(),
                showDivider = true
            ) {
                BalgramConfig.setMsgMenuAi(it)
                refreshPreview(context)
            }
        )
        itemsCard.addView(
            BalgramSettingsUi.createIconSwitchRow(
                context = context,
                iconRes = R.drawable.msg_translate,
                title = BalgramLocale.tr("Перевести", "Translate"),
                checked = BalgramConfig.isMsgMenuTranslate(),
                showDivider = true
            ) {
                BalgramConfig.setMsgMenuTranslate(it)
                refreshPreview(context)
            }
        )
        itemsCard.addView(
            BalgramSettingsUi.createIconSwitchRow(
                context = context,
                iconRes = R.drawable.msg_pin,
                title = BalgramLocale.tr("Закрепить", "Pin"),
                checked = BalgramConfig.isMsgMenuPin(),
                showDivider = true
            ) {
                BalgramConfig.setMsgMenuPin(it)
                refreshPreview(context)
            }
        )
        itemsCard.addView(
            BalgramSettingsUi.createIconSwitchRow(
                context = context,
                iconRes = R.drawable.msg_link,
                title = BalgramLocale.tr("Копировать ссылку", "Copy link"),
                checked = BalgramConfig.isMsgMenuCopyLink(),
                showDivider = true
            ) {
                BalgramConfig.setMsgMenuCopyLink(it)
                refreshPreview(context)
            }
        )
        itemsCard.addView(
            BalgramSettingsUi.createIconSwitchRow(
                context = context,
                iconRes = R.drawable.msg_photos,
                title = BalgramLocale.tr("Копировать фото", "Copy photo"),
                checked = BalgramConfig.isMsgMenuCopyPhoto(),
                showDivider = true
            ) {
                BalgramConfig.setMsgMenuCopyPhoto(it)
                refreshPreview(context)
            }
        )
        itemsCard.addView(
            BalgramSettingsUi.createIconSwitchRow(
                context = context,
                iconRes = R.drawable.msg_download,
                title = BalgramLocale.tr("Сохранить", "Save"),
                checked = BalgramConfig.isMsgMenuSave(),
                showDivider = true
            ) {
                BalgramConfig.setMsgMenuSave(it)
                refreshPreview(context)
            }
        )
        itemsCard.addView(
            BalgramSettingsUi.createIconSwitchRow(
                context = context,
                iconRes = R.drawable.msg_retry,
                title = BalgramLocale.tr("Повторить", "Repeat"),
                subtitle = BalgramLocale.tr("+1 в текущий чат", "+1 to current chat"),
                checked = BalgramConfig.isMsgMenuRepeat(),
                showDivider = true
            ) {
                BalgramConfig.setMsgMenuRepeat(it)
                refreshPreview(context)
            }
        )
        itemsCard.addView(
            BalgramSettingsUi.createIconSwitchRow(
                context = context,
                iconRes = R.drawable.msg_clear,
                title = BalgramLocale.tr("Очистить", "Clear"),
                checked = BalgramConfig.isMsgMenuClear(),
                showDivider = true
            ) {
                BalgramConfig.setMsgMenuClear(it)
                refreshPreview(context)
            }
        )
        itemsCard.addView(
            BalgramSettingsUi.createIconSwitchRow(
                context = context,
                iconRes = R.drawable.msg_edit,
                title = BalgramLocale.tr("История сообщений", "Message history"),
                checked = BalgramConfig.isMsgMenuHistory(),
                showDivider = true
            ) {
                BalgramConfig.setMsgMenuHistory(it)
                refreshPreview(context)
            }
        )
        itemsCard.addView(
            BalgramSettingsUi.createIconSwitchRow(
                context = context,
                iconRes = R.drawable.msg_report,
                title = BalgramLocale.tr("Пожаловаться", "Report"),
                checked = BalgramConfig.isMsgMenuReport(),
                showDivider = true
            ) {
                BalgramConfig.setMsgMenuReport(it)
                refreshPreview(context)
            }
        )
        itemsCard.addView(
            BalgramSettingsUi.createIconSwitchRow(
                context = context,
                iconRes = R.drawable.msg_info,
                title = BalgramLocale.tr("Детали", "Details"),
                checked = BalgramConfig.isMsgMenuDetails(),
                showDivider = false
            ) {
                BalgramConfig.setMsgMenuDetails(it)
                refreshPreview(context)
            }
        )
        BalgramSettingsUi.addCardWithEdges(container, itemsCard)
    }

    private fun findValueTextView(navRow: ViewGroup): TextView? {
        val inner = navRow.getChildAt(0) as? LinearLayout ?: return null
        for (i in inner.childCount - 1 downTo 0) {
            val child = inner.getChildAt(i)
            if (child is TextView) return child
        }
        return null
    }
}
