package com.balgram.pure.ui

import android.content.Context
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.data.pins.LocalPinsManager
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.ui.common.BalgramSettingsUi
import com.balgram.pure.ui.theme.PureThemePalette
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.ChatObject
import org.telegram.messenger.DialogObject
import org.telegram.messenger.MessagesController
import org.telegram.messenger.NotificationCenter
import org.telegram.messenger.R
import org.telegram.messenger.UserObject
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.Components.BulletinFactory
import org.telegram.ui.Components.LayoutHelper

/**
 * "Локальные закрепы" settings screen.
 * Zero icons inside switches, uniform 16dp left alignment, clean inline reorder controls.
 */
class LocalPinsSettingsActivity : BaseFragment() {

    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null

    override fun onResume() {
        super.onResume()
        parentActivity?.let { rebuildUi(it) }
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle(BalgramLocale.tr("Локальные закрепы", "Local pins"))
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

    private fun notifyDialogsChanged() {
        MessagesController.getInstance(currentAccount).sortDialogs(null)
        NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.dialogsNeedReload)
    }

    private fun getDialogDisplayName(dialogId: Long): String {
        val mc = MessagesController.getInstance(currentAccount)
        return when {
            DialogObject.isUserDialog(dialogId) -> {
                val user = mc.getUser(dialogId)
                if (user != null) {
                    if (user.self) BalgramLocale.tr("Избранное", "Saved Messages") else UserObject.getUserName(user)
                } else {
                    BalgramLocale.trFmt("Пользователь %d", "User %d", dialogId)
                }
            }
            DialogObject.isChatDialog(dialogId) -> {
                val chat = mc.getChat(-dialogId)
                if (chat != null) {
                    if (ChatObject.isChannelAndNotMegaGroup(chat)) {
                        BalgramLocale.trFmt("%s (канал)", "%s (channel)", chat.title)
                    } else {
                        chat.title
                    }
                } else {
                    BalgramLocale.trFmt("Чат %d", "Chat %d", dialogId)
                }
            }
            else -> BalgramLocale.trFmt("Диалог %d", "Dialog %d", dialogId)
        }
    }

    private fun rebuildUi(context: Context) {
        val container = contentLayout ?: return
        container.removeAllViews()
        actionBar?.setTitle(BalgramLocale.tr("Локальные закрепы", "Local pins"))
        BalgramSettingsUi.refreshScaffold(rootScroll, actionBar)

        val accent = BalgramSettingsUi.accentColor()
        val pinnedIds = LocalPinsManager.getPinnedIds(currentAccount)
        val pinsEnabled = BalgramConfig.isLocalPinsEnabled()
        val dependentViews = ArrayList<View>()

        // 1. Параметры
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Параметры", "Options"), topDp = 10f))
        val optionsCard = BalgramSettingsUi.createCard(context)
        optionsCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Локальные закрепы", "Local pins"),
                subtitle = BalgramLocale.tr("Без лимита Telegram", "No Telegram limit"),
                checked = pinsEnabled,
                showDivider = true
            ) { on ->
                BalgramConfig.setLocalPinsEnabled(on)
                dependentViews.forEach { BalgramSettingsUi.setSectionEnabled(it, on) }
                notifyDialogsChanged()
            }
        )
        val subOptions = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        subOptions.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Показывать выше серверных", "Show above server pins"),
                checked = BalgramConfig.isLocalPinsBeforeServer(),
                showDivider = true
            ) {
                BalgramConfig.setLocalPinsBeforeServer(it)
                notifyDialogsChanged()
            }
        )
        subOptions.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Иконка в списке чатов", "Show icon in chat list"),
                checked = BalgramConfig.isLocalPinsShowIcon(),
                showDivider = false
            ) {
                BalgramConfig.setLocalPinsShowIcon(it)
                NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.dialogsNeedReload)
            }
        )
        optionsCard.addView(subOptions)
        dependentViews.add(subOptions)
        BalgramSettingsUi.addCardWithEdges(container, optionsCard)

        // 2. Закреплённые чаты
        val listHeader = BalgramSettingsUi.createSectionHeader(
            context,
            BalgramLocale.trFmt("Закреплённые чаты (%d)", "Pinned chats (%d)", pinnedIds.size)
        )
        container.addView(listHeader)
        dependentViews.add(listHeader)
        if (pinnedIds.isEmpty()) {
            val emptyCard = BalgramSettingsUi.createCard(context).apply {
                setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(16f), AndroidUtilities.dp(16f), AndroidUtilities.dp(16f))
            }
            emptyCard.addView(TextView(context).apply {
                text = BalgramLocale.tr("Список пуст", "List is empty")
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15.5f)
                typeface = AndroidUtilities.bold()
                setTextColor(BalgramSettingsUi.textPrimary())
            })
            emptyCard.addView(
                BalgramSettingsUi.createBodyText(
                    context,
                    BalgramLocale.tr(
                        "Долгий тап по чату → «Закрепить локально».",
                        "Long-press a chat → “Pin locally”."
                    ),
                    sizeSp = 13f
                ),
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = AndroidUtilities.dp(3f)
                }
            )
            BalgramSettingsUi.addCardWithEdges(container, emptyCard)
            dependentViews.add(emptyCard)
        } else {
            val pinsCard = BalgramSettingsUi.createCard(context)
            pinnedIds.forEachIndexed { idx, dialogId ->
                pinsCard.addView(createPinRow(context, dialogId, idx, pinnedIds.size, accent))
            }
            pinsCard.addView(BalgramSettingsUi.createDivider(context, 16f))
            pinsCard.addView(
                BalgramSettingsUi.createActionRow(
                    context = context,
                    title = BalgramLocale.tr("Очистить все закрепы", "Clear all pins"),
                    titleColor = BalgramSettingsUi.dangerColor()
                ) { confirmClearAll(pinnedIds.size) }
            )
            BalgramSettingsUi.addCardWithEdges(container, pinsCard)
            dependentViews.add(pinsCard)
        }

        dependentViews.forEach { BalgramSettingsUi.setSectionEnabled(it, pinsEnabled) }

        container.addView(
            BalgramSettingsUi.createHintText(
                context,
                BalgramLocale.tr("Хранится только на этом устройстве.", "Stored on this device only.")
            )
        )
    }

    private fun createPinRow(
        context: Context,
        dialogId: Long,
        index: Int,
        total: Int,
        accent: Int
    ): LinearLayout {
        val wrapper = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(10f), AndroidUtilities.dp(10f), AndroidUtilities.dp(10f))
        }

        row.addView(
            BalgramSettingsUi.createTag(
                context,
                "#${index + 1}",
                PureThemePalette.withAlpha(accent, if (BalgramSettingsUi.isDark()) 0x2C else 0x18),
                accent
            ),
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                rightMargin = AndroidUtilities.dp(10f)
            }
        )

        row.addView(TextView(context).apply {
            text = getDialogDisplayName(dialogId)
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15.5f)
            setTextColor(BalgramSettingsUi.textPrimary())
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val upBtn = ImageView(context).apply {
            setImageResource(R.drawable.msg_go_up)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            val enabled = index > 0
            setColorFilter(if (enabled) BalgramSettingsUi.textSecondary() else BalgramSettingsUi.textHint())
            alpha = if (enabled) 1f else 0.35f
            isEnabled = enabled
            setPadding(AndroidUtilities.dp(6f), AndroidUtilities.dp(6f), AndroidUtilities.dp(6f), AndroidUtilities.dp(6f))
            if (enabled) {
                background = BalgramSettingsUi.createRowRipple()
                setOnClickListener {
                    LocalPinsManager.moveUp(currentAccount, dialogId)
                    rebuildUi(context)
                }
            }
        }
        row.addView(upBtn, LinearLayout.LayoutParams(AndroidUtilities.dp(32f), AndroidUtilities.dp(32f)))

        val downBtn = ImageView(context).apply {
            setImageResource(R.drawable.msg_go_down)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            val enabled = index < total - 1
            setColorFilter(if (enabled) BalgramSettingsUi.textSecondary() else BalgramSettingsUi.textHint())
            alpha = if (enabled) 1f else 0.35f
            isEnabled = enabled
            setPadding(AndroidUtilities.dp(6f), AndroidUtilities.dp(6f), AndroidUtilities.dp(6f), AndroidUtilities.dp(6f))
            if (enabled) {
                background = BalgramSettingsUi.createRowRipple()
                setOnClickListener {
                    LocalPinsManager.moveDown(currentAccount, dialogId)
                    rebuildUi(context)
                }
            }
        }
        row.addView(downBtn, LinearLayout.LayoutParams(AndroidUtilities.dp(32f), AndroidUtilities.dp(32f)))

        val unpinBtn = ImageView(context).apply {
            setImageResource(R.drawable.msg_unpin)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setColorFilter(BalgramSettingsUi.dangerColor())
            background = BalgramSettingsUi.createRowRipple()
            setPadding(AndroidUtilities.dp(6f), AndroidUtilities.dp(6f), AndroidUtilities.dp(6f), AndroidUtilities.dp(6f))
            setOnClickListener {
                LocalPinsManager.unpin(currentAccount, dialogId)
                rebuildUi(context)
                BulletinFactory.of(this@LocalPinsSettingsActivity)
                    .createSimpleBulletin(R.raw.info, BalgramLocale.tr("Чат откреплён", "Chat unpinned"))
                    .show()
            }
        }
        row.addView(unpinBtn, LinearLayout.LayoutParams(AndroidUtilities.dp(32f), AndroidUtilities.dp(32f)))

        wrapper.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        if (index < total - 1) wrapper.addView(BalgramSettingsUi.createDivider(context, 16f))
        return wrapper
    }

    private fun confirmClearAll(count: Int) {
        val ctx = parentActivity ?: return
        AlertDialog.Builder(ctx)
            .setTitle(BalgramLocale.tr("Очистить локальные закрепы?", "Clear local pins?"))
            .setMessage(
                BalgramLocale.trFmt(
                    "Будут откреплены все локальные закрепы (%d). Серверные закрепы Telegram сохранятся.",
                    "All local pins (%d) will be unpinned. Telegram server pins will be kept.",
                    count
                )
            )
            .setPositiveButton(BalgramLocale.tr("Очистить", "Clear")) { _, _ ->
                LocalPinsManager.clearAll(currentAccount)
                rebuildUi(ctx)
                BulletinFactory.of(this)
                    .createSimpleBulletin(R.raw.info, BalgramLocale.tr("Локальные закрепы очищены", "Local pins cleared"))
                    .show()
            }
            .setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
            .show()
    }
}
