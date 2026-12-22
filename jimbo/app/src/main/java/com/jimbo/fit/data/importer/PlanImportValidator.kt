package com.jimbo.fit.data.importer

import com.jimbo.fit.domain.model.PlannedExercise
import com.jimbo.fit.domain.model.WorkoutDay
import com.jimbo.fit.domain.model.WorkoutPlan
import java.util.UUID

object PlanImportValidator {
    const val SUPPORTED_SCHEMA_VERSION_1 = 1
    const val SUPPORTED_SCHEMA_VERSION_2 = 2

    fun validate(envelope: PlanImportEnvelope): PlanImportResult {
        val issues = mutableListOf<ImportIssue>()
        fun issue(path: String, message: String) = issues.add(ImportIssue(path, message))

        if (envelope.schemaVersion != SUPPORTED_SCHEMA_VERSION_1 && envelope.schemaVersion != SUPPORTED_SCHEMA_VERSION_2) {
            issue("\$.schemaVersion", "Unsupported schema version. Expected 1 or 2.")
        }

        val planName = envelope.planName?.trim().orEmpty()
        if (planName.isEmpty()) issue("\$.planName", "Plan name is required.")

        val rawDays = envelope.days
        if (rawDays.isNullOrEmpty()) {
            issue("\$.days", "At least one workout day is required.")
            return PlanImportResult.Invalid(issues)
        }

        val seenDayIds = mutableSetOf<String>()
        val seenExerciseIds = mutableSetOf<String>()
        val orderedDays = mutableListOf<Pair<Int, WorkoutDay>>()
        val orderedExercises = mutableListOf<Pair<Int, PlannedExercise>>()

        rawDays.forEachIndexed { dayIndex, day ->
            val dayPath = "\$.days[$dayIndex]"
            val dayId = day.dayId?.trim().orEmpty()
            if (dayId.isEmpty()) {
                issue("$dayPath.dayId", "Day ID is required.")
            } else if (!seenDayIds.add(dayId)) {
                issue("$dayPath.dayId", "Duplicate day ID: $dayId")
            }

            val dayName = day.name?.trim().orEmpty()
            if (dayName.isEmpty()) issue("$dayPath.name", "Day name is required.")

            val dayOrder = day.order
            if (dayOrder == null || dayOrder < 1) issue("$dayPath.order", "Order must be a positive integer.")

            val dayModel = WorkoutDay(
                dayId = dayId,
                planId = "",
                name = dayName,
                sortOrder = dayOrder ?: dayIndex + 1,
            )
            orderedDays += (dayOrder ?: Int.MAX_VALUE) to dayModel

            day.exercises.orEmpty().forEachIndexed { exerciseIndex, exercise ->
                val exercisePath = "$dayPath.exercises[$exerciseIndex]"
                val exerciseId = exercise.exerciseId?.trim().orEmpty()
                if (exerciseId.isEmpty()) {
                    issue("$exercisePath.exerciseId", "Exercise ID is required.")
                } else if (!seenExerciseIds.add(exerciseId)) {
                    issue("$exercisePath.exerciseId", "Duplicate exercise ID: $exerciseId")
                }

                val exerciseName = exercise.name?.trim().orEmpty()
                if (exerciseName.isEmpty()) issue("$exercisePath.name", "Exercise name is required.")

                val exerciseOrder = exercise.order
                if (exerciseOrder == null || exerciseOrder < 1) {
                    issue("$exercisePath.order", "Order must be a positive integer.")
                }

                val sets = exercise.sets
                if (sets == null || sets < 1) issue("$exercisePath.sets", "Sets must be a positive integer.")

                val repMin = exercise.repRange?.min
                val repMax = exercise.repRange?.max
                if (repMin != null && repMin < 1) issue("$exercisePath.repRange.min", "Minimum reps must be positive.")
                if (repMax != null && repMax < 1) issue("$exercisePath.repRange.max", "Maximum reps must be positive.")
                if (repMin != null && repMax != null && repMin > repMax) {
                    issue("$exercisePath.repRange", "Minimum reps cannot exceed maximum reps.")
                }

                val targetWeight = exercise.targetWeightLb
                if (targetWeight != null && targetWeight <= 0.0) {
                    issue("$exercisePath.targetWeightLb", "Target weight must be positive when present.")
                }

                orderedExercises += (exerciseOrder ?: Int.MAX_VALUE) to PlannedExercise(
                    plannedExerciseId = "$dayId::$exerciseId",
                    dayId = dayId,
                    exerciseId = exerciseId.ifEmpty { null },
                    nameSnapshot = exerciseName,
                    sortOrder = exerciseOrder ?: exerciseIndex + 1,
                    targetSets = sets ?: 0,
                    repMin = repMin,
                    repMax = repMax,
                    targetWeightLb = targetWeight,
                    targetDurationSeconds = exercise.targetDurationSeconds,
                    targetDistanceMeters = exercise.targetDistanceMeters,
                    notes = exercise.notes?.takeIf { it.isNotBlank() },
                    isOptional = false,
                )
            }
        }

        if (issues.isNotEmpty()) return PlanImportResult.Invalid(issues)

        val now = System.currentTimeMillis()
        val planId = UUID.randomUUID().toString()
        val days = orderedDays.sortedBy { it.first }.map { it.second.copy(planId = planId) }
        val exercises = orderedExercises.sortedBy { it.first }.map { it.second }

        return PlanImportResult.Valid(
            PlanImportPreview(
                plan = WorkoutPlan(
                    planId = planId,
                    name = planName,
                    schemaVersion = envelope.schemaVersion ?: SUPPORTED_SCHEMA_VERSION_1,
                    createdAt = now,
                    updatedAt = now,
                    originalImportJson = null,
                ),
                days = days,
                exercises = exercises,
            ),
        )
    }
}
