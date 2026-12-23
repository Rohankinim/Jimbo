package com.jimbo.fit.domain.usecase

import com.jimbo.fit.domain.model.SessionExercise

/**
 * Pure rules mirrored by the atomic Room finalize transaction.
 * Only explicitly checked, non-skipped exercises become completed history;
 * a draft with zero checked exercises cannot be finalized as a completed workout.
 */
object WorkoutDraftPolicy {
    fun eligibleCompletedExercises(exercises: List<SessionExercise>): List<SessionExercise> =
        exercises.filter { it.isCompleted && !it.isSkipped }

    /** Returns the exercises to keep on finalize, or null when the draft cannot be finalized. */
    fun finalizedExercises(exercises: List<SessionExercise>): List<SessionExercise>? =
        eligibleCompletedExercises(exercises).takeIf { it.isNotEmpty() }

    fun canFinalize(exercises: List<SessionExercise>): Boolean =
        eligibleCompletedExercises(exercises).isNotEmpty()
}
