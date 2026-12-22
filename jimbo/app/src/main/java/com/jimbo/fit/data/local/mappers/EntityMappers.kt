package com.jimbo.fit.data.local.mappers

import com.jimbo.fit.core.database.AttendanceEventEntity
import com.jimbo.fit.core.database.BodyMeasurementEntryEntity
import com.jimbo.fit.core.database.BodyWeightEntryEntity
import com.jimbo.fit.core.database.ExerciseEntity
import com.jimbo.fit.core.database.ExerciseMuscleEntity
import com.jimbo.fit.core.database.GymLocationEntity
import com.jimbo.fit.core.database.ImportHistoryEntity
import com.jimbo.fit.core.database.PlannedExerciseEntity
import com.jimbo.fit.core.database.SessionExerciseEntity
import com.jimbo.fit.core.database.SessionMuscleGroupEntity
import com.jimbo.fit.core.database.WorkoutDayEntity
import com.jimbo.fit.core.database.WorkoutPlanEntity
import com.jimbo.fit.core.database.WorkoutSessionEntity
import com.jimbo.fit.core.database.WorkoutSetEntity
import com.jimbo.fit.domain.model.AttendanceEvent
import com.jimbo.fit.domain.model.AttendanceSource
import com.jimbo.fit.domain.model.BodyMeasurementEntry
import com.jimbo.fit.domain.model.BodyWeightEntry
import com.jimbo.fit.domain.model.Exercise
import com.jimbo.fit.domain.model.ExerciseMuscle
import com.jimbo.fit.domain.model.ExerciseType
import com.jimbo.fit.domain.model.GymLocation
import com.jimbo.fit.domain.model.ImportHistory
import com.jimbo.fit.domain.model.MeasurementSide
import com.jimbo.fit.domain.model.MuscleRole
import com.jimbo.fit.domain.model.PerformanceCategory
import com.jimbo.fit.domain.model.PlannedExercise
import com.jimbo.fit.domain.model.SessionExercise
import com.jimbo.fit.domain.model.SessionMuscleGroup
import com.jimbo.fit.domain.model.SessionStatus
import com.jimbo.fit.domain.model.WorkoutDay
import com.jimbo.fit.domain.model.WorkoutPlan
import com.jimbo.fit.domain.model.WorkoutSession
import com.jimbo.fit.domain.model.WorkoutSet

private inline fun <reified T : Enum<T>> String.asEnumOrDefault(default: T): T =
    try {
        enumValueOf<T>(uppercase())
    } catch (_: IllegalArgumentException) {
        default
    }

fun WorkoutPlanEntity.toDomain() = WorkoutPlan(
    planId = planId,
    name = name,
    schemaVersion = schemaVersion,
    createdAt = createdAt,
    updatedAt = updatedAt,
    originalImportJson = originalImportJson,
)

fun WorkoutPlan.toEntity() = WorkoutPlanEntity(
    planId = planId,
    name = name,
    schemaVersion = schemaVersion,
    createdAt = createdAt,
    updatedAt = updatedAt,
    originalImportJson = originalImportJson,
)

fun WorkoutDayEntity.toDomain() = WorkoutDay(dayId, planId, name, sortOrder)
fun WorkoutDay.toEntity() = WorkoutDayEntity(dayId, planId, name, sortOrder)

fun PlannedExerciseEntity.toDomain() = PlannedExercise(
    plannedExerciseId = plannedExerciseId,
    dayId = dayId,
    exerciseId = exerciseId,
    nameSnapshot = nameSnapshot,
    sortOrder = sortOrder,
    targetSets = targetSets,
    repMin = repMin,
    repMax = repMax,
    targetWeightLb = targetWeightLb,
    targetDurationSeconds = targetDurationSeconds,
    targetDistanceMeters = targetDistanceMeters,
    notes = notes,
    isOptional = isOptional,
)

fun PlannedExercise.toEntity() = PlannedExerciseEntity(
    plannedExerciseId = plannedExerciseId,
    dayId = dayId,
    exerciseId = exerciseId,
    nameSnapshot = nameSnapshot,
    sortOrder = sortOrder,
    targetSets = targetSets,
    repMin = repMin,
    repMax = repMax,
    targetWeightLb = targetWeightLb,
    targetDurationSeconds = targetDurationSeconds,
    targetDistanceMeters = targetDistanceMeters,
    notes = notes,
    isOptional = isOptional,
)

fun ExerciseEntity.toDomain() = Exercise(
    exerciseId = exerciseId,
    name = name,
    exerciseType = exerciseType.asEnumOrDefault(ExerciseType.OTHER),
    equipment = equipment,
    movementCategory = movementCategory,
    instructions = instructions,
    isUserCreated = isUserCreated,
    isArchived = isArchived,
)

fun Exercise.toEntity() = ExerciseEntity(
    exerciseId = exerciseId,
    name = name,
    exerciseType = exerciseType.name,
    equipment = equipment,
    movementCategory = movementCategory,
    instructions = instructions,
    isUserCreated = isUserCreated,
    isArchived = isArchived,
)

fun ExerciseMuscleEntity.toDomain() = ExerciseMuscle(
    exerciseId = exerciseId,
    muscleId = muscleId,
    role = role.asEnumOrDefault(MuscleRole.SECONDARY),
    contributionWeight = contributionWeight,
)

fun ExerciseMuscle.toEntity() = ExerciseMuscleEntity(
    exerciseId = exerciseId,
    muscleId = muscleId,
    role = role.name,
    contributionWeight = contributionWeight,
)

fun WorkoutSessionEntity.toDomain() = WorkoutSession(
    sessionId = sessionId,
    planId = planId,
    dayId = dayId,
    sessionName = sessionName,
    startAt = startAt,
    endAt = endAt,
    status = status.asEnumOrDefault(SessionStatus.ACTIVE),
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt,
    workoutDate = workoutDate,
)

fun WorkoutSession.toEntity() = WorkoutSessionEntity(
    sessionId = sessionId,
    planId = planId,
    dayId = dayId,
    sessionName = sessionName,
    startAt = startAt,
    endAt = endAt,
    status = status.name,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt,
    workoutDate = workoutDate,
)

fun SessionMuscleGroupEntity.toDomain() = SessionMuscleGroup(
    id = id,
    sessionId = sessionId,
    sourceDayId = sourceDayId,
    muscleGroupName = muscleGroupName,
    displayOrder = displayOrder,
)

fun SessionMuscleGroup.toEntity() = SessionMuscleGroupEntity(
    id = id,
    sessionId = sessionId,
    sourceDayId = sourceDayId,
    muscleGroupName = muscleGroupName,
    displayOrder = displayOrder,
)

fun SessionExerciseEntity.toDomain() = SessionExercise(
    sessionExerciseId = sessionExerciseId,
    sessionId = sessionId,
    exerciseId = exerciseId,
    nameSnapshot = nameSnapshot,
    exerciseType = exerciseType.asEnumOrDefault(ExerciseType.OTHER),
    sortOrder = sortOrder,
    notes = notes,
    plannedExerciseId = plannedExerciseId,
    sourceDayId = sourceDayId,
    muscleGroupName = muscleGroupName,
    sets = sets,
    performanceCategory = performanceCategory.asEnumOrDefault(PerformanceCategory.NORMAL),
    targetRepsMin = targetRepsMin,
    targetRepsMax = targetRepsMax,
    actualReps = actualReps,
    weightLb = weightLb,
    isCompleted = isCompleted,
    isSkipped = isSkipped,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun SessionExercise.toEntity() = SessionExerciseEntity(
    sessionExerciseId = sessionExerciseId,
    sessionId = sessionId,
    exerciseId = exerciseId,
    nameSnapshot = nameSnapshot,
    exerciseType = exerciseType.name,
    sortOrder = sortOrder,
    notes = notes,
    plannedExerciseId = plannedExerciseId,
    sourceDayId = sourceDayId,
    muscleGroupName = muscleGroupName,
    sets = sets,
    performanceCategory = performanceCategory.name,
    targetRepsMin = targetRepsMin,
    targetRepsMax = targetRepsMax,
    actualReps = actualReps,
    weightLb = weightLb,
    isCompleted = isCompleted,
    isSkipped = isSkipped,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun WorkoutSetEntity.toDomain() = WorkoutSet(
    setId = setId,
    sessionExerciseId = sessionExerciseId,
    setNumber = setNumber,
    weightLb = weightLb,
    reps = reps,
    durationSeconds = durationSeconds,
    distanceMeters = distanceMeters,
    isCompleted = isCompleted,
    isWarmup = isWarmup,
    notes = notes,
)

fun WorkoutSet.toEntity() = WorkoutSetEntity(
    setId = setId,
    sessionExerciseId = sessionExerciseId,
    setNumber = setNumber,
    weightLb = weightLb,
    reps = reps,
    durationSeconds = durationSeconds,
    distanceMeters = distanceMeters,
    isCompleted = isCompleted,
    isWarmup = isWarmup,
    notes = notes,
)

fun BodyWeightEntryEntity.toDomain() = BodyWeightEntry(
    entryId = entryId,
    localDate = localDate,
    weightKg = weightKg,
    note = note,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun BodyWeightEntry.toEntity() = BodyWeightEntryEntity(
    entryId = entryId,
    localDate = localDate,
    weightKg = weightKg,
    note = note,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun BodyMeasurementEntryEntity.toDomain() = BodyMeasurementEntry(
    entryId = entryId,
    localDate = localDate,
    measurementType = measurementType,
    side = side?.asEnumOrDefault(MeasurementSide.NONE),
    valueCm = valueCm,
    note = note,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun BodyMeasurementEntry.toEntity() = BodyMeasurementEntryEntity(
    entryId = entryId,
    localDate = localDate,
    measurementType = measurementType,
    side = side?.name,
    valueCm = valueCm,
    note = note,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun GymLocationEntity.toDomain() = GymLocation(
    locationId = locationId,
    name = name,
    latitude = latitude,
    longitude = longitude,
    radiusMeters = radiusMeters,
    minimumDwellMinutes = minimumDwellMinutes,
    isEnabled = isEnabled,
)

fun GymLocation.toEntity() = GymLocationEntity(
    locationId = locationId,
    name = name,
    latitude = latitude,
    longitude = longitude,
    radiusMeters = radiusMeters,
    minimumDwellMinutes = minimumDwellMinutes,
    isEnabled = isEnabled,
)

fun AttendanceEventEntity.toDomain() = AttendanceEvent(
    eventId = eventId,
    localDate = localDate,
    checkInAt = checkInAt,
    checkOutAt = checkOutAt,
    source = source.asEnumOrDefault(AttendanceSource.MANUAL),
    gymLocationId = gymLocationId,
    idempotencyKey = idempotencyKey,
    note = note,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun AttendanceEvent.toEntity() = AttendanceEventEntity(
    eventId = eventId,
    localDate = localDate,
    checkInAt = checkInAt,
    checkOutAt = checkOutAt,
    source = source.name,
    gymLocationId = gymLocationId,
    idempotencyKey = idempotencyKey,
    note = note,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun ImportHistoryEntity.toDomain() = ImportHistory(
    importId = importId,
    planId = planId,
    schemaVersion = schemaVersion,
    importedAt = importedAt,
    originalJson = originalJson,
    status = status,
    errorMessage = errorMessage,
)

fun ImportHistory.toEntity() = ImportHistoryEntity(
    importId = importId,
    planId = planId,
    schemaVersion = schemaVersion,
    importedAt = importedAt,
    originalJson = originalJson,
    status = status,
    errorMessage = errorMessage,
)
