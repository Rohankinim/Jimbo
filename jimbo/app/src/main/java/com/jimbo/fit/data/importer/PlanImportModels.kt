package com.jimbo.fit.data.importer

import com.jimbo.fit.domain.model.Exercise
import com.jimbo.fit.domain.model.PlannedExercise
import com.jimbo.fit.domain.model.WorkoutDay
import com.jimbo.fit.domain.model.WorkoutPlan

enum class ImportMode { AS_NEW, REPLACE }

data class ImportIssue(val path: String, val message: String)

data class PlanImportPreview(
    val plan: WorkoutPlan,
    val days: List<WorkoutDay>,
    val exercises: List<PlannedExercise>,
    val exerciseCatalog: List<Exercise>,
)

sealed interface PlanImportResult {
    data class Valid(val preview: PlanImportPreview) : PlanImportResult
    data class Invalid(val issues: List<ImportIssue>) : PlanImportResult
}

sealed interface PlanImportOutcome {
    data class Success(val planId: String, val replaced: Boolean) : PlanImportOutcome
    data class Failure(val message: String) : PlanImportOutcome
}
