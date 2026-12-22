package com.jimbo.fit.core.navigation

/** Non-bottom-bar routes added as features land. */
object AppRoute {
    const val PlanImport = "plan_import"
    const val PlanDetailPattern = "plan_detail/{planId}"
    const val WorkoutSelection = "workout_selection"
    const val ActiveWorkoutPattern = "active_workout/{sessionId}"
    const val WorkoutHistoryDetailPattern = "workout_history_detail/{sessionId}"

    fun planDetail(planId: String): String = "plan_detail/$planId"
    fun activeWorkout(sessionId: String): String = "active_workout/$sessionId"
    fun workoutHistoryDetail(sessionId: String): String = "workout_history_detail/$sessionId"
}
