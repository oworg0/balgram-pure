package com.balgram.pure.player

import android.content.Context
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.ui.common.BalgramSettingsUi
import org.telegram.messenger.MediaController
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.BaseFragment

/**
 * "Плеер и музыка" / "Player & Music" settings hub under "Чаты и медиа".
 */
class PlayerSettingsActivity : BaseFragment() {

    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null

    override fun onResume() {
        super.onResume()
        parentActivity?.let { rebuildUi(it) }
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle(BalgramLocale.tr("Плеер и музыка", "Player & Music"))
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
        actionBar?.setTitle(BalgramLocale.tr("Плеер и музыка", "Player & Music"))
        BalgramSettingsUi.refreshScaffold(rootScroll, actionBar)

        val accent = BalgramSettingsUi.accentColor()
        val playlistsCount = BalgramPlaylistManager.getPlaylists().size
        val recapAll = BalgramMusicRecapManager.computeRecap(BalgramMusicRecapManager.Period.ALL)
        val currentSpeed = MediaController.getInstance().getPlaybackSpeed(true)

        // 1. Music Tools
        container.addView(
            BalgramSettingsUi.createSectionHeader(
                context,
                BalgramLocale.tr("Музыкальные инструменты", "Music tools"),
                topDp = 10f
            )
        )
        val toolsCard = BalgramSettingsUi.createCard(context)
        toolsCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Мои плейлисты", "My playlists"),
                subtitle = BalgramLocale.tr(
                    "Списки из треков Telegram без копирования файлов",
                    "Local playlists linked directly to Telegram messages"
                ),
                value = playlistsCount.toString(),
                valueColor = accent,
                iconRes = R.drawable.msg_filled_data_music,
                iconTint = accent,
                showDivider = true
            ) { presentFragment(PlaylistsActivity()) }
        )
        toolsCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Музыкальный Рекап", "Music Recap"),
                subtitle = BalgramLocale.tr(
                    "Топ треков, исполнителей и карточка статистики",
                    "Top tracks, artists, and shareable summary card"
                ),
                value = if (recapAll.playCount > 0) "${recapAll.playCount}" else "—",
                valueColor = accent,
                iconRes = R.drawable.msg_stats,
                iconTint = 0xFF8B5CF6.toInt(),
                showDivider = true
            ) { presentFragment(MusicRecapActivity()) }
        )
        toolsCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Таймер сна", "Sleep timer"),
                subtitle = BalgramLocale.tr(
                    "Пресеты, конец трека и плавное затухание за 10 сек",
                    "Presets, end of track, and 10s fade-out"
                ),
                value = if (BalgramSleepTimer.isActive()) {
                    BalgramSleepTimer.formatRemaining(
                        BalgramSleepTimer.getRemainingMs(),
                        BalgramSleepTimer.isEndOfTrackMode()
                    )
                } else {
                    BalgramLocale.tr("Выкл.", "Off")
                },
                valueColor = if (BalgramSleepTimer.isActive()) accent else BalgramSettingsUi.textSecondary(),
                iconRes = R.drawable.msg_stories_timer,
                iconTint = 0xFF0EA5E9.toInt(),
                showDivider = true
            ) {
                BalgramSleepTimer.showSleepTimerDialog(context) { rebuildUi(context) }
            }
        )
        toolsCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Текущая очередь", "Current queue"),
                subtitle = BalgramLocale.tr(
                    "Перетаскивание, удаление и сохранение в плейлист",
                    "Reorder tracks, swipe to remove, save as playlist"
                ),
                value = MediaController.getInstance().playlist.size.toString(),
                valueColor = BalgramSettingsUi.textSecondary(),
                iconRes = R.drawable.msg_list,
                iconTint = 0xFF14B8A6.toInt(),
                showDivider = false
            ) {
                BalgramQueueManager.showQueueSheet(context) { rebuildUi(context) }
            }
        )
        BalgramSettingsUi.addCardWithEdges(container, toolsCard)

        // 2. Player Appearance & Behavior
        container.addView(
            BalgramSettingsUi.createSectionHeader(
                context,
                BalgramLocale.tr("Внешний вид и воспроизведение", "Appearance & playback")
            )
        )
        val settingsCard = BalgramSettingsUi.createCard(context)
        settingsCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Адаптивный фон по обложке", "Adaptive cover background"),
                subtitle = BalgramLocale.tr(
                    "Мягко тонирует плеер под цвет обложки трека",
                    "Softly tints the player using the dominant cover color"
                ),
                checked = BalgramConfig.isPlayerAdaptiveBg(),
                showDivider = true
            ) { BalgramConfig.setPlayerAdaptiveBg(it) }
        )
        settingsCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Панель быстрого доступа", "Quick action bar"),
                subtitle = BalgramLocale.tr(
                    "Очередь, плейлисты, таймер сна, рекап и скорость",
                    "Queue, playlists, sleep timer, recap, and speed buttons"
                ),
                checked = BalgramConfig.isPlayerQuickBar(),
                showDivider = true
            ) { BalgramConfig.setPlayerQuickBar(it) }
        )
        settingsCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Скорость воспроизведения", "Playback speed"),
                subtitle = BalgramLocale.tr(
                    "Тонкая регулировка от 0.5x до 2.5x",
                    "Fine control from 0.5x to 2.5x"
                ),
                value = BalgramAudioPlayerHelper.formatSpeed(currentSpeed),
                valueColor = accent,
                showDivider = true
            ) {
                BalgramAudioPlayerHelper.showFineSpeedDialog(context) { rebuildUi(context) }
            }
        )
        settingsCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Запоминать позицию длинных аудио", "Remember long audio position"),
                subtitle = BalgramLocale.tr(
                    "Сохраняет прогресс для подкастов и миксов",
                    "Saves playback progress for podcasts and long mixes"
                ),
                checked = BalgramConfig.isPlayerSaveLongPos(),
                showDivider = true
            ) { BalgramConfig.setPlayerSaveLongPos(it) }
        )
        var thresholdTvRef: TextView? = null
        val (thresholdSlider, thresholdTv) = BalgramSettingsUi.createSliderRow(
            context = context,
            title = BalgramLocale.tr("Порог сохранения позиции", "Position memory threshold"),
            valueText = BalgramLocale.trFmt("%d мин", "%d min", BalgramConfig.getPlayerLongPosThresholdMin()),
            min = 1,
            max = 30,
            current = BalgramConfig.getPlayerLongPosThresholdMin(),
            accent = accent
        ) { mins ->
            thresholdTvRef?.text = BalgramLocale.trFmt("%d мин", "%d min", mins)
            BalgramConfig.setPlayerLongPosThresholdMin(mins)
        }
        thresholdTvRef = thresholdTv
        settingsCard.addView(thresholdSlider)
        settingsCard.addView(BalgramSettingsUi.createDivider(context))
        settingsCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Локальный трекинг для Рекапа", "Local Recap tracking"),
                subtitle = BalgramLocale.tr(
                    "Засчитывает трек после 30 сек или 50% длительности",
                    "Counts a play after 30s or 50% of track duration"
                ),
                checked = BalgramConfig.isPlayerRecapTracking(),
                showDivider = false
            ) { BalgramConfig.setPlayerRecapTracking(it) }
        )
        BalgramSettingsUi.addCardWithEdges(container, settingsCard)

        container.addView(
            BalgramSettingsUi.createHintText(
                context,
                BalgramLocale.tr(
                    "Вся статистика Рекапа и плейлисты хранятся только локально на устройстве.",
                    "All Recap stats and playlists are stored strictly locally on this device."
                ),
                topDp = 12f,
                bottomDp = 8f
            )
        )
    }
}
