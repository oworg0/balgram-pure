package com.balgram.pure.ui

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.balgram.pure.network.TgWsProxyManager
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
        listAdapter?.notifyItemChanged(tgWsProxyRow)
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
        frameLayout.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray))
        fragmentView = frameLayout

        listAdapter = ListAdapter(context)
        listView = RecyclerListView(context).apply {
            layoutManager = LinearLayoutManager(context, LinearLayoutManager.VERTICAL, false)
            isVerticalScrollBarEnabled = false
            adapter = listAdapter
            setOnItemClickListener { _, position ->
                if (position == tgWsProxyRow) {
                    presentFragment(TgWsProxySettingsActivity())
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
            return holder.adapterPosition == tgWsProxyRow
        }

        override fun getItemViewType(position: Int): Int {
            return when (position) {
                networkHeaderRow, roadmapHeaderRow -> TYPE_HEADER
                tgWsProxyRow -> TYPE_SETTINGS
                networkShadowRow -> TYPE_SHADOW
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
            when (position) {
                networkHeaderRow -> (holder.itemView as HeaderCell).setText("Сеть")
                tgWsProxyRow -> (holder.itemView as TextSettingsCell).setTextAndValue(
                    "TgWsProxy",
                    TgWsProxyManager.getStatusSummary(),
                    false
                )
                roadmapHeaderRow -> (holder.itemView as HeaderCell).setText("Модули balGram Pure")
                roadmapInfoRow -> (holder.itemView as TextInfoPrivacyCell).setText(
                    "Этап 1 (Сеть — TgWsProxy) активен.\n" +
                        "Следующие этапы (данные/AyuGram, темы Minimal Pill, утилиты exteraGram, AI/STT/TTS) " +
                        "будут добавляться модульно без изменения стокового режима Classic."
                )
            }
        }
    }
}
