package com.jimbo.fit.core.database

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

@RunWith(AndroidJUnit4::class)
class JimboMigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        JimboDatabase::class.java.canonicalName!!,
        FrameworkSQLiteOpenHelperFactory(),
    )

    @Test
    @Throws(IOException::class)
    fun migrate1To2PreservesExistingSessionsAndBackfillsDate() {
        val db = helper.createDatabase(TEST_DB, 1)
        db.execSQL(
            "INSERT INTO workout_sessions " +
                "(sessionId, planId, dayId, sessionName, startAt, endAt, status, notes, createdAt, updatedAt) " +
                "VALUES ('s1', NULL, NULL, 'Old session', 1766396400000, 1766399999000, 'COMPLETED', 'note', 1, 2)",
        )
        db.execSQL(
            "INSERT INTO session_exercises " +
                "(sessionExerciseId, sessionId, exerciseId, nameSnapshot, exerciseType, sortOrder, notes) " +
                "VALUES ('se1', 's1', NULL, 'Bench Press', 'WEIGHTED', 0, 'old note')",
        )
        db.close()

        val migrated = helper.runMigrationsAndValidate(TEST_DB, 2, true, MIGRATION_1_2)
        val session = migrated.query("SELECT workoutDate, status, notes FROM workout_sessions WHERE sessionId = 's1'")
        session.use {
            assertEquals(true, it.moveToFirst())
            assertEquals("COMPLETED", it.getString(1))
            assertEquals("note", it.getString(2))
            assertEquals(true, it.getString(0).matches(Regex("\\d{4}-\\d{2}-\\d{2}")))
        }

        val exercise = migrated.query(
            "SELECT sets, performanceCategory, isCompleted, isSkipped, muscleGroupName " +
                "FROM session_exercises WHERE sessionExerciseId = 'se1'",
        )
        exercise.use {
            assertEquals(true, it.moveToFirst())
            assertEquals(3, it.getInt(0))
            assertEquals("NORMAL", it.getString(1))
            assertEquals(0, it.getInt(2))
            assertEquals(0, it.getInt(3))
            assertEquals(true, it.isNull(4))
        }

        val groups = migrated.query("SELECT * FROM session_muscle_groups")
        groups.use { assertEquals(false, it.moveToFirst()) }
        migrated.close()
    }

    private companion object {
        const val TEST_DB = "jimbo-migration-test"
    }
}
