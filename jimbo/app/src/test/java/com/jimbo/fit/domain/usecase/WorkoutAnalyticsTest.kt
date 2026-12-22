package com.jimbo.fit.domain.usecase

import com.jimbo.fit.domain.model.ExerciseType
import com.jimbo.fit.domain.model.PerformanceCategory
import com.jimbo.fit.domain.model.SessionExercise
import com.jimbo.fit.domain.model.SessionStatus
import com.jimbo.fit.domain.model.WorkoutSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutAnalyticsTest {
    @Test
    fun epleyEstimateRequiresPositiveWeightAndOneToTwelveReps() {
        assertEquals(162.0, WorkoutAnalytics.estimated1RmLb(135.0, 6)!!, 0.001)
        assertEquals(180.0, WorkoutAnalytics.estimated1RmLb(135.0, 10)!!, 0.001)
        assertNull(WorkoutAnalytics.estimated1RmLb(0.0, 5))
        assertNull(WorkoutAnalytics.estimated1RmLb(135.0, 0))
        assertNull(WorkoutAnalytics.estimated1RmLb(135.0, 15))
        assertNull(WorkoutAnalytics.estimated1RmLb(null, 5))
    }

    @Test
    fun incompleteAndSkippedRowsAreExcludedFromAllCalculations() {
        val logs = listOf(
            log(weight = 200.0, reps = 5, completed = true),
            log(weight = 999.0, reps = 10, completed = false),
            log(weight = 888.0, reps = 10, skipped = true),
        )
        assertEquals(200.0, WorkoutAnalytics.bestWeightLb(logs))
        assertEquals(233.3333, WorkoutAnalytics.bestEstimated1RmLb(logs)!!, 0.01)
        assertEquals(1, WorkoutAnalytics.aggregateMuscleGroups(logs).single().completedExercises)
        assertEquals(3, WorkoutAnalytics.aggregateMuscleGroups(logs).single().totalCompletedSets)
    }

    @Test
    fun prDetectionComparesOnlyAgainstEarlierCompletedSessions() {
        val s1 = session("s1", 1000L, "2026-12-01")
        val s2 = session("s2", 2000L, "2026-12-05")
        val s3 = session("s3", 3000L, "2026-12-10")
        val exercises = mapOf(
            "s1" to listOf(log(weight = 100.0, reps = 10)),
            "s2" to listOf(log(weight = 135.0, reps = 6)),
            "s3" to listOf(
                log(weight = 135.0, reps = 6),
                log(weight = 140.0, reps = 8, completed = false), // incomplete, ignored
            ),
        )
        val s2PRs = WorkoutAnalytics.detectSessionPRs("s2", listOf(s1, s2, s3), exercises)
        assertEquals(2, s2PRs.size)
        assertTrue(s2PRs.all { it.exerciseName == "Bench Press" })
        assertTrue(s2PRs.any { it.type == WorkoutAnalytics.PRType.MAX_WEIGHT && it.value == 135.0 })
        assertTrue(s2PRs.any { it.type == WorkoutAnalytics.PRType.BEST_E1RM && it.value == 162.0 })

        val s3PRs = WorkoutAnalytics.detectSessionPRs("s3", listOf(s1, s2, s3), exercises)
        assertTrue(s3PRs.isEmpty())
    }

    @Test
    fun muscleGroupAggregationUsesSnapshotGroupsAndCategoryBestsSplitCategories() {
        val logs = listOf(
            log(weight = 135.0, reps = 10, category = PerformanceCategory.NORMAL, group = "Arms + Back", sets = 3),
            log(weight = 185.0, reps = 6, category = PerformanceCategory.HEAVY, group = "Arms + Back", sets = 3),
            log(weight = 225.0, reps = 2, category = PerformanceCategory.MAX_PR, group = "Chest", sets = 4),
        )
        val totals = WorkoutAnalytics.aggregateMuscleGroups(logs)
        assertEquals(2, totals.size)
        assertEquals("Arms + Back", totals.first().muscleGroupName)
        assertEquals(6, totals.first().totalCompletedSets)
        assertEquals(185.0, totals.first().maxWeightLb)

        val key = WorkoutAnalytics.exerciseKey(logs.first())
        val bests = WorkoutAnalytics.categoryBests(logs, key)
        assertEquals(3, bests.size)
        assertEquals(135.0, bests.first { it.category == PerformanceCategory.NORMAL }.maxWeightLb)
        assertEquals(225.0, bests.first { it.category == PerformanceCategory.MAX_PR }.maxWeightLb)
    }

    private fun session(
        id: String,
        startAt: Long,
        date: String,
        status: SessionStatus = SessionStatus.COMPLETED,
    ) = WorkoutSession(
        sessionId = id,
        planId = null,
        dayId = null,
        sessionName = "Test",
        startAt = startAt,
        endAt = startAt + 600_000L,
        status = status,
        notes = null,
        createdAt = startAt,
        updatedAt = startAt,
        workoutDate = date,
    )

    private fun log(
        weight: Double = 100.0,
        reps: Int = 8,
        completed: Boolean = true,
        skipped: Boolean = false,
        category: PerformanceCategory = PerformanceCategory.NORMAL,
        group: String = "Arms + Back",
        sets: Int = 3,
    ) = SessionExercise(
        sessionExerciseId = java.util.UUID.randomUUID().toString(),
        sessionId = "s",
        exerciseId = "ex-bench",
        nameSnapshot = "Bench Press",
        exerciseType = ExerciseType.WEIGHTED,
        sortOrder = 0,
        notes = null,
        muscleGroupName = group,
        sets = sets,
        performanceCategory = category,
        weightLb = weight,
        actualReps = reps,
        isCompleted = completed,
        isSkipped = skipped,
    )
}
