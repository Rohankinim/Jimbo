# JIMBO decision log

Assumptions made where the spec left room. Change here first, then in code.

| ID | Decision | Reason |
|----|----------|--------|
| D-001 | App name is **JIMBO** (spec working name was FORGE). Package/applicationId `com.jimbo.fit`. | User request. The package id is one string in `app/build.gradle.kts` plus the source folder; easy to change before release. |
| D-002 | `minSdk 26`, `targetSdk`/`compileSdk 35`. | API 26 gives `java.time` without desugaring, adaptive icons and modern geofencing. Untested on any device so far; no support claims made. |
| D-003 | Toolchain pinned: AGP 8.7.3, Gradle 8.9, Kotlin 2.0.21, Compose BOM 2024.12.01, Room 2.6.1, Navigation 2.8.5. | Mutually compatible, but **not the newest releases**. Newer Compose needs AGP 9 / compileSdk 37. The build sandbox had no internet, so versions could not be re-verified. Android Studio's AGP Upgrade Assistant can bump them. |
| D-004 | Font: system default for now. Inter/Manrope (SIL OFL) to be bundled in `res/font`. | The sandbox could not download font files. Swap `JimboFont` in `Type.kt`. |
| D-005 | Manual DI (an app-level container), no Hilt. | Small single-module app; Hilt adds annotation-processing weight for little gain. |
| D-006 | `allowBackup=false` and data-extraction rules exclude everything. | Health-adjacent data should not silently go to cloud backup. Users move data via in-app export/restore. |
| D-007 | Theme is dark-only. | Spec 4.1 sets dark as default; light theme is not a v1 requirement. |
| D-008 | Phase 0 tab screens are labelled empty states, not mock data. | No fabricated stats. Real content arrives in later phases. |
| D-009 | Room, DataStore and serialization are declared in the version catalog but not applied until Phase 1. | Keeps Phase 0 minimal and easier to debug if a sync issue occurs. |
| D-010 | Phase 1 ships Room schema version 1 with explicit migrations only; destructive migration is never enabled. | Workout history, body records and attendance must survive upgrades. Initial schema needs no migration, but every future change must add a tested `Migration` in `core/database/Migrations.kt`. |
| D-011 | Lifting weights are stored as `Double` pounds in `workout_sets`; body weight as kilograms; measurements as centimetres. | Matches the spec's v1 input/display units without inventing a conversion layer. A future unit preference must convert only at the input/display boundary. |
| D-012 | Enum-like fields are stored as uppercase strings and mapped with safe fallbacks in `EntityMappers`. | Keeps Room queries readable and prevents an unknown legacy value from crashing the app. |
| D-013 | Local dates are ISO `yyyy-MM-dd` strings; instants are UTC epoch milliseconds. | Date-bound rules (attendance, weight logs) must not shift with device time zone or DST. |
| D-014 | A local toolchain (JDK 17, Gradle 8.9 wrapper, SDK platform 35/build-tools 35.0.0) is now installed and the debug APK was compiled locally with 6 unit tests passing. | Earlier builds were impossible; recording the verified toolchain avoids claiming an APK that was never produced. Instrumented tests still require a device. |
| D-019 | The Gradle 8.9 wrapper is committed and builds must run from a path outside OneDrive/cloud sync. | OneDrive locks KSP's generated files inside `app/build/`, causing spurious "Unable to delete directory" failures. |
| D-015 | Attendance rows carry a nullable unique `idempotencyKey` so geofence callbacks can be deduplicated. | Prevents duplicate check-ins from inflating streaks once geofencing is added in Phase 7. |
| D-016 | The Phase 2 import format is a versioned envelope (`schemaVersion`, `planName`, `days[]`). The sample fixture is clearly labelled as development-only. | The user's real routine schema is still pending; parsing is isolated in `data/importer` so a different schema can be adapted without touching the database. |
| D-017 | Import validation is all-or-nothing: preview first, then commit inside one Room transaction. Field-level issues are returned with JSON paths. | An invalid import must never partially overwrite a valid plan. |
| D-018 | Replacing a plan keeps the same stable `planId`, deletes only its day/planned-exercise rows, and leaves performed sessions intact via `SET_NULL`. | Editing a template must not rewrite workout history. |
