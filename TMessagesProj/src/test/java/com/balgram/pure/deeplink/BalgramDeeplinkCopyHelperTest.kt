package com.balgram.pure.deeplink

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Pure JVM unit tests for [BalgramDeeplinkCopyHelper] canonical URI normalization
 * and formatting.
 */
class BalgramDeeplinkCopyHelperTest {

    @Test
    fun normalizeSettingsPathCanonicalizesValidInputs() {
        assertEquals("chats", BalgramDeeplinkCopyHelper.normalizeSettingsPath("chats"))
        assertEquals("appearance/fonts", BalgramDeeplinkCopyHelper.normalizeSettingsPath("  /Appearance//Fonts/  "))
        assertEquals("player", BalgramDeeplinkCopyHelper.normalizeSettingsPath("balgram://settings/player"))
        assertEquals("camera", BalgramDeeplinkCopyHelper.normalizeSettingsPath("tg://balgram/settings/Camera?from=share#top"))
        assertEquals("icon_packs", BalgramDeeplinkCopyHelper.normalizeSettingsPath("balgram://ICON_PACKS/"))
    }

    @Test
    fun normalizeSettingsPathRejectsInvalidAndTraversalInputs() {
        assertNull(BalgramDeeplinkCopyHelper.normalizeSettingsPath(null))
        assertNull(BalgramDeeplinkCopyHelper.normalizeSettingsPath(""))
        assertNull(BalgramDeeplinkCopyHelper.normalizeSettingsPath("   ///  "))
        assertNull(BalgramDeeplinkCopyHelper.normalizeSettingsPath("../admin"))
        assertNull(BalgramDeeplinkCopyHelper.normalizeSettingsPath("chats/../privacy"))
        assertNull(BalgramDeeplinkCopyHelper.normalizeSettingsPath("chats with spaces"))
        assertNull(BalgramDeeplinkCopyHelper.normalizeSettingsPath("balgram://settings/"))
    }

    @Test
    fun buildSettingsLinkFormatsCanonicalUriOrNull() {
        assertEquals("balgram://settings/chats", BalgramDeeplinkCopyHelper.buildSettingsLink("chats"))
        assertEquals("balgram://settings/music_recap", BalgramDeeplinkCopyHelper.buildSettingsLink("Music_Recap"))
        assertEquals("balgram://settings/messages", BalgramDeeplinkCopyHelper.buildSettingsLink("balgram://settings/messages?ref=1"))
        assertNull(BalgramDeeplinkCopyHelper.buildSettingsLink("../../secret"))
        assertNull(BalgramDeeplinkCopyHelper.buildSettingsLink("   "))
    }

    @Test
    fun buildSettingsLinkOrDefaultFallsBackSafely() {
        assertEquals("balgram://settings/hub", BalgramDeeplinkCopyHelper.buildSettingsLinkOrDefault("   "))
        assertEquals("balgram://settings/appearance", BalgramDeeplinkCopyHelper.buildSettingsLinkOrDefault("../bad", "appearance"))
        assertEquals("balgram://settings/player", BalgramDeeplinkCopyHelper.buildSettingsLinkOrDefault("player", "hub"))
    }
}
