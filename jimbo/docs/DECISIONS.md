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
