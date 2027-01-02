package com.balgram.pure.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.config.BalgramConfig.NoiseSuppressionLevel
import com.balgram.pure.config.BalgramConfig.RoundVideoFlashColor
import com.balgram.pure.config.BalgramConfig.VideoMsgCamera
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.media.BalgramNoiseSuppressionHelper
import com.balgram.pure.media.RoundVideoScreenFlashHelper
import com.balgram.pure.ui.common.BalgramSettingsUi
import com.balgram.pure.ui.theme.PureDrawableFactory
import com.balgram.pure.ui.theme.PureThemePalette
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.LayoutHelper
import java.util.Locale

/**
 * "Медиа и камера" settings screen:
 * - Фото (HD, плитка камеры)
 * - Видео (перемотка, качество, PiP, звук, автопауза)
 * - Звук и микрофон (шумоподавление микрофона + выбор мощности при включённом режиме)
 * - Вспышка экрана для кружков (фронтальная экранная подсветка разных цветов при записи)
 * - Камера (CameraX, кружки, запоминание, зум)
 */
class MediaCameraSettingsActivity : BaseFragment() {

    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null
    private var videoOptionsExpanded = false

    override fun onResume() {
        super.onResume()
        actionBar?.setTitle(BalgramLocale.tr("Медиа и камера", "Media & camera"))
        parentActivity?.let { rebuildUi(it) }
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle(BalgramLocale.tr("Медиа и камера", "Media & camera"))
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

    private fun countAutoPauseToggles(): Int {
        var c = 0
        if (BalgramConfig.isVideoAutoPauseChat()) c++
        if (BalgramConfig.isVideoAutoPauseBackground()) c++
        if (BalgramConfig.isVideoAutoPausePip()) c++
        return c
    }

    private fun rebuildUi(context: Context) {
        val container = contentLayout ?: return
        container.removeAllViews()
        actionBar?.setTitle(BalgramLocale.tr("Медиа и камера", "Media & camera"))
        BalgramSettingsUi.refreshScaffold(rootScroll, actionBar)

        val accent = BalgramSettingsUi.accentColor()
        val textPrimary = BalgramSettingsUi.textPrimary()
        val textSecondary = BalgramSettingsUi.textSecondary()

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
                subtitle = BalgramLocale.tr(
                    "Плавающая кнопка: тап — камера Telegram, удержание — системная",
                    "Floating button: tap for Telegram camera, hold for system camera"
                ),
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
        videoCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Предпочитать исходное качество", "Prefer original quality"),
                checked = BalgramConfig.isPreferOriginalQuality(),
                showDivider = true
            ) { BalgramConfig.setPreferOriginalQuality(it) }
        )
        videoCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Картинка-в-картинке по свайпу", "Swipe for PiP"),
                checked = BalgramConfig.isPipOnSwipe(),
                showDivider = true
            ) { BalgramConfig.setPipOnSwipe(it) }
        )
        videoCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Включение звука кнопками громкости", "Unmute with volume keys"),
                checked = BalgramConfig.isUnmuteWithVolume(),
                showDivider = true
            ) { BalgramConfig.setUnmuteWithVolume(it) }
        )
        var autoPauseCounterRef: TextView? = null
        val (autoPauseGroup, autoPauseCounterTv) = BalgramSettingsUi.createCollapsibleRow(
            context = context,
            title = BalgramLocale.tr("Автопауза", "Auto-pause"),
            counterText = "${countAutoPauseToggles()}/3",
            expandedInitial = videoOptionsExpanded,
            showDivider = false,
            onToggle = { videoOptionsExpanded = it }
        ) { body ->
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("При выходе из чата", "When leaving chat"),
                    checked = BalgramConfig.isVideoAutoPauseChat(),
                    showDivider = true
                ) {
                    BalgramConfig.setVideoAutoPauseChat(it)
                    autoPauseCounterRef?.text = "${countAutoPauseToggles()}/3"
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("При сворачивании приложения", "When app goes to background"),
                    checked = BalgramConfig.isVideoAutoPauseBackground(),
                    showDivider = true
                ) {
                    BalgramConfig.setVideoAutoPauseBackground(it)
                    autoPauseCounterRef?.text = "${countAutoPauseToggles()}/3"
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("В режиме PiP", "In PiP mode"),
                    checked = BalgramConfig.isVideoAutoPausePip(),
                    showDivider = false
                ) {
                    BalgramConfig.setVideoAutoPausePip(it)
                    autoPauseCounterRef?.text = "${countAutoPauseToggles()}/3"
                }
            )
        }
        autoPauseCounterRef = autoPauseCounterTv
        videoCard.addView(autoPauseGroup)
        BalgramSettingsUi.addCardWithEdges(container, videoCard)

        // 3. Звук и микрофон
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Звук и микрофон", "Audio & Microphone")))
        val audioCard = BalgramSettingsUi.createCard(context)
        val nsEnabled = BalgramConfig.isNoiseSuppressionEnabled()
        val nsAvailable = BalgramNoiseSuppressionHelper.isSystemNoiseSuppressorAvailable()
        val nsSubtitle = if (nsAvailable) {
            BalgramLocale.tr(
                "Снижает фоновый шум при записи голосовых, кружков и в звонках",
                "Reduces background noise in voice messages, video notes, and calls"
            )
        } else {
            BalgramLocale.tr(
                "Снижает фоновый шум при записи голосовых, кружков и в звонках (программный режим)",
                "Reduces background noise in voice messages, video notes, and calls (software mode)"
            )
        }
        audioCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Шумоподавление", "Noise suppression"),
                subtitle = nsSubtitle,
                checked = nsEnabled,
                showDivider = nsEnabled
            ) { on ->
                BalgramConfig.setNoiseSuppressionEnabled(on)
                rebuildUi(context)
            }
        )

        if (nsEnabled) {
            val activeLevel = BalgramConfig.getNoiseSuppressionLevel()
            val levelWrap = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(
                    AndroidUtilities.dp(BalgramSettingsUi.HORIZONTAL_PAD_DP),
                    AndroidUtilities.dp(12f),
                    AndroidUtilities.dp(BalgramSettingsUi.HORIZONTAL_PAD_DP),
                    AndroidUtilities.dp(14f)
                )
            }
            val headerRow = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            headerRow.addView(TextView(context).apply {
                text = BalgramLocale.tr("Мощность шумоподавления", "Suppression strength")
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15.5f)
                setTextColor(textPrimary)
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            headerRow.addView(TextView(context).apply {
                text = "${activeLevel.title} · ${activeLevel.strengthPercent}%"
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f)
                typeface = AndroidUtilities.bold()
                setTextColor(accent)
            })
            levelWrap.addView(headerRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

            val chipsRow = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val levels = NoiseSuppressionLevel.values()
            levels.forEachIndexed { idx, level ->
                val shortLabel = when (level) {
                    NoiseSuppressionLevel.MAX -> BalgramLocale.tr("Макс.", "Max")
                    else -> level.title
                }
                chipsRow.addView(
                    BalgramSettingsUi.createQuickChip(
                        context = context,
                        label = shortLabel,
                        active = level == activeLevel,
                        activeAccent = accent
                    ) {
                        BalgramConfig.setNoiseSuppressionLevel(level)
                        rebuildUi(context)
                    },
                    LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                        if (idx > 0) leftMargin = AndroidUtilities.dp(6f)
                    }
                )
            }
            levelWrap.addView(chipsRow, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = AndroidUtilities.dp(10f) })

            levelWrap.addView(TextView(context).apply {
                text = activeLevel.subtitle
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
                setTextColor(textSecondary)
                setLineSpacing(AndroidUtilities.dpf2(1.5f), 1.0f)
            }, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = AndroidUtilities.dp(8f) })

            BalgramSettingsUi.markSegmentRow(levelWrap)
            audioCard.addView(levelWrap, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        }
        BalgramSettingsUi.addCardWithEdges(container, audioCard)

        // 4. Вспышка для кружков
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Вспышка для кружков", "Round video flash")))
        val flashCard = BalgramSettingsUi.createCard(context)
        val flashEnabled = BalgramConfig.isRoundVideoFlashEnabled()
        val activeFlashColor = BalgramConfig.getRoundVideoFlashColor()

        flashCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Вспышка экрана", "Screen flash"),
                subtitle = BalgramLocale.tr(
                    "Цветная подсветка при записи кружков на фронтальную камеру",
                    "Bright colored screen fill while recording video notes"
                ),
                checked = flashEnabled,
                showDivider = flashEnabled
            ) { on ->
                BalgramConfig.setRoundVideoFlashEnabled(on)
                rebuildUi(context)
            }
        )

        if (flashEnabled) {
            val useCustom = BalgramConfig.isRoundVideoFlashUseCustom()
            val effectiveFill = RoundVideoScreenFlashHelper.resolveEffectiveColor()
            val activeLabel = if (useCustom) {
                String.format(Locale.US, "#%06X", effectiveFill and 0xFFFFFF)
            } else {
                activeFlashColor.title
            }
            val previewWrap = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(
                    AndroidUtilities.dp(BalgramSettingsUi.HORIZONTAL_PAD_DP),
                    AndroidUtilities.dp(12f),
                    AndroidUtilities.dp(BalgramSettingsUi.HORIZONTAL_PAD_DP),
                    AndroidUtilities.dp(4f)
                )
            }
            val colorHeader = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            colorHeader.addView(TextView(context).apply {
                text = BalgramLocale.tr("Цвет вспышки", "Flash color")
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15.5f)
                setTextColor(textPrimary)
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            colorHeader.addView(TextView(context).apply {
                text = activeLabel
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f)
                typeface = AndroidUtilities.bold()
                setTextColor(accent)
            })
            previewWrap.addView(colorHeader, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

            val previewBar = View(context).apply {
                val stroke = PureThemePalette.withAlpha(textPrimary, if (BalgramSettingsUi.isDark()) 0x2E else 0x1F)
                background = PureDrawableFactory.createStrokeRoundedRect(effectiveFill, stroke, 1f, 12f)
            }
            previewWrap.addView(previewBar, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                AndroidUtilities.dp(24f)
            ).apply { topMargin = AndroidUtilities.dp(10f) })
            BalgramSettingsUi.markSegmentRow(previewWrap)
            flashCard.addView(previewWrap, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

            val swatchScroll = HorizontalScrollView(context).apply {
                isHorizontalScrollBarEnabled = false
                clipToPadding = false
                setPadding(AndroidUtilities.dp(12f), AndroidUtilities.dp(8f), AndroidUtilities.dp(12f), AndroidUtilities.dp(14f))
            }
            val swatchRow = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            for (preset in RoundVideoFlashColor.values()) {
                swatchRow.addView(createFlashColorSwatch(context, preset, !useCustom && preset == activeFlashColor))
            }
            swatchRow.addView(
                createCustomFlashColorSwatch(
                    context = context,
                    customColor = BalgramConfig.getRoundVideoFlashCustomColor(),
                    selected = useCustom
                )
            )
            swatchScroll.addView(swatchRow, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            BalgramSettingsUi.markSegmentRow(swatchScroll)
            flashCard.addView(swatchScroll, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        }
        BalgramSettingsUi.addCardWithEdges(container, flashCard)

        // 5. Камера
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Камера", "Camera")))
        val cameraCard = BalgramSettingsUi.createCard(context)
        cameraCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Использовать CameraX", "Use CameraX"),
                subtitle = BalgramLocale.tr("Улучшенный движок камеры", "Improved camera engine"),
                checked = BalgramConfig.isUseCameraX(),
                showDivider = true
            ) { BalgramConfig.setUseCameraX(it) }
        )
        cameraCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Камера кружков", "Video note camera"),
                value = BalgramConfig.getVideoMsgCamera().title,
                valueColor = accent,
                showDivider = true
            ) { showVideoMsgCameraDialog(context) }
        )
        cameraCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Основная камера для кружков", "Rear camera by default"),
                subtitle = BalgramLocale.tr(
                    "Открывать кружки сразу на заднюю камеру",
                    "Start round videos on the rear camera"
                ),
                checked = BalgramConfig.isRoundVideoRearDefault(),
                showDivider = true
            ) { BalgramConfig.setRoundVideoRearDefault(it) }
        )
        cameraCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Помнить камеру", "Remember last camera"),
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

    private fun createFlashColorSwatch(
        context: Context,
        preset: RoundVideoFlashColor,
        selected: Boolean
    ): LinearLayout {
        val textPrimary = BalgramSettingsUi.textPrimary()
        val textSecondary = BalgramSettingsUi.textSecondary()
        val accent = BalgramSettingsUi.accentColor()
        val fillColor = RoundVideoScreenFlashHelper.resolveColor(preset)
        val wrap = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(AndroidUtilities.dp(6f), AndroidUtilities.dp(4f), AndroidUtilities.dp(6f), AndroidUtilities.dp(4f))
            background = BalgramSettingsUi.createRowRipple()
            setOnClickListener {
                BalgramConfig.setRoundVideoFlashColor(preset)
                rebuildUi(context)
            }
        }

        val ring = FrameLayout(context).apply {
            val ringStroke = if (selected) accent else Color.TRANSPARENT
            background = PureDrawableFactory.createStrokeRoundedRect(Color.TRANSPARENT, ringStroke, if (selected) 2f else 0f, 19f)
            setPadding(AndroidUtilities.dp(3f), AndroidUtilities.dp(3f), AndroidUtilities.dp(3f), AndroidUtilities.dp(3f))
        }
        val dotStroke = PureThemePalette.withAlpha(textPrimary, if (BalgramSettingsUi.isDark()) 0x33 else 0x24)
        val dot = object : View(context) {
            private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = fillColor
            }
            private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = AndroidUtilities.dpf2(1f)
                color = dotStroke
            }
            override fun onDraw(canvas: Canvas) {
                val r = (Math.min(width, height) * 0.5f) - strokePaint.strokeWidth * 0.5f
                canvas.drawCircle(width * 0.5f, height * 0.5f, r, fillPaint)
                canvas.drawCircle(width * 0.5f, height * 0.5f, r, strokePaint)
            }
        }
        ring.addView(dot, LayoutHelper.createFrame(30, 30, Gravity.CENTER))
        if (selected) {
            ring.addView(TextView(context).apply {
                text = "✓"
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
                typeface = AndroidUtilities.bold()
                setTextColor(PureThemePalette.contrastOnColor(fillColor))
                gravity = Gravity.CENTER
            }, LayoutHelper.createFrame(30, 30, Gravity.CENTER))
        }
        wrap.addView(ring, LinearLayout.LayoutParams(AndroidUtilities.dp(38f), AndroidUtilities.dp(38f)))

        val label = TextView(context).apply {
            text = preset.title
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 10.5f)
            setTextColor(if (selected) accent else textSecondary)
            typeface = if (selected) AndroidUtilities.bold() else Typeface.DEFAULT
            maxLines = 1
            gravity = Gravity.CENTER
        }
        wrap.addView(
            label,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = AndroidUtilities.dp(4f)
            }
        )
        return wrap
    }

    private fun createCustomFlashColorSwatch(
        context: Context,
        customColor: Int,
        selected: Boolean
    ): LinearLayout {
        val textPrimary = BalgramSettingsUi.textPrimary()
        val textSecondary = BalgramSettingsUi.textSecondary()
        val accent = BalgramSettingsUi.accentColor()
        val fillColor = customColor or 0xFF000000.toInt()
        val wrap = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(AndroidUtilities.dp(6f), AndroidUtilities.dp(4f), AndroidUtilities.dp(6f), AndroidUtilities.dp(4f))
            background = BalgramSettingsUi.createRowRipple()
            setOnClickListener {
                showCustomFlashColorDialog(context)
            }
        }

        val ring = FrameLayout(context).apply {
            val ringStroke = if (selected) accent else Color.TRANSPARENT
            background = PureDrawableFactory.createStrokeRoundedRect(Color.TRANSPARENT, ringStroke, if (selected) 2f else 0f, 19f)
            setPadding(AndroidUtilities.dp(3f), AndroidUtilities.dp(3f), AndroidUtilities.dp(3f), AndroidUtilities.dp(3f))
        }
        val dotStroke = PureThemePalette.withAlpha(textPrimary, if (BalgramSettingsUi.isDark()) 0x33 else 0x24)
        val dot = object : View(context) {
            private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = fillColor
            }
            private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = AndroidUtilities.dpf2(1f)
                color = dotStroke
            }
            override fun onDraw(canvas: Canvas) {
                val r = (Math.min(width, height) * 0.5f) - strokePaint.strokeWidth * 0.5f
                canvas.drawCircle(width * 0.5f, height * 0.5f, r, fillPaint)
                canvas.drawCircle(width * 0.5f, height * 0.5f, r, strokePaint)
            }
        }
        ring.addView(dot, LayoutHelper.createFrame(30, 30, Gravity.CENTER))
        ring.addView(TextView(context).apply {
            text = if (selected) "✓" else "+"
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, if (selected) 13f else 16f)
            typeface = AndroidUtilities.bold()
            setTextColor(PureThemePalette.contrastOnColor(fillColor))
            gravity = Gravity.CENTER
        }, LayoutHelper.createFrame(30, 30, Gravity.CENTER))
        wrap.addView(ring, LinearLayout.LayoutParams(AndroidUtilities.dp(38f), AndroidUtilities.dp(38f)))

        val label = TextView(context).apply {
            text = BalgramLocale.tr("Свой", "Custom")
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 10.5f)
            setTextColor(if (selected) accent else textSecondary)
            typeface = if (selected) AndroidUtilities.bold() else Typeface.DEFAULT
            maxLines = 1
            gravity = Gravity.CENTER
        }
        wrap.addView(
            label,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = AndroidUtilities.dp(4f)
            }
        )
        return wrap
    }

    private fun showCustomFlashColorDialog(context: Context) {
        PureColorPickerDialog.show(
            context = context,
            initialColor = BalgramConfig.getRoundVideoFlashEffectiveColor(),
            title = BalgramLocale.tr("Свой цвет вспышки", "Custom flash color")
        ) { chosen ->
            BalgramConfig.setRoundVideoFlashCustomColor(chosen)
            rebuildUi(context)
        }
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
