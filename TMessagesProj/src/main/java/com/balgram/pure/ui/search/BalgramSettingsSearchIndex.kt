package com.balgram.pure.ui.search

import android.content.Context
import android.widget.Toast
import com.balgram.pure.badges.BalgramBadgeManager
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.pillstack.PillStackSettingsActivity
import com.balgram.pure.relay.BetaAccessHelper
import com.balgram.pure.relay.CloudBackupManager
import com.balgram.pure.ui.AboutBalgramActivity
import com.balgram.pure.ui.AiRolesActivity
import com.balgram.pure.ui.AiServicesListActivity
import com.balgram.pure.ui.AiSettingsActivity
import com.balgram.pure.ui.AnimationsPerformanceActivity
import com.balgram.pure.ui.AppIconsSettingsActivity
import com.balgram.pure.ui.CalcResultsSettingsActivity
import com.balgram.pure.ui.IconPacksSettingsActivity
import com.balgram.pure.ui.AppearanceSettingsActivity
import com.balgram.pure.ui.AyuGramSettingsActivity
import com.balgram.pure.ui.BadgesSettingsActivity
import com.balgram.pure.ui.BalgramPureSettingsActivity
import com.balgram.pure.ui.ChatManagementSettingsActivity
import com.balgram.pure.ui.ChatsMediaSettingsActivity
import com.balgram.pure.ui.ChatsSettingsActivity
import com.balgram.pure.ui.DevAdminUiHelper
import com.balgram.pure.ui.DiagnosticsSettingsActivity
import com.balgram.pure.ui.FeatureVotingActivity
import com.balgram.pure.ui.FiltersSettingsActivity
import com.balgram.pure.ui.GidSettingsActivity
import com.balgram.pure.ui.HallOfFameActivity
import com.balgram.pure.ui.HideClutterSettingsActivity
import com.balgram.pure.ui.InterfaceHubSettingsActivity
import com.balgram.pure.ui.InterfaceTweaksActivity
import com.balgram.pure.ui.LocalPinsSettingsActivity
import com.balgram.pure.ui.MediaCameraSettingsActivity
import com.balgram.pure.ui.MessageMenuSettingsActivity
import com.balgram.pure.ui.MoreFeaturesSettingsActivity
import com.balgram.pure.ui.NavigationSettingsActivity
import com.balgram.pure.ui.SpeechSettingsActivity
import com.balgram.pure.ui.SwipeActionsSettingsActivity
import com.balgram.pure.ui.TgWsProxySettingsActivity
import com.balgram.pure.ui.TranslateSettingsActivity
import com.balgram.pure.ui.community.BalgramCommunityHelper
import com.balgram.pure.ui.fonts.FontsSettingsActivity
import com.balgram.pure.ui.fonts.GoogleFontsActivity
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.PremiumPreviewFragment
import java.util.Locale

/**
 * Full bilingual (RU/EN) search index for balGram Pure settings across the 7-category hierarchy:
 * 1. Внешний вид
 * 2. Интерфейс (Навигация, Pill Stack, Скрыть лишнее)
 * 3. Чаты и медиа (включая Речь (STT и TTS))
 * 4. Призрак и история
 * 5. AI Chat
 * 6. Обход блокировок
 * 7. Полезные функции (объединено с бывшими «Общие настройки»)
 * + О balGram Pure
 *
 * Strictly enforces Zero-Clutter visibility rules (`isVisible`) and preserves legacy deeplink aliases.
 */
object BalgramSettingsSearchIndex {

    data class SearchItem(
        val id: String,
        val titleRu: String,
        val titleEn: String,
        val subtitleRu: String,
        val subtitleEn: String,
        val sectionRu: String,
        val sectionEn: String,
        val iconRes: Int,
        val keywords: List<String>,
        val fragmentFactory: () -> BaseFragment,
        val action: ((BaseFragment) -> Unit)? = null,
        val isVisible: () -> Boolean = { true },
        val highlightRu: String? = null,
        val highlightEn: String? = null
    ) {
        val title: String get() = BalgramLocale.tr(titleRu, titleEn)
        val subtitle: String get() = BalgramLocale.tr(subtitleRu, subtitleEn)
        val section: String get() = BalgramLocale.tr(sectionRu, sectionEn)
        val targetQuery: String get() = BalgramLocale.tr(highlightRu ?: titleRu, highlightEn ?: titleEn)
    }

    private fun normalize(raw: String): String =
        raw.trim().lowercase(Locale.ROOT).replace('ё', 'е')

    private val isPrivacyVisible: () -> Boolean = {
        !BalgramConfig.isInitialized() || !BalgramConfig.isPrivacySubsystemDisabled()
    }

    private val entries: List<SearchItem> by lazy {
        listOf(
            // --- 1. Внешний вид ---
            SearchItem(
                "appearance_style", "Стиль интерфейса", "Interface style",
                "Classic, Old Classic, Minimal Pill", "Classic, Old Classic, Minimal Pill",
                "Внешний вид", "Appearance", R.drawable.msg_palette,
                listOf("стиль", "дизайн", "classic", "old classic", "minimal pill", "пилюли", "оформление", "внешний вид", "style", "design", "appearance", "pill", "сток"),
                { AppearanceSettingsActivity() },
                highlightRu = "Стиль интерфейса", highlightEn = "Interface style"
            ),
            SearchItem(
                "appearance_theme", "Цветовая тема", "Color theme",
                "Системная, Тёмная, Светлая, Изумрудная", "System, Black, White, Emerald",
                "Внешний вид", "Appearance", R.drawable.msg_palette,
                listOf("тема", "чёрная", "черная", "темная", "тёмная", "светлая", "белая", "изумруд", "emerald", "amoled", "dark", "light", "theme", "system", "black", "white", "palette", "палитра"),
                { AppearanceSettingsActivity() },
                highlightRu = "Цветовая тема", highlightEn = "Color theme"
            ),
            SearchItem(
                "appearance_accent", "Акцентный цвет", "Accent color",
                "Пресеты и свой цвет", "Presets and custom color",
                "Внешний вид", "Appearance", R.drawable.msg_palette,
                listOf("акцент", "цвет", "hex", "палитра", "accent", "color", "palette"),
                { AppearanceSettingsActivity() },
                highlightRu = "Акцентный цвет", highlightEn = "Accent color"
            ),
            SearchItem(
                "appearance_section_radius", "Скругление секций", "Section corner radius",
                "Радиус углов карточек настроек", "Corner radius for settings cards",
                "Внешний вид → Настройки Telegram", "Appearance → Telegram settings", R.drawable.msg_palette,
                listOf("скругление", "радиус", "углы", "карточки", "секции", "corner", "radius", "rounded", "sections"),
                { AppearanceSettingsActivity() },
                highlightRu = "Скругление секций", highlightEn = "Section corner radius"
            ),
            SearchItem(
                "appearance_fonts", "Шрифты", "Fonts",
                "Встроенный, системный, Google Fonts и TTF/OTF", "Built-in, system, Google Fonts & TTF/OTF",
                "Внешний вид → Шрифты", "Appearance → Fonts", R.drawable.msg_edit,
                listOf("шрифт", "шрифты", "font", "fonts", "ttf", "otf", "roboto", "inter", "масштаб"),
                { FontsSettingsActivity() }
            ),
            SearchItem(
                "appearance_google_fonts", "Каталог Google Fonts", "Google Fonts catalog",
                "Загрузка шрифтов с предпросмотром", "Download fonts with live preview",
                "Внешний вид → Шрифты → Google Fonts", "Appearance → Fonts → Google Fonts", R.drawable.msg_edit,
                listOf("google fonts", "гугл шрифты", "каталог шрифтов", "скачать шрифт", "fonts", "inter", "manrope", "onest", "golos", "rubik", "montserrat", "nunito", "jetbrains", "commissioner", "fira", "ibm plex"),
                { GoogleFontsActivity() }
            ),
            SearchItem(
                "appearance_fonts_import", "Загрузить шрифт из файла", "Import font from file",
                "Локальные файлы TTF и OTF", "Local TTF and OTF font files",
                "Внешний вид → Шрифты", "Appearance → Fonts", R.drawable.msg_edit,
                listOf("загрузить шрифт", "импорт", "файл", "ttf", "otf", "свой шрифт", "custom font", "import font"),
                { FontsSettingsActivity() }
            ),
            SearchItem(
                "appearance_fonts_fallback", "Запасной шрифт", "Fallback font",
                "Шрифт для отсутствующих символов", "Fallback typeface for missing glyphs",
                "Внешний вид → Шрифты", "Appearance → Fonts", R.drawable.msg_edit,
                listOf("запасной шрифт", "резервный", "fallback", "символы", "глифы", "glyphs", "missing glyphs"),
                { FontsSettingsActivity() }
            ),
            SearchItem(
                "appearance_icons", "Иконки приложения", "App icons",
                "Смена иконки и ярлыка на рабочем столе", "Change launcher app icon",
                "Внешний вид → Иконки приложения", "Appearance → App icons", R.drawable.msg_customize,
                listOf("иконка", "иконки", "ярлык", "лаунчер", "icon", "icons", "launcher", "winter", "summer", "spring", "autumn", "rdr2", "gta", "nasa", "sunset", "among", "cyberpunk", "github", "amethyst", "gold", "diamond", "emerald"),
                { AppIconsSettingsActivity() }
            ),
            SearchItem(
                "appearance_icon_packs", "Наборы иконок", "Icon packs",
                "7 встроенных стилей, сезонная синхронизация и свои .zip / .bicons", "7 built-in styles, seasonal sync & custom .zip / .bicons packs",
                "Внешний вид → Наборы иконок", "Appearance → Icon packs", R.drawable.msg_palette,
                listOf("наборы иконок", "набор иконок", "пак иконок", "иконки интерфейса", "solar", "solar linear", "solar bold", "pure minimal", "ios style", "sf symbols", "material rounded", "geometric", "bicons", "icon pack", "icon packs", "сезонные иконки", "seasonal icons", "шаблон иконок"),
                { IconPacksSettingsActivity() }
            ),
            SearchItem(
                "appearance_seasonal", "Сезонные украшения", "Seasonal decorations",
                "Снег, лепестки, гирлянды и праздничные эффекты", "Snow, petals, garlands & holiday effects",
                "Внешний вид → Эффекты и скины", "Appearance → Effects & skins", R.drawable.msg_palette,
                listOf("сезон", "сезонные", "снег", "зима", "весна", "лето", "осень", "новый год", "гирлянда", "праздник", "праздничные", "украшения", "хэллоуин", "салют", "конфетти", "seasonal", "snow", "winter", "spring", "summer", "autumn", "new year", "garland", "holiday", "decorations", "halloween", "confetti"),
                { AppearanceSettingsActivity() },
                highlightRu = "Сезонные украшения", highlightEn = "Seasonal decorations"
            ),
            SearchItem(
                "wallet_card_custom", "Карта кошелька", "Wallet card",
                "Градиенты, цвета и стикеры карты", "Gradients, colors & card stickers",
                "Внешний вид → Эффекты и скины", "Appearance → Effects & skins", R.drawable.settings_wallet,
                listOf("карта", "кошелек", "кошелёк", "wallet", "ton", "gram", "стикеры", "градиент", "card", "gradient", "stickers"),
                { com.balgram.pure.wallet.WalletCardCustomizerActivity() }
            ),
            SearchItem(
                "wallet_exclusive_skins", "Эксклюзивные скины карт", "Exclusive wallet skins",
                "Специальные Canvas-скины для поддержавших проект", "Special Canvas skins for supporters",
                "Внешний вид → Карта кошелька", "Appearance → Wallet card", R.drawable.settings_wallet,
                listOf("скины", "скин", "эксклюзивные", "кошелек", "кошелёк", "карта", "skins", "skin", "wallet", "exclusive"),
                { com.balgram.pure.wallet.WalletCardCustomizerActivity() },
                isVisible = { BalgramBadgeManager.isCurrentUserSupporterOrHigher() }
            ),
            SearchItem(
                "badges", "Значки balGram", "balGram badges",
                "Статус значка и галерея всех значков", "Badge status & gallery of all badges",
                "Внешний вид → Эффекты и скины", "Appearance → Effects & skins", R.drawable.ic_badge_gold,
                listOf("значки", "значок", "бейджи", "золото", "алмаз", "изумруд", "разработчик", "badges", "gold", "diamond", "emerald", "developer", "галерея"),
                { BadgesSettingsActivity() }
            ),
            SearchItem(
                "badges_particles", "Стиль частиц значка", "Badge particle style",
                "Анимации и частицы вокруг вашего значка", "Animations & particles around your badge",
                "Внешний вид → Значки balGram", "Appearance → balGram badges", R.drawable.ic_badge_gold,
                listOf("частицы", "анимации", "искры", "орбита", "пульс", "кристаллы", "комета", "аврора", "particles", "sparkle", "orbit", "aurora", "значок"),
                { BadgesSettingsActivity() },
                isVisible = { BalgramBadgeManager.isCurrentUserSupporterOrHigher() },
                highlightRu = "Стиль частиц значка", highlightEn = "Badge particle style"
            ),
            SearchItem(
                "appearance_system_emoji", "Системные эмодзи", "System emoji",
                "Эмодзи Android вместо Telegram", "Use Android emoji instead of Telegram",
                "Внешний вид → Эффекты и скины", "Appearance → Effects & skins", R.drawable.msg_palette,
                listOf("эмодзи", "emoji", "смайлы", "системные", "system emoji"),
                { AppearanceSettingsActivity() },
                highlightRu = "Системные эмодзи", highlightEn = "System emoji"
            ),
            SearchItem(
                "appearance_tg_style", "Единый стиль настроек", "Unified settings style",
                "Карточки, скругления и стиль иконок настроек Telegram", "Cards, corner radius & Telegram settings icon style",
                "Внешний вид → Настройки Telegram", "Appearance → Telegram settings", R.drawable.msg_settings,
                listOf("настройки", "единый стиль", "карточки", "иконки настроек", "unified", "settings style", "cards", "скругления"),
                { AppearanceSettingsActivity() },
                highlightRu = "Единый стиль настроек", highlightEn = "Unified settings style"
            ),

            // --- 2. Интерфейс ---
            SearchItem(
                "interface_hub", "Интерфейс", "Interface",
                "Навигация, Pill Stack и скрытие лишнего", "Navigation, Pill Stack & hide clutter",
                "Интерфейс", "Interface", R.drawable.msg_customize,
                listOf("интерфейс", "элементы", "interface", "elements", "layout"),
                { InterfaceHubSettingsActivity() }
            ),
            SearchItem(
                "interface_navigation", "Навигация", "Navigation",
                "Нижняя панель, боковое меню и меню ⋮", "Bottom dock, side drawer & chat list menu",
                "Интерфейс → Навигация", "Interface → Navigation", R.drawable.msg_list,
                listOf("навигация", "меню", "navigation", "bars", "menus"),
                { NavigationSettingsActivity() }
            ),
            SearchItem(
                "elements_dock", "Нижняя док-панель", "Bottom dock bar",
                "Порядок и видимость вкладок внизу", "Order and visibility of bottom tabs",
                "Интерфейс → Навигация", "Interface → Navigation", R.drawable.msg_list,
                listOf("док", "док-панель", "нижнее меню", "вкладки", "dock", "tabs", "bottom bar"),
                { NavigationSettingsActivity() },
                highlightRu = "Нижняя док-панель", highlightEn = "Bottom dock bar"
            ),
            SearchItem(
                "elements_dock_hide_labels", "Скрыть подписи вкладок", "Hide tab labels",
                "Оставляет только иконки в текущем стиле док-панели", "Shows icons only in the active dock bar style",
                "Интерфейс → Навигация", "Interface → Navigation", R.drawable.msg_list,
                listOf("док", "подписи", "иконки", "только иконки", "minimal pill", "скрыть подписи", "minimal_pill_hide_dock_labels", "hide labels", "dock labels", "compact"),
                { NavigationSettingsActivity() },
                highlightRu = "Скрыть подписи вкладок", highlightEn = "Hide tab labels"
            ),
            SearchItem(
                "elements_dock_keep_visible", "Не прятать при скролле", "Keep visible on scroll",
                "Закрепить нижнюю док-панель при скролле чатов", "Pin the bottom dock while scrolling chats",
                "Интерфейс → Навигация", "Interface → Navigation", R.drawable.msg_list,
                listOf("док", "прокрутка", "скролл", "не прятать", "скрывать док", "dock scroll", "keep dock", "pin dock"),
                { NavigationSettingsActivity() },
                highlightRu = "Не прятать при скролле", highlightEn = "Keep visible on scroll"
            ),
            SearchItem(
                "elements_drawer", "Боковое меню", "Side drawer",
                "Пункты бокового меню и быстрые кнопки", "Side menu items and quick actions",
                "Интерфейс → Навигация", "Interface → Navigation", R.drawable.msg_list,
                listOf("шторка", "боковое меню", "drawer", "меню", "гамбургер", "сайдбар", "sidebar"),
                { NavigationSettingsActivity() },
                highlightRu = "Боковое меню", highlightEn = "Side drawer"
            ),
            SearchItem(
                "elements_dialogs_menu", "Меню ⋮ списка чатов", "Chat list ⋮ menu",
                "Быстрые действия в шапке списка чатов", "Quick actions in the chat list overflow menu",
                "Интерфейс → Навигация", "Interface → Navigation", R.drawable.msg_list,
                listOf("меню ⋮", "три точки", "быстрые действия", "overflow", "dialogs menu"),
                { NavigationSettingsActivity() },
                highlightRu = "Меню ⋮ списка чатов", highlightEn = "Chat list ⋮ menu"
            ),
            SearchItem(
                "pillstack", "Pill Stack", "Pill Stack",
                "Виджеты в строке поиска (погода, курсы, таймер)", "Search bar widgets (weather, crypto, countdown)",
                "Интерфейс → Pill Stack", "Interface → Pill Stack", R.drawable.msg_stats,
                listOf("pill", "pillstack", "pill stack", "виджет", "виджеты", "widget", "widgets", "погода", "weather", "btc", "gram", "usd", "crypto", "github", "proxy", "память", "memory", "таймер", "countdown", "поиск", "search bar"),
                { PillStackSettingsActivity() }
            ),
            SearchItem(
                "profile_id_dc", "Показывать ID и DC", "Show ID & DC",
                "Режимы Telegram API и Bot API", "Telegram API & Bot API formats",
                "Полезные функции → Профиль", "Useful features → Profile", R.drawable.msg_info,
                listOf("профиль", "профили", "id", "dc", "bot api", "telegram api", "копирование id", "первое сообщение", "profiles", "copy id", "first message"),
                { MoreFeaturesSettingsActivity() },
                highlightRu = "Показывать ID и DC", highlightEn = "Show ID & DC"
            ),
            SearchItem(
                "chats_list_tweaks", "Оформление списка", "List appearance",
                "Шапка, строки, разделители, папки, аватарки и бейджи", "Header, rows, dividers, folders, avatars & badges",
                "Внешний вид → Оформление списка", "Appearance → List appearance", R.drawable.msg_palette,
                listOf("оформление списка", "список чатов", "папки", "шапка", "разделители", "аватарки", "скругление", "компактный", "закреплённых", "бейджи", "chat list", "folders", "header", "dividers", "avatars"),
                { InterfaceTweaksActivity() }
            ),
            SearchItem(
                "hide_clutter", "Скрыть лишнее", "Hide clutter",
                "Список чатов, подарки, похожие, AI, промо и меню Telegram", "Chat list, gifts, similar, AI, promos & Telegram menus",
                "Интерфейс → Скрыть лишнее", "Interface → Hide clutter", R.drawable.msg_block2,
                listOf("скрыть лишнее", "скрыть", "истории", "сторис", "поиск", "архив", "камера", "звонки", "приветственный стикер", "подарки", "похожие каналы", "похожие боты", "промо", "ai telegram", "баннеры", "повторы", "поднастройки", "clutter", "hide", "gifts", "similar bots", "similar channels", "promo", "stories", "archive"),
                { HideClutterSettingsActivity() }
            ),
            SearchItem(
                "hide_similar_bots", "Похожие боты", "Similar bots",
                "Не загружает вкладку похожих ботов", "Stops loading the similar bots tab",
                "Интерфейс → Скрыть лишнее", "Interface → Hide clutter", R.drawable.msg_block2,
                listOf("похожие боты", "боты", "скрыть ботов", "similar bots", "hide bots"),
                { HideClutterSettingsActivity() },
                highlightRu = "Похожие боты", highlightEn = "Similar bots"
            ),
            SearchItem(
                "hide_tg_ai", "Встроенный AI Telegram", "Built-in Telegram AI",
                "AI-редактор, пересказ сообщений и Instant View", "AI editor, message & Instant View summaries",
                "Интерфейс → Скрыть лишнее", "Interface → Hide clutter", R.drawable.msg_block2,
                listOf("ai telegram", "ии telegram", "редактор", "саммари", "пересказ", "instant view", "summary"),
                { HideClutterSettingsActivity() },
                highlightRu = "Встроенный AI Telegram", highlightEn = "Built-in Telegram AI"
            ),
            SearchItem(
                "hide_tg_premium", "Элементы Premium", "Premium elements",
                "Эмодзи-статусы, живые аватары, звёзды и бусты", "Emoji statuses, animated avatars, stars & boosts",
                "Интерфейс → Скрыть лишнее", "Interface → Hide clutter", R.drawable.msg_block2,
                listOf("эмодзи-статусы", "живые аватары", "звёзды", "звезды", "эффекты стикеров", "бусты", "emoji status", "star reactions", "boosts"),
                { HideClutterSettingsActivity() },
                highlightRu = "Элементы Premium", highlightEn = "Premium elements"
            ),
            SearchItem(
                "hide_tg_settings", "Пункты главного меню", "Main menu items",
                "Скрытие строк и баннеров в настройках Telegram", "Hide rows and banners in Telegram settings",
                "Интерфейс → Скрыть лишнее", "Interface → Hide clutter", R.drawable.msg_block2,
                listOf("пункты меню", "настройки telegram", "баннеры", "повторы в чатах", "обычный прокси", "промо в приватности", "перевод в языке", "hidden rows", "banners"),
                { HideClutterSettingsActivity() },
                highlightRu = "Пункты главного меню", highlightEn = "Main menu items"
            ),

            // --- 3. Чаты и медиа ---
            SearchItem(
                "chats_media_hub", "Чаты и медиа", "Chats & media",
                "Сообщения, жесты, вспышка, камера и плеер", "Messages, swipes, flash, camera & player",
                "Чаты и медиа", "Chats & media", R.drawable.msg_message,
                listOf("чаты", "медиа", "chats", "media"),
                { ChatsMediaSettingsActivity() }
            ),
            SearchItem(
                "chats_messages", "Сообщения и ввод", "Messages & input",
                "Фон ввода, выделение до 1000, стикеры, эмодзи и пузыри", "Input bg, selection >100, stickers, emoji & bubbles",
                "Чаты и медиа → Сообщения и ввод", "Chats & media → Messages & input", R.drawable.msg_message,
                listOf("сообщения", "ввод", "фон ввода", "выделение", "100", "1000", "стикеры", "эмодзи", "реакции", "хвостики", "клавиатура", "упоминания", "gift id", "темы в чатах", "messages", "input", "selection", "stickers", "reactions", "tails", "mentions"),
                { ChatsSettingsActivity() }
            ),
            SearchItem(
                "chats_swipe", "Жесты и свайпы", "Gestures & swipes",
                "Действия при свайпе и двойном нажатии", "Swipe and double-tap actions",
                "Чаты и медиа → Жесты и свайпы", "Chats & media → Gestures & swipes", R.drawable.msg_forward,
                listOf("свайп", "жесты", "двойной тап", "двойное нажатие", "входящие", "исходящие", "ответ", "реакция", "swipe", "gestures", "double tap", "reply", "reaction"),
                { SwipeActionsSettingsActivity() }
            ),
            SearchItem(
                "translate_settings", "Перевод сообщений", "Message translation",
                "Провайдер, целевой язык, исключения и разметка", "Provider, target language, exclusions & formatting",
                "Чаты и медиа → Перевод сообщений", "Chats & media → Message translation", R.drawable.msg_translate,
                listOf("перевод", "переводчик", "сервис перевода", "google", "яндекс", "deepl", "telegram", "язык", "не переводить", "translate", "translation", "provider", "yandex", "target language"),
                { TranslateSettingsActivity() }
            ),
            SearchItem(
                "chats_reply_quote", "Ответ цитатой", "Reply as quote",
                "Вставлять текст удалённого сообщения цитатой", "Quote text when replying to deleted messages",
                "Призрак и история → Оформление удалённых", "Ghost & history → Deleted appearance", R.drawable.msg_stories_stealth2,
                listOf("ответ цитатой", "цитата", "удаленные", "удалённые", "quote", "reply as quote"),
                { AyuGramSettingsActivity() },
                isVisible = isPrivacyVisible,
                highlightRu = "Ответ цитатой", highlightEn = "Reply as quote"
            ),
            SearchItem(
                "chats_interactive_keyboard", "Скрытие клавиатуры", "Interactive keyboard",
                "Плавное скрытие клавиатуры за пальцем при скролле", "Drag keyboard down smoothly while scrolling chat",
                "Чаты и медиа → Сообщения и ввод", "Chats & media → Messages & input", R.drawable.msg_message,
                listOf("клавиатура", "интерактивное", "скрытие", "прокрутка", "скролл", "свайп", "ios", "ime", "keyboard", "interactive", "dismiss", "scroll"),
                { ChatsMediaSettingsActivity() },
                highlightRu = "Скрытие клавиатуры", highlightEn = "Interactive keyboard"
            ),
            SearchItem(
                "calc_results", "Результаты вычислений", "Calculation results",
                "Калькулятор, валюты, единицы, часовые пояса и подсветка", "Calculator, currencies, units, time zones & highlights",
                "Чаты и медиа → Результаты вычислений", "Chats & media → Calculation results", R.drawable.msg_stats,
                listOf("результаты вычислений", "умный ввод", "калькулятор", "расчет", "расчёт", "валюта", "валюты", "курс", "доллар", "евро", "рубли", "единицы", "конвертер", "время", "часовой пояс", "sin", "cos", "tan", "подсветка", "smart", "smart input", "calculator", "math", "currency", "units", "timezone", "calc"),
                { CalcResultsSettingsActivity() }
            ),
            SearchItem(
                "chats_smart_input", "Показывать результат", "Show results",
                "Подсказки расчётов и конвертации после знака =", "Inline math & conversion hints after =",
                "Чаты и медиа → Результаты вычислений", "Chats & media → Calculation results", R.drawable.msg_stats,
                listOf("умный ввод", "калькулятор", "расчет", "расчёт", "smart input", "calculator", "math"),
                { CalcResultsSettingsActivity() },
                highlightRu = "Показывать результат", highlightEn = "Show results"
            ),
            SearchItem(
                "chats_smart_highlight", "Подсветка в сообщениях", "Highlight in messages",
                "Цены, единицы и время в сообщениях по нажатию", "Highlight & conversion popup on tap",
                "Чаты и медиа → Результаты вычислений", "Chats & media → Calculation results", R.drawable.msg_stats,
                listOf("подсветка", "цены", "цена", "валюты", "единицы", "время", "пересчет", "пересчёт", "попап", "highlight", "prices", "units", "timezone", "smart highlight"),
                { CalcResultsSettingsActivity() },
                highlightRu = "Подсветка в сообщениях", highlightEn = "Highlight in messages"
            ),
            SearchItem(
                "translate_formatting", "Перевод с разметкой", "Translate formatting",
                "Сохранять ссылки, код, жирный, курсив и спойлеры", "Keep links, code, bold, italic & spoilers",
                "Чаты и медиа → Перевод сообщений", "Chats & media → Message translation", R.drawable.msg_translate,
                listOf("перевод", "форматирование", "разметка", "ссылки", "код", "жирный", "курсив", "спойлер", "translate", "formatting", "entities", "preserve"),
                { TranslateSettingsActivity() },
                highlightRu = "Перевод с разметкой", highlightEn = "Translate formatting"
            ),
            SearchItem(
                "chats_menu", "Меню сообщения", "Message menu",
                "Стиль, группировка и состав пунктов меню", "Style, grouping & message context menu items",
                "Чаты и медиа → Сообщения и ввод → Меню сообщения", "Chats & media → Messages & input → Message menu", R.drawable.msg_message,
                listOf("меню сообщения", "контекстное меню", "повторить", "подробности", "копировать", "context menu", "message menu", "repeat", "details", "copy"),
                { MessageMenuSettingsActivity() }
            ),
            SearchItem(
                "no_referral", "Анти-рефералы", "No Referral",
                "Очистка и подсветка реферальных ссылок", "Clean & highlight referral/tracking links",
                "Чаты и медиа → Сообщения и ввод → Анти-рефералы", "Chats & media → Messages & input → No Referral", R.drawable.msg_link,
                listOf("реферал", "рефералки", "анти-рефералы", "noref", "referral", "utm", "tracking", "трекинг", "start", "startapp", "ссылки"),
                { com.balgram.pure.noref.NoReferralSettingsActivity() }
            ),
            SearchItem(
                "media_camera", "Медиа и камера", "Media & camera",
                "Фото HD, видео, PiP, шумоподавление, CameraX и зум", "HD photos, video, PiP, noise suppression, CameraX & zoom",
                "Чаты и медиа → Медиа и камера", "Chats & media → Media & camera", R.drawable.msg_camera,
                listOf("медиа", "камера", "фото", "hd", "видео", "кружки", "pip", "зум", "camerax", "media", "camera", "photo", "video", "zoom"),
                { MediaCameraSettingsActivity() }
            ),
            SearchItem(
                "round_video_flash", "Вспышка для кружков", "Round video flash",
                "Цветная подсветка экрана, пресеты и свой цвет HSV/HEX", "Colored screen flash, presets & custom HSV/HEX color",
                "Чаты и медиа → Медиа и камера", "Chats & media → Media & camera", R.drawable.msg_camera,
                listOf("кружки", "кружок", "вспышка", "подсветка", "фронтальная", "свой цвет", "hsv", "hex", "flash", "screen flash", "round video", "video note"),
                { MediaCameraSettingsActivity() },
                highlightRu = "Вспышка для кружков", highlightEn = "Round video flash"
            ),
            SearchItem(
                "noise_suppression", "Шумоподавление", "Noise suppression",
                "Подавление шума с выбором мощности (25–100%)", "Reduce background noise with strength control",
                "Чаты и медиа → Медиа и камера", "Chats & media → Media & camera", R.drawable.msg_voice_speaker,
                listOf("шумоподавление", "шумодав", "шум", "микрофон", "мощность", "голос", "гс", "кружки", "звонки", "noise", "suppression", "denoise", "microphone", "strength"),
                { MediaCameraSettingsActivity() },
                highlightRu = "Шумоподавление", highlightEn = "Noise suppression"
            ),
            SearchItem(
                "dynamic_music_player", "Тексты песен и динамичный фон", "Lyrics & dynamic backdrop",
                "Переливающийся фон из обложки и кнопка текстов (LRCLIB)", "Animated cover-color backdrop & lyrics button (LRCLIB)",
                "Чаты и медиа → Плеер и музыка", "Chats & media → Player & music", R.drawable.msg_filled_data_music,
                listOf("динамичный", "плеер", "музыка", "фон", "обложка", "градиент", "текст", "тексты", "песни", "лирика", "lyrics", "lrc", "lrclib", "dynamic", "player", "music", "backdrop"),
                { com.balgram.pure.player.PlayerSettingsActivity() },
                highlightRu = "Тексты песен и динамичный фон", highlightEn = "Lyrics & dynamic backdrop"
            ),
            SearchItem(
                "player_music", "Плеер и музыка", "Player & music",
                "Адаптивный фон, очередь, таймер сна, скорость", "Adaptive bg, queue, sleep timer, speed",
                "Чаты и медиа → Плеер и музыка", "Chats & media → Player & music", R.drawable.msg_filled_data_music,
                listOf("плеер", "музыка", "player", "music", "очередь", "queue", "сон", "таймер", "sleep", "скорость", "speed"),
                { com.balgram.pure.player.PlayerSettingsActivity() }
            ),
            SearchItem(
                "playlists", "Мои плейлисты", "My playlists",
                "Плейлисты из музыки Telegram без копирования", "Telegram music playlists without copying",
                "Чаты и медиа → Плеер и музыка → Плейлисты", "Chats & media → Player & music → Playlists", R.drawable.msg_filled_data_music,
                listOf("плейлисты", "плейлист", "playlist", "playlists", "музыка", "music"),
                { com.balgram.pure.player.PlaylistsActivity() }
            ),
            SearchItem(
                "music_artists", "Артисты", "Artists",
                "Музыка по исполнителям из плейлистов, файлов и рекапа", "Tracks grouped by artist offline",
                "Чаты и медиа → Плеер и музыка → Артисты", "Chats & media → Player & music → Artists", R.drawable.msg_contacts,
                listOf("артисты", "исполнители", "автор", "artists", "performers", "музыка", "music"),
                { com.balgram.pure.player.MusicArtistsActivity() }
            ),
            SearchItem(
                "local_music", "Локальная музыка", "Local music",
                "Импорт аудиофайлов с устройства (MP3, M4A, FLAC, OGG, WAV)", "Import audio files from device (MP3, M4A, FLAC, OGG, WAV)",
                "Чаты и медиа → Плеер и музыка → Локальная музыка", "Chats & media → Player & music → Local music", R.drawable.msg_add,
                listOf("локальная музыка", "импорт музыки", "импорт с устройства", "mp3", "m4a", "flac", "ogg", "wav", "local music", "import audio"),
                { com.balgram.pure.player.BalgramMusicTabActivity() }
            ),
            SearchItem(
                "music_recap", "Музыкальный Рекап", "Music Recap",
                "Статистика прослушиваний и топ треков", "Listening stats & top tracks",
                "Чаты и медиа → Плеер и музыка → Рекап", "Chats & media → Player & music → Recap", R.drawable.msg_stats,
                listOf("рекап", "recap", "статистика", "музыка", "топ", "stats", "top tracks"),
                { com.balgram.pure.player.MusicRecapActivity() }
            ),

            // --- 4. Призрак и история ---
            SearchItem(
                "privacy_master", "Призрак и история", "Ghost & history",
                "Главный переключатель модуля приватности и истории", "Master switch for ghost mode & history engine",
                "Призрак и история", "Ghost & history", R.drawable.msg_stories_stealth2,
                listOf("приватность", "история", "отключить модуль", "privacy", "history", "ayu", "аюграм", "призрак"),
                { AyuGramSettingsActivity() },
                isVisible = isPrivacyVisible
            ),
            SearchItem(
                "privacy_ghost", "Режим призрака", "Ghost mode",
                "Не читать сообщения, не показывать онлайн и набор текста", "Hide read receipts, online status & typing",
                "Призрак и история → Призрак", "Ghost & history → Ghost", R.drawable.msg_stories_stealth2,
                listOf("призрак", "невидимка", "ghost", "онлайн", "не читать", "набор текста", "истории", "сторис", "stealth", "online", "typing", "stories", "офлайн", "оффлайн"),
                { AyuGramSettingsActivity() },
                isVisible = isPrivacyVisible,
                highlightRu = "Режим призрака", highlightEn = "Ghost mode"
            ),
            SearchItem(
                "privacy_silent_scheduled", "Отправлять без звука", "Send silently",
                "Тихая отправка и отложка +10 сек.", "Silent messages & +10s schedule",
                "Призрак и история → Призрак", "Ghost & history → Ghost", R.drawable.msg_stories_stealth2,
                listOf("без звука", "тихая отправка", "отложка", "отложкой", "silent", "scheduled", "призрак", "ghost"),
                { AyuGramSettingsActivity() },
                isVisible = isPrivacyVisible,
                highlightRu = "Отправлять без звука", highlightEn = "Send silently"
            ),
            SearchItem(
                "privacy_deleted", "Сохранять удалённые", "Save deleted messages",
                "Локальная БД удалённых сообщений, медиа и оформление метки", "Local DB for deleted messages, media & label style",
                "Призрак и история → История сообщений", "Ghost & history → Message history", R.drawable.msg_stories_stealth2,
                listOf("удаленные", "удалённые", "антиудаление", "deleted", "медиа", "кэш", "исключения", "метка", "непрозрачность", "цвет метки"),
                { AyuGramSettingsActivity() },
                isVisible = isPrivacyVisible,
                highlightRu = "Сохранять удалённые", highlightEn = "Save deleted messages"
            ),
            SearchItem(
                "privacy_edited", "История правок", "Edit history",
                "Сохранение всех версий изменённых сообщений", "Keep all revisions of edited messages",
                "Призрак и история → История сообщений", "Ghost & history → Message history", R.drawable.msg_stories_stealth2,
                listOf("правки", "редактирование", "измененные", "изменённые", "edited", "history", "версии"),
                { AyuGramSettingsActivity() },
                isVisible = isPrivacyVisible,
                highlightRu = "История правок", highlightEn = "Edit history"
            ),
            SearchItem(
                "privacy_phone", "Скрыть номер телефона", "Hide phone number",
                "Маскирует номер в настройках, профиле и меню", "Masks phone number in settings, profile & menu",
                "Призрак и история → Конфиденциальность", "Ghost & history → Privacy", R.drawable.msg_stories_stealth2,
                listOf("номер", "телефон", "скрыть номер", "приватность", "маска", "phone", "number", "hide phone", "mask"),
                { AyuGramSettingsActivity() },
                isVisible = isPrivacyVisible,
                highlightRu = "Скрыть номер телефона", highlightEn = "Hide phone number"
            ),
            SearchItem(
                "privacy_noforwards", "Обход запрета пересылки", "Bypass forward restriction",
                "Копирование и сохранение из защищённых чатов", "Copy and save content from protected chats",
                "Призрак и история → Конфиденциальность", "Ghost & history → Privacy", R.drawable.msg_stories_stealth2,
                listOf("пересылка", "копирование", "скриншот", "защищенные", "защищённые", "запрет", "forward", "copy", "protected", "bypass"),
                { AyuGramSettingsActivity() },
                isVisible = isPrivacyVisible,
                highlightRu = "Обход запрета пересылки", highlightEn = "Bypass forward restriction"
            ),
            SearchItem(
                "privacy_bots_blocked", "Скрывать ботов в ЧС", "Hide bots in blocked",
                "Фильтр ботов в списке заблокированных", "Filter bots out of blocked users",
                "Призрак и история → Конфиденциальность", "Ghost & history → Privacy", R.drawable.msg_stories_stealth2,
                listOf("боты", "чс", "заблокированные", "черный список", "чёрный список", "bots", "blocked", "blacklist"),
                { AyuGramSettingsActivity() },
                isVisible = isPrivacyVisible,
                highlightRu = "Скрывать ботов в ЧС", highlightEn = "Hide bots in blocked"
            ),

            // --- 5. Обход блокировок ---
            SearchItem(
                "proxy", "Обход блокировок", "Connection bypass",
                "Встроенный прокси, маршруты, Cloudflare, пинг и журнал", "Built-in proxy, routes, Cloudflare, ping & log",
                "Обход блокировок", "Connection bypass", R.drawable.settings_data,
                listOf("прокси", "обход", "блокировок", "блокировки", "сеть", "cloudflare", "worker", "пинг", "ping", "wss", "socks5", "vpn", "tgws", "proxy", "bypass", "network", "route"),
                { TgWsProxySettingsActivity() }
            ),
            SearchItem(
                "ws_proxy", "WebSocket-прокси", "WebSocket proxy",
                "Автономный SOCKS5-WS мост (авто / свой ретранслятор)", "Autonomous SOCKS5-WS bridge (auto / custom relay)",
                "Обход блокировок → WebSocket-прокси", "Connection bypass → WebSocket proxy", R.drawable.settings_data,
                listOf("websocket", "ws", "прокси", "обход", "блокировки", "блокировок", "ретранслятор", "relay", "wss", "авто", "шлюзы", "socks5", "proxy", "bypass"),
                { TgWsProxySettingsActivity() },
                highlightRu = "WebSocket-прокси", highlightEn = "WebSocket proxy"
            ),

            // --- 6. Полезные функции ---
            SearchItem(
                "more_features", "Полезные функции", "Useful features",
                "Реклама, сервисы ИИ, речь и инструменты", "Ads, AI services, speech & tools",
                "Полезные функции", "Useful features", R.drawable.msg_settings,
                listOf("полезные функции", "дополнительно", "функции", "more", "useful", "features", "утилиты"),
                { MoreFeaturesSettingsActivity() }
            ),
            SearchItem(
                "disable_ads", "Отключить рекламу", "Disable ads",
                "Скрывает рекламу в каналах, поиске и видео", "Hides sponsored ads in channels, search and videos",
                "Полезные функции → Комфорт", "Useful features → Comfort", R.drawable.msg_block2,
                listOf("реклама", "отключить рекламу", "спонсор", "sponsored", "ads", "disable ads", "no ads"),
                { MoreFeaturesSettingsActivity() },
                highlightRu = "Отключить рекламу", highlightEn = "Disable ads"
            ),
            SearchItem(
                "ai", "AI Chat", "AI Chat",
                "Сервисы, роли, редактор и сводки", "Services, roles, editor & summaries",
                "AI Chat", "AI Chat", R.drawable.input_ai_star,
                listOf("ai", "ии", "ai chat", "сервисы ии", "ассистент", "assistant", "gpt", "openai", "gemini", "perplexity", "deepseek", "openrouter", "ollama", "api", "пересказ", "summary", "редактор", "температура", "рассуждения", "стриминг"),
                { AiSettingsActivity() }
            ),
            SearchItem(
                "ai_services", "Сервисы", "Services",
                "Профили моделей, API-ключи и режим рассуждений", "Model profiles, API keys & reasoning mode",
                "AI Chat → Сервисы", "AI Chat → Services", R.drawable.input_ai_star,
                listOf("сервисы", "профили", "провайдер", "gemini", "openai", "openrouter", "perplexity", "api ключ", "модель", "рассуждения", "services", "providers", "models", "reasoning"),
                { AiServicesListActivity() }
            ),
            SearchItem(
                "ai_roles", "Роли", "Roles",
                "Assistant, Summarizer, Proofreader и свои роли", "Assistant, Summarizer, Proofreader & custom roles",
                "AI Chat → Роли", "AI Chat → Roles", R.drawable.msg_edit,
                listOf("роли", "роль", "промпт", "системный промпт", "assistant", "summarizer", "proofreader", "roles", "prompts"),
                { AiRolesActivity() }
            ),
            SearchItem(
                "speech", "Речь (STT и TTS)", "Speech (STT & TTS)",
                "Расшифровка голосовых и озвучка текста", "Voice transcription & text-to-speech",
                "Чаты и медиа → Речь (STT и TTS)", "Chats & media → Speech (STT & TTS)", R.drawable.msg_voice_speaker,
                listOf("речь", "stt", "tts", "голос", "голосовые", "расшифровка", "озвучка", "whisper", "groq", "speech", "voice", "transcribe", "read aloud"),
                { SpeechSettingsActivity() }
            ),
            SearchItem(
                "animations", "Анимации и скорость", "Animations & speed",
                "Переходы, пружины, размытие и класс устройства", "Transitions, springs, blur & device class",
                "Полезные функции → Инструменты", "Useful features → Tools", R.drawable.msg_speed,
                listOf("анимация", "анимации", "переходы", "пружины", "ios", "скорость", "блюр", "производительность", "fps", "класс устройства", "animation", "animations", "transition", "blur", "performance", "лаги"),
                { AnimationsPerformanceActivity() }
            ),
            SearchItem(
                "chat_mgmt", "Управление чатами", "Chat management",
                "Локальные закрепы, фильтры сообщений и архив", "Local pins, message filters & archive",
                "Полезные функции → Инструменты", "Useful features → Tools", R.drawable.msg_folders,
                listOf("управление", "архив", "закрепы", "фильтры", "management", "archive", "pins", "filters"),
                { ChatManagementSettingsActivity() }
            ),
            SearchItem(
                "local_pins", "Локальные закрепы", "Local pins",
                "Неограниченное закрепление чатов на устройстве", "Unlimited on-device pinned chats",
                "Полезные функции → Управление чатами → Локальные закрепы", "Useful features → Chat management → Local pins", R.drawable.msg_pin,
                listOf("закрепы", "закрепить", "локальные закрепы", "лимит", "pins", "local pins", "unlimited"),
                { LocalPinsSettingsActivity() }
            ),
            SearchItem(
                "filters", "Фильтры сообщений", "Message filters",
                "Слова, регулярные выражения, ссылки и пересылки", "Words, regex, hide links & forwards",
                "Полезные функции → Управление чатами → Фильтры", "Useful features → Chat management → Filters", R.drawable.menu_tag_filter,
                listOf("фильтры", "фильтр", "спам", "реклама", "regex", "слова", "ссылки", "filters", "filter", "spam", "ads", "links", "forwards"),
                { FiltersSettingsActivity() }
            ),
            SearchItem(
                "gid_scambase", "Защита от скама", "Scam protection",
                "Локальная проверка по базе @GID_ScamBase", "Local checks via @GID_ScamBase",
                "Полезные функции → Инструменты", "Useful features → Tools", R.drawable.msg_warning,
                listOf("скам", "gid", "защита", "мошенники", "база", "scambase", "scam", "fraud"),
                { GidSettingsActivity() }
            ),
            SearchItem(
                "general", "Полезные функции", "Useful features",
                "Формат времени, загрузки, вибрация, профиль и подтверждения", "Time format, downloads, vibration, profile & prompts",
                "Полезные функции", "Useful features", R.drawable.msg_settings,
                listOf("общие", "секунды", "округление", "скорость", "загрузка", "подтверждение", "звонки", "zalgo", "вибрация", "уведомления", "вкладка", "превью", "general", "seconds", "rounding", "speed", "download", "confirm", "calls", "vibration"),
                { MoreFeaturesSettingsActivity() }
            ),
            SearchItem(
                "in_app_vibration", "Вибрация в приложении", "In-app vibration",
                "Тактильный отклик внутри Telegram", "Haptic feedback inside Telegram",
                "Полезные функции → Основные", "Useful features → General", R.drawable.msg_settings,
                listOf("вибрация", "отклик", "тактильный", "haptic", "vibration"),
                { MoreFeaturesSettingsActivity() },
                highlightRu = "Вибрация в приложении", highlightEn = "In-app vibration"
            ),
            SearchItem(
                "instant_notifications", "Мгновенные уведомления", "No notification delay",
                "Отключает задержку доставки пуш-уведомлений", "Removes push notification delivery delay",
                "Полезные функции → Основные", "Useful features → General", R.drawable.msg_notifications,
                listOf("мгновенные", "уведомления", "задержка", "notification", "delay", "instant"),
                { MoreFeaturesSettingsActivity() },
                highlightRu = "Мгновенные уведомления", highlightEn = "No notification delay"
            ),
            SearchItem(
                "default_profile_tab", "Вкладка по умолчанию", "Default tab",
                "Стартовая вкладка при открытии профиля", "Initial tab when opening profiles",
                "Полезные функции → Профиль", "Useful features → Profile", R.drawable.msg_info,
                listOf("вкладка", "профиль", "default tab", "profile tab"),
                { MoreFeaturesSettingsActivity() },
                highlightRu = "Вкладка по умолчанию", highlightEn = "Default tab"
            ),
            SearchItem(
                "preview_profile", "Превью своего профиля", "Preview my profile",
                "Предпросмотр внешнего вида своего профиля", "Preview how your profile looks",
                "Полезные функции → Профиль", "Useful features → Profile", R.drawable.msg_info,
                listOf("превью", "профиль", "preview", "profile"),
                { MoreFeaturesSettingsActivity() },
                highlightRu = "Превью своего профиля", highlightEn = "Preview my profile"
            ),
            SearchItem(
                "confirm_actions", "Подтверждение действий", "Confirm actions",
                "Звонки, стикеры, GIF, голосовые, кружки и ссылки", "Calls, stickers, GIFs, voice, video notes & links",
                "Полезные функции → Подтверждения", "Useful features → Confirmations", R.drawable.msg_settings,
                listOf("подтверждение", "звонки", "стикеры", "gif", "ссылки", "confirm", "calls", "stickers", "links"),
                { MoreFeaturesSettingsActivity() },
                highlightRu = "Подтверждение действий", highlightEn = "Confirm actions"
            ),
            SearchItem(
                "diagnostics", "Диагностика и логи", "Diagnostics & logs",
                "Телеметрия, проверка соединений и крашлоги", "Telemetry, connection health & crash logs",
                "Полезные функции → Инструменты", "Useful features → Tools", R.drawable.msg_stats,
                listOf("диагностика", "статистика", "крашлог", "логи", "сбои", "телеметрия", "install_id", "ошибки", "diagnostics", "stats", "analytics", "crash", "logs", "telemetry"),
                { DiagnosticsSettingsActivity() }
            ),

            // --- О balGram Pure ---
            SearchItem(
                "about", "О balGram Pure", "About balGram Pure",
                "Версия, поддержка, обновления и исходный код", "Version, support, updates & source code",
                "О balGram Pure", "About balGram Pure", R.drawable.balgram_logo_mark,
                listOf("о приложении", "about", "версия", "version", "github", "донат", "поддержка", "donate", "support", "крипта", "сбп", "ozon", "сброс", "reset", "balgrampure", "balgrambot", "balgramappbot"),
                { AboutBalgramActivity() }
            ),
            SearchItem(
                "about_updates", "Обновления", "Updates",
                "Автопроверка и проверка релизов с GitHub", "Auto-check and check GitHub releases",
                "О balGram Pure → Обновления", "About balGram Pure → Updates", R.drawable.msg_download,
                listOf("обновление", "обновления", "апдейт", "версия", "update", "updates", "github", "релиз", "release"),
                { AboutBalgramActivity() },
                highlightRu = "Обновления", highlightEn = "Updates"
            ),
            SearchItem(
                "about_beta", "Приватные беты", "Private betas",
                "Ранний доступ к закрытым бета-сборкам", "Early access to private beta builds",
                "О balGram Pure → Обновления", "About balGram Pure → Updates", R.drawable.msg_speed,
                listOf("бета", "беты", "приватные беты", "ранний доступ", "beta", "prerelease", "early access"),
                { AboutBalgramActivity() },
                action = { fragment -> BetaAccessHelper.requestPrivateBetaAccess(fragment) },
                isVisible = { BalgramBadgeManager.isCurrentUserSupporterOrHigher() }
            ),
            SearchItem(
                "about_hof", "Список славы", "Hall of Fame",
                "Люди, поддерживающие развитие balGram Pure", "People supporting balGram Pure development",
                "О balGram Pure → Сообщество", "About balGram Pure → Community", R.drawable.ic_rating_star_filled,
                listOf("список славы", "зал славы", "hof", "hall of fame", "донатеры", "поддержавшие", "участники"),
                { HallOfFameActivity() }
            ),
            SearchItem(
                "about_voting", "Голосование", "Voting",
                "Опросы и приоритет новых функций", "Polls and priority for upcoming features",
                "О balGram Pure → Сообщество", "About balGram Pure → Community", R.drawable.msg_stats,
                listOf("голосование", "опрос", "опросы", "фичи", "vote", "voting", "poll", "polls", "features"),
                { FeatureVotingActivity() },
                isVisible = { BalgramBadgeManager.isCurrentUserSupporterOrHigher() }
            ),
            SearchItem(
                "community", "Сообщество", "Community",
                "Канал, релизы, форум и боты", "Channel, releases, forum & bots",
                "О balGram Pure → Сообщество", "About balGram Pure → Community", R.drawable.msg_groups,
                listOf("сообщество", "канал", "релизы", "форум", "чат", "обсуждение", "поддержка", "профиль", "balgrampure", "balgramreleases", "balgramforum", "balgrambot", "balgramappbot", "community", "channel", "releases", "forum", "chat"),
                { AboutBalgramActivity() },
                action = { fragment -> BalgramCommunityHelper.openCommunity(fragment, fragment.currentAccount) }
            ),
            SearchItem(
                "about_backup_local", "Импорт и экспорт", "Import & export",
                "Локальная резервная копия настроек в JSON", "Local JSON backup & restore of settings",
                "О balGram Pure → Данные и управление", "About balGram Pure → Data & management", R.drawable.msg_filled_data_files,
                listOf("бэкап", "бекап", "копия", "резервная копия", "экспорт", "импорт", "backup", "export", "import", "json", "восстановление"),
                { AboutBalgramActivity() },
                highlightRu = "Импорт и экспорт", highlightEn = "Import & export"
            ),
            SearchItem(
                "about_cloud_backup", "Облачный бэкап", "Cloud backup",
                "Зашифрованная копия в облаке Google Drive", "Encrypted backup in Google Drive",
                "О balGram Pure → Данные и управление", "About balGram Pure → Data & management", R.drawable.settings_data,
                listOf("облачный бэкап", "облако", "бэкап", "бекап", "копия", "cloud backup", "cloud", "drive", "восстановление"),
                { AboutBalgramActivity() },
                isVisible = { CloudBackupManager.isEligible() },
                highlightRu = "Облачный бэкап", highlightEn = "Cloud backup"
            ),
            SearchItem(
                "about_admin_panel", "Панель управления", "Admin panel",
                "Значки, опросы, блокировки и диагностика разработчика", "Badges, polls, bans & developer diagnostics",
                "О balGram Pure → Данные и управление", "About balGram Pure → Data & management", R.drawable.outline_shield_check,
                listOf("админка", "панель управления", "бан", "баны", "блокировки", "admin", "panel", "developer", "разработчик", "bans"),
                { AboutBalgramActivity() },
                action = { fragment -> DevAdminUiHelper.openAdminPanel(fragment) },
                isVisible = { BalgramBadgeManager.isCurrentUserDeveloper() }
            ),
            SearchItem(
                "hub", "Главный экран balGram Pure", "balGram Pure Home",
                "Хаб всех разделов настроек", "Hub for all settings sections",
                "О balGram Pure", "About balGram Pure", R.drawable.balgram_logo_mark,
                listOf("главная", "хаб", "settings", "home", "hub"),
                { BalgramPureSettingsActivity() }
            )
        )
    }

    /**
     * Backward-compatible aliases mapping legacy deeplink keys (`balgram://settings/<old_key>`
     * and `https://t.me/balgramSettings?s=<old_key>`) to the new search entry IDs.
     */
    private val KEY_ALIASES: Map<String, String> = mapOf(
        // Privacy & ghost
        "ghost" to "privacy_ghost",
        "privacy" to "privacy_master",
        "deleted" to "privacy_deleted",
        "edited" to "privacy_edited",
        "phone" to "privacy_phone",
        // Appearance
        "seasonal" to "appearance_seasonal",
        "elements_seasonal" to "appearance_seasonal",
        "fonts" to "appearance_fonts",
        "google_fonts" to "appearance_google_fonts",
        "icons" to "appearance_icons",
        "icon_packs" to "appearance_icon_packs",
        "iconpacks" to "appearance_icon_packs",
        "icon_pack" to "appearance_icon_packs",
        "bicons" to "appearance_icon_packs",
        "themes" to "appearance_theme",
        "theme" to "appearance_theme",
        "style" to "appearance_style",
        "accent" to "appearance_accent",
        "section_radius" to "appearance_section_radius",
        "corner_radius" to "appearance_section_radius",
        "wallet" to "wallet_card_custom",
        "wallet_card" to "wallet_card_custom",
        "wallet_skins" to "wallet_exclusive_skins",
        "particles" to "badges_particles",
        // Interface (legacy "elements" keys)
        "elements" to "interface_hub",
        "interface" to "interface_hub",
        "navigation" to "interface_navigation",
        "dock" to "elements_dock",
        "drawer" to "elements_drawer",
        "dialogs_menu" to "elements_dialogs_menu",
        "clutter" to "hide_clutter",
        "hide" to "hide_clutter",
        "similar_bots" to "hide_similar_bots",
        "chatlist" to "chats_list_tweaks",
        "profiles" to "profile_id_dc",
        "profiles_id" to "profile_id_dc",
        "chat_list_profiles" to "profile_id_dc",
        "id_dc" to "profile_id_dc",
        "translate" to "translate_settings",
        "translation" to "translate_settings",
        // Chats & media
        "hide_labels" to "elements_dock_hide_labels",
        "icons_only" to "elements_dock_hide_labels",
        "dock_labels" to "elements_dock_hide_labels",
        "dynamic_player" to "dynamic_music_player",
        "elements_dynamic_player" to "dynamic_music_player",
        "lyrics" to "dynamic_music_player",
        "chats" to "chats_media_hub",
        "messages" to "chats_messages",
        "reply_quote" to "chats_reply_quote",
        "calc" to "calc_results",
        "calculator" to "calc_results",
        "results" to "calc_results",
        "smart_input" to "chats_smart_input",
        "smart_highlight" to "chats_smart_highlight",
        // AI & speech
        "ai_chat" to "ai",
        "roles" to "ai_roles",
        "services" to "ai_services",
        "translate_formatting" to "translate_formatting",
        "general_translate_formatting" to "translate_formatting",
        "menu" to "chats_menu",
        "swipe" to "chats_swipe",
        "noref" to "no_referral",
        "flash" to "round_video_flash",
        "noise" to "noise_suppression",
        "player" to "player_music",
        // Proxy
        "ws" to "ws_proxy",
        "websocket" to "ws_proxy",
        "wsproxy" to "ws_proxy",
        "ws_proxy" to "ws_proxy",
        "relay" to "ws_proxy",
        // Useful features (including legacy GeneralSettingsActivity aliases)
        "more" to "more_features",
        "useful" to "more_features",
        "general_settings" to "general",
        "vibration" to "in_app_vibration",
        "notifications_delay" to "instant_notifications",
        "default_tab" to "default_profile_tab",
        "confirm" to "confirm_actions",
        "pins" to "local_pins",
        "ads" to "disable_ads",
        "scam" to "gid_scambase",
        // About
        "beta" to "about_beta",
        "hof" to "about_hof",
        "voting" to "about_voting",
        "backup" to "about_backup_local",
        "cloud_backup" to "about_cloud_backup",
        "dev_admin" to "about_admin_panel",
        "admin" to "about_admin_panel"
    )

    @JvmStatic
    fun findVisibleEntryByKey(rawKey: String?): SearchItem? {
        if (rawKey.isNullOrBlank()) return null
        val key = rawKey.trim().lowercase(Locale.ROOT)
        val resolvedId = KEY_ALIASES[key] ?: key
        val item = entries.firstOrNull { it.id.equals(resolvedId, ignoreCase = true) } ?: return null
        return if (item.isVisible() && com.balgram.pure.settings.BalgramSettingsSearchTierFilter.isEntryAllowedByTier(item.id)) item else null
    }

    @JvmStatic
    fun buildSettingLink(key: String): String = "balgram://settings/${key.trim().lowercase(Locale.ROOT)}"

    @JvmStatic
    fun copySettingLink(context: Context?, key: String) {
        if (context == null || key.isBlank()) return
        val link = buildSettingLink(key)
        AndroidUtilities.addToClipboard(link)
        Toast.makeText(
            context,
            BalgramLocale.tr("Ссылка на настройку скопирована", "Setting link copied"),
            Toast.LENGTH_SHORT
        ).show()
    }

    @Volatile
    private var pendingHighlightQuery: String? = null

    @JvmStatic
    fun setPendingHighlight(query: String?) {
        pendingHighlightQuery = query?.trim()?.takeIf { it.isNotEmpty() }
    }

    @JvmStatic
    fun consumePendingHighlight(): String? {
        val q = pendingHighlightQuery
        pendingHighlightQuery = null
        return q
    }

    @JvmStatic
    fun search(query: String): List<SearchItem> {
        val q = normalize(query)
        if (q.isEmpty()) return emptyList()
        val tokens = q.split(Regex("\\s+")).filter { it.isNotEmpty() }
        return entries.filter { it.isVisible() && com.balgram.pure.settings.BalgramSettingsSearchTierFilter.isEntryAllowedByTier(it.id) }.mapNotNull { item ->
            val titleRuL = normalize(item.titleRu)
            val titleEnL = normalize(item.titleEn)
            val subRuL = normalize(item.subtitleRu)
            val subEnL = normalize(item.subtitleEn)
            val secRuL = normalize(item.sectionRu)
            val secEnL = normalize(item.sectionEn)
            val kwL = item.keywords.map { normalize(it) }
            var score = 0
            for (t in tokens) {
                when {
                    titleRuL.startsWith(t) || titleEnL.startsWith(t) -> score += 12
                    titleRuL.contains(t) || titleEnL.contains(t) -> score += 8
                    kwL.any { it == t } -> score += 7
                    kwL.any { it.contains(t) } -> score += 5
                    subRuL.contains(t) || subEnL.contains(t) -> score += 3
                    secRuL.contains(t) || secEnL.contains(t) -> score += 2
                    else -> return@mapNotNull null
                }
            }
            item to score
        }.sortedByDescending { it.second }.map { it.first }
    }
}
