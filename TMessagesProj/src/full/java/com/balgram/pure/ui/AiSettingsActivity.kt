package com.balgram.pure.ui

import android.content.Context
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.balgram.pure.ai.AiRolesManager
import com.balgram.pure.ai.AiServiceManager
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.ui.common.BalgramSettingsUi
import com.balgram.pure.ui.theme.PureDrawableFactory
import com.balgram.pure.ui.theme.PureThemePalette
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.BaseFragment
import java.util.Locale

/**
 * Redesigned "AI Chat" main section screen:
 * - Clean branded header with AI icon, "AI Chat" title and concise description.
 * - Основные: Сервисы, Роли, История сообщений (Нет / 5 / 10 / 20).
 * - ИИ Telegram: Редактор, Краткие сводки.
 * - Генерация: Потоковая передача ответа, Показывать только ответ, Вставлять ответ как цитату,
 *   Температура (0.0 — 2.0).
 * (Речь (STT и TTS) moved to Chats & media.)
 */
class AiSettingsActivity : BaseFragment() {

    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null

    override fun onResume() {
        super.onResume()
        actionBar?.setTitle("AI Chat")
        parentActivity?.let { rebuildUi(it) }
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle("AI Chat")
        actionBar.setActionBarMenuOnItemClick(object : ActionBar.ActionBarMenuOnItemClick() {
            override fun onItemClick(id: Int) {
                if (id == -1) finishFragment()
            }
        })

        val (scroll, content) = BalgramSettingsUi.createScrollRoot(context, actionBar, bottomExtraDp = 28)
        rootScroll = scroll
        contentLayout = content
        fragmentView = scroll

        rebuildUi(context)
        return scroll
    }

    private fun historyLimitLabel(limit: Int): String = when (limit) {
        0 -> BalgramLocale.tr("Нет", "None")
        else -> BalgramLocale.trFmt("Последних %d", "Last %d", limit)
    }

    private fun rebuildUi(context: Context) {
        val container = contentLayout ?: return
        container.removeAllViews()
        actionBar?.setTitle("AI Chat")
        BalgramSettingsUi.refreshScaffold(rootScroll, actionBar)

        val accent = BalgramSettingsUi.accentColor()
        val activeService = AiServiceManager.getActiveService(context)
        val activeRole = AiRolesManager.getActiveRole()

        // 1. Clean branded header (kept per spec)
        container.addView(buildHeroHeader(context, accent))

        // 2. Основные
        container.addView(
            BalgramSettingsUi.createSectionHeader(
                context,
                BalgramLocale.tr("Основные", "General"),
                topDp = 6f
            )
        )
        val mainCard = BalgramSettingsUi.createCard(context)
        mainCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Сервисы", "Services"),
                value = activeService?.displayName ?: BalgramLocale.tr("Не выбран", "Not set"),
                valueColor = accent,
                iconRes = R.drawable.input_ai_star,
                iconTint = accent,
                showDivider = true
            ) { presentFragment(AiServicesListActivity()) }
        )
        mainCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Роли", "Roles"),
                value = activeRole.name,
                valueColor = accent,
                iconRes = R.drawable.msg_edit,
                iconTint = accent,
                showDivider = true
            ) { presentFragment(AiRolesActivity()) }
        )
        val curHistory = BalgramConfig.getAiHistoryLimit()
        mainCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("История сообщений", "Message history"),
                value = historyLimitLabel(curHistory),
                valueColor = accent,
                iconRes = R.drawable.msg_list,
                iconTint = accent,
                showDivider = false
            ) {
                val options = intArrayOf(0, 5, 10, 20)
                val labels = options.map { historyLimitLabel(it) }.toTypedArray()
                val curIdx = options.indexOf(curHistory).coerceAtLeast(0)
                BalgramSettingsUi.showSingleChoiceDialog(
                    context,
                    BalgramLocale.tr("История сообщений", "Message history"),
                    labels,
                    curIdx
                ) { which ->
                    BalgramConfig.setAiHistoryLimit(options[which])
                    rebuildUi(context)
                }
            }
        )
        BalgramSettingsUi.addCardWithEdges(container, mainCard)

        // 3. ИИ Telegram
        container.addView(
            BalgramSettingsUi.createSectionHeader(
                context,
                BalgramLocale.tr("ИИ Telegram", "Telegram AI")
            )
        )
        val tgAiCard = BalgramSettingsUi.createCard(context)
        tgAiCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Редактор", "Editor"),
                subtitle = BalgramLocale.tr(
                    "Перевод, смена стиля, проверка черновиков",
                    "Translation, tone shift & draft proofreading"
                ),
                checked = BalgramConfig.isAiTgEditorEnabled(),
                showDivider = true
            ) { on ->
                BalgramConfig.setAiTgEditorEnabled(on)
                if (on) BalgramConfig.setAiEnabled(true)
            }
        )
        tgAiCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Краткие сводки", "Summaries"),
                subtitle = BalgramLocale.tr(
                    "Краткое содержание длинных постов и сообщений",
                    "Summarize long posts and messages"
                ),
                checked = BalgramConfig.isAiTgSummaryEnabled(),
                showDivider = false
            ) { on ->
                BalgramConfig.setAiTgSummaryEnabled(on)
                if (on) BalgramConfig.setAiEnabled(true)
            }
        )
        BalgramSettingsUi.addCardWithEdges(container, tgAiCard)

        // 4. Генерация
        container.addView(
            BalgramSettingsUi.createSectionHeader(
                context,
                BalgramLocale.tr("Генерация", "Generation")
            )
        )
        val genCard = BalgramSettingsUi.createCard(context)
        genCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Потоковая передача ответа", "Stream responses"),
                checked = BalgramConfig.isAiStreaming(),
                showDivider = true
            ) { BalgramConfig.setAiStreaming(it) }
        )
        genCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Показывать только ответ", "Show response only"),
                checked = BalgramConfig.isAiResponseOnly(),
                showDivider = true
            ) { BalgramConfig.setAiResponseOnly(it) }
        )
        genCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Вставлять ответ как цитату", "Insert reply as quote"),
                checked = BalgramConfig.isAiReplyAsQuote(),
                showDivider = true
            ) { BalgramConfig.setAiReplyAsQuote(it) }
        )
        var tempPct = BalgramConfig.getAiTemperaturePercent()
        var tempTv: TextView? = null
        val (tempRow, createdTv) = BalgramSettingsUi.createSliderRow(
            context = context,
            title = BalgramLocale.tr("Температура", "Temperature"),
            valueText = String.format(Locale.US, "%.1f", tempPct / 100f),
            min = 0,
            max = 200,
            current = tempPct,
            accent = accent
        ) { pct ->
            val snapped = ((pct + 5) / 10) * 10
            tempPct = snapped
            BalgramConfig.setAiTemperaturePercent(snapped)
            tempTv?.text = String.format(Locale.US, "%.1f", snapped / 100f)
        }
        tempTv = createdTv
        genCard.addView(tempRow)
        BalgramSettingsUi.addCardWithEdges(container, genCard)
    }

    private fun buildHeroHeader(context: Context, accent: Int): LinearLayout {
        val wrap = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(
                AndroidUtilities.dp(28f),
                AndroidUtilities.dp(18f),
                AndroidUtilities.dp(28f),
                AndroidUtilities.dp(10f)
            )
        }
        val iconCircle = FrameLayout(context).apply {
            background = PureDrawableFactory.createCircle(
                PureThemePalette.withAlpha(accent, if (BalgramSettingsUi.isDark()) 0x28 else 0x16)
            )
        }
        val iv = ImageView(context).apply {
            setImageResource(R.drawable.input_ai_star)
            colorFilter = PorterDuffColorFilter(accent, PorterDuff.Mode.SRC_IN)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        iconCircle.addView(
            iv,
            FrameLayout.LayoutParams(AndroidUtilities.dp(28f), AndroidUtilities.dp(28f), Gravity.CENTER)
        )
        wrap.addView(
            iconCircle,
            LinearLayout.LayoutParams(AndroidUtilities.dp(56f), AndroidUtilities.dp(56f)).apply {
                bottomMargin = AndroidUtilities.dp(12f)
            }
        )
        wrap.addView(
            TextView(context).apply {
                text = "AI Chat"
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 20f)
                typeface = AndroidUtilities.bold()
                setTextColor(BalgramSettingsUi.textPrimary())
                gravity = Gravity.CENTER
            }
        )
        wrap.addView(
            TextView(context).apply {
                text = BalgramLocale.tr(
                    "Ассистент, роли, редактор черновиков и сводки",
                    "Assistant, roles, draft editor & summaries"
                )
                setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13.5f)
                setTextColor(BalgramSettingsUi.textSecondary())
                gravity = Gravity.CENTER
                maxLines = 2
                setLineSpacing(AndroidUtilities.dp(2f).toFloat(), 1f)
            },
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = AndroidUtilities.dp(4f) }
        )
        return wrap
    }
}
