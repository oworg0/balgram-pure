package com.balgram.pure.ui

import android.content.Context
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.ui.common.BalgramSettingsUi
import com.balgram.pure.ui.theme.ClassicDrawerHelper
import com.balgram.pure.ui.theme.PureGraphicsHelper
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.BaseFragment

/**
 * "Элементы интерфейса" settings screen.
 * Controls visibility and quick additions across:
 * 1. Навигация (док-панель, боковое меню Old Classic, меню ⋮ списка чатов)
 * 2. Список чатов (скрытие элементов)
 * 3. Чаты и профили
 * 4. Встроенный AI Telegram (скрытие)
 * 5. Элементы Telegram Premium (скрытие)
 * 6. Настройки Telegram (скрытие разделов и пунктов)
 */
class InterfaceElementsSettingsActivity : BaseFragment() {

    private var rootScroll: ScrollView? = null
    private var contentLayout: LinearLayout? = null

    private var dockExpanded = false
    private var drawerExpanded = false
    private var menuExpanded = false
    private var aiExpanded = false
    private var premiumExpanded = false
    private var settingsExpanded = false

    private var savedAiMask: BooleanArray? = null
    private var savedPremiumMask: BooleanArray? = null
    private var savedSettingsMask: BooleanArray? = null

    override fun onResume() {
        super.onResume()
        parentActivity?.let { rebuildUi(it) }
    }

    override fun createView(context: Context): View {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back)
        actionBar.setAllowOverlayTitle(true)
        actionBar.setTitle("Элементы интерфейса")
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

    private fun countDockActive(): Int {
        var c = 0
        if (BalgramConfig.isDockShowContacts()) c++
        if (BalgramConfig.isDockShowSettings()) c++
        if (BalgramConfig.isDockShowProfile()) c++
        if (BalgramConfig.isDockIconOnly()) c++
        if (BalgramConfig.isDockCompact()) c++
        return c
    }

    private fun countDrawerActive(): Int {
        var c = 0
        if (BalgramConfig.isDrawerShowProfile()) c++
        if (BalgramConfig.isDrawerShowNewGroup()) c++
        if (BalgramConfig.isDrawerShowContacts()) c++
        if (BalgramConfig.isDrawerShowCalls()) c++
        if (BalgramConfig.isDrawerShowSaved()) c++
        if (BalgramConfig.isDrawerShowSettings()) c++
        if (BalgramConfig.isDrawerShowInvite()) c++
        if (BalgramConfig.isDrawerShowFeatures()) c++
        if (BalgramConfig.isDrawerShowBalgram()) c++
        if (BalgramConfig.isDrawerShowThemeToggle()) c++
        if (BalgramConfig.isDrawerShowAccountSwitch()) c++
        return c
    }

    private fun countMenuActive(): Int {
        var c = 0
        if (BalgramConfig.isMenuAddBalgram()) c++
        if (BalgramConfig.isMenuAddThemeToggle()) c++
        if (BalgramConfig.isMenuAddProxyToggle()) c++
        if (BalgramConfig.isMenuAddGhostToggle()) c++
        if (BalgramConfig.isMenuAddSaved()) c++
        if (BalgramConfig.isMenuAddReadAll()) c++
        return c
    }

    private fun currentAiMask(): BooleanArray = booleanArrayOf(
        BalgramConfig.isHideAiEditor(),
        BalgramConfig.isHideAiSummary(),
        BalgramConfig.isHideAiIvSummary()
    )

    private fun applyAiMask(mask: BooleanArray) {
        BalgramConfig.setHideAiEditor(mask[0])
        BalgramConfig.setHideAiSummary(mask[1])
        BalgramConfig.setHideAiIvSummary(mask[2])
    }

    private fun currentPremiumMask(): BooleanArray = booleanArrayOf(
        BalgramConfig.isHideEmojiStatus(),
        BalgramConfig.isHideAnimatedAvatars(),
        BalgramConfig.isHideStarReactions(),
        BalgramConfig.isHideStickerEffects(),
        BalgramConfig.isHideBoostCounter()
    )

    private fun applyPremiumMask(mask: BooleanArray) {
        BalgramConfig.setHideEmojiStatus(mask[0])
        BalgramConfig.setHideAnimatedAvatars(mask[1])
        BalgramConfig.setHideStarReactions(mask[2])
        BalgramConfig.setHideStickerEffects(mask[3])
        BalgramConfig.setHideBoostCounter(mask[4])
    }

    private fun currentSettingsMask(): BooleanArray = booleanArrayOf(
        BalgramConfig.isHideSettingsPremium(),
        BalgramConfig.isHideSettingsStarsWallet(),
        BalgramConfig.isHideSettingsBusiness(),
        BalgramConfig.isHideSettingsGift(),
        BalgramConfig.isHideSettingsPower(),
        BalgramConfig.isHideSettingsAskQuestion(),
        BalgramConfig.isHideSettingsFaq(),
        BalgramConfig.isHideSettingsPrivacyPolicy(),
        BalgramConfig.isHideSettingsFeatures()
    )

    private fun applySettingsMask(mask: BooleanArray) {
        BalgramConfig.setHideSettingsPremium(mask[0])
        BalgramConfig.setHideSettingsStarsWallet(mask[1])
        BalgramConfig.setHideSettingsBusiness(mask[2])
        BalgramConfig.setHideSettingsGift(mask[3])
        BalgramConfig.setHideSettingsPower(mask[4])
        BalgramConfig.setHideSettingsAskQuestion(mask[5])
        BalgramConfig.setHideSettingsFaq(mask[6])
        BalgramConfig.setHideSettingsPrivacyPolicy(mask[7])
        BalgramConfig.setHideSettingsFeatures(mask[8])
    }

    private fun idDcLabel(mode: Int): String = when (mode) {
        BalgramConfig.ID_DC_TELEGRAM_API -> "Telegram API"
        BalgramConfig.ID_DC_BOT_API -> "Bot API"
        else -> "Выкл."
    }

    private fun rebuildUi(context: Context) {
        val container = contentLayout ?: return
        container.removeAllViews()
        BalgramSettingsUi.refreshScaffold(rootScroll, actionBar)

        val accent = BalgramSettingsUi.accentColor()

        // 1. Навигация
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Навигация", topDp = 10f))
        val navCard = BalgramSettingsUi.createCard(context)

        var dockCounterRef: TextView? = null
        val (dockRow, dockCounterTv) = BalgramSettingsUi.createCollapsibleRow(
            context = context,
            title = "Нижняя док-панель",
            counterText = "${countDockActive()}/5",
            subtitle = "Вкладка «Чаты» всегда активна",
            expandedInitial = dockExpanded,
            showDivider = true,
            onToggle = { dockExpanded = it }
        ) { body ->
            val items = listOf(
                Triple("Контакты", BalgramConfig.isDockShowContacts()) { v: Boolean -> BalgramConfig.setDockShowContacts(v) },
                Triple("Настройки", BalgramConfig.isDockShowSettings()) { v: Boolean -> BalgramConfig.setDockShowSettings(v) },
                Triple("Профиль", BalgramConfig.isDockShowProfile()) { v: Boolean -> BalgramConfig.setDockShowProfile(v) },
                Triple("Только иконки (без подписей)", BalgramConfig.isDockIconOnly()) { v: Boolean -> BalgramConfig.setDockIconOnly(v) },
                Triple("Компактная док-панель", BalgramConfig.isDockCompact()) { v: Boolean -> BalgramConfig.setDockCompact(v) }
            )
            items.forEachIndexed { idx, (label, checked, setter) ->
                body.addView(
                    BalgramSettingsUi.createSwitchRow(
                        context = context,
                        title = label,
                        checked = checked,
                        showDivider = idx < items.lastIndex
                    ) { on ->
                        setter(on)
                        dockCounterRef?.text = "${countDockActive()}/5"
                        PureGraphicsHelper.notifyUiReload(false)
                    }
                )
            }
        }
        dockCounterRef = dockCounterTv
        navCard.addView(dockRow)

        var drawerCounterRef: TextView? = null
        val (drawerRow, drawerCounterTv) = BalgramSettingsUi.createCollapsibleRow(
            context = context,
            title = "Боковое меню (Old Classic)",
            counterText = "${countDrawerActive()}/11",
            expandedInitial = drawerExpanded,
            showDivider = true,
            onToggle = { drawerExpanded = it }
        ) { body ->
            val items = listOf(
                Triple("Мой профиль", BalgramConfig.isDrawerShowProfile()) { v: Boolean -> BalgramConfig.setDrawerShowProfile(v) },
                Triple("Новая группа", BalgramConfig.isDrawerShowNewGroup()) { v: Boolean -> BalgramConfig.setDrawerShowNewGroup(v) },
                Triple("Контакты", BalgramConfig.isDrawerShowContacts()) { v: Boolean -> BalgramConfig.setDrawerShowContacts(v) },
                Triple("Звонки", BalgramConfig.isDrawerShowCalls()) { v: Boolean -> BalgramConfig.setDrawerShowCalls(v) },
                Triple("Избранное", BalgramConfig.isDrawerShowSaved()) { v: Boolean -> BalgramConfig.setDrawerShowSaved(v) },
                Triple("Настройки", BalgramConfig.isDrawerShowSettings()) { v: Boolean -> BalgramConfig.setDrawerShowSettings(v) },
                Triple("Пригласить друзей", BalgramConfig.isDrawerShowInvite()) { v: Boolean -> BalgramConfig.setDrawerShowInvite(v) },
                Triple("Возможности Telegram", BalgramConfig.isDrawerShowFeatures()) { v: Boolean -> BalgramConfig.setDrawerShowFeatures(v) },
                Triple("balGram Pure", BalgramConfig.isDrawerShowBalgram()) { v: Boolean -> BalgramConfig.setDrawerShowBalgram(v) },
                Triple("Переключатель темы", BalgramConfig.isDrawerShowThemeToggle()) { v: Boolean -> BalgramConfig.setDrawerShowThemeToggle(v) },
                Triple("Смена аккаунта", BalgramConfig.isDrawerShowAccountSwitch()) { v: Boolean -> BalgramConfig.setDrawerShowAccountSwitch(v) }
            )
            items.forEachIndexed { idx, (label, checked, setter) ->
                body.addView(
                    BalgramSettingsUi.createSwitchRow(
                        context = context,
                        title = label,
                        checked = checked,
                        showDivider = idx < items.lastIndex
                    ) { on ->
                        setter(on)
                        drawerCounterRef?.text = "${countDrawerActive()}/11"
                        ClassicDrawerHelper.refreshDrawer()
                    }
                )
            }
        }
        drawerCounterRef = drawerCounterTv
        navCard.addView(drawerRow)

        var menuCounterRef: TextView? = null
        val (menuRow, menuCounterTv) = BalgramSettingsUi.createCollapsibleRow(
            context = context,
            title = "Меню ⋮ списка чатов",
            counterText = "${countMenuActive()}/6",
            expandedInitial = menuExpanded,
            showDivider = false,
            onToggle = { menuExpanded = it }
        ) { body ->
            val items = listOf(
                Triple("Настройки balGram Pure", BalgramConfig.isMenuAddBalgram()) { v: Boolean -> BalgramConfig.setMenuAddBalgram(v) },
                Triple("Переключить тему", BalgramConfig.isMenuAddThemeToggle()) { v: Boolean -> BalgramConfig.setMenuAddThemeToggle(v) },
                Triple("Переключить обход блокировок", BalgramConfig.isMenuAddProxyToggle()) { v: Boolean -> BalgramConfig.setMenuAddProxyToggle(v) },
                Triple("Режим призрака", BalgramConfig.isMenuAddGhostToggle()) { v: Boolean -> BalgramConfig.setMenuAddGhostToggle(v) },
                Triple("Избранное", BalgramConfig.isMenuAddSaved()) { v: Boolean -> BalgramConfig.setMenuAddSaved(v) },
                Triple("Прочитать все чаты", BalgramConfig.isMenuAddReadAll()) { v: Boolean -> BalgramConfig.setMenuAddReadAll(v) }
            )
            items.forEachIndexed { idx, (label, checked, setter) ->
                body.addView(
                    BalgramSettingsUi.createSwitchRow(
                        context = context,
                        title = label,
                        checked = checked,
                        showDivider = idx < items.lastIndex
                    ) { on ->
                        setter(on)
                        menuCounterRef?.text = "${countMenuActive()}/6"
                    }
                )
            }
        }
        menuCounterRef = menuCounterTv
        navCard.addView(menuRow)
        BalgramSettingsUi.addCardWithEdges(container, navCard)

        // 2. Список чатов (скрытие элементов)
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Список чатов"))
        val listHideCard = BalgramSettingsUi.createCard(context)
        listHideCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Скрыть истории (Stories)",
                checked = BalgramConfig.isHideStoriesPanel(),
                showDivider = true
            ) {
                BalgramConfig.setHideStoriesPanel(it)
                PureGraphicsHelper.notifyUiReload(false)
            }
        )
        listHideCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Скрыть строку поиска",
                subtitle = "Оставляет иконку лупы в шапке",
                checked = BalgramConfig.isHideSearchBar(),
                showDivider = true
            ) {
                BalgramConfig.setHideSearchBar(it)
                PureGraphicsHelper.notifyUiReload(false)
            }
        )
        listHideCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Скрыть кнопку нового чата (FAB)",
                checked = BalgramConfig.isHideFabButton(),
                showDivider = true
            ) {
                BalgramConfig.setHideFabButton(it)
                PureGraphicsHelper.notifyUiReload(false)
            }
        )
        listHideCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Скрыть кнопку камеры",
                checked = BalgramConfig.isHideMainCameraButton(),
                showDivider = true
            ) {
                BalgramConfig.setHideMainCameraButton(it)
                PureGraphicsHelper.notifyUiReload(false)
            }
        )
        listHideCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Скрыть вкладку «Все чаты»",
                subtitle = "При наличии папок",
                checked = BalgramConfig.isHideAllChatsTab(),
                showDivider = true
            ) {
                BalgramConfig.setHideAllChatsTab(it)
                PureGraphicsHelper.notifyUiReload(false)
            }
        )
        listHideCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Скрыть архив из списка чатов",
                checked = BalgramConfig.isHideArchive(),
                showDivider = false
            ) {
                BalgramConfig.setHideArchive(it)
                PureGraphicsHelper.notifyUiReload(false)
            }
        )
        BalgramSettingsUi.addCardWithEdges(container, listHideCard)

        // 3. Чаты и профили
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Чаты и профили"))
        val chatsCard = BalgramSettingsUi.createCard(context)
        chatsCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Скрыть приветственный стикер",
                subtitle = "В новых диалогах",
                checked = BalgramConfig.isHideGreetingSticker(),
                showDivider = true
            ) {
                BalgramConfig.setHideGreetingSticker(it)
                PureGraphicsHelper.notifyUiReload(false)
            }
        )
        chatsCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Скрыть стикеры в пустых группах",
                checked = BalgramConfig.isHideEmptyGroupStickers(),
                showDivider = true
            ) {
                BalgramConfig.setHideEmptyGroupStickers(it)
                PureGraphicsHelper.notifyUiReload(false)
            }
        )
        chatsCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Скрыть кнопки звонков",
                subtitle = "В шапке чата и профилях",
                checked = BalgramConfig.isHideChatCallButton(),
                showDivider = true
            ) {
                BalgramConfig.setHideChatCallButton(it)
                PureGraphicsHelper.notifyUiReload(false)
            }
        )
        chatsCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Скрыть кнопки подарков",
                subtitle = "В поле ввода и профилях",
                checked = BalgramConfig.isHideGiftButton(),
                showDivider = true
            ) {
                BalgramConfig.setHideGiftButton(it)
                PureGraphicsHelper.notifyUiReload(false)
            }
        )
        chatsCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Скрыть похожие каналы",
                checked = BalgramConfig.isHideSimilarChannels(),
                showDivider = true
            ) {
                BalgramConfig.setHideSimilarChannels(it)
                PureGraphicsHelper.notifyUiReload(false)
            }
        )
        chatsCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Кнопка «К первому сообщению»",
                subtitle = "В меню чата",
                checked = BalgramConfig.isAddScrollToFirstButton(),
                showDivider = true
            ) {
                BalgramConfig.setAddScrollToFirstButton(it)
                PureGraphicsHelper.notifyUiReload(false)
            }
        )

        val idDcMode = BalgramConfig.getShowIdAndDcMode()
        val idDcOn = idDcMode != BalgramConfig.ID_DC_OFF
        lateinit var idDcExtras: LinearLayout
        chatsCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Показывать ID и DC в профиле",
                checked = idDcOn,
                showDivider = true
            ) { on ->
                BalgramConfig.setShowIdAndDcMode(
                    if (on) BalgramConfig.ID_DC_TELEGRAM_API else BalgramConfig.ID_DC_OFF
                )
                BalgramSettingsUi.setSectionEnabled(idDcExtras, on)
                PureGraphicsHelper.notifyUiReload(false)
            }
        )
        idDcExtras = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        idDcExtras.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Формат ID и DC",
                value = idDcLabel(idDcMode),
                valueColor = accent,
                showDivider = true
            ) {
                val labels = arrayOf("Telegram API", "Bot API")
                val cur = if (BalgramConfig.getShowIdAndDcMode() == BalgramConfig.ID_DC_BOT_API) 1 else 0
                BalgramSettingsUi.showSingleChoiceDialog(context, "Формат ID и DC", labels, cur) { which ->
                    BalgramConfig.setShowIdAndDcMode(
                        if (which == 1) BalgramConfig.ID_DC_BOT_API else BalgramConfig.ID_DC_TELEGRAM_API
                    )
                    rebuildUi(context)
                }
            }
        )
        idDcExtras.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = "Быстрое копирование ID",
                subtitle = "Копировать только ID нажатием по строке",
                checked = BalgramConfig.isFastCopyIdInProfile(),
                showDivider = false
            ) {
                BalgramConfig.setFastCopyIdInProfile(it)
            }
        )
        BalgramSettingsUi.setSectionEnabled(idDcExtras, idDcOn)
        chatsCard.addView(idDcExtras)
        BalgramSettingsUi.addCardWithEdges(container, chatsCard)

        // 4. Встроенный AI Telegram (скрытие)
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Встроенный AI Telegram"))
        val aiCard = BalgramSettingsUi.createCard(context)
        val aiMask = currentAiMask()
        var aiRowRef: BalgramSettingsUi.ExpandableSwitchRow? = null
        val aiRow = BalgramSettingsUi.createExpandableSwitchRow(
            context = context,
            title = "Скрыть AI Telegram",
            counterText = "${aiMask.count { it }}/3",
            checked = aiMask.any { it },
            expandedInitial = aiExpanded,
            showDivider = false,
            onExpandedChanged = { aiExpanded = it },
            onCheckedChanged = { on ->
                if (!on) {
                    val prev = currentAiMask()
                    if (prev.any { it }) savedAiMask = prev
                    applyAiMask(BooleanArray(3) { false })
                } else {
                    val restore = savedAiMask?.takeIf { it.any { b -> b } } ?: BooleanArray(3) { true }
                    applyAiMask(restore)
                }
                PureGraphicsHelper.notifyUiReload(false)
                rebuildUi(context)
            }
        ) { body ->
            val items = listOf(
                Triple("AI-редактор текста", "В поле ввода и контекстном меню") { v: Boolean -> BalgramConfig.setHideAiEditor(v) },
                Triple("Саммари сообщений", "Кнопка краткого пересказа Telegram") { v: Boolean -> BalgramConfig.setHideAiSummary(v) },
                Triple("Саммари в Instant View", null) { v: Boolean -> BalgramConfig.setHideAiIvSummary(v) }
            )
            val states = currentAiMask()
            items.forEachIndexed { idx, (label, sub, setter) ->
                body.addView(
                    BalgramSettingsUi.createSwitchRow(
                        context = context,
                        title = label,
                        subtitle = sub,
                        checked = states[idx],
                        showDivider = idx < items.lastIndex
                    ) { on ->
                        setter(on)
                        val c = currentAiMask().count { it }
                        aiRowRef?.updateCounter("$c/3")
                        if (c == 0) aiRowRef?.setChecked(false, animate = true, notify = false)
                        PureGraphicsHelper.notifyUiReload(false)
                    }
                )
            }
        }
        aiRowRef = aiRow
        aiCard.addView(aiRow.root)
        BalgramSettingsUi.addCardWithEdges(container, aiCard)

        // 5. Элементы Telegram Premium (скрытие)
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Элементы Telegram Premium"))
        val premiumCard = BalgramSettingsUi.createCard(context)
        val premMask = currentPremiumMask()
        var premRowRef: BalgramSettingsUi.ExpandableSwitchRow? = null
        val premRow = BalgramSettingsUi.createExpandableSwitchRow(
            context = context,
            title = "Скрыть элементы Premium",
            counterText = "${premMask.count { it }}/5",
            checked = premMask.any { it },
            expandedInitial = premiumExpanded,
            showDivider = false,
            onExpandedChanged = { premiumExpanded = it },
            onCheckedChanged = { on ->
                if (!on) {
                    val prev = currentPremiumMask()
                    if (prev.any { it }) savedPremiumMask = prev
                    applyPremiumMask(BooleanArray(5) { false })
                } else {
                    val restore = savedPremiumMask?.takeIf { it.any { b -> b } } ?: BooleanArray(5) { true }
                    applyPremiumMask(restore)
                }
                PureGraphicsHelper.notifyUiReload(false)
                rebuildUi(context)
            }
        ) { body ->
            val items = listOf(
                Triple("Эмодзи-статусы", "Возле имён в списке, шапке и профиле") { v: Boolean -> BalgramConfig.setHideEmojiStatus(v) },
                Triple("Анимированные аватары", "Показывать статичный кадр") { v: Boolean -> BalgramConfig.setHideAnimatedAvatars(v) },
                Triple("Звёзды в реакциях", "Скрывать платные звёздные реакции") { v: Boolean -> BalgramConfig.setHideStarReactions(v) },
                Triple("Эффекты стикеров", "Без полноэкранных эффектов") { v: Boolean -> BalgramConfig.setHideStickerEffects(v) },
                Triple("Счётчик голосов (бустов)", null) { v: Boolean -> BalgramConfig.setHideBoostCounter(v) }
            )
            val states = currentPremiumMask()
            items.forEachIndexed { idx, (label, sub, setter) ->
                body.addView(
                    BalgramSettingsUi.createSwitchRow(
                        context = context,
                        title = label,
                        subtitle = sub,
                        checked = states[idx],
                        showDivider = idx < items.lastIndex
                    ) { on ->
                        setter(on)
                        val c = currentPremiumMask().count { it }
                        premRowRef?.updateCounter("$c/5")
                        if (c == 0) premRowRef?.setChecked(false, animate = true, notify = false)
                        PureGraphicsHelper.notifyUiReload(false)
                    }
                )
            }
        }
        premRowRef = premRow
        premiumCard.addView(premRow.root)
        BalgramSettingsUi.addCardWithEdges(container, premiumCard)

        // 6. Настройки Telegram (скрытие разделов и пунктов)
        container.addView(BalgramSettingsUi.createSectionHeader(context, "Настройки Telegram"))
        val settingsCard = BalgramSettingsUi.createCard(context)
        val setMask = currentSettingsMask()
        var setRowRef: BalgramSettingsUi.ExpandableSwitchRow? = null
        val setRow = BalgramSettingsUi.createExpandableSwitchRow(
            context = context,
            title = "Скрыть пункты настроек",
            counterText = "${setMask.count { it }}/9",
            checked = setMask.any { it },
            expandedInitial = settingsExpanded,
            showDivider = false,
            onExpandedChanged = { settingsExpanded = it },
            onCheckedChanged = { on ->
                if (!on) {
                    val prev = currentSettingsMask()
                    if (prev.any { it }) savedSettingsMask = prev
                    applySettingsMask(BooleanArray(9) { false })
                } else {
                    val restore = savedSettingsMask?.takeIf { it.any { b -> b } } ?: BooleanArray(9) { true }
                    applySettingsMask(restore)
                }
                PureGraphicsHelper.notifyUiReload(false)
                rebuildUi(context)
            }
        ) { body ->
            val items = listOf(
                Pair("Telegram Premium") { v: Boolean -> BalgramConfig.setHideSettingsPremium(v) },
                Pair("Telegram Stars / Кошелёк") { v: Boolean -> BalgramConfig.setHideSettingsStarsWallet(v) },
                Pair("Telegram для бизнеса") { v: Boolean -> BalgramConfig.setHideSettingsBusiness(v) },
                Pair("Отправить подарок") { v: Boolean -> BalgramConfig.setHideSettingsGift(v) },
                Pair("Энергосбережение") { v: Boolean -> BalgramConfig.setHideSettingsPower(v) },
                Pair("Задать вопрос") { v: Boolean -> BalgramConfig.setHideSettingsAskQuestion(v) },
                Pair("Вопросы о Telegram") { v: Boolean -> BalgramConfig.setHideSettingsFaq(v) },
                Pair("Политика конфиденциальности") { v: Boolean -> BalgramConfig.setHideSettingsPrivacyPolicy(v) },
                Pair("Возможности Telegram") { v: Boolean -> BalgramConfig.setHideSettingsFeatures(v) }
            )
            val states = currentSettingsMask()
            items.forEachIndexed { idx, (label, setter) ->
                body.addView(
                    BalgramSettingsUi.createSwitchRow(
                        context = context,
                        title = label,
                        checked = states[idx],
                        showDivider = idx < items.lastIndex
                    ) { on ->
                        setter(on)
                        val c = currentSettingsMask().count { it }
                        setRowRef?.updateCounter("$c/9")
                        if (c == 0) setRowRef?.setChecked(false, animate = true, notify = false)
                        PureGraphicsHelper.notifyUiReload(false)
                    }
                )
            }
        }
        setRowRef = setRow
        settingsCard.addView(setRow.root)
        BalgramSettingsUi.addCardWithEdges(container, settingsCard)
    }
}
