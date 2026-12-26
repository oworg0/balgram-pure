package com.balgram.pure.ui.theme

import android.content.Context
import android.util.SparseIntArray
import androidx.core.graphics.ColorUtils
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.config.BalgramConfig.DesignStyle
import com.balgram.pure.config.BalgramConfig.PureThemeMode
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.NotificationCenter
import org.telegram.messenger.UserConfig
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.LaunchActivity

/**
 * Single fast entry point hooked from Theme.getColor / Theme.getCurrentColor /
 * Theme.isCurrentThemeDark / ChatActivity.ThemeDelegate.
 * In CLASSIC + SYSTEM + no custom accent, returns stock Telegram colors with zero allocations.
 */
object PureThemeManager {

    @Volatile
    private var active: Boolean = false

    @Volatile
    private var currentPalette: PureThemePalette? = null

    @Volatile
    private var colorMap: SparseIntArray = SparseIntArray()

    @Volatile
    private var cachedStyle: DesignStyle = DesignStyle.CLASSIC

    @Volatile
    private var cachedMode: PureThemeMode = PureThemeMode.SYSTEM

    @Volatile
    private var cachedAccent: Int = 0

    @Volatile
    private var initialized: Boolean = false

    private val lock = Any()

    @JvmStatic
    fun init() {
        if (initialized) return
        synchronized(lock) {
            if (initialized) return
            if (!BalgramConfig.isInitialized()) return
            BalgramConfig.addListener { key ->
                when (key) {
                    BalgramConfig.KEY_DESIGN_STYLE,
                    BalgramConfig.KEY_PURE_THEME_MODE,
                    BalgramConfig.KEY_ACCENT_COLOR -> rebuildCacheLocked()
                }
            }
            rebuildCacheLocked()
            initialized = true
        }
    }

    @JvmStatic
    fun refreshCache() {
        if (!BalgramConfig.isInitialized()) return
        synchronized(lock) {
            rebuildCacheLocked()
            initialized = true
        }
    }

    private fun rebuildCacheLocked() {
        val style = BalgramConfig.getDesignStyle()
        val mode = BalgramConfig.getPureThemeMode()
        val rawAccent = BalgramConfig.getAccentColorOverride()
        val accentOverride = if (mode == PureThemeMode.EMERALD) 0 else rawAccent

        cachedStyle = style
        cachedMode = mode
        cachedAccent = accentOverride

        val palette = PureThemePalette.resolve(mode, style, accentOverride)
        currentPalette = palette

        val map = SparseIntArray(192)
        if (palette != null) {
            populateFullPalette(map, palette)
            active = true
        } else if (accentOverride != 0) {
            populateAccentOnly(map, accentOverride or 0xFF000000.toInt())
            active = true
        } else {
            active = false
        }
        colorMap = map
    }

    @JvmStatic
    fun isOverrideActive(): Boolean {
        if (!initialized && BalgramConfig.isInitialized()) init()
        return active
    }

    @JvmStatic
    fun getActivePalette(): PureThemePalette? {
        if (!initialized && BalgramConfig.isInitialized()) init()
        return currentPalette
    }

    @JvmStatic
    fun isDarkThemeOverride(): Boolean? {
        if (!initialized && BalgramConfig.isInitialized()) init()
        val palette = currentPalette ?: return null
        return palette.isDark
    }

    @JvmStatic
    fun getColorOverride(key: Int, originalColor: Int): Int {
        if (!initialized) {
            if (!BalgramConfig.isInitialized()) return originalColor
            init()
        }
        if (!active) return originalColor
        val map = colorMap
        val idx = map.indexOfKey(key)
        return if (idx >= 0) map.valueAt(idx) else originalColor
    }

    @JvmStatic
    fun getEffectiveAccentColor(): Int {
        if (!initialized && BalgramConfig.isInitialized()) init()
        val override = cachedAccent
        if (override != 0) return override or 0xFF000000.toInt()
        val palette = currentPalette
        if (palette != null) return palette.accent
        return Theme.getColor(Theme.key_windowBackgroundWhiteBlueText4)
    }

    @JvmStatic
    fun getOnAccentColor(accentColor: Int = getEffectiveAccentColor()): Int {
        val palette = currentPalette
        if (palette != null && accentColor == palette.accent) return palette.onAccent
        return PureThemePalette.contrastOnColor(accentColor)
    }

    private fun populateAccentKeys(map: SparseIntArray, accent: Int, onAccent: Int) {
        val pressed = PureThemePalette.mix(accent, 0xFF000000.toInt(), 0.16f)
        val soft = PureThemePalette.withAlpha(accent, 0x26)

        map.put(Theme.key_telegram_color, accent)
        map.put(Theme.key_telegram_color_text, onAccent)
        map.put(Theme.key_telegram_color_dialogsLogo, accent)

        map.put(Theme.key_glass_tabSelected, accent)
        map.put(Theme.key_glass_tabSelectedText, accent)

        map.put(Theme.key_windowBackgroundWhiteBlueText, accent)
        map.put(Theme.key_windowBackgroundWhiteBlueText2, accent)
        map.put(Theme.key_windowBackgroundWhiteBlueText3, accent)
        map.put(Theme.key_windowBackgroundWhiteBlueText4, accent)
        map.put(Theme.key_windowBackgroundWhiteBlueText5, accent)
        map.put(Theme.key_windowBackgroundWhiteBlueText6, accent)
        map.put(Theme.key_windowBackgroundWhiteBlueText7, accent)
        map.put(Theme.key_windowBackgroundWhiteBlueHeader, accent)
        map.put(Theme.key_windowBackgroundWhiteBlueButton, accent)
        map.put(Theme.key_windowBackgroundWhiteBlueIcon, accent)
        map.put(Theme.key_windowBackgroundWhiteValueText, accent)
        map.put(Theme.key_windowBackgroundWhiteLinkText, accent)
        map.put(Theme.key_windowBackgroundWhiteLinkSelection, soft)
        map.put(Theme.key_windowBackgroundChecked, accent)
        map.put(Theme.key_windowBackgroundCheckText, onAccent)
        map.put(Theme.key_windowBackgroundWhiteInputFieldActivated, accent)

        map.put(Theme.key_switchTrackChecked, accent)
        map.put(Theme.key_switchTrackBlueChecked, accent)
        map.put(Theme.key_switch2TrackChecked, accent)
        map.put(Theme.key_switchTrackBlueSelectorChecked, soft)
        map.put(Theme.key_radioBackgroundChecked, accent)
        map.put(Theme.key_checkbox, accent)
        map.put(Theme.key_checkboxCheck, onAccent)
        map.put(Theme.key_checkboxSquareBackground, accent)
        map.put(Theme.key_checkboxSquareCheck, onAccent)
        map.put(Theme.key_progressCircle, accent)

        map.put(Theme.key_dialogTextBlue, accent)
        map.put(Theme.key_dialogTextBlue2, accent)
        map.put(Theme.key_dialogTextBlue4, accent)
        map.put(Theme.key_dialogTextLink, accent)
        map.put(Theme.key_dialogButton, accent)
        map.put(Theme.key_featuredStickers_addButton, accent)
        map.put(Theme.key_featuredStickers_addButton2, accent)
        map.put(Theme.key_featuredStickers_addButtonPressed, pressed)
        map.put(Theme.key_featuredStickers_buttonText, onAccent)
        map.put(Theme.key_featuredStickers_buttonProgress, onAccent)
        map.put(Theme.key_featuredStickers_addedIcon, accent)
        map.put(Theme.key_featuredStickers_removeButtonText, accent)
        map.put(Theme.key_buttonNeutral, PureThemePalette.withAlpha(accent, 0x1E))
        map.put(Theme.key_buttonNeutralText, accent)

        map.put(Theme.key_actionBarTabActiveText, accent)
        map.put(Theme.key_actionBarTabLine, accent)

        map.put(Theme.key_chats_actionBackground, accent)
        map.put(Theme.key_chats_actionPressedBackground, pressed)
        map.put(Theme.key_chats_actionIcon, onAccent)
        map.put(Theme.key_chats_unreadCounter, accent)
        map.put(Theme.key_chats_unreadCounterText, onAccent)
        map.put(Theme.key_chats_onlineCircle, accent)
        map.put(Theme.key_chats_sentCheck, accent)
        map.put(Theme.key_chats_sentReadCheck, accent)
        map.put(Theme.key_chats_tabUnreadActiveBackground, accent)
        map.put(Theme.key_chats_verifiedBackground, accent)
        map.put(Theme.key_chats_verifiedCheck, onAccent)
        map.put(Theme.key_profile_verifiedBackground, accent)
        map.put(Theme.key_profile_verifiedCheck, onAccent)

        map.put(Theme.key_chat_messagePanelSend, accent)
        map.put(Theme.key_chat_topPanelTitle, accent)
        map.put(Theme.key_chat_topPanelLine, accent)
        map.put(Theme.key_chat_replyPanelLine, accent)
        map.put(Theme.key_chat_replyPanelName, accent)
        map.put(Theme.key_chat_messageLinkIn, accent)
        map.put(Theme.key_chat_emojiPanelIconSelected, accent)
        map.put(Theme.key_chat_emojiPanelStickerPackSelectorLine, accent)
        map.put(Theme.key_chat_emojiPanelStickerSetNameHighlight, accent)
        map.put(Theme.key_profile_actionBackground, accent)
        map.put(Theme.key_profile_actionPressedBackground, pressed)
        map.put(Theme.key_profile_actionIcon, onAccent)
    }

    private fun populateAccentOnly(map: SparseIntArray, accent: Int) {
        val onAccent = PureThemePalette.contrastOnColor(accent)
        populateAccentKeys(map, accent, onAccent)

        // When user sets a custom accent on System theme, also tint outgoing bubbles
        // and disable theme gradients so bubbles don't stay stuck in stock blue.
        val isSystemDark = try {
            val theme = Theme.getActiveTheme()
            theme != null && theme.isDark
        } catch (_: Throwable) {
            false
        }
        val baseSurface = if (isSystemDark) 0xFF18222D.toInt() else 0xFFFFFFFF.toInt()
        val outBubble = PureThemePalette.mix(baseSurface, accent, if (isSystemDark) 0.42f else 0.18f)
        val outSelected = PureThemePalette.mix(outBubble, if (isSystemDark) 0xFFFFFFFF.toInt() else 0xFF000000.toInt(), 0.10f)
        val outText = if (ColorUtils.calculateLuminance(outBubble) > 0.54) 0xFF0B0B0C.toInt() else 0xFFFFFFFF.toInt()
        val outSecondary = if (outText == 0xFF0B0B0C.toInt()) 0xFF4B5563.toInt() else 0xB8FFFFFF.toInt()
        val outCheck = if (ColorUtils.calculateLuminance(outBubble) > 0.54) PureThemePalette.mix(accent, 0xFF000000.toInt(), 0.15f) else PureThemePalette.mix(accent, 0xFFFFFFFF.toInt(), 0.25f)

        map.put(Theme.key_chat_outBubble, outBubble)
        map.put(Theme.key_chat_outBubbleSelected, outSelected)
        map.put(Theme.key_chat_outBubbleSelectedOverlay, if (isSystemDark) 0x26FFFFFF else 0x1A000000)
        map.put(Theme.key_chat_outBubbleGradient1, 0)
        map.put(Theme.key_chat_outBubbleGradient2, 0)
        map.put(Theme.key_chat_outBubbleGradient3, 0)
        map.put(Theme.key_chat_outBubbleGradientAnimated, 0)
        map.put(Theme.key_chat_outBubbleGradientSelectedOverlay, if (isSystemDark) 0x26FFFFFF else 0x1A000000)
        map.put(Theme.key_chat_outBubbleShadow, 0)
        map.put(Theme.key_chat_messageTextOut, outText)
        map.put(Theme.key_chat_messageLinkOut, outCheck)
        map.put(Theme.key_chat_outTimeText, outSecondary)
        map.put(Theme.key_chat_outTimeSelectedText, outSecondary)
        map.put(Theme.key_chat_outViews, outSecondary)
        map.put(Theme.key_chat_outViewsSelected, outSecondary)
        map.put(Theme.key_chat_outSentCheck, outCheck)
        map.put(Theme.key_chat_outSentCheckRead, outCheck)
        map.put(Theme.key_chat_outSentCheckSelected, outCheck)
        map.put(Theme.key_chat_outSentCheckReadSelected, outCheck)
        map.put(Theme.key_chat_outReplyLine, outCheck)
        map.put(Theme.key_chat_outReplyNameText, outCheck)
        map.put(Theme.key_chat_outReplyMessageText, outSecondary)
        map.put(Theme.key_chat_compact_outBackground, outBubble)
        map.put(Theme.key_chat_compact_outTimeText, outSecondary)
        map.put(Theme.key_chat_compact_outCheck, outCheck)
        map.put(Theme.key_chat_compact_outReplyLine, outCheck)
        map.put(Theme.key_chat_compact_outReplyText, outCheck)
        map.put(Theme.key_chat_compact_outAccent, outCheck)
        map.put(Theme.key_chat_compact_outAccentFill, accent)
        map.put(Theme.key_chat_compact_outAccentIcon, onAccent)
        map.put(Theme.key_chat_compact_outSecondaryText, outSecondary)
    }

    private fun populateFullPalette(map: SparseIntArray, p: PureThemePalette) {
        val accentPressed = PureThemePalette.mix(p.accent, if (p.isDark) 0xFF000000.toInt() else 0xFFFFFFFF.toInt(), 0.16f)
        val accentSoft = PureThemePalette.withAlpha(p.accent, if (p.isDark) 0x2E else 0x22)
        val isOutLight = ColorUtils.calculateLuminance(p.outBubble) > 0.54
        val outText = if (isOutLight) 0xFF0B0B0C.toInt() else 0xFFFFFFFF.toInt()
        val outSec = if (isOutLight) 0xFF52525B.toInt() else 0xB8FFFFFF.toInt()
        val outLink = when {
            p.mode == PureThemeMode.EMERALD && BalgramConfig.getAccentColorOverride() == 0 -> 0xFF6EE7B7.toInt()
            isOutLight && ColorUtils.calculateLuminance(p.accent) > 0.65 -> 0xFF1D4ED8.toInt()
            !isOutLight && ColorUtils.calculateLuminance(p.accent) < 0.25 -> 0xFF93C5FD.toInt()
            else -> p.accent
        }
        val outCheck = when {
            p.mode == PureThemeMode.EMERALD && BalgramConfig.getAccentColorOverride() == 0 -> 0xFF6EE7B7.toInt()
            p.mode == PureThemeMode.BLACK && BalgramConfig.getAccentColorOverride() == 0 -> 0xFF60A5FA.toInt()
            p.mode == PureThemeMode.WHITE && BalgramConfig.getAccentColorOverride() == 0 -> 0xFF2481CC.toInt()
            else -> outLink
        }
        val outSelected = PureThemePalette.mix(
            p.outBubble,
            if (isOutLight) 0xFF000000.toInt() else 0xFFFFFFFF.toInt(),
            0.12f
        )
        val inSelected = PureThemePalette.mix(
            p.inBubble,
            p.accent,
            0.14f
        )
        val outOverlay = if (isOutLight) 0x1A000000 else 0x26FFFFFF
        val inOverlay = if (p.isDark) 0x22FFFFFF else 0x14000000

        // Core backgrounds & surfaces
        map.put(Theme.key_windowBackgroundWhite, p.surface)
        map.put(Theme.key_windowBackgroundGray, p.surfaceMuted)
        map.put(Theme.key_windowBackgroundGrayShadow, p.divider)
        map.put(Theme.key_graySection, p.surfaceMuted)
        map.put(Theme.key_graySectionText, p.textSecondary)
        map.put(Theme.key_divider, p.divider)
        map.put(Theme.key_listSelector, p.selector)
        map.put(Theme.key_settings_listSelector, p.selector)

        // Primary & secondary text/icons
        map.put(Theme.key_windowBackgroundWhiteBlackText, p.textPrimary)
        map.put(Theme.key_windowBackgroundWhiteGrayText, p.textSecondary)
        map.put(Theme.key_windowBackgroundWhiteGrayText2, p.textSecondary)
        map.put(Theme.key_windowBackgroundWhiteGrayText3, p.textSecondary)
        map.put(Theme.key_windowBackgroundWhiteGrayText4, p.textSecondary)
        map.put(Theme.key_windowBackgroundWhiteGrayText5, p.textSecondary)
        map.put(Theme.key_windowBackgroundWhiteGrayText6, p.textSecondary)
        map.put(Theme.key_windowBackgroundWhiteGrayText7, p.textSecondary)
        map.put(Theme.key_windowBackgroundWhiteGrayText8, p.textSecondary)
        map.put(Theme.key_windowBackgroundWhiteHintText, p.textHint)
        map.put(Theme.key_windowBackgroundWhiteGrayIcon, p.icon)
        map.put(Theme.key_windowBackgroundWhiteInputField, p.divider)
        map.put(Theme.key_emptyListPlaceholder, p.textSecondary)

        // Accent + Glass dock keys (prevents green/blue stuck dock bar!)
        populateAccentKeys(map, p.accent, p.onAccent)
        map.put(Theme.key_glass_defaultIcon, p.icon)
        map.put(Theme.key_glass_defaultText, p.textPrimary)
        map.put(Theme.key_glass_targetMainTabs, p.surface)
        map.put(Theme.key_glass_targetMainTopPanel, p.surface)
        map.put(Theme.key_glass_tabSelected, p.accent)
        map.put(Theme.key_glass_tabSelectedText, p.accent)
        map.put(Theme.key_glass_tabUnselected, p.textSecondary)

        map.put(Theme.key_chats_actionBackground, p.buttonBg)
        map.put(Theme.key_chats_actionPressedBackground, accentPressed)
        map.put(Theme.key_chats_actionIcon, p.buttonText)
        map.put(Theme.key_featuredStickers_addButton, p.buttonBg)
        map.put(Theme.key_featuredStickers_addButton2, p.buttonBg)
        map.put(Theme.key_featuredStickers_addButtonPressed, PureThemePalette.mix(p.buttonBg, if (p.isDark) 0xFFFFFFFF.toInt() else 0xFF000000.toInt(), 0.14f))
        map.put(Theme.key_featuredStickers_buttonText, p.buttonText)
        map.put(Theme.key_featuredStickers_buttonProgress, p.buttonText)
        map.put(Theme.key_profile_actionBackground, p.buttonBg)
        map.put(Theme.key_profile_actionPressedBackground, PureThemePalette.mix(p.buttonBg, if (p.isDark) 0xFFFFFFFF.toInt() else 0xFF000000.toInt(), 0.14f))
        map.put(Theme.key_profile_actionIcon, p.buttonText)
        map.put(Theme.key_buttonNeutral, p.surfaceElevated)
        map.put(Theme.key_buttonNeutralText, p.textPrimary)
        map.put(Theme.key_dialogButton, if (p.mode == PureThemeMode.BLACK && BalgramConfig.getAccentColorOverride() == 0) 0xFF60A5FA.toInt() else p.accent)
        map.put(Theme.key_windowBackgroundWhiteLinkSelection, accentSoft)
        map.put(Theme.key_switchTrack, p.switchUnchecked)
        map.put(Theme.key_switchTrackBlue, p.switchUnchecked)
        map.put(Theme.key_switch2Track, p.switchUnchecked)
        map.put(Theme.key_switchTrackBlueThumb, if (p.isDark) 0xFFD4D4D8.toInt() else 0xFFFFFFFF.toInt())
        map.put(Theme.key_switchTrackBlueThumbChecked, p.onAccent)
        map.put(Theme.key_radioBackground, p.textHint)
        map.put(Theme.key_checkboxSquareUnchecked, p.textHint)
        map.put(Theme.key_checkboxDisabled, p.switchUnchecked)
        map.put(Theme.key_checkboxSquareDisabled, p.switchUnchecked)

        // ActionBar & actionMode & submenu
        val headerBg = if (!p.isDark) p.surface else p.background
        val headerFg = p.textPrimary
        map.put(Theme.key_actionBarDefault, headerBg)
        map.put(Theme.key_actionBarDefaultTitle, headerFg)
        map.put(Theme.key_actionBarDefaultSubtitle, p.textSecondary)
        map.put(Theme.key_actionBarDefaultIcon, headerFg)
        map.put(Theme.key_actionBarDefaultSelector, p.selector)
        map.put(Theme.key_actionBarDefaultSearch, headerFg)
        map.put(Theme.key_actionBarDefaultSearchPlaceholder, p.textHint)
        map.put(Theme.key_actionBarActionModeDefault, p.surface)
        map.put(Theme.key_actionBarActionModeDefaultTop, headerBg)
        map.put(Theme.key_actionBarActionModeDefaultIcon, p.textPrimary)
        map.put(Theme.key_actionBarActionModeDefaultSelector, p.selector)
        map.put(Theme.key_actionBarDefaultSubmenuBackground, p.surfaceElevated)
        map.put(Theme.key_actionBarDefaultSubmenuItem, p.textPrimary)
        map.put(Theme.key_actionBarDefaultSubmenuItemIcon, p.icon)
        map.put(Theme.key_actionBarDefaultSubmenuSeparator, p.divider)
        map.put(Theme.key_actionBarDefaultArchived, headerBg)
        map.put(Theme.key_actionBarDefaultArchivedTitle, headerFg)
        map.put(Theme.key_actionBarDefaultArchivedIcon, headerFg)
        map.put(Theme.key_actionBarDefaultArchivedSelector, p.selector)
        map.put(Theme.key_actionBarDefaultArchivedSearch, headerFg)
        map.put(Theme.key_actionBarDefaultArchivedSearchPlaceholder, p.textHint)
        map.put(Theme.key_actionBarTabUnactiveText, p.textSecondary)
        map.put(Theme.key_actionBarTabSelector, p.selector)
        map.put(Theme.key_profile_tabSelectedLine, p.accent)
        map.put(Theme.key_profile_tabSelectedText, p.accent)
        map.put(Theme.key_profile_tabText, p.textSecondary)
        map.put(Theme.key_profile_tabSelector, p.selector)
        map.put(Theme.key_telegram_color_dialogsLogo, if (cachedStyle == DesignStyle.OLD_CLASSIC && !p.isDark) p.textPrimary else p.accent)
        map.put(Theme.key_windowBackgroundWhiteBlueButton, if (p.mode == PureThemeMode.BLACK && BalgramConfig.getAccentColorOverride() == 0) 0xFF60A5FA.toInt() else p.accent)
        map.put(Theme.key_profile_title, p.textPrimary)
        map.put(Theme.key_profile_status, p.textSecondary)
        map.put(Theme.key_profile_creatorIcon, p.accent)
        map.put(Theme.key_avatar_backgroundActionBarBlue, headerBg)
        map.put(Theme.key_avatar_actionBarIconBlue, headerFg)
        map.put(Theme.key_avatar_actionBarSelectorBlue, p.selector)

        // Dialogs / bottom sheets / menus
        map.put(Theme.key_dialogBackground, p.surfaceElevated)
        map.put(Theme.key_dialogBackgroundGray, p.background)
        map.put(Theme.key_dialogTextBlack, p.textPrimary)
        map.put(Theme.key_dialogTextGray, p.textSecondary)
        map.put(Theme.key_dialogTextGray2, p.textSecondary)
        map.put(Theme.key_dialogTextGray3, p.textSecondary)
        map.put(Theme.key_dialogTextGray4, p.textSecondary)
        map.put(Theme.key_dialogTextHint, p.textHint)
        map.put(Theme.key_dialogButtonSelector, p.selector)
        map.put(Theme.key_dialogSearchBackground, p.surface)
        map.put(Theme.key_dialogSearchHint, p.textHint)
        map.put(Theme.key_dialogSearchIcon, p.icon)
        map.put(Theme.key_dialogSearchText, p.textPrimary)
        map.put(Theme.key_sheet_scrollUp, p.divider)
        map.put(Theme.key_sheet_other, p.icon)

        // Chats list
        map.put(Theme.key_chats_name, p.textPrimary)
        map.put(Theme.key_chats_nameArchived, p.textSecondary)
        map.put(Theme.key_chats_message, p.textSecondary)
        map.put(Theme.key_chats_messageArchived, p.textHint)
        map.put(Theme.key_chats_message_threeLines, p.textSecondary)
        map.put(Theme.key_chats_nameMessage, p.textPrimary)
        map.put(Theme.key_chats_nameMessageArchived, p.textSecondary)
        map.put(Theme.key_chats_nameMessage_threeLines, p.textPrimary)
        map.put(Theme.key_chats_nameMessageArchived_threeLines, p.textSecondary)
        map.put(Theme.key_chats_date, p.textHint)
        map.put(Theme.key_chats_date_bold, p.textSecondary)
        map.put(Theme.key_chats_unreadCounterMuted, if (p.isDark) 0xFF3F3F46.toInt() else 0xFFD1D5DB.toInt())
        map.put(Theme.key_chats_pinnedIcon, p.textHint)
        map.put(Theme.key_chats_pinnedOverlay, p.surface)
        map.put(Theme.key_chats_menuBackground, p.surface)
        map.put(Theme.key_chats_menuItemText, p.textPrimary)
        map.put(Theme.key_chats_menuItemIcon, p.icon)
        map.put(Theme.key_chats_tabUnreadUnactiveBackground, if (p.isDark) 0xFF3F3F46.toInt() else 0xFFD1D5DB.toInt())
        map.put(Theme.key_chats_verifiedBackground, p.accent)
        map.put(Theme.key_chats_verifiedCheck, p.onAccent)
        map.put(Theme.key_profile_verifiedBackground, p.accent)
        map.put(Theme.key_profile_verifiedCheck, p.onAccent)

        // Chat wallpaper & bubbles (regular + selected + disable gradients!)
        map.put(Theme.key_chat_wallpaper, p.background)
        map.put(Theme.key_chat_wallpaper_gradient_to1, p.background)
        map.put(Theme.key_chat_wallpaper_gradient_to2, 0)
        map.put(Theme.key_chat_wallpaper_gradient_to3, 0)
        map.put(Theme.key_chat_inBubble, p.inBubble)
        map.put(Theme.key_chat_inBubbleSelected, inSelected)
        map.put(Theme.key_chat_inBubbleSelectedOverlay, inOverlay)
        map.put(Theme.key_chat_inBubbleShadow, 0)
        map.put(Theme.key_chat_outBubble, p.outBubble)
        map.put(Theme.key_chat_outBubbleSelected, outSelected)
        map.put(Theme.key_chat_outBubbleSelectedOverlay, outOverlay)
        map.put(Theme.key_chat_outBubbleGradient1, 0)
        map.put(Theme.key_chat_outBubbleGradient2, 0)
        map.put(Theme.key_chat_outBubbleGradient3, 0)
        map.put(Theme.key_chat_outBubbleGradientAnimated, 0)
        map.put(Theme.key_chat_outBubbleGradientSelectedOverlay, outOverlay)
        map.put(Theme.key_chat_outBubbleShadow, 0)
        map.put(Theme.key_chat_messageTextIn, p.inBubbleText)
        map.put(Theme.key_chat_messageTextOut, outText)
        map.put(Theme.key_chat_messageLinkIn, p.accent)
        map.put(Theme.key_chat_messageLinkOut, outLink)
        map.put(Theme.key_chat_inTimeText, p.inBubbleSecondary)
        map.put(Theme.key_chat_inTimeSelectedText, p.inBubbleSecondary)
        map.put(Theme.key_chat_outTimeText, outSec)
        map.put(Theme.key_chat_outTimeSelectedText, outSec)
        map.put(Theme.key_chat_inViews, p.inBubbleSecondary)
        map.put(Theme.key_chat_inViewsSelected, p.inBubbleSecondary)
        map.put(Theme.key_chat_outViews, outSec)
        map.put(Theme.key_chat_outViewsSelected, outSec)
        map.put(Theme.key_chat_outSentCheck, outCheck)
        map.put(Theme.key_chat_outSentCheckRead, outCheck)
        map.put(Theme.key_chat_outSentCheckSelected, outCheck)
        map.put(Theme.key_chat_outSentCheckReadSelected, outCheck)
        map.put(Theme.key_chat_inReplyLine, p.accent)
        map.put(Theme.key_chat_inReplyNameText, p.accent)
        map.put(Theme.key_chat_inReplyMessageText, p.inBubbleSecondary)
        map.put(Theme.key_chat_outReplyLine, outLink)
        map.put(Theme.key_chat_outReplyNameText, outLink)
        map.put(Theme.key_chat_outReplyMessageText, outSec)
        map.put(Theme.key_chat_outCodeBackground, if (isOutLight) 0x1A000000 else 0x2A000000)
        map.put(Theme.key_chat_serviceBackground, p.servicePill)
        map.put(Theme.key_chat_serviceBackgroundSelected, p.surfaceElevated)
        map.put(Theme.key_chat_serviceBackgroundSelector, p.selector)
        map.put(Theme.key_chat_serviceText, p.servicePillText)
        map.put(Theme.key_chat_selectedBackground, PureThemePalette.withAlpha(p.accent, 0x24))

        // Compact mode keys (Telegram 12.x compact chat mode)
        map.put(Theme.key_chat_compact_background, p.background)
        map.put(Theme.key_chat_compact_backgroundGradient, p.background)
        map.put(Theme.key_chat_compact_outBackground, p.outBubble)
        map.put(Theme.key_chat_compact_outTimeText, outSec)
        map.put(Theme.key_chat_compact_outCheck, outCheck)
        map.put(Theme.key_chat_compact_outReplyBackground, PureThemePalette.withAlpha(outLink, 0x1A))
        map.put(Theme.key_chat_compact_outReplyLine, outLink)
        map.put(Theme.key_chat_compact_outReplyText, outLink)
        map.put(Theme.key_chat_compact_outAccent, outLink)
        map.put(Theme.key_chat_compact_outAccentFill, p.accent)
        map.put(Theme.key_chat_compact_outAccentIcon, p.onAccent)
        map.put(Theme.key_chat_compact_outSecondaryText, outSec)
        map.put(Theme.key_chat_compact_inTimeText, p.inBubbleSecondary)
        map.put(Theme.key_chat_compact_replyText, p.inBubbleSecondary)
        map.put(Theme.key_chat_compact_sideButtonIcon, p.icon)
        map.put(Theme.key_chat_compact_glassOutline, 0)
        map.put(Theme.key_chat_compact_glassShadow, 0)
        map.put(Theme.key_chat_compact_glassHairline, 0)
        map.put(Theme.key_chat_compact_inputGlassOutline, 0)
        map.put(Theme.key_chat_compact_buttonGlassOutline, 0)
        map.put(Theme.key_chat_compact_fadeEdge, p.background)
        map.put(Theme.key_chat_compact_fadeMiddle, PureThemePalette.withAlpha(p.background, 0xCC))
        map.put(Theme.key_chat_compact_actionBackground, p.surface)
        map.put(Theme.key_chat_compact_actionText, p.textPrimary)
        map.put(Theme.key_chat_compact_actionIcon, p.icon)
        map.put(Theme.key_chat_compact_progress, p.accent)

        // Chat panels
        map.put(Theme.key_chat_messagePanelBackground, p.surface)
        map.put(Theme.key_chat_messagePanelShadow, p.divider)
        map.put(Theme.key_chat_messagePanelText, p.textPrimary)
        map.put(Theme.key_chat_messagePanelHint, p.textHint)
        map.put(Theme.key_chat_messagePanelIcons, p.icon)
        map.put(Theme.key_chat_topPanelBackground, p.surface)
        map.put(Theme.key_chat_topPanelClose, p.icon)
        map.put(Theme.key_chat_topPanelMessage, p.textSecondary)
        map.put(Theme.key_chat_replyPanelIcons, p.icon)
        map.put(Theme.key_chat_replyPanelClose, p.icon)
        map.put(Theme.key_chat_emojiPanelBackground, p.background)
        map.put(Theme.key_chat_emojiPanelShadowLine, p.divider)
        map.put(Theme.key_chat_emojiPanelIcon, p.icon)
        map.put(Theme.key_chat_emojiPanelEmptyText, p.textSecondary)
        map.put(Theme.key_chat_emojiPanelBackspace, p.icon)
        map.put(Theme.key_chat_emojiPanelStickerSetName, p.textPrimary)
        map.put(Theme.key_chat_emojiPanelTrendingTitle, p.textPrimary)
        map.put(Theme.key_chat_emojiPanelTrendingDescription, p.textSecondary)
    }

    /**
     * Refreshes Telegram's theme resources and optionally rebuilds all open fragments.
     */
    @JvmStatic
    @JvmOverloads
    fun applyChanges(context: Context?, rebuildAll: Boolean = true) {
        refreshCache()
        val appContext = context ?: ApplicationLoader.applicationContext ?: return
        AndroidUtilities.runOnUIThread {
            try {
                Theme.reloadAllResources(appContext)
            } catch (_: Throwable) {
            }
            val dark = isDarkThemeOverride() ?: Theme.isCurrentThemeDark()
            val global = NotificationCenter.getGlobalInstance()
            global.postNotificationName(NotificationCenter.didSetNewTheme, dark, false, false)
            global.postNotificationName(NotificationCenter.didSetNewWallpapper, 0)
            global.postNotificationName(NotificationCenter.needCheckSystemBarColors)
            global.postNotificationName(NotificationCenter.reloadInterface)

            for (a in 0 until UserConfig.MAX_ACCOUNT_COUNT) {
                try {
                    val nc = NotificationCenter.getInstance(a)
                    nc.postNotificationName(NotificationCenter.updateInterfaces, 0)
                    nc.postNotificationName(NotificationCenter.dialogsNeedReload)
                } catch (_: Throwable) {
                }
            }

            if (rebuildAll && context is LaunchActivity) {
                try {
                    context.rebuildAllFragments(false)
                } catch (_: Throwable) {
                }
            }
        }
    }
}
