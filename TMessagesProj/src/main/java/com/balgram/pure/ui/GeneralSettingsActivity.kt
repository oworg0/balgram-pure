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
import com.balgram.pure.ui.common.BalgramSettingsUi
import com.balgram.pure.ui.theme.PureDrawableFactory
import com.balgram.pure.ui.theme.PureGraphicsHelper
import com.balgram.pure.ui.theme.PureThemePalette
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
    private var translateExpanded = false
    private var confirmExpanded = false
    private var savedTranslateMask: BooleanArray? = null
    private var savedConfirmMask: BooleanArray? = null

    private val languages = listOf(
        "system" to "Системный",
        "ru" to "Русский",
        "en" to "Английский",
        "uk" to "Украинский",
        "de" to "Немецкий",
        "es" to "Испанский",
        "fr" to "Французский",
        "tr" to "Турецкий",
        "zh" to "Китайский"
    )

    override fun onResume() {
        super.onResume()
        parentActivity?.let { rebuildUi(it) }
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle("Общие")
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
        BalgramConfig.SPEED_BOOST_FAST -> "Быстро"
        BalgramConfig.SPEED_BOOST_ULTRA -> "Ультра"
        else -> "Выкл."
    }

    private fun idDcLabel(mode: Int): String = when (mode) {
        BalgramConfig.ID_DC_TELEGRAM_API -> "Telegram API"
        BalgramConfig.ID_DC_BOT_API -> "Bot API"
        else -> "Выкл."
    }

    private fun langTitle(code: String): String =
        languages.firstOrNull { it.first == code }?.second ?: code.uppercase()

    private fun doNotTranslateSummary(): String {
        val set = BalgramConfig.getTranslateDoNotTranslate()
        if (set.isEmpty()) return "Нет"
        if (set.size <= 2) return set.joinToString(", ") { langTitle(it) }
        return "${set.size} яз."
    }

    private fun currentTranslateMask(): BooleanArray = booleanArrayOf(
        BalgramConfig.isShowTranslateButton(),
        BalgramConfig.isTranslateEntireChats()
    )

    private fun applyTranslateMask(mask: BooleanArray) {
        BalgramConfig.setShowTranslateButton(mask[0])
        BalgramConfig.setTranslateEntireChats(mask[1])
    }

    private fun countTranslateActive(): Int = currentTranslateMask().count { it }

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
        BalgramSettingsUi.refreshScaffold(rootScroll, actionBar)

        val accent = BalgramSettingsUi.accentColor()

        // 1. Перевод сообщений (expandable switch row)
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Перевод", topDp = 10f))
        val translateCard = BalgramSettingsUi.createCard(context)
        var translateRowRef: BalgramSettingsUi.ExpandableSwitchRow? = null
        val translateRow = BalgramSettingsUi.createExpandableSwitchRow(
            context = context,
            title = "Перевод сообщений",
            counterText = "${countTranslateActive()}/2",
            checked = countTranslateActive() > 0,
            expandedInitial = translateExpanded,
            showDivider = false,
            onExpandedChanged = { translateExpanded = it },
            onCheckedChanged = { on ->
                if (!on) {
                    val prev = currentTranslateMask()
                    if (prev.any { it }) savedTranslateMask = prev
                    applyTranslateMask(booleanArrayOf(false, false))
                } else {
                    val restore = savedTranslateMask?.takeIf { it.any { b -> b } }
                        ?: booleanArrayOf(true, false)
                    applyTranslateMask(restore)
                }
                rebuildUi(context)
            }
        ) { body ->
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Кнопка «Перевести»",
                    checked = BalgramConfig.isShowTranslateButton(),
                    showDivider = true
                ) {
                    BalgramConfig.setShowTranslateButton(it)
                    val c = countTranslateActive()
                    translateRowRef?.updateCounter("$c/2")
                    if (c == 0) translateRowRef?.setChecked(false, animate = true, notify = false)
                }
            )
            body.addView(
                BalgramSettingsUi.createSwitchRow(
                    context = context,
                    title = "Перевод чатов целиком",
                    checked = BalgramConfig.isTranslateEntireChats(),
                    showDivider = true
                ) {
                    BalgramConfig.setTranslateEntireChats(it)
                    val c = countTranslateActive()
                    translateRowRef?.updateCounter("$c/2")
                    if (c == 0) translateRowRef?.setChecked(false, animate = true, notify = false)
                }
            )
            body.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = "Сервис перевода",
                    value = BalgramConfig.getTranslateProvider().title,
                    valueColor = accent,
                    showDivider = true
                ) { showTranslateProviderDialog(context) }
            )
            body.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = "Целевой язык",
                    value = langTitle(BalgramConfig.getTranslateTargetLang()),
                    valueColor = accent,
                    showDivider = true
                ) { showTargetLanguageDialog(context) }
            )
            body.addView(
                BalgramSettingsUi.createNavRow(
                    context = context,
                    title = "Не переводить",
                    value = doNotTranslateSummary(),
                    valueColor = accent,
                    showDivider = false
                ) { showDoNotTranslateDialog(context) }
            )
        }
        translateRowRef = translateRow
        translateCard.addView(translateRow.root)
        BalgramSettingsUi.addCardWithEdges(container, translateCard)

        // 2. Форматирование
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Форматирование"))
        val mainCard = BalgramSettingsUi.createCard(context)
        mainCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Отключить округление чисел",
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
                title = "Время с секундами",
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
                title = "Фильтр Zalgo",
                subtitle = "Убирает лишние диакритические знаки",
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
                title = "Вибрация в приложении",
                checked = BalgramConfig.isInAppVibrationEnabled(),
                showDivider = true
            ) { BalgramConfig.setInAppVibrationEnabled(it) }
        )
        mainCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Без задержки уведомлений",
                checked = BalgramConfig.isDisableNotificationDelay(),
                showDivider = false
            ) { BalgramConfig.setDisableNotificationDelay(it) }
        )
        BalgramSettingsUi.addCardWithEdges(container, mainCard)

        // 3. Загрузка и хранилище
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Загрузка и хранилище"))
        val speedCard = BalgramSettingsUi.createCard(context)

        val currentBoost = BalgramConfig.getDownloadSpeedBoost()
        val boostRow = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(AndroidUtilities.dp(16f), AndroidUtilities.dp(12f), AndroidUtilities.dp(16f), AndroidUtilities.dp(12f))
        }
        boostRow.addView(BalgramSettingsUi.createBodyText(context, "Ускорение загрузки", 16f, BalgramSettingsUi.textPrimary()))
        val boostChipsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        listOf("Выкл.", "Быстро", "Ультра").forEachIndexed { idx, label ->
            boostChipsRow.addView(
                BalgramSettingsUi.createQuickChip(
                    context = context,
                    label = label,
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
                title = "Ускорение отправки",
                checked = BalgramConfig.isUploadSpeedBoost(),
                showDivider = true
            ) { BalgramConfig.setUploadSpeedBoost(it) }
        )
        speedCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Папка сохранения",
                value = BalgramConfig.getSaveFolderName(),
                valueColor = accent,
                showDivider = false
            ) { showSaveFolderDialog(context) }
        )
        BalgramSettingsUi.addCardWithEdges(container, speedCard)

        // 4. Профиль
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Профиль"))
        val profileCard = BalgramSettingsUi.createCard(context)
        profileCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Относительное время онлайна",
                subtitle = "был(а) 5 мин. назад",
                checked = BalgramConfig.isRelativeOnlineTime(),
                showDivider = true
            ) { BalgramConfig.setRelativeOnlineTime(it) }
        )
        profileCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Вкладка по умолчанию",
                value = BalgramConfig.getDefaultProfileTab().title,
                valueColor = accent,
                showDivider = true
            ) { showDefaultProfileTabDialog(context) }
        )
        profileCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Показывать ID и DC",
                value = idDcLabel(BalgramConfig.getShowIdAndDcMode()),
                valueColor = accent,
                showDivider = true
            ) { showIdDcModeDialog(context) }
        )
        profileCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Превью своего профиля",
                showDivider = true
            ) { ProfileToolsHelper.openSelfProfilePreview(this@GeneralSettingsActivity) }
        )
        profileCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Импорт оформления профиля",
                showDivider = false
            ) { ProfileToolsHelper.openImportProfileAppearanceDialog(this@GeneralSettingsActivity) }
        )
        BalgramSettingsUi.addCardWithEdges(container, profileCard)

        // 5. Подтверждение действий (expandable switch row)
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Подтверждения"))
        val confirmCard = BalgramSettingsUi.createCard(context)
        var confirmRowRef: BalgramSettingsUi.ExpandableSwitchRow? = null
        val confirmRow = BalgramSettingsUi.createExpandableSwitchRow(
            context = context,
            title = "Подтверждение действий",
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
                    title = "Звонки",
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
                    title = "Стикеры",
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
                    title = "Голосовые и кружки",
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
                    title = "Ссылки",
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
        BalgramSettingsUi.showSingleChoiceDialog(context, "Сервис перевода", labels, current) { which ->
            BalgramConfig.setTranslateProvider(providers[which])
            rebuildUi(context)
        }
    }

    private fun showTargetLanguageDialog(context: Context) {
        val labels = languages.map { it.second }.toTypedArray()
        val current = languages.indexOfFirst { it.first == BalgramConfig.getTranslateTargetLang() }.coerceAtLeast(0)
        BalgramSettingsUi.showSingleChoiceDialog(context, "Целевой язык", labels, current) { which ->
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
            .setTitle("Не переводить")
            .setView(scroll)
            .setPositiveButton("Сохранить") { _, _ ->
                BalgramConfig.setTranslateDoNotTranslate(currentSet)
                rebuildUi(context)
            }
            .setNegativeButton("Отмена", null)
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
            .setTitle("Папка сохранения")
            .setView(wrap)
            .setPositiveButton("Сохранить") { _, _ ->
                BalgramConfig.setSaveFolderName(input.text.toString())
                rebuildUi(context)
                Toast.makeText(context, "Папка: ${BalgramConfig.getSaveFolderName()}", Toast.LENGTH_SHORT).show()
            }
            .setNeutralButton("Сбросить") { _, _ ->
                BalgramConfig.setSaveFolderName(BalgramConfig.DEFAULT_SAVE_FOLDER_NAME)
                rebuildUi(context)
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun showDefaultProfileTabDialog(context: Context) {
        val tabs = ProfileTab.values()
        val labels = tabs.map { it.title }.toTypedArray()
        val current = tabs.indexOf(BalgramConfig.getDefaultProfileTab()).coerceAtLeast(0)
        BalgramSettingsUi.showSingleChoiceDialog(context, "Вкладка по умолчанию", labels, current) { which ->
            BalgramConfig.setDefaultProfileTab(tabs[which])
            rebuildUi(context)
        }
    }

    private fun showIdDcModeDialog(context: Context) {
        val labels = arrayOf("Выкл.", "Telegram API", "Bot API")
        val current = BalgramConfig.getShowIdAndDcMode()
        BalgramSettingsUi.showSingleChoiceDialog(context, "Показывать ID и DC", labels, current) { which ->
            BalgramConfig.setShowIdAndDcMode(which)
            rebuildUi(context)
        }
    }
}
