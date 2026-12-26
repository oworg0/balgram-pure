package com.balgram.pure.badges

import android.content.Context
import android.graphics.drawable.Drawable
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.data.gid.GidScamBaseManager
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.ui.common.BalgramSettingsUi
import com.balgram.pure.ui.theme.PureDrawableFactory
import com.balgram.pure.ui.theme.PureThemePalette
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.R
import org.telegram.messenger.UserObject
import org.telegram.tgnet.TLRPC
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.BottomSheet
import org.telegram.ui.ActionBar.SimpleTextView
import org.telegram.ui.Components.AnimatedEmojiDrawable
import org.telegram.ui.Components.ChatAvatarContainer
import org.telegram.ui.Components.LayoutHelper
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.EnumMap
import java.util.Locale
import java.util.concurrent.CopyOnWriteArraySet
import java.util.concurrent.Executors

/**
 * Modular registry and presentation helper for balGram Pure brand badges.
 *
 * Resolution priority:
 * 1. Local hardcoded map [localBadges] (easy to edit for devs/official channels)
 * 2. Cached/fetched JSON registry [remoteBadges] loaded from filesDir
 *
 * Designed so a remote JSON endpoint can be plugged into [DEFAULT_REGISTRY_URL]
 * without changing any call sites in DialogCell, ChatAvatarContainer, or ProfileActivity.
 */
object BalgramBadgeManager {

    private const val CACHE_DIR_NAME = "balgram_badges"
    private const val CACHE_FILE_NAME = "badges_registry.json"
    private const val MAX_REGISTRY_BYTES = 2 * 1024 * 1024
    private const val AUTO_REFRESH_INTERVAL_MS = 6L * 60L * 60L * 1000L
    private const val STATUS_NO_URL = "code:no_url"
    private const val STATUS_UPDATED_PREFIX = "code:updated:"
    private const val STATUS_EMPTY = "code:empty"
    private const val STATUS_TOO_LARGE = "code:too_large"
    private const val STATUS_HTTP_PREFIX = "code:http:"
    private const val STATUS_CACHE_OFFLINE_PREFIX = "code:cache_offline:"
    private const val STATUS_OFFLINE = "code:offline"

    fun interface Listener {
        fun onRegistryUpdated()
    }

    /**
     * Built-in badge registry JSON endpoint (can be overridden in BadgesSettingsActivity).
     * Supports either:
     *   { "123456789": "developer", "-100111222333": "official" }
     * or:
     *   { "badges": [ { "id": 123456789, "type": "gold" } ] }
     */
    const val DEFAULT_REGISTRY_URL = "https://raw.githubusercontent.com/oworg0/balgram-pure/badges/badges.json"

    enum class BadgeType(
        val key: String,
        val colorArgb: Int,
        val isDonation: Boolean,
        val drawableRes: Int
    ) {
        DEVELOPER(
            key = "developer",
            colorArgb = 0xFF8B5CF6.toInt(),
            isDonation = false,
            drawableRes = R.drawable.ic_badge_developer
        ),
        SUPPORTER(
            key = "supporter",
            colorArgb = 0xFFF43F5E.toInt(),
            isDonation = false,
            drawableRes = R.drawable.ic_badge_supporter
        ),
        OFFICIAL(
            key = "official",
            colorArgb = 0xFF38BDF8.toInt(),
            isDonation = false,
            drawableRes = R.drawable.ic_badge_official
        ),
        GOLD(
            key = "gold",
            colorArgb = 0xFFE5B84B.toInt(),
            isDonation = true,
            drawableRes = R.drawable.ic_badge_gold
        ),
        DIAMOND(
            key = "diamond",
            colorArgb = 0xFF6AD5FF.toInt(),
            isDonation = true,
            drawableRes = R.drawable.ic_badge_diamond
        ),
        EMERALD(
            key = "emerald",
            colorArgb = 0xFF10B981.toInt(),
            isDonation = true,
            drawableRes = R.drawable.ic_badge_emerald
        );

        val title: String
            get() = when (this) {
                DEVELOPER -> BalgramLocale.tr("Разработчик", "Developer")
                SUPPORTER -> BalgramLocale.tr("Поддержавший разработку", "Supporter")
                OFFICIAL -> BalgramLocale.tr("Официальный ресурс", "Official")
                GOLD -> BalgramLocale.tr("Золото", "Gold")
                DIAMOND -> BalgramLocale.tr("Алмаз", "Diamond")
                EMERALD -> BalgramLocale.tr("Изумруд", "Emerald")
            }

        val description: String
            get() = when (this) {
                DEVELOPER -> BalgramLocale.tr("Участник разработки balGram Pure", "balGram Pure contributor")
                SUPPORTER -> BalgramLocale.tr("Помог в развитии balGram Pure", "Supported balGram Pure development")
                OFFICIAL -> BalgramLocale.tr("Официальный канал или бот balGram Pure", "Official balGram Pure channel or bot")
                GOLD, DIAMOND, EMERALD -> BalgramLocale.tr("Значок за вклад в развитие проекта", "Badge for supporting the project")
            }

        companion object {
            @JvmStatic
            fun fromKey(raw: String?): BadgeType? {
                val normalized = raw?.trim()?.lowercase() ?: return null
                return values().firstOrNull { it.key == normalized }
            }
        }
    }

    /**
     * Local static registry: map Telegram userId (>0) or channel/chat peer ID
     * (-100xxxxxxxxxx, -chatId, or raw chatId) to a [BadgeType].
     *
     * Example:
     *   123456789L to BadgeType.DEVELOPER,
     *   -1009876543210L to BadgeType.OFFICIAL,
     */
    private val localBadges: Map<Long, BadgeType> = emptyMap()

    @Volatile
    private var remoteBadges: Map<Long, BadgeType> = emptyMap()

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var cacheFile: File? = null

    @Volatile
    private var isRefreshingFlag: Boolean = false

    private val listeners = CopyOnWriteArraySet<Listener>()

    private val dialogDrawableCache = EnumMap<BadgeType, Drawable>(BadgeType::class.java)

    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "balgram-badges").apply { isDaemon = true }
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
        AndroidUtilities.runOnUIThread {
            for (l in listeners) l.onRegistryUpdated()
        }
    }

    @JvmStatic
    fun isRefreshing(): Boolean = isRefreshingFlag

    @JvmStatic
    fun getLocalBadgeCount(): Int = localBadges.size

    @JvmStatic
    fun getRemoteBadgeCount(): Int = remoteBadges.size

    @JvmStatic
    fun getTotalBadgeCount(): Int {
        if (localBadges.isEmpty()) return remoteBadges.size
        if (remoteBadges.isEmpty()) return localBadges.size
        val merged = HashSet<Long>(localBadges.keys)
        merged.addAll(remoteBadges.keys)
        return merged.size
    }

    @JvmStatic
    fun getEffectiveRegistryUrl(): String {
        val custom = if (BalgramConfig.isInitialized()) BalgramConfig.getBadgesRegistryUrl() else ""
        return custom.ifEmpty { DEFAULT_REGISTRY_URL }.trim()
    }

    @JvmStatic
    fun getLastUpdatedMillis(): Long =
        if (BalgramConfig.isInitialized()) BalgramConfig.getBadgesLastUpdated() else 0L

    @JvmStatic
    fun formatLastUpdated(): String {
        val ts = getLastUpdatedMillis()
        if (ts <= 0L) return BalgramLocale.tr("Никогда", "Never")
        return try {
            SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(ts))
        } catch (_: Throwable) {
            "—"
        }
    }

    @JvmStatic
    fun getLastStatus(): String {
        val saved = if (BalgramConfig.isInitialized()) BalgramConfig.getBadgesLastStatus() else ""
        return when {
            saved == STATUS_NO_URL -> BalgramLocale.tr("Локальный список (URL не задан)", "Local list (no URL set)")
            saved.startsWith(STATUS_UPDATED_PREFIX) -> {
                val count = saved.removePrefix(STATUS_UPDATED_PREFIX).toIntOrNull() ?: remoteBadges.size
                BalgramLocale.trFmt("Обновлено (%d)", "Updated (%d)", count)
            }
            saved == STATUS_EMPTY -> BalgramLocale.tr("Реестр пуст · локальный резерв", "Registry empty · local fallback")
            saved == STATUS_TOO_LARGE -> BalgramLocale.tr("Ошибка: файл слишком велик", "Error: file too large")
            saved.startsWith(STATUS_HTTP_PREFIX) -> {
                val code = saved.removePrefix(STATUS_HTTP_PREFIX).toIntOrNull() ?: 0
                BalgramLocale.trFmt("Локальный резерв (HTTP %d)", "Local fallback (HTTP %d)", code)
            }
            saved.startsWith(STATUS_CACHE_OFFLINE_PREFIX) -> {
                val count = saved.removePrefix(STATUS_CACHE_OFFLINE_PREFIX).toIntOrNull() ?: remoteBadges.size
                BalgramLocale.trFmt("Кэш (%d) · нет сети", "Cached (%d) · offline", count)
            }
            saved == STATUS_OFFLINE -> BalgramLocale.tr("Локальный резерв · нет сети", "Local fallback · offline")
            remoteBadges.isNotEmpty() -> BalgramLocale.trFmt("Загружен из кэша (%d)", "Loaded from cache (%d)", remoteBadges.size)
            localBadges.isNotEmpty() -> BalgramLocale.trFmt("Локальный список (%d)", "Local list (%d)", localBadges.size)
            else -> BalgramLocale.tr("Локальный резерв", "Local fallback")
        }
    }

    @JvmStatic
    fun init(context: Context) {
        if (appContext != null) return
        synchronized(this) {
            if (appContext != null) return
            val ctx = context.applicationContext
            appContext = ctx
            val dir = File(ctx.filesDir, CACHE_DIR_NAME)
            if (!dir.exists()) dir.mkdirs()
            cacheFile = File(dir, CACHE_FILE_NAME)
            loadCachedRegistryAsync()
        }
    }

    internal fun getCachedDialogDrawable(type: BadgeType): Drawable {
        synchronized(dialogDrawableCache) {
            val existing = dialogDrawableCache[type]
            if (existing != null) return existing
            val created = BalgramBadgeDrawable.create(
                type = type,
                sizeDp = BalgramBadgeDrawable.DIALOG_SIZE_DP,
                context = appContext ?: ApplicationLoader.applicationContext
            )
            dialogDrawableCache[type] = created
            return created
        }
    }

    private fun lookupId(id: Long): BadgeType? {
        if (id == 0L) return null
        return localBadges[id] ?: remoteBadges[id]
    }

    @JvmStatic
    fun getBadgeForUser(userId: Long): BadgeType? {
        if (userId <= 0L) return null
        return lookupId(userId)
    }

    @JvmStatic
    fun getBadgeForChat(chatId: Long): BadgeType? {
        if (chatId == 0L) return null
        val absId = if (chatId < 0L) -chatId else chatId
        return lookupId(-1000000000000L - absId)
            ?: lookupId(-absId)
            ?: lookupId(absId)
    }

    @JvmStatic
    fun getBadgeForDialog(user: TLRPC.User?, chat: TLRPC.Chat?): BadgeType? {
        if (user != null) {
            return getBadgeForUser(user.id)
        }
        if (chat != null) {
            return getBadgeForChat(chat.id)
        }
        return null
    }

    private fun loadCachedRegistryAsync() {
        val file = cacheFile
        executor.execute {
            if (file != null && file.exists()) {
                try {
                    val json = file.readText(Charsets.UTF_8)
                    val parsed = parseRegistryJson(json)
                    if (parsed.isNotEmpty()) {
                        remoteBadges = parsed
                        notifyListeners()
                    }
                } catch (_: Throwable) {
                }
            }
            val now = System.currentTimeMillis()
            val last = getLastUpdatedMillis()
            val url = getEffectiveRegistryUrl()
            if (url.isNotEmpty() && (now - last > AUTO_REFRESH_INTERVAL_MS)) {
                refreshRemoteRegistryAsync(url, null)
            }
        }
    }

    /**
     * Fetches and caches the JSON badge registry (`userId/channelId -> badgeType`) in background.
     * Falls back cleanly to cached remote entries and [localBadges] if offline or unreachable.
     */
    @JvmStatic
    @JvmOverloads
    fun refreshRemoteRegistryAsync(urlOverride: String? = null, onComplete: ((Int) -> Unit)? = null) {
        val url = (urlOverride ?: getEffectiveRegistryUrl()).trim()
        if (url.isEmpty() || (!url.startsWith("https://") && !url.startsWith("http://"))) {
            if (BalgramConfig.isInitialized()) {
                BalgramConfig.setBadgesLastStatus(STATUS_NO_URL)
            }
            notifyListeners()
            onComplete?.let { cb -> AndroidUtilities.runOnUIThread { cb(getTotalBadgeCount()) } }
            return
        }
        if (isRefreshingFlag) {
            onComplete?.let { cb -> AndroidUtilities.runOnUIThread { cb(getTotalBadgeCount()) } }
            return
        }
        isRefreshingFlag = true
        notifyListeners()
        executor.execute {
            var conn: HttpURLConnection? = null
            var statusMessage: String
            try {
                conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10_000
                    readTimeout = 15_000
                    requestMethod = "GET"
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("User-Agent", "balGramPure/Badges")
                }
                val code = conn.responseCode
                if (code in 200..299) {
                    val bytes = conn.inputStream.use { it.readBytes() }
                    if (bytes.size <= MAX_REGISTRY_BYTES) {
                        val json = String(bytes, Charsets.UTF_8)
                        val parsed = parseRegistryJson(json)
                        remoteBadges = parsed
                        cacheFile?.writeText(json, Charsets.UTF_8)
                        if (BalgramConfig.isInitialized()) {
                            BalgramConfig.setBadgesLastUpdated(System.currentTimeMillis())
                        }
                        statusMessage = if (parsed.isNotEmpty()) {
                            "$STATUS_UPDATED_PREFIX${parsed.size}"
                        } else {
                            STATUS_EMPTY
                        }
                    } else {
                        statusMessage = STATUS_TOO_LARGE
                    }
                } else {
                    statusMessage = "$STATUS_HTTP_PREFIX$code"
                }
            } catch (_: Throwable) {
                statusMessage = if (remoteBadges.isNotEmpty()) {
                    "$STATUS_CACHE_OFFLINE_PREFIX${remoteBadges.size}"
                } else {
                    STATUS_OFFLINE
                }
            } finally {
                conn?.disconnect()
                isRefreshingFlag = false
            }
            if (BalgramConfig.isInitialized()) {
                BalgramConfig.setBadgesLastStatus(statusMessage)
            }
            notifyListeners()
            val total = getTotalBadgeCount()
            onComplete?.let { cb -> AndroidUtilities.runOnUIThread { cb(total) } }
        }
    }

    @JvmStatic
    fun parseRegistryJson(raw: String): Map<Long, BadgeType> {
        val trimmed = raw.removePrefix("\uFEFF").trim()
        if (trimmed.isEmpty()) return emptyMap()
        val out = HashMap<Long, BadgeType>()
        try {
            when (val root = JSONTokener(trimmed).nextValue()) {
                is JSONArray -> parseJsonArray(root, out)
                is JSONObject -> {
                    val arr = root.optJSONArray("badges") ?: root.optJSONArray("entries")
                    if (arr != null) {
                        parseJsonArray(arr, out)
                    } else {
                        val keys = root.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            val id = k.trim().toLongOrNull() ?: continue
                            val type = BadgeType.fromKey(root.optString(k)) ?: continue
                            out[id] = type
                        }
                    }
                }
            }
        } catch (_: Throwable) {
            return emptyMap()
        }
        return out
    }

    private fun parseJsonArray(arr: JSONArray, out: MutableMap<Long, BadgeType>) {
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optLong("id", obj.optLong("user_id", obj.optLong("peer_id", 0L)))
            if (id == 0L) continue
            val type = BadgeType.fromKey(obj.optString("type", obj.optString("badge"))) ?: continue
            out[id] = type
        }
    }

    /**
     * Shows a minimal themed bottom sheet describing the balGram Pure badge.
     */
    @JvmStatic
    fun showBadgeInfoSheet(fragment: BaseFragment?, type: BadgeType, ownerName: String?) {
        val context = fragment?.parentActivity ?: return
        val accent = type.colorArgb
        val cardBg = BalgramSettingsUi.cardBackgroundColor()
        val textPrimary = BalgramSettingsUi.textPrimary()
        val textSecondary = BalgramSettingsUi.textSecondary()

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(
                AndroidUtilities.dp(24f),
                AndroidUtilities.dp(22f),
                AndroidUtilities.dp(24f),
                AndroidUtilities.dp(22f)
            )
            setBackgroundColor(cardBg)
        }

        val iconCircle = FrameLayout(context).apply {
            background = PureDrawableFactory.createCircle(
                PureThemePalette.withAlpha(accent, if (BalgramSettingsUi.isDark()) 0x28 else 0x1A)
            )
            addView(ImageView(context).apply {
                setImageDrawable(BalgramBadgeDrawable.create(type, sizeDp = 30f, context = context))
                scaleType = ImageView.ScaleType.CENTER_INSIDE
            }, FrameLayout.LayoutParams(AndroidUtilities.dp(32f), AndroidUtilities.dp(32f), Gravity.CENTER))
        }
        root.addView(iconCircle, LinearLayout.LayoutParams(AndroidUtilities.dp(60f), AndroidUtilities.dp(60f)))

        root.addView(TextView(context).apply {
            text = type.title
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18f)
            typeface = AndroidUtilities.bold()
            setTextColor(textPrimary)
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = AndroidUtilities.dp(14f) })

        if (!ownerName.isNullOrBlank()) {
            root.addView(TextView(context).apply {
                text = ownerName
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f)
                setTextColor(textSecondary)
                gravity = Gravity.CENTER
            }, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = AndroidUtilities.dp(2f) })
        }

        root.addView(TextView(context).apply {
            text = type.description
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f)
            setTextColor(textSecondary)
            gravity = Gravity.CENTER
            setLineSpacing(AndroidUtilities.dpf2(2f), 1.0f)
        }, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = AndroidUtilities.dp(8f) })

        if (type.isDonation) {
            root.addView(
                BalgramSettingsUi.createTag(
                    context = context,
                    text = BalgramLocale.tr("Поддержка проекта от \$5", "Project support (\$5+)"),
                    bgColor = PureThemePalette.withAlpha(accent, if (BalgramSettingsUi.isDark()) 0x2C else 0x18),
                    textColor = accent
                ),
                LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = AndroidUtilities.dp(12f) }
            )
        }

        val closeBtn = BalgramSettingsUi.createPrimaryButton(
            context = context,
            label = BalgramLocale.tr("Закрыть", "Close"),
            bgColor = accent,
            fgColor = PureThemePalette.contrastOnColor(accent)
        ) {}
        root.addView(closeBtn, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = AndroidUtilities.dp(20f) })

        val builder = BottomSheet.Builder(context)
        builder.setCustomView(root)
        val sheet = builder.create()
        closeBtn.setOnClickListener { sheet.dismiss() }
        fragment.showDialog(sheet)
    }

    /**
     * Attaches a balGram Pure brand badge in ChatAvatarContainer without overriding GiD warnings.
     */
    @JvmStatic
    fun applyChatHeaderBadge(
        fragment: BaseFragment?,
        avatarContainer: ChatAvatarContainer?,
        user: TLRPC.User?,
        chat: TLRPC.Chat?
    ): Boolean {
        if (avatarContainer == null) return false
        val titleView = avatarContainer.titleTextView ?: return false
        if (user != null && GidScamBaseManager.isScammer(user.id)) return false
        val badge = getBadgeForDialog(user, chat) ?: return false
        val ownerName = when {
            user != null -> UserObject.getUserName(user)
            chat != null -> chat.title
            else -> null
        }
        titleView.setRightDrawable(BalgramBadgeDrawable.create(badge, sizeDp = 15.5f))
        titleView.setRightDrawableOutside(true)
        titleView.setRightDrawableOnClick {
            showBadgeInfoSheet(fragment, badge, ownerName)
        }
        return true
    }

    /**
     * Attaches a balGram Pure brand badge inside ProfileSearchCell's SwapAnimatedEmojiDrawable.
     * Respects GiD scam warnings as higher priority.
     */
    @JvmStatic
    fun applySearchCellBadge(
        statusDrawable: AnimatedEmojiDrawable.SwapAnimatedEmojiDrawable?,
        user: TLRPC.User?,
        chat: TLRPC.Chat?,
        animated: Boolean
    ): Boolean {
        if (statusDrawable == null) return false
        if (user != null && GidScamBaseManager.isScammer(user.id)) return false
        val badge = getBadgeForDialog(user, chat) ?: return false
        statusDrawable.set(BalgramBadgeDrawable.create(badge, sizeDp = 15.5f), animated)
        statusDrawable.setColor(null)
        return true
    }

    /**
     * Attaches a balGram Pure brand badge inside UserCell's nameTextView rightDrawable.
     * Respects GiD scam warnings as higher priority.
     */
    @JvmStatic
    fun applyUserCellBadge(
        nameTextView: SimpleTextView?,
        user: TLRPC.User?,
        chat: TLRPC.Chat?
    ): Boolean {
        if (nameTextView == null) return false
        if (user != null && GidScamBaseManager.isScammer(user.id)) return false
        val badge = getBadgeForDialog(user, chat) ?: return false
        nameTextView.setRightDrawable(BalgramBadgeDrawable.create(badge, sizeDp = 15f))
        nameTextView.setRightDrawableOutside(true)
        return true
    }

    /**
     * Attaches a balGram Pure brand badge in ProfileActivity header with interactive bottom sheet.
     * Respects GiD scam warnings as higher priority.
     */
    @JvmStatic
    fun applyProfileHeaderBadge(
        fragment: BaseFragment?,
        nameTextView: SimpleTextView?,
        user: TLRPC.User?,
        chat: TLRPC.Chat?
    ): Boolean {
        if (nameTextView == null) return false
        if (user != null && GidScamBaseManager.isScammer(user.id)) return false
        val badge = getBadgeForDialog(user, chat) ?: return false
        val ownerName = when {
            user != null -> UserObject.getUserName(user)
            chat != null -> chat.title
            else -> null
        }
        nameTextView.setRightDrawable(BalgramBadgeDrawable.create(badge, sizeDp = BalgramBadgeDrawable.PROFILE_SIZE_DP))
        nameTextView.setRightDrawableOutside(true)
        nameTextView.setRightDrawableOnClick {
            showBadgeInfoSheet(fragment, badge, ownerName)
        }
        return true
    }
}
