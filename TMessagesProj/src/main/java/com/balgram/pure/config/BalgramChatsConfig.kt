package com.balgram.pure.config

/**
 * Chats, Local Pins, Message Filters, GiD ScamBase, No Referral, and Message Menu settings.
 *
 * Part of the Stage 4 BalgramConfig decomposition; all call sites may continue using
 * [BalgramConfig] as the backward-compatible facade.
 */
object BalgramChatsConfig {
    // --- Local Pins keys ---
    const val KEY_LOCAL_PINS_ENABLED = "local_pins_enabled"

    const val KEY_LOCAL_PINS_BEFORE_SERVER = "local_pins_before_server"

    const val KEY_LOCAL_PINS_SHOW_ICON = "local_pins_show_icon"


    // --- Post/Message Filters keys ---
    const val KEY_FILTERS_ENABLED = "filters_enabled"

    const val KEY_FILTERS_ACTION = "filters_action"

    const val KEY_FILTERS_SCOPE = "filters_scope"

    const val KEY_FILTERS_HIDE_LINKS = "filters_hide_links"

    const val KEY_FILTERS_HIDE_FORWARDS = "filters_hide_forwards"

    const val KEY_FILTERS_RULES_JSON = "filters_rules_json"

    const val FILTERS_ACTION_HIDE = 0

    const val FILTERS_ACTION_COLLAPSE = 1

    const val FILTERS_SCOPE_CHANNELS = 0

    const val FILTERS_SCOPE_GROUPS = 1

    const val FILTERS_SCOPE_ALL = 2


    // --- GiD ScamBase keys ---
    const val KEY_GID_ENABLED = "gid_enabled"

    const val KEY_GID_CACHE_COUNT = "gid_cache_count"

    const val KEY_GID_LAST_UPDATED = "gid_last_updated"

    const val KEY_GID_SOURCE_URL = "gid_source_url"

    const val KEY_GID_AUTO_UPDATE = "gid_auto_update"

    const val KEY_GID_LAST_CHECK = "gid_last_check"

    const val KEY_GID_ETAG = "gid_etag"

    const val KEY_GID_LAST_STATUS = "gid_last_status"


    // --- No Referral keys ---
    const val KEY_NOREF_HIGHLIGHT_ENABLED = "pure_noref_highlight_enabled"

    const val KEY_NOREF_HIGHLIGHT_COLOR = "pure_noref_highlight_color"

    const val KEY_NOREF_ASK_ON_OPEN = "pure_noref_ask_on_open"

    const val KEY_NOREF_OPEN_BOT_WITHOUT_REF = "pure_noref_open_bot_without_ref"

    const val KEY_NOREF_ONLY_SELECTED_CHATS = "pure_noref_only_selected_chats"

    const val KEY_NOREF_CHAT_IDS = "pure_noref_chat_ids"

    const val DEFAULT_NOREF_HIGHLIGHT_COLOR = 0xFF22C58B.toInt()


    // --- Stage 4: Chats & Media Settings keys ---
    const val KEY_HIDE_REACTIONS = "pure_hide_reactions"

    // Gestures
    const val KEY_DOUBLE_TAP_INCOMING = "pure_double_tap_incoming"

    const val KEY_DOUBLE_TAP_OUTGOING = "pure_double_tap_outgoing"

    const val KEY_SWIPE_ACTION = "pure_swipe_action"

    const val KEY_SWIPE_LOOP = "pure_swipe_loop"

    const val KEY_SWIPE_REVERSE_SCROLL = "pure_swipe_reverse_scroll"

    const val KEY_SWIPE_ENABLED_ACTIONS = "pure_swipe_enabled_actions"

    const val KEY_SWIPE_DISABLED_ACTIONS = "pure_swipe_disabled_actions"

    // Message context menu
    const val KEY_MSG_MENU_STYLE = "pure_msg_menu_style"

    const val KEY_MSG_MENU_LIFT_MESSAGE = "pure_msg_menu_lift_message"

    const val KEY_MSG_MENU_GROUP_ACTIONS = "pure_msg_menu_group_actions"

    const val KEY_MSG_MENU_TTS = "pure_msg_menu_tts"

    const val KEY_MSG_MENU_STT = "pure_msg_menu_stt"

    const val KEY_MSG_MENU_AI = "pure_msg_menu_ai"

    const val KEY_MSG_MENU_TRANSLATE = "pure_msg_menu_translate"

    const val KEY_MSG_MENU_PIN = "pure_msg_menu_pin"

    const val KEY_MSG_MENU_COPY_LINK = "pure_msg_menu_copy_link"

    const val KEY_MSG_MENU_SAVE = "pure_msg_menu_save"

    const val KEY_MSG_MENU_REPEAT = "pure_msg_menu_repeat"

    const val KEY_MSG_MENU_CLEAR = "pure_msg_menu_clear"

    const val KEY_MSG_MENU_HISTORY = "pure_msg_menu_history"

    const val KEY_MSG_MENU_REPORT = "pure_msg_menu_report"

    const val KEY_MSG_MENU_DETAILS = "pure_msg_menu_details"

    const val KEY_SHOW_FORWARD_COUNT = "pure_show_forward_count"

    const val KEY_WIDE_CHANNEL_POSTS = "pure_wide_channel_posts"

    const val KEY_PIP_ON_SWIPE = "pure_pip_on_swipe"

    // Default startup folder (-1 = All Chats)
    const val KEY_DEFAULT_FOLDER_ID = "default_folder_id"

    const val DEFAULT_FOLDER_ID_ALL = -1

    // Stage 5 Wave 1A: Message Menu layout scaffolding (UI deferred to PC/device verify)
    const val KEY_MESSAGE_MENU_STYLE = "message_menu_style"

    const val KEY_MESSAGE_MENU_FOCUS = "message_menu_focus"

    const val KEY_MESSAGE_MENU_BLUR = "message_menu_blur"

    const val KEY_MESSAGE_MENU_TOP_LAYOUT = "message_menu_top_layout"

    const val MESSAGE_MENU_STYLE_LIST = 0

    const val MESSAGE_MENU_STYLE_TILES = 1

    const val MESSAGE_MENU_STYLE_CAPSULE = 2

    const val MESSAGE_MENU_TOP_LAYOUT_DEFAULT = 0

    const val MESSAGE_MENU_TOP_LAYOUT_COMPACT = 1

    const val MESSAGE_MENU_TOP_LAYOUT_EXPANDED = 2

    // Stage 5 Wave 2A: Advanced message selection & edge scroll
    // Note: Distinct constant name avoids collision with legacy BalgramMediaConfig.KEY_UNLIMITED_SELECTION ("pure_unlimited_selection").
    const val KEY_CHAT_UNLIMITED_SELECTION = "unlimited_selection"

    const val KEY_SWIPE_MESSAGE_SELECTION = "swipe_message_selection"

    const val KEY_EDGE_SCROLL_MAX_MULTIPLIER = "edge_scroll_max_multiplier"

    const val DEFAULT_EDGE_SCROLL_MAX_MULTIPLIER = 1.0f

    const val MIN_EDGE_SCROLL_MAX_MULTIPLIER = 1.0f

    const val MAX_EDGE_SCROLL_MAX_MULTIPLIER = 8.0f


    // --- Stage 5.1: AI Services keys ---
    const val DEFAULT_GID_URL = "https://raw.githubusercontent.com/oworg0/balgram-pure/scambase/scambase.json"


    // --- Typed Local Pins getters/setters ---
    @JvmStatic
    fun isLocalPinsEnabled(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_LOCAL_PINS_ENABLED, true) else true

    @JvmStatic
    fun setLocalPinsEnabled(value: Boolean) = BalgramConfigStore.setBoolean(KEY_LOCAL_PINS_ENABLED, value)

    @JvmStatic
    fun isLocalPinsBeforeServer(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_LOCAL_PINS_BEFORE_SERVER, false) else false

    @JvmStatic
    fun setLocalPinsBeforeServer(value: Boolean) = BalgramConfigStore.setBoolean(KEY_LOCAL_PINS_BEFORE_SERVER, value)

    @JvmStatic
    fun isLocalPinsShowIcon(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_LOCAL_PINS_SHOW_ICON, true) else true

    @JvmStatic
    fun setLocalPinsShowIcon(value: Boolean) = BalgramConfigStore.setBoolean(KEY_LOCAL_PINS_SHOW_ICON, value)


    // --- Typed Message Filters getters/setters ---
    @JvmStatic
    fun isFiltersEnabled(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_FILTERS_ENABLED, false) else false

    @JvmStatic
    fun setFiltersEnabled(value: Boolean) = BalgramConfigStore.setBoolean(KEY_FILTERS_ENABLED, value)

    @JvmStatic
    fun getFiltersAction(): Int =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getInt(KEY_FILTERS_ACTION, FILTERS_ACTION_COLLAPSE) else FILTERS_ACTION_COLLAPSE

    @JvmStatic
    fun setFiltersAction(action: Int) = BalgramConfigStore.setInt(KEY_FILTERS_ACTION, if (action == FILTERS_ACTION_HIDE) FILTERS_ACTION_HIDE else FILTERS_ACTION_COLLAPSE)

    @JvmStatic
    fun getFiltersScope(): Int {
        val raw = if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getInt(KEY_FILTERS_SCOPE, FILTERS_SCOPE_CHANNELS) else FILTERS_SCOPE_CHANNELS
        return raw.coerceIn(FILTERS_SCOPE_CHANNELS, FILTERS_SCOPE_ALL)
    }

    @JvmStatic
    fun setFiltersScope(scope: Int) = BalgramConfigStore.setInt(KEY_FILTERS_SCOPE, scope.coerceIn(FILTERS_SCOPE_CHANNELS, FILTERS_SCOPE_ALL))

    @JvmStatic
    fun isFiltersHideLinks(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_FILTERS_HIDE_LINKS, false) else false

    @JvmStatic
    fun setFiltersHideLinks(value: Boolean) = BalgramConfigStore.setBoolean(KEY_FILTERS_HIDE_LINKS, value)

    @JvmStatic
    fun isFiltersHideForwards(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_FILTERS_HIDE_FORWARDS, false) else false

    @JvmStatic
    fun setFiltersHideForwards(value: Boolean) = BalgramConfigStore.setBoolean(KEY_FILTERS_HIDE_FORWARDS, value)

    @JvmStatic
    fun getFiltersRulesJson(): String =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getString(KEY_FILTERS_RULES_JSON, "[]") else "[]"

    @JvmStatic
    fun setFiltersRulesJson(json: String) = BalgramConfigStore.setString(KEY_FILTERS_RULES_JSON, json)


    // --- Typed GiD ScamBase getters/setters ---
    @JvmStatic
    fun isGidEnabled(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_GID_ENABLED, true) else true

    @JvmStatic
    fun setGidEnabled(value: Boolean) = BalgramConfigStore.setBoolean(KEY_GID_ENABLED, value)

    @JvmStatic
    fun getGidCacheCount(): Int =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getInt(KEY_GID_CACHE_COUNT, 0) else 0

    @JvmStatic
    fun setGidCacheCount(count: Int) = BalgramConfigStore.setInt(KEY_GID_CACHE_COUNT, count.coerceAtLeast(0))

    @JvmStatic
    fun getGidLastUpdated(): Long =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getLong(KEY_GID_LAST_UPDATED, 0L) else 0L

    @JvmStatic
    fun setGidLastUpdated(timestampMillis: Long) = BalgramConfigStore.setLong(KEY_GID_LAST_UPDATED, timestampMillis)

    @JvmStatic
    fun getGidSourceUrl(): String = DEFAULT_GID_URL

    @JvmStatic
    fun isGidUsingDefaultUrl(): Boolean = true

    @JvmStatic
    fun setGidSourceUrl(url: String) {
        // Locked to the built-in official source only.
        BalgramConfigStore.setString(KEY_GID_SOURCE_URL, "")
    }

    @JvmStatic
    fun isGidAutoUpdateEnabled(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_GID_AUTO_UPDATE, true) else true

    @JvmStatic
    fun setGidAutoUpdateEnabled(value: Boolean) = BalgramConfigStore.setBoolean(KEY_GID_AUTO_UPDATE, value)

    @JvmStatic
    fun getGidLastCheck(): Long =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getLong(KEY_GID_LAST_CHECK, 0L) else 0L

    @JvmStatic
    fun setGidLastCheck(timestampMillis: Long) = BalgramConfigStore.setLong(KEY_GID_LAST_CHECK, timestampMillis)

    @JvmStatic
    fun getGidEtag(): String =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getString(KEY_GID_ETAG, "").trim() else ""

    @JvmStatic
    fun setGidEtag(etag: String?) = BalgramConfigStore.setString(KEY_GID_ETAG, etag?.trim() ?: "")

    @JvmStatic
    fun getGidLastStatus(): String =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getString(KEY_GID_LAST_STATUS, "").trim() else ""

    @JvmStatic
    fun setGidLastStatus(status: String) = BalgramConfigStore.setString(KEY_GID_LAST_STATUS, status.trim())


    // --- Typed Stage 4: Chats & Media getters/setters ---
    @JvmStatic
    fun isHideReactions(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_HIDE_REACTIONS, false) else false

    @JvmStatic
    fun setHideReactions(value: Boolean) = BalgramConfigStore.setBoolean(KEY_HIDE_REACTIONS, value)

    @JvmStatic
    fun getDoubleTapIncoming(): BalgramConfig.DoubleTapAction {
        val raw = if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getString(KEY_DOUBLE_TAP_INCOMING, BalgramConfig.DoubleTapAction.REACTION.key) else BalgramConfig.DoubleTapAction.REACTION.key
        return BalgramConfig.DoubleTapAction.fromKey(raw)
    }

    @JvmStatic
    fun setDoubleTapIncoming(action: BalgramConfig.DoubleTapAction) = BalgramConfigStore.setString(KEY_DOUBLE_TAP_INCOMING, action.key)

    @JvmStatic
    fun getDoubleTapOutgoing(): BalgramConfig.DoubleTapAction {
        val raw = if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getString(KEY_DOUBLE_TAP_OUTGOING, BalgramConfig.DoubleTapAction.REACTION.key) else BalgramConfig.DoubleTapAction.REACTION.key
        return BalgramConfig.DoubleTapAction.fromKey(raw)
    }

    @JvmStatic
    fun setDoubleTapOutgoing(action: BalgramConfig.DoubleTapAction) = BalgramConfigStore.setString(KEY_DOUBLE_TAP_OUTGOING, action.key)

    @JvmStatic
    fun getSwipeAction(): BalgramConfig.SwipeAction {
        val first = getSwipeEnabledActions().firstOrNull()
        if (first != null) return first
        val raw = if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getString(KEY_SWIPE_ACTION, BalgramConfig.SwipeAction.REPLY.key) else BalgramConfig.SwipeAction.REPLY.key
        return BalgramConfig.SwipeAction.fromKey(raw)
    }

    @JvmStatic
    fun setSwipeAction(action: BalgramConfig.SwipeAction) {
        BalgramConfigStore.setString(KEY_SWIPE_ACTION, action.key)
        val enabled = getSwipeEnabledActions().toMutableList()
        enabled.remove(action)
        enabled.add(0, action)
        val disabled = getSwipeDisabledActions().filter { it != action }
        setSwipeActionsLists(enabled, disabled)
    }

    @JvmStatic
    fun isSwipeLoop(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_SWIPE_LOOP, false) else false

    @JvmStatic
    fun setSwipeLoop(value: Boolean) = BalgramConfigStore.setBoolean(KEY_SWIPE_LOOP, value)

    @JvmStatic
    fun isSwipeReverseScroll(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_SWIPE_REVERSE_SCROLL, false) else false

    @JvmStatic
    fun setSwipeReverseScroll(value: Boolean) = BalgramConfigStore.setBoolean(KEY_SWIPE_REVERSE_SCROLL, value)

    private fun parseSwipeList(raw: String): List<BalgramConfig.SwipeAction> {
        if (raw.isBlank()) return emptyList()
        val seen = LinkedHashSet<BalgramConfig.SwipeAction>()
        raw.split(',').forEach { token ->
            val t = token.trim()
            if (t.isNotEmpty()) {
                val match = BalgramConfig.SwipeAction.values().firstOrNull { it.key == t }
                if (match != null) seen.add(match)
            }
        }
        return seen.toList()
    }

    @JvmStatic
    fun getSwipeEnabledActions(): List<BalgramConfig.SwipeAction> {
        if (!BalgramConfigStore.isInitialized()) return parseSwipeList(BalgramGeneralConfig.DEFAULT_SWIPE_ENABLED)
        if (!BalgramConfigStore.contains(KEY_SWIPE_ENABLED_ACTIONS)) {
            return parseSwipeList(BalgramGeneralConfig.DEFAULT_SWIPE_ENABLED)
        }
        return parseSwipeList(BalgramConfigStore.getString(KEY_SWIPE_ENABLED_ACTIONS, BalgramGeneralConfig.DEFAULT_SWIPE_ENABLED))
    }

    @JvmStatic
    fun getSwipeDisabledActions(): List<BalgramConfig.SwipeAction> {
        val enabledSet = getSwipeEnabledActions().toSet()
        val saved = if (BalgramConfigStore.isInitialized() && BalgramConfigStore.contains(KEY_SWIPE_DISABLED_ACTIONS)) {
            parseSwipeList(BalgramConfigStore.getString(KEY_SWIPE_DISABLED_ACTIONS, BalgramGeneralConfig.DEFAULT_SWIPE_DISABLED))
        } else {
            parseSwipeList(BalgramGeneralConfig.DEFAULT_SWIPE_DISABLED)
        }
        val out = ArrayList<BalgramConfig.SwipeAction>()
        for (a in saved) {
            if (a !in enabledSet && a !in out) out.add(a)
        }
        for (a in BalgramConfig.SwipeAction.values()) {
            if (a !in enabledSet && a !in out) out.add(a)
        }
        return out
    }

    @JvmStatic
    fun setSwipeActionsLists(enabled: List<BalgramConfig.SwipeAction>, disabled: List<BalgramConfig.SwipeAction>) {
        val cleanEnabled = enabled.distinct()
        val enabledSet = cleanEnabled.toSet()
        val cleanDisabled = disabled.filter { it !in enabledSet }.distinct().toMutableList()
        for (a in BalgramConfig.SwipeAction.values()) {
            if (a !in enabledSet && a !in cleanDisabled) cleanDisabled.add(a)
        }
        BalgramConfigStore.setString(KEY_SWIPE_ENABLED_ACTIONS, cleanEnabled.joinToString(",") { it.key })
        BalgramConfigStore.setString(KEY_SWIPE_DISABLED_ACTIONS, cleanDisabled.joinToString(",") { it.key })
        cleanEnabled.firstOrNull()?.let { BalgramConfigStore.setString(KEY_SWIPE_ACTION, it.key) }
    }

    @JvmStatic
    fun getPrimarySwipeAction(): BalgramConfig.SwipeAction? = getSwipeEnabledActions().firstOrNull()


    // --- Message menu settings ---
    @JvmStatic
    fun getMessageMenuStyle(): BalgramConfig.MessageMenuStyle {
        val raw = if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getString(KEY_MSG_MENU_STYLE, BalgramConfig.MessageMenuStyle.GLASS.key) else BalgramConfig.MessageMenuStyle.GLASS.key
        return BalgramConfig.MessageMenuStyle.fromKey(raw)
    }

    @JvmStatic
    fun setMessageMenuStyle(style: BalgramConfig.MessageMenuStyle) = BalgramConfigStore.setString(KEY_MSG_MENU_STYLE, style.key)

    @JvmStatic
    fun isMsgMenuLiftMessage(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_MSG_MENU_LIFT_MESSAGE, true) else true

    @JvmStatic
    fun setMsgMenuLiftMessage(value: Boolean) = BalgramConfigStore.setBoolean(KEY_MSG_MENU_LIFT_MESSAGE, value)

    @JvmStatic
    fun isMsgMenuGroupActions(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_MSG_MENU_GROUP_ACTIONS, true) else true

    @JvmStatic
    fun setMsgMenuGroupActions(value: Boolean) = BalgramConfigStore.setBoolean(KEY_MSG_MENU_GROUP_ACTIONS, value)

    @JvmStatic
    fun isMsgMenuTts(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_MSG_MENU_TTS, true) else true

    @JvmStatic
    fun setMsgMenuTts(value: Boolean) = BalgramConfigStore.setBoolean(KEY_MSG_MENU_TTS, value)

    @JvmStatic
    fun isMsgMenuStt(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_MSG_MENU_STT, true) else true

    @JvmStatic
    fun setMsgMenuStt(value: Boolean) = BalgramConfigStore.setBoolean(KEY_MSG_MENU_STT, value)

    @JvmStatic
    fun isMsgMenuAi(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_MSG_MENU_AI, true) else true

    @JvmStatic
    fun setMsgMenuAi(value: Boolean) = BalgramConfigStore.setBoolean(KEY_MSG_MENU_AI, value)

    @JvmStatic
    fun isMsgMenuTranslate(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_MSG_MENU_TRANSLATE, true) else true

    @JvmStatic
    fun setMsgMenuTranslate(value: Boolean) = BalgramConfigStore.setBoolean(KEY_MSG_MENU_TRANSLATE, value)

    @JvmStatic
    fun isMsgMenuPin(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_MSG_MENU_PIN, true) else true

    @JvmStatic
    fun setMsgMenuPin(value: Boolean) = BalgramConfigStore.setBoolean(KEY_MSG_MENU_PIN, value)

    @JvmStatic
    fun isMsgMenuCopyLink(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_MSG_MENU_COPY_LINK, true) else true

    @JvmStatic
    fun setMsgMenuCopyLink(value: Boolean) = BalgramConfigStore.setBoolean(KEY_MSG_MENU_COPY_LINK, value)

    @JvmStatic
    fun isMsgMenuSave(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_MSG_MENU_SAVE, true) else true

    @JvmStatic
    fun setMsgMenuSave(value: Boolean) = BalgramConfigStore.setBoolean(KEY_MSG_MENU_SAVE, value)

    @JvmStatic
    fun isMsgMenuRepeat(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_MSG_MENU_REPEAT, true) else true

    @JvmStatic
    fun setMsgMenuRepeat(value: Boolean) = BalgramConfigStore.setBoolean(KEY_MSG_MENU_REPEAT, value)

    @JvmStatic
    fun isMsgMenuClear(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_MSG_MENU_CLEAR, true) else true

    @JvmStatic
    fun setMsgMenuClear(value: Boolean) = BalgramConfigStore.setBoolean(KEY_MSG_MENU_CLEAR, value)

    @JvmStatic
    fun isMsgMenuHistory(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_MSG_MENU_HISTORY, true) else true

    @JvmStatic
    fun setMsgMenuHistory(value: Boolean) = BalgramConfigStore.setBoolean(KEY_MSG_MENU_HISTORY, value)

    @JvmStatic
    fun isMsgMenuReport(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_MSG_MENU_REPORT, true) else true

    @JvmStatic
    fun setMsgMenuReport(value: Boolean) = BalgramConfigStore.setBoolean(KEY_MSG_MENU_REPORT, value)

    @JvmStatic
    fun isMsgMenuDetails(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_MSG_MENU_DETAILS, true) else true

    @JvmStatic
    fun setMsgMenuDetails(value: Boolean) = BalgramConfigStore.setBoolean(KEY_MSG_MENU_DETAILS, value)

    @JvmStatic
    fun isShowForwardCount(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_SHOW_FORWARD_COUNT, false) else false

    @JvmStatic
    fun setShowForwardCount(value: Boolean) = BalgramConfigStore.setBoolean(KEY_SHOW_FORWARD_COUNT, value)

    @JvmStatic
    fun isWideChannelPosts(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_WIDE_CHANNEL_POSTS, false) else false

    @JvmStatic
    fun setWideChannelPosts(value: Boolean) = BalgramConfigStore.setBoolean(KEY_WIDE_CHANNEL_POSTS, value)

    @JvmStatic
    fun isPipOnSwipe(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_PIP_ON_SWIPE, false) else false

    @JvmStatic
    fun setPipOnSwipe(value: Boolean) = BalgramConfigStore.setBoolean(KEY_PIP_ON_SWIPE, value)

    @JvmStatic
    fun getDefaultFolderId(): Int =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getInt(KEY_DEFAULT_FOLDER_ID, DEFAULT_FOLDER_ID_ALL) else DEFAULT_FOLDER_ID_ALL

    @JvmStatic
    fun setDefaultFolderId(folderId: Int) = BalgramConfigStore.setInt(KEY_DEFAULT_FOLDER_ID, if (folderId < 0) DEFAULT_FOLDER_ID_ALL else folderId)

    // --- Stage 5 Wave 1A: Message Menu scaffolding (effective blur gated by tier capabilities) ---
    @JvmStatic
    fun getMessageMenuStyleMode(): Int {
        val raw = if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getInt(KEY_MESSAGE_MENU_STYLE, MESSAGE_MENU_STYLE_LIST) else MESSAGE_MENU_STYLE_LIST
        return raw.coerceIn(MESSAGE_MENU_STYLE_LIST, MESSAGE_MENU_STYLE_CAPSULE)
    }

    @JvmStatic
    fun setMessageMenuStyleMode(style: Int) =
        BalgramConfigStore.setInt(KEY_MESSAGE_MENU_STYLE, style.coerceIn(MESSAGE_MENU_STYLE_LIST, MESSAGE_MENU_STYLE_CAPSULE))

    @JvmStatic
    fun isMessageMenuFocus(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_MESSAGE_MENU_FOCUS, false) else false

    @JvmStatic
    fun setMessageMenuFocus(value: Boolean) = BalgramConfigStore.setBoolean(KEY_MESSAGE_MENU_FOCUS, value)

    @JvmStatic
    fun isMessageMenuBlurRaw(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_MESSAGE_MENU_BLUR, true) else true

    @JvmStatic
    fun isMessageMenuBlur(): Boolean =
        com.balgram.pure.tier.BalgramCapabilitiesProvider.get().isBlurAllowed && isMessageMenuBlurRaw()

    @JvmStatic
    fun setMessageMenuBlur(value: Boolean) = BalgramConfigStore.setBoolean(KEY_MESSAGE_MENU_BLUR, value)

    @JvmStatic
    fun getMessageMenuTopLayout(): Int {
        val raw = if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getInt(KEY_MESSAGE_MENU_TOP_LAYOUT, MESSAGE_MENU_TOP_LAYOUT_DEFAULT) else MESSAGE_MENU_TOP_LAYOUT_DEFAULT
        return raw.coerceIn(MESSAGE_MENU_TOP_LAYOUT_DEFAULT, MESSAGE_MENU_TOP_LAYOUT_EXPANDED)
    }

    @JvmStatic
    fun setMessageMenuTopLayout(layout: Int) =
        BalgramConfigStore.setInt(KEY_MESSAGE_MENU_TOP_LAYOUT, layout.coerceIn(MESSAGE_MENU_TOP_LAYOUT_DEFAULT, MESSAGE_MENU_TOP_LAYOUT_EXPANDED))

    // --- Stage 5 Wave 2A: Advanced message selection & edge scroll ---
    @JvmStatic
    fun isChatUnlimitedSelectionEnabled(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_CHAT_UNLIMITED_SELECTION, false) else false

    @JvmStatic
    fun setChatUnlimitedSelectionEnabled(value: Boolean) =
        BalgramConfigStore.setBoolean(KEY_CHAT_UNLIMITED_SELECTION, value)

    @JvmStatic
    fun isSwipeMessageSelectionEnabled(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_SWIPE_MESSAGE_SELECTION, false) else false

    @JvmStatic
    fun setSwipeMessageSelectionEnabled(value: Boolean) =
        BalgramConfigStore.setBoolean(KEY_SWIPE_MESSAGE_SELECTION, value)

    @JvmStatic
    fun getEdgeScrollMaxMultiplier(): Float {
        if (!BalgramConfigStore.isInitialized()) return DEFAULT_EDGE_SCROLL_MAX_MULTIPLIER
        val raw = BalgramConfigStore.getFloat(KEY_EDGE_SCROLL_MAX_MULTIPLIER, DEFAULT_EDGE_SCROLL_MAX_MULTIPLIER)
        return if (raw.isFinite()) raw.coerceIn(MIN_EDGE_SCROLL_MAX_MULTIPLIER, MAX_EDGE_SCROLL_MAX_MULTIPLIER)
        else DEFAULT_EDGE_SCROLL_MAX_MULTIPLIER
    }

    @JvmStatic
    fun setEdgeScrollMaxMultiplier(value: Float) {
        val sanitized = if (value.isFinite()) value.coerceIn(MIN_EDGE_SCROLL_MAX_MULTIPLIER, MAX_EDGE_SCROLL_MAX_MULTIPLIER)
        else DEFAULT_EDGE_SCROLL_MAX_MULTIPLIER
        BalgramConfigStore.setFloat(KEY_EDGE_SCROLL_MAX_MULTIPLIER, sanitized)
    }


    // --- Typed No Referral ---
    @JvmStatic
    fun isNoRefHighlightEnabled(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_NOREF_HIGHLIGHT_ENABLED, false) else false

    @JvmStatic
    fun setNoRefHighlightEnabled(value: Boolean) = BalgramConfigStore.setBoolean(KEY_NOREF_HIGHLIGHT_ENABLED, value)

    @JvmStatic
    fun getNoRefHighlightColor(): Int =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getInt(KEY_NOREF_HIGHLIGHT_COLOR, DEFAULT_NOREF_HIGHLIGHT_COLOR)
        else DEFAULT_NOREF_HIGHLIGHT_COLOR

    @JvmStatic
    fun setNoRefHighlightColor(color: Int) = BalgramConfigStore.setInt(KEY_NOREF_HIGHLIGHT_COLOR, color)

    @JvmStatic
    fun isNoRefAskOnOpen(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_NOREF_ASK_ON_OPEN, true) else true

    @JvmStatic
    fun setNoRefAskOnOpen(value: Boolean) = BalgramConfigStore.setBoolean(KEY_NOREF_ASK_ON_OPEN, value)

    @JvmStatic
    fun isNoRefOpenBotWithoutRef(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_NOREF_OPEN_BOT_WITHOUT_REF, true) else true

    @JvmStatic
    fun setNoRefOpenBotWithoutRef(value: Boolean) = BalgramConfigStore.setBoolean(KEY_NOREF_OPEN_BOT_WITHOUT_REF, value)

    @JvmStatic
    fun isNoRefOnlySelectedChats(): Boolean =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getBoolean(KEY_NOREF_ONLY_SELECTED_CHATS, false) else false

    @JvmStatic
    fun setNoRefOnlySelectedChats(value: Boolean) = BalgramConfigStore.setBoolean(KEY_NOREF_ONLY_SELECTED_CHATS, value)

    @JvmStatic
    fun getNoRefChatIds(): String =
        if (BalgramConfigStore.isInitialized()) BalgramConfigStore.getString(KEY_NOREF_CHAT_IDS, "") else ""

    @JvmStatic
    fun setNoRefChatIds(csv: String) = BalgramConfigStore.setString(KEY_NOREF_CHAT_IDS, csv.trim())

}
