package com.balgram.pure.ui

import android.content.Context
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
 * Redesigned unlimited local chat pins screen ("Локальные закрепы").
 * Uses grouped cards, reorder buttons, and consistent action styling.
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
        actionBar.setTitle("Локальные закрепы")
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
                    if (user.self) "Избранное" else UserObject.getUserName(user)
                } else {
                    "Пользователь $dialogId"
                }
            }
            DialogObject.isChatDialog(dialogId) -> {
                val chat = mc.getChat(-dialogId)
                if (chat != null) {
                    if (ChatObject.isChannelAndNotMegaGroup(chat)) "${chat.title} (канал)" else chat.title
                } else {
                    "Чат $dialogId"
                }
            }
            else -> "Диалог $dialogId"
        }
    }

    private fun rebuildUi(context: Context) {
        val container = contentLayout ?: return
        container.removeAllViews()
        BalgramSettingsUi.refreshScaffold(rootScroll, actionBar)

        val accent = BalgramSettingsUi.accentColor()
        val pinnedIds = LocalPinsManager.getPinnedIds(currentAccount)

        // 1. Options Card
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Параметры", topDp = 8f))
        val optionsCard = BalgramSettingsUi.createCard(context)
        optionsCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Локальные закрепления",
                subtitle = "Закрепляйте любое количество чатов на устройстве",
                checked = BalgramConfig.isLocalPinsEnabled(),
                iconRes = R.drawable.msg_pin,
                iconTint = 0xFF0EA5E9.toInt(),
                showDivider = true
            ) {
                BalgramConfig.setLocalPinsEnabled(it)
                notifyDialogsChanged()
            }
        )
        optionsCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Показывать выше серверных",
                checked = BalgramConfig.isLocalPinsBeforeServer(),
                showDivider = true
            ) {
                BalgramConfig.setLocalPinsBeforeServer(it)
                notifyDialogsChanged()
            }
        )
        optionsCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Показывать иконку в списке",
                checked = BalgramConfig.isLocalPinsShowIcon(),
                showDivider = false
            ) {
                BalgramConfig.setLocalPinsShowIcon(it)
                NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.dialogsNeedReload)
            }
        )
        BalgramSettingsUi.addCardWithEdges(container, optionsCard)

        // 2. Pinned Chats List
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Закреплённые чаты (${pinnedIds.size})"))
        if (pinnedIds.isEmpty()) {
            val emptyCard = BalgramSettingsUi.createCard(context).apply {
                setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(16f), AndroidUtilities.dp(16f), AndroidUtilities.dp(16f))
            }
            emptyCard.addView(TextView(context).apply {
                text = "Список пуст"
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f)
                typeface = AndroidUtilities.bold()
                setTextColor(BalgramSettingsUi.textPrimary())
            })
            emptyCard.addView(
                BalgramSettingsUi.createBodyText(
                    context,
                    "Удерживайте любой чат в списке и выберите «Закрепить локально».",
                    sizeSp = 12.5f
                ),
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = AndroidUtilities.dp(3f)
                }
            )
            BalgramSettingsUi.addCardWithEdges(container, emptyCard)
        } else {
            val pinsCard = BalgramSettingsUi.createCard(context)
            pinnedIds.forEachIndexed { idx, dialogId ->
                pinsCard.addView(createPinRow(context, dialogId, idx, pinnedIds.size, accent))
            }
            BalgramSettingsUi.addCardWithEdges(container, pinsCard)

            val m = BalgramSettingsUi.sideMarginPx()
            val clearWrap = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.END
                setPadding(m + AndroidUtilities.dp(16f), AndroidUtilities.dp(10f), m + AndroidUtilities.dp(16f), AndroidUtilities.dp(2f))
            }
            clearWrap.addView(
                BalgramSettingsUi.createSecondaryButton(context, "Очистить все закрепы", BalgramSettingsUi.dangerColor()) {
                    confirmClearAll(pinnedIds.size)
                }
            )
            container.addView(clearWrap, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        }

        container.addView(
            BalgramSettingsUi.createHintText(
                context,
                "Локальные закрепы хранятся только на этом устройстве без серверного лимита Telegram и не изменяют закреплённые чаты на других устройствах."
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
            setPadding(AndroidUtilities.dp(14f), AndroidUtilities.dp(10f), AndroidUtilities.dp(10f), AndroidUtilities.dp(10f))
        }

        row.addView(
            BalgramSettingsUi.createTag(
                context,
                "#${index + 1}",
                PureThemePalette.withAlpha(accent, if (BalgramSettingsUi.isDark()) 0x30 else 0x1A),
                accent
            ),
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                rightMargin = AndroidUtilities.dp(10f)
            }
        )

        row.addView(TextView(context).apply {
            text = getDialogDisplayName(dialogId)
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f)
            setTextColor(BalgramSettingsUi.textPrimary())
            maxLines = 1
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
                BulletinFactory.of(this@LocalPinsSettingsActivity).createSimpleBulletin(R.raw.info, "Чат откреплён локально").show()
            }
        }
        row.addView(unpinBtn, LinearLayout.LayoutParams(AndroidUtilities.dp(32f), AndroidUtilities.dp(32f)))

        wrapper.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        if (index < total - 1) wrapper.addView(BalgramSettingsUi.createDivider(context, 14f))
        return wrapper
    }

    private fun confirmClearAll(count: Int) {
        val ctx = parentActivity ?: return
        AlertDialog.Builder(ctx)
            .setTitle("Очистить локальные закрепы?")
            .setMessage("Будут откреплены все локально закреплённые чаты ($count). Серверные закрепы Telegram не затронутся.")
            .setPositiveButton("Очистить") { _, _ ->
                LocalPinsManager.clearAll(currentAccount)
                rebuildUi(ctx)
                BulletinFactory.of(this).createSimpleBulletin(R.raw.info, "Локальные закрепы очищены").show()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }
}
