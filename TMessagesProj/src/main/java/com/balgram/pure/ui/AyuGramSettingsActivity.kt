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
 * Redesigned Privacy & Ghost Mode settings screen ("Приватность и призрак").
 * Features a live interactive chat preview card reacting immediately to toggles below.
 * Keeps internal class/package names and message history logic unchanged.
 */
class AyuGramSettingsActivity : BaseFragment() {

    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null
    private var mediaExpanded = false

    // Live preview view references
    private var ghostStatusChip: TextView? = null
    private var phoneStatusChip: TextView? = null
    private var deletedBubble: LinearLayout? = null
    private var deletedMetaRow: LinearLayout? = null
    private var editedBubble: LinearLayout? = null
    private var editedTagView: TextView? = null
    private var statsTextView: TextView? = null

    override fun onResume() {
        super.onResume()
        parentActivity?.let { rebuildUi(it) }
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle("Приватность и призрак")
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                if (id == -1) finishFragment()
            }
        })

        val (scroll, content) = BalgramSettingsUi.createScrollRoot(context, actionBar, bottomExtraDp = 30)
        rootScroll = scroll
        contentLayout = content
        fragmentView = scroll

        rebuildUi(context)
        return scroll
    }

    private fun modeText(mode: Int): String =
        if (mode == BalgramConfig.AYU_MODE_INCLUDE) "Только выбранные" else "Кроме выбранных"

    private fun botAccountLabel(): String {
        val acc = BalgramConfig.getAyuBotAccount()
        if (acc < 0) return "Текущий"
        val uc = UserConfig.getInstance(acc)
        return if (uc.isClientActivated && uc.currentUser != null) {
            "${acc + 1}. ${UserObject.getUserName(uc.currentUser)}"
        } else {
            "Аккаунт #${acc + 1}"
        }
    }

    private fun buildStatsText(): String {
        val stats = AyuMessageManager.getStats()
        val mediaSize = AndroidUtilities.formatFileSize(AyuMediaManager.getCacheSizeBytes())
        val mediaCount = AyuMediaManager.getCacheFileCount()
        return "Удалённых: ${stats.deletedCount}  •  Правок: ${stats.editedCount}\n" +
            "Визитов: ${stats.activityCount}  •  Прочтений: ${stats.readDatesCount}\n" +
            "Кэш медиа: $mediaCount файлов ($mediaSize)"
    }

    private fun createLivePreviewCard(context: Context): LinearLayout {
        val palette = PureThemeManager.getActivePalette()
        val chatBg = palette?.background ?: Theme.getColor(Theme.key_chat_wallpaper).takeIf { it != 0 }
            ?: if (BalgramSettingsUi.isDark()) 0xFF0E1621.toInt() else 0xFFD8E4D3.toInt()
        val inBg = palette?.inBubble ?: Theme.getColor(Theme.key_chat_inBubble)
        val outBg = palette?.outBubble ?: Theme.getColor(Theme.key_chat_outBubble)
        val inText = palette?.inBubbleText ?: Theme.getColor(Theme.key_chat_messageTextIn)
        val outText = palette?.outBubbleText ?: Theme.getColor(Theme.key_chat_messageTextOut)
        val inSec = palette?.inBubbleSecondary ?: Theme.getColor(Theme.key_chat_inTimeText)
        val outSec = palette?.outBubbleSecondary ?: Theme.getColor(Theme.key_chat_outTimeText)
        val bubbleRadius = if (BalgramSettingsUi.isOldClassic()) 8f else 18f
        val tailRadius = if (BalgramSettingsUi.isOldClassic()) 2f else 6f

        val card = BalgramSettingsUi.createCard(context).apply {
            val pad = AndroidUtilities.dp(12f)
            setPadding(pad, pad, pad, pad)
        }

        // Header status chips
        val chipsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val ghostChip = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f)
            typeface = AndroidUtilities.bold()
            setPadding(AndroidUtilities.dp(9f), AndroidUtilities.dp(4f), AndroidUtilities.dp(9f), AndroidUtilities.dp(4f))
        }
        val phoneChip = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f)
            typeface = AndroidUtilities.bold()
            setPadding(AndroidUtilities.dp(9f), AndroidUtilities.dp(4f), AndroidUtilities.dp(9f), AndroidUtilities.dp(4f))
        }
        ghostStatusChip = ghostChip
        phoneStatusChip = phoneChip
        chipsRow.addView(ghostChip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            rightMargin = AndroidUtilities.dp(6f)
        })
        chipsRow.addView(phoneChip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        card.addView(chipsRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        // Mini chat surface
        val chatSurface = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = PureDrawableFactory.createRoundedRect(chatBg, if (BalgramSettingsUi.isOldClassic()) 4f else 16f)
            setPadding(AndroidUtilities.dp(12f), AndroidUtilities.dp(10f), AndroidUtilities.dp(12f), AndroidUtilities.dp(10f))
        }

        // Incoming bubble — deleted message preview
        val delBubble = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = PureDrawableFactory.createRoundedRect(inBg, bubbleRadius, bubbleRadius, bubbleRadius, tailRadius)
            setPadding(AndroidUtilities.dp(12f), AndroidUtilities.dp(8f), AndroidUtilities.dp(12f), AndroidUtilities.dp(6f))
        }
        delBubble.addView(TextView(context).apply {
            text = "Это сообщение собеседник удалил"
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f)
            setTextColor(inText)
        })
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

        // Outgoing bubble — edited message preview
        val edBubble = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = PureDrawableFactory.createRoundedRect(outBg, bubbleRadius, bubbleRadius, tailRadius, bubbleRadius)
            setPadding(AndroidUtilities.dp(12f), AndroidUtilities.dp(8f), AndroidUtilities.dp(12f), AndroidUtilities.dp(6f))
        }
        edBubble.addView(TextView(context).apply {
            text = "Встречаемся в 19:00 у входа"
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f)
            setTextColor(outText)
        })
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
            text = "14:21 ✓✓"
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 10.5f)
            setTextColor(outSec)
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            leftMargin = AndroidUtilities.dp(6f)
        })
        edBubble.addView(edMeta, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            gravity = Gravity.END
            topMargin = AndroidUtilities.dp(3f)
        })
        editedBubble = edBubble
        val edLp = LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.END)
        edLp.leftMargin = AndroidUtilities.dp(36f)
        chatSurface.addView(edBubble, edLp)

        card.addView(chatSurface, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = AndroidUtilities.dp(10f) })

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
        val useIcon = BalgramConfig.isAyuDeletedIconInsteadOfText()

        ghostStatusChip?.apply {
            text = if (ghostOn) "● Невидимка активна" else "○ Обычный режим"
            setTextColor(if (ghostOn) accent else textSecondary)
            background = PureDrawableFactory.createPill(
                if (ghostOn) PureThemePalette.withAlpha(accent, if (BalgramSettingsUi.isDark()) 0x34 else 0x1E)
                else PureThemePalette.withAlpha(BalgramSettingsUi.textPrimary(), if (BalgramSettingsUi.isDark()) 0x12 else 0x0A),
                12f
            )
        }

        phoneStatusChip?.apply {
            text = if (phoneHidden) "Номер скрыт" else "Номер виден"
            val phoneColor = if (phoneHidden) BalgramSettingsUi.successColor() else textSecondary
            setTextColor(phoneColor)
            background = PureDrawableFactory.createPill(
                if (phoneHidden) PureThemePalette.withAlpha(phoneColor, if (BalgramSettingsUi.isDark()) 0x30 else 0x1A)
                else PureThemePalette.withAlpha(BalgramSettingsUi.textPrimary(), if (BalgramSettingsUi.isDark()) 0x12 else 0x0A),
                12f
            )
        }

        deletedBubble?.alpha = if (saveDeleted) delAlpha else 0.35f
        deletedMetaRow?.let { meta ->
            meta.removeAllViews()
            if (saveDeleted) {
                if (useIcon) {
                    val iconView = View(context).apply {
                        background = AyuMessageManager.DeletedTrashDrawable(AndroidUtilities.dp(13f), delColor)
                    }
                    meta.addView(iconView, LinearLayout.LayoutParams(AndroidUtilities.dp(13f), AndroidUtilities.dp(13f)).apply {
                        rightMargin = AndroidUtilities.dp(4f)
                    })
                } else {
                    meta.addView(TextView(context).apply {
                        text = "удалено"
                        setTextSize(TypedValue.COMPLEX_UNIT_DIP, 10.5f)
                        typeface = AndroidUtilities.bold()
                        setTextColor(delColor)
                    }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                        rightMargin = AndroidUtilities.dp(5f)
                    })
                }
            } else {
                meta.addView(TextView(context).apply {
                    text = "скрыто"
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

        editedTagView?.text = if (saveEdited) "ред. (2 версии)" else "ред."
        statsTextView?.text = buildStatsText()
    }

    private fun rebuildUi(context: Context) {
        val container = contentLayout ?: return
        container.removeAllViews()
        BalgramSettingsUi.refreshScaffold(rootScroll, actionBar)

        val accent = BalgramSettingsUi.accentColor()

        // Live preview card
        BalgramSettingsUi.addCardWithEdges(container, createLivePreviewCard(context), topDp = 8f, bottomDp = 4f)

        // 1. Режим призрака
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Режим призрака"))
        val ghostCard = BalgramSettingsUi.createCard(context)
        ghostCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Включить режим призрака",
                subtitle = "Скрывает активность и прочтение сообщений",
                checked = BalgramConfig.isAyuGhostEnabled(),
                iconRes = R.drawable.msg_stories_stealth2,
                iconTint = 0xFF6366F1.toInt(),
                showDivider = true
            ) {
                BalgramConfig.setAyuGhostEnabled(it)
                updateLivePreview(context)
            }
        )
        ghostCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Не отправлять «прочитано»",
                checked = BalgramConfig.isAyuGhostDontReadMessages(),
                showDivider = true
            ) { BalgramConfig.setAyuGhostDontReadMessages(it) }
        )
        ghostCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Не отправлять «печатает» и запись",
                checked = BalgramConfig.isAyuGhostDontSendTyping(),
                showDivider = true
            ) { BalgramConfig.setAyuGhostDontSendTyping(it) }
        )
        ghostCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Не отправлять статус «в сети»",
                checked = BalgramConfig.isAyuGhostDontSendOnline(),
                showDivider = true
            ) { BalgramConfig.setAyuGhostDontSendOnline(it) }
        )
        ghostCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Не отправлять просмотр историй",
                checked = BalgramConfig.isAyuGhostDontReadStories(),
                showDivider = true
            ) { BalgramConfig.setAyuGhostDontReadStories(it) }
        )
        ghostCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Спрашивать перед открытием истории",
                checked = BalgramConfig.isAyuGhostAskBeforeStory(),
                showDivider = true
            ) { BalgramConfig.setAyuGhostAskBeforeStory(it) }
        )
        ghostCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Отмечать прочитанным при ответе",
                checked = BalgramConfig.isAyuGhostMarkReadOnInteract(),
                showDivider = true
            ) { BalgramConfig.setAyuGhostMarkReadOnInteract(it) }
        )
        ghostCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Отправлять сообщения без звука",
                checked = BalgramConfig.isAyuGhostSendSilent(),
                iconRes = R.drawable.msg_silent,
                iconTint = BalgramSettingsUi.textSecondary(),
                showDivider = true
            ) { BalgramConfig.setAyuGhostSendSilent(it) }
        )
        ghostCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Отправлять отложкой (+10 сек)",
                checked = BalgramConfig.isAyuGhostSendScheduled(),
                iconRes = R.drawable.msg_calendar2,
                iconTint = BalgramSettingsUi.textSecondary(),
                showDivider = false
            ) { BalgramConfig.setAyuGhostSendScheduled(it) }
        )
        BalgramSettingsUi.addCardWithEdges(container, ghostCard)

        // 2. Сохранение истории
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Сохранение истории"))
        val historyCard = BalgramSettingsUi.createCard(context)
        historyCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Сохранять удалённые сообщения",
                subtitle = "Локальная копия в памяти устройства",
                checked = BalgramConfig.isAyuSaveDeleted(),
                iconRes = R.drawable.msg_archive,
                iconTint = 0xFFEF4444.toInt(),
                showDivider = true
            ) {
                BalgramConfig.setAyuSaveDeleted(it)
                updateLivePreview(context)
            }
        )
        historyCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Личные чаты",
                checked = BalgramConfig.isAyuSaveDeletedPrivate(),
                showDivider = true
            ) { BalgramConfig.setAyuSaveDeletedPrivate(it) }
        )
        historyCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Группы",
                checked = BalgramConfig.isAyuSaveDeletedGroups(),
                showDivider = true
            ) { BalgramConfig.setAyuSaveDeletedGroups(it) }
        )
        historyCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Каналы",
                checked = BalgramConfig.isAyuSaveDeletedChannels(),
                showDivider = true
            ) { BalgramConfig.setAyuSaveDeletedChannels(it) }
        )
        historyCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Сообщения ботов",
                checked = BalgramConfig.isAyuSaveDeletedBotMessages(),
                showDivider = true
            ) { BalgramConfig.setAyuSaveDeletedBotMessages(it) }
        )
        historyCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Чаты с ботами",
                checked = BalgramConfig.isAyuSaveDeletedBotChats(),
                showDivider = true
            ) { BalgramConfig.setAyuSaveDeletedBotChats(it) }
        )
        historyCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Режим исключений (удалённые)",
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
        historyCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Исключения для удалённых",
                value = "${BalgramConfig.getAyuDeletedExceptions().size} чатов",
                valueColor = accent,
                showDivider = true
            ) { presentFragment(AyuChatExceptionsActivity(isForEdited = false)) }
        )
        historyCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Сохранять историю изменений",
                subtitle = "Хранит предыдущие версии отредактированных сообщений",
                checked = BalgramConfig.isAyuSaveEdited(),
                iconRes = R.drawable.msg_edit,
                iconTint = 0xFFF59E0B.toInt(),
                showDivider = true
            ) {
                BalgramConfig.setAyuSaveEdited(it)
                updateLivePreview(context)
            }
        )
        historyCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Режим исключений (правки)",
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
        historyCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Исключения для правок",
                value = "${BalgramConfig.getAyuEditedExceptions().size} чатов",
                valueColor = accent,
                showDivider = true
            ) { presentFragment(AyuChatExceptionsActivity(isForEdited = true)) }
        )
        historyCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Сохранять в архивных чатах",
                checked = BalgramConfig.isAyuSaveInArchived(),
                showDivider = false
            ) { BalgramConfig.setAyuSaveInArchived(it) }
        )
        BalgramSettingsUi.addCardWithEdges(container, historyCard)

        // Collapsible media caching card
        val mediaCard = BalgramSettingsUi.createCollapsibleCard(
            context = context,
            title = "Сохранение медиафайлов",
            subtitle = "Локальное кэширование вложений из удалённых сообщений",
            iconRes = R.drawable.msg_media,
            iconTint = 0xFF0EA5E9.toInt(),
            expandedInitial = mediaExpanded,
            onToggle = { mediaExpanded = it }
        ) { body ->
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "В личных чатах",
                    checked = BalgramConfig.isAyuSaveMediaPrivate(),
                    showDivider = true
                ) { BalgramConfig.setAyuSaveMediaPrivate(it) }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "В публичных каналах",
                    checked = BalgramConfig.isAyuSaveMediaPublicChannels(),
                    showDivider = true
                ) { BalgramConfig.setAyuSaveMediaPublicChannels(it) }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "В частных каналах",
                    checked = BalgramConfig.isAyuSaveMediaPrivateChannels(),
                    showDivider = true
                ) { BalgramConfig.setAyuSaveMediaPrivateChannels(it) }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "В публичных группах",
                    checked = BalgramConfig.isAyuSaveMediaPublicGroups(),
                    showDivider = true
                ) { BalgramConfig.setAyuSaveMediaPublicGroups(it) }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "В частных группах",
                    checked = BalgramConfig.isAyuSaveMediaPrivateGroups(),
                    showDivider = false
                ) { BalgramConfig.setAyuSaveMediaPrivateGroups(it) }
            )
        }
        BalgramSettingsUi.addCardWithEdges(container, mediaCard, topDp = 10f)

        // 3. Оформление удалённых
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Оформление удалённых"))
        val appearCard = BalgramSettingsUi.createCard(context)
        appearCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Ответ на удалённое цитатой",
                checked = BalgramConfig.isAyuReplyDeletedAsQuote(),
                showDivider = true
            ) { BalgramConfig.setAyuReplyDeletedAsQuote(it) }
        )
        appearCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Значок корзины вместо «удалено»",
                subtitle = "Отображается в превью выше",
                checked = BalgramConfig.isAyuDeletedIconInsteadOfText(),
                showDivider = true
            ) {
                BalgramConfig.setAyuDeletedIconInsteadOfText(it)
                updateLivePreview(context)
            }
        )
        appearCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Полупрозрачность удалённых",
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
                title = "Цвет метки удалённых",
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

        // 4. Конфиденциальность
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Конфиденциальность"))
        val privacyCard = BalgramSettingsUi.createCard(context)
        privacyCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Сохранять дату последнего посещения",
                checked = BalgramConfig.isAyuSaveLastSeen(),
                showDivider = true
            ) { BalgramConfig.setAyuSaveLastSeen(it) }
        )
        privacyCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Сохранять дату прочтения",
                checked = BalgramConfig.isAyuSaveReadDate(),
                showDivider = true
            ) { BalgramConfig.setAyuSaveReadDate(it) }
        )
        privacyCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Обходить запрет пересылки",
                subtitle = "Копирование и пересылка из защищённых чатов",
                checked = BalgramConfig.isAyuBypassNoForwards(),
                iconRes = R.drawable.msg_forward,
                iconTint = 0xFF10B981.toInt(),
                showDivider = true
            ) { BalgramConfig.setAyuBypassNoForwards(it) }
        )
        privacyCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Скрыть номер телефона",
                subtitle = "Маскирует номер в профиле и настройках",
                checked = BalgramConfig.isAyuHidePhoneNumber(),
                iconRes = R.drawable.msg_secret,
                iconTint = accent,
                showDivider = true
            ) {
                BalgramConfig.setAyuHidePhoneNumber(it)
                updateLivePreview(context)
            }
        )
        privacyCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Аккаунт для ботов",
                value = botAccountLabel(),
                valueColor = accent,
                iconRes = R.drawable.msg_bot,
                iconTint = 0xFF8B5CF6.toInt(),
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
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Локальное хранилище"))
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
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Очистить историю сообщений",
                titleColor = BalgramSettingsUi.dangerColor(),
                iconRes = R.drawable.msg_delete,
                iconTint = BalgramSettingsUi.dangerColor(),
                showChevron = false,
                showDivider = true
            ) {
                AlertDialog.Builder(context)
                    .setTitle("Очистить историю сообщений?")
                    .setMessage("Удалить все сохранённые удалённые сообщения, историю правок, даты прочтения и визитов?")
                    .setPositiveButton("Очистить") { _, _ ->
                        AyuMessageManager.clearDatabase()
                        updateLivePreview(context)
                        Toast.makeText(context, "История сообщений очищена", Toast.LENGTH_SHORT).show()
                    }
                    .setNegativeButton("Отмена", null)
                    .show()
            }
        )
        storageCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Очистить кэш медиа",
                titleColor = BalgramSettingsUi.dangerColor(),
                iconRes = R.drawable.msg_clear,
                iconTint = BalgramSettingsUi.dangerColor(),
                showChevron = false,
                showDivider = false
            ) {
                AyuMediaManager.clearCache()
                updateLivePreview(context)
                Toast.makeText(context, "Кэш медиа очищен", Toast.LENGTH_SHORT).show()
            }
        )
        BalgramSettingsUi.addCardWithEdges(container, storageCard)

        container.addView(
            BalgramSettingsUi.createHintText(
                context,
                "Вся история сообщений и вложений хранится исключительно локально на этом устройстве и никуда не отправляется."
            )
        )
    }
}
