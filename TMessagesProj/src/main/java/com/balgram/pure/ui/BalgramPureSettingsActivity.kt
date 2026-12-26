package com.balgram.pure.ui

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.data.filters.MessageFiltersManager
import com.balgram.pure.data.gid.GidScamBaseManager
import com.balgram.pure.data.pins.LocalPinsManager
import com.balgram.pure.network.TgWsProxyManager
import com.balgram.pure.ui.fonts.FontsSettingsActivity
import com.balgram.pure.ui.fonts.PureFontManager
import com.balgram.pure.ui.theme.PureUiStyleHelper
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Cells.HeaderCell
import org.telegram.ui.Cells.ShadowSectionCell
import org.telegram.ui.Cells.TextInfoPrivacyCell
import org.telegram.ui.Cells.TextSettingsCell
import org.telegram.ui.Components.LayoutHelper
import org.telegram.ui.Components.RecyclerListView

/**
 * Root settings screen for balGram Pure.
 * Uses native Telegram UI components for 100% compatibility with Classic Design.
 */
class BalgramPureSettingsActivity : BaseFragment(), TgWsProxyManager.StatusListener {
    private var listView: RecyclerListView? = null
    private var listAdapter: ListAdapter? = null

    private var rowCount = 0
    private var networkHeaderRow = -1
    private var tgWsProxyRow = -1
    private var networkShadowRow = -1
    private var dataHeaderRow = -1
    private var ayuGramRow = -1
    private var localPinsRow = -1
    private var filtersRow = -1
    private var gidRow = -1
    private var dataShadowRow = -1
    private var appearanceHeaderRow = -1
    private var appearanceRow = -1
    private var fontsRow = -1
    private var appearanceShadowRow = -1
    private var roadmapHeaderRow = -1
    private var roadmapInfoRow = -1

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
        (fragmentView as? FrameLayout)?.setBackgroundColor(PureUiStyleHelper.getScreenBackgroundColor())
        PureUiStyleHelper.applyActionBarStyle(actionBar)
    }

    override fun onStatusChanged() {
        if (tgWsProxyRow >= 0) {
            listAdapter?.notifyItemChanged(tgWsProxyRow)
        }
    }

    private fun updateRows() {
        rowCount = 0
        networkHeaderRow = rowCount++
        tgWsProxyRow = rowCount++
        networkShadowRow = rowCount++
        dataHeaderRow = rowCount++
        ayuGramRow = rowCount++
        localPinsRow = rowCount++
        filtersRow = rowCount++
        gidRow = rowCount++
        dataShadowRow = rowCount++
        appearanceHeaderRow = rowCount++
        appearanceRow = rowCount++
        fontsRow = rowCount++
        appearanceShadowRow = rowCount++
        roadmapHeaderRow = rowCount++
        roadmapInfoRow = rowCount++
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle("balGram Pure")
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                if (id == -1) {
                    finishFragment()
                }
            }
        })

        val frameLayout = FrameLayout(context)
        frameLayout.setBackgroundColor(PureUiStyleHelper.getScreenBackgroundColor())
        fragmentView = frameLayout

        listAdapter = ListAdapter(context)
        listView = RecyclerListView(context).apply {
            layoutManager = LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false)
            isVerticalScrollBarEnabled = false
            adapter = listAdapter
            setOnItemClickListener { _, position ->
                when (position) {
                    tgWsProxyRow -> presentFragment(TgWsProxySettingsActivity())
                    ayuGramRow -> presentFragment(AyuGramSettingsActivity())
                    localPinsRow -> presentFragment(LocalPinsSettingsActivity())
                    filtersRow -> presentFragment(FiltersSettingsActivity())
                    gidRow -> presentFragment(GidSettingsActivity())
                    appearanceRow -> presentFragment(AppearanceSettingsActivity())
                    fontsRow -> presentFragment(FontsSettingsActivity())
                }
            }
        }
        frameLayout.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT.toFloat()))
        return fragmentView
    }

    private inner class ListAdapter(private val context: Context) : RecyclerListView.SelectionAdapter() {
        private val TYPE_HEADER = 0
        private val TYPE_SETTINGS = 1
        private val TYPE_SHADOW = 2
        private val TYPE_INFO = 3

        override fun getItemCount(): Int = rowCount

        override fun isEnabled(holder: RecyclerView.ViewHolder): Boolean {
            val pos = holder.adapterPosition
            return pos == tgWsProxyRow || pos == ayuGramRow || pos == localPinsRow || pos == filtersRow || pos == gidRow || pos == appearanceRow || pos == fontsRow
        }

        override fun getItemViewType(position: Int): Int {
            return when (position) {
                networkHeaderRow, dataHeaderRow, appearanceHeaderRow, roadmapHeaderRow -> TYPE_HEADER
                tgWsProxyRow, ayuGramRow, localPinsRow, filtersRow, gidRow, appearanceRow, fontsRow -> TYPE_SETTINGS
                networkShadowRow, dataShadowRow, appearanceShadowRow -> TYPE_SHADOW
                else -> TYPE_INFO
            }
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val view: View = when (viewType) {
                TYPE_HEADER -> HeaderCell(context).apply {
                    setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite))
                }
                TYPE_SETTINGS -> TextSettingsCell(context).apply {
                    setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite))
                }
                TYPE_SHADOW -> ShadowSectionCell(context)
                else -> TextInfoPrivacyCell(context).apply {
                    setPadding(AndroidUtilities.dp(21f), AndroidUtilities.dp(12f), AndroidUtilities.dp(21f), AndroidUtilities.dp(12f))
                }
            }
            view.layoutParams = RecyclerView.LayoutParams(
                RecyclerView.LayoutParams.MATCH_PARENT,
                RecyclerView.LayoutParams.WRAP_CONTENT
            )
            return RecyclerListView.Holder(view)
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            val isPill = PureUiStyleHelper.isMinimalPill()
            when (position) {
                networkHeaderRow -> {
                    (holder.itemView as HeaderCell).apply {
                        setText("Сеть")
                        setBackgroundColor(if (isPill) android.graphics.Color.TRANSPARENT else PureUiStyleHelper.getCardBackgroundColor())
                        textView?.setTextColor(com.balgram.pure.ui.theme.PureThemeManager.getEffectiveAccentColor())
                    }
                }
                tgWsProxyRow -> (holder.itemView as TextSettingsCell).apply {
                    setTextAndValue("TgWsProxy", TgWsProxyManager.getStatusSummary(), false)
                    background = PureUiStyleHelper.createSectionCardBackground(18f, isTop = true, isBottom = true)
                    PureUiStyleHelper.applyCardItemMargins(this)
                }
                dataHeaderRow -> {
                    (holder.itemView as HeaderCell).apply {
                        setText("Данные и приватность")
                        setBackgroundColor(if (isPill) android.graphics.Color.TRANSPARENT else PureUiStyleHelper.getCardBackgroundColor())
                        textView?.setTextColor(com.balgram.pure.ui.theme.PureThemeManager.getEffectiveAccentColor())
                    }
                }
                ayuGramRow -> {
                    val status = if (BalgramConfig.isAyuGhostEnabled()) "Призрак вкл." else if (BalgramConfig.isAyuSaveDeleted()) "Сохранение вкл." else "Выкл."
                    (holder.itemView as TextSettingsCell).apply {
                        setTextAndValue("AyuGram", status, true)
                        background = PureUiStyleHelper.createSectionCardBackground(18f, isTop = true, isBottom = false)
                        PureUiStyleHelper.applyCardItemMargins(this)
                    }
                }
                localPinsRow -> {
                    val count = LocalPinsManager.getPinnedCount(currentAccount)
                    val value = if (!BalgramConfig.isLocalPinsEnabled()) "Выкл." else "$count шт."
                    (holder.itemView as TextSettingsCell).apply {
                        setTextAndValue("Локальные закрепы", value, true)
                        background = PureUiStyleHelper.createSectionCardBackground(18f, isTop = false, isBottom = false)
                        PureUiStyleHelper.applyCardItemMargins(this)
                    }
                }
                filtersRow -> {
                    (holder.itemView as TextSettingsCell).apply {
                        setTextAndValue("Фильтры сообщений", MessageFiltersManager.getStatusSummary(), true)
                        background = PureUiStyleHelper.createSectionCardBackground(18f, isTop = false, isBottom = false)
                        PureUiStyleHelper.applyCardItemMargins(this)
                    }
                }
                gidRow -> {
                    (holder.itemView as TextSettingsCell).apply {
                        setTextAndValue("База GiD ScamBase", GidScamBaseManager.getStatusSummary(), false)
                        background = PureUiStyleHelper.createSectionCardBackground(18f, isTop = false, isBottom = true)
                        PureUiStyleHelper.applyCardItemMargins(this)
                    }
                }
                appearanceHeaderRow -> {
                    (holder.itemView as HeaderCell).apply {
                        setText("Оформление и шрифты")
                        setBackgroundColor(if (isPill) android.graphics.Color.TRANSPARENT else PureUiStyleHelper.getCardBackgroundColor())
                        textView?.setTextColor(com.balgram.pure.ui.theme.PureThemeManager.getEffectiveAccentColor())
                    }
                }
                appearanceRow -> {
                    val summary = "${BalgramConfig.getDesignStyle().title} • ${BalgramConfig.getPureThemeMode().title}"
                    (holder.itemView as TextSettingsCell).apply {
                        setTextAndValue("Оформление и темы", summary, true)
                        background = PureUiStyleHelper.createSectionCardBackground(18f, isTop = true, isBottom = false)
                        PureUiStyleHelper.applyCardItemMargins(this)
                    }
                }
                fontsRow -> {
                    (holder.itemView as TextSettingsCell).apply {
                        setTextAndValue("Шрифты", PureFontManager.getActiveFontDisplayName(context), false)
                        background = PureUiStyleHelper.createSectionCardBackground(18f, isTop = false, isBottom = true)
                        PureUiStyleHelper.applyCardItemMargins(this)
                    }
                }
                networkShadowRow, dataShadowRow, appearanceShadowRow -> {
                    holder.itemView.setBackgroundColor(if (isPill) android.graphics.Color.TRANSPARENT else Theme.getColor(Theme.key_windowBackgroundGray))
                }
                roadmapHeaderRow -> {
                    (holder.itemView as HeaderCell).apply {
                        setText("Модули balGram Pure")
                        setBackgroundColor(if (isPill) android.graphics.Color.TRANSPARENT else PureUiStyleHelper.getCardBackgroundColor())
                        textView?.setTextColor(com.balgram.pure.ui.theme.PureThemeManager.getEffectiveAccentColor())
                    }
                }
                roadmapInfoRow -> (holder.itemView as TextInfoPrivacyCell).setText(
                    "Этап 1 (Сеть — TgWsProxy), Этап 2.1 (AyuGram), Этап 2.2 (локальные закрепы, фильтры, GiD) и Этап 3 (дизайн, темы, шрифты) активны.\n" +
                        "Следующие этапы (утилиты exteraGram, AI/STT/TTS) " +
                        "будут добавляться модульно без изменения стокового режима Classic."
                )
            }
        }
    }
}
