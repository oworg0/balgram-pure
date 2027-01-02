package com.balgram.pure.utils

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Bundle
import android.os.Environment
import android.widget.Toast
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.network.TgWsProxyManager
import com.balgram.pure.ui.BalgramPureSettingsActivity
import com.balgram.pure.ui.theme.PureThemeManager
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.ChatObject
import org.telegram.messenger.LocaleController
import org.telegram.messenger.MessageObject
import org.telegram.messenger.MessagesController
import org.telegram.messenger.MessagesStorage
import org.telegram.messenger.R
import org.telegram.messenger.SharedConfig
import org.telegram.messenger.UserConfig
import org.telegram.messenger.UserObject
import org.telegram.tgnet.ConnectionsManager
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.ChatActivity
import org.telegram.ui.Components.ItemOptions
import java.io.File
import java.util.Calendar
import java.util.Date

/**
 * Centralized lightweight helper backing balGram Pure's runtime hooks across org.telegram.*:
 * messages, stickers, mentions, media/video, speed boosts, archive, notifications,
 * online time, folders, and appearance tweaks.
 */
object BalgramTweaksHelper {

    private val onlineDotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val onlineRingPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tmpRectF = RectF()

    // --- Messages & bubbles ---

    @JvmStatic
    fun shouldRemoveMessageTail(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isRemoveMessageTail()

    @JvmStatic
    fun formatEditedTimeIfCompact(defaultEdited: String, dateSeconds: Int): String {
        if (!BalgramConfig.isInitialized() || !BalgramConfig.isEditedAsIcon()) {
            return defaultEdited
        }
        val formattedTime = LocaleController.getInstance().getFormatterDay().format(dateSeconds.toLong() * 1000L)
        return "✎ $formattedTime"
    }

    @JvmStatic
    fun shouldHideShareButton(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isHideShareButton()

    @JvmStatic
    fun appendForwardCountIfEnabled(baseViews: String, messageObject: MessageObject?): String =
        appendForwardCountIfEnabled(baseViews, messageObject, null)

    @JvmStatic
    fun appendForwardCountIfEnabled(
        baseViews: String,
        messageObject: MessageObject?,
        groupedMessages: MessageObject.GroupedMessages?
    ): String {
        if (!BalgramConfig.isInitialized() || !BalgramConfig.isShowForwardCount() || messageObject == null) {
            return baseViews
        }
        var forwards = messageObject.messageOwner?.forwards ?: 0
        if (groupedMessages != null && groupedMessages.messages.isNotEmpty()) {
            for (i in 0 until groupedMessages.messages.size) {
                val f = groupedMessages.messages[i]?.messageOwner?.forwards ?: 0
                if (f > forwards) forwards = f
            }
        }
        if (forwards <= 0) return baseViews
        val fwdStr = LocaleController.formatShortNumber(forwards, null)
        return "$baseViews  ↗$fwdStr"
    }

    @JvmStatic
    fun shouldUseWideChannelPosts(messageObject: MessageObject?): Boolean {
        if (!BalgramConfig.isInitialized() || !BalgramConfig.isWideChannelPosts() || messageObject == null) {
            return false
        }
        return messageObject.messageOwner?.post == true
    }

    @JvmStatic
    fun adjustWideChannelMaxWidth(defaultMaxWidth: Int, parentWidth: Int, messageObject: MessageObject?): Int {
        if (!shouldUseWideChannelPosts(messageObject)) return defaultMaxWidth
        val sidePad = AndroidUtilities.dp(24f)
        val expanded = parentWidth - sidePad
        return if (expanded > defaultMaxWidth) expanded else defaultMaxWidth
    }

    @JvmStatic
    fun drawOnlineIndicatorOnAvatar(
        canvas: Canvas,
        currentAccount: Int,
        messageObject: MessageObject?,
        avatarX: Float,
        avatarY: Float,
        avatarW: Float,
        avatarH: Float,
        resourcesProvider: Theme.ResourcesProvider?
    ) {
        if (!BalgramConfig.isInitialized() || !BalgramConfig.isShowOnlineIndicator() || messageObject == null) {
            return
        }
        if (messageObject.isOutOwner) return
        val fromId = messageObject.fromChatId
        if (fromId <= 0L) return
        val user = MessagesController.getInstance(currentAccount).getUser(fromId) ?: return
        if (user.bot || UserObject.isUserSelf(user) || UserObject.isDeleted(user)) return
        val now = ConnectionsManager.getInstance(currentAccount).currentTime
        val isOnline = user.status != null && user.status.expires > now
        if (!isOnline) return

        val dotRadius = AndroidUtilities.dpf2(4.2f)
        val ringRadius = dotRadius + AndroidUtilities.dpf2(1.5f)
        val cx = avatarX + avatarW - dotRadius * 0.85f
        val cy = avatarY + avatarH - dotRadius * 0.85f
        onlineRingPaint.color = Theme.getColor(Theme.key_chat_wallpaper, resourcesProvider)
        onlineDotPaint.color = Theme.getColor(Theme.key_chats_onlineCircle, resourcesProvider)
        canvas.drawCircle(cx, cy, ringRadius, onlineRingPaint)
        canvas.drawCircle(cx, cy, dotRadius, onlineDotPaint)
    }

    @JvmStatic
    fun shouldHideKeyboardOnScroll(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isHideKeyboardOnScroll()

    @JvmStatic
    fun shouldHideGreetingSticker(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isHideGreetingSticker()

    @JvmStatic
    fun shouldHideSendAsButton(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isHideSendAsButton()

    @JvmStatic
    fun adjustMentionText(text: CharSequence?): CharSequence? {
        if (text == null || !BalgramConfig.isInitialized()) return text
        val s = text.toString()
        if (!s.startsWith("@") || s.length < 2) return text
        val trimmed = s.trimEnd()
        // Only modify plain @username completions (no multi-word text)
        if (trimmed.indexOf(' ') >= 0 || trimmed.indexOf('\n') >= 0) return text
        val hasTrailingSpace = s.length > trimmed.length
        return if (BalgramConfig.isCommaAfterMention()) {
            if (trimmed.endsWith(",")) text
            else "$trimmed, "
        } else {
            if (hasTrailingSpace) "$trimmed " else trimmed
        }
    }

    // --- Stickers & reactions ---

    @JvmStatic
    fun resolveStickerMaxSizePx(stockMaxPx: Int): Int {
        if (!BalgramConfig.isInitialized()) return stockMaxPx
        val dp = BalgramConfig.getStickerSizeDp()
        if (dp == BalgramConfig.DEFAULT_STICKER_SIZE_DP) return stockMaxPx
        return AndroidUtilities.dp(dp.toFloat())
    }

    @JvmStatic
    fun resolveStickerRoundRadiusPx(): Int {
        if (!BalgramConfig.isInitialized()) return 0
        return when (BalgramConfig.getStickerShape()) {
            BalgramConfig.STICKER_SHAPE_ROUNDED -> AndroidUtilities.dp(14f)
            BalgramConfig.STICKER_SHAPE_MESSAGE -> AndroidUtilities.dp(SharedConfig.bubbleRadius.coerceAtLeast(16).toFloat())
            else -> 0
        }
    }

    @JvmStatic
    fun shouldHideStickerTime(messageObject: MessageObject?): Boolean {
        if (!BalgramConfig.isInitialized() || messageObject == null) return false
        return !BalgramConfig.isStickerShowTime() && messageObject.isAnyKindOfSticker
    }

    @JvmStatic
    fun adjustMaxRecentStickers(stockMax: Int): Int {
        if (!BalgramConfig.isInitialized() || !BalgramConfig.isUnlimitedRecentStickers()) {
            return stockMax
        }
        return stockMax.coerceAtLeast(500)
    }

    @JvmStatic
    fun shouldHideReactions(messageObject: MessageObject?): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isHideReactions()

    @JvmStatic
    fun shouldDrawMiniSenderAvatars(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isMiniSenderAvatars()

    @JvmStatic
    fun shouldUseSystemEmoji(): Boolean =
        SharedConfig.useSystemEmoji || (BalgramConfig.isInitialized() && BalgramConfig.isSystemEmoji())

    @JvmStatic
    fun shouldAllowPerChatThemes(): Boolean =
        !BalgramConfig.isInitialized() || BalgramConfig.isPerChatThemes()

    // --- Media, photo, video & camera ---

    @JvmStatic
    fun isAlwaysSendHd(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isAlwaysSendHd()

    @JvmStatic
    fun getDoubleTapSeekMs(): Long {
        val sec = if (BalgramConfig.isInitialized()) BalgramConfig.getDoubleTapSeekSeconds() else 10
        return sec.toLong() * 1000L
    }

    @JvmStatic
    fun isPreferOriginalQuality(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isPreferOriginalQuality()

    @JvmStatic
    fun isUnmuteWithVolume(): Boolean =
        !BalgramConfig.isInitialized() || BalgramConfig.isUnmuteWithVolume()

    @JvmStatic
    fun isVideoAutoPause(): Boolean =
        !BalgramConfig.isInitialized() || BalgramConfig.isVideoAutoPause()

    @JvmStatic
    fun shouldStartRoundVideoWithFrontCamera(defaultFront: Boolean): Boolean {
        if (!BalgramConfig.isInitialized()) return defaultFront
        if (BalgramConfig.isRoundVideoRearDefault()) return false
        return when (BalgramConfig.getVideoMsgCamera()) {
            BalgramConfig.VideoMsgCamera.FRONT -> true
            BalgramConfig.VideoMsgCamera.BACK -> false
            BalgramConfig.VideoMsgCamera.REMEMBER -> {
                BalgramConfig.getBoolean("pure_last_video_msg_front", defaultFront)
            }
        }
    }

    @JvmStatic
    fun onRoundVideoCameraSwitched(isFront: Boolean) {
        if (!BalgramConfig.isInitialized()) return
        if (BalgramConfig.isRememberLastCamera() ||
            BalgramConfig.getVideoMsgCamera() == BalgramConfig.VideoMsgCamera.REMEMBER
        ) {
            BalgramConfig.setBoolean("pure_last_video_msg_front", isFront)
        }
    }

    @JvmStatic
    fun shouldHideCameraTile(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isHideCameraTile()

    // --- Speed boost & storage ---

    @JvmStatic
    fun shouldBoostDownload(
        currentType: Int,
        forceSmallChunk: Boolean,
        isStory: Boolean,
        isStream: Boolean,
        isWeb: Boolean,
        isCdn: Boolean,
        isEncrypted: Boolean
    ): Boolean {
        if (!BalgramConfig.isInitialized() || BalgramConfig.getDownloadSpeedBoost() == BalgramConfig.SPEED_BOOST_OFF) {
            return false
        }
        return !forceSmallChunk &&
            !isStory &&
            !isStream &&
            !isWeb &&
            !isCdn &&
            !isEncrypted &&
            currentType != ConnectionsManager.FileTypePhoto
    }

    @JvmStatic
    fun resolveDownloadChunkSizeBig(stockSize: Int): Int {
        if (!BalgramConfig.isInitialized()) return stockSize
        return when (BalgramConfig.getDownloadSpeedBoost()) {
            // Keep chunks <= 512 KB so non-premium 2 MB byte budget keeps 4-8 parallel requests
            // and a single cancelled chunk stays below getMaxCancelledBytesPerConnection() (1 MB).
            BalgramConfig.SPEED_BOOST_FAST -> 1024 * 256
            BalgramConfig.SPEED_BOOST_ULTRA -> 1024 * 512
            else -> stockSize
        }
    }

    @JvmStatic
    fun resolveDownloadMaxRequests(stockRequests: Int): Int {
        if (!BalgramConfig.isInitialized()) return stockRequests
        return when (BalgramConfig.getDownloadSpeedBoost()) {
            BalgramConfig.SPEED_BOOST_FAST -> stockRequests.coerceAtLeast(8)
            BalgramConfig.SPEED_BOOST_ULTRA -> stockRequests.coerceAtLeast(16)
            else -> stockRequests
        }
    }

    @JvmStatic
    fun resolveUploadMaxRequests(stockRequests: Int): Int {
        if (!BalgramConfig.isInitialized() || !BalgramConfig.isUploadSpeedBoost()) {
            return stockRequests
        }
        return (stockRequests * 2).coerceIn(stockRequests, 16)
    }

    @JvmStatic
    fun getSaveFolderName(): String {
        if (!BalgramConfig.isInitialized()) return "Telegram"
        val custom = BalgramConfig.getSaveFolderName().trim()
        return if (custom.isNotEmpty()) custom else "Telegram"
    }

    @JvmStatic
    fun getPublicSaveDir(environmentDir: String): File {
        return File(Environment.getExternalStoragePublicDirectory(environmentDir), getSaveFolderName())
    }

    // --- Online time, archive, vibration, notifications ---

    @JvmStatic
    fun formatRelativeOnlineTimeIfEnabled(dateSeconds: Long): String? {
        if (!BalgramConfig.isInitialized() || !BalgramConfig.isRelativeOnlineTime()) {
            return null
        }
        val nowSec = System.currentTimeMillis() / 1000L
        val diffSec = (nowSec - dateSeconds).coerceAtLeast(0L)
        return when {
            diffSec < 60L -> com.balgram.pure.i18n.BalgramLocale.tr("был(а) только что", "last seen just now")
            diffSec < 3600L -> com.balgram.pure.i18n.BalgramLocale.tr("был(а) ${diffSec / 60L} мин. назад", "last seen ${diffSec / 60L} min ago")
            diffSec < 86400L -> com.balgram.pure.i18n.BalgramLocale.tr("был(а) ${diffSec / 3600L} ч. назад", "last seen ${diffSec / 3600L} hr ago")
            diffSec < 7L * 86400L -> com.balgram.pure.i18n.BalgramLocale.tr("был(а) ${diffSec / 86400L} дн. назад", "last seen ${diffSec / 86400L} d ago")
            else -> null
        }
    }

    @JvmStatic
    fun shouldHideArchive(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isHideArchive()

    @JvmStatic
    fun isOpenArchiveOnPull(): Boolean =
        !BalgramConfig.isInitialized() || BalgramConfig.isOpenArchiveOnPull()

    @JvmStatic
    fun isDisableUnarchiveSwipe(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isDisableUnarchiveSwipe()

    @JvmStatic
    fun isInAppVibrationEnabled(): Boolean =
        !BalgramConfig.isInitialized() || BalgramConfig.isInAppVibrationEnabled()

    @JvmStatic
    fun isDisableNotificationDelay(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isDisableNotificationDelay()

    // --- Folder tabs ---

    @JvmStatic
    fun shouldShowFolderCounters(): Boolean =
        !BalgramConfig.isInitialized() || BalgramConfig.isShowFolderCounters()

    @JvmStatic
    fun formatFolderTitle(rawTitle: CharSequence, isIconTab: Boolean): CharSequence {
        if (!BalgramConfig.isInitialized()) return rawTitle
        return when (BalgramConfig.getFolderTitlesStyle()) {
            BalgramConfig.FOLDER_TITLES_ICON_ONLY -> {
                if (isIconTab) "" else rawTitle
            }
            else -> rawTitle
        }
    }

    @JvmStatic
    fun shouldShowFolderIcons(): Boolean {
        if (!BalgramConfig.isInitialized()) return true
        return BalgramConfig.getFolderTitlesStyle() != BalgramConfig.FOLDER_TITLES_TEXT_ONLY
    }

    // --- Hide / Add interface elements ---

    @JvmStatic
    fun shouldHideMainCameraButton(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isHideMainCameraButton()

    @JvmStatic
    fun shouldHideSettingsPromoHelp(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isHideSettingsPromoHelp()

    @JvmStatic
    fun shouldHideGiftButton(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isHideGiftButton()

    @JvmStatic
    fun shouldHideChatCallButton(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isHideChatCallButton()

    @JvmStatic
    fun shouldShowQuickBalgramButton(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isAddQuickBalgramButton()

    @JvmStatic
    fun shouldShowScrollToFirstButton(): Boolean = true

    @JvmStatic
    fun shouldShowHeaderThemeToggle(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isAddThemeToggleButton()

    @JvmStatic
    fun isFastCopyIdInProfile(): Boolean = true

    // --- Bottom dock (MainTabsActivity) ---

    @JvmStatic
    fun shouldShowDockContacts(): Boolean =
        !BalgramConfig.isInitialized() || BalgramConfig.isDockShowContacts()

    @JvmStatic
    fun shouldShowDockMusic(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isDockShowMusic()

    @JvmStatic
    fun shouldShowDockSaved(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isDockShowSaved()

    @JvmStatic
    fun shouldShowDockCalls(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isDockShowCalls()

    @JvmStatic
    fun shouldShowDockSettings(): Boolean =
        !BalgramConfig.isInitialized() || BalgramConfig.isDockShowSettings()

    @JvmStatic
    fun shouldShowDockPure(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isDockShowPure()

    @JvmStatic
    fun shouldShowDockProfile(): Boolean =
        !BalgramConfig.isInitialized() || BalgramConfig.isDockShowProfile()

    @JvmStatic
    fun isDockIconOnly(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isDockIconOnly()

    @JvmStatic
    fun isDockCompact(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isDockCompact()

    @JvmStatic
    fun getDockOrder(): List<String> = BalgramConfig.getDockOrder()

    @JvmStatic
    fun applyDialogsHeaderOrder(
        menu: android.widget.LinearLayout?,
        pureThemeToggleItem: android.view.View?,
        balgramQuickItem: android.view.View?,
        downloadsItem: android.view.View?
    ) {
        if (menu == null || pureThemeToggleItem == null || balgramQuickItem == null) return
        val order = BalgramConfig.getDialogsMenuOrder()
        val themeRank = order.indexOf("theme").let { if (it < 0) Int.MAX_VALUE else it }
        val pureRank = order.indexOf("balgram").let { if (it < 0) Int.MAX_VALUE else it }
        val themeIdx = menu.indexOfChild(pureThemeToggleItem)
        val pureIdx = menu.indexOfChild(balgramQuickItem)
        if (themeIdx < 0 || pureIdx < 0) return

        val wantThemeFirst = themeRank <= pureRank
        val isThemeFirst = themeIdx < pureIdx
        if (wantThemeFirst == isThemeFirst) return

        val anchorIdx = minOf(themeIdx, pureIdx)
        menu.removeView(pureThemeToggleItem)
        menu.removeView(balgramQuickItem)
        if (wantThemeFirst) {
            menu.addView(pureThemeToggleItem, anchorIdx)
            menu.addView(balgramQuickItem, anchorIdx + 1)
        } else {
            menu.addView(balgramQuickItem, anchorIdx)
            menu.addView(pureThemeToggleItem, anchorIdx + 1)
        }
        if (downloadsItem != null && menu.indexOfChild(downloadsItem) < anchorIdx + 2) {
            // Keep downloads icon right after quick buttons if it shifted before them
        }
    }

    // --- Dialogs three-dots menu ---

    @JvmStatic
    fun populateDialogsOptionsMenu(io: ItemOptions, fragment: BaseFragment, currentAccount: Int) {
        if (!BalgramConfig.isInitialized()) return
        val enabledMap = mapOf(
            "balgram" to BalgramConfig.isMenuAddBalgram(),
            "theme" to BalgramConfig.isMenuAddThemeToggle(),
            "proxy" to BalgramConfig.isMenuAddProxyToggle(),
            "ghost" to BalgramConfig.isMenuAddGhostToggle(),
            "saved" to BalgramConfig.isMenuAddSaved(),
            "read_all" to BalgramConfig.isMenuAddReadAll()
        )
        val orderedEnabled = BalgramConfig.getDialogsMenuOrder().filter { enabledMap[it] == true }
        if (orderedEnabled.isEmpty()) return

        val ctx = fragment.parentActivity ?: fragment.context ?: return
        io.addGap()

        for (key in orderedEnabled) {
            when (key) {
                "balgram" -> {
                    io.add(R.drawable.balgram_logo_mark, "balGram Pure") {
                        fragment.presentFragment(BalgramPureSettingsActivity())
                    }
                }
                "theme" -> {
                    val isDark = PureThemeManager.isDarkThemeOverride() ?: Theme.isCurrentThemeDark()
                    io.add(
                        if (isDark) R.drawable.ic_balgram_sun else R.drawable.ic_balgram_moon,
                        com.balgram.pure.i18n.BalgramLocale.tr(
                            if (isDark) "Светлая тема" else "Тёмная тема",
                            if (isDark) "Light theme" else "Dark theme"
                        )
                    ) {
                        PureThemeManager.toggleDayNight(ctx)
                    }
                }
                "proxy" -> {
                    val enabled = BalgramConfig.isTgWsEnabled()
                    io.add(
                        R.drawable.settings_data,
                        com.balgram.pure.i18n.BalgramLocale.tr(
                            if (enabled) "Выключить обход блокировок" else "Включить обход блокировок",
                            if (enabled) "Disable proxy bypass" else "Enable proxy bypass"
                        )
                    ) {
                        val next = TgWsProxyManager.toggle()
                        Toast.makeText(
                            ctx,
                            com.balgram.pure.i18n.BalgramLocale.tr(
                                if (next) "Обход блокировок включён" else "Обход блокировок выключен",
                                if (next) "Proxy bypass enabled" else "Proxy bypass disabled"
                            ),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
                "ghost" -> {
                    val enabled = BalgramConfig.isAyuGhostEnabled()
                    io.add(
                        R.drawable.msg_stories_stealth2,
                        com.balgram.pure.i18n.BalgramLocale.tr(
                            if (enabled) "Выключить призрака" else "Включить призрака",
                            if (enabled) "Disable ghost" else "Enable ghost"
                        )
                    ) {
                        val wasHideOnline = com.balgram.pure.data.ayu.AyuGhostManager.shouldHideOwnOnline()
                        val next = !BalgramConfig.isAyuGhostEnabled()
                        BalgramConfig.setAyuGhostEnabled(next)
                        val nowHideOnline = com.balgram.pure.data.ayu.AyuGhostManager.shouldHideOwnOnline()
                        if (wasHideOnline != nowHideOnline) {
                            com.balgram.pure.data.ayu.AyuGhostManager.onGhostModeStateChanged(nowHideOnline)
                        }
                        Toast.makeText(
                            ctx,
                            com.balgram.pure.i18n.BalgramLocale.tr(
                                if (next) "Режим призрака включён" else "Режим призрака выключен",
                                if (next) "Ghost mode enabled" else "Ghost mode disabled"
                            ),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
                "saved" -> {
                    io.add(R.drawable.msg_saved, com.balgram.pure.i18n.BalgramLocale.tr("Избранное", "Saved Messages")) {
                        val selfId = UserConfig.getInstance(currentAccount).clientUserId
                        val args = Bundle().apply { putLong("user_id", selfId) }
                        fragment.presentFragment(ChatActivity(args))
                    }
                }
                "read_all" -> {
                    io.add(R.drawable.msg_markread, com.balgram.pure.i18n.BalgramLocale.tr("Прочитать все чаты", "Mark all as read")) {
                        MessagesStorage.getInstance(currentAccount).readAllDialogs(-1)
                        Toast.makeText(
                            ctx,
                            com.balgram.pure.i18n.BalgramLocale.tr(
                                "Все чаты отмечены прочитанными",
                                "All chats marked as read"
                            ),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }
    }

    // --- Chats & profiles ---

    @JvmStatic
    fun shouldHideEmptyGroupStickers(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isHideEmptyGroupStickers()

    @JvmStatic
    fun shouldHideSimilarChannels(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isHideSimilarChannels()

    @JvmStatic
    fun shouldHideSimilarBots(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isHideSimilarBots()

    // --- Built-in Telegram AI ---

    @JvmStatic
    fun shouldHideAiEditor(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isHideAiEditor()

    @JvmStatic
    fun shouldHideAiSummary(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isHideAiSummary()

    @JvmStatic
    fun shouldHideAiIvSummary(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isHideAiIvSummary()

    // --- Telegram Premium elements ---

    @JvmStatic
    fun shouldHideEmojiStatus(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isHideEmojiStatus()

    @JvmStatic
    fun shouldHideAnimatedAvatars(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isHideAnimatedAvatars()

    @JvmStatic
    fun shouldHideStarReactions(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isHideStarReactions()

    @JvmStatic
    fun shouldHideStickerEffects(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isHideStickerEffects()

    @JvmStatic
    fun shouldHideBoostCounter(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isHideBoostCounter()

    // --- Telegram Settings items ---

    @JvmStatic
    fun shouldHideSettingsPremium(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isHideSettingsPremium()

    @JvmStatic
    fun shouldHideSettingsStarsWallet(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isHideSettingsStarsWallet()

    @JvmStatic
    fun shouldHideSettingsBusiness(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isHideSettingsBusiness()

    @JvmStatic
    fun shouldHideSettingsGift(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isHideSettingsGift()

    @JvmStatic
    fun shouldHideSettingsPower(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isHideSettingsPower()

    @JvmStatic
    fun shouldHideSettingsAskQuestion(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isHideSettingsAskQuestion()

    @JvmStatic
    fun shouldHideSettingsFaq(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isHideSettingsFaq()

    @JvmStatic
    fun shouldHideSettingsPrivacyPolicy(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isHideSettingsPrivacyPolicy()

    @JvmStatic
    fun shouldHideSettingsFeatures(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isHideSettingsFeatures()

    // --- Telegram Sub-Settings (hide inside child screens) ---

    @JvmStatic
    fun shouldHideSubThemeBanners(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isHideSubThemeBanners()

    @JvmStatic
    fun shouldHideSubThemeDuplicates(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isHideSubThemeDuplicates()

    @JvmStatic
    fun shouldHideSubLangTranslate(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isHideSubLangTranslate()

    @JvmStatic
    fun shouldHideSubPrivacyPromo(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isHideSubPrivacyPromo()

    @JvmStatic
    fun shouldHideSubDataProxy(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isHideSubDataProxy()

    @JvmStatic
    fun getSettingsHideSignature(): Int {
        var mask = 0
        if (shouldHideSettingsPremium()) mask = mask or (1 shl 0)
        if (shouldHideSettingsStarsWallet()) mask = mask or (1 shl 1)
        if (shouldHideSettingsBusiness()) mask = mask or (1 shl 2)
        if (shouldHideSettingsGift()) mask = mask or (1 shl 3)
        if (shouldHideSettingsPower()) mask = mask or (1 shl 4)
        if (shouldHideSettingsAskQuestion()) mask = mask or (1 shl 5)
        if (shouldHideSettingsFaq()) mask = mask or (1 shl 6)
        if (shouldHideSettingsPrivacyPolicy()) mask = mask or (1 shl 7)
        if (shouldHideSettingsFeatures()) mask = mask or (1 shl 8)
        return mask
    }
}
