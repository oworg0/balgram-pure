package com.balgram.pure.ui

import android.content.Context
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.pillstack.PillStackManager
import com.balgram.pure.pillstack.PillStackSettingsActivity
import com.balgram.pure.ui.common.BalgramSettingsUi
import com.balgram.pure.ui.theme.ClassicDrawerHelper
import com.balgram.pure.ui.theme.PureGraphicsHelper
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.ActionBar
import org.telegram.ui.ActionBar.BaseFragment

/**
 * "Interface elements" settings screen (bilingual RU/EN).
 * Controls visibility and quick additions across navigation, chat list,
 * chats/profiles, Telegram AI, Telegram Premium, Telegram settings,
 * and Telegram sub-settings screens (Chat Settings, Language, Privacy, Data & Storage).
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
        actionBar.setTitle(BalgramLocale.tr("Элементы интерфейса", "Interface elements"))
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
        else -> BalgramLocale.tr("Выкл.", "Off")
    }

    private fun rebuildUi(context: Context) {
        val container = contentLayout ?: return
        container.removeAllViews()
        BalgramSettingsUi.refreshScaffold(rootScroll, actionBar)
        actionBar.setTitle(BalgramLocale.tr("Элементы интерфейса", "Interface elements"))

        val accent = BalgramSettingsUi.accentColor()

        // 0. Pill Stack quick link
        val pillCard = BalgramSettingsUi.createCard(context)
        val pillCount = PillStackManager.getActiveWidgets().size
        val pillStatus = if (PillStackManager.isEnabled()) {
            BalgramLocale.tr("Вкл. · $pillCount видж.", "On · $pillCount active")
        } else {
            BalgramLocale.tr("Выкл.", "Off")
        }
        pillCard.addView(
            BalgramSettingsUi.createNavRow(
                context = context,
                title = "Pill Stack",
                subtitle = BalgramLocale.tr(
                    "Интерактивные виджеты в строке поиска",
                    "Interactive widgets inside the search bar"
                ),
                value = pillStatus,
                valueColor = accent,
                showDivider = false
            ) { presentFragment(PillStackSettingsActivity()) }
        )
        BalgramSettingsUi.addCardWithEdges(container, pillCard, topDp = 10f)

        // 1. Navigation
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Навигация", "Navigation")))
        val navCard = BalgramSettingsUi.createCard(context)

        var dockCounterRef: TextView? = null
        val (dockRow, dockCounterTv) = BalgramSettingsUi.createCollapsibleRow(
            context = context,
            title = BalgramLocale.tr("Нижняя док-панель", "Bottom dock bar"),
            counterText = "${countDockActive()}/5",
            subtitle = BalgramLocale.tr("Вкладка «Чаты» всегда активна", "Chats tab is always visible"),
            expandedInitial = dockExpanded,
            showDivider = true,
            onToggle = { dockExpanded = it }
        ) { body ->
            val items = listOf(
                Triple(BalgramLocale.tr("Контакты", "Contacts"), BalgramConfig.isDockShowContacts()) { v: Boolean -> BalgramConfig.setDockShowContacts(v) },
                Triple(BalgramLocale.tr("Настройки", "Settings"), BalgramConfig.isDockShowSettings()) { v: Boolean -> BalgramConfig.setDockShowSettings(v) },
                Triple(BalgramLocale.tr("Профиль", "Profile"), BalgramConfig.isDockShowProfile()) { v: Boolean -> BalgramConfig.setDockShowProfile(v) },
                Triple(BalgramLocale.tr("Только иконки (без подписей)", "Icons only (no labels)"), BalgramConfig.isDockIconOnly()) { v: Boolean -> BalgramConfig.setDockIconOnly(v) },
                Triple(BalgramLocale.tr("Компактная док-панель", "Compact dock bar"), BalgramConfig.isDockCompact()) { v: Boolean -> BalgramConfig.setDockCompact(v) }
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
            title = BalgramLocale.tr("Боковое меню (Old Classic)", "Side drawer (Old Classic)"),
            counterText = "${countDrawerActive()}/11",
            expandedInitial = drawerExpanded,
            showDivider = true,
            onToggle = { drawerExpanded = it }
        ) { body ->
            val items = listOf(
                Triple(BalgramLocale.tr("Мой профиль", "My Profile"), BalgramConfig.isDrawerShowProfile()) { v: Boolean -> BalgramConfig.setDrawerShowProfile(v) },
                Triple(BalgramLocale.tr("Новая группа", "New Group"), BalgramConfig.isDrawerShowNewGroup()) { v: Boolean -> BalgramConfig.setDrawerShowNewGroup(v) },
                Triple(BalgramLocale.tr("Контакты", "Contacts"), BalgramConfig.isDrawerShowContacts()) { v: Boolean -> BalgramConfig.setDrawerShowContacts(v) },
                Triple(BalgramLocale.tr("Звонки", "Calls"), BalgramConfig.isDrawerShowCalls()) { v: Boolean -> BalgramConfig.setDrawerShowCalls(v) },
                Triple(BalgramLocale.tr("Избранное", "Saved Messages"), BalgramConfig.isDrawerShowSaved()) { v: Boolean -> BalgramConfig.setDrawerShowSaved(v) },
                Triple(BalgramLocale.tr("Настройки", "Settings"), BalgramConfig.isDrawerShowSettings()) { v: Boolean -> BalgramConfig.setDrawerShowSettings(v) },
                Triple(BalgramLocale.tr("Пригласить друзей", "Invite Friends"), BalgramConfig.isDrawerShowInvite()) { v: Boolean -> BalgramConfig.setDrawerShowInvite(v) },
                Triple(BalgramLocale.tr("Возможности Telegram", "Telegram Features"), BalgramConfig.isDrawerShowFeatures()) { v: Boolean -> BalgramConfig.setDrawerShowFeatures(v) },
                Triple("balGram Pure", BalgramConfig.isDrawerShowBalgram()) { v: Boolean -> BalgramConfig.setDrawerShowBalgram(v) },
                Triple(BalgramLocale.tr("Переключатель темы", "Theme toggle"), BalgramConfig.isDrawerShowThemeToggle()) { v: Boolean -> BalgramConfig.setDrawerShowThemeToggle(v) },
                Triple(BalgramLocale.tr("Смена аккаунта", "Account switcher"), BalgramConfig.isDrawerShowAccountSwitch()) { v: Boolean -> BalgramConfig.setDrawerShowAccountSwitch(v) }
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
            title = BalgramLocale.tr("Меню ⋮ списка чатов", "Chat list ⋮ menu"),
            counterText = "${countMenuActive()}/6",
            expandedInitial = menuExpanded,
            showDivider = false,
            onToggle = { menuExpanded = it }
        ) { body ->
            val items = listOf(
                Triple(BalgramLocale.tr("Настройки balGram Pure", "balGram Pure settings"), BalgramConfig.isMenuAddBalgram()) { v: Boolean -> BalgramConfig.setMenuAddBalgram(v) },
                Triple(BalgramLocale.tr("Переключить тему", "Toggle theme"), BalgramConfig.isMenuAddThemeToggle()) { v: Boolean -> BalgramConfig.setMenuAddThemeToggle(v) },
                Triple(BalgramLocale.tr("Переключить обход блокировок", "Toggle proxy bypass"), BalgramConfig.isMenuAddProxyToggle()) { v: Boolean -> BalgramConfig.setMenuAddProxyToggle(v) },
                Triple(BalgramLocale.tr("Режим призрака", "Ghost mode"), BalgramConfig.isMenuAddGhostToggle()) { v: Boolean -> BalgramConfig.setMenuAddGhostToggle(v) },
                Triple(BalgramLocale.tr("Избранное", "Saved Messages"), BalgramConfig.isMenuAddSaved()) { v: Boolean -> BalgramConfig.setMenuAddSaved(v) },
                Triple(BalgramLocale.tr("Прочитать все чаты", "Mark all as read"), BalgramConfig.isMenuAddReadAll()) { v: Boolean -> BalgramConfig.setMenuAddReadAll(v) }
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

        // 2. Chat list (hide elements)
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Список чатов", "Chat list")))
        val listHideCard = BalgramSettingsUi.createCard(context)
        listHideCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Скрыть истории (Stories)", "Hide Stories"),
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
                title = BalgramLocale.tr("Скрыть строку поиска", "Hide search bar"),
                subtitle = BalgramLocale.tr(
                    "Оставляет иконку лупы в шапке (скрывает Pill Stack)",
                    "Keeps search icon in the header (hides Pill Stack)"
                ),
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
                title = BalgramLocale.tr("Скрыть кнопку нового чата (FAB)", "Hide new chat button (FAB)"),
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
                title = BalgramLocale.tr("Скрыть кнопку камеры", "Hide camera button"),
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
                title = BalgramLocale.tr("Скрыть вкладку «Все чаты»", "Hide “All Chats” tab"),
                subtitle = BalgramLocale.tr("При наличии папок", "When folders are present"),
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
                title = BalgramLocale.tr("Скрыть архив из списка чатов", "Hide archive from chat list"),
                checked = BalgramConfig.isHideArchive(),
                showDivider = false
            ) {
                BalgramConfig.setHideArchive(it)
                PureGraphicsHelper.notifyUiReload(false)
            }
        )
        BalgramSettingsUi.addCardWithEdges(container, listHideCard)

        // 3. Chats & profiles
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Чаты и профили", "Chats & profiles")))
        val chatsCard = BalgramSettingsUi.createCard(context)
        chatsCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Скрыть приветственный стикер", "Hide greeting sticker"),
                subtitle = BalgramLocale.tr("В новых диалогах", "In new dialogs"),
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
                title = BalgramLocale.tr("Скрыть стикеры в пустых группах", "Hide empty group stickers"),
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
                title = BalgramLocale.tr("Скрыть кнопки звонков", "Hide call buttons"),
                subtitle = BalgramLocale.tr("В шапке чата и профилях", "In chat headers and profiles"),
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
                title = BalgramLocale.tr("Скрыть кнопки подарков", "Hide gift buttons"),
                subtitle = BalgramLocale.tr("В поле ввода и профилях", "In input bar and profiles"),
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
                title = BalgramLocale.tr("Скрыть похожие каналы", "Hide similar channels"),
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
                title = BalgramLocale.tr("Кнопка «К первому сообщению»", "“Go to first message” button"),
                subtitle = BalgramLocale.tr("В меню чата", "In chat menu"),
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
                title = BalgramLocale.tr("Показывать ID и DC в профиле", "Show ID & DC in profile"),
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
                title = BalgramLocale.tr("Формат ID и DC", "ID & DC format"),
                value = idDcLabel(idDcMode),
                valueColor = accent,
                showDivider = true
            ) {
                val labels = arrayOf("Telegram API", "Bot API")
                val cur = if (BalgramConfig.getShowIdAndDcMode() == BalgramConfig.ID_DC_BOT_API) 1 else 0
                BalgramSettingsUi.showSingleChoiceDialog(
                    context,
                    BalgramLocale.tr("Формат ID и DC", "ID & DC format"),
                    labels,
                    cur
                ) { which ->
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
                title = BalgramLocale.tr("Быстрое копирование ID", "Quick copy ID"),
                subtitle = BalgramLocale.tr("Копировать только ID нажатием по строке", "Tap row to copy numeric ID only"),
                checked = BalgramConfig.isFastCopyIdInProfile(),
                showDivider = false
            ) {
                BalgramConfig.setFastCopyIdInProfile(it)
            }
        )
        BalgramSettingsUi.setSectionEnabled(idDcExtras, idDcOn)
        chatsCard.addView(idDcExtras)
        BalgramSettingsUi.addCardWithEdges(container, chatsCard)

        // 4. Built-in Telegram AI (hide)
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Встроенный AI Telegram", "Built-in Telegram AI")))
        val aiCard = BalgramSettingsUi.createCard(context)
        val aiMask = currentAiMask()
        var aiRowRef: BalgramSettingsUi.ExpandableSwitchRow? = null
        val aiRow = BalgramSettingsUi.createExpandableSwitchRow(
            context = context,
            title = BalgramLocale.tr("Скрыть AI Telegram", "Hide Telegram AI"),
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
                Triple(BalgramLocale.tr("AI-редактор текста", "AI text editor"), BalgramLocale.tr("В поле ввода и контекстном меню", "In input bar and context menu")) { v: Boolean -> BalgramConfig.setHideAiEditor(v) },
                Triple(BalgramLocale.tr("Саммари сообщений", "Message summaries"), BalgramLocale.tr("Кнопка краткого пересказа Telegram", "Telegram summary button")) { v: Boolean -> BalgramConfig.setHideAiSummary(v) },
                Triple(BalgramLocale.tr("Саммари в Instant View", "Instant View summaries"), null) { v: Boolean -> BalgramConfig.setHideAiIvSummary(v) }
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

        // 5. Telegram Premium elements (hide)
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Элементы Telegram Premium", "Telegram Premium elements")))
        val premiumCard = BalgramSettingsUi.createCard(context)
        val premMask = currentPremiumMask()
        var premRowRef: BalgramSettingsUi.ExpandableSwitchRow? = null
        val premRow = BalgramSettingsUi.createExpandableSwitchRow(
            context = context,
            title = BalgramLocale.tr("Скрыть элементы Premium", "Hide Premium elements"),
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
                Triple(BalgramLocale.tr("Эмодзи-статусы", "Emoji statuses"), BalgramLocale.tr("Возле имён в списке, шапке и профиле", "Next to names in lists, headers & profiles")) { v: Boolean -> BalgramConfig.setHideEmojiStatus(v) },
                Triple(BalgramLocale.tr("Анимированные аватары", "Animated avatars"), BalgramLocale.tr("Показывать статичный кадр", "Show static frame instead")) { v: Boolean -> BalgramConfig.setHideAnimatedAvatars(v) },
                Triple(BalgramLocale.tr("Звёзды в реакциях", "Star reactions"), BalgramLocale.tr("Скрывать платные звёздные реакции", "Hide paid star reactions")) { v: Boolean -> BalgramConfig.setHideStarReactions(v) },
                Triple(BalgramLocale.tr("Эффекты стикеров", "Sticker effects"), BalgramLocale.tr("Без полноэкранных эффектов", "Disable fullscreen effects")) { v: Boolean -> BalgramConfig.setHideStickerEffects(v) },
                Triple(BalgramLocale.tr("Счётчик голосов (бустов)", "Boost counter"), null) { v: Boolean -> BalgramConfig.setHideBoostCounter(v) }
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

        // 6. Telegram Settings (hide top-level rows)
        container.addView(BalgramSettingsUi.createSectionHeader(context, BalgramLocale.tr("Настройки Telegram", "Telegram settings")))
        val settingsCard = BalgramSettingsUi.createCard(context)
        val setMask = currentSettingsMask()
        var setRowRef: BalgramSettingsUi.ExpandableSwitchRow? = null
        val setRow = BalgramSettingsUi.createExpandableSwitchRow(
            context = context,
            title = BalgramLocale.tr("Скрыть пункты настроек", "Hide settings items"),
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
                Pair(BalgramLocale.tr("Telegram Stars / Кошелёк", "Telegram Stars / Wallet")) { v: Boolean -> BalgramConfig.setHideSettingsStarsWallet(v) },
                Pair(BalgramLocale.tr("Telegram для бизнеса", "Telegram Business")) { v: Boolean -> BalgramConfig.setHideSettingsBusiness(v) },
                Pair(BalgramLocale.tr("Отправить подарок", "Send a Gift")) { v: Boolean -> BalgramConfig.setHideSettingsGift(v) },
                Pair(BalgramLocale.tr("Энергосбережение", "Power Saving")) { v: Boolean -> BalgramConfig.setHideSettingsPower(v) },
                Pair(BalgramLocale.tr("Задать вопрос", "Ask a Question")) { v: Boolean -> BalgramConfig.setHideSettingsAskQuestion(v) },
                Pair(BalgramLocale.tr("Вопросы о Telegram", "Telegram FAQ")) { v: Boolean -> BalgramConfig.setHideSettingsFaq(v) },
                Pair(BalgramLocale.tr("Политика конфиденциальности", "Privacy Policy")) { v: Boolean -> BalgramConfig.setHideSettingsPrivacyPolicy(v) },
                Pair(BalgramLocale.tr("Возможности Telegram", "Telegram Features")) { v: Boolean -> BalgramConfig.setHideSettingsFeatures(v) }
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

        // 7. Telegram sub-settings (hide inside child screens)
        container.addView(
            BalgramSettingsUi.createSectionHeader(
                context,
                BalgramLocale.tr("Поднастройки Telegram (скрытие)", "Telegram sub-settings (hide)")
            )
        )
        val subCard = BalgramSettingsUi.createCard(context)
        subCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Настройки чатов: баннеры и подсказки", "Chat Settings: banners & hints"),
                subtitle = BalgramLocale.tr(
                    "Скрывает промо-подсказки и информационные строки",
                    "Hides promo hints and info blocks"
                ),
                checked = BalgramConfig.isHideSubThemeBanners(),
                showDivider = true
            ) {
                BalgramConfig.setHideSubThemeBanners(it)
            }
        )
        subCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Настройки чатов: дублирующие секции", "Chat Settings: duplicate sections"),
                subtitle = BalgramLocale.tr(
                    "Скрывает дубли тем, вида списка чатов, иконок и ночной темы",
                    "Hides duplicate themes, chat list view, icons & night mode"
                ),
                checked = BalgramConfig.isHideSubThemeDuplicates(),
                showDivider = true
            ) {
                BalgramConfig.setHideSubThemeDuplicates(it)
            }
        )
        subCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Язык: блок перевода Telegram", "Language: Telegram translate block"),
                subtitle = BalgramLocale.tr(
                    "Если перевод настраивается в balGram Pure",
                    "When translation is configured in balGram Pure"
                ),
                checked = BalgramConfig.isHideSubLangTranslate(),
                showDivider = true
            ) {
                BalgramConfig.setHideSubLangTranslate(it)
            }
        )
        subCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Конфиденциальность: промо и бизнес-пункты", "Privacy: promo & business rows"),
                subtitle = BalgramLocale.tr(
                    "Скрывает подарки, музыку, новые чаты и пункты с Premium-замком",
                    "Hides gifts, music, new chats & Premium-locked rows"
                ),
                checked = BalgramConfig.isHideSubPrivacyPromo(),
                showDivider = true
            ) {
                BalgramConfig.setHideSubPrivacyPromo(it)
            }
        )
        subCard.addView(
            BalgramSettingsUi.createSwitchRow(
                context = context,
                title = BalgramLocale.tr("Данные и память: стоковый «Прокси»", "Data & Storage: stock “Proxy”"),
                subtitle = BalgramLocale.tr(
                    "При использовании встроенного обхода блокировок balGram Pure",
                    "When using balGram Pure's built-in proxy bypass"
                ),
                checked = BalgramConfig.isHideSubDataProxy(),
                showDivider = false
            ) {
                BalgramConfig.setHideSubDataProxy(it)
            }
        )
        BalgramSettingsUi.addCardWithEdges(container, subCard)
    }
}
