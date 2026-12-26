package com.balgram.pure.ui

import android.content.Context
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Toast
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.i18n.BalgramLocale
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
        actionBar.setTitle(BalgramLocale.tr("Локальный Premium", "Local Premium"))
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
        actionBar.setTitle(BalgramLocale.tr("Локальный Premium", "Local Premium"))
        BalgramSettingsUi.refreshScaffold(rootScroll, actionBar)

        val enabled = BalgramConfig.isLocalPremiumEnabled()
        val dependentViews = ArrayList<View>()

        // Master switch card
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Основное", "General"), topDp = 10f))
        val masterCard = BalgramSettingsUi.createCard(context)
        masterCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Включить локальный Premium", "Enable Local Premium"),
                subtitle = BalgramLocale.tr(
                    "Только клиентские функции без подмены статуса на сервере",
                    "Client-side features only — never spoofs server status"
                ),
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
        val optionsHeader = BalgramSettingsUi.createSectionHeader(
            context,
            BalgramLocale.tr("Клиентские возможности", "Client-side features")
        )
        container.addView(optionsHeader)
        dependentViews.add(optionsHeader)

        val optionsCard = BalgramSettingsUi.createCard(context)
        optionsCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Отключить рекламу в каналах", "Hide channel ads"),
                subtitle = BalgramLocale.tr(
                    "Скрытие рекламных сообщений SponsoredMessage в каналах и видео",
                    "Hide SponsoredMessage ads in channels and videos"
                ),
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
                title = BalgramLocale.tr("Разблокировать иконки приложения", "Unlock app icons"),
                subtitle = BalgramLocale.tr(
                    "Доступ ко всем иконкам Telegram в настройках без подписки",
                    "Access all Telegram app icons in settings without a subscription"
                ),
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
                title = BalgramLocale.tr("Локальные эмодзи-статусы и превью оформления", "Local emoji statuses & style previews"),
                subtitle = BalgramLocale.tr(
                    "Снятие UI-блокировки выбора статуса и предпросмотра на клиенте",
                    "Unlock status picker and appearance previews locally on device"
                ),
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
                title = BalgramLocale.tr("Скрыть промо-баннеры Telegram Premium", "Hide Telegram Premium promos"),
                subtitle = BalgramLocale.tr(
                    "В настройках, стикерах, реакциях и при лимитах",
                    "In settings, stickers, reactions, and limit sheets"
                ),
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
                title = BalgramLocale.tr("Убрать локальные UI-ограничения", "Remove local UI limits"),
                subtitle = BalgramLocale.tr(
                    "Совместимость с ускорением загрузки, локальными закрепами и STT без окна покупки",
                    "Works with faster downloads, local pins, and STT without paywall prompts"
                ),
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
                title = BalgramLocale.tr("Локальный бейдж Premium", "Local Premium badge"),
                subtitle = BalgramLocale.tr(
                    "Отображается только на этом устройстве рядом с вашим именем",
                    "Shown only on this device next to your name"
                ),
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
            val statusHeader = BalgramSettingsUi.createSectionHeader(
                context,
                BalgramLocale.tr("Локальный статус", "Local status")
            )
            container.addView(statusHeader)
            dependentViews.add(statusHeader)

            val statusCard = BalgramSettingsUi.createCard(context)
            statusCard.addView(
                BalgramSettingsUi.createActionRow(
                    context = context,
                    title = BalgramLocale.tr("Сбросить локальный эмодзи-статус", "Reset local emoji status"),
                    subtitle = BalgramLocale.tr(
                        "Установлен на устройстве без отправки на сервер",
                        "Set locally on this device without syncing to server"
                    ),
                    titleColor = BalgramSettingsUi.dangerColor()
                ) {
                    BalgramLocalPremium.clearLocalEmojiStatus()
                    Toast.makeText(
                        context,
                        BalgramLocale.tr("Локальный статус сброшен", "Local status reset"),
                        Toast.LENGTH_SHORT
                    ).show()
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
                BalgramLocale.tr(
                    "Глобальный статус аккаунта UserConfig.isPremium() не подменяется — серверные запросы Telegram API работают без сбоев. Функции вроде увеличения облачного лимита файлов или серверного статуса требуют настоящей подписки.",
                    "UserConfig.isPremium() is never spoofed, so Telegram API requests continue working reliably. Server-side features like larger cloud uploads or synced emoji statuses require an actual subscription."
                ),
                topDp = 12f,
                bottomDp = 8f
            )
        )
    }
}
