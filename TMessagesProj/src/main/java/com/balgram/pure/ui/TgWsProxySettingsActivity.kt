package com.balgram.pure.ui

import android.content.Context
import android.graphics.Typeface
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.network.TgWsProxyDiagnostics
import com.balgram.pure.network.TgWsProxyEngine
import com.balgram.pure.network.TgWsProxyLogger
import com.balgram.pure.network.TgWsProxyManager
import com.balgram.pure.network.TgWsProxyNetworkMonitor
import com.balgram.pure.network.TgWsProxyRoutes
import com.balgram.pure.ui.common.BalgramSettingsUi
import com.balgram.pure.ui.theme.PureDrawableFactory
import com.balgram.pure.ui.theme.PureThemePalette
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.EditTextBoldCursor
import org.telegram.ui.Components.LayoutHelper
import org.telegram.ui.ProxyListActivity

/**
 * "Обход блокировок" settings screen (built-in proxy).
 * Zero icons inside sub-screen controls, uniform 16dp alignment, clean status hero card.
 */
class TgWsProxySettingsActivity : BaseFragment(), TgWsProxyManager.StatusListener {

    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null
    private var connExpanded = false
    private var routesExpanded = false
    private var cfExpanded = false
    private var autoDisableExpanded = false
    private var diagExpanded = false
    private var lastPingText: String? = null
    private var isPinging = false

    override fun onFragmentCreate(): Boolean {
        TgWsProxyManager.addStatusListener(this)
        return super.onFragmentCreate()
    }

    override fun onFragmentDestroy() {
        TgWsProxyManager.removeStatusListener(this)
        super.onFragmentDestroy()
    }

    override fun onResume() {
        super.onResume()
        parentActivity?.let { rebuildUi(it) }
    }

    override fun onStatusChanged() {
        val ctx = parentActivity ?: return
        AndroidUtilities.runOnUIThread {
            if (parentActivity != null) rebuildUi(ctx)
        }
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle("Обход блокировок")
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

    private fun resolveStateInfo(): Triple<String, String, Int> {
        val enabled = BalgramConfig.isTgWsEnabled()
        val snap = TgWsProxyEngine.getSnapshot()
        val pause = TgWsProxyManager.getPauseReason()
        val ipPort = "${snap.boundIp.ifEmpty { BalgramConfig.getTgWsLocalIp() }}:${if (snap.boundPort > 0) snap.boundPort else BalgramConfig.getTgWsLocalPort()}"

        if (!enabled) {
            return Triple("Отключён", "Локальный адрес: $ipPort", BalgramSettingsUi.neutralDotColor())
        }
        return when (pause) {
            TgWsProxyManager.PauseReason.VPN -> Triple("На паузе", "Обнаружен системный VPN", BalgramSettingsUi.warningColor())
            TgWsProxyManager.PauseReason.WIFI -> Triple("На паузе", "Отключено для Wi-Fi", BalgramSettingsUi.warningColor())
            TgWsProxyManager.PauseReason.MOBILE -> Triple("На паузе", "Отключено для мобильной сети", BalgramSettingsUi.warningColor())
            TgWsProxyManager.PauseReason.USER_DISABLED -> Triple("Отключён", "Локальный адрес: $ipPort", BalgramSettingsUi.neutralDotColor())
            TgWsProxyManager.PauseReason.NONE -> when (snap.state) {
                TgWsProxyEngine.State.RUNNING -> Triple("Подключён", "$ipPort · Сессий: ${snap.activeSessions} · Пул: ${snap.poolIdle}", BalgramSettingsUi.successColor())
                TgWsProxyEngine.State.STARTING -> Triple("Подключение…", "Запуск на $ipPort", BalgramSettingsUi.warningColor())
                TgWsProxyEngine.State.ERROR -> Triple("Ошибка подключения", snap.lastError.ifEmpty { "Порт занят" }, BalgramSettingsUi.dangerColor())
                TgWsProxyEngine.State.STOPPED -> Triple("Остановлен", "Локальный адрес: $ipPort", BalgramSettingsUi.neutralDotColor())
            }
        }
    }

    private fun rebuildUi(context: Context) {
        val container = contentLayout ?: return
        container.removeAllViews()
        BalgramSettingsUi.refreshScaffold(rootScroll, actionBar)

        val accent = BalgramSettingsUi.accentColor()
        val textPrimary = BalgramSettingsUi.textPrimary()
        val textSecondary = BalgramSettingsUi.textSecondary()
        val enabled = BalgramConfig.isTgWsEnabled()
        val (stateTitle, stateSubtitle, dotColor) = resolveStateInfo()
        val net = TgWsProxyNetworkMonitor.getSnapshot()
        val activeRoute = TgWsProxyRoutes.activeRouteForNetwork(net).title

        // 1. Hero status card
        val heroCard = BalgramSettingsUi.createCard(context).apply {
            setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(16f), AndroidUtilities.dp(16f), AndroidUtilities.dp(16f))
        }
        val titleRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val dot = BalgramSettingsUi.createStatusDot(context, dotColor, 9f)
        (dot.layoutParams as LinearLayout.LayoutParams).rightMargin = AndroidUtilities.dp(8f)
        titleRow.addView(dot)
        titleRow.addView(TextView(context).apply {
            text = stateTitle
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18f)
            typeface = AndroidUtilities.bold()
            setTextColor(textPrimary)
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        titleRow.addView(
            BalgramSettingsUi.createTag(
                context,
                activeRoute,
                PureThemePalette.withAlpha(accent, if (BalgramSettingsUi.isDark()) 0x2A else 0x16),
                accent
            )
        )
        heroCard.addView(titleRow)
        val snap = TgWsProxyEngine.getSnapshot()
        val extraDiag = buildString {
            append(stateSubtitle)
            append(" · ")
            append(net.describe())
            if (snap.lastLatencyMs > 0L) {
                append(" · ")
                append(snap.lastLatencyMs)
                append(" мс")
            }
            if (!lastPingText.isNullOrBlank()) {
                append("\nПинг: ")
                append(lastPingText)
            }
            if (enabled && snap.lastError.isNotEmpty() && snap.state != TgWsProxyEngine.State.ERROR) {
                append("\nПоследний сбой: ")
                append(snap.lastError)
            }
        }
        heroCard.addView(TextView(context).apply {
            text = extraDiag
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
            setTextColor(textSecondary)
            maxLines = 4
            setLineSpacing(AndroidUtilities.dpf2(1.5f), 1.0f)
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = AndroidUtilities.dp(4f)
        })

        val btnRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val connectBtnBg = if (enabled) BalgramSettingsUi.dangerColor() else accent
        val connectBtnFg = if (enabled) 0xFFFFFFFF.toInt() else BalgramSettingsUi.onAccentColor(accent)
        val connectBtn = BalgramSettingsUi.createPrimaryButton(
            context = context,
            label = if (enabled) "Отключить" else "Подключить",
            bgColor = connectBtnBg,
            fgColor = connectBtnFg
        ) {
            lastPingText = null
            TgWsProxyManager.toggle()
            rebuildUi(context)
        }
        btnRow.addView(connectBtn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
            rightMargin = AndroidUtilities.dp(8f)
        })
        val pingBtn = BalgramSettingsUi.createSecondaryButton(
            context = context,
            label = if (isPinging) "Пинг…" else "Пинг",
            tintColor = accent
        ) {
            if (isPinging) return@createSecondaryButton
            isPinging = true
            lastPingText = "проверка…"
            rebuildUi(context)
            TgWsProxyDiagnostics.measureActiveRoutePing { ok, ms, detail ->
                isPinging = false
                lastPingText = if (ok) "$ms мс (OK)" else detail
                if (parentActivity != null) rebuildUi(context)
            }
        }
        btnRow.addView(pingBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        heroCard.addView(btnRow, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = AndroidUtilities.dp(14f) })

        BalgramSettingsUi.addCardWithEdges(container, heroCard, topDp = 8f, bottomDp = 2f)

        // 2. Основные
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Основные"))
        val mainCard = BalgramSettingsUi.createCard(context)
        val autoStartRow = BalgramSettingsUi.createSwitchRow(
            context = context,
            title = "Автозапуск при старте",
            checked = BalgramConfig.isTgWsAutoStart(),
            showDivider = true
        ) { BalgramConfig.setTgWsAutoStart(it) }
        BalgramSettingsUi.setSectionEnabled(autoStartRow, enabled)
        mainCard.addView(autoStartRow)
        mainCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Подробное состояние",
                value = TgWsProxyManager.getStatusSummary(),
                valueColor = dotColor,
                showDivider = false
            ) { showStatusDialog() }
        )
        BalgramSettingsUi.addCardWithEdges(container, mainCard)

        // 3. Подключение (accordion)
        val connCard = BalgramSettingsUi.createCollapsibleCard(
            context = context,
            title = "Подключение",
            subtitle = "${BalgramConfig.getTgWsLocalIp()}:${BalgramConfig.getTgWsLocalPort()}",
            expandedInitial = connExpanded,
            onToggle = { connExpanded = it }
        ) { body ->
            body.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = "Локальный IP-адрес",
                    value = BalgramConfig.getTgWsLocalIp(),
                    valueColor = accent,
                    showDivider = true
                ) {
                    showTextInputDialog(
                        title = "Локальный IP-адрес",
                        initial = BalgramConfig.getTgWsLocalIp(),
                        hint = BalgramConfig.DEFAULT_LOCAL_IP,
                        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
                    ) { value ->
                        val ip = value.trim().ifEmpty { BalgramConfig.DEFAULT_LOCAL_IP }
                        BalgramConfig.setTgWsLocalIp(ip)
                        TgWsProxyManager.onSettingsChanged(restartEngine = true)
                        rebuildUi(context)
                        null
                    }
                }
            )
            body.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = "Локальный порт",
                    value = BalgramConfig.getTgWsLocalPort().toString(),
                    valueColor = accent,
                    showDivider = true
                ) {
                    showTextInputDialog(
                        title = "Локальный порт",
                        initial = BalgramConfig.getTgWsLocalPort().toString(),
                        hint = "1024–65535",
                        inputType = InputType.TYPE_CLASS_NUMBER
                    ) { value ->
                        val port = value.trim().toIntOrNull()
                        if (port == null || port !in 1024..65535) {
                            "Укажите порт от 1024 до 65535"
                        } else {
                            BalgramConfig.setTgWsLocalPort(port)
                            TgWsProxyManager.onSettingsChanged(restartEngine = true)
                            rebuildUi(context)
                            null
                        }
                    }
                }
            )
            val pool = BalgramConfig.getTgWsPoolSize()
            body.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = "Размер пула соединений",
                    subtitle = "Предварительные WebSocket-каналы",
                    value = if (pool == 0) "Выкл." else pool.toString(),
                    valueColor = accent,
                    showDivider = false
                ) {
                    val activity = parentActivity ?: return@createNavRow
                    val sizes = intArrayOf(0, 2, 4, 8)
                    val labels = arrayOf("Выключен (0)", "2", "4 (по умолчанию)", "8")
                    val cur = sizes.indexOf(pool).coerceAtLeast(0)
                    BalgramSettingsUi.showSingleChoiceDialog(activity, "Размер пула", labels, cur) { which ->
                        BalgramConfig.setTgWsPoolSize(sizes[which])
                        TgWsProxyManager.onSettingsChanged(restartEngine = false)
                        rebuildUi(context)
                    }
                }
            )
        }
        BalgramSettingsUi.setSectionEnabled(connCard, enabled)
        BalgramSettingsUi.addCardWithEdges(container, connCard, topDp = 12f)

        // 4. Маршруты (accordion)
        val routesSummary = "Wi-Fi: ${TgWsProxyRoutes.RouteMode.fromKey(BalgramConfig.getTgWsWifiRoute()).title}"
        val routesCard = BalgramSettingsUi.createCollapsibleCard(
            context = context,
            title = "Маршруты",
            subtitle = routesSummary,
            expandedInitial = routesExpanded,
            onToggle = { routesExpanded = it }
        ) { body ->
            body.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = "Wi-Fi",
                    value = TgWsProxyRoutes.RouteMode.fromKey(BalgramConfig.getTgWsWifiRoute()).title,
                    valueColor = accent,
                    showDivider = true
                ) {
                    showRoutePicker("Маршрут для Wi-Fi", BalgramConfig.getTgWsWifiRoute()) { selected ->
                        BalgramConfig.setTgWsWifiRoute(selected)
                        TgWsProxyManager.onSettingsChanged(restartEngine = false)
                        rebuildUi(context)
                    }
                }
            )
            body.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = "Мобильная сеть",
                    value = TgWsProxyRoutes.RouteMode.fromKey(BalgramConfig.getTgWsMobileRoute()).title,
                    valueColor = accent,
                    showDivider = true
                ) {
                    showRoutePicker("Маршрут для мобильной сети", BalgramConfig.getTgWsMobileRoute()) { selected ->
                        BalgramConfig.setTgWsMobileRoute(selected)
                        TgWsProxyManager.onSettingsChanged(restartEngine = false)
                        rebuildUi(context)
                    }
                }
            )
            body.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = "Резервный маршрут",
                    value = TgWsProxyRoutes.RouteMode.fromKey(BalgramConfig.getTgWsFallbackRoute()).title,
                    valueColor = accent,
                    showDivider = true
                ) {
                    showRoutePicker("Резервный маршрут", BalgramConfig.getTgWsFallbackRoute()) { selected ->
                        BalgramConfig.setTgWsFallbackRoute(selected)
                        TgWsProxyManager.onSettingsChanged(restartEngine = false)
                        rebuildUi(context)
                    }
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Прямой TCP fallback",
                    checked = BalgramConfig.isTgWsTcpFallback(),
                    showDivider = false
                ) { BalgramConfig.setTgWsTcpFallback(it) }
            )
        }
        BalgramSettingsUi.setSectionEnabled(routesCard, enabled)
        BalgramSettingsUi.addCardWithEdges(container, routesCard, topDp = 10f)

        // 5. Cloudflare (accordion)
        val cfEnabled = BalgramConfig.isTgWsCloudflareEnabled()
        val cfCard = BalgramSettingsUi.createCollapsibleCard(
            context = context,
            title = "Cloudflare",
            subtitle = if (cfEnabled) "Включено" else "Выключено",
            expandedInitial = cfExpanded,
            onToggle = { cfExpanded = it }
        ) { body ->
            val cfDetailsWrap = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Использовать Cloudflare",
                    checked = cfEnabled,
                    showDivider = true
                ) { checked ->
                    BalgramConfig.setTgWsCloudflareEnabled(checked)
                    TgWsProxyManager.onSettingsChanged(restartEngine = false)
                    BalgramSettingsUi.setSectionEnabled(cfDetailsWrap, checked)
                }
            )
            cfDetailsWrap.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = "Прокси-домены",
                    value = formatShort(BalgramConfig.getTgWsCloudflareDomains(), "Авто"),
                    valueColor = accent,
                    showDivider = true
                ) {
                    showTextInputDialog(
                        title = "Прокси-домены Cloudflare",
                        initial = BalgramConfig.getTgWsCloudflareDomains(),
                        hint = "Оставьте пустым для встроенного пула",
                        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
                    ) { value ->
                        try {
                            BalgramConfig.setTgWsCloudflareDomains(TgWsProxyRoutes.normalizeDomains(value))
                            TgWsProxyManager.onSettingsChanged(restartEngine = false)
                            rebuildUi(context)
                            null
                        } catch (e: IllegalArgumentException) {
                            e.message ?: "Некорректный список доменов"
                        }
                    }
                }
            )
            cfDetailsWrap.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = "URL Worker",
                    value = formatShort(BalgramConfig.getTgWsCfWorkerUrl(), "Нет"),
                    valueColor = accent,
                    showDivider = true
                ) {
                    showTextInputDialog(
                        title = "URL Cloudflare Worker",
                        initial = BalgramConfig.getTgWsCfWorkerUrl(),
                        hint = "https://your-worker.workers.dev",
                        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
                    ) { value ->
                        BalgramConfig.setTgWsCfWorkerUrl(value.trim())
                        TgWsProxyManager.onSettingsChanged(restartEngine = false)
                        rebuildUi(context)
                        null
                    }
                }
            )
            cfDetailsWrap.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = "Путь Worker",
                    value = formatShort(BalgramConfig.getTgWsCfWorkerPath(), "По умолчанию"),
                    valueColor = accent,
                    showDivider = true
                ) {
                    showTextInputDialog(
                        title = "Путь Cloudflare Worker",
                        initial = BalgramConfig.getTgWsCfWorkerPath(),
                        hint = "Необязательно",
                        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
                    ) { value ->
                        BalgramConfig.setTgWsCfWorkerPath(value.trim())
                        TgWsProxyManager.onSettingsChanged(restartEngine = false)
                        rebuildUi(context)
                        null
                    }
                }
            )
            cfDetailsWrap.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = "Секрет Worker",
                    value = if (BalgramConfig.getTgWsCfWorkerSecret().isBlank()) "Нет" else "••••••",
                    valueColor = accent,
                    showDivider = false
                ) {
                    showTextInputDialog(
                        title = "Секрет Worker",
                        initial = BalgramConfig.getTgWsCfWorkerSecret(),
                        hint = "Необязательно",
                        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                    ) { value ->
                        BalgramConfig.setTgWsCfWorkerSecret(value.trim())
                        TgWsProxyManager.onSettingsChanged(restartEngine = false)
                        rebuildUi(context)
                        null
                    }
                }
            )
            BalgramSettingsUi.setSectionEnabled(cfDetailsWrap, cfEnabled)
            body.addView(cfDetailsWrap)
        }
        BalgramSettingsUi.setSectionEnabled(cfCard, enabled)
        BalgramSettingsUi.addCardWithEdges(container, cfCard, topDp = 10f)

        // 6. Автоотключение (accordion)
        var autoCount = 0
        if (BalgramConfig.isTgWsDisableOnVpn()) autoCount++
        if (BalgramConfig.isTgWsDisableOnWifi()) autoCount++
        if (BalgramConfig.isTgWsDisableOnMobile()) autoCount++
        if (BalgramConfig.isTgWsRestoreOnNetChange()) autoCount++
        val autoCard = BalgramSettingsUi.createCollapsibleCard(
            context = context,
            title = "Автоотключение",
            subtitle = "Активно правил: $autoCount/4",
            expandedInitial = autoDisableExpanded,
            onToggle = { autoDisableExpanded = it }
        ) { body ->
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Отключать при активном VPN",
                    checked = BalgramConfig.isTgWsDisableOnVpn(),
                    showDivider = true
                ) { checked ->
                    BalgramConfig.setTgWsDisableOnVpn(checked)
                    TgWsProxyManager.onSettingsChanged(restartEngine = false)
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Отключать на Wi-Fi",
                    checked = BalgramConfig.isTgWsDisableOnWifi(),
                    showDivider = true
                ) { checked ->
                    BalgramConfig.setTgWsDisableOnWifi(checked)
                    TgWsProxyManager.onSettingsChanged(restartEngine = false)
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Отключать на мобильной сети",
                    checked = BalgramConfig.isTgWsDisableOnMobile(),
                    showDivider = true
                ) { checked ->
                    BalgramConfig.setTgWsDisableOnMobile(checked)
                    TgWsProxyManager.onSettingsChanged(restartEngine = false)
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Возвращать при смене сети",
                    checked = BalgramConfig.isTgWsRestoreOnNetChange(),
                    showDivider = false
                ) { BalgramConfig.setTgWsRestoreOnNetChange(it) }
            )
        }
        BalgramSettingsUi.setSectionEnabled(autoCard, enabled)
        BalgramSettingsUi.addCardWithEdges(container, autoCard, topDp = 10f)

        val tgProxyCard = BalgramSettingsUi.createCard(context)
        tgProxyCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Стандартный прокси Telegram",
                subtitle = "SOCKS5 / MTProto",
                showDivider = false
            ) { presentFragment(ProxyListActivity()) }
        )
        BalgramSettingsUi.addCardWithEdges(container, tgProxyCard, topDp = 10f)

        container.addView(
            BalgramSettingsUi.createHintText(
                context,
                "При выключении используется сеть Telegram."
            )
        )

        // 7. Диагностика и журнал
        val loggingEnabled = BalgramConfig.isTgWsLoggingEnabled()
        val diagCard = BalgramSettingsUi.createCollapsibleCard(
            context = context,
            title = "Диагностика и журнал",
            expandedInitial = diagExpanded,
            onToggle = { diagExpanded = it }
        ) { body ->
            val actionsWrap = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(12f), AndroidUtilities.dp(16f), AndroidUtilities.dp(8f))
            }
            val checkBtn = BalgramSettingsUi.createPrimaryButton(
                context = context,
                label = "Проверить соединение",
                bgColor = accent,
                fgColor = BalgramSettingsUi.onAccentColor(accent),
                enabled = enabled
            ) { runDiagnosticsCheck() }
            if (!enabled) {
                BalgramSettingsUi.setSectionEnabled(checkBtn, false)
            }
            actionsWrap.addView(checkBtn)
            body.addView(actionsWrap)

            val logContentWrap = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Вести журнал работы",
                    checked = loggingEnabled,
                    showDivider = true
                ) { checked ->
                    BalgramConfig.setTgWsLoggingEnabled(checked)
                    if (checked) TgWsProxyLogger.i("UI", "Logging enabled")
                    BalgramSettingsUi.setSectionEnabled(logContentWrap, checked)
                }
            )

            val logBox = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(AndroidUtilities.dp(12f), AndroidUtilities.dp(10f), AndroidUtilities.dp(12f), AndroidUtilities.dp(10f))
                background = PureDrawableFactory.createRoundedRect(
                    PureThemePalette.withAlpha(textPrimary, if (BalgramSettingsUi.isDark()) 0x0E else 0x06),
                    if (BalgramSettingsUi.isOldClassic()) 6f else 12f
                )
            }
            val logsText = TgWsProxyLogger.getLogsText()
            val previewSnippet = logsText.lineSequence().toList().takeLast(8).joinToString("\n")
            logBox.addView(TextView(context).apply {
                text = previewSnippet
                typeface = Typeface.MONOSPACE
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11f)
                setTextColor(textSecondary)
                setTextIsSelectable(true)
            })
            val logBtnRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
            logBtnRow.addView(
                BalgramSettingsUi.createSecondaryButton(context, "Копировать", accent) {
                    AndroidUtilities.addToClipboard(logsText)
                    Toast.makeText(context, "Журнал скопирован", Toast.LENGTH_SHORT).show()
                },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = AndroidUtilities.dp(6f) }
            )
            logBtnRow.addView(
                BalgramSettingsUi.createSecondaryButton(context, "Весь лог", accent) {
                    showScrollableTextDialog("Журнал сети", TgWsProxyLogger.getLogsText())
                },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { leftMargin = AndroidUtilities.dp(6f) }
            )
            logBox.addView(logBtnRow, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = AndroidUtilities.dp(10f) })
            logContentWrap.addView(logBox, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(AndroidUtilities.dp(16f), AndroidUtilities.dp(10f), AndroidUtilities.dp(16f), AndroidUtilities.dp(8f))
            })

            logContentWrap.addView(BalgramSettingsUi.createDivider(context, 16f))
            logContentWrap.addView(
                BalgramSettingsUi.createActionRow(
                    context = context,
                    title = "Экспорт журнала (.txt)",
                    titleColor = accent,
                    showDivider = true
                ) {
                    val activity = parentActivity ?: return@createActionRow
                    if (!TgWsProxyLogger.shareLog(activity)) {
                        Toast.makeText(activity, "Не удалось экспортировать журнал", Toast.LENGTH_SHORT).show()
                    }
                }
            )
            logContentWrap.addView(
                BalgramSettingsUi.createActionRow(
                    context = context,
                    title = "Очистить журнал",
                    titleColor = BalgramSettingsUi.dangerColor()
                ) {
                    TgWsProxyLogger.clear()
                    Toast.makeText(context, "Журнал очищен", Toast.LENGTH_SHORT).show()
                    rebuildUi(context)
                }
            )
            BalgramSettingsUi.setSectionEnabled(logContentWrap, loggingEnabled)
            body.addView(logContentWrap)
        }
        BalgramSettingsUi.addCardWithEdges(container, diagCard, topDp = 12f, bottomDp = 6f)
    }

    private fun runDiagnosticsCheck() {
        val activity = parentActivity ?: return
        val progress = AlertDialog(activity, AlertDialog.ALERT_TYPE_SPINNER)
        progress.setCanCancel(false)
        progress.show()
        TgWsProxyDiagnostics.runCheck { report ->
            try {
                progress.dismiss()
            } catch (_: Exception) {
            }
            if (parentActivity != null) {
                showScrollableTextDialog("Проверка соединения", report)
            }
        }
    }

    private fun showStatusDialog() {
        val activity = parentActivity ?: return
        val snap = TgWsProxyEngine.getSnapshot()
        val net = TgWsProxyNetworkMonitor.getSnapshot()
        val msg = buildString {
            appendLine("Статус: ${TgWsProxyManager.getStatusSummary()}")
            appendLine("Сеть: ${net.describe()}")
            appendLine("Маршрут: ${TgWsProxyRoutes.activeRouteForNetwork(net).title}")
            appendLine("Сессии: ${snap.activeSessions}")
            appendLine("Пул (idle / pending): ${snap.poolIdle} / ${snap.poolPending}")
            if (snap.lastError.isNotEmpty()) {
                appendLine("Ошибка: ${snap.lastError}")
            }
        }.trim()
        showDialog(
            AlertDialog.Builder(activity)
                .setTitle("Состояние прокси")
                .setMessage(msg)
                .setPositiveButton("OK", null)
                .create()
        )
    }

    private fun showRoutePicker(title: String, currentKey: String, onSelect: (String) -> Unit) {
        val activity = parentActivity ?: return
        val modes = TgWsProxyRoutes.RouteMode.values()
        val labels = modes.map { it.title }.toTypedArray()
        val cur = modes.indexOfFirst { it.key == currentKey }.coerceAtLeast(0)
        BalgramSettingsUi.showSingleChoiceDialog(activity, title, labels, cur) { which ->
            onSelect(modes[which].key)
        }
    }

    private fun showTextInputDialog(
        title: String,
        initial: String,
        hint: String,
        inputType: Int,
        onSave: (String) -> String?
    ) {
        val activity = parentActivity ?: return
        val input = EditTextBoldCursor(activity).apply {
            setTextSize(16f)
            setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText))
            setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText))
            setPadding(AndroidUtilities.dp(24f), AndroidUtilities.dp(12f), AndroidUtilities.dp(24f), AndroidUtilities.dp(12f))
            setText(initial)
            setHint(hint)
            this.inputType = inputType
            isSingleLine = true
            setSelection(text?.length ?: 0)
        }
        val dialog = AlertDialog.Builder(activity)
            .setTitle(title)
            .setView(input)
            .setNegativeButton("Отмена", null)
            .setPositiveButton("Сохранить", null)
            .create()
        showDialog(dialog)
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.setOnClickListener {
            val error = onSave(input.text?.toString() ?: "")
            if (error == null) dialog.dismiss() else input.error = error
        }
    }

    private fun showScrollableTextDialog(title: String, content: String) {
        val activity = parentActivity ?: return
        val textView = TextView(activity).apply {
            text = content
            typeface = Typeface.MONOSPACE
            textSize = 12.5f
            setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText))
            setTextIsSelectable(true)
            setPadding(AndroidUtilities.dp(20f), AndroidUtilities.dp(12f), AndroidUtilities.dp(20f), AndroidUtilities.dp(12f))
        }
        val scroll = ScrollView(activity).apply { addView(textView) }
        showDialog(
            AlertDialog.Builder(activity)
                .setTitle(title)
                .setView(scroll)
                .setPositiveButton("Закрыть", null)
                .setNeutralButton("Копировать") { _, _ ->
                    AndroidUtilities.addToClipboard(content)
                    Toast.makeText(activity, "Скопировано", Toast.LENGTH_SHORT).show()
                }
                .create()
        )
    }

    private fun formatShort(raw: String, fallback: String): String {
        val t = raw.trim()
        if (t.isEmpty()) return fallback
        return if (t.length <= 18) t else t.take(15) + "…"
    }
}
