# BT Launcher

Native Kotlin/Jetpack Compose launcher by Bongani Tshuma (`com.btsoftware.launcher`), targeting Android 14/15 (API 35), with minimum API 26. The UI is built with Compose Material 3. Small platform-facing integrations use Android SDK APIs directly.

## Build and sign

Use Android Studio with Android SDK 35 and JDK 17, or the GitHub Actions workflow `.github/workflows/build-apk.yml`. CI installs Gradle 8.9, Android platform/build-tools 35, creates a short-lived CI signing key, and assembles the optimized release APK. The current CI key is for validation only; a store release must use the publisher's protected key. Local release builds accept `RELEASE_STORE_FILE`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, and `RELEASE_KEY_PASSWORD` Gradle properties.

The release build uses R8 optimization/resource shrinking and ProfileInstaller. Baseline profile source is in `app/src/main/baseline-prof.txt`. CI release APK artifacts are retained for one day; download them promptly after a successful run.

## Implemented

- Home-role activity, package-change-aware app discovery, background icon decoding, bounded icon bitmap cache, user-selectable masks and common `appfilter.xml` icon-pack parsing.
- Multi-page app grid, fuzzy/T9 app search, arithmetic expression evaluation, dock shortcuts, categorized app vault and local PIN-gated hidden-app vault.
- Room-backed folders, per-app custom labels/home-grid placement/hidden state, and Android `AppWidgetHost` picker/host with resize controls.
- DataStore-backed home grid, module, theme, battery display, sidebar, gesture, icon and overlay settings.
- Island/charging display, incoming-call status when the user grants phone-state access, battery voltage/current/power/temperature readings and an opt-in threshold chime/vibration while the process is alive.
- Media-session metadata/artwork and transport/seek controls when notification access is granted.
- Compose battery/performance/player/phone speed-dial/study widgets, including a Pomodoro countdown and quick-math scratchpad.
- BT Shield protected-app classification, user-selected background process requests, launcher-owned internal/external cache cleanup, and trim-memory icon-cache release.
- Optional app-overlay rail, torch, network-state indicator, Wi-Fi settings panel, screen-lock action (with Accessibility access), wallpaper image picker with dim/blur and crop-to-screen application, and HyperOS settings shortcuts.

## Android/OEM boundaries

Notification access, Accessibility, overlay access, Camera, battery-optimization exemptions and default-home selection are user-granted. Xiaomi/HyperOS settings intents vary across builds. Android does not permit silently clearing another app's private cache or reliably force-stopping arbitrary apps; BT Shield skips protected apps and cleanup is limited to this app's cache, with selected third-party process-stop requests subject to Android's handling. The charging threshold listener is dynamic and depends on the launcher process remaining alive; it is not a substitute for firmware charging protection or a guaranteed background alarm. Secure keyguard UI remains controlled by Android. PIN vault access is local app-level protection, not device-grade biometric security. `AppWidgetHost` behavior depends on each provider. The optional overlay may be stopped by OEM background management.

APK size and frame-time targets depend on release dependencies and device hardware; benchmark the APK on target HyperOS/AOSP devices before distribution.
