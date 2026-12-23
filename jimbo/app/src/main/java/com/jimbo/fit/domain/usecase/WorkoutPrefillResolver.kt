package com.jimbo.fit.domain.usecase

import com.jimbo.fit.domain.model.PerformanceCategory
import com.jimbo.fit.domain.model.PlannedExercise
import com.jimbo.fit.domain.model.SessionExercise

/** Actual performance snapshot from a completed, eligible session exercise log. */
data class ActualPerformance(
    val weightLb: Double?,
    val reps: Int?,
    val sets: Int,
    val performanceCategory: PerformanceCategory,
)

/** Resolved defaults for a new workout log row. */
data class PrefillDefaults(
    val weightLb: Double?,
    val reps: Int?,
    val sets: Int,
    val performanceCategory: PerformanceCategory,
)

/**
 * Resolves prefill values for a workout template exercise.
 *
 * Priority (per spec):
 * 1. Previous actual performance (completed session, completed exercise, not skipped).
 * 2. Imported plan target values when previous actual performance is unavailable.
 * 3. Sensible defaults for missing sets/category/reps.
 * 4. Null weight when neither source provides one.
 *
 * Weight rule (explicit): use previous actual weight when present; if the previous actual
 * record exists but its weight is null, fall back to imported target weight; if neither
 * source provides a weight, leave null. Previous actual reps/sets/category remain preferred
 * when a previous actual record exists.
 *
 * Never increases weight and never suggests PR attempts.
 */
object WorkoutPrefillResolver {

    fun resolve(
        previousActual: ActualPerformance?,
        planned: PlannedExercise?,
    ): PrefillDefaults {
        if (previousActual != null) {
            return PrefillDefaults(
                weightLb = previousActual.weightLb ?: planned?.targetWeightLb,
                reps = previousActual.reps ?: planned?.defaultTargetReps() ?: DEFAULT_REPS,
                sets = previousActual.sets.coerceIn(1, MAX_SETS),
                performanceCategory = previousActual.performanceCategory,
            )
        }
        val plannedSets = planned?.targetSets?.takeIf { it > 0 } ?: DEFAULT_SETS
        return PrefillDefaults(
            weightLb = planned?.targetWeightLb,
            reps = planned?.defaultTargetReps()?.takeIf { it > 0 } ?: DEFAULT_REPS,
            sets = plannedSets.coerceIn(1, MAX_SETS),
            performanceCategory = PerformanceCategory.NORMAL,
        )
    }

    /**
     * Finds the latest eligible actual performance for an exercise.
     *
     * Identity rules:
     * - Stable exerciseId first: when [exerciseId] is non-null/non-blank, match only logs whose
     *   exerciseId equals it (trimmed, case-insensitive). Never match by name in this case.
     * - Legacy fallback: when [exerciseId] is null/blank, match only logs that also have no
     *   exerciseId and whose normalized name matches [nameSnapshot].
     * - Different non-null exercise IDs never match by name alone.
     *
     * [completedEligibleLogs] must be newest-first and already filtered to eligible logs
     * (COMPLETED session, isCompleted=true, isSkipped=false).
     */
    fun findLatestEligibleActualPerformance(
        completedEligibleLogs: List<SessionExercise>,
        exerciseId: String?,
        nameSnapshot: String,
    ): ActualPerformance? {
        val normalizedTargetId = exerciseId?.trim()?.takeIf { it.isNotEmpty() }?.lowercase()
        val normalizedName = normalizeName(nameSnapshot)
        val match = completedEligibleLogs.firstOrNull { log ->
            val logId = log.exerciseId?.trim()?.takeIf { it.isNotEmpty() }?.lowercase()
            if (normalizedTargetId != null) {
                logId == normalizedTargetId
            } else {
                logId == null && normalizeName(log.nameSnapshot) == normalizedName && normalizedName.isNotEmpty()
            }
        } ?: return null
        return ActualPerformance(
            weightLb = match.weightLb,
            reps = match.actualReps,
            sets = match.sets,
            performanceCategory = match.performanceCategory,
        )
    }

    fun normalizeName(name: String): String =
        name.trim().lowercase().split(WHITESPACE).filter { it.isNotEmpty() }.joinToString(" ")

    private fun PlannedExercise.defaultTargetReps(): Int? = repMin ?: repMax

    private val WHITESPACE = Regex("\\s+")
    const val DEFAULT_SETS: Int = 3
    const val DEFAULT_REPS: Int = 10
    private const val MAX_SETS: Int = 20
}
