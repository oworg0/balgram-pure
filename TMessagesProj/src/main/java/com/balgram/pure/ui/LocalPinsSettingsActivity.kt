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
        actionBar.setTitle("Локальные закрепы")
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
        val pinsEnabled = BalgramConfig.isLocalPinsEnabled()
        val dependentViews = ArrayList<View>()

        // 1. Параметры
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Параметры", topDp = 10f))
        val optionsCard = BalgramSettingsUi.createCard(context)
        optionsCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Локальные закрепы",
                subtitle = "Без лимита Telegram",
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
                title = "Показывать выше серверных",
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
                title = "Иконка в списке чатов",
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
        val listHeader = BalgramSettingsUi.createSectionHeader(context, "Закреплённые чаты (${pinnedIds.size})")
        container.addView(listHeader)
        dependentViews.add(listHeader)
        if (pinnedIds.isEmpty()) {
            val emptyCard = BalgramSettingsUi.createCard(context).apply {
                setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(16f), AndroidUtilities.dp(16f), AndroidUtilities.dp(16f))
            }
            emptyCard.addView(TextView(context).apply {
                text = "Список пуст"
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15.5f)
                typeface = AndroidUtilities.bold()
                setTextColor(BalgramSettingsUi.textPrimary())
            })
            emptyCard.addView(
                BalgramSettingsUi.createBodyText(
                    context,
                    "Долгий тап по чату → «Закрепить локально».",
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
                    title = "Очистить все закрепы",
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
                "Хранится только на этом устройстве."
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
                BulletinFactory.of(this@LocalPinsSettingsActivity).createSimpleBulletin(R.raw.info, "Чат откреплён").show()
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
            .setTitle("Очистить локальные закрепы?")
            .setMessage("Будут откреплены все локальные закрепы ($count). Серверные закрепы Telegram сохранятся.")
            .setPositiveButton("Очистить") { _, _ ->
                LocalPinsManager.clearAll(currentAccount)
                rebuildUi(ctx)
                BulletinFactory.of(this).createSimpleBulletin(R.raw.info, "Локальные закрепы очищены").show()
            }
            .setNegativeButton("Отмена", null)
            .show()
    }
}
