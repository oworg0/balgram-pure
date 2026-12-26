package com.balgram.pure.player

import android.content.Context
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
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

/**
 * "Музыкальный Рекап" / "Music Recap" screen.
 * Period filters (Week / Month / All time), KPI cards, Top-5 Tracks & Artists with progress bars,
 * favorite listening time of day, PNG card sharing, and reset with confirmation.
 */
class MusicRecapActivity : BaseFragment() {

    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null
    private var selectedPeriod: BalgramMusicRecapManager.Period = BalgramMusicRecapManager.Period.WEEK

    override fun onResume() {
        super.onResume()
        parentActivity?.let { rebuildUi(it) }
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle(BalgramLocale.tr("Музыкальный Рекап", "Music Recap"))
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                if (id == -1) finishFragment()
            }
        })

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
        actionBar?.setTitle(BalgramLocale.tr("Музыкальный Рекап", "Music Recap"))
        BalgramSettingsUi.refreshScaffold(rootScroll, actionBar)

        val accent = BalgramSettingsUi.accentColor()
        val onAccent = BalgramSettingsUi.onAccentColor(accent)
        val textPrimary = BalgramSettingsUi.textPrimary()
        val textSecondary = BalgramSettingsUi.textSecondary()
        val isDark = BalgramSettingsUi.isDark()
        val m = BalgramSettingsUi.sideMarginPx()

        val recap = BalgramMusicRecapManager.computeRecap(selectedPeriod)

        // Period selector chips
        val filterRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(m, AndroidUtilities.dp(10f), m, AndroidUtilities.dp(6f))
        }
        BalgramMusicRecapManager.Period.values().forEachIndexed { idx, period ->
            val chip = BalgramSettingsUi.createQuickChip(
                context = context,
                label = period.label(),
                active = period == selectedPeriod,
                activeAccent = accent
            ) {
                if (selectedPeriod != period) {
                    selectedPeriod = period
                    rebuildUi(context)
                }
            }
            filterRow.addView(chip, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                if (idx > 0) leftMargin = AndroidUtilities.dp(6f)
            })
        }
        container.addView(filterRow)

        // KPI hero summary card
        val heroCard = BalgramSettingsUi.createCard(context).apply {
            setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(16f), AndroidUtilities.dp(16f), AndroidUtilities.dp(16f))
        }
        heroCard.addView(TextView(context).apply {
            text = BalgramMusicRecapManager.formatDuration(recap.totalListenMs)
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 28f)
            typeface = AndroidUtilities.bold()
            setTextColor(accent)
        })
        heroCard.addView(TextView(context).apply {
            text = BalgramLocale.trFmt(
                "Общее время прослушивания · %s",
                "Total listening time · %s",
                selectedPeriod.label()
            )
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
            setTextColor(textSecondary)
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = AndroidUtilities.dp(2f)
        })

        val statsGrid = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        fun addKpiTile(value: String, label: String, marginLeft: Float) {
            val tile = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                background = PureDrawableFactory.createRoundedRect(
                    PureThemePalette.withAlpha(textPrimary, if (isDark) 0x0E else 0x06),
                    12f
                )
                setPadding(AndroidUtilities.dp(12f), AndroidUtilities.dp(10f), AndroidUtilities.dp(12f), AndroidUtilities.dp(10f))
            }
            tile.addView(TextView(context).apply {
                text = value
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18f)
                typeface = AndroidUtilities.bold()
                setTextColor(textPrimary)
            })
            tile.addView(TextView(context).apply {
                text = label
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f)
                setTextColor(textSecondary)
                maxLines = 1
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = AndroidUtilities.dp(2f)
            })
            statsGrid.addView(tile, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                leftMargin = AndroidUtilities.dp(marginLeft)
            })
        }
        addKpiTile(recap.playCount.toString(), BalgramLocale.tr("Прослушиваний", "Plays"), 0f)
        addKpiTile(recap.uniqueTracks.toString(), BalgramLocale.tr("Уникальных треков", "Unique tracks"), 8f)
        heroCard.addView(statsGrid, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = AndroidUtilities.dp(14f)
        })

        val fav = recap.favoriteBucket
        if (fav != null) {
            val favBox = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = PureDrawableFactory.createRoundedRect(
                    PureThemePalette.withAlpha(accent, if (isDark) 0x24 else 0x14),
                    12f
                )
                setPadding(AndroidUtilities.dp(12f), AndroidUtilities.dp(9f), AndroidUtilities.dp(12f), AndroidUtilities.dp(9f))
            }
            favBox.addView(TextView(context).apply {
                text = "${fav.iconGlyph()}  " + BalgramLocale.trFmt(
                    "Любимое время суток: %s",
                    "Favorite listening time: %s",
                    fav.label()
                )
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f)
                typeface = AndroidUtilities.bold()
                setTextColor(accent)
            })
            heroCard.addView(favBox, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = AndroidUtilities.dp(10f)
            })
        }
        BalgramSettingsUi.addCardWithEdges(container, heroCard, topDp = 6f)

        // Share PNG button
        container.addView(
            BalgramSettingsUi.createPrimaryButton(
                context = context,
                label = BalgramLocale.tr("Поделиться карточкой Рекапа", "Share Recap card"),
                bgColor = accent,
                fgColor = onAccent
            ) {
                BalgramMusicRecapManager.shareRecapCard(context, recap)
            },
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                setMargins(m, AndroidUtilities.dp(14f), m, AndroidUtilities.dp(2f))
            }
        )

        // Top 5 tracks
        container.addView(
            BalgramSettingsUi.createSectionHeader(
                context,
                BalgramLocale.tr("Топ-5 треков", "Top 5 Tracks")
            )
        )
        BalgramSettingsUi.addCardWithEdges(
            container,
            buildRankedCard(context, recap.topTracks, accent, textPrimary, textSecondary, isDark)
        )

        // Top 5 artists
        container.addView(
            BalgramSettingsUi.createSectionHeader(
                context,
                BalgramLocale.tr("Топ-5 исполнителей", "Top 5 Artists")
            )
        )
        BalgramSettingsUi.addCardWithEdges(
            container,
            buildRankedCard(context, recap.topArtists, accent, textPrimary, textSecondary, isDark)
        )

        // Reset action
        container.addView(
            BalgramSettingsUi.createSectionHeader(
                context,
                BalgramLocale.tr("Данные", "Data")
            )
        )
        val resetCard = BalgramSettingsUi.createCard(context)
        resetCard.addView(
            BalgramSettingsUi.createActionRow(
                context = context,
                title = BalgramLocale.tr("Сбросить статистику", "Reset statistics"),
                subtitle = BalgramLocale.tr(
                    "Удаляет локальную историю прослушиваний",
                    "Clears local listening history"
                ),
                titleColor = BalgramSettingsUi.dangerColor(),
                showDivider = false
            ) {
                AlertDialog.Builder(context)
                    .setTitle(BalgramLocale.tr("Сбросить статистику Рекапа?", "Reset Recap statistics?"))
                    .setMessage(
                        BalgramLocale.tr(
                            "Вся локальная история прослушиваний будет безвозвратно удалена.",
                            "All local listening history will be permanently deleted."
                        )
                    )
                    .setPositiveButton(BalgramLocale.tr("Сбросить", "Reset")) { _, _ ->
                        BalgramMusicRecapManager.resetStats()
                        Toast.makeText(
                            context,
                            BalgramLocale.tr("Статистика сброшена", "Statistics reset"),
                            Toast.LENGTH_SHORT
                        ).show()
                        rebuildUi(context)
                    }
                    .setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
                    .show()
            }
        )
        BalgramSettingsUi.addCardWithEdges(container, resetCard)
    }

    private fun buildRankedCard(
        context: Context,
        items: List<BalgramMusicRecapManager.RankedItem>,
        accent: Int,
        textPrimary: Int,
        textSecondary: Int,
        isDark: Boolean
    ): LinearLayout {
        val card = BalgramSettingsUi.createCard(context)
        if (items.isEmpty()) {
            card.addView(TextView(context).apply {
                text = BalgramLocale.tr(
                    "Пока недостаточно данных. Прослушайте трек ≥30 сек или ≥50%.",
                    "Not enough data yet. Listen to a track for ≥30s or ≥50%."
                )
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f)
                setTextColor(textSecondary)
                setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(16f), AndroidUtilities.dp(16f), AndroidUtilities.dp(16f))
            })
            return card
        }

        items.forEachIndexed { idx, item ->
            val wrap = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(11f), AndroidUtilities.dp(16f), AndroidUtilities.dp(11f))
            }
            val topLine = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val rankTv = TextView(context).apply {
                text = "${idx + 1}"
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f)
                typeface = AndroidUtilities.bold()
                setTextColor(accent)
                gravity = Gravity.CENTER
            }
            topLine.addView(rankTv, LinearLayout.LayoutParams(AndroidUtilities.dp(22f), ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                rightMargin = AndroidUtilities.dp(8f)
            })
            val col = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
            col.addView(TextView(context).apply {
                text = item.title
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f)
                typeface = AndroidUtilities.bold()
                setTextColor(textPrimary)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            })
            col.addView(TextView(context).apply {
                text = item.subtitle
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f)
                setTextColor(textSecondary)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            })
            topLine.addView(col, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            topLine.addView(TextView(context).apply {
                text = "${item.playCount}×"
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f)
                typeface = AndroidUtilities.bold()
                setTextColor(textPrimary)
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                leftMargin = AndroidUtilities.dp(8f)
            })
            wrap.addView(topLine)

            // Progress bar
            val trackBg = FrameLayout(context).apply {
                background = PureDrawableFactory.createPill(
                    PureThemePalette.withAlpha(textPrimary, if (isDark) 0x16 else 0x0C),
                    4f
                )
            }
            val bar = View(context).apply {
                background = PureDrawableFactory.createPill(accent, 4f)
            }
            trackBg.addView(bar, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT.toFloat()))
            trackBg.post {
                val lp = bar.layoutParams
                lp.width = (trackBg.width * item.progress.coerceIn(0.05f, 1f)).toInt().coerceAtLeast(AndroidUtilities.dp(8f))
                bar.layoutParams = lp
            }
            wrap.addView(trackBg, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, AndroidUtilities.dp(5f)).apply {
                topMargin = AndroidUtilities.dp(8f)
                leftMargin = AndroidUtilities.dp(30f)
            })

            card.addView(wrap)
            if (idx < items.lastIndex) {
                card.addView(BalgramSettingsUi.createDivider(context, 46f))
            }
        }
        return card
    }
}
