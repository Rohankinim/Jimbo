# JIMBO test plan

## Commands (from the `jimbo/` folder)
- Unit tests: `./gradlew :app:testDebugUnitTest`
- Instrumented tests (emulator/device required): `./gradlew :app:connectedDebugAndroidTest`
- Debug APK: `./gradlew :app:assembleDebug`

Verified locally with Gradle 8.9 + JDK 17 + SDK 35: `assembleDebug` succeeded and `testDebugUnitTest` reported 6 tests, 0 failures.

The GitHub Actions workflow `Build debug APK` runs unit tests and assembles the APK on every push.

## Phase 1 coverage (`JimboDatabaseTest`)
- Plan/day/planned-exercise graph round trip.
- Editing a plan does not alter performed-session sets.
- Deleting a catalogue exercise preserves the session snapshot (`nameSnapshot`, null `exerciseId`).
- Active-session query returns only the `ACTIVE` row.
- Duplicate attendance `idempotencyKey` is rejected.
- Body-weight insert/read by local date.

## Phase 2 coverage (`PlanImportValidatorTest`)
- Valid fixture produces a preview with preserved order.
- Duplicate exercise IDs are rejected with a field path.
- Invalid rep ranges (`min > max`) are rejected.
- Unsupported schema versions are rejected.

## Planned later coverage
- Pure domain tests: streak, weekly attendance, PR/e1RM, unit rounding.
- Database tests: migrations, transaction rollback, FK behaviour for every entity.
- UI tests: first launch, import, start/edit/finish workout, body weight, attendance, backup round trip.
