package com.balgram.pure.ui

import android.content.Context
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.config.BalgramConfig.TranslateProvider
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.ui.common.BalgramSettingsUi
import com.balgram.pure.ui.search.BalgramSettingsSearchIndex
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment

/**
 * Unified "Перевод сообщений" screen under "Чаты и медиа".
 * Collects all translation settings in one place: provider, target language,
 * do-not-translate exclusions, and formatting preservation.
 */
class TranslateSettingsActivity : BaseFragment() {

    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null

    private val languages: List<Pair<String, String>>
        get() = listOf(
            "system" to BalgramLocale.tr("Системный", "System"),
            "ru" to BalgramLocale.tr("Русский", "Russian"),
            "en" to BalgramLocale.tr("Английский", "English"),
            "uk" to BalgramLocale.tr("Украинский", "Ukrainian"),
            "de" to BalgramLocale.tr("Немецкий", "German"),
            "es" to BalgramLocale.tr("Испанский", "Spanish"),
            "fr" to BalgramLocale.tr("Французский", "French"),
            "tr" to BalgramLocale.tr("Турецкий", "Turkish"),
            "zh" to BalgramLocale.tr("Китайский", "Chinese")
        )

    override fun onResume() {
        super.onResume()
        actionBar?.setTitle(BalgramLocale.tr("Перевод сообщений", "Message translation"))
        parentActivity?.let { rebuildUi(it) }
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle(BalgramLocale.tr("Перевод сообщений", "Message translation"))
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

    private fun langTitle(code: String): String =
        languages.firstOrNull { it.first == code }?.second ?: code.uppercase()

    private fun doNotTranslateSummary(): String {
        val set = BalgramConfig.getTranslateDoNotTranslate()
        if (set.isEmpty()) return BalgramLocale.tr("Нет", "None")
        if (set.size <= 2) return set.joinToString(", ") { langTitle(it) }
        return BalgramLocale.tr("${set.size} яз.", "${set.size} lang.")
    }

    private fun rebuildUi(context: Context) {
        val container = contentLayout ?: return
        container.removeAllViews()
        actionBar?.setTitle(BalgramLocale.tr("Перевод сообщений", "Message translation"))
        BalgramSettingsUi.refreshScaffold(rootScroll, actionBar)

        val accent = BalgramSettingsUi.accentColor()

        container.addView(
            BalgramSettingsUi.createSectionHeader(
                context,
                BalgramLocale.tr("Параметры перевода", "Translation options"),
                topDp = 10f
            )
        )
        val card = BalgramSettingsUi.createCard(context)
        card.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Сервис перевода", "Translation service"),
                value = BalgramConfig.getTranslateProvider().title,
                valueColor = accent,
                showDivider = true
            ) { showTranslateProviderDialog(context) }
        )
        card.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Целевой язык", "Target language"),
                value = langTitle(BalgramConfig.getTranslateTargetLang()),
                valueColor = accent,
                showDivider = true
            ) { showTargetLanguageDialog(context) }
        )
        card.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Не переводить", "Do not translate"),
                value = doNotTranslateSummary(),
                valueColor = accent,
                showDivider = true
            ) { showDoNotTranslateDialog(context) }
        )
        card.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Перевод с разметкой", "Translate formatting"),
                subtitle = BalgramLocale.tr(
                    "Сохранять ссылки, код, жирный, курсив и спойлеры",
                    "Keep links, code, bold, italic & spoilers"
                ),
                checked = BalgramConfig.isTranslateKeepFormatting(),
                showDivider = false
            ) { BalgramConfig.setTranslateKeepFormatting(it) }.also {
                com.balgram.pure.deeplink.BalgramDeeplinkCopyHelper.attachCopyLinkOnLongClick(it, "translate_formatting")
            }
        )
        BalgramSettingsUi.addCardWithEdges(container, card)

        container.addView(
            BalgramSettingsUi.createHintText(
                context,
                BalgramLocale.tr(
                    "Кнопка «Перевести» и перевод чатов целиком включаются в системном разделе «Язык».",
                    "Toggle the “Translate” button and full-chat translation in Telegram's Language settings."
                ),
                topDp = 8f,
                bottomDp = 4f
            )
        )
    }

    private fun showTranslateProviderDialog(context: Context) {
        val providers = TranslateProvider.values()
        val labels = providers.map { it.title }.toTypedArray()
        val current = providers.indexOf(BalgramConfig.getTranslateProvider()).coerceAtLeast(0)
        BalgramSettingsUi.showSingleChoiceDialog(
            context,
            BalgramLocale.tr("Сервис перевода", "Translation service"),
            labels,
            current
        ) { which ->
            BalgramConfig.setTranslateProvider(providers[which])
            rebuildUi(context)
        }
    }

    private fun showTargetLanguageDialog(context: Context) {
        val labels = languages.map { it.second }.toTypedArray()
        val current = languages.indexOfFirst { it.first == BalgramConfig.getTranslateTargetLang() }.coerceAtLeast(0)
        BalgramSettingsUi.showSingleChoiceDialog(
            context,
            BalgramLocale.tr("Целевой язык", "Target language"),
            labels,
            current
        ) { which ->
            BalgramConfig.setTranslateTargetLang(languages[which].first)
            rebuildUi(context)
        }
    }

    private fun showDoNotTranslateDialog(context: Context) {
        val selectable = languages.filter { it.first != "system" }
        val currentSet = BalgramConfig.getTranslateDoNotTranslate().toMutableSet()
        val checked = BooleanArray(selectable.size) { currentSet.contains(selectable[it].first) }

        val wrap = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(AndroidUtilities.dp(4f), AndroidUtilities.dp(4f), AndroidUtilities.dp(4f), AndroidUtilities.dp(4f))
        }
        selectable.forEachIndexed { idx, (code, label) ->
            wrap.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = label,
                    checked = checked[idx],
                    showDivider = idx < selectable.lastIndex
                ) { isOn ->
                    checked[idx] = isOn
                    if (isOn) currentSet.add(code) else currentSet.remove(code)
                }
            )
        }
        val scroll = ScrollView(context).apply { addView(wrap) }
        AlertDialog.Builder(context)
            .setTitle(BalgramLocale.tr("Не переводить", "Do not translate"))
            .setView(scroll)
            .setPositiveButton(BalgramLocale.tr("Сохранить", "Save")) { _, _ ->
                BalgramConfig.setTranslateDoNotTranslate(currentSet)
                rebuildUi(context)
            }
            .setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
            .show()
    }
}
