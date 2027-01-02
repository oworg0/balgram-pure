# balGram Pure — Lite Build Guide (Stage 6A / 6B)

> **Status:** Stage 6A Gradle flavors and Stage 6B `src/full/` + `src/lite/` source-set split are in place on `merge-13.5.0` (cloud / no local Gradle/NDK build). All Gradle flavor evaluation, NDK ABI split compilation, APK naming, and runtime behavior are marked **`needs-device-verify`**.

## Module Flavor Setup

| Module | Plugin | `flavorDimensions` | Tier Flavors | `applicationIdSuffix` (Lite) | Notes |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `:TMessagesProj` | `com.android.library` | `["tier"]` | `full`, `lite` | *(none — library module)* | Generates `org.telegram.messenger.BuildConfig.IS_LITE` (`false` / `true`). |
| `:TMessagesProj_App` | `com.android.application` | `["tier", "minApi"]` | `full`, `lite` × `afat`, `bundleAfat` | `.lite` (`com.balgram.pure.lite`, standalone: `com.balgram.pure.lite.web`) | Primary app module. `TelegramBuildAppPlugin` keeps `bundleAfat` enabled for `release` only. |
| `:TMessagesProj_AppStandalone` | `com.android.application` | `["tier", "minApi"]` | `full`, `lite` × `afat` | `.lite` (`com.balgram.pure.lite.web`) | Standalone/web APK module. |
| `:TMessagesProj_AppTests` | `com.android.application` | `["minApi"]` | *(none)* | *(none)* | Uses `missingDimensionStrategy "tier", "full"` to target `:TMessagesProj:full` without duplicating scheme tests. |

> **Stage 6B split:** `BalgramTierBootstrap.registerModules()` (in `src/full/` and `src/lite/`) is called from `BalgramLifecycleHooks.initEarly(...)`. The 5 optional heavy modules (**AI Chat**, **Speech STT/TTS**, **PDF/HTML Viewers**, **Music Recap**, **Seasonal Particles**) now live in `TMessagesProj/src/full/java/com/balgram/pure/...` with lightweight no-op stubs in `src/lite/` where `src/main/` or `org.telegram.*` references them directly (PDF/HTML goes purely through `BalgramFeatureRegistry.documentViewers()`).

## Exact Gradle Variant Matrix (`:TMessagesProj_App`)

With `flavorDimensions = ["tier", "minApi"]`, enabled variants follow `<tier><MinApi><BuildType>`:

| Variant | Gradle Task | Application ID | `BuildConfig.IS_LITE` | Default ABI(s) (`afat`) | Output APK (default) |
| :--- | :--- | :--- | :---: | :--- | :--- |
| `fullAfatDebug` | `:TMessagesProj_App:assembleFullAfatDebug` | `com.balgram.pure` | `false` | `arm64-v8a` | `balGram-Pure.apk` |
| `fullAfatRelease` | `:TMessagesProj_App:assembleFullAfatRelease` | `com.balgram.pure` | `false` | `arm64-v8a` | `balGram-Pure.apk` |
| `fullAfatStandalone` | `:TMessagesProj_App:assembleFullAfatStandalone` | `com.balgram.pure.web` | `false` | `arm64-v8a` | `balGram-Pure.apk` |
| `liteAfatDebug` | `:TMessagesProj_App:assembleLiteAfatDebug` | `com.balgram.pure.lite` | `true` | `arm64-v8a` | `balGram-Pure-lite.apk` |
| `liteAfatRelease` | `:TMessagesProj_App:assembleLiteAfatRelease` | `com.balgram.pure.lite` | `true` | `arm64-v8a` | `balGram-Pure-lite.apk` |
| `liteAfatStandalone` | `:TMessagesProj_App:assembleLiteAfatStandalone` | `com.balgram.pure.lite.web` | `true` | `arm64-v8a` | `balGram-Pure-lite.apk` |
| `fullBundleAfatRelease` | `:TMessagesProj_App:bundleFullBundleAfatRelease` / `assembleFullBundleAfatRelease` | `com.balgram.pure` | `false` | `armeabi-v7a`, `arm64-v8a`, `x86`, `x86_64` | AAB / `balGram-Pure.apk` |
| `liteBundleAfatRelease` | `:TMessagesProj_App:bundleLiteBundleAfatRelease` / `assembleLiteBundleAfatRelease` | `com.balgram.pure.lite` | `true` | `armeabi-v7a`, `arm64-v8a`, `x86`, `x86_64` | AAB / `balGram-Pure-lite.apk` |

### Opt-in ABI Splits (`armeabi-v7a`, `arm64-v8a`)

AGP forbids setting `ndk.abiFilters` and `splits.abi.enable = true` simultaneously. To keep default local `afat` builds fast (`arm64-v8a` only) while supporting per-ABI split APKs cleanly, `splits.abi` is opt-in via `-PenableAbiSplits=true`:

```bash
# Default fast single-ABI builds (arm64-v8a via afat ndk.abiFilters)
./gradlew :TMessagesProj_App:assembleFullAfatRelease
./gradlew :TMessagesProj_App:assembleLiteAfatRelease

# Split APKs (armeabi-v7a + arm64-v8a; disables ndk.abiFilters automatically)
./gradlew :TMessagesProj_App:assembleLiteAfatRelease -PenableAbiSplits=true
# Outputs: balGram-Pure-lite-armeabi-v7a.apk, balGram-Pure-lite-arm64-v8a.apk

# Split APKs + universal APK
./gradlew :TMessagesProj_App:assembleLiteAfatRelease -PenableAbiSplits=true -PincludeUniversalApk=true

# Library unit tests & lint
./gradlew :TMessagesProj:testFullDebugUnitTest
./gradlew :TMessagesProj:testLiteDebugUnitTest
./gradlew :TMessagesProj:lintFullDebug
```

## Caveats (`needs-device-verify`)

1. **Legacy single-dimension variant names:** Adding `"tier"` to `flavorDimensions` in `:TMessagesProj_App` and `:TMessagesProj_AppStandalone` replaces old single-dimension task names (`assembleAfatDebug`, `assembleAfatRelease`, `assembleAfatStandalone`) with `assembleFullAfat*` / `assembleLiteAfat*`. `.github/workflows/build.yml` and `Dockerfile` are updated in Stage 6B; follow up on `README.md` once Gradle sync is verified on a PC with Android SDK/NDK.
2. **ABI split `versionCode`:** `TelegramBuildAppPlugin` currently assigns `baseVersionCode * 10 + abiVersionCode` (`74239` for `afat`, `74231` for `bundleAfat`) and appends `-$abi` (and `-lite` for `lite`) to `outputFileName` so outputs never collide. Store/update channels requiring distinct `versionCode` per ABI split should apply an ABI multiplier/offset in a later stage (`needs-device-verify`).
3. **Architecture guardrail:** `org.telegram.messenger.BuildConfig.IS_LITE` is restricted strictly to `TMessagesProj/src/{main,full,lite}/java/com/balgram/pure/tier/*`. All feature code must read `BalgramCapabilitiesProvider.get()` and `BalgramFeatureRegistry`.
4. **Forced `PERFORMANCE_CLASS_LOW` in Lite:** `SharedConfig.getDevicePerformanceClass()` checks `BalgramCapabilitiesProvider.get().getForceLowPerformanceClass()` before `PureGraphicsHelper.getPerfClassOverrideOrMinusOne()`, ensuring Lite builds always run in low-performance mode even after importing a backup.
