# BT Launcher

A Kotlin-first native Android home launcher by Bongani Tshuma (`com.btsoftware.launcher`), targeting API 35 (minimum API 26). The app uses Jetpack Compose Material 3, DataStore preferences, Room-backed placement/folder records, LauncherApps package discovery and a bounded bitmap icon cache.

## Build

Open the repository in Android Studio with Android SDK 35 and JDK 17, or run `gradle :app:assembleDebug` with Gradle 8.9. The GitHub Actions workflow creates a short-lived CI signing key to produce and upload a signed release APK. That CI key is for build-artifact validation only; a store release must be signed with the publisher's protected, long-lived key.

For a local release build, supply Gradle properties `RELEASE_STORE_FILE`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, and `RELEASE_KEY_PASSWORD`. Release builds enable R8 full optimization and resource shrinking. The baseline profile source is in `app/src/main/baseline-prof.txt`; ProfileInstaller is included.

## Current capabilities

- Home-role activity, app list refresh on package changes, app icon caching and launch grid.
- Swipe-up app vault with text search and heuristic categories.
- DataStore-backed module/theme settings; Room storage entities for placements and folders.
- Charging and battery telemetry, Island UI, sidebar shortcuts, built-in Compose cards, basic arithmetic search and wallpaper image selection/application.
- Optional Notification Listener and Accessibility service declarations. Android requires the user to enable either in system Settings.
- BT Shield package/label protection rules. One-tap cleanup only clears this launcher's own cache; Android's sandbox does not permit silently clearing arbitrary apps' caches or force-stopping other apps.

## Platform boundaries

Launcher status bars and app discovery are subject to Android/OEM policy. Notification access, accessibility, overlay access, battery-optimization exemptions and default-home selection are opt-in system grants. The app does not silently force-stop third-party apps, inspect private app cache, bypass the keyguard, or perform lock-screen actions without the user enabling Accessibility. Xiaomi/HyperOS settings intent targets vary by OS release. Torch availability is hardware-dependent. Production charging alarms, media-session controls, third-party `AppWidgetHost` placement, call/contact access, hidden-app biometric vault, and global overlay mode require additional user-granted and device-specific implementations; their UI/permission surfaces should not be interpreted as guaranteed by the OS.

The requested `<8 MB` APK and sub-16 ms frame target are device/build dependent and cannot be guaranteed from source alone; measure on target hardware and release variants before publishing.
