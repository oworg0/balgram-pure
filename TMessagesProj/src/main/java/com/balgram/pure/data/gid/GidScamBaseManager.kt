package com.balgram.pure.data.gid

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.net.Uri
import android.text.TextPaint
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.ui.theme.PureNicknameBadgeDrawable
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.UserObject
import org.telegram.tgnet.TLRPC
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.SimpleTextView
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.ChatAvatarContainer
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.concurrent.CopyOnWriteArraySet
import java.util.concurrent.Executors

/**
 * Local cache manager for @GID_ScamBase IDs stored strictly under context.filesDir/gid_scambase/.
 * No database or heavy asset is bundled into the APK.
 */
object GidScamBaseManager {
    private const val CACHE_DIR_NAME = "gid_scambase"
    private const val CACHE_FILE_NAME = "scambase_cache.tsv"
    private const val MAX_DOWNLOAD_BYTES = 25 * 1024 * 1024 // 25 MB safety cap
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 30_000
    private const val AUTO_UPDATE_STARTUP_DELAY_MS = 3_500L
    private const val AUTO_UPDATE_COOLDOWN_MS = 30L * 60L * 1000L // 30 min cooldown

    const val STATUS_UP_TO_DATE = "up_to_date"
    const val STATUS_UPDATED = "updated"
    const val STATUS_NETWORK_ERROR = "network_error"

    // Legacy persisted Russian status values for backward compatibility with existing prefs
    private const val LEGACY_STATUS_UP_TO_DATE = "\u0410\u043A\u0442\u0443\u0430\u043B\u044C\u043D\u043E"
    private const val LEGACY_STATUS_UPDATED = "\u041E\u0431\u043D\u043E\u0432\u043B\u0435\u043D\u043E"
    private const val LEGACY_STATUS_NETWORK_ERROR = "\u041E\u0448\u0438\u0431\u043A\u0430 \u0441\u0435\u0442\u0438"

    const val BADGE_COLOR_DEFAULT = 0xFFD9383A.toInt()

    fun interface Listener {
        fun onCacheUpdated(count: Int, lastUpdatedMillis: Long)
    }

    interface OperationCallback {
        fun onSuccess(importedCount: Int, notModified: Boolean)
        fun onError(message: String)
    }

    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "balgram-gid-cache").apply { isDaemon = true }
    }

    private val listeners = CopyOnWriteArraySet<Listener>()

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var cacheFile: File? = null

    /**
     * Maps user_id -> reason (empty string when present without description).
     * Swapped atomically after background load/import/download for lock-free UI reads.
     */
    @Volatile
    private var entriesMap: Map<Long, String> = emptyMap()

    @Volatile
    private var isLoading = false

    @JvmStatic
    fun init(context: Context) {
        if (appContext != null) return
        synchronized(this) {
            if (appContext != null) return
            val ctx = context.applicationContext
            appContext = ctx
            val dir = File(ctx.filesDir, CACHE_DIR_NAME)
            if (!dir.exists()) {
                dir.mkdirs()
            }
            cacheFile = File(dir, CACHE_FILE_NAME)
            loadCacheAsync()
            scheduleAutoUpdateIfNeeded()
        }
    }

    private fun scheduleAutoUpdateIfNeeded() {
        AndroidUtilities.runOnUIThread({
            checkAutoUpdateOnLaunch()
        }, AUTO_UPDATE_STARTUP_DELAY_MS)
    }

    /**
     * Silently checks and updates the GiD ScamBase from the official built-in source
     * on app launch/resume, respecting a 30-minute cooldown (unless cache is empty).
     */
    @JvmStatic
    fun checkAutoUpdateOnLaunch() {
        if (!BalgramConfig.isInitialized() || !BalgramConfig.isGidEnabled() || !BalgramConfig.isGidAutoUpdateEnabled()) {
            return
        }
        if (isLoading) return
        val now = System.currentTimeMillis()
        val lastCheck = BalgramConfig.getGidLastCheck()
        val cacheMissing = entriesMap.isEmpty() && BalgramConfig.getGidCacheCount() == 0
        if (!cacheMissing && lastCheck > 0L && now - lastCheck < AUTO_UPDATE_COOLDOWN_MS) {
            return
        }
        downloadFromUrlInternal(BalgramConfig.DEFAULT_GID_URL, null)
    }

    @JvmStatic
    fun isLastStatusError(): Boolean {
        val status = BalgramConfig.getGidLastStatus()
        return status == STATUS_NETWORK_ERROR || status == LEGACY_STATUS_NETWORK_ERROR
    }

    @JvmStatic
    fun getStatusText(): String {
        if (isLoading) return BalgramLocale.tr("Обновление…", "Updating…")
        return when (val status = BalgramConfig.getGidLastStatus()) {
            STATUS_UP_TO_DATE, LEGACY_STATUS_UP_TO_DATE -> BalgramLocale.tr("Актуально", "Up to date")
            STATUS_UPDATED, LEGACY_STATUS_UPDATED -> BalgramLocale.tr("Обновлено", "Updated")
            STATUS_NETWORK_ERROR, LEGACY_STATUS_NETWORK_ERROR -> BalgramLocale.tr("Ошибка сети", "Network error")
            "" -> if (getCachedCount() > 0) {
                BalgramLocale.tr("Актуально", "Up to date")
            } else {
                BalgramLocale.tr("Не загружена", "Not loaded")
            }
            else -> status
        }
    }

    @JvmStatic
    fun getLastCheckMillis(): Long = BalgramConfig.getGidLastCheck()

    @JvmStatic
    fun formatLastCheck(): String = formatTimestamp(getLastCheckMillis(), BalgramLocale.tr("Не проверялась", "Never checked"))

    private fun formatTimestamp(ts: Long, emptyLabel: String): String {
        if (ts <= 0L) return emptyLabel
        return try {
            SimpleDateFormat("dd.MM.yyyy HH:mm", BalgramLocale.activeLocale()).format(Date(ts))
        } catch (_: Exception) {
            emptyLabel
        }
    }

    @JvmStatic
    fun addListener(listener: Listener) {
        listeners.add(listener)
    }

    @JvmStatic
    fun removeListener(listener: Listener) {
        listeners.remove(listener)
    }

    private fun notifyListeners() {
        val count = entriesMap.size
        val updated = BalgramConfig.getGidLastUpdated()
        AndroidUtilities.runOnUIThread {
            for (listener in listeners) {
                listener.onCacheUpdated(count, updated)
            }
        }
    }

    @JvmStatic
    fun getCacheDirectoryPath(): String = cacheFile?.parentFile?.absolutePath ?: "filesDir/$CACHE_DIR_NAME"

    @JvmStatic
    fun getCachedCount(): Int {
        val mem = entriesMap.size
        return if (mem > 0) mem else BalgramConfig.getGidCacheCount()
    }

    @JvmStatic
    fun getLastUpdatedMillis(): Long = BalgramConfig.getGidLastUpdated()

    @JvmStatic
    fun formatLastUpdated(): String = formatTimestamp(getLastUpdatedMillis(), BalgramLocale.tr("Не загружена", "Not loaded"))

    @JvmStatic
    fun isBusy(): Boolean = isLoading

    @JvmStatic
    fun isEnabled(): Boolean = BalgramConfig.isGidEnabled()

    @JvmStatic
    fun isScammer(userId: Long): Boolean {
        if (!BalgramConfig.isGidEnabled() || userId <= 0L) return false
        return entriesMap.containsKey(userId)
    }

    @JvmStatic
    fun getReason(userId: Long): String? {
        if (!BalgramConfig.isGidEnabled() || userId <= 0L) return null
        val reason = entriesMap[userId] ?: return null
        return reason.ifBlank { null }
    }

    private fun loadCacheAsync() {
        val file = cacheFile ?: return
        if (!file.exists()) {
            entriesMap = emptyMap()
            return
        }
        executor.execute {
            val loaded = HashMap<Long, String>()
            try {
                BufferedReader(InputStreamReader(FileInputStream(file), Charsets.UTF_8)).use { reader ->
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        val l = line ?: continue
                        if (l.isEmpty()) continue
                        val tabIdx = l.indexOf('\t')
                        val idStr = if (tabIdx >= 0) l.substring(0, tabIdx) else l
                        val id = idStr.trim().toLongOrNull() ?: continue
                        if (id <= 0L) continue
                        val reason = if (tabIdx >= 0 && tabIdx + 1 < l.length) {
                            l.substring(tabIdx + 1).replace("\\n", "\n").replace("\\t", "\t")
                        } else {
                            ""
                        }
                        loaded[id] = reason
                    }
                }
                entriesMap = loaded
                if (BalgramConfig.getGidCacheCount() != loaded.size) {
                    BalgramConfig.setGidCacheCount(loaded.size)
                }
                notifyListeners()
            } catch (_: Exception) {
                entriesMap = emptyMap()
            }
        }
    }

    private fun persistMap(map: Map<Long, String>) {
        val file = cacheFile ?: throw IllegalStateException("GidScamBaseManager is not initialized")
        val parent = file.parentFile
        if (parent != null && !parent.exists()) {
            parent.mkdirs()
        }
        val tmpFile = File(parent, "$CACHE_FILE_NAME.tmp")
        BufferedWriter(OutputStreamWriter(FileOutputStream(tmpFile), Charsets.UTF_8)).use { writer ->
            for ((id, reason) in map) {
                writer.write(id.toString())
                if (reason.isNotEmpty()) {
                    writer.write("\t")
                    writer.write(reason.replace('\n', ' ').replace('\r', ' ').replace('\t', ' '))
                }
                writer.newLine()
            }
        }
        if (file.exists()) {
            file.delete()
        }
        if (!tmpFile.renameTo(file)) {
            tmpFile.copyTo(file, overwrite = true)
            tmpFile.delete()
        }
        entriesMap = map
        BalgramConfig.setGidCacheCount(map.size)
        BalgramConfig.setGidLastUpdated(System.currentTimeMillis())
        notifyListeners()
    }

    @JvmStatic
    fun clearCache() {
        executor.execute {
            try {
                cacheFile?.let { if (it.exists()) it.delete() }
            } catch (_: Exception) {
            }
            entriesMap = emptyMap()
            BalgramConfig.setGidCacheCount(0)
            BalgramConfig.setGidLastUpdated(0L)
            BalgramConfig.setGidLastCheck(0L)
            BalgramConfig.setGidEtag("")
            BalgramConfig.setGidLastStatus("")
            notifyListeners()
        }
    }

    @JvmStatic
    fun importFromUri(context: Context, uri: Uri, callback: OperationCallback) {
        if (isLoading) {
            callback.onError(BalgramLocale.tr("Операция уже выполняется", "An operation is already in progress"))
            return
        }
        isLoading = true
        val resolver = context.applicationContext.contentResolver
        executor.execute {
            try {
                val content = resolver.openInputStream(uri)?.use { stream ->
                    readStreamWithLimit(stream, MAX_DOWNLOAD_BYTES)
                } ?: throw IllegalStateException(
                    BalgramLocale.tr("Не удалось открыть выбранный файл", "Could not open the selected file")
                )

                val parsed = parseEntries(content)
                if (parsed.isEmpty()) {
                    throw IllegalArgumentException(
                        BalgramLocale.tr(
                            "В файле не найдено ни одного корректного ID пользователя",
                            "No valid user IDs found in the file"
                        )
                    )
                }
                persistMap(parsed)
                BalgramConfig.setGidEtag("")
                BalgramConfig.setGidLastCheck(System.currentTimeMillis())
                BalgramConfig.setGidLastStatus(STATUS_UPDATED)
                isLoading = false
                notifyListeners()
                AndroidUtilities.runOnUIThread { callback.onSuccess(parsed.size, false) }
            } catch (e: Exception) {
                isLoading = false
                notifyListeners()
                val msg = e.message ?: BalgramLocale.tr("Ошибка импорта файла", "File import failed")
                AndroidUtilities.runOnUIThread { callback.onError(msg) }
            }
        }
    }

    @JvmStatic
    fun updateNow(callback: OperationCallback?) {
        downloadFromUrlInternal(BalgramConfig.DEFAULT_GID_URL, callback)
    }

    @JvmStatic
    fun downloadFromUrl(rawUrl: String, callback: OperationCallback) {
        // Strictly update only from the built-in official source.
        downloadFromUrlInternal(BalgramConfig.DEFAULT_GID_URL, callback)
    }

    private fun downloadFromUrlInternal(rawUrl: String, callback: OperationCallback?) {
        val urlStr = rawUrl.trim()
        if (urlStr.isEmpty() || (!urlStr.startsWith("https://") && !urlStr.startsWith("http://"))) {
            callback?.onError(
                BalgramLocale.tr(
                    "Укажите корректный URL (http:// или https://)",
                    "Enter a valid URL (http:// or https://)"
                )
            )
            return
        }
        if (isLoading) {
            callback?.onError(BalgramLocale.tr("Операция уже выполняется", "An operation is already in progress"))
            return
        }
        isLoading = true
        notifyListeners()
        executor.execute {
            var connection: HttpURLConnection? = null
            try {
                val hasLocalCache = cacheFile?.exists() == true && (entriesMap.isNotEmpty() || BalgramConfig.getGidCacheCount() > 0)
                val storedEtag = if (hasLocalCache) BalgramConfig.getGidEtag() else ""

                connection = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    instanceFollowRedirects = true
                    connectTimeout = CONNECT_TIMEOUT_MS
                    readTimeout = READ_TIMEOUT_MS
                    requestMethod = "GET"
                    setRequestProperty("Accept", "application/json, text/plain, */*")
                    setRequestProperty("User-Agent", "balGramPure/GiD-Client")
                    if (storedEtag.isNotEmpty()) {
                        setRequestProperty("If-None-Match", storedEtag)
                    }
                }
                val code = connection.responseCode
                if (code == HttpURLConnection.HTTP_NOT_MODIFIED) {
                    BalgramConfig.setGidLastCheck(System.currentTimeMillis())
                    BalgramConfig.setGidLastStatus(STATUS_UP_TO_DATE)
                    isLoading = false
                    notifyListeners()
                    if (callback != null) {
                        val count = getCachedCount()
                        AndroidUtilities.runOnUIThread { callback.onSuccess(count, true) }
                    }
                    return@execute
                }
                if (code !in 200..299) {
                    throw IllegalStateException(
                        BalgramLocale.trFmt("Сервер вернул HTTP %d", "Server returned HTTP %d", code)
                    )
                }
                val newEtag = connection.getHeaderField("ETag")?.trim()
                val content = connection.inputStream.use { stream ->
                    readStreamWithLimit(stream, MAX_DOWNLOAD_BYTES)
                }
                val parsed = parseEntries(content)
                if (parsed.isEmpty()) {
                    throw IllegalArgumentException(
                        BalgramLocale.tr(
                            "По ссылке не найдено корректных ID пользователей",
                            "No valid user IDs found at the link"
                        )
                    )
                }
                persistMap(parsed)
                BalgramConfig.setGidEtag(newEtag ?: "")
                BalgramConfig.setGidLastCheck(System.currentTimeMillis())
                BalgramConfig.setGidLastStatus(STATUS_UPDATED)
                isLoading = false
                notifyListeners()
                if (callback != null) {
                    AndroidUtilities.runOnUIThread { callback.onSuccess(parsed.size, false) }
                }
            } catch (e: Exception) {
                isLoading = false
                BalgramConfig.setGidLastStatus(STATUS_NETWORK_ERROR)
                notifyListeners()
                if (callback != null) {
                    val msg = e.message ?: BalgramLocale.tr("Ошибка загрузки базы", "Failed to download database")
                    AndroidUtilities.runOnUIThread { callback.onError(msg) }
                }
            } finally {
                connection?.disconnect()
            }
        }
    }

    private fun readStreamWithLimit(stream: InputStream, maxBytes: Int): String {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val read = stream.read(buffer)
            if (read <= 0) break
            total += read
            if (total > maxBytes) {
                throw IllegalArgumentException(
                    BalgramLocale.trFmt(
                        "Файл превышает допустимый размер (%d МБ)",
                        "File exceeds the maximum size (%d MB)",
                        maxBytes / (1024 * 1024)
                    )
                )
            }
            out.write(buffer, 0, read)
        }
        return String(out.toByteArray(), Charsets.UTF_8)
    }

    /**
     * Parses either JSON (.json) or line-based text (.txt) GiD ScamBase exports.
     */
    internal fun parseEntries(rawContent: String): Map<Long, String> {
        val trimmed = rawContent.removePrefix("\uFEFF").trim()
        if (trimmed.isEmpty()) return emptyMap()
        if (trimmed.startsWith("[") || trimmed.startsWith("{")) {
            val jsonParsed = tryParseJson(trimmed)
            if (jsonParsed.isNotEmpty()) return jsonParsed
        }
        return parsePlainText(trimmed)
    }

    private fun tryParseJson(text: String): Map<Long, String> {
        val out = HashMap<Long, String>()
        try {
            when (val root = JSONTokener(text).nextValue()) {
                is JSONArray -> parseJsonArray(root, out)
                is JSONObject -> {
                    val wrapperKeys = arrayOf("users", "ids", "entries", "data", "scammers", "list", "items")
                    var handledWrapper = false
                    for (key in wrapperKeys) {
                        val arr = root.optJSONArray(key)
                        if (arr != null) {
                            parseJsonArray(arr, out)
                            handledWrapper = true
                        }
                    }
                    if (!handledWrapper) {
                        val keys = root.keys()
                        while (keys.hasNext()) {
                            val key = keys.next()
                            val id = key.trim().toLongOrNull() ?: continue
                            if (id <= 0L) continue
                            val value = root.opt(key)
                            val reason = when (value) {
                                is String -> value.trim()
                                is JSONObject -> extractReason(value)
                                else -> ""
                            }
                            out[id] = reason
                        }
                    }
                }
            }
        } catch (_: Exception) {
            return emptyMap()
        }
        return out
    }

    private fun parseJsonArray(array: JSONArray, out: MutableMap<Long, String>) {
        for (i in 0 until array.length()) {
            val item = array.opt(i) ?: continue
            when (item) {
                is Number -> {
                    val id = item.toLong()
                    if (id > 0L) out.putIfAbsent(id, "")
                }
                is String -> {
                    val id = item.trim().toLongOrNull()
                    if (id != null && id > 0L) out.putIfAbsent(id, "")
                }
                is JSONObject -> {
                    val id = extractId(item)
                    if (id != null && id > 0L) {
                        out[id] = extractReason(item)
                    }
                }
            }
        }
    }

    private fun extractId(obj: JSONObject): Long? {
        val idKeys = arrayOf("id", "user_id", "userId", "uid", "telegram_id")
        for (key in idKeys) {
            if (!obj.has(key)) continue
            val value = obj.opt(key)
            val parsed = when (value) {
                is Number -> value.toLong()
                is String -> value.trim().toLongOrNull()
                else -> null
            }
            if (parsed != null && parsed > 0L) return parsed
        }
        return null
    }

    private fun extractReason(obj: JSONObject): String {
        val reasonKeys = arrayOf("reason", "description", "comment", "info", "tag", "note")
        for (key in reasonKeys) {
            val v = obj.optString(key, "").trim()
            if (v.isNotEmpty() && v != "null") return v
        }
        return ""
    }

    private fun parsePlainText(text: String): Map<Long, String> {
        val out = HashMap<Long, String>()
        text.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#") || line.startsWith("//")) return@forEach

            var idPart = line
            var reason = ""
            val sepIdx = line.indexOfFirst { it == '\t' || it == '|' || it == ';' || it == ',' || it == ':' || it == ' ' }
            if (sepIdx > 0) {
                idPart = line.substring(0, sepIdx).trim()
                reason = line.substring(sepIdx + 1).trim().trimStart(':', '|', '-', ' ')
            }
            val id = idPart.toLongOrNull()
            if (id != null && id > 0L) {
                if (!out.containsKey(id) || reason.isNotEmpty()) {
                    out[id] = reason
                }
            }
        }
        return out
    }

    /**
     * Minimal pill badge drawable displaying "GID" in a warning red tint.
     */
    @JvmStatic
    @JvmOverloads
    fun createBadgeDrawable(color: Int = BADGE_COLOR_DEFAULT): Drawable = GidBadgeDrawable(color)

    private class GidBadgeDrawable(private var color: Int) : Drawable() {
        private val label = "GID"
        private val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = AndroidUtilities.dp(9.5f).toFloat()
            typeface = AndroidUtilities.bold()
            this.color = color
        }
        private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = AndroidUtilities.dp(1f).toFloat()
            this.color = color
        }
        private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            this.color = Theme.multAlpha(color, 0.14f)
        }
        private val rect = RectF()
        private val widthPx = (textPaint.measureText(label) + AndroidUtilities.dp(10f)).toInt()
        private val heightPx = AndroidUtilities.dp(16f)

        override fun getIntrinsicWidth(): Int = widthPx

        override fun getIntrinsicHeight(): Int = heightPx

        override fun draw(canvas: Canvas) {
            val b = bounds
            val left = b.left + AndroidUtilities.dp(1f).toFloat()
            val top = b.exactCenterY() - heightPx / 2f + AndroidUtilities.dp(0.5f)
            val right = left + widthPx - AndroidUtilities.dp(2f)
            val bottom = top + heightPx - AndroidUtilities.dp(1f)
            rect.set(left, top, right, bottom)
            val radius = heightPx / 2f
            canvas.drawRoundRect(rect, radius, radius, bgPaint)
            canvas.drawRoundRect(rect, radius, radius, borderPaint)
            val textWidth = textPaint.measureText(label)
            val tx = rect.centerX() - textWidth / 2f
            val fm = textPaint.fontMetrics
            val ty = rect.centerY() - (fm.ascent + fm.descent) / 2f
            canvas.drawText(label, tx, ty, textPaint)
        }

        override fun setAlpha(alpha: Int) {
            textPaint.alpha = alpha
            borderPaint.alpha = alpha
            bgPaint.alpha = (alpha * 0.14f).toInt()
        }

        override fun setColorFilter(colorFilter: ColorFilter?) {
            textPaint.colorFilter = colorFilter
            borderPaint.colorFilter = colorFilter
            bgPaint.colorFilter = colorFilter
        }

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    @JvmStatic
    fun showDetailsDialog(fragment: BaseFragment?, userId: Long, displayName: String?) {
        val context = fragment?.parentActivity ?: return
        val reason = getReason(userId)
        val sb = StringBuilder()
        if (!displayName.isNullOrBlank()) {
            sb.append(BalgramLocale.tr("Пользователь: ", "User: ")).append(displayName).append('\n')
        }
        sb.append("ID: ").append(userId).append('\n')
        sb.append('\n')
        if (reason != null) {
            sb.append(BalgramLocale.tr("Причина: ", "Reason: ")).append(reason)
        } else {
            sb.append(
                BalgramLocale.tr(
                    "Причина не указана в локальной базе.",
                    "No reason listed in the local database."
                )
            )
        }
        sb.append(
            BalgramLocale.tr(
                "\n\nИсточник: локальный кэш @GID_ScamBase",
                "\n\nSource: local @GID_ScamBase cache"
            )
        )

        val dialog = AlertDialog.Builder(context)
            .setTitle(BalgramLocale.tr("Отметка GiD ScamBase", "GiD ScamBase flag"))
            .setMessage(sb.toString())
            .setPositiveButton(BalgramLocale.tr("Закрыть", "Close"), null)
            .create()
        fragment.showDialog(dialog)
    }

    @JvmStatic
    fun applyChatHeaderBadge(
        fragment: BaseFragment?,
        avatarContainer: ChatAvatarContainer?,
        user: TLRPC.User?
    ) {
        if (avatarContainer == null || user == null || UserObject.isUserSelf(user)) return
        val titleView = avatarContainer.titleTextView ?: return
        if (isScammer(user.id)) {
            val badge = if (BalgramConfig.isMinimalBadgesEnabled()) {
                PureNicknameBadgeDrawable.create(PureNicknameBadgeDrawable.Type.GID, sizeDp = 15.5f)
            } else {
                createBadgeDrawable()
            }
            titleView.setRightDrawable(badge)
            titleView.setRightDrawableOutside(true)
            titleView.setRightDrawableOnClick {
                showDetailsDialog(fragment, user.id, UserObject.getUserName(user))
            }
        }
    }

    @JvmStatic
    fun applyProfileHeaderBadge(
        fragment: BaseFragment?,
        nameTextView: SimpleTextView?,
        user: TLRPC.User?
    ) {
        if (nameTextView == null || user == null) return
        if (isScammer(user.id)) {
            val badge = if (BalgramConfig.isMinimalBadgesEnabled()) {
                PureNicknameBadgeDrawable.create(PureNicknameBadgeDrawable.Type.GID, sizeDp = 16.5f)
            } else {
                createBadgeDrawable()
            }
            nameTextView.setRightDrawable(badge)
            nameTextView.setRightDrawableOutside(true)
            nameTextView.setRightDrawableOnClick {
                showDetailsDialog(fragment, user.id, UserObject.getUserName(user))
            }
        }
    }

    @JvmStatic
    fun getStatusSummary(): String {
        if (!BalgramConfig.isGidEnabled()) return BalgramLocale.tr("Выкл.", "Off")
        val count = getCachedCount()
        return if (count > 0) "$count ID" else BalgramLocale.tr("База пуста", "Database empty")
    }
}
