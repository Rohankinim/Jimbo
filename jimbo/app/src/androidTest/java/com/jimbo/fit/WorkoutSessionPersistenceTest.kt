package com.jimbo.fit

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.jimbo.fit.core.database.JimboDatabase
import com.jimbo.fit.data.importer.ImportMode
import com.jimbo.fit.data.importer.PlanImportOutcome
import com.jimbo.fit.data.importer.PlanImportResult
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class WorkoutSessionPersistenceTest {
    @Test
    fun draftLifecyclePersistsEditsAndFinalizesOnlyCompletedExercises() = runBlocking {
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
            assertTrue(parsed is PlanImportResult.Valid)
            val imported = importer.import(
                parsed as PlanImportResult.Valid,
                ImportMode.AS_NEW,
                null,
                SamplePlanFixture.JSON,
            )
            assertTrue(imported is PlanImportOutcome.Success)

            val days = repository.observeDays((imported as PlanImportOutcome.Success).planId).first()
            val firstDay = days.first()
            val planned = repository.getPlannedExercises(firstDay.dayId)
            val now = System.currentTimeMillis()

            val draft = makeDraft(firstDay.dayId, firstDay.planId, firstDay.name, now)
            val groups = listOf(
                SessionMuscleGroup(
                    id = UUID.randomUUID().toString(),
                    sessionId = draft.sessionId,
                    sourceDayId = firstDay.dayId,
                    muscleGroupName = firstDay.name,
                    displayOrder = 0,
                ),
            )
            val exercises = planned.take(2).mapIndexed { index, pe ->
                makeExercise(draft.sessionId, pe.exerciseId, pe.nameSnapshot, firstDay.name, index).copy(
                    notes = pe.notes,
                    sets = 3,
                    actualReps = 10,
                    weightLb = pe.targetWeightLb,
                    isCompleted = false,
                )
            }
            repository.startExerciseLogSession(draft, groups, exercises)
            assertEquals(draft.sessionId, repository.getActiveSession()?.sessionId)
            assertEquals(2, repository.getSessionExercises(draft.sessionId).size)

            // Immediate draft edits persist.
            val first = repository.getSessionExercises(draft.sessionId).first().copy(
                weightLb = 135.0,
                actualReps = 10,
                isCompleted = true,
            )
            repository.updateSessionExercise(first)
            val persisted = repository.getSessionExercises(draft.sessionId).first { it.sessionExerciseId == first.sessionExerciseId }
            assertEquals(135.0, persisted.weightLb)
            assertTrue(persisted.isCompleted)
            assertNull(repository.finalizeSession(draft.sessionId, now + 100L))
            assertEquals(SessionStatus.IN_PROGRESS, repository.getSession(draft.sessionId)?.status)
            assertEquals(2, repository.getSessionExercises(draft.sessionId).size)

            // Legacy CANCELLED/DISCARDED rows must survive draft lifecycle operations.
            val legacyCancelled = draft.copy(sessionId = "legacy-cancelled", status = SessionStatus.CANCELLED)
            val legacyDiscarded = draft.copy(sessionId = "legacy-discarded", status = SessionStatus.DISCARDED)
            repository.createSession(legacyCancelled, emptyList(), emptyList())
            repository.createSession(legacyDiscarded, emptyList(), emptyList())

            // Starting another draft clears only ACTIVE/IN_PROGRESS drafts (no cancelled history created).
            val replacement = draft.copy(sessionId = UUID.randomUUID().toString(), startAt = now + 1000L)
            repository.startExerciseLogSession(replacement, emptyList(), emptyList())
            assertEquals(replacement.sessionId, repository.getActiveSession()?.sessionId)
            assertNull(repository.getSession(draft.sessionId))
            assertNotNull(repository.getSession(legacyCancelled.sessionId))
            assertNotNull(repository.getSession(legacyDiscarded.sessionId))
            assertTrue(repository.observeCompletedSessions().first().isEmpty())

            // Atomic finalize requires >=1 explicitly checked exercise, removes unchecked rows,
            // and marks the session COMPLETED in one transaction.
            val checked = makeExercise(replacement.sessionId, "ex-bench", "Bench Press", "Chest", 0).copy(
                actualReps = 8,
                weightLb = 100.0,
                isCompleted = true,
            )
            val unchecked = makeExercise(replacement.sessionId, null, "Row", "Back", 1).copy(
                actualReps = 10,
                weightLb = 70.0,
                isCompleted = false,
            )
            repository.saveSessionExercise(checked)
            repository.saveSessionExercise(unchecked)

            val finished = repository.finalizeSession(replacement.sessionId, now + 3_600_000L)
            assertEquals(SessionStatus.COMPLETED, finished?.status)
            val completedSessions = repository.observeCompletedSessions().first()
            assertEquals(1, completedSessions.size)
            val logged = repository.getSessionExercises(replacement.sessionId)
            assertEquals(1, logged.size)
            assertEquals(1, logged.count { WorkoutAnalytics.isUsable(it) })
            assertEquals(1, WorkoutAnalytics.aggregateMuscleGroups(logged).size)

            // Discard removes an unfinished draft without creating a cancelled historical record,
            // and never deletes legacy CANCELLED/DISCARDED rows.
            val discardDraft = draft.copy(sessionId = UUID.randomUUID().toString(), startAt = now + 5000L)
            repository.startExerciseLogSession(discardDraft, emptyList(), emptyList())
            assertTrue(repository.deleteDraftSession(discardDraft.sessionId))
            assertNull(repository.getSession(discardDraft.sessionId))
            assertFalse(repository.deleteDraftSession(legacyCancelled.sessionId))
            assertFalse(repository.deleteDraftSession(legacyDiscarded.sessionId))
            assertNotNull(repository.getSession(legacyCancelled.sessionId))
            assertNotNull(repository.getSession(legacyDiscarded.sessionId))
            assertEquals(1, repository.observeCompletedSessions().first().size)
        } finally {
            db.close()
        }
    }

    private fun makeDraft(dayId: String, planId: String, name: String, now: Long): WorkoutSession =
        WorkoutSession(
            sessionId = UUID.randomUUID().toString(),
            planId = planId,
            dayId = dayId,
            sessionName = name,
            startAt = now,
            endAt = null,
            status = SessionStatus.IN_PROGRESS,
            notes = null,
            createdAt = now,
            updatedAt = now,
            workoutDate = LocalDate.now().toString(),
        )

    private fun makeExercise(
        sessionId: String,
        exerciseId: String?,
        name: String,
        muscleGroup: String,
        order: Int,
    ): SessionExercise = SessionExercise(
        sessionExerciseId = UUID.randomUUID().toString(),
        sessionId = sessionId,
        exerciseId = exerciseId,
        nameSnapshot = name,
        exerciseType = ExerciseType.WEIGHTED,
        sortOrder = order,
        notes = null,
        muscleGroupName = muscleGroup,
        sets = 3,
        performanceCategory = PerformanceCategory.NORMAL,
        targetRepsMin = 10,
        targetRepsMax = 10,
        actualReps = 10,
        weightLb = null,
        isCompleted = false,
        isSkipped = false,
    )
}
