package com.balgram.pure.ui.fonts

import java.util.Locale

/**
 * Supported font weights/styles inside an installed balGram Pure font family.
 */
enum class FontWeight(
    val key: String,
    val title: String,
    val fileStem: String,
    val cssWeight: Int,
    val isItalic: Boolean
) {
    REGULAR("regular", "Обычный (Regular)", "regular", 400, false),
    MEDIUM("medium", "Средний (Medium)", "medium", 500, false),
    BOLD("bold", "Жирный (Bold)", "bold", 700, false),
    ITALIC("italic", "Курсив (Italic)", "italic", 400, true),
    MEDIUM_ITALIC("medium_italic", "Полужирный курсив", "medium_italic", 500, true);

    companion object {
        @JvmStatic
        fun fromKey(key: String?): FontWeight? =
            values().firstOrNull { it.key == key }

        @JvmStatic
        fun guessFromFileName(fileName: String): FontWeight {
            val lower = fileName.lowercase(Locale.ROOT)
                .replace('-', '_')
                .replace(' ', '_')
            val hasItalic = lower.contains("italic") || lower.contains("oblique")
            val hasBold = lower.contains("extrabold") ||
                lower.contains("semibold") ||
                lower.contains("demibold") ||
                lower.contains("bold") ||
                lower.contains("black") ||
                lower.contains("heavy")
            val hasMedium = lower.contains("medium") || lower.contains("_med")

            return when {
                hasItalic && (hasBold || hasMedium) -> MEDIUM_ITALIC
                hasItalic -> ITALIC
                hasBold -> BOLD
                hasMedium -> MEDIUM
                else -> REGULAR
            }
        }

        @JvmStatic
        fun fromAssetPath(assetPath: String?): FontWeight {
            if (assetPath.isNullOrEmpty()) return REGULAR
            val lower = assetPath.lowercase(Locale.ROOT)
            return when {
                lower.contains("mediumitalic") -> MEDIUM_ITALIC
                lower.contains("italic") -> ITALIC
                lower.contains("rextrabold") || lower.contains("rbold") || lower.contains("mw_bold") -> BOLD
                lower.contains("medium") -> MEDIUM
                else -> REGULAR
            }
        }
    }
}
