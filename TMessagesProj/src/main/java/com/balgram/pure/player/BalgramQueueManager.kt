package com.balgram.pure.player

import android.content.Context
import android.graphics.Color
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.ui.common.BalgramSettingsUi
import com.balgram.pure.ui.theme.PureDrawableFactory
import com.balgram.pure.ui.theme.PureThemePalette
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.MediaController
import org.telegram.messenger.MessageObject
import org.telegram.messenger.NotificationCenter
import org.telegram.messenger.R
import org.telegram.messenger.SharedConfig
import org.telegram.ui.ActionBar.BottomSheet
import org.telegram.ui.Components.LayoutHelper
import java.util.Collections

/**
 * Manages the active playback queue directly over MediaController's playlist.
 * Supports "Play next", "Add to queue", drag-to-reorder, swipe-to-remove,
 * save queue as playlist, and clear upcoming.
 */
object BalgramQueueManager {

    @JvmStatic
    fun playNext(context: Context?, message: MessageObject?) {
        if (message == null || !message.isMusic) return
        val mc = MediaController.getInstance()
        val playing = mc.playingMessageObject
        val playlist = mc.playlist
        if (playing == null || playlist.isEmpty()) {
            mc.playMessage(message)
            context?.let {
                Toast.makeText(
                    it,
                    BalgramLocale.tr("Воспроизведение запущено", "Playback started"),
                    Toast.LENGTH_SHORT
                ).show()
            }
            return
        }

        val currentIdx = findIndex(playlist, playing)
        val existingIdx = findIndex(playlist, message)
        if (existingIdx == currentIdx && existingIdx >= 0) {
            context?.let {
                Toast.makeText(
                    it,
                    BalgramLocale.tr("Этот трек уже играет", "This track is already playing"),
                    Toast.LENGTH_SHORT
                ).show()
            }
            return
        }

        if (existingIdx >= 0) {
            playlist.removeAt(existingIdx)
        }
        val newCurrentIdx = findIndex(playlist, playing).coerceAtLeast(0)
        // Telegram's normal order steps downward or upward depending on playOrderReversed.
        // We keep the playlist list consistent with MediaController's currentPlaylistNum and insert
        // strictly at the "next" slot in active traversal order.
        val insertIdx = if (mc.isBalgramPlaylistReversed()) {
            (newCurrentIdx + 1).coerceIn(0, playlist.size)
        } else {
            newCurrentIdx.coerceIn(0, playlist.size)
        }
        playlist.add(insertIdx, message)

        // Also sync shuffledPlaylist if shuffle mode is active
        val shuffled = mc.getBalgramShuffledPlaylist()
        if (SharedConfig.shuffleMusic && shuffled != null) {
            val sCur = findIndex(shuffled, playing)
            val sEx = findIndex(shuffled, message)
            if (sEx >= 0) shuffled.removeAt(sEx)
            val sNewCur = findIndex(shuffled, playing).coerceAtLeast(0)
            val sInsert = if (mc.isBalgramPlaylistReversed()) {
                (sNewCur + 1).coerceIn(0, shuffled.size)
            } else {
                sNewCur.coerceIn(0, shuffled.size)
            }
            shuffled.add(sInsert, message)
        }

        syncCurrentIndex(mc, playing)
        NotificationCenter.getInstance(playing.currentAccount)
            .postNotificationName(NotificationCenter.musicDidLoad, playing.dialogId, playlist)
        context?.let {
            Toast.makeText(
                it,
                BalgramLocale.tr("Воспроизведётся следующим", "Will play next"),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    @JvmStatic
    fun addToQueue(context: Context?, message: MessageObject?) {
        if (message == null || !message.isMusic) return
        val mc = MediaController.getInstance()
        val playing = mc.playingMessageObject
        val playlist = mc.playlist
        if (playing == null || playlist.isEmpty()) {
            mc.playMessage(message)
            context?.let {
                Toast.makeText(
                    it,
                    BalgramLocale.tr("Воспроизведение запущено", "Playback started"),
                    Toast.LENGTH_SHORT
                ).show()
            }
            return
        }

        val existingIdx = findIndex(playlist, message)
        if (existingIdx >= 0) {
            context?.let {
                Toast.makeText(
                    it,
                    BalgramLocale.tr("Трек уже в очереди", "Track is already in queue"),
                    Toast.LENGTH_SHORT
                ).show()
            }
            return
        }

        if (mc.isBalgramPlaylistReversed()) {
            playlist.add(message)
        } else {
            playlist.add(0, message)
        }
        val shuffled = mc.getBalgramShuffledPlaylist()
        if (SharedConfig.shuffleMusic && shuffled != null) {
            if (mc.isBalgramPlaylistReversed()) shuffled.add(message) else shuffled.add(0, message)
        }
        syncCurrentIndex(mc, playing)
        NotificationCenter.getInstance(playing.currentAccount)
            .postNotificationName(NotificationCenter.musicDidLoad, playing.dialogId, playlist)
        context?.let {
            Toast.makeText(
                it,
                BalgramLocale.tr("Добавлено в очередь", "Added to queue"),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun findIndex(list: List<MessageObject>, target: MessageObject): Int {
        for (i in list.indices) {
            val item = list[i]
            if (item === target || (item.id == target.id && item.dialogId == target.dialogId && item.currentAccount == target.currentAccount)) {
                return i
            }
        }
        return -1
    }

    private fun syncCurrentIndex(mc: MediaController, playing: MessageObject) {
        val activeList = if (SharedConfig.shuffleMusic) {
            mc.getBalgramShuffledPlaylist() ?: mc.playlist
        } else {
            mc.playlist
        }
        val idx = findIndex(activeList, playing)
        if (idx >= 0) {
            mc.setBalgramCurrentPlaylistNum(idx)
        }
    }

    @JvmStatic
    fun showQueueSheet(context: Context, onQueueChanged: (() -> Unit)? = null) {
        val mc = MediaController.getInstance()
        val activeList = if (SharedConfig.shuffleMusic) {
            mc.getBalgramShuffledPlaylist() ?: mc.playlist
        } else {
            mc.playlist
        }
        val accent = BalgramSettingsUi.accentColor()
        val textPrimary = BalgramSettingsUi.textPrimary()
        val textSecondary = BalgramSettingsUi.textSecondary()
        val bg = BalgramSettingsUi.cardBackgroundColor()
        val isDark = BalgramSettingsUi.isDark()

        val sheetBuilder = BottomSheet.Builder(context)
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(0, AndroidUtilities.dp(8f), 0, AndroidUtilities.dp(12f))
        }

        // Header
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(AndroidUtilities.dp(18f), AndroidUtilities.dp(10f), AndroidUtilities.dp(14f), AndroidUtilities.dp(8f))
        }
        val titleCol = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        val titleTv = TextView(context).apply {
            text = BalgramLocale.tr("Очередь воспроизведения", "Playback Queue")
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18f)
            typeface = AndroidUtilities.bold()
            setTextColor(textPrimary)
        }
        val countTv = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
            setTextColor(textSecondary)
        }
        titleCol.addView(titleTv)
        titleCol.addView(countTv)
        header.addView(titleCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(header)

        // Action pills row: Save as playlist + Clear
        val actionBarRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(2f), AndroidUtilities.dp(16f), AndroidUtilities.dp(10f))
        }
        lateinit var sheetRef: BottomSheet

        // Build visual display order (so current playing track appears first or clearly marked,
        // upcoming tracks immediately follow in playback order!)
        val reversed = mc.isBalgramPlaylistReversed()
        val working = ArrayList<MessageObject>()
        if (reversed) {
            working.addAll(activeList)
        } else {
            for (i in activeList.size - 1 downTo 0) {
                working.add(activeList[i])
            }
        }

        fun updateCount() {
            countTv.text = BalgramLocale.trFmt(
                "%d трек(ов) · перетаскивайте или смахивайте",
                "%d track(s) · drag to reorder, swipe to remove",
                working.size
            )
        }
        updateCount()

        fun commitOrderToMediaController() {
            activeList.clear()
            if (reversed) {
                activeList.addAll(working)
            } else {
                for (i in working.size - 1 downTo 0) {
                    activeList.add(working[i])
                }
            }
            val playing = mc.playingMessageObject
            if (playing != null) {
                syncCurrentIndex(mc, playing)
                NotificationCenter.getInstance(playing.currentAccount)
                    .postNotificationName(NotificationCenter.musicDidLoad, playing.dialogId, mc.playlist)
            }
            updateCount()
            onQueueChanged?.invoke()
        }

        lateinit var adapter: QueueAdapter
        lateinit var touchHelper: ItemTouchHelper

        actionBarRow.addView(
            BalgramSettingsUi.createSecondaryButton(
                context,
                BalgramLocale.tr("Сохранить как плейлист", "Save as playlist"),
                accent
            ) {
                if (working.isEmpty()) {
                    Toast.makeText(
                        context,
                        BalgramLocale.tr("Очередь пуста", "Queue is empty"),
                        Toast.LENGTH_SHORT
                    ).show()
                    return@createSecondaryButton
                }
                BalgramPlaylistManager.showCreatePlaylistDialog(
                    context = context,
                    initialTracks = working
                ) { created ->
                    Toast.makeText(
                        context,
                        BalgramLocale.trFmt("Плейлист «%s» сохранён", "Playlist \"%s\" saved", created.name),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                rightMargin = AndroidUtilities.dp(8f)
            }
        )
        actionBarRow.addView(
            BalgramSettingsUi.createSecondaryButton(
                context,
                BalgramLocale.tr("Очистить", "Clear"),
                BalgramSettingsUi.dangerColor()
            ) {
                val playing = mc.playingMessageObject
                working.clear()
                if (playing != null) {
                    working.add(playing)
                }
                commitOrderToMediaController()
                adapter.notifyDataSetChanged()
                Toast.makeText(
                    context,
                    BalgramLocale.tr("Очередь очищена", "Queue cleared"),
                    Toast.LENGTH_SHORT
                ).show()
            },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )
        root.addView(actionBarRow)
        root.addView(BalgramSettingsUi.createDivider(context, 0f))

        val recycler = RecyclerView(context).apply {
            layoutManager = LinearLayoutManager(context)
            overScrollMode = View.OVER_SCROLL_NEVER
        }

        val emptyTv = TextView(context).apply {
            text = BalgramLocale.tr("Очередь пуста", "Queue is empty")
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f)
            setTextColor(textSecondary)
            gravity = Gravity.CENTER
            setPadding(0, AndroidUtilities.dp(40f), 0, AndroidUtilities.dp(40f))
            visibility = if (working.isEmpty()) View.VISIBLE else View.GONE
        }

        adapter = QueueAdapter(
            items = working,
            accent = accent,
            textPrimary = textPrimary,
            textSecondary = textSecondary,
            isDark = isDark,
            onPlay = { msg ->
                val idx = findIndex(activeList, msg)
                if (idx >= 0) {
                    mc.setBalgramCurrentPlaylistNum(idx)
                    mc.playMessage(msg)
                } else {
                    mc.playMessage(msg)
                }
                adapter.notifyDataSetChanged()
                onQueueChanged?.invoke()
            },
            onStartDrag = { vh -> touchHelper.startDrag(vh) },
            onRemove = { pos ->
                if (pos in working.indices) {
                    val removed = working[pos]
                    val playing = mc.playingMessageObject
                    if (playing != null && removed.id == playing.id && removed.dialogId == playing.dialogId && working.size == 1) {
                        adapter.notifyItemChanged(pos)
                        Toast.makeText(
                            context,
                            BalgramLocale.tr("Нельзя удалить единственный играющий трек", "Cannot remove the only playing track"),
                            Toast.LENGTH_SHORT
                        ).show()
                    } else {
                        working.removeAt(pos)
                        adapter.notifyItemRemoved(pos)
                        commitOrderToMediaController()
                        emptyTv.visibility = if (working.isEmpty()) View.VISIBLE else View.GONE
                    }
                }
            }
        )
        recycler.adapter = adapter

        touchHelper = ItemTouchHelper(object : ItemTouchHelper.SimpleCallback(
            ItemTouchHelper.UP or ItemTouchHelper.DOWN,
            ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT
        ) {
            override fun onMove(
                rv: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean {
                val from = viewHolder.adapterPosition
                val to = target.adapterPosition
                if (from == RecyclerView.NO_POSITION || to == RecyclerView.NO_POSITION) return false
                Collections.swap(working, from, to)
                adapter.notifyItemMoved(from, to)
                return true
            }

            override fun clearView(rv: RecyclerView, viewHolder: RecyclerView.ViewHolder) {
                super.clearView(rv, viewHolder)
                commitOrderToMediaController()
            }

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val pos = viewHolder.adapterPosition
                if (pos != RecyclerView.NO_POSITION) {
                    val removed = working[pos]
                    val playing = mc.playingMessageObject
                    if (playing != null && removed.id == playing.id && removed.dialogId == playing.dialogId && working.size == 1) {
                        adapter.notifyItemChanged(pos)
                        Toast.makeText(
                            context,
                            BalgramLocale.tr("Нельзя удалить единственный играющий трек", "Cannot remove the only playing track"),
                            Toast.LENGTH_SHORT
                        ).show()
                        return
                    }
                    working.removeAt(pos)
                    adapter.notifyItemRemoved(pos)
                    commitOrderToMediaController()
                    emptyTv.visibility = if (working.isEmpty()) View.VISIBLE else View.GONE
                }
            }
        })
        touchHelper.attachToRecyclerView(recycler)

        val maxListHeight = (AndroidUtilities.displaySize.y * 0.56f).toInt().coerceAtLeast(AndroidUtilities.dp(240f))
        root.addView(emptyTv)
        root.addView(recycler, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, maxListHeight))

        sheetBuilder.setCustomView(root)
        sheetRef = sheetBuilder.create()
        sheetRef.setApplyBottomPadding(false)
        sheetRef.show()
    }

    private class QueueAdapter(
        private val items: MutableList<MessageObject>,
        private val accent: Int,
        private val textPrimary: Int,
        private val textSecondary: Int,
        private val isDark: Boolean,
        private val onPlay: (MessageObject) -> Unit,
        private val onStartDrag: (RecyclerView.ViewHolder) -> Unit,
        private val onRemove: (Int) -> Unit
    ) : RecyclerView.Adapter<QueueAdapter.VH>() {

        class VH(
            val row: LinearLayout,
            val badge: FrameLayout,
            val badgeIcon: ImageView,
            val title: TextView,
            val subtitle: TextView,
            val duration: TextView,
            val removeBtn: ImageView,
            val dragHandle: ImageView
        ) : RecyclerView.ViewHolder(row)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val ctx = parent.context
            val row = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = BalgramSettingsUi.createRowRipple()
                setPadding(AndroidUtilities.dp(14f), AndroidUtilities.dp(9f), AndroidUtilities.dp(8f), AndroidUtilities.dp(9f))
                layoutParams = RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            }
            val badge = FrameLayout(ctx)
            val badgeIcon = ImageView(ctx).apply {
                scaleType = ImageView.ScaleType.CENTER_INSIDE
            }
            badge.addView(badgeIcon, LayoutHelper.createFrame(18, 18, Gravity.CENTER))
            row.addView(badge, LinearLayout.LayoutParams(AndroidUtilities.dp(36f), AndroidUtilities.dp(36f)).apply {
                rightMargin = AndroidUtilities.dp(12f)
            })

            val col = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
            val title = TextView(ctx).apply {
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }
            val subtitle = TextView(ctx).apply {
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
                setTextColor(textSecondary)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }
            col.addView(title)
            col.addView(subtitle)
            row.addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

            val duration = TextView(ctx).apply {
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f)
                setTextColor(textSecondary)
            }
            row.addView(duration, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { leftMargin = AndroidUtilities.dp(6f) })

            val removeBtn = ImageView(ctx).apply {
                setImageResource(R.drawable.msg_delete)
                setColorFilter(textSecondary)
                setPadding(AndroidUtilities.dp(8f), AndroidUtilities.dp(8f), AndroidUtilities.dp(8f), AndroidUtilities.dp(8f))
                contentDescription = BalgramLocale.tr("Удалить", "Remove")
            }
            row.addView(removeBtn, LinearLayout.LayoutParams(AndroidUtilities.dp(34f), AndroidUtilities.dp(34f)))

            val dragHandle = ImageView(ctx).apply {
                setImageResource(R.drawable.list_reorder)
                setColorFilter(PureThemePalette.withAlpha(textSecondary, 0xAA))
                setPadding(AndroidUtilities.dp(8f), AndroidUtilities.dp(8f), AndroidUtilities.dp(8f), AndroidUtilities.dp(8f))
                contentDescription = BalgramLocale.tr("Перетащить", "Reorder")
            }
            row.addView(dragHandle, LinearLayout.LayoutParams(AndroidUtilities.dp(34f), AndroidUtilities.dp(34f)))

            return VH(row, badge, badgeIcon, title, subtitle, duration, removeBtn, dragHandle)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = items[position]
            val playing = MediaController.getInstance().playingMessageObject
            val isCurrent = playing != null && item.id == playing.id && item.dialogId == playing.dialogId

            holder.title.text = item.musicTitle?.takeIf { it.isNotBlank() }
                ?: BalgramLocale.tr("Без названия", "Untitled")
            holder.title.setTextColor(if (isCurrent) accent else textPrimary)
            holder.title.typeface = if (isCurrent) AndroidUtilities.bold() else android.graphics.Typeface.DEFAULT
            holder.subtitle.text = item.musicAuthor?.takeIf { it.isNotBlank() }
                ?: BalgramLocale.tr("Неизвестный исполнитель", "Unknown Artist")
            holder.duration.text = AndroidUtilities.formatShortDuration(item.duration.toInt().coerceAtLeast(0))

            holder.badge.background = PureDrawableFactory.createCircle(
                if (isCurrent) PureThemePalette.withAlpha(accent, if (isDark) 0x36 else 0x1E)
                else PureThemePalette.withAlpha(textPrimary, if (isDark) 0x14 else 0x0A)
            )
            holder.badgeIcon.setImageResource(if (isCurrent) R.drawable.msg_filled_data_music else R.drawable.msg_filled_data_files)
            holder.badgeIcon.setColorFilter(if (isCurrent) accent else textSecondary)

            holder.row.setOnClickListener { onPlay(item) }
            holder.removeBtn.setOnClickListener {
                val p = holder.adapterPosition
                if (p != RecyclerView.NO_POSITION) onRemove(p)
            }
            holder.dragHandle.setOnTouchListener { _, event ->
                if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                    onStartDrag(holder)
                }
                false
            }
        }

        override fun getItemCount(): Int = items.size
    }
}
