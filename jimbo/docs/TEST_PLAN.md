# JIMBO test plan

## Commands
- Unit tests: `gradle :app:testDebugUnitTest`
- Instrumented tests (emulator/device required): `gradle :app:connectedDebugAndroidTest`
- Debug APK: `gradle :app:assembleDebug`

The GitHub Actions workflow `Build debug APK` runs unit tests and assembles the APK on every push.

## Phase 1 coverage (`JimboDatabaseTest`)
- Plan/day/planned-exercise graph round trip.
- Editing a plan does not alter performed-session sets.
- Deleting a catalogue exercise preserves the session snapshot (`nameSnapshot`, null `exerciseId`).
- Active-session query returns only the `ACTIVE` row.
- Duplicate attendance `idempotencyKey` is rejected.
- Body-weight insert/read by local date.

## Planned later coverage
- Pure domain tests: streak, weekly attendance, PR/e1RM, unit rounding, plan validation.
- Database tests: migrations, transaction rollback, FK behaviour for every entity.
- UI tests: first launch, import, start/edit/finish workout, body weight, attendance, backup round trip.
