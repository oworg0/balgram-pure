package com.balgram.pure.settings

import android.content.Context
import android.view.ViewGroup
import com.balgram.pure.tier.AiFeatureModule
import com.balgram.pure.tier.BalgramCapabilitiesProvider
import com.balgram.pure.tier.BalgramFeatureRegistry
import com.balgram.pure.tier.BalgramTierBootstrap
import com.balgram.pure.tier.FullBalgramCapabilities
import com.balgram.pure.tier.LiteBalgramCapabilities
import com.balgram.pure.tier.MusicRecapFeatureModule
import com.balgram.pure.tier.SeasonalParticlesFeatureModule
import com.balgram.pure.tier.SpeechFeatureModule
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Pure JVM unit tests for [BalgramSettingsSearchTierFilter] verifying gating against
 * [BalgramCapabilitiesProvider] and [BalgramFeatureRegistry].
 */
class BalgramSettingsSearchTierFilterTest {

    @After
    fun tearDown() {
        BalgramCapabilitiesProvider.resetToDefault()
        BalgramFeatureRegistry.resetToNoOps()
    }

    @Test
    fun noOpRegistryHidesOptionalModuleEntriesAndKeepsCoreEntries() {
        BalgramFeatureRegistry.resetToNoOps()
        val ids = listOf(
            "appearance_style",
            "chats_messages",
            "ai",
            "ai_services",
            "ai_roles",
            "speech",
            "music_recap",
            "appearance_seasonal"
        )
        assertEquals(
            listOf("appearance_style", "chats_messages"),
            BalgramSettingsSearchTierFilter.filterEntryIds(ids, FullBalgramCapabilities)
        )
    }

    @Test
    fun availableRegistryModulesExposeTheirSearchEntries() {
        BalgramFeatureRegistry.setAi(object : AiFeatureModule {
            override val isAvailable: Boolean = true
            override fun openAssistantSheet(context: Context, initialText: String?): Boolean = true
        })
        BalgramFeatureRegistry.setSpeech(object : SpeechFeatureModule {
            override val isSttAvailable: Boolean = false
            override val isTtsAvailable: Boolean = true
            override fun transcribeAudio(context: Context, audioFile: File, onResult: (String?) -> Unit) = onResult(null)
            override fun speakText(context: Context, text: String): Boolean = true
            override fun stopSpeaking() = Unit
        })
        BalgramFeatureRegistry.setMusicRecap(object : MusicRecapFeatureModule {
            override val isAvailable: Boolean = true
            override fun recordTrackPlay(trackId: String, artist: String, title: String, durationMs: Long) = Unit
            override fun openRecapScreen(context: Context): Boolean = true
        })
        BalgramFeatureRegistry.setSeasonalParticles(object : SeasonalParticlesFeatureModule {
            override val isAvailable: Boolean = true
            override fun attachOverlay(container: ViewGroup): Boolean = true
            override fun detachOverlay(container: ViewGroup) = Unit
        })

        assertTrue(BalgramSettingsSearchTierFilter.isEntryAllowedByTier("ai"))
        assertTrue(BalgramSettingsSearchTierFilter.isEntryAllowedByTier("ai_services"))
        assertTrue(BalgramSettingsSearchTierFilter.isEntryAllowedByTier("ai_roles"))
        assertTrue(BalgramSettingsSearchTierFilter.isEntryAllowedByTier("speech"))
        assertTrue(BalgramSettingsSearchTierFilter.isEntryAllowedByTier("music_recap"))
        assertTrue(BalgramSettingsSearchTierFilter.isEntryAllowedByTier("appearance_seasonal"))
    }

    @Test
    fun blurOnlyEntriesFollowCapabilitiesFlag() {
        assertTrue(BalgramSettingsSearchTierFilter.isEntryAllowedByTier("message_menu_blur", FullBalgramCapabilities))
        assertFalse(BalgramSettingsSearchTierFilter.isEntryAllowedByTier("message_menu_blur", LiteBalgramCapabilities))
        assertTrue(BalgramSettingsSearchTierFilter.isEntryAllowedByTier("chats_menu", LiteBalgramCapabilities))
        assertFalse(BalgramSettingsSearchTierFilter.isEntryAllowedByTier("   ", FullBalgramCapabilities))
    }

    @Test
    fun tierBootstrapTogglesSearchVisibilityToMatchBuildTier() {
        val defaultCaps = BalgramCapabilitiesProvider.defaultCapabilities()
        val expectFull = !defaultCaps.forceLowPerformanceClass
        val optionalIds = listOf(
            "ai",
            "ai_services",
            "ai_roles",
            "speech",
            "music_recap",
            "appearance_seasonal"
        )
        val allIds = listOf("appearance_style", "chats_messages") + optionalIds + listOf("message_menu_blur")

        BalgramTierBootstrap.registerModules()
        val expectedAfterBootstrap = if (expectFull) {
            allIds
        } else {
            listOf("appearance_style", "chats_messages")
        }
        assertEquals(
            expectedAfterBootstrap,
            BalgramSettingsSearchTierFilter.filterEntryIds(allIds, defaultCaps)
        )

        BalgramFeatureRegistry.resetToNoOps()
        for (id in optionalIds) {
            assertFalse("Expected $id to be hidden when registry is reset to no-ops",
                BalgramSettingsSearchTierFilter.isEntryAllowedByTier(id, FullBalgramCapabilities))
        }
    }
}
