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
import android.widget.ScrollView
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
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.Components.LayoutHelper
import java.util.Collections

/**
 * "Мои плейлисты" / "My Playlists" screen.
 * Manage local Telegram-music playlists, launch full or shuffled playback,
 * and reorder or remove tracks inside any playlist.
 */
class PlaylistsActivity : BaseFragment(), BalgramPlaylistManager.Listener {

    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null

    override fun onFragmentCreate(): Boolean {
        BalgramPlaylistManager.addListener(this)
        return super.onFragmentCreate()
    }

    override fun onFragmentDestroy() {
        BalgramPlaylistManager.removeListener(this)
        super.onFragmentDestroy()
    }

    override fun onPlaylistsChanged() {
        parentActivity?.let { rebuildUi(it) }
    }

    override fun onResume() {
        super.onResume()
        parentActivity?.let { rebuildUi(it) }
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle(BalgramLocale.tr("Мои плейлисты", "My Playlists"))
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                when (id) {
                    -1 -> finishFragment()
                    1 -> BalgramPlaylistManager.showCreatePlaylistDialog(context) {
                        rebuildUi(context)
                    }
                }
            }
        })
        actionBar.createMenu().addItem(1, R.drawable.msg_add)

        val (scroll, content) = BalgramSettingsUi.createScrollRoot(context, actionBar, bottomExtraDp = 32)
        rootScroll = scroll
        contentLayout = content
        fragmentView = scroll

        rebuildUi(context)
        return scroll
    }

    private fun rebuildUi(context: Context) {
        val container = contentLayout ?: return
        container.removeAllViews()
        actionBar?.setTitle(BalgramLocale.tr("Мои плейлисты", "My Playlists"))
        BalgramSettingsUi.refreshScaffold(rootScroll, actionBar)

        val accent = BalgramSettingsUi.accentColor()
        val onAccent = BalgramSettingsUi.onAccentColor(accent)
        val textPrimary = BalgramSettingsUi.textPrimary()
        val textSecondary = BalgramSettingsUi.textSecondary()
        val playlists = BalgramPlaylistManager.getPlaylists()

        val createBtn = BalgramSettingsUi.createPrimaryButton(
            context = context,
            label = BalgramLocale.tr("Создать плейлист", "Create playlist"),
            bgColor = accent,
            fgColor = onAccent
        ) {
            BalgramPlaylistManager.showCreatePlaylistDialog(context) {
                rebuildUi(context)
            }
        }
        val m = BalgramSettingsUi.sideMarginPx()
        container.addView(createBtn, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            setMargins(m, AndroidUtilities.dp(10f), m, AndroidUtilities.dp(10f))
        })

        if (playlists.isEmpty()) {
            val emptyCard = BalgramSettingsUi.createCard(context).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(AndroidUtilities.dp(20f), AndroidUtilities.dp(32f), AndroidUtilities.dp(20f), AndroidUtilities.dp(32f))
            }
            emptyCard.addView(TextView(context).apply {
                text = "🎵"
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 34f)
                gravity = Gravity.CENTER
            })
            emptyCard.addView(TextView(context).apply {
                text = BalgramLocale.tr("Плейлистов пока нет", "No playlists yet")
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17f)
                typeface = AndroidUtilities.bold()
                setTextColor(textPrimary)
                gravity = Gravity.CENTER
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = AndroidUtilities.dp(10f)
            })
            emptyCard.addView(TextView(context).apply {
                text = BalgramLocale.tr(
                    "Нажмите на любой трек в чате или плеере и выберите «Добавить в плейлист» — файлы не копируются.",
                    "Tap any track in chat or player and select \"Add to playlist\" — audio plays directly from Telegram without duplicating files."
                )
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f)
                setTextColor(textSecondary)
                gravity = Gravity.CENTER
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = AndroidUtilities.dp(6f)
            })
            BalgramSettingsUi.addCardWithEdges(container, emptyCard, topDp = 6f)
            return
        }

        container.addView(
            BalgramSettingsUi.createSectionHeader(
                context,
                BalgramLocale.trFmt("Плейлисты (%d)", "Playlists (%d)", playlists.size),
                topDp = 8f
            )
        )
        val card = BalgramSettingsUi.createCard(context)
        playlists.forEachIndexed { idx, pl ->
            val wrapper = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                background = BalgramSettingsUi.createRowRipple()
                setOnClickListener {
                    presentFragment(PlaylistDetailActivity(pl.id))
                }
            }
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(12f), AndroidUtilities.dp(12f), AndroidUtilities.dp(12f))
            }
            val dotBox = FrameLayout(context).apply {
                background = PureDrawableFactory.createRoundedRect(pl.color, 12f)
                addView(ImageView(context).apply {
                    setImageResource(R.drawable.msg_filled_data_music)
                    setColorFilter(Color.WHITE)
                    scaleType = ImageView.ScaleType.CENTER_INSIDE
                }, LayoutHelper.createFrame(20, 20, Gravity.CENTER))
            }
            row.addView(dotBox, LinearLayout.LayoutParams(AndroidUtilities.dp(42f), AndroidUtilities.dp(42f)).apply {
                rightMargin = AndroidUtilities.dp(14f)
            })

            val col = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
            col.addView(TextView(context).apply {
                text = pl.name
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f)
                typeface = AndroidUtilities.bold()
                setTextColor(textPrimary)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            })
            val subText = buildString {
                append(BalgramLocale.trFmt("%d трек(ов)", "%d track(s)", pl.tracks.size))
                if (pl.description.isNotBlank()) {
                    append(" · ").append(pl.description)
                }
            }
            col.addView(TextView(context).apply {
                text = subText
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
                setTextColor(textSecondary)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = AndroidUtilities.dp(2f)
            })
            row.addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

            val playBtn = ImageView(context).apply {
                setImageResource(R.drawable.ic_action_play)
                setColorFilter(pl.color)
                setPadding(AndroidUtilities.dp(8f), AndroidUtilities.dp(8f), AndroidUtilities.dp(8f), AndroidUtilities.dp(8f))
                background = BalgramSettingsUi.createRowRipple()
                setOnClickListener {
                    BalgramPlaylistManager.playPlaylist(context, pl, shuffle = false, fragment = this@PlaylistsActivity)
                }
            }
            row.addView(playBtn, LinearLayout.LayoutParams(AndroidUtilities.dp(38f), AndroidUtilities.dp(38f)))

            wrapper.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
            if (idx < playlists.lastIndex) {
                wrapper.addView(BalgramSettingsUi.createDivider(context, 72f))
            }
            card.addView(wrapper)
        }
        BalgramSettingsUi.addCardWithEdges(container, card)
    }
}

/**
 * Detail view for a single playlist: Play all, Shuffle, Rename/Edit, Delete,
 * drag-to-reorder tracks, and swipe/tap to remove.
 */
class PlaylistDetailActivity(private val playlistId: String) : BaseFragment(), BalgramPlaylistManager.Listener {

    private var rootLayout: LinearLayout? = null
    private var tracks: MutableList<BalgramPlaylistManager.TrackRef> = ArrayList()
    private var adapter: TracksAdapter? = null
    private var headerTitleTv: TextView? = null
    private var headerMetaTv: TextView? = null
    private var emptyTv: TextView? = null
    private var playAllWrap: FrameLayout? = null
    private var shuffleBtn: TextView? = null

    override fun onResume() {
        super.onResume()
        val pl = BalgramPlaylistManager.getPlaylistById(playlistId)
        actionBar?.setTitle(pl?.name ?: BalgramLocale.tr("Плейлист", "Playlist"))
        if (pl != null) {
            headerTitleTv?.text = pl.name
            headerMetaTv?.text = buildMeta(pl)
        }
        emptyTv?.text = BalgramLocale.tr(
            "Нет треков. Добавьте музыку через контекстное меню в чате или плеере.",
            "No tracks yet. Add songs via the context menu in chat or player."
        )
        shuffleBtn?.text = BalgramLocale.tr("Вперемешку", "Shuffle")
        playAllWrap?.let { wrap ->
            val ctx = wrap.context
            wrap.removeAllViews()
            wrap.addView(
                BalgramSettingsUi.createPrimaryButton(
                    context = ctx,
                    label = BalgramLocale.tr("Воспроизвести", "Play all"),
                    bgColor = pl?.color ?: BalgramSettingsUi.accentColor(),
                    fgColor = Color.WHITE
                ) {
                    BalgramPlaylistManager.getPlaylistById(playlistId)?.let {
                        BalgramPlaylistManager.playPlaylist(ctx, it, shuffle = false, fragment = this)
                    }
                },
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
        }
    }

    override fun onFragmentCreate(): Boolean {
        BalgramPlaylistManager.addListener(this)
        return super.onFragmentCreate()
    }

    override fun onFragmentDestroy() {
        BalgramPlaylistManager.removeListener(this)
        super.onFragmentDestroy()
    }

    override fun onPlaylistsChanged() {
        val pl = BalgramPlaylistManager.getPlaylistById(playlistId)
        if (pl == null) {
            finishFragment()
            return
        }
        actionBar?.setTitle(pl.name)
        headerTitleTv?.text = pl.name
        headerMetaTv?.text = buildMeta(pl)
        tracks.clear()
        tracks.addAll(pl.tracks)
        adapter?.notifyDataSetChanged()
        emptyTv?.visibility = if (tracks.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun buildMeta(pl: BalgramPlaylistManager.Playlist): String {
        val totalSec = pl.tracks.sumOf { it.durationSec }
        val durText = BalgramMusicRecapManager.formatDuration(totalSec * 1000L)
        return buildString {
            append(BalgramLocale.trFmt("%d трек(ов) · %s", "%d track(s) · %s", pl.tracks.size, durText))
            if (pl.description.isNotBlank()) {
                append("\n").append(pl.description)
            }
        }
    }

    override fun createView(context: Context): View {
        val pl = BalgramPlaylistManager.getPlaylistById(playlistId)
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle(pl?.name ?: BalgramLocale.tr("Плейлист", "Playlist"))
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                val cur = BalgramPlaylistManager.getPlaylistById(playlistId) ?: run {
                    finishFragment()
                    return
                }
                when (id) {
                    -1 -> finishFragment()
                    1 -> BalgramPlaylistManager.showCreatePlaylistDialog(context, editing = cur) { onPlaylistsChanged() }
                    2 -> AlertDialog.Builder(context)
                        .setTitle(BalgramLocale.tr("Удалить плейлист?", "Delete playlist?"))
                        .setMessage(BalgramLocale.trFmt("Удалить «%s»?", "Delete \"%s\"?", cur.name))
                        .setPositiveButton(BalgramLocale.tr("Удалить", "Delete")) { _, _ ->
                            BalgramPlaylistManager.deletePlaylist(playlistId)
                            finishFragment()
                        }
                        .setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
                        .show()
                }
            }
        })
        val menu = actionBar.createMenu()
        menu.addItem(1, R.drawable.msg_edit)
        menu.addItem(2, R.drawable.msg_delete)

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(BalgramSettingsUi.screenBackgroundColor())
        }
        rootLayout = root
        fragmentView = root

        if (pl == null) {
            return root
        }

        tracks.clear()
        tracks.addAll(pl.tracks)

        val accent = pl.color
        val textPrimary = BalgramSettingsUi.textPrimary()
        val textSecondary = BalgramSettingsUi.textSecondary()

        // Header card
        val headerCard = BalgramSettingsUi.createCard(context).apply {
            setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(16f), AndroidUtilities.dp(16f), AndroidUtilities.dp(14f))
        }
        val titleTv = TextView(context).apply {
            text = pl.name
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 19f)
            typeface = AndroidUtilities.bold()
            setTextColor(textPrimary)
        }
        headerTitleTv = titleTv
        val metaTv = TextView(context).apply {
            text = buildMeta(pl)
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f)
            setTextColor(textSecondary)
        }
        headerMetaTv = metaTv
        headerCard.addView(titleTv)
        headerCard.addView(metaTv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = AndroidUtilities.dp(4f)
        })

        val btnRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val playBtnWrap = FrameLayout(context).apply {
            addView(
                BalgramSettingsUi.createPrimaryButton(
                    context = context,
                    label = BalgramLocale.tr("Воспроизвести", "Play all"),
                    bgColor = accent,
                    fgColor = Color.WHITE
                ) {
                    BalgramPlaylistManager.getPlaylistById(playlistId)?.let {
                        BalgramPlaylistManager.playPlaylist(context, it, shuffle = false, fragment = this@PlaylistDetailActivity)
                    }
                },
                FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
        }
        playAllWrap = playBtnWrap
        btnRow.addView(
            playBtnWrap,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                rightMargin = AndroidUtilities.dp(8f)
            }
        )
        val shuffleButton = BalgramSettingsUi.createSecondaryButton(
            context = context,
            label = BalgramLocale.tr("Вперемешку", "Shuffle"),
            tintColor = accent
        ) {
            BalgramPlaylistManager.getPlaylistById(playlistId)?.let {
                BalgramPlaylistManager.playPlaylist(context, it, shuffle = true, fragment = this)
            }
        }
        shuffleBtn = shuffleButton
        btnRow.addView(
            shuffleButton,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )
        headerCard.addView(btnRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = AndroidUtilities.dp(14f)
        })
        BalgramSettingsUi.addCardWithEdges(root, headerCard, topDp = 10f, bottomDp = 8f)

        val empty = TextView(context).apply {
            text = BalgramLocale.tr(
                "Нет треков. Добавьте музыку через контекстное меню в чате или плеере.",
                "No tracks yet. Add songs via the context menu in chat or player."
            )
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f)
            setTextColor(textSecondary)
            gravity = Gravity.CENTER
            setPadding(AndroidUtilities.dp(24f), AndroidUtilities.dp(36f), AndroidUtilities.dp(24f), AndroidUtilities.dp(36f))
            visibility = if (tracks.isEmpty()) View.VISIBLE else View.GONE
        }
        emptyTv = empty
        root.addView(empty)

        lateinit var touchHelper: ItemTouchHelper
        val rv = RecyclerView(context).apply {
            layoutManager = LinearLayoutManager(context)
        }
        val rvAdapter = TracksAdapter(
            items = tracks,
            accent = accent,
            textPrimary = textPrimary,
            textSecondary = textSecondary,
            onPlayTrack = { ref ->
                BalgramPlaylistManager.getPlaylistById(playlistId)?.let {
                    BalgramPlaylistManager.playPlaylist(context, it, shuffle = false, startTrackId = ref.id, fragment = this)
                }
            },
            onStartDrag = { vh -> touchHelper.startDrag(vh) },
            onDelete = { pos ->
                BalgramPlaylistManager.removeTrack(playlistId, pos)
            }
        )
        adapter = rvAdapter
        rv.adapter = rvAdapter

        touchHelper = ItemTouchHelper(object : ItemTouchHelper.SimpleCallback(
            ItemTouchHelper.UP or ItemTouchHelper.DOWN,
            ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT
        ) {
            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean {
                val from = viewHolder.adapterPosition
                val to = target.adapterPosition
                if (from == RecyclerView.NO_POSITION || to == RecyclerView.NO_POSITION) return false
                Collections.swap(tracks, from, to)
                rvAdapter.notifyItemMoved(from, to)
                return true
            }

            override fun clearView(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder) {
                super.clearView(recyclerView, viewHolder)
                BalgramPlaylistManager.reorderTracks(playlistId, tracks.map { it.id })
            }

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val pos = viewHolder.adapterPosition
                if (pos != RecyclerView.NO_POSITION) {
                    BalgramPlaylistManager.removeTrack(playlistId, pos)
                }
            }
        })
        touchHelper.attachToRecyclerView(rv)

        root.addView(rv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        return root
    }

    private class TracksAdapter(
        private val items: MutableList<BalgramPlaylistManager.TrackRef>,
        private val accent: Int,
        private val textPrimary: Int,
        private val textSecondary: Int,
        private val onPlayTrack: (BalgramPlaylistManager.TrackRef) -> Unit,
        private val onStartDrag: (RecyclerView.ViewHolder) -> Unit,
        private val onDelete: (Int) -> Unit
    ) : RecyclerView.Adapter<TracksAdapter.VH>() {

        class VH(
            val row: LinearLayout,
            val title: TextView,
            val subtitle: TextView,
            val dur: TextView,
            val delBtn: ImageView,
            val handle: ImageView
        ) : RecyclerView.ViewHolder(row)

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val ctx = parent.context
            val row = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = BalgramSettingsUi.createRowRipple()
                setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(10f), AndroidUtilities.dp(8f), AndroidUtilities.dp(10f))
                layoutParams = RecyclerView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            }
            val col = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
            val title = TextView(ctx).apply {
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15.5f)
                setTextColor(textPrimary)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }
            val sub = TextView(ctx).apply {
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
                setTextColor(textSecondary)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }
            col.addView(title)
            col.addView(sub)
            row.addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

            val dur = TextView(ctx).apply {
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f)
                setTextColor(textSecondary)
            }
            row.addView(dur, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { leftMargin = AndroidUtilities.dp(6f) })

            val del = ImageView(ctx).apply {
                setImageResource(R.drawable.msg_delete)
                setColorFilter(textSecondary)
                setPadding(AndroidUtilities.dp(8f), AndroidUtilities.dp(8f), AndroidUtilities.dp(8f), AndroidUtilities.dp(8f))
            }
            row.addView(del, LinearLayout.LayoutParams(AndroidUtilities.dp(34f), AndroidUtilities.dp(34f)))

            val handle = ImageView(ctx).apply {
                setImageResource(R.drawable.list_reorder)
                setColorFilter(PureThemePalette.withAlpha(accent, 0xCC))
                setPadding(AndroidUtilities.dp(8f), AndroidUtilities.dp(8f), AndroidUtilities.dp(8f), AndroidUtilities.dp(8f))
            }
            row.addView(handle, LinearLayout.LayoutParams(AndroidUtilities.dp(34f), AndroidUtilities.dp(34f)))

            return VH(row, title, sub, dur, del, handle)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val item = items[position]
            holder.title.text = item.title
            holder.subtitle.text = item.artist
            holder.dur.text = AndroidUtilities.formatShortDuration(item.durationSec)
            holder.row.setOnClickListener { onPlayTrack(item) }
            holder.delBtn.setOnClickListener {
                val p = holder.adapterPosition
                if (p != RecyclerView.NO_POSITION) onDelete(p)
            }
            holder.handle.setOnTouchListener { _, event ->
                if (event.actionMasked == MotionEvent.ACTION_DOWN) onStartDrag(holder)
                false
            }
        }

        override fun getItemCount(): Int = items.size
    }
}
