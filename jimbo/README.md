# JIMBO

Private, offline-first Android gym tracker. Native Kotlin + Jetpack Compose. No accounts, no network permission, no analytics.

**Status:** Phase 0–2 source implemented: app shell, Room/domain foundation, and workout-plan import/validation/editing. Not yet compiled locally — see build note below. See `docs/DECISIONS.md` and `docs/DATA_MODEL.md`.

## Requirements
- Android Studio (current stable) with its bundled JDK 17+
- Android SDK Platform 35

## Open and build
1. Android Studio > Open > select this folder.
2. Let Gradle sync. Android Studio generates the Gradle wrapper jar (not included in this source drop).
3. Run on an emulator or device (API 26+), or from a terminal:
   `./gradlew assembleDebug`, then install `app/build/outputs/apk/debug/app-debug.apk`.

## Tests
- Unit: `./gradlew testDebugUnitTest`
- Instrumented (device/emulator): `./gradlew connectedDebugAndroidTest`

## Not yet verified
Nothing has been compiled locally: this machine has JDK 17 but no Android SDK, no system Gradle, and no `gradle-wrapper.jar`. Push to GitHub to let the `Build debug APK` workflow compile and run unit tests. Phase 1 persistence tests are instrumented tests and require an emulator/device.

## Build an APK without Android Studio (GitHub Actions)
1. Create a free GitHub account and a new **private** repository.
2. Upload this project's contents (or `git push` them).
3. Open the **Actions** tab, then "Build debug APK". It runs on every push; you can also run it manually.
4. When it finishes, download the **JIMBO-debug-apk** artifact, unzip it, and install the `.apk` on your phone (allow "install unknown apps").
