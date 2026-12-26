package com.balgram.pure.player

import android.content.Context
import android.graphics.Color
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.ui.common.BalgramSettingsUi
import com.balgram.pure.ui.theme.PureDrawableFactory
import com.balgram.pure.ui.theme.PureThemePalette
import org.json.JSONArray
import org.json.JSONObject
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.DialogObject
import org.telegram.messenger.MediaController
import org.telegram.messenger.MessageObject
import org.telegram.messenger.MessagesController
import org.telegram.messenger.MessagesStorage
import org.telegram.messenger.UserConfig
import org.telegram.messenger.Utilities
import org.telegram.tgnet.ConnectionsManager
import org.telegram.tgnet.TLRPC
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.AudioPlayerAlert
import org.telegram.ui.Components.LayoutHelper
import java.io.File
import java.util.Collections
import java.util.UUID
import java.util.concurrent.CopyOnWriteArraySet
import java.util.concurrent.atomic.AtomicInteger

/**
 * Local Telegram-music playlist storage & resolver.
 * Persists metadata references (dialogId, messageId, documentId, title, artist, duration)
 * as JSON in filesDir/balgram_playlists.json without duplicating audio files.
 */
object BalgramPlaylistManager {

    private const val FILE_NAME = "balgram_playlists.json"

    val ACCENT_PALETTE: IntArray = intArrayOf(
        0xFF10B981.toInt(),
        0xFF3B82F6.toInt(),
        0xFF8B5CF6.toInt(),
        0xFFEC4899.toInt(),
        0xFFF59E0B.toInt(),
        0xFF14B8A6.toInt(),
        0xFFEF4444.toInt(),
        0xFF6366F1.toInt()
    )

    data class TrackRef(
        val id: String,
        val dialogId: Long,
        val messageId: Int,
        val documentId: Long,
        val title: String,
        val artist: String,
        val durationSec: Int,
        val account: Int
    )

    data class Playlist(
        val id: String,
        var name: String,
        var description: String,
        var color: Int,
        val createdAtMs: Long,
        val tracks: MutableList<TrackRef>
    )

    fun interface Listener {
        fun onPlaylistsChanged()
    }

    private val lock = Any()
    private val listeners = CopyOnWriteArraySet<Listener>()
    private val playlists = ArrayList<Playlist>()

    @Volatile
    private var loaded = false

    private fun storageFile(): File = File(ApplicationLoader.applicationContext.filesDir, FILE_NAME)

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
            for (l in listeners) {
                try {
                    l.onPlaylistsChanged()
                } catch (_: Throwable) {
                }
            }
        }
    }

    private fun ensureLoadedLocked() {
        if (loaded) return
        loaded = true
        try {
            val file = storageFile()
            if (!file.exists()) return
            val text = file.readText(Charsets.UTF_8)
            if (text.isBlank()) return
            val arr = JSONArray(text)
            playlists.clear()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val tracksArr = obj.optJSONArray("tracks") ?: JSONArray()
                val tracks = ArrayList<TrackRef>(tracksArr.length())
                for (j in 0 until tracksArr.length()) {
                    val t = tracksArr.optJSONObject(j) ?: continue
                    tracks.add(
                        TrackRef(
                            id = t.optString("id", UUID.randomUUID().toString()),
                            dialogId = t.optLong("dialogId", 0L),
                            messageId = t.optInt("messageId", 0),
                            documentId = t.optLong("docId", 0L),
                            title = t.optString("title", ""),
                            artist = t.optString("artist", ""),
                            durationSec = t.optInt("durationSec", 0),
                            account = t.optInt("account", UserConfig.selectedAccount)
                        )
                    )
                }
                playlists.add(
                    Playlist(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        name = obj.optString("name", "Playlist"),
                        description = obj.optString("desc", ""),
                        color = obj.optInt("color", ACCENT_PALETTE[0]),
                        createdAtMs = obj.optLong("createdAt", System.currentTimeMillis()),
                        tracks = tracks
                    )
                )
            }
        } catch (_: Throwable) {
        }
    }

    private fun saveAsync() {
        val json: String
        synchronized(lock) {
            val arr = JSONArray()
            for (p in playlists) {
                val tArr = JSONArray()
                for (t in p.tracks) {
                    tArr.put(JSONObject().apply {
                        put("id", t.id)
                        put("dialogId", t.dialogId)
                        put("messageId", t.messageId)
                        put("docId", t.documentId)
                        put("title", t.title)
                        put("artist", t.artist)
                        put("durationSec", t.durationSec)
                        put("account", t.account)
                    })
                }
                arr.put(JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("desc", p.description)
                    put("color", p.color)
                    put("createdAt", p.createdAtMs)
                    put("tracks", tArr)
                })
            }
            json = arr.toString()
        }
        Utilities.globalQueue.postRunnable {
            try {
                val file = storageFile()
                val tmp = File(file.parentFile, "$FILE_NAME.tmp")
                tmp.writeText(json, Charsets.UTF_8)
                if (!tmp.renameTo(file)) {
                    file.writeText(json, Charsets.UTF_8)
                    tmp.delete()
                }
            } catch (_: Throwable) {
            }
        }
    }

    @JvmStatic
    fun getPlaylists(): List<Playlist> {
        synchronized(lock) {
            ensureLoadedLocked()
            return playlists.map { it.copy(tracks = ArrayList(it.tracks)) }
        }
    }

    @JvmStatic
    fun getPlaylistById(id: String): Playlist? {
        synchronized(lock) {
            ensureLoadedLocked()
            return playlists.firstOrNull { it.id == id }?.let { it.copy(tracks = ArrayList(it.tracks)) }
        }
    }

    @JvmStatic
    fun toTrackRef(msg: MessageObject): TrackRef? {
        if (!msg.isMusic) return null
        return TrackRef(
            id = UUID.randomUUID().toString(),
            dialogId = msg.dialogId,
            messageId = msg.id,
            documentId = msg.document?.id ?: 0L,
            title = msg.musicTitle?.trim().takeUnless { it.isNullOrEmpty() }
                ?: BalgramLocale.tr("Без названия", "Untitled"),
            artist = msg.musicAuthor?.trim().takeUnless { it.isNullOrEmpty() }
                ?: BalgramLocale.tr("Неизвестный исполнитель", "Unknown Artist"),
            durationSec = msg.duration.toInt().coerceAtLeast(0),
            account = msg.currentAccount
        )
    }

    @JvmStatic
    fun createPlaylist(name: String, description: String, color: Int, initialTracks: List<TrackRef> = emptyList()): Playlist {
        val created = Playlist(
            id = UUID.randomUUID().toString(),
            name = name.trim().ifEmpty { BalgramLocale.tr("Новый плейлист", "New Playlist") },
            description = description.trim(),
            color = color,
            createdAtMs = System.currentTimeMillis(),
            tracks = ArrayList(initialTracks)
        )
        synchronized(lock) {
            ensureLoadedLocked()
            playlists.add(0, created)
        }
        saveAsync()
        notifyListeners()
        return created
    }

    @JvmStatic
    fun updatePlaylist(id: String, name: String, description: String, color: Int) {
        synchronized(lock) {
            ensureLoadedLocked()
            val p = playlists.firstOrNull { it.id == id } ?: return
            p.name = name.trim().ifEmpty { p.name }
            p.description = description.trim()
            p.color = color
        }
        saveAsync()
        notifyListeners()
    }

    @JvmStatic
    fun deletePlaylist(id: String) {
        synchronized(lock) {
            ensureLoadedLocked()
            playlists.removeAll { it.id == id }
        }
        saveAsync()
        notifyListeners()
    }

    @JvmStatic
    fun addTrackToPlaylist(playlistId: String, msg: MessageObject): Boolean {
        val ref = toTrackRef(msg) ?: return false
        return addTrackRef(playlistId, ref)
    }

    @JvmStatic
    fun addTrackRef(playlistId: String, ref: TrackRef): Boolean {
        var added = false
        synchronized(lock) {
            ensureLoadedLocked()
            val p = playlists.firstOrNull { it.id == playlistId } ?: return false
            val duplicate = p.tracks.any {
                (ref.documentId != 0L && it.documentId == ref.documentId) ||
                    (it.dialogId == ref.dialogId && it.messageId == ref.messageId && ref.messageId > 0)
            }
            if (!duplicate) {
                p.tracks.add(ref)
                added = true
            }
        }
        if (added) {
            saveAsync()
            notifyListeners()
        }
        return added
    }

    @JvmStatic
    fun removeTrack(playlistId: String, index: Int) {
        synchronized(lock) {
            ensureLoadedLocked()
            val p = playlists.firstOrNull { it.id == playlistId } ?: return
            if (index in p.tracks.indices) {
                p.tracks.removeAt(index)
            }
        }
        saveAsync()
        notifyListeners()
    }

    @JvmStatic
    fun reorderTracks(playlistId: String, orderedTrackIds: List<String>) {
        synchronized(lock) {
            ensureLoadedLocked()
            val p = playlists.firstOrNull { it.id == playlistId } ?: return
            val map = p.tracks.associateBy { it.id }
            val next = ArrayList<TrackRef>(p.tracks.size)
            for (tid in orderedTrackIds) {
                map[tid]?.let { next.add(it) }
            }
            for (t in p.tracks) {
                if (next.none { it.id == t.id }) next.add(t)
            }
            p.tracks.clear()
            p.tracks.addAll(next)
        }
        saveAsync()
        notifyListeners()
    }

    @JvmStatic
    fun showAddToPlaylistDialog(context: Context, message: MessageObject?) {
        if (message == null || !message.isMusic) return
        val list = getPlaylists()
        val accent = BalgramSettingsUi.accentColor()
        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, AndroidUtilities.dp(6f), 0, AndroidUtilities.dp(4f))
        }
        var dialogRef: AlertDialog? = null

        container.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("+ Новый плейлист", "+ New playlist"),
                subtitle = BalgramLocale.tr("Создать и добавить этот трек", "Create and add this track"),
                titleColor = accent,
                showChevron = false,
                showDivider = list.isNotEmpty()
            ) {
                dialogRef?.dismiss()
                showCreatePlaylistDialog(context, listOf(message)) { created ->
                    Toast.makeText(
                        context,
                        BalgramLocale.trFmt(
                            "Добавлено в «%s»",
                            "Added to \"%s\"",
                            created.name
                        ),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )

        list.forEachIndexed { idx, p ->
            container.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = p.name,
                    subtitle = BalgramLocale.trFmt("%d трек(ов)", "%d track(s)", p.tracks.size),
                    showChevron = false,
                    showDivider = idx < list.lastIndex
                ) {
                    val added = addTrackToPlaylist(p.id, message)
                    Toast.makeText(
                        context,
                        if (added) {
                            BalgramLocale.trFmt("Добавлено в «%s»", "Added to \"%s\"", p.name)
                        } else {
                            BalgramLocale.tr("Трек уже в этом плейлисте", "Track is already in this playlist")
                        },
                        Toast.LENGTH_SHORT
                    ).show()
                    dialogRef?.dismiss()
                }
            )
        }

        val scroll = ScrollView(context).apply { addView(container) }
        dialogRef = AlertDialog.Builder(context)
            .setTitle(BalgramLocale.tr("Добавить в плейлист", "Add to playlist"))
            .setView(scroll)
            .setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
            .create()
        dialogRef.show()
    }

    @JvmStatic
    fun showCreatePlaylistDialog(
        context: Context,
        initialTracks: List<MessageObject> = emptyList(),
        editing: Playlist? = null,
        onSaved: (Playlist) -> Unit
    ) {
        val wrap = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(AndroidUtilities.dp(20f), AndroidUtilities.dp(10f), AndroidUtilities.dp(20f), AndroidUtilities.dp(6f))
        }
        val nameInput = EditText(context).apply {
            hint = BalgramLocale.tr("Название плейлиста", "Playlist name")
            setText(editing?.name.orEmpty())
            setSelection(text.length)
            setSingleLine(true)
            setTextColor(Theme.getColor(Theme.key_dialogTextBlack))
            setHintTextColor(Theme.getColor(Theme.key_dialogTextHint))
        }
        val descInput = EditText(context).apply {
            hint = BalgramLocale.tr("Описание (необязательно)", "Description (optional)")
            setText(editing?.description.orEmpty())
            setSelection(text.length)
            maxLines = 2
            setTextColor(Theme.getColor(Theme.key_dialogTextBlack))
            setHintTextColor(Theme.getColor(Theme.key_dialogTextHint))
        }
        wrap.addView(nameInput, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        wrap.addView(
            descInput,
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = AndroidUtilities.dp(10f)
            }
        )

        val selectedColor = intArrayOf(editing?.color ?: ACCENT_PALETTE[0])
        val swatchesScroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
        }
        val swatchesRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, AndroidUtilities.dp(14f), 0, AndroidUtilities.dp(4f))
        }
        val circles = ArrayList<FrameLayout>()
        fun refreshSwatches() {
            circles.forEachIndexed { idx, frame ->
                val c = ACCENT_PALETTE[idx]
                val sel = c == selectedColor[0]
                frame.background = if (sel) {
                    PureDrawableFactory.createCircleWithStroke(c, BalgramSettingsUi.textPrimary(), 2.5f)
                } else {
                    PureDrawableFactory.createCircle(c)
                }
                frame.removeAllViews()
                if (sel) {
                    frame.addView(TextView(context).apply {
                        text = "✓"
                        setTextColor(Color.WHITE)
                        setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
                        typeface = AndroidUtilities.bold()
                        gravity = Gravity.CENTER
                    }, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT.toFloat()))
                }
            }
        }
        ACCENT_PALETTE.forEach { color ->
            val circle = FrameLayout(context).apply {
                setOnClickListener {
                    selectedColor[0] = color
                    refreshSwatches()
                }
            }
            circles.add(circle)
            swatchesRow.addView(
                circle,
                LinearLayout.LayoutParams(AndroidUtilities.dp(32f), AndroidUtilities.dp(32f)).apply {
                    rightMargin = AndroidUtilities.dp(10f)
                }
            )
        }
        refreshSwatches()
        swatchesScroll.addView(swatchesRow)
        wrap.addView(swatchesScroll)

        val isEdit = editing != null
        AlertDialog.Builder(context)
            .setTitle(
                if (isEdit) BalgramLocale.tr("Редактировать плейлист", "Edit playlist")
                else BalgramLocale.tr("Новый плейлист", "New playlist")
            )
            .setView(wrap)
            .setPositiveButton(
                if (isEdit) BalgramLocale.tr("Сохранить", "Save")
                else BalgramLocale.tr("Создать", "Create")
            ) { _, _ ->
                val name = nameInput.text?.toString()?.trim().orEmpty()
                val desc = descInput.text?.toString()?.trim().orEmpty()
                if (name.isEmpty()) {
                    Toast.makeText(
                        context,
                        BalgramLocale.tr("Введите название", "Enter a name"),
                        Toast.LENGTH_SHORT
                    ).show()
                    return@setPositiveButton
                }
                if (editing != null) {
                    updatePlaylist(editing.id, name, desc, selectedColor[0])
                    onSaved(editing.copy(name = name, description = desc, color = selectedColor[0]))
                } else {
                    val refs = initialTracks.mapNotNull { toTrackRef(it) }
                    val created = createPlaylist(name, desc, selectedColor[0], refs)
                    onSaved(created)
                }
            }
            .setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
            .show()
    }

    /**
     * Resolves playlist TrackRefs back into live Telegram MessageObjects directly from
     * local MessagesStorage (or network fallback via TL_messages_getMessages / TL_channels_getMessages)
     * and plays them directly via MediaController without copying files.
     */
    @JvmStatic
    fun playPlaylist(
        context: Context,
        playlist: Playlist,
        shuffle: Boolean = false,
        startTrackId: String? = null,
        fragment: BaseFragment? = null
    ) {
        if (playlist.tracks.isEmpty()) {
            Toast.makeText(
                context,
                BalgramLocale.tr("В плейлисте пока нет треков", "This playlist is empty"),
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val progress = AlertDialog(context, AlertDialog.ALERT_TYPE_SPINNER)
        progress.showDelayed(200)

        val tracksSnapshot = ArrayList(playlist.tracks)
        Utilities.globalQueue.postRunnable {
            val resolvedMap = LinkedHashMap<String, MessageObject>()
            val missingByDialog = LinkedHashMap<Long, MutableList<TrackRef>>()

            for (ref in tracksSnapshot) {
                if (ref.messageId <= 0) continue
                val account = ref.account.takeIf { it in 0 until UserConfig.MAX_ACCOUNT_COUNT }
                    ?: UserConfig.selectedAccount
                val msg = try {
                    MessagesStorage.getInstance(account).getMessage(ref.dialogId, ref.messageId.toLong())
                } catch (_: Throwable) {
                    null
                }
                if (msg != null && msg.media != null) {
                    val mo = MessageObject(account, msg, false, true)
                    if (mo.isMusic) {
                        resolvedMap[ref.id] = mo
                        continue
                    }
                }
                missingByDialog.getOrPut(ref.dialogId) { ArrayList() }.add(ref)
            }

            fun finishOnUi() {
                AndroidUtilities.runOnUIThread {
                    try {
                        progress.dismiss()
                    } catch (_: Throwable) {
                    }
                    val ordered = tracksSnapshot.mapNotNull { resolvedMap[it.id] }
                    if (ordered.isEmpty()) {
                        Toast.makeText(
                            context,
                            BalgramLocale.tr(
                                "Не удалось загрузить треки из кэша/чатов Telegram",
                                "Couldn't load tracks from Telegram messages/cache"
                            ),
                            Toast.LENGTH_LONG
                        ).show()
                        return@runOnUIThread
                    }

                    val playbackList = ArrayList(ordered)
                    if (shuffle && playbackList.size > 1) {
                        val starter = startTrackId?.let { resolvedMap[it] }
                        Collections.shuffle(playbackList)
                        if (starter != null) {
                            playbackList.remove(starter)
                            playbackList.add(0, starter)
                        }
                    }

                    val chosen = if (startTrackId != null && !shuffle) {
                        resolvedMap[startTrackId] ?: playbackList.first()
                    } else {
                        playbackList.first()
                    }

                    val mc = MediaController.getInstance()
                    // Reverse list if needed so playback walks index 0..N-1 in expected order
                    val mcList = ArrayList(playbackList.reversed())
                    mc.setPlaylist(mcList, chosen, 0L, false, null, 0L)
                    mc.playMessage(chosen)
                    try {
                        val provider = fragment?.resourceProvider
                        AudioPlayerAlert(context, provider).show()
                    } catch (_: Throwable) {
                    }
                }
            }

            if (missingByDialog.isEmpty()) {
                finishOnUi()
                return@postRunnable
            }

            val pending = AtomicInteger(missingByDialog.size)
            for ((dialogId, refs) in missingByDialog) {
                val account = refs.first().account.takeIf { it in 0 until UserConfig.MAX_ACCOUNT_COUNT }
                    ?: UserConfig.selectedAccount
                val ids = ArrayList(refs.map { it.messageId }.distinct())
                val mc = MessagesController.getInstance(account)
                val cm = ConnectionsManager.getInstance(account)

                val onResp = { response: org.telegram.tgnet.TLObject? ->
                    if (response is TLRPC.messages_Messages) {
                        val byMsgId = response.messages.associateBy { it.id }
                        for (ref in refs) {
                            val raw = byMsgId[ref.messageId] ?: continue
                            val mo = MessageObject(account, raw, false, true)
                            if (mo.isMusic) {
                                synchronized(resolvedMap) {
                                    resolvedMap[ref.id] = mo
                                }
                            }
                        }
                    }
                    if (pending.decrementAndGet() == 0) finishOnUi()
                }

                if (dialogId < 0L && !DialogObject.isEncryptedDialog(dialogId)) {
                    val chat = mc.getChat(-dialogId)
                    if (chat != null && chat.broadcast || chat != null && chat.megagroup) {
                        val req = TLRPC.TL_channels_getMessages()
                        req.channel = mc.getInputChannel(-dialogId)
                        req.id.addAll(ids)
                        cm.sendRequest(req) { response, _ -> onResp(response) }
                    } else {
                        val req = TLRPC.TL_messages_getMessages()
                        req.id.addAll(ids)
                        cm.sendRequest(req) { response, _ -> onResp(response) }
                    }
                } else {
                    val req = TLRPC.TL_messages_getMessages()
                    req.id.addAll(ids)
                    cm.sendRequest(req) { response, _ -> onResp(response) }
                }
            }
        }
    }
}
