package com.balgram.pure.ui

import android.content.Context
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.config.BalgramConfig.VideoMsgCamera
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
        parentActivity?.let { rebuildUi(it) }
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle("Медиа и камера")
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
        BalgramSettingsUi.refreshScaffold(rootScroll, actionBar)

        val accent = BalgramSettingsUi.accentColor()

        // 1. Фото
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Фото", topDp = 10f))
        val photoCard = BalgramSettingsUi.createCard(context)
        photoCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Всегда отправлять в HD",
                checked = BalgramConfig.isAlwaysSendHd(),
                showDivider = true
            ) { BalgramConfig.setAlwaysSendHd(it) }
        )
        photoCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Скрыть плитку камеры",
                checked = BalgramConfig.isHideCameraTile(),
                showDivider = false
            ) { BalgramConfig.setHideCameraTile(it) }
        )
        BalgramSettingsUi.addCardWithEdges(container, photoCard)

        // 2. Видео
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Видео"))
        val videoCard = BalgramSettingsUi.createCard(context)
        videoCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Перемотка двойным тапом",
                value = "${BalgramConfig.getDoubleTapSeekSeconds()} сек.",
                valueColor = accent,
                showDivider = true
            ) { showDoubleTapSeekDialog(context) }
        )
        var videoCounterRef: TextView? = null
        val (videoGroup, counterTv) = BalgramSettingsUi.createCollapsibleRow(
            context = context,
            title = "Поведение видео",
            counterText = "${countVideoToggles()}/4",
            expandedInitial = videoOptionsExpanded,
            showDivider = false,
            onToggle = { videoOptionsExpanded = it }
        ) { body ->
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Исходное качество",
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
                    title = "Картинка-в-картинке свайпом",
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
                    title = "Звук кнопками громкости",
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
                    title = "Автопауза",
                    subtitle = "Пауза при выходе из чата",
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
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Камера"))
        val cameraCard = BalgramSettingsUi.createCard(context)
        cameraCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Использовать CameraX",
                subtitle = "Новый движок камеры Android",
                checked = BalgramConfig.isUseCameraX(),
                showDivider = true
            ) { BalgramConfig.setUseCameraX(it) }
        )
        cameraCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Камера в кружках",
                value = BalgramConfig.getVideoMsgCamera().title,
                valueColor = accent,
                showDivider = true
            ) { showVideoMsgCameraDialog(context) }
        )
        cameraCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Запоминать последнюю камеру",
                checked = BalgramConfig.isRememberLastCamera(),
                showDivider = true
            ) { BalgramConfig.setRememberLastCamera(it) }
        )
        cameraCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Слайдер зума",
                checked = BalgramConfig.isShowZoomSlider(),
                showDivider = true
            ) { BalgramConfig.setShowZoomSlider(it) }
        )
        cameraCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Статичный зум",
                subtitle = "Фиксированное приближение при съёмке",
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
        BalgramSettingsUi.showSingleChoiceDialog(context, "Камера в кружках", labels, currentIdx) { which ->
            BalgramConfig.setVideoMsgCamera(items[which])
            rebuildUi(context)
        }
    }

    private fun showDoubleTapSeekDialog(context: Context) {
        val values = intArrayOf(5, 10, 15)
        val labels = arrayOf("5 сек.", "10 сек.", "15 сек.")
        val currentIdx = values.indexOf(BalgramConfig.getDoubleTapSeekSeconds()).coerceAtLeast(1)
        BalgramSettingsUi.showSingleChoiceDialog(context, "Перемотка двойным тапом", labels, currentIdx) { which ->
            BalgramConfig.setDoubleTapSeekSeconds(values[which])
            rebuildUi(context)
        }
    }
}
