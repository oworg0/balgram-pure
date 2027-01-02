# Hooks Inventory (`org.telegram.*` → `com.balgram.pure.*`) — Target `13.5.0`

> **Updates on `merge-13.5.0`:** See [`docs/merge-13.5.0-audit.md`](./merge-13.5.0-audit.md) (Stage 1 audit) and [`docs/balgram-config-keys.md`](./balgram-config-keys.md) (Stage 4 `BalgramConfig` split + Stage 5 Wave 1A/2A/2B keys). After Stage 1 removed the unused `TLRPC` import in `BalgramTweaksHelper.kt`, `merge-13.5.0` dropped to **23** `TLRPC`-importing files; Stage 4 reduced multi-line `org.telegram.*` hooks to one-line delegations (`3c746fe`) and added `com.balgram.pure.ui.chat.ChatHeaderMenuHook` (which imports `TLRPC`), bringing the baseline to **24** `TLRPC` files and **130** hooked files (adds `ProxyRotationController.java`). **Stage 5 Wave 1A** adds `StickerSetSyncHelper.kt` (imports `TLRPC`) plus minimal one-line hooks in `StickersAlert.java` and `EditTextCaption.java` (and extends existing hooks in `MediaDataController.java`, `SettingsActivity.java`, `DialogsActivity.java`, and `InstantCameraView2.java`), bringing the counts to **25** `TLRPC`-importing files and **132** hooked `org.telegram.*` files. **Stage 5 Wave 2B** adds `CompactCameraHelper` hook in `ChatAttachAlertPhotoLayout.java`, `EmojiPanelPinchZoomHelper` hooks in `EmojiView.java`, and `GalleryQrScanner` delegation in `CameraScanActivity.java`, bringing the live counts to **25** `TLRPC`-importing files in `com.balgram.pure/` and **133** hooked `org.telegram.*` files.
>
> **Baseline note:** The table below reflects the Stage 0 pre-rebase inventory snapshot (`13.4.6`, `APP_VERSION_CODE=7423`, `BalgramBuildInfo.VERSION_NAME=1.0.0-beta.1`) ahead of syncing upstream Telegram **`13.5.0`**.
>
> **Verification status:** Static scan only — all runtime/rebase compatibility items are **`needs-device-verify`**.

## Summary

- **Hooked files (`TMessagesProj/src/main/java/org/telegram/**`):** `129` (Stage 0 snapshot; live `merge-13.5.0`: `133`)
- **Total `com.balgram.pure` references:** `1105` across `1067` source lines
- **Priority breakdown:** `P0-Core` = `8`, `P0-High` (>=15 refs) = `11`, `P1` (5–14 refs) = `28`, `P2` (1–4 refs) = `82`
- **`com.balgram.pure` files importing `org.telegram.tgnet.TLRPC`:** `25` (tracked in PR CI step summary)
- **Counting rule:** Regex `com\.balgram\.pure[.\w]*` across `*.java` and `*.kt` files under `TMessagesProj/src/main/java/org/telegram/`.

Reproduce counts:

```bash
git grep -l 'com\.balgram\.pure' TMessagesProj/src/main/java/org/telegram/ | wc -l
```

## P0-Core Priority Files (Must-Review First on Rebase)

| File | Refs | Lines | Subpackages | Key Hooked Methods (Heuristic) | Rebase Risk / Notes | Status |
| :--- | ---: | ---: | :--- | :--- | :--- | :--- |
| `TMessagesProj/src/main/java/org/telegram/ui/ChatActivity.java` | 134 | 120 | `ai`, `badges`, `config`, `data`, `deeplink`, `i18n`, +5 more | `filterInsets`, `startMultiselect`, `hasDoubleTap`, `onDoubleTap`, `ChatActivity`, +39 more | Highest hook density; input, menus, AI/speech, smart `=`, ghost/history, filters, badges | `needs-device-verify` |
| `TMessagesProj/src/main/java/org/telegram/ui/DialogsActivity.java` | 124 | 120 | `config`, `data`, `i18n`, `pillstack`, `seasonal`, `ui`, +1 more | `updateList`, `getActionBarFullHeight`, `drawChild`, `drawBlurRect`, `dispatchDraw`, +33 more | Dock, Pill Stack, local pins, GiD badges, compact/theme layout, seasonal overlays | `needs-device-verify` |
| `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/ActionBarLayout.java` | 28 | 28 | `ui` | `onSlideAnimationEnd`, `prepareForMoving`, `onBackStarted`, `onBackProgress`, `animateBackEndAnimation`, +10 more | Predictive back, slide transitions, PureTheme/Classic bar handling | `needs-device-verify` |
| `TMessagesProj/src/main/java/org/telegram/ui/Cells/ChatMessageCell.java` | 43 | 43 | `data`, `deeplink`, `smarttext`, `ui`, `utils` | `setMessageContent`, `getOpacity`, `drawContent`, `drawMessageText`, `timeString`, +13 more | Deleted/edited markers, filters banner, smarttext/links, badges, styling | `needs-device-verify` |
| `TMessagesProj/src/main/java/org/telegram/messenger/ApplicationLoader.java` | 20 | 19 | `NoOpLocationProvider`, `NoOpMapsProvider`, `NoOpPushProvider`, `analytics`, `badges`, `config`, +6 more | `getResources`, `postInitApplication`, `onCreate` | Startup init order (after `NativeLoader`), `BalgramIconPackResources` wrapping, NoOp providers | `needs-device-verify` |
| `TMessagesProj/src/main/java/org/telegram/ui/LaunchActivity.java` | 31 | 30 | `about`, `analytics`, `badges`, `data`, `deeplink`, `relay`, +3 more | `onCreate`, `shouldInterceptPredictiveBack`, `syncPredictiveBackCallback`, `switchToAccount`, `handleIntent`, +8 more | Deep links, predictive back callback sync, beta/update/analytics/proxy launch hooks | `needs-device-verify` |
| `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/BaseFragment.java` | 5 | 5 | `ui` | `performCreateViewImpl`, `createActionBar`, `onInsetsInternal` | ActionBar style & Old Classic header/glass insets | `needs-device-verify` |
| `TMessagesProj/src/main/java/org/telegram/messenger/SharedConfig.java` | 5 | 4 | `config`, `network`, `ui` | `deleteProxy`, `getDevicePerformanceClass`, `chatBlurEnabled`, `animationsEnabled` | Performance class, UI blur & global animation toggles, WS-proxy config hook | `needs-device-verify` |

## Full Inventory (All 129 Hooked Files)

| # | Priority | File | Refs | Lines | First–Last Line | Key `com.balgram.pure` Symbols | Methods / Areas (Heuristic) | Status |
| ---: | :--- | :--- | ---: | ---: | :--- | :--- | :--- | :--- |
| 1 | `P0-Core` | `TMessagesProj/src/main/java/org/telegram/ui/ChatActivity.java` | 134 | 120 | L646–L49553 | `AyuDialogs`, `AyuMessageManager`, `BalgramAiSheetHelper`, `BalgramBadgeManager`, +21 more | `filterInsets`, `startMultiselect`, `hasDoubleTap`, +41 more | `needs-device-verify` |
| 2 | `P0-Core` | `TMessagesProj/src/main/java/org/telegram/ui/DialogsActivity.java` | 124 | 120 | L497–L15049 | `BalgramConfig`, `BalgramGhostHeaderHelper`, `BalgramLocale`, `BalgramNoticeBannerHelper`, +12 more | `updateList`, `getActionBarFullHeight`, `drawChild`, +35 more | `needs-device-verify` |
| 3 | `P0-Core` | `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/ActionBarLayout.java` | 28 | 28 | L1430–L2938 | `ClassicDrawerHelper`, `PredictiveBackHelper`, `PureGraphicsHelper` | `onSlideAnimationEnd`, `prepareForMoving`, `onBackStarted`, +12 more | `needs-device-verify` |
| 4 | `P0-Core` | `TMessagesProj/src/main/java/org/telegram/ui/Cells/ChatMessageCell.java` | 43 | 43 | L6756–L24107 | `AyuMessageManager`, `BalgramTweaksHelper`, `PhoneCountryResolver`, `PureThemeManager`, +2 more | `setMessageContent`, `getOpacity`, `drawContent`, +15 more | `needs-device-verify` |
| 5 | `P0-Core` | `TMessagesProj/src/main/java/org/telegram/messenger/ApplicationLoader.java` | 20 | 19 | L36–L370 | `AyuMessageManager`, `BalgramAnalyticsManager`, `BalgramBadgeManager`, `BalgramConfig`, +12 more | `getResources`, `postInitApplication`, `onCreate` | `needs-device-verify` |
| 6 | `P0-Core` | `TMessagesProj/src/main/java/org/telegram/ui/LaunchActivity.java` | 31 | 30 | L468–L9095 | `AyuGhostManager`, `AyuMessageManager`, `BalgramAnalyticsManager`, `BalgramBadgeManager`, +10 more | `onCreate`, `shouldInterceptPredictiveBack`, `syncPredictiveBackCallback`, +10 more | `needs-device-verify` |
| 7 | `P0-Core` | `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/BaseFragment.java` | 5 | 5 | L310–L1742 | `PureUiStyleHelper` | `performCreateViewImpl`, `createActionBar`, `onInsetsInternal` | `needs-device-verify` |
| 8 | `P0-Core` | `TMessagesProj/src/main/java/org/telegram/messenger/SharedConfig.java` | 5 | 4 | L1534–L1777 | `BalgramConfig`, `PureGraphicsHelper`, `TgWsProxyManager` | `deleteProxy`, `getDevicePerformanceClass`, `chatBlurEnabled`, +1 more | `needs-device-verify` |
| 9 | `P0-High` | `TMessagesProj/src/main/java/org/telegram/ui/ProfileActivity.java` | 59 | 56 | L1111–L17308 | `AyuGhostManager`, `AyuMessageManager`, `BalgramBadgeManager`, `BalgramBanManager`, +13 more | `onDraw`, `createView`, `onCallClicked`, +9 more | `needs-device-verify` |
| 10 | `P0-High` | `TMessagesProj/src/main/java/org/telegram/ui/MainTabsActivity.java` | 47 | 47 | L139–L1730 | `BalgramConfig`, `BalgramLocale`, `BalgramMusicTabActivity`, `BalgramPureSettingsActivity`, +5 more | `positionToIndex`, `computeActiveTabIndices`, `reorderTabsInLayout`, +14 more | `needs-device-verify` |
| 11 | `P0-High` | `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/Theme.java` | 38 | 37 | L1254–L9674 | `BalgramConfig`, `BalgramLocale`, `PureThemeManager`, `PureThemePalette`, +1 more | `getName`, `isDark`, `run`, +17 more | `needs-device-verify` |
| 12 | `P0-High` | `TMessagesProj/src/main/java/org/telegram/ui/Cells/DialogCell.java` | 35 | 33 | L695–L5072 | `AyuMessageManager`, `BalgramBadgeDrawable`, `BalgramBadgeManager`, `BalgramTweaksHelper`, +5 more | `getStarsPrice`, `getPureSideBadgeWidthPx`, `purePillPadX`, +7 more | `needs-device-verify` |
| 13 | `P0-High` | `TMessagesProj/src/main/java/org/telegram/ui/SettingsActivity.java` | 32 | 31 | L349–L1401 | `AyuMessageManager`, `BalgramBuildInfo`, `BalgramConfig`, `BalgramPureSettingsActivity`, +4 more | `createView`, `setInfo`, `updateColors`, +5 more | `needs-device-verify` |
| 14 | `P0-High` | `TMessagesProj/src/main/java/org/telegram/messenger/MediaController.java` | 28 | 28 | L521–L6373 | `BalgramAudioPlayerHelper`, `BalgramMusicRecapManager`, `BalgramNoiseSuppressionHelper`, `BalgramSleepTimer`, +1 more | `isHighQuality`, `run`, `startProgressTimer`, +10 more | `needs-device-verify` |
| 15 | `P0-High` | `TMessagesProj/src/main/java/org/telegram/ui/PhotoViewer.java` | 23 | 23 | L2154–L21186 | `BalgramLocale`, `BalgramTweaksHelper`, `PredictiveBackHelper`, `PureDocumentOpener`, +2 more | `setImageBitmapByKey`, `didReceivedNotification`, `setParentActivity`, +9 more | `needs-device-verify` |
| 16 | `P0-High` | `TMessagesProj/src/main/java/org/telegram/ui/Components/ChatActivityEnterView.java` | 22 | 22 | L4004–L20495 | `BalgramAiSheetHelper`, `BalgramChatUtils`, `BalgramTweaksHelper`, `NoReferralManager`, +3 more | `ChatActivityEnterView`, `createMessageEditText`, `canOpenAiEditor`, +13 more | `needs-device-verify` |
| 17 | `P0-High` | `TMessagesProj/src/main/java/org/telegram/ui/Components/EmojiView.java` | 21 | 21 | L227–L9364 | `BalgramConfig`, `EmojiGridPinchHelper`, `PureUiStyleHelper` | `field/init`, `EmojiView`, `hideBottomTabContainerBackground`, +8 more | `needs-device-verify` |
| 18 | `P0-High` | `TMessagesProj/src/main/java/org/telegram/messenger/MessagesController.java` | 19 | 17 | L1496–L22194 | `AyuGhostManager`, `AyuMessageManager`, `BalgramChatUtils`, `BalgramTweaksHelper`, +1 more | `sortDialogsList`, `isChatNoForwards`, `isUserNoForwards`, +9 more | `needs-device-verify` |
| 19 | `P0-High` | `TMessagesProj/src/main/java/org/telegram/ui/ThemeActivity.java` | 18 | 17 | L764–L2997 | `BalgramConfig`, `BalgramIconPickerView`, `BalgramTweaksHelper`, `PureThemeManager` | `updateRows`, `createView`, `onCreateViewHolder`, +1 more | `needs-device-verify` |
| 20 | `P1` | `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/ActionBarPopupWindow.java` | 14 | 14 | L165–L1236 | `MenuDragSelectHelper`, `PureGraphicsHelper`, `PureUiStyleHelper` | `ActionBarPopupWindowLayout`, `setBackgroundColor`, `setBackgroundDrawable`, +6 more | `needs-device-verify` |
| 21 | `P1` | `TMessagesProj/src/main/java/org/telegram/ui/Components/chat/ChatInputViewsContainer.java` | 13 | 13 | L36–L369 | `BalgramConfig`, `InputBgMediaManager`, `InputBgMediaView`, `PureGraphicsHelper`, +1 more | `field/init`, `ChatInputViewsContainer`, `checkBlurredHeight`, +5 more | `needs-device-verify` |
| 22 | `P1` | `TMessagesProj/src/main/java/org/telegram/messenger/MessageObject.java` | 11 | 11 | L3690–L12015 | `AyuMessageManager`, `BalgramChatUtils`, `BalgramLocale`, `NoReferralManager`, +2 more | `MessageObject`, `updateMessageText`, `getMediaTitle`, +4 more | `needs-device-verify` |
| 23 | `P1` | `TMessagesProj/src/main/java/org/telegram/tgnet/ConnectionsManager.java` | 11 | 11 | L45–L890 | `AyuGhostManager`, `TgWsProxyManager` | `sendRequestInternal`, `onRequestClear`, `onRequestComplete`, +3 more | `needs-device-verify` |
| 24 | `P1` | `TMessagesProj/src/main/java/org/telegram/ui/Components/ChatAttachAlert.java` | 10 | 10 | L2067–L5867 | `PureThemeManager`, `PureUiStyleHelper` | `ChatAttachAlert`, `updateEmojiBackgroundCorners` | `needs-device-verify` |
| 25 | `P1` | `TMessagesProj/src/main/java/org/telegram/ui/Components/FilterTabsView.java` | 10 | 10 | L143–L1716 | `BalgramTweaksHelper`, `PureUiStyleHelper` | `getWidth`, `onDraw`, `animateChange`, +4 more | `needs-device-verify` |
| 26 | `P1` | `TMessagesProj/src/main/java/org/telegram/messenger/AndroidUtilities.java` | 9 | 9 | L262–L6759 | `BalgramBuildInfo`, `BalgramChatUtils`, `BalgramLocale`, `BalgramTweaksHelper`, +2 more | `bold`, `isMapsInstalled`, `getTypeface`, +5 more | `needs-device-verify` |
| 27 | `P1` | `TMessagesProj/src/main/java/org/telegram/ui/Wallet/WalletCard2DMaterial.java` | 9 | 9 | L232–L485 | `BalgramWalletCardRenderer` | `field/init`, `faceStops` | `needs-device-verify` |
| 28 | `P1` | `TMessagesProj/src/main/java/org/telegram/messenger/LocaleController.java` | 8 | 8 | L85–L3023 | `AyuGhostManager`, `AyuMessageManager`, `BalgramChatUtils`, `BalgramTweaksHelper` | `getFormatterDay`, `formatDateOnline`, `formatShortNumber`, +1 more | `needs-device-verify` |
| 29 | `P1` | `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/ActionBarMenuItem.java` | 8 | 8 | L322–L1021 | `MenuDragSelectHelper`, `PureUiStyleHelper` | `onTouchEvent`, `selectMenuViewUnder`, `createPopupLayout`, +3 more | `needs-device-verify` |
| 30 | `P1` | `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/BottomSheetTabs.java` | 8 | 4 | L234–L864 | `PureThemeManager`, `PureThemePalette` | `setNavigationBarColor`, `dispatchDraw`, `setupTab`, +1 more | `needs-device-verify` |
| 31 | `P1` | `TMessagesProj/src/main/java/org/telegram/ui/Components/MediaActivity.java` | 8 | 8 | L217–L829 | `PureThemeManager`, `PureUiStyleHelper` | `createView`, `onThemeColorsChanged` | `needs-device-verify` |
| 32 | `P1` | `TMessagesProj/src/main/java/org/telegram/ui/Components/AudioPlayerAlert.java` | 7 | 7 | L208–L3001 | `BalgramAudioPlayerHelper` | `isMyList`, `AudioPlayerAlert`, `updateTitle`, +3 more | `needs-device-verify` |
| 33 | `P1` | `TMessagesProj/src/main/java/org/telegram/ui/DefaultThemesPreviewCell.java` | 7 | 6 | L110–L205 | `BalgramConfig`, `PureThemeManager` | `DefaultThemesPreviewCell` | `needs-device-verify` |
| 34 | `P1` | `TMessagesProj/src/main/java/org/telegram/ui/Wallet/WalletCardComponent.java` | 7 | 7 | L367–L759 | `BalgramWalletCardConfig`, `BalgramWalletCardRenderer` | `drawCardNumber`, `drawStickerShadowed`, `getCardRotationY`, +4 more | `needs-device-verify` |
| 35 | `P1` | `TMessagesProj/src/main/java/org/telegram/ui/Components/SharedMediaLayout.java` | 6 | 4 | L3492–L11944 | `BalgramTweaksHelper`, `PureUiStyleHelper` | `SharedMediaLayout`, `updateTabs`, `update`, +1 more | `needs-device-verify` |
| 36 | `P1` | `TMessagesProj/src/main/java/org/telegram/ui/Stories/StoryViewer.java` | 6 | 6 | L189–L2620 | `AyuGhostManager`, `PredictiveBackHelper` | `field/init`, `open`, `instantClose`, +1 more | `needs-device-verify` |
| 37 | `P1` | `TMessagesProj/src/main/java/org/telegram/ui/recyclerview/ChatListItemAnimator.java` | 6 | 6 | L328–L1668 | `BalgramTweaksHelper`, `PureGraphicsHelper` | `animateAdd`, `animateMove`, `getMoveDuration`, +2 more | `needs-device-verify` |
| 38 | `P1` | `TMessagesProj/src/main/java/org/telegram/utils/recorder/audio/AudioCapture.java` | 6 | 6 | L70–L324 | `BalgramNoiseSuppressionHelper` | `field/init`, `startCapture`, `stopCapture`, +1 more | `needs-device-verify` |
| 39 | `P1` | `TMessagesProj/src/main/java/org/telegram/messenger/MessagesStorage.java` | 5 | 5 | L15565–L16361 | `AyuMessageManager`, `BalgramConfig` | `markMessagesAsDeletedInternal` | `needs-device-verify` |
| 40 | `P1` | `TMessagesProj/src/main/java/org/telegram/messenger/SendMessagesHelper.java` | 5 | 5 | L4008–L4513 | `AyuGhostManager`, `AyuMessageManager` | `getVoteSendTime`, `sendMessage` | `needs-device-verify` |
| 41 | `P1` | `TMessagesProj/src/main/java/org/telegram/messenger/camera/CameraView.java` | 5 | 5 | L2381–L2977 | `BalgramNoiseSuppressionHelper` | `receivedAmplitude`, `prepareEncoder` | `needs-device-verify` |
| 42 | `P1` | `TMessagesProj/src/main/java/org/telegram/ui/Cells/UserCell.java` | 5 | 5 | L686–L749 | `AyuGhostManager`, `BalgramBadgeManager`, `GidScamBaseManager`, `PureNicknameBadgeDrawable` | `update` | `needs-device-verify` |
| 43 | `P1` | `TMessagesProj/src/main/java/org/telegram/ui/Components/InstantCameraView2.java` | 5 | 5 | L84–L1186 | `BalgramTweaksHelper`, `RoundVideoScreenFlashHelper` | `field/init`, `showCamera`, `switchCamera`, +1 more | `needs-device-verify` |
| 44 | `P1` | `TMessagesProj/src/main/java/org/telegram/ui/Components/RecyclerListView.java` | 5 | 5 | L2236–L3626 | `PureGraphicsHelper`, `PureSettingsStyleHelper`, `PureUiStyleHelper` | `dispatchTouchEvent`, `setSections` | `needs-device-verify` |
| 45 | `P1` | `TMessagesProj/src/main/java/org/telegram/ui/LoginActivity.java` | 5 | 5 | L1948–L7977 | `BalgramBrandingHelper` | `PhoneView`, `LoginActivityRegisterView` | `needs-device-verify` |
| 46 | `P1` | `TMessagesProj/src/main/java/org/telegram/ui/TopicsFragment.java` | 5 | 5 | L3094–L4095 | `PureThemeManager`, `PureUiStyleHelper` | `onDraw`, `setTopicIcon`, `setHiddenT`, +1 more | `needs-device-verify` |
| 47 | `P1` | `TMessagesProj/src/main/java/org/telegram/utils/recorder/round/RoundVideoCodecRecorder.java` | 5 | 5 | L63–L784 | `BalgramNoiseSuppressionHelper` | `field/init`, `createAudioEncoder`, `captureAndEncodeAudio`, +1 more | `needs-device-verify` |
| 48 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/BottomSheet.java` | 4 | 4 | L1693–L2007 | `PredictiveBackHelper`, `PureGraphicsHelper` | `onCreateInternal`, `registerPredictiveBackIfNeeded`, `startOpenAnimation` | `needs-device-verify` |
| 49 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Cells/ProfileSearchCell.java` | 4 | 4 | L821–L859 | `BalgramBadgeManager`, `GidScamBaseManager`, `PureNicknameBadgeDrawable` | `updateStatus` | `needs-device-verify` |
| 50 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Components/ChatAvatarContainer.java` | 4 | 4 | L978–L1308 | `AyuMessageManager`, `PureNicknameBadgeDrawable` | `getBotVerificationDrawable`, `setTitle`, `updateSubtitle` | `needs-device-verify` |
| 51 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/ContentPreviewViewer.java` | 4 | 4 | L787–L977 | `BalgramLocale`, `StickerEmojiSaver` | `run` | `needs-device-verify` |
| 52 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Gifts/ProfileGiftsContainer.java` | 4 | 4 | L146–L1466 | `PureUiStyleHelper` | `setButtonGlass`, `canScroll` | `needs-device-verify` |
| 53 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/IntroActivity.java` | 4 | 4 | L138–L373 | `BalgramBrandingHelper` | `onFragmentCreate`, `createView` | `needs-device-verify` |
| 54 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/MainTabsLayout.java` | 4 | 4 | L246–L417 | `PureUiStyleHelper` | `onLayout`, `onItemsChanged`, `setTabSelected`, +1 more | `needs-device-verify` |
| 55 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Wallet/WalletActivity.java` | 4 | 4 | L2145–L4777 | `BalgramWalletCardRenderer` | `updateBalanceTransitionColors`, `onBoundsChange` | `needs-device-verify` |
| 56 | `P2` | `TMessagesProj/src/main/java/org/telegram/messenger/FileLoadOperation.java` | 3 | 3 | L317–L319 | `BalgramTweaksHelper` | `updateParams` | `needs-device-verify` |
| 57 | `P2` | `TMessagesProj/src/main/java/org/telegram/messenger/RichMessageLayout.java` | 3 | 3 | L4927–L4935 | `BalgramLocale` | `RichUnsupportedBlock` | `needs-device-verify` |
| 58 | `P2` | `TMessagesProj/src/main/java/org/telegram/messenger/TranslateController.java` | 3 | 3 | L133–L1273 | `BalgramTweaksHelper`, `RichTranslateHelper` | `isSummarizable`, `checkDialogTranslatable` | `needs-device-verify` |
| 59 | `P2` | `TMessagesProj/src/main/java/org/telegram/messenger/browser/Browser.java` | 3 | 3 | L370–L374 | `BalgramDeeplinkRouter`, `NoReferralManager`, `SettingsDeeplinkPreviewHelper` | `openUrl` | `needs-device-verify` |
| 60 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/ActionBar.java` | 3 | 3 | L1311–L2547 | `PureUiStyleHelper` | `setBackgroundColor`, `dispatchDraw` | `needs-device-verify` |
| 61 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/MessageDrawable.java` | 3 | 3 | L395–L719 | `BalgramTweaksHelper` | `getBackgroundDrawable`, `getShadowDrawable`, `generatePath` | `needs-device-verify` |
| 62 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/SimpleActionBar.java` | 3 | 3 | L172–L986 | `PureUiStyleHelper` | `createButtonsGlass`, `updateButtonsGlassColors`, `updateColors` | `needs-device-verify` |
| 63 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Cells/ChatMessageUnsupportedCell.java` | 3 | 3 | L31–L39 | `BalgramLocale` | `ChatMessageUnsupportedCell` | `needs-device-verify` |
| 64 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Cells/TextCheckCell.java` | 3 | 3 | L129–L402 | `PureSettingsStyleHelper`, `PureUiStyleHelper` | `TextCheckCell`, `onMeasure`, `onDraw` | `needs-device-verify` |
| 65 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Cells/TextSettingsCell.java` | 3 | 3 | L110–L372 | `PureSettingsStyleHelper`, `PureUiStyleHelper` | `TextSettingsCell`, `onMeasure`, `dispatchDraw` | `needs-device-verify` |
| 66 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Cells/ThemesHorizontalListCell.java` | 3 | 3 | L379–L763 | `PureDrawableFactory`, `PureThemeManager` | `applyTheme`, `selectTheme` | `needs-device-verify` |
| 67 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Components/PagerSlidingTabStrip.java` | 3 | 3 | L489–L493 | `PureThemeManager`, `PureThemePalette`, `PureUiStyleHelper` | `resolveTabTextColor` | `needs-device-verify` |
| 68 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Components/ProfileActionsView.java` | 3 | 3 | L306–L472 | `PureUiStyleHelper` | `onDraw`, `getRoundRadius` | `needs-device-verify` |
| 69 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/LanguageSelectActivity.java` | 3 | 3 | L617–L817 | `BalgramTweaksHelper` | `getItemCount`, `onBindViewHolder`, `getItemViewType` | `needs-device-verify` |
| 70 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Stars/StarGiftSheet.java` | 3 | 3 | L4959–L5794 | `BalgramChatUtils` | `set` | `needs-device-verify` |
| 71 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Wallet/ProfileWalletCardDialog.java` | 3 | 3 | L287–L298 | `BalgramLocale`, `PureDrawableFactory`, `WalletCardCustomizerActivity` | `field/init` | `needs-device-verify` |
| 72 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/bots/BotKeyboardView.java` | 3 | 3 | L248–L258 | `PureThemeManager` | `updateColors` | `needs-device-verify` |
| 73 | `P2` | `TMessagesProj/src/main/java/org/telegram/utils/glass/fade/GlassFadeBlurredDrawable.java` | 3 | 3 | L184–L194 | `PureUiStyleHelper` | `draw` | `needs-device-verify` |
| 74 | `P2` | `TMessagesProj/src/main/java/org/telegram/messenger/Emoji.java` | 2 | 2 | L590–L664 | `BalgramTweaksHelper` | `replaceEmoji`, `replaceWithRestrictedEmoji` | `needs-device-verify` |
| 75 | `P2` | `TMessagesProj/src/main/java/org/telegram/messenger/MediaDataController.java` | 2 | 2 | L1024–L2099 | `BalgramTweaksHelper` | `addRecentSticker`, `processLoadedRecentDocuments` | `needs-device-verify` |
| 76 | `P2` | `TMessagesProj/src/main/java/org/telegram/messenger/UserObject.java` | 2 | 2 | L83–L181 | `AyuMessageManager`, `BalgramTweaksHelper` | `getUserName`, `getEmojiStatusDocumentId` | `needs-device-verify` |
| 77 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/ActionBar/SimpleActionBarMenuOverlay.java` | 2 | 2 | L730–L731 | `PureUiStyleHelper` | `dispatchDraw` | `needs-device-verify` |
| 78 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Adapters/ContactsAdapter.java` | 2 | 2 | L592–L605 | `PureSettingsStyleHelper` | `onBindViewHolder` | `needs-device-verify` |
| 79 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Cells/BotButton.java` | 2 | 2 | L119–L122 | `PureThemeManager` | `BotButton` | `needs-device-verify` |
| 80 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Cells/ShadowSectionCell.java` | 2 | 2 | L75–L112 | `PureSettingsStyleHelper`, `PureUiStyleHelper` | `updateBackground`, `onMeasure` | `needs-device-verify` |
| 81 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Cells/TextCell.java` | 2 | 2 | L147–L895 | `PureSettingsStyleHelper` | `TextCell`, `onDraw` | `needs-device-verify` |
| 82 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Cells/TextInfoPrivacyCell.java` | 2 | 2 | L94–L250 | `PureSettingsStyleHelper` | `TextInfoPrivacyCell`, `updateColors` | `needs-device-verify` |
| 83 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/ChannelAdminLogActivity.java` | 2 | 2 | L2909–L3392 | `BalgramBrandingHelper` | `onCreateViewHolder` | `needs-device-verify` |
| 84 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Components/BlockingUpdateView.java` | 2 | 2 | L99–L144 | `BalgramBrandingHelper`, `BalgramLocale` | `BlockingUpdateView` | `needs-device-verify` |
| 85 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Components/ChatActivityTopPanelLayout.java` | 2 | 2 | L69–L116 | `PureUiStyleHelper` | `checkBoundsAndClipping`, `dispatchDraw` | `needs-device-verify` |
| 86 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Components/ChatAttachAlertPhotoLayout.java` | 2 | 2 | L763–L4594 | `BalgramTweaksHelper` | `ChatAttachAlertPhotoLayout`, `PhotoAttachAdapter` | `needs-device-verify` |
| 87 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Components/DialogsActivityTopPanelLayout.java` | 2 | 2 | L61–L112 | `PureUiStyleHelper` | `checkBoundsAndClipping`, `dispatchDraw` | `needs-device-verify` |
| 88 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Components/Premium/PremiumNotAvailableBottomSheet.java` | 2 | 2 | L53–L56 | `BalgramBrandingHelper`, `BalgramLocale` | `PremiumNotAvailableBottomSheet` | `needs-device-verify` |
| 89 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Components/ReactionsContainerLayout.java` | 2 | 2 | L1185–L1197 | `BalgramTweaksHelper` | `setMessage` | `needs-device-verify` |
| 90 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Components/TranscribeButton.java` | 2 | 2 | L230–L1228 | `BalgramConfig`, `BalgramSttSheetHelper` | `onTap`, `showTranscribeLock` | `needs-device-verify` |
| 91 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Components/chat/buttons/ChatActivityBlurredRoundPageDownButton.java` | 2 | 2 | L54–L55 | `PureThemeManager`, `PureUiStyleHelper` | `setCount` | `needs-device-verify` |
| 92 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Components/chat/layouts/ChatActivityChannelButtonsLayout.java` | 2 | 2 | L426–L442 | `PureUiStyleHelper` | `drawChild`, `dispatchDraw` | `needs-device-verify` |
| 93 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/ExternalActionActivity.java` | 2 | 2 | L418–L425 | `AyuGhostManager` | `switchToAccount` | `needs-device-verify` |
| 94 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Wallet/WalletCard2DView.java` | 2 | 2 | L713–L714 | `BalgramWalletCardRenderer` | `onDraw` | `needs-device-verify` |
| 95 | `P2` | `TMessagesProj/src/main/java/org/telegram/utils/glass/BaseFragmentSimpleGlass.java` | 2 | 2 | L278–L280 | `PureUiStyleHelper` | `setupHeader` | `needs-device-verify` |
| 96 | `P2` | `TMessagesProj/src/main/java/org/telegram/messenger/AudioRecorderV2Controller.java` | 1 | 1 | L65–L65 | `BalgramNoiseSuppressionHelper` | `field/init` | `needs-device-verify` |
| 97 | `P2` | `TMessagesProj/src/main/java/org/telegram/messenger/BuildVars.java` | 1 | 1 | L34–L34 | `com.balgram.pure` | `field/init` | `needs-device-verify` |
| 98 | `P2` | `TMessagesProj/src/main/java/org/telegram/messenger/DialogObject.java` | 1 | 1 | L413–L413 | `BalgramTweaksHelper` | `getEmojiStatusDocumentId` | `needs-device-verify` |
| 99 | `P2` | `TMessagesProj/src/main/java/org/telegram/messenger/FileLoader.java` | 1 | 1 | L1288–L1288 | `AyuMediaManager` | `getPathToMessage` | `needs-device-verify` |
| 100 | `P2` | `TMessagesProj/src/main/java/org/telegram/messenger/FileUploadOperation.java` | 1 | 1 | L340–L340 | `BalgramTweaksHelper` | `startUploadRequest` | `needs-device-verify` |
| 101 | `P2` | `TMessagesProj/src/main/java/org/telegram/messenger/GoogleLocationProvider.java` | 1 | 1 | L3–L3 | `NoOpLocationProvider` | `import` | `needs-device-verify` |
| 102 | `P2` | `TMessagesProj/src/main/java/org/telegram/messenger/GoogleMapsProvider.java` | 1 | 1 | L3–L3 | `NoOpMapsProvider` | `import` | `needs-device-verify` |
| 103 | `P2` | `TMessagesProj/src/main/java/org/telegram/messenger/ImageLocation.java` | 1 | 1 | L172–L172 | `BalgramTweaksHelper` | `getForUser` | `needs-device-verify` |
| 104 | `P2` | `TMessagesProj/src/main/java/org/telegram/messenger/LiteMode.java` | 1 | 1 | L220–L220 | `PureGraphicsHelper` | `isEnabled` | `needs-device-verify` |
| 105 | `P2` | `TMessagesProj/src/main/java/org/telegram/messenger/NotificationsController.java` | 1 | 1 | L3458–L3458 | `BalgramTweaksHelper` | `scheduleNotificationDelay` | `needs-device-verify` |
| 106 | `P2` | `TMessagesProj/src/main/java/org/telegram/messenger/video/VideoAds.java` | 1 | 1 | L199–L199 | `BalgramConfig` | `load` | `needs-device-verify` |
| 107 | `P2` | `TMessagesProj/src/main/java/org/telegram/messenger/voip/VoIPService.java` | 1 | 1 | L3718–L3718 | `BalgramNoiseSuppressionHelper` | `initiateActualEncryptedCall` | `needs-device-verify` |
| 108 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Adapters/DialogsAdapter.java` | 1 | 1 | L1041–L1041 | `PureGraphicsHelper` | `onBindViewHolder` | `needs-device-verify` |
| 109 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Adapters/DialogsSearchAdapter.java` | 1 | 1 | L1135–L1135 | `BalgramConfig` | `searchDialogs` | `needs-device-verify` |
| 110 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/BasePermissionsActivity.java` | 1 | 1 | L43–L43 | `BalgramIconPackResources` | `getResources` | `needs-device-verify` |
| 111 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Cells/HeaderCell.java` | 1 | 1 | L112–L112 | `PureSettingsStyleHelper` | `HeaderCell` | `needs-device-verify` |
| 112 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Cells/ThemePreviewMessagesCell.java` | 1 | 1 | L501–L501 | `PureThemeManager` | `onDraw` | `needs-device-verify` |
| 113 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Components/ChatBigEmptyView.java` | 1 | 1 | L65–L65 | `BalgramTweaksHelper` | `ChatBigEmptyView` | `needs-device-verify` |
| 114 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Components/FragmentContextView.java` | 1 | 1 | L2695–L2695 | `PureUiStyleHelper` | `dispatchDraw` | `needs-device-verify` |
| 115 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Components/ProfileGalleryBlurView.java` | 1 | 1 | L409–L409 | `PureUiStyleHelper` | `draw` | `needs-device-verify` |
| 116 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Components/Reactions/ReactionsLayoutInBubble.java` | 1 | 1 | L195–L195 | `BalgramTweaksHelper` | `setMessage` | `needs-device-verify` |
| 117 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Components/ScrollSlidingTextTabStrip.java` | 1 | 1 | L775–L775 | `PureUiStyleHelper` | `drawChild` | `needs-device-verify` |
| 118 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Components/SizeNotifierFrameLayout.java` | 1 | 1 | L486–L486 | `PureGraphicsHelper` | `checkMotion` | `needs-device-verify` |
| 119 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Components/StickerEmptyView.java` | 1 | 1 | L282–L282 | `BalgramTweaksHelper` | `setSticker` | `needs-device-verify` |
| 120 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Components/TranslateAlert2.java` | 1 | 1 | L482–L482 | `RichTranslateHelper` | `translateAlt` | `needs-device-verify` |
| 121 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Components/VideoPlayer.java` | 1 | 1 | L495–L495 | `BalgramTweaksHelper` | `getSavedQuality` | `needs-device-verify` |
| 122 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Components/chat/buttons/ChatActivityBlurredRoundButton.java` | 1 | 1 | L62–L62 | `PureUiStyleHelper` | `draw` | `needs-device-verify` |
| 123 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/DataSettingsActivity.java` | 1 | 1 | L199–L199 | `BalgramTweaksHelper` | `updateRows` | `needs-device-verify` |
| 124 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/EmojiAnimationsOverlay.java` | 1 | 1 | L620–L620 | `BalgramTweaksHelper` | `createDrawingObject` | `needs-device-verify` |
| 125 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/LauncherIconController.java` | 1 | 1 | L12–L12 | `BalgramIconManager` | `tryFixLauncherIconIfNeeded` | `needs-device-verify` |
| 126 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/PrivacySettingsActivity.java` | 1 | 1 | L758–L758 | `BalgramTweaksHelper` | `updateRows` | `needs-device-verify` |
| 127 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/PrivacyUsersActivity.java` | 1 | 1 | L337–L337 | `BalgramChatUtils` | `updateRows` | `needs-device-verify` |
| 128 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Stories/recorder/CaptionContainerView.java` | 1 | 1 | L1063–L1063 | `PureUiStyleHelper` | `dispatchDraw` | `needs-device-verify` |
| 129 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/UserInfoActivity.java` | 1 | 1 | L360–L360 | `AyuMessageManager` | `fillItems` | `needs-device-verify` |

### Additional Hooked Files Added on `merge-13.5.0` (130–132)

| # | Priority | File | Stage Added | Key `com.balgram.pure` Symbols | Methods / Areas | Status |
| ---: | :--- | :--- | :--- | :--- | :--- | :--- |
| 130 | `P2` | `TMessagesProj/src/main/java/org/telegram/messenger/ProxyRotationController.java` | Stage 3/4 | `TgWsProxyManager` | proxy rotation guard | `needs-device-verify` |
| 131 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Components/StickersAlert.java` | Stage 5 Wave 1A | `StickerSetSyncHelper` | `optionsButton` Refresh item, `onSubItemClick` | `needs-device-verify` |
| 132 | `P2` | `TMessagesProj/src/main/java/org/telegram/ui/Components/EditTextCaption.java` | Stage 5 Wave 1A | `MarkdownBypassHelper` | `overrideCallback` (`ActionMode.Callback`) | `needs-device-verify` |

## `com.balgram.pure` Files Importing `org.telegram.tgnet.TLRPC`

These `25` custom files depend directly on upstream `TLRPC` types and should be checked whenever TL layers change during upstream sync:

- `TMessagesProj/src/main/java/com/balgram/pure/badges/BalgramBadgeManager.kt`
- `TMessagesProj/src/main/java/com/balgram/pure/chats/StickerSetSyncHelper.kt`
- `TMessagesProj/src/main/java/com/balgram/pure/data/ayu/AyuGhostManager.kt`
- `TMessagesProj/src/main/java/com/balgram/pure/data/ayu/AyuMediaManager.kt`
- `TMessagesProj/src/main/java/com/balgram/pure/data/ayu/AyuMessageManager.kt`
- `TMessagesProj/src/main/java/com/balgram/pure/data/filters/MessageFiltersManager.kt`
- `TMessagesProj/src/main/java/com/balgram/pure/data/gid/GidScamBaseManager.kt`
- `TMessagesProj/src/main/java/com/balgram/pure/data/pins/LocalPinsManager.kt`
- `TMessagesProj/src/main/java/com/balgram/pure/deeplink/SettingsDeeplinkPreviewHelper.kt`
- `TMessagesProj/src/main/java/com/balgram/pure/media/PureDocumentOpener.kt`
- `TMessagesProj/src/main/java/com/balgram/pure/player/BalgramPlaylistManager.kt`
- `TMessagesProj/src/main/java/com/balgram/pure/player/LocalAudioLibraryManager.kt`
- `TMessagesProj/src/main/java/com/balgram/pure/profile/BalgramRegDateEstimator.kt`
- `TMessagesProj/src/main/java/com/balgram/pure/relay/BetaAccessHelper.kt`
- `TMessagesProj/src/main/java/com/balgram/pure/relay/DonorAuthManager.kt`
- `TMessagesProj/src/main/java/com/balgram/pure/ui/DevAdminActivity.kt`
- `TMessagesProj/src/main/java/com/balgram/pure/ui/chat/ChatHeaderMenuHook.kt`
- `TMessagesProj/src/main/java/com/balgram/pure/ui/chat/ChatSearchFilterBar.kt`
- `TMessagesProj/src/main/java/com/balgram/pure/ui/community/BalgramCommunityHelper.kt`
- `TMessagesProj/src/main/java/com/balgram/pure/ui/theme/PureGraphicsHelper.kt`
- `TMessagesProj/src/main/java/com/balgram/pure/ui/theme/PureNicknameBadgeDrawable.kt`
- `TMessagesProj/src/main/java/com/balgram/pure/utils/BalgramChatUtils.kt`
- `TMessagesProj/src/main/java/com/balgram/pure/utils/ProfileToolsHelper.kt`
- `TMessagesProj/src/main/java/com/balgram/pure/utils/RichTranslateHelper.kt`
- `TMessagesProj/src/main/java/com/balgram/pure/utils/StickerEmojiSaver.kt`

## Notes on Other `balgram` Mentions Outside Direct Hooks

19 additional files in `TMessagesProj/src/main/java/org/telegram/` match `balgram` case-insensitively without referencing `com.balgram.pure` (for example NoOp/FOSS build flavor comments or stub replacements in `PushListenerController`, `GcmPushListenerService`, `LanguageDetector`, `PaymentFormActivity`, `WearAuth*`, `Chromecast*`, `CameraScanActivity`, `QRScanner`, etc.). Check those separately during upstream merges if FOSS-stripping diffs conflict.
