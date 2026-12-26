package com.balgram.pure.i18n

import org.telegram.messenger.LocaleController
import java.util.Locale

/**
 * Lightweight bilingual RU/EN localization helper for balGram Pure.
 * Checks Telegram's active locale first, falling back to system Locale.
 */
object BalgramLocale {

    @JvmStatic
    fun isRussian(): Boolean {
        try {
            val shortName = LocaleController.getInstance()?.currentLocaleInfo?.shortName
            if (!shortName.isNullOrBlank()) {
                return shortName.trim().lowercase(Locale.ROOT).startsWith("ru")
            }
        } catch (_: Throwable) {
        }
        return try {
            Locale.getDefault().language.lowercase(Locale.ROOT).startsWith("ru")
        } catch (_: Throwable) {
            true
        }
    }

    @JvmStatic
    fun tr(ru: String, en: String): String = if (isRussian()) ru else en

    @JvmStatic
    fun trFmt(ru: String, en: String, vararg args: Any?): String {
        val template = tr(ru, en)
        val locale = if (isRussian()) Locale.forLanguageTag("ru-RU") else Locale.US
        return try {
            String.format(locale, template, *args)
        } catch (_: Throwable) {
            template
        }
    }
}
