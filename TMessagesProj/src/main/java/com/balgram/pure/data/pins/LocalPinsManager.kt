package com.balgram.pure.data.pins

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.i18n.BalgramLocale
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.MessagesController
import org.telegram.messenger.NotificationCenter
import org.telegram.messenger.R
import org.telegram.tgnet.TLRPC
import org.telegram.ui.ActionBar.ActionBarMenuSubItem
import org.telegram.ui.ActionBar.ActionBarPopupWindow
import java.util.concurrent.ConcurrentHashMap

/**
 * Manages unlimited local chat pins per account without hitting Telegram's server limit
 * or sending pinDialog requests to the server.
 */
object LocalPinsManager {
    private const val PREFS_NAME = "balgram_pure_local_pins"
    private const val KEY_PREFIX = "pins_account_"

    @Volatile
    private var prefs: SharedPreferences? = null

    private val lock = Any()
    private val orderedCache = ConcurrentHashMap<Int, List<Long>>()
    private val indexCache = ConcurrentHashMap<Int, Map<Long, Int>>()

    @Volatile
    private var cachedPinDrawable: Drawable? = null

    @JvmStatic
    fun init(context: Context) {
        if (prefs == null) {
            synchronized(this) {
                if (prefs == null) {
                    prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                }
            }
        }
    }

    private fun ensureLoaded(account: Int): List<Long> {
        orderedCache[account]?.let { return it }
        synchronized(lock) {
            orderedCache[account]?.let { return it }
            val raw = prefs?.getString(KEY_PREFIX + account, "") ?: ""
            val list = parseIds(raw)
            orderedCache[account] = list
            indexCache[account] = buildIndexMap(list)
            return list
        }
    }

    private fun getIndexMap(account: Int): Map<Long, Int> {
        indexCache[account]?.let { return it }
        ensureLoaded(account)
        return indexCache[account] ?: emptyMap()
    }

    private fun parseIds(raw: String): List<Long> {
        if (raw.isBlank()) return emptyList()
        val seen = LinkedHashSet<Long>()
        raw.split(',').forEach { token ->
            val id = token.trim().toLongOrNull()
            if (id != null && id != 0L) {
                seen.add(id)
            }
        }
        return seen.toList()
    }

    private fun buildIndexMap(list: List<Long>): Map<Long, Int> {
        if (list.isEmpty()) return emptyMap()
        val map = HashMap<Long, Int>(list.size * 2)
        list.forEachIndexed { index, id ->
            map[id] = index
        }
        return map
    }

    private fun saveList(account: Int, list: List<Long>, notify: Boolean = true) {
        val snapshot = list.toList()
        synchronized(lock) {
            orderedCache[account] = snapshot
            indexCache[account] = buildIndexMap(snapshot)
            prefs?.edit()?.putString(KEY_PREFIX + account, snapshot.joinToString(","))?.apply()
        }
        if (notify) {
            AndroidUtilities.runOnUIThread {
                MessagesController.getInstance(account).sortDialogs(null)
                NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.dialogsNeedReload)
            }
        }
    }

    @JvmStatic
    fun isPinned(account: Int, dialogId: Long): Boolean {
        if (dialogId == 0L) return false
        return getIndexMap(account).containsKey(dialogId)
    }

    @JvmStatic
    fun isPinnedActive(account: Int, dialogId: Long): Boolean {
        if (!BalgramConfig.isLocalPinsEnabled() || dialogId == 0L) return false
        return getIndexMap(account).containsKey(dialogId)
    }

    @JvmStatic
    fun isPinnedForBadge(account: Int, dialogId: Long): Boolean {
        if (!BalgramConfig.isLocalPinsEnabled() || !BalgramConfig.isLocalPinsShowIcon() || dialogId == 0L) {
            return false
        }
        return getIndexMap(account).containsKey(dialogId)
    }

    @JvmStatic
    fun pin(account: Int, dialogId: Long) {
        if (dialogId == 0L) return
        val current = ensureLoaded(account).toMutableList()
        current.remove(dialogId)
        current.add(0, dialogId)
        saveList(account, current)
    }

    @JvmStatic
    fun unpin(account: Int, dialogId: Long) {
        if (dialogId == 0L) return
        val current = ensureLoaded(account).toMutableList()
        if (current.remove(dialogId)) {
            saveList(account, current)
        }
    }

    @JvmStatic
    fun togglePin(account: Int, dialogId: Long): Boolean {
        if (dialogId == 0L) return false
        return if (isPinned(account, dialogId)) {
            unpin(account, dialogId)
            false
        } else {
            pin(account, dialogId)
            true
        }
    }

    @JvmStatic
    fun moveUp(account: Int, dialogId: Long): Boolean {
        val current = ensureLoaded(account).toMutableList()
        val idx = current.indexOf(dialogId)
        if (idx <= 0) return false
        val item = current.removeAt(idx)
        current.add(idx - 1, item)
        saveList(account, current)
        return true
    }

    @JvmStatic
    fun moveDown(account: Int, dialogId: Long): Boolean {
        val current = ensureLoaded(account).toMutableList()
        val idx = current.indexOf(dialogId)
        if (idx < 0 || idx >= current.lastIndex) return false
        val item = current.removeAt(idx)
        current.add(idx + 1, item)
        saveList(account, current)
        return true
    }

    @JvmStatic
    fun reorder(account: Int, orderedIds: List<Long>) {
        saveList(account, orderedIds.distinct())
    }

    @JvmStatic
    fun getPinnedIds(account: Int): List<Long> = ensureLoaded(account)

    @JvmStatic
    fun getPinnedCount(account: Int): Int = ensureLoaded(account).size

    @JvmStatic
    fun clearAll(account: Int) {
        saveList(account, emptyList())
    }

    /**
     * Comparator hook invoked from MessagesController.dialogComparator after TL_dialogFolder check.
     * Returns null to delegate back to Telegram's stock comparator.
     */
    @JvmStatic
    fun compareDialogs(account: Int, dialog1: TLRPC.Dialog, dialog2: TLRPC.Dialog): Int? {
        if (!BalgramConfig.isLocalPinsEnabled()) return null
        val indexMap = getIndexMap(account)
        if (indexMap.isEmpty()) return null

        val localIdx1 = indexMap[dialog1.id]
        val localIdx2 = indexMap[dialog2.id]
        val local1 = localIdx1 != null
        val local2 = localIdx2 != null

        if (!local1 && !local2) {
            return null
        }

        val server1 = dialog1.pinned
        val server2 = dialog2.pinned
        val beforeServer = BalgramConfig.isLocalPinsBeforeServer()

        return if (beforeServer) {
            when {
                local1 && local2 -> localIdx1!!.compareTo(localIdx2!!)
                local1 -> -1
                local2 -> 1
                else -> null
            }
        } else {
            // Keep server-pinned dialogs on top; place local pins directly below them.
            val rank1 = when {
                server1 -> 0
                local1 -> 1
                else -> 2
            }
            val rank2 = when {
                server2 -> 0
                local2 -> 1
                else -> 2
            }
            when {
                rank1 != rank2 -> rank1.compareTo(rank2)
                rank1 == 1 -> localIdx1!!.compareTo(localIdx2!!)
                else -> null
            }
        }
    }

    /**
     * Adds "Закрепить локально" / "Открепить локально" to DialogsActivity's context popup menu.
     */
    @JvmStatic
    fun addContextMenuItem(
        context: Context?,
        menu: ActionBarPopupWindow.ActionBarPopupWindowLayout?,
        account: Int,
        dialogId: Long,
        onBeforeToggle: Runnable?,
        onAfterToggle: Runnable?
    ) {
        if (context == null || menu == null || dialogId == 0L || !BalgramConfig.isLocalPinsEnabled()) {
            return
        }
        val currentlyPinned = isPinned(account, dialogId)
        val item = ActionBarMenuSubItem(context, false, false)
        if (currentlyPinned) {
            item.setTextAndIcon(BalgramLocale.tr("Открепить локально", "Unpin locally"), R.drawable.msg_unpin)
        } else {
            item.setTextAndIcon(BalgramLocale.tr("Закрепить локально", "Pin locally"), R.drawable.msg_pin)
        }
        item.setMinimumWidth(160)
        item.setOnClickListener {
            onBeforeToggle?.run()
            AndroidUtilities.runOnUIThread({
                togglePin(account, dialogId)
                onAfterToggle?.run()
            }, 100)
        }
        menu.addView(item)
    }

    /**
     * Compact neutral marker drawable drawn on locally pinned dialogs so they are visually
     * distinct from Telegram's server-pinned icon.
     */
    @JvmStatic
    fun getLocalPinDrawable(color: Int): Drawable {
        val drawable = cachedPinDrawable ?: LocalPinMarkerDrawable().also { cachedPinDrawable = it }
        (drawable as LocalPinMarkerDrawable).setColor(color)
        return drawable
    }

    private class LocalPinMarkerDrawable : Drawable() {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        private val sizePx = AndroidUtilities.dp(13f)
        private val path = Path()

        fun setColor(color: Int) {
            paint.color = color
            strokePaint.color = color
        }

        override fun getIntrinsicWidth(): Int = sizePx

        override fun getIntrinsicHeight(): Int = sizePx

        override fun draw(canvas: Canvas) {
            val b = bounds
            val cx = b.exactCenterX()
            val cy = b.exactCenterY()
            val unit = sizePx / 13f

            strokePaint.strokeWidth = 1.4f * unit
            // Hollow angled pin head + needle + subtle dot to distinguish from filled server pin
            canvas.save()
            canvas.translate(cx, cy)
            canvas.rotate(40f)
            // Pin head rectangle
            canvas.drawRoundRect(
                -2.6f * unit,
                -4.6f * unit,
                2.6f * unit,
                -0.8f * unit,
                1.0f * unit,
                1.0f * unit,
                strokePaint
            )
            // Collar line
            path.reset()
            path.moveTo(-3.4f * unit, -0.6f * unit)
            path.lineTo(3.4f * unit, -0.6f * unit)
            canvas.drawPath(path, strokePaint)
            // Needle
            canvas.drawLine(0f, -0.6f * unit, 0f, 4.6f * unit, strokePaint)
            // Tiny center dot inside head
            canvas.drawCircle(0f, -2.7f * unit, 0.9f * unit, paint)
            canvas.restore()
        }

        override fun setAlpha(alpha: Int) {
            paint.alpha = alpha
            strokePaint.alpha = alpha
        }

        override fun setColorFilter(colorFilter: ColorFilter?) {
            paint.colorFilter = colorFilter
            strokePaint.colorFilter = colorFilter
        }

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }
}
