package com.balgram.pure.ui.search

import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.pillstack.PillStackSettingsActivity
import com.balgram.pure.ui.AboutBalgramActivity
import com.balgram.pure.ui.AiSettingsActivity
import com.balgram.pure.ui.AnimationsPerformanceActivity
import com.balgram.pure.ui.AppearanceSettingsActivity
import com.balgram.pure.ui.AyuGramSettingsActivity
import com.balgram.pure.ui.BadgesSettingsActivity
import com.balgram.pure.ui.BalgramPureSettingsActivity
import com.balgram.pure.ui.ChatManagementSettingsActivity
import com.balgram.pure.ui.ChatsSettingsActivity
import com.balgram.pure.ui.DiagnosticsSettingsActivity
import com.balgram.pure.ui.FiltersSettingsActivity
import com.balgram.pure.ui.GeneralSettingsActivity
import com.balgram.pure.ui.GidSettingsActivity
import com.balgram.pure.ui.InterfaceElementsSettingsActivity
import com.balgram.pure.ui.InterfaceTweaksActivity
import com.balgram.pure.ui.LocalPinsSettingsActivity
import com.balgram.pure.ui.LocalPremiumSettingsActivity
import com.balgram.pure.ui.MediaCameraSettingsActivity
import com.balgram.pure.ui.MessageMenuSettingsActivity
import com.balgram.pure.ui.SpeechSettingsActivity
import com.balgram.pure.ui.SwipeActionsSettingsActivity
import com.balgram.pure.ui.TgWsProxySettingsActivity
import com.balgram.pure.ui.fonts.FontsSettingsActivity
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.BaseFragment
import java.util.Locale

/**
 * Full bilingual (RU/EN) search index for balGram Pure settings.
 * Displays titles/subtitles/sections in the active Telegram language while matching keywords in BOTH RU and EN.
 * Zero mentions of forbidden third-party client names in visible UI.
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
        val fragmentFactory: () -> BaseFragment
    ) {
        val title: String get() = BalgramLocale.tr(titleRu, titleEn)
        val subtitle: String get() = BalgramLocale.tr(subtitleRu, subtitleEn)
        val section: String get() = BalgramLocale.tr(sectionRu, sectionEn)
        val targetQuery: String get() = title
    }

    private val entries: List<SearchItem> by lazy {
        listOf(
            // Appearance
            SearchItem(
                "appearance_style", "Стиль интерфейса", "Interface style",
                "Classic, Old Classic, Minimal Pill", "Classic, Old Classic, Minimal Pill",
                "Оформление и шрифты", "Appearance & fonts", R.drawable.msg_palette,
                listOf("стиль", "дизайн", "classic", "old classic", "minimal pill", "пилюли", "оформление", "style", "design", "appearance", "pill"),
                { AppearanceSettingsActivity() }
            ),
            SearchItem(
                "appearance_theme", "Цветовая тема", "Color theme",
                "Системная, Black, White, Emerald", "System, Black, White, Emerald",
                "Оформление и шрифты", "Appearance & fonts", R.drawable.msg_palette,
                listOf("тема", "чёрная", "черная", "светлая", "белая", "изумруд", "emerald", "amoled", "dark", "light", "theme", "system", "black", "white", "palette"),
                { AppearanceSettingsActivity() }
            ),
            SearchItem(
                "appearance_accent", "Акцентный цвет", "Accent color",
                "Пресеты и свой HEX-код", "Presets and custom HEX code",
                "Оформление и шрифты", "Appearance & fonts", R.drawable.msg_palette,
                listOf("акцент", "цвет", "hex", "палитра", "accent", "color", "palette"),
                { AppearanceSettingsActivity() }
            ),
            SearchItem(
                "appearance_icons", "Иконки приложения", "App icons",
                "13 иконок: balGram, Winter, RDR2, GTA VI, NASA…", "13 icons: balGram, Winter, RDR2, GTA VI, NASA…",
                "Оформление и шрифты", "Appearance & fonts", R.drawable.msg_palette,
                listOf("иконка", "иконки", "ярлык", "лаунчер", "icon", "icons", "launcher", "winter", "summer", "spring", "autumn", "rdr2", "gta", "nasa", "sunset", "among", "cyberpunk", "github", "amethyst"),
                { AppearanceSettingsActivity() }
            ),
            SearchItem(
                "appearance_fonts", "Шрифты", "Fonts",
                "Встроенный, системный, Google Fonts и импорт TTF/OTF", "Built-in, system, Google Fonts & TTF/OTF import",
                "Оформление и шрифты", "Appearance & fonts", R.drawable.msg_palette,
                listOf("шрифт", "шрифты", "font", "fonts", "google fonts", "ttf", "otf", "roboto", "эмодзи", "emoji"),
                { FontsSettingsActivity() }
            ),
            SearchItem(
                "appearance_system_emoji", "Системные эмодзи", "System emoji",
                "Использовать эмодзи Android вместо Telegram", "Use Android emoji instead of Telegram",
                "Оформление и шрифты", "Appearance & fonts", R.drawable.msg_palette,
                listOf("эмодзи", "emoji", "смайлы", "системные", "system emoji"),
                { AppearanceSettingsActivity() }
            ),
            SearchItem(
                "appearance_tg_style", "Единый стиль настроек Telegram", "Unified Telegram settings style",
                "Карточки, скругления и стиль иконок", "Cards, corner radius, and icon style",
                "Оформление и шрифты", "Appearance & fonts", R.drawable.msg_palette,
                listOf("настройки", "единый стиль", "карточки", "иконки настроек", "unified", "settings style", "cards"),
                { AppearanceSettingsActivity() }
            ),
            SearchItem(
                "pillstack", "Pill Stack", "Pill Stack",
                "Интерактивные виджеты в строке поиска", "Interactive widgets inside the search bar",
                "Внешний вид", "Appearance", R.drawable.msg_stats,
                listOf("pill", "pillstack", "pill stack", "виджет", "виджеты", "widget", "widgets", "погода", "weather", "btc", "gram", "usd", "crypto", "github", "proxy", "память", "memory", "таймер", "countdown", "поиск", "search bar"),
                { PillStackSettingsActivity() }
            ),
            SearchItem(
                "chats_list_tweaks", "Список чатов и папки", "Chat list & folders",
                "Шапка, строки, разделители, папки, аватарки", "Header, rows, dividers, folders, avatars",
                "Внешний вид", "Appearance", R.drawable.msg_discussion,
                listOf("список", "чаты", "папки", "шапка", "разделители", "аватарки", "истории", "сторис", "fab", "скругление", "chat list", "folders", "header", "dividers", "avatars", "pillstack"),
                { InterfaceTweaksActivity() }
            ),
            SearchItem(
                "elements", "Элементы интерфейса", "Interface elements",
                "Док-панель, боковое меню, скрытие разделов и поднастроек", "Dock, drawer, hidden sections & Telegram sub-settings",
                "Внешний вид", "Appearance", R.drawable.msg_customize,
                listOf("элементы", "док", "dock", "меню", "drawer", "шторка", "скрыть", "вкладки", "звёзды", "кошелёк", "подарки", "поднастройки", "elements", "hide", "sub-settings", "proxy", "translate", "privacy", "theme"),
                { InterfaceElementsSettingsActivity() }
            ),
            SearchItem(
                "animations", "Анимации и производительность", "Animations & performance",
                "Переходы, скорость, размытие, класс устройства", "Transitions, speed, blur, device class",
                "Внешний вид", "Appearance", R.drawable.msg_speed,
                listOf("анимация", "анимации", "переходы", "ios", "скорость", "блюр", "производительность", "fps", "класс устройства", "animation", "animations", "transition", "blur", "performance"),
                { AnimationsPerformanceActivity() }
            ),

            // Chats & media
            SearchItem(
                "chats_messages", "Сообщения и ввод", "Messages & input",
                "Фон ввода, выделение >100, хвостики, реакции, стикеры", "Input backdrop, >100 selection, tails, reactions, stickers",
                "Чаты и медиа", "Chats & media", R.drawable.msg_message,
                listOf("сообщения", "ввод", "фон ввода", "выделение", "стикеры", "реакции", "цитаты", "хвостики", "клавиатура", "упоминания", "messages", "input", "selection", "stickers", "reactions", "tails", "mentions"),
                { ChatsSettingsActivity() }
            ),
            SearchItem(
                "chats_menu", "Контекстное меню сообщения", "Message context menu",
                "Порядок и состав пунктов меню", "Order and visibility of menu items",
                "Сообщения и ввод", "Messages & input", R.drawable.msg_message,
                listOf("меню сообщения", "контекстное меню", "повторить", "подробности", "копировать", "context menu", "message menu", "repeat", "details", "copy"),
                { MessageMenuSettingsActivity() }
            ),
            SearchItem(
                "chats_swipe", "Жесты и свайпы", "Gestures & swipes",
                "Действия при свайпе и двойном нажатии", "Swipe and double-tap actions",
                "Сообщения и ввод", "Messages & input", R.drawable.msg_message,
                listOf("свайп", "жесты", "двойной тап", "ответ", "реакция", "swipe", "gestures", "double tap", "reply", "reaction"),
                { SwipeActionsSettingsActivity() }
            ),
            SearchItem(
                "media_camera", "Медиа и камера", "Media & camera",
                "Фото HD, видеоплеер, кружки, громкость", "HD photos, video player, round videos, volume",
                "Чаты и медиа", "Chats & media", R.drawable.msg_camera,
                listOf("медиа", "камера", "фото", "hd", "видео", "кружки", "pip", "зум", "media", "camera", "photo", "video", "zoom"),
                { MediaCameraSettingsActivity() }
            ),
            SearchItem(
                "player_music", "Плеер и музыка", "Player & music",
                "Адаптивный фон, очередь, плейлисты, таймер сна, рекап, скорость", "Adaptive bg, queue, playlists, sleep timer, recap, speed",
                "Чаты и медиа", "Chats & media", R.drawable.msg_filled_data_music,
                listOf("плеер", "музыка", "player", "music", "очередь", "queue", "плейлист", "плейлисты", "playlist", "сон", "таймер", "sleep", "рекап", "recap", "скорость", "speed"),
                { com.balgram.pure.player.PlayerSettingsActivity() }
            ),
            SearchItem(
                "playlists", "Мои плейлисты", "My playlists",
                "Плейлисты из музыки Telegram без копирования файлов", "Telegram music playlists without copying files",
                "Плеер и музыка", "Player & music", R.drawable.msg_filled_data_music,
                listOf("плейлисты", "плейлист", "playlist", "playlists", "музыка", "music"),
                { com.balgram.pure.player.PlaylistsActivity() }
            ),
            SearchItem(
                "music_recap", "Музыкальный Рекап", "Music Recap",
                "Статистика прослушиваний, топ треков и карточка", "Listening stats, top tracks, and share card",
                "Плеер и музыка", "Player & music", R.drawable.msg_stats,
                listOf("рекап", "recap", "статистика", "музыка", "топ", "stats", "top tracks"),
                { com.balgram.pure.player.MusicRecapActivity() }
            ),
            SearchItem(
                "wallet_card_custom", "Оформление карты кошелька", "Wallet card design",
                "10 градиентов, HEX-цвета, металлический блик и стикеры", "10 gradients, HEX colors, metallic sheen & stickers",
                "Внешний вид", "Appearance", R.drawable.msg_palette,
                listOf("карта", "кошелек", "кошелёк", "wallet", "ton", "gram", "стикеры", "градиент", "card", "gradient", "stickers"),
                { com.balgram.pure.wallet.WalletCardCustomizerActivity() }
            ),
            SearchItem(
                "chat_mgmt", "Управление чатами", "Chat management",
                "Локальные закрепы, фильтры, архив", "Local pins, filters, archive",
                "Чаты и медиа", "Chats & media", R.drawable.msg_folders,
                listOf("управление", "архив", "скрыть архив", "закрепы", "фильтры", "management", "archive", "pins", "filters"),
                { ChatManagementSettingsActivity() }
            ),
            SearchItem(
                "local_pins", "Локальные закрепы", "Local pins",
                "Неограниченное закрепление чатов на устройстве", "Unlimited on-device pinned chats",
                "Управление чатами", "Chat management", R.drawable.msg_pin,
                listOf("закрепы", "закрепить", "локальные закрепы", "лимит", "pins", "local pins", "unlimited"),
                { LocalPinsSettingsActivity() }
            ),
            SearchItem(
                "filters", "Фильтры сообщений и постов", "Message & post filters",
                "Слова, регулярные выражения, скрытие ссылок и пересылок", "Words, regex, hide links & forwards",
                "Управление чатами", "Chat management", R.drawable.menu_tag_filter,
                listOf("фильтры", "фильтр", "спам", "реклама", "regex", "слова", "ссылки", "filters", "filter", "spam", "ads", "links", "forwards"),
                { FiltersSettingsActivity() }
            ),

            // Privacy & protection
            SearchItem(
                "privacy_ghost", "Режим призрака", "Ghost mode",
                "Не читать сообщения, не показывать онлайн и набор текста", "Hide read receipts, online status & typing",
                "Приватность и защита", "Privacy & security", R.drawable.msg_stories_stealth2,
                listOf("призрак", "невидимка", "ghost", "онлайн", "не читать", "набор текста", "истории", "сторис", "stealth", "online", "typing", "stories"),
                { AyuGramSettingsActivity() }
            ),
            SearchItem(
                "privacy_history", "История удалённых и правок", "Deleted & edited history",
                "Сохранение удалённых сообщений и версий редактирования", "Keep deleted messages and edit versions",
                "Приватность и защита", "Privacy & security", R.drawable.msg_stories_stealth2,
                listOf("удалённые", "удаленные", "правки", "редактирование", "история", "сохранять медиа", "исключения", "deleted", "edited", "history", "exceptions"),
                { AyuGramSettingsActivity() }
            ),
            SearchItem(
                "privacy_phone", "Скрыть номер телефона", "Hide phone number",
                "Маскирует ваш номер в настройках, профиле и меню", "Masks your phone number in settings, profile & menu",
                "Приватность и защита", "Privacy & security", R.drawable.msg_stories_stealth2,
                listOf("номер", "телефон", "скрыть номер", "приватность", "маска", "phone", "number", "hide phone", "mask"),
                { AyuGramSettingsActivity() }
            ),
            SearchItem(
                "privacy_noforwards", "Обход запрета пересылки", "Bypass forward restriction",
                "Копирование и сохранение из защищённых чатов", "Copy and save content from protected chats",
                "Приватность и защита", "Privacy & security", R.drawable.msg_stories_stealth2,
                listOf("пересылка", "копирование", "скриншот", "защищённые", "запрет", "forward", "copy", "protected", "bypass"),
                { AyuGramSettingsActivity() }
            ),
            SearchItem(
                "privacy_bots_blocked", "Скрыть ботов в ЧС", "Hide bots in blocked list",
                "Фильтр ботов в списке заблокированных", "Filter bots out of blocked users",
                "Приватность и защита", "Privacy & security", R.drawable.msg_stories_stealth2,
                listOf("боты", "чс", "заблокированные", "черный список", "bots", "blocked", "blacklist"),
                { AyuGramSettingsActivity() }
            ),
            SearchItem(
                "gid_scambase", "Защита от скама", "Scam protection",
                "Локальная проверка по базе @GID_ScamBase", "Local checks via @GID_ScamBase",
                "Приватность и защита", "Privacy & security", R.drawable.msg_warning,
                listOf("скам", "gid", "защита", "мошенники", "база", "scambase", "scam", "fraud"),
                { GidSettingsActivity() }
            ),

            // General & features
            SearchItem(
                "general", "Общие", "General",
                "Перевод, формат времени, скорость загрузки, профиль, подтверждения", "Translate, time format, download speed, profile, confirmations",
                "Основные и возможности", "General & features", R.drawable.msg_settings,
                listOf("общие", "перевод", "google", "яндекс", "deepl", "секунды", "округление", "скорость", "загрузка", "подтверждение", "звонки", "zalgo", "id", "dc", "general", "translate", "yandex", "seconds", "rounding", "speed", "download", "confirm", "calls"),
                { GeneralSettingsActivity() }
            ),
            SearchItem(
                "badges", "Значки balGram Pure", "balGram Pure badges",
                "Галерея, статус реестра и обновление значков", "Gallery, registry status & refresh",
                "Основные и возможности", "General & features", R.drawable.ic_badge_gold,
                listOf("значки", "бейджи", "золото", "алмаз", "изумруд", "разработчик", "реестр", "badges", "gold", "diamond", "emerald", "developer", "registry"),
                { BadgesSettingsActivity() }
            ),
            SearchItem(
                "ai", "AI-ассистент", "AI assistant",
                "Ответы и пересказ по API (OpenAI, Gemini, Groq, Ollama)", "Replies & summaries via API (OpenAI, Gemini, Groq, Ollama)",
                "Основные и возможности", "General & features", R.drawable.input_ai_star,
                listOf("ai", "ии", "ассистент", "assistant", "gpt", "gemini", "groq", "deepseek", "openrouter", "ollama", "api", "пересказ", "summary"),
                { AiSettingsActivity() }
            ),
            SearchItem(
                "local_premium", "Локальный Premium", "Local Premium",
                "Без рекламы, иконки, статусы и UI без ограничений", "No ads, icons, statuses & relaxed UI limits",
                "Основные и возможности", "General & features", R.drawable.settings_premium,
                listOf("premium", "премиум", "локальный", "реклама", "иконки", "статус", "лимиты", "local premium", "ads", "limits"),
                { LocalPremiumSettingsActivity() }
            ),
            SearchItem(
                "speech", "Речь (STT и TTS)", "Speech (STT & TTS)",
                "Расшифровка голосовых/кружков и озвучка текста", "Voice/video note transcription & text-to-speech",
                "Основные и возможности", "General & features", R.drawable.msg_voice_speaker,
                listOf("речь", "stt", "tts", "голос", "голосовые", "расшифровка", "озвучка", "whisper", "groq", "speech", "voice", "transcribe", "read aloud"),
                { SpeechSettingsActivity() }
            ),

            // Network & system
            SearchItem(
                "proxy", "Обход блокировок", "Proxy bypass",
                "Встроенный прокси, маршруты, Cloudflare, пинг и журнал", "Built-in proxy, routes, Cloudflare, ping & log",
                "Сеть и система", "Network & system", R.drawable.settings_data,
                listOf("прокси", "обход", "блокировок", "блокировки", "сеть", "cloudflare", "worker", "пинг", "ping", "wss", "socks5", "vpn", "диагностика сети", "proxy", "bypass", "network", "route"),
                { TgWsProxySettingsActivity() }
            ),
            SearchItem(
                "diagnostics", "Диагностика и статистика", "Diagnostics & stats",
                "Анонимная телеметрия, install_id и журнал сбоев", "Anonymous telemetry, install_id & crash logs",
                "Сеть и система", "Network & system", R.drawable.msg_stats,
                listOf("диагностика", "статистика", "крашлог", "логи", "сбои", "телеметрия", "install_id", "ошибки", "diagnostics", "stats", "analytics", "crash", "logs", "telemetry", "test report"),
                { DiagnosticsSettingsActivity() }
            ),
            SearchItem(
                "about", "О balGram Pure", "About balGram Pure",
                "Версия, обновления с GitHub, поддержка, экспорт и сброс", "Version, GitHub updates, support, backup & reset",
                "Сеть и система", "Network & system", R.drawable.balgram_logo_mark,
                listOf("о приложении", "about", "версия", "version", "обновление", "обновления", "update", "github", "донат", "поддержка", "donate", "support", "крипта", "сбп", "ozon", "бэкап", "экспорт", "импорт", "backup", "export", "import", "данные о себе", "сброс", "reset", "balgramoff", "balgrambot"),
                { AboutBalgramActivity() }
            ),
            SearchItem(
                "hub", "Главный экран balGram Pure", "balGram Pure Home",
                "Хаб всех разделов настроек", "Hub for all settings sections",
                "Сеть и система", "Network & system", R.drawable.balgram_logo_mark,
                listOf("главная", "хаб", "settings", "home", "hub"),
                { BalgramPureSettingsActivity() }
            )
        )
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
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) return emptyList()
        val tokens = q.split(Regex("\\s+")).filter { it.isNotEmpty() }
        return entries.mapNotNull { item ->
            val titleRuL = item.titleRu.lowercase(Locale.ROOT)
            val titleEnL = item.titleEn.lowercase(Locale.ROOT)
            val subRuL = item.subtitleRu.lowercase(Locale.ROOT)
            val subEnL = item.subtitleEn.lowercase(Locale.ROOT)
            val secRuL = item.sectionRu.lowercase(Locale.ROOT)
            val secEnL = item.sectionEn.lowercase(Locale.ROOT)
            val kwL = item.keywords.map { it.lowercase(Locale.ROOT) }
            var score = 0
            for (t in tokens) {
                when {
                    titleRuL.startsWith(t) || titleEnL.startsWith(t) -> score += 10
                    titleRuL.contains(t) || titleEnL.contains(t) -> score += 7
                    kwL.any { it == t } -> score += 6
                    kwL.any { it.contains(t) } -> score += 4
                    subRuL.contains(t) || subEnL.contains(t) -> score += 3
                    secRuL.contains(t) || secEnL.contains(t) -> score += 1
                    else -> return@mapNotNull null
                }
            }
            item to score
        }.sortedByDescending { it.second }.map { it.first }
    }
}
