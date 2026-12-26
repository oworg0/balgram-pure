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
import com.balgram.pure.i18n.BalgramLocale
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
        actionBar.setTitle(BalgramLocale.tr("Обход блокировок", "Proxy bypass"))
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
            return Triple(
                BalgramLocale.tr("Отключён", "Disabled"),
                BalgramLocale.tr("Локальный адрес: $ipPort", "Local address: $ipPort"),
                BalgramSettingsUi.neutralDotColor()
            )
        }
        return when (pause) {
            TgWsProxyManager.PauseReason.VPN -> Triple(
                BalgramLocale.tr("На паузе", "Paused"),
                BalgramLocale.tr("Обнаружен системный VPN", "System VPN detected"),
                BalgramSettingsUi.warningColor()
            )
            TgWsProxyManager.PauseReason.WIFI -> Triple(
                BalgramLocale.tr("На паузе", "Paused"),
                BalgramLocale.tr("Отключено для Wi-Fi", "Paused on Wi-Fi"),
                BalgramSettingsUi.warningColor()
            )
            TgWsProxyManager.PauseReason.MOBILE -> Triple(
                BalgramLocale.tr("На паузе", "Paused"),
                BalgramLocale.tr("Отключено для мобильной сети", "Paused on mobile network"),
                BalgramSettingsUi.warningColor()
            )
            TgWsProxyManager.PauseReason.USER_DISABLED -> Triple(
                BalgramLocale.tr("Отключён", "Disabled"),
                BalgramLocale.tr("Локальный адрес: $ipPort", "Local address: $ipPort"),
                BalgramSettingsUi.neutralDotColor()
            )
            TgWsProxyManager.PauseReason.NONE -> when (snap.state) {
                TgWsProxyEngine.State.RUNNING -> Triple(
                    BalgramLocale.tr("Подключён", "Connected"),
                    BalgramLocale.tr(
                        "$ipPort · Сессий: ${snap.activeSessions} · Пул: ${snap.poolIdle}",
                        "$ipPort · Sessions: ${snap.activeSessions} · Pool: ${snap.poolIdle}"
                    ),
                    BalgramSettingsUi.successColor()
                )
                TgWsProxyEngine.State.STARTING -> Triple(
                    BalgramLocale.tr("Подключение…", "Connecting…"),
                    BalgramLocale.tr("Запуск на $ipPort", "Starting on $ipPort"),
                    BalgramSettingsUi.warningColor()
                )
                TgWsProxyEngine.State.ERROR -> Triple(
                    BalgramLocale.tr("Ошибка подключения", "Connection error"),
                    snap.lastError.ifEmpty { BalgramLocale.tr("Порт занят", "Port in use") },
                    BalgramSettingsUi.dangerColor()
                )
                TgWsProxyEngine.State.STOPPED -> Triple(
                    BalgramLocale.tr("Остановлен", "Stopped"),
                    BalgramLocale.tr("Локальный адрес: $ipPort", "Local address: $ipPort"),
                    BalgramSettingsUi.neutralDotColor()
                )
            }
        }
    }

    private fun rebuildUi(context: Context) {
        actionBar.setTitle(BalgramLocale.tr("Обход блокировок", "Proxy bypass"))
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
                append(" ")
                append(BalgramLocale.tr("мс", "ms"))
            }
            if (!lastPingText.isNullOrBlank()) {
                append("\n")
                append(BalgramLocale.tr("Пинг: ", "Ping: "))
                append(lastPingText)
            }
            if (enabled && snap.lastError.isNotEmpty() && snap.state != TgWsProxyEngine.State.ERROR) {
                append("\n")
                append(BalgramLocale.tr("Последний сбой: ", "Last failure: "))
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
            label = if (enabled) BalgramLocale.tr("Отключить", "Disconnect") else BalgramLocale.tr("Подключить", "Connect"),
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
            label = if (isPinging) BalgramLocale.tr("Пинг…", "Pinging…") else BalgramLocale.tr("Пинг", "Ping"),
            tintColor = accent
        ) {
            if (isPinging) return@createSecondaryButton
            isPinging = true
            lastPingText = BalgramLocale.tr("проверка…", "checking…")
            rebuildUi(context)
            TgWsProxyDiagnostics.measureActiveRoutePing { ok, ms, detail ->
                isPinging = false
                lastPingText = if (ok) "$ms ${BalgramLocale.tr("мс", "ms")} (OK)" else detail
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
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Основные", "General")))
        val mainCard = BalgramSettingsUi.createCard(context)
        val autoStartRow = BalgramSettingsUi.createSwitchRow(
            context = context,
            title = BalgramLocale.tr("Автозапуск при старте", "Auto-start on launch"),
            checked = BalgramConfig.isTgWsAutoStart(),
            showDivider = true
        ) { BalgramConfig.setTgWsAutoStart(it) }
        BalgramSettingsUi.setSectionEnabled(autoStartRow, enabled)
        mainCard.addView(autoStartRow)
        mainCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Подробное состояние", "Detailed status"),
                value = TgWsProxyManager.getStatusSummary(),
                valueColor = dotColor,
                showDivider = false
            ) { showStatusDialog() }
        )
        BalgramSettingsUi.addCardWithEdges(container, mainCard)

        // 3. Подключение (accordion)
        val connCard = BalgramSettingsUi.createCollapsibleCard(
            context = context,
            title = BalgramLocale.tr("Подключение", "Connection"),
            subtitle = "${BalgramConfig.getTgWsLocalIp()}:${BalgramConfig.getTgWsLocalPort()}",
            expandedInitial = connExpanded,
            onToggle = { connExpanded = it }
        ) { body ->
            body.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = BalgramLocale.tr("Локальный IP-адрес", "Local IP address"),
                    value = BalgramConfig.getTgWsLocalIp(),
                    valueColor = accent,
                    showDivider = true
                ) {
                    showTextInputDialog(
                        title = BalgramLocale.tr("Локальный IP-адрес", "Local IP address"),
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
                    title = BalgramLocale.tr("Локальный порт", "Local port"),
                    value = BalgramConfig.getTgWsLocalPort().toString(),
                    valueColor = accent,
                    showDivider = true
                ) {
                    showTextInputDialog(
                        title = BalgramLocale.tr("Локальный порт", "Local port"),
                        initial = BalgramConfig.getTgWsLocalPort().toString(),
                        hint = "1024–65535",
                        inputType = InputType.TYPE_CLASS_NUMBER
                    ) { value ->
                        val port = value.trim().toIntOrNull()
                        if (port == null || port !in 1024..65535) {
                            BalgramLocale.tr(
                                "Укажите порт от 1024 до 65535",
                                "Enter a port between 1024 and 65535"
                            )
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
                    title = BalgramLocale.tr("Размер пула соединений", "Connection pool size"),
                    subtitle = BalgramLocale.tr("Предварительные WebSocket-каналы", "Pre-warmed WebSocket channels"),
                    value = if (pool == 0) BalgramLocale.tr("Выкл.", "Off") else pool.toString(),
                    valueColor = accent,
                    showDivider = false
                ) {
                    val activity = parentActivity ?: return@createNavRow
                    val sizes = intArrayOf(0, 2, 4, 8)
                    val labels = arrayOf(
                        BalgramLocale.tr("Выключен (0)", "Off (0)"),
                        "2",
                        BalgramLocale.tr("4 (по умолчанию)", "4 (default)"),
                        "8"
                    )
                    val cur = sizes.indexOf(pool).coerceAtLeast(0)
                    BalgramSettingsUi.showSingleChoiceDialog(
                        activity,
                        BalgramLocale.tr("Размер пула", "Pool size"),
                        labels,
                        cur
                    ) { which ->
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
            title = BalgramLocale.tr("Маршруты", "Routes"),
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
                    showRoutePicker(
                        BalgramLocale.tr("Маршрут для Wi-Fi", "Route for Wi-Fi"),
                        BalgramConfig.getTgWsWifiRoute()
                    ) { selected ->
                        BalgramConfig.setTgWsWifiRoute(selected)
                        TgWsProxyManager.onSettingsChanged(restartEngine = false)
                        rebuildUi(context)
                    }
                }
            )
            body.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = BalgramLocale.tr("Мобильная сеть", "Mobile network"),
                    value = TgWsProxyRoutes.RouteMode.fromKey(BalgramConfig.getTgWsMobileRoute()).title,
                    valueColor = accent,
                    showDivider = true
                ) {
                    showRoutePicker(
                        BalgramLocale.tr("Маршрут для мобильной сети", "Route for mobile network"),
                        BalgramConfig.getTgWsMobileRoute()
                    ) { selected ->
                        BalgramConfig.setTgWsMobileRoute(selected)
                        TgWsProxyManager.onSettingsChanged(restartEngine = false)
                        rebuildUi(context)
                    }
                }
            )
            body.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = BalgramLocale.tr("Резервный маршрут", "Fallback route"),
                    value = TgWsProxyRoutes.RouteMode.fromKey(BalgramConfig.getTgWsFallbackRoute()).title,
                    valueColor = accent,
                    showDivider = true
                ) {
                    showRoutePicker(
                        BalgramLocale.tr("Резервный маршрут", "Fallback route"),
                        BalgramConfig.getTgWsFallbackRoute()
                    ) { selected ->
                        BalgramConfig.setTgWsFallbackRoute(selected)
                        TgWsProxyManager.onSettingsChanged(restartEngine = false)
                        rebuildUi(context)
                    }
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Прямой TCP fallback", "Direct TCP fallback"),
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
            subtitle = if (cfEnabled) BalgramLocale.tr("Включено", "Enabled") else BalgramLocale.tr("Выключено", "Disabled"),
            expandedInitial = cfExpanded,
            onToggle = { cfExpanded = it }
        ) { body ->
            val cfDetailsWrap = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Использовать Cloudflare", "Use Cloudflare"),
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
                    title = BalgramLocale.tr("Прокси-домены", "Proxy domains"),
                    value = formatShort(BalgramConfig.getTgWsCloudflareDomains(), BalgramLocale.tr("Авто", "Auto")),
                    valueColor = accent,
                    showDivider = true
                ) {
                    showTextInputDialog(
                        title = BalgramLocale.tr("Прокси-домены Cloudflare", "Cloudflare proxy domains"),
                        initial = BalgramConfig.getTgWsCloudflareDomains(),
                        hint = BalgramLocale.tr("Оставьте пустым для встроенного пула", "Leave blank for built-in pool"),
                        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
                    ) { value ->
                        try {
                            BalgramConfig.setTgWsCloudflareDomains(TgWsProxyRoutes.normalizeDomains(value))
                            TgWsProxyManager.onSettingsChanged(restartEngine = false)
                            rebuildUi(context)
                            null
                        } catch (e: IllegalArgumentException) {
                            e.message ?: BalgramLocale.tr("Некорректный список доменов", "Invalid domain list")
                        }
                    }
                }
            )
            cfDetailsWrap.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = BalgramLocale.tr("URL Worker", "Worker URL"),
                    value = formatShort(BalgramConfig.getTgWsCfWorkerUrl(), BalgramLocale.tr("Нет", "None")),
                    valueColor = accent,
                    showDivider = true
                ) {
                    showTextInputDialog(
                        title = BalgramLocale.tr("URL Cloudflare Worker", "Cloudflare Worker URL"),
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
                    title = BalgramLocale.tr("Путь Worker", "Worker path"),
                    value = formatShort(BalgramConfig.getTgWsCfWorkerPath(), BalgramLocale.tr("По умолчанию", "Default")),
                    valueColor = accent,
                    showDivider = true
                ) {
                    showTextInputDialog(
                        title = BalgramLocale.tr("Путь Cloudflare Worker", "Cloudflare Worker path"),
                        initial = BalgramConfig.getTgWsCfWorkerPath(),
                        hint = BalgramLocale.tr("Необязательно", "Optional"),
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
                    title = BalgramLocale.tr("Секрет Worker", "Worker secret"),
                    value = if (BalgramConfig.getTgWsCfWorkerSecret().isBlank()) BalgramLocale.tr("Нет", "None") else "••••••",
                    valueColor = accent,
                    showDivider = false
                ) {
                    showTextInputDialog(
                        title = BalgramLocale.tr("Секрет Worker", "Worker secret"),
                        initial = BalgramConfig.getTgWsCfWorkerSecret(),
                        hint = BalgramLocale.tr("Необязательно", "Optional"),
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
            title = BalgramLocale.tr("Автоотключение", "Auto-disable"),
            subtitle = BalgramLocale.tr("Активно правил: $autoCount/4", "Active rules: $autoCount/4"),
            expandedInitial = autoDisableExpanded,
            onToggle = { autoDisableExpanded = it }
        ) { body ->
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Отключать при активном VPN", "Disable on active VPN"),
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
                    title = BalgramLocale.tr("Отключать на Wi-Fi", "Disable on Wi-Fi"),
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
                    title = BalgramLocale.tr("Отключать на мобильной сети", "Disable on mobile network"),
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
                    title = BalgramLocale.tr("Возвращать при смене сети", "Resume on network change"),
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
                title = BalgramLocale.tr("Стандартный прокси Telegram", "Telegram default proxy"),
                subtitle = "SOCKS5 / MTProto",
                showDivider = false
            ) { presentFragment(ProxyListActivity()) }
        )
        BalgramSettingsUi.addCardWithEdges(container, tgProxyCard, topDp = 10f)

        container.addView(
            BalgramSettingsUi.createHintText(
                context,
                BalgramLocale.tr(
                    "При выключении используется сеть Telegram.",
                    "When disabled, Telegram's default network settings are used."
                )
            )
        )

        // 7. Диагностика и журнал
        val loggingEnabled = BalgramConfig.isTgWsLoggingEnabled()
        val diagCard = BalgramSettingsUi.createCollapsibleCard(
            context = context,
            title = BalgramLocale.tr("Диагностика и журнал", "Diagnostics & log"),
            expandedInitial = diagExpanded,
            onToggle = { diagExpanded = it }
        ) { body ->
            val actionsWrap = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(12f), AndroidUtilities.dp(16f), AndroidUtilities.dp(8f))
            }
            val checkBtn = BalgramSettingsUi.createPrimaryButton(
                context = context,
                label = BalgramLocale.tr("Проверить соединение", "Run connection check"),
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
                    title = BalgramLocale.tr("Вести журнал работы", "Enable logging"),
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
                BalgramSettingsUi.createSecondaryButton(context, BalgramLocale.tr("Копировать", "Copy"), accent) {
                    AndroidUtilities.addToClipboard(logsText)
                    Toast.makeText(
                        context,
                        BalgramLocale.tr("Журнал скопирован", "Log copied"),
                        Toast.LENGTH_SHORT
                    ).show()
                },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = AndroidUtilities.dp(6f) }
            )
            logBtnRow.addView(
                BalgramSettingsUi.createSecondaryButton(context, BalgramLocale.tr("Весь лог", "Full log"), accent) {
                    showScrollableTextDialog(
                        BalgramLocale.tr("Журнал сети", "Network log"),
                        TgWsProxyLogger.getLogsText()
                    )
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
                    title = BalgramLocale.tr("Экспорт журнала (.txt)", "Export log (.txt)"),
                    titleColor = accent,
                    showDivider = true
                ) {
                    val activity = parentActivity ?: return@createActionRow
                    if (!TgWsProxyLogger.shareLog(activity)) {
                        Toast.makeText(
                            activity,
                            BalgramLocale.tr("Не удалось экспортировать журнал", "Failed to export log"),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            )
            logContentWrap.addView(
                BalgramSettingsUi.createActionRow(
                    context = context,
                    title = BalgramLocale.tr("Очистить журнал", "Clear log"),
                    titleColor = BalgramSettingsUi.dangerColor()
                ) {
                    TgWsProxyLogger.clear()
                    Toast.makeText(
                        context,
                        BalgramLocale.tr("Журнал очищен", "Log cleared"),
                        Toast.LENGTH_SHORT
                    ).show()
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
                showScrollableTextDialog(BalgramLocale.tr("Проверка соединения", "Connection check"), report)
            }
        }
    }

    private fun showStatusDialog() {
        val activity = parentActivity ?: return
        val snap = TgWsProxyEngine.getSnapshot()
        val net = TgWsProxyNetworkMonitor.getSnapshot()
        val msg = buildString {
            appendLine("${BalgramLocale.tr("Статус", "Status")}: ${TgWsProxyManager.getStatusSummary()}")
            appendLine("${BalgramLocale.tr("Сеть", "Network")}: ${net.describe()}")
            appendLine("${BalgramLocale.tr("Маршрут", "Route")}: ${TgWsProxyRoutes.activeRouteForNetwork(net).title}")
            appendLine("${BalgramLocale.tr("Сессии", "Sessions")}: ${snap.activeSessions}")
            appendLine("${BalgramLocale.tr("Пул (idle / pending)", "Pool (idle / pending)")}: ${snap.poolIdle} / ${snap.poolPending}")
            if (snap.lastError.isNotEmpty()) {
                appendLine("${BalgramLocale.tr("Ошибка", "Error")}: ${snap.lastError}")
            }
        }.trim()
        showDialog(
            AlertDialog.Builder(activity)
                .setTitle(BalgramLocale.tr("Состояние прокси", "Proxy status"))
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
            .setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
            .setPositiveButton(BalgramLocale.tr("Сохранить", "Save"), null)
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
                .setPositiveButton(BalgramLocale.tr("Закрыть", "Close"), null)
                .setNeutralButton(BalgramLocale.tr("Копировать", "Copy")) { _, _ ->
                    AndroidUtilities.addToClipboard(content)
                    Toast.makeText(activity, BalgramLocale.tr("Скопировано", "Copied"), Toast.LENGTH_SHORT).show()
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
