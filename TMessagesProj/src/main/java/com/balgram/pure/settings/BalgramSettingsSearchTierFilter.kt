package com.balgram.pure.settings

import com.balgram.pure.tier.BalgramCapabilities
import com.balgram.pure.tier.BalgramCapabilitiesProvider
import com.balgram.pure.tier.BalgramFeatureRegistry

/**
 * Pure JVM tier-gating filter for [com.balgram.pure.ui.search.BalgramSettingsSearchIndex] entries.
 *
 * Kept free of Android framework / `R` references so it can be unit tested directly on the JVM.
 * Uses [BalgramCapabilitiesProvider.get] and [BalgramFeatureRegistry] instead of `BuildConfig.IS_LITE`.
 */
object BalgramSettingsSearchTierFilter {

    val AI_ENTRY_IDS: Set<String> = setOf("ai", "ai_services", "ai_roles")
    val SPEECH_ENTRY_IDS: Set<String> = setOf("speech")
    val MUSIC_RECAP_ENTRY_IDS: Set<String> = setOf("music_recap")
    val SEASONAL_ENTRY_IDS: Set<String> = setOf("appearance_seasonal")
    val BLUR_ONLY_ENTRY_IDS: Set<String> = setOf("message_menu_blur")

    @JvmStatic
    @JvmOverloads
    fun isEntryAllowedByTier(
        entryId: String?,
        capabilities: BalgramCapabilities = BalgramCapabilitiesProvider.get()
    ): Boolean {
        if (entryId.isNullOrBlank()) return false
        val id = entryId.trim().lowercase()
        return when {
            id in AI_ENTRY_IDS -> BalgramFeatureRegistry.ai().isAvailable
            id in SPEECH_ENTRY_IDS -> {
                val speech = BalgramFeatureRegistry.speech()
                speech.isSttAvailable || speech.isTtsAvailable
            }
            id in MUSIC_RECAP_ENTRY_IDS -> BalgramFeatureRegistry.musicRecap().isAvailable
            id in SEASONAL_ENTRY_IDS -> BalgramFeatureRegistry.seasonalParticles().isAvailable
            id in BLUR_ONLY_ENTRY_IDS -> capabilities.isBlurAllowed
            else -> true
        }
    }

    @JvmStatic
    @JvmOverloads
    fun filterEntryIds(
        entryIds: List<String>,
        capabilities: BalgramCapabilities = BalgramCapabilitiesProvider.get()
    ): List<String> = entryIds.filter { isEntryAllowedByTier(it, capabilities) }

    @JvmStatic
    @JvmOverloads
    fun <T> filterEntries(
        items: List<T>,
        idSelector: (T) -> String,
        capabilities: BalgramCapabilities = BalgramCapabilitiesProvider.get()
    ): List<T> = items.filter { isEntryAllowedByTier(idSelector(it), capabilities) }
}
