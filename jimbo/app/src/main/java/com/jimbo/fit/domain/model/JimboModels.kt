package com.jimbo.fit.domain.model

/** Stable domain vocabulary. Store these as strings in Room; map at the boundary. */
enum class ExerciseType { WEIGHTED, BODYWEIGHT, ASSISTED, TIMED, DISTANCE, OTHER }

enum class SessionStatus { ACTIVE, COMPLETED, DISCARDED }

enum class AttendanceSource { MANUAL, GEOFENCE }

enum class MeasurementSide { LEFT, RIGHT, NONE }

enum class MuscleRole { PRIMARY, SECONDARY }

data class WorkoutPlan(
    val planId: String,
    val name: String,
    val schemaVersion: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val originalImportJson: String?,
)

data class WorkoutDay(
    val dayId: String,
    val planId: String,
    val name: String,
    val sortOrder: Int,
)

data class PlannedExercise(
    val plannedExerciseId: String,
    val dayId: String,
    val exerciseId: String?,
    val nameSnapshot: String,
    val sortOrder: Int,
    val targetSets: Int,
    val repMin: Int?,
    val repMax: Int?,
    val targetWeightLb: Double?,
    val targetDurationSeconds: Int?,     // NEW
    val targetDistanceMeters: Double?,    // NEW
    val notes: String?,
    val isOptional: Boolean,
)

data class Exercise(
    val exerciseId: String,
    val name: String,
    val exerciseType: ExerciseType,
    val equipment: String?,
    val movementCategory: String?,
    val instructions: String?,
    val isUserCreated: Boolean,
    val isArchived: Boolean,
)

data class ExerciseMuscle(
    val exerciseId: String,
    val muscleId: String,
    val role: MuscleRole,
    val contributionWeight: Double,
)

data class WorkoutSession(
    val sessionId: String,
    val planId: String?,
    val dayId: String?,
    val sessionName: String?,
    val startAt: Long,
    val endAt: Long?,
    val status: SessionStatus,
    val notes: String?,
    val createdAt: Long,
    val updatedAt: Long,
) {
    val durationMs: Long?
        get() = endAt?.minus(startAt)
}

data class SessionExercise(
    val sessionExerciseId: String,
    val sessionId: String,
    val exerciseId: String?,
    val nameSnapshot: String,
    val exerciseType: ExerciseType,
    val sortOrder: Int,
    val notes: String?,
)

data class WorkoutSet(
    val setId: String,
    val sessionExerciseId: String,
    val setNumber: Int,
    val weightLb: Double?,
    val reps: Int?,
    val durationSeconds: Int?,
    val distanceMeters: Double?,
    val isCompleted: Boolean,
    val isWarmup: Boolean,
    val notes: String?,
)

data class BodyWeightEntry(
    val entryId: String,
    val localDate: String,
    val weightKg: Double,
    val note: String?,
    val createdAt: Long,
    val updatedAt: Long,
)

data class BodyMeasurementEntry(
    val entryId: String,
    val localDate: String,
    val measurementType: String,
    val side: MeasurementSide?,
    val valueCm: Double,
    val note: String?,
    val createdAt: Long,
    val updatedAt: Long,
)

data class GymLocation(
    val locationId: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val radiusMeters: Int,
    val minimumDwellMinutes: Int,
    val isEnabled: Boolean,
)

data class AttendanceEvent(
    val eventId: String,
    val localDate: String,
    val checkInAt: Long?,
    val checkOutAt: Long?,
    val source: AttendanceSource,
    val gymLocationId: String?,
    val idempotencyKey: String?,
    val note: String?,
    val createdAt: Long,
    val updatedAt: Long,
)

data class ImportHistory(
    val importId: String,
    val planId: String?,
    val schemaVersion: Int,
    val importedAt: Long,
    val originalJson: String?,
    val status: String,
    val errorMessage: String?,
)
