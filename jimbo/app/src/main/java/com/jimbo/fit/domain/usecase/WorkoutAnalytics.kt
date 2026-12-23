package com.jimbo.fit.domain.usecase

import com.jimbo.fit.domain.model.PerformanceCategory
import com.jimbo.fit.domain.model.SessionExercise
import com.jimbo.fit.domain.model.WorkoutSession

/**
 * Deterministic strength calculations for completed, exercise-level logs.
 *
 * Documented rules:
 * - Only `isCompleted && !isSkipped` rows participate in any calculation.
 * - An exercise's identity is its stable catalogue `exerciseId` when present;
 *   rows without an ID fall back to their snapshot name. IDs and names are never
 *   merged silently, and renaming a snapshot does not rewrite history.
 * - Weight is always in pounds (lb); reps are integers. Non-positive weights or
 *   reps are ignored for strength metrics.
 * - Epley e1RM = weight * (1 + reps / 30), applied for reps in 1..12 (outside
 *   that range the formula's accuracy degrades, so no estimate is produced).
 *   e1RM is an estimate and is only compared for the same exercise key.
 * - Muscle-group aggregation uses the snapshot `muscleGroupName` stored on each
 *   session exercise, so later changes to plans never change historical totals.
 * - PR detection is category-specific: a Normal (10 reps), Heavy (6 reps) or
 *   Max PR (2-3 reps) attempt is only compared against earlier completed logs
 *   in the same performance category for the same exercise key. This keeps
 *   rep-scheme-specific strength records from being conflated.
 * - PR detection compares a completed session only against earlier completed
 *   sessions, and reports at most one PR per (exercise, category, PR type)
 *   per session.
 */
object WorkoutAnalytics {
    enum class PRType(val label: String) {
        MAX_WEIGHT("Heaviest weight"),
        BEST_E1RM("Best est. 1RM"),
    }

    data class PersonalRecord(
        val exerciseKey: String,
        val exerciseName: String,
        val category: PerformanceCategory,
        val type: PRType,
        val value: Double,
        val workoutDate: String,
        val sessionId: String,
    )

    data class MuscleGroupSummary(
        val muscleGroupName: String,
        val completedExercises: Int,
        val totalCompletedSets: Int,
        val maxWeightLb: Double?,
    )

    data class CategoryBest(
        val category: PerformanceCategory,
        val maxWeightLb: Double?,
        val bestEstimated1RmLb: Double?,
        val bestActualReps: Int?,
    )

    fun exerciseKey(exercise: SessionExercise): String {
        val id = exercise.exerciseId?.trim()?.lowercase()
        if (!id.isNullOrEmpty()) return "id:$id"
        return "name:${exercise.nameSnapshot.trim().lowercase()}"
    }

    /** Identity used for category-specific comparisons and reference hints. */
    fun categoryComparisonKey(exercise: SessionExercise): String =
        "${exerciseKey(exercise)}|${exercise.performanceCategory.name}"

    fun isUsable(exercise: SessionExercise): Boolean =
        exercise.isCompleted && !exercise.isSkipped

    fun estimated1RmLb(weightLb: Double?, reps: Int?): Double? {
        if (weightLb == null || reps == null || weightLb <= 0.0 || reps !in 1..12) return null
        return weightLb * (1.0 + reps / 30.0)
    }

    fun bestWeightLb(exercises: List<SessionExercise>): Double? =
        exercises.filter(::isUsable)
            .mapNotNull { it.weightLb?.takeIf { weight -> weight > 0.0 } }
            .maxOrNull()

    fun bestEstimated1RmLb(exercises: List<SessionExercise>): Double? =
        exercises.filter(::isUsable)
            .mapNotNull { estimated1RmLb(it.weightLb, it.actualReps) }
            .maxOrNull()

    /** PRs achieved by `sessionId` relative to all earlier completed sessions. */
    fun detectSessionPRs(
        sessionId: String,
        sessions: List<WorkoutSession>,
        exercisesBySession: Map<String, List<SessionExercise>>,
    ): List<PersonalRecord> {
        val ordered = sessions.filter { it.status.name == "COMPLETED" }
            .sortedWith(compareBy<WorkoutSession> { it.startAt }.thenBy { it.sessionId })
        val targetIndex = ordered.indexOfFirst { it.sessionId == sessionId }
        if (targetIndex < 0) return emptyList()
        val target = ordered[targetIndex]

        val priorWeight = HashMap<String, Double>()
        val priorEst1RM = HashMap<String, Double>()
        val priorName = HashMap<String, String>()
        for (index in 0 until targetIndex) {
            val session = ordered[index]
            for (ex in exercisesBySession[session.sessionId].orEmpty().filter(::isUsable)) {
                val key = categoryComparisonKey(ex)
                priorName[key] = ex.nameSnapshot
                ex.weightLb?.takeIf { it > 0.0 }?.let { weight ->
                    priorWeight[key] = maxOf(priorWeight[key] ?: Double.NEGATIVE_INFINITY, weight)
                }
                estimated1RmLb(ex.weightLb, ex.actualReps)?.let { est ->
                    priorEst1RM[key] = maxOf(priorEst1RM[key] ?: Double.NEGATIVE_INFINITY, est)
                }
            }
        }

        val prs = mutableListOf<PersonalRecord>()
        val seen = HashSet<Triple<String, PerformanceCategory, PRType>>()
        for (ex in exercisesBySession[sessionId].orEmpty().filter(::isUsable)) {
            val key = categoryComparisonKey(ex)
            val category = ex.performanceCategory
            val weight = ex.weightLb?.takeIf { it > 0.0 }
            if (weight != null && weight > (priorWeight[key] ?: 0.0) &&
                seen.add(Triple(key, category, PRType.MAX_WEIGHT))) {
                prs += PersonalRecord(
                    exerciseKey = key,
                    exerciseName = priorName[key] ?: ex.nameSnapshot,
                    category = category,
                    type = PRType.MAX_WEIGHT,
                    value = weight,
                    workoutDate = target.workoutDate,
                    sessionId = sessionId,
                )
            }
            val est = estimated1RmLb(weight, ex.actualReps)
            if (est != null && est > (priorEst1RM[key] ?: 0.0) &&
                seen.add(Triple(key, category, PRType.BEST_E1RM))) {
                prs += PersonalRecord(
                    exerciseKey = key,
                    exerciseName = priorName[key] ?: ex.nameSnapshot,
                    category = category,
                    type = PRType.BEST_E1RM,
                    value = est,
                    workoutDate = target.workoutDate,
                    sessionId = sessionId,
                )
            }
        }
        return prs.sortedWith(
            compareBy<PersonalRecord> { it.exerciseName }
                .thenBy { it.category.ordinal }
                .thenBy { it.type.name },
        )
    }

    /** Group logged volume by the snapshot muscle group on each completed exercise. */
    fun aggregateMuscleGroups(exercises: List<SessionExercise>): List<MuscleGroupSummary> =
        exercises.filter(::isUsable)
            .mapNotNull { ex ->
                val name = ex.muscleGroupName?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                ex to name
            }
            .groupBy { it.second }
            .map { (name, rows) ->
                val logs = rows.map { it.first }
                MuscleGroupSummary(
                    muscleGroupName = name,
                    completedExercises = logs.size,
                    totalCompletedSets = logs.sumOf { it.sets.coerceAtLeast(1) },
                    maxWeightLb = logs.mapNotNull { it.weightLb?.takeIf { w -> w > 0.0 } }.maxOrNull(),
                )
            }
            .sortedByDescending { it.totalCompletedSets }

    /** Category-specific progress for one exercise key, using completed logs only. */
    fun categoryBests(
        exercises: List<SessionExercise>,
        exerciseKey: String,
    ): List<CategoryBest> =
        exercises.filter(::isUsable)
            .filter { exerciseKey(it) == exerciseKey }
            .groupBy { it.performanceCategory }
            .map { (category, logs) ->
                CategoryBest(
                    category = category,
                    maxWeightLb = logs.mapNotNull { it.weightLb?.takeIf { w -> w > 0.0 } }.maxOrNull(),
                    bestEstimated1RmLb = logs.mapNotNull { estimated1RmLb(it.weightLb, it.actualReps) }.maxOrNull(),
                    bestActualReps = logs.mapNotNull { it.actualReps?.takeIf { r -> r > 0 } }.maxOrNull(),
                )
            }
            .sortedBy { it.category.ordinal }
}
