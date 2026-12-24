# FATEH TV Launcher

Native Android TV launcher project for Android 12+ (API 31+).

## Features in this first build
- HOME / LEANBACK launcher entry point
- Black standby screen with centered clock; any remote key opens the launcher
- Favorites row and full installed-app drawer
- D-pad navigation and long-press an app to toggle favorites
- Settings for three entry animations and four wallpaper modes
- Procedural star field and time-aware dark/day palette
- GitHub Actions workflow builds a debug APK

## Build
Run `gradle assembleDebug` with JDK 17 and Android SDK platform 35/build-tools installed.
APK: `app/build/outputs/apk/debug/app-debug.apk`

The APK is not included in this source archive. The project must be built in an Android SDK environment.
