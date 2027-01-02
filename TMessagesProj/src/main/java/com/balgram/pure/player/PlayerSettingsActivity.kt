package com.balgram.pure.player

import android.content.Context
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.tier.BalgramFeatureRegistry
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
        actionBar.setTitle(BalgramLocale.tr("Плеер и музыка", "Player & music"))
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
        actionBar?.setTitle(BalgramLocale.tr("Плеер и музыка", "Player & music"))
        BalgramSettingsUi.refreshScaffold(rootScroll, actionBar)

        val accent = BalgramSettingsUi.accentColor()
        val playlistsCount = BalgramPlaylistManager.getPlaylists().size
        val artistCount = MusicArtistsRepository.getArtistCount()
        val musicRecapAvailable = BalgramFeatureRegistry.musicRecap().isAvailable
        val recapAll = if (musicRecapAvailable) {
            BalgramMusicRecapManager.computeRecap(BalgramMusicRecapManager.Period.ALL)
        } else {
            null
        }
        val currentSpeed = MediaController.getInstance().getPlaybackSpeed(true)

        // 1. Music Tools (no redundant hero header)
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
                title = BalgramLocale.tr("Артисты", "Artists"),
                subtitle = BalgramLocale.tr(
                    "Треки по исполнителям без сети",
                    "Grouped by artist offline"
                ),
                value = if (artistCount > 0) artistCount.toString() else "—",
                valueColor = accent,
                iconRes = R.drawable.msg_contacts,
                iconTint = accent,
                showDivider = true
            ) { presentFragment(MusicArtistsActivity()) }
        )
        if (musicRecapAvailable) {
            toolsCard.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = BalgramLocale.tr("Музыкальный Рекап", "Music Recap"),
                    subtitle = BalgramLocale.tr(
                        "Топ треков, исполнителей и карточка статистики",
                        "Top tracks, artists, and shareable summary card"
                    ),
                    value = if ((recapAll?.playCount ?: 0) > 0) "${recapAll?.playCount}" else "—",
                    valueColor = accent,
                    iconRes = R.drawable.msg_stats,
                    iconTint = accent,
                    showDivider = true
                ) { presentFragment(MusicRecapActivity()) }
            )
        }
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
                iconTint = accent,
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
                iconTint = accent,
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
                title = BalgramLocale.tr("Адаптивный фон", "Adaptive background"),
                subtitle = BalgramLocale.tr(
                    "Мягко тонирует плеер под обложку трека",
                    "Softly tints the player using the cover color"
                ),
                checked = BalgramConfig.isPlayerAdaptiveBg(),
                showDivider = true
            ) { BalgramConfig.setPlayerAdaptiveBg(it) }
        )
        settingsCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Тексты песен и динамичный фон", "Lyrics & dynamic backdrop"),
                subtitle = BalgramLocale.tr(
                    "Переливающийся фон из обложки и кнопка текстов (LRCLIB)",
                    "Animated cover-color backdrop & lyrics button (LRCLIB)"
                ),
                checked = BalgramConfig.isDynamicMusicPlayerEnabled(),
                showDivider = true
            ) { BalgramConfig.setDynamicMusicPlayerEnabled(it) }
        )
        settingsCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Быстрая панель", "Quick action bar"),
                subtitle = BalgramLocale.tr(
                    "Очередь, плейлисты, таймер сна, рекап и скорость",
                    "Queue, playlists, sleep timer, recap & speed"
                ),
                checked = BalgramConfig.isPlayerQuickBar(),
                showDivider = true
            ) { BalgramConfig.setPlayerQuickBar(it) }
        )
        settingsCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Скорость", "Playback speed"),
                subtitle = BalgramLocale.tr(
                    "Регулировка от 0.5× до 2.5×",
                    "Fine control from 0.5× to 2.5×"
                ),
                value = BalgramAudioPlayerHelper.formatSpeed(currentSpeed),
                valueColor = accent,
                showDivider = true
            ) {
                BalgramAudioPlayerHelper.showFineSpeedDialog(context) { rebuildUi(context) }
            }
        )
        var thresholdTvRef: TextView? = null
        val (thresholdSlider, thresholdTv) = BalgramSettingsUi.createSliderRow(
            context = context,
            title = BalgramLocale.tr("Порог памяти", "Position threshold"),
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
        val saveLongOn = BalgramConfig.isPlayerSaveLongPos()
        settingsCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Помнить позицию", "Remember position"),
                subtitle = BalgramLocale.tr(
                    "Сохраняет прогресс для подкастов и миксов",
                    "Saves progress for podcasts and long mixes"
                ),
                checked = saveLongOn,
                showDivider = true
            ) { on ->
                BalgramConfig.setPlayerSaveLongPos(on)
                BalgramSettingsUi.setSectionEnabled(thresholdSlider, on)
            }
        )
        BalgramSettingsUi.setSectionEnabled(thresholdSlider, saveLongOn)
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
