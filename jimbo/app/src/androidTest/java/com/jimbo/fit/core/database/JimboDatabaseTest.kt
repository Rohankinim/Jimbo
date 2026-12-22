package com.jimbo.fit.core.database

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class JimboDatabaseTest {
    private lateinit var database: JimboDatabase

    @Before
    fun createDatabase() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            JimboDatabase::class.java,
        ).allowMainThreadQueries().build()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun planGraphRoundTripsAndPlanEditsDoNotRewriteSessionHistory() = runBlocking {
        val plan = WorkoutPlanEntity("plan-1", "Push Day", 1, 1000L, 1000L, null)
        val day = WorkoutDayEntity("day-1", "plan-1", "A", 1)
        val planned = PlannedExerciseEntity(
            plannedExerciseId = "planned-1",
            dayId = "day-1",
            exerciseId = "ex-bench",
            nameSnapshot = "Barbell Bench Press",
            sortOrder = 1,
            targetSets = 3,
            repMin = 8,
            repMax = 12,
            targetWeightLb = 135.0,
            targetDurationSeconds = null,
            targetDistanceMeters = null,
            notes = null,
        )

        database.exerciseDao().insertExercise(
            ExerciseEntity(
                exerciseId = "ex-bench",
                name = "Barbell Bench Press",
                exerciseType = "WEIGHTED",
                equipment = "Barbell",
                movementCategory = "Push",
                instructions = null,
            ),
        )
        database.workoutPlanDao().insertPlanGraph(plan, listOf(day), listOf(planned), emptyList())

        assertEquals(plan, database.workoutPlanDao().getPlan("plan-1"))
        assertEquals(listOf(day), database.workoutPlanDao().observeDays("plan-1").first())
        assertEquals(listOf(planned), database.workoutPlanDao().observePlannedExercises("day-1").first())
        val session = WorkoutSessionEntity(
            sessionId = "session-1",
            planId = "plan-1",
            dayId = "day-1",
            sessionName = "Push Day",
            startAt = 2000L,
            endAt = null,
            status = "ACTIVE",
            notes = null,
            createdAt = 2000L,
            updatedAt = 2000L,
        )
        val sessionExercise = SessionExerciseEntity(
            sessionExerciseId = "se-1",
            sessionId = "session-1",
            exerciseId = "ex-bench",
            nameSnapshot = "Barbell Bench Press",
            exerciseType = "WEIGHTED",
            sortOrder = 1,
            notes = null,
        )
        val set = WorkoutSetEntity(
            setId = "set-1",
            sessionExerciseId = "se-1",
            setNumber = 1,
            weightLb = 135.0,
            reps = 10,
            durationSeconds = null,
            distanceMeters = null,
            isCompleted = true,
            notes = null,
        )
        database.workoutSessionDao().createSession(session, listOf(sessionExercise), listOf(set))

        database.workoutPlanDao().updatePlannedExercise(planned.copy(targetSets = 5, targetWeightLb = 145.0))
        assertEquals(5, database.workoutPlanDao().observePlannedExercises("day-1").first().single().targetSets)
        assertEquals(set, database.workoutSessionDao().observeSets("se-1").first().single())

        database.exerciseDao().deleteExercise(
            ExerciseEntity(
                exerciseId = "ex-bench",
                name = "Barbell Bench Press",
                exerciseType = "WEIGHTED",
                equipment = "Barbell",
                movementCategory = "Push",
                instructions = null,
            ),
        )
        val snapshot = database.workoutSessionDao().observeSessionExercises("session-1").first().single()
        assertNull(snapshot.exerciseId)
        assertEquals("Barbell Bench Press", snapshot.nameSnapshot)
    }

    @Test
    fun activeSessionQueryReturnsOnlyActiveSession() = runBlocking {
        val base = WorkoutSessionEntity(
            sessionId = "s",
            planId = null,
            dayId = null,
            sessionName = null,
            startAt = 3000L,
            endAt = null,
            status = "ACTIVE",
            notes = null,
            createdAt = 3000L,
            updatedAt = 3000L,
        )
        database.workoutSessionDao().insertSession(base.copy(sessionId = "active", status = "ACTIVE"))
        database.workoutSessionDao().insertSession(
            base.copy(sessionId = "done", status = "COMPLETED", endAt = 4000L),
        )

        val active = database.workoutSessionDao().observeActiveSession().first()
        assertNotNull(active)
        assertEquals("active", active!!.sessionId)
    }

    @Test
    fun duplicateAttendanceIdempotencyKeyIsRejected() = runBlocking {
        val event = AttendanceEventEntity(
            eventId = "a-1",
            localDate = "2026-12-20",
            checkInAt = 5000L,
            checkOutAt = null,
            source = "GEOFENCE",
            gymLocationId = null,
            idempotencyKey = "geo-2026-12-20-enter",
            note = null,
            createdAt = 5000L,
            updatedAt = 5000L,
        )
        database.attendanceDao().insertAttendance(event)
        val rejected = try {
            database.attendanceDao().insertAttendance(event.copy(eventId = "a-2"))
            false
        } catch (_: SQLiteConstraintException) {
            true
        }
        assertTrue(rejected)
    }

    @Test
    fun bodyWeightRoundTripsByDate() = runBlocking {
        val entry = BodyWeightEntryEntity(
            entryId = "w-1",
            localDate = "2026-12-20",
            weightKg = 78.4,
            note = "morning",
            createdAt = 6000L,
            updatedAt = 6000L,
        )
        database.bodyDao().insertBodyWeight(entry)

        assertEquals(entry, database.bodyDao().getBodyWeightForDate("2026-12-20"))
        assertEquals(listOf(entry), database.bodyDao().observeBodyWeights().first())
    }
}
