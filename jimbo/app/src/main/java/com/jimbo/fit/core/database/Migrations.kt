package com.jimbo.fit.core.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

const val JIMBO_DATABASE_VERSION = 2

/**
 * Explicit migrations only. Never enable destructive migration in production:
 * workout history, body records and attendance events must survive upgrades.
 *
 * v1 -> v2 adds Phase 3 workout execution columns and session muscle groups
 * without dropping or rewriting any existing rows.
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Session date + active-session lifecycle support. Existing sessions get
        // their local calendar date derived from their UTC epoch startAt.
        db.execSQL(
            "ALTER TABLE workout_sessions ADD COLUMN workoutDate TEXT NOT NULL DEFAULT ''",
        )
        db.execSQL(
            "UPDATE workout_sessions SET workoutDate = " +
                "strftime('%Y-%m-%d', startAt / 1000, 'unixepoch', 'localtime') " +
                "WHERE workoutDate = ''",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_workout_sessions_status_date " +
                "ON workout_sessions (status, workoutDate)",
        )

        // Exercise-level log columns (workout_sets remains in the schema, unused
        // by the Phase 3 exercise-level logging flow).
        db.execSQL("ALTER TABLE session_exercises ADD COLUMN plannedExerciseId TEXT")
        db.execSQL("ALTER TABLE session_exercises ADD COLUMN sourceDayId TEXT")
        db.execSQL("ALTER TABLE session_exercises ADD COLUMN muscleGroupName TEXT")
        db.execSQL("ALTER TABLE session_exercises ADD COLUMN sets INTEGER NOT NULL DEFAULT 3")
        db.execSQL("ALTER TABLE session_exercises ADD COLUMN performanceCategory TEXT NOT NULL DEFAULT 'NORMAL'")
        db.execSQL("ALTER TABLE session_exercises ADD COLUMN targetRepsMin INTEGER")
        db.execSQL("ALTER TABLE session_exercises ADD COLUMN targetRepsMax INTEGER")
        db.execSQL("ALTER TABLE session_exercises ADD COLUMN actualReps INTEGER")
        db.execSQL("ALTER TABLE session_exercises ADD COLUMN weightLb REAL")
        db.execSQL("ALTER TABLE session_exercises ADD COLUMN isCompleted INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE session_exercises ADD COLUMN isSkipped INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE session_exercises ADD COLUMN createdAt INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE session_exercises ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_session_exercises_session_order " +
                "ON session_exercises (sessionId, sortOrder)",
        )

        // Selected muscle groups / day templates for a session.
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `session_muscle_groups` (" +
                "`id` TEXT NOT NULL, " +
                "`sessionId` TEXT NOT NULL, " +
                "`sourceDayId` TEXT, " +
                "`muscleGroupName` TEXT NOT NULL, " +
                "`displayOrder` INTEGER NOT NULL, " +
                "PRIMARY KEY(`id`), " +
                "FOREIGN KEY(`sessionId`) REFERENCES `workout_sessions`(`sessionId`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE )",
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_session_muscle_groups_session_id` " +
                "ON `session_muscle_groups` (`sessionId`)",
        )
    }
}

val ALL_MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2)
