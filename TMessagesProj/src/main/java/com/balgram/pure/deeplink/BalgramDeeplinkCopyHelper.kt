package com.balgram.pure.deeplink

import android.content.Context
import android.view.HapticFeedbackConstants
import android.view.View
import android.widget.Toast
import com.balgram.pure.i18n.BalgramLocale
import org.telegram.messenger.AndroidUtilities
import java.util.Locale

/**
 * Builds and copies canonical `balgram://settings/<path>` deeplinks.
 *
 * Pure URI normalization and formatting helpers have no Android framework
 * dependencies so they can be verified directly on the JVM.
 */
object BalgramDeeplinkCopyHelper {

    const val SETTINGS_SCHEME_PREFIX = "balgram://settings/"
    const val DEFAULT_FALLBACK_PATH = "hub"

    private val ALLOWED_PATH_REGEX = Regex("^[a-z0-9_/-]+$")
    private val STRIP_PREFIXES = listOf(
        "balgram://settings/",
        "tg://balgram/settings/",
        "balgram://",
        "tg://balgram/"
    )

    /**
     * Normalizes a raw settings route or deeplink into a canonical lowercase path
     * suitable for `balgram://settings/<path>`, or returns `null` if invalid/unsafe.
     */
    @JvmStatic
    fun normalizeSettingsPath(rawPath: String?): String? {
        if (rawPath.isNullOrBlank()) return null
        var value = rawPath.trim()

        // Strip known deeplink prefixes (case-insensitive).
        val lowerStart = value.lowercase(Locale.ROOT)
        for (prefix in STRIP_PREFIXES) {
            if (lowerStart.startsWith(prefix)) {
                value = value.substring(prefix.length)
                break
            }
        }

        // Drop any query or fragment component.
        val queryIdx = value.indexOf('?')
        if (queryIdx >= 0) value = value.substring(0, queryIdx)
        val fragIdx = value.indexOf('#')
        if (fragIdx >= 0) value = value.substring(0, fragIdx)

        val cleaned = value
            .trim()
            .lowercase(Locale.ROOT)
            .replace(Regex("/+"), "/")
            .trim('/')

        if (cleaned.isEmpty()) return null
        if (cleaned.contains("..")) return null
        if (!ALLOWED_PATH_REGEX.matches(cleaned)) return null
        return cleaned
    }

    /**
     * Formats a canonical `balgram://settings/<path>` URI string, or returns `null`
     * if [rawPath] is blank or invalid.
     */
    @JvmStatic
    fun buildSettingsLink(rawPath: String?): String? {
        val normalized = normalizeSettingsPath(rawPath) ?: return null
        return SETTINGS_SCHEME_PREFIX + normalized
    }

    @JvmStatic
    @JvmOverloads
    fun buildSettingsLinkOrDefault(
        rawPath: String?,
        fallbackPath: String = DEFAULT_FALLBACK_PATH
    ): String {
        buildSettingsLink(rawPath)?.let { return it }
        return buildSettingsLink(fallbackPath) ?: (SETTINGS_SCHEME_PREFIX + DEFAULT_FALLBACK_PATH)
    }

    /**
     * Copies a canonical `balgram://settings/<path>` link to the clipboard with a
     * localized confirmation Toast. Returns `true` if a valid link was copied.
     */
    @JvmStatic
    @JvmOverloads
    fun copySettingsLink(
        context: Context?,
        rawPath: String?,
        showLinkInToast: Boolean = false
    ): Boolean {
        if (context == null) return false
        val link = buildSettingsLink(rawPath) ?: return false
        AndroidUtilities.addToClipboard(link)
        val message = if (showLinkInToast) {
            BalgramLocale.trFmt("Ссылка скопирована: %s", "Link copied: %s", link)
        } else {
            BalgramLocale.tr("Ссылка на настройку скопирована", "Setting link copied")
        }
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        return true
    }

    /**
     * Attaches a long-press listener on [view] to copy its canonical
     * `balgram://settings/<path>` deeplink with haptic feedback.
     */
    @JvmStatic
    @JvmOverloads
    fun attachCopyLinkOnLongClick(
        view: View?,
        rawPath: String?,
        showLinkInToast: Boolean = false
    ): View? {
        if (view == null) return null
        if (buildSettingsLink(rawPath) == null) return view
        view.isLongClickable = true
        view.setOnLongClickListener { v ->
            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            copySettingsLink(v.context, rawPath, showLinkInToast)
        }
        return view
    }
}
