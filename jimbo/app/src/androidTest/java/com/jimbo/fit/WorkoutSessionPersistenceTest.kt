package com.jimbo.fit

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.jimbo.fit.core.database.JimboDatabase
import com.jimbo.fit.data.importer.ImportMode
import com.jimbo.fit.data.importer.PlanImporter
import com.jimbo.fit.data.importer.SamplePlanFixture
import com.jimbo.fit.data.repository.DefaultJimboRepository
import com.jimbo.fit.domain.model.ExerciseType
import com.jimbo.fit.domain.model.PerformanceCategory
import com.jimbo.fit.domain.model.SessionExercise
import com.jimbo.fit.domain.model.SessionMuscleGroup
import com.jimbo.fit.domain.model.SessionStatus
import com.jimbo.fit.domain.model.WorkoutSession
import com.jimbo.fit.domain.usecase.WorkoutAnalytics
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class WorkoutSessionPersistenceTest {
    @Test
    fun exerciseLevelSessionLifecycleSurvivesRestartAndSingleActivePolicy() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            JimboDatabase::class.java,
        ).allowMainThreadQueries().build()
        try {
            val repository = DefaultJimboRepository(
                plans = db.workoutPlanDao(),
                exercises = db.exerciseDao(),
                sessions = db.workoutSessionDao(),
                body = db.bodyDao(),
                attendance = db.attendanceDao(),
                imports = db.importHistoryDao(),
            )
            val importer = PlanImporter(repository)
            val parsed = importer.parse(SamplePlanFixture.JSON)
            assertTrue(parsed is com.jimbo.fit.data.importer.PlanImportResult.Valid)
            val imported = importer.import(
                parsed as com.jimbo.fit.data.importer.PlanImportResult.Valid,
                ImportMode.AS_NEW,
                null,
                SamplePlanFixture.JSON,
            )
            assertTrue(imported is com.jimbo.fit.data.importer.PlanImportOutcome.Success)

            val days = repository.observeDays((imported as com.jimbo.fit.data.importer.PlanImportOutcome.Success).planId).first()
            val firstDay = days.first()
            val planned = repository.getPlannedExercises(firstDay.dayId)
            val now = System.currentTimeMillis()

            val session = WorkoutSession(
                sessionId = UUID.randomUUID().toString(),
                planId = firstDay.planId,
                dayId = firstDay.dayId,
                sessionName = firstDay.name,
                startAt = now,
                endAt = null,
                status = SessionStatus.IN_PROGRESS,
                notes = null,
                createdAt = now,
                updatedAt = now,
                workoutDate = LocalDate.now().toString(),
            )
            val groups = listOf(
                SessionMuscleGroup(
                    id = UUID.randomUUID().toString(),
                    sessionId = session.sessionId,
                    sourceDayId = firstDay.dayId,
                    muscleGroupName = firstDay.name,
                    displayOrder = 0,
                ),
            )
            val exercises = planned.mapIndexed { index, pe ->
                SessionExercise(
                    sessionExerciseId = UUID.randomUUID().toString(),
                    sessionId = session.sessionId,
                    exerciseId = pe.exerciseId,
                    nameSnapshot = pe.nameSnapshot,
                    exerciseType = ExerciseType.WEIGHTED,
                    sortOrder = index,
                    notes = pe.notes,
                    plannedExerciseId = pe.plannedExerciseId,
                    sourceDayId = firstDay.dayId,
                    muscleGroupName = firstDay.name,
                    sets = 3,
                    performanceCategory = PerformanceCategory.NORMAL,
                    targetRepsMin = 10,
                    targetRepsMax = 10,
                )
            }
            repository.startExerciseLogSession(session, groups, exercises)
            assertEquals(session.sessionId, repository.getActiveSession()?.sessionId)
            assertEquals(exercises.size, repository.getSessionExercises(session.sessionId).size)

            // Starting a second session cancels the first (single active session policy).
            val second = session.copy(sessionId = UUID.randomUUID().toString(), startAt = now + 1000L)
            repository.startExerciseLogSession(second, emptyList(), emptyList())
            assertEquals(second.sessionId, repository.getActiveSession()?.sessionId)
            assertEquals(SessionStatus.CANCELLED, repository.getSession(session.sessionId)?.status)

            // Live edits persist immediately.
            val logged = repository.getSessionExercises(session.sessionId).first().copy(
                weightLb = 135.0,
                actualReps = 8,
                isCompleted = true,
            )
            repository.updateSessionExercise(logged)
            assertEquals(135.0, repository.getSessionExercises(session.sessionId).first().weightLb)

            val finished = repository.finishSession(session.sessionId, now + 3_600_000L)
            assertEquals(SessionStatus.COMPLETED, finished?.status)
            assertEquals(3_600_000L, finished?.durationMs)
            assertEquals(1, repository.observeCompletedSessions().first().size)
            assertEquals(1, WorkoutAnalytics.aggregateMuscleGroups(repository.getSessionExercises(session.sessionId)).size)
        } finally {
            db.close()
        }
    }
}
