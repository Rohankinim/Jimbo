package com.jimbo.fit.core.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkoutPlanDao {
    @Query("SELECT * FROM workout_plans ORDER BY updatedAt DESC")
    fun observePlans(): Flow<List<WorkoutPlanEntity>>

    @Query("SELECT * FROM workout_plans WHERE planId = :planId")
    suspend fun getPlan(planId: String): WorkoutPlanEntity?

    @Query("SELECT * FROM workout_days WHERE planId = :planId ORDER BY sortOrder ASC")
    fun observeDays(planId: String): Flow<List<WorkoutDayEntity>>

    @Query("SELECT * FROM workout_days WHERE planId = :planId ORDER BY sortOrder ASC")
    suspend fun getDays(planId: String): List<WorkoutDayEntity>

    @Query("SELECT * FROM planned_exercises WHERE dayId = :dayId ORDER BY sortOrder ASC")
    fun observePlannedExercises(dayId: String): Flow<List<PlannedExerciseEntity>>

    @Query("SELECT * FROM planned_exercises WHERE dayId = :dayId ORDER BY sortOrder ASC")
    suspend fun getPlannedExercises(dayId: String): List<PlannedExerciseEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPlan(plan: WorkoutPlanEntity)

    @Update
    suspend fun updatePlan(plan: WorkoutPlanEntity)

    @Delete
    suspend fun deletePlan(plan: WorkoutPlanEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertDay(day: WorkoutDayEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPlannedExercise(exercise: PlannedExerciseEntity)

    @Update
    suspend fun updatePlannedExercise(exercise: PlannedExerciseEntity)

    @Delete
    suspend fun deletePlannedExercise(exercise: PlannedExerciseEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertExerciseIgnore(exercise: ExerciseEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertExercisesIgnore(exercises: List<ExerciseEntity>)

    @Transaction
    suspend fun insertPlanGraph(
        plan: WorkoutPlanEntity,
        days: List<WorkoutDayEntity>,
        exercises: List<PlannedExerciseEntity>,
        exerciseCatalog: List<ExerciseEntity> = emptyList(),
    ) {
        if (exerciseCatalog.isNotEmpty()) insertExercisesIgnore(exerciseCatalog)
        insertPlan(plan)
        days.forEach { insertDay(it) }
        exercises.forEach { insertPlannedExercise(it) }
    }

    @Transaction
    suspend fun replacePlanGraph(
        oldPlan: WorkoutPlanEntity?,
        newPlan: WorkoutPlanEntity,
        days: List<WorkoutDayEntity>,
        exercises: List<PlannedExerciseEntity>,
        exerciseCatalog: List<ExerciseEntity> = emptyList(),
    ) {
        if (exerciseCatalog.isNotEmpty()) insertExercisesIgnore(exerciseCatalog)
        if (oldPlan != null) deletePlan(oldPlan)
        insertPlan(newPlan)
        days.forEach { insertDay(it) }
        exercises.forEach { insertPlannedExercise(it) }
    }
}

@Dao
interface ExerciseDao {
    @Query("SELECT * FROM exercises WHERE isArchived = 0 ORDER BY name ASC")
    fun observeExercises(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises WHERE exerciseId = :exerciseId")
    suspend fun getExercise(exerciseId: String): ExerciseEntity?

    @Query("SELECT * FROM exercise_muscles WHERE exerciseId = :exerciseId ORDER BY role ASC, muscleId ASC")
    fun observeMuscles(exerciseId: String): Flow<List<ExerciseMuscleEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertExercise(exercise: ExerciseEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertExercisesIgnore(exercises: List<ExerciseEntity>)

    @Update
    suspend fun updateExercise(exercise: ExerciseEntity)

    @Delete
    suspend fun deleteExercise(exercise: ExerciseEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertExerciseMuscle(mapping: ExerciseMuscleEntity)

    @Query("DELETE FROM exercise_muscles WHERE exerciseId = :exerciseId")
    suspend fun deleteMusclesForExercise(exerciseId: String)

    @Transaction
    suspend fun replaceExerciseMuscles(exerciseId: String, mappings: List<ExerciseMuscleEntity>) {
        deleteMusclesForExercise(exerciseId)
        mappings.forEach { insertExerciseMuscle(it) }
    }
}

@Dao
interface WorkoutSessionDao {
    @Query(
        "SELECT * FROM workout_sessions WHERE status IN ('ACTIVE', 'IN_PROGRESS') " +
            "ORDER BY startAt DESC LIMIT 1",
    )
    fun observeActiveSession(): Flow<WorkoutSessionEntity?>

    @Query(
        "SELECT * FROM workout_sessions WHERE status IN ('ACTIVE', 'IN_PROGRESS') " +
            "ORDER BY startAt DESC LIMIT 1",
    )
    suspend fun getActiveSession(): WorkoutSessionEntity?

    @Query("SELECT * FROM workout_sessions WHERE sessionId = :sessionId")
    suspend fun getSession(sessionId: String): WorkoutSessionEntity?

    @Query("SELECT * FROM workout_sessions ORDER BY startAt DESC")
    fun observeSessions(): Flow<List<WorkoutSessionEntity>>

    @Query(
        "SELECT * FROM workout_sessions WHERE status = 'COMPLETED' " +
            "ORDER BY workoutDate DESC, startAt DESC",
    )
    fun observeCompletedSessions(): Flow<List<WorkoutSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSession(session: WorkoutSessionEntity)

    @Update
    suspend fun updateSession(session: WorkoutSessionEntity)

    @Query("SELECT * FROM session_exercises WHERE sessionId = :sessionId ORDER BY sortOrder ASC")
    fun observeSessionExercises(sessionId: String): Flow<List<SessionExerciseEntity>>

    @Query("SELECT * FROM session_exercises WHERE sessionId = :sessionId ORDER BY sortOrder ASC")
    suspend fun getSessionExercises(sessionId: String): List<SessionExerciseEntity>

    @Query("SELECT * FROM session_muscle_groups WHERE sessionId = :sessionId ORDER BY displayOrder ASC")
    fun observeSessionMuscleGroups(sessionId: String): Flow<List<SessionMuscleGroupEntity>>

    @Query("SELECT * FROM session_muscle_groups WHERE sessionId = :sessionId ORDER BY displayOrder ASC")
    suspend fun getSessionMuscleGroups(sessionId: String): List<SessionMuscleGroupEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSessionMuscleGroup(group: SessionMuscleGroupEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSessionMuscleGroups(groups: List<SessionMuscleGroupEntity>)

    @Query("DELETE FROM session_muscle_groups WHERE sessionId = :sessionId")
    suspend fun deleteSessionMuscleGroups(sessionId: String)

    @Query("SELECT * FROM workout_sets WHERE sessionExerciseId = :sessionExerciseId ORDER BY setNumber ASC")
    fun observeSets(sessionExerciseId: String): Flow<List<WorkoutSetEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSessionExercise(exercise: SessionExerciseEntity)

    @Update
    suspend fun updateSessionExercise(exercise: SessionExerciseEntity)

    @Delete
    suspend fun deleteSessionExercise(exercise: SessionExerciseEntity)

    @Query("DELETE FROM session_exercises WHERE sessionId = :sessionId")
    suspend fun deleteSessionExercises(sessionId: String)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertSet(set: WorkoutSetEntity)

    @Update
    suspend fun updateSet(set: WorkoutSetEntity)

    @Delete
    suspend fun deleteSet(set: WorkoutSetEntity)

    @Transaction
    suspend fun createSession(
        session: WorkoutSessionEntity,
        exercises: List<SessionExerciseEntity>,
        sets: List<WorkoutSetEntity>,
    ) {
        insertSession(session)
        exercises.forEach { insertSessionExercise(it) }
        sets.forEach { insertSet(it) }
    }

    /**
     * Start a draft session.
     *
     * Safety: only ACTIVE/IN_PROGRESS sessions are removed here. Legacy rows with
     * status CANCELLED/DISCARDED from previous app versions may represent historical
     * records and MUST NOT be deleted by draft lifecycle code.
     *
     * Callers must explicitly confirm replacement when an unfinished draft exists.
     */
    @Transaction
    suspend fun startSessionWithDetails(
        session: WorkoutSessionEntity,
        groups: List<SessionMuscleGroupEntity>,
        exercises: List<SessionExerciseEntity>,
    ) {
        deleteUnfinishedDraftSessions()
        insertSession(session)
        if (groups.isNotEmpty()) insertSessionMuscleGroups(groups)
        if (exercises.isNotEmpty()) exercises.forEach { insertSessionExercise(it) }
    }

    @Query("DELETE FROM workout_sessions WHERE status IN ('ACTIVE', 'IN_PROGRESS')")
    suspend fun deleteUnfinishedDraftSessions()

    @Transaction
    suspend fun finishSession(sessionId: String, completedAt: Long): WorkoutSessionEntity? {
        val session = getSession(sessionId) ?: return null
        val updated = session.copy(status = "COMPLETED", endAt = completedAt, updatedAt = completedAt)
        updateSession(updated)
        return updated
    }

    /**
     * Finalizes a draft atomically.
     *
     * Rules:
     * - session must exist and not already be COMPLETED
     * - at least one explicitly completed, non-skipped exercise is required
     * - unchecked/skipped draft rows are removed
     * - session is marked COMPLETED in the same transaction
     *
     * Returns the finalized session, or null when the session cannot be finalized.
     */
    @Transaction
    suspend fun finalizeSession(sessionId: String, completedAt: Long): WorkoutSessionEntity? {
        val session = getSession(sessionId) ?: return null
        if (session.status == "COMPLETED") return session
        val exercises = getSessionExercises(sessionId)
        val completedCount = exercises.count { it.isCompleted && !it.isSkipped }
        if (completedCount == 0) return null
        exercises.filter { !it.isCompleted || it.isSkipped }.forEach { deleteSessionExercise(it) }
        val updated = session.copy(status = "COMPLETED", endAt = completedAt, updatedAt = completedAt)
        updateSession(updated)
        return updated
    }

    @Transaction
    suspend fun cancelSession(sessionId: String, cancelledAt: Long): WorkoutSessionEntity? {
        val session = getSession(sessionId) ?: return null
        val updated = session.copy(status = "CANCELLED", endAt = cancelledAt, updatedAt = cancelledAt)
        updateSession(updated)
        return updated
    }

    /** Discard an unfinished draft without leaving a cancelled historical record. */
    @Transaction
    suspend fun deleteDraftSession(sessionId: String): Boolean {
        val session = getSession(sessionId) ?: return false
        if (session.status != "ACTIVE" && session.status != "IN_PROGRESS") return false
        return deleteDraftSessionById(sessionId) > 0
    }

    @Query("DELETE FROM workout_sessions WHERE sessionId = :sessionId AND status IN ('ACTIVE', 'IN_PROGRESS')")
    suspend fun deleteDraftSessionById(sessionId: String): Int

    /**
     * Completed, eligible exercise logs (newest first). Used to resolve previous
     * actual performance for prefill. Excludes non-completed, skipped, and all
     * non-COMPLETED session statuses by join/filter.
     *
     * Ordering rule: workoutDate is the workout's actual local date (not log-creation
     * time), so it is the primary key. startAt is a deterministic tie-breaker for
     * multiple completed sessions on the same date, then sessionId/sortOrder.
     */
    @Query(
        """
        SELECT se.* FROM session_exercises se
        INNER JOIN workout_sessions s ON s.sessionId = se.sessionId
        WHERE s.status = 'COMPLETED'
          AND se.isCompleted = 1
          AND se.isSkipped = 0
        ORDER BY s.workoutDate DESC, s.startAt DESC, s.sessionId DESC, se.sortOrder DESC
        """,
    )
    suspend fun getCompletedExerciseLogs(): List<SessionExerciseEntity>
}

@Dao
interface BodyDao {
    @Query("SELECT * FROM body_weight_entries ORDER BY localDate DESC")
    fun observeBodyWeights(): Flow<List<BodyWeightEntryEntity>>

    @Query("SELECT * FROM body_weight_entries WHERE localDate = :localDate")
    suspend fun getBodyWeightForDate(localDate: String): BodyWeightEntryEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertBodyWeight(entry: BodyWeightEntryEntity)

    @Update
    suspend fun updateBodyWeight(entry: BodyWeightEntryEntity)

    @Delete
    suspend fun deleteBodyWeight(entry: BodyWeightEntryEntity)

    @Query("SELECT * FROM body_measurement_entries ORDER BY localDate DESC, measurementType ASC")
    fun observeMeasurements(): Flow<List<BodyMeasurementEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertMeasurement(entry: BodyMeasurementEntryEntity)

    @Update
    suspend fun updateMeasurement(entry: BodyMeasurementEntryEntity)

    @Delete
    suspend fun deleteMeasurement(entry: BodyMeasurementEntryEntity)
}

@Dao
interface AttendanceDao {
    @Query("SELECT * FROM attendance_events ORDER BY localDate DESC, checkInAt DESC")
    fun observeAttendance(): Flow<List<AttendanceEventEntity>>

    @Query("SELECT * FROM attendance_events WHERE localDate = :localDate")
    suspend fun getAttendanceForDate(localDate: String): List<AttendanceEventEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAttendance(event: AttendanceEventEntity)

    @Update
    suspend fun updateAttendance(event: AttendanceEventEntity)

    @Delete
    suspend fun deleteAttendance(event: AttendanceEventEntity)

    @Query("SELECT * FROM gym_locations ORDER BY name ASC")
    fun observeGymLocations(): Flow<List<GymLocationEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertGymLocation(location: GymLocationEntity)

    @Update
    suspend fun updateGymLocation(location: GymLocationEntity)

    @Delete
    suspend fun deleteGymLocation(location: GymLocationEntity)

    @Query("DELETE FROM workout_sessions WHERE startAt < :threshold")
    suspend fun deleteSessionsOlderThan(threshold: Long)
}

@Dao
interface MonthlyProgressDao {
    @Query("SELECT * FROM monthly_progress WHERE muscleId = :muscleId AND yearMonth = :yearMonth")
    suspend fun getProgress(muscleId: String, yearMonth: String): MonthlyProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(progress: MonthlyProgressEntity)

    @Query("SELECT MAX(maxWeightLb) FROM monthly_progress WHERE muscleId = :muscleId")
    suspend fun getAllTimeMax(muscleId: String): Double?
}

@Dao
interface ImportHistoryDao {
    @Query("SELECT * FROM import_history ORDER BY importedAt DESC")
    fun observeImportHistory(): Flow<List<ImportHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(record: ImportHistoryEntity)
}
