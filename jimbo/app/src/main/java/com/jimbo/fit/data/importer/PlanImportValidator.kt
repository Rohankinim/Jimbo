package com.jimbo.fit.data.importer

import com.jimbo.fit.domain.model.Exercise
import com.jimbo.fit.domain.model.ExerciseType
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
            issue("$.schemaVersion", "Unsupported schema version. Expected 1 or 2.")
        }

        val planName = envelope.planName?.trim().orEmpty()
        if (planName.isEmpty()) issue("$.planName", "Plan name is required.")

        val rawDays = envelope.days
        if (rawDays.isNullOrEmpty()) {
            issue("$.days", "At least one workout day is required.")
            return PlanImportResult.Invalid(issues)
        }

        val seenDayIds = mutableSetOf<String>()
        val seenExerciseIds = mutableSetOf<String>()
        val orderedDays = mutableListOf<Pair<Int, DayDraft>>()
        val orderedExercises = mutableListOf<Pair<Int, PlannedExercise>>()
        val catalogById = linkedMapOf<String, Exercise>()
        val now = System.currentTimeMillis()
        val planId = UUID.randomUUID().toString()

        rawDays.forEachIndexed { dayIndex, day ->
            val dayPath = "$.days[$dayIndex]"
            val sourceDayId = day.dayId?.trim().orEmpty()
            if (sourceDayId.isEmpty()) {
                issue("$dayPath.dayId", "Day ID is required.")
            } else if (!seenDayIds.add(sourceDayId)) {
                issue("$dayPath.dayId", "Duplicate day ID: $sourceDayId")
            }

            val dayName = day.name?.trim().orEmpty()
            if (dayName.isEmpty()) issue("$dayPath.name", "Day name is required.")

            val dayOrder = day.order
            if (dayOrder == null || dayOrder < 1) issue("$dayPath.order", "Order must be a positive integer.")

            val internalDayId = UUID.randomUUID().toString()
            orderedDays += (dayOrder ?: (dayIndex + 1)) to DayDraft(
                sourceDayId = sourceDayId,
                day = WorkoutDay(
                    dayId = internalDayId,
                    planId = planId,
                    name = dayName,
                    sortOrder = dayOrder ?: (dayIndex + 1),
                ),
            )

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

                val targetDuration = exercise.targetDurationSeconds
                if (targetDuration != null && targetDuration < 1) {
                    issue("$exercisePath.targetDurationSeconds", "Target duration must be positive when present.")
                }
                val targetDistance = exercise.targetDistanceMeters
                if (targetDistance != null && targetDistance <= 0.0) {
                    issue("$exercisePath.targetDistanceMeters", "Target distance must be positive when present.")
                }

                if (exerciseId.isNotEmpty() && exerciseName.isNotEmpty()) {
                    val inferredType = when {
                        targetDuration != null || targetDistance != null -> ExerciseType.TIMED
                        else -> ExerciseType.WEIGHTED
                    }
                    catalogById.putIfAbsent(
                        exerciseId,
                        Exercise(
                            exerciseId = exerciseId,
                            name = exerciseName,
                            exerciseType = inferredType,
                            equipment = null,
                            movementCategory = null,
                            instructions = null,
                            isUserCreated = false,
                            isArchived = false,
                        ),
                    )
                }

                orderedExercises += (exerciseOrder ?: (exerciseIndex + 1)) to PlannedExercise(
                    plannedExerciseId = UUID.randomUUID().toString(),
                    dayId = internalDayId,
                    exerciseId = exerciseId.ifEmpty { null },
                    nameSnapshot = exerciseName,
                    sortOrder = exerciseOrder ?: (exerciseIndex + 1),
                    targetSets = sets ?: 0,
                    repMin = repMin,
                    repMax = repMax,
                    targetWeightLb = targetWeight,
                    targetDurationSeconds = targetDuration,
                    targetDistanceMeters = targetDistance,
                    notes = exercise.notes?.takeIf { it.isNotBlank() },
                    isOptional = false,
                )
            }
        }

        if (issues.isNotEmpty()) return PlanImportResult.Invalid(issues)

        val days = orderedDays.sortedBy { it.first }.map { it.second.day }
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
                exerciseCatalog = catalogById.values.toList(),
            ),
        )
    }

    private data class DayDraft(val sourceDayId: String, val day: WorkoutDay)
}
