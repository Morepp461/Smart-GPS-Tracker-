# Android release signing

Smart GPS Tracker uses the Android application ID `id.morepp.smartgpstracker`. The release signing key is controlled by the project owner and must remain private.

## 1. Create a permanent upload key

Use a trusted environment with JDK `keytool` available. On Android, this can be done in a trusted Termux installation with an OpenJDK package installed.

```bash
keytool -genkeypair -v \
  -keystore smart-gps-release.jks \
  -storetype JKS \
  -alias upload \
  -keyalg RSA \
  -keysize 4096 \
  -validity 10000 \
  -dname "CN=Morepp, OU=Apps, O=Morepp, C=ID"
```

Choose strong passwords and keep an encrypted backup of the keystore and passwords somewhere safe. Losing this key can prevent future updates from being installed over the existing signed release.

## 2. Encode the keystore for GitHub Actions

Run:

```bash
base64 -w 0 smart-gps-release.jks > smart-gps-release.base64
```

Copy the complete contents of `smart-gps-release.base64`. Do not upload the keystore or base64 file to the repository.

## 3. Add repository Actions secrets

Open the repository on GitHub, then:

**Settings → Secrets and variables → Actions → New repository secret**

Create these secrets:

| Secret name | Value |
|---|---|
| `KEYSTORE_BASE64` | Complete base64 content from the previous step |
| `STORE_PASSWORD` | Keystore password |
| `KEY_PASSWORD` | Key password |
| `KEY_ALIAS` | `upload` |

Never paste the keystore, base64 content, or passwords into a ChatGPT conversation, issue, pull request, or source file.

## 4. Build a signed APK

After the release workflow is available on the default branch and the secrets are configured:

1. Open **Actions** in the repository.
2. Select **Android Release**.
3. Select **Run workflow**.
4. Wait for the build and APK signature verification to pass.
5. Download the `smart-gps-tracker-release` artifact.

The workflow fails early with a clear message if any required signing secret is missing. It does not generate a temporary key, because a temporary key would make future app updates incompatible.

## Important

- Keep the same keystore and alias for every future release.
- Never commit `*.jks`, `*.keystore`, passwords, or encoded signing material.
- Debug APKs use a development key and are not production release builds.
- Increasing `versionCode` is required for each subsequent update.
