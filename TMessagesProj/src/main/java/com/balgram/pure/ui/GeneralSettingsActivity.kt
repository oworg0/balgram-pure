package com.balgram.pure.ui

import android.content.Context
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Toast
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.config.BalgramConfig.ProfileTab
import com.balgram.pure.config.BalgramConfig.TranslateProvider
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.ui.common.BalgramSettingsUi
import com.balgram.pure.ui.theme.PureGraphicsHelper
import com.balgram.pure.utils.ProfileToolsHelper
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.LayoutHelper

/**
 * "Общие" settings screen for balGram Pure.
 * Archive settings live in ChatManagementSettingsActivity (Чаты -> Управление чатами).
 */
class GeneralSettingsActivity : BaseFragment() {

    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null
    private var confirmExpanded = false
    private var savedConfirmMask: BooleanArray? = null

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
        actionBar?.setTitle(BalgramLocale.tr("Общие", "General"))
        parentActivity?.let { rebuildUi(it) }
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle(BalgramLocale.tr("Общие", "General"))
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

    private fun speedBoostLabel(level: Int): String = when (level) {
        BalgramConfig.SPEED_BOOST_FAST -> BalgramLocale.tr("Быстро", "Fast")
        BalgramConfig.SPEED_BOOST_ULTRA -> BalgramLocale.tr("Ультра", "Ultra")
        else -> BalgramLocale.tr("Выкл.", "Off")
    }

    private fun langTitle(code: String): String =
        languages.firstOrNull { it.first == code }?.second ?: code.uppercase()

    private fun doNotTranslateSummary(): String {
        val set = BalgramConfig.getTranslateDoNotTranslate()
        if (set.isEmpty()) return BalgramLocale.tr("Нет", "None")
        if (set.size <= 2) return set.joinToString(", ") { langTitle(it) }
        return BalgramLocale.tr("${set.size} яз.", "${set.size} lang.")
    }

    private fun currentConfirmMask(): BooleanArray = booleanArrayOf(
        BalgramConfig.isConfirmCalls(),
        BalgramConfig.isConfirmSendStickers(),
        BalgramConfig.isConfirmSendGifs(),
        BalgramConfig.isConfirmSendVoiceVideo(),
        BalgramConfig.isConfirmOpenLinks()
    )

    private fun applyConfirmMask(mask: BooleanArray) {
        BalgramConfig.setConfirmCalls(mask[0])
        BalgramConfig.setConfirmSendStickers(mask[1])
        BalgramConfig.setConfirmSendGifs(mask[2])
        BalgramConfig.setConfirmSendVoiceVideo(mask[3])
        BalgramConfig.setConfirmOpenLinks(mask[4])
    }

    private fun countConfirmActive(): Int = currentConfirmMask().count { it }

    private fun rebuildUi(context: Context) {
        val container = contentLayout ?: return
        container.removeAllViews()
        actionBar?.setTitle(BalgramLocale.tr("Общие", "General"))
        BalgramSettingsUi.refreshScaffold(rootScroll, actionBar)

        val accent = BalgramSettingsUi.accentColor()

        // 1. Расширенный перевод (кнопка и перевод чатов целиком — в системном разделе «Язык»)
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Перевод", "Translation"), topDp = 10f))
        val translateCard = BalgramSettingsUi.createCard(context)
        translateCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Сервис перевода", "Translation service"),
                value = BalgramConfig.getTranslateProvider().title,
                valueColor = accent,
                showDivider = true
            ) { showTranslateProviderDialog(context) }
        )
        translateCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Целевой язык", "Target language"),
                value = langTitle(BalgramConfig.getTranslateTargetLang()),
                valueColor = accent,
                showDivider = true
            ) { showTargetLanguageDialog(context) }
        )
        translateCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Не переводить", "Do not translate"),
                value = doNotTranslateSummary(),
                valueColor = accent,
                showDivider = false
            ) { showDoNotTranslateDialog(context) }
        )
        BalgramSettingsUi.addCardWithEdges(container, translateCard)
        container.addView(
            BalgramSettingsUi.createHintText(
                context,
                BalgramLocale.tr(
                    "Включение кнопки «Перевести» и перевода чатов целиком — в системном разделе «Язык».",
                    "Enable the “Translate” button and full-chat translation in system Language settings."
                ),
                topDp = 6f,
                bottomDp = 2f
            )
        )

        // 2. Форматирование
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Форматирование", "Formatting")))
        val mainCard = BalgramSettingsUi.createCard(context)
        mainCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Отключить округление чисел", "Disable number rounding"),
                subtitle = "1.2K → 1,234",
                checked = BalgramConfig.isDisableNumberRounding(),
                showDivider = true
            ) {
                BalgramConfig.setDisableNumberRounding(it)
                PureGraphicsHelper.notifyUiReload(false)
            }
        )
        mainCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Время с секундами", "Show seconds in time"),
                subtitle = "12:34 → 12:34:56",
                checked = BalgramConfig.isFormatTimeWithSeconds(),
                showDivider = true
            ) {
                BalgramConfig.setFormatTimeWithSeconds(it)
                PureGraphicsHelper.notifyUiReload(false)
            }
        )
        mainCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Фильтр Zalgo", "Zalgo filter"),
                subtitle = BalgramLocale.tr(
                    "Убирает лишние диакритические знаки",
                    "Removes excessive diacritical marks"
                ),
                checked = BalgramConfig.isZalgoFilterEnabled(),
                showDivider = true
            ) {
                BalgramConfig.setZalgoFilterEnabled(it)
                PureGraphicsHelper.notifyUiReload(false)
            }
        )
        mainCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Вибрация в приложении", "In-app vibration"),
                checked = BalgramConfig.isInAppVibrationEnabled(),
                showDivider = true
            ) { BalgramConfig.setInAppVibrationEnabled(it) }
        )
        mainCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Без задержки уведомлений", "No notification delay"),
                checked = BalgramConfig.isDisableNotificationDelay(),
                showDivider = false
            ) { BalgramConfig.setDisableNotificationDelay(it) }
        )
        BalgramSettingsUi.addCardWithEdges(container, mainCard)

        // 3. Загрузка и хранилище
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Загрузка и хранилище", "Downloads & Storage")))
        val speedCard = BalgramSettingsUi.createCard(context)

        val currentBoost = BalgramConfig.getDownloadSpeedBoost()
        val boostRow = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(12f), AndroidUtilities.dp(16f), AndroidUtilities.dp(12f))
        }
        boostRow.addView(
            BalgramSettingsUi.createBodyText(
                context,
                BalgramLocale.tr("Ускорение загрузки", "Download speed boost"),
                16f,
                BalgramSettingsUi.textPrimary()
            )
        )
        val boostChipsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        listOf(0, 1, 2).forEachIndexed { idx, level ->
            boostChipsRow.addView(
                BalgramSettingsUi.createQuickChip(
                    context = context,
                    label = speedBoostLabel(level),
                    active = currentBoost == idx,
                    activeAccent = accent
                ) {
                    BalgramConfig.setDownloadSpeedBoost(idx)
                    rebuildUi(context)
                },
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    if (idx > 0) leftMargin = AndroidUtilities.dp(8f)
                }
            )
        }
        boostRow.addView(boostChipsRow, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = AndroidUtilities.dp(10f) })
        speedCard.addView(boostRow)
        speedCard.addView(BalgramSettingsUi.createDivider(context, 16f))

        speedCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Ускорение отправки", "Upload speed boost"),
                checked = BalgramConfig.isUploadSpeedBoost(),
                showDivider = true
            ) { BalgramConfig.setUploadSpeedBoost(it) }
        )
        speedCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Папка сохранения", "Download folder"),
                value = BalgramConfig.getSaveFolderName(),
                valueColor = accent,
                showDivider = false
            ) { showSaveFolderDialog(context) }
        )
        BalgramSettingsUi.addCardWithEdges(container, speedCard)

        // 4. Профиль
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Профиль", "Profile")))
        val profileCard = BalgramSettingsUi.createCard(context)
        profileCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Относительное время онлайна", "Relative last seen"),
                subtitle = BalgramLocale.tr("был(а) 5 мин. назад", "last seen 5 min ago"),
                checked = BalgramConfig.isRelativeOnlineTime(),
                showDivider = true
            ) { BalgramConfig.setRelativeOnlineTime(it) }
        )
        profileCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Вкладка по умолчанию", "Default tab"),
                value = BalgramConfig.getDefaultProfileTab().title,
                valueColor = accent,
                showDivider = true
            ) { showDefaultProfileTabDialog(context) }
        )
        profileCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Превью своего профиля", "Preview my profile"),
                showDivider = true
            ) { ProfileToolsHelper.openSelfProfilePreview(this@GeneralSettingsActivity) }
        )
        profileCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = BalgramLocale.tr("Импорт оформления профиля", "Import profile appearance"),
                showDivider = false
            ) { ProfileToolsHelper.openImportProfileAppearanceDialog(this@GeneralSettingsActivity) }
        )
        BalgramSettingsUi.addCardWithEdges(container, profileCard)

        // 5. Подтверждение действий (expandable switch row)
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Подтверждения", "Confirmations")))
        val confirmCard = BalgramSettingsUi.createCard(context)
        var confirmRowRef: BalgramSettingsUi.ExpandableSwitchRow? = null
        val confirmRow = BalgramSettingsUi.createExpandableSwitchRow(
            context = context,
            title = BalgramLocale.tr("Подтверждение действий", "Confirm actions"),
            counterText = "${countConfirmActive()}/5",
            checked = countConfirmActive() > 0,
            expandedInitial = confirmExpanded,
            showDivider = false,
            onExpandedChanged = { confirmExpanded = it },
            onCheckedChanged = { on ->
                if (!on) {
                    val prev = currentConfirmMask()
                    if (prev.any { it }) savedConfirmMask = prev
                    applyConfirmMask(booleanArrayOf(false, false, false, false, false))
                } else {
                    val restore = savedConfirmMask?.takeIf { it.any { b -> b } }
                        ?: booleanArrayOf(true, true, true, true, true)
                    applyConfirmMask(restore)
                }
                rebuildUi(context)
            }
        ) { body ->
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Звонки", "Calls"),
                    checked = BalgramConfig.isConfirmCalls(),
                    showDivider = true
                ) {
                    BalgramConfig.setConfirmCalls(it)
                    val c = countConfirmActive()
                    confirmRowRef?.updateCounter("$c/5")
                    if (c == 0) confirmRowRef?.setChecked(false, animate = true, notify = false)
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Стикеры", "Stickers"),
                    checked = BalgramConfig.isConfirmSendStickers(),
                    showDivider = true
                ) {
                    BalgramConfig.setConfirmSendStickers(it)
                    val c = countConfirmActive()
                    confirmRowRef?.updateCounter("$c/5")
                    if (c == 0) confirmRowRef?.setChecked(false, animate = true, notify = false)
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "GIF",
                    checked = BalgramConfig.isConfirmSendGifs(),
                    showDivider = true
                ) {
                    BalgramConfig.setConfirmSendGifs(it)
                    val c = countConfirmActive()
                    confirmRowRef?.updateCounter("$c/5")
                    if (c == 0) confirmRowRef?.setChecked(false, animate = true, notify = false)
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Голосовые и кружки", "Voice & video messages"),
                    checked = BalgramConfig.isConfirmSendVoiceVideo(),
                    showDivider = true
                ) {
                    BalgramConfig.setConfirmSendVoiceVideo(it)
                    val c = countConfirmActive()
                    confirmRowRef?.updateCounter("$c/5")
                    if (c == 0) confirmRowRef?.setChecked(false, animate = true, notify = false)
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = BalgramLocale.tr("Ссылки", "Links"),
                    checked = BalgramConfig.isConfirmOpenLinks(),
                    showDivider = false
                ) {
                    BalgramConfig.setConfirmOpenLinks(it)
                    val c = countConfirmActive()
                    confirmRowRef?.updateCounter("$c/5")
                    if (c == 0) confirmRowRef?.setChecked(false, animate = true, notify = false)
                }
            )
        }
        confirmRowRef = confirmRow
        confirmCard.addView(confirmRow.root)
        BalgramSettingsUi.addCardWithEdges(container, confirmCard)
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

    private fun showSaveFolderDialog(context: Context) {
        val wrap = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(AndroidUtilities.dp(20f), AndroidUtilities.dp(10f), AndroidUtilities.dp(20f), AndroidUtilities.dp(4f))
        }
        val input = EditText(context).apply {
            setText(BalgramConfig.getSaveFolderName())
            setSelection(text.length)
            hint = BalgramConfig.DEFAULT_SAVE_FOLDER_NAME
            inputType = InputType.TYPE_CLASS_TEXT
            setSingleLine(true)
            setTextColor(Theme.getColor(Theme.key_dialogTextBlack))
            setHintTextColor(Theme.getColor(Theme.key_dialogTextHint))
        }
        wrap.addView(input, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT))
        AlertDialog.Builder(context)
            .setTitle(BalgramLocale.tr("Папка сохранения", "Download folder"))
            .setView(wrap)
            .setPositiveButton(BalgramLocale.tr("Сохранить", "Save")) { _, _ ->
                BalgramConfig.setSaveFolderName(input.text.toString())
                rebuildUi(context)
                Toast.makeText(
                    context,
                    BalgramLocale.tr(
                        "Папка: ${BalgramConfig.getSaveFolderName()}",
                        "Folder: ${BalgramConfig.getSaveFolderName()}"
                    ),
                    Toast.LENGTH_SHORT
                ).show()
            }
            .setNeutralButton(BalgramLocale.tr("Сбросить", "Reset")) { _, _ ->
                BalgramConfig.setSaveFolderName(BalgramConfig.DEFAULT_SAVE_FOLDER_NAME)
                rebuildUi(context)
            }
            .setNegativeButton(BalgramLocale.tr("Отмена", "Cancel"), null)
            .show()
    }

    private fun showDefaultProfileTabDialog(context: Context) {
        val tabs = ProfileTab.values()
        val labels = tabs.map { it.title }.toTypedArray()
        val current = tabs.indexOf(BalgramConfig.getDefaultProfileTab()).coerceAtLeast(0)
        BalgramSettingsUi.showSingleChoiceDialog(
            context,
            BalgramLocale.tr("Вкладка по умолчанию", "Default tab"),
            labels,
            current
        ) { which ->
            BalgramConfig.setDefaultProfileTab(tabs[which])
            rebuildUi(context)
        }
    }
}
