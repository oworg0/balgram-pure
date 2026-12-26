package com.balgram.pure.ui

import android.content.Context
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Toast
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.premium.BalgramLocalPremium
import com.balgram.pure.ui.common.BalgramSettingsUi
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.BaseFragment

/**
 * "Локальный Premium" settings screen.
 * All features operate strictly on the client without spoofing UserConfig.isPremium().
 */
class LocalPremiumSettingsActivity : BaseFragment() {

    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null

    override fun onResume() {
        super.onResume()
        parentActivity?.let { rebuildUi(it) }
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle("Локальный Premium")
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

        val enabled = BalgramConfig.isLocalPremiumEnabled()
        val dependentViews = ArrayList<View>()

        // Master switch card
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Основное", topDp = 10f))
        val masterCard = BalgramSettingsUi.createCard(context)
        masterCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Включить локальный Premium",
                subtitle = "Только клиентские функции без подмены статуса на сервере",
                checked = enabled,
                showDivider = false
            ) { on ->
                BalgramConfig.setLocalPremiumEnabled(on)
                BalgramLocalPremium.notifyLocalUiChanged()
                dependentViews.forEach { BalgramSettingsUi.setSectionEnabled(it, on) }
            }
        )
        BalgramSettingsUi.addCardWithEdges(container, masterCard)

        // Granular options
        val optionsHeader = BalgramSettingsUi.createSectionHeader(context, "Клиентские возможности")
        container.addView(optionsHeader)
        dependentViews.add(optionsHeader)

        val optionsCard = BalgramSettingsUi.createCard(context)
        optionsCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Отключить рекламу в каналах",
                subtitle = "Скрытие рекламных сообщений SponsoredMessage в каналах и видео",
                checked = BalgramConfig.isLocalPremiumHideAds(),
                showDivider = true
            ) { on ->
                BalgramConfig.setLocalPremiumHideAds(on)
                BalgramLocalPremium.notifyLocalUiChanged()
            }
        )
        optionsCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Разблокировать иконки приложения",
                subtitle = "Доступ ко всем иконкам Telegram в настройках без подписки",
                checked = BalgramConfig.isLocalPremiumUnlockIcons(),
                showDivider = true
            ) { on ->
                BalgramConfig.setLocalPremiumUnlockIcons(on)
                BalgramLocalPremium.notifyLocalUiChanged()
            }
        )
        optionsCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Локальные эмодзи-статусы и превью оформления",
                subtitle = "Снятие UI-блокировки выбора статуса и предпросмотра на клиенте",
                checked = BalgramConfig.isLocalPremiumEmojiStatus(),
                showDivider = true
            ) { on ->
                BalgramConfig.setLocalPremiumEmojiStatus(on)
                BalgramLocalPremium.notifyLocalUiChanged()
            }
        )
        optionsCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Скрыть промо-баннеры Telegram Premium",
                subtitle = "В настройках, стикерах, реакциях и при лимитах",
                checked = BalgramConfig.isLocalPremiumHidePromo(),
                showDivider = true
            ) { on ->
                BalgramConfig.setLocalPremiumHidePromo(on)
                BalgramLocalPremium.notifyLocalUiChanged()
            }
        )
        optionsCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Убрать локальные UI-ограничения",
                subtitle = "Совместимость с ускорением загрузки, локальными закрепами и STT без окна покупки",
                checked = BalgramConfig.isLocalPremiumRemoveUiLimits(),
                showDivider = true
            ) { on ->
                BalgramConfig.setLocalPremiumRemoveUiLimits(on)
                BalgramLocalPremium.notifyLocalUiChanged()
            }
        )
        optionsCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Локальный бейдж Premium",
                subtitle = "Отображается только на этом устройстве рядом с вашим именем",
                checked = BalgramConfig.isLocalPremiumBadge(),
                showDivider = false
            ) { on ->
                BalgramConfig.setLocalPremiumBadge(on)
                BalgramLocalPremium.notifyLocalUiChanged()
            }
        )
        BalgramSettingsUi.addCardWithEdges(container, optionsCard)
        dependentViews.add(optionsCard)

        // Optional local emoji status reset row when user picked a custom local status
        val localDocId = BalgramLocalPremium.getLocalEmojiStatusDocId()
        if (localDocId != 0L) {
            val statusHeader = BalgramSettingsUi.createSectionHeader(context, "Локальный статус")
            container.addView(statusHeader)
            dependentViews.add(statusHeader)

            val statusCard = BalgramSettingsUi.createCard(context)
            statusCard.addView(
                BalgramSettingsUi.createActionRow(
                    context = context,
                    title = "Сбросить локальный эмодзи-статус",
                    subtitle = "Установлен на устройстве без отправки на сервер",
                    titleColor = BalgramSettingsUi.dangerColor()
                ) {
                    BalgramLocalPremium.clearLocalEmojiStatus()
                    Toast.makeText(context, "Локальный статус сброшен", Toast.LENGTH_SHORT).show()
                    rebuildUi(context)
                }
            )
            BalgramSettingsUi.addCardWithEdges(container, statusCard)
            dependentViews.add(statusCard)
        }

        dependentViews.forEach { BalgramSettingsUi.setSectionEnabled(it, enabled) }

        container.addView(
            BalgramSettingsUi.createHintText(
                context,
                "Глобальный статус аккаунта UserConfig.isPremium() не подменяется — серверные запросы Telegram API работают без сбоев. Функции вроде увеличения облачного лимита файлов или серверного статуса требуют настоящей подписки.",
                topDp = 12f,
                bottomDp = 8f
            )
        )
    }
}
