package com.balgram.pure.chats

import com.balgram.pure.config.BalgramConfig
import org.telegram.messenger.MessagesController
import org.telegram.ui.Components.FilterTabsView
import java.util.Collections

/**
 * Resolves and applies the configured startup chat folder on cold start.
 *
 * Falls back safely to All Chats when the configured folder ID does not exist
 * (or when [BalgramConfig.KEY_DEFAULT_FOLDER_ID] is `-1`).
 */
object DefaultFolderHelper {

    private val appliedAccounts: MutableSet<Int> = Collections.synchronizedSet(HashSet())

    @JvmStatic
    fun resetColdStartStateForTesting() {
        appliedAccounts.clear()
    }

    /**
     * Pure folder-index lookup for a list of folder IDs (with default tab ID indicated).
     */
    @JvmStatic
    fun resolveTabIndexById(
        configuredFolderId: Int,
        folderIds: List<Int>,
        defaultTabIndex: Int
    ): Int {
        if (configuredFolderId == BalgramConfig.DEFAULT_FOLDER_ID_ALL) {
            return if (defaultTabIndex >= 0) defaultTabIndex else 0
        }
        val idx = folderIds.indexOfFirst { it == configuredFolderId }
        return if (idx >= 0) idx else if (defaultTabIndex >= 0) defaultTabIndex else 0
    }

    /**
     * Applies [BalgramConfig.getDefaultFolderId] once per process cold start per account
     * when `FilterTabsView` builds its initial tabs.
     */
    @JvmStatic
    fun applyInitialFolder(
        currentAccount: Int,
        filterTabsView: FilterTabsView?,
        filters: List<MessagesController.DialogFilter>?,
        currentSelectedType: Int,
        isColdInit: Boolean
    ): Int {
        if (!isColdInit || filterTabsView == null || filters == null || filters.size <= 1) {
            return currentSelectedType
        }
        if (!appliedAccounts.add(currentAccount)) {
            return currentSelectedType
        }
        val targetFolderId = BalgramConfig.getDefaultFolderId()
        if (targetFolderId == BalgramConfig.DEFAULT_FOLDER_ID_ALL) {
            return currentSelectedType
        }

        val defaultTabId = filterTabsView.getDefaultTabId()
        val foundIndex = filters.indexOfFirst { it != null && !it.isDefault && it.id == targetFolderId }
        val resolvedIndex = if (foundIndex >= 0) {
            foundIndex
        } else if (defaultTabId >= 0) {
            defaultTabId
        } else if (currentSelectedType in filters.indices) {
            currentSelectedType
        } else {
            0
        }

        if (foundIndex >= 0) {
            filterTabsView.selectTabWithStableId(filters[foundIndex].localId)
        } else if (defaultTabId >= 0) {
            val defaultFilter = filters.getOrNull(defaultTabId)
            if (defaultFilter != null) {
                filterTabsView.selectTabWithStableId(defaultFilter.localId)
            }
        }
        return resolvedIndex
    }
}
