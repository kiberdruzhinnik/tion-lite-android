# Android APK install and signing

## Debug build for local installation

Build the APK with:

```sh
./gradlew --offline assembleDebug
```

The installable debug APK is `app/build/outputs/apk/debug/app-debug.apk`. Gradle signs it with the local debug key. Install it using Android's package installer, or with USB debugging enabled:

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

On EMUI, allow installation from the file manager or browser used to open the APK if prompted. The app has no Google Play Services dependency and makes no network requests. BLE operations require the Android runtime permissions described by the OS version; EMUI may additionally require its own Nearby devices or location permission settings.

## Release signing

Keep the release keystore and passwords outside version control. Create a private keystore on the release machine and back it up securely. `app/build.gradle.kts` reads `ANDROID_KEYSTORE_PATH`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD` from the environment when signing a release. Do not commit the keystore or passwords. Use the same signing key for every future upgrade because Android only accepts an in-place update when the signing identity matches.

The `Release APK` GitHub Actions workflow builds and verifies a signed APK when changes are pushed to `main`, or when manually run on `main`. It reads `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD` from repository Actions secrets. It decodes the keystore under the runner's temporary directory and uploads `app-release.apk` as a 30-day workflow artifact. Download it from the completed run's **Artifacts** section.

For a manually signed release APK, build the unsigned release artifact, then sign and verify it with the Android SDK Build Tools `apksigner`:

```sh
./gradlew --offline assembleRelease
apksigner sign --ks /secure/path/tion-lite-release.jks \
  --out tion-lite-release.apk app/build/outputs/apk/release/app-release-unsigned.apk
apksigner verify --verbose --print-certs tion-lite-release.apk
```

Protect the keystore password using the interactive prompt or a secret manager rather than putting it in shell history. Verify the certificate fingerprint and archive both the APK and its release metadata. Direct installation on EMUI still needs to be confirmed on the Mate 70 Pro.

## Current validation boundary

The repository's debug APK is suitable for a first manual installation and protocol check. JVM tests have been run, and Compose instrumentation tests compile, but they have not been executed on an emulator or physical Android device. APK installation, Huawei permission flows, and Tion Lite communication remain physical-device checks.
