package com.balgram.pure.config

import com.balgram.pure.tier.BalgramCapabilitiesProvider
import com.balgram.pure.tier.BalgramFeatureRegistry
import com.balgram.pure.tier.FullBalgramCapabilities
import com.balgram.pure.tier.LiteBalgramCapabilities
import com.balgram.pure.tier.NoOpAiFeatureModule
import com.balgram.pure.tier.NoOpDocumentViewerFeatureModule
import com.balgram.pure.tier.NoOpMusicRecapFeatureModule
import com.balgram.pure.tier.NoOpSeasonalParticlesFeatureModule
import com.balgram.pure.tier.NoOpSpeechFeatureModule
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM unit tests verifying Stage 4 [BalgramConfig] split compatibility,
 * key/default stability (including Stage 2 privacy defaults), and [BalgramCapabilities]
 * / [BalgramFeatureRegistry] contracts.
 */
class BalgramConfigCompatTest {

    @After
    fun tearDown() {
        BalgramCapabilitiesProvider.resetToDefault()
        BalgramFeatureRegistry.resetToNoOps()
    }

    @Test
    fun prefsNameMatchesLegacyValue() {
        assertEquals("balgram_pure_config", BalgramConfig.PREFS_NAME)
        assertEquals(BalgramConfigStore.PREFS_NAME, BalgramConfig.PREFS_NAME)
    }

    @Test
    fun facadeKeyConstantsMatchOwningDomainModules() {
        assertEquals("tgws_enabled", BalgramConfig.KEY_TGWS_ENABLED)
        assertEquals(BalgramProxyConfig.KEY_TGWS_ENABLED, BalgramConfig.KEY_TGWS_ENABLED)
        assertEquals("tgws_cf_worker_secret", BalgramConfig.KEY_TGWS_CF_WORKER_SECRET)
        assertEquals(BalgramProxyConfig.KEY_TGWS_CF_WORKER_SECRET, BalgramConfig.KEY_TGWS_CF_WORKER_SECRET)

        assertEquals("ayu_ghost_enabled", BalgramConfig.KEY_AYU_GHOST_ENABLED)
        assertEquals(BalgramGhostConfig.KEY_AYU_GHOST_ENABLED, BalgramConfig.KEY_AYU_GHOST_ENABLED)
        assertEquals("ayu_db_encryption_enabled", BalgramConfig.KEY_AYU_DB_ENCRYPTION_ENABLED)
        assertEquals(BalgramGhostConfig.KEY_AYU_DB_ENCRYPTION_ENABLED, BalgramConfig.KEY_AYU_DB_ENCRYPTION_ENABLED)
        assertEquals("ayu_retention_days", BalgramConfig.KEY_AYU_RETENTION_DAYS)
        assertEquals(90, BalgramConfig.DEFAULT_AYU_RETENTION_DAYS)

        assertEquals("local_pins_enabled", BalgramConfig.KEY_LOCAL_PINS_ENABLED)
        assertEquals(BalgramChatsConfig.KEY_LOCAL_PINS_ENABLED, BalgramConfig.KEY_LOCAL_PINS_ENABLED)
        assertEquals("filters_rules_json", BalgramConfig.KEY_FILTERS_RULES_JSON)
        assertEquals(BalgramChatsConfig.KEY_FILTERS_RULES_JSON, BalgramConfig.KEY_FILTERS_RULES_JSON)

        assertEquals("pure_theme_mode", BalgramConfig.KEY_PURE_THEME_MODE)
        assertEquals(BalgramThemeConfig.KEY_PURE_THEME_MODE, BalgramConfig.KEY_PURE_THEME_MODE)
        assertEquals("design_style", BalgramConfig.KEY_DESIGN_STYLE)
        assertEquals(BalgramThemeConfig.KEY_DESIGN_STYLE, BalgramConfig.KEY_DESIGN_STYLE)

        assertEquals("pure_analytics_enabled", BalgramConfig.KEY_ANALYTICS_ENABLED)
        assertEquals(BalgramAiSecurityConfig.KEY_ANALYTICS_ENABLED, BalgramConfig.KEY_ANALYTICS_ENABLED)
        assertEquals("pure_crash_upload_enabled", BalgramConfig.KEY_CRASH_UPLOAD_ENABLED)
        assertEquals(BalgramAiSecurityConfig.KEY_CRASH_UPLOAD_ENABLED, BalgramConfig.KEY_CRASH_UPLOAD_ENABLED)
        assertEquals("pure_telemetry_consent_shown", BalgramConfig.KEY_TELEMETRY_CONSENT_SHOWN)
        assertEquals(BalgramAiSecurityConfig.KEY_TELEMETRY_CONSENT_SHOWN, BalgramConfig.KEY_TELEMETRY_CONSENT_SHOWN)
    }

    @Test
    fun uninitializedDefaultsPreserveStage2PrivacyFalse() {
        assertFalse(BalgramConfig.isInitialized())
        assertFalse(BalgramConfig.isAnalyticsEnabled())
        assertFalse(BalgramConfig.isCrashUploadEnabled())
        assertFalse(BalgramConfig.isTelemetryConsentShown())
        assertFalse(BalgramConfig.isAyuDbEncryptionEnabled())
        assertFalse(BalgramConfig.isTgWsEnabled())
        assertFalse(BalgramConfig.isLocalPinsBeforeServer())
        assertEquals(90, BalgramConfig.getAyuRetentionDays())
    }

    @Test
    fun enumRoundTripsRemainStable() {
        assertEquals(
            BalgramConfig.PureThemeMode.EMERALD,
            BalgramConfig.PureThemeMode.fromKey(BalgramConfig.PureThemeMode.EMERALD.key)
        )
        assertEquals(
            BalgramConfig.DesignStyle.CLASSIC,
            BalgramConfig.DesignStyle.fromKey("nonexistent_style")
        )
        assertEquals(
            BalgramConfig.SettingsIconStyle.fromKey(BalgramConfig.SettingsIconStyle.MINIMAL_ACCENT.key),
            BalgramConfig.SettingsIconStyle.MINIMAL_ACCENT
        )
    }

    @Test
    fun tierCapabilitiesAndNoOpFeatureRegistryContracts() {
        val full = BalgramCapabilitiesProvider.get()
        assertSame(FullBalgramCapabilities, full)
        assertTrue(full.isBlurAllowed)
        assertFalse(full.forceLowPerformanceClass)
        assertEquals(1.0f, full.bitmapCacheScale, 0.001f)
        assertFalse(full.compactCameraDefault)
        assertTrue(full.allowHighFpsRoundVideo)
        assertFalse(full.hqCoversDownsample)

        BalgramCapabilitiesProvider.set(LiteBalgramCapabilities)
        val lite = BalgramCapabilitiesProvider.get()
        assertFalse(lite.isBlurAllowed)
        assertTrue(lite.forceLowPerformanceClass)
        assertEquals(0.5f, lite.bitmapCacheScale, 0.001f)
        assertTrue(lite.compactCameraDefault)
        assertFalse(lite.allowHighFpsRoundVideo)
        assertTrue(lite.hqCoversDownsample)

        assertSame(NoOpAiFeatureModule, BalgramFeatureRegistry.ai())
        assertFalse(BalgramFeatureRegistry.ai().isAvailable)
        assertSame(NoOpSpeechFeatureModule, BalgramFeatureRegistry.speech())
        assertFalse(BalgramFeatureRegistry.speech().isSttAvailable)
        assertFalse(BalgramFeatureRegistry.speech().isTtsAvailable)
        assertSame(NoOpDocumentViewerFeatureModule, BalgramFeatureRegistry.documentViewers())
        assertFalse(BalgramFeatureRegistry.documentViewers().isPdfViewerAvailable)
        assertSame(NoOpMusicRecapFeatureModule, BalgramFeatureRegistry.musicRecap())
        assertFalse(BalgramFeatureRegistry.musicRecap().isAvailable)
        assertSame(NoOpSeasonalParticlesFeatureModule, BalgramFeatureRegistry.seasonalParticles())
        assertFalse(BalgramFeatureRegistry.seasonalParticles().isAvailable)
    }

    @Test
    fun wave1aKeysMatchOwningModulesAndDefaults() {
        assertEquals("default_folder_id", BalgramConfig.KEY_DEFAULT_FOLDER_ID)
        assertEquals(BalgramChatsConfig.KEY_DEFAULT_FOLDER_ID, BalgramConfig.KEY_DEFAULT_FOLDER_ID)
        assertEquals(-1, BalgramConfig.DEFAULT_FOLDER_ID_ALL)
        assertEquals(BalgramConfig.DEFAULT_FOLDER_ID_ALL, BalgramConfig.getDefaultFolderId())

        assertEquals("round_video_rear_default", BalgramConfig.KEY_ROUND_VIDEO_REAR_DEFAULT)
        assertEquals(BalgramMediaConfig.KEY_ROUND_VIDEO_REAR_DEFAULT, BalgramConfig.KEY_ROUND_VIDEO_REAR_DEFAULT)
        assertFalse(BalgramConfig.isRoundVideoRearDefault())

        assertEquals("message_menu_style", BalgramConfig.KEY_MESSAGE_MENU_STYLE)
        assertEquals(BalgramChatsConfig.KEY_MESSAGE_MENU_STYLE, BalgramConfig.KEY_MESSAGE_MENU_STYLE)
        assertEquals(0, BalgramConfig.MESSAGE_MENU_STYLE_LIST)
        assertEquals(1, BalgramConfig.MESSAGE_MENU_STYLE_TILES)
        assertEquals(2, BalgramConfig.MESSAGE_MENU_STYLE_CAPSULE)
        assertEquals(BalgramConfig.MESSAGE_MENU_STYLE_LIST, BalgramConfig.getMessageMenuStyleMode())

        assertEquals("message_menu_focus", BalgramConfig.KEY_MESSAGE_MENU_FOCUS)
        assertEquals(BalgramChatsConfig.KEY_MESSAGE_MENU_FOCUS, BalgramConfig.KEY_MESSAGE_MENU_FOCUS)
        assertFalse(BalgramConfig.isMessageMenuFocus())

        assertEquals("message_menu_blur", BalgramConfig.KEY_MESSAGE_MENU_BLUR)
        assertEquals(BalgramChatsConfig.KEY_MESSAGE_MENU_BLUR, BalgramConfig.KEY_MESSAGE_MENU_BLUR)

        assertEquals("message_menu_top_layout", BalgramConfig.KEY_MESSAGE_MENU_TOP_LAYOUT)
        assertEquals(BalgramChatsConfig.KEY_MESSAGE_MENU_TOP_LAYOUT, BalgramConfig.KEY_MESSAGE_MENU_TOP_LAYOUT)
        assertEquals(0, BalgramConfig.MESSAGE_MENU_TOP_LAYOUT_DEFAULT)
        assertEquals(1, BalgramConfig.MESSAGE_MENU_TOP_LAYOUT_COMPACT)
        assertEquals(2, BalgramConfig.MESSAGE_MENU_TOP_LAYOUT_EXPANDED)
        assertEquals(BalgramConfig.MESSAGE_MENU_TOP_LAYOUT_DEFAULT, BalgramConfig.getMessageMenuTopLayout())
    }

    @Test
    fun messageMenuBlurRespectsTierCapabilities() {
        BalgramCapabilitiesProvider.set(FullBalgramCapabilities)
        assertTrue(BalgramConfig.isMessageMenuBlurRaw())
        assertTrue(BalgramConfig.isMessageMenuBlur())

        BalgramCapabilitiesProvider.set(LiteBalgramCapabilities)
        assertTrue(BalgramConfig.isMessageMenuBlurRaw())
        assertFalse(BalgramConfig.isMessageMenuBlur())
    }
}
