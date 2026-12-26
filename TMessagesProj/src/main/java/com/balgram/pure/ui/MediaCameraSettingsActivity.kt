package com.balgram.pure.ui

import android.content.Context
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.config.BalgramConfig.VideoMsgCamera
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.ui.common.BalgramSettingsUi
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.BaseFragment

/**
 * "Медиа и камера" settings screen:
 * - Фото (HD, плитка камеры)
 * - Видео (перемотка, качество, PiP, звук, автопауза)
 * - Камера (CameraX, кружки, запоминание, зум)
 */
class MediaCameraSettingsActivity : BaseFragment() {

    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null
    private var videoOptionsExpanded = false

    override fun onResume() {
        super.onResume()
        actionBar?.setTitle(BalgramLocale.tr("Медиа и камера", "Media & Camera"))
        parentActivity?.let { rebuildUi(it) }
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle(BalgramLocale.tr("Медиа и камера", "Media & Camera"))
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

    private fun countVideoToggles(): Int {
        var c = 0
        if (BalgramConfig.isPreferOriginalQuality()) c++
        if (BalgramConfig.isPipOnSwipe()) c++
        if (BalgramConfig.isUnmuteWithVolume()) c++
        if (BalgramConfig.isVideoAutoPause()) c++
        return c
    }

    private fun rebuildUi(context: Context) {
        val container = contentLayout ?: return
        container.removeAllViews()
        actionBar?.setTitle(BalgramLocale.tr("Медиа и камера", "Media & Camera"))
        BalgramSettingsUi.refreshScaffold(rootScroll, actionBar)

        val accent = BalgramSettingsUi.accentColor()

        // 1. Фото
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Фото", "Photos"), topDp = 10f))
        val photoCard = BalgramSettingsUi.createCard(context)
        photoCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Всегда отправлять в HD", "Always send in HD"),
                checked = BalgramConfig.isAlwaysSendHd(),
                showDivider = true
            ) { BalgramConfig.setAlwaysSendHd(it) }
        )
        photoCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Скрыть плитку камеры", "Hide camera tile"),
                checked = BalgramConfig.isHideCameraTile(),
                showDivider = false
            ) { BalgramConfig.setHideCameraTile(it) }
        )
        BalgramSettingsUi.addCardWithEdges(container, photoCard)

        // 2. Видео
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Видео", "Video")))
        val videoCard = BalgramSettingsUi.createCard(context)
        videoCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Перемотка двойным тапом", "Double-tap seek"),
                value = BalgramLocale.trFmt("%d сек.", "%d sec", BalgramConfig.getDoubleTapSeekSeconds()),
                valueColor = accent,
                showDivider = true
            ) { showDoubleTapSeekDialog(context) }
        )
        var videoCounterRef: TextView? = null
        val (videoGroup, counterTv) = BalgramSettingsUi.createCollapsibleRow(
            context = context,
            title = BalgramLocale.tr("Поведение видео", "Video behavior"),
            counterText = "${countVideoToggles()}/4",
            expandedInitial = videoOptionsExpanded,
            showDivider = false,
            onToggle = { videoOptionsExpanded = it }
        ) { body ->
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Исходное качество", "Original quality"),
                    checked = BalgramConfig.isPreferOriginalQuality(),
                    showDivider = true
                ) {
                    BalgramConfig.setPreferOriginalQuality(it)
                    videoCounterRef?.text = "${countVideoToggles()}/4"
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Картинка-в-картинке свайпом", "Swipe for picture-in-picture"),
                    checked = BalgramConfig.isPipOnSwipe(),
                    showDivider = true
                ) {
                    BalgramConfig.setPipOnSwipe(it)
                    videoCounterRef?.text = "${countVideoToggles()}/4"
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Звук кнопками громкости", "Unmute with volume keys"),
                    checked = BalgramConfig.isUnmuteWithVolume(),
                    showDivider = true
                ) {
                    BalgramConfig.setUnmuteWithVolume(it)
                    videoCounterRef?.text = "${countVideoToggles()}/4"
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Автопауза", "Auto-pause"),
                    subtitle = BalgramLocale.tr("Пауза при выходе из чата", "Pause when leaving a chat"),
                    checked = BalgramConfig.isVideoAutoPause(),
                    showDivider = false
                ) {
                    BalgramConfig.setVideoAutoPause(it)
                    videoCounterRef?.text = "${countVideoToggles()}/4"
                }
            )
        }
        videoCounterRef = counterTv
        videoCard.addView(videoGroup)
        BalgramSettingsUi.addCardWithEdges(container, videoCard)

        // 3. Камера
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Камера", "Camera")))
        val cameraCard = BalgramSettingsUi.createCard(context)
        cameraCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Использовать CameraX", "Use CameraX"),
                subtitle = BalgramLocale.tr("Новый движок камеры Android", "Modern Android camera engine"),
                checked = BalgramConfig.isUseCameraX(),
                showDivider = true
            ) { BalgramConfig.setUseCameraX(it) }
        )
        cameraCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Камера в кружках", "Video message camera"),
                value = BalgramConfig.getVideoMsgCamera().title,
                valueColor = accent,
                showDivider = true
            ) { showVideoMsgCameraDialog(context) }
        )
        cameraCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Запоминать последнюю камеру", "Remember last camera"),
                checked = BalgramConfig.isRememberLastCamera(),
                showDivider = true
            ) { BalgramConfig.setRememberLastCamera(it) }
        )
        cameraCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Слайдер зума", "Zoom slider"),
                checked = BalgramConfig.isShowZoomSlider(),
                showDivider = true
            ) { BalgramConfig.setShowZoomSlider(it) }
        )
        cameraCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Статичный зум", "Static zoom"),
                subtitle = BalgramLocale.tr("Фиксированное приближение при съёмке", "Fixed zoom level while recording"),
                checked = BalgramConfig.isStaticZoom(),
                showDivider = false
            ) { BalgramConfig.setStaticZoom(it) }
        )
        BalgramSettingsUi.addCardWithEdges(container, cameraCard)
    }

    private fun showVideoMsgCameraDialog(context: Context) {
        val items = VideoMsgCamera.values()
        val labels = items.map { it.title }.toTypedArray()
        val currentIdx = items.indexOf(BalgramConfig.getVideoMsgCamera()).coerceAtLeast(0)
        BalgramSettingsUi.showSingleChoiceDialog(
            context,
            BalgramLocale.tr("Камера в кружках", "Video message camera"),
            labels,
            currentIdx
        ) { which ->
            BalgramConfig.setVideoMsgCamera(items[which])
            rebuildUi(context)
        }
    }

    private fun showDoubleTapSeekDialog(context: Context) {
        val values = intArrayOf(5, 10, 15)
        val labels = Array(values.size) { BalgramLocale.trFmt("%d сек.", "%d sec", values[it]) }
        val currentIdx = values.indexOf(BalgramConfig.getDoubleTapSeekSeconds()).coerceAtLeast(1)
        BalgramSettingsUi.showSingleChoiceDialog(
            context,
            BalgramLocale.tr("Перемотка двойным тапом", "Double-tap seek"),
            labels,
            currentIdx
        ) { which ->
            BalgramConfig.setDoubleTapSeekSeconds(values[which])
            rebuildUi(context)
        }
    }
}
