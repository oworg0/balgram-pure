package com.balgram.pure.ui

import android.content.Context
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.player.PlayerSettingsActivity
import com.balgram.pure.tier.BalgramFeatureRegistry
import com.balgram.pure.ui.common.BalgramSettingsUi
import com.balgram.pure.ui.search.BalgramSettingsSearchIndex
import com.balgram.pure.ui.theme.PureGraphicsHelper
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.BaseFragment

/**
 * "Чаты и медиа" main category screen:
 * 1. Сообщения и ввод: detailed messages screen, calculation results, message menu,
 *    gestures & swipes, message translation, speech (STT & TTS), interactive keyboard dismiss.
 * 2. Медиа и плеер: player & music, media & camera.
 */
class ChatsMediaSettingsActivity : BaseFragment() {

    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null

    override fun onResume() {
        super.onResume()
        actionBar?.setTitle(BalgramLocale.tr("Чаты и медиа", "Chats & media"))
        parentActivity?.let { rebuildUi(it) }
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle(BalgramLocale.tr("Чаты и медиа", "Chats & media"))
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                if (id == -1) finishFragment()
            }
        })

        val (scroll, content) = BalgramSettingsUi.createScrollRoot(context, actionBar, bottomExtraDp = 28)
        rootScroll = scroll
        contentLayout = content
        fragmentView = scroll

        rebuildUi(context)
        return scroll
    }

    private fun rebuildUi(context: Context) {
        val container = contentLayout ?: return
        container.removeAllViews()
        actionBar?.setTitle(BalgramLocale.tr("Чаты и медиа", "Chats & media"))
        BalgramSettingsUi.refreshScaffold(rootScroll, actionBar)

        val accent = BalgramSettingsUi.accentColor()

        // 1. Сообщения и ввод (no redundant top hero card)
        container.addView(
            BalgramSettingsUi.createSectionHeader(
                context,
                BalgramLocale.tr("Сообщения и ввод", "Messages & input"),
                topDp = 10f
            )
        )
        val msgCard = BalgramSettingsUi.createCard(context)
        msgCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Сообщения и ввод", "Messages & input"),
                subtitle = BalgramLocale.tr(
                    "Фон ввода, стикеры, пузыри и анти-рефералы",
                    "Input bg, stickers, bubbles & no-ref"
                ),
                iconRes = R.drawable.msg_message,
                iconTint = accent,
                showDivider = true
            ) { presentFragment(ChatsSettingsActivity()) }.also {
                com.balgram.pure.deeplink.BalgramDeeplinkCopyHelper.attachCopyLinkOnLongClick(it, "messages")
            }
        )
        msgCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Результаты вычислений", "Calculation results"),
                subtitle = BalgramLocale.tr(
                    "Калькулятор, валюты, единицы, время и подсветка",
                    "Calculator, currencies, units, time zones & highlights"
                ),
                value = if (BalgramConfig.isSmartInputEnabled()) BalgramLocale.tr("Вкл.", "On") else BalgramLocale.tr("Выкл.", "Off"),
                valueColor = accent,
                iconRes = R.drawable.msg_stats,
                iconTint = accent,
                showDivider = true
            ) { presentFragment(CalcResultsSettingsActivity()) }.also {
                com.balgram.pure.deeplink.BalgramDeeplinkCopyHelper.attachCopyLinkOnLongClick(it, "calc_results")
            }
        )
        msgCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Меню сообщения", "Message menu"),
                subtitle = BalgramLocale.tr(
                    "Стиль, группировка и состав пунктов меню",
                    "Style, grouping & context menu items"
                ),
                value = BalgramConfig.getMessageMenuStyle().title,
                valueColor = accent,
                iconRes = R.drawable.msg_list,
                iconTint = accent,
                showDivider = true
            ) { presentFragment(MessageMenuSettingsActivity()) }.also {
                com.balgram.pure.deeplink.BalgramDeeplinkCopyHelper.attachCopyLinkOnLongClick(it, "message_menu")
            }
        )
        msgCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Жесты и свайпы", "Gestures & swipes"),
                subtitle = BalgramLocale.tr(
                    "Свайпы и двойное нажатие по сообщениям",
                    "Swipe actions & message double-tap"
                ),
                value = BalgramConfig.getPrimarySwipeAction()?.title ?: BalgramLocale.tr("Выкл.", "Off"),
                valueColor = accent,
                iconRes = R.drawable.msg_forward,
                iconTint = accent,
                showDivider = true
            ) { presentFragment(SwipeActionsSettingsActivity()) }
        )
        msgCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Перевод сообщений", "Message translation"),
                subtitle = BalgramLocale.tr(
                    "Провайдер, язык, исключения и разметка",
                    "Provider, language, exclusions & formatting"
                ),
                value = BalgramConfig.getTranslateProvider().title,
                valueColor = accent,
                iconRes = R.drawable.msg_translate,
                iconTint = accent,
                showDivider = true
            ) { presentFragment(TranslateSettingsActivity()) }
        )
        val speechModule = BalgramFeatureRegistry.speech()
        if (speechModule.isSttAvailable || speechModule.isTtsAvailable) {
            msgCard.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = BalgramLocale.tr("Речь (STT и TTS)", "Speech (STT & TTS)"),
                    subtitle = BalgramLocale.tr(
                        "Расшифровка голосовых и озвучка текста",
                        "Voice transcription & text-to-speech"
                    ),
                    iconRes = R.drawable.msg_voice_speaker,
                    iconTint = accent,
                    showDivider = true
                ) { presentFragment(SpeechSettingsActivity()) }
            )
        }
        msgCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Скрытие клавиатуры", "Interactive keyboard"),
                subtitle = BalgramLocale.tr(
                    "Клавиатура плавно уходит за пальцем при скролле",
                    "Slide keyboard smoothly down when dragging chat"
                ),
                checked = BalgramConfig.isInteractiveKeyboardScrollEnabled(),
                showDivider = false
            ) { BalgramConfig.setInteractiveKeyboardScrollEnabled(it) }
        )
        BalgramSettingsUi.addCardWithEdges(container, msgCard)

        // 2. Медиа и плеер
        container.addView(
            BalgramSettingsUi.createSectionHeader(
                context,
                BalgramLocale.tr("Медиа и плеер", "Media & player")
            )
        )
        val mediaCard = BalgramSettingsUi.createCard(context)
        mediaCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Медиа и камера", "Media & camera"),
                subtitle = BalgramLocale.tr(
                    "Фото HD, видео, звук, вспышка для кружков",
                    "HD photos, video, audio & round video flash"
                ),
                iconRes = R.drawable.msg_camera,
                iconTint = accent,
                showDivider = true
            ) { presentFragment(MediaCameraSettingsActivity()) }
        )
        mediaCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Плеер и музыка", "Player & music"),
                subtitle = BalgramLocale.tr(
                    "Адаптивный фон, тексты песен, плейлисты и рекап",
                    "Adaptive backdrop, lyrics, playlists & recap"
                ),
                iconRes = R.drawable.msg_filled_data_music,
                iconTint = accent,
                showDivider = false
            ) { presentFragment(PlayerSettingsActivity()) }
        )
        BalgramSettingsUi.addCardWithEdges(container, mediaCard)
    }
}
