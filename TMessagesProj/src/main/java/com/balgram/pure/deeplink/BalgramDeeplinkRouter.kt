package com.balgram.pure.deeplink

import android.net.Uri
import android.widget.Toast
import com.balgram.pure.network.TgWsProxyManager
import com.balgram.pure.ui.AboutBalgramActivity
import com.balgram.pure.ui.AiSettingsActivity
import com.balgram.pure.ui.AppearanceSettingsActivity
import com.balgram.pure.ui.AyuGramSettingsActivity
import com.balgram.pure.ui.BadgesSettingsActivity
import com.balgram.pure.ui.BalgramPureSettingsActivity
import com.balgram.pure.ui.ChatsSettingsActivity
import com.balgram.pure.ui.DiagnosticsSettingsActivity
import com.balgram.pure.ui.InterfaceElementsSettingsActivity
import com.balgram.pure.ui.InterfaceTweaksActivity
import com.balgram.pure.ui.LocalPremiumSettingsActivity
import com.balgram.pure.ui.MediaCameraSettingsActivity
import com.balgram.pure.ui.SpeechSettingsActivity
import com.balgram.pure.ui.TgWsProxySettingsActivity
import org.telegram.messenger.AndroidUtilities
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.LaunchActivity
import java.util.Locale

/**
 * Handles internal balGram Pure deeplinks:
 * - tg://balgram/<route>
 * - balgram://<route>
 *
 * Supported routes:
 * settings, appearance, chats, privacy, proxy, proxy/toggle, ai, speech,
 * premium, badges, about, elements, pillstack, player, diagnostics.
 */
object BalgramDeeplinkRouter {

    @JvmStatic
    fun canHandle(uri: Uri?): Boolean {
        if (uri == null) return false
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return false
        val host = uri.host?.lowercase(Locale.ROOT).orEmpty()
        return (scheme == "tg" && host == "balgram") || scheme == "balgram"
    }

    @JvmStatic
    fun canHandle(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val lower = url.trim().lowercase(Locale.ROOT)
        return lower.startsWith("tg://balgram") ||
            lower.startsWith("tg:balgram") ||
            lower.startsWith("balgram://")
    }

    @JvmStatic
    fun handle(activity: LaunchActivity?, uri: Uri?): Boolean {
        if (activity == null || uri == null || !canHandle(uri)) return false
        val route = extractRoute(uri)
        AndroidUtilities.runOnUIThread {
            executeRoute(activity, route)
        }
        return true
    }

    @JvmStatic
    fun handleUrl(activity: LaunchActivity?, rawUrl: String?): Boolean {
        if (activity == null || rawUrl.isNullOrBlank()) return false
        val normalized = rawUrl.trim().replaceFirst(Regex("^tg:balgram", RegexOption.IGNORE_CASE), "tg://balgram")
        return try {
            handle(activity, Uri.parse(normalized))
        } catch (_: Throwable) {
            false
        }
    }

    private fun extractRoute(uri: Uri): String {
        val scheme = uri.scheme?.lowercase(Locale.ROOT).orEmpty()
        val host = uri.host?.lowercase(Locale.ROOT).orEmpty()
        val path = uri.path.orEmpty().trim('/').lowercase(Locale.ROOT)
        return when {
            scheme == "balgram" -> {
                if (host.isEmpty()) path
                else if (path.isEmpty()) host
                else "$host/$path"
            }
            else -> path
        }.ifEmpty { "settings" }
    }

    private fun executeRoute(activity: LaunchActivity, route: String) {
        when (route) {
            "proxy/toggle" -> {
                val nowOn = TgWsProxyManager.toggle()
                Toast.makeText(
                    activity,
                    com.balgram.pure.i18n.BalgramLocale.tr(
                        if (nowOn) "Обход блокировок включён" else "Обход блокировок выключен",
                        if (nowOn) "Proxy bypass enabled" else "Proxy bypass disabled"
                    ),
                    Toast.LENGTH_SHORT
                ).show()
                return
            }
        }

        val target: BaseFragment = when (route) {
            "settings", "hub", "" -> BalgramPureSettingsActivity()
            "appearance", "theme", "icons", "fonts" -> AppearanceSettingsActivity()
            "chats", "messages" -> ChatsSettingsActivity()
            "privacy", "ghost", "history" -> AyuGramSettingsActivity()
            "proxy", "network" -> TgWsProxySettingsActivity()
            "ai", "assistant" -> AiSettingsActivity()
            "speech", "stt", "tts" -> SpeechSettingsActivity()
            "premium" -> LocalPremiumSettingsActivity()
            "badges" -> BadgesSettingsActivity()
            "about", "update", "support" -> AboutBalgramActivity()
            "elements", "dock", "drawer" -> InterfaceElementsSettingsActivity()
            "pillstack" -> com.balgram.pure.pillstack.PillStackSettingsActivity()
            "tweaks", "chatlist" -> InterfaceTweaksActivity()
            "player" -> com.balgram.pure.player.PlayerSettingsActivity()
            "playlists" -> com.balgram.pure.player.PlaylistsActivity()
            "recap" -> com.balgram.pure.player.MusicRecapActivity()
            "wallet_card", "walletcard" -> com.balgram.pure.wallet.WalletCardCustomizerActivity()
            "media", "camera" -> MediaCameraSettingsActivity()
            "diagnostics", "stats", "logs" -> DiagnosticsSettingsActivity()
            else -> BalgramPureSettingsActivity()
        }

        try {
            activity.presentFragment(target, false, false)
        } catch (_: Throwable) {
        }
    }
}
