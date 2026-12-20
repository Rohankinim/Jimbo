# JIMBO data model (Phase 1)

Room database `jimbo.db`, version 1, schema exported to `app/schemas/`.
All timestamps are UTC epoch milliseconds; all date-bound fields use ISO local dates (`yyyy-MM-dd`).

## Table groups

### Workout plans (templates)
- `workout_plans` — plan metadata, schema version, original imported JSON.
- `workout_days` — ordered days belonging to a plan.
- `planned_exercises` — ordered exercises on a day with target sets/reps/weight and optional flag.

### Exercise catalogue
- `exercises` — stable exercise ID, name, type, equipment, category, notes, user-created/archived flags.
- `exercise_muscles` — many-to-many mapping with `PRIMARY`/`SECONDARY` role and contribution weight.

### Performed workouts (history)
- `workout_sessions` — `ACTIVE`/`COMPLETED`/`DISCARDED`, start/end timestamps, optional plan/day source.
- `session_exercises` — snapshot of the exercise name and type at session time.
- `workout_sets` — per-set weight (lb), reps, duration, distance, completion and warm-up flags.

Plan rows and session rows are separate. Editing or deleting a plan never rewrites a completed session.
Deleting a catalogue exercise sets `exerciseId` to null on historical rows but keeps the snapshot name.

### Progress
- `body_weight_entries` — one row per local date, weight in kg, optional note.
- `body_measurement_entries` — measurement type, optional `LEFT`/`RIGHT`/`NONE` side, value in cm.

### Attendance
- `gym_locations` — location, radius (m), minimum dwell (minutes), enabled flag.
- `attendance_events` — local date, check-in/out timestamps, source (`MANUAL`/`GEOFENCE`), optional location and unique idempotency key.

### Metadata
- `import_history` — schema version, timestamp, original JSON, status and error message.

## Integrity rules
- Foreign keys are enabled by Room; deletes use `CASCADE` only for child rows that have no historical meaning (days, planned exercises, session exercises/sets).
- Plan and gym-location references from sessions/attendance use `SET_NULL` so history survives deletes.
- Multi-table writes (`insertPlanGraph`, `createSession`, `replaceExerciseMuscles`) are `@Transaction`.
- No destructive migrations. `Migration` objects must be added explicitly as the schema evolves.
