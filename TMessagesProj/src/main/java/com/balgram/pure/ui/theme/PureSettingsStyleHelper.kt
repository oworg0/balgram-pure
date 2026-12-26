package com.balgram.pure.ui.theme

import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.drawable.Drawable
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.config.BalgramConfig.DesignStyle
import com.balgram.pure.config.BalgramConfig.SettingsIconStyle
import com.balgram.pure.i18n.BalgramLocale
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.R
import org.telegram.ui.ActionBar.SimpleTextView
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.AnimatedTextView

/**
 * Centralized visual styling helper unifying ALL Telegram system settings screens
 * (SettingsActivity, UserInfoActivity, ThemeActivity, PrivacySettingsActivity,
 * NotificationsSettingsActivity, DataSettingsActivity, FiltersSetupActivity,
 * SessionsActivity, LiteModeSettingsActivity, LanguageSelectActivity)
 * under the active balGram Pure palette, radius, and icon style.
 *
 * Strictly inactive (100% stock Telegram) when:
 * - "Единый стиль настроек Telegram" is turned OFF, OR
 * - design style is CLASSIC AND no PureTheme/accent override is active.
 */
object PureSettingsStyleHelper {

    private val hairlineDividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeWidth = 1f
        style = Paint.Style.STROKE
    }

    @JvmStatic
    fun isUnifiedSettingsActive(): Boolean {
        if (!BalgramConfig.isInitialized()) return false
        if (!BalgramConfig.isUnifiedTelegramSettingsStyle()) return false
        val isStockCombo = BalgramConfig.getDesignStyle() == DesignStyle.CLASSIC &&
            !PureThemeManager.isOverrideActive()
        return !isStockCombo
    }

    @JvmStatic
    fun shouldUseMinimalAccentIcons(): Boolean {
        return isUnifiedSettingsActive() &&
            BalgramConfig.getSettingsIconStyle() == SettingsIconStyle.MINIMAL_ACCENT
    }

    @JvmStatic
    fun adjustSectionRadiusPx(stockRadiusPx: Float): Float {
        if (!isUnifiedSettingsActive()) return stockRadiusPx
        if (PureUiStyleHelper.isOldClassic()) return 0f
        return AndroidUtilities.dpf2(BalgramConfig.getSectionCornerRadiusDp().toFloat())
    }

    @JvmStatic
    fun adjustSectionPaddingPx(stockPaddingPx: Int): Int {
        if (!isUnifiedSettingsActive()) return stockPaddingPx
        if (PureUiStyleHelper.isOldClassic()) return 0
        return if (stockPaddingPx > 0) stockPaddingPx else AndroidUtilities.dp(12f)
    }

    @JvmStatic
    fun getCardBackgroundColor(fallback: Int): Int {
        if (!isUnifiedSettingsActive()) return fallback
        return PureUiStyleHelper.getCardBackgroundColor()
    }

    @JvmStatic
    fun getScreenBackgroundColor(fallback: Int): Int {
        if (!isUnifiedSettingsActive()) return fallback
        return PureUiStyleHelper.getScreenBackgroundColor()
    }

    @JvmStatic
    fun getDividerColor(fallback: Int): Int {
        if (!isUnifiedSettingsActive()) return fallback
        val palette = PureThemeManager.getActivePalette()
        val isDark = PureThemeManager.isDarkThemeOverride() ?: Theme.isCurrentThemeDark()
        return if (palette != null) {
            PureThemePalette.withAlpha(palette.divider, if (isDark) 0xE6 else 0xCC)
        } else {
            PureThemePalette.withAlpha(
                Theme.getColor(Theme.key_windowBackgroundWhiteBlackText),
                if (isDark) 0x18 else 0x12
            )
        }
    }

    @JvmStatic
    fun getDividerPaint(fallback: Paint?): Paint {
        if (!isUnifiedSettingsActive()) {
            return fallback ?: Theme.dividerPaint
        }
        val base = Theme.getColor(Theme.key_divider)
        hairlineDividerPaint.color = getDividerColor(base)
        hairlineDividerPaint.strokeWidth = 1f
        return hairlineDividerPaint
    }

    @JvmStatic
    fun styleHeaderCell(textView: TextView?, animatedTextView: AnimatedTextView?) {
        if (!isUnifiedSettingsActive()) return
        val accent = PureThemeManager.getEffectiveAccentColor()
        textView?.setTextColor(accent)
        animatedTextView?.setTextColor(accent)
    }

    @JvmStatic
    fun styleTextInfoPrivacyCell(cell: View?, textView: TextView?) {
        if (!isUnifiedSettingsActive() || cell == null) return
        val secondary = PureThemeManager.getActivePalette()?.textSecondary
            ?: Theme.getColor(Theme.key_windowBackgroundWhiteGrayText4)
        textView?.setTextColor(secondary)
    }

    @JvmStatic
    fun styleTextCheckCell(textView: TextView?, valueTextView: TextView?) {
        if (!isUnifiedSettingsActive()) return
        val p = PureThemeManager.getActivePalette() ?: return
        textView?.setTextColor(p.textPrimary)
        valueTextView?.setTextColor(p.textSecondary)
    }

    @JvmStatic
    fun styleTextSettingsCell(textView: TextView?, valueTextView: AnimatedTextView?) {
        if (!isUnifiedSettingsActive()) return
        val p = PureThemeManager.getActivePalette() ?: return
        textView?.setTextColor(p.textPrimary)
        valueTextView?.setTextColor(PureThemeManager.getEffectiveAccentColor())
    }

    @JvmStatic
    fun styleTextCell(
        textView: SimpleTextView?,
        subtitleView: SimpleTextView?,
        valueTextView: AnimatedTextView?
    ) {
        if (!isUnifiedSettingsActive()) return
        val p = PureThemeManager.getActivePalette() ?: return
        textView?.setTextColor(p.textPrimary)
        subtitleView?.setTextColor(p.textSecondary)
        valueTextView?.setTextColor(PureThemeManager.getEffectiveAccentColor())
    }

    /**
     * Styles icons inside SettingsActivity.SettingCell:
     * - When unified + minimal accent icons: soft tinted rounded box matching BalgramPureSettingsActivity hub.
     * - When Old Classic: flat borderless monochrome icon (existing behavior).
     * - When stock: leaves gradient drawable untouched.
     *
     * Returns true when custom styling was applied (caller skips stock gradient setup).
     */
    @JvmStatic
    fun applySettingsCellIconStyle(
        iconLayout: FrameLayout,
        iconView: ImageView,
        iconRes: Int,
        isBalgramRow: Boolean,
        resourcesProvider: Theme.ResourcesProvider?
    ): Boolean {
        if (PureUiStyleHelper.shouldDisableSettingCellIconBackground()) {
            iconLayout.background = null
            iconView.setPadding(0, 0, 0, 0)
            iconView.setImageResource(if (isBalgramRow) R.drawable.balgram_logo_mark else iconRes)
            val tint = if (isBalgramRow) {
                PureThemeManager.getEffectiveAccentColor()
            } else {
                Theme.getColor(Theme.key_windowBackgroundWhiteGrayIcon, resourcesProvider)
            }
            iconView.setColorFilter(tint, PorterDuff.Mode.SRC_IN)
            return true
        }

        if (!isUnifiedSettingsActive()) {
            return false
        }

        val accent = PureThemeManager.getEffectiveAccentColor()
        val isDark = PureThemeManager.isDarkThemeOverride() ?: (resourcesProvider?.isDark ?: Theme.isCurrentThemeDark())

        if (isBalgramRow) {
            iconView.setImageResource(R.drawable.balgram_logo_mark)
            val pad = AndroidUtilities.dp(5f)
            iconView.setPadding(pad, pad, pad, pad)
            if (shouldUseMinimalAccentIcons()) {
                val bg = PureDrawableFactory.createRoundedRect(accent, 9f)
                iconLayout.background = bg
                iconView.setColorFilter(PureThemeManager.getOnAccentColor(accent), PorterDuff.Mode.SRC_IN)
            } else {
                val bg = PureDrawableFactory.createRoundedRect(accent, 10f)
                iconLayout.background = bg
                iconView.setColorFilter(PureThemeManager.getOnAccentColor(accent), PorterDuff.Mode.SRC_IN)
            }
            return true
        }

        iconView.setPadding(0, 0, 0, 0)
        if (!shouldUseMinimalAccentIcons()) {
            return false
        }

        val pad = AndroidUtilities.dp(4f)
        iconView.setPadding(pad, pad, pad, pad)
        val badgeBg = PureThemePalette.withAlpha(accent, if (isDark) 0x26 else 0x16)
        iconLayout.background = PureDrawableFactory.createRoundedRect(badgeBg, 9f)
        iconView.setImageResource(iconRes)
        iconView.setColorFilter(accent, PorterDuff.Mode.SRC_IN)
        return true
    }

    @JvmStatic
    fun applySettingsCellTextStyle(
        titleView: TextView,
        subtitleView: TextView,
        valueView: TextView,
        isBalgramRow: Boolean,
        resourcesProvider: Theme.ResourcesProvider?
    ) {
        if (isBalgramRow) {
            titleView.typeface = AndroidUtilities.bold()
            subtitleView.maxLines = 1
            subtitleView.ellipsize = android.text.TextUtils.TruncateAt.END
            if (isUnifiedSettingsActive() || PureUiStyleHelper.isOldClassic()) {
                titleView.setTextColor(PureThemeManager.getEffectiveAccentColor())
            } else {
                titleView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText, resourcesProvider))
            }
        } else {
            titleView.typeface = android.graphics.Typeface.DEFAULT
            titleView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText, resourcesProvider))
        }
        subtitleView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText, resourcesProvider))
        valueView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteValueText, resourcesProvider))
    }

    @JvmStatic
    fun getBalgramRowSubtitle(): String {
        return if (com.balgram.pure.network.TgWsProxyManager.isActivelyRouting()) {
            BalgramLocale.tr("Прокси активен", "Proxy active")
        } else {
            BalgramLocale.tr("Темы, приватность, AI и сеть", "Themes, privacy, AI & network")
        }
    }
}
