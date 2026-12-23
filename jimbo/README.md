# JIMBO

Private, offline-first Android gym tracker. Native Kotlin + Jetpack Compose. No accounts, no network permission, no analytics.

**Status:** Phase 0–3 implemented and verified: app shell, Room v2 foundation, FK-safe plan import/validation/editing, muscle-group workout start, exercise-level live logging, resume/finish/discard, history detail, and deterministic category-specific PR analytics. A debug APK was built successfully and all 12 unit tests passed. See `docs/DECISIONS.md` and `docs/DATA_MODEL.md`.

## Requirements
- JDK 17+
- Android SDK Platform 35 and Build Tools 35.0.0 (Android Studio's bundled SDK is fine)
- No system Gradle is needed — the Gradle 8.9 wrapper is included

## Open and build
1. Android Studio > Open > select this folder, then let Gradle sync.
2. Or from a terminal in this folder: `./gradlew assembleDebug`
   (Windows: `gradlew.bat assembleDebug`).
3. Install `app/build/outputs/apk/debug/app-debug.apk` on a device running API 26+.

> If this project is stored inside a cloud-synced folder such as OneDrive, the sync client can
> lock Gradle's generated files. Build from a local path outside the synced folder if you see
> "Unable to delete directory" errors.

## Tests
- Unit: `./gradlew testDebugUnitTest`
- Instrumented (device/emulator): `./gradlew connectedDebugAndroidTest`

## Verification
Locally verified with Gradle 8.9 + JDK 17 + Android SDK 35:
- `assembleDebug` — BUILD SUCCESSFUL
- `testDebugUnitTest` — 12 tests, 0 failures (5 plan-import validation tests, 1 importer test, 2 navigation tests, 4 workout analytics tests)
- `compileDebugAndroidTestKotlin` — Room migration and workout-session persistence tests compile
- Room schema exported to `app/schemas/`

Still pending: the instrumented persistence tests (`connectedDebugAndroidTest`) need an emulator/device, and the UI has only been compiled, not manually exercised on a phone.

## Build an APK without Android Studio (GitHub Actions)
1. Create a free GitHub account and a new **private** repository.
2. Upload this project's contents (or `git push` them).
3. Open the **Actions** tab, then "Build debug APK". It runs on every push; you can also run it manually.
4. When it finishes, download the **JIMBO-debug-apk** artifact, unzip it, and install the `.apk` on your phone (allow "install unknown apps").
