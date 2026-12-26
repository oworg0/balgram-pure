package com.balgram.pure.utils

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Environment
import com.balgram.pure.config.BalgramConfig
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.ChatObject
import org.telegram.messenger.LocaleController
import org.telegram.messenger.MessageObject
import org.telegram.messenger.MessagesController
import org.telegram.messenger.SharedConfig
import org.telegram.messenger.UserObject
import org.telegram.tgnet.ConnectionsManager
import org.telegram.tgnet.TLRPC
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.ChatActivity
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
    fun appendForwardCountIfEnabled(baseViews: String, messageObject: MessageObject?): String {
        if (!BalgramConfig.isInitialized() || !BalgramConfig.isShowForwardCount() || messageObject == null) {
            return baseViews
        }
        val forwards = messageObject.messageOwner?.forwards ?: 0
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
    fun resolveDownloadChunkSizeBig(stockSize: Int): Int {
        if (!BalgramConfig.isInitialized()) return stockSize
        return when (BalgramConfig.getDownloadSpeedBoost()) {
            BalgramConfig.SPEED_BOOST_FAST -> 1024 * 512
            BalgramConfig.SPEED_BOOST_ULTRA -> 1024 * 1024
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
            diffSec < 60L -> "был(а) только что"
            diffSec < 3600L -> "был(а) ${diffSec / 60L} мин. назад"
            diffSec < 86400L -> "был(а) ${diffSec / 3600L} ч. назад"
            diffSec < 7L * 86400L -> "был(а) ${diffSec / 86400L} дн. назад"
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
    fun shouldShowScrollToFirstButton(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isAddScrollToFirstButton()

    @JvmStatic
    fun shouldShowHeaderThemeToggle(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isAddThemeToggleButton()

    @JvmStatic
    fun isFastCopyIdInProfile(): Boolean =
        BalgramConfig.isInitialized() && BalgramConfig.isFastCopyIdInProfile()
}
