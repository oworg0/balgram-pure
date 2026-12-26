package com.balgram.pure.ui.fonts

import com.balgram.pure.i18n.BalgramLocale

/**
 * Curated catalog of 33 verified Cyrillic-supporting fonts from Google Fonts (official GitHub raw).
 * Variable fonts automatically support Regular/Medium/Bold weights on Android 8.0+.
 */
object GoogleFontsCatalog {

    enum class Category(
        val key: String,
        private val titleRu: String,
        private val titleEn: String
    ) {
        ALL("all", "Все", "All"),
        SANS("sans", "Без засечек", "Sans-serif"),
        SERIF("serif", "С засечками", "Serif"),
        MONO("mono", "Моноширинные", "Monospace"),
        HANDWRITING("handwriting", "Рукописные", "Handwriting"),
        INSTALLED("installed", "Установленные", "Installed");

        val title: String
            get() = BalgramLocale.tr(titleRu, titleEn)
    }

    data class CatalogFont(
        val id: String,
        val displayName: String,
        val category: Category,
        private val subtitleRu: String,
        private val subtitleEn: String,
        val regularUrl: String,
        val italicUrl: String? = null,
        val boldUrl: String? = null,
        val fallbackRegularUrl: String? = null,
        val isVariable: Boolean = true
    ) {
        val subtitle: String
            get() = BalgramLocale.tr(subtitleRu, subtitleEn)
    }

    private const val GH_OFL = "https://raw.githubusercontent.com/google/fonts/main/ofl/"
    private const val GH_UFL = "https://raw.githubusercontent.com/google/fonts/main/ufl/"

    @JvmField
    val ENTRIES: List<CatalogFont> = listOf(
        CatalogFont(
            id = "google_sans",
            displayName = "Google Sans",
            category = Category.SANS,
            subtitleRu = "Без засечек • Фирменный шрифт Google",
            subtitleEn = "Sans-serif • Google signature font",
            regularUrl = "${GH_OFL}googlesans/GoogleSans%5BGRAD%2Copsz%2Cwght%5D.ttf",
            italicUrl = "${GH_OFL}googlesans/GoogleSans-Italic%5BGRAD%2Copsz%2Cwght%5D.ttf",
            fallbackRegularUrl = "https://raw.githubusercontent.com/hprobotic/Google-Sans-Font/master/GoogleSans-Regular.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "roboto",
            displayName = "Roboto",
            category = Category.SANS,
            subtitleRu = "Без засечек • Классический Android",
            subtitleEn = "Sans-serif • Classic Android font",
            regularUrl = "${GH_OFL}roboto/Roboto%5Bwdth%2Cwght%5D.ttf",
            italicUrl = "${GH_OFL}roboto/Roboto-Italic%5Bwdth%2Cwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "roboto_condensed",
            displayName = "Roboto Condensed",
            category = Category.SANS,
            subtitleRu = "Без засечек • Компактный узкий",
            subtitleEn = "Sans-serif • Compact & narrow",
            regularUrl = "${GH_OFL}robotocondensed/RobotoCondensed%5Bwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "roboto_flex",
            displayName = "Roboto Flex",
            category = Category.SANS,
            subtitleRu = "Без засечек • Вариативный нового поколения",
            subtitleEn = "Sans-serif • Next-gen variable font",
            regularUrl = "${GH_OFL}robotoflex/RobotoFlex%5BGRAD%2Copsz%2Cslnt%2Cwdth%2Cwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "inter",
            displayName = "Inter",
            category = Category.SANS,
            subtitleRu = "Без засечек • Эталон для интерфейсов",
            subtitleEn = "Sans-serif • Benchmark for UI design",
            regularUrl = "${GH_OFL}inter/Inter%5Bopsz%2Cwght%5D.ttf",
            italicUrl = "${GH_OFL}inter/Inter-Italic%5Bopsz%2Cwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "open_sans",
            displayName = "Open Sans",
            category = Category.SANS,
            subtitleRu = "Без засечек • Нейтральный и читаемый",
            subtitleEn = "Sans-serif • Neutral & readable",
            regularUrl = "${GH_OFL}opensans/OpenSans%5Bwdth%2Cwght%5D.ttf",
            italicUrl = "${GH_OFL}opensans/OpenSans-Italic%5Bwdth%2Cwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "montserrat",
            displayName = "Montserrat",
            category = Category.SANS,
            subtitleRu = "Без засечек • Выразительная геометрия",
            subtitleEn = "Sans-serif • Expressive geometric",
            regularUrl = "${GH_OFL}montserrat/Montserrat%5Bwght%5D.ttf",
            italicUrl = "${GH_OFL}montserrat/Montserrat-Italic%5Bwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "noto_sans",
            displayName = "Noto Sans",
            category = Category.SANS,
            subtitleRu = "Без засечек • Универсальный набор символов",
            subtitleEn = "Sans-serif • Universal character coverage",
            regularUrl = "${GH_OFL}notosans/NotoSans%5Bwdth%2Cwght%5D.ttf",
            italicUrl = "${GH_OFL}notosans/NotoSans-Italic%5Bwdth%2Cwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "noto_sans_jp",
            displayName = "Noto Sans JP",
            category = Category.SANS,
            subtitleRu = "Без засечек • Кириллица + японский",
            subtitleEn = "Sans-serif • Cyrillic + Japanese",
            regularUrl = "${GH_OFL}notosansjp/NotoSansJP%5Bwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "manrope",
            displayName = "Manrope",
            category = Category.SANS,
            subtitleRu = "Без засечек • Современный геометрический",
            subtitleEn = "Sans-serif • Modern geometric",
            regularUrl = "${GH_OFL}manrope/Manrope%5Bwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "golos_text",
            displayName = "Golos Text",
            category = Category.SANS,
            subtitleRu = "Без засечек • Создан для кириллицы",
            subtitleEn = "Sans-serif • Designed for Cyrillic",
            regularUrl = "${GH_OFL}golostext/GolosText%5Bwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "onest",
            displayName = "Onest",
            category = Category.SANS,
            subtitleRu = "Без засечек • Чистый гуманистический",
            subtitleEn = "Sans-serif • Clean humanist",
            regularUrl = "${GH_OFL}onest/Onest%5Bwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "rubik",
            displayName = "Rubik",
            category = Category.SANS,
            subtitleRu = "Без засечек • Мягкие скруглённые углы",
            subtitleEn = "Sans-serif • Soft rounded corners",
            regularUrl = "${GH_OFL}rubik/Rubik%5Bwght%5D.ttf",
            italicUrl = "${GH_OFL}rubik/Rubik-Italic%5Bwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "nunito",
            displayName = "Nunito",
            category = Category.SANS,
            subtitleRu = "Без засечек • Дружелюбный округлый",
            subtitleEn = "Sans-serif • Friendly & rounded",
            regularUrl = "${GH_OFL}nunito/Nunito%5Bwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "raleway",
            displayName = "Raleway",
            category = Category.SANS,
            subtitleRu = "Без засечек • Тонкий элегантный",
            subtitleEn = "Sans-serif • Thin & elegant",
            regularUrl = "${GH_OFL}raleway/Raleway%5Bwght%5D.ttf",
            italicUrl = "${GH_OFL}raleway/Raleway-Italic%5Bwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "ubuntu",
            displayName = "Ubuntu",
            category = Category.SANS,
            subtitleRu = "Без засечек • Фирменный Linux-стиль",
            subtitleEn = "Sans-serif • Signature Linux style",
            regularUrl = "${GH_UFL}ubuntu/Ubuntu-Regular.ttf",
            boldUrl = "${GH_UFL}ubuntu/Ubuntu-Bold.ttf",
            italicUrl = "${GH_UFL}ubuntu/Ubuntu-Italic.ttf",
            isVariable = false
        ),
        CatalogFont(
            id = "pt_sans",
            displayName = "PT Sans",
            category = Category.SANS,
            subtitleRu = "Без засечек • Классический русский шрифт",
            subtitleEn = "Sans-serif • Classic Russian typeface",
            regularUrl = "${GH_OFL}ptsans/PT_Sans-Web-Regular.ttf",
            boldUrl = "${GH_OFL}ptsans/PT_Sans-Web-Bold.ttf",
            italicUrl = "${GH_OFL}ptsans/PT_Sans-Web-Italic.ttf",
            isVariable = false
        ),
        CatalogFont(
            id = "ibm_plex_sans",
            displayName = "IBM Plex Sans",
            category = Category.SANS,
            subtitleRu = "Без засечек • Техничный неогротеск",
            subtitleEn = "Sans-serif • Technical neo-grotesk",
            regularUrl = "${GH_OFL}ibmplexsans/IBMPlexSans%5Bwdth%2Cwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "source_sans_3",
            displayName = "Source Sans 3",
            category = Category.SANS,
            subtitleRu = "Без засечек • Отличная читаемость от Adobe",
            subtitleEn = "Sans-serif • Highly legible by Adobe",
            regularUrl = "${GH_OFL}sourcesans3/SourceSans3%5Bwght%5D.ttf",
            italicUrl = "${GH_OFL}sourcesans3/SourceSans3-Italic%5Bwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "fira_sans",
            displayName = "Fira Sans",
            category = Category.SANS,
            subtitleRu = "Без засечек • Чёткий экранный гротеск",
            subtitleEn = "Sans-serif • Crisp screen grotesk",
            regularUrl = "${GH_OFL}firasans/FiraSans-Regular.ttf",
            boldUrl = "${GH_OFL}firasans/FiraSans-Bold.ttf",
            italicUrl = "${GH_OFL}firasans/FiraSans-Italic.ttf",
            isVariable = false
        ),
        CatalogFont(
            id = "arimo",
            displayName = "Arimo",
            category = Category.SANS,
            subtitleRu = "Без засечек • Метрический аналог Arial",
            subtitleEn = "Sans-serif • Metric-compatible with Arial",
            regularUrl = "${GH_OFL}arimo/Arimo%5Bwght%5D.ttf",
            italicUrl = "${GH_OFL}arimo/Arimo-Italic%5Bwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "oswald",
            displayName = "Oswald",
            category = Category.SANS,
            subtitleRu = "Без засечек • Плотный акцидентный",
            subtitleEn = "Sans-serif • Bold condensed display",
            regularUrl = "${GH_OFL}oswald/Oswald%5Bwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "comfortaa",
            displayName = "Comfortaa",
            category = Category.SANS,
            subtitleRu = "Без засечек • Округлый геометрический",
            subtitleEn = "Sans-serif • Rounded geometric",
            regularUrl = "${GH_OFL}comfortaa/Comfortaa%5Bwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "noto_serif",
            displayName = "Noto Serif",
            category = Category.SERIF,
            subtitleRu = "С засечками • Универсальная антиква",
            subtitleEn = "Serif • Universal text serif",
            regularUrl = "${GH_OFL}notoserif/NotoSerif%5Bwdth%2Cwght%5D.ttf",
            italicUrl = "${GH_OFL}notoserif/NotoSerif-Italic%5Bwdth%2Cwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "pt_serif",
            displayName = "PT Serif",
            category = Category.SERIF,
            subtitleRu = "С засечками • Классическая кириллица",
            subtitleEn = "Serif • Classic Cyrillic serif",
            regularUrl = "${GH_OFL}ptserif/PT_Serif-Web-Regular.ttf",
            boldUrl = "${GH_OFL}ptserif/PT_Serif-Web-Bold.ttf",
            italicUrl = "${GH_OFL}ptserif/PT_Serif-Web-Italic.ttf",
            isVariable = false
        ),
        CatalogFont(
            id = "playfair_display",
            displayName = "Playfair Display",
            category = Category.SERIF,
            subtitleRu = "С засечками • Контрастный журнальный",
            subtitleEn = "Serif • High-contrast editorial",
            regularUrl = "${GH_OFL}playfairdisplay/PlayfairDisplay%5Bwght%5D.ttf",
            italicUrl = "${GH_OFL}playfairdisplay/PlayfairDisplay-Italic%5Bwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "lora",
            displayName = "Lora",
            category = Category.SERIF,
            subtitleRu = "С засечками • Элегантный книжный",
            subtitleEn = "Serif • Elegant book typeface",
            regularUrl = "${GH_OFL}lora/Lora%5Bwght%5D.ttf",
            italicUrl = "${GH_OFL}lora/Lora-Italic%5Bwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "roboto_mono",
            displayName = "Roboto Mono",
            category = Category.MONO,
            subtitleRu = "Моноширинный • Чистый код и цифры",
            subtitleEn = "Monospace • Clean code & digits",
            regularUrl = "${GH_OFL}robotomono/RobotoMono%5Bwght%5D.ttf",
            italicUrl = "${GH_OFL}robotomono/RobotoMono-Italic%5Bwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "jetbrains_mono",
            displayName = "JetBrains Mono",
            category = Category.MONO,
            subtitleRu = "Моноширинный • Удобный для кода",
            subtitleEn = "Monospace • Crafted for coding",
            regularUrl = "${GH_OFL}jetbrainsmono/JetBrainsMono%5Bwght%5D.ttf",
            italicUrl = "${GH_OFL}jetbrainsmono/JetBrainsMono-Italic%5Bwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "fira_code",
            displayName = "Fira Code",
            category = Category.MONO,
            subtitleRu = "Моноширинный • Лигатуры и чёткость",
            subtitleEn = "Monospace • Crisp with ligatures",
            regularUrl = "${GH_OFL}firacode/FiraCode%5Bwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "caveat",
            displayName = "Caveat",
            category = Category.HANDWRITING,
            subtitleRu = "Рукописный • Живой маркер",
            subtitleEn = "Handwriting • Lively marker style",
            regularUrl = "${GH_OFL}caveat/Caveat%5Bwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "marck_script",
            displayName = "Marck Script",
            category = Category.HANDWRITING,
            subtitleRu = "Рукописный • Плавный кириллический курсив",
            subtitleEn = "Handwriting • Flowing Cyrillic script",
            regularUrl = "${GH_OFL}marckscript/MarckScript-Regular.ttf",
            isVariable = false
        ),
        CatalogFont(
            id = "pacifico",
            displayName = "Pacifico",
            category = Category.HANDWRITING,
            subtitleRu = "Рукописный • Кистевой ретро-стиль",
            subtitleEn = "Handwriting • Retro brush script",
            regularUrl = "${GH_OFL}pacifico/Pacifico-Regular.ttf",
            isVariable = false
        )
    )
}
