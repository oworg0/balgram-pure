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
 * Redesigned settings screen for the built-in proxy ("Обход блокировок").
 * Keeps internal class/package names and proxy engine logic completely unchanged.
 */
class TgWsProxySettingsActivity : BaseFragment(), TgWsProxyManager.StatusListener {

    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null
    private var diagExpanded = false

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

        val (scroll, content) = BalgramSettingsUi.createScrollRoot(context, actionBar, bottomExtraDp = 30)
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
            TgWsProxyManager.PauseReason.WIFI -> Triple("На паузе", "Отключено правилом для Wi-Fi", BalgramSettingsUi.warningColor())
            TgWsProxyManager.PauseReason.MOBILE -> Triple("На паузе", "Отключено правилом для мобильной сети", BalgramSettingsUi.warningColor())
            TgWsProxyManager.PauseReason.USER_DISABLED -> Triple("Отключён", "Локальный адрес: $ipPort", BalgramSettingsUi.neutralDotColor())
            TgWsProxyManager.PauseReason.NONE -> when (snap.state) {
                TgWsProxyEngine.State.RUNNING -> Triple("Подключён", "$ipPort • Сессий: ${snap.activeSessions} • Пул: ${snap.poolIdle}", BalgramSettingsUi.successColor())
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

        // 1. Interactive Connection Hero Card
        val heroCard = BalgramSettingsUi.createCard(context).apply {
            setPadding(
                AndroidUtilities.dp(16f),
                AndroidUtilities.dp(16f),
                AndroidUtilities.dp(16f),
                AndroidUtilities.dp(16f)
            )
        }

        val topRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val iconBadge = BalgramSettingsUi.createIconBadge(
            context = context,
            iconRes = R.drawable.settings_data,
            tintColor = dotColor,
            sizeDp = 46f,
            radiusDp = 14f,
            bgAlpha = 0x26
        )
        (iconBadge.layoutParams as LinearLayout.LayoutParams).rightMargin = AndroidUtilities.dp(14f)
        topRow.addView(iconBadge)

        val statusCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        val titleRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val dot = BalgramSettingsUi.createStatusDot(context, dotColor, 9f)
        (dot.layoutParams as LinearLayout.LayoutParams).rightMargin = AndroidUtilities.dp(7f)
        titleRow.addView(dot)
        titleRow.addView(TextView(context).apply {
            text = stateTitle
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18f)
            typeface = AndroidUtilities.bold()
            setTextColor(textPrimary)
        })
        statusCol.addView(titleRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        statusCol.addView(TextView(context).apply {
            text = stateSubtitle
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
            setTextColor(textSecondary)
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = AndroidUtilities.dp(2f)
        })
        topRow.addView(statusCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        heroCard.addView(topRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        // Meta tags row (network & route)
        val tagsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        tagsRow.addView(
            BalgramSettingsUi.createTag(
                context,
                "Маршрут: $activeRoute",
                PureThemePalette.withAlpha(accent, if (BalgramSettingsUi.isDark()) 0x2B else 0x1A),
                accent
            ),
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                rightMargin = AndroidUtilities.dp(6f)
            }
        )
        tagsRow.addView(
            BalgramSettingsUi.createTag(
                context,
                net.describe(),
                PureThemePalette.withAlpha(textPrimary, if (BalgramSettingsUi.isDark()) 0x16 else 0x0C),
                textSecondary
            )
        )
        heroCard.addView(tagsRow, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = AndroidUtilities.dp(12f) })

        // Big 1-tap connect/disconnect pill button
        val connectBtnBg = if (enabled) BalgramSettingsUi.dangerColor() else accent
        val connectBtnFg = if (enabled) 0xFFFFFFFF.toInt() else BalgramSettingsUi.onAccentColor(accent)
        val connectBtn = BalgramSettingsUi.createPrimaryButton(
            context = context,
            label = if (enabled) "Отключить" else "Подключить",
            bgColor = connectBtnBg,
            fgColor = connectBtnFg
        ) {
            val next = !BalgramConfig.isTgWsEnabled()
            BalgramConfig.setTgWsEnabled(next)
            TgWsProxyManager.onSettingsChanged(restartEngine = true)
            rebuildUi(context)
        }
        heroCard.addView(connectBtn, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = AndroidUtilities.dp(14f) })

        BalgramSettingsUi.addCardWithEdges(container, heroCard, topDp = 8f, bottomDp = 4f)

        // 2. Основные
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Основные"))
        val mainCard = BalgramSettingsUi.createCard(context)
        mainCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Автозапуск при старте",
                subtitle = "Поднимать встроенный прокси автоматически",
                checked = BalgramConfig.isTgWsAutoStart(),
                iconRes = R.drawable.msg_instant,
                iconTint = accent,
                showDivider = true
            ) { checked ->
                BalgramConfig.setTgWsAutoStart(checked)
            }
        )
        mainCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Подробное состояние",
                subtitle = "Сессии, пул соединений и текущая сеть",
                value = TgWsProxyManager.getStatusSummary(),
                valueColor = dotColor,
                iconRes = R.drawable.msg_info,
                iconTint = 0xFF0EA5E9.toInt(),
                showDivider = false
            ) { showStatusDialog() }
        )
        BalgramSettingsUi.addCardWithEdges(container, mainCard)

        // 3. Подключение
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Подключение"))
        val connCard = BalgramSettingsUi.createCard(context)
        connCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Локальный IP-адрес",
                value = BalgramConfig.getTgWsLocalIp(),
                valueColor = accent,
                iconRes = R.drawable.msg_link,
                iconTint = 0xFF10B981.toInt(),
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
        connCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Локальный порт",
                value = BalgramConfig.getTgWsLocalPort().toString(),
                valueColor = accent,
                iconRes = R.drawable.msg_settings,
                iconTint = 0xFF6366F1.toInt(),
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
        connCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Размер пула соединений",
                subtitle = "Предварительно прогретые WebSocket-каналы",
                value = if (pool == 0) "Выкл." else pool.toString(),
                valueColor = accent,
                iconRes = R.drawable.msg_speed,
                iconTint = 0xFFF59E0B.toInt(),
                showDivider = false
            ) {
                val activity = parentActivity ?: return@createNavRow
                val sizes = intArrayOf(0, 2, 4, 8)
                val labels = arrayOf<CharSequence>("Выключен (0)", "2", "4 (по умолчанию)", "8")
                showDialog(
                    AlertDialog.Builder(activity)
                        .setTitle("Размер пула соединений")
                        .setItems(labels) { _, which ->
                            BalgramConfig.setTgWsPoolSize(sizes[which])
                            TgWsProxyManager.onSettingsChanged(restartEngine = false)
                            rebuildUi(context)
                        }
                        .create()
                )
            }
        )
        BalgramSettingsUi.addCardWithEdges(container, connCard)

        // 4. Маршруты
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Маршруты"))
        val routesCard = BalgramSettingsUi.createCard(context)
        routesCard.addView(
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
        routesCard.addView(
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
        routesCard.addView(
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
        routesCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Прямой TCP fallback",
                subtitle = "Откат на прямое TCP при недоступности WebSocket",
                checked = BalgramConfig.isTgWsTcpFallback(),
                showDivider = false
            ) { checked ->
                BalgramConfig.setTgWsTcpFallback(checked)
            }
        )
        BalgramSettingsUi.addCardWithEdges(container, routesCard)

        // 5. Cloudflare
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Cloudflare"))
        val cfCard = BalgramSettingsUi.createCard(context)
        cfCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Использовать Cloudflare",
                subtitle = "Маршрутизация через WebSocket-прокси Cloudflare",
                checked = BalgramConfig.isTgWsCloudflareEnabled(),
                showDivider = true
            ) { checked ->
                BalgramConfig.setTgWsCloudflareEnabled(checked)
                TgWsProxyManager.onSettingsChanged(restartEngine = false)
            }
        )
        cfCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Прокси-домены",
                value = formatShort(BalgramConfig.getTgWsCloudflareDomains(), "Авто (пул)"),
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
                        val normalized = TgWsProxyRoutes.normalizeDomains(value)
                        BalgramConfig.setTgWsCloudflareDomains(normalized)
                        TgWsProxyManager.onSettingsChanged(restartEngine = false)
                        rebuildUi(context)
                        null
                    } catch (e: IllegalArgumentException) {
                        e.message ?: "Некорректный список доменов"
                    }
                }
            }
        )
        cfCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "URL Cloudflare Worker",
                value = formatShort(BalgramConfig.getTgWsCfWorkerUrl(), "Не задан"),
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
        cfCard.addView(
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
                    hint = "Необязательно (например: tg)",
                    inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
                ) { value ->
                    BalgramConfig.setTgWsCfWorkerPath(value.trim())
                    TgWsProxyManager.onSettingsChanged(restartEngine = false)
                    rebuildUi(context)
                    null
                }
            }
        )
        cfCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Секрет Worker",
                value = if (BalgramConfig.getTgWsCfWorkerSecret().isBlank()) "Не задан" else "••••••",
                valueColor = accent,
                showDivider = false
            ) {
                showTextInputDialog(
                    title = "Секрет / токен Worker",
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
        BalgramSettingsUi.addCardWithEdges(container, cfCard)

        // 6. Автоотключение и прокси Telegram
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Автоотключение и прокси Telegram"))
        val autoCard = BalgramSettingsUi.createCard(context)
        autoCard.addView(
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
        autoCard.addView(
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
        autoCard.addView(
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
        autoCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Возвращать при смене сети",
                checked = BalgramConfig.isTgWsRestoreOnNetChange(),
                showDivider = true
            ) { checked ->
                BalgramConfig.setTgWsRestoreOnNetChange(checked)
            }
        )
        autoCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Стандартные настройки прокси Telegram",
                subtitle = "Обычные SOCKS5 / MTProto серверы",
                iconRes = R.drawable.msg_permissions,
                iconTint = textSecondary,
                showDivider = false
            ) { presentFragment(ProxyListActivity()) }
        )
        BalgramSettingsUi.addCardWithEdges(container, autoCard)

        container.addView(
            BalgramSettingsUi.createHintText(
                context,
                "Когда встроенный прокси выключен или автоматически поставлен на паузу, сетевой стек работает полностью как оригинальный Telegram."
            )
        )

        // 7. Collapsible Diagnostics & Logs card
        val diagCard = BalgramSettingsUi.createCollapsibleCard(
            context = context,
            title = "Диагностика и журнал",
            subtitle = if (BalgramConfig.isTgWsLoggingEnabled()) "Запись журнала включена" else "Проверка связи, копирование и экспорт логов",
            iconRes = R.drawable.msg_log,
            iconTint = 0xFF8B5CF6.toInt(),
            expandedInitial = diagExpanded,
            onToggle = { diagExpanded = it }
        ) { body ->
            val actionsWrap = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(
                    AndroidUtilities.dp(14f),
                    AndroidUtilities.dp(12f),
                    AndroidUtilities.dp(14f),
                    AndroidUtilities.dp(8f)
                )
            }
            actionsWrap.addView(
                BalgramSettingsUi.createPrimaryButton(
                    context = context,
                    label = "Проверить соединение",
                    bgColor = accent,
                    fgColor = BalgramSettingsUi.onAccentColor(accent)
                ) { runDiagnosticsCheck() },
                LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT)
            )
            body.addView(actionsWrap)

            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Вести журнал работы",
                    subtitle = "Сохраняет технические события без личных данных",
                    checked = BalgramConfig.isTgWsLoggingEnabled(),
                    showDivider = true
                ) { checked ->
                    BalgramConfig.setTgWsLoggingEnabled(checked)
                    if (checked) TgWsProxyLogger.i("UI", "Logging enabled")
                    rebuildUi(context)
                }
            )

            // Compact inline log preview with Copy button
            val logBox = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                val pad = AndroidUtilities.dp(12f)
                setPadding(pad, pad, pad, pad)
                background = PureDrawableFactory.createRoundedRect(
                    PureThemePalette.withAlpha(textPrimary, if (BalgramSettingsUi.isDark()) 0x0E else 0x07),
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
            val logBtnRow = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
            }
            logBtnRow.addView(
                BalgramSettingsUi.createSecondaryButton(context, "Копировать", accent) {
                    AndroidUtilities.addToClipboard(logsText)
                    Toast.makeText(context, "Журнал скопирован", Toast.LENGTH_SHORT).show()
                },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    rightMargin = AndroidUtilities.dp(6f)
                }
            )
            logBtnRow.addView(
                BalgramSettingsUi.createSecondaryButton(context, "Весь лог", accent) {
                    showScrollableTextDialog("Журнал сети", TgWsProxyLogger.getLogsText())
                },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    leftMargin = AndroidUtilities.dp(6f)
                }
            )
            logBox.addView(logBtnRow, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = AndroidUtilities.dp(10f) })

            body.addView(logBox, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(
                    AndroidUtilities.dp(14f),
                    AndroidUtilities.dp(10f),
                    AndroidUtilities.dp(14f),
                    AndroidUtilities.dp(8f)
                )
            })

            body.addView(BalgramSettingsUi.createDivider(context, 14f))
            body.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = "Экспорт журнала (.txt)",
                    iconRes = R.drawable.msg_share,
                    iconTint = accent,
                    showDivider = true
                ) {
                    val activity = parentActivity ?: return@createNavRow
                    if (!TgWsProxyLogger.shareLog(activity)) {
                        Toast.makeText(activity, "Не удалось экспортировать журнал", Toast.LENGTH_SHORT).show()
                    }
                }
            )
            body.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = "Очистить журнал",
                    titleColor = BalgramSettingsUi.dangerColor(),
                    iconRes = R.drawable.msg_delete,
                    iconTint = BalgramSettingsUi.dangerColor(),
                    showChevron = false,
                    showDivider = false
                ) {
                    TgWsProxyLogger.clear()
                    Toast.makeText(context, "Журнал очищен", Toast.LENGTH_SHORT).show()
                    rebuildUi(context)
                }
            )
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
            appendLine("Текущая сеть: ${net.describe()}")
            appendLine("Активный маршрут: ${TgWsProxyRoutes.activeRouteForNetwork(net).title}")
            appendLine("Активные сессии: ${snap.activeSessions}")
            appendLine("Пул соединений (idle / pending): ${snap.poolIdle} / ${snap.poolPending}")
            if (snap.lastError.isNotEmpty()) {
                appendLine("Последняя ошибка: ${snap.lastError}")
            }
        }.trim()
        showDialog(
            AlertDialog.Builder(activity)
                .setTitle("Состояние встроенного прокси")
                .setMessage(msg)
                .setPositiveButton("OK", null)
                .create()
        )
    }

    private fun showRoutePicker(title: String, currentKey: String, onSelect: (String) -> Unit) {
        val activity = parentActivity ?: return
        val modes = TgWsProxyRoutes.RouteMode.values()
        val labels = modes.map {
            if (it.key == currentKey) "✓ ${it.title}" else it.title
        }.toTypedArray()
        showDialog(
            AlertDialog.Builder(activity)
                .setTitle(title)
                .setItems(labels) { _, which -> onSelect(modes[which].key) }
                .create()
        )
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
            if (error == null) {
                dialog.dismiss()
            } else {
                input.error = error
            }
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
        val scrollView = ScrollView(activity).apply { addView(textView) }
        showDialog(
            AlertDialog.Builder(activity)
                .setTitle(title)
                .setView(scrollView)
                .setNeutralButton("Копировать") { _, _ ->
                    AndroidUtilities.addToClipboard(content)
                    Toast.makeText(activity, "Скопировано", Toast.LENGTH_SHORT).show()
                }
                .setPositiveButton("OK", null)
                .create()
        )
    }

    private fun formatShort(value: String, fallback: String): String {
        if (value.isBlank()) return fallback
        return if (value.length > 24) value.take(21) + "…" else value
    }
}
