package com.balgram.pure.ui

import android.content.Context
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.data.filters.MessageFiltersManager
import com.balgram.pure.data.pins.LocalPinsManager
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.ui.common.BalgramSettingsUi
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.BaseFragment

/**
 * "Управление чатами" settings screen:
 * - Локальные закрепы
 * - Фильтры сообщений
 * - Архив чатов (moved cleanly from GeneralSettingsActivity)
 */
class ChatManagementSettingsActivity : BaseFragment() {

    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null

    override fun onResume() {
        super.onResume()
        actionBar?.setTitle(BalgramLocale.tr("Управление чатами", "Chat management"))
        parentActivity?.let { rebuildUi(it) }
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle(BalgramLocale.tr("Управление чатами", "Chat management"))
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

    private fun rebuildUi(context: Context) {
        val container = contentLayout ?: return
        container.removeAllViews()
        actionBar?.setTitle(BalgramLocale.tr("Управление чатами", "Chat management"))
        BalgramSettingsUi.refreshScaffold(rootScroll, actionBar)

        val accent = BalgramSettingsUi.accentColor()
        val textSecondary = BalgramSettingsUi.textSecondary()

        // 1. Инструменты
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Инструменты", "Tools"), topDp = 10f))
        val toolsCard = BalgramSettingsUi.createCard(context)

        val pinsCount = LocalPinsManager.getPinnedCount(currentAccount)
        val pinsValue = if (!BalgramConfig.isLocalPinsEnabled()) BalgramLocale.tr("Выкл.", "Off") else "$pinsCount"
        toolsCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Локальные закрепы", "Local pins"),
                subtitle = BalgramLocale.tr("Без лимита Telegram", "No Telegram limit"),
                value = pinsValue,
                valueColor = if (BalgramConfig.isLocalPinsEnabled() && pinsCount > 0) accent else textSecondary,
                showDivider = true
            ) { presentFragment(LocalPinsSettingsActivity()) }
        )

        val filtersEnabled = MessageFiltersManager.isEnabled()
        val activeRules = MessageFiltersManager.getRules().count { it.enabled }
        val filtersSubtitle = if (filtersEnabled) {
            BalgramLocale.tr(
                "Правил: $activeRules · ${MessageFiltersManager.getScopeLabel(MessageFiltersManager.getScope())}",
                "Rules: $activeRules · ${MessageFiltersManager.getScopeLabel(MessageFiltersManager.getScope())}"
            )
        } else {
            BalgramLocale.tr("Скрытие и сворачивание совпадений", "Hide and collapse matching messages")
        }
        toolsCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Фильтры сообщений", "Message filters"),
                subtitle = filtersSubtitle,
                value = MessageFiltersManager.getStatusSummary(),
                valueColor = if (filtersEnabled) accent else textSecondary,
                showDivider = false
            ) { presentFragment(FiltersSettingsActivity()) }
        )
        BalgramSettingsUi.addCardWithEdges(container, toolsCard)

        // 2. Архив чатов
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Архив чатов", "Chat archive")))
        val archiveCard = BalgramSettingsUi.createCard(context)
        archiveCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Открывать вытягиванием", "Pull to reveal archive"),
                checked = BalgramConfig.isOpenArchiveOnPull(),
                showDivider = true
            ) { BalgramConfig.setOpenArchiveOnPull(it) }
        )
        archiveCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Отключить жест «Вернуть»", "Disable “Unarchive” swipe"),
                subtitle = BalgramLocale.tr("Без разархивации свайпом", "Prevent unarchiving via swipe"),
                checked = BalgramConfig.isDisableUnarchiveSwipe(),
                showDivider = false
            ) { BalgramConfig.setDisableUnarchiveSwipe(it) }
        )
        BalgramSettingsUi.addCardWithEdges(container, archiveCard)
    }
}
