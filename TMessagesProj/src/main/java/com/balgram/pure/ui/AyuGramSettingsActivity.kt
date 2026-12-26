package com.balgram.pure.ui

import android.content.Context
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.data.ayu.AyuMediaManager
import com.balgram.pure.data.ayu.AyuMessageManager
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.ui.common.BalgramSettingsUi
import com.balgram.pure.ui.theme.PureDrawableFactory
import com.balgram.pure.ui.theme.PureThemeManager
import com.balgram.pure.ui.theme.PureThemePalette
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.R
import org.telegram.messenger.UserConfig
import org.telegram.messenger.UserObject
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.LayoutHelper

/**
 * Privacy & Ghost Mode settings screen ("Призрак и история").
 * Uses expandable switch rows for Ghost Mode, Deleted Messages, Edit History, and Media Saving,
 * with strict locking of dependent controls and standalone Silent / Scheduled switches.
 */
class AyuGramSettingsActivity : BaseFragment() {

    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null

    private var ghostExpanded = false
    private var deletedExpanded = false
    private var editedExpanded = false
    private var mediaExpanded = false
    private var savedMediaMask: BooleanArray? = null

    private var ghostDotView: View? = null
    private var ghostStatusLabel: TextView? = null
    private var phoneDotView: View? = null
    private var phoneStatusLabel: TextView? = null
    private var deletedBubble: LinearLayout? = null
    private var deletedMetaRow: LinearLayout? = null
    private var editedTagView: TextView? = null
    private var statsTextView: TextView? = null

    private fun countGhostActive(): Int {
        var c = 0
        if (BalgramConfig.isAyuGhostDontReadMessages()) c++
        if (BalgramConfig.isAyuGhostDontSendTyping()) c++
        if (BalgramConfig.isAyuGhostDontSendOnline()) c++
        if (BalgramConfig.isAyuGhostDontReadStories()) c++
        if (BalgramConfig.isAyuGhostAskBeforeStory()) c++
        if (BalgramConfig.isAyuGhostMarkReadOnInteract()) c++
        return c
    }

    private fun countDeletedTypesActive(): Int {
        var c = 0
        if (BalgramConfig.isAyuSaveDeletedPrivate()) c++
        if (BalgramConfig.isAyuSaveDeletedGroups()) c++
        if (BalgramConfig.isAyuSaveDeletedChannels()) c++
        if (BalgramConfig.isAyuSaveDeletedBotMessages()) c++
        if (BalgramConfig.isAyuSaveDeletedBotChats()) c++
        return c
    }

    private fun countEditedTypesActive(): Int {
        var c = 0
        if (BalgramConfig.isAyuSaveEditedPrivate()) c++
        if (BalgramConfig.isAyuSaveEditedGroups()) c++
        if (BalgramConfig.isAyuSaveEditedChannels()) c++
        if (BalgramConfig.isAyuSaveEditedBotMessages()) c++
        if (BalgramConfig.isAyuSaveEditedBotChats()) c++
        return c
    }

    private fun currentMediaMask(): BooleanArray = booleanArrayOf(
        BalgramConfig.isAyuSaveMediaPrivate(),
        BalgramConfig.isAyuSaveMediaPublicChannels(),
        BalgramConfig.isAyuSaveMediaPrivateChannels(),
        BalgramConfig.isAyuSaveMediaPublicGroups(),
        BalgramConfig.isAyuSaveMediaPrivateGroups()
    )

    private fun applyMediaMask(mask: BooleanArray) {
        BalgramConfig.setAyuSaveMediaPrivate(mask[0])
        BalgramConfig.setAyuSaveMediaPublicChannels(mask[1])
        BalgramConfig.setAyuSaveMediaPrivateChannels(mask[2])
        BalgramConfig.setAyuSaveMediaPublicGroups(mask[3])
        BalgramConfig.setAyuSaveMediaPrivateGroups(mask[4])
    }

    private fun countMediaActive(): Int = currentMediaMask().count { it }

    override fun onResume() {
        super.onResume()
        parentActivity?.let { rebuildUi(it) }
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle(BalgramLocale.tr("Призрак и история", "Ghost & history"))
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

    private fun modeText(mode: Int): String =
        if (mode == BalgramConfig.AYU_MODE_INCLUDE) {
            BalgramLocale.tr("Только выбранные", "Only selected")
        } else {
            BalgramLocale.tr("Кроме выбранных", "All except selected")
        }

    private fun botAccountLabel(): String {
        val acc = BalgramConfig.getAyuBotAccount()
        if (acc < 0) return BalgramLocale.tr("Текущий", "Current")
        val uc = UserConfig.getInstance(acc)
        return if (uc.isClientActivated && uc.currentUser != null) {
            "${acc + 1}. ${UserObject.getUserName(uc.currentUser)}"
        } else {
            BalgramLocale.trFmt("Аккаунт #%d", "Account #%d", acc + 1)
        }
    }

    private fun buildStatsText(): String {
        val stats = AyuMessageManager.getStats()
        val mediaSize = AndroidUtilities.formatFileSize(AyuMediaManager.getCacheSizeBytes())
        val mediaCount = AyuMediaManager.getCacheFileCount()
        return BalgramLocale.trFmt(
            "Удалённых: %d  ·  Правок: %d\n",
            "Deleted: %d  ·  Edits: %d\n",
            stats.deletedCount,
            stats.editedCount
        ) + BalgramLocale.trFmt(
            "Визитов: %d  ·  Прочтений: %d\n",
            "Last seen: %d  ·  Read dates: %d\n",
            stats.activityCount,
            stats.readDatesCount
        ) + BalgramLocale.trFmt(
            "Кэш медиа: %d (%s)",
            "Media cache: %d (%s)",
            mediaCount,
            mediaSize
        )
    }

    private fun createLivePreviewCard(context: Context): LinearLayout {
        val palette = PureThemeManager.getActivePalette()
        val chatBg = palette?.background ?: BalgramSettingsUi.screenBackgroundColor()
        val inBg = palette?.inBubble ?: Theme.getColor(Theme.key_chat_inBubble)
        val outBg = palette?.outBubble ?: Theme.getColor(Theme.key_chat_outBubble)
        val inText = palette?.inBubbleText ?: Theme.getColor(Theme.key_chat_messageTextIn)
        val outText = palette?.outBubbleText ?: Theme.getColor(Theme.key_chat_messageTextOut)
        val outSec = palette?.outBubbleSecondary ?: Theme.getColor(Theme.key_chat_outTimeText)
        val bubbleRadius = if (BalgramSettingsUi.isOldClassic()) 8f else 16f
        val tailRadius = if (BalgramSettingsUi.isOldClassic()) 2f else 5f

        val card = BalgramSettingsUi.createCard(context)

        // Calm status bar with indicator dots (no unicode circles)
        val statusBar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(11f), AndroidUtilities.dp(16f), AndroidUtilities.dp(11f))
        }

        val ghostPill = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            val dot = BalgramSettingsUi.createStatusDot(context, BalgramSettingsUi.neutralDotColor(), 7f)
            ghostDotView = dot
            (dot.layoutParams as LinearLayout.LayoutParams).rightMargin = AndroidUtilities.dp(6f)
            addView(dot)
            val tv = TextView(context).apply {
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
                typeface = AndroidUtilities.bold()
            }
            ghostStatusLabel = tv
            addView(tv)
        }
        statusBar.addView(ghostPill, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val phonePill = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            val dot = BalgramSettingsUi.createStatusDot(context, BalgramSettingsUi.neutralDotColor(), 7f)
            phoneDotView = dot
            (dot.layoutParams as LinearLayout.LayoutParams).rightMargin = AndroidUtilities.dp(6f)
            addView(dot)
            val tv = TextView(context).apply {
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
                typeface = AndroidUtilities.bold()
            }
            phoneStatusLabel = tv
            addView(tv)
        }
        statusBar.addView(phonePill)
        card.addView(statusBar)

        // Mini chat surface
        val chatSurface = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(chatBg)
            setPadding(AndroidUtilities.dp(14f), AndroidUtilities.dp(12f), AndroidUtilities.dp(14f), AndroidUtilities.dp(12f))
        }

        val delBubble = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = PureDrawableFactory.createRoundedRect(inBg, bubbleRadius, bubbleRadius, bubbleRadius, tailRadius)
            setPadding(AndroidUtilities.dp(12f), AndroidUtilities.dp(8f), AndroidUtilities.dp(12f), AndroidUtilities.dp(6f))
            addView(TextView(context).apply {
                text = BalgramLocale.tr("Удалённое сообщение сохранено", "Deleted message saved")
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f)
                setTextColor(inText)
            })
        }
        val delMeta = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
        }
        deletedMetaRow = delMeta
        delBubble.addView(delMeta, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            gravity = Gravity.END
            topMargin = AndroidUtilities.dp(3f)
        })
        deletedBubble = delBubble
        val delLp = LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.START)
        delLp.rightMargin = AndroidUtilities.dp(36f)
        delLp.bottomMargin = AndroidUtilities.dp(8f)
        chatSurface.addView(delBubble, delLp)

        val edBubble = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = PureDrawableFactory.createRoundedRect(outBg, bubbleRadius, bubbleRadius, tailRadius, bubbleRadius)
            setPadding(AndroidUtilities.dp(12f), AndroidUtilities.dp(8f), AndroidUtilities.dp(12f), AndroidUtilities.dp(6f))
            addView(TextView(context).apply {
                text = BalgramLocale.tr("Встречаемся в 19:00 у входа", "Meet at 7:00 PM at the entrance")
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f)
                setTextColor(outText)
            })
        }
        val edMeta = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
        }
        val edTag = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 10.5f)
            setTextColor(outSec)
        }
        editedTagView = edTag
        edMeta.addView(edTag)
        edMeta.addView(TextView(context).apply {
            text = "14:21"
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 10.5f)
            setTextColor(outSec)
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            leftMargin = AndroidUtilities.dp(6f)
        })
        edBubble.addView(edMeta, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            gravity = Gravity.END
            topMargin = AndroidUtilities.dp(3f)
        })
        val edLp = LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.END)
        edLp.leftMargin = AndroidUtilities.dp(36f)
        chatSurface.addView(edBubble, edLp)

        card.addView(chatSurface)
        updateLivePreview(context)
        return card
    }

    private fun updateLivePreview(context: Context) {
        val accent = BalgramSettingsUi.accentColor()
        val textSecondary = BalgramSettingsUi.textSecondary()
        val ghostOn = BalgramConfig.isAyuGhostEnabled()
        val phoneHidden = BalgramConfig.isAyuHidePhoneNumber()
        val saveDeleted = BalgramConfig.isAyuSaveDeleted()
        val saveEdited = BalgramConfig.isAyuSaveEdited()
        val delColor = BalgramConfig.getAyuDeletedMarkColor()
        val delAlpha = BalgramConfig.getAyuDeletedAlphaPercent() / 100f
        val markStyle = BalgramConfig.getAyuDeletedMarkStyle()

        val gColor = if (ghostOn) BalgramSettingsUi.successColor() else BalgramSettingsUi.neutralDotColor()
        ghostDotView?.background = PureDrawableFactory.createCircle(gColor)
        ghostStatusLabel?.apply {
            text = if (ghostOn) BalgramLocale.tr("Призрак включён", "Ghost mode on") else BalgramLocale.tr("Обычный режим", "Normal mode")
            setTextColor(if (ghostOn) BalgramSettingsUi.textPrimary() else textSecondary)
        }

        val pColor = if (phoneHidden) accent else BalgramSettingsUi.neutralDotColor()
        phoneDotView?.background = PureDrawableFactory.createCircle(pColor)
        phoneStatusLabel?.apply {
            text = if (phoneHidden) BalgramLocale.tr("Номер скрыт", "Number hidden") else BalgramLocale.tr("Номер виден", "Number visible")
            setTextColor(if (phoneHidden) BalgramSettingsUi.textPrimary() else textSecondary)
        }

        deletedBubble?.alpha = if (saveDeleted) delAlpha else 0.35f
        deletedMetaRow?.let { meta ->
            meta.removeAllViews()
            if (saveDeleted) {
                when (markStyle) {
                    BalgramConfig.DeletedMarkStyle.NONE -> {
                        // no mark
                    }
                    BalgramConfig.DeletedMarkStyle.TEXT -> {
                        meta.addView(TextView(context).apply {
                            text = BalgramLocale.tr("удалено", "deleted")
                            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 10.5f)
                            typeface = AndroidUtilities.bold()
                            setTextColor(delColor)
                        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                            rightMargin = AndroidUtilities.dp(5f)
                        })
                    }
                    else -> {
                        val iconView = View(context).apply {
                            background = AyuMessageManager.DeletedMarkDrawable(markStyle, AndroidUtilities.dp(12f), delColor)
                        }
                        meta.addView(iconView, LinearLayout.LayoutParams(AndroidUtilities.dp(12f), AndroidUtilities.dp(12f)).apply {
                            rightMargin = AndroidUtilities.dp(4f)
                        })
                    }
                }
            } else {
                meta.addView(TextView(context).apply {
                    text = BalgramLocale.tr("скрыто", "hidden")
                    setTextSize(TypedValue.COMPLEX_UNIT_DIP, 10.5f)
                    setTextColor(textSecondary)
                }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    rightMargin = AndroidUtilities.dp(5f)
                })
            }
            meta.addView(TextView(context).apply {
                text = "14:20"
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 10.5f)
                setTextColor(PureThemeManager.getActivePalette()?.inBubbleSecondary ?: Theme.getColor(Theme.key_chat_inTimeText))
            })
        }

        editedTagView?.text = if (saveEdited) {
            BalgramLocale.tr("ред. (2 версии)", "edited (2 versions)")
        } else {
            BalgramLocale.tr("ред.", "edited")
        }
        statsTextView?.text = buildStatsText()
    }

    private fun rebuildUi(context: Context) {
        val container = contentLayout ?: return
        container.removeAllViews()
        actionBar?.setTitle(BalgramLocale.tr("Призрак и история", "Ghost & history"))
        BalgramSettingsUi.refreshScaffold(rootScroll, actionBar)

        val accent = BalgramSettingsUi.accentColor()

        // Live preview card
        BalgramSettingsUi.addCardWithEdges(container, createLivePreviewCard(context), topDp = 8f, bottomDp = 2f)

        // Dependent view refs for instant hard-locking on master toggle changes
        lateinit var mediaExpandable: BalgramSettingsUi.ExpandableSwitchRow
        lateinit var archiveSwitchRow: LinearLayout
        lateinit var appearHeader: TextView
        lateinit var appearCard: LinearLayout

        fun syncHistoryLocks() {
            val saveDel = BalgramConfig.isAyuSaveDeleted()
            val saveEd = BalgramConfig.isAyuSaveEdited()
            BalgramSettingsUi.setSectionEnabled(mediaExpandable.root, saveDel)
            BalgramSettingsUi.setSectionEnabled(archiveSwitchRow, saveDel || saveEd)
            BalgramSettingsUi.setSectionEnabled(appearHeader, saveDel)
            BalgramSettingsUi.setSectionEnabled(appearCard, saveDel)
        }

        // 1. Призрак (accordion + standalone Silent / Scheduled)
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Призрак", "Ghost")))
        val ghostCard = BalgramSettingsUi.createCard(context)

        var ghostRowRef: BalgramSettingsUi.ExpandableSwitchRow? = null
        val ghostRow = BalgramSettingsUi.createExpandableSwitchRow(
            context = context,
            title = BalgramLocale.tr("Режим призрака", "Ghost mode"),
            counterText = "${countGhostActive()}/6",
            checked = BalgramConfig.isAyuGhostEnabled(),
            expandedInitial = ghostExpanded,
            showDivider = true,
            onExpandedChanged = { ghostExpanded = it },
            onCheckedChanged = { on ->
                BalgramConfig.setAyuGhostEnabled(on)
                updateLivePreview(context)
            }
        ) { body ->
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Не отмечать прочитанным", "Don't send read receipts"),
                    checked = BalgramConfig.isAyuGhostDontReadMessages(),
                    showDivider = true
                ) {
                    BalgramConfig.setAyuGhostDontReadMessages(it)
                    ghostRowRef?.updateCounter("${countGhostActive()}/6")
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Не показывать «печатает»", "Don't send typing"),
                    checked = BalgramConfig.isAyuGhostDontSendTyping(),
                    showDivider = true
                ) {
                    BalgramConfig.setAyuGhostDontSendTyping(it)
                    ghostRowRef?.updateCounter("${countGhostActive()}/6")
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Не отправлять «в сети»", "Don't send online"),
                    checked = BalgramConfig.isAyuGhostDontSendOnline(),
                    showDivider = true
                ) {
                    BalgramConfig.setAyuGhostDontSendOnline(it)
                    ghostRowRef?.updateCounter("${countGhostActive()}/6")
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Не читать истории", "Don't read stories"),
                    checked = BalgramConfig.isAyuGhostDontReadStories(),
                    showDivider = true
                ) {
                    BalgramConfig.setAyuGhostDontReadStories(it)
                    ghostRowRef?.updateCounter("${countGhostActive()}/6")
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Спрашивать перед историей", "Ask before opening story"),
                    checked = BalgramConfig.isAyuGhostAskBeforeStory(),
                    showDivider = true
                ) {
                    BalgramConfig.setAyuGhostAskBeforeStory(it)
                    ghostRowRef?.updateCounter("${countGhostActive()}/6")
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Читать при ответе", "Mark read on reply"),
                    checked = BalgramConfig.isAyuGhostMarkReadOnInteract(),
                    showDivider = false
                ) {
                    BalgramConfig.setAyuGhostMarkReadOnInteract(it)
                    ghostRowRef?.updateCounter("${countGhostActive()}/6")
                }
            )
        }
        ghostRowRef = ghostRow
        ghostCard.addView(ghostRow.root)

        // Independent switches outside Ghost Mode accordion
        ghostCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Отправлять без звука", "Send silently"),
                checked = BalgramConfig.isAyuGhostSendSilent(),
                showDivider = true
            ) { BalgramConfig.setAyuGhostSendSilent(it) }
        )
        ghostCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Отправлять отложкой", "Send scheduled"),
                subtitle = BalgramLocale.tr("+10 сек.", "+10 sec"),
                checked = BalgramConfig.isAyuGhostSendScheduled(),
                showDivider = false
            ) { BalgramConfig.setAyuGhostSendScheduled(it) }
        )
        BalgramSettingsUi.addCardWithEdges(container, ghostCard)

        // 2. История сообщений (3 accordions + archive toggle)
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("История сообщений", "Message history")))
        val historyCard = BalgramSettingsUi.createCard(context)

        var deletedRowRef: BalgramSettingsUi.ExpandableSwitchRow? = null
        val deletedRow = BalgramSettingsUi.createExpandableSwitchRow(
            context = context,
            title = BalgramLocale.tr("Сохранять удалённые", "Save deleted messages"),
            counterText = "${countDeletedTypesActive()}/5",
            checked = BalgramConfig.isAyuSaveDeleted(),
            expandedInitial = deletedExpanded,
            showDivider = true,
            onExpandedChanged = { deletedExpanded = it },
            onCheckedChanged = { on ->
                BalgramConfig.setAyuSaveDeleted(on)
                updateLivePreview(context)
                syncHistoryLocks()
            }
        ) { body ->
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Личные чаты", "Private chats"),
                    checked = BalgramConfig.isAyuSaveDeletedPrivate(),
                    showDivider = true
                ) {
                    BalgramConfig.setAyuSaveDeletedPrivate(it)
                    deletedRowRef?.updateCounter("${countDeletedTypesActive()}/5")
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Группы", "Groups"),
                    checked = BalgramConfig.isAyuSaveDeletedGroups(),
                    showDivider = true
                ) {
                    BalgramConfig.setAyuSaveDeletedGroups(it)
                    deletedRowRef?.updateCounter("${countDeletedTypesActive()}/5")
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Каналы", "Channels"),
                    checked = BalgramConfig.isAyuSaveDeletedChannels(),
                    showDivider = true
                ) {
                    BalgramConfig.setAyuSaveDeletedChannels(it)
                    deletedRowRef?.updateCounter("${countDeletedTypesActive()}/5")
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Сообщения ботов", "Bot messages"),
                    checked = BalgramConfig.isAyuSaveDeletedBotMessages(),
                    showDivider = true
                ) {
                    BalgramConfig.setAyuSaveDeletedBotMessages(it)
                    deletedRowRef?.updateCounter("${countDeletedTypesActive()}/5")
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Чаты с ботами", "Bot chats"),
                    checked = BalgramConfig.isAyuSaveDeletedBotChats(),
                    showDivider = true
                ) {
                    BalgramConfig.setAyuSaveDeletedBotChats(it)
                    deletedRowRef?.updateCounter("${countDeletedTypesActive()}/5")
                }
            )
            body.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = BalgramLocale.tr("Режим исключений", "Exception mode"),
                    value = modeText(BalgramConfig.getAyuDeletedExcludeMode()),
                    valueColor = accent,
                    showDivider = true
                ) {
                    val next = if (BalgramConfig.getAyuDeletedExcludeMode() == BalgramConfig.AYU_MODE_EXCLUDE) {
                        BalgramConfig.AYU_MODE_INCLUDE
                    } else {
                        BalgramConfig.AYU_MODE_EXCLUDE
                    }
                    BalgramConfig.setAyuDeletedExcludeMode(next)
                    rebuildUi(context)
                }
            )
            body.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = BalgramLocale.tr("Исключения", "Exceptions"),
                    value = BalgramLocale.trFmt("%d шт.", "%d", BalgramConfig.getAyuDeletedExceptions().size),
                    valueColor = accent,
                    showDivider = false
                ) { presentFragment(AyuChatExceptionsActivity(isForEdited = false)) }
            )
        }
        deletedRowRef = deletedRow
        historyCard.addView(deletedRow.root)

        var editedRowRef: BalgramSettingsUi.ExpandableSwitchRow? = null
        val editedRow = BalgramSettingsUi.createExpandableSwitchRow(
            context = context,
            title = BalgramLocale.tr("История правок", "Edit history"),
            counterText = "${countEditedTypesActive()}/5",
            checked = BalgramConfig.isAyuSaveEdited(),
            expandedInitial = editedExpanded,
            showDivider = true,
            onExpandedChanged = { editedExpanded = it },
            onCheckedChanged = { on ->
                BalgramConfig.setAyuSaveEdited(on)
                updateLivePreview(context)
                syncHistoryLocks()
            }
        ) { body ->
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Личные чаты", "Private chats"),
                    checked = BalgramConfig.isAyuSaveEditedPrivate(),
                    showDivider = true
                ) {
                    BalgramConfig.setAyuSaveEditedPrivate(it)
                    editedRowRef?.updateCounter("${countEditedTypesActive()}/5")
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Группы", "Groups"),
                    checked = BalgramConfig.isAyuSaveEditedGroups(),
                    showDivider = true
                ) {
                    BalgramConfig.setAyuSaveEditedGroups(it)
                    editedRowRef?.updateCounter("${countEditedTypesActive()}/5")
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Каналы", "Channels"),
                    checked = BalgramConfig.isAyuSaveEditedChannels(),
                    showDivider = true
                ) {
                    BalgramConfig.setAyuSaveEditedChannels(it)
                    editedRowRef?.updateCounter("${countEditedTypesActive()}/5")
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Сообщения ботов", "Bot messages"),
                    checked = BalgramConfig.isAyuSaveEditedBotMessages(),
                    showDivider = true
                ) {
                    BalgramConfig.setAyuSaveEditedBotMessages(it)
                    editedRowRef?.updateCounter("${countEditedTypesActive()}/5")
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Чаты с ботами", "Bot chats"),
                    checked = BalgramConfig.isAyuSaveEditedBotChats(),
                    showDivider = true
                ) {
                    BalgramConfig.setAyuSaveEditedBotChats(it)
                    editedRowRef?.updateCounter("${countEditedTypesActive()}/5")
                }
            )
            body.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = BalgramLocale.tr("Режим исключений", "Exception mode"),
                    value = modeText(BalgramConfig.getAyuEditedExcludeMode()),
                    valueColor = accent,
                    showDivider = true
                ) {
                    val next = if (BalgramConfig.getAyuEditedExcludeMode() == BalgramConfig.AYU_MODE_EXCLUDE) {
                        BalgramConfig.AYU_MODE_INCLUDE
                    } else {
                        BalgramConfig.AYU_MODE_EXCLUDE
                    }
                    BalgramConfig.setAyuEditedExcludeMode(next)
                    rebuildUi(context)
                }
            )
            body.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = BalgramLocale.tr("Исключения правок", "Edit exceptions"),
                    value = BalgramLocale.trFmt("%d шт.", "%d", BalgramConfig.getAyuEditedExceptions().size),
                    valueColor = accent,
                    showDivider = false
                ) { presentFragment(AyuChatExceptionsActivity(isForEdited = true)) }
            )
        }
        editedRowRef = editedRow
        historyCard.addView(editedRow.root)

        var mediaRowRef: BalgramSettingsUi.ExpandableSwitchRow? = null
        mediaExpandable = BalgramSettingsUi.createExpandableSwitchRow(
            context = context,
            title = BalgramLocale.tr("Сохранение медиа", "Save media"),
            counterText = "${countMediaActive()}/5",
            checked = countMediaActive() > 0,
            expandedInitial = mediaExpanded,
            showDivider = true,
            onExpandedChanged = { mediaExpanded = it },
            onCheckedChanged = { on ->
                if (!on) {
                    val prev = currentMediaMask()
                    if (prev.any { it }) savedMediaMask = prev
                    applyMediaMask(booleanArrayOf(false, false, false, false, false))
                } else {
                    val restore = savedMediaMask?.takeIf { it.any { b -> b } }
                        ?: booleanArrayOf(true, false, true, false, true)
                    applyMediaMask(restore)
                }
                mediaRowRef?.updateCounter("${countMediaActive()}/5")
                rebuildUi(context)
            }
        ) { body ->
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Личные чаты", "Private chats"),
                    checked = BalgramConfig.isAyuSaveMediaPrivate(),
                    showDivider = true
                ) {
                    BalgramConfig.setAyuSaveMediaPrivate(it)
                    val c = countMediaActive()
                    mediaRowRef?.updateCounter("$c/5")
                    if (c == 0) mediaRowRef?.setChecked(false, animate = true, notify = false)
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Публичные каналы", "Public channels"),
                    checked = BalgramConfig.isAyuSaveMediaPublicChannels(),
                    showDivider = true
                ) {
                    BalgramConfig.setAyuSaveMediaPublicChannels(it)
                    val c = countMediaActive()
                    mediaRowRef?.updateCounter("$c/5")
                    if (c == 0) mediaRowRef?.setChecked(false, animate = true, notify = false)
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Частные каналы", "Private channels"),
                    checked = BalgramConfig.isAyuSaveMediaPrivateChannels(),
                    showDivider = true
                ) {
                    BalgramConfig.setAyuSaveMediaPrivateChannels(it)
                    val c = countMediaActive()
                    mediaRowRef?.updateCounter("$c/5")
                    if (c == 0) mediaRowRef?.setChecked(false, animate = true, notify = false)
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Публичные группы", "Public groups"),
                    checked = BalgramConfig.isAyuSaveMediaPublicGroups(),
                    showDivider = true
                ) {
                    BalgramConfig.setAyuSaveMediaPublicGroups(it)
                    val c = countMediaActive()
                    mediaRowRef?.updateCounter("$c/5")
                    if (c == 0) mediaRowRef?.setChecked(false, animate = true, notify = false)
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Частные группы", "Private groups"),
                    checked = BalgramConfig.isAyuSaveMediaPrivateGroups(),
                    showDivider = false
                ) {
                    BalgramConfig.setAyuSaveMediaPrivateGroups(it)
                    val c = countMediaActive()
                    mediaRowRef?.updateCounter("$c/5")
                    if (c == 0) mediaRowRef?.setChecked(false, animate = true, notify = false)
                }
            )
        }
        mediaRowRef = mediaExpandable
        historyCard.addView(mediaExpandable.root)

        archiveSwitchRow = BalgramSettingsUi.createSwitchRow(
            context = context,
            title = BalgramLocale.tr("Сохранять в архиве", "Save in archived chats"),
            checked = BalgramConfig.isAyuSaveInArchived(),
            showDivider = false
        ) { BalgramConfig.setAyuSaveInArchived(it) }
        historyCard.addView(archiveSwitchRow)
        BalgramSettingsUi.addCardWithEdges(container, historyCard)

        // 3. Оформление удалённых (locked when saveDeleted is OFF)
        appearHeader = BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Оформление удалённых", "Deleted appearance"))
        container.addView(appearHeader)
        appearCard = BalgramSettingsUi.createCard(context)
        appearCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Ответ цитатой", "Reply as quote"),
                checked = BalgramConfig.isAyuReplyDeletedAsQuote(),
                showDivider = true
            ) { BalgramConfig.setAyuReplyDeletedAsQuote(it) }
        )
        appearCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Метка удалённых", "Deleted label"),
                value = BalgramConfig.getAyuDeletedMarkStyle().title,
                valueColor = accent,
                showDivider = true
            ) {
                val styles = BalgramConfig.DeletedMarkStyle.values()
                val labels = styles.map { it.title }.toTypedArray()
                val currentIdx = styles.indexOf(BalgramConfig.getAyuDeletedMarkStyle()).coerceAtLeast(0)
                BalgramSettingsUi.showSingleChoiceDialog(context, BalgramLocale.tr("Метка удалённых", "Deleted label"), labels, currentIdx) { which ->
                    BalgramConfig.setAyuDeletedMarkStyle(styles[which])
                    updateLivePreview(context)
                    rebuildUi(context)
                }
            }
        )
        appearCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Прозрачность удалённых", "Deleted opacity"),
                value = "${BalgramConfig.getAyuDeletedAlphaPercent()}%",
                valueColor = accent,
                showDivider = true
            ) {
                AyuDialogs.showDeletedAlphaDialog(context, BalgramConfig.getAyuDeletedAlphaPercent()) { percent ->
                    BalgramConfig.setAyuDeletedAlphaPercent(percent)
                    updateLivePreview(context)
                    rebuildUi(context)
                }
            }
        )
        appearCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Цвет метки", "Label color"),
                value = AyuDialogs.formatHexColor(BalgramConfig.getAyuDeletedMarkColor()),
                valueColor = BalgramConfig.getAyuDeletedMarkColor(),
                showDivider = false
            ) {
                AyuDialogs.showColorPickerDialog(context, BalgramConfig.getAyuDeletedMarkColor()) { color ->
                    BalgramConfig.setAyuDeletedMarkColor(color)
                    updateLivePreview(context)
                    rebuildUi(context)
                }
            }
        )
        BalgramSettingsUi.addCardWithEdges(container, appearCard)

        syncHistoryLocks()

        // 4. Конфиденциальность
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Конфиденциальность", "Privacy")))
        val privacyCard = BalgramSettingsUi.createCard(context)
        privacyCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Сохранять дату визита", "Save last seen date"),
                checked = BalgramConfig.isAyuSaveLastSeen(),
                showDivider = true
            ) { BalgramConfig.setAyuSaveLastSeen(it) }
        )
        privacyCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Сохранять дату прочтения", "Save read date"),
                checked = BalgramConfig.isAyuSaveReadDate(),
                showDivider = true
            ) { BalgramConfig.setAyuSaveReadDate(it) }
        )
        privacyCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Обход запрета пересылки", "Bypass forward restriction"),
                subtitle = BalgramLocale.tr("Копирование из защищённых чатов", "Copy from protected chats"),
                checked = BalgramConfig.isAyuBypassNoForwards(),
                showDivider = true
            ) { BalgramConfig.setAyuBypassNoForwards(it) }
        )
        privacyCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Скрыть номер телефона", "Hide phone number"),
                checked = BalgramConfig.isAyuHidePhoneNumber(),
                showDivider = true
            ) {
                BalgramConfig.setAyuHidePhoneNumber(it)
                com.balgram.pure.data.ayu.AyuMessageManager.notifyPhoneVisibilityChanged()
                updateLivePreview(context)
            }
        )
        privacyCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Скрыть ботов в ЧС", "Hide bots in blocked list"),
                checked = BalgramConfig.isHideBotsInBlocked(),
                showDivider = true
            ) { BalgramConfig.setHideBotsInBlocked(it) }
        )
        privacyCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Аккаунт для ботов", "Account for bots"),
                value = botAccountLabel(),
                valueColor = accent,
                showDivider = false
            ) {
                AyuDialogs.showBotAccountPickerDialog(context, BalgramConfig.getAyuBotAccount()) { acc ->
                    BalgramConfig.setAyuBotAccount(acc)
                    rebuildUi(context)
                }
            }
        )
        BalgramSettingsUi.addCardWithEdges(container, privacyCard)

        // 5. Локальное хранилище
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Локальное хранилище", "Local storage")))
        val storageCard = BalgramSettingsUi.createCard(context)
        val statsTv = BalgramSettingsUi.createBodyText(context, buildStatsText(), 13f).apply {
            setPadding(
                AndroidUtilities.dp(16f),
                AndroidUtilities.dp(12f),
                AndroidUtilities.dp(16f),
                AndroidUtilities.dp(12f)
            )
        }
        statsTextView = statsTv
        storageCard.addView(statsTv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        storageCard.addView(BalgramSettingsUi.createDivider(context, 16f))
        storageCard.addView(
            BalgramSettingsUi.createActionRow(
                context = context,
                title = BalgramLocale.tr("Очистить историю сообщений", "Clear message history"),
                titleColor = BalgramSettingsUi.dangerColor(),
                showDivider = true
            ) {
                AlertDialog.Builder(context)
                    .setTitle(BalgramLocale.tr("Очистить историю сообщений?", "Clear message history?"))
                    .setMessage(
                        BalgramLocale.tr(
                            "Удалить сохранённые удалённые сообщения, правки и даты?",
                            "Delete saved deleted messages, edits, and dates?"
                        )
                    )
                    .setPositiveButton(BalgramLocale.tr("Очистить", "Clear")) { _, _ ->
                        AyuMessageManager.clearDatabase()
                        updateLivePreview(context)
                        Toast.makeText(context, BalgramLocale.tr("История очищена", "History cleared"), Toast.LENGTH_SHORT).show()
                    }
                    .setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
                    .show()
            }
        )
        storageCard.addView(
            BalgramSettingsUi.createActionRow(
                context = context,
                title = BalgramLocale.tr("Очистить кэш медиа", "Clear media cache"),
                titleColor = BalgramSettingsUi.dangerColor(),
                showDivider = false
            ) {
                AyuMediaManager.clearCache()
                updateLivePreview(context)
                Toast.makeText(context, BalgramLocale.tr("Кэш медиа очищен", "Media cache cleared"), Toast.LENGTH_SHORT).show()
            }
        )
        BalgramSettingsUi.addCardWithEdges(container, storageCard)

        container.addView(
            BalgramSettingsUi.createHintText(
                context,
                BalgramLocale.tr("История хранится локально на устройстве.", "History is stored locally on this device.")
            )
        )
    }
}
