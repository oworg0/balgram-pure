package com.balgram.pure.pillstack

import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.i18n.BalgramLocale
import org.json.JSONArray
import org.json.JSONObject
import org.telegram.messenger.AndroidUtilities
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArraySet
import java.util.concurrent.Executors
import kotlin.math.abs

/**
 * Storage, background HTTP fetcher, JSON extractor, local telemetry provider,
 * and condition evaluator for balGram Pure Pill Stack.
 */
object PillStackManager {

    private const val KEY_ENABLED = "pure_pillstack_enabled"
    private const val KEY_INFINITE_LOOP = "pure_pillstack_infinite_loop"
    private const val KEY_WIDGETS_JSON = "pure_pillstack_widgets_json"
    private const val KEY_CACHE_JSON = "pure_pillstack_cache_json"
    private const val KEY_SELECTED_INDEX = "pure_pillstack_selected_index"

    private const val CONNECT_TIMEOUT_MS = 5000
    private const val READ_TIMEOUT_MS = 5000
    private const val MAX_BODY_BYTES = 128 * 1024

    // Default Moscow coordinates as neutral fallback when no custom location is configured.
    private const val DEFAULT_LAT = "55.7558"
    private const val DEFAULT_LON = "37.6173"

    interface Listener {
        fun onPillStackChanged()
    }

    private val listeners = CopyOnWriteArraySet<Listener>()
    private val runtimeStates = ConcurrentHashMap<String, PillRuntimeState>()
    private val inFlight = ConcurrentHashMap.newKeySet<String>()

    private val executor = Executors.newFixedThreadPool(2) { r ->
        Thread(r, "BalgramPillStack").apply { isDaemon = true }
    }

    @Volatile
    private var loaded = false

    @Volatile
    private var widgetsCache: MutableList<PillWidget> = ArrayList()

    @JvmStatic
    fun addListener(listener: Listener) {
        listeners.add(listener)
    }

    @JvmStatic
    fun removeListener(listener: Listener) {
        listeners.remove(listener)
    }

    private fun notifyChanged() {
        AndroidUtilities.runOnUIThread {
            for (l in listeners) {
                try {
                    l.onPillStackChanged()
                } catch (_: Throwable) {
                }
            }
        }
    }

    @JvmStatic
    fun isEnabled(): Boolean =
        if (BalgramConfig.isInitialized()) BalgramConfig.getBoolean(KEY_ENABLED, false) else false

    @JvmStatic
    fun setEnabled(enabled: Boolean) {
        if (!BalgramConfig.isInitialized()) return
        BalgramConfig.setBoolean(KEY_ENABLED, enabled)
        notifyChanged()
    }

    @JvmStatic
    fun isInfiniteLoop(): Boolean =
        if (BalgramConfig.isInitialized()) BalgramConfig.getBoolean(KEY_INFINITE_LOOP, true) else true

    @JvmStatic
    fun setInfiniteLoop(enabled: Boolean) {
        if (!BalgramConfig.isInitialized()) return
        BalgramConfig.setBoolean(KEY_INFINITE_LOOP, enabled)
        notifyChanged()
    }

    @JvmStatic
    fun getSelectedIndex(): Int =
        if (BalgramConfig.isInitialized()) BalgramConfig.getInt(KEY_SELECTED_INDEX, 0).coerceAtLeast(0) else 0

    @JvmStatic
    fun setSelectedIndex(index: Int) {
        if (!BalgramConfig.isInitialized()) return
        BalgramConfig.setInt(KEY_SELECTED_INDEX, index.coerceAtLeast(0))
        notifyChanged()
    }

    @Synchronized
    private fun ensureLoaded() {
        if (loaded) return
        if (!BalgramConfig.isInitialized()) return
        loaded = true
        val raw = BalgramConfig.getString(KEY_WIDGETS_JSON, "")
        if (raw.isBlank()) {
            widgetsCache = PillStackPresets.createDefaultPresets().toMutableList()
            persistWidgetsLocked()
        } else {
            val parsed = ArrayList<PillWidget>()
            try {
                val arr = JSONArray(raw)
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { parsed.add(PillWidget.fromJson(it)) }
                }
            } catch (_: Throwable) {
            }
            widgetsCache = if (parsed.isEmpty() && raw == "[]") {
                ArrayList()
            } else if (parsed.isEmpty()) {
                PillStackPresets.createDefaultPresets().toMutableList()
            } else {
                parsed
            }
        }
        loadDiskCacheLocked()
    }

    private fun persistWidgetsLocked() {
        if (!BalgramConfig.isInitialized()) return
        val arr = JSONArray()
        widgetsCache.forEach { arr.put(it.toJson()) }
        BalgramConfig.setString(KEY_WIDGETS_JSON, arr.toString())
    }

    private fun loadDiskCacheLocked() {
        if (!BalgramConfig.isInitialized()) return
        val raw = BalgramConfig.getString(KEY_CACHE_JSON, "")
        if (raw.isBlank()) return
        try {
            val obj = JSONObject(raw)
            val keys = obj.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                obj.optJSONObject(id)?.let {
                    runtimeStates[id] = PillRuntimeState.fromCacheJson(it)
                }
            }
        } catch (_: Throwable) {
        }
    }

    private fun saveDiskCache() {
        if (!BalgramConfig.isInitialized()) return
        try {
            val obj = JSONObject()
            runtimeStates.forEach { (id, state) ->
                if (state.updatedAtMs > 0L) {
                    obj.put(id, state.toCacheJson())
                }
            }
            BalgramConfig.setString(KEY_CACHE_JSON, obj.toString())
        } catch (_: Throwable) {
        }
    }

    @JvmStatic
    @Synchronized
    fun getAllWidgets(): List<PillWidget> {
        ensureLoaded()
        return widgetsCache.toList()
    }

    @JvmStatic
    @Synchronized
    fun getActiveWidgets(): List<PillWidget> {
        ensureLoaded()
        return widgetsCache.filter { it.active }
    }

    @JvmStatic
    @Synchronized
    fun getHiddenWidgets(): List<PillWidget> {
        ensureLoaded()
        return widgetsCache.filter { !it.active }
    }

    @JvmStatic
    @Synchronized
    fun getWidgetById(id: String): PillWidget? {
        ensureLoaded()
        return widgetsCache.firstOrNull { it.id == id }
    }

    @JvmStatic
    @Synchronized
    fun replaceAllOrdered(active: List<PillWidget>, hidden: List<PillWidget>) {
        ensureLoaded()
        val updated = ArrayList<PillWidget>(active.size + hidden.size)
        active.forEach { updated.add(it.copy(active = true)) }
        hidden.forEach { updated.add(it.copy(active = false)) }
        widgetsCache = updated
        persistWidgetsLocked()
        notifyChanged()
    }

    @JvmStatic
    @Synchronized
    fun upsertWidget(widget: PillWidget) {
        ensureLoaded()
        val idx = widgetsCache.indexOfFirst { it.id == widget.id }
        if (idx >= 0) {
            widgetsCache[idx] = widget
        } else {
            if (widget.active) {
                widgetsCache.add(0, widget)
            } else {
                widgetsCache.add(widget)
            }
        }
        persistWidgetsLocked()
        notifyChanged()
        refreshWidget(widget, force = true)
    }

    @JvmStatic
    @Synchronized
    fun deleteWidget(id: String) {
        ensureLoaded()
        widgetsCache.removeAll { it.id == id }
        runtimeStates.remove(id)
        persistWidgetsLocked()
        saveDiskCache()
        notifyChanged()
    }

    @JvmStatic
    @Synchronized
    fun setWidgetActive(id: String, active: Boolean) {
        ensureLoaded()
        val idx = widgetsCache.indexOfFirst { it.id == id }
        if (idx < 0) return
        val w = widgetsCache.removeAt(idx).copy(active = active)
        if (active) {
            val insertAt = widgetsCache.indexOfFirst { !it.active }.let { if (it < 0) widgetsCache.size else it }
            widgetsCache.add(insertAt, w)
        } else {
            widgetsCache.add(w)
        }
        persistWidgetsLocked()
        notifyChanged()
        if (active) refreshWidget(w, force = false)
    }

    @JvmStatic
    @Synchronized
    fun getState(widget: PillWidget): PillRuntimeState {
        ensureLoaded()
        val existing = runtimeStates[widget.id]
        if (widget.sourceType == PillSourceType.NONE) {
            val localState = evaluateLocalWidget(widget)
            val evaluated = applyConditions(widget, localState)
            runtimeStates[widget.id] = evaluated
            return evaluated
        }
        if (existing != null) {
            return applyConditions(widget, existing)
        }
        return PillRuntimeState(text = "—", colorArgb = widget.colorArgb, iconKey = widget.iconKey)
    }

    @JvmStatic
    fun refreshActiveIfStale() {
        if (!isEnabled()) return
        val actives = getActiveWidgets()
        actives.forEach { w -> refreshWidget(w, force = false) }
    }

    @JvmStatic
    fun refreshWidget(widget: PillWidget, force: Boolean = true, onDone: ((PillRuntimeState) -> Unit)? = null) {
        if (widget.sourceType == PillSourceType.NONE) {
            val state = applyConditions(widget, evaluateLocalWidget(widget))
            runtimeStates[widget.id] = state
            notifyChanged()
            AndroidUtilities.runOnUIThread { onDone?.invoke(state) }
            return
        }

        val urlTrimmed = widget.url.trim()
        if (urlTrimmed.isEmpty()) {
            val emptyState = applyConditions(
                widget,
                PillRuntimeState(text = "—", error = BalgramLocale.tr("URL не указан", "URL is empty"))
            )
            runtimeStates[widget.id] = emptyState
            notifyChanged()
            AndroidUtilities.runOnUIThread { onDone?.invoke(emptyState) }
            return
        }

        val cached = runtimeStates[widget.id]
        val now = System.currentTimeMillis()
        if (!force && cached != null && cached.updatedAtMs > 0L) {
            val intervalMs = widget.refreshIntervalSec.toLong() * 1000L
            if (intervalMs == 0L || now - cached.updatedAtMs < intervalMs) {
                AndroidUtilities.runOnUIThread { onDone?.invoke(applyConditions(widget, cached)) }
                return
            }
        }

        if (!inFlight.add(widget.id)) return
        val loadingState = (cached ?: PillRuntimeState()).copy(isLoading = true)
        runtimeStates[widget.id] = loadingState
        notifyChanged()

        executor.execute {
            val result = executeHttpWidget(widget)
            val evaluated = applyConditions(widget, result)
            runtimeStates[widget.id] = evaluated
            inFlight.remove(widget.id)
            saveDiskCache()
            notifyChanged()
            AndroidUtilities.runOnUIThread { onDone?.invoke(evaluated) }
        }
    }

    /**
     * Runs a one-off live test inside the widget editor without polluting saved state.
     */
    @JvmStatic
    fun testWidgetAsync(widget: PillWidget, callback: (PillRuntimeState) -> Unit) {
        if (widget.sourceType == PillSourceType.NONE) {
            val st = applyConditions(widget, evaluateLocalWidget(widget))
            AndroidUtilities.runOnUIThread { callback(st) }
            return
        }
        executor.execute {
            val st = applyConditions(widget, executeHttpWidget(widget))
            AndroidUtilities.runOnUIThread { callback(st) }
        }
    }

    private fun evaluateLocalWidget(widget: PillWidget): PillRuntimeState {
        val now = System.currentTimeMillis()
        val values = LinkedHashMap<String, String>()
        when (widget.presetKind) {
            PillPresetKind.MEMORY -> {
                val rt = Runtime.getRuntime()
                val usedMb = ((rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L)).coerceAtLeast(1L)
                val label = "${usedMb}MB"
                values["memory"] = label
                values["used_mb"] = usedMb.toString()
                values["response"] = label
            }
            PillPresetKind.PROXY -> {
                val on = BalgramConfig.isTgWsEnabled()
                val snap = try {
                    com.balgram.pure.network.TgWsProxyEngine.getSnapshot()
                } catch (_: Throwable) {
                    null
                }
                val ping = snap?.lastLatencyMs ?: -1L
                val running = snap?.state == com.balgram.pure.network.TgWsProxyEngine.State.RUNNING
                val label = when {
                    !on -> BalgramLocale.tr("Выкл", "Off")
                    ping > 0L -> "${ping}ms"
                    running -> BalgramLocale.tr("Вкл", "On")
                    else -> BalgramLocale.tr("…", "…")
                }
                values["proxy"] = label
                values["latency"] = if (ping > 0L) ping.toString() else "—"
                values["status_code"] = if (on && running) "200" else "0"
                values["response"] = label
            }
            PillPresetKind.COUNTDOWN -> {
                val target = if (widget.countdownTargetMs > 0L) widget.countdownTargetMs else now + 86400_000L
                val diff = target - now
                val label = formatCountdown(diff)
                values["countdown"] = label
                values["days"] = (diff / 86_400_000L).toString()
                values["response"] = label
            }
            else -> {
                values["response"] = widget.displayName(BalgramLocale.isRussian())
            }
        }
        values["updated"] = formatTimeHHmm(now)
        val rendered = renderTemplate(widget.template.ifBlank { "{response}" }, values, 200, 0L, now, values["response"].orEmpty())
        return PillRuntimeState(
            text = rendered.ifBlank { "—" },
            statusCode = values["status_code"]?.toIntOrNull() ?: 200,
            latencyMs = values["latency"]?.toLongOrNull() ?: 0L,
            updatedAtMs = now,
            values = values
        )
    }

    private fun executeHttpWidget(widget: PillWidget): PillRuntimeState {
        val now = System.currentTimeMillis()
        val rawUrl = widget.url.trim()
        if (rawUrl.isEmpty()) {
            return PillRuntimeState(text = "—", error = BalgramLocale.tr("URL не указан", "URL is empty"), updatedAtMs = now)
        }
        val resolvedUrlStr = substituteRequestTokens(rawUrl, widget.secrets)
        val parsedUrl = try {
            URL(resolvedUrlStr)
        } catch (_: Throwable) {
            return PillRuntimeState(text = "ERR", error = BalgramLocale.tr("Некорректный URL", "Invalid URL"), updatedAtMs = now)
        }
        val protocol = parsedUrl.protocol.lowercase(Locale.ROOT)
        if (protocol != "http" && protocol != "https") {
            return PillRuntimeState(text = "ERR", error = BalgramLocale.tr("Разрешены только HTTP/HTTPS", "Only HTTP/HTTPS allowed"), updatedAtMs = now)
        }
        val allowSecrets = protocol == "https" || isLocalHost(parsedUrl.host)
        val safeSecrets = if (allowSecrets) widget.secrets else emptyMap()
        val finalUrlStr = substituteRequestTokens(rawUrl, safeSecrets)

        val startMs = System.currentTimeMillis()
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(finalUrlStr).openConnection() as? HttpURLConnection)
                ?: return PillRuntimeState(text = "ERR", error = "Connection failed", updatedAtMs = now)
            conn.requestMethod = widget.method.key
            conn.connectTimeout = CONNECT_TIMEOUT_MS
            conn.readTimeout = READ_TIMEOUT_MS
            conn.useCaches = false
            conn.setRequestProperty("User-Agent", "balGram-Pure/1.0")
            conn.setRequestProperty("Accept", "application/json, text/plain, */*")

            widget.headers.forEach { (k, v) ->
                val hk = k.trim()
                if (hk.isNotEmpty()) {
                    val hv = substituteRequestTokens(v, safeSecrets)
                    conn.setRequestProperty(hk, hv)
                }
            }

            if (widget.method == PillHttpMethod.POST && widget.body.isNotEmpty()) {
                conn.doOutput = true
                if (!widget.headers.keys.any { it.equals("Content-Type", ignoreCase = true) }) {
                    conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                }
                val payload = substituteRequestTokens(widget.body, safeSecrets)
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { w ->
                    w.write(payload)
                    w.flush()
                }
            }

            val code = conn.responseCode
            val stream = if (code in 200..399) conn.inputStream else conn.errorStream
            val bodyStr = readLimited(stream)
            val latency = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)

            val values = LinkedHashMap<String, String>()
            values["status_code"] = code.toString()
            values["latency"] = latency.toString()
            values["updated"] = formatTimeHHmm(System.currentTimeMillis())
            values["response"] = bodyStr.trim().take(48)

            widget.extractors.forEach { ext ->
                val path = substituteRequestTokens(ext.jsonPath, emptyMap())
                val rawVal = extractJsonPath(bodyStr, path)
                if (rawVal != null) {
                    values[ext.name] = formatValue(rawVal, ext.format, ext.scale)
                }
            }

            val rendered = renderTemplate(
                template = widget.template.ifBlank { if (code in 200..299) "$code" else "ERR $code" },
                values = values,
                statusCode = code,
                latencyMs = latency,
                updatedAtMs = System.currentTimeMillis(),
                rawBody = bodyStr
            )

            PillRuntimeState(
                text = rendered.take(28).ifBlank { "—" },
                statusCode = code,
                latencyMs = latency,
                updatedAtMs = System.currentTimeMillis(),
                rawBody = bodyStr,
                error = if (code in 200..299) "" else "HTTP $code",
                isLoading = false,
                values = values
            )
        } catch (t: Throwable) {
            val latency = (System.currentTimeMillis() - startMs).coerceAtLeast(0L)
            PillRuntimeState(
                text = "ERR",
                statusCode = 0,
                latencyMs = latency,
                updatedAtMs = System.currentTimeMillis(),
                error = t.message ?: t.javaClass.simpleName,
                isLoading = false
            )
        } finally {
            try {
                conn?.disconnect()
            } catch (_: Throwable) {
            }
        }
    }

    private fun readLimited(stream: java.io.InputStream?): String {
        if (stream == null) return ""
        return try {
            BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { br ->
                val sb = StringBuilder()
                val buf = CharArray(2048)
                var total = 0
                while (total < MAX_BODY_BYTES) {
                    val n = br.read(buf, 0, minOf(buf.size, MAX_BODY_BYTES - total))
                    if (n <= 0) break
                    sb.append(buf, 0, n)
                    total += n
                }
                sb.toString()
            }
        } catch (_: Throwable) {
            ""
        }
    }

    private fun isLocalHost(host: String?): Boolean {
        val h = host?.lowercase(Locale.ROOT)?.trim().orEmpty()
        return h == "localhost" || h == "127.0.0.1" || h == "::1" || h.startsWith("10.") || h.startsWith("192.168.")
    }

    private fun substituteRequestTokens(input: String, secrets: Map<String, String>): String {
        var out = input
            .replace("{lang}", BalgramLocale.getLanguageCode())
            .replace("{currency}", BalgramLocale.getDefaultCurrencyCode())
            .replace("{lat}", DEFAULT_LAT)
            .replace("{lon}", DEFAULT_LON)
        if (secrets.isNotEmpty() && out.contains("{secret.")) {
            secrets.forEach { (k, v) ->
                out = out.replace("{secret.$k}", v)
            }
        }
        return out
    }

    private fun renderTemplate(
        template: String,
        values: Map<String, String>,
        statusCode: Int,
        latencyMs: Long,
        updatedAtMs: Long,
        rawBody: String
    ): String {
        var out = template
            .replace("{status_code}", if (statusCode > 0) statusCode.toString() else "—")
            .replace("{latency}", if (latencyMs > 0L) latencyMs.toString() else "—")
            .replace("{updated}", if (updatedAtMs > 0L) formatTimeHHmm(updatedAtMs) else "—")
            .replace("{response}", rawBody.trim().take(24))
        values.forEach { (k, v) ->
            out = out.replace("{$k}", v)
        }
        // Clean unresolved placeholders to dash if nothing else remains.
        if (out.contains('{') && out.contains('}')) {
            out = out.replace(Regex("\\{[^}]+\\}"), "—")
        }
        return out.trim()
    }

    private fun applyConditions(widget: PillWidget, state: PillRuntimeState): PillRuntimeState {
        var color = widget.colorArgb
        var icon = widget.iconKey
        var text = state.text

        for (cond in widget.conditions) {
            val candidate = when (cond.field) {
                "status_code" -> state.statusCode.toString()
                "latency" -> state.latencyMs.toString()
                "response" -> state.rawBody
                "text" -> state.text
                else -> state.values[cond.field] ?: ""
            }
            if (matchesCondition(candidate, cond.op, cond.value)) {
                if (cond.colorArgb != 0) color = cond.colorArgb
                if (cond.iconKey.isNotBlank()) icon = cond.iconKey
                if (cond.overrideText.isNotBlank()) text = cond.overrideText
                break
            }
        }
        return state.copy(text = text, colorArgb = color, iconKey = icon)
    }

    private fun matchesCondition(actualRaw: String, op: PillConditionOp, targetRaw: String): Boolean {
        val actual = actualRaw.trim()
        val target = targetRaw.trim()
        if (op == PillConditionOp.CONTAINS) {
            return actual.contains(target, ignoreCase = true)
        }
        val aNum = actual.replace(",", ".").replace(Regex("[^0-9.-]"), "").toDoubleOrNull()
        val tNum = target.replace(",", ".").replace(Regex("[^0-9.-]"), "").toDoubleOrNull()
        if (aNum != null && tNum != null) {
            return when (op) {
                PillConditionOp.LT -> aNum < tNum
                PillConditionOp.LTE -> aNum <= tNum
                PillConditionOp.GT -> aNum > tNum
                PillConditionOp.GTE -> aNum >= tNum
                PillConditionOp.EQ -> abs(aNum - tNum) < 1e-9
                PillConditionOp.NEQ -> abs(aNum - tNum) >= 1e-9
                else -> false
            }
        }
        return when (op) {
            PillConditionOp.EQ -> actual.equals(target, ignoreCase = true)
            PillConditionOp.NEQ -> !actual.equals(target, ignoreCase = true)
            else -> false
        }
    }

    @JvmStatic
    fun extractJsonPath(jsonStr: String, path: String): String? {
        if (jsonStr.isBlank() || path.isBlank()) return null
        return try {
            var current: Any? = if (jsonStr.trimStart().startsWith("[")) JSONArray(jsonStr) else JSONObject(jsonStr)
            val parts = path.split('.').map { it.trim() }.filter { it.isNotEmpty() }
            for (part in parts) {
                current = when (current) {
                    is JSONObject -> {
                        if (!current.has(part)) return null
                        current.opt(part)
                    }
                    is JSONArray -> {
                        val idx = part.toIntOrNull() ?: return null
                        if (idx < 0 || idx >= current.length()) return null
                        current.opt(idx)
                    }
                    else -> return null
                }
            }
            when (current) {
                null, JSONObject.NULL -> null
                else -> current.toString()
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun formatValue(raw: String, format: PillValueFormat, scale: Double): String {
        val num = raw.toDoubleOrNull()?.let { it * scale }
        return when (format) {
            PillValueFormat.RAW -> if (scale != 1.0 && num != null) formatNumber(num) else raw
            PillValueFormat.NUMBER -> if (num != null) formatNumber(num) else raw
            PillValueFormat.INT -> if (num != null) num.toLong().toString() else raw
            PillValueFormat.COMPACT -> if (num != null) formatCompact(num) else raw
            PillValueFormat.CURRENCY_USD -> if (num != null) "$${formatCompactOrNumber(num)}" else raw
            PillValueFormat.CURRENCY_RUB -> if (num != null) "${formatCompactOrNumber(num)} ₽" else raw
            PillValueFormat.PERCENT -> if (num != null) "${formatNumber(num)}%" else raw
            PillValueFormat.TEMP_C -> if (num != null) "${num.toInt()}°" else raw
        }
    }

    private fun formatNumber(n: Double): String {
        val a = abs(n)
        return when {
            a >= 1000.0 -> String.format(Locale.US, "%.0f", n)
            a >= 10.0 -> String.format(Locale.US, "%.1f", n).removeSuffix(".0")
            else -> String.format(Locale.US, "%.2f", n).trimEnd('0').trimEnd('.')
        }
    }

    private fun formatCompactOrNumber(n: Double): String = if (abs(n) >= 1000.0) formatCompact(n) else formatNumber(n)

    private fun formatCompact(n: Double): String {
        val a = abs(n)
        return when {
            a >= 1_000_000_000.0 -> String.format(Locale.US, "%.1fB", n / 1_000_000_000.0)
            a >= 1_000_000.0 -> String.format(Locale.US, "%.1fM", n / 1_000_000.0)
            a >= 1_000.0 -> String.format(Locale.US, "%.1fK", n / 1_000.0)
            else -> formatNumber(n)
        }
    }

    private fun formatCountdown(diffMs: Long): String {
        val absMs = abs(diffMs)
        val days = absMs / 86_400_000L
        val hours = (absMs % 86_400_000L) / 3_600_000L
        val prefix = if (diffMs < 0) "-" else ""
        return when {
            days > 0L -> if (BalgramLocale.isRussian()) "${prefix}${days}д" else "${prefix}${days}d"
            hours > 0L -> if (BalgramLocale.isRussian()) "${prefix}${hours}ч" else "${prefix}${hours}h"
            else -> {
                val mins = (absMs / 60_000L).coerceAtLeast(1L)
                if (BalgramLocale.isRussian()) "${prefix}${mins}м" else "${prefix}${mins}m"
            }
        }
    }

    private fun formatTimeHHmm(ts: Long): String {
        return try {
            SimpleDateFormat("HH:mm", Locale.US).format(Date(ts))
        } catch (_: Throwable) {
            "—"
        }
    }
}
