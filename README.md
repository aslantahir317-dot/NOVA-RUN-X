# KOD TURBO

A lightweight Android 8.0+ device monitor and settings helper, designed for low-memory tablets such as the Samsung Galaxy Tab A SM-T297.

## What it does
- Displays Android-reported available/total RAM.
- Displays free/total internal storage.
- Displays battery percentage and device uptime.
- Provides shortcuts to Android Settings, Battery settings, and Display settings.
- Refreshes metrics on demand.

## Important limitations
KOD TURBO does not claim to boost CPU clocks, unlock 120 Hz, force higher FPS, kill protected background apps, or clear other apps' private caches. Those actions require system privileges or hardware support and can make Android less stable. The app works without root and does not delete user files.

## Build
Open this repository in Android Studio, or run:

```bash
gradle assembleDebug
```

The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

GitHub Actions also builds the APK on pushes to `main` and uploads it as an artifact.
