package com.balgram.pure.ui.fonts

import com.balgram.pure.i18n.BalgramLocale
import java.io.File

/**
 * Represents a validated custom font family stored in context.filesDir/fonts/<id>/.
 */
data class InstalledFontFamily(
    val id: String,
    val displayName: String,
    val source: String, // "local" or "google"
    val category: String, // "sans", "serif", "mono", "handwriting"
    val isVariable: Boolean,
    val directory: File,
    val variants: Map<FontWeight, File>
) {
    val variantCount: Int
        get() = if (isVariable) {
            if (variants.containsKey(FontWeight.ITALIC)) 5 else 4
        } else {
            variants.size
        }

    fun variantSummary(): String {
        if (isVariable) {
            return if (variants.containsKey(FontWeight.ITALIC)) {
                "Variable • Regular–Bold + Italic"
            } else {
                "Variable • Regular–Bold"
            }
        }
        val count = variants.size
        val enWord = if (count == 1) "weight" else "weights"
        val word = when {
            count % 10 == 1 && count % 100 != 11 -> BalgramLocale.tr("начертание", enWord)
            count % 10 in 2..4 && count % 100 !in 12..14 -> BalgramLocale.tr("начертания", enWord)
            else -> BalgramLocale.tr("начертаний", enWord)
        }
        return "$count $word"
    }

    fun bestFileFor(weight: FontWeight): File? {
        variants[weight]?.let { return it }
        return when (weight) {
            FontWeight.MEDIUM_ITALIC ->
                variants[FontWeight.ITALIC]
                    ?: variants[FontWeight.MEDIUM]
                    ?: variants[FontWeight.BOLD]
                    ?: variants[FontWeight.REGULAR]
                    ?: variants.values.firstOrNull()
            FontWeight.ITALIC ->
                variants[FontWeight.REGULAR]
                    ?: variants.values.firstOrNull()
            FontWeight.BOLD ->
                variants[FontWeight.MEDIUM]
                    ?: variants[FontWeight.REGULAR]
                    ?: variants.values.firstOrNull()
            FontWeight.MEDIUM ->
                variants[FontWeight.REGULAR]
                    ?: variants[FontWeight.BOLD]
                    ?: variants.values.firstOrNull()
            FontWeight.REGULAR ->
                variants[FontWeight.MEDIUM]
                    ?: variants.values.firstOrNull()
        }
    }
}
