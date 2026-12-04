# Android APK signing for direct installation

Smart GPS Tracker is distributed directly as an APK, not through Google Play. No private Play Store upload keystore or GitHub signing secrets are required.

## Signing used by this project

- The debug build and sideload release build use the repository's existing `debug.keystore` through the Gradle `debugConfig` signing configuration.
- The release build remains a release variant (not a debug build), but is signed with that same stable development key so it can be installed directly.
- Keep `debug.keystore` unchanged and preserve it with the project. Replacing it will prevent Android from installing a future APK as an update over an existing installation signed by the previous key.
- This signing arrangement is intended for private/direct sideload distribution, not Google Play publication.

## Build and obtain the APK

GitHub Actions builds both:
- `smart-gps-tracker-debug` for debug/testing.
- `smart-gps-tracker-release` for normal direct installation.

Download the release artifact from the successful Android CI run. The APK package ID is `id.morepp.smartgpstracker`.

## Updating the app

Install a newer APK over the existing app to preserve local data. If Android reports a signature mismatch, do not uninstall first if you need to preserve local journey data; verify that the same project signing key was used for both builds.
