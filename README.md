# Smart GPS Tracker

**Developer:** Morepp  
**Platform:** Native Android (Kotlin + Jetpack Compose)  
**Monetization:** 100% Free, Zero Ads, Zero Cloud Tracking

## Overview
Smart GPS Tracker is an offline-first Android application for recording real-time GPS journeys across multiple transport modes (`Walking`, `Running`, `Bicycle`, `Motorcycle`, `Car`, `Bus`, `Train`, and `Other / Custom`), including mid-journey mode switching.

## Implemented Architecture & Features
- **GPS Tracking & Filtering (`location/`, `distance/`):** Fused Location Provider with `Balanced` (default) and `High Accuracy` profiles, mode-aware unrealistic speed-jump filtering, accuracy thresholds, duplicate suppression, stationary GPS drift detection, and status indicators (`Acquiring`, `Good`, `Weak`, `Unavailable`).
- **Monotonic Stopwatch (`timer/`):** Uses `SystemClock.elapsedRealtime()` separated into Total Duration, Moving Time, Stopped Time, Manual Paused Time, and Auto Paused Time.
- **Background Foreground Service (`tracking/`):** `TrackingService` (`foregroundServiceType="location"`) owns location collection, distance & time calculation, periodic local Room checkpoints, 1-minute single-notification updates with Pause/Resume/Stop/Open actions, and 1-minute TTS announcements.
- **Interrupted Session Recovery:** Detects unfinished sessions after crash, OS termination, or device restart (`BootRecoveryReceiver`) and offers Recover, Finish & Save, or Discard.
- **Auto Pause & Auto Resume:** Multi-sample hysteresis detector preventing GPS drift oscillation, cleanly separated from manual pause.
- **Text-to-Speech (`speech/`):** Independent 1-minute Indonesian and English announcements with overlap protection, active phone call detection, Test Voice, and configurable spoken fields.
- **Live Map (`map/`):** Provider abstraction with OSMDroid online tiles and automatic offline vector route canvas rendering so GPS recording continues uninterrupted without internet.
- **Local Database (`database/`):** Room database (`JourneyEntity`, `LocationSampleEntity`, `JourneySegmentEntity`) with schema migration support and DataStore Preferences (`settings/`).
- **Statistics, History & Comparison (`history/`, `statistics/`):** Newest-first history, search, mode filters, rename, notes, delete, 2-journey side-by-side comparison, Speed & Elevation graphs, and estimated calories.
- **Local Export & Share (`export/`):** Storage Access Framework GPX, CSV, PDF report (`PdfDocument`), and 1080x1350 Share Summary PNG via Android Share Sheet.
- **Home-Screen Widgets (`widget/`):** Jetpack Glance `SmallTrackingWidget` and `LargeTrackingWidget` reflecting live tracking status, stopwatch, distance, and speeds.
- **Localization & Design (`ui/`):** Full Indonesian (`values-in`) and English (`values`) support, Light / Dark / System themes combining Sporty Black-Red, Minimalist, and Liquid Glass surfaces.

## Build Instructions

Requirements: JDK 21 and Android SDK Platform 36.1 (plus the Android SDK packages required by Gradle).

The repository includes the Gradle Wrapper. Use the wrapper so every environment runs the project's pinned Gradle version:

```bash
# Linux / macOS
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
./gradlew :app:assembleRelease

# Windows
gradlew.bat :app:assembleDebug
gradlew.bat :app:testDebugUnitTest
gradlew.bat :app:lintDebug
gradlew.bat :app:assembleRelease
```

The release build requires a valid signing keystore. Keep signing credentials outside version control and provide them through `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD`. Debug APKs are signed with the repository's shared development-only `debug.keystore` so successive debug builds can update the same installation. This key is not for release signing.

## Privacy & Android Platform Notes
- All journey coordinates, samples, segments, and notes stay strictly on your device. No account, login, analytics, or server upload exists.
- Continuous background tracking runs via an Android Foreground Service with `location` permission. Tracking cannot continue if the device powers off, is force-stopped by the user, revokes permissions, or if aggressive OEM battery savers (e.g., Infinix/XOS) kill background services unless battery optimization is exempted in system settings.
