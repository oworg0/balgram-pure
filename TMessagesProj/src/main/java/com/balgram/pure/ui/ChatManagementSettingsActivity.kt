package com.balgram.pure.ui

import android.content.Context
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.data.filters.MessageFiltersManager
import com.balgram.pure.data.pins.LocalPinsManager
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
        parentActivity?.let { rebuildUi(it) }
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle("Управление чатами")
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
        BalgramSettingsUi.refreshScaffold(rootScroll, actionBar)

        val accent = BalgramSettingsUi.accentColor()
        val textSecondary = BalgramSettingsUi.textSecondary()

        // 1. Инструменты
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Инструменты", topDp = 10f))
        val toolsCard = BalgramSettingsUi.createCard(context)

        val pinsCount = LocalPinsManager.getPinnedCount(currentAccount)
        val pinsValue = if (!BalgramConfig.isLocalPinsEnabled()) "Выкл." else "$pinsCount"
        toolsCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Локальные закрепы",
                subtitle = "Без лимита Telegram",
                value = pinsValue,
                valueColor = if (BalgramConfig.isLocalPinsEnabled() && pinsCount > 0) accent else textSecondary,
                showDivider = true
            ) { presentFragment(LocalPinsSettingsActivity()) }
        )

        val filtersEnabled = MessageFiltersManager.isEnabled()
        val activeRules = MessageFiltersManager.getRules().count { it.enabled }
        val filtersSubtitle = if (filtersEnabled) {
            "Правил: $activeRules · ${MessageFiltersManager.getScopeLabel(MessageFiltersManager.getScope())}"
        } else {
            "Скрытие и сворачивание совпадений"
        }
        toolsCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Фильтры сообщений",
                subtitle = filtersSubtitle,
                value = MessageFiltersManager.getStatusSummary(),
                valueColor = if (filtersEnabled) accent else textSecondary,
                showDivider = false
            ) { presentFragment(FiltersSettingsActivity()) }
        )
        BalgramSettingsUi.addCardWithEdges(container, toolsCard)

        // 2. Архив чатов
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Архив чатов"))
        val archiveCard = BalgramSettingsUi.createCard(context)
        archiveCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Скрыть архив из списка",
                checked = BalgramConfig.isHideArchive(),
                showDivider = true
            ) { BalgramConfig.setHideArchive(it) }
        )
        archiveCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Открывать вытягиванием",
                checked = BalgramConfig.isOpenArchiveOnPull(),
                showDivider = true
            ) { BalgramConfig.setOpenArchiveOnPull(it) }
        )
        archiveCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Отключить жест «Вернуть»",
                subtitle = "Без разархивации свайпом",
                checked = BalgramConfig.isDisableUnarchiveSwipe(),
                showDivider = false
            ) { BalgramConfig.setDisableUnarchiveSwipe(it) }
        )
        BalgramSettingsUi.addCardWithEdges(container, archiveCard)
    }
}
