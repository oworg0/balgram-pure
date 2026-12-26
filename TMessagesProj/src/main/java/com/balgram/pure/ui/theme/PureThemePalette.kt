package com.balgram.pure.ui.theme

import androidx.core.graphics.ColorUtils
import com.balgram.pure.config.BalgramConfig.DesignStyle
import com.balgram.pure.config.BalgramConfig.PureThemeMode
import com.balgram.pure.i18n.BalgramLocale

/**
 * Flat matte color palette for balGram Pure themes.
 * Guarantees high readability across buttons, bubbles, headers, and docks for every theme+accent combo.
 */
data class PureThemePalette(
    val mode: PureThemeMode,
    val isDark: Boolean,
    val background: Int,
    val surface: Int,
    val surfaceElevated: Int,
    val surfaceMuted: Int,
    val divider: Int,
    val selector: Int,
    val textPrimary: Int,
    val textSecondary: Int,
    val textHint: Int,
    val icon: Int,
    val accent: Int,
    val onAccent: Int,
    val buttonBg: Int,
    val buttonText: Int,
    val inBubble: Int,
    val inBubbleText: Int,
    val inBubbleSecondary: Int,
    val outBubble: Int,
    val outBubbleText: Int,
    val outBubbleSecondary: Int,
    val servicePill: Int,
    val servicePillText: Int,
    val inputPill: Int,
    val switchUnchecked: Int
) {
    data class AccentPreset(
        private val nameRu: String,
        private val nameEn: String,
        val color: Int
    ) {
        val name: String
            get() = BalgramLocale.tr(nameRu, nameEn)

        constructor(name: String, color: Int) : this(name, name, color)
    }

    companion object {
        @JvmField
        val ACCENT_PRESETS: List<AccentPreset> = listOf(
            AccentPreset("По умолчанию", "Default", 0),
            AccentPreset("Telegram", 0xFF2481CC.toInt()),
            AccentPreset("Emerald", 0xFF10B981.toInt()),
            AccentPreset("Indigo", 0xFF6366F1.toInt()),
            AccentPreset("Violet", 0xFF8B5CF6.toInt()),
            AccentPreset("Rose", 0xFFF43F5E.toInt()),
            AccentPreset("Amber", 0xFFF59E0B.toInt()),
            AccentPreset("Teal", 0xFF14B8A6.toInt()),
            AccentPreset("Slate", 0xFF475569.toInt()),
            AccentPreset("Sky", 0xFF0EA5E9.toInt())
        )

        @JvmStatic
        fun contrastOnColor(color: Int): Int {
            return if (ColorUtils.calculateLuminance(color) > 0.56) {
                0xFF0B0B0C.toInt()
            } else {
                0xFFFFFFFF.toInt()
            }
        }

        @JvmStatic
        fun mix(colorA: Int, colorB: Int, ratio: Float): Int {
            return ColorUtils.blendARGB(colorA, colorB, ratio.coerceIn(0f, 1f))
        }

        @JvmStatic
        fun withAlpha(color: Int, alpha: Int): Int {
            return ColorUtils.setAlphaComponent(color, alpha.coerceIn(0, 255))
        }

        @JvmStatic
        fun resolve(
            mode: PureThemeMode,
            style: DesignStyle,
            accentOverride: Int
        ): PureThemePalette? {
            if (mode == PureThemeMode.SYSTEM) return null
            val hasCustomAccent = accentOverride != 0
            val opaqueAccent = accentOverride or 0xFF000000.toInt()

            return when (mode) {
                PureThemeMode.BLACK -> {
                    val isPill = style == DesignStyle.MINIMAL_PILL
                    val bg = if (isPill) 0xFF0B0B0C.toInt() else 0xFF000000.toInt()
                    val surface = if (isPill) 0xFF1A1A1D.toInt() else 0xFF121214.toInt()
                    val elevated = if (isPill) 0xFF232327.toInt() else 0xFF1C1C20.toInt()

                    // Never use stark #FFFFFF accent/buttons/bubbles in AMOLED mode!
                    val defaultAccent = 0xFF3B82F6.toInt()
                    val safeCustom = if (hasCustomAccent && ColorUtils.calculateLuminance(opaqueAccent) > 0.85) {
                        0xFF52525B.toInt()
                    } else opaqueAccent
                    val accent = if (hasCustomAccent) safeCustom else defaultAccent
                    val onAccent = contrastOnColor(accent)

                    val buttonBg = if (hasCustomAccent) accent else 0xFF272B33.toInt()
                    val buttonText = contrastOnColor(buttonBg)

                    // Dark matte or subtly accent-tinted outgoing bubbles (never blinding white)
                    val outBubble = if (hasCustomAccent) {
                        mix(surface, accent, 0.28f)
                    } else {
                        0xFF222732.toInt()
                    }
                    val outText = if (ColorUtils.calculateLuminance(outBubble) > 0.56) {
                        0xFF0B0B0C.toInt()
                    } else {
                        0xFFF8FAFC.toInt()
                    }
                    val outSec = if (outText == 0xFF0B0B0C.toInt()) 0xFF475569.toInt() else 0xFF9CA3AF.toInt()

                    PureThemePalette(
                        mode = mode,
                        isDark = true,
                        background = bg,
                        surface = surface,
                        surfaceElevated = elevated,
                        surfaceMuted = bg,
                        divider = if (isPill) 0xFF26262A.toInt() else 0xFF1F1F24.toInt(),
                        selector = 0x1AFFFFFF,
                        textPrimary = 0xFFF4F4F5.toInt(),
                        textSecondary = 0xFFA1A1AA.toInt(),
                        textHint = 0xFF71717A.toInt(),
                        icon = 0xFFD4D4D8.toInt(),
                        accent = accent,
                        onAccent = onAccent,
                        buttonBg = buttonBg,
                        buttonText = buttonText,
                        inBubble = surface,
                        inBubbleText = 0xFFF4F4F5.toInt(),
                        inBubbleSecondary = 0xFFA1A1AA.toInt(),
                        outBubble = outBubble,
                        outBubbleText = outText,
                        outBubbleSecondary = outSec,
                        servicePill = surface,
                        servicePillText = 0xFFE4E4E7.toInt(),
                        inputPill = surface,
                        switchUnchecked = 0xFF3F3F46.toInt()
                    )
                }

                PureThemeMode.EMERALD -> {
                    // Emerald is a self-contained brand palette with a fixed #10B981 accent.
                    val bg = 0xFF0B0F0E.toInt()
                    val surface = 0xFF151D1A.toInt()
                    val elevated = 0xFF1D2824.toInt()
                    val accent = 0xFF10B981.toInt()
                    val onAccent = 0xFF062018.toInt()
                    val outBubble = 0xFF0F3D30.toInt()

                    PureThemePalette(
                        mode = mode,
                        isDark = true,
                        background = bg,
                        surface = surface,
                        surfaceElevated = elevated,
                        surfaceMuted = bg,
                        divider = 0xFF21302A.toInt(),
                        selector = 0x1F10B981,
                        textPrimary = 0xFFECFDF5.toInt(),
                        textSecondary = 0xFF9AB4AA.toInt(),
                        textHint = 0xFF6B857B.toInt(),
                        icon = 0xFFB5CEC4.toInt(),
                        accent = accent,
                        onAccent = onAccent,
                        buttonBg = accent,
                        buttonText = onAccent,
                        inBubble = surface,
                        inBubbleText = 0xFFECFDF5.toInt(),
                        inBubbleSecondary = 0xFF9AB4AA.toInt(),
                        outBubble = outBubble,
                        outBubbleText = 0xFFFFFFFF.toInt(),
                        outBubbleSecondary = 0xB8D1FAE5.toInt(),
                        servicePill = surface,
                        servicePillText = 0xFFD1FAE5.toInt(),
                        inputPill = surface,
                        switchUnchecked = 0xFF2D3E38.toInt()
                    )
                }

                PureThemeMode.WHITE -> {
                    val bg = 0xFFF4F6F9.toInt()
                    val surface = 0xFFFFFFFF.toInt()
                    val muted = 0xFFEAEEF3.toInt()
                    val accent = if (hasCustomAccent) opaqueAccent else 0xFF2481CC.toInt()
                    val onAccent = contrastOnColor(accent)

                    // Soft light-accent outgoing bubbles (never black!)
                    val outBubble = if (hasCustomAccent) {
                        mix(0xFFFFFFFF.toInt(), opaqueAccent, 0.16f)
                    } else {
                        0xFFDEEEFF.toInt()
                    }
                    val outText = if (ColorUtils.calculateLuminance(outBubble) > 0.56) {
                        0xFF0F172A.toInt()
                    } else {
                        0xFFFFFFFF.toInt()
                    }
                    val outSec = if (outText == 0xFF0F172A.toInt()) 0xFF536980.toInt() else 0xB8FFFFFF.toInt()

                    PureThemePalette(
                        mode = mode,
                        isDark = false,
                        background = bg,
                        surface = surface,
                        surfaceElevated = surface,
                        surfaceMuted = muted,
                        divider = 0xFFE1E5EB.toInt(),
                        selector = 0x12000000,
                        textPrimary = 0xFF0F172A.toInt(),
                        textSecondary = 0xFF64748B.toInt(),
                        textHint = 0xFF94A3B8.toInt(),
                        icon = 0xFF475569.toInt(),
                        accent = accent,
                        onAccent = onAccent,
                        buttonBg = accent,
                        buttonText = onAccent,
                        inBubble = surface,
                        inBubbleText = 0xFF0F172A.toInt(),
                        inBubbleSecondary = 0xFF64748B.toInt(),
                        outBubble = outBubble,
                        outBubbleText = outText,
                        outBubbleSecondary = outSec,
                        servicePill = 0xE6E9EEF5.toInt(),
                        servicePillText = 0xFF334155.toInt(),
                        inputPill = surface,
                        switchUnchecked = 0xFFC5CAD3.toInt()
                    )
                }

                PureThemeMode.SYSTEM -> null
            }
        }

        @JvmStatic
        fun parseHexColor(input: String): Int? {
            val cleaned = input.trim().removePrefix("#")
            if (cleaned.length != 6 && cleaned.length != 8) return null
            val parsed = cleaned.toLongOrNull(16) ?: return null
            return if (cleaned.length == 6) {
                (0xFF000000L or parsed).toInt()
            } else {
                parsed.toInt()
            }
        }

        @JvmStatic
        fun formatHexColor(color: Int): String {
            return String.format("#%06X", color and 0x00FFFFFF)
        }
    }
}
