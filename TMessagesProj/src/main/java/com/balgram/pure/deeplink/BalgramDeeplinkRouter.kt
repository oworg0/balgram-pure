package com.balgram.pure.deeplink

import android.net.Uri
import android.widget.Toast
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.network.TgWsProxyManager
import com.balgram.pure.relay.DonorAuthManager
import com.balgram.pure.tier.BalgramFeatureRegistry
import com.balgram.pure.ui.AboutBalgramActivity
import com.balgram.pure.ui.AiRolesActivity
import com.balgram.pure.ui.AiServicesListActivity
import com.balgram.pure.ui.AiSettingsActivity
import com.balgram.pure.ui.AnimationsPerformanceActivity
import com.balgram.pure.ui.AppIconsSettingsActivity
import com.balgram.pure.ui.AppearanceSettingsActivity
import com.balgram.pure.ui.AyuGramSettingsActivity
import com.balgram.pure.ui.BadgesSettingsActivity
import com.balgram.pure.ui.BalgramPureSettingsActivity
import com.balgram.pure.ui.CalcResultsSettingsActivity
import com.balgram.pure.ui.ChatManagementSettingsActivity
import com.balgram.pure.ui.ChatsMediaSettingsActivity
import com.balgram.pure.ui.ChatsSettingsActivity
import com.balgram.pure.ui.DevAdminUiHelper
import com.balgram.pure.ui.DiagnosticsSettingsActivity
import com.balgram.pure.ui.FeatureVotingActivity
import com.balgram.pure.ui.FiltersSettingsActivity
import com.balgram.pure.ui.GidSettingsActivity
import com.balgram.pure.ui.HallOfFameActivity
import com.balgram.pure.ui.HideClutterSettingsActivity
import com.balgram.pure.ui.IconPacksSettingsActivity
import com.balgram.pure.ui.InterfaceHubSettingsActivity
import com.balgram.pure.ui.InterfaceTweaksActivity
import com.balgram.pure.ui.LocalPinsSettingsActivity
import com.balgram.pure.ui.MediaCameraSettingsActivity
import com.balgram.pure.ui.MessageMenuSettingsActivity
import com.balgram.pure.ui.MoreFeaturesSettingsActivity
import com.balgram.pure.ui.NavigationSettingsActivity
import com.balgram.pure.ui.SpeechSettingsActivity
import com.balgram.pure.ui.SwipeActionsSettingsActivity
import com.balgram.pure.ui.TgWsProxySettingsActivity
import com.balgram.pure.ui.TranslateSettingsActivity
import com.balgram.pure.ui.community.BalgramCommunityHelper
import com.balgram.pure.ui.fonts.FontsSettingsActivity
import com.balgram.pure.ui.fonts.GoogleFontsActivity
import com.balgram.pure.ui.search.BalgramSettingsSearchIndex
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.UserConfig
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.LaunchActivity
import java.util.Locale

/**
 * Handles internal balGram Pure deeplinks:
 * - tg://balgram/<route>
 * - balgram://<route>
 * - balgram://settings/<key>
 * - https://t.me/balgramSettings?s=<key>
 *
 * Preserves legacy route aliases ("elements", "dock", "drawer", "privacy", "more", etc.)
 * mapped cleanly to the settings architecture and gates optional modules via
 * [BalgramFeatureRegistry] (never checking `BuildConfig.IS_LITE` directly).
 */
object BalgramDeeplinkRouter {

    private enum class TierModule {
        AI,
        SPEECH,
        MUSIC_RECAP
    }

    private val RESTRICTED_SETTING_KEYS = setOf(
        "admin", "dev_admin", "about_admin_panel",
        "beta", "about_beta",
        "badges_particles", "wallet_exclusive_skins"
    )

    private fun resolveRequiredModule(route: String): TierModule? = when (route) {
        "ai", "assistant", "ai_chat", "ai_services", "services", "ai_roles", "roles" -> TierModule.AI
        "speech", "stt", "tts" -> TierModule.SPEECH
        "recap", "music_recap" -> TierModule.MUSIC_RECAP
        else -> null
    }

    private fun isModuleAvailable(module: TierModule): Boolean = when (module) {
        TierModule.AI -> BalgramFeatureRegistry.ai().isAvailable
        TierModule.SPEECH -> {
            val speech = BalgramFeatureRegistry.speech()
            speech.isSttAvailable || speech.isTtsAvailable
        }
        TierModule.MUSIC_RECAP -> BalgramFeatureRegistry.musicRecap().isAvailable
    }

    private fun showModuleUnavailableToast(activity: LaunchActivity) {
        Toast.makeText(
            activity,
            BalgramLocale.tr(
                "Этот раздел недоступен в данной сборке",
                "This feature is not available in this build"
            ),
            Toast.LENGTH_SHORT
        ).show()
    }

    @JvmStatic
    fun canHandle(uri: Uri?): Boolean {
        if (uri == null) return false
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return false
        val host = uri.host?.lowercase(Locale.ROOT).orEmpty()
        if ((scheme == "tg" && host == "balgram") || scheme == "balgram") return true
        return SettingsDeeplinkPreviewHelper.extractSettingKey(uri.toString()) != null
    }

    @JvmStatic
    fun canHandle(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val lower = url.trim().lowercase(Locale.ROOT)
        if (lower.startsWith("tg://balgram") ||
            lower.startsWith("tg:balgram") ||
            lower.startsWith("balgram://")
        ) {
            return true
        }
        return SettingsDeeplinkPreviewHelper.extractSettingKey(url) != null
    }

    @JvmStatic
    fun handle(activity: LaunchActivity?, uri: Uri?): Boolean {
        if (activity == null || uri == null || !canHandle(uri)) return false
        val route = extractRoute(uri)
        AndroidUtilities.runOnUIThread {
            executeRoute(activity, route, uri)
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

    private fun executeRoute(activity: LaunchActivity, route: String, uri: Uri? = null) {
        val settingKey = SettingsDeeplinkPreviewHelper.extractSettingKey(uri?.toString())
        if (!settingKey.isNullOrBlank()) {
            val required = resolveRequiredModule(settingKey)
            if (required != null && !isModuleAvailable(required)) {
                showModuleUnavailableToast(activity)
                return
            }
            val entry = BalgramSettingsSearchIndex.findVisibleEntryByKey(settingKey)
            if (entry != null) {
                val customAction = entry.action
                if (customAction != null) {
                    val host = LaunchActivity.getLastFragment() ?: run {
                        val hub = BalgramPureSettingsActivity()
                        try { activity.presentFragment(hub, false, false) } catch (_: Throwable) {}
                        hub
                    }
                    customAction(host)
                } else {
                    BalgramSettingsSearchIndex.setPendingHighlight(entry.targetQuery)
                    try {
                        activity.presentFragment(entry.fragmentFactory(), false, false)
                    } catch (_: Throwable) {
                    }
                }
                return
            }
            // Zero-Clutter: silently drop restricted/hidden keys instead of falling through.
            if (settingKey in RESTRICTED_SETTING_KEYS) return
        }

        val normalizedRoute = route.removePrefix("settings/").trim('/')

        when (normalizedRoute) {
            "auth" -> {
                val code = uri?.getQueryParameter("code").orEmpty()
                if (code.isNotBlank()) {
                    DonorAuthManager.completeAuthFromCode(activity, code)
                }
                return
            }
            "admin" -> {
                if (!com.balgram.pure.badges.BalgramBadgeManager.isCurrentUserDeveloper()) return
                val host = LaunchActivity.getLastFragment() ?: run {
                    val about = AboutBalgramActivity()
                    try { activity.presentFragment(about, false, false) } catch (_: Throwable) {}
                    about
                }
                DevAdminUiHelper.openAdminPanel(host)
                return
            }
            "proxy/toggle" -> {
                val nowOn = TgWsProxyManager.toggle()
                Toast.makeText(
                    activity,
                    BalgramLocale.tr(
                        if (nowOn) "Обход блокировок включён" else "Обход блокировок выключен",
                        if (nowOn) "Proxy bypass enabled" else "Proxy bypass disabled"
                    ),
                    Toast.LENGTH_SHORT
                ).show()
                return
            }
            "community" -> {
                val host = LaunchActivity.getLastFragment() ?: run {
                    val about = AboutBalgramActivity()
                    try {
                        activity.presentFragment(about, false, false)
                    } catch (_: Throwable) {
                    }
                    about
                }
                BalgramCommunityHelper.openCommunity(host, UserConfig.selectedAccount)
                return
            }
        }

        val requiredModule = resolveRequiredModule(normalizedRoute)
        if (requiredModule != null && !isModuleAvailable(requiredModule)) {
            showModuleUnavailableToast(activity)
            return
        }

        val target: BaseFragment = when (normalizedRoute) {
            "settings", "hub", "" -> BalgramPureSettingsActivity()
            "appearance", "theme", "icons", "seasonal" -> AppearanceSettingsActivity()
            "fonts" -> FontsSettingsActivity()
            "google_fonts" -> GoogleFontsActivity()
            "app_icons", "launcher_icons" -> AppIconsSettingsActivity()
            "icon_packs", "iconpacks", "icon_pack" -> IconPacksSettingsActivity()
            "animations", "performance" -> AnimationsPerformanceActivity()
            "interface", "elements" -> InterfaceHubSettingsActivity()
            "navigation", "dock", "drawer" -> NavigationSettingsActivity()
            "pillstack" -> com.balgram.pure.pillstack.PillStackSettingsActivity()
            "chatlist", "tweaks" -> InterfaceTweaksActivity()
            "profiles", "id_dc", "profile" -> MoreFeaturesSettingsActivity()
            "hide", "clutter", "hide_clutter" -> HideClutterSettingsActivity()
            "chats", "chats_media" -> ChatsMediaSettingsActivity()
            "chat_management" -> ChatManagementSettingsActivity()
            "messages" -> ChatsSettingsActivity()
            "message_menu", "msg_menu" -> MessageMenuSettingsActivity()
            "swipe_actions", "swipe" -> SwipeActionsSettingsActivity()
            "translate", "translation" -> TranslateSettingsActivity()
            "filters", "message_filters" -> FiltersSettingsActivity()
            "local_pins", "pins" -> LocalPinsSettingsActivity()
            "gid", "scambase" -> GidSettingsActivity()
            "calc", "calc_results", "calculator", "smart_input" -> CalcResultsSettingsActivity()
            "privacy", "ghost", "history" -> {
                if (com.balgram.pure.config.BalgramConfig.isPrivacySubsystemDisabled()) {
                    BalgramPureSettingsActivity()
                } else {
                    AyuGramSettingsActivity()
                }
            }
            "proxy", "network", "ws", "websocket", "wsproxy" -> TgWsProxySettingsActivity()
            "more", "useful", "features", "general" -> MoreFeaturesSettingsActivity()
            "ai", "assistant", "ai_chat" -> AiSettingsActivity()
            "ai_services", "services" -> AiServicesListActivity()
            "ai_roles", "roles" -> AiRolesActivity()
            "speech", "stt", "tts" -> SpeechSettingsActivity()
            "badges" -> BadgesSettingsActivity()
            "hall_of_fame", "hof" -> HallOfFameActivity()
            "voting", "polls" -> FeatureVotingActivity()
            "about", "update", "support" -> AboutBalgramActivity()
            "player" -> com.balgram.pure.player.PlayerSettingsActivity()
            "playlists" -> com.balgram.pure.player.PlaylistsActivity()
            "artists", "music_artists" -> com.balgram.pure.player.MusicArtistsActivity()
            "local_music", "music" -> com.balgram.pure.player.BalgramMusicTabActivity()
            "recap", "music_recap" -> com.balgram.pure.player.MusicRecapActivity()
            "wallet_card", "walletcard" -> com.balgram.pure.wallet.WalletCardCustomizerActivity()
            "media", "camera" -> MediaCameraSettingsActivity()
            "diagnostics", "stats", "logs" -> DiagnosticsSettingsActivity()
            "noref", "noreferral" -> com.balgram.pure.noref.NoReferralSettingsActivity()
            else -> BalgramPureSettingsActivity()
        }

        try {
            activity.presentFragment(target, false, false)
        } catch (_: Throwable) {
        }
    }
}
