package com.balgram.pure.ui

import android.content.Context
import android.text.InputType
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.network.TgWsProxyDiagnostics
import com.balgram.pure.network.TgWsProxyEngine
import com.balgram.pure.network.TgWsProxyLogger
import com.balgram.pure.network.TgWsProxyManager
import com.balgram.pure.network.TgWsProxyNetworkMonitor
import com.balgram.pure.network.TgWsProxyRoutes
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Cells.HeaderCell
import org.telegram.ui.Cells.ShadowSectionCell
import org.telegram.ui.Cells.TextCheckCell
import org.telegram.ui.Cells.TextInfoPrivacyCell
import org.telegram.ui.Cells.TextSettingsCell
import org.telegram.ui.Components.EditTextBoldCursor
import org.telegram.ui.Components.LayoutHelper
import org.telegram.ui.Components.RecyclerListView
import org.telegram.ui.ProxyListActivity

/**
 * Full settings screen for TgWsProxy (Stage 1 of balGram Pure).
 * Covers:
 * - Main (enable, auto-start, live status)
 * - Connection (local IP, port, WS pool size)
 * - Routes (Wi-Fi, Mobile, Fallback, explicit TCP fallback)
 * - Cloudflare (enable, domains list, Worker URL/path/secret)
 * - Telegram proxy & auto-disable rules (VPN, Wi-Fi, Mobile, auto-restore)
 * - Diagnostics & logs (check connection, toggle logging, view, export via FileProvider, clear)
 */
class TgWsProxySettingsActivity : BaseFragment(), TgWsProxyManager.StatusListener {
    private var listView: RecyclerListView? = null
    private var listAdapter: ListAdapter? = null

    private var rowCount = 0

    // Основные
    private var mainHeaderRow = -1
    private var enabledRow = -1
    private var autoStartRow = -1
    private var statusRow = -1
    private var mainShadowRow = -1

    // Настройки подключения
    private var connHeaderRow = -1
    private var localIpRow = -1
    private var localPortRow = -1
    private var poolSizeRow = -1
    private var connShadowRow = -1

    // Маршруты
    private var routesHeaderRow = -1
    private var wifiRouteRow = -1
    private var mobileRouteRow = -1
    private var fallbackRouteRow = -1
    private var tcpFallbackRow = -1
    private var routesShadowRow = -1

    // Cloudflare
    private var cfHeaderRow = -1
    private var cfEnabledRow = -1
    private var cfDomainsRow = -1
    private var cfWorkerUrlRow = -1
    private var cfWorkerPathRow = -1
    private var cfWorkerSecretRow = -1
    private var cfShadowRow = -1

    // Прокси Telegram и авто-отключение
    private var autoDisableHeaderRow = -1
    private var disableOnVpnRow = -1
    private var disableOnWifiRow = -1
    private var disableOnMobileRow = -1
    private var restoreOnNetChangeRow = -1
    private var stockProxySettingsRow = -1
    private var autoDisableInfoRow = -1

    // Диагностика и логи
    private var diagHeaderRow = -1
    private var checkConnectionRow = -1
    private var loggingEnabledRow = -1
    private var viewLogsRow = -1
    private var exportLogsRow = -1
    private var clearLogsRow = -1
    private var diagShadowRow = -1

    override fun onFragmentCreate(): Boolean {
        updateRows()
        TgWsProxyManager.addStatusListener(this)
        return super.onFragmentCreate()
    }

    override fun onFragmentDestroy() {
        TgWsProxyManager.removeStatusListener(this)
        super.onFragmentDestroy()
    }

    override fun onResume() {
        super.onResume()
        listAdapter?.notifyDataSetChanged()
    }

    override fun onStatusChanged() {
        if (statusRow >= 0) {
            listAdapter?.notifyItemChanged(statusRow)
        }
    }

    private fun updateRows() {
        rowCount = 0

        mainHeaderRow = rowCount++
        enabledRow = rowCount++
        autoStartRow = rowCount++
        statusRow = rowCount++
        mainShadowRow = rowCount++

        connHeaderRow = rowCount++
        localIpRow = rowCount++
        localPortRow = rowCount++
        poolSizeRow = rowCount++
        connShadowRow = rowCount++

        routesHeaderRow = rowCount++
        wifiRouteRow = rowCount++
        mobileRouteRow = rowCount++
        fallbackRouteRow = rowCount++
        tcpFallbackRow = rowCount++
        routesShadowRow = rowCount++

        cfHeaderRow = rowCount++
        cfEnabledRow = rowCount++
        cfDomainsRow = rowCount++
        cfWorkerUrlRow = rowCount++
        cfWorkerPathRow = rowCount++
        cfWorkerSecretRow = rowCount++
        cfShadowRow = rowCount++

        autoDisableHeaderRow = rowCount++
        disableOnVpnRow = rowCount++
        disableOnWifiRow = rowCount++
        disableOnMobileRow = rowCount++
        restoreOnNetChangeRow = rowCount++
        stockProxySettingsRow = rowCount++
        autoDisableInfoRow = rowCount++

        diagHeaderRow = rowCount++
        checkConnectionRow = rowCount++
        loggingEnabledRow = rowCount++
        viewLogsRow = rowCount++
        exportLogsRow = rowCount++
        clearLogsRow = rowCount++
        diagShadowRow = rowCount++
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle("TgWsProxy")
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                if (id == -1) {
                    finishFragment()
                }
            }
        })

        val frameLayout = FrameLayout(context)
        frameLayout.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray))
        fragmentView = frameLayout

        listAdapter = ListAdapter(context)
        listView = RecyclerListView(context).apply {
            layoutManager = LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false)
            isVerticalScrollBarEnabled = false
            adapter = listAdapter
            setOnItemClickListener { view, position -> handleItemClick(view, position) }
        }
        frameLayout.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT.toFloat()))
        return fragmentView
    }

    private fun handleItemClick(view: View, position: Int) {
        val activity = parentActivity ?: return
        when (position) {
            enabledRow -> {
                val next = !BalgramConfig.isTgWsEnabled()
                BalgramConfig.setTgWsEnabled(next)
                (view as? TextCheckCell)?.setChecked(next)
                TgWsProxyManager.onSettingsChanged(restartEngine = true)
                listAdapter?.notifyItemChanged(statusRow)
            }
            autoStartRow -> {
                val next = !BalgramConfig.isTgWsAutoStart()
                BalgramConfig.setTgWsAutoStart(next)
                (view as? TextCheckCell)?.setChecked(next)
            }
            statusRow -> {
                val snap = TgWsProxyEngine.getSnapshot()
                val net = TgWsProxyNetworkMonitor.getSnapshot()
                val msg = buildString {
                    appendLine("Статус: ${TgWsProxyManager.getStatusSummary()}")
                    appendLine("Текущая сеть: ${net.describe()}")
                    appendLine("Активный маршрут: ${TgWsProxyRoutes.activeRouteForNetwork(net).title}")
                    appendLine("Активные сессии: ${snap.activeSessions}")
                    appendLine("WS-пул (idle / pending): ${snap.poolIdle} / ${snap.poolPending}")
                    if (snap.lastError.isNotEmpty()) {
                        appendLine("Последняя ошибка: ${snap.lastError}")
                    }
                }.trim()
                showDialog(
                    AlertDialog.Builder(activity)
                        .setTitle("Статус TgWsProxy")
                        .setMessage(msg)
                        .setPositiveButton("OK", null)
                        .create()
                )
            }
            localIpRow -> showTextInputDialog(
                title = "Локальный IP-адрес",
                initial = BalgramConfig.getTgWsLocalIp(),
                hint = BalgramConfig.DEFAULT_LOCAL_IP,
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            ) { value ->
                val ip = value.trim().ifEmpty { BalgramConfig.DEFAULT_LOCAL_IP }
                BalgramConfig.setTgWsLocalIp(ip)
                listAdapter?.notifyItemChanged(localIpRow)
                TgWsProxyManager.onSettingsChanged(restartEngine = true)
                null
            }
            localPortRow -> showTextInputDialog(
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
                    listAdapter?.notifyItemChanged(localPortRow)
                    TgWsProxyManager.onSettingsChanged(restartEngine = true)
                    null
                }
            }
            poolSizeRow -> {
                val sizes = intArrayOf(0, 2, 4, 8)
                val labels = arrayOf<CharSequence>("Выключен (0)", "2", "4 (по умолчанию)", "8")
                showDialog(
                    AlertDialog.Builder(activity)
                        .setTitle("Размер WS-пула")
                        .setItems(labels) { _, which ->
                            BalgramConfig.setTgWsPoolSize(sizes[which])
                            listAdapter?.notifyItemChanged(poolSizeRow)
                            TgWsProxyManager.onSettingsChanged(restartEngine = false)
                        }
                        .create()
                )
            }
            wifiRouteRow -> showRoutePicker("Маршрут для Wi-Fi", BalgramConfig.getTgWsWifiRoute()) { selected ->
                BalgramConfig.setTgWsWifiRoute(selected)
                listAdapter?.notifyItemChanged(wifiRouteRow)
                TgWsProxyManager.onSettingsChanged(restartEngine = false)
            }
            mobileRouteRow -> showRoutePicker("Маршрут для мобильной сети", BalgramConfig.getTgWsMobileRoute()) { selected ->
                BalgramConfig.setTgWsMobileRoute(selected)
                listAdapter?.notifyItemChanged(mobileRouteRow)
                TgWsProxyManager.onSettingsChanged(restartEngine = false)
            }
            fallbackRouteRow -> showRoutePicker("Резервный маршрут (Fallback)", BalgramConfig.getTgWsFallbackRoute()) { selected ->
                BalgramConfig.setTgWsFallbackRoute(selected)
                listAdapter?.notifyItemChanged(fallbackRouteRow)
                TgWsProxyManager.onSettingsChanged(restartEngine = false)
            }
            tcpFallbackRow -> {
                val next = !BalgramConfig.isTgWsTcpFallback()
                BalgramConfig.setTgWsTcpFallback(next)
                (view as? TextCheckCell)?.setChecked(next)
            }
            cfEnabledRow -> {
                val next = !BalgramConfig.isTgWsCloudflareEnabled()
                BalgramConfig.setTgWsCloudflareEnabled(next)
                (view as? TextCheckCell)?.setChecked(next)
                TgWsProxyManager.onSettingsChanged(restartEngine = false)
            }
            cfDomainsRow -> showTextInputDialog(
                title = "Прокси-домены Cloudflare",
                initial = BalgramConfig.getTgWsCloudflareDomains(),
                hint = "Оставьте пустым для встроенного пула",
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            ) { value ->
                try {
                    val normalized = TgWsProxyRoutes.normalizeDomains(value)
                    BalgramConfig.setTgWsCloudflareDomains(normalized)
                    listAdapter?.notifyItemChanged(cfDomainsRow)
                    TgWsProxyManager.onSettingsChanged(restartEngine = false)
                    null
                } catch (e: IllegalArgumentException) {
                    e.message ?: "Некорректный список доменов"
                }
            }
            cfWorkerUrlRow -> showTextInputDialog(
                title = "URL Cloudflare Worker",
                initial = BalgramConfig.getTgWsCfWorkerUrl(),
                hint = "https://your-worker.workers.dev",
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            ) { value ->
                BalgramConfig.setTgWsCfWorkerUrl(value.trim())
                listAdapter?.notifyItemChanged(cfWorkerUrlRow)
                TgWsProxyManager.onSettingsChanged(restartEngine = false)
                null
            }
            cfWorkerPathRow -> showTextInputDialog(
                title = "Путь Cloudflare Worker",
                initial = BalgramConfig.getTgWsCfWorkerPath(),
                hint = "Необязательно (например: tg)",
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            ) { value ->
                BalgramConfig.setTgWsCfWorkerPath(value.trim())
                listAdapter?.notifyItemChanged(cfWorkerPathRow)
                TgWsProxyManager.onSettingsChanged(restartEngine = false)
                null
            }
            cfWorkerSecretRow -> showTextInputDialog(
                title = "Секрет / токен Worker",
                initial = BalgramConfig.getTgWsCfWorkerSecret(),
                hint = "Необязательно",
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            ) { value ->
                BalgramConfig.setTgWsCfWorkerSecret(value.trim())
                listAdapter?.notifyItemChanged(cfWorkerSecretRow)
                TgWsProxyManager.onSettingsChanged(restartEngine = false)
                null
            }
            disableOnVpnRow -> {
                val next = !BalgramConfig.isTgWsDisableOnVpn()
                BalgramConfig.setTgWsDisableOnVpn(next)
                (view as? TextCheckCell)?.setChecked(next)
                TgWsProxyManager.onSettingsChanged(restartEngine = false)
            }
            disableOnWifiRow -> {
                val next = !BalgramConfig.isTgWsDisableOnWifi()
                BalgramConfig.setTgWsDisableOnWifi(next)
                (view as? TextCheckCell)?.setChecked(next)
                TgWsProxyManager.onSettingsChanged(restartEngine = false)
            }
            disableOnMobileRow -> {
                val next = !BalgramConfig.isTgWsDisableOnMobile()
                BalgramConfig.setTgWsDisableOnMobile(next)
                (view as? TextCheckCell)?.setChecked(next)
                TgWsProxyManager.onSettingsChanged(restartEngine = false)
            }
            restoreOnNetChangeRow -> {
                val next = !BalgramConfig.isTgWsRestoreOnNetChange()
                BalgramConfig.setTgWsRestoreOnNetChange(next)
                (view as? TextCheckCell)?.setChecked(next)
            }
            stockProxySettingsRow -> {
                presentFragment(ProxyListActivity())
            }
            checkConnectionRow -> {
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
            loggingEnabledRow -> {
                val next = !BalgramConfig.isTgWsLoggingEnabled()
                BalgramConfig.setTgWsLoggingEnabled(next)
                (view as? TextCheckCell)?.setChecked(next)
                if (next) {
                    TgWsProxyLogger.i("UI", "Logging enabled")
                }
            }
            viewLogsRow -> {
                showScrollableTextDialog("Журнал TgWsProxy", TgWsProxyLogger.getLogsText())
            }
            exportLogsRow -> {
                val ok = TgWsProxyLogger.shareLog(activity)
                if (!ok) {
                    Toast.makeText(activity, "Не удалось экспортировать журнал", Toast.LENGTH_SHORT).show()
                }
            }
            clearLogsRow -> {
                TgWsProxyLogger.clear()
                Toast.makeText(activity, "Журнал очищен", Toast.LENGTH_SHORT).show()
            }
        }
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
            textSize = 13f
            setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText))
            setTextIsSelectable(true)
            setPadding(AndroidUtilities.dp(20f), AndroidUtilities.dp(12f), AndroidUtilities.dp(20f), AndroidUtilities.dp(12f))
        }
        val scrollView = ScrollView(activity).apply {
            addView(textView)
        }
        showDialog(
            AlertDialog.Builder(activity)
                .setTitle(title)
                .setView(scrollView)
                .setPositiveButton("OK", null)
                .create()
        )
    }

    private fun formatShort(value: String, fallback: String): String {
        if (value.isBlank()) return fallback
        return if (value.length > 26) value.take(23) + "..." else value
    }

    private inner class ListAdapter(private val context: Context) : RecyclerListView.SelectionAdapter() {
        private val TYPE_HEADER = 0
        private val TYPE_CHECK = 1
        private val TYPE_SETTINGS = 2
        private val TYPE_SHADOW = 3
        private val TYPE_INFO = 4

        override fun getItemCount(): Int = rowCount

        override fun isEnabled(holder: RecyclerView.ViewHolder): Boolean {
            return when (holder.itemViewType) {
                TYPE_CHECK, TYPE_SETTINGS -> true
                else -> false
            }
        }

        override fun getItemViewType(position: Int): Int {
            return when (position) {
                mainHeaderRow, connHeaderRow, routesHeaderRow, cfHeaderRow, autoDisableHeaderRow, diagHeaderRow -> TYPE_HEADER
                enabledRow, autoStartRow, tcpFallbackRow, cfEnabledRow,
                disableOnVpnRow, disableOnWifiRow, disableOnMobileRow, restoreOnNetChangeRow, loggingEnabledRow -> TYPE_CHECK
                mainShadowRow, connShadowRow, routesShadowRow, cfShadowRow, diagShadowRow -> TYPE_SHADOW
                autoDisableInfoRow -> TYPE_INFO
                else -> TYPE_SETTINGS
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val view: View = when (viewType) {
                TYPE_HEADER -> HeaderCell(context).apply {
                    setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite))
                }
                TYPE_CHECK -> TextCheckCell(context).apply {
                    setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite))
                }
                TYPE_SETTINGS -> TextSettingsCell(context).apply {
                    setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite))
                }
                TYPE_SHADOW -> ShadowSectionCell(context)
                else -> TextInfoPrivacyCell(context).apply {
                    setPadding(AndroidUtilities.dp(21f), AndroidUtilities.dp(10f), AndroidUtilities.dp(21f), AndroidUtilities.dp(10f))
                }
            }
            view.layoutParams = RecyclerView.LayoutParams(
                RecyclerView.LayoutParams.MATCH_PARENT,
                RecyclerView.LayoutParams.WRAP_CONTENT
            )
            return RecyclerListView.Holder(view)
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            when (position) {
                // Основные
                mainHeaderRow -> (holder.itemView as HeaderCell).setText("Основные")
                enabledRow -> (holder.itemView as TextCheckCell).setTextAndCheck("Включить TgWsProxy", BalgramConfig.isTgWsEnabled(), true)
                autoStartRow -> (holder.itemView as TextCheckCell).setTextAndCheck("Автозапуск при старте", BalgramConfig.isTgWsAutoStart(), true)
                statusRow -> (holder.itemView as TextSettingsCell).setTextAndValue("Статус подключения", TgWsProxyManager.getStatusSummary(), false)

                // Настройки подключения
                connHeaderRow -> (holder.itemView as HeaderCell).setText("Настройки подключения")
                localIpRow -> (holder.itemView as TextSettingsCell).setTextAndValue("Локальный IP-адрес", BalgramConfig.getTgWsLocalIp(), true)
                localPortRow -> (holder.itemView as TextSettingsCell).setTextAndValue("Локальный порт", BalgramConfig.getTgWsLocalPort().toString(), true)
                poolSizeRow -> {
                    val pool = BalgramConfig.getTgWsPoolSize()
                    (holder.itemView as TextSettingsCell).setTextAndValue("Размер WS-пула", if (pool == 0) "Выкл" else pool.toString(), false)
                }

                // Маршруты
                routesHeaderRow -> (holder.itemView as HeaderCell).setText("Маршруты")
                wifiRouteRow -> (holder.itemView as TextSettingsCell).setTextAndValue("Wi-Fi", TgWsProxyRoutes.RouteMode.fromKey(BalgramConfig.getTgWsWifiRoute()).title, true)
                mobileRouteRow -> (holder.itemView as TextSettingsCell).setTextAndValue("Мобильная сеть", TgWsProxyRoutes.RouteMode.fromKey(BalgramConfig.getTgWsMobileRoute()).title, true)
                fallbackRouteRow -> (holder.itemView as TextSettingsCell).setTextAndValue("Резервный", TgWsProxyRoutes.RouteMode.fromKey(BalgramConfig.getTgWsFallbackRoute()).title, true)
                tcpFallbackRow -> (holder.itemView as TextCheckCell).setTextAndCheck("Прямой TCP fallback", BalgramConfig.isTgWsTcpFallback(), false)

                // Cloudflare
                cfHeaderRow -> (holder.itemView as HeaderCell).setText("Cloudflare")
                cfEnabledRow -> (holder.itemView as TextCheckCell).setTextAndCheck("Использовать Cloudflare", BalgramConfig.isTgWsCloudflareEnabled(), true)
                cfDomainsRow -> (holder.itemView as TextSettingsCell).setTextAndValue("Прокси-домены", formatShort(BalgramConfig.getTgWsCloudflareDomains(), "Авто (встроенный пул)"), true)
                cfWorkerUrlRow -> (holder.itemView as TextSettingsCell).setTextAndValue("URL Cloudflare Worker", formatShort(BalgramConfig.getTgWsCfWorkerUrl(), "Не задан"), true)
                cfWorkerPathRow -> (holder.itemView as TextSettingsCell).setTextAndValue("Путь Worker", formatShort(BalgramConfig.getTgWsCfWorkerPath(), "По умолчанию"), true)
                cfWorkerSecretRow -> (holder.itemView as TextSettingsCell).setTextAndValue(
                    "Секрет Worker",
                    if (BalgramConfig.getTgWsCfWorkerSecret().isBlank()) "Не задан" else "••••••",
                    false
                )

                // Авто-отключение и прокси Telegram
                autoDisableHeaderRow -> (holder.itemView as HeaderCell).setText("Прокси Telegram и авто-отключение")
                disableOnVpnRow -> (holder.itemView as TextCheckCell).setTextAndCheck("Отключать при активном VPN", BalgramConfig.isTgWsDisableOnVpn(), true)
                disableOnWifiRow -> (holder.itemView as TextCheckCell).setTextAndCheck("Отключать на Wi-Fi", BalgramConfig.isTgWsDisableOnWifi(), true)
                disableOnMobileRow -> (holder.itemView as TextCheckCell).setTextAndCheck("Отключать на мобильной сети", BalgramConfig.isTgWsDisableOnMobile(), true)
                restoreOnNetChangeRow -> (holder.itemView as TextCheckCell).setTextAndCheck("Возвращать при смене сети", BalgramConfig.isTgWsRestoreOnNetChange(), true)
                stockProxySettingsRow -> (holder.itemView as TextSettingsCell).setText("Стандартные настройки прокси Telegram", false)
                autoDisableInfoRow -> (holder.itemView as TextInfoPrivacyCell).setText(
                    "Когда TgWsProxy выключен или автоматически поставлен на паузу, сетевой стек работает " +
                        "на 100% как стоковый Telegram (с вашими обычными настройками прокси, если они включены)."
                )

                // Диагностика и логи
                diagHeaderRow -> (holder.itemView as HeaderCell).setText("Диагностика и логи")
                checkConnectionRow -> (holder.itemView as TextSettingsCell).setText("Проверить соединение", true)
                loggingEnabledRow -> (holder.itemView as TextCheckCell).setTextAndCheck("Вести журнал работы", BalgramConfig.isTgWsLoggingEnabled(), true)
                viewLogsRow -> (holder.itemView as TextSettingsCell).setText("Показать журнал", true)
                exportLogsRow -> (holder.itemView as TextSettingsCell).setText("Экспорт журнала (.txt)", true)
                clearLogsRow -> (holder.itemView as TextSettingsCell).setText("Очистить журнал", false)
            }
        }
    }
}
