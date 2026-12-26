package com.balgram.pure.icons

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.balgram.pure.config.BalgramConfig
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.R

/**
 * Central manager for all 13 balGram Pure launcher icons (1 default emerald + 12 themed).
 * Uses <activity-alias> entries in AndroidManifest.xml with PackageManager.DONT_KILL_APP.
 * Keeping DefaultIcon pointing to balGram (emerald) guarantees seamless APK updates.
 */
object BalgramIconManager {

    const val KEY_LAUNCHER_ICON = "pure_launcher_icon"

    enum class AppIcon(
        val id: String,
        val aliasClassName: String,
        val title: String,
        val previewRes: Int,
        val isDefault: Boolean = false
    ) {
        BALGRAM(
            id = "balgram_pure",
            aliasClassName = "org.telegram.messenger.DefaultIcon",
            title = "balGram",
            previewRes = R.drawable.ic_launcher_balgram_pure,
            isDefault = true
        ),
        WINTER(
            id = "balgram_winter",
            aliasClassName = "org.telegram.messenger.BalgramWinterIcon",
            title = "Winter",
            previewRes = R.drawable.ic_launcher_balgram_winter
        ),
        SUMMER(
            id = "balgram_summer",
            aliasClassName = "org.telegram.messenger.BalgramSummerIcon",
            title = "Summer",
            previewRes = R.drawable.ic_launcher_balgram_summer
        ),
        SPRING(
            id = "balgram_spring",
            aliasClassName = "org.telegram.messenger.BalgramSpringIcon",
            title = "Spring",
            previewRes = R.drawable.ic_launcher_balgram_spring
        ),
        AUTUMN(
            id = "balgram_autumn",
            aliasClassName = "org.telegram.messenger.BalgramAutumnIcon",
            title = "Autumn",
            previewRes = R.drawable.ic_launcher_balgram_autumn
        ),
        RDR2(
            id = "balgram_rdr2",
            aliasClassName = "org.telegram.messenger.BalgramRdr2Icon",
            title = "RDR2",
            previewRes = R.drawable.ic_launcher_balgram_rdr2
        ),
        GTAVI(
            id = "balgram_gtavi",
            aliasClassName = "org.telegram.messenger.BalgramGtaviIcon",
            title = "GTA VI",
            previewRes = R.drawable.ic_launcher_balgram_gtavi
        ),
        NASA(
            id = "balgram_nasa",
            aliasClassName = "org.telegram.messenger.BalgramNasaIcon",
            title = "NASA",
            previewRes = R.drawable.ic_launcher_balgram_nasa
        ),
        SUNSET(
            id = "balgram_sunset",
            aliasClassName = "org.telegram.messenger.BalgramSunsetIcon",
            title = "Sunset",
            previewRes = R.drawable.ic_launcher_balgram_sunset
        ),
        AMONG_US(
            id = "balgram_amongus",
            aliasClassName = "org.telegram.messenger.BalgramAmongusIcon",
            title = "Among Us",
            previewRes = R.drawable.ic_launcher_balgram_amongus
        ),
        CYBERPUNK(
            id = "balgram_cyberpunk",
            aliasClassName = "org.telegram.messenger.BalgramCyberpunkIcon",
            title = "Cyberpunk",
            previewRes = R.drawable.ic_launcher_balgram_cyberpunk
        ),
        GITHUB(
            id = "balgram_github",
            aliasClassName = "org.telegram.messenger.BalgramGithubIcon",
            title = "GitHub",
            previewRes = R.drawable.ic_launcher_balgram_github
        ),
        AMETHYST(
            id = "balgram_amethyst",
            aliasClassName = "org.telegram.messenger.BalgramAmethystIcon",
            title = "Amethyst",
            previewRes = R.drawable.ic_launcher_balgram_amethyst
        );

        fun componentName(context: Context): ComponentName =
            ComponentName(context.packageName, aliasClassName)

        companion object {
            @JvmStatic
            fun fromId(id: String?): AppIcon =
                values().firstOrNull { it.id == id } ?: BALGRAM
        }
    }

    private val STOCK_TELEGRAM_ALIASES = arrayOf(
        "org.telegram.messenger.VintageIcon",
        "org.telegram.messenger.AquaIcon",
        "org.telegram.messenger.PremiumIcon",
        "org.telegram.messenger.TurboIcon",
        "org.telegram.messenger.NoxIcon"
    )

    @JvmStatic
    fun getActiveIcon(context: Context? = ApplicationLoader.applicationContext): AppIcon {
        val ctx = context ?: return AppIcon.BALGRAM
        val pm = ctx.packageManager
        for (icon in AppIcon.values()) {
            val state = pm.getComponentEnabledSetting(icon.componentName(ctx))
            if (state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                return icon
            }
        }
        return if (BalgramConfig.isInitialized()) {
            AppIcon.fromId(BalgramConfig.getString(KEY_LAUNCHER_ICON, AppIcon.BALGRAM.id))
        } else {
            AppIcon.BALGRAM
        }
    }

    @JvmStatic
    fun setIcon(context: Context, icon: AppIcon): Boolean {
        return try {
            val pm = context.packageManager
            val pkg = context.packageName
            // Enable the target FIRST so the launcher never sees zero enabled entry points.
            pm.setComponentEnabledSetting(
                icon.componentName(context),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
            )
            for (other in AppIcon.values()) {
                if (other != icon) {
                    pm.setComponentEnabledSetting(
                        other.componentName(context),
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP
                    )
                }
            }
            for (stockAlias in STOCK_TELEGRAM_ALIASES) {
                try {
                    pm.setComponentEnabledSetting(
                        ComponentName(pkg, stockAlias),
                        PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                        PackageManager.DONT_KILL_APP
                    )
                } catch (_: Throwable) {
                }
            }
            if (BalgramConfig.isInitialized()) {
                BalgramConfig.setString(KEY_LAUNCHER_ICON, icon.id)
            }
            true
        } catch (_: Throwable) {
            false
        }
    }

    @JvmStatic
    fun isAnyBalgramAliasEnabled(context: Context): Boolean {
        val pm = context.packageManager
        return AppIcon.values().any { icon ->
            val state = pm.getComponentEnabledSetting(icon.componentName(context))
            state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                (state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && icon.isDefault)
        }
    }
}
