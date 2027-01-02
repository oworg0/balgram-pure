package com.balgram.pure.settings

import com.balgram.pure.deeplink.BalgramDeeplinkRouter
import com.balgram.pure.i18n.BalgramLocale
import com.balgram.pure.tier.BalgramCapabilitiesProvider
import com.balgram.pure.ui.search.BalgramSettingsSearchIndex
import org.telegram.ui.Cells.SettingsSearchCell
import org.telegram.ui.Components.UItem
import org.telegram.ui.LaunchActivity
import org.telegram.ui.ProfileActivity

/**
 * Bridges [BalgramSettingsSearchIndex] into Telegram's `SettingsActivity` search list
 * via a single-line delegation hook, routing clicks through [BalgramDeeplinkRouter] and
 * respecting [BalgramSettingsSearchTierFilter].
 */
object BalgramSettingsSearchHelper {

    @JvmStatic
    fun appendSearchResults(items: ArrayList<UItem>?, rawQuery: String?) {
        if (items == null || rawQuery.isNullOrBlank()) return
        val caps = BalgramCapabilitiesProvider.get()
        val matches = BalgramSettingsSearchTierFilter.filterEntries(
            BalgramSettingsSearchIndex.search(rawQuery),
            { it.id },
            caps
        )
        if (matches.isEmpty()) return

        items.add(UItem.asGraySection(BalgramLocale.tr("Настройки balGram Pure", "balGram Pure Settings")))
        for (entry in matches) {
            val link = BalgramSettingsSearchIndex.buildSettingLink(entry.id)
            val hash = entry.id.hashCode() and 0x7FFFFFFF
            val guid = -(if (hash == 0) 1 else hash)
            val parts = entry.section.split(" → ").filter { it.isNotBlank() }
            val pathArg1 = parts.getOrNull(0)
            val pathArg2 = if (parts.size > 1) parts.drop(1).joinToString(" → ") else null

            val result = ProfileActivity.SearchAdapter.SearchResult(
                guid,
                entry.title,
                null,
                pathArg1,
                pathArg2,
                entry.iconRes
            ) {
                BalgramSettingsSearchIndex.setPendingHighlight(entry.targetQuery)
                BalgramDeeplinkRouter.handleUrl(LaunchActivity.instance, link)
            }.withLink(link)

            items.add(SettingsSearchCell.Factory.of(entry.title, result))
        }
    }
}
