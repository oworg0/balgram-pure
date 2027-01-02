package com.balgram.pure.player

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.tier.BalgramFeatureRegistry
import com.balgram.pure.ui.common.BalgramSettingsUi
import com.balgram.pure.ui.theme.PureDrawableFactory
import com.balgram.pure.ui.theme.PureThemePalette
import com.balgram.pure.ui.theme.PureUiStyleHelper
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.MediaController
import org.telegram.messenger.MessageObject
import org.telegram.messenger.NotificationCenter
import org.telegram.messenger.R
import org.telegram.messenger.SharedConfig
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.Components.AudioPlayerAlert
import org.telegram.ui.Components.LayoutHelper
import org.telegram.ui.Components.PlayPauseDrawable
import org.telegram.ui.DialogsActivity
import org.telegram.ui.MainTabsActivity
import java.util.Locale
import kotlin.math.min

/**
 * Compact Music tab screen embedded inside MainTabsActivity when enabled in dock settings.
 * Shows local search with history chips, active playback controls, quick access (Playlists,
 * Artists, Import from device, Music Recap, Sleep Timer, Player Settings), local imported
 * audio library, and upcoming queue preview.
 */
class BalgramMusicTabActivity : BaseFragment(),
    MainTabsActivity.TabFragmentDelegate,
    NotificationCenter.NotificationCenterDelegate,
    BalgramSleepTimer.Listener,
    BalgramPlaylistManager.Listener,
    LocalAudioLibraryManager.Listener {

    private var rootFrame: FrameLayout? = null
    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null
    private var resultsContainer: LinearLayout? = null
    private var mainContentContainer: LinearLayout? = null
    private var searchInputRef: EditText? = null
    private var searchClearBtn: ImageView? = null
    private var currentQuery: String = ""
    private var observersGroup: NotificationCenter.ObserversGroup? = null
    private var topInsetPx = 0
    private var bottomInsetPx = 0

    override fun onFragmentCreate(): Boolean {
        observersGroup = NotificationCenter.getInstance(currentAccount)
            .createObserversGroup(this)
            .add(NotificationCenter.messagePlayingDidStart)
            .add(NotificationCenter.messagePlayingPlayStateChanged)
            .add(NotificationCenter.messagePlayingDidReset)
            .add(NotificationCenter.messagePlayingProgressDidChanged)
            .add(NotificationCenter.musicDidLoad)
        BalgramSleepTimer.addListener(this)
        BalgramPlaylistManager.addListener(this)
        LocalAudioLibraryManager.addListener(this)
        return super.onFragmentCreate()
    }

    override fun onFragmentDestroy() {
        observersGroup?.removeAllObservers()
        observersGroup = null
        BalgramSleepTimer.removeListener(this)
        BalgramPlaylistManager.removeListener(this)
        LocalAudioLibraryManager.removeListener(this)
        super.onFragmentDestroy()
    }

    override fun onActivityResultFragment(requestCode: Int, resultCode: Int, data: Intent?) {
        if (LocalAudioLibraryManager.handleActivityResult(parentActivity, requestCode, resultCode, data) {
                parentActivity?.let { rebuildUi(it) }
            }
        ) {
            return
        }
        super.onActivityResultFragment(requestCode, resultCode, data)
    }

    override fun onResume() {
        super.onResume()
        parentActivity?.let { rebuildUi(it) }
    }

    override fun onParentTabAppear() {
        parentActivity?.let { rebuildUi(it) }
    }

    override fun onParentScrollToTop() {
        rootScroll?.smoothScrollTo(0, 0)
    }

    override fun canParentTabsSlide(ev: MotionEvent?, forward: Boolean): Boolean = true

    override fun didReceivedNotification(id: Int, account: Int, vararg args: Any?) {
        if (id == NotificationCenter.messagePlayingProgressDidChanged) {
            updateProgressOnly()
            return
        }
        parentActivity?.let { rebuildUi(it) }
    }

    override fun onSleepTimerChanged(active: Boolean, endOfTrack: Boolean, remainingMs: Long) {
        AndroidUtilities.runOnUIThread {
            val ctx = parentActivity ?: return@runOnUIThread
            rebuildUi(ctx)
        }
    }

    override fun onPlaylistsChanged() {
        AndroidUtilities.runOnUIThread {
            val ctx = parentActivity ?: return@runOnUIThread
            rebuildUi(ctx)
        }
    }

    override fun onLocalLibraryChanged() {
        AndroidUtilities.runOnUIThread {
            val ctx = parentActivity ?: return@runOnUIThread
            rebuildUi(ctx)
        }
    }

    private var trackProgressBar: ProgressBar? = null
    private var trackElapsedTv: TextView? = null
    private var trackDurationTv: TextView? = null

    private fun updateProgressOnly() {
        val bar = trackProgressBar ?: return
        val playing = MediaController.getInstance().playingMessageObject ?: return
        val durSec = playing.duration.toInt().coerceAtLeast(1)
        val progSec = playing.audioProgressSec.coerceIn(0, durSec)
        bar.max = durSec
        bar.progress = progSec
        trackElapsedTv?.text = AndroidUtilities.formatShortDuration(progSec)
        trackDurationTv?.text = AndroidUtilities.formatShortDuration(durSec)
    }

    override fun createView(context: Context): View {
        hasOwnBackground = true
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle(BalgramLocale.tr("Музыка", "Music"))
        PureUiStyleHelper.applyActionBarStyle(actionBar)

        val frame = FrameLayout(context).apply {
            setBackgroundColor(BalgramSettingsUi.screenBackgroundColor())
        }
        rootFrame = frame

        val scroll = ScrollView(context).apply {
            isVerticalScrollBarEnabled = false
            clipToPadding = false
        }
        rootScroll = scroll

        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        contentLayout = content

        // Persistent search bar (not recreated on every player/progress refresh so focus stays intact)
        content.addView(buildSearchBar(context))

        val resWrap = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        resultsContainer = resWrap
        content.addView(resWrap)

        val mainWrap = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        mainContentContainer = mainWrap
        content.addView(mainWrap)

        scroll.addView(
            content,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        )

        frame.addView(scroll, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT.toFloat()))
        ViewCompat.setOnApplyWindowInsetsListener(frame) { _, insets ->
            val sys = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            topInsetPx = sys.top
            bottomInsetPx = sys.bottom
            applyScrollPadding()
            insets
        }
        applyScrollPadding()
        rebuildUi(context)
        fragmentView = frame
        return frame
    }

    private fun applyScrollPadding() {
        val actionH = ActionBar.getCurrentActionBarHeight()
        val dockExtra = AndroidUtilities.dp((DialogsActivity.MAIN_TABS_HEIGHT_WITH_MARGINS + 18).toFloat())
        rootScroll?.setPadding(0, topInsetPx + actionH + AndroidUtilities.dp(4f), 0, bottomInsetPx + dockExtra)
    }

    private fun buildSearchBar(context: Context): View {
        val sideM = BalgramSettingsUi.sideMarginPx()
        val wrap = FrameLayout(context).apply {
            setPadding(sideM, AndroidUtilities.dp(6f), sideM, AndroidUtilities.dp(4f))
        }
        val barBg = BalgramSettingsUi.cardBackgroundColor()
        val textPrimary = BalgramSettingsUi.textPrimary()
        val textSecondary = BalgramSettingsUi.textSecondary()

        val pill = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = PureDrawableFactory.createPill(barBg, 21f)
            setPadding(AndroidUtilities.dp(14f), AndroidUtilities.dp(4f), AndroidUtilities.dp(8f), AndroidUtilities.dp(4f))
            minimumHeight = AndroidUtilities.dp(42f)
        }
        pill.addView(ImageView(context).apply {
            setImageResource(R.drawable.outline_search_1_24)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setColorFilter(textSecondary)
        }, LinearLayout.LayoutParams(AndroidUtilities.dp(19f), AndroidUtilities.dp(19f)).apply {
            rightMargin = AndroidUtilities.dp(10f)
        })

        val edit = EditText(context).apply {
            hint = BalgramLocale.tr("Поиск треков, артистов, плейлистов", "Search tracks, artists, playlists")
            setText(currentQuery)
            setSingleLine(true)
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            background = null
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.8f)
            setTextColor(textPrimary)
            setHintTextColor(textSecondary)
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                override fun afterTextChanged(s: Editable?) {
                    val next = s?.toString().orEmpty()
                    if (next != currentQuery) {
                        currentQuery = next
                        searchClearBtn?.visibility = if (next.isNotEmpty()) View.VISIBLE else View.GONE
                        parentActivity?.let { renderSearchSection(it) }
                    }
                }
            })
            setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                    val q = text?.toString()?.trim().orEmpty()
                    if (q.length >= 2) {
                        LocalAudioLibraryManager.addSearchQuery(q)
                        parentActivity?.let { renderSearchSection(it) }
                    }
                    AndroidUtilities.hideKeyboard(this)
                    true
                } else {
                    false
                }
            }
        }
        searchInputRef = edit
        pill.addView(edit, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        val clearBtn = ImageView(context).apply {
            setImageResource(R.drawable.msg_close)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setColorFilter(textSecondary)
            setPadding(AndroidUtilities.dp(6f), AndroidUtilities.dp(6f), AndroidUtilities.dp(6f), AndroidUtilities.dp(6f))
            background = BalgramSettingsUi.createRowRipple()
            visibility = if (currentQuery.isNotEmpty()) View.VISIBLE else View.GONE
            setOnClickListener {
                searchInputRef?.setText("")
                currentQuery = ""
                visibility = View.GONE
                parentActivity?.let { renderSearchSection(it) }
            }
        }
        searchClearBtn = clearBtn
        pill.addView(clearBtn, LinearLayout.LayoutParams(AndroidUtilities.dp(30f), AndroidUtilities.dp(30f)))

        wrap.addView(pill, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT.toFloat()))
        return wrap
    }

    private fun renderSearchSection(context: Context) {
        val wrap = resultsContainer ?: return
        val mainWrap = mainContentContainer ?: return
        wrap.removeAllViews()

        val accent = BalgramSettingsUi.accentColor()
        val textPrimary = BalgramSettingsUi.textPrimary()
        val textSecondary = BalgramSettingsUi.textSecondary()
        val isDark = BalgramSettingsUi.isDark()
        val query = currentQuery.trim()

        if (query.isEmpty()) {
            mainWrap.visibility = View.VISIBLE
            val history = LocalAudioLibraryManager.getSearchHistory()
            if (history.isEmpty()) return

            val sideM = BalgramSettingsUi.sideMarginPx()
            val headerRow = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(
                    sideM + AndroidUtilities.dp(16f),
                    AndroidUtilities.dp(6f),
                    sideM + AndroidUtilities.dp(12f),
                    AndroidUtilities.dp(4f)
                )
            }
            headerRow.addView(TextView(context).apply {
                text = BalgramLocale.tr("История поиска", "Search history")
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.8f)
                typeface = AndroidUtilities.bold()
                setTextColor(accent)
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            headerRow.addView(TextView(context).apply {
                text = BalgramLocale.tr("Очистить", "Clear")
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
                setTextColor(textSecondary)
                setPadding(AndroidUtilities.dp(8f), AndroidUtilities.dp(2f), AndroidUtilities.dp(6f), AndroidUtilities.dp(2f))
                background = BalgramSettingsUi.createRowRipple()
                setOnClickListener {
                    LocalAudioLibraryManager.clearSearchHistory()
                    renderSearchSection(context)
                }
            })
            wrap.addView(headerRow)

            val hScroll = HorizontalScrollView(context).apply {
                isHorizontalScrollBarEnabled = false
                setPadding(sideM, AndroidUtilities.dp(2f), sideM, AndroidUtilities.dp(4f))
                clipToPadding = false
            }
            val chipRow = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            history.forEach { term ->
                val chip = TextView(context).apply {
                    text = term
                    setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
                    setTextColor(textPrimary)
                    maxLines = 1
                    background = PureDrawableFactory.createPill(
                        PureThemePalette.withAlpha(textPrimary, if (isDark) 0x16 else 0x0C),
                        14f
                    )
                    setPadding(AndroidUtilities.dp(12f), AndroidUtilities.dp(6f), AndroidUtilities.dp(12f), AndroidUtilities.dp(6f))
                    setOnClickListener {
                        searchInputRef?.setText(term)
                        searchInputRef?.setSelection(term.length)
                    }
                }
                chipRow.addView(chip, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    rightMargin = AndroidUtilities.dp(6f)
                })
            }
            hScroll.addView(chipRow)
            wrap.addView(hScroll)
            return
        }

        // Active search mode: filter local tracks, playlist tracks, and playlists
        mainWrap.visibility = View.GONE
        val needle = query.lowercase(Locale.ROOT).replace('ё', 'е')
        val matchLocal = LocalAudioLibraryManager.getTracks().filter {
            it.title.lowercase(Locale.ROOT).replace('ё', 'е').contains(needle) ||
                it.artist.lowercase(Locale.ROOT).replace('ё', 'е').contains(needle) ||
                it.album.lowercase(Locale.ROOT).replace('ё', 'е').contains(needle)
        }
        val allPlaylists = BalgramPlaylistManager.getPlaylists()
        val matchPlaylists = allPlaylists.filter {
            it.name.lowercase(Locale.ROOT).replace('ё', 'е').contains(needle)
        }
        val matchPlaylistTracks = ArrayList<Pair<BalgramPlaylistManager.Playlist, BalgramPlaylistManager.TrackRef>>()
        for (pl in allPlaylists) {
            for (ref in pl.tracks) {
                if (ref.title.lowercase(Locale.ROOT).replace('ё', 'е').contains(needle) ||
                    ref.artist.lowercase(Locale.ROOT).replace('ё', 'е').contains(needle)
                ) {
                    matchPlaylistTracks.add(pl to ref)
                }
            }
        }

        if (matchLocal.isEmpty() && matchPlaylists.isEmpty() && matchPlaylistTracks.isEmpty()) {
            val emptyCard = BalgramSettingsUi.createSurfaceCard(context, 16f, 22f).apply {
                gravity = Gravity.CENTER_HORIZONTAL
            }
            emptyCard.addView(TextView(context).apply {
                text = BalgramLocale.tr("Ничего не найдено", "Nothing found")
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15.5f)
                typeface = AndroidUtilities.bold()
                setTextColor(textPrimary)
            })
            emptyCard.addView(TextView(context).apply {
                text = BalgramLocale.trFmt("По запросу «%s» совпадений нет.", "No matches for \"%s\".", query)
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
                setTextColor(textSecondary)
                gravity = Gravity.CENTER
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = AndroidUtilities.dp(4f)
            })
            BalgramSettingsUi.addCardWithEdges(wrap, emptyCard, topDp = 8f)
            return
        }

        if (matchPlaylists.isNotEmpty()) {
            wrap.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Плейлисты", "Playlists")))
            val pCard = BalgramSettingsUi.createCard(context)
            matchPlaylists.forEachIndexed { idx, pl ->
                pCard.addView(
                    BalgramSettingsUi.createNavRow(
                        context = context,
                        title = pl.name,
                        subtitle = BalgramLocale.trFmt("Треков: %d", "Tracks: %d", pl.tracks.size),
                        iconRes = R.drawable.msg_filled_data_music,
                        iconTint = pl.color,
                        showDivider = idx < matchPlaylists.lastIndex
                    ) {
                        LocalAudioLibraryManager.addSearchQuery(query)
                        presentFragment(PlaylistDetailActivity(pl.id))
                    }
                )
            }
            BalgramSettingsUi.addCardWithEdges(wrap, pCard)
        }

        if (matchLocal.isNotEmpty()) {
            wrap.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Локальная музыка", "Local music")))
            val lCard = BalgramSettingsUi.createCard(context)
            matchLocal.forEachIndexed { idx, track ->
                lCard.addView(buildLocalTrackRow(context, track, matchLocal, showDivider = idx < matchLocal.lastIndex) {
                    LocalAudioLibraryManager.addSearchQuery(query)
                })
            }
            BalgramSettingsUi.addCardWithEdges(wrap, lCard)
        }

        if (matchPlaylistTracks.isNotEmpty()) {
            wrap.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Треки в плейлистах", "Tracks in playlists")))
            val tCard = BalgramSettingsUi.createCard(context)
            matchPlaylistTracks.take(25).forEachIndexed { idx, (pl, ref) ->
                val row = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    background = BalgramSettingsUi.createRowRipple()
                    setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(10f), AndroidUtilities.dp(16f), AndroidUtilities.dp(10f))
                    setOnClickListener {
                        LocalAudioLibraryManager.addSearchQuery(query)
                        BalgramPlaylistManager.playPlaylist(context, pl, shuffle = false, startTrackId = ref.id, fragment = this@BalgramMusicTabActivity)
                    }
                }
                BalgramSettingsUi.markSegmentRow(row)
                val col = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
                col.addView(TextView(context).apply {
                    text = ref.title
                    setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f)
                    setTextColor(textPrimary)
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                })
                col.addView(TextView(context).apply {
                    text = "${ref.artist} · ${pl.name}"
                    setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
                    setTextColor(textSecondary)
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                })
                row.addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                row.addView(TextView(context).apply {
                    text = AndroidUtilities.formatShortDuration(ref.durationSec.coerceAtLeast(0))
                    setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f)
                    setTextColor(textSecondary)
                }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    leftMargin = AndroidUtilities.dp(8f)
                })
                tCard.addView(row)
                if (idx < min(matchPlaylistTracks.size, 25) - 1) {
                    tCard.addView(BalgramSettingsUi.createDivider(context, 16f))
                }
            }
            BalgramSettingsUi.addCardWithEdges(wrap, tCard)
        }
    }

    private fun buildLocalTrackRow(
        context: Context,
        track: LocalAudioLibraryManager.LocalTrack,
        allTracks: List<LocalAudioLibraryManager.LocalTrack>,
        showDivider: Boolean,
        onBeforePlay: (() -> Unit)? = null
    ): View {
        val accent = BalgramSettingsUi.accentColor()
        val textPrimary = BalgramSettingsUi.textPrimary()
        val textSecondary = BalgramSettingsUi.textSecondary()
        val isDark = BalgramSettingsUi.isDark()

        val wrapper = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = BalgramSettingsUi.createRowRipple()
            setPadding(AndroidUtilities.dp(14f), AndroidUtilities.dp(9f), AndroidUtilities.dp(8f), AndroidUtilities.dp(9f))
            isClickable = true
            isFocusable = true
            setOnClickListener {
                onBeforePlay?.invoke()
                LocalAudioLibraryManager.playTracks(context, allTracks, startTrackId = track.id, shuffle = false, fragment = this@BalgramMusicTabActivity)
            }
            setOnLongClickListener {
                showLocalTrackMenu(context, track)
                true
            }
        }
        BalgramSettingsUi.markSegmentRow(row)

        val thumbWrap = FrameLayout(context).apply {
            background = PureDrawableFactory.createRoundedRect(
                PureThemePalette.withAlpha(accent, if (isDark) 0x2A else 0x16),
                10f
            )
            clipToOutline = true
        }
        val fallbackIcon = ImageView(context).apply {
            setImageResource(R.drawable.msg_filled_data_music)
            setColorFilter(accent)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
        }
        val coverIv = ImageView(context).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            visibility = View.GONE
        }
        thumbWrap.addView(fallbackIcon, LayoutHelper.createFrame(20, 20, Gravity.CENTER))
        thumbWrap.addView(coverIv, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT.toFloat()))
        val cached = LocalAudioLibraryManager.getCachedCover(track.id)
        if (cached != null) {
            coverIv.setImageBitmap(cached)
            coverIv.visibility = View.VISIBLE
            fallbackIcon.visibility = View.GONE
        } else {
            LocalAudioLibraryManager.loadCoverAsync(track) { bmp ->
                if (bmp != null) {
                    coverIv.setImageBitmap(bmp)
                    coverIv.visibility = View.VISIBLE
                    fallbackIcon.visibility = View.GONE
                }
            }
        }
        row.addView(thumbWrap, LinearLayout.LayoutParams(AndroidUtilities.dp(40f), AndroidUtilities.dp(40f)).apply {
            rightMargin = AndroidUtilities.dp(12f)
        })

        val col = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        col.addView(TextView(context).apply {
            text = track.title
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f)
            setTextColor(textPrimary)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        })
        col.addView(TextView(context).apply {
            text = track.artist
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
            setTextColor(textSecondary)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        })
        row.addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))

        if (track.durationSec > 0) {
            row.addView(TextView(context).apply {
                text = AndroidUtilities.formatShortDuration(track.durationSec)
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f)
                setTextColor(textSecondary)
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                leftMargin = AndroidUtilities.dp(6f)
            })
        }

        val delBtn = ImageView(context).apply {
            setImageResource(R.drawable.msg_delete)
            setColorFilter(textSecondary)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
            setPadding(AndroidUtilities.dp(8f), AndroidUtilities.dp(8f), AndroidUtilities.dp(8f), AndroidUtilities.dp(8f))
            background = BalgramSettingsUi.createRowRipple()
            setOnClickListener { showLocalTrackMenu(context, track) }
        }
        row.addView(delBtn, LinearLayout.LayoutParams(AndroidUtilities.dp(34f), AndroidUtilities.dp(34f)))

        wrapper.addView(row)
        if (showDivider) {
            wrapper.addView(BalgramSettingsUi.createDivider(context, 66f))
        }
        return wrapper
    }

    private fun showLocalTrackMenu(context: Context, track: LocalAudioLibraryManager.LocalTrack) {
        AlertDialog.Builder(context)
            .setTitle(BalgramLocale.tr("Удалить трек?", "Remove track?"))
            .setMessage(BalgramLocale.trFmt("Удалить «%s» из локальной библиотеки?", "Remove \"%s\" from local library?", track.title))
            .setPositiveButton(BalgramLocale.tr("Удалить", "Remove")) { _, _ ->
                LocalAudioLibraryManager.deleteTrack(track.id)
            }
            .setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
            .show()
    }

    private fun rebuildUi(context: Context) {
        val container = mainContentContainer ?: return
        container.removeAllViews()
        trackProgressBar = null
        trackElapsedTv = null
        trackDurationTv = null

        rootFrame?.setBackgroundColor(BalgramSettingsUi.screenBackgroundColor())
        actionBar?.setTitle(BalgramLocale.tr("Музыка", "Music"))
        PureUiStyleHelper.applyActionBarStyle(actionBar)
        renderSearchSection(context)

        val accent = BalgramSettingsUi.accentColor()
        val onAccent = BalgramSettingsUi.onAccentColor(accent)
        val textPrimary = BalgramSettingsUi.textPrimary()
        val textSecondary = BalgramSettingsUi.textSecondary()
        val isDark = BalgramSettingsUi.isDark()

        val mc = MediaController.getInstance()
        val playing = mc.playingMessageObject
        val isPaused = mc.isMessagePaused

        // 1. Current Player Card
        val playerCard = BalgramSettingsUi.createSurfaceCard(context, 16f, 15f)

        if (playing != null && playing.isMusic) {
            val topRow = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                isClickable = true
                isFocusable = true
                setOnClickListener { openFullPlayer(context) }
            }
            val coverBadge = FrameLayout(context).apply {
                background = PureDrawableFactory.createRoundedRect(
                    PureThemePalette.withAlpha(accent, if (isDark) 0x34 else 0x1C),
                    14f
                )
                addView(ImageView(context).apply {
                    setImageResource(R.drawable.msg_filled_data_music)
                    scaleType = ImageView.ScaleType.CENTER_INSIDE
                    setColorFilter(accent)
                }, LayoutHelper.createFrame(26, 26, Gravity.CENTER))
            }
            topRow.addView(coverBadge, LinearLayout.LayoutParams(AndroidUtilities.dp(50f), AndroidUtilities.dp(50f)).apply {
                rightMargin = AndroidUtilities.dp(14f)
            })
            val infoCol = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
            infoCol.addView(TextView(context).apply {
                text = playing.musicTitle?.takeIf { it.isNotBlank() }
                    ?: BalgramLocale.tr("Без названия", "Untitled")
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f)
                typeface = AndroidUtilities.bold()
                setTextColor(textPrimary)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            })
            infoCol.addView(TextView(context).apply {
                text = playing.musicAuthor?.takeIf { it.isNotBlank() }
                    ?: BalgramLocale.tr("Неизвестный исполнитель", "Unknown Artist")
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f)
                setTextColor(textSecondary)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = AndroidUtilities.dp(2f)
            })
            topRow.addView(infoCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            playerCard.addView(topRow)

            // Progress bar
            val durSec = playing.duration.toInt().coerceAtLeast(1)
            val progSec = playing.audioProgressSec.coerceIn(0, durSec)
            val progressBar = ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = durSec
                progress = progSec
                progressTintList = android.content.res.ColorStateList.valueOf(accent)
                progressBackgroundTintList = android.content.res.ColorStateList.valueOf(
                    PureThemePalette.withAlpha(textPrimary, if (isDark) 0x22 else 0x14)
                )
            }
            trackProgressBar = progressBar
            playerCard.addView(
                progressBar,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, AndroidUtilities.dp(4f)).apply {
                    topMargin = AndroidUtilities.dp(14f)
                }
            )
            val timeRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
            val elapsed = TextView(context).apply {
                text = AndroidUtilities.formatShortDuration(progSec)
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f)
                setTextColor(textSecondary)
            }
            val total = TextView(context).apply {
                text = AndroidUtilities.formatShortDuration(durSec)
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f)
                setTextColor(textSecondary)
                gravity = Gravity.END
            }
            trackElapsedTv = elapsed
            trackDurationTv = total
            timeRow.addView(elapsed, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            timeRow.addView(total, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            playerCard.addView(
                timeRow,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = AndroidUtilities.dp(4f)
                }
            )

            // Controls row: Prev | Play/Pause | Next | Open queue
            val controls = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }
            val prevBtn = FrameLayout(context).apply {
                background = PureDrawableFactory.createRoundedRipple(0, BalgramSettingsUi.selectorColor(), 20f)
                isClickable = true
                isFocusable = true
                setOnClickListener { mc.playPreviousMessage() }
                addView(ImageView(context).apply {
                    setImageDrawable(SkipGlyphDrawable(textPrimary, isNext = false))
                    scaleType = ImageView.ScaleType.CENTER_INSIDE
                }, LayoutHelper.createFrame(22, 22, Gravity.CENTER))
            }
            val ppDrawable = PlayPauseDrawable(24).apply {
                setPause(!isPaused, false)
                colorFilter = android.graphics.PorterDuffColorFilter(onAccent, android.graphics.PorterDuff.Mode.SRC_IN)
            }
            val playBtn = FrameLayout(context).apply {
                background = PureDrawableFactory.createCircle(accent)
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    if (mc.isMessagePaused) {
                        mc.playMessage(playing)
                    } else {
                        mc.pauseMessage(playing, false)
                    }
                    ppDrawable.setPause(mc.isMessagePaused, true)
                }
                addView(ImageView(context).apply {
                    setImageDrawable(ppDrawable)
                    scaleType = ImageView.ScaleType.CENTER
                }, LayoutHelper.createFrame(28, 28, Gravity.CENTER))
            }
            val nextBtn = FrameLayout(context).apply {
                background = PureDrawableFactory.createRoundedRipple(0, BalgramSettingsUi.selectorColor(), 20f)
                isClickable = true
                isFocusable = true
                setOnClickListener { mc.playNextMessage() }
                addView(ImageView(context).apply {
                    setImageDrawable(SkipGlyphDrawable(textPrimary, isNext = true))
                    scaleType = ImageView.ScaleType.CENTER_INSIDE
                }, LayoutHelper.createFrame(22, 22, Gravity.CENTER))
            }
            val openQueueBtn = FrameLayout(context).apply {
                background = PureDrawableFactory.createRoundedRipple(0, BalgramSettingsUi.selectorColor(), 20f)
                isClickable = true
                isFocusable = true
                setOnClickListener { BalgramQueueManager.showQueueSheet(context) { rebuildUi(context) } }
                addView(ImageView(context).apply {
                    setImageResource(R.drawable.msg_list)
                    scaleType = ImageView.ScaleType.CENTER_INSIDE
                    setColorFilter(textSecondary)
                }, LayoutHelper.createFrame(22, 22, Gravity.CENTER))
            }
            controls.addView(prevBtn, LinearLayout.LayoutParams(AndroidUtilities.dp(44f), AndroidUtilities.dp(44f)).apply {
                rightMargin = AndroidUtilities.dp(12f)
            })
            controls.addView(playBtn, LinearLayout.LayoutParams(AndroidUtilities.dp(50f), AndroidUtilities.dp(50f)).apply {
                rightMargin = AndroidUtilities.dp(12f)
            })
            controls.addView(nextBtn, LinearLayout.LayoutParams(AndroidUtilities.dp(44f), AndroidUtilities.dp(44f)).apply {
                rightMargin = AndroidUtilities.dp(12f)
            })
            controls.addView(openQueueBtn, LinearLayout.LayoutParams(AndroidUtilities.dp(44f), AndroidUtilities.dp(44f)))
            playerCard.addView(
                controls,
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = AndroidUtilities.dp(10f)
                }
            )
        } else {
            val emptyRow = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            emptyRow.addView(FrameLayout(context).apply {
                background = PureDrawableFactory.createRoundedRect(
                    PureThemePalette.withAlpha(textPrimary, if (isDark) 0x18 else 0x0C),
                    14f
                )
                addView(ImageView(context).apply {
                    setImageResource(R.drawable.msg_filled_data_music)
                    scaleType = ImageView.ScaleType.CENTER_INSIDE
                    setColorFilter(textSecondary)
                }, LayoutHelper.createFrame(24, 24, Gravity.CENTER))
            }, LinearLayout.LayoutParams(AndroidUtilities.dp(48f), AndroidUtilities.dp(48f)).apply {
                rightMargin = AndroidUtilities.dp(14f)
            })
            val col = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
            col.addView(TextView(context).apply {
                text = BalgramLocale.tr("Сейчас ничего не играет", "Nothing playing right now")
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15.5f)
                typeface = AndroidUtilities.bold()
                setTextColor(textPrimary)
            })
            col.addView(TextView(context).apply {
                text = BalgramLocale.tr(
                    "Откройте плейлист, импортируйте файлы или включите трек в чате",
                    "Open a playlist, import local files, or start a track in any chat"
                )
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
                setTextColor(textSecondary)
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = AndroidUtilities.dp(2f)
            })
            emptyRow.addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            playerCard.addView(emptyRow)
        }
        BalgramSettingsUi.addCardWithEdges(container, playerCard, topDp = 6f, bottomDp = 4f)

        // 2. Quick Links Card
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Быстрый доступ", "Quick access")))
        val linksCard = BalgramSettingsUi.createCard(context)
        val playlistCount = BalgramPlaylistManager.getPlaylists().size
        val artistCount = MusicArtistsRepository.getArtistCount()
        val localTracks = LocalAudioLibraryManager.getTracks()

        linksCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Мои плейлисты", "My playlists"),
                subtitle = BalgramLocale.tr("Локальные подборки из чатов Telegram", "Local playlists from Telegram chats"),
                value = if (playlistCount > 0) "$playlistCount" else null,
                valueColor = accent,
                iconRes = R.drawable.msg_filled_data_music,
                iconTint = accent,
                showDivider = true
            ) { presentFragment(PlaylistsActivity()) }
        )
        linksCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Артисты", "Artists"),
                subtitle = BalgramLocale.tr("Треки по исполнителям без сети", "Grouped by artist offline"),
                value = if (artistCount > 0) "$artistCount" else null,
                valueColor = accent,
                iconRes = R.drawable.msg_contacts,
                iconTint = accent,
                showDivider = true
            ) { presentFragment(MusicArtistsActivity()) }
        )
        linksCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Импорт с устройства", "Import from device"),
                subtitle = BalgramLocale.tr("MP3, M4A, FLAC, OGG, WAV", "MP3, M4A, FLAC, OGG, WAV"),
                value = if (localTracks.isNotEmpty()) "${localTracks.size}" else null,
                valueColor = accent,
                iconRes = R.drawable.msg_add,
                iconTint = accent,
                showDivider = true
            ) { LocalAudioLibraryManager.launchAudioPicker(this) }
        )
        if (BalgramFeatureRegistry.musicRecap().isAvailable) {
            linksCard.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = BalgramLocale.tr("Музыкальный Рекап", "Music Recap"),
                    subtitle = BalgramLocale.tr("Статистика прослушиваний и топ треков", "Listening stats and top tracks"),
                    iconRes = R.drawable.msg_stats,
                    iconTint = accent,
                    showDivider = true
                ) { presentFragment(MusicRecapActivity()) }
            )
        }
        val sleepActive = BalgramSleepTimer.isActive()
        val sleepValue = if (sleepActive) {
            BalgramSleepTimer.formatRemaining(BalgramSleepTimer.getRemainingMs(), BalgramSleepTimer.isEndOfTrackMode())
        } else {
            BalgramLocale.tr("Выкл.", "Off")
        }
        linksCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Таймер сна", "Sleep timer"),
                value = sleepValue,
                valueColor = if (sleepActive) accent else textSecondary,
                iconRes = R.drawable.msg_stories_timer,
                iconTint = accent,
                showDivider = true
            ) { BalgramSleepTimer.showSleepTimerDialog(context) { rebuildUi(context) } }
        )
        linksCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Настройки плеера", "Player settings"),
                iconRes = R.drawable.msg_settings,
                iconTint = accent,
                showDivider = false
            ) { presentFragment(PlayerSettingsActivity()) }
        )
        BalgramSettingsUi.addCardWithEdges(container, linksCard)

        // 3. Local Music Library section
        if (localTracks.isNotEmpty()) {
            container.addView(
                BalgramSettingsUi.createSectionHeader(
                    context,
                    BalgramLocale.trFmt("Локальная музыка (%d)", "Local music (%d)", localTracks.size)
                )
            )
            val localCard = BalgramSettingsUi.createCard(context)
            val previewLocal = localTracks.take(15)
            previewLocal.forEachIndexed { idx, track ->
                localCard.addView(buildLocalTrackRow(context, track, localTracks, showDivider = idx < previewLocal.lastIndex))
            }
            BalgramSettingsUi.addCardWithEdges(container, localCard)
        }

        // 4. Compact Queue Preview
        val rawQueue = if (SharedConfig.shuffleMusic) {
            mc.getBalgramShuffledPlaylist() ?: mc.playlist
        } else {
            mc.playlist
        }
        val displayQueue = ArrayList<MessageObject>()
        if (mc.isBalgramPlaylistReversed()) {
            displayQueue.addAll(rawQueue)
        } else {
            for (i in rawQueue.size - 1 downTo 0) displayQueue.add(rawQueue[i])
        }
        if (displayQueue.isNotEmpty()) {
            container.addView(
                BalgramSettingsUi.createSectionHeader(
                    context,
                    BalgramLocale.trFmt("Очередь (%d)", "Queue (%d)", displayQueue.size)
                )
            )
            val queueCard = BalgramSettingsUi.createCard(context)
            val previewItems = displayQueue.take(5)
            previewItems.forEachIndexed { idx, item ->
                val isCurrent = playing != null && item.id == playing.id && item.dialogId == playing.dialogId
                val row = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    background = BalgramSettingsUi.createRowRipple()
                    setPadding(
                        AndroidUtilities.dp(16f),
                        AndroidUtilities.dp(10f),
                        AndroidUtilities.dp(16f),
                        AndroidUtilities.dp(10f)
                    )
                    setOnClickListener {
                        val realIdx = rawQueue.indexOfFirst { it.id == item.id && it.dialogId == item.dialogId }
                        if (realIdx >= 0) mc.setBalgramCurrentPlaylistNum(realIdx)
                        mc.playMessage(item)
                        rebuildUi(context)
                    }
                }
                BalgramSettingsUi.markSegmentRow(row)
                val col = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
                col.addView(TextView(context).apply {
                    text = item.musicTitle?.takeIf { it.isNotBlank() }
                        ?: BalgramLocale.tr("Без названия", "Untitled")
                    setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f)
                    typeface = if (isCurrent) AndroidUtilities.bold() else android.graphics.Typeface.DEFAULT
                    setTextColor(if (isCurrent) accent else textPrimary)
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                })
                col.addView(TextView(context).apply {
                    text = item.musicAuthor?.takeIf { it.isNotBlank() }
                        ?: BalgramLocale.tr("Неизвестный исполнитель", "Unknown Artist")
                    setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
                    setTextColor(textSecondary)
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                })
                row.addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                row.addView(TextView(context).apply {
                    text = AndroidUtilities.formatShortDuration(item.duration.toInt().coerceAtLeast(0))
                    setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f)
                    setTextColor(if (isCurrent) accent else textSecondary)
                }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    leftMargin = AndroidUtilities.dp(8f)
                })
                queueCard.addView(row)
                if (idx < previewItems.lastIndex || displayQueue.size > previewItems.size) {
                    queueCard.addView(BalgramSettingsUi.createDivider(context, 16f))
                }
            }
            if (displayQueue.size > previewItems.size) {
                queueCard.addView(
                    BalgramSettingsUi.createActionRow(
                        context = context,
                        title = BalgramLocale.trFmt("Открыть всю очередь (%d)", "Open full queue (%d)", displayQueue.size),
                        titleColor = accent,
                        showDivider = false
                    ) { BalgramQueueManager.showQueueSheet(context) { rebuildUi(context) } }
                )
            }
            BalgramSettingsUi.addCardWithEdges(container, queueCard)
        }
    }

    private fun openFullPlayer(context: Context) {
        val playing = MediaController.getInstance().playingMessageObject
        if (playing == null) {
            Toast.makeText(
                context,
                BalgramLocale.tr("Сейчас ничего не играет", "Nothing playing right now"),
                Toast.LENGTH_SHORT
            ).show()
            return
        }
        try {
            AudioPlayerAlert(context, resourceProvider).show()
        } catch (_: Throwable) {
            BalgramQueueManager.showQueueSheet(context) { rebuildUi(context) }
        }
    }

    private class SkipGlyphDrawable(private val color: Int, private val isNext: Boolean) : Drawable() {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            this.color = this@SkipGlyphDrawable.color
        }
        private val path = Path()
        private val bar = RectF()

        override fun draw(canvas: Canvas) {
            val b = bounds
            val s = min(b.width(), b.height()).toFloat()
            if (s <= 0f) return
            val cx = b.exactCenterX()
            val cy = b.exactCenterY()
            val halfH = s * 0.34f
            val barW = s * 0.11f
            path.reset()
            if (isNext) {
                path.moveTo(cx - s * 0.32f, cy - halfH)
                path.lineTo(cx + s * 0.16f, cy)
                path.lineTo(cx - s * 0.32f, cy + halfH)
                path.close()
                bar.set(cx + s * 0.20f, cy - halfH, cx + s * 0.20f + barW, cy + halfH)
            } else {
                path.moveTo(cx + s * 0.32f, cy - halfH)
                path.lineTo(cx - s * 0.16f, cy)
                path.lineTo(cx + s * 0.32f, cy + halfH)
                path.close()
                bar.set(cx - s * 0.20f - barW, cy - halfH, cx - s * 0.20f, cy + halfH)
            }
            canvas.drawPath(path, paint)
            canvas.drawRoundRect(bar, barW * 0.5f, barW * 0.5f, paint)
        }

        override fun setAlpha(alpha: Int) { paint.alpha = alpha }
        override fun setColorFilter(colorFilter: ColorFilter?) { paint.colorFilter = colorFilter }
        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }
}
