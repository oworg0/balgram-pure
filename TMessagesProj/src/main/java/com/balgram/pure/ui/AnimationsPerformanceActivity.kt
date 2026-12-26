package com.balgram.pure.ui

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.config.BalgramConfig.ScreenTransitionType
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.ui.common.BalgramSettingsUi
import com.balgram.pure.ui.theme.PureGraphicsHelper
import com.balgram.pure.ui.theme.PureThemePalette
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.R
import org.telegram.messenger.SharedConfig
import org.telegram.tgnet.ConnectionsManager
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.Components.LayoutHelper

/**
 * "Анимации и производительность" settings screen:
 * Keeps ONLY unique balGram Pure controls (Telegram's systemic Power Saving handles
 * sticker/emoji/particle/background/autoplay toggles):
 * - Класс устройства (Авто / LOW / AVERAGE / HIGH)
 * - Тип переходов экранов (6 режимов)
 * - Скорость анимаций
 * - Пружинная физика
 * - Скругление секций (exclusive location)
 * - Отключение размытия (Blur)
 */
class AnimationsPerformanceActivity : BaseFragment() {

    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null
    private var sectionRadiusValueText: TextView? = null
    private var transitionsExpanded = false
    private var lastNonZeroSpeed = 100

    override fun onResume() {
        super.onResume()
        actionBar?.setTitle(BalgramLocale.tr("Анимации и производительность", "Animations & Performance"))
        parentActivity?.let { rebuildUi(it) }
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle(BalgramLocale.tr("Анимации и производительность", "Animations & Performance"))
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

    private fun perfBadgeColor(perfClass: Int): Int = when (perfClass) {
        SharedConfig.PERFORMANCE_CLASS_HIGH -> BalgramSettingsUi.successColor()
        SharedConfig.PERFORMANCE_CLASS_AVERAGE -> BalgramSettingsUi.warningColor()
        else -> BalgramSettingsUi.dangerColor()
    }

    private fun readHardwareSummary(context: Context): String {
        val cores = ConnectionsManager.CPU_COUNT
        val ramGb = try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val info = ActivityManager.MemoryInfo()
            am?.getMemoryInfo(info)
            if (info.totalMem > 0) BalgramLocale.trFmt("%.1f ГБ ОЗУ", "%.1f GB RAM", info.totalMem / (1024.0 * 1024.0 * 1024.0)) else null
        } catch (_: Throwable) {
            null
        }
        return listOfNotNull(BalgramLocale.tr("$cores ядер", "$cores cores"), ramGb, "Android ${Build.VERSION.RELEASE}").joinToString(" · ")
    }

    private fun rebuildUi(context: Context) {
        val container = contentLayout ?: return
        container.removeAllViews()
        actionBar?.setTitle(BalgramLocale.tr("Анимации и производительность", "Animations & Performance"))
        BalgramSettingsUi.refreshScaffold(rootScroll, actionBar)

        val accent = BalgramSettingsUi.accentColor()
        val autoClass = PureGraphicsHelper.getAutoDetectedPerfClass()
        val manualOverride = BalgramConfig.getPerfClassOverride()
        val activeClass = SharedConfig.getDevicePerformanceClass()
        val badgeColor = perfBadgeColor(activeClass)

        // Device summary card
        val heroCard = BalgramSettingsUi.createCard(context).apply {
            setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(14f), AndroidUtilities.dp(16f), AndroidUtilities.dp(14f))
        }
        val titleRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        titleRow.addView(TextView(context).apply {
            text = BalgramLocale.tr("Класс устройства", "Device class")
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16.5f)
            typeface = AndroidUtilities.bold()
            setTextColor(BalgramSettingsUi.textPrimary())
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        titleRow.addView(
            BalgramSettingsUi.createTag(
                context,
                PureGraphicsHelper.perfClassShortCode(activeClass),
                PureThemePalette.withAlpha(badgeColor, if (BalgramSettingsUi.isDark()) 0x2E else 0x1A),
                badgeColor
            )
        )
        heroCard.addView(titleRow)
        heroCard.addView(TextView(context).apply {
            text = BalgramLocale.tr(
                "Авто: ${PureGraphicsHelper.perfClassTitle(autoClass)} · ${readHardwareSummary(context)}",
                "Auto: ${PureGraphicsHelper.perfClassTitle(autoClass)} · ${readHardwareSummary(context)}"
            )
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, BalgramSettingsUi.ROW_SUBTITLE_SP)
            setTextColor(BalgramSettingsUi.textSecondary())
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = AndroidUtilities.dp(4f)
        })
        BalgramSettingsUi.addCardWithEdges(container, heroCard, topDp = 8f, bottomDp = 2f)

        // 1. Анимации (only unique balGram controls; locks dependent controls when OFF)
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Анимации", "Animations")))
        val animCard = BalgramSettingsUi.createCard(context)

        val currentSpeed = BalgramConfig.getAnimSpeedPercent()
        if (currentSpeed > 0) lastNonZeroSpeed = currentSpeed
        val animEnabled = currentSpeed != 0

        lateinit var animDependents: LinearLayout
        animCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Анимации", "Animations"),
                subtitle = BalgramLocale.tr(
                    "Скорость, физика и переходы экранов",
                    "Speed, physics, and screen transitions"
                ),
                checked = animEnabled,
                showDivider = true
            ) { on ->
                if (!on) {
                    val cur = BalgramConfig.getAnimSpeedPercent()
                    if (cur > 0) lastNonZeroSpeed = cur
                    BalgramConfig.setAnimSpeedPercent(0)
                } else {
                    BalgramConfig.setAnimSpeedPercent(lastNonZeroSpeed.takeIf { it > 0 } ?: 100)
                }
                PureGraphicsHelper.applyPerformanceAndGraphicsSettings(context, syncLiteMode = false)
                BalgramSettingsUi.setSectionEnabled(animDependents, on)
            }
        )

        animDependents = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }

        val speedSection = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(11f), AndroidUtilities.dp(16f), AndroidUtilities.dp(12f))
        }
        speedSection.addView(
            BalgramSettingsUi.createBodyText(
                context,
                BalgramLocale.tr("Скорость анимаций", "Animation speed"),
                14f,
                BalgramSettingsUi.textSecondary()
            )
        )
        val chipsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val activeChipSpeed = if (currentSpeed > 0) currentSpeed else lastNonZeroSpeed
        listOf(50 to "0.5×", 100 to "1.0×", 150 to "1.5×").forEachIndexed { idx, (pct, label) ->
            chipsRow.addView(
                BalgramSettingsUi.createQuickChip(
                    context = context,
                    label = label,
                    active = activeChipSpeed == pct,
                    activeAccent = accent
                ) {
                    lastNonZeroSpeed = pct
                    BalgramConfig.setAnimSpeedPercent(pct)
                    PureGraphicsHelper.applyPerformanceAndGraphicsSettings(context, syncLiteMode = false)
                    rebuildUi(context)
                },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    if (idx > 0) leftMargin = AndroidUtilities.dp(8f)
                }
            )
        }
        speedSection.addView(chipsRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0f, 8f, 0f, 0f))
        animDependents.addView(speedSection)
        animDependents.addView(BalgramSettingsUi.createDivider(context, 16f))

        // Spring physics toggle
        animDependents.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Пружинная физика", "Spring physics"),
                subtitle = BalgramLocale.tr(
                    "SpringForce / Overshoot для панелей, переходов и прокрутки",
                    "SpringForce / Overshoot for panels, transitions, and scrolling"
                ),
                checked = BalgramConfig.isAnimSpringPhysics(),
                showDivider = true
            ) { on ->
                BalgramConfig.setAnimSpringPhysics(on)
                PureGraphicsHelper.applyPerformanceAndGraphicsSettings(context, syncLiteMode = false)
            }
        )

        // Screen transition type selector (6 modes)
        val curTransition = BalgramConfig.getAnimTransitionType()
        val (transitionGroup, _) = BalgramSettingsUi.createCollapsibleRow(
            context = context,
            title = BalgramLocale.tr("Тип переходов экранов", "Screen transition type"),
            subtitle = curTransition.title,
            expandedInitial = transitionsExpanded,
            showDivider = false,
            onToggle = { transitionsExpanded = it }
        ) { body ->
            ScreenTransitionType.values().forEachIndexed { idx, mode ->
                body.addView(
                    BalgramSettingsUi.createRadioRow(
                        context = context,
                        title = mode.title,
                        subtitle = mode.subtitle,
                        selected = mode == curTransition,
                        accent = accent,
                        showDivider = idx < ScreenTransitionType.values().lastIndex
                    ) {
                        if (BalgramConfig.getAnimTransitionType() != mode) {
                            BalgramConfig.setAnimTransitionType(mode)
                            PureGraphicsHelper.applyPerformanceAndGraphicsSettings(context, syncLiteMode = false)
                            rebuildUi(context)
                        }
                    }
                )
            }
        }
        animDependents.addView(transitionGroup)
        BalgramSettingsUi.setSectionEnabled(animDependents, animEnabled)
        animCard.addView(animDependents)
        BalgramSettingsUi.addCardWithEdges(container, animCard)

        // 2. Графика (exclusive section corner radius & blur toggle)
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Графика", "Graphics")))
        val gfxCard = BalgramSettingsUi.createCard(context)

        gfxCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Отключение размытия (Blur)", "Disable blur"),
                subtitle = BalgramLocale.tr(
                    "Отключает эффект стекла и блюр на Android 12+",
                    "Disables glass effects and blur on Android 12+"
                ),
                checked = !BalgramConfig.isAnimUiBlur(),
                showDivider = true
            ) { disableBlur ->
                BalgramConfig.setAnimUiBlur(!disableBlur)
                PureGraphicsHelper.applyPerformanceAndGraphicsSettings(context, syncLiteMode = false)
            }
        )

        val secRadiusDp = BalgramConfig.getSectionCornerRadiusDp()
        val (secRadiusRow, secRadiusVal) = BalgramSettingsUi.createSliderRow(
            context = context,
            title = BalgramLocale.tr("Скругление секций", "Section corner radius"),
            valueText = "$secRadiusDp dp",
            min = 0,
            max = 28,
            current = secRadiusDp,
            accent = accent,
            onStopTracking = { PureGraphicsHelper.notifyUiReload(false) }
        ) { v ->
            sectionRadiusValueText?.text = "$v dp"
            BalgramConfig.setSectionCornerRadiusDp(v)
        }
        sectionRadiusValueText = secRadiusVal
        gfxCard.addView(secRadiusRow)
        BalgramSettingsUi.addCardWithEdges(container, gfxCard)

        container.addView(
            BalgramSettingsUi.createHintText(
                context,
                BalgramLocale.tr(
                    "Анимация стикеров, эмодзи, частиц и автозапуск видео/GIF настраиваются в системном разделе «Энергосбережение».",
                    "Sticker, emoji, particle animations and video/GIF autoplay are configured in system Power Saving."
                ),
                topDp = 6f,
                bottomDp = 2f
            )
        )

        // 3. Класс производительности
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Производительность", "Performance")))
        val perfCard = BalgramSettingsUi.createCard(context)
        val perfOptions = listOf(
            Triple(
                BalgramConfig.PERF_CLASS_AUTO,
                BalgramLocale.tr("Авто", "Auto"),
                BalgramLocale.tr(
                    "Сейчас: ${PureGraphicsHelper.perfClassShortCode(autoClass)}",
                    "Current: ${PureGraphicsHelper.perfClassShortCode(autoClass)}"
                )
            ),
            Triple(SharedConfig.PERFORMANCE_CLASS_LOW, BalgramLocale.tr("Низкий", "Low"), "LOW"),
            Triple(SharedConfig.PERFORMANCE_CLASS_AVERAGE, BalgramLocale.tr("Средний", "Average"), "AVERAGE"),
            Triple(SharedConfig.PERFORMANCE_CLASS_HIGH, BalgramLocale.tr("Высокий", "High"), "HIGH")
        )
        perfOptions.forEachIndexed { idx, (value, title, subtitle) ->
            perfCard.addView(
                BalgramSettingsUi.createRadioRow(
                    context = context,
                    title = title,
                    subtitle = subtitle,
                    selected = manualOverride == value,
                    accent = accent,
                    showDivider = idx < perfOptions.lastIndex
                ) {
                    if (BalgramConfig.getPerfClassOverride() != value) {
                        BalgramConfig.setPerfClassOverride(value)
                        PureGraphicsHelper.applyPerformanceAndGraphicsSettings(context, syncLiteMode = true)
                        Toast.makeText(context, BalgramLocale.tr("Класс: $title", "Class: $title"), Toast.LENGTH_SHORT).show()
                        rebuildUi(context)
                    }
                }
            )
        }
        BalgramSettingsUi.addCardWithEdges(container, perfCard)

        // Apply button
        val m = BalgramSettingsUi.sideMarginPx()
        val syncBtn = BalgramSettingsUi.createPrimaryButton(
            context = context,
            label = BalgramLocale.tr("Применить графику", "Apply graphics"),
            bgColor = accent,
            fgColor = BalgramSettingsUi.onAccentColor(accent)
        ) {
            PureGraphicsHelper.applyPerformanceAndGraphicsSettings(context, syncLiteMode = true)
            Toast.makeText(
                context,
                BalgramLocale.tr("Настройки графики применены", "Graphics settings applied"),
                Toast.LENGTH_SHORT
            ).show()
            rebuildUi(context)
        }
        container.addView(syncBtn, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            setMargins(m, AndroidUtilities.dp(18f), m, AndroidUtilities.dp(6f))
        })

        container.addView(
            BalgramSettingsUi.createHintText(
                context,
                BalgramLocale.tr(
                    "Часть параметров применится после перезапуска.",
                    "Some settings apply after restart."
                )
            )
        )
    }
}
