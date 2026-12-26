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
 * "Графика и производительность" settings screen:
 * - Expandable "Анимации" switch row (locks sub-toggles and speed chips when OFF)
 * - Graphics (blur & corner radius)
 * - Device performance class synced with SharedConfig & LiteMode
 */
class AnimationsPerformanceActivity : BaseFragment() {

    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null
    private var sectionRadiusValueText: TextView? = null
    private var animsExpanded = false
    private var transitionsExpanded = false
    private var effectsExpanded = false
    private var lastNonZeroSpeed = 100

    private fun countDisabledEffects(): Int {
        var c = 0
        if (!BalgramConfig.isAnimUiBlur()) c++
        if (BalgramConfig.isEffectDisableMsgReactions()) c++
        if (BalgramConfig.isEffectDisableParticles()) c++
        if (BalgramConfig.isEffectDisableAnimatedBg()) c++
        if (BalgramConfig.isEffectDisableParallax()) c++
        return c
    }

    private fun countAnimSubToggles(): Int {
        var c = 0
        if (BalgramConfig.isAnimScreenTransitions()) c++
        if (BalgramConfig.isAnimMessageAppear()) c++
        if (BalgramConfig.isAnimAutoplayMedia()) c++
        if (BalgramConfig.isAnimSpringScroll()) c++
        return c
    }

    override fun onResume() {
        super.onResume()
        parentActivity?.let { rebuildUi(it) }
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle("Графика и производительность")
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
            if (info.totalMem > 0) String.format("%.1f ГБ ОЗУ", info.totalMem / (1024.0 * 1024.0 * 1024.0)) else null
        } catch (_: Throwable) {
            null
        }
        return listOfNotNull("$cores ядер", ramGb, "Android ${Build.VERSION.RELEASE}").joinToString(" · ")
    }

    private fun rebuildUi(context: Context) {
        val container = contentLayout ?: return
        container.removeAllViews()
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
            text = "Класс устройства"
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
            text = "Авто: ${PureGraphicsHelper.perfClassTitle(autoClass)} · ${readHardwareSummary(context)}"
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, BalgramSettingsUi.ROW_SUBTITLE_SP)
            setTextColor(BalgramSettingsUi.textSecondary())
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = AndroidUtilities.dp(4f)
        })
        BalgramSettingsUi.addCardWithEdges(container, heroCard, topDp = 8f, bottomDp = 2f)

        // 1. Анимации (accordion + locked speed chips)
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Анимации"))
        val animCard = BalgramSettingsUi.createCard(context)

        val currentSpeed = BalgramConfig.getAnimSpeedPercent()
        if (currentSpeed > 0) lastNonZeroSpeed = currentSpeed
        val animEnabled = currentSpeed != 0

        lateinit var speedSection: LinearLayout
        var animRowRef: BalgramSettingsUi.ExpandableSwitchRow? = null
        val animRow = BalgramSettingsUi.createExpandableSwitchRow(
            context = context,
            title = "Анимации",
            counterText = "${countAnimSubToggles()}/4",
            checked = animEnabled,
            expandedInitial = animsExpanded,
            showDivider = true,
            onExpandedChanged = { animsExpanded = it },
            onCheckedChanged = { on ->
                if (!on) {
                    val cur = BalgramConfig.getAnimSpeedPercent()
                    if (cur > 0) lastNonZeroSpeed = cur
                    BalgramConfig.setAnimSpeedPercent(0)
                } else {
                    BalgramConfig.setAnimSpeedPercent(lastNonZeroSpeed.takeIf { it > 0 } ?: 100)
                }
                PureGraphicsHelper.applyPerformanceAndGraphicsSettings(context, syncLiteMode = false)
                BalgramSettingsUi.setSectionEnabled(speedSection, on)
            }
        ) { body ->
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Переходы экранов",
                    checked = BalgramConfig.isAnimScreenTransitions(),
                    showDivider = true
                ) {
                    BalgramConfig.setAnimScreenTransitions(it)
                    animRowRef?.updateCounter("${countAnimSubToggles()}/4")
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Появление сообщений",
                    checked = BalgramConfig.isAnimMessageAppear(),
                    showDivider = true
                ) {
                    BalgramConfig.setAnimMessageAppear(it)
                    animRowRef?.updateCounter("${countAnimSubToggles()}/4")
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Автовоспроизведение медиа",
                    subtitle = "Стикеры и эмодзи",
                    checked = BalgramConfig.isAnimAutoplayMedia(),
                    showDivider = true
                ) {
                    BalgramConfig.setAnimAutoplayMedia(it)
                    PureGraphicsHelper.applyPerformanceAndGraphicsSettings(context, syncLiteMode = false)
                    animRowRef?.updateCounter("${countAnimSubToggles()}/4")
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Пружинная прокрутка",
                    checked = BalgramConfig.isAnimSpringScroll(),
                    showDivider = false
                ) {
                    BalgramConfig.setAnimSpringScroll(it)
                    animRowRef?.updateCounter("${countAnimSubToggles()}/4")
                }
            )
        }
        animRowRef = animRow
        animCard.addView(animRow.root)

        speedSection = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(11f), AndroidUtilities.dp(16f), AndroidUtilities.dp(12f))
        }
        speedSection.addView(BalgramSettingsUi.createBodyText(context, "Скорость", 14f, BalgramSettingsUi.textSecondary()))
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
        BalgramSettingsUi.setSectionEnabled(speedSection, animEnabled)
        animCard.addView(speedSection)
        animCard.addView(BalgramSettingsUi.createDivider(context, 16f))

        // Spring physics toggle
        val springRow = BalgramSettingsUi.createSwitchRow(
            context = context,
            title = "Пружинная физика",
            subtitle = "SpringForce / Overshoot для панелей, переходов и прокрутки",
            checked = BalgramConfig.isAnimSpringPhysics(),
            showDivider = true
        ) { on ->
            BalgramConfig.setAnimSpringPhysics(on)
            PureGraphicsHelper.applyPerformanceAndGraphicsSettings(context, syncLiteMode = false)
        }
        BalgramSettingsUi.setSectionEnabled(springRow, animEnabled)
        animCard.addView(springRow)

        // Screen transition type selector (6 modes)
        val curTransition = BalgramConfig.getAnimTransitionType()
        val (transitionGroup, _) = BalgramSettingsUi.createCollapsibleRow(
            context = context,
            title = "Тип переходов экранов",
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
        BalgramSettingsUi.setSectionEnabled(transitionGroup, animEnabled)
        animCard.addView(transitionGroup)
        BalgramSettingsUi.addCardWithEdges(container, animCard)

        // 2. Эффекты (accordion with toggles to disable visual effects)
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Эффекты"))
        val effectsCard = BalgramSettingsUi.createCard(context)
        var effectsCounterRef: TextView? = null
        val (effectsGroup, effectsCounterTv) = BalgramSettingsUi.createCollapsibleRow(
            context = context,
            title = "Отключение визуальных эффектов",
            counterText = "${countDisabledEffects()}/5",
            subtitle = "Снижает нагрузку на GPU и батарею",
            expandedInitial = effectsExpanded,
            showDivider = false,
            onToggle = { effectsExpanded = it }
        ) { body ->
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Отключить размытие (blur)",
                    subtitle = "Эффект стекла и блюр на Android 12+",
                    checked = !BalgramConfig.isAnimUiBlur(),
                    showDivider = true
                ) { disableBlur ->
                    BalgramConfig.setAnimUiBlur(!disableBlur)
                    PureGraphicsHelper.applyPerformanceAndGraphicsSettings(context, syncLiteMode = false)
                    effectsCounterRef?.text = "${countDisabledEffects()}/5"
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Отключить эффекты сообщений и реакций",
                    subtitle = "Анимации реакций и эмодзи в чате",
                    checked = BalgramConfig.isEffectDisableMsgReactions(),
                    showDivider = true
                ) { on ->
                    BalgramConfig.setEffectDisableMsgReactions(on)
                    PureGraphicsHelper.applyPerformanceAndGraphicsSettings(context, syncLiteMode = false)
                    effectsCounterRef?.text = "${countDisabledEffects()}/5"
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Отключить частицы",
                    subtitle = "Спойлеры и эффект удаления сообщений",
                    checked = BalgramConfig.isEffectDisableParticles(),
                    showDivider = true
                ) { on ->
                    BalgramConfig.setEffectDisableParticles(on)
                    PureGraphicsHelper.applyPerformanceAndGraphicsSettings(context, syncLiteMode = false)
                    effectsCounterRef?.text = "${countDisabledEffects()}/5"
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Отключить анимированные фоны чатов",
                    subtitle = "Статичная отрисовка обоев и градиентов",
                    checked = BalgramConfig.isEffectDisableAnimatedBg(),
                    showDivider = true
                ) { on ->
                    BalgramConfig.setEffectDisableAnimatedBg(on)
                    PureGraphicsHelper.applyPerformanceAndGraphicsSettings(context, syncLiteMode = false)
                    effectsCounterRef?.text = "${countDisabledEffects()}/5"
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Отключить параллакс обоев",
                    subtitle = "Без реакции фона на наклон устройства",
                    checked = BalgramConfig.isEffectDisableParallax(),
                    showDivider = false
                ) { on ->
                    BalgramConfig.setEffectDisableParallax(on)
                    PureGraphicsHelper.applyPerformanceAndGraphicsSettings(context, syncLiteMode = false)
                    effectsCounterRef?.text = "${countDisabledEffects()}/5"
                }
            )
        }
        effectsCounterRef = effectsCounterTv
        effectsCard.addView(effectsGroup)
        BalgramSettingsUi.addCardWithEdges(container, effectsCard)

        // 3. Графика
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Графика"))
        val gfxCard = BalgramSettingsUi.createCard(context)

        val secRadiusDp = BalgramConfig.getSectionCornerRadiusDp()
        val (secRadiusRow, secRadiusVal) = BalgramSettingsUi.createSliderRow(
            context = context,
            title = "Скругление секций",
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
        gfxCard.addView(BalgramSettingsUi.createDivider(context, 16f))

        gfxCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Единое скругление",
                checked = BalgramConfig.isUnifiedCornerRadius(),
                showDivider = false
            ) { BalgramConfig.setUnifiedCornerRadius(it) }
        )
        BalgramSettingsUi.addCardWithEdges(container, gfxCard)

        // 3. Класс производительности
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Производительность"))
        val perfCard = BalgramSettingsUi.createCard(context)
        val perfOptions = listOf(
            Triple(BalgramConfig.PERF_CLASS_AUTO, "Авто", "Сейчас: ${PureGraphicsHelper.perfClassShortCode(autoClass)}"),
            Triple(SharedConfig.PERFORMANCE_CLASS_LOW, "Низкий", "LOW"),
            Triple(SharedConfig.PERFORMANCE_CLASS_AVERAGE, "Средний", "AVERAGE"),
            Triple(SharedConfig.PERFORMANCE_CLASS_HIGH, "Высокий", "HIGH")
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
                        Toast.makeText(context, "Класс: $title", Toast.LENGTH_SHORT).show()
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
            label = "Применить графику",
            bgColor = accent,
            fgColor = BalgramSettingsUi.onAccentColor(accent)
        ) {
            PureGraphicsHelper.applyPerformanceAndGraphicsSettings(context, syncLiteMode = true)
            Toast.makeText(context, "Настройки графики применены", Toast.LENGTH_SHORT).show()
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
                "Часть параметров применится после перезапуска."
            )
        )
    }
}
