package com.balgram.pure.ui

import android.content.Context
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.data.filters.MessageFiltersManager
import com.balgram.pure.data.gid.GidScamBaseManager
import com.balgram.pure.data.pins.LocalPinsManager
import com.balgram.pure.network.TgWsProxyEngine
import com.balgram.pure.network.TgWsProxyManager
import com.balgram.pure.ui.common.BalgramSettingsUi
import com.balgram.pure.ui.fonts.FontsSettingsActivity
import com.balgram.pure.ui.fonts.PureFontManager
import com.balgram.pure.ui.theme.PureDrawableFactory
import com.balgram.pure.ui.theme.PureThemePalette
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.Components.LayoutHelper

/**
 * Unified hub settings screen for balGram Pure.
 * Features an interactive hero card with 1-tap quick chips and grouped navigation cards
 * with live statuses. Preserves all internal class/package names and module logic.
 */
class BalgramPureSettingsActivity : BaseFragment(),
    TgWsProxyManager.StatusListener,
    GidScamBaseManager.Listener {

    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null

    override fun onFragmentCreate(): Boolean {
        TgWsProxyManager.addStatusListener(this)
        GidScamBaseManager.addListener(this)
        return super.onFragmentCreate()
    }

    override fun onFragmentDestroy() {
        TgWsProxyManager.removeStatusListener(this)
        GidScamBaseManager.removeListener(this)
        super.onFragmentDestroy()
    }

    override fun onResume() {
        super.onResume()
        parentActivity?.let { rebuildUi(it) }
    }

    override fun onStatusChanged() {
        val ctx = parentActivity ?: return
        AndroidUtilities.runOnUIThread {
            if (parentActivity != null) rebuildUi(ctx)
        }
    }

    override fun onCacheUpdated(count: Int, lastUpdatedMillis: Long) {
        val ctx = parentActivity ?: return
        AndroidUtilities.runOnUIThread {
            if (parentActivity != null) rebuildUi(ctx)
        }
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle("balGram Pure")
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                if (id == -1) finishFragment()
            }
        })

        val (scroll, content) = BalgramSettingsUi.createScrollRoot(context, actionBar, bottomExtraDp = 30)
        rootScroll = scroll
        contentLayout = content
        fragmentView = scroll

        rebuildUi(context)
        return scroll
    }

    private fun proxyDotColor(): Int {
        if (!BalgramConfig.isTgWsEnabled()) return BalgramSettingsUi.neutralDotColor()
        if (TgWsProxyManager.getPauseReason() != TgWsProxyManager.PauseReason.NONE) {
            return BalgramSettingsUi.warningColor()
        }
        return when (TgWsProxyEngine.getSnapshot().state) {
            TgWsProxyEngine.State.RUNNING -> BalgramSettingsUi.successColor()
            TgWsProxyEngine.State.STARTING -> BalgramSettingsUi.warningColor()
            TgWsProxyEngine.State.ERROR -> BalgramSettingsUi.dangerColor()
            TgWsProxyEngine.State.STOPPED -> BalgramSettingsUi.neutralDotColor()
        }
    }

    private fun formatCompactCount(count: Int): String {
        return when {
            count >= 1_000_000 -> String.format("%.1fM", count / 1_000_000f)
            count >= 10_000 -> "${count / 1_000}K"
            else -> count.toString()
        }
    }

    private fun rebuildUi(context: Context) {
        val container = contentLayout ?: return
        container.removeAllViews()
        BalgramSettingsUi.refreshScaffold(rootScroll, actionBar)

        val accent = BalgramSettingsUi.accentColor()
        val onAccent = BalgramSettingsUi.onAccentColor(accent)
        val textPrimary = BalgramSettingsUi.textPrimary()
        val textSecondary = BalgramSettingsUi.textSecondary()

        // 1. Hero Card with quick chips
        val heroCard = BalgramSettingsUi.createCard(context).apply {
            setPadding(
                AndroidUtilities.dp(16f),
                AndroidUtilities.dp(16f),
                AndroidUtilities.dp(16f),
                AndroidUtilities.dp(15f)
            )
        }

        val heroTop = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val logoBox = FrameLayout(context).apply {
            val radius = if (BalgramSettingsUi.isOldClassic()) 8f else 15f
            background = PureDrawableFactory.createRoundedRect(accent, radius)
            addView(TextView(context).apply {
                text = "bP"
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 19f)
                typeface = AndroidUtilities.bold()
                setTextColor(onAccent)
                gravity = Gravity.CENTER
            }, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT.toFloat()))
        }
        heroTop.addView(logoBox, LinearLayout.LayoutParams(AndroidUtilities.dp(48f), AndroidUtilities.dp(48f)).apply {
            rightMargin = AndroidUtilities.dp(14f)
        })

        val heroTextCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
        }
        val titleRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        titleRow.addView(TextView(context).apply {
            text = "balGram Pure"
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 19f)
            typeface = AndroidUtilities.bold()
            setTextColor(textPrimary)
        })
        titleRow.addView(
            BalgramSettingsUi.createTag(
                context,
                "v${BalgramSettingsUi.getAppVersionString(context)}",
                PureThemePalette.withAlpha(accent, if (BalgramSettingsUi.isDark()) 0x30 else 0x1C),
                accent
            ),
            LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                leftMargin = AndroidUtilities.dp(8f)
            }
        )
        heroTextCol.addView(titleRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        heroTextCol.addView(TextView(context).apply {
            text = "${BalgramConfig.getDesignStyle().title} • ${BalgramConfig.getPureThemeMode().title}"
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13f)
            setTextColor(textSecondary)
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = AndroidUtilities.dp(2f)
        })
        heroTop.addView(heroTextCol, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        heroCard.addView(heroTop, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))

        // Quick 1-tap chips row
        val chipsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val proxyOn = BalgramConfig.isTgWsEnabled()
        val proxyChip = BalgramSettingsUi.createQuickChip(
            context = context,
            label = if (proxyOn) "Прокси: вкл" else "Прокси: выкл",
            active = proxyOn,
            dotColor = proxyDotColor(),
            activeAccent = proxyDotColor()
        ) {
            val next = !BalgramConfig.isTgWsEnabled()
            BalgramConfig.setTgWsEnabled(next)
            TgWsProxyManager.onSettingsChanged(restartEngine = true)
            Toast.makeText(
                context,
                if (next) "Встроенный прокси включён" else "Встроенный прокси выключен",
                Toast.LENGTH_SHORT
            ).show()
            rebuildUi(context)
        }
        chipsRow.addView(proxyChip, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
            rightMargin = AndroidUtilities.dp(6f)
        })

        val ghostOn = BalgramConfig.isAyuGhostEnabled()
        val ghostChip = BalgramSettingsUi.createQuickChip(
            context = context,
            label = if (ghostOn) "Призрак: вкл" else "Призрак: выкл",
            active = ghostOn,
            dotColor = if (ghostOn) accent else BalgramSettingsUi.neutralDotColor()
        ) {
            val next = !BalgramConfig.isAyuGhostEnabled()
            BalgramConfig.setAyuGhostEnabled(next)
            Toast.makeText(
                context,
                if (next) "Режим призрака включён" else "Режим призрака выключен",
                Toast.LENGTH_SHORT
            ).show()
            rebuildUi(context)
        }
        chipsRow.addView(ghostChip, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
            leftMargin = AndroidUtilities.dp(3f)
            rightMargin = AndroidUtilities.dp(3f)
        })

        val gidCount = GidScamBaseManager.getCachedCount()
        val gidChip = BalgramSettingsUi.createQuickChip(
            context = context,
            label = "GiD: ${formatCompactCount(gidCount)}",
            active = BalgramConfig.isGidEnabled() && gidCount > 0,
            dotColor = if (BalgramConfig.isGidEnabled() && gidCount > 0) BalgramSettingsUi.dangerColor() else BalgramSettingsUi.neutralDotColor(),
            activeAccent = BalgramSettingsUi.dangerColor()
        ) {
            presentFragment(GidSettingsActivity())
        }
        chipsRow.addView(gidChip, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
            leftMargin = AndroidUtilities.dp(6f)
        })

        heroCard.addView(chipsRow, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = AndroidUtilities.dp(14f) })

        BalgramSettingsUi.addCardWithEdges(container, heroCard, topDp = 8f, bottomDp = 4f)

        // 2. Внешний вид
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Внешний вид"))
        val appearanceCard = BalgramSettingsUi.createCard(context)
        appearanceCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Оформление и темы",
                subtitle = "Стиль интерфейса, палитра и акцент",
                value = "${BalgramConfig.getDesignStyle().title}",
                valueColor = accent,
                iconRes = R.drawable.msg_palette,
                iconTint = accent,
                showDivider = true
            ) { presentFragment(AppearanceSettingsActivity()) }
        )
        appearanceCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Шрифты",
                subtitle = "Встроенный, системный или свои TTF/OTF",
                value = PureFontManager.getActiveFontDisplayName(context),
                valueColor = accent,
                iconRes = R.drawable.msg_photo_text_regular,
                iconTint = 0xFF8B5CF6.toInt(),
                showDivider = false
            ) { presentFragment(FontsSettingsActivity()) }
        )
        BalgramSettingsUi.addCardWithEdges(container, appearanceCard)

        // 3. Приватность и чаты
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Приватность и чаты"))
        val privacyCard = BalgramSettingsUi.createCard(context)

        val privacyStatus = when {
            BalgramConfig.isAyuGhostEnabled() -> "Призрак вкл."
            BalgramConfig.isAyuSaveDeleted() || BalgramConfig.isAyuSaveEdited() -> "История вкл."
            else -> "Выкл."
        }
        privacyCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Приватность и призрак",
                subtitle = "Невидимка, история правок и удалённых",
                value = privacyStatus,
                valueColor = if (BalgramConfig.isAyuGhostEnabled()) accent else textSecondary,
                iconRes = R.drawable.msg_stories_stealth2,
                iconTint = 0xFF6366F1.toInt(),
                showDivider = true
            ) { presentFragment(AyuGramSettingsActivity()) }
        )

        val filtersEnabled = MessageFiltersManager.isEnabled()
        val activeRules = MessageFiltersManager.getRules().count { it.enabled }
        val filtersSubtitle = if (filtersEnabled) "Правил: $activeRules • ${MessageFiltersManager.getScopeLabel(MessageFiltersManager.getScope())}" else "Скрытие и сворачивание нежелательных постов"
        privacyCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Фильтры сообщений",
                subtitle = filtersSubtitle,
                value = MessageFiltersManager.getStatusSummary(),
                valueColor = if (filtersEnabled) accent else textSecondary,
                iconRes = R.drawable.msg_policy,
                iconTint = 0xFFF59E0B.toInt(),
                showDivider = true
            ) { presentFragment(FiltersSettingsActivity()) }
        )

        val pinsCount = LocalPinsManager.getPinnedCount(currentAccount)
        val pinsValue = if (!BalgramConfig.isLocalPinsEnabled()) "Выкл." else "$pinsCount шт."
        privacyCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Локальные закрепы",
                subtitle = "Без серверного лимита Telegram",
                value = pinsValue,
                valueColor = if (BalgramConfig.isLocalPinsEnabled() && pinsCount > 0) accent else textSecondary,
                iconRes = R.drawable.msg_pin,
                iconTint = 0xFF0EA5E9.toInt(),
                showDivider = true
            ) { presentFragment(LocalPinsSettingsActivity()) }
        )

        privacyCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Защита от скама (База GiD)",
                subtitle = if (gidCount > 0) "Обновлено: ${GidScamBaseManager.formatLastUpdated()}" else "Локальная проверка по базе @GID_ScamBase",
                value = GidScamBaseManager.getStatusSummary(),
                valueColor = if (BalgramConfig.isGidEnabled() && gidCount > 0) BalgramSettingsUi.dangerColor() else textSecondary,
                iconRes = R.drawable.msg_warning,
                iconTint = BalgramSettingsUi.dangerColor(),
                showDivider = false
            ) { presentFragment(GidSettingsActivity()) }
        )
        BalgramSettingsUi.addCardWithEdges(container, privacyCard)

        // 4. Сеть
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Сеть"))
        val networkCard = BalgramSettingsUi.createCard(context)
        val netDot = proxyDotColor()
        networkCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Обход блокировок",
                subtitle = "Встроенный прокси, маршруты и диагностика",
                value = TgWsProxyManager.getStatusSummary(),
                valueColor = if (BalgramConfig.isTgWsEnabled()) netDot else textSecondary,
                iconRes = R.drawable.settings_data,
                iconTint = 0xFF10B981.toInt(),
                showDivider = false
            ) { presentFragment(TgWsProxySettingsActivity()) }
        )
        BalgramSettingsUi.addCardWithEdges(container, networkCard)

        // Footer hint
        container.addView(
            BalgramSettingsUi.createHintText(
                context,
                "Модули работают локально и независимо. В режиме Classic со стандартной темой и встроенным шрифтом интерфейс полностью соответствует оригинальному Telegram.",
                topDp = 12f,
                bottomDp = 8f
            )
        )
    }
}
