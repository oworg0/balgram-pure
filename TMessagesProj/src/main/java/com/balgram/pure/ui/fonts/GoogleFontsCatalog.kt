package com.balgram.pure.ui.fonts

/**
 * Curated catalog of 33 verified Cyrillic-supporting fonts from Google Fonts (official GitHub raw).
 * Variable fonts automatically support Regular/Medium/Bold weights on Android 8.0+.
 */
object GoogleFontsCatalog {

    enum class Category(val key: String, val title: String) {
        ALL("all", "Все"),
        SANS("sans", "Без засечек"),
        SERIF("serif", "С засечками"),
        MONO("mono", "Моноширинные"),
        HANDWRITING("handwriting", "Рукописные"),
        INSTALLED("installed", "Установленные")
    }

    data class CatalogFont(
        val id: String,
        val displayName: String,
        val category: Category,
        val subtitle: String,
        val regularUrl: String,
        val italicUrl: String? = null,
        val boldUrl: String? = null,
        val fallbackRegularUrl: String? = null,
        val isVariable: Boolean = true
    )

    private const val GH_OFL = "https://raw.githubusercontent.com/google/fonts/main/ofl/"
    private const val GH_UFL = "https://raw.githubusercontent.com/google/fonts/main/ufl/"

    @JvmField
    val ENTRIES: List<CatalogFont> = listOf(
        CatalogFont(
            id = "google_sans",
            displayName = "Google Sans",
            category = Category.SANS,
            subtitle = "Без засечек • Фирменный шрифт Google",
            regularUrl = "${GH_OFL}googlesans/GoogleSans%5BGRAD%2Copsz%2Cwght%5D.ttf",
            italicUrl = "${GH_OFL}googlesans/GoogleSans-Italic%5BGRAD%2Copsz%2Cwght%5D.ttf",
            fallbackRegularUrl = "https://raw.githubusercontent.com/hprobotic/Google-Sans-Font/master/GoogleSans-Regular.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "roboto",
            displayName = "Roboto",
            category = Category.SANS,
            subtitle = "Без засечек • Классический Android",
            regularUrl = "${GH_OFL}roboto/Roboto%5Bwdth%2Cwght%5D.ttf",
            italicUrl = "${GH_OFL}roboto/Roboto-Italic%5Bwdth%2Cwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "roboto_condensed",
            displayName = "Roboto Condensed",
            category = Category.SANS,
            subtitle = "Без засечек • Компактный узкий",
            regularUrl = "${GH_OFL}robotocondensed/RobotoCondensed%5Bwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "roboto_flex",
            displayName = "Roboto Flex",
            category = Category.SANS,
            subtitle = "Без засечек • Вариативный нового поколения",
            regularUrl = "${GH_OFL}robotoflex/RobotoFlex%5BGRAD%2Copsz%2Cslnt%2Cwdth%2Cwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "inter",
            displayName = "Inter",
            category = Category.SANS,
            subtitle = "Без засечек • Эталон для интерфейсов",
            regularUrl = "${GH_OFL}inter/Inter%5Bopsz%2Cwght%5D.ttf",
            italicUrl = "${GH_OFL}inter/Inter-Italic%5Bopsz%2Cwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "open_sans",
            displayName = "Open Sans",
            category = Category.SANS,
            subtitle = "Без засечек • Нейтральный и читаемый",
            regularUrl = "${GH_OFL}opensans/OpenSans%5Bwdth%2Cwght%5D.ttf",
            italicUrl = "${GH_OFL}opensans/OpenSans-Italic%5Bwdth%2Cwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "montserrat",
            displayName = "Montserrat",
            category = Category.SANS,
            subtitle = "Без засечек • Выразительная геометрия",
            regularUrl = "${GH_OFL}montserrat/Montserrat%5Bwght%5D.ttf",
            italicUrl = "${GH_OFL}montserrat/Montserrat-Italic%5Bwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "noto_sans",
            displayName = "Noto Sans",
            category = Category.SANS,
            subtitle = "Без засечек • Универсальный набор символов",
            regularUrl = "${GH_OFL}notosans/NotoSans%5Bwdth%2Cwght%5D.ttf",
            italicUrl = "${GH_OFL}notosans/NotoSans-Italic%5Bwdth%2Cwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "noto_sans_jp",
            displayName = "Noto Sans JP",
            category = Category.SANS,
            subtitle = "Без засечек • Кириллица + японский",
            regularUrl = "${GH_OFL}notosansjp/NotoSansJP%5Bwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "manrope",
            displayName = "Manrope",
            category = Category.SANS,
            subtitle = "Без засечек • Современный геометрический",
            regularUrl = "${GH_OFL}manrope/Manrope%5Bwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "golos_text",
            displayName = "Golos Text",
            category = Category.SANS,
            subtitle = "Без засечек • Создан для кириллицы",
            regularUrl = "${GH_OFL}golostext/GolosText%5Bwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "onest",
            displayName = "Onest",
            category = Category.SANS,
            subtitle = "Без засечек • Чистый гуманистический",
            regularUrl = "${GH_OFL}onest/Onest%5Bwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "rubik",
            displayName = "Rubik",
            category = Category.SANS,
            subtitle = "Без засечек • Мягкие скруглённые углы",
            regularUrl = "${GH_OFL}rubik/Rubik%5Bwght%5D.ttf",
            italicUrl = "${GH_OFL}rubik/Rubik-Italic%5Bwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "nunito",
            displayName = "Nunito",
            category = Category.SANS,
            subtitle = "Без засечек • Дружелюбный округлый",
            regularUrl = "${GH_OFL}nunito/Nunito%5Bwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "raleway",
            displayName = "Raleway",
            category = Category.SANS,
            subtitle = "Без засечек • Тонкий элегантный",
            regularUrl = "${GH_OFL}raleway/Raleway%5Bwght%5D.ttf",
            italicUrl = "${GH_OFL}raleway/Raleway-Italic%5Bwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "ubuntu",
            displayName = "Ubuntu",
            category = Category.SANS,
            subtitle = "Без засечек • Фирменный Linux-стиль",
            regularUrl = "${GH_UFL}ubuntu/Ubuntu-Regular.ttf",
            boldUrl = "${GH_UFL}ubuntu/Ubuntu-Bold.ttf",
            italicUrl = "${GH_UFL}ubuntu/Ubuntu-Italic.ttf",
            isVariable = false
        ),
        CatalogFont(
            id = "pt_sans",
            displayName = "PT Sans",
            category = Category.SANS,
            subtitle = "Без засечек • Классический русский шрифт",
            regularUrl = "${GH_OFL}ptsans/PT_Sans-Web-Regular.ttf",
            boldUrl = "${GH_OFL}ptsans/PT_Sans-Web-Bold.ttf",
            italicUrl = "${GH_OFL}ptsans/PT_Sans-Web-Italic.ttf",
            isVariable = false
        ),
        CatalogFont(
            id = "ibm_plex_sans",
            displayName = "IBM Plex Sans",
            category = Category.SANS,
            subtitle = "Без засечек • Техничный неогротеск",
            regularUrl = "${GH_OFL}ibmplexsans/IBMPlexSans%5Bwdth%2Cwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "source_sans_3",
            displayName = "Source Sans 3",
            category = Category.SANS,
            subtitle = "Без засечек • Отличная читаемость от Adobe",
            regularUrl = "${GH_OFL}sourcesans3/SourceSans3%5Bwght%5D.ttf",
            italicUrl = "${GH_OFL}sourcesans3/SourceSans3-Italic%5Bwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "fira_sans",
            displayName = "Fira Sans",
            category = Category.SANS,
            subtitle = "Без засечек • Чёткий экранный гротеск",
            regularUrl = "${GH_OFL}firasans/FiraSans-Regular.ttf",
            boldUrl = "${GH_OFL}firasans/FiraSans-Bold.ttf",
            italicUrl = "${GH_OFL}firasans/FiraSans-Italic.ttf",
            isVariable = false
        ),
        CatalogFont(
            id = "arimo",
            displayName = "Arimo",
            category = Category.SANS,
            subtitle = "Без засечек • Метрический аналог Arial",
            regularUrl = "${GH_OFL}arimo/Arimo%5Bwght%5D.ttf",
            italicUrl = "${GH_OFL}arimo/Arimo-Italic%5Bwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "oswald",
            displayName = "Oswald",
            category = Category.SANS,
            subtitle = "Без засечек • Плотный акцидентный",
            regularUrl = "${GH_OFL}oswald/Oswald%5Bwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "comfortaa",
            displayName = "Comfortaa",
            category = Category.SANS,
            subtitle = "Без засечек • Округлый геометрический",
            regularUrl = "${GH_OFL}comfortaa/Comfortaa%5Bwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "noto_serif",
            displayName = "Noto Serif",
            category = Category.SERIF,
            subtitle = "С засечками • Универсальная антиква",
            regularUrl = "${GH_OFL}notoserif/NotoSerif%5Bwdth%2Cwght%5D.ttf",
            italicUrl = "${GH_OFL}notoserif/NotoSerif-Italic%5Bwdth%2Cwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "pt_serif",
            displayName = "PT Serif",
            category = Category.SERIF,
            subtitle = "С засечками • Классическая кириллица",
            regularUrl = "${GH_OFL}ptserif/PT_Serif-Web-Regular.ttf",
            boldUrl = "${GH_OFL}ptserif/PT_Serif-Web-Bold.ttf",
            italicUrl = "${GH_OFL}ptserif/PT_Serif-Web-Italic.ttf",
            isVariable = false
        ),
        CatalogFont(
            id = "playfair_display",
            displayName = "Playfair Display",
            category = Category.SERIF,
            subtitle = "С засечками • Контрастный журнальный",
            regularUrl = "${GH_OFL}playfairdisplay/PlayfairDisplay%5Bwght%5D.ttf",
            italicUrl = "${GH_OFL}playfairdisplay/PlayfairDisplay-Italic%5Bwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "lora",
            displayName = "Lora",
            category = Category.SERIF,
            subtitle = "С засечками • Элегантный книжный",
            regularUrl = "${GH_OFL}lora/Lora%5Bwght%5D.ttf",
            italicUrl = "${GH_OFL}lora/Lora-Italic%5Bwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "roboto_mono",
            displayName = "Roboto Mono",
            category = Category.MONO,
            subtitle = "Моноширинный • Чистый код и цифры",
            regularUrl = "${GH_OFL}robotomono/RobotoMono%5Bwght%5D.ttf",
            italicUrl = "${GH_OFL}robotomono/RobotoMono-Italic%5Bwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "jetbrains_mono",
            displayName = "JetBrains Mono",
            category = Category.MONO,
            subtitle = "Моноширинный • Удобный для кода",
            regularUrl = "${GH_OFL}jetbrainsmono/JetBrainsMono%5Bwght%5D.ttf",
            italicUrl = "${GH_OFL}jetbrainsmono/JetBrainsMono-Italic%5Bwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "fira_code",
            displayName = "Fira Code",
            category = Category.MONO,
            subtitle = "Моноширинный • Лигатуры и чёткость",
            regularUrl = "${GH_OFL}firacode/FiraCode%5Bwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "caveat",
            displayName = "Caveat",
            category = Category.HANDWRITING,
            subtitle = "Рукописный • Живой маркер",
            regularUrl = "${GH_OFL}caveat/Caveat%5Bwght%5D.ttf",
            isVariable = true
        ),
        CatalogFont(
            id = "marck_script",
            displayName = "Marck Script",
            category = Category.HANDWRITING,
            subtitle = "Рукописный • Плавный кириллический курсив",
            regularUrl = "${GH_OFL}marckscript/MarckScript-Regular.ttf",
            isVariable = false
        ),
        CatalogFont(
            id = "pacifico",
            displayName = "Pacifico",
            category = Category.HANDWRITING,
            subtitle = "Рукописный • Кистевой ретро-стиль",
            regularUrl = "${GH_OFL}pacifico/Pacifico-Regular.ttf",
            isVariable = false
        )
    )
}
