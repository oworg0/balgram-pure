package com.balgram.pure.tier

/**
 * `lite` flavor tier bootstrap invoked once during early startup from `BalgramLifecycleHooks.initEarly`.
 *
 * Registers no-op module implementations so optional heavy features (AI, STT/TTS,
 * PDF/HTML viewers, Music Recap, Seasonal Particles) stay disabled and hidden in search/deeplinks.
 */
object BalgramTierBootstrap {
    @JvmStatic
    fun registerModules() {
        BalgramFeatureRegistry.setAi(NoOpAiFeatureModule)
        BalgramFeatureRegistry.setSpeech(NoOpSpeechFeatureModule)
        BalgramFeatureRegistry.setDocumentViewers(NoOpDocumentViewerFeatureModule)
        BalgramFeatureRegistry.setMusicRecap(NoOpMusicRecapFeatureModule)
        BalgramFeatureRegistry.setSeasonalParticles(NoOpSeasonalParticlesFeatureModule)
    }
}
