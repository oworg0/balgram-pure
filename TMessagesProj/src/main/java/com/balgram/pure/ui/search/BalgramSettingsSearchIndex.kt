package com.balgram.pure.ui.search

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
 * Full search index of all balGram Pure settings, sub-screens, and keywords.
 * Zero mentions of forbidden third-party client names in visible titles/subtitles.
 */
object BalgramSettingsSearchIndex {

    data class SearchItem(
        val id: String,
        val title: String,
        val subtitle: String,
        val section: String,
        val iconRes: Int,
        val keywords: List<String>,
        val targetQuery: String = title,
        val fragmentFactory: () -> BaseFragment
    )

    private val entries: List<SearchItem> by lazy {
        listOf(
            // Внешний вид
            SearchItem(
                "appearance_style", "Стиль интерфейса",
                "Classic, Old Classic, Minimal Pill",
                "Оформление и шрифты", R.drawable.msg_palette,
                listOf("стиль", "дизайн", "classic", "old classic", "minimal pill", "пилюли", "оформление"),
                fragmentFactory = { AppearanceSettingsActivity() }
            ),
            SearchItem(
                "appearance_theme", "Цветовая тема",
                "Системная, Black, White, Emerald",
                "Оформление и шрифты", R.drawable.msg_palette,
                listOf("тема", "чёрная", "черная", "светлая", "белая", "изумруд", "emerald", "amoled", "dark", "light"),
                fragmentFactory = { AppearanceSettingsActivity() }
            ),
            SearchItem(
                "appearance_accent", "Акцентный цвет",
                "Пресеты и свой HEX-код",
                "Оформление и шрифты", R.drawable.msg_palette,
                listOf("акцент", "цвет", "hex", "палитра"),
                fragmentFactory = { AppearanceSettingsActivity() }
            ),
            SearchItem(
                "appearance_icons", "Иконки приложения",
                "13 иконок: balGram, Winter, RDR2, GTA VI, NASA…",
                "Оформление и шрифты", R.drawable.msg_palette,
                listOf("иконка", "иконки", "ярлык", "лаунчер", "winter", "summer", "spring", "autumn", "rdr2", "gta", "nasa", "sunset", "among", "cyberpunk", "github", "amethyst"),
                fragmentFactory = { AppearanceSettingsActivity() }
            ),
            SearchItem(
                "appearance_fonts", "Шрифты",
                "Встроенный, системный, Google Fonts и импорт TTF/OTF",
                "Оформление и шрифты", R.drawable.msg_palette,
                listOf("шрифт", "шрифты", "google fonts", "ttf", "otf", "roboto", "эмодзи"),
                fragmentFactory = { FontsSettingsActivity() }
            ),
            SearchItem(
                "appearance_system_emoji", "Системные эмодзи",
                "Использовать эмодзи Android вместо Telegram",
                "Оформление и шрифты", R.drawable.msg_palette,
                listOf("эмодзи", "emoji", "смайлы", "системные"),
                fragmentFactory = { AppearanceSettingsActivity() }
            ),
            SearchItem(
                "appearance_tg_style", "Единый стиль настроек Telegram",
                "Карточки, скругления и стиль иконок",
                "Оформление и шрифты", R.drawable.msg_palette,
                listOf("настройки", "единый стиль", "карточки", "иконки настроек"),
                fragmentFactory = { AppearanceSettingsActivity() }
            ),
            SearchItem(
                "chats_list_tweaks", "Список чатов и папки",
                "Шапка, строки, разделители, папки, аватарки",
                "Внешний вид", R.drawable.msg_discussion,
                listOf("список", "чаты", "папки", "шапка", "разделители", "аватарки", "истории", "сторис", "fab", "скругление", "pillstack"),
                fragmentFactory = { InterfaceTweaksActivity() }
            ),
            SearchItem(
                "elements", "Элементы интерфейса",
                "Док-панель, боковое меню, скрытие элементов, AI и Premium",
                "Внешний вид", R.drawable.msg_customize,
                listOf("элементы", "док", "dock", "меню", "drawer", "шторка", "скрыть", "вкладки", "звёзды", "кошелёк", "подарки"),
                fragmentFactory = { InterfaceElementsSettingsActivity() }
            ),
            SearchItem(
                "animations", "Анимации и производительность",
                "Переходы, скорость, размытие, класс устройства",
                "Внешний вид", R.drawable.msg_speed,
                listOf("анимация", "анимации", "переходы", "ios", "скорость", "блюр", "производительность", "fps", "класс устройства"),
                fragmentFactory = { AnimationsPerformanceActivity() }
            ),

            // Чаты и медиа
            SearchItem(
                "chats_messages", "Сообщения и ввод",
                "Фон ввода, выделение >100, хвостики, реакции, стикеры",
                "Чаты и медиа", R.drawable.msg_message,
                listOf("сообщения", "ввод", "фон ввода", "выделение", "стикеры", "реакции", "цитаты", "хвостики", "клавиатура", "упоминания"),
                fragmentFactory = { ChatsSettingsActivity() }
            ),
            SearchItem(
                "chats_menu", "Контекстное меню сообщения",
                "Порядок и состав пунктов меню",
                "Сообщения и ввод", R.drawable.msg_message,
                listOf("меню сообщения", "контекстное меню", "повторить", "подробности", "копировать"),
                fragmentFactory = { MessageMenuSettingsActivity() }
            ),
            SearchItem(
                "chats_swipe", "Жесты и свайпы",
                "Действия при свайпе и двойном нажатии",
                "Сообщения и ввод", R.drawable.msg_message,
                listOf("свайп", "жесты", "двойной тап", "ответ", "реакция"),
                fragmentFactory = { SwipeActionsSettingsActivity() }
            ),
            SearchItem(
                "media_camera", "Медиа и камера",
                "Фото HD, видеоплеер, кружки, громкость",
                "Чаты и медиа", R.drawable.msg_camera,
                listOf("медиа", "камера", "фото", "hd", "видео", "кружки", "pip", "зум"),
                fragmentFactory = { MediaCameraSettingsActivity() }
            ),
            SearchItem(
                "player_music", "Плеер и музыка",
                "Адаптивный фон, очередь, плейлисты, таймер сна, рекап, скорость",
                "Чаты и медиа", R.drawable.msg_filled_data_music,
                listOf("плеер", "музыка", "player", "music", "очередь", "queue", "плейлист", "плейлисты", "playlist", "сон", "таймер", "sleep", "рекап", "recap", "скорость"),
                fragmentFactory = { com.balgram.pure.player.PlayerSettingsActivity() }
            ),
            SearchItem(
                "playlists", "Мои плейлисты",
                "Плейлисты из музыки Telegram без копирования файлов",
                "Плеер и музыка", R.drawable.msg_filled_data_music,
                listOf("плейлисты", "плейлист", "playlist", "музыка"),
                fragmentFactory = { com.balgram.pure.player.PlaylistsActivity() }
            ),
            SearchItem(
                "music_recap", "Музыкальный Рекап",
                "Статистика прослушиваний, топ треков и карточка",
                "Плеер и музыка", R.drawable.msg_stats,
                listOf("рекап", "recap", "статистика", "музыка", "топ"),
                fragmentFactory = { com.balgram.pure.player.MusicRecapActivity() }
            ),
            SearchItem(
                "wallet_card_custom", "Оформление карты кошелька",
                "10 градиентов, HEX-цвета, металлический блик и стикеры",
                "Внешний вид", R.drawable.msg_palette,
                listOf("карта", "кошелек", "кошелёк", "wallet", "ton", "gram", "стикеры", "градиент", "card"),
                fragmentFactory = { com.balgram.pure.wallet.WalletCardCustomizerActivity() }
            ),
            SearchItem(
                "chat_mgmt", "Управление чатами",
                "Локальные закрепы, фильтры, архив",
                "Чаты и медиа", R.drawable.msg_folders,
                listOf("управление", "архив", "скрыть архив", "закрепы", "фильтры"),
                fragmentFactory = { ChatManagementSettingsActivity() }
            ),
            SearchItem(
                "local_pins", "Локальные закрепы",
                "Неограниченное закрепление чатов на устройстве",
                "Управление чатами", R.drawable.msg_pin,
                listOf("закрепы", "закрепить", "локальные закрепы", "лимит"),
                fragmentFactory = { LocalPinsSettingsActivity() }
            ),
            SearchItem(
                "filters", "Фильтры сообщений и постов",
                "Слова, регулярные выражения, скрытие ссылок и пересылок",
                "Управление чатами", R.drawable.menu_tag_filter,
                listOf("фильтры", "фильтр", "спам", "реклама", "regex", "слова", "ссылки"),
                fragmentFactory = { FiltersSettingsActivity() }
            ),

            // Приватность и защита
            SearchItem(
                "privacy_ghost", "Режим призрака",
                "Не читать сообщения, не показывать онлайн и набор текста",
                "Приватность и защита", R.drawable.msg_stories_stealth2,
                listOf("призрак", "невидимка", "ghost", "онлайн", "не читать", "набор текста", "истории", "сторис"),
                fragmentFactory = { AyuGramSettingsActivity() }
            ),
            SearchItem(
                "privacy_history", "История удалённых и правок",
                "Сохранение удалённых сообщений и версий редактирования",
                "Приватность и защита", R.drawable.msg_stories_stealth2,
                listOf("удалённые", "удаленные", "правки", "редактирование", "история", "сохранять медиа", "исключения"),
                fragmentFactory = { AyuGramSettingsActivity() }
            ),
            SearchItem(
                "privacy_phone", "Скрыть номер телефона",
                "Маскирует ваш номер в настройках, профиле и меню",
                "Приватность и защита", R.drawable.msg_stories_stealth2,
                listOf("номер", "телефон", "скрыть номер", "приватность", "маска"),
                fragmentFactory = { AyuGramSettingsActivity() }
            ),
            SearchItem(
                "privacy_noforwards", "Обход запрета пересылки",
                "Копирование и сохранение из защищённых чатов",
                "Приватность и защита", R.drawable.msg_stories_stealth2,
                listOf("пересылка", "копирование", "скриншот", "защищённые", "запрет"),
                fragmentFactory = { AyuGramSettingsActivity() }
            ),
            SearchItem(
                "privacy_bots_blocked", "Скрыть ботов в ЧС",
                "Фильтр ботов в списке заблокированных",
                "Приватность и защита", R.drawable.msg_stories_stealth2,
                listOf("боты", "чс", "заблокированные", "черный список"),
                fragmentFactory = { AyuGramSettingsActivity() }
            ),
            SearchItem(
                "gid_scambase", "Защита от скама",
                "Локальная проверка по базе @GID_ScamBase",
                "Приватность и защита", R.drawable.msg_warning,
                listOf("скам", "gid", "защита", "мошенники", "база", "scambase"),
                fragmentFactory = { GidSettingsActivity() }
            ),

            // Основные и возможности
            SearchItem(
                "general", "Общие",
                "Перевод, формат времени, скорость загрузки, профиль, подтверждения",
                "Основные и возможности", R.drawable.msg_settings,
                listOf("общие", "перевод", "google", "яндекс", "deepl", "секунды", "округление", "скорость", "загрузка", "подтверждение", "звонки", "zalgo", "id", "dc"),
                fragmentFactory = { GeneralSettingsActivity() }
            ),
            SearchItem(
                "badges", "Значки balGram Pure",
                "Галерея, статус реестра и обновление значков",
                "Основные и возможности", R.drawable.ic_badge_gold,
                listOf("значки", "бейджи", "золото", "алмаз", "изумруд", "разработчик", "реестр"),
                fragmentFactory = { BadgesSettingsActivity() }
            ),
            SearchItem(
                "ai", "AI-ассистент",
                "Ответы и пересказ по API (OpenAI, Gemini, Groq, Ollama)",
                "Основные и возможности", R.drawable.input_ai_star,
                listOf("ai", "ии", "ассистент", "gpt", "gemini", "groq", "deepseek", "openrouter", "ollama", "api", "пересказ"),
                fragmentFactory = { AiSettingsActivity() }
            ),
            SearchItem(
                "local_premium", "Локальный Premium",
                "Без рекламы, иконки, статусы и UI без ограничений",
                "Основные и возможности", R.drawable.settings_premium,
                listOf("premium", "премиум", "локальный", "реклама", "иконки", "статус", "лимиты"),
                fragmentFactory = { LocalPremiumSettingsActivity() }
            ),
            SearchItem(
                "speech", "Речь (STT и TTS)",
                "Расшифровка голосовых/кружков и озвучка текста",
                "Основные и возможности", R.drawable.msg_voice_speaker,
                listOf("речь", "stt", "tts", "голос", "голосовые", "расшифровка", "озвучка", "whisper", "groq"),
                fragmentFactory = { SpeechSettingsActivity() }
            ),

            // Сеть и система
            SearchItem(
                "proxy", "Обход блокировок",
                "Встроенный прокси, маршруты, Cloudflare, пинг и журнал",
                "Сеть и система", R.drawable.settings_data,
                listOf("прокси", "обход", "блокировок", "блокировки", "сеть", "cloudflare", "worker", "пинг", "ping", "wss", "socks5", "vpn", "диагностика сети"),
                fragmentFactory = { TgWsProxySettingsActivity() }
            ),
            SearchItem(
                "diagnostics", "Диагностика и статистика",
                "Анонимная телеметрия, install_id и журнал сбоев",
                "Сеть и система", R.drawable.msg_stats,
                listOf("диагностика", "статистика", "крашлог", "логи", "сбои", "телеметрия", "install_id", "ошибки"),
                fragmentFactory = { DiagnosticsSettingsActivity() }
            ),
            SearchItem(
                "about", "О balGram Pure",
                "Версия, обновления с GitHub, поддержка, экспорт и сброс",
                "Сеть и система", R.drawable.balgram_logo_mark,
                listOf("о приложении", "about", "версия", "обновление", "обновления", "github", "донат", "поддержка", "крипта", "сбп", "ozon", "бэкап", "экспорт", "импорт", "данные о себе", "сброс", "balgramoff", "balgrambot"),
                fragmentFactory = { AboutBalgramActivity() }
            ),
            SearchItem(
                "hub", "Главный экран balGram Pure",
                "Хаб всех разделов настроек",
                "Сеть и система", R.drawable.balgram_logo_mark,
                listOf("главная", "хаб", "settings"),
                fragmentFactory = { BalgramPureSettingsActivity() }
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
            val titleL = item.title.lowercase(Locale.ROOT)
            val subL = item.subtitle.lowercase(Locale.ROOT)
            val secL = item.section.lowercase(Locale.ROOT)
            val kwL = item.keywords.map { it.lowercase(Locale.ROOT) }
            var score = 0
            for (t in tokens) {
                when {
                    titleL.startsWith(t) -> score += 10
                    titleL.contains(t) -> score += 7
                    kwL.any { it == t } -> score += 6
                    kwL.any { it.contains(t) } -> score += 4
                    subL.contains(t) -> score += 3
                    secL.contains(t) -> score += 1
                    else -> return@mapNotNull null
                }
            }
            item to score
        }.sortedByDescending { it.second }.map { it.first }
    }
}
