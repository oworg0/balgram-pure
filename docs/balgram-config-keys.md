# BalgramConfig Key Reference (Stage 4 Split)

Maps every `BalgramConfig.KEY_*` SharedPreferences key (`balgram_pure_config`) to its owning
domain module under `com.balgram.pure.config.*` and its default value (`full / lite`).

All keys remain accessible via `BalgramConfig.KEY_*` and `BalgramConfig.<getter/setter>`
for 100% backward compatibility.

## Summary by Module

| Module | Key Count | Responsibility |
| --- | ---: | --- |
| `BalgramProxyConfig` | 23 | TgWsProxy & autonomous WebSocket proxy |
| `BalgramGhostConfig` | 50 | Ghost mode, Ayu history saving, DB encryption & retention TTL |
| `BalgramChatsConfig` | 57 | Local pins, message filters, GiD ScamBase, No Referral & message menu |
| `BalgramThemeConfig` | 138 | Theme, appearance, fonts, UI tweaks, dock/drawer, icons & seasonal |
| `BalgramPlayerConfig` | 10 | Advanced music player |
| `BalgramAiSecurityConfig` | 42 | AI services, Speech (STT/TTS), analytics, crashlogs & extra privacy |
| `BalgramMediaConfig` | 45 | Camera, media, downloads, stickers, noise suppression & round flash |
| `BalgramGeneralConfig` | 53 | General settings, smart input/calc, ad hiding & legacy no-ops |
| **Total** | **418** | **All `KEY_*` constants preserved 1:1** |

## Full Key Mapping

| Constant | SharedPreferences Key | New Module | Default (`full / lite`) | Notes |
| --- | --- | --- | --- | --- |
| `KEY_TGWS_ENABLED` | `tgws_enabled` | `BalgramProxyConfig` | `false` / `false` |  |
| `KEY_TGWS_AUTO_START` | `tgws_auto_start` | `BalgramProxyConfig` | `true` / `true` |  |
| `KEY_TGWS_LOCAL_IP` | `tgws_local_ip` | `BalgramProxyConfig` | `DEFAULT_LOCAL_IP` / `DEFAULT_LOCAL_IP` |  |
| `KEY_TGWS_LOCAL_PORT` | `tgws_local_port` | `BalgramProxyConfig` | `DEFAULT_LOCAL_PORT` / `DEFAULT_LOCAL_PORT` |  |
| `KEY_TGWS_POOL_SIZE` | `tgws_pool_size` | `BalgramProxyConfig` | `DEFAULT_POOL_SIZE` / `DEFAULT_POOL_SIZE` |  |
| `KEY_TGWS_WIFI_ROUTE` | `tgws_wifi_route` | `BalgramProxyConfig` | `DEFAULT_ROUTE_WIFI` / `DEFAULT_ROUTE_WIFI` |  |
| `KEY_TGWS_MOBILE_ROUTE` | `tgws_mobile_route` | `BalgramProxyConfig` | `DEFAULT_ROUTE_MOBILE` / `DEFAULT_ROUTE_MOBILE` |  |
| `KEY_TGWS_FALLBACK_ROUTE` | `tgws_fallback_route` | `BalgramProxyConfig` | `DEFAULT_ROUTE_FALLBACK` / `DEFAULT_ROUTE_FALLBACK` |  |
| `KEY_TGWS_TCP_FALLBACK` | `tgws_tcp_fallback` | `BalgramProxyConfig` | `false` / `false` |  |
| `KEY_TGWS_CLOUDFLARE_ENABLED` | `tgws_cloudflare_enabled` | `BalgramProxyConfig` | `true` / `true` |  |
| `KEY_TGWS_CLOUDFLARE_DOMAINS` | `tgws_cloudflare_domains` | `BalgramProxyConfig` | `""` / `""` |  |
| `KEY_TGWS_CF_WORKER_URL` | `tgws_cf_worker_url` | `BalgramProxyConfig` | `""` / `""` |  |
| `KEY_TGWS_CF_WORKER_PATH` | `tgws_cf_worker_path` | `BalgramProxyConfig` | `""` / `""` |  |
| `KEY_TGWS_CF_WORKER_SECRET` | `tgws_cf_worker_secret` | `BalgramProxyConfig` | `"" (KeyStore)` / `"" (KeyStore)` | DeviceSecureStorage |
| `KEY_TGWS_DISABLE_ON_VPN` | `tgws_disable_on_vpn` | `BalgramProxyConfig` | `true` / `true` |  |
| `KEY_TGWS_DISABLE_ON_WIFI` | `tgws_disable_on_wifi` | `BalgramProxyConfig` | `false` / `false` |  |
| `KEY_TGWS_DISABLE_ON_MOBILE` | `tgws_disable_on_mobile` | `BalgramProxyConfig` | `false` / `false` |  |
| `KEY_TGWS_RESTORE_ON_NET_CHANGE` | `tgws_restore_on_net_change` | `BalgramProxyConfig` | `true` / `true` |  |
| `KEY_TGWS_LOGGING_ENABLED` | `tgws_logging_enabled` | `BalgramProxyConfig` | `false` / `false` |  |
| `KEY_TGWS_MAX_LOG_ENTRIES` | `tgws_max_log_entries` | `BalgramProxyConfig` | `DEFAULT_MAX_LOG_ENTRIES` / `DEFAULT_MAX_LOG_ENTRIES` |  |
| `KEY_WSPROXY_ENABLED` | `wsproxy_enabled` | `BalgramProxyConfig` | `false` / `false` |  |
| `KEY_WSPROXY_MODE` | `wsproxy_mode` | `BalgramProxyConfig` | `WSPROXY_MODE_AUTO` / `WSPROXY_MODE_AUTO` |  |
| `KEY_WSPROXY_CUSTOM_URL` | `wsproxy_custom_url` | `BalgramProxyConfig` | `""` / `""` |  |
| `KEY_PRIVACY_ENGINE_ENABLED` | `privacy_engine_enabled` | `BalgramGhostConfig` | `true` / `true` |  |
| `KEY_PRIVACY_SUBSYSTEM_DISABLED` | `privacy_subsystem_disabled` | `BalgramGhostConfig` | `false` / `false` |  |
| `KEY_AYU_GHOST_ENABLED` | `ayu_ghost_enabled` | `BalgramGhostConfig` | `—` / `—` |  |
| `KEY_AYU_GHOST_DONT_READ_MESSAGES` | `ayu_ghost_dont_read_messages` | `BalgramGhostConfig` | `—` / `—` |  |
| `KEY_AYU_GHOST_DONT_SEND_TYPING` | `ayu_ghost_dont_send_typing` | `BalgramGhostConfig` | `—` / `—` |  |
| `KEY_AYU_GHOST_DONT_SEND_ONLINE` | `ayu_ghost_dont_send_online` | `BalgramGhostConfig` | `—` / `—` |  |
| `KEY_AYU_GHOST_DONT_READ_STORIES` | `ayu_ghost_dont_read_stories` | `BalgramGhostConfig` | `—` / `—` |  |
| `KEY_AYU_GHOST_ASK_BEFORE_STORY` | `ayu_ghost_ask_before_story` | `BalgramGhostConfig` | `—` / `—` |  |
| `KEY_AYU_GHOST_MARK_READ_ON_INTERACT` | `ayu_ghost_mark_read_on_interact` | `BalgramGhostConfig` | `—` / `—` |  |
| `KEY_AYU_GHOST_SEND_SILENT` | `ayu_ghost_send_silent` | `BalgramGhostConfig` | `—` / `—` |  |
| `KEY_AYU_GHOST_SEND_SILENT_MODE` | `ayu_ghost_send_silent_mode` | `BalgramGhostConfig` | `SILENT_MODE_NEVER` / `SILENT_MODE_NEVER` |  |
| `KEY_AYU_GHOST_SEND_SCHEDULED` | `ayu_ghost_send_scheduled` | `BalgramGhostConfig` | `—` / `—` |  |
| `KEY_AYU_GHOST_AUTO_OFFLINE` | `ayu_ghost_auto_offline` | `BalgramGhostConfig` | `—` / `—` |  |
| `KEY_AYU_GHOST_LOCKED_MASK` | `ayu_ghost_locked_mask` | `BalgramGhostConfig` | `0` / `0` |  |
| `KEY_AYU_MEDIA_CACHE_LIMIT_MB` | `ayu_media_cache_limit_mb` | `BalgramGhostConfig` | `2048` / `2048` |  |
| `KEY_AYU_SAVE_DELETED` | `ayu_save_deleted` | `BalgramGhostConfig` | `—` / `—` |  |
| `KEY_AYU_SAVE_DELETED_PRIVATE` | `ayu_save_deleted_private` | `BalgramGhostConfig` | `—` / `—` |  |
| `KEY_AYU_SAVE_DELETED_GROUPS` | `ayu_save_deleted_groups` | `BalgramGhostConfig` | `—` / `—` |  |
| `KEY_AYU_SAVE_DELETED_CHANNELS` | `ayu_save_deleted_channels` | `BalgramGhostConfig` | `—` / `—` |  |
| `KEY_AYU_SAVE_DELETED_BOT_MESSAGES` | `ayu_save_deleted_bot_messages` | `BalgramGhostConfig` | `—` / `—` |  |
| `KEY_AYU_SAVE_DELETED_BOT_CHATS` | `ayu_save_deleted_bot_chats` | `BalgramGhostConfig` | `—` / `—` |  |
| `KEY_AYU_DELETED_EXCLUDE_MODE` | `ayu_deleted_exclude_mode` | `BalgramGhostConfig` | `AYU_MODE_EXCLUDE` / `AYU_MODE_EXCLUDE` |  |
| `KEY_AYU_DELETED_EXCEPTIONS` | `ayu_deleted_exceptions` | `BalgramGhostConfig` | `""` / `""` |  |
| `KEY_AYU_SAVE_EDITED` | `ayu_save_edited` | `BalgramGhostConfig` | `—` / `—` |  |
| `KEY_AYU_SAVE_EDITED_PRIVATE` | `ayu_save_edited_private` | `BalgramGhostConfig` | `—` / `—` |  |
| `KEY_AYU_SAVE_EDITED_GROUPS` | `ayu_save_edited_groups` | `BalgramGhostConfig` | `—` / `—` |  |
| `KEY_AYU_SAVE_EDITED_CHANNELS` | `ayu_save_edited_channels` | `BalgramGhostConfig` | `—` / `—` |  |
| `KEY_AYU_SAVE_EDITED_BOT_MESSAGES` | `ayu_save_edited_bot_messages` | `BalgramGhostConfig` | `—` / `—` |  |
| `KEY_AYU_SAVE_EDITED_BOT_CHATS` | `ayu_save_edited_bot_chats` | `BalgramGhostConfig` | `—` / `—` |  |
| `KEY_AYU_EDITED_EXCLUDE_MODE` | `ayu_edited_exclude_mode` | `BalgramGhostConfig` | `AYU_MODE_EXCLUDE` / `AYU_MODE_EXCLUDE` |  |
| `KEY_AYU_EDITED_EXCEPTIONS` | `ayu_edited_exceptions` | `BalgramGhostConfig` | `""` / `""` |  |
| `KEY_AYU_SAVE_IN_ARCHIVED` | `ayu_save_in_archived` | `BalgramGhostConfig` | `—` / `—` |  |
| `KEY_AYU_SAVE_MEDIA_PRIVATE` | `ayu_save_media_private` | `BalgramGhostConfig` | `—` / `—` |  |
| `KEY_AYU_SAVE_MEDIA_PUBLIC_CHANNELS` | `ayu_save_media_public_channels` | `BalgramGhostConfig` | `—` / `—` |  |
| `KEY_AYU_SAVE_MEDIA_PRIVATE_CHANNELS` | `ayu_save_media_private_channels` | `BalgramGhostConfig` | `—` / `—` |  |
| `KEY_AYU_SAVE_MEDIA_PUBLIC_GROUPS` | `ayu_save_media_public_groups` | `BalgramGhostConfig` | `—` / `—` |  |
| `KEY_AYU_SAVE_MEDIA_PRIVATE_GROUPS` | `ayu_save_media_private_groups` | `BalgramGhostConfig` | `—` / `—` |  |
| `KEY_AYU_REPLY_DELETED_AS_QUOTE` | `ayu_reply_deleted_as_quote` | `BalgramGhostConfig` | `—` / `—` |  |
| `KEY_AYU_DELETED_ALPHA` | `ayu_deleted_alpha` | `BalgramGhostConfig` | `DEFAULT_AYU_DELETED_ALPHA` / `DEFAULT_AYU_DELETED_ALPHA` |  |
| `KEY_AYU_DELETED_ICON_INSTEAD_OF_TEXT` | `ayu_deleted_icon_instead_of_text` | `BalgramGhostConfig` | `false` / `false` |  |
| `KEY_AYU_DELETED_MARK_STYLE` | `ayu_deleted_mark_style` | `BalgramGhostConfig` | `DeletedMarkStyle.TEXT.key` / `DeletedMarkStyle.TEXT.key` |  |
| `KEY_AYU_DELETED_MARK_COLOR` | `ayu_deleted_mark_color` | `BalgramGhostConfig` | `DEFAULT_AYU_DELETED_MARK_COLOR` / `DEFAULT_AYU_DELETED_MARK_COLOR` |  |
| `KEY_AYU_SAVE_LAST_SEEN` | `ayu_save_last_seen` | `BalgramGhostConfig` | `—` / `—` |  |
| `KEY_AYU_SAVE_READ_DATE` | `ayu_save_read_date` | `BalgramGhostConfig` | `—` / `—` |  |
| `KEY_AYU_BYPASS_NO_FORWARDS` | `ayu_bypass_no_forwards` | `BalgramGhostConfig` | `—` / `—` |  |
| `KEY_AYU_HIDE_PHONE_NUMBER` | `ayu_hide_phone_number` | `BalgramGhostConfig` | `—` / `—` |  |
| `KEY_AYU_BOT_ACCOUNT` | `ayu_bot_account` | `BalgramGhostConfig` | `DEFAULT_AYU_BOT_ACCOUNT` / `DEFAULT_AYU_BOT_ACCOUNT` |  |
| `KEY_AYU_DB_ENCRYPTION_ENABLED` | `ayu_db_encryption_enabled` | `BalgramGhostConfig` | false / false | Stage 2 DB encryption flag |
| `KEY_AYU_RETENTION_DAYS` | `ayu_retention_days` | `BalgramGhostConfig` | 90 / 90 | Stage 2 retention TTL |
| `KEY_AYU_LAST_PRUNE_MS` | `ayu_last_prune_ms` | `BalgramGhostConfig` | `0L` / `0L` |  |
| `KEY_LOCAL_PINS_ENABLED` | `local_pins_enabled` | `BalgramChatsConfig` | `true` / `true` |  |
| `KEY_LOCAL_PINS_BEFORE_SERVER` | `local_pins_before_server` | `BalgramChatsConfig` | `false` / `false` |  |
| `KEY_LOCAL_PINS_SHOW_ICON` | `local_pins_show_icon` | `BalgramChatsConfig` | `true` / `true` |  |
| `KEY_FILTERS_ENABLED` | `filters_enabled` | `BalgramChatsConfig` | `false` / `false` |  |
| `KEY_FILTERS_ACTION` | `filters_action` | `BalgramChatsConfig` | `FILTERS_ACTION_COLLAPSE` / `FILTERS_ACTION_COLLAPSE` |  |
| `KEY_FILTERS_SCOPE` | `filters_scope` | `BalgramChatsConfig` | `FILTERS_SCOPE_CHANNELS` / `FILTERS_SCOPE_CHANNELS` |  |
| `KEY_FILTERS_HIDE_LINKS` | `filters_hide_links` | `BalgramChatsConfig` | `false` / `false` |  |
| `KEY_FILTERS_HIDE_FORWARDS` | `filters_hide_forwards` | `BalgramChatsConfig` | `false` / `false` |  |
| `KEY_FILTERS_RULES_JSON` | `filters_rules_json` | `BalgramChatsConfig` | `"[]"` / `"[]"` |  |
| `KEY_GID_ENABLED` | `gid_enabled` | `BalgramChatsConfig` | `true` / `true` |  |
| `KEY_GID_CACHE_COUNT` | `gid_cache_count` | `BalgramChatsConfig` | `0` / `0` |  |
| `KEY_GID_LAST_UPDATED` | `gid_last_updated` | `BalgramChatsConfig` | `0L` / `0L` |  |
| `KEY_GID_SOURCE_URL` | `gid_source_url` | `BalgramChatsConfig` | `—` / `—` |  |
| `KEY_GID_AUTO_UPDATE` | `gid_auto_update` | `BalgramChatsConfig` | `true` / `true` |  |
| `KEY_GID_LAST_CHECK` | `gid_last_check` | `BalgramChatsConfig` | `0L` / `0L` |  |
| `KEY_GID_ETAG` | `gid_etag` | `BalgramChatsConfig` | `""` / `""` |  |
| `KEY_GID_LAST_STATUS` | `gid_last_status` | `BalgramChatsConfig` | `""` / `""` |  |
| `KEY_DESIGN_STYLE` | `design_style` | `BalgramThemeConfig` | `DesignStyle.CLASSIC.key` / `DesignStyle.CLASSIC.key` |  |
| `KEY_PURE_THEME_MODE` | `pure_theme_mode` | `BalgramThemeConfig` | `PureThemeMode.SYSTEM.key` / `PureThemeMode.SYSTEM.key` |  |
| `KEY_ACCENT_COLOR` | `pure_accent_color` | `BalgramThemeConfig` | `0` / `0` |  |
| `KEY_FONT_MODE` | `pure_font_mode` | `BalgramThemeConfig` | `FONT_MODE_BUILTIN` / `FONT_MODE_BUILTIN` |  |
| `KEY_CUSTOM_FONT_FAMILY` | `pure_custom_font_family` | `BalgramThemeConfig` | `""` / `""` |  |
| `KEY_CUSTOM_FONT_SCALE_PERCENT` | `pure_custom_font_scale_percent` | `BalgramThemeConfig` | `0` / `0` |  |
| `KEY_FALLBACK_FONT` | `pure_fallback_font` | `BalgramThemeConfig` | `FALLBACK_FONT_SYSTEM` / `FALLBACK_FONT_SYSTEM` |  |
| `KEY_UNIFIED_TG_SETTINGS_STYLE` | `pure_unified_tg_settings_style` | `BalgramThemeConfig` | `true` / `true` |  |
| `KEY_SETTINGS_ICON_STYLE` | `pure_settings_icon_style` | `BalgramThemeConfig` | `SettingsIconStyle.MINIMAL_ACCENT.key` / `SettingsIconStyle.MINIMAL_ACCENT.key` |  |
| `KEY_MINIMAL_BADGES` | `pure_minimal_badges` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_DIALOG_DIVIDER_STYLE` | `pure_dialog_divider_style` | `BalgramThemeConfig` | `DialogDividerStyle.DEFAULT.key` / `DialogDividerStyle.DEFAULT.key` |  |
| `KEY_PINNED_CHATS_SEPARATOR` | `pure_pinned_chats_separator` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_INPUT_BG_STYLE` | `pure_input_bg_style` | `BalgramThemeConfig` | `InputBgStyle.STOCK.key` / `InputBgStyle.STOCK.key` |  |
| `KEY_INPUT_BG_ALPHA` | `pure_input_bg_alpha` | `BalgramThemeConfig` | `DEFAULT_INPUT_BG_ALPHA` / `DEFAULT_INPUT_BG_ALPHA` |  |
| `KEY_INPUT_BG_RADIUS` | `pure_input_bg_radius` | `BalgramThemeConfig` | `DEFAULT_INPUT_BG_RADIUS` / `DEFAULT_INPUT_BG_RADIUS` |  |
| `KEY_INPUT_BG_MEDIA_PATH` | `pure_input_bg_media_path` | `BalgramThemeConfig` | `""` / `""` |  |
| `KEY_INPUT_BG_MEDIA_IS_VIDEO` | `pure_input_bg_media_is_video` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_INPUT_BG_DIM_PERCENT` | `pure_input_bg_dim_percent` | `BalgramThemeConfig` | `DEFAULT_INPUT_BG_DIM_PERCENT` / `DEFAULT_INPUT_BG_DIM_PERCENT` |  |
| `KEY_HIDE_STORIES_PANEL` | `pure_hide_stories_panel` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_AVATAR_RADIUS_PERCENT` | `pure_avatar_radius_percent` | `BalgramThemeConfig` | `DEFAULT_AVATAR_RADIUS_PERCENT` / `DEFAULT_AVATAR_RADIUS_PERCENT` |  |
| `KEY_COMPACT_CHAT_LIST` | `pure_compact_chat_list` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_HIDE_FAB_BUTTON` | `pure_hide_fab_button` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_HIDE_MAIN_CAMERA_BUTTON` | `pure_hide_main_camera_button` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_HIDE_ALL_CHATS_TAB` | `pure_hide_all_chats_tab` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_HIDE_SETTINGS_PROMO_HELP` | `pure_hide_settings_promo_help` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_HIDE_GIFT_BUTTON` | `pure_hide_gift_button` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_HIDE_CHAT_CALL_BUTTON` | `pure_hide_chat_call_button` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_ADD_QUICK_BALGRAM_BUTTON` | `pure_add_quick_balgram_button` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_ADD_SCROLL_TO_FIRST_BUTTON` | `pure_add_scroll_to_first_button` | `BalgramThemeConfig` | `—` / `—` |  |
| `KEY_ADD_THEME_TOGGLE_BUTTON` | `pure_add_theme_toggle_button` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_FAST_COPY_ID_IN_PROFILE` | `pure_fast_copy_id_in_profile` | `BalgramThemeConfig` | `—` / `—` |  |
| `KEY_DIALOGS_HEADER_TITLE` | `pure_dialogs_header_title` | `BalgramThemeConfig` | `DialogsHeaderTitle.TELEGRAM.key` / `DialogsHeaderTitle.TELEGRAM.key` |  |
| `KEY_DOCK_SHOW_CONTACTS` | `pure_dock_show_contacts` | `BalgramThemeConfig` | `true` / `true` |  |
| `KEY_DOCK_SHOW_MUSIC` | `pure_dock_show_music` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_DOCK_SHOW_SAVED` | `pure_dock_show_saved` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_DOCK_SHOW_CALLS` | `pure_dock_show_calls` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_DOCK_SHOW_SETTINGS` | `pure_dock_show_settings` | `BalgramThemeConfig` | `true` / `true` |  |
| `KEY_DOCK_SHOW_PURE` | `pure_dock_show_pure` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_DOCK_SHOW_PROFILE` | `pure_dock_show_profile` | `BalgramThemeConfig` | `true` / `true` |  |
| `KEY_DOCK_ICON_ONLY` | `pure_dock_icon_only` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_DOCK_COMPACT` | `pure_dock_compact` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_MINIMAL_PILL_HIDE_DOCK_LABELS` | `minimal_pill_hide_dock_labels` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_DOCK_KEEP_VISIBLE_ON_SCROLL` | `pure_dock_keep_visible_on_scroll` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_DOCK_ORDER` | `pure_dock_order` | `BalgramThemeConfig` | `DEFAULT_DOCK_ORDER.joinToString(","` / `DEFAULT_DOCK_ORDER.joinToString(","` |  |
| `KEY_EMOJI_GRID_COLS` | `pure_emoji_grid_cols` | `BalgramThemeConfig` | `0` / `0` |  |
| `KEY_STICKERS_GRID_COLS` | `pure_stickers_grid_cols` | `BalgramThemeConfig` | `0` / `0` |  |
| `KEY_GIFS_GRID_COLS` | `pure_gifs_grid_cols` | `BalgramThemeConfig` | `0` / `0` |  |
| `KEY_DRAWER_ORDER` | `pure_drawer_order` | `BalgramThemeConfig` | `DEFAULT_DRAWER_ORDER.joinToString(","` / `DEFAULT_DRAWER_ORDER.joinToString(","` |  |
| `KEY_DIALOGS_MENU_ORDER` | `pure_dialogs_menu_order` | `BalgramThemeConfig` | `DEFAULT_DIALOGS_MENU_ORDER.joinToString(","` / `DEFAULT_DIALOGS_MENU_ORDER.joinToString(","` |  |
| `KEY_NOREF_HIGHLIGHT_ENABLED` | `pure_noref_highlight_enabled` | `BalgramChatsConfig` | `false` / `false` |  |
| `KEY_NOREF_HIGHLIGHT_COLOR` | `pure_noref_highlight_color` | `BalgramChatsConfig` | `DEFAULT_NOREF_HIGHLIGHT_COLOR` / `DEFAULT_NOREF_HIGHLIGHT_COLOR` |  |
| `KEY_NOREF_ASK_ON_OPEN` | `pure_noref_ask_on_open` | `BalgramChatsConfig` | `true` / `true` |  |
| `KEY_NOREF_OPEN_BOT_WITHOUT_REF` | `pure_noref_open_bot_without_ref` | `BalgramChatsConfig` | `true` / `true` |  |
| `KEY_NOREF_ONLY_SELECTED_CHATS` | `pure_noref_only_selected_chats` | `BalgramChatsConfig` | `false` / `false` |  |
| `KEY_NOREF_CHAT_IDS` | `pure_noref_chat_ids` | `BalgramChatsConfig` | `""` / `""` |  |
| `KEY_SEASONAL_DECORATIONS_ENABLED` | `seasonal_decorations_enabled` | `BalgramThemeConfig` | `true` / `true` |  |
| `KEY_SEASONAL_MODE` | `seasonal_mode` | `BalgramThemeConfig` | `""` / `""` |  |
| `KEY_SEASONAL_THEME` | `seasonal_theme` | `BalgramThemeConfig` | `"none"` / `"none"` |  |
| `KEY_SEASONAL_RESOLVED_THEME` | `seasonal_resolved_theme` | `BalgramThemeConfig` | `""` / `""` |  |
| `KEY_SEASONAL_LAST_SYNC_MS` | `seasonal_last_sync_ms` | `BalgramThemeConfig` | `0L` / `0L` |  |
| `KEY_ICON_PACK_ID` | `balgram_icon_pack_id` | `BalgramThemeConfig` | `DEFAULT_ICON_PACK_ID` / `DEFAULT_ICON_PACK_ID` |  |
| `KEY_SEASONAL_ICONS_SYNC` | `seasonal_icons_sync` | `BalgramThemeConfig` | `true` / `true` |  |
| `KEY_DRAWER_SHOW_PROFILE` | `pure_drawer_show_profile` | `BalgramThemeConfig` | `true` / `true` |  |
| `KEY_DRAWER_SHOW_NEW_GROUP` | `pure_drawer_show_new_group` | `BalgramThemeConfig` | `true` / `true` |  |
| `KEY_DRAWER_SHOW_CONTACTS` | `pure_drawer_show_contacts` | `BalgramThemeConfig` | `true` / `true` |  |
| `KEY_DRAWER_SHOW_CALLS` | `pure_drawer_show_calls` | `BalgramThemeConfig` | `true` / `true` |  |
| `KEY_DRAWER_SHOW_SAVED` | `pure_drawer_show_saved` | `BalgramThemeConfig` | `true` / `true` |  |
| `KEY_DRAWER_SHOW_SETTINGS` | `pure_drawer_show_settings` | `BalgramThemeConfig` | `true` / `true` |  |
| `KEY_DRAWER_SHOW_INVITE` | `pure_drawer_show_invite` | `BalgramThemeConfig` | `true` / `true` |  |
| `KEY_DRAWER_SHOW_FEATURES` | `pure_drawer_show_features` | `BalgramThemeConfig` | `true` / `true` |  |
| `KEY_DRAWER_SHOW_BALGRAM` | `pure_drawer_show_balgram` | `BalgramThemeConfig` | `true` / `true` |  |
| `KEY_DRAWER_SHOW_THEME_TOGGLE` | `pure_drawer_show_theme_toggle` | `BalgramThemeConfig` | `true` / `true` |  |
| `KEY_DRAWER_SHOW_ACCOUNT_SWITCH` | `pure_drawer_show_account_switch` | `BalgramThemeConfig` | `true` / `true` |  |
| `KEY_MENU_ADD_BALGRAM` | `pure_menu_add_balgram` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_MENU_ADD_THEME_TOGGLE` | `pure_menu_add_theme_toggle` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_MENU_ADD_PROXY_TOGGLE` | `pure_menu_add_proxy_toggle` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_MENU_ADD_GHOST_TOGGLE` | `pure_menu_add_ghost_toggle` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_MENU_ADD_SAVED` | `pure_menu_add_saved` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_MENU_ADD_READ_ALL` | `pure_menu_add_read_all` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_HIDE_EMPTY_GROUP_STICKERS` | `pure_hide_empty_group_stickers` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_HIDE_SIMILAR_CHANNELS` | `pure_hide_similar_channels` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_HIDE_SIMILAR_BOTS` | `pure_hide_similar_bots` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_SHOW_GIFT_ID` | `pure_show_gift_id` | `BalgramThemeConfig` | `true` / `true` |  |
| `KEY_PILL_STACK_VERTICAL_SCROLL` | `pure_pillstack_vertical_scroll` | `BalgramThemeConfig` | `true` / `true` |  |
| `KEY_PILL_STACK_PLACEMENT` | `pure_pillstack_placement` | `BalgramThemeConfig` | `PillStackPlacement.SEARCH_BAR.key` / `PillStackPlacement.SEARCH_BAR.key` |  |
| `KEY_HIDE_AI_EDITOR` | `pure_hide_ai_editor` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_HIDE_AI_SUMMARY` | `pure_hide_ai_summary` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_HIDE_AI_IV_SUMMARY` | `pure_hide_ai_iv_summary` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_HIDE_EMOJI_STATUS` | `pure_hide_emoji_status` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_HIDE_ANIMATED_AVATARS` | `pure_hide_animated_avatars` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_HIDE_STAR_REACTIONS` | `pure_hide_star_reactions` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_HIDE_STICKER_EFFECTS` | `pure_hide_sticker_effects` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_HIDE_BOOST_COUNTER` | `pure_hide_boost_counter` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_HIDE_SETTINGS_PREMIUM` | `pure_hide_settings_premium` | `BalgramThemeConfig` | `—` / `—` |  |
| `KEY_HIDE_SETTINGS_STARS_WALLET` | `pure_hide_settings_stars_wallet` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_HIDE_SETTINGS_BUSINESS` | `pure_hide_settings_business` | `BalgramThemeConfig` | `—` / `—` |  |
| `KEY_HIDE_SETTINGS_GIFT` | `pure_hide_settings_gift` | `BalgramThemeConfig` | `—` / `—` |  |
| `KEY_HIDE_SETTINGS_POWER` | `pure_hide_settings_power` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_HIDE_SETTINGS_ASK_QUESTION` | `pure_hide_settings_ask_question` | `BalgramThemeConfig` | `—` / `—` |  |
| `KEY_HIDE_SETTINGS_FAQ` | `pure_hide_settings_faq` | `BalgramThemeConfig` | `—` / `—` |  |
| `KEY_HIDE_SETTINGS_PRIVACY_POLICY` | `pure_hide_settings_privacy_policy` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_HIDE_SETTINGS_FEATURES` | `pure_hide_settings_features` | `BalgramThemeConfig` | `—` / `—` |  |
| `KEY_HIDE_SUB_THEME_BANNERS` | `pure_hide_sub_theme_banners` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_HIDE_SUB_THEME_DUPLICATES` | `pure_hide_sub_theme_duplicates` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_HIDE_SUB_LANG_TRANSLATE` | `pure_hide_sub_lang_translate` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_HIDE_SUB_PRIVACY_PROMO` | `pure_hide_sub_privacy_promo` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_HIDE_SUB_DATA_PROXY` | `pure_hide_sub_data_proxy` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_BADGES_REGISTRY_URL` | `pure_badges_registry_url` | `BalgramThemeConfig` | `""` / `""` |  |
| `KEY_BADGES_LAST_UPDATED` | `pure_badges_last_updated` | `BalgramThemeConfig` | `0L` / `0L` |  |
| `KEY_BADGES_LAST_CHECK` | `pure_badges_last_check` | `BalgramThemeConfig` | `0L` / `0L` |  |
| `KEY_BADGES_LAST_STATUS` | `pure_badges_last_status` | `BalgramThemeConfig` | `""` / `""` |  |
| `KEY_BADGES_PREVIEW_KEY` | `pure_badges_preview_key` | `BalgramThemeConfig` | `""` / `""` |  |
| `KEY_BADGE_PARTICLE_LOCAL_OVERRIDE` | `pure_badge_particle_local_override` | `BalgramThemeConfig` | `-1` / `-1` |  |
| `KEY_BETA_UPDATES_ENABLED` | `pure_beta_updates_enabled` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_LAST_CLOUD_BACKUP_MS` | `pure_last_cloud_backup_ms` | `BalgramThemeConfig` | `0L` / `0L` |  |
| `KEY_LAST_CLOUD_BACKUP_SIZE` | `pure_last_cloud_backup_size` | `BalgramThemeConfig` | `0L` / `0L` |  |
| `KEY_ANIM_SCREEN_TRANSITIONS` | `pure_anim_screen_transitions` | `BalgramThemeConfig` | `true` / `true` |  |
| `KEY_ANIM_TRANSITION_TYPE` | `pure_anim_transition_type` | `BalgramThemeConfig` | `ScreenTransitionType.STANDARD.key` / `ScreenTransitionType.STANDARD.key` |  |
| `KEY_ANIM_MESSAGE_APPEAR` | `pure_anim_message_appear` | `BalgramThemeConfig` | `true` / `true` |  |
| `KEY_ANIM_AUTOPLAY_MEDIA` | `pure_anim_autoplay_media` | `BalgramThemeConfig` | `true` / `true` |  |
| `KEY_ANIM_UI_BLUR` | `pure_anim_ui_blur` | `BalgramThemeConfig` | `true` / `true` |  |
| `KEY_ANIM_SPRING_SCROLL` | `pure_anim_spring_scroll` | `BalgramThemeConfig` | `true` / `true` |  |
| `KEY_ANIM_SPRING_PHYSICS` | `pure_anim_spring_physics` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_ANIM_SPEED_PERCENT` | `pure_anim_speed_percent` | `BalgramThemeConfig` | `DEFAULT_ANIM_SPEED_PERCENT` / `DEFAULT_ANIM_SPEED_PERCENT` |  |
| `KEY_EFFECT_DISABLE_MSG_REACTIONS` | `pure_effect_disable_msg_reactions` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_EFFECT_DISABLE_PARTICLES` | `pure_effect_disable_particles` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_EFFECT_DISABLE_ANIMATED_BG` | `pure_effect_disable_animated_bg` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_EFFECT_DISABLE_PARALLAX` | `pure_effect_disable_parallax` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_PERF_CLASS_OVERRIDE` | `pure_perf_class_override` | `BalgramThemeConfig` | PERF_CLASS_AUTO / PERF_CLASS_LOW | Stage 6 lite override candidate |
| `KEY_SHOW_TRANSLATE_BUTTON` | `pure_show_translate_button` | `BalgramGeneralConfig` | `true` / `true` |  |
| `KEY_TRANSLATE_ENTIRE_CHATS` | `pure_translate_entire_chats` | `BalgramGeneralConfig` | `false` / `false` |  |
| `KEY_TRANSLATE_PROVIDER` | `pure_translate_provider` | `BalgramGeneralConfig` | `TranslateProvider.TELEGRAM.key` / `TranslateProvider.TELEGRAM.key` |  |
| `KEY_TRANSLATE_TARGET_LANG` | `pure_translate_target_lang` | `BalgramGeneralConfig` | `"system"` / `"system"` |  |
| `KEY_TRANSLATE_DO_NOT_TRANSLATE` | `pure_translate_do_not_translate` | `BalgramGeneralConfig` | `""` / `""` |  |
| `KEY_TRANSLATE_KEEP_FORMATTING` | `pure_translate_keep_formatting` | `BalgramGeneralConfig` | `true` / `true` |  |
| `KEY_SMART_INPUT_ENABLED` | `pure_smart_input_enabled` | `BalgramGeneralConfig` | `true` / `true` |  |
| `KEY_SMART_HIGHLIGHT_ENABLED` | `pure_smart_highlight_enabled` | `BalgramGeneralConfig` | `true` / `true` |  |
| `KEY_CALC_MATH_ENABLED` | `pure_calc_math_enabled` | `BalgramGeneralConfig` | `true` / `true` |  |
| `KEY_CALC_CURRENCY_ENABLED` | `pure_calc_currency_enabled` | `BalgramGeneralConfig` | `true` / `true` |  |
| `KEY_CALC_UNITS_ENABLED` | `pure_calc_units_enabled` | `BalgramGeneralConfig` | `true` / `true` |  |
| `KEY_CALC_TIMEZONE_ENABLED` | `pure_calc_timezone_enabled` | `BalgramGeneralConfig` | `true` / `true` |  |
| `KEY_CALC_GROUP_THOUSANDS` | `pure_calc_group_thousands` | `BalgramGeneralConfig` | `true` / `true` |  |
| `KEY_CALC_DECIMAL_FORMAT` | `pure_calc_decimal_format` | `BalgramGeneralConfig` | `CALC_DECIMAL_AUTO` / `CALC_DECIMAL_AUTO` |  |
| `KEY_CALC_ANGLE_UNIT` | `pure_calc_angle_unit` | `BalgramGeneralConfig` | `CALC_ANGLE_DEGREES` / `CALC_ANGLE_DEGREES` |  |
| `KEY_CALC_DEFAULT_CURRENCY` | `pure_calc_default_currency` | `BalgramGeneralConfig` | `"auto"` / `"auto"` |  |
| `KEY_CALC_UNIT_SYSTEM` | `pure_calc_unit_system` | `BalgramGeneralConfig` | `CALC_UNITS_AUTO` / `CALC_UNITS_AUTO` |  |
| `KEY_DISABLE_NUMBER_ROUNDING` | `pure_disable_number_rounding` | `BalgramGeneralConfig` | `false` / `false` |  |
| `KEY_FORMAT_TIME_WITH_SECONDS` | `pure_format_time_with_seconds` | `BalgramGeneralConfig` | `false` / `false` |  |
| `KEY_IN_APP_VIBRATION` | `pure_in_app_vibration` | `BalgramGeneralConfig` | `true` / `true` |  |
| `KEY_DISABLE_NOTIFICATION_DELAY` | `pure_disable_notification_delay` | `BalgramGeneralConfig` | `false` / `false` |  |
| `KEY_ZALGO_FILTER` | `pure_zalgo_filter` | `BalgramGeneralConfig` | `false` / `false` |  |
| `KEY_DOWNLOAD_SPEED_BOOST` | `pure_download_speed_boost` | `BalgramGeneralConfig` | `SPEED_BOOST_OFF` / `SPEED_BOOST_OFF` |  |
| `KEY_UPLOAD_SPEED_BOOST` | `pure_upload_speed_boost` | `BalgramGeneralConfig` | `false` / `false` |  |
| `KEY_SAVE_FOLDER_NAME` | `pure_save_folder_name` | `BalgramGeneralConfig` | `DEFAULT_SAVE_FOLDER_NAME` / `DEFAULT_SAVE_FOLDER_NAME` |  |
| `KEY_RELATIVE_ONLINE_TIME` | `pure_relative_online_time` | `BalgramGeneralConfig` | `false` / `false` |  |
| `KEY_DEFAULT_PROFILE_TAB` | `pure_default_profile_tab` | `BalgramGeneralConfig` | `0` / `0` |  |
| `KEY_SHOW_ID_AND_DC` | `pure_show_id_and_dc` | `BalgramGeneralConfig` | `ID_DC_OFF` / `ID_DC_OFF` |  |
| `KEY_HIDE_ARCHIVE` | `pure_hide_archive` | `BalgramGeneralConfig` | `false` / `false` |  |
| `KEY_OPEN_ARCHIVE_ON_PULL` | `pure_open_archive_on_pull` | `BalgramGeneralConfig` | `true` / `true` |  |
| `KEY_DISABLE_UNARCHIVE_SWIPE` | `pure_disable_unarchive_swipe` | `BalgramGeneralConfig` | `false` / `false` |  |
| `KEY_CONFIRM_CALLS` | `pure_confirm_calls` | `BalgramGeneralConfig` | `false` / `false` |  |
| `KEY_CONFIRM_SEND_STICKERS` | `pure_confirm_send_stickers` | `BalgramGeneralConfig` | `false` / `false` |  |
| `KEY_CONFIRM_SEND_GIFS` | `pure_confirm_send_gifs` | `BalgramGeneralConfig` | `false` / `false` |  |
| `KEY_CONFIRM_SEND_VOICE_VIDEO` | `pure_confirm_send_voice_video` | `BalgramGeneralConfig` | `false` / `false` |  |
| `KEY_CONFIRM_OPEN_LINKS` | `pure_confirm_open_links` | `BalgramGeneralConfig` | `false` / `false` |  |
| `KEY_STICKER_SIZE_DP` | `pure_sticker_size_dp` | `BalgramMediaConfig` | `DEFAULT_STICKER_SIZE_DP` / `DEFAULT_STICKER_SIZE_DP` |  |
| `KEY_STICKER_SHAPE` | `pure_sticker_shape` | `BalgramMediaConfig` | `STICKER_SHAPE_DEFAULT` / `STICKER_SHAPE_DEFAULT` |  |
| `KEY_STICKER_SHOW_TIME` | `pure_sticker_show_time` | `BalgramMediaConfig` | `true` / `true` |  |
| `KEY_UNLIMITED_RECENT_STICKERS` | `pure_unlimited_recent_stickers` | `BalgramMediaConfig` | `false` / `false` |  |
| `KEY_EMOJI_PANEL_PINCH_ZOOM` | `emoji_panel_pinch_zoom` | `BalgramMediaConfig` | `false` / `false` | Stage 5 Wave 2B pinch-to-zoom toggle for `EmojiPanelPinchZoomHelper` |
| `KEY_STICKERS_GRID_COLUMNS` | `stickers_grid_columns` | `BalgramMediaConfig` | `-1` / `-1` | `-1`=auto; clamped `1..maxStickerGifColumns` (`9` full, `5` lite) |
| `KEY_EMOJI_GRID_COLUMNS` | `emoji_grid_columns` | `BalgramMediaConfig` | `-1` / `-1` | `-1`=auto; clamped `3..10` |
| `KEY_GIFS_GRID_COLUMNS` | `gifs_grid_columns` | `BalgramMediaConfig` | `-1` / `-1` | `-1`=auto; clamped `2..min(7, maxStickerGifColumns)` (`7` full, `5` lite) |
| `KEY_HIDE_REACTIONS` | `pure_hide_reactions` | `BalgramChatsConfig` | `false` / `false` |  |
| `KEY_DOUBLE_TAP_INCOMING` | `pure_double_tap_incoming` | `BalgramChatsConfig` | `DoubleTapAction.REACTION.key` / `DoubleTapAction.REACTION.key` |  |
| `KEY_DOUBLE_TAP_OUTGOING` | `pure_double_tap_outgoing` | `BalgramChatsConfig` | `DoubleTapAction.REACTION.key` / `DoubleTapAction.REACTION.key` |  |
| `KEY_SWIPE_ACTION` | `pure_swipe_action` | `BalgramChatsConfig` | `SwipeAction.REPLY.key` / `SwipeAction.REPLY.key` |  |
| `KEY_SWIPE_LOOP` | `pure_swipe_loop` | `BalgramChatsConfig` | `false` / `false` |  |
| `KEY_SWIPE_REVERSE_SCROLL` | `pure_swipe_reverse_scroll` | `BalgramChatsConfig` | `false` / `false` |  |
| `KEY_SWIPE_ENABLED_ACTIONS` | `pure_swipe_enabled_actions` | `BalgramChatsConfig` | `DEFAULT_SWIPE_ENABLED` / `DEFAULT_SWIPE_ENABLED` |  |
| `KEY_SWIPE_DISABLED_ACTIONS` | `pure_swipe_disabled_actions` | `BalgramChatsConfig` | `DEFAULT_SWIPE_DISABLED` / `DEFAULT_SWIPE_DISABLED` |  |
| `KEY_MSG_MENU_STYLE` | `pure_msg_menu_style` | `BalgramChatsConfig` | `MessageMenuStyle.GLASS.key` / `MessageMenuStyle.GLASS.key` |  |
| `KEY_MSG_MENU_LIFT_MESSAGE` | `pure_msg_menu_lift_message` | `BalgramChatsConfig` | `true` / `true` |  |
| `KEY_MSG_MENU_GROUP_ACTIONS` | `pure_msg_menu_group_actions` | `BalgramChatsConfig` | `true` / `true` |  |
| `KEY_MSG_MENU_TTS` | `pure_msg_menu_tts` | `BalgramChatsConfig` | `true` / `true` |  |
| `KEY_MSG_MENU_STT` | `pure_msg_menu_stt` | `BalgramChatsConfig` | `true` / `true` |  |
| `KEY_MSG_MENU_AI` | `pure_msg_menu_ai` | `BalgramChatsConfig` | `true` / `true` |  |
| `KEY_MSG_MENU_TRANSLATE` | `pure_msg_menu_translate` | `BalgramChatsConfig` | `true` / `true` |  |
| `KEY_MSG_MENU_PIN` | `pure_msg_menu_pin` | `BalgramChatsConfig` | `true` / `true` |  |
| `KEY_MSG_MENU_COPY_LINK` | `pure_msg_menu_copy_link` | `BalgramChatsConfig` | `true` / `true` |  |
| `KEY_MSG_MENU_COPY_PHOTO` | `pure_msg_menu_copy_photo` | `BalgramMediaConfig` | `true` / `true` |  |
| `KEY_MSG_MENU_SAVE` | `pure_msg_menu_save` | `BalgramChatsConfig` | `true` / `true` |  |
| `KEY_MSG_MENU_REPEAT` | `pure_msg_menu_repeat` | `BalgramChatsConfig` | `true` / `true` |  |
| `KEY_MSG_MENU_CLEAR` | `pure_msg_menu_clear` | `BalgramChatsConfig` | `true` / `true` |  |
| `KEY_MSG_MENU_HISTORY` | `pure_msg_menu_history` | `BalgramChatsConfig` | `true` / `true` |  |
| `KEY_MSG_MENU_REPORT` | `pure_msg_menu_report` | `BalgramChatsConfig` | `true` / `true` |  |
| `KEY_MSG_MENU_DETAILS` | `pure_msg_menu_details` | `BalgramChatsConfig` | `true` / `true` |  |
| `KEY_UNLIMITED_SELECTION` | `pure_unlimited_selection` | `BalgramMediaConfig` | `true` / `true` |  |
| `KEY_REMOVE_MESSAGE_TAIL` | `pure_remove_message_tail` | `BalgramMediaConfig` | `false` / `false` |  |
| `KEY_EDITED_AS_ICON` | `pure_edited_as_icon` | `BalgramMediaConfig` | `false` / `false` |  |
| `KEY_SHOW_ONLINE_INDICATOR` | `pure_show_online_indicator` | `BalgramMediaConfig` | `false` / `false` |  |
| `KEY_SHOW_FORWARD_COUNT` | `pure_show_forward_count` | `BalgramChatsConfig` | `false` / `false` |  |
| `KEY_HIDE_SHARE_BUTTON` | `pure_hide_share_button` | `BalgramMediaConfig` | `false` / `false` |  |
| `KEY_POLL_RESULTS_BEFORE_VOTE` | `pure_poll_results_before_vote` | `BalgramMediaConfig` | `false` / `false` |  |
| `KEY_WIDE_CHANNEL_POSTS` | `pure_wide_channel_posts` | `BalgramChatsConfig` | `false` / `false` |  |
| `KEY_HIDE_KEYBOARD_ON_SCROLL` | `pure_hide_keyboard_on_scroll` | `BalgramMediaConfig` | `false` / `false` |  |
| `KEY_INTERACTIVE_KEYBOARD_SCROLL` | `pure_interactive_keyboard_scroll` | `BalgramMediaConfig` | `true` / `true` |  |
| `KEY_QUICK_ADMIN_ACTIONS` | `pure_quick_admin_actions` | `BalgramMediaConfig` | `false` / `false` |  |
| `KEY_HIDE_GREETING_STICKER` | `pure_hide_greeting_sticker` | `BalgramMediaConfig` | `false` / `false` |  |
| `KEY_COMMA_AFTER_MENTION` | `pure_comma_after_mention` | `BalgramMediaConfig` | `true` / `true` |  |
| `KEY_HIDE_SEND_AS_BUTTON` | `pure_hide_send_as_button` | `BalgramMediaConfig` | `false` / `false` |  |
| `KEY_USE_CAMERAX` | `pure_use_camerax` | `BalgramMediaConfig` | `false` / `false` |  |
| `KEY_VIDEO_MSG_CAMERA` | `pure_video_msg_camera` | `BalgramMediaConfig` | `VideoMsgCamera.FRONT.key` / `VideoMsgCamera.FRONT.key` |  |
| `KEY_REMEMBER_LAST_CAMERA` | `pure_remember_last_camera` | `BalgramMediaConfig` | `false` / `false` |  |
| `KEY_SHOW_ZOOM_SLIDER` | `pure_show_zoom_slider` | `BalgramMediaConfig` | `true` / `true` |  |
| `KEY_STATIC_ZOOM` | `pure_static_zoom` | `BalgramMediaConfig` | `false` / `false` |  |
| `KEY_ALWAYS_SEND_HD` | `pure_always_send_hd` | `BalgramMediaConfig` | `false` / `false` |  |
| `KEY_HIDE_CAMERA_TILE` | `pure_hide_camera_tile` | `BalgramMediaConfig` | `false` / `false` |  |
| `KEY_COMPACT_CAMERA_BUTTON` | `compact_camera_button` | `BalgramMediaConfig` | `false` / `true` | Stage 5 Wave 2B; effective default resolved via `BalgramCapabilitiesProvider.get().compactCameraDefault` |
| `KEY_GIF_SEEKBAR_ENABLED` | `gif_seekbar_enabled` | `BalgramMediaConfig` | `true` / `true` | Stage 5 Wave 2B; pure math in `GifScrubbingHelper` (`PhotoViewer` wiring deferred to PC) |
| `KEY_DOUBLE_TAP_SEEK_SECONDS` | `pure_double_tap_seek_seconds` | `BalgramMediaConfig` | `DEFAULT_DOUBLE_TAP_SEEK_SECONDS` / `DEFAULT_DOUBLE_TAP_SEEK_SECONDS` |  |
| `KEY_PREFER_ORIGINAL_QUALITY` | `pure_prefer_original_quality` | `BalgramMediaConfig` | `false` / `false` |  |
| `KEY_PIP_ON_SWIPE` | `pure_pip_on_swipe` | `BalgramChatsConfig` | `false` / `false` |  |
| `KEY_DEFAULT_FOLDER_ID` | `default_folder_id` | `BalgramChatsConfig` | `-1` / `-1` | Stage 5 Wave 1A startup folder (`-1` = All Chats) |
| `KEY_MESSAGE_MENU_STYLE` | `message_menu_style` | `BalgramChatsConfig` | `0` (`LIST`) / `0` (`LIST`) | Stage 5 Wave 1A (`0`=List, `1`=Tiles, `2`=Capsule; UI deferred) |
| `KEY_MESSAGE_MENU_FOCUS` | `message_menu_focus` | `BalgramChatsConfig` | `false` / `false` | Stage 5 Wave 1A scaffolding (UI deferred) |
| `KEY_MESSAGE_MENU_BLUR` | `message_menu_blur` | `BalgramChatsConfig` | `true` / `false` (effective) | Effective getter gated by `BalgramCapabilitiesProvider.get().isBlurAllowed` |
| `KEY_MESSAGE_MENU_TOP_LAYOUT` | `message_menu_top_layout` | `BalgramChatsConfig` | `0` / `0` | Stage 5 Wave 1A (`0`=Default, `1`=Compact, `2`=Expanded; UI deferred) |
| `KEY_UNMUTE_WITH_VOLUME` | `pure_unmute_with_volume` | `BalgramMediaConfig` | `true` / `true` |  |
| `KEY_VIDEO_AUTO_PAUSE` | `pure_video_auto_pause` | `BalgramMediaConfig` | `—` / `—` |  |
| `KEY_VIDEO_AUTO_PAUSE_CHAT` | `pure_video_auto_pause_chat` | `BalgramMediaConfig` | `getBoolean(KEY_VIDEO_AUTO_PAUSE, true` / `getBoolean(KEY_VIDEO_AUTO_PAUSE, true` |  |
| `KEY_VIDEO_AUTO_PAUSE_BACKGROUND` | `pure_video_auto_pause_background` | `BalgramMediaConfig` | `false` / `false` |  |
| `KEY_VIDEO_AUTO_PAUSE_PIP` | `pure_video_auto_pause_pip` | `BalgramMediaConfig` | `false` / `false` |  |
| `KEY_UNIFIED_CORNER_RADIUS` | `pure_unified_corner_radius` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_CENTER_TITLE` | `pure_center_title` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_HIDE_SEARCH_BAR` | `pure_hide_search_bar` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_MINI_SENDER_AVATARS` | `pure_mini_sender_avatars` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_FOLDER_TITLES_STYLE` | `pure_folder_titles_style` | `BalgramThemeConfig` | `FOLDER_TITLES_ICON_AND_TEXT` / `FOLDER_TITLES_ICON_AND_TEXT` |  |
| `KEY_SHOW_FOLDER_COUNTERS` | `pure_show_folder_counters` | `BalgramThemeConfig` | `true` / `true` |  |
| `KEY_SECTION_CORNER_RADIUS_DP` | `pure_section_corner_radius_dp` | `BalgramThemeConfig` | `DEFAULT_SECTION_CORNER_RADIUS_DP` / `DEFAULT_SECTION_CORNER_RADIUS_DP` |  |
| `KEY_SYSTEM_EMOJI` | `pure_system_emoji` | `BalgramThemeConfig` | `false` / `false` |  |
| `KEY_PER_CHAT_THEMES` | `pure_per_chat_themes` | `BalgramThemeConfig` | `true` / `true` |  |
| `KEY_HIDE_BOTS_IN_BLOCKED` | `pure_hide_bots_in_blocked` | `BalgramAiSecurityConfig` | `—` / `—` |  |
| `KEY_HIDE_ADS` | `pure_hide_ads` | `BalgramGeneralConfig` | `false` / `false` |  |
| `KEY_LOCAL_PREMIUM_ENABLED` | `pure_local_premium_enabled` | `BalgramGeneralConfig` | `—` / `—` | legacy no-op / backup import |
| `KEY_LOCAL_PREMIUM_HIDE_ADS` | `pure_local_premium_hide_ads` | `BalgramGeneralConfig` | `false` / `false` | legacy no-op / backup import |
| `KEY_LOCAL_PREMIUM_UNLOCK_ICONS` | `pure_local_premium_unlock_icons` | `BalgramGeneralConfig` | `—` / `—` | legacy no-op / backup import |
| `KEY_LOCAL_PREMIUM_EMOJI_STATUS` | `pure_local_premium_emoji_status` | `BalgramGeneralConfig` | `—` / `—` | legacy no-op / backup import |
| `KEY_LOCAL_PREMIUM_EMOJI` | `pure_local_premium_emoji` | `BalgramGeneralConfig` | `—` / `—` | legacy no-op / backup import |
| `KEY_LOCAL_PREMIUM_HIDE_PROMO` | `pure_local_premium_hide_promo` | `BalgramGeneralConfig` | `—` / `—` | legacy no-op / backup import |
| `KEY_LOCAL_PREMIUM_REMOVE_UI_LIMITS` | `pure_local_premium_remove_ui_limits` | `BalgramGeneralConfig` | `—` / `—` | legacy no-op / backup import |
| `KEY_LOCAL_PREMIUM_BADGE` | `pure_local_premium_badge` | `BalgramGeneralConfig` | `—` / `—` | legacy no-op / backup import |
| `KEY_LOCAL_PREMIUM_STATUS_DOC_ID` | `pure_local_premium_status_doc_id` | `BalgramGeneralConfig` | `—` / `—` | legacy no-op / backup import |
| `KEY_LOCAL_PREMIUM_NAME_COLOR_ID` | `pure_local_premium_name_color_id` | `BalgramGeneralConfig` | `—` / `—` | legacy no-op / backup import |
| `KEY_LOCAL_PREMIUM_NAME_EMOJI_ID` | `pure_local_premium_name_emoji_id` | `BalgramGeneralConfig` | `—` / `—` | legacy no-op / backup import |
| `KEY_LOCAL_PREMIUM_PROFILE_COLOR_ID` | `pure_local_premium_profile_color_id` | `BalgramGeneralConfig` | `—` / `—` | legacy no-op / backup import |
| `KEY_LOCAL_PREMIUM_PROFILE_EMOJI_ID` | `pure_local_premium_profile_emoji_id` | `BalgramGeneralConfig` | `—` / `—` | legacy no-op / backup import |
| `KEY_ANALYTICS_ENABLED` | `pure_analytics_enabled` | `BalgramAiSecurityConfig` | false / false | Stage 2 opt-in privacy default |
| `KEY_ANALYTICS_INSTALL_ID` | `pure_analytics_install_id` | `BalgramAiSecurityConfig` | `""` / `""` |  |
| `KEY_ANALYTICS_LAST_APP_START` | `pure_analytics_last_app_start` | `BalgramAiSecurityConfig` | `0L` / `0L` |  |
| `KEY_ANALYTICS_LAST_SENT_DATE` | `pure_analytics_last_sent_date` | `BalgramAiSecurityConfig` | `""` / `""` |  |
| `KEY_ANALYTICS_LAST_ATTEMPT_MS` | `pure_analytics_last_attempt_ms` | `BalgramAiSecurityConfig` | `0L` / `0L` |  |
| `KEY_ANALYTICS_LAST_ERROR` | `pure_analytics_last_error` | `BalgramAiSecurityConfig` | `""` / `""` |  |
| `KEY_ANALYTICS_LAST_SOURCE` | `pure_analytics_last_source` | `BalgramAiSecurityConfig` | `""` / `""` |  |
| `KEY_ANALYTICS_LAST_STATUS` | `pure_analytics_last_status` | `BalgramAiSecurityConfig` | `""` / `""` |  |
| `KEY_CRASH_UPLOAD_ENABLED` | `pure_crash_upload_enabled` | `BalgramAiSecurityConfig` | false / false | Stage 2 opt-in privacy default |
| `KEY_CRASH_LAST_SENT_FILE` | `pure_crash_last_sent_file` | `BalgramAiSecurityConfig` | `""` / `""` |  |
| `KEY_TELEMETRY_CONSENT_SHOWN` | `pure_telemetry_consent_shown` | `BalgramAiSecurityConfig` | false / false | Stage 2 consent gate |
| `KEY_NOISE_SUPPRESSION_ENABLED` | `pure_noise_suppression_enabled` | `BalgramMediaConfig` | `false` / `false` |  |
| `KEY_NOISE_SUPPRESSION_LEVEL` | `pure_noise_suppression_level` | `BalgramMediaConfig` | `NoiseSuppressionLevel.MEDIUM.key` / `NoiseSuppressionLevel.MEDIUM.key` |  |
| `KEY_ROUND_VIDEO_FLASH_ENABLED` | `pure_round_video_flash_enabled` | `BalgramMediaConfig` | `false` / `false` |  |
| `KEY_ROUND_VIDEO_FLASH_COLOR` | `pure_round_video_flash_color` | `BalgramMediaConfig` | `RoundVideoFlashColor.WHITE.key` / `RoundVideoFlashColor.WHITE.key` |  |
| `KEY_ROUND_VIDEO_FLASH_USE_CUSTOM` | `pure_round_video_flash_use_custom` | `BalgramMediaConfig` | `false` / `false` |  |
| `KEY_ROUND_VIDEO_FLASH_CUSTOM_COLOR` | `pure_round_video_flash_custom_color` | `BalgramMediaConfig` | `0xFFFF4D9E.toInt(` / `0xFFFF4D9E.toInt(` |  |
| `KEY_ROUND_VIDEO_REAR_DEFAULT` | `round_video_rear_default` | `BalgramMediaConfig` | `false` / `false` | Stage 5 Wave 1A rear camera default for video notes |
| `KEY_DISMISSED_NOTICE_IDS` | `pure_dismissed_notice_ids` | `BalgramMediaConfig` | `""` / `""` |  |
| `KEY_PLAYER_ADAPTIVE_BG` | `pure_player_adaptive_bg` | `BalgramPlayerConfig` | `true` / `true` |  |
| `KEY_PLAYER_QUICK_BAR` | `pure_player_quick_bar` | `BalgramPlayerConfig` | `true` / `true` |  |
| `KEY_PLAYER_SAVE_LONG_POS` | `pure_player_save_long_pos` | `BalgramPlayerConfig` | `true` / `true` |  |
| `KEY_PLAYER_LONG_POS_THRESHOLD_MIN` | `pure_player_long_pos_threshold_min` | `BalgramPlayerConfig` | `10` / `10` |  |
| `KEY_PLAYER_RECAP_TRACKING` | `pure_player_recap_tracking` | `BalgramPlayerConfig` | `true` / `true` |  |
| `KEY_DYNAMIC_MUSIC_PLAYER` | `pure_dynamic_music_player` | `BalgramPlayerConfig` | `true` / `true` |  |
| `KEY_MUSIC_FULLSCREEN_MODE` | `music_fullscreen_mode` | `BalgramPlayerConfig` | `false` / `false` | Stage 5 Wave 2B (`AudioPlayerAlert` UI deferred to PC) |
| `KEY_MUSIC_HIDE_STATUS_BAR` | `music_hide_status_bar` | `BalgramPlayerConfig` | `false` / `false` | Stage 5 Wave 2B (`AudioPlayerAlert` UI deferred to PC) |
| `KEY_MUSIC_WORD_BY_WORD_LYRICS` | `music_word_by_word_lyrics` | `BalgramPlayerConfig` | `true` / `true` | Stage 5 Wave 2B; parsed by `EnhancedLrcParser` |
| `KEY_MUSIC_HQ_COVERS` | `music_hq_covers` | `BalgramPlayerConfig` | `true` / `true` | Stage 5 Wave 2B; effective resolution honors `BalgramCapabilitiesProvider.get().hqCoversDownsample` |
| `KEY_WALLET_CARD_CUSTOM_JSON` | `pure_wallet_card_custom_json` | `BalgramThemeConfig` | `""` / `""` |  |
| `KEY_LOCAL_BUSINESS_ENABLED` | `pure_local_business_enabled` | `BalgramGeneralConfig` | `—` / `—` | legacy no-op / backup import |
| `KEY_LOCAL_BUSINESS_DATA_JSON` | `pure_local_business_data_json` | `BalgramGeneralConfig` | `—` / `—` | legacy no-op / backup import |
| `KEY_LOCAL_BUSINESS_STATE_JSON` | `pure_local_business_state_json` | `BalgramGeneralConfig` | `—` / `—` | legacy no-op / backup import |
| `KEY_STT_ENABLED` | `stt_enabled` | `BalgramAiSecurityConfig` | `false` / `false` |  |
| `KEY_STT_ENGINE` | `stt_engine` | `BalgramAiSecurityConfig` | `SttEngine.GROQ.key` / `SttEngine.GROQ.key` |  |
| `KEY_STT_GROQ_API_KEY` | `stt_groq_api_key` | `BalgramAiSecurityConfig` | `"" (KeyStore)` / `"" (KeyStore)` | DeviceSecureStorage |
| `KEY_STT_GROQ_MODEL` | `stt_groq_model` | `BalgramAiSecurityConfig` | `SttGroqModel.TURBO.id` / `SttGroqModel.TURBO.id` |  |
| `KEY_STT_LANGUAGE` | `stt_language` | `BalgramAiSecurityConfig` | `SttLanguage.AUTO.code` / `SttLanguage.AUTO.code` |  |
| `KEY_STT_LOCAL_MODEL_PATH` | `stt_local_model_path` | `BalgramAiSecurityConfig` | `""` / `""` |  |
| `KEY_STT_LOCAL_MODEL_NAME` | `stt_local_model_name` | `BalgramAiSecurityConfig` | `""` / `""` |  |
| `KEY_TTS_ENABLED` | `tts_enabled` | `BalgramAiSecurityConfig` | `false` / `false` |  |
| `KEY_TTS_VOICE_NAME` | `tts_voice_name` | `BalgramAiSecurityConfig` | `""` / `""` |  |
| `KEY_TTS_SPEECH_RATE_PERCENT` | `tts_speech_rate_percent` | `BalgramAiSecurityConfig` | `DEFAULT_TTS_RATE_PERCENT` / `DEFAULT_TTS_RATE_PERCENT` |  |
| `KEY_TTS_PITCH_PERCENT` | `tts_pitch_percent` | `BalgramAiSecurityConfig` | `DEFAULT_TTS_PITCH_PERCENT` / `DEFAULT_TTS_PITCH_PERCENT` |  |
| `KEY_AI_ENABLED` | `ai_enabled` | `BalgramAiSecurityConfig` | `false` / `false` |  |
| `KEY_AI_PROVIDER` | `ai_provider` | `BalgramAiSecurityConfig` | `AiProvider.OPENAI_COMPAT.key` / `AiProvider.OPENAI_COMPAT.key` |  |
| `KEY_AI_PRESET` | `ai_preset` | `BalgramAiSecurityConfig` | `AiPreset.OPENAI.key` / `AiPreset.OPENAI.key` |  |
| `KEY_AI_BASE_URL` | `ai_base_url` | `BalgramAiSecurityConfig` | `fallback` / `fallback` |  |
| `KEY_AI_API_KEY` | `ai_api_key` | `BalgramAiSecurityConfig` | `"" (KeyStore)` / `"" (KeyStore)` | DeviceSecureStorage |
| `KEY_AI_MODEL` | `ai_model` | `BalgramAiSecurityConfig` | `fallback` / `fallback` |  |
| `KEY_AI_SYSTEM_PROMPT` | `ai_system_prompt` | `BalgramAiSecurityConfig` | `DEFAULT_AI_SYSTEM_PROMPT` / `DEFAULT_AI_SYSTEM_PROMPT` |  |
| `KEY_AI_TEMPERATURE_PERCENT` | `ai_temperature_percent` | `BalgramAiSecurityConfig` | `DEFAULT_AI_TEMPERATURE_PERCENT` / `DEFAULT_AI_TEMPERATURE_PERCENT` |  |
| `KEY_AI_SERVICES_JSON` | `ai_services_json` | `BalgramAiSecurityConfig` | `""` / `""` |  |
| `KEY_AI_ACTIVE_SERVICE_ID` | `ai_active_service_id` | `BalgramAiSecurityConfig` | `""` / `""` |  |
| `KEY_AI_AUTO_RETRY_PARAMS` | `ai_auto_retry_params` | `BalgramAiSecurityConfig` | `true` / `true` |  |
| `KEY_AI_ROLES_JSON` | `ai_roles_json` | `BalgramAiSecurityConfig` | `""` / `""` |  |
| `KEY_AI_ACTIVE_ROLE_ID` | `ai_active_role_id` | `BalgramAiSecurityConfig` | `"assistant"` / `"assistant"` |  |
| `KEY_AI_HISTORY_LIMIT` | `ai_history_limit` | `BalgramAiSecurityConfig` | `10` / `10` |  |
| `KEY_AI_TG_EDITOR_ENABLED` | `ai_tg_editor_enabled` | `BalgramAiSecurityConfig` | `false` / `false` |  |
| `KEY_AI_TG_SUMMARY_ENABLED` | `ai_tg_summary_enabled` | `BalgramAiSecurityConfig` | `false` / `false` |  |
| `KEY_AI_STREAMING` | `ai_streaming` | `BalgramAiSecurityConfig` | `true` / `true` |  |
| `KEY_AI_RESPONSE_ONLY` | `ai_response_only` | `BalgramAiSecurityConfig` | `false` / `false` |  |
| `KEY_AI_REPLY_AS_QUOTE` | `ai_reply_as_quote` | `BalgramAiSecurityConfig` | `true` / `true` |  |
| `KEY_MIN_FONT_SIZE_OVERRIDE` | `min_font_size_override` | `BalgramThemeConfig` | `false` / `false` | Stage 5 Wave 2A (allows chat font size down to 8dp vs stock 12dp) |
| `KEY_APP_UI_FONT_SCALE` | `app_ui_font_scale` | `BalgramThemeConfig` | `1.0f` / `1.0f` | Stage 5 Wave 2A (clamped `0.75f..1.35f`) |
| `KEY_CHAT_UNLIMITED_SELECTION` | `unlimited_selection` | `BalgramChatsConfig` | `false` / `false` | Stage 5 Wave 2A (`Int.MAX_VALUE` on normal chats, `100` on encrypted; coexists with legacy `KEY_UNLIMITED_SELECTION` = `pure_unlimited_selection`) |
| `KEY_SWIPE_MESSAGE_SELECTION` | `swipe_message_selection` | `BalgramChatsConfig` | `false` / `false` | Stage 5 Wave 2A (`SwipeSelectionController` toggle) |
| `KEY_EDGE_SCROLL_MAX_MULTIPLIER` | `edge_scroll_max_multiplier` | `BalgramChatsConfig` | `1.0f` / `1.0f` | Stage 5 Wave 2A (clamped `1.0f..8.0f`) |
| `KEY_BUBBLE_STROKE_ENABLED` | `bubble_stroke_enabled` | `BalgramThemeConfig` | `false` / `false` | Stage 5 Wave 2A scaffolding (`ChatMessageCell`/`MessageDrawable` draw deferred to PC) |
| `KEY_BUBBLE_STROKE_WIDTH_DP` | `bubble_stroke_width_dp` | `BalgramThemeConfig` | `1.0f` / `1.0f` | Stage 5 Wave 2A scaffolding (clamped `0.5f..3.0f`; draw deferred to PC) |
| `KEY_BUBBLE_SIZE_SCALE` | `bubble_size_scale` | `BalgramThemeConfig` | `1.0f` / `1.0f` | Stage 5 Wave 2A scaffolding (clamped `0.85f..1.15f`; draw deferred to PC) |
