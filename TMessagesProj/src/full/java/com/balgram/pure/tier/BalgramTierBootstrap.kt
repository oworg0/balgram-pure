package com.balgram.pure.tier

import android.content.Context
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import com.balgram.pure.ai.BalgramAiSheetHelper
import com.balgram.pure.config.BalgramConfig
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.media.PureHtmlViewerActivity
import com.balgram.pure.media.PurePdfViewerActivity
import com.balgram.pure.player.BalgramMusicRecapManager
import com.balgram.pure.player.MusicRecapActivity
import com.balgram.pure.seasonal.SeasonalOverlayView
import com.balgram.pure.speech.BalgramSttManager
import com.balgram.pure.speech.BalgramTtsManager
import com.balgram.pure.ui.AiSettingsActivity
import org.telegram.messenger.AndroidUtilities
import org.telegram.ui.LaunchActivity
import java.io.File

/**
 * Full-tier feature module implementations wired into [BalgramFeatureRegistry].
 *
 * Objects avoid Android framework initialization in constructors/init blocks so
 * [BalgramTierBootstrap.registerModules] remains safe in pure JVM unit tests.
 */
object FullAiFeatureModule : AiFeatureModule {
    override val isAvailable: Boolean = true

    override fun openAssistantSheet(context: Context, initialText: String?): Boolean {
        val text = initialText?.trim().orEmpty()
        if (text.isNotEmpty()) {
            BalgramAiSheetHelper.showAiResultSheet(
                context = context,
                title = BalgramLocale.tr("AI-ассистент", "AI Assistant"),
                subtitle = BalgramConfig.getAiModel(),
                prompt = text
            )
            return true
        }
        val host = LaunchActivity.getLastFragment()
        return when {
            host != null -> {
                host.presentFragment(AiSettingsActivity())
                true
            }
            context is LaunchActivity -> {
                context.presentFragment(AiSettingsActivity(), false, false)
                true
            }
            else -> false
        }
    }
}

object FullSpeechFeatureModule : SpeechFeatureModule {
    override val isSttAvailable: Boolean = true
    override val isTtsAvailable: Boolean = true

    override fun transcribeAudio(context: Context, audioFile: File, onResult: (String?) -> Unit) {
        if (!audioFile.exists()) {
            onResult(null)
            return
        }
        BalgramSttManager.transcribeFile(context, audioFile) { result ->
            onResult(result.getOrNull()?.text)
        }
    }

    override fun speakText(context: Context, text: String): Boolean {
        val clean = text.trim()
        if (clean.isEmpty()) return false
        BalgramTtsManager.speakMessage(context, "registry_${clean.hashCode()}", clean)
        return true
    }

    override fun stopSpeaking() {
        BalgramTtsManager.stop()
    }
}

object FullDocumentViewerFeatureModule : DocumentViewerFeatureModule {
    override val isPdfViewerAvailable: Boolean = true
    override val isHtmlViewerAvailable: Boolean = true

    override fun openPdf(context: Context, file: File, title: String?): Boolean {
        if (!file.exists()) return false
        val host = LaunchActivity.getLastFragment() ?: return false
        val displayTitle = title?.takeIf { it.isNotBlank() } ?: file.name
        host.presentFragment(PurePdfViewerActivity(file, displayTitle))
        return true
    }

    override fun openHtml(context: Context, file: File, title: String?): Boolean {
        if (!file.exists()) return false
        val host = LaunchActivity.getLastFragment() ?: return false
        val displayTitle = title?.takeIf { it.isNotBlank() } ?: file.name
        host.presentFragment(PureHtmlViewerActivity(file, displayTitle))
        return true
    }
}

object FullMusicRecapFeatureModule : MusicRecapFeatureModule {
    override val isAvailable: Boolean = true

    override fun recordTrackPlay(trackId: String, artist: String, title: String, durationMs: Long) {
        BalgramMusicRecapManager.recordTrackPlay(trackId, artist, title, durationMs)
    }

    override fun openRecapScreen(context: Context): Boolean {
        val host = LaunchActivity.getLastFragment()
        return when {
            context is LaunchActivity -> {
                context.presentFragment(MusicRecapActivity(), false, false)
                true
            }
            host != null -> {
                host.presentFragment(MusicRecapActivity())
                true
            }
            else -> false
        }
    }
}

object FullSeasonalParticlesFeatureModule : SeasonalParticlesFeatureModule {
    private const val OVERLAY_TAG = "balgram_seasonal_overlay_view"

    override val isAvailable: Boolean = true

    override fun attachOverlay(container: ViewGroup): Boolean {
        val existing = container.findViewWithTag<View>(OVERLAY_TAG) as? SeasonalOverlayView
        if (existing != null) {
            existing.refreshAppearance()
            return true
        }
        val overlay = SeasonalOverlayView(container.context).apply {
            tag = OVERLAY_TAG
        }
        val heightPx = AndroidUtilities.dp(260f)
        val lp = when (container) {
            is FrameLayout -> FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                heightPx,
                Gravity.TOP
            )
            else -> ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                heightPx
            )
        }
        container.addView(overlay, lp)
        return true
    }

    override fun detachOverlay(container: ViewGroup) {
        val existing = container.findViewWithTag<View>(OVERLAY_TAG) as? SeasonalOverlayView ?: return
        existing.destroy()
        container.removeView(existing)
    }
}

/**
 * `full` flavor tier bootstrap invoked once during early startup from `BalgramLifecycleHooks.initEarly`.
 */
object BalgramTierBootstrap {
    @JvmStatic
    fun registerModules() {
        BalgramFeatureRegistry.setAi(FullAiFeatureModule)
        BalgramFeatureRegistry.setSpeech(FullSpeechFeatureModule)
        BalgramFeatureRegistry.setDocumentViewers(FullDocumentViewerFeatureModule)
        BalgramFeatureRegistry.setMusicRecap(FullMusicRecapFeatureModule)
        BalgramFeatureRegistry.setSeasonalParticles(FullSeasonalParticlesFeatureModule)
    }
}
