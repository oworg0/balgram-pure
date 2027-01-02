package com.balgram.pure.config

import com.balgram.pure.tier.BalgramCapabilitiesProvider
import com.balgram.pure.tier.BalgramFeatureRegistry
import com.balgram.pure.tier.BalgramTierBootstrap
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
        BalgramCapabilitiesProvider.setForTest(FullBalgramCapabilities)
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
    fun capabilitiesProviderDefaultOverrideAndResetBehavior() {
        assertSame(FullBalgramCapabilities, BalgramCapabilitiesProvider.resolveForIsLite(false))
        assertFalse(BalgramCapabilitiesProvider.resolveForIsLite(false).forceLowPerformanceClass)
        assertSame(LiteBalgramCapabilities, BalgramCapabilitiesProvider.resolveForIsLite(true))
        assertTrue(BalgramCapabilitiesProvider.resolveForIsLite(true).forceLowPerformanceClass)

        val buildDefault = BalgramCapabilitiesProvider.defaultCapabilities()
        assertSame(buildDefault, BalgramCapabilitiesProvider.get())

        BalgramCapabilitiesProvider.setForTest(LiteBalgramCapabilities)
        assertSame(LiteBalgramCapabilities, BalgramCapabilitiesProvider.get())
        assertTrue(BalgramCapabilitiesProvider.get().forceLowPerformanceClass)

        BalgramCapabilitiesProvider.setForTest(FullBalgramCapabilities)
        assertSame(FullBalgramCapabilities, BalgramCapabilitiesProvider.get())
        assertFalse(BalgramCapabilitiesProvider.get().forceLowPerformanceClass)

        BalgramCapabilitiesProvider.reset()
        assertSame(buildDefault, BalgramCapabilitiesProvider.get())
    }

    @Test
    fun tierBootstrapMatchesActiveBuildTierAndResetsCleanly() {
        val expectFull = !BalgramCapabilitiesProvider.defaultCapabilities().forceLowPerformanceClass
        BalgramTierBootstrap.registerModules()
        assertEquals(expectFull, BalgramFeatureRegistry.ai().isAvailable)
        assertEquals(expectFull, BalgramFeatureRegistry.speech().isSttAvailable)
        assertEquals(expectFull, BalgramFeatureRegistry.speech().isTtsAvailable)
        assertEquals(expectFull, BalgramFeatureRegistry.documentViewers().isPdfViewerAvailable)
        assertEquals(expectFull, BalgramFeatureRegistry.documentViewers().isHtmlViewerAvailable)
        assertEquals(expectFull, BalgramFeatureRegistry.musicRecap().isAvailable)
        assertEquals(expectFull, BalgramFeatureRegistry.seasonalParticles().isAvailable)

        // Calling registerModules() repeatedly must stay idempotent.
        BalgramTierBootstrap.registerModules()
        assertEquals(expectFull, BalgramFeatureRegistry.ai().isAvailable)

        BalgramFeatureRegistry.resetToNoOps()
        assertSame(NoOpAiFeatureModule, BalgramFeatureRegistry.ai())
        assertSame(NoOpSpeechFeatureModule, BalgramFeatureRegistry.speech())
        assertSame(NoOpDocumentViewerFeatureModule, BalgramFeatureRegistry.documentViewers())
        assertSame(NoOpMusicRecapFeatureModule, BalgramFeatureRegistry.musicRecap())
        assertSame(NoOpSeasonalParticlesFeatureModule, BalgramFeatureRegistry.seasonalParticles())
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

    @Test
    fun wave2aKeysMatchOwningModulesDefaultsAndBounds() {
        // Feature 1: Extended text size reduction (BalgramThemeConfig)
        assertEquals("min_font_size_override", BalgramConfig.KEY_MIN_FONT_SIZE_OVERRIDE)
        assertEquals(BalgramThemeConfig.KEY_MIN_FONT_SIZE_OVERRIDE, BalgramConfig.KEY_MIN_FONT_SIZE_OVERRIDE)
        assertFalse(BalgramConfig.isMinFontSizeOverride())

        assertEquals("app_ui_font_scale", BalgramConfig.KEY_APP_UI_FONT_SCALE)
        assertEquals(BalgramThemeConfig.KEY_APP_UI_FONT_SCALE, BalgramConfig.KEY_APP_UI_FONT_SCALE)
        assertEquals(1.0f, BalgramConfig.DEFAULT_APP_UI_FONT_SCALE, 0.0001f)
        assertEquals(0.75f, BalgramConfig.MIN_APP_UI_FONT_SCALE, 0.0001f)
        assertEquals(1.35f, BalgramConfig.MAX_APP_UI_FONT_SCALE, 0.0001f)
        assertEquals(1.0f, BalgramConfig.getAppUiFontScale(), 0.0001f)

        // Feature 2: Selection & edge scroll (BalgramChatsConfig; legacy media key preserved)
        assertEquals("pure_unlimited_selection", BalgramConfig.KEY_UNLIMITED_SELECTION)
        assertEquals(BalgramMediaConfig.KEY_UNLIMITED_SELECTION, BalgramConfig.KEY_UNLIMITED_SELECTION)

        assertEquals("unlimited_selection", BalgramConfig.KEY_CHAT_UNLIMITED_SELECTION)
        assertEquals(BalgramChatsConfig.KEY_CHAT_UNLIMITED_SELECTION, BalgramConfig.KEY_CHAT_UNLIMITED_SELECTION)
        assertFalse(BalgramConfig.isChatUnlimitedSelectionEnabled())

        assertEquals("swipe_message_selection", BalgramConfig.KEY_SWIPE_MESSAGE_SELECTION)
        assertEquals(BalgramChatsConfig.KEY_SWIPE_MESSAGE_SELECTION, BalgramConfig.KEY_SWIPE_MESSAGE_SELECTION)
        assertFalse(BalgramConfig.isSwipeMessageSelectionEnabled())

        assertEquals("edge_scroll_max_multiplier", BalgramConfig.KEY_EDGE_SCROLL_MAX_MULTIPLIER)
        assertEquals(BalgramChatsConfig.KEY_EDGE_SCROLL_MAX_MULTIPLIER, BalgramConfig.KEY_EDGE_SCROLL_MAX_MULTIPLIER)
        assertEquals(1.0f, BalgramConfig.DEFAULT_EDGE_SCROLL_MAX_MULTIPLIER, 0.0001f)
        assertEquals(1.0f, BalgramConfig.MIN_EDGE_SCROLL_MAX_MULTIPLIER, 0.0001f)
        assertEquals(8.0f, BalgramConfig.MAX_EDGE_SCROLL_MAX_MULTIPLIER, 0.0001f)
        assertEquals(1.0f, BalgramConfig.getEdgeScrollMaxMultiplier(), 0.0001f)

        // Feature 4: Bubble stroke & size scale scaffolding (BalgramThemeConfig)
        assertEquals("bubble_stroke_enabled", BalgramConfig.KEY_BUBBLE_STROKE_ENABLED)
        assertEquals(BalgramThemeConfig.KEY_BUBBLE_STROKE_ENABLED, BalgramConfig.KEY_BUBBLE_STROKE_ENABLED)
        assertFalse(BalgramConfig.isBubbleStrokeEnabled())

        assertEquals("bubble_stroke_width_dp", BalgramConfig.KEY_BUBBLE_STROKE_WIDTH_DP)
        assertEquals(BalgramThemeConfig.KEY_BUBBLE_STROKE_WIDTH_DP, BalgramConfig.KEY_BUBBLE_STROKE_WIDTH_DP)
        assertEquals(1.0f, BalgramConfig.DEFAULT_BUBBLE_STROKE_WIDTH_DP, 0.0001f)
        assertEquals(0.5f, BalgramConfig.MIN_BUBBLE_STROKE_WIDTH_DP, 0.0001f)
        assertEquals(3.0f, BalgramConfig.MAX_BUBBLE_STROKE_WIDTH_DP, 0.0001f)
        assertEquals(1.0f, BalgramConfig.getBubbleStrokeWidthDp(), 0.0001f)

        assertEquals("bubble_size_scale", BalgramConfig.KEY_BUBBLE_SIZE_SCALE)
        assertEquals(BalgramThemeConfig.KEY_BUBBLE_SIZE_SCALE, BalgramConfig.KEY_BUBBLE_SIZE_SCALE)
        assertEquals(1.0f, BalgramConfig.DEFAULT_BUBBLE_SIZE_SCALE, 0.0001f)
        assertEquals(0.85f, BalgramConfig.MIN_BUBBLE_SIZE_SCALE, 0.0001f)
        assertEquals(1.15f, BalgramConfig.MAX_BUBBLE_SIZE_SCALE, 0.0001f)
        assertEquals(1.0f, BalgramConfig.getBubbleSizeScale(), 0.0001f)
    }

    @Test
    fun wave2bKeysMatchOwningModulesDefaultsAndCapabilities() {
        // Feature 1: Compact camera (BalgramMediaConfig)
        assertEquals("compact_camera_button", BalgramConfig.KEY_COMPACT_CAMERA_BUTTON)
        assertEquals(BalgramMediaConfig.KEY_COMPACT_CAMERA_BUTTON, BalgramConfig.KEY_COMPACT_CAMERA_BUTTON)
        BalgramCapabilitiesProvider.set(FullBalgramCapabilities)
        assertFalse(BalgramConfig.isCompactCameraButton())
        assertEquals(9, BalgramCapabilitiesProvider.get().maxStickerGifColumns)
        BalgramCapabilitiesProvider.set(LiteBalgramCapabilities)
        assertTrue(BalgramConfig.isCompactCameraButton())
        assertEquals(5, BalgramCapabilitiesProvider.get().maxStickerGifColumns)
        BalgramCapabilitiesProvider.resetToDefault()

        // Feature 2: GIF scrubbing (BalgramMediaConfig)
        assertEquals("gif_seekbar_enabled", BalgramConfig.KEY_GIF_SEEKBAR_ENABLED)
        assertEquals(BalgramMediaConfig.KEY_GIF_SEEKBAR_ENABLED, BalgramConfig.KEY_GIF_SEEKBAR_ENABLED)
        assertTrue(BalgramConfig.isGifSeekbarEnabled())

        // Feature 4: Emoji panel pinch zoom & grid column overrides (BalgramMediaConfig)
        assertEquals("emoji_panel_pinch_zoom", BalgramConfig.KEY_EMOJI_PANEL_PINCH_ZOOM)
        assertEquals(BalgramMediaConfig.KEY_EMOJI_PANEL_PINCH_ZOOM, BalgramConfig.KEY_EMOJI_PANEL_PINCH_ZOOM)
        assertFalse(BalgramConfig.isEmojiPanelPinchZoomEnabled())

        assertEquals("stickers_grid_columns", BalgramConfig.KEY_STICKERS_GRID_COLUMNS)
        assertEquals(BalgramMediaConfig.KEY_STICKERS_GRID_COLUMNS, BalgramConfig.KEY_STICKERS_GRID_COLUMNS)
        assertEquals(BalgramConfig.AUTO_GRID_COLUMNS, BalgramConfig.getStickersGridColumns())

        assertEquals("emoji_grid_columns", BalgramConfig.KEY_EMOJI_GRID_COLUMNS)
        assertEquals(BalgramMediaConfig.KEY_EMOJI_GRID_COLUMNS, BalgramConfig.KEY_EMOJI_GRID_COLUMNS)
        assertEquals(BalgramConfig.AUTO_GRID_COLUMNS, BalgramConfig.getEmojiGridColumns())

        assertEquals("gifs_grid_columns", BalgramConfig.KEY_GIFS_GRID_COLUMNS)
        assertEquals(BalgramMediaConfig.KEY_GIFS_GRID_COLUMNS, BalgramConfig.KEY_GIFS_GRID_COLUMNS)
        assertEquals(BalgramConfig.AUTO_GRID_COLUMNS, BalgramConfig.getGifsGridColumns())

        // Feature 5: Music Wave 2 (BalgramPlayerConfig)
        assertEquals("music_fullscreen_mode", BalgramConfig.KEY_MUSIC_FULLSCREEN_MODE)
        assertEquals(BalgramPlayerConfig.KEY_MUSIC_FULLSCREEN_MODE, BalgramConfig.KEY_MUSIC_FULLSCREEN_MODE)
        assertFalse(BalgramConfig.isMusicFullscreenMode())

        assertEquals("music_hide_status_bar", BalgramConfig.KEY_MUSIC_HIDE_STATUS_BAR)
        assertEquals(BalgramPlayerConfig.KEY_MUSIC_HIDE_STATUS_BAR, BalgramConfig.KEY_MUSIC_HIDE_STATUS_BAR)
        assertFalse(BalgramConfig.isMusicHideStatusBar())

        assertEquals("music_word_by_word_lyrics", BalgramConfig.KEY_MUSIC_WORD_BY_WORD_LYRICS)
        assertEquals(BalgramPlayerConfig.KEY_MUSIC_WORD_BY_WORD_LYRICS, BalgramConfig.KEY_MUSIC_WORD_BY_WORD_LYRICS)
        assertTrue(BalgramConfig.isMusicWordByWordLyrics())

        assertEquals("music_hq_covers", BalgramConfig.KEY_MUSIC_HQ_COVERS)
        assertEquals(BalgramPlayerConfig.KEY_MUSIC_HQ_COVERS, BalgramConfig.KEY_MUSIC_HQ_COVERS)
        assertTrue(BalgramConfig.isMusicHqCovers())
    }
}
