# Smart GPS Tracker

**Developer:** Morepp  
**Platform:** Native Android (Kotlin + Jetpack Compose)  
**Android application ID:** `id.morepp.smartgpstracker`  
**Monetization:** 100% Free, Zero Ads, Zero Cloud Tracking

## Overview
Smart GPS Tracker is an offline-first Android application for recording real-time GPS journeys across multiple transport modes (`Walking`, `Running`, `Bicycle`, `Motorcycle`, `Car`, `Bus`, `Train`, and `Other / Custom`), including mid-journey mode switching.

## Implemented Architecture & Features
- **GPS Tracking & Filtering (`location/`, `distance/`):** Fused Location Provider with `Balanced` (default) and `High Accuracy` profiles, mode-aware unrealistic speed-jump filtering, accuracy thresholds, duplicate suppression, stationary GPS drift detection, and status indicators (`Acquiring`, `Good`, `Weak`, `Unavailable`).
- **Monotonic Stopwatch (`timer/`):** Uses `SystemClock.elapsedRealtime()` separated into Total Duration, Moving Time, Stopped Time, Manual Paused Time, and Auto Paused Time.
- **Background Foreground Service (`tracking/`):** `TrackingService` (`foregroundServiceType="location"`) owns location collection, distance & time calculation, periodic local Room checkpoints, single ongoing-notification updates on a user-selected 1/5/10/30/60-minute cadence with Pause/Resume/Stop/Open actions, and independent 1-minute TTS announcements.
- **Interrupted Session Recovery:** Detects unfinished sessions after crash, OS termination, or device restart (`BootRecoveryReceiver`) and offers Recover, Finish & Save, or Discard.
- **Auto Pause & Auto Resume:** Multi-sample hysteresis detector preventing GPS drift oscillation, cleanly separated from manual pause.
- **Text-to-Speech (`speech/`):** Independent 1-minute Indonesian and English announcements with overlap protection, phone-call suppression, media-mute detection, DND suppression when Android exposes the policy state, navigation-guidance audio attributes, Test Voice, and configurable spoken fields. No DND-bypass or notification-policy permission is requested.
- **Live Map (`map/`):** Provider abstraction with OSMDroid online tiles and automatic offline vector route canvas rendering so GPS recording continues uninterrupted without internet.
- **Local Database (`database/`):** Versioned Room database (`JourneyEntity`, `LocationSampleEntity`, `JourneySegmentEntity`) with exported schema snapshots, explicit foreign keys, and destructive fallback migration disabled, plus DataStore Preferences (`settings/`). The current database is schema version 1; no legacy migration is required yet.
- **Statistics, History & Comparison (`history/`, `statistics/`):** Newest-first history, search, mode filters, rename, notes, delete, 2-journey side-by-side comparison, Speed & Elevation graphs, and estimated calories.
- **Local Export & Share (`export/`):** Storage Access Framework GPX, CSV, PDF report (`PdfDocument`), and 1080x1350 Share Summary PNG via Android Share Sheet.
- **Home-Screen Widgets (`widget/`):** Jetpack Glance `SmallTrackingWidget` and `LargeTrackingWidget` reflecting live tracking status, stopwatch, distance, and speeds.
- **Localization & Design (`ui/`):** Full Indonesian (`values-in`) and English (`values`) resource parity, Light / Dark / System themes combining Sporty Black-Red, Minimalist, and a consistent Liquid Glass treatment with translucent layered gradients, specular highlights, fine borders, elevation, and glass bottom navigation. Launcher icons use vector adaptive, legacy fallback, and Android 13+ monochrome resources.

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

The release build requires a valid signing keystore. Keep signing credentials outside version control and provide them through `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`, and optionally `KEY_ALIAS` (defaults to `upload`). Never share signing credentials in chat or commit them to the repository. The automated signed-release workflow is deferred until physical-device QA is complete and the release pipeline is enabled on the default branch. See `RELEASE_SIGNING.md` for the permanent-key and GitHub Secrets procedure. Debug APKs are signed with the repository's shared development-only `debug.keystore` so successive debug builds can update the same installation. This key is not for release signing.

## CSV Export Schema

CSV exports contain two documented sections:
- `metric,value,unit`: one row per journey statistic, with explicit units and `Unavailable` when a speed metric cannot be measured.
- `# LOCATION SAMPLES`: one row per stored sample, including UTC timestamp, coordinates, accuracy, optional elevation/speed/bearing, journey segment type, validation status, and rejection reason.

Values use a locale-independent decimal point and UTC ISO-8601 timestamps so the file can be imported consistently by spreadsheet tools.

## Permissions

- Precise location is required to start GPS journey recording. Approximate-only access is not treated as a valid GPS tracking permission.
- The app does not request the separate all-the-time/background location permission. The location Foreground Service is started while the app is visible and continues tracking while the screen is off or the app is in the background, subject to Android and device-maker restrictions.
- Notification permission is requested on Android 13+ so the ongoing tracking notification can appear in the notification drawer. If notifications are disabled in system settings, the app explains how to re-enable them; Android may still show foreground-service status in its system task manager.

## Privacy & Android Platform Notes
- All journey coordinates, samples, segments, and notes stay on your device. There is no account, login, analytics, or upload of journey data.
- Internet access is used for online map tiles only. GPS tracking, adaptive sampling, timer, distance calculations, history, and local exports do not depend on internet.
- Journey coordinates, samples, segments, and notes are not uploaded. When the online map is visible, the map provider receives requested tile coordinates and normal network metadata, which can reveal the approximate map area being viewed; it does not receive the recorded route samples.
- Continuous background tracking runs via an Android location Foreground Service. Tracking cannot continue if the device powers off, is force-stopped by the user, location permission is revoked, GPS is disabled, or aggressive OEM battery management (e.g., Infinix/XOS) terminates background services. Android and OEM restrictions cannot be bypassed by the app.
