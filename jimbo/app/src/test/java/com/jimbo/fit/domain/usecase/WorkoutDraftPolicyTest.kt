package com.jimbo.fit.domain.usecase

import com.jimbo.fit.domain.model.ExerciseType
import com.jimbo.fit.domain.model.PerformanceCategory
import com.jimbo.fit.domain.model.SessionExercise
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutDraftPolicyTest {
    @Test
    fun zeroCheckedExercisesCannotBeFinalized() {
        val exercises = listOf(
            row("unchecked", isCompleted = false, isSkipped = false),
            row("skipped-legacy", isCompleted = true, isSkipped = true),
        )
        assertFalse(WorkoutDraftPolicy.canFinalize(exercises))
        assertNull(WorkoutDraftPolicy.finalizedExercises(exercises))
    }

    @Test
    fun finalizeKeepsOnlyExplicitlyCheckedNonSkippedRows() {
        val checked = row("checked", isCompleted = true, isSkipped = false)
        val exercises = listOf(
            row("unchecked", isCompleted = false, isSkipped = false),
            checked,
            row("skipped-legacy", isCompleted = true, isSkipped = true),
        )
        assertTrue(WorkoutDraftPolicy.canFinalize(exercises))
        assertEquals(listOf(checked), WorkoutDraftPolicy.finalizedExercises(exercises))
    }

    private fun row(
        id: String,
        isCompleted: Boolean,
        isSkipped: Boolean,
    ): SessionExercise = SessionExercise(
        sessionExerciseId = id,
        sessionId = "session-1",
        exerciseId = "ex-$id",
        nameSnapshot = id,
        exerciseType = ExerciseType.WEIGHTED,
        sortOrder = 0,
        notes = null,
        muscleGroupName = "Chest",
        sets = 3,
        performanceCategory = PerformanceCategory.NORMAL,
        targetRepsMin = 10,
        targetRepsMax = 10,
        actualReps = 10,
        weightLb = 100.0,
        isCompleted = isCompleted,
        isSkipped = isSkipped,
    )
}
