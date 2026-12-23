package com.jimbo.fit.domain.usecase

import com.jimbo.fit.domain.model.ExerciseType
import com.jimbo.fit.domain.model.PerformanceCategory
import com.jimbo.fit.domain.model.PlannedExercise
import com.jimbo.fit.domain.model.SessionExercise
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WorkoutPrefillResolverTest {
    @Test
    fun previousActualWeightWinsOverImportedTarget() {
        val resolved = WorkoutPrefillResolver.resolve(
            previousActual = ActualPerformance(45.0, 8, 3, PerformanceCategory.HEAVY),
            planned = planned(targetWeight = 40.0, sets = 3, repMin = 10, repMax = 12),
        )
        assertEquals(45.0, resolved.weightLb)
        assertEquals(8, resolved.reps)
        assertEquals(3, resolved.sets)
        assertEquals(PerformanceCategory.HEAVY, resolved.performanceCategory)
    }

    @Test
    fun previousActualNullWeightFallsBackToImportedTarget() {
        val resolved = WorkoutPrefillResolver.resolve(
            previousActual = ActualPerformance(weightLb = null, reps = 12, sets = 4, performanceCategory = PerformanceCategory.NORMAL),
            planned = planned(targetWeight = 40.0, sets = 3, repMin = 10, repMax = 12),
        )
        assertEquals(40.0, resolved.weightLb)
        assertEquals(12, resolved.reps)
        assertEquals(4, resolved.sets)
        assertEquals(PerformanceCategory.NORMAL, resolved.performanceCategory)
    }

    @Test
    fun previousActualNullWeightAndNoTargetLeavesWeightNull() {
        val resolved = WorkoutPrefillResolver.resolve(
            previousActual = ActualPerformance(weightLb = null, reps = 10, sets = 3, PerformanceCategory.NORMAL),
            planned = planned(targetWeight = null, sets = 3, repMin = 10, repMax = 10),
        )
        assertNull(resolved.weightLb)
    }

    @Test
    fun noPreviousRecordUsesImportedTarget() {
        val resolved = WorkoutPrefillResolver.resolve(
            previousActual = null,
            planned = planned(targetWeight = 40.0, sets = 5, repMin = 8, repMax = 10),
        )
        assertEquals(40.0, resolved.weightLb)
        assertEquals(8, resolved.reps)
        assertEquals(5, resolved.sets)
        assertEquals(PerformanceCategory.NORMAL, resolved.performanceCategory)
    }

    @Test
    fun missingSourcesFallBackToSensibleDefaults() {
        val resolved = WorkoutPrefillResolver.resolve(
            previousActual = null,
            planned = planned(targetWeight = null, sets = 0, repMin = null, repMax = null),
        )
        assertNull(resolved.weightLb)
        assertEquals(10, resolved.reps)
        assertEquals(3, resolved.sets)
        assertEquals(PerformanceCategory.NORMAL, resolved.performanceCategory)
    }

    @Test
    fun decimalWeightIsPreserved() {
        val resolved = WorkoutPrefillResolver.resolve(
            previousActual = ActualPerformance(45.5, 10, 3, PerformanceCategory.NORMAL),
            planned = planned(targetWeight = 40.0, sets = 3, repMin = 10, repMax = 10),
        )
        assertEquals(45.5, resolved.weightLb!!, 0.0001)
    }

    @Test
    fun latestEligibleLogWinsAndIdMatchIsPreferred() {
        val logs = listOf(
            sessionLog(exerciseId = "bench", name = "Bench Press", weight = 60.0, reps = 6),
            sessionLog(exerciseId = "bench", name = "Bench Press", weight = 50.0, reps = 10),
        )
        val actual = WorkoutPrefillResolver.findLatestEligibleActualPerformance(
            completedEligibleLogs = logs,
            exerciseId = "bench",
            nameSnapshot = "Bench Press",
        )
        assertEquals(60.0, actual?.weightLb)
        assertEquals(6, actual?.reps)
    }

    @Test
    fun differentNonNullExerciseIdsDoNotMatchByName() {
        val logs = listOf(sessionLog(exerciseId = "incline-bench", name = "Bench Press", weight = 90.0, reps = 5))
        val actual = WorkoutPrefillResolver.findLatestEligibleActualPerformance(logs, "flat-bench", "Bench Press")
        assertNull(actual)
    }

    @Test
    fun legacyNameFallbackMatchesOnlyWhenBothIdsMissing() {
        val logs = listOf(
            sessionLog(exerciseId = null, name = "  Dumbbell   Curl  ", weight = 25.0, reps = 12),
            sessionLog(exerciseId = "other", name = "Dumbbell Curl", weight = 99.0, reps = 1),
        )
        val actual = WorkoutPrefillResolver.findLatestEligibleActualPerformance(logs, null, "dumbbell curl")
        assertEquals(25.0, actual?.weightLb)
    }

    @Test
    fun nonNullIdDoesNotFallbackToName() {
        val logs = listOf(sessionLog(exerciseId = null, name = "Bench Press", weight = 70.0, reps = 10))
        val actual = WorkoutPrefillResolver.findLatestEligibleActualPerformance(logs, "bench_press", "Bench Press")
        assertNull(actual)
    }

    private fun planned(targetWeight: Double?, sets: Int, repMin: Int?, repMax: Int?) = PlannedExercise(
        plannedExerciseId = "p1",
        dayId = "d1",
        exerciseId = "bench",
        nameSnapshot = "Bench Press",
        sortOrder = 0,
        targetSets = sets,
        repMin = repMin,
        repMax = repMax,
        targetWeightLb = targetWeight,
        targetDurationSeconds = null,
        targetDistanceMeters = null,
        notes = null,
        isOptional = false,
    )

    private fun sessionLog(exerciseId: String?, name: String, weight: Double?, reps: Int?) = SessionExercise(
        sessionExerciseId = java.util.UUID.randomUUID().toString(),
        sessionId = "s1",
        exerciseId = exerciseId,
        nameSnapshot = name,
        exerciseType = ExerciseType.WEIGHTED,
        sortOrder = 0,
        notes = null,
        sets = 3,
        performanceCategory = PerformanceCategory.NORMAL,
        actualReps = reps,
        weightLb = weight,
        isCompleted = true,
        isSkipped = false,
    )
}
