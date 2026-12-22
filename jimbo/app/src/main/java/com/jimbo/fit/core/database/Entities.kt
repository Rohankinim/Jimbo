package com.jimbo.fit.core.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Phase 1 persistence model.
 *
 * Design rules (see docs/DATA_MODEL.md):
 * - Plan rows and performed-session rows are separate tables. Editing a plan never
 *   rewrites history.
 * - Session exercises snapshot the exercise name/type so catalogue edits cannot
 *   make old logs unreadable.
 * - Dates that carry local meaning are stored as ISO local dates (yyyy-MM-dd).
 * - Instant timestamps are UTC epoch milliseconds.
 */

@Entity(tableName = "workout_plans")
data class WorkoutPlanEntity(
    @PrimaryKey val planId: String,
    val name: String,
    val schemaVersion: Int = 1,
    val createdAt: Long,
    val updatedAt: Long,
    @ColumnInfo(name = "original_import_json") val originalImportJson: String? = null,
)

@Entity(
    tableName = "workout_days",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutPlanEntity::class,
            parentColumns = ["planId"],
            childColumns = ["planId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["planId"], name = "index_workout_days_plan_id")],
)
data class WorkoutDayEntity(
    @PrimaryKey val dayId: String,
    val planId: String,
    val name: String,
    val sortOrder: Int,
)

@Entity(
    tableName = "planned_exercises",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutDayEntity::class,
            parentColumns = ["dayId"],
            childColumns = ["dayId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["exerciseId"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["dayId"], name = "index_planned_exercises_day_id"),
        Index(value = ["exerciseId"], name = "index_planned_exercises_exercise_id"),
    ],
)
data class PlannedExerciseEntity(
    @PrimaryKey val plannedExerciseId: String,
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
    val isOptional: Boolean = false,
)

@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey val exerciseId: String,
    val name: String,
    val exerciseType: String,
    val equipment: String?,
    val movementCategory: String?,
    val instructions: String?,
    val isUserCreated: Boolean = false,
    val isArchived: Boolean = false,
)

@Entity(
    tableName = "exercise_muscles",
    primaryKeys = ["exerciseId", "muscleId"],
    foreignKeys = [
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["exerciseId"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["muscleId"], name = "index_exercise_muscles_muscle_id")],
)
data class ExerciseMuscleEntity(
    val exerciseId: String,
    val muscleId: String,
    val role: String,
    val contributionWeight: Double,
)

@Entity(
    tableName = "workout_sessions",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutPlanEntity::class,
            parentColumns = ["planId"],
            childColumns = ["planId"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = WorkoutDayEntity::class,
            parentColumns = ["dayId"],
            childColumns = ["dayId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["planId"], name = "index_workout_sessions_plan_id"),
        Index(value = ["dayId"], name = "index_workout_sessions_day_id"),
        Index(value = ["status"], name = "index_workout_sessions_status"),
        Index(value = ["startAt"], name = "index_workout_sessions_start_at"),
        Index(value = ["status", "workoutDate"], name = "index_workout_sessions_status_date"),
    ],
)
data class WorkoutSessionEntity(
    @PrimaryKey val sessionId: String,
    val planId: String?,
    val dayId: String?,
    val sessionName: String?,
    val startAt: Long,
    val endAt: Long?,
    val status: String,
    val notes: String?,
    val createdAt: Long,
    val updatedAt: Long,
    @ColumnInfo(defaultValue = "") val workoutDate: String = "",
)

@Entity(
    tableName = "session_exercises",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutSessionEntity::class,
            parentColumns = ["sessionId"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["exerciseId"],
            childColumns = ["exerciseId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["sessionId"], name = "index_session_exercises_session_id"),
        Index(value = ["exerciseId"], name = "index_session_exercises_exercise_id"),
        Index(value = ["sessionId", "sortOrder"], name = "index_session_exercises_session_order"),
    ],
)
data class SessionExerciseEntity(
    @PrimaryKey val sessionExerciseId: String,
    val sessionId: String,
    val exerciseId: String?,
    val nameSnapshot: String,
    val exerciseType: String,
    val sortOrder: Int,
    val notes: String?,
    val plannedExerciseId: String? = null,
    val sourceDayId: String? = null,
    val muscleGroupName: String? = null,
    @ColumnInfo(defaultValue = "3") val sets: Int = 3,
    @ColumnInfo(defaultValue = "NORMAL") val performanceCategory: String = "NORMAL",
    val targetRepsMin: Int? = null,
    val targetRepsMax: Int? = null,
    val actualReps: Int? = null,
    val weightLb: Double? = null,
    @ColumnInfo(defaultValue = "0") val isCompleted: Boolean = false,
    @ColumnInfo(defaultValue = "0") val isSkipped: Boolean = false,
    @ColumnInfo(defaultValue = "0") val createdAt: Long = 0,
    @ColumnInfo(defaultValue = "0") val updatedAt: Long = 0,
)

@Entity(
    tableName = "session_muscle_groups",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutSessionEntity::class,
            parentColumns = ["sessionId"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["sessionId"], name = "index_session_muscle_groups_session_id")],
)
data class SessionMuscleGroupEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val sourceDayId: String? = null,
    val muscleGroupName: String,
    val displayOrder: Int,
)

@Entity(
    tableName = "workout_sets",
    foreignKeys = [
        ForeignKey(
            entity = SessionExerciseEntity::class,
            parentColumns = ["sessionExerciseId"],
            childColumns = ["sessionExerciseId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["sessionExerciseId"], name = "index_workout_sets_session_exercise_id")],
)
data class WorkoutSetEntity(
    @PrimaryKey val setId: String,
    val sessionExerciseId: String,
    val setNumber: Int,
    val weightLb: Double?,
    val reps: Int?,
    val durationSeconds: Int?,
    val distanceMeters: Double?,
    val isCompleted: Boolean = false,
    val isWarmup: Boolean = false,
    val notes: String?,
)

@Entity(
    tableName = "body_weight_entries",
    indices = [Index(value = ["localDate"], name = "index_body_weight_local_date")],
)
data class BodyWeightEntryEntity(
    @PrimaryKey val entryId: String,
    val localDate: String,
    val weightKg: Double,
    val note: String?,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(
    tableName = "body_measurement_entries",
    indices = [
        Index(value = ["localDate"], name = "index_body_measurement_local_date"),
        Index(value = ["measurementType"], name = "index_body_measurement_type"),
    ],
)
data class BodyMeasurementEntryEntity(
    @PrimaryKey val entryId: String,
    val localDate: String,
    val measurementType: String,
    val side: String?,
    val valueCm: Double,
    val note: String?,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(tableName = "gym_locations")
data class GymLocationEntity(
    @PrimaryKey val locationId: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val radiusMeters: Int,
    val minimumDwellMinutes: Int,
    val isEnabled: Boolean = false,
)

@Entity(
    tableName = "attendance_events",
    foreignKeys = [
        ForeignKey(
            entity = GymLocationEntity::class,
            parentColumns = ["locationId"],
            childColumns = ["gymLocationId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["localDate"], name = "index_attendance_local_date"),
        Index(value = ["idempotencyKey"], name = "index_attendance_idempotency_key", unique = true),
        Index(value = ["gymLocationId"], name = "index_attendance_gym_location_id"),
    ],
)
data class AttendanceEventEntity(
    @PrimaryKey val eventId: String,
    val localDate: String,
    val checkInAt: Long?,
    val checkOutAt: Long?,
    val source: String,
    val gymLocationId: String?,
    val idempotencyKey: String?,
    val note: String?,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(tableName = "import_history")
data class ImportHistoryEntity(
    @PrimaryKey val importId: String,
    val planId: String?,
    val schemaVersion: Int,
    val importedAt: Long,
    val originalJson: String?,
    val status: String,
    val errorMessage: String?,
)

@Entity(
    tableName = "monthly_progress",
    indices = [
        Index(value = ["muscleId", "yearMonth"], name = "index_monthly_progress_muscle_month", unique = true),
    ],
)
data class MonthlyProgressEntity(
    @PrimaryKey(autoGenerate = true) val progressId: Long = 0,
    val muscleId: String,
    val yearMonth: String, // format: "yyyy-MM"
    val maxWeightLb: Double,
    val updatedAt: Long,
)
